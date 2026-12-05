package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;

/** A box with an optional fill and a solid, double or dashed border, as the terminal draws. */
public final class Outline extends BaseDrawable {
    /** Border styles used by the design. */
    public enum Style {
        NONE,
        SOLID,
        DOUBLE,
        DASHED
    }

    private static final float DASH = 4;
    private final TextureRegion pixel;
    private final Color fill;
    private final Color stroke;
    private final float width;
    private final Style style;

    public Outline(TextureRegion pixel, int fillRgba, int strokeRgba, float width, Style style) {
        this.pixel = pixel;
        this.fill = new Color(fillRgba);
        this.stroke = new Color(strokeRgba);
        this.width = width;
        this.style = style;
        float inset = style == Style.NONE ? 0 : width;
        setLeftWidth(inset);
        setRightWidth(inset);
        setTopHeight(inset);
        setBottomHeight(inset);
    }

    /** Whether the box is filled rather than only outlined. */
    public boolean filled() {
        return fill.a > 0;
    }

    @Override
    public void draw(Batch batch, float x, float y, float w, float h) {
        var previous = batch.getPackedColor();
        float alpha = batch.getColor().a;
        if (fill.a > 0) {
            batch.setColor(fill.r, fill.g, fill.b, fill.a * alpha);
            batch.draw(pixel, x, y, w, h);
        }
        batch.setColor(stroke.r, stroke.g, stroke.b, stroke.a * alpha);
        switch (style) {
            case SOLID -> frame(batch, x, y, w, h, width);
            case DOUBLE -> {
                float line = Math.max(width / 3, 1);
                frame(batch, x, y, w, h, line);
                frame(
                        batch,
                        x + width - line,
                        y + width - line,
                        w - 2 * (width - line),
                        h - 2 * (width - line),
                        line);
            }
            case DASHED -> dashed(batch, x, y, w, h);
            case NONE -> {}
        }
        batch.setPackedColor(previous);
    }

    private void frame(Batch batch, float x, float y, float w, float h, float line) {
        batch.draw(pixel, x, y, w, line);
        batch.draw(pixel, x, y + h - line, w, line);
        batch.draw(pixel, x, y + line, line, h - 2 * line);
        batch.draw(pixel, x + w - line, y + line, line, h - 2 * line);
    }

    private void dashed(Batch batch, float x, float y, float w, float h) {
        for (float at = 0; at < w; at += 2 * DASH) {
            float run = Math.min(DASH, w - at);
            batch.draw(pixel, x + at, y, run, width);
            batch.draw(pixel, x + at, y + h - width, run, width);
        }
        for (float at = 0; at < h; at += 2 * DASH) {
            float run = Math.min(DASH, h - at);
            batch.draw(pixel, x, y + at, width, run);
            batch.draw(pixel, x + w - width, y + at, width, run);
        }
    }
}
