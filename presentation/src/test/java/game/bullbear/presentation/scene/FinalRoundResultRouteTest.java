package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FinalRoundResultRouteTest {
    @Test
    void finalResultKeepsItsOwnFrameInsteadOfOverwritingTheNormalResult() {
        assertEquals("12", SceneId.RESULT.frame());
        assertEquals("12a", SceneId.RESULT_FINAL.frame());
        assertNotEquals(SceneId.RESULT, SceneId.RESULT_FINAL);
    }
}
