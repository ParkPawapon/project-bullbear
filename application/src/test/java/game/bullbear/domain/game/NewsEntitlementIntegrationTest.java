package game.bullbear.domain.game;

import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.news.NewsSourceId.*;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.application.news.NewsRoundSession;
import game.bullbear.application.news.NewsView;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsTuning;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class NewsEntitlementIntegrationTest {
    @Test
    void realUnlockChangesOnlyProjectionAndPostLockUnlockDoesNotRevealPastTruth() {
        var rules = NewsTuning.provisional();
        var gameRules =
                new GameRules(
                        List.of(
                                new CoinAmount(1),
                                new CoinAmount(2),
                                new CoinAmount(3),
                                new CoinAmount(4),
                                new CoinAmount(5),
                                new CoinAmount(6),
                                new CoinAmount(7)),
                        new CoinAmount(100),
                        SpecialCurrencyAmount.ZERO,
                        Set.of(A, B, C),
                        1,
                        1);
        var runId = new RunId(1);
        var key = new RoundKey(runId, 1, 1);
        var catalog =
                new GameCatalog(
                        rules.sources().stream().map(NewsRules.Source::definition).toList(),
                        List.of());
        var game = GameRun.start(runId, gameRules, catalog);
        game.enter(new RoundEntry(key, CoinAmount.ZERO, CoinAmount.ZERO, List.of()));

        var owner =
                NewsRoundSession.withGameAccess(runId, 42, game, MarketTuning.provisional(), rules);
        var comparison =
                new NewsRoundSession(runId, 42, gameRules, MarketTuning.provisional(), rules);
        owner.prepare(key);
        comparison.prepare(key);
        var baseline = owner.view(key, EN);
        assertTrue(baseline.articles().stream().noneMatch(a -> a.claim().source() == D));
        game.unlockSource(key, D);
        var unlocked = owner.view(key, EN);
        assertTrue(unlocked.articles().containsAll(baseline.articles()));
        assertTrue(unlocked.articles().stream().anyMatch(a -> a.claim().source() == D));
        var resolved = owner.resolve(key);
        game.unlockSource(key, E);
        var authoritative = game.snapshot();
        assertEquals(Set.of(A, B, C, D, E), authoritative.visibleSources());
        assertEquals(unlocked, owner.view(key, EN));
        assertTrue(owner.history(EN).editions().isEmpty());

        assertEquals(comparison.accept(comparison.resolve(key)), owner.accept(resolved));
        assertEquals(authoritative, game.snapshot());
        var history = owner.history(EN).editions().getFirst();
        assertEquals(
                unlocked.articles(),
                history.observations().stream().map(NewsView.Observation::article).toList());
        assertTrue(
                history.observations().stream().noneMatch(a -> a.article().claim().source() == E));
        var next = new RoundKey(runId, 1, 2);
        owner.prepare(next);
        assertThrows(IllegalArgumentException.class, () -> owner.view(next, EN));
        assertThrows(IllegalArgumentException.class, () -> owner.resolve(next));
        assertEquals(1, owner.marketView().sequence());
        assertEquals(authoritative, game.snapshot());
    }
}
