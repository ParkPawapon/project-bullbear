package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CampaignVictoryBoundaryTest {
    @Test
    void onlyTheSeventhCompletedCampaignStageShowsVictory() {
        assertEquals(SceneId.CLEARED, StageOutcome.MET.closes(UiSession.STAGES - 1));
        assertEquals(SceneId.VICTORY, StageOutcome.MET.closes(UiSession.STAGES));
    }
}
