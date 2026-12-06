package game.bullbear.application.news;

import static game.bullbear.application.news.NewsTestFixtures.*;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.news.HeadlineCatalog.Language.TH;
import static game.bullbear.domain.news.NewsSourceId.*;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.application.market.MarketRandom;
import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketSnapshot;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.NewsDraws;
import game.bullbear.domain.news.NewsEdition;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsSourceId;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class NewsRoundSessionTest {

    private static final NewsRules RULES = NewsTuning.provisional();
    private static final MarketRules MARKET = MarketTuning.provisional();
    private static final Set<NewsSourceId> INITIAL = Set.of(A, B, C);

    @Test
    void goldenAddressedDrawsEditionAndMarketReturnsReplayAcrossOperatingSystems() {
        assertEquals(
                "12db881ca199d79a4cbb0aaae4fa38e194753d2810321939784b97ccf06d0913",
                RULES.fingerprint());
        var random =
                new AddressedRandom("bullbear-news-rng-v1", Long.MIN_VALUE, RULES.fingerprint());
        // Independently calculated with SHA-256 and java.util.Random's specified 48-bit LCG.
        assertEquals(0, random.draw(1, NewsDraws.Channel.COUNT, "", 0, 4));
        assertEquals(97, random.draw(1, NewsDraws.Channel.SOURCE, "", 0, 100));
        assertEquals(1, random.draw(1, NewsDraws.Channel.TARGET, "", 0, 5));
        assertEquals(2200, random.draw(1, NewsDraws.Channel.TRUTH, "E", 0, 10000));
        var owner = new NewsRoundSession(RUN, Long.MIN_VALUE, gameRules(INITIAL), MARKET, RULES);
        var key = key(1);
        owner.prepare(key);
        var articles = owner.edition(key).articles();
        assertEquals(
                List.of(
                        "n1-0c45895c16bd8fa211d4ff543eb87fe1",
                        "n1-2f18d3170f767c570a1213ac26a3ccc4",
                        "n1-1b6b23ae02fb3a3e08151c8e24ba174e"),
                articles.stream().map(a -> a.claim().id().value()).toList());
        assertEquals(
                List.of("outage", "contract-yes", "analyst-up"),
                articles.stream().map(NewsEdition.Article::templateId).toList());
        assertEquals(
                List.of(-900, 600, 600),
                articles.stream().map(NewsEdition.Article::signedBps).toList());
        assertEquals(
                List.of(327, -829, -64, 1451, 1654),
                owner.resolve(key).market().proposedRound().moves().values().stream()
                        .map(MarketSnapshot.PriceMove::returnBps)
                        .toList());
    }

    @Test
    void hiddenIndependentEffectsReachTheRealMarketWhileProjectionsExcludeThem() {
        var owner = new NewsRoundSession(RUN, 42, gameRules(INITIAL), MARKET, RULES);
        var key = key(1);
        owner.prepare(key);
        var edition = owner.edition(key);
        assertTrue(edition.articles().stream().anyMatch(a -> INITIAL.contains(a.claim().source())));
        var hidden =
                edition.articles().stream()
                        .filter(a -> !INITIAL.contains(a.claim().source()))
                        .toList();
        var hiddenPrimary =
                hidden.stream()
                        .filter(a -> a.kind() == NewsEdition.Kind.PRIMARY)
                        .findFirst()
                        .orElseThrow();
        assertEquals(0, owner.marketView().sequence());
        assertTrue(owner.history(EN).editions().isEmpty());

        var view = owner.view(key, EN);
        var thai = owner.view(key, TH);
        assertEquals(
                view.articles().stream().map(NewsView.Article::claim).toList(),
                thai.articles().stream().map(NewsView.Article::claim).toList());
        assertNotEquals(
                view.articles().getFirst().headline(), thai.articles().getFirst().headline());
        assertEquals(
                Set.of(A, B, C),
                Set.copyOf(
                        view.sources().stream()
                                .filter(NewsView.Source::accessible)
                                .map(NewsView.Source::id)
                                .toList()));
        for (var article : hidden) {
            assertFalse(view.toString().contains(article.claim().id().value()));
            assertFalse(thai.toString().contains(article.claim().id().value()));
        }
        assertFalse(view.toString().contains(hiddenPrimary.cause()));
        assertFalse(view.toString().contains(RULES.fingerprint()));
        assertFalse(view.toString().contains("signedBps"));
        assertFalse(view.toString().contains("authentic"));
        assertEquals(
                view.articles().getFirst(),
                owner.article(key, view.articles().getFirst().claim().id(), EN));
        var forbidden =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> owner.article(key, hiddenPrimary.claim().id(), EN));
        var missing =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> owner.article(key, new NewsClaim.Id("unknown"), EN));
        assertEquals(missing.getMessage(), forbidden.getMessage());
        assertNull(forbidden.getCause());
        assertThrows(UnsupportedOperationException.class, () -> view.articles().clear());
        assertThrows(UnsupportedOperationException.class, () -> view.sources().clear());

        var market = new MarketEngine(MARKET);
        var background = market.prepare(market.initial(RUN), key, new MarketRandom(42, MARKET));
        var baseline = market.resolve(background, List.of());
        var visibleOnly =
                market.resolve(
                        background,
                        edition.impacts().stream()
                                .filter(
                                        i ->
                                                edition.articles().stream()
                                                        .anyMatch(
                                                                a ->
                                                                        a.cause().equals(i.id())
                                                                                && INITIAL.contains(
                                                                                        a.claim()
                                                                                                .source())))
                                .toList());
        var result = owner.resolve(key).market();
        assertEquals(edition.impacts(), owner.edition(key).impacts());
        assertEquals(
                market.resolve(background, edition.impacts()).attribution(), result.attribution());
        assertNotEquals(visibleOnly.attribution(), result.attribution());
        assertNotEquals(visibleOnly.proposedRound().moves(), result.proposedRound().moves());
        StockId stock = hiddenPrimary.claim().stock();
        assertEquals(
                baseline.attribution().get(stock).eventBps(),
                result.attribution().get(stock).eventBps());
        assertEquals(0, owner.marketView().sequence());
        assertTrue(owner.history(EN).editions().isEmpty());
    }

    @Test
    void allHiddenRoundProjectsAnEmptyEditionButStillChangesTheMarket() {
        long seed = 46;
        var key = key(1);
        var owner = new NewsRoundSession(RUN, seed, gameRules(INITIAL), MARKET, RULES);
        owner.prepare(key);
        assertFalse(owner.edition(key).impacts().isEmpty());
        assertTrue(owner.view(key, EN).articles().isEmpty());
        assertTrue(owner.view(key, TH).articles().isEmpty());
        var market = new MarketEngine(MARKET);
        var background = market.prepare(market.initial(RUN), key, new MarketRandom(seed, MARKET));
        var baseline = market.resolve(background, List.of());
        var result = owner.resolve(key);
        assertNotEquals(baseline.proposedRound().moves(), result.market().proposedRound().moves());
        owner.accept(result);
        assertTrue(owner.history(EN).editions().getFirst().observations().isEmpty());
        assertTrue(owner.history(EN).reputation().stream().allMatch(s -> s.observedTotal() == 0));
    }

    @Test
    void changedEntitlementsAndLocaleCannotRerollAndNewRunHasNoHistory() {
        var left = new NewsRoundSession(RUN, -12, gameRules(INITIAL), MARKET, RULES);
        var right = new NewsRoundSession(RUN, -12, gameRules(Set.of(A, D, E)), MARKET, RULES);
        var ids = new HashSet<NewsClaim.Id>();
        for (int ordinal = 1; ordinal <= 6; ordinal++) {
            var key = key(ordinal);
            left.prepare(key);
            right.prepare(key);
            var frozen = left.edition(key);
            assertEquals(frozen.articles(), right.edition(key).articles());
            assertEquals(frozen.impacts(), right.edition(key).impacts());
            frozen.articles().forEach(article -> assertTrue(ids.add(article.claim().id())));
            left.view(key, TH);
            left.view(key, EN);
            left.prepare(key);
            assertSame(frozen, left.edition(key));
            var lp = left.resolve(key);
            var rp = right.resolve(key);
            assertSame(lp, left.resolve(key));
            assertEquals(lp.market().attribution(), rp.market().attribution());
            assertEquals(left.accept(lp), right.accept(rp));
        }
        assertNotEquals(left.history(EN), right.history(EN));
        var fresh = new NewsRoundSession(new RunId(2), -12, gameRules(INITIAL), MARKET, RULES);
        assertEquals(0, fresh.marketView().sequence());
        assertTrue(fresh.history(EN).editions().isEmpty());
        assertTrue(
                fresh.history(EN).reputation().stream()
                        .allMatch(s -> s.observedAccuracyBps().isEmpty()));
    }

    @Test
    void onlyCurrentProposalsAdvanceBothStatesExactlyOnceAndEvictWithLifetimeCounts() {
        var rules =
                new NewsRules(
                        RULES.version(),
                        new NewsRules.Settings(3, 6, 2500, 2000, 3),
                        RULES.sources(),
                        RULES.severities(),
                        RULES.catalog());
        var owner = new NewsRoundSession(RUN, 0, gameRules(INITIAL), MARKET, rules);
        var separate = new NewsRoundSession(RUN, 1, gameRules(INITIAL), MARKET, RULES);
        separate.prepare(key(1));
        var foreign = separate.resolve(key(1));
        assertThrows(IllegalArgumentException.class, () -> owner.accept(foreign));
        assertThrows(IllegalArgumentException.class, () -> owner.accept(null));
        assertThrows(IllegalArgumentException.class, () -> owner.resolve(key(1)));
        assertThrows(
                IllegalArgumentException.class,
                () -> owner.prepare(new RoundKey(new RunId(2), 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> owner.prepare(key(2)));

        var observed = new EnumMap<NewsSourceId, Integer>(NewsSourceId.class);
        NewsRoundSession.Proposal first = null;
        for (int ordinal = 1; ordinal <= 30; ordinal++) {
            var key = key(ordinal);
            owner.prepare(key);
            if (ordinal > 1) {
                var stale = first;
                assertThrows(IllegalArgumentException.class, () -> owner.accept(stale));
            }
            var edition = owner.edition(key);
            for (var article : edition.articles()) {
                if (article.kind() == NewsEdition.Kind.PRIMARY
                        && INITIAL.contains(article.claim().source())) {
                    observed.merge(article.claim().source(), 1, Integer::sum);
                }
            }
            var proposed = owner.resolve(key);
            if (ordinal == 1) {
                first = proposed;
            }
            var projected = owner.view(key, EN);
            var current = owner.accept(proposed);
            assertEquals(ordinal, current.sequence());
            assertEquals(key, current.history().getLast().key());
            var history = owner.history(EN);
            assertEquals(Math.min(ordinal, 3), history.editions().size());
            assertEquals(key(Math.max(ordinal - 2, 1)), history.editions().getFirst().key());
            var accepted = history.editions().getLast();
            assertEquals(
                    projected.articles(),
                    accepted.observations().stream().map(NewsView.Observation::article).toList());
            for (var observation : accepted.observations()) {
                assertTrue(INITIAL.contains(observation.article().claim().source()));
                assertNotEquals(Category.MARKET_EVENT, observation.article().category());
                assertEquals(
                        edition.articles().stream()
                                .filter(a -> a.claim().equals(observation.article().claim()))
                                .findFirst()
                                .orElseThrow()
                                .authentic(),
                        observation.authentic());
            }
            assertThrows(IllegalArgumentException.class, () -> owner.accept(proposed));
            assertThrows(IllegalArgumentException.class, () -> owner.view(key, EN));
            assertSame(current, owner.marketView());
        }
        var history = owner.history(EN);
        assertEquals(3, history.editions().size());
        for (var reputation : history.reputation()) {
            assertEquals(
                    observed.getOrDefault(reputation.source(), 0).longValue(),
                    reputation.observedTotal());
        }
        assertThrows(UnsupportedOperationException.class, () -> history.editions().clear());
        assertThrows(UnsupportedOperationException.class, () -> history.reputation().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> history.editions().getLast().observations().clear());
    }

    @Test
    void detachedAcceptancePreservesTheLiveOwnerUntilItsSuccessorIsChosen() {
        var owner = new NewsRoundSession(RUN, 42, gameRules(INITIAL), MARKET, RULES);
        var foreign = new NewsRoundSession(RUN, 42, gameRules(INITIAL), MARKET, RULES);
        var key = key(1);
        owner.prepare(key);
        foreign.prepare(key);
        var originalMarket = owner.marketView();
        var originalHistory = owner.history(EN);
        assertThrows(
                IllegalArgumentException.class, () -> owner.afterAcceptance(foreign.resolve(key)));
        var proposal = owner.resolve(key);
        var successor = owner.afterAcceptance(proposal);
        assertSame(originalMarket, owner.marketView());
        assertEquals(originalHistory, owner.history(EN));
        assertEquals(1, successor.marketView().sequence());
        assertEquals(successor.history(EN).editions().getLast(), successor.latestObservation(EN));
        assertThrows(IllegalArgumentException.class, () -> successor.afterAcceptance(proposal));
        assertEquals(successor.marketView(), owner.afterAcceptance(proposal).marketView());
        successor.prepare(key(2));
        var next = successor.afterAcceptance(successor.resolve(key(2)));
        assertEquals(2, next.marketView().sequence());
        assertEquals(2, next.history(EN).editions().size());
        assertEquals(1, successor.marketView().sequence());
    }

    @Test
    void realMarketNumericalFailurePreservesFrozenEditionAndAcceptedNews() {
        var original = MARKET.settings();
        var settings =
                new MarketRules.Settings(
                        10000,
                        original.initialRegime(),
                        original.commonAmplitudeBps(),
                        original.momentumCapBps(),
                        original.eventCapBps(),
                        original.newsCapBps(),
                        original.minReturnBps(),
                        original.maxReturnBps(),
                        original.historyCapacity());
        var limited =
                new MarketRules(
                        "lower-limit",
                        settings,
                        MARKET.profiles(),
                        List.copyOf(MARKET.regimes().values()),
                        MARKET.events());
        var owner = new NewsRoundSession(RUN, 42, gameRules(INITIAL), limited, RULES);
        var key = key(1);
        owner.prepare(key);
        var frozen = owner.edition(key);
        var accepted = owner.marketView();
        var before = owner.history(EN);
        assertThrows(ArithmeticException.class, () -> owner.resolve(key));
        assertThrows(ArithmeticException.class, () -> owner.resolve(key));
        assertSame(frozen, owner.edition(key));
        assertSame(accepted, owner.marketView());
        assertEquals(before, owner.history(EN));
    }

    @Test
    void accuracyRoundingUnknownAndIntegerBoundsRemainStable() {
        assertEquals(6667, new NewsView.Reputation(A, 2, 3).observedAccuracyBps().orElseThrow());
        assertEquals(0, new NewsView.Reputation(A, 0, 3).observedAccuracyBps().orElseThrow());
        assertEquals(
                10000,
                new NewsView.Reputation(B, Long.MAX_VALUE, Long.MAX_VALUE)
                        .observedAccuracyBps()
                        .orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new NewsView.Reputation(B, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new NewsView.Reputation(B, 2, 1));
    }

    @Test
    void addressedRandomRejectsMalformedNamespacesAndAddresses() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new AddressedRandom("", 1, RULES.fingerprint()));
        assertThrows(IllegalArgumentException.class, () -> new AddressedRandom("news", 1, "abcd"));
        var random = new AddressedRandom("news", 1, RULES.fingerprint());
        assertThrows(
                IllegalArgumentException.class,
                () -> random.draw(1, NewsDraws.Channel.COUNT, "", 0, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> random.draw(1, NewsDraws.Channel.COUNT, "", -1, 2));
        assertThrows(
                IllegalArgumentException.class,
                () -> random.draw(0, NewsDraws.Channel.COUNT, "", 0, 2));
    }
}
