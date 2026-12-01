package game.bullbear.domain.news;

import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketImpact;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** Immutable tuning and canonical replay identity for the news engine. */
public final class NewsRules {
    public static final List<NewsSourceId> SOURCES =
            List.of(NewsSourceId.A, NewsSourceId.B, NewsSourceId.C, NewsSourceId.D, NewsSourceId.E);
    static final int BASIS = 10_000;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{0,63}");

    public record Source(GameCatalog.SourceDefinition definition, Text label, int weight) {
        public Source {
            Objects.requireNonNull(label);
            requireRange(
                    definition.impactBasisPoints(),
                    1,
                    MarketImpact.MAX_ABSOLUTE_BPS,
                    "Base impact");
            requireRange(weight, 1, BASIS, "Source weight");
        }

        public NewsSourceId id() {
            return definition.id();
        }
    }

    public record Severity(String id, int permille, int weight) {
        public Severity {
            requireId(id);
            requireRange(permille, 1, 3000, "Severity");
            requireRange(weight, 1, BASIS, "Severity weight");
        }
    }

    public record Settings(
            int minArticles,
            int maxArticles,
            int relatedChanceBps,
            int eventChanceBps,
            int historyCapacity) {
        public Settings {
            requireRange(maxArticles, 1, Math.min(8, MarketEngine.MAX_IMPACTS), "Edition size");
            requireRange(minArticles, 1, maxArticles, "Minimum edition size");
            requireRange(relatedChanceBps, 0, BASIS, "Related report chance");
            requireRange(eventChanceBps, 0, BASIS - relatedChanceBps, "Event report chance");
            requireRange(historyCapacity, 1, 128, "History capacity");
        }
    }

    private final HeadlineCatalog catalog;
    private final Settings settings;
    private final List<Source> sources;
    private final List<Severity> severities;
    private final int sourceWeight;
    private final int severityWeight;
    private final String version;
    private final String fingerprint;

    public NewsRules(
            String version,
            Settings settings,
            List<Source> sources,
            List<Severity> severities,
            HeadlineCatalog catalog) {
        requireId(version);
        this.version = version;
        this.settings = Objects.requireNonNull(settings);
        this.catalog = Objects.requireNonNull(catalog);
        this.catalog.requireCoverage(MarketRules.STOCKS, settings.maxArticles());

        if (sources.size() != SOURCES.size()) {
            throw new IllegalArgumentException("Exactly five news sources are required");
        }
        Map<NewsSourceId, Source> byId = new EnumMap<>(NewsSourceId.class);
        for (Source source : sources) {
            if (byId.putIfAbsent(source.id(), source) != null) {
                throw new IllegalArgumentException("Duplicate news source");
            }
        }
        this.sources = SOURCES.stream().map(byId::get).toList();
        this.sourceWeight = this.sources.stream().mapToInt(Source::weight).sum();
        requireRange(sourceWeight, 1, BASIS, "Total source weight");

        if (severities.isEmpty() || severities.size() > 8) {
            throw new IllegalArgumentException("Invalid severity count");
        }
        this.severities = List.copyOf(severities);
        if (this.severities.stream().map(Severity::id).distinct().count()
                != this.severities.size()) {
            throw new IllegalArgumentException("Duplicate severity");
        }
        this.severityWeight = this.severities.stream().mapToInt(Severity::weight).sum();
        requireRange(severityWeight, 1, BASIS, "Total severity weight");
        for (Source source : this.sources) {
            for (Severity severity : this.severities) {
                requireRange(
                        magnitude(source, severity),
                        1,
                        MarketImpact.MAX_ABSOLUTE_BPS,
                        "Rounded impact");
            }
        }
        fingerprint = calculateFingerprint();
    }

    public HeadlineCatalog catalog() {
        return catalog;
    }

    public Settings settings() {
        return settings;
    }

    public List<Source> sources() {
        return sources;
    }

    public List<Severity> severities() {
        return severities;
    }

    public String version() {
        return version;
    }

    public String fingerprint() {
        return fingerprint;
    }

    int sourceWeight() {
        return sourceWeight;
    }

    int severityWeight() {
        return severityWeight;
    }

    static int magnitude(Source source, Severity severity) {
        return Math.toIntExact(
                (source.definition().impactBasisPoints() * severity.permille() + 500) / 1000);
    }

    static void requireId(String value) {
        if (!ID.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid news identifier");
        }
    }

    static void requireRange(long value, long minimum, long maximum, String field) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(field + " is outside its permitted range");
        }
    }

    private String calculateFingerprint() {
        List<String> fields = new ArrayList<>();
        add(
                fields,
                "bullbear-news-rules-v1",
                version,
                settings.minArticles(),
                settings.maxArticles(),
                settings.relatedChanceBps(),
                settings.eventChanceBps(),
                settings.historyCapacity());
        for (Source source : sources) {
            add(
                    fields,
                    source.id(),
                    source.definition().credibilityBasisPoints(),
                    source.definition().impactBasisPoints(),
                    source.weight(),
                    source.label().en(),
                    source.label().th());
        }
        add(fields, severities.size());
        for (Severity severity : severities) {
            add(fields, severity.id(), severity.permille(), severity.weight());
        }
        add(fields, catalog.patterns().size());
        for (var pattern : catalog.patterns()) {
            add(
                    fields,
                    pattern.id(),
                    pattern.category(),
                    pattern.direction(),
                    pattern.proposition(),
                    pattern.text().en(),
                    pattern.text().th(),
                    pattern.targets().size());
            MarketRules.STOCKS.stream()
                    .filter(pattern.targets()::contains)
                    .forEach(s -> add(fields, s));
        }
        add(fields, catalog.eventTopics().size());
        catalog.eventTopics().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(
                        entry -> {
                            var event = entry.getValue();
                            add(
                                    fields,
                                    entry.getKey(),
                                    event.direction(),
                                    event.topic().en(),
                                    event.topic().th(),
                                    event.targets().size());
                            MarketRules.STOCKS.stream()
                                    .filter(event.targets()::contains)
                                    .forEach(s -> add(fields, s));
                        });
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (String field : fields) {
                byte[] utf8 = field.getBytes(StandardCharsets.UTF_8);
                digest.update(Integer.toString(utf8.length).getBytes(StandardCharsets.US_ASCII));
                digest.update((byte) ':');
                digest.update(utf8);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK is missing SHA-256", e);
        }
    }

    private static void add(List<String> fields, Object... values) {
        for (Object value : values) {
            fields.add(value.toString());
        }
    }
}
