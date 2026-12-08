package game.bullbear.domain.news;

import game.bullbear.domain.charm.CharmEffects;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.NewsClaim.Polarity;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.market.MarketEngine.EventOccurrence;
import game.bullbear.domain.market.MarketEngine.PreparedRound;
import game.bullbear.domain.market.MarketImpact;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.HeadlineCatalog.Pattern;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import game.bullbear.domain.news.NewsDraws.Channel;
import game.bullbear.domain.news.NewsEdition.Article;
import game.bullbear.domain.news.NewsEdition.Kind;
import game.bullbear.domain.news.NewsRules.Source;
import game.bullbear.domain.stock.StockId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToIntFunction;

/** Builds a complete edition without allocation, visibility, balance or future returns. */
public final class NewsEngine {
    private final NewsRules rules;
    private final CharmEffects effects;

    private record Premise(StockId stock, String key) {}

    private record RelatedPrimary(Article article, Pattern pattern, Pattern opposite) {}

    public NewsEngine(NewsRules rules) {
        this(rules, new CharmEffects(List.of()));
    }

    public NewsEngine(NewsRules rules, CharmEffects effects) {
        this.rules = Objects.requireNonNull(rules);
        this.effects = Objects.requireNonNull(effects);
    }

    public NewsEdition prepare(PreparedRound market, NewsDraws draws) {
        return prepare(market, draws, StageProfile.NONE);
    }

    public NewsEdition prepare(PreparedRound market, NewsDraws draws, StageProfile pressure) {
        var key = market.planning().key();
        var settings = rules.settings();
        int count =
                settings.minArticles()
                        + draw(
                                draws,
                                key,
                                Channel.COUNT,
                                "",
                                0,
                                settings.maxArticles() - settings.minArticles() + 1);
        count =
                effects.articleCount(
                        Math.max(settings.minArticles(), count - pressure.fewerBaseReports()),
                        settings.maxArticles());
        int relatedChance =
                Math.min(
                        settings.relatedChanceBps() + pressure.relatedBonusBps(),
                        NewsRules.BASIS - settings.eventChanceBps());
        List<Article> articles = new ArrayList<>(count);
        Set<Premise> used = new HashSet<>();
        List<RelatedPrimary> related = new ArrayList<>();
        Optional<EventOccurrence> event =
                market.event().filter(e -> rules.catalog().covers(e.definition()));
        event.ifPresent(
                e ->
                        e.definition()
                                .targets()
                                .forEach(
                                        stock ->
                                                used.add(
                                                        new Premise(
                                                                stock,
                                                                HeadlineCatalog.eventPremise(
                                                                        e.definition().id())))));
        for (int slot = 0; slot < count; slot++) {
            int sourceDraw = draw(draws, key, Channel.SOURCE, "", slot, rules.sourceWeight());
            Source source = weighted(rules.sources(), Source::weight, sourceDraw);
            NewsClaim.Id id = publicHandle(key, draws, slot);
            int reportChoice = draw(draws, key, Channel.FOLLOWUP, "", slot, NewsRules.BASIS);
            if (slot > 0 && reportChoice < relatedChance && !related.isEmpty()) {
                RelatedPrimary earlier =
                        related.get(
                                draw(
                                        draws,
                                        key,
                                        Channel.RELATED_PRIMARY,
                                        "",
                                        slot,
                                        related.size()));
                articles.add(relatedReport(key, draws, slot, id, source, earlier));
            } else if (slot > 0
                    && reportChoice >= relatedChance
                    && reportChoice < relatedChance + settings.eventChanceBps()
                    && event.isPresent()) {
                articles.add(eventReport(key, draws, slot, id, source, event.orElseThrow()));
            } else {
                StockId stock =
                        MarketRules.STOCKS.get(
                                draw(
                                        draws,
                                        key,
                                        Channel.TARGET,
                                        "",
                                        slot,
                                        MarketRules.STOCKS.size()));
                Polarity direction =
                        draw(draws, key, Channel.DIRECTION, stock.name(), slot, 2) == 0
                                ? Polarity.POSITIVE
                                : Polarity.NEGATIVE;
                Pattern pattern = selectPattern(key, draws, slot, stock, direction, used);
                used.add(new Premise(stock, pattern.proposition()));
                Article primary = primary(key, draws, slot, id, source, stock, pattern);
                articles.add(primary);
                rules.catalog()
                        .opposite(pattern)
                        .ifPresent(
                                opposite ->
                                        related.add(
                                                new RelatedPrimary(primary, pattern, opposite)));
            }
        }
        return new NewsEdition(key, rules, articles);
    }

    private Pattern selectPattern(
            RoundKey key,
            NewsDraws draws,
            int slot,
            StockId stock,
            Polarity direction,
            Set<Premise> used) {
        List<Pattern> eligible =
                rules.catalog().selectable().stream()
                        .filter(
                                p ->
                                        p.direction() == direction
                                                && p.targets().contains(stock)
                                                && !used.contains(
                                                        new Premise(stock, p.proposition())))
                        .toList();
        List<Category> categories = eligible.stream().map(Pattern::category).distinct().toList();
        Category category =
                categories.get(
                        draw(draws, key, Channel.CATEGORY, stock.name(), slot, categories.size()));
        List<Pattern> choices = eligible.stream().filter(p -> p.category() == category).toList();
        return choices.get(
                draw(draws, key, Channel.TEMPLATE, category.name(), slot, choices.size()));
    }

    private Article primary(
            RoundKey key,
            NewsDraws draws,
            int slot,
            NewsClaim.Id id,
            Source source,
            StockId stock,
            Pattern pattern) {
        boolean authentic = accurate(key, draws, slot, source);
        var severity =
                weighted(
                        rules.severities(),
                        NewsRules.Severity::weight,
                        draw(draws, key, Channel.SEVERITY, "", slot, rules.severityWeight()));
        int magnitude =
                effects.magnitude(
                        source.id(),
                        NewsRules.magnitude(source, severity),
                        MarketImpact.MAX_ABSOLUTE_BPS);
        int claimedSign = pattern.direction() == Polarity.POSITIVE ? 1 : -1;
        int impact = (authentic ? claimedSign : -claimedSign) * magnitude;
        return new Article(
                new NewsClaim(id, source.id(), stock, pattern.direction()),
                Kind.PRIMARY,
                "signal-" + key.ordinal() + "-" + slot,
                Optional.empty(),
                pattern.category(),
                pattern.id(),
                render(pattern, stock),
                authentic,
                Optional.of(severity),
                impact);
    }

    private Article relatedReport(
            RoundKey key,
            NewsDraws draws,
            int slot,
            NewsClaim.Id id,
            Source source,
            RelatedPrimary earlier) {
        Article owner = earlier.article();
        boolean authentic = accurate(key, draws, slot, source);
        Pattern reported = authentic == owner.authentic() ? earlier.pattern() : earlier.opposite();
        StockId stock = owner.claim().stock();
        return new Article(
                new NewsClaim(id, source.id(), stock, reported.direction()),
                Kind.RELATED,
                owner.cause(),
                Optional.empty(),
                reported.category(),
                reported.id(),
                render(reported, stock),
                authentic,
                Optional.empty(),
                0);
    }

    private Article eventReport(
            RoundKey key,
            NewsDraws draws,
            int slot,
            NewsClaim.Id id,
            Source source,
            EventOccurrence event) {
        List<StockId> targets =
                MarketRules.STOCKS.stream().filter(event.definition().targets()::contains).toList();
        StockId stock =
                targets.get(
                        draw(
                                draws,
                                key,
                                Channel.EVENT_TARGET,
                                event.definition().id(),
                                slot,
                                targets.size()));
        boolean authentic = accurate(key, draws, slot, source);
        String eventId = event.definition().id();
        Pattern reported = rules.catalog().eventTopics().get(eventId).pattern(eventId, authentic);
        return new Article(
                new NewsClaim(id, source.id(), stock, reported.direction()),
                Kind.EVENT,
                "event-" + key.ordinal(),
                Optional.of(event.reference()),
                Category.MARKET_EVENT,
                reported.id(),
                render(reported, stock),
                authentic,
                Optional.empty(),
                0);
    }

    private boolean accurate(RoundKey key, NewsDraws draws, int slot, Source source) {
        return draw(draws, key, Channel.TRUTH, source.id().name(), slot, NewsRules.BASIS)
                < effects.credibility(source.id(), source.definition().credibilityBasisPoints());
    }

    private static Text render(Pattern pattern, StockId stock) {
        return new Text(pattern.headline(stock, Language.EN), pattern.headline(stock, Language.TH));
    }

    private static NewsClaim.Id publicHandle(RoundKey key, NewsDraws draws, int slot) {
        var hex = HexFormat.of();
        StringBuilder id = new StringBuilder("n").append(key.ordinal()).append('-');
        for (String part : List.of("a", "b", "c", "d")) {
            id.append(
                    hex.toHexDigits(draw(draws, key, Channel.PUBLIC_HANDLE, part, slot, 1 << 30)));
        }
        return new NewsClaim.Id(id.toString());
    }

    private static int draw(
            NewsDraws draws, RoundKey key, Channel channel, String subject, int slot, int bound) {
        int draw = draws.draw(key.ordinal(), channel, subject, slot, bound);
        NewsRules.requireRange(draw, 0, bound - 1L, "News draw");
        return draw;
    }

    private static <T> T weighted(List<T> entries, ToIntFunction<T> weight, int draw) {
        int cumulative = 0;
        for (T entry : entries) {
            cumulative += weight.applyAsInt(entry);
            if (draw < cumulative) {
                return entry;
            }
        }
        throw new IllegalStateException("News weights do not cover the draw");
    }
}
