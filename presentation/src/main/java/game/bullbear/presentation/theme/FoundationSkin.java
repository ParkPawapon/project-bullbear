package game.bullbear.presentation.theme;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import java.util.List;

/** Loads the shared fonts, the white pixel and the room plates into one owned skin. */
public final class FoundationSkin {
    public static final String PIXEL = "pixel";
    private static final String FONTS = "assets/fonts/";

    private FoundationSkin() {}

    public static Skin create(List<Plate> plates) {
        var skin = new Skin();
        try {
            var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            try {
                pixmap.setColor(Color.WHITE);
                pixmap.fill();
                var texture = new Texture(pixmap);
                skin.add(PIXEL, texture);
                skin.add(PIXEL, new TextureRegion(texture));
            } finally {
                pixmap.dispose();
            }
            for (FontFamily family : FontFamily.values()) {
                for (int size : family.sizes()) {
                    String name = family.fontName(size);
                    var font = new BitmapFont(Gdx.files.classpath(FONTS + name + ".fnt"));
                    skin.add(name, font);
                    font.setUseIntegerPositions(false);
                    font.getRegion()
                            .getTexture()
                            .setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                }
            }
            for (Plate plate : plates) {
                var texture = new Texture(Gdx.files.classpath(plate.path()));
                texture.setFilter(plate.filter(), plate.filter());
                skin.add(plate.key(), texture);
            }
            return skin;
        } catch (RuntimeException | Error failure) {
            try {
                skin.dispose();
            } catch (RuntimeException | Error cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }
}
