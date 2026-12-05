package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ClearedStageRoutingTest {
    @Test
    void metEarlyStageUsesTheClearedMoment() {
        assertEquals(SceneId.CLEARED, StageOutcome.MET.closes(1));
        assertEquals("16", SceneId.CLEARED.frame());
    }
}
