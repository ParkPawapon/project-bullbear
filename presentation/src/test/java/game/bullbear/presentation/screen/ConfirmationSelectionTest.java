package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.StakeDraft;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfirmationSelectionTest {
    @Test
    void typedZeroDoesNotAppearAmongPositivePurchaseRows() {
        var draft = new StakeDraft();
        draft.type(StockId.STABLE, "100");
        draft.type(StockId.WILDCARD, "000");
        assertEquals(
                List.of(new ConfirmScene.Line("STABLE", "100 Coin")),
                ConfirmScene.lines(new UiStrings(), draft, List.of(StockId.values())));
    }
}
