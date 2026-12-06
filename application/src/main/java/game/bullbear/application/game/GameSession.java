package game.bullbear.application.game;

import static game.bullbear.domain.game.GamePhase.INVESTMENT_COMMITTED;
import static game.bullbear.domain.game.GamePhase.PLANNING;
import static game.bullbear.domain.game.GamePhase.ROUND_ENTRY;
import static game.bullbear.domain.game.GameRejection.Reason.INSUFFICIENT_COIN;
import static game.bullbear.domain.game.GameRejection.Reason.INVALID_ALLOCATION;
import static game.bullbear.domain.game.GameRejection.Reason.NUMERICAL_LIMIT;
import static game.bullbear.domain.game.GameRejection.Reason.SETTLEMENT_UNAVAILABLE;
import static game.bullbear.domain.game.GameRejection.Reason.STALE_INPUT;
import static game.bullbear.domain.game.GameRejection.Reason.WRONG_PHASE;

import game.bullbear.application.news.NewsRoundSession;
import game.bullbear.application.news.NewsView;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.GameRun;
import game.bullbear.domain.game.GameSnapshot;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundEntry;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.stock.StockId;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Objects;
import java.util.Optional;

/** Serializes active game commands and snapshots under one monitor. */
public final class GameSession {
    private record Trading(
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            ShopOffers shop) {}

    private final GameRules rules;
    private final GameCatalog catalog;
    private final Trading trading;
    private GameRun run;
    private NewsRoundSession rounds;
    private InvestmentView.Result lastResult;

    public GameSession(GameRules rules, GameCatalog catalog) {
        this.rules = Objects.requireNonNull(rules);
        this.catalog = Objects.requireNonNull(catalog);
        trading = null;
    }

    /** Market, news and rewards are supplied by trusted composition, before any player commands. */
    public GameSession(
            GameRules rules,
            GameCatalog catalog,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards) {
        this.rules = Objects.requireNonNull(rules);
        this.catalog = Objects.requireNonNull(catalog);
        trading =
                new Trading(
                        seed,
                        Objects.requireNonNull(market),
                        Objects.requireNonNull(news),
                        Objects.requireNonNull(rewards),
                        new ShopOffers(catalog, seed));
    }

    public synchronized GameSnapshot start(RunId id) {
        Objects.requireNonNull(id);
        if (run != null) {
            var previous = run.snapshot();
            if (!previous.phase().terminal() || id.value() <= previous.key().runId().value()) {
                throw new IllegalStateException("Start requires a terminal run and a new run ID");
            }
        }
        var next =
                trading == null
                        ? GameRun.start(id, rules, catalog)
                        : GameRun.start(
                                id, rules, catalog, trading.shop().initial(rules.shopSlots()));
        var nextRounds =
                trading == null
                        ? null
                        : NewsRoundSession.withGameAccess(
                                id, trading.seed(), next, trading.market(), trading.news());
        var initial = next.snapshot();
        run = next;
        rounds = nextRounds;
        lastResult = null;
        return initial;
    }

    public synchronized Optional<GameSnapshot> view() {
        return Optional.ofNullable(run).map(GameRun::snapshot);
    }

    public synchronized GameSnapshot openFirstRound(RoundKey key) {
        requirePhase(key, ROUND_ENTRY);
        if (key.ordinal() != 1) {
            throw new GameRejection(WRONG_PHASE);
        }
        return enterRound(key, CoinAmount.ZERO, CoinAmount.ZERO);
    }

    // Trusted boundary for later-round credit. The player API cannot supply income.
    synchronized GameSnapshot enterRound(
            RoundKey key, CoinAmount interest, CoinAmount minimumIncome) {
        var state = requirePhase(key, ROUND_ENTRY);
        var simulation = requireRounds();
        try {
            var credit = interest.plus(minimumIncome);
            if (key.ordinal() == 1 && credit.units() != 0) {
                throw new IllegalArgumentException("Starting funds already cover the first round");
            }
            // Validate credit before preparing. Preparation itself only installs a complete
            // edition.
            state.wallet().plus(credit);
            simulation.prepare(key);
            var claims =
                    simulation.view(key, Language.EN).articles().stream()
                            .map(NewsView.Article::claim)
                            .toList();
            run.enter(new RoundEntry(key, interest, minimumIncome, claims));
            return run.snapshot();
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        }
    }

    public synchronized InvestmentView.Current current(Language language) {
        Objects.requireNonNull(language);
        var simulation = requireRounds();
        var state = run.snapshot();
        var news =
                state.phase() == PLANNING || state.phase() == INVESTMENT_COMMITTED
                        ? Optional.of(simulation.view(state.key(), language))
                        : Optional.<NewsView>empty();
        return new InvestmentView.Current(
                state,
                simulation.marketView(),
                news,
                simulation.history(language),
                Optional.ofNullable(lastResult));
    }

    public synchronized InvestmentView.Risk previewInvestment(
            RoundKey key, Investment.Allocation draft) {
        var state = requirePhase(key, PLANNING);
        requireRounds();
        if (draft.total().compareTo(state.wallet()) > 0) {
            throw new GameRejection(INSUFFICIENT_COIN);
        }
        return InvestmentView.risk(state, draft);
    }

    public synchronized InvestmentView.Result confirmInvestment(
            RoundKey key, Investment.Allocation allocation) {
        requirePhase(key, PLANNING);
        requireRounds();
        if (allocation.amounts().isEmpty()) {
            throw new GameRejection(INVALID_ALLOCATION);
        }
        run.commit(key, allocation);
        return acceptCommitted(run.snapshot());
    }

    /** Retries the locked commitment without accepting another allocation or debiting again. */
    public synchronized InvestmentView.Result retrySettlement(RoundKey key) {
        var locked = requirePhase(key, INVESTMENT_COMMITTED);
        requireRounds();
        return acceptCommitted(locked);
    }

    private InvestmentView.Result acceptCommitted(GameSnapshot locked) {
        var commitment = locked.commitment().orElseThrow();
        try {
            // Source access is frozen by the aggregate's committed phase, even on a retry.
            var successor = rounds.afterAcceptance(rounds.resolve(locked.key()));
            var moves = successor.marketView().history().getLast().moves();
            var bps = new EnumMap<StockId, Integer>(StockId.class);
            var directions = new EnumMap<StockId, Investment.Movement>(StockId.class);
            moves.forEach(
                    (stock, move) -> {
                        bps.put(stock, move.returnBps());
                        directions.put(stock, direction(move.returnBps()));
                    });
            var payout = PortfolioPayout.calculate(commitment.allocation(), bps, trading.rewards());
            var settlement =
                    new Investment.Settlement(
                            commitment,
                            directions,
                            payout.returned(),
                            payout.reward(),
                            trading.shop().rotation(locked.key(), locked.shop()));
            var stocks =
                    Arrays.stream(StockId.values())
                            .map(
                                    stock ->
                                            new InvestmentView.StockResult(
                                                    stock,
                                                    moves.get(stock),
                                                    commitment
                                                            .allocation()
                                                            .amounts()
                                                            .getOrDefault(stock, CoinAmount.ZERO),
                                                    payout.returned()
                                                            .getOrDefault(stock, CoinAmount.ZERO)))
                            .toList();
            var result =
                    new InvestmentView.Result(
                            locked.key(),
                            payout.stake(),
                            payout.totalReturned(),
                            payout.settledReturnBps(),
                            locked.wallet().plus(payout.stake()),
                            locked.wallet().plus(payout.totalReturned()),
                            locked.bank(),
                            locked.goal(),
                            payout.reward(),
                            locked.special().plus(payout.reward()),
                            stocks,
                            successor.latestObservation(Language.EN));

            // GameRun validates its money and shop transition before writing. The remaining
            // assignments cannot fail, and every reader observes them under this monitor.
            run.settle(settlement);
            rounds = successor;
            lastResult = result;
            return result;
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        } catch (IllegalArgumentException invalidCandidate) {
            throw new GameRejection(SETTLEMENT_UNAVAILABLE);
        }
    }

    private static Investment.Movement direction(int bps) {
        return switch (Integer.signum(bps)) {
            case 1 -> Investment.Movement.UP;
            case -1 -> Investment.Movement.DOWN;
            default -> Investment.Movement.FLAT;
        };
    }

    public synchronized GameSnapshot deposit(RoundKey key, CoinAmount amount) {
        requireRounds();
        try {
            run.deposit(key, amount);
            return run.snapshot();
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        }
    }

    public synchronized GameSnapshot continueRound(RoundKey key) {
        requireRounds();
        run.continueRound(key);
        return run.snapshot();
    }

    public synchronized GameSnapshot closeCampaignStage(RoundKey key) {
        requireRounds();
        run.closeStage(key, Optional.empty());
        return run.snapshot();
    }

    private GameSnapshot requirePhase(RoundKey key, GamePhase expected) {
        var state = requireRun().snapshot();
        if (!state.key().equals(Objects.requireNonNull(key))) {
            throw new GameRejection(STALE_INPUT);
        }
        if (state.phase() != expected) {
            throw new GameRejection(WRONG_PHASE);
        }
        return state;
    }

    private NewsRoundSession requireRounds() {
        requireRun();
        if (rounds == null) {
            throw new GameRejection(SETTLEMENT_UNAVAILABLE);
        }
        return rounds;
    }

    // The pre-existing structural path has no active trading state to bypass.
    synchronized GameRun activeRun() {
        if (trading != null) {
            throw new IllegalStateException("Trading runs are owned by the session");
        }
        return requireRun();
    }

    private GameRun requireRun() {
        if (run == null) {
            throw new IllegalStateException("No run has been started");
        }
        return run;
    }
}
