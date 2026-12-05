package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FirstVisitTransitionTest {
    @Test
    void returningDeskDoesNotAccumulateExtraIdols() {
        var session = new UiSession();
        assertEquals(0, session.idols());
        session.startRun();
        session.startRun();
        assertEquals(DeskLayout.SHOWN_IDOLS, session.idols());
    }
}
