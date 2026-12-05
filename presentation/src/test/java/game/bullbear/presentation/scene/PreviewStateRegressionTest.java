package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;

class PreviewStateRegressionTest {
    @Test
    void signingAgainResetsThePreviousPreviewAndKeepsInterfaceSettings() {
        var session = new UiSession();
        session.startRun();
        session.nextStage();
        session.nextRound();
        session.stake().type(StockId.STABLE, "90");
        session.typeDeposit("200");
        session.settings().toggleSound();
        session.pickOutcome(StageOutcome.SHORT);
        session.shelf().buy(0);

        session.newContract();

        assertEquals(1, session.stage());
        assertEquals(1, session.round());
        assertEquals("", session.deposit());
        assertEquals("", session.stake().typed(StockId.STABLE));
        assertEquals(StageOutcome.MET, session.outcome());
        assertFalse(session.shelf().sold(0));
        assertTrue(session.settings().sound());
        assertTrue(session.hasSave());
    }

    @Test
    void bankPreviewRequiresPositiveInputAndConsumesOnlyTheDraft() {
        var session = new UiSession();
        assertThrows(IllegalStateException.class, session::commitDepositPreview);
        session.typeDeposit("000");
        assertFalse(session.hasDepositDraft());
        assertThrows(IllegalStateException.class, session::commitDepositPreview);
        session.typeDeposit("1a2");
        assertTrue(session.hasDepositDraft());
        session.commitDepositPreview();
        assertEquals("", session.deposit());
        assertThrows(IllegalStateException.class, session::commitDepositPreview);
    }

    @Test
    void showingTheResultRestocksOnceAndFinishingRetainsPreviewProgress() {
        var session = new UiSession();
        session.startRun();
        assertTrue(session.shelf().buy(0));
        session.reviewReveal();
        assertFalse(session.shelf().sold(0));
        assertTrue(session.shelf().buy(0));
        session.reviewReveal();
        assertTrue(session.shelf().sold(0));

        session.nextRound();
        session.finishPreview();
        assertEquals(2, session.round());
        assertFalse(session.hasSave());
    }
}
