package game.bullbear.domain.news;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.charm.CharmEffects;
import game.bullbear.domain.charm.ShopItem;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.market.MarketDraws;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.stock.StockId;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class StagePressureTest {
    private static final RoundKey FIRST = new RoundKey(new RunId(1), 1, 1);
    private static final StageProfile.Schedule NORMAL = StageProfile.Schedule.NORMAL;

    @Test
    void preservesOpeningDrawsAndKeepsEveryBossAndEndlessIdentityBounded() {
        assertEquals(7, IntStream.rangeClosed(1, 7).mapToObj(NORMAL::at).distinct().count());
        assertEquals(StageProfile.INFORMATION, NORMAL.at(8));
        assertEquals(NORMAL.at(8), NORMAL.at(8 + NORMAL.endlessCycleLength()));
        assertNotNull(NORMAL.at(Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> NORMAL.at(0));

        var engine = new MarketEngine(MarketTuning.provisional());
        var initial = engine.initial(FIRST.runId());
        MarketDraws same = (round, channel, subject, index, bound) -> bound / 2;
        var baseline = engine.resolve(engine.prepare(initial, FIRST, same), List.of());
        var opening = engine.resolve(engine.prepare(initial, FIRST, same, NORMAL.at(1)), List.of());
        assertEquals(baseline.proposedRound(), opening.proposedRound());
        assertEquals(baseline.attribution(), opening.attribution());
    }

    @Test
    void volatilityOnlyScalesOwnNoiseAndCrisisOnlyAddsItsDeclaredMacroDrift() {
        var engine = new MarketEngine(MarketTuning.provisional());
        var initial = engine.initial(FIRST.runId());
        MarketDraws values =
                (round, channel, subject, index, bound) ->
                        switch (channel) {
                            case STOCK_NOISE -> bound - 1;
                            default -> bound / 2;
                        };
        var base =
                engine.resolve(engine.prepare(initial, FIRST, values), List.of())
                        .attribution()
                        .get(StockId.GROWTH);
        var volatileResult =
                engine.resolve(engine.prepare(initial, FIRST, values, NORMAL.at(3)), List.of())
                        .attribution()
                        .get(StockId.GROWTH);
        var crisisResult =
                engine.resolve(engine.prepare(initial, FIRST, values, NORMAL.at(5)), List.of())
                        .attribution()
                        .get(StockId.GROWTH);
        assertTrue(volatileResult.ownBps() > base.ownBps());
        assertEquals(base.commonBps(), volatileResult.commonBps());
        assertEquals(base.moodBps(), volatileResult.moodBps());
        assertEquals(base.ownBps(), crisisResult.ownBps());
        assertTrue(crisisResult.moodBps() < base.moodBps());
    }

    @Test
    void blackSwanAddsOnlyAnAdverseEventInItsAdditionalProbabilityBand() {
        var rules = MarketTuning.provisional();
        var engine = new MarketEngine(rules);
        var initial = engine.initial(FIRST.runId());
        int threshold = rules.regimes().get(initial.snapshot().regime()).eventChanceBps();
        MarketDraws thresholdDraw =
                (round, channel, subject, index, bound) ->
                        channel == MarketDraws.Channel.EVENT_OCCURRENCE ? threshold : 0;
        assertTrue(engine.prepare(initial, FIRST, thresholdDraw).event().isEmpty());
        var extra =
                engine.prepare(initial, FIRST, thresholdDraw, NORMAL.at(6)).event().orElseThrow();
        assertTrue(extra.definition().shockBps() < 0);
        MarketDraws far = (round, channel, subject, index, bound) -> bound - 1;
        assertTrue(engine.prepare(initial, FIRST, far, NORMAL.at(6)).event().isEmpty());
    }

    @Test
    void silentMarketTrimsBaseBeforeItemBonusAndInformationWarUsesRelatedReports() {
        var market = new MarketEngine(MarketTuning.provisional());
        var prepared =
                market.prepare(
                        market.initial(FIRST.runId()),
                        FIRST,
                        (round, channel, subject, index, bound) -> bound - 1);
        var rules = NewsTuning.provisional();
        int milestone =
                rules.catalog().selectable().stream()
                        .filter(
                                pattern ->
                                        pattern.direction() == NewsClaim.Polarity.POSITIVE
                                                && pattern.targets().contains(StockId.STABLE))
                        .map(HeadlineCatalog.Pattern::category)
                        .distinct()
                        .toList()
                        .indexOf(HeadlineCatalog.Category.MILESTONE);
        assertTrue(milestone >= 0);
        NewsDraws draws =
                (round, channel, subject, slot, bound) ->
                        switch (channel) {
                            case PUBLIC_HANDLE -> slot;
                            case COUNT -> 1;
                            case CATEGORY -> Math.min(milestone, bound - 1);
                            case FOLLOWUP -> rules.settings().relatedChanceBps();
                            default -> 0;
                        };
        var news = new NewsEngine(rules);
        var base = news.prepare(prepared, draws);
        var quiet = news.prepare(prepared, draws, NORMAL.at(4));
        var related = news.prepare(prepared, draws, NORMAL.at(2));
        assertEquals(base.articles().size() - 1, quiet.articles().size());
        assertEquals(base.articles().getFirst(), quiet.articles().getFirst());
        assertTrue(
                related.articles().stream()
                        .anyMatch(report -> report.kind() == NewsEdition.Kind.RELATED));
        assertTrue(related.impacts().size() < base.impacts().size());

        var extraReports =
                List.of(ShopItem.values()).stream()
                        .filter(item -> item.effect() == ShopItem.Effect.ARTICLES)
                        .findFirst()
                        .orElseThrow();
        var withCharm =
                new NewsEngine(rules, new CharmEffects(List.of(extraReports)))
                        .prepare(prepared, draws, NORMAL.at(4));
        assertTrue(withCharm.articles().size() > quiet.articles().size());
    }
}
