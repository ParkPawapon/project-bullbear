package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.DeskLayout;
import game.bullbear.presentation.scene.DeskLayout.DeskObject;
import game.bullbear.presentation.scene.HoverState;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import game.bullbear.presentation.ui.Caption;
import game.bullbear.presentation.ui.LitRegion;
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
        var session = context.session();
        root.addActor(context.plate(session.hasSave() ? Plate.DESK : Plate.DESK_EMPTY));
        title(root, ui, strings.get("title"), strings.get("subtitle"));

        var hover = new HoverState();
        var lit = ui.skin().get(Plate.DESK_LIT.key(), Texture.class);
        var caption = new Caption[1];
        String idle = strings.get(session.hasSave() ? "desk.voice.back" : "desk.voice.first");

        for (DeskObject object : DeskLayout.OBJECTS) {
            var glow = new LitRegion(lit, object.box());
            root.addActor(glow);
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
            context.hotspot(
                    root,
                    object.box(),
                    object.key(),
                    () -> press(context, object),
                    on -> {
                        if (on ? hover.enter(object.key()) : hover.exit(object.key())) {
                            glow.setLit(on);
                            tag.setPaper(on ? PixelTheme.PAPER_LIT : PixelTheme.PAPER);
                            caption[0].setLine(line(strings, hover, idle));
                        }
                    });
            root.addActor(tag);
        }
        for (var idol : DeskLayout.idols(session.idols())) {
            var glow = new LitRegion(lit, idol.box());
            root.addActor(glow);
            var tag =
                    new PaperTag(
                            ui,
                            strings.get("idol." + idol.key() + ".name"),
                            strings.format(
                                    "idol.tag.hint",
                                    strings.get("idol." + idol.key() + ".category")),
                            15,
                            -2,
                            PixelTheme.PAPER_LIT);
            tag.setPosition(
                    idol.box().x() + (idol.box().width() - tag.getWidth()) / 2,
                    idol.box().stageY() + idol.box().height() + 58 - tag.getHeight());
            tag.setVisible(false);
            context.hotspot(
                    root,
                    idol.box(),
                    idol.key(),
                    () -> {},
                    on -> {
                        if (on ? hover.enter(idol.key()) : hover.exit(idol.key())) {
                            glow.setLit(on);
                            tag.setVisible(on);
                            caption[0].setLine(line(strings, hover, idle));
                        }
                    });
            root.addActor(tag);
        }

        var version =
                ui.text("v" + context.version(), FontFamily.TYPEWRITER, 11, PixelTheme.VERSION, 2);
        version.setTouchable(Touchable.disabled);
        version.setPosition(DeskLayout.VERSION_LEFT, DeskLayout.VERSION_BOTTOM);
        root.addActor(version);

        caption[0] = context.caption(root, idle);
    }

    /** The voice names the lit object, or greets the player when nothing is lit. */
    static String line(UiStrings strings, HoverState hover, String idle) {
        return hover.current().map(key -> strings.get("desk.voice." + key)).orElse(idle);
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
