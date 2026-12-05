package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/** One line of text with the design's letter spacing and an optional hard shadow. */
public final class TrackedLabel extends Widget {
    private final BitmapFont font;
    private final float scale;
    private final float tracking;
    private final Color color;
    private String text;
    private Color shadow;
    private float shadowX;
    private float shadowY;

    public TrackedLabel(String text, BitmapFont font, float scale, float tracking, Color color) {
        this.font = font;
        this.scale = scale;
        this.tracking = tracking;
        this.color = new Color(color);
        this.text = text;
        setSize(getPrefWidth(), getPrefHeight());
    }

    public void setText(String text) {
        this.text = text;
        invalidateHierarchy();
        setSize(getPrefWidth(), getPrefHeight());
    }

    public String text() {
        return text;
    }

    public void setTextColor(Color value) {
        color.set(value);
    }

    public TrackedLabel shadow(Color value, float offsetX, float offsetY) {
        shadow = new Color(value);
        shadowX = offsetX;
        shadowY = offsetY;
        return this;
    }

    @Override
    public float getPrefWidth() {
        var data = font.getData();
        float width = 0;
        int count = 0;
        for (int index = 0; index < text.length(); index++) {
            Glyph glyph = data.getGlyph(text.charAt(index));
            if (glyph != null) {
                width += glyph.xadvance * scale;
                count++;
            }
        }
        return width + Math.max(count - 1, 0) * tracking;
    }

    @Override
    public float getPrefHeight() {
        return font.getData().capHeight * scale;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        if (shadow != null) {
            drawText(batch, getX() + shadowX, getY() + shadowY, shadow, parentAlpha);
        }
        drawText(batch, getX(), getY(), color, parentAlpha);
    }

    private void drawText(Batch batch, float x, float y, Color tint, float parentAlpha) {
        var data = font.getData();
        float oldX = data.scaleX;
        float oldY = data.scaleY;
        data.setScale(scale);
        try {
            font.setColor(tint.r, tint.g, tint.b, tint.a * parentAlpha * getColor().a);
            float cursor = x;
            float top = y + getHeight();
            for (int index = 0; index < text.length(); index++) {
                char character = text.charAt(index);
                Glyph glyph = data.getGlyph(character);
                if (glyph == null) {
                    continue;
                }
                font.draw(batch, String.valueOf(character), cursor, top);
                cursor += glyph.xadvance * scale + tracking;
            }
        } finally {
            data.setScale(oldX, oldY);
            font.setColor(Color.WHITE);
        }
    }
}
