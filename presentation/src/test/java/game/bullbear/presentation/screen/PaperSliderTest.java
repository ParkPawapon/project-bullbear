package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Slider.SliderStyle;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaperSliderTest {
    private final List<Integer> heard = new ArrayList<>();

    private static SliderStyle style() {
        var style = new SliderStyle();
        style.background = new BaseDrawable();
        style.knob = new BaseDrawable();
        return style;
    }

    private PaperSlider slider(int value) {
        return new PaperSlider(style(), style(), style(), value, heard::add);
    }

    private static void key(PaperSlider slider, int keycode) {
        var event = new InputEvent();
        event.setType(InputEvent.Type.keyDown);
        event.setKeyCode(keycode);
        slider.fire(event);
    }

    private static boolean reachable(PaperSlider slider) {
        return new Focusable(slider, () -> {}, on -> {}).live();
    }

    @Test
    void theArrowKeysStepTheValue() {
        var grain = slider(40);

        key(grain, Keys.RIGHT);
        key(grain, Keys.UP);
        key(grain, Keys.LEFT);
        key(grain, Keys.DOWN);

        assertEquals(List.of(45, 50, 45, 40), heard);
    }

    @Test
    void theValueStopsAtEitherEnd() {
        var volume = slider(97);

        key(volume, Keys.RIGHT);
        key(volume, Keys.RIGHT);

        assertEquals(List.of(100), heard);
    }

    @Test
    void aGreySliderKeepsItsValueAndTheKeyboardPassesItBy() {
        var volume = slider(80);

        volume.enable(false);
        key(volume, Keys.RIGHT);
        assertFalse(reachable(volume));
        assertEquals(List.of(), heard);

        volume.enable(true);
        key(volume, Keys.RIGHT);
        assertTrue(reachable(volume));
        assertEquals(List.of(85), heard);
    }

    @Test
    void theKnobLightsUnderFocusUnlessTheSliderIsGrey() {
        var on = style();
        var lit = style();
        var off = style();
        var volume = new PaperSlider(on, lit, off, 0, heard::add);

        volume.light(true);
        assertSame(lit, volume.getStyle());
        volume.enable(false);
        assertSame(off, volume.getStyle());
        volume.enable(true);
        assertSame(lit, volume.getStyle());
        volume.light(false);
        assertSame(on, volume.getStyle());
    }
}
