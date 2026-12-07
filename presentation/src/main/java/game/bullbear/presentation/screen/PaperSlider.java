package game.bullbear.presentation.screen;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import java.util.function.IntConsumer;

/**
 * The ledger's 0–100 slider. It stays one control for the whole scene: switching it off greys it
 * and takes it out of reach of the pointer and the keyboard, rather than replacing it. While it has
 * keyboard focus the arrow keys move it.
 */
final class PaperSlider extends Slider {
    /** How far one arrow key press moves the value. */
    static final int STEP = 5;

    private final SliderStyle on;
    private final SliderStyle lit;
    private final SliderStyle off;
    private boolean hovered;

    PaperSlider(SliderStyle on, SliderStyle lit, SliderStyle off, int value, IntConsumer changed) {
        super(0, 100, 1, false, on);
        this.on = on;
        this.lit = lit;
        this.off = off;
        setValue(value);
        addListener(
                new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        changed.accept(Math.round(getValue()));
                    }
                });
        addListener(
                new InputListener() {
                    @Override
                    public boolean touchDown(
                            InputEvent event, float x, float y, int pointer, int button) {
                        // A click hands it the arrow keys, as a click into a text field does.
                        if (getStage() != null) {
                            getStage().setKeyboardFocus(PaperSlider.this);
                        }
                        return false;
                    }

                    @Override
                    public boolean keyDown(InputEvent event, int keycode) {
                        if (keycode == Keys.LEFT || keycode == Keys.DOWN) {
                            nudge(-1);
                            return true;
                        }
                        if (keycode == Keys.RIGHT || keycode == Keys.UP) {
                            nudge(1);
                            return true;
                        }
                        return false;
                    }
                });
    }

    /** Makes the slider available, or greys it and lets the pointer and keyboard pass it by. */
    void enable(boolean enabled) {
        setDisabled(!enabled);
        setTouchable(enabled ? Touchable.enabled : Touchable.disabled);
        paint();
    }

    /** Lights the knob while the pointer or keyboard focus is on the slider. */
    void light(boolean value) {
        hovered = value;
        paint();
    }

    /** Moves the value by {@code steps} of {@link #STEP}; a greyed slider stays where it is. */
    void nudge(int steps) {
        if (!isDisabled()) {
            setValue(getValue() + steps * STEP);
        }
    }

    private void paint() {
        setStyle(isDisabled() ? off : hovered ? lit : on);
    }
}
