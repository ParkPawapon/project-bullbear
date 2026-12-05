package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** 04 Contract: how to play, read off the contract on the desk. */
final class TermsScene implements SceneView {
    /** The numbered terms, in the contract's order. */
    static final int TERMS = 7;

    private static final float WIDTH = 660;
    private static final float TEXT = WIDTH - 72 - 26;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        DeskScene.draw(root, context, strings.get("terms.voice"));
        Paper.dim(root, context, PixelTheme.DIM);

        var sheet = new Table();
        sheet.setBackground(context.ui().fill(PixelTheme.SHEET));
        sheet.pad(30, 36, 30, 36);
        sheet.defaults().left();
        sheet.add(Paper.heading(context, strings.get("terms.title"), 32)).padBottom(8).row();
        sheet.add(Paper.type(context, strings.get("terms.note"), 13, PixelTheme.INK_SOFT, 0))
                .padBottom(12)
                .row();
        var list = new Table();
        list.defaults().top().left();
        for (int term = 1; term <= TERMS; term++) {
            list.add(Paper.type(context, term + ".", 16, PixelTheme.INK, 0)).width(26).padTop(3);
            var line =
                    context.ui()
                            .paragraph(
                                    strings.get("terms." + term),
                                    FontFamily.TYPEWRITER,
                                    16,
                                    PixelTheme.INK);
            list.add(line).width(TEXT).padBottom(5).row();
        }
        sheet.add(list).padBottom(8).row();

        var foot = new Table();
        foot.add(Paper.type(context, "X", 15, PixelTheme.INK, 0)).bottom().padRight(6);
        foot.add(context.ui().block(PixelTheme.INK_HEAVY))
                .width(200)
                .height(1.5f)
                .bottom()
                .padBottom(2);
        foot.add().expandX();
        foot.add(
                Paper.button(
                        context,
                        strings.get("terms.close"),
                        PixelTheme.INK_HEAVY,
                        16,
                        1,
                        context::back));
        sheet.add(foot).width(WIDTH - 72);
        sheet.setWidth(WIDTH);
        Paper.place(root, context, sheet, -0.8f, 6);
    }
}
