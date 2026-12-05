package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class NewContractCopyTest {
    @Test
    void theQuestionHasItsWarningAndBothAnswers() {
        var strings = new UiStrings();
        for (String key : new String[] {"title", "warning", "cancel", "sign"}) {
            assertTrue(strings.has("contract.new." + key), key);
        }
        assertEquals("SIGN A NEW CONTRACT?", strings.get("contract.new.title"));
    }
}
