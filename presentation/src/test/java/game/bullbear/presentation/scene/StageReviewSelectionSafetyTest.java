package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StageReviewSelectionSafetyTest {
    @Test
    void choosingAPreviewEndingDoesNotAdvanceTheRoundOrStage() {
        var session = new UiSession();
        session.pickOutcome(StageOutcome.SHORT);
        assertEquals(StageOutcome.SHORT, session.outcome());
        assertEquals(1, session.stage());
        assertEquals(1, session.round());
    }
}
