package game.bullbear.presentation.scene;

import game.bullbear.presentation.theme.PixelTheme;

/** A rectangle in the design's 1280 × 720 frame, measured from its top-left corner. */
public record Box(float x, float y, float width, float height) {
    public Box {
        if (!(width >= 0) || !(height >= 0) || !Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Invalid box");
        }
    }

    /** The bottom edge in stage coordinates, where y grows upward. */
    public float stageY() {
        return PixelTheme.CANVAS_HEIGHT - y - height;
    }

    public boolean contains(float pointX, float pointY) {
        return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
    }

    public Box offset(float dx, float dy) {
        return new Box(x + dx, y + dy, width, height);
    }
}
