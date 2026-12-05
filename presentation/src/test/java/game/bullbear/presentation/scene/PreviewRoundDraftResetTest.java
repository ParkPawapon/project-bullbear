package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;

class PreviewRoundDraftResetTest {
    @Test
    void eachPreviewRoundStartsWithoutThePreviousStake() {
        var session = new UiSession();
        session.stake().type(StockId.GROWTH, "90");
        session.nextRound();
        assertEquals(2, session.round());
        assertEquals("", session.stake().typed(StockId.GROWTH));
    }
}
