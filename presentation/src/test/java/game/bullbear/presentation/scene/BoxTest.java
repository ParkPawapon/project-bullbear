package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BoxTest {
    @Test
    void convertsTheTopLeftFrameToStageCoordinates() {
        var box = new Box(194, 66, 368, 310);
        assertEquals(344, box.stageY());
        assertEquals(new Box(204, 76, 368, 310), box.offset(10, 10));
    }

    @Test
    void containsItsTopLeftButNotItsFarEdges() {
        var box = new Box(10, 20, 30, 40);
        assertTrue(box.contains(10, 20));
        assertTrue(box.contains(39.9f, 59.9f));
        assertFalse(box.contains(40, 30));
        assertFalse(box.contains(20, 60));
    }

    @Test
    void rejectsNegativeOrUnboundedSizes() {
        assertThrows(IllegalArgumentException.class, () -> new Box(0, 0, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Box(0, 0, 1, Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Box(Float.NaN, 0, 1, 1));
        assertThrows(
                IllegalArgumentException.class, () -> new Box(0, Float.POSITIVE_INFINITY, 1, 1));
    }
}
