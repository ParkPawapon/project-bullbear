package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DeskFocusLifecycleTest {
    @Test
    void unrelatedPointerExitDoesNotClearTheActiveDeskObject() {
        var state = new HoverState();
        assertTrue(state.enter("monitor"));
        assertTrue(state.enter("ledger"));
        assertFalse(state.exit("monitor"));
        assertEquals("ledger", state.current().orElseThrow());
    }
}
