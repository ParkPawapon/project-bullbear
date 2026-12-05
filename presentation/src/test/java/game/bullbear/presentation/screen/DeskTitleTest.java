package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.scene.Lens;
import org.junit.jupiter.api.Test;

class DeskTitleTest {
    @Test
    void aBoxIsCentredOnTheDesignsLineBox() {
        // A 76-unit line box at the top 52 has its middle 90 below the top of the frame.
        assertEquals(720 - 90 - 50, DeskScene.centredOn(52, 76, 100), 1e-4);
        assertEquals(720 - 90 - 38, DeskScene.centredOn(52, 76, 76), 1e-4);
    }

    @Test
    void onlyTheCleanLensIsSmooth() {
        assertTrue(Lens.FINE.dithered());
        assertTrue(Lens.CHUNKY.dithered());
        assertFalse(Lens.OFF.dithered());
        assertEquals(Lens.FINE, Lens.OFF.next());
    }
}
