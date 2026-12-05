package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.domain.charm.CharmCategory;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.ShopShelf;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;
import java.util.Locale;

/** 14 Shop: shop.exe, charm slots by category; sold slots stay empty until restock. */
final class ShopScene implements SceneView {
    static final int CHARM_SPACES = 4;

    private final boolean bought;

    /** {@code bought}: the shop after a purchase (14a), whose voice says the slot stays empty. */
    ShopScene(boolean bought) {
        this.bought = bought;
    }

    private static final float SLOT_HEIGHT = 226;
    private static final float SLOT_WIDTH = (Terminal.SCREEN.width() - 20 - 4 - 24 - 24) / 4;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var shelf = context.session().shelf();
        var window =
                RoundChrome.open(
                        root,
                        context,
                        strings.get("shop.window"),
                        Route.SHOP,
                        bought ? "shop.voice.bought" : "shop.voice");
        var body = window.body();
        body.pad(8, 12, 8, 12);
        body.add(Terminal.amber(context, strings.get("shop.line"), 19, PixelTheme.AMBER_DIM))
                .left()
                .padBottom(8)
                .row();
        var slots = new Table();
        for (int slot = 0; slot < ShopShelf.SLOTS.size(); slot++) {
            var card = shelf.sold(slot) ? sold(context) : open(context, slot);
            slots.add(card).width(SLOT_WIDTH).height(SLOT_HEIGHT).padRight(slot < 3 ? 8 : 0);
        }
        body.add(slots).left().row();
        body.add().expandY().row();
        body.add(RoundChrome.divider(context)).growX().row();

        var foot = new Table();
        foot.add(Terminal.amber(context, strings.get("shop.charms"), 20, PixelTheme.AMBER))
                .padRight(10);
        for (int space = 0; space < CHARM_SPACES; space++) {
            var square = new Table();
            square.setBackground(
                    Terminal.box(context, 0, PixelTheme.AMBER_DIM, 1, Outline.Style.DASHED));
            foot.add(square).size(34).padRight(6);
        }
        foot.add(Terminal.amber(context, strings.get("shop.held"), 19, PixelTheme.AMBER_DIM))
                .padLeft(4);
        foot.add().expandX();
        var done = Terminal.button(context, strings.get("shop.done"), false);
        foot.add(done).height(44);
        body.add(foot).growX().padTop(6);
        Terminal.wire(context, done, context::back);
    }

    private static Table open(SceneContext context, int slot) {
        var strings = context.strings();
        CharmCategory category = ShopShelf.SLOTS.get(slot);
        String key = category.name().toLowerCase(Locale.ROOT);
        var card = new Table();
        card.setBackground(Terminal.box(context, 0, PixelTheme.AMBER_DIM, 1, Outline.Style.SOLID));
        card.pad(8);
        card.top().left();
        card.defaults().left().padBottom(5);
        var tag = new Table();
        tag.setBackground(context.ui().fill(PixelTheme.AMBER));
        tag.pad(0, 6, 0, 6);
        tag.add(
                Terminal.amber(
                        context, strings.get("shop.category." + key), 17, PixelTheme.SCREEN));
        card.add(tag).row();
        card.add(Terminal.amber(context, strings.get("shop.name"), 21, PixelTheme.AMBER)).row();
        card.add(
                        context.ui()
                                .paragraph(
                                        strings.get("shop.does." + key),
                                        FontFamily.TERMINAL,
                                        18,
                                        PixelTheme.AMBER_DIM))
                .width(SLOT_WIDTH - 16)
                .row();
        card.add().expandY().row();
        card.add(Terminal.amber(context, strings.get("shop.price"), 19, PixelTheme.AMBER)).row();
        var buy = Terminal.button(context, strings.get("shop.buy"), true);
        card.add(buy).growX().height(44).padBottom(0);
        Terminal.wire(context, buy, () -> buy(context, slot));
        return card;
    }

    private static Table sold(SceneContext context) {
        var strings = context.strings();
        var card = new Table();
        card.setBackground(
                Terminal.box(context, 0, PixelTheme.AMBER_DARK, 1, Outline.Style.DASHED));
        card.pad(8);
        card.add(Terminal.amber(context, strings.get("shop.sold"), 26, PixelTheme.AMBER_DIM))
                .padBottom(6)
                .row();
        var note =
                context.ui()
                        .paragraph(
                                strings.get("shop.empty"),
                                FontFamily.TERMINAL,
                                18,
                                PixelTheme.AMBER_DIM);
        note.setAlignment(com.badlogic.gdx.utils.Align.center);
        card.add(note).width(SLOT_WIDTH - 16);
        return card;
    }

    /** Empties the slot and shows the shop after a purchase, in place of the shop before it. */
    static void buy(SceneContext context, int slot) {
        if (context.session().shelf().buy(slot)) {
            context.replace(SceneId.SHOP_BOUGHT);
        }
    }
}
