package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StakeDraft;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import java.util.List;
import java.util.Locale;

/** 10 Confirm purchase: check the split before it is locked in. */
final class ConfirmScene implements SceneView {
    /** The design's example when nothing has been typed yet. */
    static final List<StockId> SAMPLE = List.of(StockId.STABLE, StockId.VOLATILE, StockId.WILDCARD);

    /** One line of the purchase: the stock and what was typed for it, or the placeholder. */
    record Line(String stock, String amount) {}

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window =
                RoundChrome.open(
                        root,
                        context,
                        strings.get("confirm.window"),
                        Route.STOCKS,
                        "confirm.voice");
        var body = window.body();
        body.pad(10, 14, 10, 14);
        body.defaults().growX().left();
        body.add(Terminal.amber(context, strings.get("confirm.heading"), 26, PixelTheme.AMBER))
                .row();
        body.add(RoundChrome.divider(context)).padTop(2).padBottom(4).row();
        for (Line line : lines(strings, context.session().stake(), context.catalog().stockIds())) {
            body.add(RoundChrome.leader(context, line.stock(), line.amount(), 22)).height(30).row();
        }
        body.add(RoundChrome.divider(context)).padTop(4).row();
        body.add(
                        RoundChrome.leader(
                                context,
                                strings.get("confirm.total"),
                                strings.get("value.coin"),
                                24))
                .height(34)
                .padTop(4)
                .row();
        body.add(
                        RoundChrome.leader(
                                context,
                                strings.get("confirm.after"),
                                strings.get("value.coin"),
                                21,
                                PixelTheme.AMBER_DIM))
                .height(28)
                .row();
        body.add(
                        context.ui()
                                .paragraph(
                                        strings.get("confirm.note"),
                                        FontFamily.TERMINAL,
                                        18,
                                        PixelTheme.AMBER_DIM))
                .width(Terminal.SCREEN.width() - 20 - 4 - 28)
                .padTop(6)
                .row();
        body.add().expandY().row();
        var buttons = new Table();
        var back = Terminal.button(context, strings.get("confirm.back"), false);
        var confirm = Terminal.button(context, strings.get("confirm.confirm"), true);
        buttons.add(back).height(44).padRight(10);
        buttons.add(confirm).height(44);
        body.add(buttons).right().fill(false, false);
        Terminal.wire(context, back, () -> context.open(SceneId.STOCKS));
        Terminal.wire(context, confirm, () -> context.open(SceneId.REVEAL));
    }

    /** The stocks with an amount typed, or the design's example when none are. */
    static List<Line> lines(UiStrings strings, StakeDraft draft, List<StockId> order) {
        var chosen = draft.chosen(order);
        if (chosen.isEmpty()) {
            return SAMPLE.stream()
                    .map(stock -> new Line(name(stock), strings.get("value.coin")))
                    .toList();
        }
        return chosen.stream()
                .map(
                        stock ->
                                new Line(
                                        name(stock),
                                        strings.format("confirm.amount", draft.typed(stock))))
                .toList();
    }

    private static String name(StockId stock) {
        return stock.name().toUpperCase(Locale.ROOT);
    }
}
