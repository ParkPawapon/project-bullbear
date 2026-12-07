package game.bullbear.presentation.screen;

import java.util.List;

/**
 * Keyboard focus across a scene's controls. Tab moves it and Enter or Space presses, but only on
 * controls the pointer could reach, so a scene that locks input locks the keyboard too.
 */
final class FocusRing {
    private int index = -1;

    void reset() {
        index = -1;
    }

    /** Moves focus by {@code step}, past controls that are locked; does nothing if all are. */
    void move(List<Focusable> targets, int step) {
        if (targets.stream().noneMatch(Focusable::live)) {
            return;
        }
        if (index >= 0 && index < targets.size()) {
            targets.get(index).keyboard(false);
        }
        int size = targets.size();
        int next = index < 0 ? (step > 0 ? -1 : size) : index;
        do {
            next = Math.floorMod(next + step, size);
        } while (!targets.get(next).live());
        index = next;
        targets.get(index).keyboard(true);
    }

    /** Presses the focused control, unless there is none or it is locked. */
    boolean press(List<Focusable> targets) {
        if (index < 0 || index >= targets.size() || !targets.get(index).live()) {
            return false;
        }
        targets.get(index).press().run();
        return true;
    }
}
