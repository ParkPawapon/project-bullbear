package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.domain.stock.StockId;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoundCountTest {
    @Test
    void aStageHasThreeRoundsAndTheThirdIsFinal() {
        var session = new UiSession();
        assertEquals(1, session.round());
        assertFalse(session.finalRound());
        session.nextRound();
        session.nextRound();
        assertEquals(3, session.round());
        assertTrue(session.finalRound());
        session.nextRound();
        assertEquals(1, session.round());
    }

    @Test
    void aNewRoundStartsWithEmptyStockFields() {
        var session = new UiSession();
        session.stake().type(StockId.GROWTH, "12");
        session.nextRound();
        assertEquals(List.of(), session.stake().chosen(List.of(StockId.values())));
    }
}
