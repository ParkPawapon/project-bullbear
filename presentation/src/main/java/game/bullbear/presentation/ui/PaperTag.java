package game.bullbear.presentation.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** A paper label pinned to a desk object: a title, a hint and a hard shadow, slightly turned. */
public final class PaperTag extends Group {
    private final Table card = new Table();
    private final Image shadow;
    private final Color paper = new Color();

    public PaperTag(Ui ui, String title, String hint, float titleSize, float degrees, int rgba) {
        setTouchable(Touchable.disabled);
        setTransform(true);
        shadow = ui.block(PixelTheme.SHADOW);
        card.setBackground(ui.fill(PixelTheme.WHITE));
        card.setColor(paper.set(rgba));
        float vertical = titleSize >= 16 ? 6 : 5;
        float horizontal = titleSize >= 16 ? 12 : 10;
        card.pad(vertical, horizontal, vertical + 1, horizontal);
        card.add(ui.text(title, FontFamily.TYPEWRITER, titleSize, PixelTheme.INK, 2)).left().row();
        card.add(ui.text(hint, FontFamily.TYPEWRITER, 11, PixelTheme.INK, 1)).left().padTop(4);
        card.pack();
        setSize(card.getWidth(), card.getHeight());
        shadow.setBounds(3, -4, card.getWidth(), card.getHeight());
        addActor(shadow);
        addActor(card);
        setOrigin(Align.center);
        // CSS turns clockwise for positive degrees; Scene2D turns counterclockwise.
        setRotation(-degrees);
    }

    public void setPaper(int rgba) {
        card.setColor(paper.set(rgba));
    }
}
