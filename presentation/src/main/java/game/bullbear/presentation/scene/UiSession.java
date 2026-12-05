package game.bullbear.presentation.scene;

/**
 * What the screens remember during one launch. It decides which desk the player sees, not any game
 * outcome: there is no save file, so every launch starts as a first visit.
 */
public final class UiSession {
    /** Rounds in a stage, as the design's run has. */
    public static final int ROUNDS = 3;

    /** Stages in the campaign before victory. */
    public static final int STAGES = 7;

    private final LedgerSettings settings = new LedgerSettings();
    private final StakeDraft stake = new StakeDraft();
    private final ShopShelf shelf = new ShopShelf();
    private boolean runStarted;
    private int round = 1;
    private int stage = 1;
    private StageOutcome outcome = StageOutcome.MET;
    private String deposit = "";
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

    public ShopShelf shelf() {
        return shelf;
    }

    public StakeDraft stake() {
        return stake;
    }

    /** The amount typed into bank.exe, digits only; kept only to show it again. */
    public String deposit() {
        return deposit;
    }

    public void typeDeposit(String text) {
        deposit = text == null ? "" : text.replaceAll("[^0-9]", "");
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

    /** The stage the screens are on, counting on past {@link #STAGES} in endless play. */
    public int stage() {
        return stage;
    }

    /** Whether the campaign is won and play goes on past stage seven. */
    public boolean endless() {
        return stage > STAGES;
    }

    /** The scene that opens each round: the endless round once the campaign is won. */
    public SceneId roundOpens() {
        return endless() ? SceneId.ENDLESS : SceneId.ROUND_START;
    }

    /** Moves to the next stage at its first round. */
    public void nextStage() {
        stage++;
        round = 1;
        stake.clear();
        shelf.restock();
    }

    /** Starts a new contract from stage 1, as after the contract is void. */
    public void newContract() {
        stage = 1;
        round = 1;
        stake.clear();
        shelf.restock();
        outcome = StageOutcome.MET;
    }

    /** The ending the stage review shows when the stage is closed. */
    public StageOutcome outcome() {
        return outcome;
    }

    public void pickOutcome(StageOutcome value) {
        outcome = java.util.Objects.requireNonNull(value, "outcome");
    }

    /** The round of the stage the screens are on, 1 to {@link #ROUNDS}. */
    public int round() {
        return round;
    }

    /** Whether this is the stage's last round, whose result closes the stage. */
    public boolean finalRound() {
        return round == ROUNDS;
    }

    /** Moves to the next round and restocks the shop; after the last one a new stage starts. */
    public void nextRound() {
        round = round % ROUNDS + 1;
        stake.clear();
        shelf.restock();
    }
}
