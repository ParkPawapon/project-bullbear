package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VoidDeskSceneIdentityTest {
    @Test
    void theFailureDeskAndMonitorHaveDistinctSceneFrames() {
        assertEquals("17a", SceneId.VOID_DESK.frame());
        assertNotEquals(SceneId.GAME_OVER.frame(), SceneId.VOID_DESK.frame());
    }
}
