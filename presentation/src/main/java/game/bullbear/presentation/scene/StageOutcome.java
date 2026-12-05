package game.bullbear.presentation.scene;

/**
 * How a stage ends on the stage review. The game's rules will decide this; until then the review
 * lets the player pick which ending to see, starting from the goal being met.
 */
public enum StageOutcome {
    MET,
    SHORT;

    /** The scene a closed stage opens: cleared, victory on stage seven, or game over. */
    public SceneId closes(int stage) {
        if (this == SHORT) {
            return stage > UiSession.STAGES ? SceneId.PAID_DESK : SceneId.GAME_OVER;
        }
        // Stage seven wins the campaign; endless stages after it are simply cleared.
        return stage == UiSession.STAGES ? SceneId.VICTORY : SceneId.CLEARED;
    }
}
