package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import org.junit.jupiter.api.Test;

class DoorCopyTest {
    @Test
    void theDoorAsksWithBothAnswers() {
        var strings = new UiStrings();
        for (String key : new String[] {"voice", "title", "note", "stay", "leave"}) {
            assertTrue(strings.has("door." + key), key);
        }
        assertEquals("Hang up and leave?", strings.get("door.title"));
    }

    @Test
    void stayingReturnsToTheDesk() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.DOOR);
        assertEquals(SceneId.DESK, flow.back());
    }
}
