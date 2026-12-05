package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class UiSessionTest {
    @Test
    void aLaunchStartsAsAFirstVisitWithAnEmptyDesk() {
        var session = new UiSession();
        assertFalse(session.hasSave());
        assertEquals(0, session.idols());
    }

    @Test
    void startingARunPutsTheDefaultIdolsOnTheDesk() {
        var session = new UiSession();
        session.startRun();
        session.startRun();
        assertTrue(session.hasSave());
        assertEquals(DeskLayout.SHOWN_IDOLS, session.idols());
    }

    @Test
    void bothDeskGreetingsExist() {
        var strings = new UiStrings();
        assertTrue(strings.has("desk.voice.first"));
        assertTrue(strings.has("desk.voice.back"));
    }
}
