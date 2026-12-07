package game.bullbear.application.news;

import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.NewsEdition;
import game.bullbear.domain.news.NewsSourceId;
import java.util.List;
import java.util.OptionalInt;

/** Allowlisted player projections for a single locale. */
public record NewsView(
        RoundKey key,
        List<Article> articles,
        List<Source> sources,
        List<Observation> investigations) {
    public NewsView {
        articles = List.copyOf(articles);
        sources = List.copyOf(sources);
        investigations = List.copyOf(investigations);
    }

    public record Article(NewsClaim claim, Category category, String headline) {}

    static Article project(NewsEdition.Article article, Language language) {
        return new Article(
                article.claim(),
                publicCategory(article.category()),
                article.headline().select(language));
    }

    static Category publicCategory(Category category) {
        return category == Category.MARKET_EVENT ? Category.SECTOR : category;
    }

    public record Source(NewsSourceId id, String label, boolean accessible) {}

    public record Observation(Article article, boolean authentic) {}

    public record AcceptedEdition(RoundKey key, List<Observation> observations) {
        public AcceptedEdition {
            observations = List.copyOf(observations);
        }
    }

    public record Reputation(NewsSourceId source, long observedCorrect, long observedTotal) {
        public Reputation {
            if (observedCorrect < 0 || observedTotal < observedCorrect) {
                throw new IllegalArgumentException("Invalid observed accuracy counts");
            }
        }

        public OptionalInt observedAccuracyBps() {
            if (observedTotal == 0) {
                return OptionalInt.empty();
            }
            // Keep the record valid even for callers supplying the full long range.
            var scaled =
                    java.math.BigInteger.valueOf(observedCorrect)
                            .multiply(java.math.BigInteger.valueOf(10_000));
            var total = java.math.BigInteger.valueOf(observedTotal);
            return OptionalInt.of(scaled.add(total.shiftRight(1)).divide(total).intValueExact());
        }
    }

    public record History(List<AcceptedEdition> editions, List<Reputation> reputation) {
        public History {
            editions = List.copyOf(editions);
            reputation = List.copyOf(reputation);
        }
    }
}
