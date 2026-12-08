package game.bullbear.application.game;

import static game.bullbear.application.game.ActiveInvestmentTest.ACCESS;
import static game.bullbear.application.game.ActiveInvestmentTest.MARKET;
import static game.bullbear.application.game.ActiveInvestmentTest.REWARDS;
import static game.bullbear.application.game.CampaignReplay.*;
import static game.bullbear.application.game.CampaignReplay.Action.*;
import static game.bullbear.domain.charm.ShopItem.FACT_LENS;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.stock.StockId.GROWTH;
import static game.bullbear.domain.stock.StockId.STABLE;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.application.game.CampaignReplay.*;
import game.bullbear.domain.economy.EconomyTuning;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class CampaignReplayTest {
    private static final RunId RUN = new RunId(1);
    private static final long SEED = 77;

    @Test
    void boundTapeExecutesActualCampaignAndEndlessWithCanonicalReceipts() {
        var config = configuration(1_000);
        var fixture = campaign(config, false);
        var captured =
                CampaignReplay.record(
                        config, RUN, SEED, fixture.steps().stream().map(Step::command).toList());
        assertEquals(fixture, captured.tape());
        var first = CampaignReplay.play(config, captured.tape());
        assertEquals(captured.result(), first);
        var reversed = CampaignReplay.play(config, campaign(config, true));
        assertEquals(first, reversed);
        assertEquals(64, first.receiptFingerprint().length());
        assertTrue(first.progression().campaignWon());
        assertEquals("endless-8", first.progression().stage().id());
        var summary = first.progression().summary().orElseThrow();
        assertEquals(ProgressionView.Outcome.ENDLESS_FINISHED, summary.outcome());
        assertEquals(22, summary.totals().acceptedRounds());
        assertEquals(1, summary.totals().spentSpecial().intValueExact());
    }

    @Test
    void rejectsIncompatibleConfigurationsUnboundedTapesAndWrongExpectedResults() {
        var config = configuration(1_000);
        String fingerprint = config.fingerprint();
        var initiallyValid = new Transition(new RoundKey(RUN, 1, 1), OPEN);
        var expected = new Step(initiallyValid, Optional.of(GameRejection.Reason.WRONG_PHASE));
        var mutable = new ArrayList<>(List.of(expected));
        var tape = new Tape(FORMAT_VERSION, fingerprint, RUN, SEED, mutable);
        mutable.clear();
        assertEquals(1, tape.steps().size());
        assertThrows(UnsupportedOperationException.class, tape.steps()::clear);
        assertFalse(tape.toString().contains("77"));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Tape(0, fingerprint, RUN, SEED, List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Tape(FORMAT_VERSION, "unknown", RUN, SEED, List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new Tape(
                                FORMAT_VERSION,
                                fingerprint,
                                RUN,
                                SEED,
                                Collections.nCopies(MAX_STEPS + 1, expected)));
        assertThrows(
                IllegalArgumentException.class,
                () -> CampaignReplay.play(configuration(1_001), tape));
        var mismatch =
                assertThrows(
                        IllegalArgumentException.class, () -> CampaignReplay.play(config, tape));
        assertTrue(mismatch.getMessage().endsWith("step 1"));
    }

    private static Tape campaign(Configuration config, boolean reverseStocks) {
        var steps = new ArrayList<Step>();
        var game =
                GameSession.withCharmShop(
                        config.game(),
                        SEED,
                        config.market(),
                        config.news(),
                        config.rewards(),
                        config.economy(),
                        config.schedule());
        var initial = game.start(RUN).key();
        game.openRound(initial);
        var shop = game.charmShop(EN);
        var lensSlot = shop.slots().getFirst();
        var bought = game.buyCharm(initial, shop.revision(), lensSlot.id(), FACT_LENS.id());
        var claim =
                game.current(EN).planningNews().orElseThrow().articles().getFirst().claim().id();

        var amounts = new LinkedHashMap<StockId, CoinAmount>();
        amounts.put(reverseStocks ? GROWTH : STABLE, new CoinAmount(2));
        amounts.put(reverseStocks ? STABLE : GROWTH, new CoinAmount(2));
        var allocation = new Investment.Allocation(amounts);
        for (int stage = 1; stage <= 8; stage++) {
            int rounds = stage == 8 ? 1 : 3;
            for (int round = 1; round <= rounds; round++) {
                var key = new RoundKey(RUN, stage, round);
                steps.add(accepted(new Transition(key, OPEN)));
                if (key.equals(initial)) {
                    steps.add(
                            accepted(
                                    new Purchase(
                                            key, shop.revision(), lensSlot.id(), FACT_LENS.id())));
                    steps.add(
                            accepted(new Investigate(key, bought.truthLenses().getFirst(), claim)));
                    var stale = new RoundKey(new RunId(2), 1, 1);
                    steps.add(
                            new Step(
                                    new Invest(stale, allocation),
                                    Optional.of(GameRejection.Reason.STALE_INPUT)));
                }
                steps.add(accepted(new Invest(key, allocation)));
                steps.add(
                        new Step(
                                new Transition(key, RETRY_SETTLEMENT),
                                Optional.of(GameRejection.Reason.WRONG_PHASE)));
                if (stage == 8) {
                    steps.add(accepted(new Transition(key, FINISH)));
                } else if (round < rounds) {
                    steps.add(accepted(new Transition(key, CONTINUE)));
                } else {
                    steps.add(accepted(new Deposit(key, new CoinAmount(10), "stage-" + stage)));
                    steps.add(accepted(new Transition(key, CLOSE_STAGE)));
                    if (stage == 7) {
                        steps.add(accepted(new Transition(key, CHOOSE_ENDLESS)));
                    }
                }
            }
        }
        return new Tape(FORMAT_VERSION, config.fingerprint(), RUN, SEED, steps);
    }

    private static Step accepted(Command command) {
        return new Step(command, Optional.empty());
    }

    private static Configuration configuration(long wallet) {
        var goals =
                LongStream.rangeClosed(1, 7).mapToObj(value -> new CoinAmount(value * 10)).toList();
        var rules =
                new GameRules(
                        goals, new CoinAmount(wallet), new SpecialCurrencyAmount(10), ACCESS, 4, 3);
        return new Configuration(
                rules,
                MARKET,
                NewsTuning.provisional(),
                REWARDS,
                EconomyTuning.provisional(),
                StageProfile.Schedule.NORMAL);
    }
}
