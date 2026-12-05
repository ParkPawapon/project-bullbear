package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import org.junit.jupiter.api.Test;

class LeftRoomTest {
    @Test
    void theDeadLineHoldsLongEnoughToComeBack() {
        assertTrue(LeftRoomScene.CLOSE_AFTER >= 2);
    }

    @Test
    void comingBackForgetsTheDoorAndTheQuestion() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.DOOR);
        flow.open(SceneId.LEFT_ROOM);
        flow.home();
        assertEquals(SceneId.DESK, flow.current());
        assertEquals(SceneId.DESK, flow.back());
    }

    @Test
    void theScreenSaysWhatHappens() {
        var strings = new UiStrings();
        assertEquals("The line goes dead.", strings.get("gone.line"));
        assertTrue(strings.has("gone.back"));
    }
}
