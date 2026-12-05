package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** 05 Charm idol: what the charm standing on the desk does. Values are placeholders. */
final class IdolScene implements SceneView {
    private static final float WIDTH = 520;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        String key = context.session().idol();
        DeskScene.draw(root, context, strings.get("idol.voice"));
        Paper.dim(root, context, PixelTheme.DIM);

        var sheet = new Table();
        sheet.setBackground(context.ui().fill(PixelTheme.SHEET));
        sheet.pad(30, 36, 30, 36);
        sheet.defaults().left().padBottom(12);
        float text = WIDTH - 72;
        sheet.add(Paper.heading(context, strings.get("idol." + key + ".name"), 32)).row();
        sheet.add(
                        Paper.type(
                                context,
                                strings.format(
                                        "idol.panel.kind",
                                        strings.get("idol." + key + ".category")),
                                16,
                                PixelTheme.INK,
                                1))
                .row();
        sheet.add(
                        context.ui()
                                .paragraph(
                                        strings.get("idol." + key + ".description"),
                                        FontFamily.TYPEWRITER,
                                        16,
                                        PixelTheme.INK))
                .width(text)
                .row();
        sheet.add(
                        context.ui()
                                .paragraph(
                                        strings.get("idol.panel.note"),
                                        FontFamily.TYPEWRITER,
                                        13,
                                        PixelTheme.INK_SOFT))
                .width(text)
                .row();
        sheet.add(
                        Paper.button(
                                context,
                                strings.get("idol.panel.close"),
                                PixelTheme.INK_HEAVY,
                                16,
                                0,
                                context::back))
                .right()
                .padBottom(0);
        sheet.setWidth(WIDTH);
        Paper.place(root, context, sheet, 0.8f, 6);
    }
}
