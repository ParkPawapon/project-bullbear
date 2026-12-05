package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import java.util.List;
import java.util.function.Consumer;

/** A stage-end moment at the desk: the room reacts and a card says what comes next. */
final class MomentDeskScene implements SceneView {
    /** A button on the card: its copy key, ink, turn and what it does. */
    record Choice(String key, int ink, float degrees, Consumer<SceneContext> press) {}

    private static final float RIGHT = 40;
    private static final float TOP = 48;

    private final StageMoment moment;
    private final Plate plate;
    private final float width;
    private final List<Choice> choices;

    MomentDeskScene(StageMoment moment, Plate plate, float width, List<Choice> choices) {
        this.moment = moment;
        this.plate = plate;
        this.width = width;
        this.choices = List.copyOf(choices);
    }

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        String key = moment.key();
        var room = context.plate(plate);
        root.addActor(room);

        var card = new Table();
        card.setBackground(context.ui().fill(PixelTheme.SHEET));
        card.pad(24, 28, 24, 28);
        card.defaults().left().padBottom(10);
        card.add(Paper.heading(context, strings.get(key + ".card.title"), 30)).row();
        card.add(
                        context.ui()
                                .paragraph(
                                        strings.get(key + ".card.text"),
                                        FontFamily.TYPEWRITER,
                                        15,
                                        PixelTheme.INK))
                .width(width - 56)
                .row();
        if (strings.has(key + ".card.note")) {
            card.add(
                            context.ui()
                                    .paragraph(
                                            strings.get(key + ".card.note"),
                                            FontFamily.TYPEWRITER,
                                            13,
                                            PixelTheme.INK_SOFT))
                    .width(width - 56)
                    .row();
        }
        // The design lets the buttons wrap; fill each row up to the card's inner width.
        var buttons = new Table();
        buttons.right();
        float size = choices.size() > 2 ? 14 : 15;
        float inner = width - 56;
        var row = new Table();
        float used = 0;
        for (Choice choice : choices) {
            var button =
                    Paper.button(
                            context,
                            strings.get(choice.key()),
                            choice.ink(),
                            size,
                            choice.degrees(),
                            () -> choice.press().accept(context));
            float needed = button.getWidth() + (used > 0 ? 10 : 0);
            if (used > 0 && used + needed > inner) {
                buttons.add(row).right().row();
                row = new Table();
                used = 0;
                needed = button.getWidth();
            }
            row.add(button).padLeft(used > 0 ? 10 : 0).padTop(10);
            used += needed;
        }
        buttons.add(row).right();
        card.add(buttons).right().padBottom(0);
        card.pack();
        card.setWidth(width);
        card.setPosition(
                PixelTheme.CANVAS_WIDTH - RIGHT - width,
                PixelTheme.CANVAS_HEIGHT - TOP - card.getHeight());
        card.setTransform(true);
        card.setOrigin(Align.center);
        card.setRotation(1);
        var shadow = context.ui().block(0x00000099);
        shadow.setBounds(card.getX() + 6, card.getY() - 8, card.getWidth(), card.getHeight());
        shadow.setOrigin(Align.center);
        shadow.setRotation(1);
        var overlay = new Group();
        overlay.addActor(shadow);
        overlay.addActor(card);
        root.addActor(overlay);

        var caption = context.caption(root, strings.get(key + ".voice.desk"));
        if (context.takeStepBack()) {
            caption.setLine(strings.get(key + ".voice.pull"));
            Camera.pullOut(room, overlay, () -> caption.setLine(strings.get(key + ".voice.desk")));
        } else {
            overlay.getColor().a = 0;
            overlay.addAction(Actions.fadeIn(0.3f));
        }
    }
}
