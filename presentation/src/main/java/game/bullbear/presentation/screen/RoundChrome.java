package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Caption;
import game.bullbear.presentation.ui.Dashes;
import game.bullbear.presentation.ui.Outline;
import java.util.List;

/** The terminal during a round: status bar, one app window and the taskbar, under the glass. */
final class RoundChrome {
    static final float STATUS = 34;
    static final float TASKBAR = 52;
    static final float TITLE = 28;
    static final List<Route> APPS = List.of(Route.NEWS, Route.STOCKS, Route.BANK, Route.SHOP);

    /** The app window's body, where a scene lays out its content, and the scene's caption. */
    record Window(Group screen, Table body, Caption caption) {}

    private RoundChrome() {}

    /**
     * Draws the round chrome around an app window titled {@code title}. {@code active} marks a
     * taskbar app, or {@code null} for none.
     */
    static Window open(Group root, SceneContext context, String title, Route active, String voice) {
        return open(root, context, title, active, voice, context.strings().get("round.label"));
    }

    /** As {@link #open}, with the status bar's round label given, as on the stage's last round. */
    static Window open(
            Group root,
            SceneContext context,
            String title,
            Route active,
            String voice,
            String roundLabel) {
        var strings = context.strings();
        var screen = Terminal.open(root, context);
        var frame = new Table();
        frame.setSize(Terminal.SCREEN.width(), Terminal.SCREEN.height());
        frame.add(status(context, roundLabel)).height(STATUS).width(Terminal.SCREEN.width()).row();

        var window = new Table();
        window.setBackground(
                Terminal.box(context, 0, PixelTheme.AMBER_DIM, 2, Outline.Style.SOLID));
        var bar = new Table();
        bar.setBackground(context.ui().fill(PixelTheme.AMBER));
        bar.pad(0, 10, 0, 10);
        bar.add(Terminal.amber(context, title, 21, PixelTheme.SCREEN)).expandX().left();
        bar.add(Terminal.amber(context, "[_] [x]", 21, PixelTheme.SCREEN));
        window.add(bar).height(TITLE).growX().row();
        var body = new Table();
        body.top().left();
        window.add(body).grow();
        // Fixed to the tube face: content never widens the window past the screen.
        frame.add(window)
                .width(Terminal.SCREEN.width() - 20)
                .height(Terminal.SCREEN.height() - STATUS - TASKBAR - 20)
                .pad(10)
                .row();

        frame.add(taskbar(context, active)).height(TASKBAR).width(Terminal.SCREEN.width());
        screen.addActor(frame);

        Terminal.glass(root, context);
        Terminal.backTag(
                root,
                context,
                () -> {
                    context.stepBackFromMonitor();
                    context.flowHome();
                });
        var caption = context.caption(root, strings.get(voice));
        return new Window(screen, body, caption);
    }

    private static Table status(SceneContext context, String roundLabel) {
        var strings = context.strings();
        var bar = new Table();
        bar.setBackground(context.ui().fill(PixelTheme.BAR));
        bar.pad(0, 14, 0, 14);
        bar.setTouchable(Touchable.disabled);
        bar.add(Terminal.amber(context, roundLabel, 19, PixelTheme.AMBER)).expandX().left();
        for (String key : new String[] {"wallet", "bank", "special"}) {
            bar.add(Terminal.amber(context, strings.get("status." + key), 19, PixelTheme.AMBER_DIM))
                    .padLeft(16)
                    .padRight(6);
            bar.add(
                    Terminal.amber(
                            context,
                            strings.get("status." + key + ".value"),
                            19,
                            PixelTheme.AMBER));
        }
        var wrapper = new Table();
        wrapper.add(bar).grow().row();
        wrapper.add(context.ui().block(PixelTheme.AMBER_DARK)).height(1).growX();
        return wrapper;
    }

    private static Table taskbar(SceneContext context, Route active) {
        var strings = context.strings();
        var bar = new Table();
        bar.setBackground(context.ui().fill(PixelTheme.BAR));
        bar.pad(0, 8, 0, 8);
        for (Route app : APPS) {
            String label = strings.get("app." + app.name().toLowerCase(java.util.Locale.ROOT));
            boolean on = app == active;
            var tab = new Table();
            tab.pad(0, 12, 0, 12);
            var text =
                    Terminal.amber(context, label, 21, on ? PixelTheme.SCREEN : PixelTheme.AMBER);
            tab.add(text);
            var resting =
                    on
                            ? Terminal.box(
                                    context,
                                    PixelTheme.AMBER,
                                    PixelTheme.AMBER,
                                    0,
                                    Outline.Style.NONE)
                            : Terminal.box(
                                    context, 0, PixelTheme.AMBER_DARK, 1, Outline.Style.SOLID);
            var lit = Terminal.box(context, 0, PixelTheme.AMBER, 1, Outline.Style.SOLID);
            tab.setBackground(resting);
            var target = SceneId.forApp(app);
            if (!on && target.isPresent()) {
                context.control(
                        tab,
                        () -> context.open(target.get()),
                        hover -> tab.setBackground(hover ? lit : resting));
            }
            bar.add(tab).height(44).padRight(6);
        }
        bar.add().expandX();
        bar.add(Terminal.amber(context, strings.get("taskbar.line"), 21, PixelTheme.AMBER_DIM))
                .padRight(6);
        bar.add(Terminal.blink(Terminal.amber(context, "\u25cf", 21, PixelTheme.AMBER_DIM)))
                .padRight(6);
        var wrapper = new Table();
        wrapper.add(context.ui().block(PixelTheme.AMBER_DARK)).height(1).growX().row();
        wrapper.add(bar).grow();
        return wrapper;
    }

    /** A label, a dotted leader and a value on one line, as the terminal's ledgers print. */
    static Table leader(SceneContext context, String label, String value, float size) {
        return leader(context, label, value, size, PixelTheme.AMBER);
    }

    static Table leader(SceneContext context, String label, String value, float size, int rgba) {
        var line = new Table();
        line.add(Terminal.amber(context, label, size, rgba)).left().padRight(6);
        line.add(
                        new Dashes(
                                context.ui().skin().getRegion(FoundationSkin.PIXEL),
                                PixelTheme.AMBER_DARK,
                                2,
                                2,
                                2))
                .growX()
                .bottom()
                .padBottom(3)
                .minWidth(12);
        line.add(Terminal.amber(context, value, size, rgba)).right().padLeft(6);
        return line;
    }

    /** A solid one-pixel rule in the terminal's dark amber. */
    static Table divider(SceneContext context) {
        var rule = new Table();
        rule.add(context.ui().block(PixelTheme.AMBER_DARK)).height(1).growX();
        return rule;
    }
}
