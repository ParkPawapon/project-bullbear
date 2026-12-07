package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Slider.SliderStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Dashes;
import game.bullbear.presentation.ui.Outline;
import game.bullbear.presentation.ui.TrackedLabel;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** The desk's paper panels: the dimmed room, ink buttons, dashed rules and form controls. */
final class Paper {
    private Paper() {}

    /** Dims everything drawn so far and keeps clicks and keyboard focus from reaching it. */
    static void dim(Group root, SceneContext context, int rgba) {
        context.resetFocus();
        var shade = context.ui().block(rgba);
        shade.setSize(PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
        shade.addListener(
                new InputListener() {
                    @Override
                    public boolean touchDown(
                            InputEvent event, float x, float y, int pointer, int button) {
                        return true;
                    }
                });
        root.addActor(shade);
    }

    /** Adds a sheet centred in the frame, turned slightly, over its hard shadow. */
    static void place(Group root, SceneContext context, Table sheet, float degrees, float shadow) {
        sheet.pack();
        sheet.setPosition(
                (PixelTheme.CANVAS_WIDTH - sheet.getWidth()) / 2,
                (PixelTheme.CANVAS_HEIGHT - sheet.getHeight()) / 2);
        var back = context.ui().block(0x00000099);
        back.setBounds(
                sheet.getX() + shadow,
                sheet.getY() - shadow * 1.3f,
                sheet.getWidth(),
                sheet.getHeight());
        back.setTouchable(Touchable.disabled);
        sheet.setTransform(true);
        for (Actor part : new Actor[] {back, sheet}) {
            part.setOrigin(Align.center);
            // CSS turns clockwise for positive degrees; Scene2D turns counterclockwise.
            part.setRotation(-degrees);
        }
        root.addActor(back);
        root.addActor(sheet);
    }

    static TrackedLabel heading(SceneContext context, String text, float size) {
        return context.ui().text(text, FontFamily.ENGRAVED, size, PixelTheme.INK, 2);
    }

    static TrackedLabel type(
            SceneContext context, String text, float size, int rgba, float tracking) {
        return context.ui().text(text, FontFamily.TYPEWRITER, size, rgba, tracking);
    }

    /** A stamped ink button, turned a little like the design's. */
    static Table button(
            SceneContext context, String text, int ink, float size, float degrees, Runnable press) {
        var button = new Table();
        var resting = Terminal.box(context, 0, ink, 3, Outline.Style.SOLID);
        var lit = Terminal.box(context, PixelTheme.PAPER_LIT, ink, 3, Outline.Style.SOLID);
        button.setBackground(resting);
        button.pad(10, 20, 10, 20);
        button.add(type(context, text, size, ink, 3));
        button.pack();
        button.setHeight(Math.max(button.getHeight(), 48));
        button.setTransform(true);
        button.setOrigin(Align.center);
        button.setRotation(-degrees);
        context.control(button, press, on -> button.setBackground(on ? lit : resting));
        return button;
    }

    /** A dashed line under a row. */
    static Widget rule(SceneContext context, int rgba) {
        return new Dashes(context.ui().skin().getRegion(FoundationSkin.PIXEL), rgba, 3, 3, 1);
    }

    /** A square checkbox in the ledger's red. */
    static Table check(SceneContext context, BooleanSupplier checked, Runnable toggle) {
        var box = new Table();
        var empty =
                Terminal.box(
                        context, PixelTheme.WHITE, PixelTheme.FIELD_EDGE, 1, Outline.Style.SOLID);
        var full = Terminal.box(context, PixelTheme.SEAL, PixelTheme.SEAL, 1, Outline.Style.SOLID);
        var lit = Terminal.box(context, 0, PixelTheme.SEAL, 2, Outline.Style.SOLID);
        var mark = new Image(context.ui().fill(PixelTheme.WHITE));
        box.add(mark).size(10);
        boolean[] hovered = {false};
        Runnable paint =
                () -> {
                    boolean on = checked.getAsBoolean();
                    box.setBackground(on ? full : hovered[0] ? lit : empty);
                    mark.setVisible(on);
                };
        paint.run();
        box.setSize(22, 22);
        context.control(
                box,
                () -> {
                    toggle.run();
                    paint.run();
                },
                on -> {
                    hovered[0] = on;
                    paint.run();
                });
        return box;
    }

    /** A 0–100 slider with the ledger's red fill; a disabled one turns grey. */
    static PaperSlider slider(
            SceneContext context, int value, boolean enabled, IntConsumer changed) {
        var slider =
                new PaperSlider(
                        sliderStyle(context, PixelTheme.SEAL, 0),
                        sliderStyle(context, PixelTheme.SEAL, PixelTheme.INK),
                        sliderStyle(context, PixelTheme.RULE, 0),
                        value,
                        changed);
        context.control(slider, () -> {}, slider::light);
        slider.enable(enabled);
        return slider;
    }

    /** A slider's track and knob in {@code rgba}; an {@code edge} outlines the knob. */
    private static SliderStyle sliderStyle(SceneContext context, int rgba, int edge) {
        var style = new SliderStyle();
        style.background = track(context, PixelTheme.RULE);
        style.knobBefore = track(context, rgba);
        style.knob = knob(context, rgba, edge);
        style.disabledKnob = style.knob;
        style.disabledKnobBefore = style.knobBefore;
        style.disabledBackground = style.background;
        return style;
    }

    /** A select field that steps to its next option on each press. */
    static Table select(SceneContext context, Supplier<String> value, Runnable next) {
        var field = new Table();
        var resting =
                Terminal.box(
                        context, PixelTheme.FIELD, PixelTheme.FIELD_EDGE, 1, Outline.Style.SOLID);
        var lit = Terminal.box(context, PixelTheme.FIELD, PixelTheme.SEAL, 2, Outline.Style.SOLID);
        field.setBackground(resting);
        field.pad(0, 12, 0, 10);
        var text = type(context, value.get(), 15, PixelTheme.INK, 0);
        field.add(text).expandX().left().padRight(12);
        field.add(type(context, "▼", 10, PixelTheme.INK, 0));
        context.control(
                field,
                () -> {
                    next.run();
                    text.setText(value.get());
                },
                on -> field.setBackground(on ? lit : resting));
        return field;
    }

    private static Drawable track(SceneContext context, int rgba) {
        var drawable = context.ui().fill(rgba);
        drawable.setMinHeight(6);
        return drawable;
    }

    private static Drawable knob(SceneContext context, int rgba, int edge) {
        var drawable =
                edge == 0
                        ? Terminal.box(context, rgba, rgba, 0, Outline.Style.NONE)
                        : Terminal.box(context, rgba, edge, 2, Outline.Style.SOLID);
        drawable.setMinWidth(14);
        drawable.setMinHeight(14);
        return drawable;
    }
}
