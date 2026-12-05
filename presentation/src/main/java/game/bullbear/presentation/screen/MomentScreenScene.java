package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** A stage-end moment on the monitor: the verdict, then STEP BACK to the desk. */
final class MomentScreenScene implements SceneView {
    private final StageMoment moment;

    MomentScreenScene(StageMoment moment) {
        this.moment = moment;
    }

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        String key = moment.key();
        var screen = Terminal.open(root, context);
        var column = new Table();
        column.setFillParent(true);
        column.center();
        column.add(
                        context.ui()
                                .text(
                                        strings.get(key + ".title"),
                                        FontFamily.TERMINAL,
                                        moment.titleSize(),
                                        PixelTheme.AMBER,
                                        moment.tracking()))
                .padBottom(8)
                .row();
        column.add(Terminal.amber(context, strings.get(key + ".detail"), 22, PixelTheme.AMBER_DIM))
                .row();
        column.add(Terminal.amber(context, strings.get(key + ".line"), 28, PixelTheme.AMBER))
                .padTop(14)
                .row();
        if (moment.footnote()) {
            column.add(
                            Terminal.amber(
                                    context,
                                    strings.get(key + ".footnote"),
                                    20,
                                    PixelTheme.AMBER_DIM))
                    .padTop(8)
                    .row();
        }
        var step = Terminal.button(context, strings.get("moment.step"), true);
        column.add(step).height(44).padTop(22);
        screen.addActor(column);
        Terminal.glass(root, context);
        context.caption(root, strings.get(key + ".voice.screen"));
        Terminal.wire(context, step, () -> stepBack(context));
        root.getColor().a = 0;
        root.addAction(Actions.fadeIn(0.3f));
    }

    /** Pulls the camera back to the desk, where the moment plays out. */
    void stepBack(SceneContext context) {
        SceneId.forName(moment.name() + "_DESK")
                .ifPresent(
                        scene -> {
                            context.stepBackFromMonitor();
                            context.open(scene);
                        });
    }
}
