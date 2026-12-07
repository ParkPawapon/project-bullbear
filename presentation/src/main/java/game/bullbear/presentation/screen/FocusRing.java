package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Actor;
import java.util.List;

/**
 * Keyboard focus across a scene's controls. Tab moves it and Enter or Space presses, but only on
 * controls the pointer could reach, so a scene that locks input locks the keyboard too. A text
 * field the player clicked into counts as the focused control.
 */
final class FocusRing {
    private int index = -1;

    void reset() {
        index = -1;
    }

    /**
     * Moves focus by {@code step}, past controls that are locked; does nothing if all are. Starts
     * from {@code typing}, the control taking typed keys, when it is one of {@code targets}.
     */
    void move(List<Focusable> targets, int step, Actor typing) {
        if (targets.stream().noneMatch(Focusable::live)) {
            return;
        }
        if (index >= 0 && index < targets.size()) {
            targets.get(index).keyboard(false);
        }
        int typed = indexOf(targets, typing);
        if (typed >= 0) {
            index = typed;
        }
        int size = targets.size();
        int next = index < 0 ? (step > 0 ? -1 : size) : index;
        do {
            next = Math.floorMod(next + step, size);
        } while (!targets.get(next).live());
        index = next;
        targets.get(index).keyboard(true);
    }

    /**
     * Presses the focused control, unless there is none, it is locked, or the player is typing in
     * another control.
     */
    boolean press(List<Focusable> targets, Actor typing) {
        if (index < 0 || index >= targets.size() || !targets.get(index).live()) {
            return false;
        }
        int typed = indexOf(targets, typing);
        if (typed >= 0 && typed != index) {
            return false;
        }
        targets.get(index).press().run();
        return true;
    }

    /** The focused control, or {@code null} when nothing has focus. */
    Actor current(List<Focusable> targets) {
        return index >= 0 && index < targets.size() ? targets.get(index).actor() : null;
    }

    private static int indexOf(List<Focusable> targets, Actor actor) {
        if (actor == null) {
            return -1;
        }
        for (int i = 0; i < targets.size(); i++) {
            if (targets.get(i).actor() == actor) {
                return i;
            }
        }
        return -1;
    }
}
