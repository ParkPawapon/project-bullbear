package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import java.util.List;

/** A stretched line chart over a dashed midline that draws itself left to right. */
public final class Sparkline extends Widget {
    private final TextureRegion pixel;
    private final List<float[]> points;
    private final float boxWidth;
    private final float boxHeight;
    private final Color line;
    private final Color midline;
    private final float seconds;
    private float drawn;

    public Sparkline(
            TextureRegion pixel,
            List<float[]> points,
            float boxWidth,
            float boxHeight,
            int lineRgba,
            int midlineRgba,
            float seconds) {
        this.pixel = pixel;
        this.points = List.copyOf(points);
        this.boxWidth = boxWidth;
        this.boxHeight = boxHeight;
        this.line = new Color(lineRgba);
        this.midline = new Color(midlineRgba);
        this.seconds = seconds;
        drawn = seconds <= 0 ? 1 : 0;
        setTouchable(Touchable.disabled);
    }

    /** Draws the whole line at once, as SKIP does. */
    public void finish() {
        drawn = 1;
    }

    public boolean finished() {
        return drawn >= 1;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (drawn < 1) {
            drawn = Math.min(1, drawn + delta / seconds);
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        var previous = batch.getPackedColor();
        float sx = getWidth() / boxWidth;
        float sy = getHeight() / boxHeight;
        float middle = getY() + getHeight() / 2;
        batch.setColor(midline.r, midline.g, midline.b, midline.a * parentAlpha);
        for (float at = 0; at < getWidth(); at += 8) {
            batch.draw(pixel, getX() + at, middle, Math.min(3, getWidth() - at), 1);
        }
        batch.setColor(line.r, line.g, line.b, line.a * parentAlpha);
        float limit = drawn * boxWidth;
        for (int index = 1; index < points.size(); index++) {
            float[] from = points.get(index - 1);
            float[] to = points.get(index);
            if (from[0] >= limit) {
                break;
            }
            float endX = to[0];
            float endY = to[1];
            if (to[0] > limit) {
                float part = (limit - from[0]) / (to[0] - from[0]);
                endX = limit;
                endY = from[1] + (to[1] - from[1]) * part;
            }
            segment(batch, from[0] * sx, from[1] * sy, endX * sx, endY * sy);
        }
        batch.setPackedColor(previous);
    }

    private void segment(Batch batch, float x1, float y1, float x2, float y2) {
        // Points are measured from the top; the stage measures from the bottom.
        float ax = getX() + x1;
        float ay = getY() + getHeight() - y1;
        float bx = getX() + x2;
        float by = getY() + getHeight() - y2;
        float length = (float) Math.hypot(bx - ax, by - ay);
        float angle = MathUtils.atan2(by - ay, bx - ax) * MathUtils.radiansToDegrees;
        batch.draw(pixel, ax, ay - 1, 0, 1, length, 2, 1, 1, angle);
    }
}
