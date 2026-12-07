package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import game.bullbear.presentation.theme.PixelTheme;

/** The group every scene draws into; each scene finds it empty, opaque and accepting input. */
final class SceneLayer {
    private SceneLayer() {}

    /** Clears what the last scene left on the layer: its actors, actions, fade and input lock. */
    static void reset(Group layer) {
        layer.clearChildren();
        layer.clearActions();
        layer.getColor().a = 1;
        layer.setTouchable(Touchable.enabled);
        layer.setSize(PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
    }
}
