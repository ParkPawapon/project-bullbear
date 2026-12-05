package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class ResultCopyTest {
    @Test
    void everyReceiptLineHasALabelAndAPlaceholder() {
        var strings = new UiStrings();
        for (String row : ResultScene.RECEIPT) {
            assertTrue(strings.has("result." + row), row);
            assertTrue(strings.has("result." + row + ".value"), row);
        }
        assertEquals("[stake] → [returned]", strings.get("result.stock.value"));
    }
}
