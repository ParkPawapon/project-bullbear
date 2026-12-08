package game.bullbear.application.game;

import static game.bullbear.application.game.ActiveInvestmentTest.ACCESS;
import static game.bullbear.application.game.ActiveInvestmentTest.MARKET;
import static game.bullbear.application.game.ActiveInvestmentTest.REWARDS;
import static game.bullbear.domain.charm.ShopItem.FACT_LENS;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.news.HeadlineCatalog.Language.TH;
import static game.bullbear.domain.stock.StockId.STABLE;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.news.NewsTuning;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class ProgressionSessionTest {
    private static final RunId RUN = new RunId(1);
    private static final List<CoinAmount> GOALS =
            LongStream.rangeClosed(1, 7).mapToObj(stage -> coin(stage * 10)).toList();
    private static final Investment.Allocation TINY =
            new Investment.Allocation(Map.of(STABLE, coin(1)));

    @Test
    void projectsTheExactNormalScheduleInBothLanguagesBeforeStart() {
        var session = session(77);
        assertTrue(session.progression(EN).isEmpty());
        var english = session.campaignStages(EN);
        var thai = session.campaignStages(TH);
        assertEquals(GOALS, english.stream().map(ProgressionView.Stage::bankGoal).toList());
        assertEquals(7, english.stream().map(ProgressionView.Stage::id).distinct().count());
        for (int i = 0; i < english.size(); i++) {
            var stage = english.get(i);
            assertEquals("campaign-" + (i + 1), stage.id());
            assertEquals("normal", stage.difficultyId());
            assertEquals(3, stage.rounds());
            assertEquals(stage.id(), thai.get(i).id());
            assertNotEquals(stage.title(), thai.get(i).title());
            assertNotEquals(stage.briefing(), thai.get(i).briefing());
        }
        assertThrows(UnsupportedOperationException.class, english::clear);
        var start = session.start(RUN);
        var view = session.progression(EN).orElseThrow();
        assertEquals(start.key(), view.key());
        assertEquals(english.getFirst(), view.stage());
        assertEquals(GOALS.getFirst(), view.goalGap());
        assertEquals(0, view.bestCompletedStage());
        assertTrue(view.summary().isEmpty());
    }

    @Test
    void playsAndReplaysTwentyOneAcceptedRoundsAndKeepsCampaignWinAfterEndlessFailure() {
        var first = playCampaign(77);
        var repeated = playCampaign(77);
        assertEquals(first.receipts(), repeated.receipts());
        assertEquals(first.session().progression(EN), repeated.session().progression(EN));
        var session = first.session();
        var victory = session.progression(EN).orElseThrow();
        var summary = victory.summary().orElseThrow();
        assertEquals(ProgressionView.Outcome.CAMPAIGN_VICTORY, summary.outcome());
        assertTrue(victory.campaignWon());
        assertEquals(7, victory.bestCompletedStage());
        assertEquals(21, summary.totals().acceptedRounds());
        assertEquals(
                21,
                summary.totals().profitableRounds()
                        + summary.totals().losingRounds()
                        + summary.totals().flatRounds());
        assertEquals(BigInteger.valueOf(21), summary.totals().investedCoin());
        assertEquals(
                first.receipts().stream().mapToLong(InvestmentView.Result::netProfit).sum(),
                summary.totals().netProfitCoin().longValueExact());
        assertEquals(
                1_000
                        + summary.totals().netProfitCoin().longValueExact()
                        + summary.totals().roundCreditCoin().longValueExact(),
                summary.wallet().units() + summary.bank().units());
        assertEquals(BigInteger.ONE, summary.totals().spentSpecial());
        assertEquals(
                10
                        + summary.totals().earnedSpecial().longValueExact()
                        - summary.totals().spentSpecial().longValueExact(),
                summary.special().units());

        var endless = session.chooseEndless(victory.key());
        assertEquals(8, endless.key().stage());
        var stageEight = session.progression(TH).orElseThrow();
        assertEquals("endless-8", stageEight.stage().id());
        assertTrue(stageEight.summary().isEmpty());
        assertTrue(stageEight.campaignWon());
        assertEquals(7, stageEight.bestCompletedStage());
        var terminal = settleWithoutDeposits(session, endless.key());
        assertEquals(GamePhase.GAME_OVER, terminal.phase());
        var aftermath = session.progression(EN).orElseThrow();
        assertTrue(aftermath.campaignWon());
        assertEquals(7, aftermath.bestCompletedStage());
        assertEquals(
                ProgressionView.Outcome.ENDLESS_GOAL_MISSED,
                aftermath.summary().orElseThrow().outcome());
        assertEquals(24, aftermath.summary().orElseThrow().totals().acceptedRounds());
    }

    @Test
    void distinguishesFailureFromVoluntaryFinishAndRejectsOldRunKeys() {
        var session = session(77);
        var failed = settleWithoutDeposits(session, session.start(RUN).key());
        var report = session.progression(EN).orElseThrow();
        assertEquals(
                ProgressionView.Outcome.CAMPAIGN_GOAL_MISSED,
                report.summary().orElseThrow().outcome());
        assertFalse(report.campaignWon());
        assertEquals(0, report.bestCompletedStage());

        var newRun = new RunId(2);
        var restart = session.start(newRun);
        assertEquals(newRun, restart.key().runId());
        assertEquals(1, restart.key().stage());
        assertTrue(session.progression(EN).orElseThrow().summary().isEmpty());
        assertThrows(GameRejection.class, () -> session.openRound(failed.key()));
        settleWithoutDeposits(session, restart.key());
        assertEquals(
                3,
                session.progression(EN)
                        .orElseThrow()
                        .summary()
                        .orElseThrow()
                        .totals()
                        .acceptedRounds());

        var won = playCampaign(77).session();
        won.finish(won.view().orElseThrow().key());
        assertEquals(ProgressionView.Outcome.CAMPAIGN_FINISHED, outcome(won));

        var endless = playCampaign(77).session();
        var first = endless.chooseEndless(endless.view().orElseThrow().key());
        endless.openRound(first.key());
        endless.confirmInvestment(first.key(), TINY);
        endless.finish(first.key());
        assertEquals(ProgressionView.Outcome.ENDLESS_FINISHED, outcome(endless));
        assertEquals(7, endless.progression(EN).orElseThrow().bestCompletedStage());
    }

    @Test
    void exposesTheExplicitLimitExitWithoutLosingTheCampaignWin() {
        var goals = new ArrayList<>(GOALS);
        goals.set(6, coin(Long.MAX_VALUE - 100));
        var rules =
                new GameRules(
                        goals,
                        coin(Long.MAX_VALUE - 100),
                        SpecialCurrencyAmount.ZERO,
                        ACCESS,
                        4,
                        3);
        var session =
                GameSession.withCharmShop(rules, 77, MARKET, NewsTuning.provisional(), REWARDS);
        var key = session.start(RUN).key();
        var opening = key;
        assertThrows(GameRejection.class, () -> session.finishAtProgressionLimit(opening));
        for (int stage = 1; stage <= 7; stage++) {
            for (int round = 1; round <= 3; round++) {
                session.openRound(key);
                session.confirmInvestment(key, TINY);
                if (round < 3) {
                    key = session.continueRound(key).key();
                }
            }
            if (stage == 1) {
                session.deposit(key, coin(Long.MAX_VALUE - 100), "large-deposit");
            }
            key = session.closeStage(key).key();
        }
        var won = session.progression(EN).orElseThrow();
        assertTrue(won.nextEndlessStageExceedsLimit());
        var victoryKey = key;
        var exhausted = session.finishAtProgressionLimit(victoryKey);
        var outcome = session.progression(EN).orElseThrow();
        assertEquals(GamePhase.LIMIT_REACHED, exhausted.phase());
        assertEquals(won.bank(), outcome.bank());
        assertEquals(7, outcome.bestCompletedStage());
        assertTrue(outcome.campaignWon());
        assertEquals(
                ProgressionView.Outcome.LIMIT_REACHED, outcome.summary().orElseThrow().outcome());
        assertEquals(
                won.summary().orElseThrow().totals(), outcome.summary().orElseThrow().totals());
        assertThrows(GameRejection.class, () -> session.finishAtProgressionLimit(victoryKey));
        assertEquals(1, session.start(new RunId(2)).key().stage());
    }

    private static Campaign playCampaign(long seed) {
        var session = session(seed);
        var receipts = new ArrayList<InvestmentView.Result>();
        var key = session.start(RUN).key();
        for (int stage = 1; stage <= RoundKey.CAMPAIGN_STAGES; stage++) {
            for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
                session.openRound(key);
                if (stage == 1 && round == 1) {
                    var shop = session.charmShop(EN);
                    var slot = shop.slots().getFirst();
                    var bought = session.buyCharm(key, shop.revision(), slot.id(), FACT_LENS.id());
                    var article =
                            session.current(EN).planningNews().orElseThrow().articles().getFirst();
                    session.investigate(
                            key, bought.truthLenses().getFirst(), article.claim().id(), EN);
                }
                var receipt = session.confirmInvestment(key, TINY);
                receipts.add(receipt);
                RoundKey settled = key;
                assertThrows(GameRejection.class, () -> session.confirmInvestment(settled, TINY));
                if (round < RoundKey.ROUNDS_PER_STAGE) {
                    assertFalse(session.progression(EN).orElseThrow().finalDepositWindow());
                    key = session.continueRound(key).key();
                }
            }
            assertTrue(session.progression(EN).orElseThrow().finalDepositWindow());
            var deposit = session.deposit(key, coin(10), "stage-" + stage);
            assertEquals(coin(stage * 10L), deposit.bank());
            assertEquals(deposit, session.deposit(key, coin(10), "stage-" + stage));
            assertEquals(CoinAmount.ZERO, session.progression(EN).orElseThrow().goalGap());
            key = session.closeStage(key).key();
        }
        return new Campaign(session, List.copyOf(receipts));
    }

    private static ProgressionView settleWithoutDeposits(GameSession session, RoundKey key) {
        for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
            session.openRound(key);
            session.confirmInvestment(key, TINY);
            if (round < RoundKey.ROUNDS_PER_STAGE) {
                key = session.continueRound(key).key();
            }
        }
        session.closeStage(key);
        return session.progression(EN).orElseThrow();
    }

    private static ProgressionView.Outcome outcome(GameSession session) {
        return session.progression(EN).orElseThrow().summary().orElseThrow().outcome();
    }

    private static GameSession session(long seed) {
        var rules = new GameRules(GOALS, coin(1_000), new SpecialCurrencyAmount(10), ACCESS, 4, 3);
        return GameSession.withCharmShop(rules, seed, MARKET, NewsTuning.provisional(), REWARDS);
    }

    private static CoinAmount coin(long value) {
        return new CoinAmount(value);
    }

    private record Campaign(GameSession session, List<InvestmentView.Result> receipts) {}
}
