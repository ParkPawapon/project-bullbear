package game.bullbear.presentation.scene;

import java.util.Objects;
import java.util.Optional;

/** Which one object is lit. Entering another replaces it; leaving clears only the lit one. */
public final class HoverState {
    private String current;

    public Optional<String> current() {
        return Optional.ofNullable(current);
    }

    public boolean isLit(String key) {
        return key.equals(current);
    }

    /** Lights {@code key}; returns whether anything changed. */
    public boolean enter(String key) {
        Objects.requireNonNull(key, "key");
        if (key.equals(current)) {
            return false;
        }
        current = key;
        return true;
    }

    /** Clears the light if {@code key} holds it; returns whether anything changed. */
    public boolean exit(String key) {
        if (key != null && key.equals(current)) {
            current = null;
            return true;
        }
        return false;
    }

    public void clear() {
        current = null;
    }
}
