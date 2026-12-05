package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import game.bullbear.presentation.scene.Box;
import game.bullbear.presentation.theme.PixelTheme;

/** The lit plate cut to one object, faded in while the object is hovered. */
public final class LitRegion extends Image {
    private static final float FADE = 0.25f;

    public LitRegion(Texture lit, Box box) {
        super(crop(lit, box));
        setTouchable(Touchable.disabled);
        setBounds(box.x(), box.stageY(), box.width(), box.height());
        getColor().a = 0;
    }

    public void setLit(boolean lit) {
        clearActions();
        addAction(Actions.alpha(lit ? 1 : 0, FADE));
    }

    private static TextureRegion crop(Texture texture, Box box) {
        float scaleX = texture.getWidth() / (float) PixelTheme.CANVAS_WIDTH;
        float scaleY = texture.getHeight() / (float) PixelTheme.CANVAS_HEIGHT;
        return new TextureRegion(
                texture,
                Math.round(box.x() * scaleX),
                Math.round(box.y() * scaleY),
                Math.round(box.width() * scaleX),
                Math.round(box.height() * scaleY));
    }
}
