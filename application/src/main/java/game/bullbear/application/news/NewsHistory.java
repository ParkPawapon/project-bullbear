package game.bullbear.application.news;

import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import game.bullbear.domain.news.NewsEdition;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsSourceId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class NewsHistory {
    private final List<Edition> editions;
    private final Map<NewsSourceId, NewsView.Reputation> reputation;

    private record Observation(
            NewsClaim claim, Category category, Text headline, boolean authentic) {
        NewsView.Observation project(Language language) {
            return new NewsView.Observation(
                    new NewsView.Article(claim, category, headline.select(language)), authentic);
        }
    }

    private record Edition(RoundKey key, List<Observation> observations) {
        NewsView.AcceptedEdition project(Language language) {
            return new NewsView.AcceptedEdition(
                    key, observations.stream().map(o -> o.project(language)).toList());
        }
    }

    static NewsHistory empty() {
        var totals = new EnumMap<NewsSourceId, NewsView.Reputation>(NewsSourceId.class);
        for (NewsSourceId source : NewsRules.SOURCES) {
            totals.put(source, new NewsView.Reputation(source, 0, 0));
        }
        return new NewsHistory(List.of(), totals);
    }

    private NewsHistory(List<Edition> editions, Map<NewsSourceId, NewsView.Reputation> reputation) {
        this.editions = List.copyOf(editions);
        this.reputation = Map.copyOf(reputation);
    }

    NewsHistory append(NewsEdition edition, Set<NewsSourceId> authorized, int capacity) {
        var observations = new ArrayList<Observation>();
        var totals = new EnumMap<>(reputation);
        for (NewsEdition.Article article : edition.articles()) {
            NewsSourceId source = article.claim().source();
            if (authorized.contains(source)) {
                observations.add(
                        new Observation(
                                article.claim(),
                                NewsView.publicCategory(article.category()),
                                article.headline(),
                                article.authentic()));
                if (article.kind() == NewsEdition.Kind.PRIMARY) {
                    var prior = totals.get(source);
                    totals.put(
                            source,
                            new NewsView.Reputation(
                                    source,
                                    Math.addExact(
                                            prior.observedCorrect(), article.authentic() ? 1 : 0),
                                    Math.incrementExact(prior.observedTotal())));
                }
            }
        }
        var retained =
                new ArrayList<>(
                        editions.subList(
                                Math.max(editions.size() + 1 - capacity, 0), editions.size()));
        retained.add(new Edition(edition.key(), List.copyOf(observations)));
        return new NewsHistory(retained, totals);
    }

    NewsView.History project(Language language) {
        return new NewsView.History(
                editions.stream().map(e -> e.project(language)).toList(),
                NewsRules.SOURCES.stream().map(reputation::get).toList());
    }

    NewsView.AcceptedEdition latest(Language language) {
        return editions.getLast().project(language);
    }
}
