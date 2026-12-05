package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;

class BankDraftIsolationTest {
    @Test
    void bankEditingDoesNotChangeTheStockDraft() {
        var session = new UiSession();
        session.stake().type(StockId.STABLE, "11");
        session.typeDeposit("25");
        assertEquals("11", session.stake().typed(StockId.STABLE));
        assertEquals("25", session.deposit());
    }
}
