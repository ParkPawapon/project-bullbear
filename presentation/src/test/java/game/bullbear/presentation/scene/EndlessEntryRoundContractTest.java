package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EndlessEntryRoundContractTest {
    @Test
    void endlessStartsFromRoundOneOfTheNextStage() {
        var session = new UiSession();
        for (int stage = 1; stage < UiSession.STAGES; stage++) {
            session.nextStage();
        }
        session.nextRound();
        session.nextRound();
        session.nextStage();
        assertEquals(UiSession.STAGES + 1, session.stage());
        assertEquals(1, session.round());
        assertEquals(SceneId.ENDLESS, session.roundOpens());
    }
}
