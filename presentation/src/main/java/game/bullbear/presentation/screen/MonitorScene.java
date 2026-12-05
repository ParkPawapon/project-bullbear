package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.TerminalMenu;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Caption;
import game.bullbear.presentation.ui.Outline;
import game.bullbear.presentation.ui.TrackedLabel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 02 At the monitor: the terminal's title screen with CONTINUE and START NEW. */
final class MonitorScene implements SceneView {
    static final String CONTINUE = "continue";
    static final String NEW = "new";

    @Override
    public void build(Group root, SceneContext context) {
        terminal(root, context, null);
        root.getColor().a = 0;
        root.addAction(Actions.fadeIn(0.3f));
    }

    /**
     * Draws the title screen and returns its screen group. A non-null {@code pointAt} marks that
     * item and speaks its line, as when a dialog opens over the menu.
     */
    Group terminal(Group root, SceneContext context, String pointAt) {
        var strings = context.strings();
        var session = context.session();
        var screen = Terminal.open(root, context);
        var menu = new TerminalMenu(List.of(CONTINUE, NEW), List.of(session.hasSave(), true));
        if (pointAt != null) {
            menu.point(pointAt);
        }
        var caption = new Caption[1];

        var top = new Table();
        top.setBounds(26, screen.getHeight() - 18 - 20, screen.getWidth() - 52, 20);
        top.add(Terminal.amber(context, strings.get("terminal.brand"), 19, PixelTheme.AMBER_DIM))
                .expandX()
                .left();
        top.add(Terminal.amber(context, "v" + context.version(), 19, PixelTheme.AMBER_DIM));
        top.setTouchable(Touchable.disabled);
        screen.addActor(top);

        var column = new Table();
        column.setFillParent(true);
        column.center();
        column.add(
                        context.ui()
                                .text(
                                        strings.get("title"),
                                        FontFamily.TERMINAL,
                                        108,
                                        PixelTheme.AMBER,
                                        8)
                                .shadow(new Color(1, 0.67f, 0.16f, 0.25f), 0, 0))
                .padBottom(8)
                .row();
        column.add(
                        context.ui()
                                .text(
                                        strings.get("subtitle"),
                                        FontFamily.TERMINAL,
                                        22,
                                        PixelTheme.AMBER_DIM,
                                        4))
                .padBottom(26)
                .row();

        var nav = new Table();
        nav.setBackground(Terminal.box(context, 0, PixelTheme.AMBER_DIM, 4, Outline.Style.DOUBLE));
        nav.pad(12);
        Map<String, Runnable> repaint = new HashMap<>();
        for (String id : List.of(CONTINUE, NEW)) {
            var item = new Table();
            var mark = Terminal.amber(context, "", 30, PixelTheme.AMBER);
            var label =
                    Terminal.amber(
                            context, strings.get("terminal.menu." + id), 30, PixelTheme.AMBER);
            item.add(mark).width(22).left();
            item.add(label).expandX().left();
            TrackedLabel detail = null;
            if (CONTINUE.equals(id)) {
                detail =
                        Terminal.amber(
                                context,
                                strings.get(
                                        menu.enabled(id)
                                                ? "terminal.menu.continue.detail"
                                                : "terminal.menu.continue.none"),
                                19,
                                PixelTheme.AMBER);
                item.add(detail).right();
            }
            item.pad(0, 14, 0, 14);
            var info = detail;
            Runnable paint =
                    () -> {
                        boolean on = menu.marked(id);
                        int ink =
                                !menu.enabled(id)
                                        ? PixelTheme.AMBER_FAINT
                                        : on ? PixelTheme.SCREEN : PixelTheme.AMBER;
                        item.setBackground(on ? context.ui().fill(PixelTheme.AMBER) : null);
                        mark.setText(on ? ">" : "");
                        label.setTextColor(new Color(ink));
                        mark.setTextColor(new Color(ink));
                        if (info != null) {
                            info.setTextColor(new Color(ink));
                        }
                    };
            repaint.put(id, paint);
            paint.run();
            if (menu.enabled(id)) {
                context.control(
                        item,
                        () -> choose(context, id),
                        on -> {
                            if (on && menu.point(id)) {
                                repaint.values().forEach(Runnable::run);
                                caption[0].setLine(strings.get("monitor.voice." + id));
                            }
                        });
            }
            nav.add(item).width(380 - 24 - 8).height(48).padBottom(4).row();
        }
        column.add(nav).width(380);
        screen.addActor(column);

        var bottom = new Table();
        bottom.setBounds(26, 16, screen.getWidth() - 52, 20);
        bottom.add(
                        Terminal.amber(
                                context, strings.get("terminal.footer"), 19, PixelTheme.AMBER_DIM))
                .expandX()
                .left();
        bottom.add(
                Terminal.amber(context, strings.get("terminal.ready"), 19, PixelTheme.AMBER_DIM));
        bottom.add(Terminal.blink(Terminal.amber(context, "_", 19, PixelTheme.AMBER_DIM)));
        bottom.setTouchable(Touchable.disabled);
        screen.addActor(bottom);

        Terminal.glass(root, context);
        Terminal.backTag(
                root,
                context,
                () -> {
                    context.stepBackFromMonitor();
                    context.back();
                });
        caption[0] =
                context.caption(
                        root,
                        pointAt == null
                                ? idleLine(strings, session.hasSave())
                                : strings.get("monitor.voice." + pointAt));
        return screen;
    }

    static String idleLine(UiStrings strings, boolean hasSave) {
        return strings.get(hasSave ? "monitor.voice.save" : "monitor.voice.first");
    }

    private static void choose(SceneContext context, String id) {
        var session = context.session();
        if (NEW.equals(id)) {
            if (session.hasSave()) {
                context.open(SceneId.NEW_CONTRACT);
            } else {
                // The round screens arrive later; until then signing starts the run here.
                session.startRun();
                context.open(SceneId.MONITOR);
            }
        }
    }
}
