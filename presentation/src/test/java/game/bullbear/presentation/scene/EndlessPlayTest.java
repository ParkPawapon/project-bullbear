package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EndlessPlayTest {
    @Test
    void roundsOpenNormallyUntilTheCampaignIsWon() {
        var session = new UiSession();
        for (int stage = 1; stage < UiSession.STAGES; stage++) {
            assertEquals(SceneId.ROUND_START, session.roundOpens());
            session.nextStage();
        }
        assertFalse(session.endless());
        session.nextStage();
        assertTrue(session.endless());
        assertEquals(SceneId.ENDLESS, session.roundOpens());
    }

    @Test
    void endlessStagesAreClearedNotWonAgain() {
        assertEquals(SceneId.CLEARED, StageOutcome.MET.closes(UiSession.STAGES + 1));
        assertEquals(SceneId.PAID_DESK, StageOutcome.SHORT.closes(UiSession.STAGES + 1));
        assertEquals("19", SceneId.ENDLESS.frame());
    }

    @Test
    void aNewContractLeavesEndlessPlay() {
        var session = new UiSession();
        for (int stage = 0; stage < UiSession.STAGES; stage++) {
            session.nextStage();
        }
        session.newContract();
        assertFalse(session.endless());
    }
}
