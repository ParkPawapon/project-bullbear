package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;

class StageCountTest {
    @Test
    void aNewStageStartsAtItsFirstRoundWithAFreshShop() {
        var session = new UiSession();
        session.nextRound();
        session.shelf().buy(0);
        session.stake().type(StockId.STABLE, "9");
        session.nextStage();
        assertEquals(2, session.stage());
        assertEquals(1, session.round());
        assertFalse(session.shelf().sold(0));
        assertEquals("", session.stake().typed(StockId.STABLE));
    }

    @Test
    void aNewContractStartsAgainFromStageOne() {
        var session = new UiSession();
        session.nextStage();
        session.pickOutcome(StageOutcome.SHORT);
        session.newContract();
        assertEquals(1, session.stage());
        assertEquals(StageOutcome.MET, session.outcome());
    }

    @Test
    void theReviewStartsOnAMetGoalAndEveryEndingLeadsSomewhere() {
        var session = new UiSession();
        assertEquals(StageOutcome.MET, session.outcome());
        assertThrows(NullPointerException.class, () -> session.pickOutcome(null));
        for (StageOutcome outcome : StageOutcome.values()) {
            assertNotNull(outcome.closes(1));
            assertNotNull(outcome.closes(UiSession.STAGES));
        }
        assertEquals("15", SceneId.STAGE_REVIEW.frame());
    }
}
