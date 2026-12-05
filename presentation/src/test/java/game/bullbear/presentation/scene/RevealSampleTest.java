package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RevealSampleTest {
    @ParameterizedTest
    @EnumSource(StockId.class)
    void everyStockHasALineAcrossTheWholeBox(StockId stock) {
        var points = RevealSample.points(stock);
        assertEquals(10, points.size());
        assertEquals(0, points.getFirst()[0]);
        assertEquals(RevealSample.WIDTH, points.getLast()[0], 1e-4);
        for (float[] point : points) {
            assertTrue(point[1] >= 0 && point[1] <= RevealSample.HEIGHT, stock.name());
        }
    }

    @Test
    void theRevealFollowsTheConfirmation() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.CONFIRM);
        flow.open(SceneId.REVEAL);
        assertEquals("11", SceneId.REVEAL.frame());
        assertEquals(SceneId.CONFIRM, flow.back());
    }
}
