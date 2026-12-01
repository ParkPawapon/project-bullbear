package game.bullbear.domain.news;

import game.bullbear.domain.game.NewsClaim.Polarity;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.stock.StockId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Validates the authored content once and keeps its deterministic selection order. */
public final class HeadlineCatalog {
    public enum Language {
        EN,
        TH
    }

    public enum Category {
        EARNINGS,
        CORPORATE,
        PRODUCT,
        REGULATION,
        SECTOR,
        OPINION,
        RUMOR,
        CRISIS,
        MILESTONE,
        MARKET_EVENT
    }

    public record Text(String en, String th) {
        public Text {
            if (en.isBlank() || th.isBlank()) {
                throw new IllegalArgumentException("Both headline translations are required");
            }
        }

        public String select(Language language) {
            return switch (language) {
                case EN -> en;
                case TH -> th;
            };
        }
    }

    public record Pattern(
            String id,
            Category category,
            Polarity direction,
            Set<StockId> targets,
            String proposition,
            Text text) {
        public Pattern {
            NewsRules.requireId(id);
            NewsRules.requireId(proposition);
            Objects.requireNonNull(category);
            Objects.requireNonNull(direction);
            targets = Set.copyOf(targets);
            if (targets.isEmpty() || category == Category.MARKET_EVENT) {
                throw new IllegalArgumentException("Invalid ordinary headline scope");
            }
            validatePattern(text.en());
            validatePattern(text.th());
        }

        String headline(StockId stock, Language language) {
            return text.select(language).replace("{company}", companyLabel(stock));
        }

        private static void validatePattern(String pattern) {
            int start = pattern.indexOf("{company}");
            if (start < 0 || start != pattern.lastIndexOf("{company}")) {
                throw new IllegalArgumentException(
                        "A headline needs exactly one company placeholder");
            }
            String remaining = pattern.replace("{company}", "");
            if (remaining.indexOf('{') >= 0 || remaining.indexOf('}') >= 0) {
                throw new IllegalArgumentException("Unsupported headline placeholder");
            }
        }
    }

    public record EventTopic(Polarity direction, Set<StockId> targets, Text topic) {
        public EventTopic {
            Objects.requireNonNull(direction);
            targets = Set.copyOf(targets);
            if (targets.isEmpty()) {
                throw new IllegalArgumentException("Event topic requires a target");
            }
            Objects.requireNonNull(topic);
        }

        Pattern pattern(String key, boolean affirms) {
            String premise = eventPremise(key);
            Polarity reported =
                    affirms
                            ? direction
                            : direction == Polarity.POSITIVE
                                    ? Polarity.NEGATIVE
                                    : Polarity.POSITIVE;
            Text text =
                    affirms
                            ? new Text(
                                    "{company}: outlet reports " + topic.en(),
                                    "{company} — สำนักข่าวรายงานถึง" + topic.th())
                            : new Text(
                                    "{company}: outlet disputes reports of " + topic.en(),
                                    "{company} — สำนักข่าวโต้แย้งรายงานเรื่อง" + topic.th());
            return new Pattern(
                    premise + (affirms ? "-yes" : "-no"),
                    Category.SECTOR,
                    reported,
                    targets,
                    premise,
                    text);
        }

        boolean matches(MarketRules.Event event) {
            int expectedSign = direction == Polarity.POSITIVE ? 1 : -1;
            return Integer.signum(event.shockBps()) == expectedSign
                    && targets.containsAll(event.targets());
        }
    }

    private final List<Pattern> patterns;
    private final List<Pattern> selectable;
    private final Map<String, List<Pattern>> propositions;
    private final Map<String, EventTopic> eventTopics;

    public HeadlineCatalog(List<Pattern> patterns, Map<String, EventTopic> eventTopics) {
        if (patterns.isEmpty() || patterns.size() > 128 || eventTopics.size() > 32) {
            throw new IllegalArgumentException("Invalid headline catalog capacity");
        }
        this.patterns = patterns.stream().sorted(Comparator.comparing(Pattern::id)).toList();
        this.propositions =
                this.patterns.stream().collect(Collectors.groupingBy(Pattern::proposition));
        propositions.values().forEach(HeadlineCatalog::validateProposition);
        this.eventTopics = Map.copyOf(eventTopics);
        List<Pattern> all = new ArrayList<>(this.patterns);
        this.eventTopics.forEach(
                (id, topic) -> {
                    NewsRules.requireId(id);
                    if (propositions.containsKey(eventPremise(id))) {
                        throw new IllegalArgumentException(
                                "An ordinary premise cannot shadow an event topic");
                    }
                    all.add(topic.pattern(id, true));
                    all.add(topic.pattern(id, false));
                });
        this.selectable = all.stream().sorted(Comparator.comparing(Pattern::id)).toList();
        if (selectable.stream().map(Pattern::id).distinct().count() != selectable.size()) {
            throw new IllegalArgumentException("Duplicate headline key");
        }
    }

    public List<Pattern> patterns() {
        return patterns;
    }

    public Map<String, EventTopic> eventTopics() {
        return eventTopics;
    }

    List<Pattern> selectable() {
        return selectable;
    }

    static String eventPremise(String id) {
        return "topic-" + id;
    }

    boolean covers(MarketRules.Event event) {
        EventTopic topic = eventTopics.get(event.id());
        return topic != null && topic.matches(event);
    }

    Optional<Pattern> opposite(Pattern pattern) {
        if (pattern.category() != Category.MILESTONE) {
            return Optional.empty();
        }
        return propositions.get(pattern.proposition()).stream()
                .filter(candidate -> candidate.direction() != pattern.direction())
                .findFirst();
    }

    void requireCoverage(List<StockId> stocks, int minimum) {
        for (StockId stock : stocks) {
            for (Polarity direction : Polarity.values()) {
                var eligible = new HashSet<String>();
                for (Pattern pattern : patterns) {
                    if (pattern.direction() == direction && pattern.targets().contains(stock)) {
                        eligible.add(pattern.proposition());
                    }
                }
                if (eligible.size() < minimum) {
                    throw new IllegalArgumentException(
                            "Insufficient independent headline coverage");
                }
            }
        }
    }

    private static void validateProposition(List<Pattern> patterns) {
        if (patterns.size() == 1 && patterns.getFirst().category() != Category.MILESTONE) {
            return;
        }
        if (patterns.size() != 2
                || patterns.stream().anyMatch(p -> p.category() != Category.MILESTONE)
                || patterns.getFirst().direction() == patterns.getLast().direction()
                || !patterns.getFirst().targets().equals(patterns.getLast().targets())) {
            throw new IllegalArgumentException(
                    "A binary proposition needs two compatible opposite headlines");
        }
    }

    private static String companyLabel(StockId stock) {
        return switch (stock) {
            case STABLE -> "Stable";
            case GROWTH -> "Growth";
            case VOLATILE -> "Volatile";
            case FOLLOWER -> "Follower";
            case WILDCARD -> "Wildcard";
        };
    }
}
