package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/** A dashed or dotted horizontal line: rules under rows and leaders between label and value. */
public final class Dashes extends Widget {
    private final TextureRegion pixel;
    private final Color color;
    private final float dash;
    private final float gap;
    private final float thickness;

    public Dashes(TextureRegion pixel, int rgba, float dash, float gap, float thickness) {
        this.pixel = pixel;
        this.color = new Color(rgba);
        this.dash = dash;
        this.gap = gap;
        this.thickness = thickness;
        setTouchable(Touchable.disabled);
    }

    @Override
    public float getPrefHeight() {
        return thickness;
    }

    @Override
    public float getPrefWidth() {
        return dash + gap;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        var previous = batch.getPackedColor();
        batch.setColor(color.r, color.g, color.b, color.a * parentAlpha * getColor().a);
        for (float at = 0; at < getWidth(); at += dash + gap) {
            batch.draw(pixel, getX() + at, getY(), Math.min(dash, getWidth() - at), thickness);
        }
        batch.setPackedColor(previous);
    }
}
