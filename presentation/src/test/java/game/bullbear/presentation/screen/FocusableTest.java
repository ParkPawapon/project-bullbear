package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.scenes.scene2d.Actor;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FocusableTest {
    @Test
    void pointerExitCannotTurnOffKeyboardHighlight() {
        var changes = new ArrayList<Boolean>();
        var focus = new Focusable(new Actor(), () -> {}, changes::add);
        focus.keyboard(true);
        focus.pointer(true);
        focus.pointer(false);
        assertEquals(List.of(true), changes);
        focus.keyboard(false);
        assertEquals(List.of(true, false), changes);
    }
}
