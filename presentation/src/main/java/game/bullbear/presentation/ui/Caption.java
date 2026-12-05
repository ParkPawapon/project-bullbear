package game.bullbear.presentation.ui;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;

/** "On the line": the voice on the phone, centred at the bottom of every scene. */
public final class Caption extends Table {
    private static final float MAX_WIDTH = 760;
    private static final float BOTTOM = 12;
    private final Label voice;

    public Caption(Ui ui, String heading, String line) {
        setTouchable(Touchable.disabled);
        setBackground(ui.fill(PixelTheme.CAPTION));
        pad(8, 20, 10, 20);
        add(ui.text(heading, FontFamily.TYPEWRITER, 11, PixelTheme.PAPER_LIT, 3))
                .padBottom(6)
                .row();
        voice = ui.paragraph(line, FontFamily.TYPEWRITER, 18, PixelTheme.CREAM);
        voice.setAlignment(Align.center);
        voice.setWrap(false);
        add(voice);
        relayout();
    }

    public void setLine(String line) {
        voice.setText(line);
        relayout();
    }

    private void relayout() {
        voice.setWrap(false);
        voice.invalidate();
        float natural = voice.getPrefWidth();
        if (natural > MAX_WIDTH - 40) {
            voice.setWrap(true);
            getCell(voice).width(MAX_WIDTH - 40);
        } else {
            getCell(voice).width(natural);
        }
        invalidate();
        pack();
        setPosition((PixelTheme.CANVAS_WIDTH - getWidth()) / 2, BOTTOM);
    }
}
