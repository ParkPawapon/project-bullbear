package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.PixelTheme;
import java.util.List;
import java.util.Locale;

/** 12 Round result: the settlement and each stock bought. Values stay placeholders. */
final class ResultScene implements SceneView {
    static final List<String> RECEIPT = List.of("stake", "returned", "net", "special", "wallet");

    private static final float COLUMN = (Terminal.SCREEN.width() - 20 - 4 - 24 - 12) / 2;

    private final boolean finalRound;

    /** {@code finalRound}: the stage's third round, whose result closes the stage (12a). */
    ResultScene(boolean finalRound) {
        this.finalRound = finalRound;
    }

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        String variant = finalRound ? ".final" : "";
        var window =
                RoundChrome.open(
                        root,
                        context,
                        strings.get("result.window"),
                        null,
                        "result.voice" + variant,
                        strings.get(finalRound ? "round.label.final" : "round.label"));
        var body = window.body();
        body.pad(10, 12, 10, 12);

        var columns = new Table();
        columns.top();
        var settlement = column(context, strings.get("result.settlement"));
        for (String row : RECEIPT) {
            settlement
                    .add(
                            RoundChrome.leader(
                                    context,
                                    strings.get("result." + row),
                                    strings.get("result." + row + ".value"),
                                    20))
                    .height(28)
                    .row();
        }
        settlement
                .add(
                        Terminal.amber(
                                context,
                                strings.get("result.settlement.note"),
                                18,
                                PixelTheme.AMBER_DIM))
                .padTop(6)
                .row();
        var perStock = column(context, strings.get("result.stocks"));
        List<StockId> bought = context.session().stake().chosen(context.catalog().stockIds());
        for (StockId stock : bought.isEmpty() ? ConfirmScene.SAMPLE : bought) {
            perStock.add(
                            RoundChrome.leader(
                                    context,
                                    stock.name().toUpperCase(Locale.ROOT),
                                    strings.get("result.stock.value"),
                                    19))
                    .height(28)
                    .row();
        }
        perStock.add(
                        Terminal.amber(
                                context,
                                strings.get("result.stocks.note"),
                                18,
                                PixelTheme.AMBER_DIM))
                .padTop(6)
                .row();
        columns.add(settlement).width(COLUMN).top().padRight(12);
        columns.add(perStock).width(COLUMN).top();
        body.add(columns).growX().top().row();
        body.add().expandY().row();
        body.add(RoundChrome.divider(context)).growX().row();

        var foot = new Table();
        foot.add(Terminal.amber(context, strings.get("result.restocked"), 20, PixelTheme.AMBER))
                .expandX()
                .left();
        var bank = Terminal.button(context, strings.get("result.bank"), false);
        var shop = Terminal.button(context, strings.get("result.shop"), false);
        var next = Terminal.button(context, strings.get("result.next" + variant), true);
        foot.add(bank).height(44).padRight(8);
        foot.add(shop).height(44).padRight(8);
        foot.add(next).height(44);
        body.add(foot).growX().padTop(6);
        RoundStartScene.open(context, bank, SceneId.forApp(Route.BANK));
        RoundStartScene.open(context, shop, SceneId.forApp(Route.SHOP));
        if (finalRound) {
            Terminal.wire(context, next, () -> context.open(SceneId.STAGE_REVIEW));
        } else {
            Terminal.wire(
                    context,
                    next,
                    () -> {
                        context.session().nextRound();
                        context.open(context.session().roundOpens());
                    });
        }
    }

    private static Table column(SceneContext context, String title) {
        var column = new Table();
        column.top().left();
        column.defaults().growX().left();
        column.add(Terminal.amber(context, title, 23, PixelTheme.AMBER)).row();
        column.add(RoundChrome.divider(context)).padTop(2).padBottom(4).row();
        return column;
    }
}
