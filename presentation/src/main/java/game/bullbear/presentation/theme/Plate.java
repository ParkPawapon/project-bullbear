package game.bullbear.presentation.theme;

import com.badlogic.gdx.graphics.Texture.TextureFilter;
import java.util.Locale;

/** A background plate of the room, rendered from the design by tools/render_plates.py. */
public enum Plate {
    DESK("desk-c2"),
    /** The desk before any run: no idols yet. */
    DESK_EMPTY("desk-c0"),
    /** The desk with every object lit, cut into pieces under the pointer. */
    DESK_LIT("desk-lit");

    private final String file;

    Plate(String file) {
        this.file = file;
    }

    public String key() {
        return "plate." + name().toLowerCase(Locale.ROOT);
    }

    public String path() {
        return "assets/plates/" + file + ".png";
    }

    /** The dithered lens is drawn in whole 1x cells, so it scales without smoothing. */
    public TextureFilter filter() {
        return TextureFilter.Nearest;
    }
}
