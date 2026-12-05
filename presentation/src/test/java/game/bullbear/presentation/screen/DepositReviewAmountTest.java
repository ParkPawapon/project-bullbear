package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class DepositReviewAmountTest {
    @Test
    void confirmationDisplaysTheEnteredAmountOnce() {
        String title = BankConfirmScene.title(new UiStrings(), "987654321");
        assertTrue(title.contains("987654321 Coin"));
        assertEquals(title.indexOf("987654321"), title.lastIndexOf("987654321"));
    }
}
