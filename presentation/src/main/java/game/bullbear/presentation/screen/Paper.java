package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Slider.SliderStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;
import game.bullbear.presentation.ui.TrackedLabel;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** The desk's paper panels: the dimmed room, ink buttons, dashed rules and form controls. */
final class Paper {
    private static final float DASH = 3;
    private static final float GAP = 3;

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
        TextureRegion pixel = context.ui().skin().getRegion(FoundationSkin.PIXEL);
        var color = new Color(rgba);
        return new Widget() {
            @Override
            public float getPrefHeight() {
                return 1;
            }

            @Override
            public void draw(Batch batch, float parentAlpha) {
                var previous = batch.getPackedColor();
                batch.setColor(color.r, color.g, color.b, color.a * parentAlpha);
                for (float at = 0; at < getWidth(); at += DASH + GAP) {
                    batch.draw(pixel, getX() + at, getY(), Math.min(DASH, getWidth() - at), 1);
                }
                batch.setPackedColor(previous);
            }
        };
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
    static Slider slider(SceneContext context, int value, boolean enabled, IntConsumer changed) {
        var style = new SliderStyle();
        style.background = track(context, PixelTheme.RULE);
        style.knobBefore = track(context, enabled ? PixelTheme.SEAL : PixelTheme.RULE);
        style.knob = knob(context, enabled ? PixelTheme.SEAL : PixelTheme.RULE);
        style.disabledKnob = style.knob;
        style.disabledKnobBefore = style.knobBefore;
        style.disabledBackground = style.background;
        var slider = new Slider(0, 100, 1, false, style);
        slider.setValue(value);
        slider.setDisabled(!enabled);
        slider.addListener(
                new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        changed.accept(Math.round(slider.getValue()));
                    }
                });
        return slider;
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

    private static Drawable knob(SceneContext context, int rgba) {
        var drawable = Terminal.box(context, rgba, rgba, 0, Outline.Style.NONE);
        drawable.setMinWidth(14);
        drawable.setMinHeight(14);
        return drawable;
    }
}
