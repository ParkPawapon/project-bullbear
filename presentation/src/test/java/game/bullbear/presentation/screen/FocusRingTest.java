package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FocusRingTest {
    private final Group layer = new Group();
    private final List<String> pressed = new ArrayList<>();
    private final List<String> lit = new ArrayList<>();

    private Focusable control(Group parent, String name) {
        var actor = new Actor();
        parent.addActor(actor);
        return new Focusable(
                actor, () -> pressed.add(name), on -> lit.add(name + (on ? "+" : "-")));
    }

    @Test
    void tabAndEnterReachTheControlsInTurn() {
        var ring = new FocusRing();
        var targets = List.of(control(layer, "monitor"), control(layer, "ledger"));

        ring.move(targets, 1, null);
        ring.move(targets, 1, null);
        assertTrue(ring.press(targets, null));
        ring.move(targets, 1, null);
        ring.move(targets, -1, null);

        assertEquals(List.of("ledger"), pressed);
        assertEquals(
                List.of(
                        "monitor+",
                        "monitor-",
                        "ledger+",
                        "ledger-",
                        "monitor+",
                        "monitor-",
                        "ledger+"),
                lit);
    }

    @Test
    void theKeyboardWaitsWhileTheCameraPushesIn() {
        var ring = new FocusRing();
        var targets = List.of(control(layer, "monitor"), control(layer, "door"));
        ring.move(targets, 1, null);

        layer.setTouchable(Touchable.disabled);
        ring.move(targets, 1, null);

        assertFalse(ring.press(targets, null));
        assertEquals(List.of(), pressed);
        assertEquals(List.of("monitor+"), lit);
    }

    @Test
    void tabSkipsControlsUnderALockedGroup() {
        var ring = new FocusRing();
        var locked = new Group();
        locked.setTouchable(Touchable.disabled);
        layer.addActor(locked);
        var targets =
                List.of(control(layer, "back"), control(locked, "bar"), control(layer, "next"));

        ring.move(targets, 1, null);
        ring.move(targets, 1, null);
        assertTrue(ring.press(targets, null));
        ring.move(targets, -1, null);
        assertTrue(ring.press(targets, null));

        assertEquals(List.of("next", "back"), pressed);
    }

    @Test
    void anEmptySceneIgnoresTheKeyboard() {
        var ring = new FocusRing();
        ring.move(List.of(), 1, null);
        assertFalse(ring.press(List.of(), null));
        assertNull(ring.current(List.of()));
    }

    @Test
    void tabFromAClickedFieldGoesToTheNextStake() {
        var ring = new FocusRing();
        var back = control(layer, "back");
        var stable = control(layer, "stable");
        var growth = control(layer, "growth");
        var targets = List.of(back, stable, growth, control(layer, "confirm"));

        ring.move(targets, 1, stable.actor());

        assertSame(growth.actor(), ring.current(targets));
        assertEquals(List.of("growth+"), lit);
    }

    @Test
    void enterWhileTypingInAnotherFieldPressesNothing() {
        var ring = new FocusRing();
        var back = control(layer, "back");
        var stable = control(layer, "stable");
        var targets = List.of(back, stable);
        ring.move(targets, 1, null);

        assertFalse(ring.press(targets, stable.actor()));
        assertTrue(ring.press(targets, back.actor()));

        assertEquals(List.of("back"), pressed);
    }
}
