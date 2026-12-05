package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DoorConfirmationHistoryTest {
    @Test
    void dismissingTheDoorQuestionReturnsToTheDesk() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.DOOR);
        assertEquals(SceneId.DESK, flow.back());
        assertTrue(flow.atHome());
    }
}
