package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TerminalUnavailableControlTest {
    @Test
    void disabledOptionsCannotTakeTheMenuMarker() {
        var menu = new TerminalMenu(List.of("resume", "start"), List.of(false, true));
        assertFalse(menu.point("resume"));
        assertTrue(menu.marked("start"));
        assertFalse(menu.enabled("unknown"));
    }
}
