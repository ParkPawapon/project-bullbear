package game.bullbear.application.game;

import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;

import game.bullbear.domain.charm.ShopItem;
import game.bullbear.domain.economy.EconomyRules;
import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.Shop;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.news.NewsRules;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Developer replay for one configured run. A tape contains the seed and stays out of player views.
 */
public final class CampaignReplay {
    public static final int FORMAT_VERSION = 1;
    public static final int MAX_STEPS = 4_096;
    private static final String RULE_VERSION = "bullbear-phase08-replay-v1";

    private CampaignReplay() {}

    public record Configuration(
            GameRules game,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy,
            StageProfile.Schedule schedule) {
        public Configuration(
                GameRules game,
                MarketRules market,
                NewsRules news,
                PortfolioPayout.RewardPolicy rewards,
                EconomyRules economy) {
            this(game, market, news, rewards, economy, StageProfile.Schedule.BASELINE);
        }

        public Configuration {
            Objects.requireNonNull(game);
            Objects.requireNonNull(market);
            Objects.requireNonNull(news);
            Objects.requireNonNull(rewards);
            Objects.requireNonNull(economy);
            Objects.requireNonNull(schedule);
        }

        public String fingerprint() {
            var hash = new Fingerprint();
            hash.add(
                    RULE_VERSION,
                    "normal",
                    market.fingerprint(),
                    news.fingerprint(),
                    economy.fingerprint(),
                    rewards.profitStepCoin(),
                    rewards.maximumAward(),
                    game.startingCoin().units(),
                    game.startingSpecial().units(),
                    game.inventoryCapacity(),
                    game.shopSlots());
            hash.add(schedule.name());
            for (int stage = 1;
                    stage <= RoundKey.CAMPAIGN_STAGES + schedule.endlessCycleLength();
                    stage++) {
                var profile = schedule.at(stage);
                hash.add(
                        profile.id(),
                        profile.relatedBonusBps(),
                        profile.ownNoisePermille(),
                        profile.fewerBaseReports(),
                        profile.driftAdjustmentBps(),
                        profile.adverseEventBonusBps());
            }
            game.campaignGoals().forEach(goal -> hash.add(goal.units()));
            game.initialSources().stream().map(Enum::name).sorted().forEach(hash::add);
            Arrays.stream(ShopItem.values())
                    .sorted(Comparator.comparing(item -> item.id().value()))
                    .forEach(
                            item ->
                                    hash.add(
                                            item.id().value(),
                                            item.price().units(),
                                            item.rarity().name(),
                                            item.rarity().weight(),
                                            item.effect().name(),
                                            item.amount(),
                                            item.target().map(Enum::name).orElse(""),
                                            item.consumable()));
            return hash.hex();
        }
    }

    public record Tape(
            int version,
            String configurationFingerprint,
            RunId runId,
            long seed,
            List<Step> steps) {
        public Tape {
            Objects.requireNonNull(runId);
            if (version != FORMAT_VERSION
                    || configurationFingerprint == null
                    || !configurationFingerprint.matches("[0-9a-f]{64}")) {
                throw new IllegalArgumentException(
                        "Unsupported replay version or configuration ID");
            }
            if (steps.size() > MAX_STEPS) {
                throw new IllegalArgumentException("Replay exceeds the command bound");
            }
            steps = List.copyOf(steps);
        }

        @Override
        public String toString() {
            return "Replay tape v" + version + " (" + steps.size() + " steps)";
        }
    }

    public record Step(Command command, Optional<GameRejection.Reason> expectedRejection) {
        public Step {
            Objects.requireNonNull(command);
            Objects.requireNonNull(command.key());
            Objects.requireNonNull(expectedRejection);
        }
    }

    public sealed interface Command permits Transition, Deposit, Invest, Purchase, Investigate {
        RoundKey key();

        void apply(GameSession session);
    }

    public enum Action {
        OPEN,
        RETRY_SETTLEMENT,
        CONTINUE,
        CLOSE_STAGE,
        CHOOSE_ENDLESS,
        FINISH,
        FINISH_AT_LIMIT
    }

    public record Transition(RoundKey key, Action action) implements Command {
        @Override
        public void apply(GameSession session) {
            switch (action) {
                case OPEN -> session.openRound(key);
                case RETRY_SETTLEMENT -> session.retrySettlement(key);
                case CONTINUE -> session.continueRound(key);
                case CLOSE_STAGE -> session.closeStage(key);
                case CHOOSE_ENDLESS -> session.chooseEndless(key);
                case FINISH -> session.finish(key);
                case FINISH_AT_LIMIT -> session.finishAtProgressionLimit(key);
            }
        }
    }

    public record Deposit(RoundKey key, CoinAmount amount, String requestId) implements Command {
        @Override
        public void apply(GameSession session) {
            session.deposit(key, amount, requestId);
        }
    }

    public record Invest(RoundKey key, Investment.Allocation allocation) implements Command {
        @Override
        public void apply(GameSession session) {
            session.confirmInvestment(key, allocation);
        }
    }

    public record Purchase(RoundKey key, long revision, Shop.SlotId slot, CharmDefinition.Id offer)
            implements Command {
        @Override
        public void apply(GameSession session) {
            session.buyCharm(key, revision, slot, offer);
        }
    }

    public record Investigate(RoundKey key, CharmDefinition.InstanceId unit, NewsClaim.Id claim)
            implements Command {
        @Override
        public void apply(GameSession session) {
            session.investigate(key, unit, claim, EN);
        }
    }

    public record Result(String receiptFingerprint, ProgressionView progression) {}

    public record Recording(Tape tape, Result result) {}

    /** Capture a developer trace by executing intents against the real session. */
    public static Recording record(
            Configuration configuration, RunId runId, long seed, List<Command> commands) {
        if (commands.size() > MAX_STEPS) {
            throw new IllegalArgumentException("Replay exceeds the command bound");
        }
        String configurationId = configuration.fingerprint();
        var run = new Execution(configuration, configurationId, runId, seed);
        var steps = List.copyOf(commands).stream().map(run::execute).toList();
        return new Recording(
                new Tape(FORMAT_VERSION, configurationId, runId, seed, steps), run.result());
    }

    /**
     * Recompute commands and verify rejection codes. The digest covers safe receipts and
     * projections.
     */
    public static Result play(Configuration configuration, Tape tape) {
        if (!configuration.fingerprint().equals(tape.configurationFingerprint())) {
            throw new IllegalArgumentException("Replay configuration mismatch");
        }
        var run =
                new Execution(
                        configuration, tape.configurationFingerprint(), tape.runId(), tape.seed());
        for (var step : tape.steps()) {
            var actual = run.execute(step.command());
            if (!actual.expectedRejection().equals(step.expectedRejection())) {
                throw new IllegalArgumentException(
                        "Replay command outcome mismatch at step " + run.stepNumber);
            }
        }
        return run.result();
    }

    private static final class Execution {
        private final GameSession session;
        private final Fingerprint hash = new Fingerprint();
        private int stepNumber;

        Execution(Configuration configuration, String configurationId, RunId runId, long seed) {
            session =
                    GameSession.withCharmShop(
                            configuration.game(),
                            seed,
                            configuration.market(),
                            configuration.news(),
                            configuration.rewards(),
                            configuration.economy(),
                            configuration.schedule());
            session.start(runId);
            hash.add(RULE_VERSION, configurationId, runId.value());
            recordState(hash, session.current(EN));
        }

        Step execute(Command command) {
            var key = Objects.requireNonNull(command.key());
            var rejection = apply(command, session);
            hash.add(
                    "step",
                    ++stepNumber,
                    key.runId().value(),
                    key.ordinal(),
                    rejection.map(Enum::name).orElse("accepted"));
            recordState(hash, session.current(EN));
            return new Step(command, rejection);
        }

        Result result() {
            return new Result(hash.hex(), session.progression(EN).orElseThrow());
        }
    }

    private static Optional<GameRejection.Reason> apply(Command command, GameSession session) {
        try {
            command.apply(session);
            return Optional.empty();
        } catch (GameRejection rejection) {
            return Optional.of(rejection.reason());
        }
    }

    private static void recordState(Fingerprint hash, InvestmentView.Current current) {
        var state = current.game();
        hash.add(
                state.key().runId().value(),
                state.key().stage(),
                state.key().round(),
                state.phase().name(),
                state.goal().units(),
                state.wallet().units(),
                state.bank().units(),
                state.special().units(),
                state.shop().revision(),
                state.shop().slots().size());
        state.shop()
                .slots()
                .forEach(offer -> hash.add(offer.map(CharmDefinition.Id::value).orElse("")));
        hash.add(state.charms().size());
        state.charms()
                .forEach(
                        charm ->
                                hash.add(charm.instanceId().value(), charm.definitionId().value()));
        hash.add(state.truthLenses().size());
        state.truthLenses().forEach(unit -> hash.add(unit.value()));
        hash.add(state.visibleSources().size());
        state.visibleSources().stream().map(Enum::name).sorted().forEach(hash::add);
        hash.add(state.visibleNews().size());
        state.visibleNews()
                .forEach(
                        claim ->
                                hash.add(
                                        claim.id().value(),
                                        claim.source().name(),
                                        claim.stock().name(),
                                        claim.polarity().name()));
        hash.add(state.commitment().isPresent());
        state.commitment()
                .ifPresent(
                        commitment -> {
                            var amounts = commitment.allocation().amounts();
                            hash.add(amounts.size());
                            amounts.entrySet().stream()
                                    .sorted(java.util.Map.Entry.comparingByKey())
                                    .forEach(
                                            e -> hash.add(e.getKey().name(), e.getValue().units()));
                        });
        var market = current.market();
        hash.add(market.sequence(), market.regime().name());
        market.quotes().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .forEach(
                        entry ->
                                hash.add(
                                        entry.getKey().name(),
                                        entry.getValue().indexTicks(),
                                        entry.getValue().lastReturnBps().isPresent(),
                                        entry.getValue().lastReturnBps().orElse(0)));
        hash.add(current.planningNews().isPresent());
        current.planningNews()
                .ifPresent(
                        view -> {
                            hash.add(view.investigations().size());
                            view.investigations()
                                    .forEach(
                                            report ->
                                                    hash.add(
                                                            report.article().claim().id().value(),
                                                            report.authentic()));
                        });
        hash.add(current.lastResult().isPresent());
        current.lastResult()
                .ifPresent(
                        receipt -> {
                            hash.add(
                                    receipt.key().ordinal(),
                                    receipt.invested().units(),
                                    receipt.returned().units(),
                                    receipt.walletBeforeLock().units(),
                                    receipt.walletAfterSettlement().units(),
                                    receipt.reward().units(),
                                    receipt.charmBonus().units(),
                                    receipt.stocks().size());
                            receipt.stocks()
                                    .forEach(
                                            stock ->
                                                    hash.add(
                                                            stock.stock().name(),
                                                            stock.move().beforeTicks(),
                                                            stock.move().afterTicks(),
                                                            stock.move().returnBps(),
                                                            stock.invested().units(),
                                                            stock.returned().units()));
                            hash.add(receipt.observations().observations().size());
                            receipt.observations()
                                    .observations()
                                    .forEach(
                                            report ->
                                                    hash.add(
                                                            report.article().claim().id().value(),
                                                            report.authentic()));
                        });
    }

    private static final class Fingerprint {
        private final MessageDigest digest;

        Fingerprint() {
            try {
                digest = MessageDigest.getInstance("SHA-256");
            } catch (NoSuchAlgorithmException unavailable) {
                throw new IllegalStateException("JDK is missing SHA-256", unavailable);
            }
        }

        void add(Object... scalars) {
            for (Object scalar : scalars) {
                String canonical =
                        switch (scalar) {
                            case String text -> text;
                            case Integer number -> Integer.toString(number);
                            case Long number -> Long.toString(number);
                            case Boolean flag -> flag ? "1" : "0";
                            default ->
                                    throw new IllegalArgumentException("Unsupported replay scalar");
                        };
                byte[] bytes = canonical.getBytes(StandardCharsets.UTF_8);
                digest.update(Integer.toString(bytes.length).getBytes(StandardCharsets.US_ASCII));
                digest.update((byte) ':');
                digest.update(bytes);
            }
        }

        String hex() {
            return HexFormat.of().formatHex(digest.digest());
        }
    }
}
