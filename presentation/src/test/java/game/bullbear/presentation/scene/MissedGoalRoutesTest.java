package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MissedGoalRoutesTest {
    @Test
    void earlyShortfallRoutesToGameOver() {
        assertEquals(SceneId.GAME_OVER, StageOutcome.SHORT.closes(1));
        assertEquals("17", SceneId.GAME_OVER.frame());
    }
}
