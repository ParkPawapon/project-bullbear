package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class HoverStateTest {
    private final HoverState hover = new HoverState();

    @Test
    void startsUnlit() {
        assertEquals(Optional.empty(), hover.current());
    }

    @Test
    void enteringLightsOneObjectAndRepeatsChangeNothing() {
        assertTrue(hover.enter("monitor"));
        assertFalse(hover.enter("monitor"));
        assertTrue(hover.isLit("monitor"));
    }

    @Test
    void enteringAnotherObjectMovesTheLight() {
        hover.enter("monitor");
        assertTrue(hover.enter("ledger"));
        assertFalse(hover.isLit("monitor"));
        assertEquals(Optional.of("ledger"), hover.current());
    }

    @Test
    void leavingAnUnlitObjectKeepsTheCurrentLight() {
        hover.enter("ledger");
        assertFalse(hover.exit("monitor"));
        assertFalse(hover.exit(null));
        assertTrue(hover.exit("ledger"));
        assertEquals(Optional.empty(), hover.current());
    }

    @Test
    void clearTurnsEverythingOffAndNullIsRejected() {
        hover.enter("door");
        hover.clear();
        assertEquals(Optional.empty(), hover.current());
        assertThrows(NullPointerException.class, () -> hover.enter(null));
    }
}
