package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** 06 Door: quit? The door is visible but quiet; it asks before you leave. */
final class DoorScene implements SceneView {
    private static final float WIDTH = 540;
    private static final int DOOR_DIM = 0x000000A8;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        DeskScene.draw(root, context, strings.get("door.voice"));
        Paper.dim(root, context, DOOR_DIM);

        var sheet = new Table();
        sheet.setBackground(context.ui().fill(PixelTheme.SHEET));
        sheet.pad(32, 36, 32, 36);
        sheet.defaults().left().padBottom(16);
        sheet.add(Paper.heading(context, strings.get("door.title"), 32)).row();
        sheet.add(
                        context.ui()
                                .paragraph(
                                        strings.get("door.note"),
                                        FontFamily.TYPEWRITER,
                                        16,
                                        PixelTheme.INK))
                .width(WIDTH - 72)
                .row();
        var buttons = new Table();
        buttons.add(
                        Paper.button(
                                context,
                                strings.get("door.stay"),
                                PixelTheme.INK_HEAVY,
                                18,
                                1,
                                context::back))
                .padRight(16);
        buttons.add(
                Paper.button(
                        context,
                        strings.get("door.leave"),
                        PixelTheme.SEAL,
                        18,
                        -2,
                        () -> leave(context)));
        sheet.add(buttons).right().padTop(8).padBottom(0);
        sheet.setWidth(WIDTH);
        Paper.place(root, context, sheet, -1, 6);
    }

    static void leave(SceneContext context) {
        context.open(SceneId.LEFT_ROOM);
    }
}
