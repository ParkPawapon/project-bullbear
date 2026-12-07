package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import game.bullbear.presentation.scene.Box;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import game.bullbear.presentation.ui.Outline;
import game.bullbear.presentation.ui.TrackedLabel;
import java.util.function.Consumer;

/** The CRT on the desk: its screen area, its glass and the way back to the desk. */
final class Terminal {
    /** The tube face in the monitor camera. */
    static final Box SCREEN = new Box(300, 80, 680, 500);

    static final Box BACK_TAG = new Box(24, 24, 212, 46);

    private Terminal() {}

    /** The room in front of the monitor and an empty, dark screen to draw on. */
    static Group open(Group root, SceneContext context) {
        var session = context.session();
        root.addActor(context.plate(session.hasSave() ? Plate.MONITOR : Plate.MONITOR_EMPTY));
        var screen = new Group();
        screen.setBounds(SCREEN.x(), SCREEN.stageY(), SCREEN.width(), SCREEN.height());
        var face = context.ui().block(PixelTheme.SCREEN);
        face.setSize(SCREEN.width(), SCREEN.height());
        screen.addActor(face);
        root.addActor(screen);
        return screen;
    }

    /** The glass goes over everything on the screen. */
    static void glass(Group root, SceneContext context) {
        var glass = new Image(context.ui().skin().get(Plate.CRT_GLASS.key(), Texture.class));
        glass.setTouchable(Touchable.disabled);
        glass.setBounds(SCREEN.x(), SCREEN.stageY(), SCREEN.width(), SCREEN.height());
        root.addActor(glass);
    }

    /** The paper tag in the corner that steps back from the monitor to the desk. */
    static void backTag(Group root, SceneContext context, Runnable back) {
        var ui = context.ui();
        var tag = new Table();
        tag.setBackground(ui.fill(PixelTheme.PAPER));
        tag.pad(6, 14, 6, 14);
        tag.add(ui.text("◀", FontFamily.TYPEWRITER, 13, PixelTheme.INK)).padRight(10);
        tag.add(
                ui.text(
                        context.strings().get("back.desk"),
                        FontFamily.TYPEWRITER,
                        15,
                        PixelTheme.INK,
                        2));
        tag.pack();
        tag.setSize(Math.max(tag.getWidth(), BACK_TAG.width()), Math.max(tag.getHeight(), 44));
        tag.setTransform(true);
        tag.setOrigin(tag.getWidth() / 2, tag.getHeight() / 2);
        tag.setRotation(2);
        tag.setPosition(BACK_TAG.x(), PixelTheme.CANVAS_HEIGHT - BACK_TAG.y() - tag.getHeight());
        tag.setTouchable(Touchable.disabled);
        var shadow = ui.block(PixelTheme.SHADOW);
        shadow.setBounds(tag.getX() + 3, tag.getY() - 4, tag.getWidth(), tag.getHeight());
        shadow.setOrigin(tag.getWidth() / 2, tag.getHeight() / 2);
        shadow.setRotation(2);
        shadow.setTouchable(Touchable.disabled);
        root.addActor(shadow);
        root.addActor(tag);
        context.hotspot(
                root,
                new Box(BACK_TAG.x(), BACK_TAG.y(), tag.getWidth(), tag.getHeight()),
                "back",
                back,
                on -> tag.setBackground(ui.fill(on ? PixelTheme.PAPER_LIT : PixelTheme.PAPER)));
    }

    /** Blinks an actor on and off, as the terminal cursor does. */
    static <T extends Actor> T blink(T actor) {
        actor.addAction(
                Actions.forever(
                        Actions.sequence(
                                Actions.alpha(1),
                                Actions.delay(0.55f),
                                Actions.alpha(0),
                                Actions.delay(0.55f))));
        return actor;
    }

    /** A bracketed terminal button: filled for the main action, outlined otherwise. */
    static Table button(SceneContext context, String text, boolean primary) {
        var button = new Table();
        button.pad(0, 16, 0, 16);
        var label =
                amber(
                        context,
                        "[ " + text + " ]",
                        24,
                        primary ? PixelTheme.SCREEN : PixelTheme.AMBER);
        button.add(label);
        button.setBackground(
                primary
                        ? box(context, PixelTheme.AMBER, PixelTheme.AMBER, 0, Outline.Style.NONE)
                        : box(context, 0, PixelTheme.AMBER_DIM, 2, Outline.Style.SOLID));
        return button;
    }

    /** Makes a terminal button press and light: the outline brightens under the pointer. */
    static void wire(SceneContext context, Table button, Runnable press) {
        var resting = button.getBackground();
        boolean primary = resting instanceof Outline outline && outline.filled();
        var lit =
                primary
                        ? box(
                                context,
                                PixelTheme.AMBER_BRIGHT,
                                PixelTheme.AMBER_BRIGHT,
                                0,
                                Outline.Style.NONE)
                        : box(context, 0, PixelTheme.AMBER, 2, Outline.Style.SOLID);
        context.control(button, press, on -> button.setBackground(on ? lit : resting));
    }

    static Outline box(
            SceneContext context, int fill, int stroke, float width, Outline.Style style) {
        return new Outline(
                context.ui().skin().getRegion(FoundationSkin.PIXEL), fill, stroke, width, style);
    }

    static TrackedLabel amber(SceneContext context, String text, float size, int rgba) {
        return context.ui().text(text, FontFamily.TERMINAL, size, rgba);
    }

    /** A terminal text field for a Coin amount: digits only, placeholder [Coin]. */
    static TextField field(
            SceneContext context, String initial, int maxDigits, Consumer<String> changed) {
        var skin = context.ui().skin();
        var style = new TextFieldStyle();
        style.font = skin.get(FoundationSkin.INPUT_FONT, BitmapFont.class);
        style.fontColor = new Color(PixelTheme.AMBER);
        style.messageFont = style.font;
        style.messageFontColor = new Color(PixelTheme.AMBER_DIM);
        style.background =
                inset(box(context, PixelTheme.BAR, PixelTheme.AMBER_DIM, 1, Outline.Style.SOLID));
        style.focusedBackground =
                inset(box(context, PixelTheme.BAR, PixelTheme.AMBER, 2, Outline.Style.SOLID));
        style.cursor = context.ui().fill(PixelTheme.AMBER);
        style.cursor.setMinWidth(2);
        style.selection = context.ui().fill(PixelTheme.AMBER_DARK);
        var field = new TextField(initial, style);
        field.setMessageText(context.strings().get("value.coin"));
        field.setTextFieldFilter((text, character) -> character >= '0' && character <= '9');
        field.setMaxLength(maxDigits);
        // Tab belongs to the screen's keyboard focus, which hands typing to the field it reaches.
        field.setFocusTraversal(false);
        field.addListener(
                new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        changed.accept(field.getText());
                    }
                });
        context.control(field, () -> field.getStage().setKeyboardFocus(field), on -> {});
        return field;
    }

    private static Outline inset(Outline outline) {
        outline.setLeftWidth(10);
        outline.setRightWidth(10);
        return outline;
    }
}
