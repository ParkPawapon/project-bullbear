package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.DeskLayout;
import game.bullbear.presentation.scene.DeskLayout.DeskObject;
import game.bullbear.presentation.scene.HoverState;
import game.bullbear.presentation.scene.SceneId;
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
    private static final float TITLE_SIZE = 76;

    /** The subtitle's line box: 15-unit type at the normal 1.2 line height, 10 below the title. */
    private static final float SUBTITLE_TOP = TITLE_TOP + TITLE_SIZE + 10;

    private static final float SUBTITLE_LINE = 18;

    @Override
    public void build(Group root, SceneContext context) {
        draw(root, context, null);
    }

    /**
     * Draws the desk. A panel opened from the desk passes the line the voice says while it is open;
     * {@code null} keeps the desk's own lines.
     */
    static Image draw(Group root, SceneContext context, String panelLine) {
        var ui = context.ui();
        var strings = context.strings();
        var session = context.session();
        var plate = context.plate(session.hasSave() ? Plate.DESK : Plate.DESK_EMPTY);
        root.addActor(plate);
        var overlay = new Group();
        overlay.setSize(PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
        title(overlay, ui, strings.get("title"), strings.get("subtitle"));

        var hover = new HoverState();
        var lit = context.texture(Plate.DESK_LIT);
        var caption = new Caption[1];
        var monitorPress = new Runnable[1];
        String idle = strings.get(session.hasSave() ? "desk.voice.back" : "desk.voice.first");

        for (DeskObject object : DeskLayout.OBJECTS) {
            var glow = new LitRegion(lit, object.box());
            overlay.addActor(glow);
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
                    overlay,
                    object.box(),
                    object.key(),
                    () -> {
                        if (object == DeskLayout.MONITOR) {
                            monitorPress[0].run();
                        } else {
                            press(context, object);
                        }
                    },
                    on -> {
                        if (on ? hover.enter(object.key()) : hover.exit(object.key())) {
                            glow.setLit(on);
                            tag.setPaper(on ? PixelTheme.PAPER_LIT : PixelTheme.PAPER);
                            caption[0].setLine(line(strings, hover, idle));
                        }
                    });
            overlay.addActor(tag);
        }
        for (var idol : DeskLayout.idols(session.idols())) {
            var glow = new LitRegion(lit, idol.box());
            overlay.addActor(glow);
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
                    overlay,
                    idol.box(),
                    idol.key(),
                    () -> {
                        context.session().pickUp(idol.key());
                        context.open(SceneId.IDOL);
                    },
                    on -> {
                        if (on ? hover.enter(idol.key()) : hover.exit(idol.key())) {
                            glow.setLit(on);
                            tag.setVisible(on);
                            caption[0].setLine(line(strings, hover, idle));
                        }
                    });
            overlay.addActor(tag);
        }

        var version =
                ui.text("v" + context.version(), FontFamily.TYPEWRITER, 11, PixelTheme.VERSION, 2);
        version.setTouchable(Touchable.disabled);
        version.setPosition(DeskLayout.VERSION_LEFT, DeskLayout.VERSION_BOTTOM);
        overlay.addActor(version);

        root.addActor(overlay);
        caption[0] = context.caption(root, panelLine == null ? idle : panelLine);
        if (context.takeStepBack()) {
            caption[0].setLine(strings.get("desk.voice.pull"));
            Camera.pullOut(plate, overlay, () -> caption[0].setLine(idle));
        }
        monitorPress[0] =
                () -> {
                    root.setTouchable(Touchable.disabled);
                    caption[0].setLine(strings.get("desk.voice.push"));
                    Camera.pushIn(plate, overlay, () -> context.open(SceneId.MONITOR));
                };
        return plate;
    }

    /** The voice names the lit object, or greets the player when nothing is lit. */
    static String line(UiStrings strings, HoverState hover, String idle) {
        return hover.current().map(key -> strings.get("desk.voice." + key)).orElse(idle);
    }

    private static void press(SceneContext context, DeskObject object) {
        if (object == DeskLayout.DOOR) {
            context.open(SceneId.DOOR);
        } else if (object == DeskLayout.LEDGER) {
            context.open(SceneId.LEDGER);
        } else if (object == DeskLayout.CONTRACT) {
            context.open(SceneId.TERMS);
        }
    }

    /** The stage y that centres a box of {@code height} on a design line box. */
    static float centredOn(float designTop, float lineBox, float height) {
        return PixelTheme.CANVAS_HEIGHT - designTop - lineBox / 2 - height / 2;
    }

    private static float designToStage(float top, float height) {
        return PixelTheme.CANVAS_HEIGHT - top - height;
    }

    private static void title(Group root, Ui ui, String title, String subtitle) {
        TrackedLabel heading =
                ui.text(title, FontFamily.ENGRAVED, TITLE_SIZE, PixelTheme.TITLE, 12)
                        .shadow(new Color(PixelTheme.BLACK), 4, -4);
        heading.setTouchable(Touchable.disabled);
        // The design sets the title in a 76-unit line box; centre the font's own box on it.
        heading.setPosition(
                PixelTheme.CANVAS_WIDTH - TITLE_RIGHT - heading.getWidth(),
                centredOn(TITLE_TOP, TITLE_SIZE, heading.getHeight()));
        root.addActor(heading);

        TrackedLabel line = ui.text(subtitle, FontFamily.TYPEWRITER, 15, PixelTheme.SUBTITLE, 4);
        line.setTouchable(Touchable.disabled);
        line.setPosition(
                PixelTheme.CANVAS_WIDTH - TITLE_RIGHT - line.getWidth(),
                centredOn(SUBTITLE_TOP, SUBTITLE_LINE, line.getHeight()));
        root.addActor(line);
    }
}
