package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import java.util.function.Consumer;

/** Keeps pointer hover and keyboard focus independent on each control. */
final class Focusable {
    private final Actor actor;
    private final Runnable press;
    private final Consumer<Boolean> highlight;
    private boolean pointer;
    private boolean keyboard;

    Focusable(Actor actor, Runnable press, Consumer<Boolean> highlight) {
        this.actor = actor;
        this.press = press;
        this.highlight = highlight;
    }

    Actor actor() {
        return actor;
    }

    Runnable press() {
        return press;
    }

    /** Whether the pointer could reach the control: nothing above it has input switched off. */
    boolean live() {
        for (Actor part = actor; part != null; part = part.getParent()) {
            if (part.getTouchable() == Touchable.disabled) {
                return false;
            }
        }
        return true;
    }

    void pointer(boolean on) {
        boolean previously = pointer || keyboard;
        pointer = on;
        repaint(previously);
    }

    void keyboard(boolean on) {
        boolean previously = pointer || keyboard;
        keyboard = on;
        repaint(previously);
    }

    private void repaint(boolean previously) {
        boolean active = pointer || keyboard;
        if (active != previously) {
            highlight.accept(active);
        }
    }
}
