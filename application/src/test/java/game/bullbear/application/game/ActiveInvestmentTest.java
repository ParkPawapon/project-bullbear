package game.bullbear.application.game;

import static game.bullbear.domain.game.GameRejection.Reason.INSUFFICIENT_COIN;
import static game.bullbear.domain.game.GameRejection.Reason.INVALID_ALLOCATION;
import static game.bullbear.domain.game.GameRejection.Reason.NUMERICAL_LIMIT;
import static game.bullbear.domain.game.GameRejection.Reason.STALE_INPUT;
import static game.bullbear.domain.game.GameRejection.Reason.WRONG_PHASE;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.news.HeadlineCatalog.Language.TH;
import static game.bullbear.domain.news.NewsSourceId.A;
import static game.bullbear.domain.news.NewsSourceId.B;
import static game.bullbear.domain.news.NewsSourceId.C;
import static game.bullbear.domain.stock.StockId.GROWTH;
import static game.bullbear.domain.stock.StockId.STABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.application.market.MarketRandom;
import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.charm.CharmCategory;
import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.NewsEngine;
import game.bullbear.domain.news.NewsSourceId;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class ActiveInvestmentTest {
    static final RunId RUN = new RunId(1);
    static final Set<NewsSourceId> ACCESS = Set.of(A, B, C);
    static final MarketRules MARKET = MarketTuning.provisional();
    static final PortfolioPayout.RewardPolicy REWARDS = PortfolioPayout.RewardPolicy.provisional();

    @Test
    void realFrozenHiddenNewsAffectsSettlementButDoesNotAppearInPublicReadModels() {
        long seed = 42;
        var session = configured(seed, 1000, 0, ACCESS, MARKET, true);
        var key = open(session);
        var before = session.current(EN);
        var engine = new MarketEngine(MARKET);
        var context = engine.prepare(engine.initial(RUN), key, new MarketRandom(seed, MARKET));
        var newsRules = NewsTuning.provisional();
        var rng = new AddressedRandom("bullbear-news-rng-v1", seed, newsRules.fingerprint());
        var edition = new NewsEngine(newsRules).prepare(context, rng::draw);
        var hidden =
                edition.articles().stream()
                        .filter(a -> !ACCESS.contains(a.claim().source()))
                        .toList();
        assertFalse(hidden.isEmpty());
        assertTrue(before.newsHistory().editions().isEmpty());
        assertTrue(before.market().history().isEmpty());
        assertFalse(before.toString().contains("authentic="));
        var visibleImpacts =
                edition.impacts().stream()
                        .filter(
                                impact ->
                                        edition.articles().stream()
                                                .anyMatch(
                                                        a ->
                                                                a.cause().equals(impact.id())
                                                                        && ACCESS.contains(
                                                                                a.claim()
                                                                                        .source())))
                        .toList();
        var actualMoves = engine.resolve(context, edition.impacts()).proposedRound().moves();
        assertNotEquals(
                actualMoves, engine.resolve(context, visibleImpacts).proposedRound().moves());

        session.deposit(key, coin(20));
        var allocation = allocation(Map.of(STABLE, 125L, GROWTH, 75L));
        var result = session.confirmInvestment(key, allocation);
        var after = session.current(EN);
        assertEquals(actualMoves, after.market().history().getLast().moves());
        assertEquals(
                List.of(StockId.values()),
                result.stocks().stream().map(InvestmentView.StockResult::stock).toList());
        assertEquals(1, after.market().sequence());
        assertEquals(1, after.newsHistory().editions().size());
        assertEquals(1, after.game().shop().revision());
        assertEquals(coin(200), result.invested());
        assertEquals(coin(980), result.walletBeforeLock());
        assertEquals(coin(20), after.game().bank());
        long oracle =
                BigDecimal.valueOf(125)
                        .multiply(factor(actualMoves.get(STABLE).returnBps()))
                        .add(
                                BigDecimal.valueOf(75)
                                        .multiply(factor(actualMoves.get(GROWTH).returnBps())))
                        .setScale(0, RoundingMode.HALF_UP)
                        .longValueExact();
        assertEquals(oracle, result.returned().units());
        assertEquals(
                1000 + result.netProfit(),
                after.game().wallet().units() + after.game().bank().units());
        assertEquals(
                result.returned().units(),
                result.stocks().stream().mapToLong(leg -> leg.returned().units()).sum());
        assertEquals(
                result.netProfit(),
                result.stocks().stream().mapToLong(InvestmentView.StockResult::netProfit).sum());
        assertEquals(result.reward(), after.game().special());
        assertEquals(result.observations(), after.newsHistory().editions().getLast());
        assertFalse(result.observations().observations().isEmpty());
        for (var article : hidden) {
            assertFalse(before.toString().contains(article.claim().id().value()));
            assertFalse(after.toString().contains(article.claim().id().value()));
            assertFalse(after.toString().contains(article.headline().select(EN)));
        }
        assertFalse(after.toString().contains(newsRules.fingerprint()));
        assertFalse(after.toString().contains("signedBps"));
        assertThrows(UnsupportedOperationException.class, () -> result.stocks().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> result.observations().observations().clear());
        assertEquals(GamePhase.POST_RESULT, after.game().phase());
        assertTrue(after.planningNews().isEmpty());
        assertTrue(after.game().commitment().isEmpty());

        reject(WRONG_PHASE, () -> session.confirmInvestment(key, allocation));
        reject(WRONG_PHASE, () -> session.retrySettlement(key));
        assertEquals(after, session.current(EN));
        session.deposit(key, coin(1));
        assertSame(result, session.current(EN).lastResult().orElseThrow());
        assertEquals(coin(20), result.bank());
        assertEquals(coin(21), session.view().orElseThrow().bank());
    }

    @Test
    void draftExposureIsPureAndConfirmationRechecksSpendableCoin() {
        var session = configured(42, 100, 0, ACCESS, MARKET, false);
        var key = open(session);
        var initial = session.current(EN);
        var risk = session.previewInvestment(key, allocation(Map.of(STABLE, 75L, GROWTH, 25L)));
        assertEquals(coin(100), risk.invested());
        assertEquals(coin(0), risk.remainingWallet());
        assertEquals(10000, risk.walletUtilizationBps().orElseThrow());
        assertEquals(7500, risk.largestAllocationBps().orElseThrow());
        assertEquals(2, risk.selectedStocks());
        assertEquals(InvestmentView.Concentration.MODERATE, risk.concentration().orElseThrow());
        assertEquals(risk.invested(), risk.maximumPrincipalAtRisk());
        var fraction = session.previewInvestment(key, allocation(Map.of(STABLE, 76L, GROWTH, 24L)));
        assertEquals(
                InvestmentView.Concentration.CONCENTRATED, fraction.concentration().orElseThrow());
        var diversified =
                session.previewInvestment(
                        key, allocation(Map.of(STABLE, 1L, GROWTH, 1L, StockId.VOLATILE, 1L)));
        assertEquals(
                InvestmentView.Concentration.DISTRIBUTED,
                diversified.concentration().orElseThrow());
        assertEquals(3333, diversified.largestAllocationBps().orElseThrow());
        assertTrue(
                session.previewInvestment(key, allocation(Map.of()))
                        .largestAllocationBps()
                        .isEmpty());
        reject(
                INVALID_ALLOCATION,
                () -> session.confirmInvestment(key, allocation(Map.of(STABLE, 0L))));
        reject(
                STALE_INPUT,
                () ->
                        session.confirmInvestment(
                                new RoundKey(new RunId(2), 1, 1),
                                allocation(Map.of(STABLE, 100L))));
        assertEquals(initial, session.current(EN));
        session.deposit(key, coin(30));
        var deposit = session.current(EN);
        reject(
                INSUFFICIENT_COIN,
                () -> session.confirmInvestment(key, allocation(Map.of(STABLE, 100L))));
        reject(
                INSUFFICIENT_COIN,
                () -> session.previewInvestment(key, allocation(Map.of(STABLE, 100L))));
        assertEquals(deposit, session.current(EN));
        assertEquals(initial.planningNews(), deposit.planningNews());
        assertEquals(
                coin(0), session.previewInvestment(key, allocation(Map.of(STABLE, 70L))).goalGap());
        assertEquals(
                coin(70),
                session.confirmInvestment(key, allocation(Map.of(STABLE, 70L))).walletBeforeLock());
        assertEquals(0, session.current(EN).game().shop().revision());
    }

    @Test
    void sameSeedReplaysAcrossAllocationOrderVisibilityAndLanguage() {
        var left = configured(42, 1000, 0, ACCESS, MARKET, true);
        var right = configured(42, 1000, 0, ACCESS, MARKET, true);
        var restricted = configured(42, 1000, 0, Set.of(B, C, NewsSourceId.D), MARKET, true);
        var key = open(left);
        open(right);
        open(restricted);
        var plan = new LinkedHashMap<StockId, Long>();
        plan.put(STABLE, 100L);
        plan.put(GROWTH, 200L);
        assertNotEquals(left.current(EN).planningNews(), left.current(TH).planningNews());
        assertNotEquals(left.current(EN).planningNews(), restricted.current(EN).planningNews());
        var accepted = left.confirmInvestment(key, allocation(plan));
        assertEquals(accepted, right.confirmInvestment(key, allocation(plan.reversed())));
        assertEquals(left.current(EN), right.current(EN));
        var other = restricted.confirmInvestment(key, allocation(Map.of(GROWTH, 50L)));
        assertEquals(left.current(EN).market(), restricted.current(EN).market());
        assertNotEquals(accepted.invested(), other.invested());
        assertNotEquals(accepted.observations(), other.observations());
        var result = left.current(EN).lastResult().orElseThrow();
        assertThrows(NullPointerException.class, () -> left.current(null));
        assertSame(result, left.current(EN).lastResult().orElseThrow());
    }

    @Test
    void realMarketAndLedgerFailuresRetainTheSameCommitmentAndNoAcceptedChanges() {
        var original = MARKET.settings();
        var limited =
                market(
                        "lower-limit",
                        new MarketRules.Settings(
                                10_000,
                                original.initialRegime(),
                                original.commonAmplitudeBps(),
                                original.momentumCapBps(),
                                original.eventCapBps(),
                                original.newsCapBps(),
                                original.minReturnBps(),
                                original.maxReturnBps(),
                                original.historyCapacity()));
        expectFrozenFailure(configured(42, 1000, 0, ACCESS, limited, true), coin(100));
        // The Phase 04 golden vector for this seed has a +327 bps Stable return.
        expectFrozenFailure(
                configured(Long.MIN_VALUE, Long.MAX_VALUE, 0, ACCESS, MARKET, true), coin(1000));
        expectFrozenFailure(
                configured(Long.MIN_VALUE, Long.MAX_VALUE, 0, ACCESS, MARKET, true),
                coin(Long.MAX_VALUE));
        expectFrozenFailure(
                configured(Long.MIN_VALUE, 1000, Long.MAX_VALUE, ACCESS, MARKET, true), coin(1000));
    }

    @Test
    void effectiveCapsDriveMoneyAndFinalDepositPrecedesCampaignAssessment() {
        var original = MARKET.settings();
        var limited =
                market(
                        "investment-capped",
                        new MarketRules.Settings(
                                original.initialIndexTicks(),
                                original.initialRegime(),
                                original.commonAmplitudeBps(),
                                original.momentumCapBps(),
                                original.eventCapBps(),
                                original.newsCapBps(),
                                -40,
                                40,
                                original.historyCapacity()));
        var session = configured(42, 1000, 0, ACCESS, limited, true);
        var first = open(session);
        var key = first;
        session.deposit(first, coin(24));
        for (int ordinal = 1; ordinal <= 3; ordinal++) {
            if (ordinal > 1) {
                var entry = session.continueRound(key);
                key = entry.key();
                final var next = key;
                reject(WRONG_PHASE, () -> session.openFirstRound(next));
                session.enterRound(key, coin(3), coin(2));
                reject(
                        STALE_INPUT,
                        () -> session.confirmInvestment(first, allocation(Map.of(STABLE, 100L))));
            }
            var result = session.confirmInvestment(key, allocation(Map.of(STABLE, 700L)));
            assertEquals(ordinal, session.current(EN).market().sequence());
            assertEquals(ordinal, session.current(EN).game().shop().revision());
            assertEquals(GamePhase.POST_RESULT, session.view().orElseThrow().phase());
            assertTrue(
                    result.stocks().stream()
                            .allMatch(leg -> Math.abs(leg.move().returnBps()) <= 40));
            assertTrue(
                    result.stocks().stream()
                            .anyMatch(leg -> Math.abs(leg.move().returnBps()) == 40));
            assertEquals(
                    BigDecimal.valueOf(700)
                            .multiply(factor(result.stocks().getFirst().move().returnBps()))
                            .setScale(0, RoundingMode.HALF_UP)
                            .longValueExact(),
                    result.returned().units());
        }
        var finalKey = key;
        reject(WRONG_PHASE, () -> session.continueRound(finalKey));
        assertEquals(coin(24), session.view().orElseThrow().bank());
        session.deposit(finalKey, coin(1));
        var nextStage = session.closeCampaignStage(finalKey);
        assertEquals(new RoundKey(RUN, 2, 1), nextStage.key());
        assertEquals(GamePhase.ROUND_ENTRY, nextStage.phase());
        assertEquals(3, session.current(EN).market().sequence());
        session.enterRound(nextStage.key(), CoinAmount.ZERO, CoinAmount.ZERO);
        session.confirmInvestment(nextStage.key(), allocation(Map.of(STABLE, 200L)));
        assertEquals(4, session.current(EN).market().sequence());
    }

    @Test
    void concurrentConfirmationsCanPublishOnlyOneResult() throws Exception {
        var session = configured(42, 1000, 0, ACCESS, MARKET, true);
        var key = open(session);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var jobs =
                    IntStream.range(0, 2)
                            .mapToObj(
                                    i ->
                                            executor.submit(
                                                    () -> {
                                                        ready.countDown();
                                                        assertTrue(
                                                                start.await(5, TimeUnit.SECONDS));
                                                        try {
                                                            return session.confirmInvestment(
                                                                            key,
                                                                            allocation(
                                                                                    Map.of(
                                                                                            STABLE,
                                                                                            300L
                                                                                                    + i)))
                                                                    .invested()
                                                                    .units();
                                                        } catch (GameRejection rejection) {
                                                            assertEquals(
                                                                    WRONG_PHASE,
                                                                    rejection.reason());
                                                            return 0L;
                                                        }
                                                    }))
                            .toList();
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            long stake =
                    jobs.get(0).get(5, TimeUnit.SECONDS) + jobs.get(1).get(5, TimeUnit.SECONDS);
            var state = session.current(EN);
            assertTrue(stake == 300 || stake == 301);
            assertEquals(stake, state.lastResult().orElseThrow().invested().units());
            assertEquals(1, state.market().sequence());
            assertEquals(1, state.newsHistory().editions().size());
            assertEquals(1, state.game().shop().revision());
        }
    }

    static GameSession configured(
            long seed,
            long wallet,
            long special,
            Set<NewsSourceId> access,
            MarketRules market,
            boolean offers) {
        var rules =
                new GameRules(
                        IntStream.rangeClosed(1, RoundKey.CAMPAIGN_STAGES)
                                .mapToObj(i -> coin(i * 25L))
                                .toList(),
                        coin(wallet),
                        new SpecialCurrencyAmount(special),
                        access,
                        3,
                        2);
        var news = NewsTuning.provisional();
        var definitions = news.sources().stream().map(source -> source.definition()).toList();
        var charms =
                offers
                        ? Arrays.stream(CharmCategory.values())
                                .map(
                                        category ->
                                                new CharmDefinition(
                                                        new CharmDefinition.Id(category.name()),
                                                        category,
                                                        new SpecialCurrencyAmount(1)))
                                .toList()
                        : List.<CharmDefinition>of();
        return new GameSession(
                rules, new GameCatalog(definitions, charms), seed, market, news, REWARDS);
    }

    static RoundKey open(GameSession session) {
        var key = session.start(RUN).key();
        session.openFirstRound(key);
        return key;
    }

    static Investment.Allocation allocation(Map<StockId, Long> entries) {
        var amounts = new LinkedHashMap<StockId, CoinAmount>();
        entries.forEach((stock, stake) -> amounts.put(stock, coin(stake)));
        return new Investment.Allocation(amounts);
    }

    private static void expectFrozenFailure(GameSession session, CoinAmount stake) {
        var key = open(session);
        var before = session.current(EN);
        var input = new Investment.Allocation(Map.of(STABLE, stake));
        reject(NUMERICAL_LIMIT, () -> session.confirmInvestment(key, input));
        var locked = session.current(EN);
        assertEquals(GamePhase.INVESTMENT_COMMITTED, locked.game().phase());
        assertEquals(before.game().wallet().minus(stake), locked.game().wallet());
        assertEquals(
                new Investment.Commitment(key, input), locked.game().commitment().orElseThrow());
        assertEquals(before.game().bank(), locked.game().bank());
        assertEquals(before.game().special(), locked.game().special());
        assertEquals(before.game().shop(), locked.game().shop());
        assertEquals(before.market(), locked.market());
        assertEquals(before.planningNews(), locked.planningNews());
        assertEquals(before.newsHistory(), locked.newsHistory());
        assertEquals(before.lastResult(), locked.lastResult());
        reject(WRONG_PHASE, () -> session.deposit(key, coin(1)));
        reject(WRONG_PHASE, () -> session.confirmInvestment(key, allocation(Map.of(STABLE, 1L))));
        reject(NUMERICAL_LIMIT, () -> session.retrySettlement(key));
        assertEquals(locked, session.current(EN));
    }

    private static MarketRules market(String version, MarketRules.Settings settings) {
        return new MarketRules(
                version,
                settings,
                MARKET.profiles(),
                List.copyOf(MARKET.regimes().values()),
                MARKET.events());
    }

    private static BigDecimal factor(int bps) {
        return BigDecimal.ONE.add(BigDecimal.valueOf(bps, 4));
    }

    private static CoinAmount coin(long units) {
        return new CoinAmount(units);
    }

    private static void reject(GameRejection.Reason reason, Executable command) {
        var rejection = assertThrows(GameRejection.class, command);
        assertEquals(reason, rejection.reason());
        assertEquals(reason.name(), rejection.getMessage());
    }
}
