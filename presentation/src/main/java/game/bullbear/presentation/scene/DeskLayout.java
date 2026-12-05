package game.bullbear.presentation.scene;

import java.util.List;

/** Where the desk's objects, tags and idols sit, copied from the scene map. */
public final class DeskLayout {
    /** A clickable desk object, its paper tag and the tag's offset inside the object. */
    public record DeskObject(
            String key, Box box, float tagX, float tagY, float tagSize, float tagDegrees) {}

    /** A charm idol and the category its tag names. */
    public record Idol(String key, Box box) {}

    public static final DeskObject MONITOR =
            new DeskObject("monitor", new Box(194, 66, 368, 310), 252, 0, 16, -3);
    public static final DeskObject LEDGER =
            new DeskObject("ledger", new Box(236, 430, 262, 210), 18, 0, 16, -3);
    public static final DeskObject CONTRACT =
            new DeskObject("contract", new Box(548, 396, 282, 246), 22, 0, 16, 2);
    public static final DeskObject DOOR =
            new DeskObject("door", new Box(26, 30, 168, 300), 8, 250, 14, 3);

    public static final List<DeskObject> OBJECTS = List.of(MONITOR, LEDGER, CONTRACT, DOOR);

    /** The idols in the order a run collects them. */
    public static final List<Idol> IDOLS =
            List.of(
                    new Idol("owl", new Box(584, 262, 52, 86)),
                    new Idol("bull", new Box(690, 258, 60, 92)),
                    new Idol("raven", new Box(120, 470, 56, 90)),
                    new Idol("eye", new Box(880, 520, 50, 110)));

    /** Idols on the desk in the scene map's default state. */
    public static final int SHOWN_IDOLS = 2;

    public static final float VERSION_LEFT = 24;
    public static final float VERSION_BOTTOM = 22;

    private DeskLayout() {}

    /** The idols standing on the desk when {@code count} charms are owned. */
    public static List<Idol> idols(int count) {
        if (count < 0 || count > IDOLS.size()) {
            throw new IllegalArgumentException("Idol count out of range");
        }
        return IDOLS.subList(0, count);
    }

    /** The desk object or idol under a design-space point, or {@code null}. */
    public static String hit(float x, float y, int idolCount) {
        for (Idol idol : idols(idolCount)) {
            if (idol.box().contains(x, y)) {
                return idol.key();
            }
        }
        for (DeskObject object : OBJECTS) {
            if (object.box().contains(x, y)) {
                return object.key();
            }
        }
        return null;
    }
}
