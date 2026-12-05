package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class IdolSelectionSafetyTest {
    @Test
    void anInvalidIdolLeavesTheVisibleSelectionUntouched() {
        var session = new UiSession();
        String initial = session.idol();
        assertThrows(IllegalArgumentException.class, () -> session.pickUp("missing-idol"));
        assertEquals(initial, session.idol());
    }
}
