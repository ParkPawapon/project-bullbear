package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;

class RevealChartIsolationTest {
    @Test
    void aRendererCannotChangeLaterChartSamplesByEditingAPoint() {
        var first = RevealSample.points(StockId.STABLE);
        float original = first.getFirst()[1];
        first.getFirst()[1] = original + 1;
        assertEquals(original, RevealSample.points(StockId.STABLE).getFirst()[1]);
    }
}
