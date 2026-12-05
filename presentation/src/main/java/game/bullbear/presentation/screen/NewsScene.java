package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.WireSample;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;

/** 08 News: news.net, the sources on the line and their claims. */
final class NewsScene implements SceneView {
    private static final float BODY = Terminal.SCREEN.width() - 20 - 4 - 24;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window =
                RoundChrome.open(
                        root, context, strings.get("news.window"), Route.NEWS, "news.voice");
        var body = window.body();
        body.pad(8, 12, 8, 12);
        body.defaults().left();
        body.add(
                        Terminal.amber(
                                context,
                                strings.format(
                                        "news.line",
                                        WireSample.VISIBLE.size(),
                                        context.catalog().sourceIds().size()),
                                19,
                                PixelTheme.AMBER_DIM))
                .padBottom(7)
                .row();

        var grid = new Table();
        float column = (BODY - 16) / 3;
        for (var source : WireSample.VISIBLE) {
            var stack = new Table();
            stack.top().left();
            stack.defaults().left().growX();
            stack.add(
                            Terminal.amber(
                                    context,
                                    strings.format("news.source", source.id().name()),
                                    24,
                                    PixelTheme.AMBER))
                    .row();
            stack.add(RoundChrome.divider(context)).padTop(2).padBottom(5).row();
            stack.add(
                            Terminal.amber(
                                    context,
                                    strings.get("news.reliability"),
                                    18,
                                    PixelTheme.AMBER_DIM))
                    .padBottom(4)
                    .row();
            stack.add(Terminal.amber(context, strings.get("news.rate"), 18, PixelTheme.AMBER_DIM))
                    .padBottom(5)
                    .row();
            for (var story : source.stories()) {
                var card = new Table();
                card.setBackground(
                        Terminal.box(context, 0, PixelTheme.AMBER_DARK, 1, Outline.Style.DASHED));
                card.pad(4, 8, 4, 8);
                card.defaults().left().expandX();
                card.add(Terminal.amber(context, story.claim(), 20, PixelTheme.AMBER)).row();
                card.add(
                                Terminal.amber(
                                        context,
                                        strings.get("news.headline"),
                                        19,
                                        PixelTheme.AMBER_DIM))
                        .padTop(4);
                stack.add(card).padBottom(5).row();
            }
            grid.add(stack).width(column).top().padRight(8);
        }
        body.add(grid).row();

        var locked = new Table();
        for (var source : WireSample.LOCKED) {
            var row = new Table();
            row.setBackground(
                    Terminal.box(context, 0, PixelTheme.AMBER_DEEP, 1, Outline.Style.SOLID));
            row.pad(4, 8, 4, 8);
            row.add(
                            Terminal.amber(
                                    context,
                                    strings.format("news.locked", source.name()),
                                    19,
                                    PixelTheme.AMBER_FAINT))
                    .expandX()
                    .left();
            locked.add(row).width((BODY - 8) / 2).padRight(8);
        }
        body.add(locked).padTop(2).row();
        body.add(Terminal.amber(context, strings.get("news.note"), 18, PixelTheme.AMBER_DIM))
                .padTop(8)
                .row();
        body.add().expandY().row();
        var stocks = Terminal.button(context, strings.get("news.stocks"), true);
        body.add(stocks).height(44).right().expandX();
        RoundStartScene.open(context, stocks, SceneId.forApp(Route.STOCKS));
    }
}
