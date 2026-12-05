package game.bullbear.presentation.scene;

import java.util.Locale;

/** A big moment when a stage ends: it starts on the monitor, then the desk reacts. */
public enum StageMoment {
    /** 16: the stage is cleared. */
    CLEARED(64, 3, true),
    /** 17: the goal is missed and the contract is void. */
    VOID(72, 4, false),
    /** 18: stage seven cleared, the contract paid in full. */
    PAID(72, 4, false);

    private final float titleSize;
    private final float tracking;
    private final boolean footnote;

    StageMoment(float titleSize, float tracking, boolean footnote) {
        this.titleSize = titleSize;
        this.tracking = tracking;
        this.footnote = footnote;
    }

    /** The prefix of this moment's copy keys. */
    public String key() {
        return "moment." + name().toLowerCase(Locale.ROOT);
    }

    public float titleSize() {
        return titleSize;
    }

    public float tracking() {
        return tracking;
    }

    /** The scene where the desk reacts, once it exists. */
    public java.util.Optional<SceneId> desk() {
        return SceneId.forName(name() + "_DESK");
    }

    /** Whether the screen ends with a dim fourth line, as the cleared stage does. */
    public boolean footnote() {
        return footnote;
    }
}
