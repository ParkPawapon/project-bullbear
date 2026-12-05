package game.bullbear.presentation.theme;

import java.util.Arrays;
import java.util.List;

/** The three typefaces of the design and the logical sizes baked for each. */
public enum FontFamily {
    /** VT323: the terminal on the monitor. */
    TERMINAL("vt323", 16, 20, 24, 32, 72),
    /** Special Elite: paper tags, captions and desk panels. */
    TYPEWRITER("special-elite", 12, 16, 20),
    /** IM Fell English SC: the title and the ledger headings. */
    ENGRAVED("fell", 16, 32, 76);

    /** Fonts are baked at twice their logical size for 2x displays. */
    public static final int DENSITY = 2;

    private final String file;
    private final int[] sizes;

    FontFamily(String file, int... sizes) {
        this.file = file;
        this.sizes = sizes.clone();
    }

    public List<Integer> sizes() {
        return Arrays.stream(sizes).boxed().toList();
    }

    public String fontName(int bakedSize) {
        return file + "-" + bakedSize;
    }

    /** The smallest baked size that is at least {@code logical}, else the largest one. */
    public int bakedSizeFor(float logical) {
        if (!(logical > 0)) {
            throw new IllegalArgumentException("Font size must be positive");
        }
        for (int size : sizes) {
            if (size >= logical) {
                return size;
            }
        }
        return sizes[sizes.length - 1];
    }

    /** The scale that draws the baked font at {@code logical} stage units. */
    public float scaleFor(float logical) {
        return logical / (bakedSizeFor(logical) * (float) DENSITY);
    }
}
