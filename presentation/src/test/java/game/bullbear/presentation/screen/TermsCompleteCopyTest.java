package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class TermsCompleteCopyTest {
    @Test
    void allSevenContractRowsHaveVisibleCopy() {
        var copy = new UiStrings();
        for (int line = 1; line <= 7; line++) {
            assertFalse(copy.get("terms." + line).isBlank());
        }
    }
}
