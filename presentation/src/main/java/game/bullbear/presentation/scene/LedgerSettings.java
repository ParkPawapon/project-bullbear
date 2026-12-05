package game.bullbear.presentation.scene;

import java.util.List;

/**
 * What the ledger's controls show. These are interface choices kept for this launch; the language
 * choice is gone because the game is English only.
 */
public final class LedgerSettings {
    public static final List<String> WINDOWS = List.of("1280 × 720", "1600 × 900", "1920 × 1080");

    private boolean sound;
    private int volume = 80;
    private int window;
    private boolean motion = true;
    private int grain = 40;
    private boolean diagnostics;
    private Lens lens = Lens.FINE;

    public boolean sound() {
        return sound;
    }

    public void toggleSound() {
        sound = !sound;
    }

    public int volume() {
        return volume;
    }

    /** Volume follows sound: with sound off the slider is unavailable. */
    public boolean volumeEnabled() {
        return sound;
    }

    public void setVolume(int value) {
        volume = percent(value);
    }

    public String window() {
        return WINDOWS.get(window);
    }

    /** Steps to the next window size, wrapping round. */
    public void nextWindow() {
        window = (window + 1) % WINDOWS.size();
    }

    public boolean motion() {
        return motion;
    }

    public void toggleMotion() {
        motion = !motion;
    }

    public int grain() {
        return grain;
    }

    public void setGrain(int value) {
        grain = percent(value);
    }

    public Lens lens() {
        return lens;
    }

    /** Steps to the next lens filter, wrapping round. */
    public void nextLens() {
        lens = lens.next();
    }

    public boolean diagnostics() {
        return diagnostics;
    }

    public void toggleDiagnostics() {
        diagnostics = !diagnostics;
    }

    private static int percent(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
