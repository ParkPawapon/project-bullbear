package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LeavePreviewHistoryTest {
    @Test
    void returningFromTheExitPreviewClearsItsHistory() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.DOOR);
        flow.open(SceneId.LEFT_ROOM);
        flow.home();
        assertEquals(SceneId.DESK, flow.back());
    }
}
