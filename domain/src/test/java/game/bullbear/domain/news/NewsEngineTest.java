package game.bullbear.domain.news;

import static game.bullbear.domain.game.NewsClaim.Polarity.*;
import static game.bullbear.domain.news.NewsEdition.Kind.*;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.game.GameCatalog.SourceDefinition;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketImpact;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.NewsDraws.Channel;
import game.bullbear.domain.stock.StockId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class NewsEngineTest {
    private static final NewsRules DEFAULT = NewsTuning.provisional();
    private static final RoundKey FIRST = new RoundKey(new RunId(1), 1, 1);
    private static final MarketEngine MARKET = new MarketEngine(MarketTuning.provisional());

    @Test
    void truthThresholdAndAllFourSignsUseExactMagnitude() {
        for (int signDraw : List.of(0, 1)) {
            for (int truthDraw : List.of(7599, 7600)) {
                var rule = fixedRules(1, 0, 0, DEFAULT.sources());
                var edition =
                        new NewsEngine(rule)
                                .prepare(
                                        context(false),
                                        (r, channel, subject, slot, bound) ->
                                                switch (channel) {
                                                    case SOURCE -> 24;
                                                    case DIRECTION -> signDraw;
                                                    case TRUTH -> truthDraw;
                                                    default -> 0;
                                                });
                var article = edition.articles().getFirst();
                boolean truthful = truthDraw == 7599;
                assertEquals(NewsSourceId.B, article.claim().source());
                assertEquals(signDraw == 0 ? POSITIVE : NEGATIVE, article.claim().polarity());
                assertEquals(truthful, article.authentic());
                int expected = (signDraw == 0 ? 1 : -1) * (truthful ? 750 : -750);
                assertEquals(expected, article.signedBps());
                assertEquals(expected, edition.impacts().getFirst().bps());
                assertEquals(
                        MarketImpact.Channel.SENTIMENT, edition.impacts().getFirst().channel());
            }
        }
    }

    @Test
    void certaintyEndpointsAndSmallThresholdChangesOnlyFlipSignedDirectionInControlledDraws() {
        var selected = DEFAULT.sources().getFirst();
        for (int credibility : List.of(0, 1, 10000)) {
            var sources = new ArrayList<>(DEFAULT.sources());
            sources.set(
                    0,
                    new NewsRules.Source(
                            new SourceDefinition(NewsSourceId.A, credibility, 350),
                            selected.label(),
                            selected.weight()));
            var engine = new NewsEngine(fixedRules(1, 0, 0, sources));
            for (int value : List.of(0, 9999)) {
                var first =
                        engine.prepare(
                                        context(false),
                                        (r, c, s, i, b) -> c == Channel.TRUTH ? value : 0)
                                .articles()
                                .getFirst();
                assertEquals(value < credibility, first.authentic());
                assertEquals(value < credibility ? 438 : -438, first.signedBps());
            }
        }
    }

    @Test
    void relatedContradictionAndCorroborationHaveOneOperativeCause() {
        int milestone =
                DEFAULT.catalog().selectable().stream()
                        .filter(
                                p ->
                                        p.direction() == POSITIVE
                                                && p.targets().contains(StockId.STABLE))
                        .map(HeadlineCatalog.Pattern::category)
                        .distinct()
                        .toList()
                        .indexOf(Category.MILESTONE);
        var engine = new NewsEngine(fixedRules(3, 10000, 0, DEFAULT.sources()));
        var edition =
                engine.prepare(
                        context(false),
                        (r, channel, subject, slot, bound) ->
                                switch (channel) {
                                    case CATEGORY -> milestone;
                                    case TRUTH -> slot == 1 ? 9999 : 0;
                                    case PUBLIC_HANDLE -> slot + 10;
                                    case SOURCE -> slot == 1 ? 90 : 0;
                                    default -> 0;
                                });
        var main = edition.articles().getFirst();
        var disagreement = edition.articles().get(1);
        var corroboration = edition.articles().getLast();
        assertEquals(PRIMARY, main.kind());
        assertEquals(RELATED, disagreement.kind());
        assertEquals(RELATED, corroboration.kind());
        assertTrue(main.authentic());
        assertFalse(disagreement.authentic());
        assertTrue(corroboration.authentic());
        assertNotEquals(main.claim().polarity(), disagreement.claim().polarity());
        assertEquals(main.claim().polarity(), corroboration.claim().polarity());
        assertNotEquals(main.headline(), disagreement.headline());
        assertEquals(main.headline(), corroboration.headline());
        assertEquals(main.cause(), disagreement.cause());
        assertEquals(main.cause(), corroboration.cause());
        assertEquals(1, edition.impacts().size());
        assertEquals(0, disagreement.signedBps());
        assertEquals(0, corroboration.signedBps());
        assertNotEquals(main.claim().id(), corroboration.claim().id());
    }

    @Test
    void separateTrueClaimsCanDisagreeAndEffectsCanCancelInTheRealMarket() {
        var prepared = context(false);
        var engine = new NewsEngine(fixedRules(2, 0, 0, DEFAULT.sources()));
        var edition =
                engine.prepare(
                        prepared,
                        (r, channel, subject, slot, bound) ->
                                switch (channel) {
                                    case DIRECTION, PUBLIC_HANDLE -> slot;
                                    default -> 0;
                                });
        assertTrue(edition.articles().stream().allMatch(NewsEdition.Article::authentic));
        assertEquals(
                List.of(438, -438), edition.impacts().stream().map(MarketImpact::bps).toList());
        assertNotEquals(edition.impacts().getFirst().id(), edition.impacts().getLast().id());
        assertEquals(
                MARKET.resolve(prepared, List.of()).attribution(),
                MARKET.resolve(prepared, edition.impacts().reversed()).attribution());
    }

    @Test
    void aFalseClaimInvertsInfluenceWhileTheRealBackgroundStillMovesInTheClaimedDirection() {
        var prepared =
                MARKET.prepare(
                        MARKET.initial(FIRST.runId()),
                        FIRST,
                        (round, channel, subject, slot, bound) -> bound - 1);
        var edition =
                new NewsEngine(fixedRules(1, 0, 0, DEFAULT.sources()))
                        .prepare(
                                prepared,
                                (r, channel, subject, slot, bound) ->
                                        switch (channel) {
                                            case SOURCE -> 24;
                                            case TRUTH -> 7600;
                                            default -> 0;
                                        });
        var baseline = MARKET.resolve(prepared, List.of());
        var result = MARKET.resolve(prepared, edition.impacts());
        assertEquals(932, baseline.attribution().get(StockId.STABLE).effectiveBps());
        assertEquals(-750, result.attribution().get(StockId.STABLE).newsBps());
        assertEquals(182, result.attribution().get(StockId.STABLE).effectiveBps());
        assertEquals(
                baseline.attribution().get(StockId.GROWTH),
                result.attribution().get(StockId.GROWTH));
    }

    @Test
    void opposingInfluencesSumOnceAndRepeatedPositiveEffectsStopAtTheMarketCap() {
        var prepared = context(false);
        var opposing =
                new NewsEngine(fixedRules(2, 0, 0, DEFAULT.sources()))
                        .prepare(
                                prepared,
                                (r, channel, subject, slot, bound) ->
                                        switch (channel) {
                                            case DIRECTION, PUBLIC_HANDLE -> slot;
                                            case SOURCE -> slot == 1 ? 24 : 0;
                                            default -> 0;
                                        });
        assertEquals(
                -312,
                MARKET.resolve(prepared, opposing.impacts())
                        .attribution()
                        .get(StockId.STABLE)
                        .newsBps());
        var positive =
                new NewsEngine(fixedRules(3, 0, 0, DEFAULT.sources()))
                        .prepare(
                                prepared,
                                (r, channel, subject, slot, bound) ->
                                        switch (channel) {
                                            case SOURCE -> 47;
                                            case PUBLIC_HANDLE -> slot;
                                            default -> 0;
                                        });
        int[] expected = {0, 1313, 1800, 1800};
        for (int count = 0; count <= positive.impacts().size(); count++) {
            var result = MARKET.resolve(prepared, positive.impacts().subList(0, count));
            assertEquals(expected[count], result.attribution().get(StockId.STABLE).effectiveBps());
        }
    }

    @Test
    void multipleEventReportsRetainOneRealFundamentalShockAndNoIndependentImpact() {
        var prepared = context(true);
        var occurrence = prepared.event().orElseThrow();
        var edition =
                new NewsEngine(fixedRules(3, 0, 10000, DEFAULT.sources()))
                        .prepare(
                                prepared,
                                (r, channel, subject, slot, bound) ->
                                        switch (channel) {
                                            case PUBLIC_HANDLE -> slot;
                                            case TRUTH -> slot == 2 ? 9999 : 0;
                                            default -> 0;
                                        });
        var reports = edition.articles().stream().filter(a -> a.kind() == EVENT).toList();
        assertEquals(2, reports.size());
        assertEquals(1, edition.impacts().size());
        assertTrue(reports.getFirst().authentic());
        assertFalse(reports.getLast().authentic());
        assertNotEquals(
                reports.getFirst().claim().polarity(), reports.getLast().claim().polarity());
        assertEquals(occurrence.reference(), reports.getFirst().event().orElseThrow());
        assertEquals(occurrence.reference(), reports.getLast().event().orElseThrow());
        for (var report : reports) {
            assertTrue(occurrence.definition().targets().contains(report.claim().stock()));
            assertEquals(0, report.signedBps());
            var pattern =
                    DEFAULT.catalog().selectable().stream()
                            .filter(p -> p.id().equals(report.templateId()))
                            .findFirst()
                            .orElseThrow();
            assertEquals(
                    pattern.headline(report.claim().stock(), HeadlineCatalog.Language.EN),
                    report.headline().en());
        }
        var baseline = MARKET.resolve(prepared, List.of());
        var actual = MARKET.resolve(prepared, edition.impacts());
        for (StockId stock : MarketTuning.provisional().profiles().keySet()) {
            assertEquals(
                    baseline.attribution().get(stock).eventBps(),
                    actual.attribution().get(stock).eventBps());
        }
        assertNotEquals(baseline.attribution(), actual.attribution());
        assertThrows(UnsupportedOperationException.class, () -> edition.impacts().clear());
    }

    @Test
    void extendingCountKeepsEarlierSlotsAndRepeatedSourcesWithoutRepeatingAProposition() {
        NewsDraws controlled =
                (round, channel, subject, slot, bound) ->
                        channel == Channel.PUBLIC_HANDLE ? slot : 0;
        var small =
                new NewsEngine(fixedRules(3, 0, 10000, DEFAULT.sources()))
                        .prepare(context(false), controlled);
        var expanded =
                new NewsEngine(fixedRules(8, 0, 10000, DEFAULT.sources()))
                        .prepare(context(false), controlled);
        assertEquals(small.articles(), expanded.articles().subList(0, 3));
        assertEquals(
                8,
                expanded.articles().stream()
                        .map(NewsEdition.Article::templateId)
                        .distinct()
                        .count());
        assertTrue(
                expanded.articles().stream()
                        .allMatch(
                                a -> a.kind() == PRIMARY && a.claim().source() == NewsSourceId.A));
        assertNotEquals(small.rulesFingerprint(), expanded.rulesFingerprint());
        assertThrows(UnsupportedOperationException.class, () -> expanded.articles().clear());
        assertThrows(
                IllegalArgumentException.class,
                () -> new NewsEngine(DEFAULT).prepare(context(false), (r, c, s, i, b) -> b));
    }

    @Test
    void fabricatedDuplicateAndMismatchedReportsAreRejectedByEdition() {
        var rules = fixedRules(2, 0, 0, DEFAULT.sources());
        NewsDraws controlled = (r, c, s, i, b) -> c == Channel.PUBLIC_HANDLE ? i : 0;
        var articles = new NewsEngine(rules).prepare(context(false), controlled).articles();
        var first = articles.getFirst();
        var other = articles.getLast();
        assertThrows(
                IllegalArgumentException.class,
                () -> new NewsEdition(FIRST, rules, List.of(first, first)));
        var duplicate = copy(other, PRIMARY, first.cause(), Optional.empty(), other.signedBps());
        assertThrows(
                IllegalArgumentException.class,
                () -> new NewsEdition(FIRST, rules, List.of(first, duplicate)));
        assertThrows(
                IllegalArgumentException.class,
                () -> copy(other, PRIMARY, other.cause(), Optional.empty(), -other.signedBps()));
        assertThrows(
                IllegalArgumentException.class,
                () -> copy(other, RELATED, first.cause(), Optional.empty(), 100));
        var foreign = copy(other, RELATED, "unknown", Optional.empty(), 0);
        assertThrows(
                IllegalArgumentException.class,
                () -> new NewsEdition(FIRST, rules, List.of(first, foreign)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new NewsEdition(FIRST, rules, List.of(first)));
        var wrongRound = new MarketImpact.EventRef(new RoundKey(FIRST.runId(), 1, 2), "some-event");
        var event =
                new NewsEdition.Article(
                        other.claim(),
                        EVENT,
                        "event-cause",
                        Optional.of(wrongRound),
                        Category.MARKET_EVENT,
                        "topic",
                        other.headline(),
                        false,
                        Optional.empty(),
                        0);
        assertThrows(
                IllegalArgumentException.class,
                () -> new NewsEdition(FIRST, rules, List.of(first, event)));
    }

    private static NewsEdition.Article copy(
            NewsEdition.Article original,
            NewsEdition.Kind kind,
            String cause,
            Optional<MarketImpact.EventRef> event,
            int impact) {
        return new NewsEdition.Article(
                original.claim(),
                kind,
                cause,
                event,
                original.category(),
                original.templateId(),
                original.headline(),
                original.authentic(),
                kind == PRIMARY ? original.severity() : Optional.empty(),
                impact);
    }

    private static MarketEngine.PreparedRound context(boolean event) {
        return MARKET.prepare(
                MARKET.initial(FIRST.runId()),
                FIRST,
                (r, c, s, i, b) ->
                        c == game.bullbear.domain.market.MarketDraws.Channel.EVENT_OCCURRENCE
                                        && event
                                ? 0
                                : b / 2);
    }

    private static NewsRules fixedRules(
            int size, int related, int events, List<NewsRules.Source> sources) {
        return new NewsRules(
                "test-news",
                new NewsRules.Settings(size, size, related, events, 21),
                sources,
                List.of(new NewsRules.Severity("significant", 1250, 1)),
                DEFAULT.catalog());
    }
}
