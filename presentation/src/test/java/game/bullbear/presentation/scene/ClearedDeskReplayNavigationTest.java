package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ClearedDeskReplayNavigationTest {
    @Test
    void replacingReplayAndItsDeskLeavesOneReturnDestination() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.CLEARED);
        flow.replace(SceneId.CLEARED_DESK);
        flow.replace(SceneId.CLEARED);
        flow.replace(SceneId.CLEARED_DESK);
        assertEquals(SceneId.DESK, flow.back());
    }
}
