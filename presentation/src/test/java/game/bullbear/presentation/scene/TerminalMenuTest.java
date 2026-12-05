package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TerminalMenuTest {
    @Test
    void theCursorStartsOnTheFirstItemThatCanBeChosen() {
        assertEquals("continue", menu(true).cursor());
        assertEquals("new", menu(false).cursor());
    }

    @Test
    void pointingMovesTheCursorOnlyToChoosableItems() {
        var menu = menu(false);
        assertFalse(menu.point("continue"));
        assertFalse(menu.point("new"));
        assertFalse(menu.point("missing"));
        var saved = menu(true);
        assertTrue(saved.point("new"));
        assertTrue(saved.marked("new"));
        assertFalse(saved.marked("continue"));
    }

    @Test
    void rejectsMenusThatCannotBeUsed() {
        assertThrows(IllegalArgumentException.class, () -> new TerminalMenu(List.of(), List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> new TerminalMenu(List.of("a"), List.of(true, false)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new TerminalMenu(List.of("a", "a"), List.of(true, true)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new TerminalMenu(List.of("a"), List.of(false)));
    }

    private static TerminalMenu menu(boolean hasSave) {
        return new TerminalMenu(List.of("continue", "new"), List.of(hasSave, true));
    }
}
