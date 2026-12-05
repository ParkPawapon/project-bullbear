package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import game.bullbear.presentation.scene.DeskLayout;
import game.bullbear.presentation.scene.DeskLayout.DeskObject;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import game.bullbear.presentation.ui.PaperTag;
import game.bullbear.presentation.ui.TrackedLabel;
import game.bullbear.presentation.ui.Ui;

/** 01 The desk: the room is the main menu. */
final class DeskScene implements SceneView {
    private static final float TITLE_RIGHT = 56;
    private static final float TITLE_TOP = 52;

    @Override
    public void build(Group root, SceneContext context) {
        var ui = context.ui();
        var strings = context.strings();
        root.addActor(context.plate(Plate.DESK));
        title(root, ui, strings.get("title"), strings.get("subtitle"));

        for (DeskObject object : DeskLayout.OBJECTS) {
            context.hotspot(root, object.box(), object.key(), () -> press(context, object));
            var tag =
                    new PaperTag(
                            ui,
                            strings.get("tag." + object.key() + ".title"),
                            strings.get("tag." + object.key() + ".hint"),
                            object.tagSize(),
                            object.tagDegrees(),
                            PixelTheme.PAPER);
            var at = object.box().offset(object.tagX(), object.tagY());
            tag.setPosition(at.x(), designToStage(at.y(), tag.getHeight()));
            root.addActor(tag);
        }
        for (var idol : DeskLayout.idols(DeskLayout.SHOWN_IDOLS)) {
            context.hotspot(root, idol.box(), idol.key(), () -> {});
        }

        var version =
                ui.text("v" + context.version(), FontFamily.TYPEWRITER, 11, PixelTheme.VERSION, 2);
        version.setTouchable(Touchable.disabled);
        version.setPosition(DeskLayout.VERSION_LEFT, DeskLayout.VERSION_BOTTOM);
        root.addActor(version);

        context.caption(root, strings.get("desk.voice.back"));
    }

    private static void press(SceneContext context, DeskObject object) {
        if (object == DeskLayout.DOOR) {
            context.exit();
        }
    }

    private static float designToStage(float top, float height) {
        return PixelTheme.CANVAS_HEIGHT - top - height;
    }

    private static void title(Group root, Ui ui, String title, String subtitle) {
        TrackedLabel heading =
                ui.text(title, FontFamily.ENGRAVED, 76, PixelTheme.TITLE, 12)
                        .shadow(new Color(PixelTheme.BLACK), 4, -4);
        heading.setTouchable(Touchable.disabled);
        heading.setPosition(
                PixelTheme.CANVAS_WIDTH - TITLE_RIGHT - heading.getWidth(),
                designToStage(TITLE_TOP, heading.getHeight()));
        root.addActor(heading);

        TrackedLabel line = ui.text(subtitle, FontFamily.TYPEWRITER, 15, PixelTheme.SUBTITLE, 4);
        line.setTouchable(Touchable.disabled);
        line.setPosition(
                PixelTheme.CANVAS_WIDTH - TITLE_RIGHT - line.getWidth(),
                heading.getY() - 18 - line.getHeight());
        root.addActor(line);
    }
}
