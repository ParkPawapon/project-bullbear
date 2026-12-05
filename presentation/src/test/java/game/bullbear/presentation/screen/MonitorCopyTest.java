package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class MonitorCopyTest {
    private final UiStrings strings = new UiStrings();

    @Test
    void theVoiceDependsOnWhetherThereIsASave() {
        assertNotEquals(
                MonitorScene.idleLine(strings, true), MonitorScene.idleLine(strings, false));
    }

    @Test
    void everyMenuItemHasLabelAndVoice() {
        for (String id : new String[] {MonitorScene.CONTINUE, MonitorScene.NEW}) {
            assertTrue(strings.has("terminal.menu." + id), id);
            assertTrue(strings.has("monitor.voice." + id), id);
        }
    }

    @Test
    void theCameraEndsWithTheMonitorFillingTheFrame() {
        // The design's top-left shift of -220 at 2.5x leaves the plate's bottom at -860.
        assertEquals(-375, Camera.pushedX());
        assertEquals(-860, Camera.pushedY());
    }
}
