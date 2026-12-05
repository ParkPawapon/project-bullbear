package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageOutcome;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** 15 Stage review: after round 3, the book is checked against the goal. */
final class StageReviewScene implements SceneView {
    private static final float BOX = (Terminal.SCREEN.width() - 20 - 4 - 28 - 10) / 2;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var session = context.session();
        var window =
                RoundChrome.open(
                        root,
                        context,
                        strings.get("review.window"),
                        null,
                        "review.voice",
                        strings.get("round.label.final"));
        var body = window.body();
        body.pad(10, 14, 10, 14);
        body.defaults().growX().left();
        body.add(
                        context.ui()
                                .text(
                                        strings.get("review.heading"),
                                        FontFamily.TERMINAL,
                                        32,
                                        PixelTheme.AMBER,
                                        1))
                .row();
        body.add(
                        RoundChrome.leader(
                                context, strings.get("bank.banked"), strings.get("value.coin"), 22))
                .height(30)
                .padTop(4)
                .row();
        body.add(
                        RoundChrome.leader(
                                context,
                                strings.get("bank.goal"),
                                strings.get("bank.goal.value"),
                                22))
                .height(30)
                .row();
        var progress = new Table();
        progress.setBackground(
                Terminal.box(context, 0, PixelTheme.AMBER_DIM, 1, Outline.Style.DASHED));
        progress.add(
                Terminal.amber(context, strings.get("bank.progress"), 18, PixelTheme.AMBER_DIM));
        body.add(progress).height(24).padTop(4).padBottom(8).row();

        var outcomes = new Table();
        Map<StageOutcome, Runnable> paint = new EnumMap<>(StageOutcome.class);
        for (StageOutcome outcome : StageOutcome.values()) {
            String key = outcome.name().toLowerCase(Locale.ROOT);
            var box = new Table();
            box.pad(6, 10, 6, 10);
            box.defaults().left();
            box.add(Terminal.amber(context, strings.get("review." + key), 22, PixelTheme.AMBER))
                    .row();
            box.add(
                            context.ui()
                                    .paragraph(
                                            strings.get("review." + key + ".note"),
                                            FontFamily.TERMINAL,
                                            18,
                                            PixelTheme.AMBER_DIM))
                    .width(BOX - 20)
                    .padTop(2);
            var chosen = Terminal.box(context, 0, PixelTheme.AMBER_DIM, 1, Outline.Style.SOLID);
            var other = Terminal.box(context, 0, PixelTheme.AMBER_DARK, 1, Outline.Style.SOLID);
            var lit = Terminal.box(context, 0, PixelTheme.AMBER, 2, Outline.Style.SOLID);
            paint.put(
                    outcome,
                    () -> box.setBackground(session.outcome() == outcome ? chosen : other));
            context.control(
                    box,
                    () -> {
                        session.pickOutcome(outcome);
                        paint.values().forEach(Runnable::run);
                    },
                    on -> {
                        if (on) {
                            box.setBackground(lit);
                        } else {
                            paint.get(outcome).run();
                        }
                    });
            outcomes.add(box).width(BOX).top().padRight(outcome == StageOutcome.MET ? 10 : 0);
        }
        paint.values().forEach(Runnable::run);
        body.add(outcomes).row();
        body.add(Terminal.amber(context, strings.get("review.note"), 18, PixelTheme.AMBER_DIM))
                .padTop(8)
                .row();
        body.add().expandY().row();
        var buttons = new Table();
        var bank = Terminal.button(context, strings.get("review.bank"), false);
        var close = Terminal.button(context, strings.get("review.close"), true);
        buttons.add(bank).height(44).padRight(10);
        buttons.add(close).height(44);
        body.add(buttons).right().fill(false, false);
        RoundStartScene.open(context, bank, SceneId.forApp(Route.BANK));
        Terminal.wire(
                context,
                close,
                () -> {
                    var next = session.outcome().closes(session.stage());
                    if (next != SceneId.STAGE_REVIEW) {
                        context.open(next);
                    }
                });
    }
}
