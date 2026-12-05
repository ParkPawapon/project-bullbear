package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.application.catalog.GameDesignCatalog;
import game.bullbear.domain.news.NewsSourceId;
import game.bullbear.domain.stock.StockId;
import java.util.HashSet;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WireSampleTest {
    @Test
    void everyCatalogSourceIsEitherOnTheLineOrLocked() {
        var seen = new HashSet<NewsSourceId>();
        WireSample.VISIBLE.forEach(source -> assertTrue(seen.add(source.id())));
        WireSample.LOCKED.forEach(source -> assertTrue(seen.add(source)));
        assertEquals(new HashSet<>(new GameDesignCatalog().sourceIds()), seen);
        assertEquals(3, WireSample.VISIBLE.size());
    }

    @Test
    void claimsShowDirectionAndStock() {
        assertEquals("▲ STABLE", new WireSample.Story(StockId.STABLE, true).claim());
        assertEquals("▼ WILDCARD", new WireSample.Story(StockId.WILDCARD, false).claim());
        WireSample.VISIBLE.forEach(source -> assertEquals(2, source.stories().size()));
    }

    @Test
    void newsIsTheTaskbarsWireApp() {
        assertEquals(
                Optional.of(SceneId.NEWS),
                SceneId.forApp(game.bullbear.presentation.navigation.Route.NEWS));
        assertEquals("08", SceneId.NEWS.frame());
    }
}
