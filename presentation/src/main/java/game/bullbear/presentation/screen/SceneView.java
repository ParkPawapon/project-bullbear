package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;

/** Builds one scene's actors into the screen's scene layer. */
@FunctionalInterface
public interface SceneView {
    void build(Group root, SceneContext context);
}
