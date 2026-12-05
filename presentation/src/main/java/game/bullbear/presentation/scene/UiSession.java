package game.bullbear.presentation.scene;

/**
 * What the screens remember during one launch. It decides which desk the player sees, not any game
 * outcome: there is no save file, so every launch starts as a first visit.
 */
public final class UiSession {
    private final LedgerSettings settings = new LedgerSettings();
    private final StakeDraft stake = new StakeDraft();
    private boolean runStarted;
    private String idol = DeskLayout.IDOLS.getFirst().key();

    /** The idol the player last picked up, shown by the charm panel. */
    public String idol() {
        return idol;
    }

    public void pickUp(String key) {
        if (DeskLayout.IDOLS.stream().noneMatch(candidate -> candidate.key().equals(key))) {
            throw new IllegalArgumentException("Unknown idol " + key);
        }
        idol = key;
    }

    public StakeDraft stake() {
        return stake;
    }

    public LedgerSettings settings() {
        return settings;
    }

    /** Whether a run has been started in this launch, so the desk shows a save. */
    public boolean hasSave() {
        return runStarted;
    }

    /** The idols on the desk: none before a run, the scene map's default two after. */
    public int idols() {
        return runStarted ? DeskLayout.SHOWN_IDOLS : 0;
    }

    public void startRun() {
        runStarted = true;
    }
}
