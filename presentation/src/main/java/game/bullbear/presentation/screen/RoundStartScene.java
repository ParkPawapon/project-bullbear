package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import java.util.Optional;

/** 07 Round start: interest is paid into the wallet before the news. */
final class RoundStartScene implements SceneView {
    static final String[] PAID = {"interest", "income", "wallet"};

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window =
                RoundChrome.open(root, context, strings.get("round.window"), null, "round.voice");
        var body = window.body();
        body.pad(10, 14, 10, 14);
        body.defaults().left().growX();
        body.add(
                        context.ui()
                                .text(
                                        strings.get("round.label"),
                                        FontFamily.TERMINAL,
                                        38,
                                        PixelTheme.AMBER,
                                        2))
                .row();
        body.add(Terminal.amber(context, strings.get("round.goal"), 20, PixelTheme.AMBER_DIM))
                .padTop(8)
                .row();
        body.add(Terminal.amber(context, strings.get("round.paid"), 22, PixelTheme.AMBER))
                .padTop(14)
                .row();
        body.add(RoundChrome.divider(context)).padTop(2).padBottom(4).row();
        for (String row : PAID) {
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
                                        strings.get("round.note"),
                                        FontFamily.TERMINAL,
                                        18,
                                        PixelTheme.AMBER_DIM))
                .width(Terminal.SCREEN.width() - 20 - 28 - 4)
                .padTop(8)
                .row();
        body.add().expandY().row();
        var buttons = new Table();
        var bank = Terminal.button(context, strings.get("round.bank"), false);
        var wire = Terminal.button(context, strings.get("round.wire"), true);
        buttons.add(bank).height(44).padRight(10);
        buttons.add(wire).height(44);
        body.add(buttons).right().fill(false, false);
        open(context, bank, SceneId.forApp(Route.BANK));
        open(context, wire, SceneId.forApp(Route.NEWS));
    }

    /** Wires a button to a scene that may arrive in a later frame. */
    static void open(SceneContext context, Table button, Optional<SceneId> target) {
        Terminal.wire(context, button, () -> target.ifPresent(context::open));
    }
}
