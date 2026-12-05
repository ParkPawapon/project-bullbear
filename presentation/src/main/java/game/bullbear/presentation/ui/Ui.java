package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.FoundationSkin;

/** Builds the design's text and fills from the shared skin. */
public final class Ui {
    private final Skin skin;

    public Ui(Skin skin) {
        this.skin = skin;
    }

    public Skin skin() {
        return skin;
    }

    public BitmapFont font(FontFamily family, float size) {
        return skin.getFont(family.fontName(family.bakedSizeFor(size)));
    }

    /** A single line with letter spacing, as the design's uppercase labels use. */
    public TrackedLabel text(String text, FontFamily family, float size, int rgba, float tracking) {
        return new TrackedLabel(
                text, font(family, size), family.scaleFor(size), tracking, new Color(rgba));
    }

    public TrackedLabel text(String text, FontFamily family, float size, int rgba) {
        return text(text, family, size, rgba, 0);
    }

    /** Running copy that may wrap. */
    public Label paragraph(String text, FontFamily family, float size, int rgba) {
        var label = new Label(text, new LabelStyle(font(family, size), new Color(rgba)));
        label.setFontScale(family.scaleFor(size));
        label.setWrap(true);
        label.setAlignment(Align.topLeft);
        return label;
    }

    public Drawable fill(int rgba) {
        return skin.newDrawable(FoundationSkin.PIXEL, new Color(rgba));
    }

    public Image block(int rgba) {
        return new Image(fill(rgba));
    }
}
