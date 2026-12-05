package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ShelfResetVisibilityTest {
    @Test
    void nextRoundClearsTheBoughtMarkerAndTheSoldSlot() {
        var session = new UiSession();
        assertTrue(session.shelf().buy(0));
        assertTrue(session.shelf().bought());
        session.nextRound();
        assertFalse(session.shelf().sold(0));
        assertFalse(session.shelf().bought());
    }
}
