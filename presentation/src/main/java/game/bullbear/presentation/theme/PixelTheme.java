package game.bullbear.presentation.theme;

import com.badlogic.gdx.graphics.Color;

/** The design canvas's logical frame and palette. Colors are RGBA8888. */
public final class PixelTheme {
    public static final int CANVAS_WIDTH = 1280;
    public static final int CANVAS_HEIGHT = 720;

    public static final int ROOM = 0x0C0A07FF;
    public static final int SCREEN = 0x120B04FF;
    public static final int AMBER = 0xFFB347FF;
    public static final int AMBER_DIM = 0xC9862AFF;
    public static final int AMBER_BRIGHT = 0xFFD08AFF;
    public static final int SCREEN_SHADE = 0x120B04E6;
    public static final int AMBER_FAINT = 0x8A5A1AFF;
    public static final int AMBER_DARK = 0x6A4614FF;
    public static final int AMBER_DEEP = 0x3A2508FF;
    public static final int BAR = 0x1E1407FF;
    public static final int PAPER = 0xC9BB96FF;
    public static final int PAPER_LIT = 0xF2C46DFF;
    public static final int INK = 0x1A1410FF;
    public static final int CREAM = 0xEFE3C6FF;
    public static final int TITLE = 0xE7D9B6FF;
    public static final int SUBTITLE = 0xA99B7DFF;
    public static final int VERSION = 0x8C806AFF;
    public static final int CAPTION = 0x080604CC;
    public static final int DIM = 0x000000B3;
    public static final int SHEET = 0xD8CAA5FF;
    public static final int PAGE = 0xE2D5B4FF;
    public static final int COVER = 0x4C1D17FF;
    public static final int COVER_EDGE = 0x2A0E0BFF;
    public static final int INK_SOFT = 0x5A4A33FF;
    public static final int INK_HEAVY = 0x2A2118FF;
    public static final int RULE = 0xB5A47EFF;
    public static final int SEAL = 0x7E241CFF;
    public static final int FIELD = 0xEFE5C9FF;
    public static final int FIELD_EDGE = 0x8C7A55FF;
    public static final int SHADOW = 0x0000008C;
    public static final int BLACK = 0x000000FF;
    public static final int WHITE = 0xFFFFFFFF;

    private PixelTheme() {}

    public static Color color(int rgba) {
        return new Color(rgba);
    }

    public static Color background() {
        return color(ROOM);
    }
}
