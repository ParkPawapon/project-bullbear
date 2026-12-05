package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;

/** A terminal question over a dimmed screen: a title, a warning and two answers. */
final class Question {
    static final float WIDTH = 470;

    private Question() {}

    /**
     * Dims {@code screen}, takes keyboard focus from what is under it and asks. The first answer is
     * outlined, the second filled.
     */
    static void ask(
            SceneContext context,
            Group screen,
            String title,
            String warning,
            String cancelLabel,
            Runnable cancel,
            String confirmLabel,
            Runnable confirm) {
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
        dialog.add(Terminal.amber(context, title, 32, PixelTheme.AMBER)).padBottom(12).row();
        dialog.add(context.ui().paragraph(warning, FontFamily.TERMINAL, 22, PixelTheme.AMBER_DIM))
                .width(WIDTH - 48)
                .padBottom(18)
                .row();
        var buttons = new Table();
        var no = Terminal.button(context, cancelLabel, false);
        var yes = Terminal.button(context, confirmLabel, true);
        buttons.add(no).height(44).padRight(12);
        buttons.add(yes).height(44);
        dialog.add(buttons).right().expandX();
        dialog.pack();
        dialog.setWidth(WIDTH);
        dialog.setPosition(
                (screen.getWidth() - dialog.getWidth()) / 2,
                (screen.getHeight() - dialog.getHeight()) / 2);
        screen.addActor(dialog);
        Terminal.wire(context, no, cancel);
        Terminal.wire(context, yes, confirm);
    }
}
