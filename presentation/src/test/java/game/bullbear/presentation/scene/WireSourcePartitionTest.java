package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.news.NewsSourceId;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class WireSourcePartitionTest {
    @Test
    void lockedAndVisibleSourcesCoverTheCatalogWithoutOverlap() {
        var sources = EnumSet.noneOf(NewsSourceId.class);
        WireSample.VISIBLE.forEach(source -> assertTrue(sources.add(source.id())));
        WireSample.LOCKED.forEach(source -> assertTrue(sources.add(source)));
        assertEquals(EnumSet.allOf(NewsSourceId.class), sources);
    }
}
