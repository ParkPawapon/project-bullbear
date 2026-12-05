package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import org.junit.jupiter.api.Test;

class StakeClearingTest {
    @Test
    void clearingOneStockDoesNotChangeAnotherDraftAmount() {
        var draft = new StakeDraft();
        draft.type(StockId.STABLE, "25");
        draft.type(StockId.GROWTH, "7");
        draft.type(StockId.STABLE, "0");
        assertEquals("", draft.typed(StockId.STABLE));
        assertEquals("7", draft.typed(StockId.GROWTH));
    }
}
