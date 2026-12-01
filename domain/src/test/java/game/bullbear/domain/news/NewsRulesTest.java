package game.bullbear.domain.news;

import static game.bullbear.domain.game.NewsClaim.Polarity.*;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.game.GameCatalog.SourceDefinition;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.HeadlineCatalog.EventTopic;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.HeadlineCatalog.Pattern;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import game.bullbear.domain.stock.StockId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class NewsRulesTest {
    private static final NewsRules DEFAULT = NewsTuning.provisional();
    private static final Text TEXT = new Text("{company} reports a gain", "{company} รายงานผลดี");

    @Test
    void defaultsReuseFiveSourceDefinitionsAndCoverAllFictionalCompaniesInBothLanguages() {
        assertEquals(
                NewsRules.SOURCES, DEFAULT.sources().stream().map(NewsRules.Source::id).toList());
        assertEquals(
                List.of(9000, 7600, 5600, 8200, 6800),
                DEFAULT.sources().stream()
                        .map(s -> s.definition().credibilityBasisPoints())
                        .toList());
        var catalog = DEFAULT.catalog();
        assertEquals(36, catalog.patterns().size());
        assertEquals(68, catalog.selectable().size());
        assertEquals(16, catalog.eventTopics().size());
        catalog.selectable()
                .forEach(
                        pattern -> {
                            for (StockId target : pattern.targets()) {
                                String english = pattern.headline(target, Language.EN);
                                String thai = pattern.headline(target, Language.TH);
                                assertFalse(english.contains("{"));
                                assertTrue(
                                        thai.codePoints()
                                                .anyMatch(
                                                        value ->
                                                                value >= 0x0e00
                                                                        && value <= 0x0e7f));
                                assertFalse(thai.contains("{"));
                            }
                        });
        assertEquals(
                "Stable รายงานผลประกอบการไตรมาสสูงกว่าที่คาด",
                catalog.patterns().stream()
                        .filter(pattern -> pattern.id().equals("earn-above"))
                        .findFirst()
                        .orElseThrow()
                        .headline(StockId.STABLE, Language.TH));
        assertTrue(MarketTuning.provisional().events().stream().allMatch(catalog::covers));
    }

    @Test
    void invalidCountsSourceProfilesAndWeightsAreRejected() {
        var e = NewsSourceId.E;
        assertThrows(IllegalArgumentException.class, () -> new SourceDefinition(e, -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new SourceDefinition(e, 10001, 100));
        assertEquals(0, new SourceDefinition(e, 0, 1).credibilityBasisPoints());
        assertEquals(10000, new SourceDefinition(e, 10000, 1).credibilityBasisPoints());
        assertThrows(IllegalArgumentException.class, () -> new SourceDefinition(e, 10000, -1));
        assertThrows(IllegalArgumentException.class, () -> source(e, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> source(e, 3001, 1));
        assertThrows(IllegalArgumentException.class, () -> source(e, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> source(e, 10, 10001));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Settings(0, 6, 0, 0, 21));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Settings(7, 6, 0, 0, 21));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Settings(3, 9, 0, 0, 21));
        assertThrows(
                IllegalArgumentException.class, () -> new NewsRules.Settings(3, 6, 6000, 5000, 21));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Settings(3, 6, -1, 0, 21));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Settings(3, 6, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Settings(3, 6, 0, 0, 129));

        var sources = new ArrayList<>(DEFAULT.sources());
        sources.removeLast();
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, DEFAULT.severities()));
        sources.add(sources.getFirst());
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, DEFAULT.severities()));
        sources.add(DEFAULT.sources().getLast());
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, DEFAULT.severities()));
        sources.remove(4);
        sources.set(0, source(NewsSourceId.A, 100, 10000));
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, DEFAULT.severities()));
        assertThrows(
                IllegalArgumentException.class,
                () -> rules(" ", DEFAULT.sources(), DEFAULT.severities()));
    }

    @Test
    void magnitudeValidatesRoundedZeroAndPerEffectEnvelopeAndRoundsTiesUp() {
        assertEquals(
                750,
                NewsRules.magnitude(
                        source(NewsSourceId.B, 600, 1), new NewsRules.Severity("s", 1250, 1)));
        assertEquals(
                263,
                NewsRules.magnitude(
                        source(NewsSourceId.A, 350, 1), new NewsRules.Severity("s", 750, 1)));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Severity("s", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new NewsRules.Severity("s", 1000, 0));
        var sources = new ArrayList<>(DEFAULT.sources());
        sources.set(0, source(NewsSourceId.A, 1, 1));
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, List.of(new NewsRules.Severity("s", 1, 1))));
        sources.set(0, source(NewsSourceId.A, 3000, 1));
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, DEFAULT.severities()));
        assertDoesNotThrow(
                () -> rules("fixture", sources, List.of(new NewsRules.Severity("s", 1000, 1))));
        assertThrows(IllegalArgumentException.class, () -> rules("fixture", sources, List.of()));
        var severity = new NewsRules.Severity("s", 1000, 6000);
        assertThrows(
                IllegalArgumentException.class,
                () -> rules("fixture", sources, List.of(severity, severity)));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        rules(
                                "fixture",
                                sources,
                                List.of(severity, new NewsRules.Severity("t", 1000, 5000))));
    }

    @Test
    void invalidCatalogTemplatesCannotFailLaterDuringGeneration() {
        assertThrows(IllegalArgumentException.class, () -> new Text(" ", "ไทย"));
        assertThrows(IllegalArgumentException.class, () -> new Text("English", " "));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        pattern(
                                "key",
                                Category.CORPORATE,
                                new Text("{company} {unknown}", "{company} ข่าว")));
        assertThrows(
                IllegalArgumentException.class,
                () -> pattern("key", Category.CORPORATE, new Text("{company} news", "ข่าวหุ้น")));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        pattern(
                                "key",
                                Category.CORPORATE,
                                new Text("{company} {company}", "{company} ข่าว")));
        var valid = pattern("key", Category.CORPORATE, TEXT);
        assertThrows(
                IllegalArgumentException.class,
                () -> new HeadlineCatalog(List.of(valid, valid), Map.of()));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new HeadlineCatalog(
                                List.of(pattern("key", Category.MILESTONE, TEXT)), Map.of()));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new HeadlineCatalog(
                                List.of(pattern("key", Category.MARKET_EVENT, TEXT)), Map.of()));
        assertThrows(
                IllegalArgumentException.class, () -> new HeadlineCatalog(List.of(), Map.of()));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new HeadlineCatalog(
                                List.of(valid),
                                Map.of(
                                        "event",
                                        new EventTopic(
                                                POSITIVE,
                                                Set.of(StockId.STABLE),
                                                new Text("{other}", "ข่าว")))));
        assertThrows(
                IllegalArgumentException.class, () -> new EventTopic(POSITIVE, Set.of(), TEXT));
        var insufficient = new HeadlineCatalog(List.of(valid), Map.of());
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new NewsRules(
                                "fixture",
                                DEFAULT.settings(),
                                DEFAULT.sources(),
                                DEFAULT.severities(),
                                insufficient));
    }

    @Test
    void fingerprintsIgnoreUnorderedInputAndDetectConfigurationChange() {
        var templates = new ArrayList<>(DEFAULT.catalog().patterns().reversed());
        var sources = new ArrayList<>(DEFAULT.sources().reversed());
        var severity = new ArrayList<>(DEFAULT.severities());
        var catalog = new HeadlineCatalog(templates, DEFAULT.catalog().eventTopics());
        var identical =
                new NewsRules(DEFAULT.version(), DEFAULT.settings(), sources, severity, catalog);
        templates.clear();
        sources.clear();
        severity.clear();
        assertEquals(DEFAULT.fingerprint(), identical.fingerprint());
        assertEquals(DEFAULT.catalog().selectable(), identical.catalog().selectable());
        assertEquals(DEFAULT.sources(), identical.sources());
        assertEquals(DEFAULT.severities(), identical.severities());
        assertNotEquals(
                DEFAULT.fingerprint(),
                rules("new-version", DEFAULT.sources(), DEFAULT.severities()).fingerprint());
        assertThrows(
                UnsupportedOperationException.class,
                () -> identical.catalog().eventTopics().clear());
        assertThrows(UnsupportedOperationException.class, () -> identical.sources().clear());
        assertThrows(UnsupportedOperationException.class, () -> identical.severities().clear());
    }

    private static Pattern pattern(String id, Category category, Text text) {
        return new Pattern(id, category, POSITIVE, Set.copyOf(MarketRules.STOCKS), id, text);
    }

    private static NewsRules.Source source(NewsSourceId id, int impact, int weight) {
        return new NewsRules.Source(
                new SourceDefinition(id, 5000, impact), new Text("Source", "แหล่งข่าว"), weight);
    }

    private static NewsRules rules(
            String version, List<NewsRules.Source> sources, List<NewsRules.Severity> severity) {
        return new NewsRules(version, DEFAULT.settings(), sources, severity, DEFAULT.catalog());
    }
}
