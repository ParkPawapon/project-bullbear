package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.bullbear.presentation.navigation.Route;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DepositTypingTest {
    @Test
    void theBankKeepsOnlyDigits() {
        var session = new UiSession();
        assertEquals("", session.deposit());
        session.typeDeposit("1a2 3");
        assertEquals("123", session.deposit());
        session.typeDeposit(null);
        assertEquals("", session.deposit());
    }

    @Test
    void theBankIsTheTaskbarsBankApp() {
        assertEquals(Optional.of(SceneId.BANK), SceneId.forApp(Route.BANK));
        assertEquals("13", SceneId.BANK.frame());
    }
}
