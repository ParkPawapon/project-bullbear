package game.bullbear.presentation.theme;

import com.badlogic.gdx.graphics.Texture.TextureFilter;
import java.util.Locale;

/** A picture of the room or a part of it, rendered from the design by tools/render_plates.py. */
public enum Plate {
    DESK("desk-c2"),
    /** The desk before any run: no idols yet. */
    DESK_EMPTY("desk-c0"),
    /** The desk with every object lit, cut into pieces under the pointer. */
    DESK_LIT("desk-lit"),
    /** The desk after a cleared stage: the contract stamped STAGE CLEARED. */
    DESK_CLEARED("desk-cleared"),
    /** The desk after a missed goal: bulb out, idols down, contract torn and stamped VOID. */
    DESK_VOID("desk-void"),
    /** The desk after victory: the light warm and steady, the contract stamped PAID IN FULL. */
    DESK_PAID("desk-paid"),
    /** The camera in front of the monitor. */
    MONITOR("monitor-c2"),
    /** In front of the monitor before any run: no idol beside it. */
    MONITOR_EMPTY("monitor-c0"),
    /** Scanlines, tube shading and the bezel lip over the 680 × 500 screen, at 2x. */
    CRT_GLASS("crt-glass", TextureFilter.Linear);

    private final String file;
    private final TextureFilter filter;

    Plate(String file) {
        // The dithered lens is drawn in whole 1x cells, so it scales without smoothing.
        this(file, TextureFilter.Nearest);
    }

    Plate(String file, TextureFilter filter) {
        this.file = file;
        this.filter = filter;
    }

    public String key() {
        return "plate." + name().toLowerCase(Locale.ROOT);
    }

    public String path() {
        return "assets/plates/" + file + ".png";
    }

    public TextureFilter filter() {
        return filter;
    }
}
