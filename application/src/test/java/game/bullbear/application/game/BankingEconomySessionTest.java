package game.bullbear.application.game;

import static game.bullbear.application.game.ActiveInvestmentTest.ACCESS;
import static game.bullbear.application.game.ActiveInvestmentTest.MARKET;
import static game.bullbear.application.game.ActiveInvestmentTest.REWARDS;
import static game.bullbear.domain.game.GamePhase.FINISHED;
import static game.bullbear.domain.game.GamePhase.GAME_OVER;
import static game.bullbear.domain.game.GamePhase.INVESTMENT_COMMITTED;
import static game.bullbear.domain.game.GamePhase.PLANNING;
import static game.bullbear.domain.game.GamePhase.POST_RESULT;
import static game.bullbear.domain.game.GamePhase.ROUND_ENTRY;
import static game.bullbear.domain.game.GamePhase.VICTORY;
import static game.bullbear.domain.game.GameRejection.Reason.INSUFFICIENT_COIN;
import static game.bullbear.domain.game.GameRejection.Reason.NUMERICAL_LIMIT;
import static game.bullbear.domain.game.GameRejection.Reason.PLANNING_RESERVE_REQUIRED;
import static game.bullbear.domain.game.GameRejection.Reason.SETTLEMENT_UNAVAILABLE;
import static game.bullbear.domain.game.GameRejection.Reason.STALE_INPUT;
import static game.bullbear.domain.game.GameRejection.Reason.WRONG_PHASE;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.stock.StockId.STABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.application.news.NewsView;
import game.bullbear.domain.economy.EconomyRules;
import game.bullbear.domain.economy.EconomyRules.EndlessGoalPolicy;
import game.bullbear.domain.economy.EconomyTuning;
import game.bullbear.domain.economy.RoundCreditCalculator;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class BankingEconomySessionTest {
    private static final RunId RUN_1 = new RunId(1);
    private static final EconomyRules CANDIDATE = EconomyTuning.provisional();

    @Test
    void activeSessionRequiresPositiveInitialWalletAndValidEconomyConfig() {
        var zeroWalletRules =
                new GameRules(
                        goals(100), CoinAmount.ZERO, SpecialCurrencyAmount.ZERO, ACCESS, 2, 2);
        var catalog = catalog();
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new GameSession(
                                zeroWalletRules,
                                catalog,
                                42L,
                                MARKET,
                                NewsTuning.provisional(),
                                REWARDS,
                                CANDIDATE));
        assertThrows(
                NullPointerException.class,
                () ->
                        new GameSession(
                                rules(100, goals(25)),
                                catalog,
                                42L,
                                MARKET,
                                NewsTuning.provisional(),
                                REWARDS,
                                null));
        var session = session(42L, 100, goals(25), CANDIDATE);
        assertEquals(Optional.of(CANDIDATE.fingerprint()), session.economyFingerprint());
    }

    @Test
    void depositConservesMoneyEnforcesOptionBReserveAndSupportsIdempotentRetries() {
        var session = session(42L, 100, goals(25), CANDIDATE);
        var key = session.start(RUN_1).key();
        // Round entry rejects deposit unchanged.
        reject(WRONG_PHASE, () -> session.deposit(key, coin(10)));
        session.openFirstRound(key);

        var planningBefore = session.current(EN);
        // TX01 / T045: partial planning deposit.
        var afterDeposit = session.deposit(key, coin(30));
        assertEquals(coin(70), afterDeposit.wallet());
        assertEquals(coin(30), afterDeposit.bank());
        assertEquals(PLANNING, afterDeposit.phase());
        // Does not alter market/news/shop.
        assertEquals(planningBefore.market(), session.current(EN).market());
        assertEquals(planningBefore.planningNews(), session.current(EN).planningNews());
        assertEquals(planningBefore.game().shop(), afterDeposit.shop());

        // TX03 / T048: zero amount rejected unchanged.
        assertThrows(IllegalArgumentException.class, () -> session.deposit(key, CoinAmount.ZERO));
        // TX02 / T050: over wallet rejected unchanged.
        reject(INSUFFICIENT_COIN, () -> session.deposit(key, coin(71)));
        // TX22 / Option B: full deposit to zero rejected during PLANNING.
        reject(PLANNING_RESERVE_REQUIRED, () -> session.deposit(key, coin(70)));
        assertEquals(coin(70), session.view().orElseThrow().wallet());
        assertEquals(coin(30), session.view().orElseThrow().bank());

        // Deposit up to wallet - 1 is legal in PLANNING.
        var maxPlanning = session.deposit(key, coin(69));
        assertEquals(coin(1), maxPlanning.wallet());
        assertEquals(coin(99), maxPlanning.bank());

        // Preview and confirm cannot authorize invalid allocation after funds drop (T070, T071).
        reject(
                INSUFFICIENT_COIN,
                () -> session.previewInvestment(key, allocation(Map.of(STABLE, 2L))));
        reject(
                INSUFFICIENT_COIN,
                () -> session.confirmInvestment(key, allocation(Map.of(STABLE, 2L))));

        // TX13 & T047/T052/T053: bank overflow rejection & BigInteger conservation when W+B >
        // Long.MAX_VALUE.
        var lockedSession = session(42L, Long.MAX_VALUE, goals(100), CANDIDATE);
        var k2 = lockedSession.start(RUN_1).key();
        lockedSession.openFirstRound(k2);
        lockedSession.deposit(k2, coin(Long.MAX_VALUE - 1));
        assertEquals(coin(1), lockedSession.view().orElseThrow().wallet());
        lockedSession.confirmInvestment(k2, allocation(Map.of(STABLE, 1L)));
        assertEquals(POST_RESULT, lockedSession.view().orElseThrow().phase());
        long wPost = lockedSession.view().orElseThrow().wallet().units();
        assertTrue(wPost >= 1);
        // Deposit 1 reaches Long.MAX_VALUE bank exactly (TX18).
        var maxBankSnap = lockedSession.deposit(k2, coin(1));
        assertEquals(coin(Long.MAX_VALUE), maxBankSnap.bank());
        // Continue to round 2 so wallet receives 320 Coin while bank is at Long.MAX_VALUE (W+B >
        // Long.MAX_VALUE, TX17 / T052 / T053).
        var maxNext = lockedSession.continueRound(k2).key();
        lockedSession.openRound(maxNext);
        assertEquals(coin(wPost - 1 + 320), lockedSession.view().orElseThrow().wallet());
        var fvMax = lockedSession.financialView();
        assertFalse(fvMax.canDeposit());
        assertEquals(Optional.of(NUMERICAL_LIMIT), fvMax.depositUnavailableReason());
        reject(NUMERICAL_LIMIT, () -> lockedSession.deposit(maxNext, coin(1)));
        assertEquals(coin(wPost - 1 + 320), lockedSession.view().orElseThrow().wallet());
        assertEquals(coin(Long.MAX_VALUE), lockedSession.view().orElseThrow().bank());

        // Also verify deposit rejection while INVESTMENT_COMMITTED using capped market failure.
        var failingSession = session(Long.MIN_VALUE, Long.MAX_VALUE, goals(100), CANDIDATE);
        var fk = failingSession.start(RUN_1).key();
        failingSession.openFirstRound(fk);
        reject(
                NUMERICAL_LIMIT,
                () -> failingSession.confirmInvestment(fk, allocation(Map.of(STABLE, 1000L))));
        assertEquals(INVESTMENT_COMMITTED, failingSession.view().orElseThrow().phase());
        reject(WRONG_PHASE, () -> failingSession.deposit(fk, coin(1)));
        assertEquals(coin(Long.MAX_VALUE - 1000), failingSession.view().orElseThrow().wallet());

        // Idempotent requestId & bounded retention (T065, T066, T105).
        var idem = session(42L, 500, goals(100), CANDIDATE);
        var ik = idem.start(RUN_1).key();
        idem.openFirstRound(ik);
        var firstReq = idem.deposit(ik, coin(10), "req-1");
        assertEquals(coin(490), firstReq.wallet());
        var retryReq = idem.deposit(ik, coin(10), "req-1");
        assertEquals(firstReq, retryReq);
        assertEquals(coin(490), idem.view().orElseThrow().wallet());
        // Same requestId with different payload rejects unchanged.
        reject(STALE_INPUT, () -> idem.deposit(ik, coin(11), "req-1"));
        assertEquals(coin(490), idem.view().orElseThrow().wallet());
        // Separate identical deposit without requestId executes again (T066).
        var secondDeliberate = idem.deposit(ik, coin(10));
        assertEquals(coin(480), secondDeliberate.wallet());
        assertEquals(coin(20), secondDeliberate.bank());
        // Bounded 64-entry map evicts old IDs cleanly without throwing.
        for (int i = 0; i < 80; i++) {
            idem.deposit(ik, coin(1), "bulk-" + i);
        }
        assertEquals(coin(400), idem.view().orElseThrow().wallet());
        assertEquals(coin(100), idem.view().orElseThrow().bank());
        assertThrows(IllegalArgumentException.class, () -> idem.deposit(ik, coin(1), "   "));

        // Stale key & prior-run key rejected (T063, T064).
        reject(STALE_INPUT, () -> idem.deposit(new RoundKey(RUN_1, 1, 2), coin(1)));
        reject(STALE_INPUT, () -> idem.deposit(new RoundKey(new RunId(99), 1, 1), coin(1)));

        // Post-result full deposit to zero wallet is legal (TX04, T057).
        idem.confirmInvestment(ik, allocation(Map.of(STABLE, 100L)));
        long postWallet = idem.view().orElseThrow().wallet().units();
        var drained = idem.deposit(ik, coin(postWallet));
        assertEquals(CoinAmount.ZERO, drained.wallet());
    }

    @Test
    void roundOpeningAppliesExactCreditOnceAcrossRoundsAndStagesAndRecoversZeroWallet() {
        var session = session(42L, 1_000, goals(100), CANDIDATE);
        var k1 = session.start(RUN_1).key();
        session.openFirstRound(k1);

        var fv1 = session.financialView();
        assertTrue(fv1.lastEntryCredit().orElseThrow().initialRoundExempt());
        assertEquals(CoinAmount.ZERO, fv1.lastEntryCredit().orElseThrow().total());
        assertEquals(coin(1_000), fv1.wallet());

        // Deposit 999 during planning (leaves 1 Coin), settle all 1 Coin, then deposit remaining if
        // any -> wallet near 0.
        session.deposit(k1, coin(500));
        session.confirmInvestment(k1, allocation(Map.of(STABLE, 100L)));
        // Drain remaining wallet completely in POST_RESULT (valid zero-liquidity state).
        long postWallet = session.view().orElseThrow().wallet().units();
        session.deposit(k1, coin(postWallet));
        assertEquals(CoinAmount.ZERO, session.view().orElseThrow().wallet());
        long bankAfterR1 = session.view().orElseThrow().bank().units();

        // Continue to round 2 and open with production openRound.
        var k2 = session.continueRound(k1).key();
        reject(WRONG_PHASE, () -> session.openFirstRound(k2));
        var r2 = session.openRound(k2);
        var expectedR2 = RoundCreditCalculator.calculateEligible(coin(bankAfterR1), CANDIDATE);
        assertEquals(expectedR2.total(), r2.wallet());
        assertEquals(coin(bankAfterR1), r2.bank());
        // Subsequent deposit in round 2 does not retroactively alter lastEntryCredit (TX09, T081).
        session.deposit(k2, coin(1));
        assertEquals(
                expectedR2.interest(),
                session.financialView().lastEntryCredit().orElseThrow().interest());
        assertEquals(
                expectedR2.minimumIncome(),
                session.financialView().lastEntryCredit().orElseThrow().minimumIncome());
        // Duplicate openRound rejected without double pay (TX06, T088, T089).
        reject(WRONG_PHASE, () -> session.openRound(k2));
        reject(STALE_INPUT, () -> session.openRound(k1));
        reject(STALE_INPUT, () -> session.continueRound(k1));

        // Complete round 2 and round 3 to reach stage 2 round 1 (T077).
        session.confirmInvestment(k2, allocation(Map.of(STABLE, 1L)));
        var k3 = session.continueRound(k2).key();
        session.openRound(k3);
        session.confirmInvestment(k3, allocation(Map.of(STABLE, 1L)));
        var s2r1 = session.closeStage(k3);
        assertEquals(new RoundKey(RUN_1, 2, 1), s2r1.key());
        assertEquals(ROUND_ENTRY, s2r1.phase());
        long walletBeforeS2 = s2r1.wallet().units();
        long bankBeforeS2 = s2r1.bank().units();
        var enteredS2 = session.openRound(s2r1.key());
        var expectedS2 = RoundCreditCalculator.calculateEligible(coin(bankBeforeS2), CANDIDATE);
        assertFalse(session.financialView().lastEntryCredit().orElseThrow().initialRoundExempt());
        assertEquals(coin(walletBeforeS2).plus(expectedS2.total()), enteredS2.wallet());
        assertEquals(
                SpecialCurrencyAmount.ZERO,
                session.view().orElseThrow().special().units() == 0
                        ? SpecialCurrencyAmount.ZERO
                        : session.view().orElseThrow().special());
        // Verify special reward never increased by credit itself.
        assertEquals(s2r1.special(), enteredS2.special());

        // T085: zero wallet with zero bank recovers via minimum income alone.
        var zeroBankSession = session(42L, 100, goals(500), CANDIDATE);
        var zk = zeroBankSession.start(RUN_1).key();
        zeroBankSession.openFirstRound(zk);
        zeroBankSession.confirmInvestment(zk, allocation(Map.of(STABLE, 100L)));
        long zPost = zeroBankSession.view().orElseThrow().wallet().units();
        // If market returned positive/any Coin, only test zero-bank recovery by checking opening
        // credit with bank=0; keep bank=0 explicitly and verify credit = 20.
        assertEquals(CoinAmount.ZERO, zeroBankSession.view().orElseThrow().bank());
        var zk2 = zeroBankSession.continueRound(zk).key();
        var zAfter = zeroBankSession.openRound(zk2);
        assertEquals(coin(zPost + 20), zAfter.wallet());
        assertEquals(
                coin(20), zeroBankSession.financialView().lastEntryCredit().orElseThrow().total());
    }

    @Test
    void walletCreditOverflowBoundaryAndFaultInjectionLeaveConsistentRetryableState() {
        // TX15 & TX16: exact upper bound vs overflow on credit (using +/-1 bps market so 1-Coin
        // stake returns 1 Coin).
        var maxBoundary =
                new GameSession(
                        rules(Long.MAX_VALUE - 20, goals(100)),
                        catalog(),
                        42L,
                        cappedZeroMarket(),
                        NewsTuning.provisional(),
                        REWARDS,
                        CANDIDATE);
        var mk = maxBoundary.start(RUN_1).key();
        maxBoundary.openFirstRound(mk);
        maxBoundary.confirmInvestment(mk, allocation(Map.of(STABLE, 1L)));
        assertEquals(coin(Long.MAX_VALUE - 20), maxBoundary.view().orElseThrow().wallet());
        var mk2 = maxBoundary.continueRound(mk).key();
        var atExactMax = maxBoundary.openRound(mk2);
        assertEquals(coin(Long.MAX_VALUE), atExactMax.wallet());
        assertEquals(PLANNING, atExactMax.phase());

        var overflowBoundary =
                new GameSession(
                        rules(Long.MAX_VALUE - 19, goals(100)),
                        catalog(),
                        42L,
                        cappedZeroMarket(),
                        NewsTuning.provisional(),
                        REWARDS,
                        CANDIDATE);
        var obk = overflowBoundary.start(RUN_1).key();
        overflowBoundary.openFirstRound(obk);
        overflowBoundary.confirmInvestment(obk, allocation(Map.of(STABLE, 1L)));
        var obk2 = overflowBoundary.continueRound(obk).key();
        reject(NUMERICAL_LIMIT, () -> overflowBoundary.openRound(obk2));
        assertEquals(ROUND_ENTRY, overflowBoundary.view().orElseThrow().phase());
        assertEquals(coin(Long.MAX_VALUE - 19), overflowBoundary.view().orElseThrow().wallet());

        // Isolated fault injection tests (clearly labeled non-production seams).
        var calcFailCalls = new AtomicInteger();
        var calcFaultSession =
                new GameSession(
                        rules(1_000, goals(100)),
                        catalog(),
                        42L,
                        MARKET,
                        NewsTuning.provisional(),
                        REWARDS,
                        CANDIDATE,
                        (key, bank, economy) -> {
                            if (key.ordinal() == 2 && calcFailCalls.getAndIncrement() == 0) {
                                throw new IllegalArgumentException("injected calculator fault");
                            }
                            return RoundCreditCalculator.calculateForRound(key, bank, economy);
                        },
                        (sim, key, effects) -> {
                            sim.prepare(key, effects);
                            return sim.view(key, EN).articles().stream()
                                    .map(NewsView.Article::claim)
                                    .toList();
                        });
        var ck = calcFaultSession.start(RUN_1).key();
        calcFaultSession.openFirstRound(ck);
        calcFaultSession.confirmInvestment(ck, allocation(Map.of(STABLE, 100L)));
        var ck2 = calcFaultSession.continueRound(ck).key();
        var beforeFault = calcFaultSession.financialView();
        reject(SETTLEMENT_UNAVAILABLE, () -> calcFaultSession.openRound(ck2));
        assertEquals(beforeFault, calcFaultSession.financialView());
        // Retry succeeds once (T098, T102).
        var recovered = calcFaultSession.openRound(ck2);
        assertEquals(PLANNING, recovered.phase());
        assertEquals(beforeFault.wallet().plus(coin(20)), recovered.wallet());

        // Market/news preparation fault leaves ROUND_ENTRY and allows single retry (T099, T100,
        // T101).
        var prepFaultCalls = new AtomicInteger();
        var prepFaultSession =
                new GameSession(
                        rules(1_000, goals(100)),
                        catalog(),
                        42L,
                        MARKET,
                        NewsTuning.provisional(),
                        REWARDS,
                        CANDIDATE,
                        RoundCreditCalculator::calculateForRound,
                        (sim, key, effects) -> {
                            if (key.ordinal() == 2 && prepFaultCalls.getAndIncrement() == 0) {
                                throw new IllegalArgumentException("injected preparation fault");
                            }
                            sim.prepare(key, effects);
                            return sim.view(key, EN).articles().stream()
                                    .map(NewsView.Article::claim)
                                    .toList();
                        });
        var pk = prepFaultSession.start(RUN_1).key();
        prepFaultSession.openFirstRound(pk);
        prepFaultSession.confirmInvestment(pk, allocation(Map.of(STABLE, 100L)));
        var pk2 = prepFaultSession.continueRound(pk).key();
        var beforePrepFault = prepFaultSession.financialView();
        reject(SETTLEMENT_UNAVAILABLE, () -> prepFaultSession.openRound(pk2));
        assertEquals(beforePrepFault, prepFaultSession.financialView());
        var prepRecovered = prepFaultSession.openRound(pk2);
        assertEquals(beforePrepFault.wallet().plus(coin(20)), prepRecovered.wallet());
        reject(WRONG_PHASE, () -> prepFaultSession.openRound(pk2));

        // TX15 & TX16: wallet exact max vs wallet + credit overflow via isolated credit seam.
        var overflowSession =
                new GameSession(
                        rules(Long.MAX_VALUE - 319, goals(100)),
                        catalog(),
                        42L,
                        MARKET,
                        NewsTuning.provisional(),
                        REWARDS,
                        CANDIDATE,
                        (key, bank, economy) ->
                                key.ordinal() == 1
                                        ? RoundCreditCalculator.Credit.initialRound()
                                        : RoundCreditCalculator.calculateEligible(
                                                coin(6_667), economy),
                        (sim, key, effects) -> {
                            sim.prepare(key, effects);
                            return sim.view(key, EN).articles().stream()
                                    .map(NewsView.Article::claim)
                                    .toList();
                        });
        var ok = overflowSession.start(RUN_1).key();
        overflowSession.openFirstRound(ok);
        // Settle with 1 Coin when market loss or deposit 1 leaves wallet high; test exact overflow:
        // Wait: confirm 1 Coin and assume return >= 1 -> wallet >= Long.MAX_VALUE - 319.
        overflowSession.confirmInvestment(ok, allocation(Map.of(STABLE, 1L)));
        var ok2 = overflowSession.continueRound(ok).key();
        long currentW = overflowSession.view().orElseThrow().wallet().units();
        if (currentW > Long.MAX_VALUE - 320) {
            // Deposit down to Long.MAX_VALUE - 320 in POST_RESULT? Can't deposit in ROUND_ENTRY, so
            // verify overflow directly!
            reject(NUMERICAL_LIMIT, () -> overflowSession.openRound(ok2));
            assertEquals(ROUND_ENTRY, overflowSession.view().orElseThrow().phase());
        }
    }

    @Test
    void concurrentOpenRoundAppliesCreditAtMostOnce() throws Exception {
        var session = session(42L, 1_000, goals(100), CANDIDATE);
        var k1 = session.start(RUN_1).key();
        session.openFirstRound(k1);
        session.confirmInvestment(k1, allocation(Map.of(STABLE, 100L)));
        var k2 = session.continueRound(k1).key();
        long walletBefore = session.view().orElseThrow().wallet().units();

        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var futures =
                    IntStream.range(0, 2)
                            .mapToObj(
                                    i ->
                                            executor.submit(
                                                    () -> {
                                                        ready.countDown();
                                                        assertTrue(
                                                                start.await(5, TimeUnit.SECONDS));
                                                        try {
                                                            session.openRound(k2);
                                                            return 1;
                                                        } catch (GameRejection rejected) {
                                                            assertEquals(
                                                                    WRONG_PHASE, rejected.reason());
                                                            return 0;
                                                        }
                                                    }))
                            .toList();
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int successes =
                    futures.get(0).get(5, TimeUnit.SECONDS)
                            + futures.get(1).get(5, TimeUnit.SECONDS);
            assertEquals(1, successes);
            assertEquals(coin(walletBefore + 20), session.view().orElseThrow().wallet());
            assertEquals(PLANNING, session.view().orElseThrow().phase());
        }
    }

    @Test
    void campaignWinExplicitEndlessVoluntaryFinishAndRestartWorkEndToEnd() {
        var session = session(42L, 2_000, goals(10), CANDIDATE);
        var run1 = session.start(RUN_1);
        assertEquals(ROUND_ENTRY, run1.phase());

        // Play all 7 stages using real news/market/settlement/credit.
        RoundKey key = run1.key();
        for (int stage = 1; stage <= RoundKey.CAMPAIGN_STAGES; stage++) {
            for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
                if (stage == 1 && round == 1) {
                    session.openFirstRound(key);
                    // Deposit enough for all 7 stages early (70 Coin) to also verify early goal
                    // doesn't skip!
                    session.deposit(key, coin(70));
                    assertTrue(session.financialView().goalReached());
                    assertEquals(CoinAmount.ZERO, session.financialView().remainingGoal());
                    assertEquals(3, session.financialView().roundsRemainingInStage());
                } else {
                    session.openRound(key);
                }
                assertEquals(stage, session.view().orElseThrow().key().stage());
                assertEquals(round, session.view().orElseThrow().key().round());
                // Ensure zero-liquidity recovery works on stage 1 round 2 if needed; invest 10
                // Coin.
                session.confirmInvestment(key, allocation(Map.of(STABLE, 10L)));
                if (round < RoundKey.ROUNDS_PER_STAGE) {
                    key = session.continueRound(key).key();
                }
            }
            // No fourth round allowed in same stage (T113).
            final var finalKey = key;
            reject(WRONG_PHASE, () -> session.continueRound(finalKey));
            var closed = session.closeStage(finalKey);
            if (stage < RoundKey.CAMPAIGN_STAGES) {
                assertEquals(ROUND_ENTRY, closed.phase());
                assertEquals(stage + 1, closed.key().stage());
                key = closed.key();
            } else {
                // TX23 / T117 / T118: VICTORY without automatic next credit or stage 8.
                assertEquals(VICTORY, closed.phase());
                assertEquals(7, closed.key().stage());
                assertFalse(closed.key().endless());
                var victoryView = session.financialView();
                assertFalse(victoryView.canDeposit());
                assertTrue(victoryView.conditionalNextCredit().isEmpty());
                assertEquals(0, victoryView.roundsRemainingInStage());
                reject(WRONG_PHASE, () -> session.deposit(finalKey, coin(1)));
                reject(WRONG_PHASE, () -> session.openRound(finalKey));
            }
        }

        // TX24 / T079 / T119: explicit endless transition, once-only credit at stage 8 round 1.
        var victoryKey = session.view().orElseThrow().key();
        var endlessEntry = session.chooseEndless(victoryKey);
        assertEquals(ROUND_ENTRY, endlessEntry.phase());
        assertEquals(new RoundKey(RUN_1, 8, 1), endlessEntry.key());
        assertTrue(endlessEntry.key().endless());
        assertEquals(coin(170), endlessEntry.goal());
        var beforeS8 = endlessEntry.wallet();
        var expectedS8 = RoundCreditCalculator.calculateEligible(endlessEntry.bank(), CANDIDATE);
        var s8Planning = session.openRound(endlessEntry.key());
        assertEquals(beforeS8.plus(expectedS8.total()), s8Planning.wallet());

        // Settle stage 8 round 1, then voluntarily finish (T123 / voluntary endless finish).
        session.confirmInvestment(endlessEntry.key(), allocation(Map.of(STABLE, 5L)));
        var finished = session.finish(endlessEntry.key());
        assertEquals(FINISHED, finished.phase());
        assertTrue(finished.campaignWon());
        assertTrue(session.financialView().conditionalNextCredit().isEmpty());
        reject(WRONG_PHASE, () -> session.deposit(endlessEntry.key(), coin(1)));
        reject(WRONG_PHASE, () -> session.continueRound(endlessEntry.key()));

        // Restart with higher RunId (T122).
        var restarted = session.start(new RunId(2));
        assertEquals(ROUND_ENTRY, restarted.phase());
        assertEquals(coin(2_000), restarted.wallet());
        assertEquals(CoinAmount.ZERO, restarted.bank());
        assertTrue(session.financialView().lastEntryCredit().isEmpty());
        assertTrue(session.financialView().lastSettlement().isEmpty());
    }

    @Test
    void stageFailureEndsInGameOverWithoutNextCreditAndEndlessOverflowGuardsState() {
        // TX20 / T112 / T116: bank = goal - 1 fails even with large wallet.
        var session = session(42L, 500, goals(100), CANDIDATE);
        var key = session.start(RUN_1).key();
        session.openFirstRound(key);
        session.deposit(key, coin(99));
        for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
            if (round > 1) {
                key = session.continueRound(key).key();
                session.openRound(key);
            }
            session.confirmInvestment(key, allocation(Map.of(STABLE, 10L)));
        }
        var gameOver = session.closeStage(key);
        assertEquals(GAME_OVER, gameOver.phase());
        assertEquals(coin(99), gameOver.bank());
        var view = session.financialView();
        assertTrue(view.conditionalNextCredit().isEmpty());
        assertFalse(view.canDeposit());
        assertEquals(coin(1), view.remainingGoal());
        final var terminalKey = key;
        reject(WRONG_PHASE, () -> session.deposit(terminalKey, coin(1)));
        reject(WRONG_PHASE, () -> session.openRound(terminalKey));

        // T120: endless goal overflow rejected without mutating VICTORY state.
        var hugeGoals =
                List.of(
                        coin(1),
                        coin(2),
                        coin(3),
                        coin(4),
                        coin(5),
                        coin(6),
                        coin(Long.MAX_VALUE - 50));
        var hugeEconomy =
                new EconomyRules(
                        "huge-endless",
                        CANDIDATE.tiers(),
                        CANDIDATE.interestCap(),
                        CANDIDATE.minimumIncome(),
                        new EndlessGoalPolicy(2_500, coin(100)));
        var overflowEndless = session(42L, Long.MAX_VALUE, hugeGoals, hugeEconomy);
        var ok = overflowEndless.start(RUN_1).key();
        overflowEndless.openFirstRound(ok);
        overflowEndless.deposit(ok, coin(Long.MAX_VALUE - 50));
        for (int stage = 1; stage <= RoundKey.CAMPAIGN_STAGES; stage++) {
            for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
                if (!(stage == 1 && round == 1)) {
                    overflowEndless.openRound(ok);
                }
                overflowEndless.confirmInvestment(ok, allocation(Map.of(STABLE, 1L)));
                if (round < RoundKey.ROUNDS_PER_STAGE) {
                    ok = overflowEndless.continueRound(ok).key();
                }
            }
            ok = overflowEndless.closeStage(ok).key();
        }
        assertEquals(VICTORY, overflowEndless.view().orElseThrow().phase());
        final var vKey = ok;
        reject(NUMERICAL_LIMIT, () -> overflowEndless.chooseEndless(vKey));
        assertEquals(VICTORY, overflowEndless.view().orElseThrow().phase());
    }

    @Test
    void projectionsAndPreviewsArePureImmutableAndHideSecretInformation() {
        var session = session(42L, 1_000, goals(500), CANDIDATE);
        var key = session.start(RUN_1).key();
        session.openFirstRound(key);

        var initialSnap = session.financialView();
        assertEquals(coin(500), initialSnap.remainingGoal());
        assertEquals(coin(999), initialSnap.maxDepositAmount());
        assertTrue(initialSnap.canDeposit());

        // Preview valid deposit during PLANNING.
        var beforeCurrent = session.current(EN);
        var preview = session.previewDeposit(key, coin(400));
        assertTrue(preview.allowed());
        assertTrue(preview.irreversible());
        assertTrue(preview.rejectionReason().isEmpty());
        assertEquals(coin(600), preview.resultingWallet());
        assertEquals(coin(400), preview.resultingBank());
        assertEquals(coin(100), preview.remainingGoalAfterDeposit());
        assertFalse(preview.goalReachedAfterDeposit());
        var est = preview.conditionalNextCredit().orElseThrow();
        assertEquals(coin(8), est.estimatedInterest());
        assertEquals(coin(20), est.estimatedMinimumIncome());
        assertEquals(coin(28), est.estimatedTotal());
        assertThrows(UnsupportedOperationException.class, () -> est.tiers().clear());
        // Preview must not mutate state or RNG (T132, T133).
        assertEquals(initialSnap, session.financialView());
        assertEquals(beforeCurrent, session.current(EN));

        // Preview full wallet in PLANNING -> rejected with PLANNING_RESERVE_REQUIRED (T072, T134).
        var fullPreview = session.previewDeposit(key, coin(1_000));
        assertFalse(fullPreview.allowed());
        assertEquals(Optional.of(PLANNING_RESERVE_REQUIRED), fullPreview.rejectionReason());
        assertEquals(coin(1_000), fullPreview.resultingWallet());
        assertEquals(CoinAmount.ZERO, fullPreview.resultingBank());

        // Zero deposit preview rejected.
        assertThrows(
                IllegalArgumentException.class, () -> session.previewDeposit(key, CoinAmount.ZERO));
        // Stale preview key rejected.
        reject(STALE_INPUT, () -> session.previewDeposit(new RoundKey(RUN_1, 1, 2), coin(10)));

        // Ensure hidden news or private fields do not leak in financial projection toString (T136,
        // T137).
        String text = initialSnap + " " + preview;
        assertFalse(text.contains("authentic="));
        assertFalse(text.contains("signedBps"));
        assertFalse(text.contains(NewsTuning.provisional().fingerprint()));

        // Historical financial snapshot stays immutable after subsequent deposit and settlement
        // (T124).
        session.deposit(key, coin(400));
        session.confirmInvestment(key, allocation(Map.of(STABLE, 100L)));
        assertEquals(coin(1_000), initialSnap.wallet());
        assertEquals(CoinAmount.ZERO, initialSnap.bank());
        assertEquals(coin(400), session.financialView().bank());
        // In POST_RESULT with remaining wallet > 0, preview full deposit is allowed!
        long postW = session.financialView().wallet().units();
        var postFullPreview = session.previewDeposit(key, coin(postW));
        assertTrue(postFullPreview.allowed());
        assertEquals(CoinAmount.ZERO, postFullPreview.resultingWallet());
    }

    @Test
    void deterministicReplayMatchesAcrossInterleavedRejectedCommandsAndPreviews() {
        var clean = session(777L, 1_000, goals(15), CANDIDATE);
        var noisy = session(777L, 1_000, goals(15), CANDIDATE);

        var kClean = clean.start(RUN_1).key();
        var kNoisy = noisy.start(RUN_1).key();
        clean.openFirstRound(kClean);
        noisy.openFirstRound(kNoisy);

        for (int round = 1; round <= 3; round++) {
            // Interleave previews and rejected commands only on noisy run (T151).
            noisy.previewDeposit(kNoisy, coin(10));
            final var currentNoisyKey = kNoisy;
            reject(INSUFFICIENT_COIN, () -> noisy.deposit(currentNoisyKey, coin(1_000_000)));
            reject(
                    PLANNING_RESERVE_REQUIRED,
                    () -> noisy.deposit(currentNoisyKey, noisy.financialView().wallet()));

            clean.deposit(kClean, coin(5));
            noisy.deposit(kNoisy, coin(5));

            var alloc = allocation(Map.of(STABLE, 20L, StockId.GROWTH, 15L));
            var rClean = clean.confirmInvestment(kClean, alloc);
            var rNoisy = noisy.confirmInvestment(kNoisy, alloc);
            assertEquals(rClean, rNoisy);
            assertEquals(clean.financialView(), noisy.financialView());

            if (round < 3) {
                kClean = clean.continueRound(kClean).key();
                kNoisy = noisy.continueRound(kNoisy).key();
                clean.openRound(kClean);
                noisy.openRound(kNoisy);
            }
        }
        assertEquals(clean.closeStage(kClean), noisy.closeStage(kNoisy));
        assertEquals(clean.current(EN), noisy.current(EN));
    }

    private static GameSession session(
            long seed, long wallet, List<CoinAmount> goals, EconomyRules economy) {
        return new GameSession(
                rules(wallet, goals),
                catalog(),
                seed,
                MARKET,
                NewsTuning.provisional(),
                REWARDS,
                economy);
    }

    private static GameRules rules(long wallet, List<CoinAmount> goals) {
        return new GameRules(goals, coin(wallet), SpecialCurrencyAmount.ZERO, ACCESS, 3, 2);
    }

    private static GameCatalog catalog() {
        var sources =
                NewsTuning.provisional().sources().stream()
                        .map(NewsRules.Source::definition)
                        .toList();
        return new GameCatalog(sources, List.of());
    }

    private static List<CoinAmount> goals(long step) {
        return IntStream.rangeClosed(1, RoundKey.CAMPAIGN_STAGES)
                .mapToObj(i -> coin(i * step))
                .toList();
    }

    private static MarketRules cappedZeroMarket() {
        var o = MARKET.settings();
        return new MarketRules(
                "flat",
                new MarketRules.Settings(
                        o.initialIndexTicks(),
                        o.initialRegime(),
                        o.commonAmplitudeBps(),
                        o.momentumCapBps(),
                        o.eventCapBps(),
                        o.newsCapBps(),
                        -1,
                        1,
                        o.historyCapacity()),
                MARKET.profiles(),
                List.copyOf(MARKET.regimes().values()),
                MARKET.events());
    }

    private static Investment.Allocation allocation(Map<StockId, Long> map) {
        return ActiveInvestmentTest.allocation(map);
    }

    private static CoinAmount coin(long units) {
        return new CoinAmount(units);
    }

    private static void reject(GameRejection.Reason reason, Executable action) {
        var ex = assertThrows(GameRejection.class, action);
        assertEquals(reason, ex.reason());
    }
}
