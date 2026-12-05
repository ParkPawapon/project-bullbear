package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class BankCopyTest {
    @Test
    void everyAccountLineHasALabelAndAPlaceholder() {
        var strings = new UiStrings();
        for (String[] rows : new String[][] {BankScene.ACCOUNT, BankScene.INCOME}) {
            for (String row : rows) {
                assertTrue(strings.has("bank." + row), row);
                assertTrue(strings.has("bank." + row + ".value"), row);
            }
        }
        assertTrue(strings.get("bank.permanent").startsWith("DEPOSITS ARE PERMANENT"));
    }
}
