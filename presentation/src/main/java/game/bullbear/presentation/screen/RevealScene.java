package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.RevealSample;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Dashes;
import game.bullbear.presentation.ui.Sparkline;
import java.util.ArrayList;
import java.util.Locale;

/** 11 Market reveal: the stake is locked and all five stocks move. Lines are illustrative. */
final class RevealScene implements SceneView {
    /** How long the lines take to draw. */
    static final float TICKING = 2.4f;

    private static final float NAME = 120;
    private static final float VALUE = 120;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window =
                RoundChrome.open(
                        root, context, strings.get("reveal.window"), Route.STOCKS, "reveal.voice");
        var body = window.body();
        body.pad(8, 12, 8, 12);
        body.defaults().growX().left();
        body.add(Terminal.amber(context, strings.get("reveal.heading"), 19, PixelTheme.AMBER_DIM))
                .padBottom(4)
                .row();
        var pixel = context.ui().skin().getRegion(FoundationSkin.PIXEL);
        float chart = Terminal.SCREEN.width() - 20 - 4 - 24 - NAME - VALUE - 24;
        var lines = new ArrayList<Sparkline>();
        for (StockId stock : context.catalog().stockIds()) {
            var row = new Table();
            row.add(
                            Terminal.amber(
                                    context,
                                    stock.name().toUpperCase(Locale.ROOT),
                                    23,
                                    PixelTheme.AMBER))
                    .width(NAME)
                    .left()
                    .padRight(12);
            var line =
                    new Sparkline(
                            pixel,
                            RevealSample.points(stock),
                            RevealSample.WIDTH,
                            RevealSample.HEIGHT,
                            PixelTheme.AMBER,
                            PixelTheme.AMBER_DARK,
                            TICKING);
            lines.add(line);
            row.add(line).width(chart).height(40).padRight(12);
            var value = Terminal.amber(context, strings.get("reveal.value"), 21, PixelTheme.AMBER);
            row.add(value).width(VALUE).right();
            body.add(row).height(47).row();
            body.add(new Dashes(pixel, PixelTheme.AMBER_DARK, 1, 2, 1)).height(1).row();
        }
        body.add().expandY().row();
        var foot = new Table();
        foot.add(Terminal.amber(context, strings.get("reveal.ticking"), 21, PixelTheme.AMBER));
        foot.add(Terminal.blink(Terminal.amber(context, "_", 21, PixelTheme.AMBER)));
        foot.add().expandX();
        var skip = Terminal.button(context, strings.get("reveal.skip"), false);
        var result = Terminal.button(context, strings.get("reveal.result"), true);
        foot.add(skip).height(44).padRight(10);
        foot.add(result).height(44);
        body.add(foot).padTop(4);
        Terminal.wire(
                context,
                skip,
                () -> {
                    if (lines.stream().allMatch(Sparkline::finished)) {
                        seeResult(context);
                    } else {
                        lines.forEach(Sparkline::finish);
                    }
                });
        Terminal.wire(context, result, () -> seeResult(context));
    }

    private static void seeResult(SceneContext context) {
        context.session().reviewReveal();
        context.replace(context.session().finalRound() ? SceneId.RESULT_FINAL : SceneId.RESULT);
    }
}
