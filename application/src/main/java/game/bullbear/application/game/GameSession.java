package game.bullbear.application.game;

import static game.bullbear.domain.game.GamePhase.INVESTMENT_COMMITTED;
import static game.bullbear.domain.game.GamePhase.PLANNING;
import static game.bullbear.domain.game.GamePhase.POST_RESULT;
import static game.bullbear.domain.game.GamePhase.ROUND_ENTRY;
import static game.bullbear.domain.game.GamePhase.VICTORY;
import static game.bullbear.domain.game.GameRejection.Reason.INSUFFICIENT_COIN;
import static game.bullbear.domain.game.GameRejection.Reason.INVALID_ALLOCATION;
import static game.bullbear.domain.game.GameRejection.Reason.NUMERICAL_LIMIT;
import static game.bullbear.domain.game.GameRejection.Reason.SETTLEMENT_UNAVAILABLE;
import static game.bullbear.domain.game.GameRejection.Reason.STALE_INPUT;
import static game.bullbear.domain.game.GameRejection.Reason.WRONG_PHASE;

import game.bullbear.application.news.NewsRoundSession;
import game.bullbear.application.news.NewsView;
import game.bullbear.domain.charm.CharmEffects;
import game.bullbear.domain.charm.ShopItem;
import game.bullbear.domain.economy.EconomyRules;
import game.bullbear.domain.economy.EconomyTuning;
import game.bullbear.domain.economy.RoundCreditCalculator;
import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.GameRun;
import game.bullbear.domain.game.GameSnapshot;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundEntry;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.Shop;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.stock.StockId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Serializes active game commands and snapshots under one monitor. */
public final class GameSession {
    @FunctionalInterface
    interface CreditEvaluator {
        RoundCreditCalculator.Credit evaluate(RoundKey key, CoinAmount bank, EconomyRules rules);
    }

    @FunctionalInterface
    interface RoundPreparer {
        List<NewsClaim> prepare(NewsRoundSession simulation, RoundKey key, CharmEffects effects);
    }

    private record DepositReceipt(RoundKey key, CoinAmount amount, GameSnapshot acceptedSnapshot) {}

    private record Trading(
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy,
            ShopOffers shop,
            StageProfile.Schedule schedule,
            CreditEvaluator creditEvaluator,
            RoundPreparer roundPreparer) {}

    private static final int MAX_DEPOSIT_RECEIPTS = 64;
    private static final int TRUTH_LENS_CAPACITY = 2;

    private final GameRules rules;
    private final GameCatalog catalog;
    private final Trading trading;
    private final Map<String, DepositReceipt> depositReceipts =
            new LinkedHashMap<>(MAX_DEPOSIT_RECEIPTS, 0.75f, false) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, DepositReceipt> eldest) {
                    return size() > MAX_DEPOSIT_RECEIPTS;
                }
            };
    private GameRun run;
    private NewsRoundSession rounds;
    private InvestmentView.Result lastResult;
    private FinancialView.EntryCredit lastEntryCredit;
    private Optional<CharmEffects.FrozenBonus> lockedBonus = Optional.empty();

    public GameSession(GameRules rules, GameCatalog catalog) {
        this.rules = Objects.requireNonNull(rules);
        this.catalog = Objects.requireNonNull(catalog);
        trading = null;
    }

    /** Market, news, rewards and economy use candidate tuning when omitted by caller. */
    public GameSession(
            GameRules rules,
            GameCatalog catalog,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards) {
        this(rules, catalog, seed, market, news, rewards, EconomyTuning.provisional());
    }

    /** Market, news, rewards and economy are supplied by trusted composition before commands. */
    public GameSession(
            GameRules rules,
            GameCatalog catalog,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy) {
        this(
                rules,
                catalog,
                seed,
                market,
                news,
                rewards,
                economy,
                RoundCreditCalculator::calculateForRound,
                GameSession::prepareClaims);
    }

    GameSession(
            GameRules rules,
            GameCatalog catalog,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy,
            CreditEvaluator creditEvaluator,
            RoundPreparer roundPreparer) {
        this(
                rules,
                catalog,
                seed,
                market,
                news,
                rewards,
                economy,
                creditEvaluator,
                roundPreparer,
                List.of(),
                StageProfile.Schedule.BASELINE);
    }

    private GameSession(
            GameRules rules,
            GameCatalog catalog,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy,
            CreditEvaluator creditEvaluator,
            RoundPreparer roundPreparer,
            List<ShopItem> items,
            StageProfile.Schedule schedule) {
        this.rules = Objects.requireNonNull(rules);
        this.catalog = Objects.requireNonNull(catalog);
        if (rules.startingCoin().units() <= 0) {
            throw new IllegalArgumentException(
                    "Active runs require positive starting Coin for the first round");
        }
        trading =
                new Trading(
                        seed,
                        Objects.requireNonNull(market),
                        Objects.requireNonNull(news),
                        Objects.requireNonNull(rewards),
                        Objects.requireNonNull(economy),
                        new ShopOffers(catalog, seed, items),
                        Objects.requireNonNull(schedule),
                        Objects.requireNonNull(creditEvaluator),
                        Objects.requireNonNull(roundPreparer));
    }

    private static List<NewsClaim> prepareClaims(
            NewsRoundSession simulation, RoundKey key, CharmEffects effects) {
        simulation.prepare(key, effects);
        return simulation.view(key, Language.EN).articles().stream()
                .map(NewsView.Article::claim)
                .toList();
    }

    /** Opt-in headless composition for the Phase 07 shop catalog. */
    public static GameSession withCharmShop(
            GameRules rules,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards) {
        return withCharmShop(rules, seed, market, news, rewards, EconomyTuning.provisional());
    }

    public static GameSession withCharmShop(
            GameRules rules,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy) {
        return withCharmShop(
                rules, seed, market, news, rewards, economy, StageProfile.Schedule.BASELINE);
    }

    public static GameSession withCharmShop(
            GameRules rules,
            long seed,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy,
            StageProfile.Schedule schedule) {
        var items = List.of(ShopItem.values());
        var catalog =
                new GameCatalog(
                        news.sources().stream().map(NewsRules.Source::definition).toList(),
                        items.stream()
                                .filter(item -> !item.consumable())
                                .map(ShopItem::passive)
                                .toList(),
                        TRUTH_LENS_CAPACITY);
        return new GameSession(
                rules,
                catalog,
                seed,
                market,
                news,
                rewards,
                economy,
                RoundCreditCalculator::calculateForRound,
                GameSession::prepareClaims,
                items,
                schedule);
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
                                id,
                                trading.seed(),
                                next,
                                trading.market(),
                                trading.news(),
                                trading.schedule());
        var initial = next.snapshot();
        run = next;
        rounds = nextRounds;
        lastResult = null;
        lastEntryCredit = null;
        depositReceipts.clear();
        lockedBonus = Optional.empty();
        return initial;
    }

    public List<ProgressionView.Stage> campaignStages(Language language) {
        return ProgressionView.campaign(rules, schedule(), language);
    }

    public synchronized Optional<ProgressionView> progression(Language language) {
        Objects.requireNonNull(language);
        if (run == null) {
            return Optional.empty();
        }
        var state = run.snapshot();
        return Optional.of(
                ProgressionView.from(
                        state, run.statistics(), schedule(), language, atProgressionLimit(state)));
    }

    private StageProfile.Schedule schedule() {
        return trading == null ? StageProfile.Schedule.BASELINE : trading.schedule();
    }

    public synchronized Optional<GameSnapshot> view() {
        return Optional.ofNullable(run).map(GameRun::snapshot).map(this::project);
    }

    private GameSnapshot project(GameSnapshot state) {
        if (trading == null
                || !trading.shop().charmShopEnabled()
                || (state.phase() != PLANNING && state.phase() != INVESTMENT_COMMITTED)) {
            return state;
        }
        var claims =
                rounds.view(state.key(), Language.EN).articles().stream()
                        .map(NewsView.Article::claim)
                        .toList();
        return new GameSnapshot(
                state.key(),
                state.phase(),
                state.goal(),
                state.wallet(),
                state.bank(),
                state.special(),
                state.visibleSources(),
                claims,
                state.charms(),
                state.shop(),
                state.commitment(),
                state.result(),
                state.truthLenses());
    }

    public synchronized NewsView.Observation investigate(
            RoundKey key,
            CharmDefinition.InstanceId unit,
            NewsClaim.Id article,
            Language language) {
        requirePhase(key, PLANNING);
        return requireRounds().investigate(key, unit, article, language);
    }

    public synchronized GameSnapshot buyCharm(
            RoundKey key, long revision, Shop.SlotId slot, CharmDefinition.Id offer) {
        requireCharmShop();
        try {
            run.buyCharm(key, revision, slot, offer);
            return project(run.snapshot());
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        }
    }

    public synchronized CharmShopView charmShop(Language language) {
        requireCharmShop();
        Objects.requireNonNull(language);
        var state = run.snapshot();
        var slots = new ArrayList<CharmShopView.Slot>();
        int number = 0;
        for (var entry : state.shop().slots()) {
            var slot = new Shop.SlotId(++number);
            slots.add(
                    new CharmShopView.Slot(
                            slot, entry.map(id -> offer(state, slot, id, language))));
        }
        return new CharmShopView(
                state.key(),
                state.shop().revision(),
                state.special(),
                slots,
                rules.inventoryCapacity(),
                TRUTH_LENS_CAPACITY,
                state.charms().size(),
                state.truthLenses().size());
    }

    private CharmShopView.Offer offer(
            GameSnapshot state, Shop.SlotId slot, CharmDefinition.Id id, Language language) {
        var item = ShopItem.find(id).orElseThrow();
        Optional<SpecialCurrencyAmount> balance = Optional.empty();
        Optional<GameRejection.Reason> rejection = Optional.empty();
        try {
            balance = Optional.of(run.previewCharm(state.key(), state.shop().revision(), slot, id));
        } catch (GameRejection blocked) {
            rejection = Optional.of(blocked.reason());
        }
        return new CharmShopView.Offer(
                id,
                item.consumable(),
                item.rarity(),
                item.price(),
                item.label().select(language),
                item.description().select(language),
                balance,
                rejection);
    }

    private void requireCharmShop() {
        requireRounds();
        if (!trading.shop().charmShopEnabled()) {
            throw new GameRejection(WRONG_PHASE);
        }
    }

    private Set<ShopItem> ownedPassives(GameSnapshot state) {
        if (!trading.shop().charmShopEnabled()) {
            return Set.of();
        }
        return state.charms().stream()
                .map(charm -> ShopItem.find(charm.definitionId()).orElseThrow())
                .collect(Collectors.toUnmodifiableSet());
    }

    public synchronized Optional<String> economyFingerprint() {
        return Optional.ofNullable(trading).map(t -> t.economy().fingerprint());
    }

    public synchronized GameSnapshot openFirstRound(RoundKey key) {
        requirePhase(key, ROUND_ENTRY);
        if (key.ordinal() != 1) {
            throw new GameRejection(WRONG_PHASE);
        }
        return openRound(key);
    }

    /** Prepares market/news and applies authoritative once-only entry credit for the round. */
    public synchronized GameSnapshot openRound(RoundKey key) {
        var state = requirePhase(key, ROUND_ENTRY);
        var simulation = requireRounds();
        try {
            var credit = trading.creditEvaluator().evaluate(key, state.bank(), trading.economy());
            // Validate prospective credit and wallet range before preparing market/news.
            state.wallet().plus(credit.total());
            var claims =
                    trading.roundPreparer()
                            .prepare(simulation, key, new CharmEffects(ownedPassives(state)));
            run.enter(new RoundEntry(key, credit.interest(), credit.minimumIncome(), claims));
            var entered = run.snapshot();
            lastEntryCredit =
                    new FinancialView.EntryCredit(
                            key,
                            state.bank(),
                            credit.interest(),
                            credit.minimumIncome(),
                            credit.total(),
                            credit.capped(),
                            credit.initialRoundExempt(),
                            entered.wallet());
            return entered;
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        } catch (IllegalArgumentException invalidCandidate) {
            throw new GameRejection(SETTLEMENT_UNAVAILABLE);
        }
    }

    public synchronized InvestmentView.Current current(Language language) {
        Objects.requireNonNull(language);
        var simulation = requireRounds();
        var state = project(run.snapshot());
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
        var state = requirePhase(key, PLANNING);
        requireRounds();
        if (allocation.amounts().isEmpty()) {
            throw new GameRejection(INVALID_ALLOCATION);
        }
        var nextBonus = new CharmEffects(ownedPassives(state)).freeze(allocation);
        run.commit(key, allocation);
        lockedBonus = Optional.of(nextBonus);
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
            var payout =
                    PortfolioPayout.calculate(
                            commitment.allocation(), bps, trading.rewards(), lockedBonus);
            var settlement =
                    new Investment.Settlement(
                            commitment,
                            directions,
                            payout.returned(),
                            payout.reward(),
                            trading.shop()
                                    .rotation(locked.key(), locked.shop(), ownedPassives(locked)),
                            payout.charmBonus());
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
                            successor.latestObservation(Language.EN),
                            payout.charmBonus());

            // GameRun validates its money and shop transition before writing. The remaining
            // assignments cannot fail, and every reader observes them under this monitor.
            run.settle(settlement);
            rounds = successor;
            lastResult = result;
            lockedBonus = Optional.empty();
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

    public synchronized FinancialView.Snapshot financialView() {
        requireRounds();
        return FinancialView.snapshot(
                run.snapshot(),
                trading.economy(),
                Optional.ofNullable(lastEntryCredit),
                Optional.ofNullable(lastResult));
    }

    public synchronized FinancialView.DepositPreview previewDeposit(
            RoundKey key, CoinAmount amount) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(amount);
        requireRounds();
        var state = run.snapshot();
        if (!state.key().equals(key)) {
            throw new GameRejection(STALE_INPUT);
        }
        return FinancialView.previewDeposit(state, amount, trading.economy());
    }

    public synchronized GameSnapshot deposit(RoundKey key, CoinAmount amount) {
        requireRounds();
        try {
            run.deposit(key, amount);
            return project(run.snapshot());
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        }
    }

    /** Idempotent deposit overload bounded to recent request IDs for retryable callers. */
    public synchronized GameSnapshot deposit(RoundKey key, CoinAmount amount, String requestId) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(requestId);
        if (requestId.isBlank() || requestId.length() > 64) {
            throw new IllegalArgumentException(
                    "Deposit request ID must be 1 to 64 non-blank characters");
        }
        requireRounds();
        var existing = depositReceipts.get(requestId);
        if (existing != null) {
            if (!existing.key().equals(key) || !existing.amount().equals(amount)) {
                throw new GameRejection(STALE_INPUT);
            }
            return existing.acceptedSnapshot();
        }
        GameSnapshot accepted = deposit(key, amount);
        depositReceipts.put(requestId, new DepositReceipt(key, amount, accepted));
        return accepted;
    }

    public synchronized GameSnapshot continueRound(RoundKey key) {
        requireRounds();
        run.continueRound(key);
        return run.snapshot();
    }

    public synchronized GameSnapshot closeCampaignStage(RoundKey key) {
        return closeStage(key);
    }

    /** Closes round 3, evaluates cumulative bank vs goal, and computes any endless next goal. */
    public synchronized GameSnapshot closeStage(RoundKey key) {
        requireRounds();
        var state = requirePhase(key, POST_RESULT);
        if (key.round() != RoundKey.ROUNDS_PER_STAGE) {
            throw new GameRejection(WRONG_PHASE);
        }
        if (state.key().endless() && state.bank().compareTo(state.goal()) >= 0) {
            try {
                CoinAmount nextGoal = trading.economy().endlessGoal().nextGoal(state.goal());
                run.closeStage(key, Optional.of(nextGoal));
            } catch (ArithmeticException outOfRange) {
                throw new GameRejection(NUMERICAL_LIMIT);
            }
        } else {
            run.closeStage(key, Optional.empty());
        }
        return run.snapshot();
    }

    /** Authorizes stage 8 endless continuation using the session's trusted goal policy. */
    public synchronized GameSnapshot chooseEndless(RoundKey key) {
        requireRounds();
        var state = requirePhase(key, VICTORY);
        try {
            CoinAmount nextGoal = trading.economy().endlessGoal().nextGoal(state.goal());
            run.chooseEndless(key, nextGoal);
            return run.snapshot();
        } catch (ArithmeticException outOfRange) {
            throw new GameRejection(NUMERICAL_LIMIT);
        }
    }

    /** Explicitly ends a successful run when the next endless identity or goal cannot fit. */
    public synchronized GameSnapshot finishAtProgressionLimit(RoundKey key) {
        requireRounds();
        var state = run.snapshot();
        if (!state.key().equals(key)) {
            throw new GameRejection(STALE_INPUT);
        }
        if (!atProgressionLimit(state)) {
            throw new GameRejection(WRONG_PHASE);
        }
        run.finishAtProgressionLimit(key);
        return run.snapshot();
    }

    private boolean atProgressionLimit(GameSnapshot state) {
        if (trading == null || !state.canAdvanceEndless()) {
            return false;
        }
        try {
            Math.incrementExact(state.key().stage());
            trading.economy().endlessGoal().nextGoal(state.goal());
            return false;
        } catch (ArithmeticException exhausted) {
            return true;
        }
    }

    /** Ends the run from VICTORY or a settled endless POST_RESULT boundary. */
    public synchronized GameSnapshot finish(RoundKey key) {
        requireRounds();
        run.finish(key);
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
