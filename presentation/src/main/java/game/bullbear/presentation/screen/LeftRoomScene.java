package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;

/** 06a Left the room: the line goes dead, then the window closes unless the player comes back. */
final class LeftRoomScene implements SceneView {
    /** How long the dead line holds before the window closes. */
    static final float CLOSE_AFTER = 3.5f;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var dark = context.ui().block(PixelTheme.BLACK);
        dark.setSize(PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
        root.addActor(dark);

        var column = new Table();
        column.setFillParent(true);
        column.center();
        column.add(Paper.type(context, strings.get("gone.line"), 26, PixelTheme.CREAM, 0))
                .padBottom(20)
                .row();
        column.add(Paper.type(context, strings.get("gone.note"), 13, PixelTheme.SUBTITLE, 1))
                .padBottom(32)
                .row();
        var back = new Table();
        var resting = Terminal.box(context, 0, PixelTheme.VERSION, 2, Outline.Style.SOLID);
        var lit = Terminal.box(context, 0, PixelTheme.CREAM, 2, Outline.Style.SOLID);
        back.setBackground(resting);
        back.pad(12, 22, 12, 22);
        back.add(Paper.type(context, strings.get("gone.back"), 15, PixelTheme.CREAM, 3));
        context.control(
                back, () -> context.flowHome(), on -> back.setBackground(on ? lit : resting));
        column.add(back).minHeight(48);
        root.addActor(column);

        // The countdown lives on the scene's own actor, so leaving the scene cancels it.
        column.addAction(Actions.delay(CLOSE_AFTER, Actions.run(context::exit)));
    }
}
