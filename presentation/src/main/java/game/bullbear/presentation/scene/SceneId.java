package game.bullbear.presentation.scene;

/** One scene per frame of the Bullbear scene map. */
public enum SceneId {
    /** 01 The desk: home. */
    DESK("01"),
    /** 02 At the monitor: the terminal's title screen. */
    MONITOR("02"),
    /** 02a Sign a new contract? */
    NEW_CONTRACT("02a"),
    /** 03 Ledger: settings. */
    LEDGER("03"),
    /** 04 Contract: how to play. */
    TERMS("04"),
    /** 05 Charm idol. */
    IDOL("05"),
    /** 06 Door: quit? */
    DOOR("06"),
    /** 06a Left the room. */
    LEFT_ROOM("06a");

    private final String frame;

    SceneId(String frame) {
        this.frame = frame;
    }

    /** The frame number in the scene map. */
    public String frame() {
        return frame;
    }
}
