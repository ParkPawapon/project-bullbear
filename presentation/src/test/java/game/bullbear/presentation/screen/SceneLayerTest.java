package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import game.bullbear.presentation.theme.PixelTheme;
import org.junit.jupiter.api.Test;

class SceneLayerTest {
    @Test
    void theNextSceneTakesClicksAfterTheDeskLockedTheLayer() {
        var layer = new Group();
        SceneLayer.reset(layer);
        layer.setTouchable(Touchable.disabled);

        SceneLayer.reset(layer);
        var control = new Actor();
        control.setBounds(462, 315, 356, 48);
        layer.addActor(control);

        assertTrue(layer.isTouchable());
        assertSame(control, layer.hit(640, 339, true));
    }

    @Test
    void theNextSceneStartsEmptyOpaqueAndStill() {
        var layer = new Group();
        layer.addActor(new Actor());
        layer.getColor().a = 0;
        layer.addAction(Actions.fadeIn(0.3f));

        SceneLayer.reset(layer);

        assertFalse(layer.hasChildren());
        assertTrue(layer.getActions().isEmpty());
        assertEquals(1, layer.getColor().a);
        assertEquals(PixelTheme.CANVAS_WIDTH, layer.getWidth());
        assertEquals(PixelTheme.CANVAS_HEIGHT, layer.getHeight());
    }
}
