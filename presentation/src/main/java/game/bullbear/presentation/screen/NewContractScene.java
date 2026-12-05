package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;

/** 02a Sign a new contract? Starting over with a save asks first. */
final class NewContractScene implements SceneView {
    private static final float WIDTH = 470;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var screen = new MonitorScene().terminal(root, context, MonitorScene.NEW);
        // The question takes the keyboard from the menu underneath it.
        context.resetFocus();

        var shade = context.ui().block(PixelTheme.SCREEN_SHADE);
        shade.setSize(screen.getWidth(), screen.getHeight());
        shade.addListener(
                new InputListener() {
                    @Override
                    public boolean touchDown(
                            InputEvent event, float x, float y, int pointer, int button) {
                        return true;
                    }
                });
        screen.addActor(shade);

        var dialog = new Table();
        dialog.setBackground(
                Terminal.box(
                        context, PixelTheme.SCREEN, PixelTheme.AMBER, 4, Outline.Style.DOUBLE));
        dialog.pad(20, 24, 20, 24);
        dialog.defaults().left();
        dialog.add(Terminal.amber(context, strings.get("contract.new.title"), 32, PixelTheme.AMBER))
                .padBottom(12)
                .row();
        Label warning =
                context.ui()
                        .paragraph(
                                strings.get("contract.new.warning"),
                                FontFamily.TERMINAL,
                                22,
                                PixelTheme.AMBER_DIM);
        dialog.add(warning).width(WIDTH - 48).padBottom(18).row();

        var buttons = new Table();
        var notYet = Terminal.button(context, strings.get("contract.new.cancel"), false);
        var sign = Terminal.button(context, strings.get("contract.new.sign"), true);
        buttons.add(notYet).height(44).padRight(12);
        buttons.add(sign).height(44);
        dialog.add(buttons).right().expandX();
        dialog.pack();
        dialog.setWidth(WIDTH);
        dialog.setPosition(
                (screen.getWidth() - dialog.getWidth()) / 2,
                (screen.getHeight() - dialog.getHeight()) / 2);
        screen.addActor(dialog);

        Terminal.wire(context, notYet, context::back);
        Terminal.wire(
                context,
                sign,
                () -> {
                    context.session().startRun();
                    context.open(SceneId.ROUND_START);
                });
    }
}
