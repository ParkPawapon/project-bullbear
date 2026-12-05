package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PaidDeskReplayNavigationTest {
    @Test
    void aPaidDeskReplayCanReturnWithoutReenteringStageReview() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.PAID_DESK);
        flow.replace(SceneId.VICTORY);
        flow.replace(SceneId.PAID_DESK);
        assertEquals(SceneId.DESK, flow.back());
    }
}
