package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** 19 Endless round: the campaign is won; rounds go on with rising goals. */
final class EndlessScene implements SceneView {
    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window =
                RoundChrome.open(
                        root, context, strings.get("endless.window"), null, "endless.voice");
        var body = window.body();
        body.pad(10, 14, 10, 14);
        body.defaults().left().growX();
        var heading = new Table();
        var badge = new Table();
        badge.setBackground(context.ui().fill(PixelTheme.AMBER));
        badge.pad(0, 10, 0, 10);
        badge.add(
                context.ui()
                        .text(
                                strings.get("endless.badge"),
                                FontFamily.TERMINAL,
                                26,
                                PixelTheme.SCREEN,
                                3));
        heading.add(badge).padRight(14);
        heading.add(
                context.ui()
                        .text(
                                strings.get("round.label"),
                                FontFamily.TERMINAL,
                                34,
                                PixelTheme.AMBER,
                                1));
        body.add(heading).fill(false, false).row();
        body.add(Terminal.amber(context, strings.get("endless.goal"), 20, PixelTheme.AMBER_DIM))
                .padTop(8)
                .row();
        body.add(Terminal.amber(context, strings.get("round.paid"), 22, PixelTheme.AMBER))
                .padTop(14)
                .row();
        body.add(RoundChrome.divider(context)).padTop(2).padBottom(4).row();
        for (String row : RoundStartScene.PAID) {
            body.add(
                            RoundChrome.leader(
                                    context,
                                    strings.get("round.paid." + row),
                                    strings.get("value.coin"),
                                    21))
                    .height(26)
                    .padTop(4)
                    .row();
        }
        body.add(
                        context.ui()
                                .paragraph(
                                        strings.get("endless.note"),
                                        FontFamily.TERMINAL,
                                        18,
                                        PixelTheme.AMBER_DIM))
                .width(Terminal.SCREEN.width() - 20 - 28 - 4)
                .padTop(8)
                .row();
        body.add().expandY().row();
        var buttons = new Table();
        var finish = Terminal.button(context, strings.get("endless.finish"), false);
        var wire = Terminal.button(context, strings.get("round.wire"), true);
        buttons.add(finish).height(44).padRight(10);
        buttons.add(wire).height(44);
        body.add(buttons).right().fill(false, false);
        Terminal.wire(
                context,
                finish,
                () -> {
                    context.session().finishPreview();
                    context.stepBackFromMonitor();
                    context.flowHome();
                });
        RoundStartScene.open(context, wire, SceneId.forApp(Route.NEWS));
    }
}
