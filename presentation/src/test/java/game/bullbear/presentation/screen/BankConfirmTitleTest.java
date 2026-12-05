package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import org.junit.jupiter.api.Test;

class BankConfirmTitleTest {
    private final UiStrings strings = new UiStrings();

    @Test
    void theQuestionNamesTheAmountTyped() {
        assertEquals("BANK 250 Coin?", BankConfirmScene.title(strings, "250"));
    }

    @Test
    void withNothingTypedItKeepsThePlaceholder() {
        assertEquals("BANK [Coin]?", BankConfirmScene.title(strings, ""));
    }

    @Test
    void cancellingReturnsToTheBank() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.BANK);
        flow.open(SceneId.BANK_CONFIRM);
        assertEquals(SceneId.BANK, flow.back());
    }
}
