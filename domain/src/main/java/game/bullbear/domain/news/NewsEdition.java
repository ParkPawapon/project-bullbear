package game.bullbear.domain.news;

import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.market.MarketImpact;
import game.bullbear.domain.market.MarketImpact.EventRef;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Trusted data. A player view must be projected from the edition. */
public final class NewsEdition {
    public enum Kind {
        PRIMARY,
        RELATED,
        EVENT
    }

    public record Article(
            NewsClaim claim,
            Kind kind,
            String cause,
            Optional<EventRef> event,
            Category category,
            String templateId,
            Text headline,
            boolean authentic,
            Optional<NewsRules.Severity> severity,
            int signedBps) {
        public Article {
            Objects.requireNonNull(claim);
            Objects.requireNonNull(kind);
            NewsRules.requireId(cause);
            NewsRules.requireId(templateId);
            Objects.requireNonNull(category);
            Objects.requireNonNull(headline);
            if (kind == Kind.PRIMARY) {
                int claimedSign = claim.polarity() == NewsClaim.Polarity.POSITIVE ? 1 : -1;
                NewsRules.requireRange(
                        Math.abs((long) signedBps),
                        1,
                        MarketImpact.MAX_ABSOLUTE_BPS,
                        "Primary impact");
                if (severity.isEmpty()
                        || Integer.signum(signedBps) != (authentic ? claimedSign : -claimedSign)) {
                    throw new IllegalArgumentException(
                            "Primary impact conflicts with authenticity");
                }
            } else if (signedBps != 0 || severity.isPresent()) {
                throw new IllegalArgumentException("A report cannot carry an independent impact");
            }
            if ((kind == Kind.EVENT) != event.isPresent()
                    || (kind == Kind.EVENT) != (category == Category.MARKET_EVENT)) {
                throw new IllegalArgumentException("Invalid event report");
            }
        }
    }

    private final RoundKey key;
    private final String rulesFingerprint;
    private final List<Article> articles;
    private final List<MarketImpact> impacts;

    NewsEdition(RoundKey key, NewsRules rules, List<Article> articles) {
        this.key = Objects.requireNonNull(key);
        this.rulesFingerprint = rules.fingerprint();
        NewsRules.requireRange(
                articles.size(),
                rules.settings().minArticles(),
                rules.settings().maxArticles(),
                "Publication count");
        this.articles = List.copyOf(articles);
        this.impacts = mapImpacts();
    }

    public RoundKey key() {
        return key;
    }

    public String rulesFingerprint() {
        return rulesFingerprint;
    }

    public List<Article> articles() {
        return articles;
    }

    public List<MarketImpact> impacts() {
        return impacts;
    }

    private List<MarketImpact> mapImpacts() {
        var handles = new HashSet<NewsClaim.Id>();
        var primaries = new HashMap<String, Article>();
        var impacts = new ArrayList<MarketImpact>();
        for (Article article : articles) {
            if (!handles.add(article.claim().id())) {
                throw new IllegalArgumentException("Duplicate publication handle");
            }
            switch (article.kind()) {
                case PRIMARY -> {
                    if (primaries.putIfAbsent(article.cause(), article) != null) {
                        throw new IllegalArgumentException("Duplicate operative cause");
                    }
                    impacts.add(
                            new MarketImpact(
                                    article.cause(),
                                    article.claim().stock(),
                                    article.signedBps(),
                                    MarketImpact.Channel.SENTIMENT,
                                    Optional.empty()));
                }
                case RELATED -> {
                    Article owner = primaries.get(article.cause());
                    if (owner == null
                            || owner.claim().stock() != article.claim().stock()
                            || (owner.claim().polarity() == article.claim().polarity())
                                    != (owner.authentic() == article.authentic())) {
                        throw new IllegalArgumentException(
                                "Related report conflicts with its cause");
                    }
                }
                case EVENT -> {
                    EventRef occurrence = article.event().orElseThrow();
                    if (!occurrence.round().equals(key)) {
                        throw new IllegalArgumentException(
                                "Event report refers to a different round");
                    }
                }
            }
        }
        impacts.sort(Comparator.comparing(MarketImpact::id));
        return List.copyOf(impacts);
    }
}
