package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StakeDraft;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;
import java.util.Locale;

/** 09 Stocks: stocks.exe, split the stake across the five stocks. */
final class StocksScene implements SceneView {
    static final float NAME = 120;
    static final float LAST = 100;
    static final float BUY = 140;
    static final float GAP = 12;
    private static final float ROW = 46;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window =
                RoundChrome.open(
                        root, context, strings.get("stocks.window"), Route.STOCKS, "stocks.voice");
        var body = window.body();
        body.pad(8, 12, 8, 12);
        float history = Terminal.SCREEN.width() - 20 - 4 - 24 - NAME - LAST - BUY - 3 * GAP;

        var head = new Table();
        head.defaults().left().padRight(GAP);
        head.add(Terminal.amber(context, strings.get("stocks.col.stock"), 18, PixelTheme.AMBER_DIM))
                .width(NAME);
        head.add(
                        Terminal.amber(
                                context,
                                strings.get("stocks.col.history"),
                                18,
                                PixelTheme.AMBER_DIM))
                .width(history);
        head.add(Terminal.amber(context, strings.get("stocks.col.last"), 18, PixelTheme.AMBER_DIM))
                .width(LAST);
        head.add(Terminal.amber(context, strings.get("stocks.col.buy"), 18, PixelTheme.AMBER_DIM))
                .width(BUY)
                .padRight(0);
        body.add(head).left().row();
        body.add(RoundChrome.divider(context)).growX().padTop(3).padBottom(3).row();

        var draft = context.session().stake();
        for (StockId stock : context.catalog().stockIds()) {
            var row = new Table();
            row.defaults().left().padRight(GAP);
            row.add(
                            Terminal.amber(
                                    context,
                                    stock.name().toUpperCase(Locale.ROOT),
                                    23,
                                    PixelTheme.AMBER))
                    .width(NAME);
            var chart = new Table();
            chart.setBackground(
                    Terminal.box(context, 0, PixelTheme.AMBER_DARK, 1, Outline.Style.DASHED));
            chart.add(
                    Terminal.amber(
                            context, strings.get("stocks.history"), 18, PixelTheme.AMBER_DIM));
            row.add(chart).width(history).height(30);
            row.add(Terminal.amber(context, strings.get("stocks.return"), 20, PixelTheme.AMBER))
                    .width(LAST);
            row.add(field(context, draft, stock)).width(BUY).height(44).padRight(0);
            body.add(row).height(ROW).left().row();
        }
        body.add().expandY().row();
        body.add(RoundChrome.divider(context)).growX().row();

        var foot = new Table();
        var totals = new Table();
        totals.defaults().left();
        totals.add(Terminal.amber(context, strings.get("stocks.total"), 20, PixelTheme.AMBER))
                .row();
        totals.add(Terminal.amber(context, strings.get("stocks.note"), 18, PixelTheme.AMBER_DIM))
                .padTop(2);
        foot.add(totals).expandX().left();
        var confirm = Terminal.button(context, strings.get("stocks.confirm"), true);
        foot.add(confirm).height(44);
        body.add(foot).growX().padTop(6);
        Terminal.wire(context, confirm, () -> context.open(SceneId.CONFIRM));
    }

    /** A terminal text field for the Coin to put on one stock. Digits only. */
    static TextField field(SceneContext context, StakeDraft draft, StockId stock) {
        var skin = context.ui().skin();
        var style = new TextFieldStyle();
        style.font = skin.get(FoundationSkin.INPUT_FONT, BitmapFont.class);
        style.fontColor = new Color(PixelTheme.AMBER);
        style.messageFont = style.font;
        style.messageFontColor = new Color(PixelTheme.AMBER_DIM);
        style.background =
                padded(
                        Terminal.box(
                                context,
                                PixelTheme.BAR,
                                PixelTheme.AMBER_DIM,
                                1,
                                Outline.Style.SOLID));
        style.focusedBackground =
                padded(
                        Terminal.box(
                                context, PixelTheme.BAR, PixelTheme.AMBER, 2, Outline.Style.SOLID));
        style.cursor = context.ui().fill(PixelTheme.AMBER);
        style.cursor.setMinWidth(2);
        style.selection = context.ui().fill(PixelTheme.AMBER_DARK);
        var field = new TextField(draft.typed(stock), style);
        field.setMessageText(context.strings().get("value.coin"));
        field.setTextFieldFilter((text, character) -> character >= '0' && character <= '9');
        field.setMaxLength(StakeDraft.MAX_DIGITS);
        field.addListener(
                new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        draft.type(stock, field.getText());
                    }
                });
        context.control(field, () -> field.getStage().setKeyboardFocus(field), on -> {});
        return field;
    }

    private static Outline padded(Outline outline) {
        outline.setLeftWidth(10);
        outline.setRightWidth(10);
        return outline;
    }
}
