package game.bullbear.presentation.scene;

/**
 * How a stage ends on the stage review. The game's rules will decide this; until then the review
 * lets the player pick which ending to see, starting from the goal being met.
 */
public enum StageOutcome {
    MET,
    SHORT;

    /** The scene a closed stage opens: cleared, victory after the last stage, or game over. */
    public SceneId closes(int stage) {
        if (this == SHORT) {
            return SceneId.forName("GAME_OVER").orElse(SceneId.STAGE_REVIEW);
        }
        return SceneId.forName(stage >= UiSession.STAGES ? "VICTORY" : "CLEARED")
                .orElse(SceneId.STAGE_REVIEW);
    }
}
