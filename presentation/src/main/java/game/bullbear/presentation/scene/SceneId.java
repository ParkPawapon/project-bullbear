package game.bullbear.presentation.scene;

/** One scene per frame of the Bullbear scene map. */
public enum SceneId {
    /** 01 The desk: home. */
    DESK("01");

    private final String frame;

    SceneId(String frame) {
        this.frame = frame;
    }

    /** The frame number in the scene map. */
    public String frame() {
        return frame;
    }
}
