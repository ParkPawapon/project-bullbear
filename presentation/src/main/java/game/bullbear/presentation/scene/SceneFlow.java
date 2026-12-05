package game.bullbear.presentation.scene;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/** Which scene is showing, and the way back. Holds UI state only, never game state. */
public final class SceneFlow {
    private final SceneId home;
    private final Deque<SceneId> history = new ArrayDeque<>();
    private SceneId current;

    public SceneFlow(SceneId home) {
        this.home = Objects.requireNonNull(home, "home");
        current = home;
    }

    public SceneId current() {
        return current;
    }

    /** Opens a scene; opening the one already showing changes nothing. */
    public void open(SceneId scene) {
        Objects.requireNonNull(scene, "scene");
        if (scene != current) {
            history.push(current);
            current = scene;
        }
    }

    /** Replaces the current scene without leaving a way back to it. */
    public void replace(SceneId scene) {
        current = Objects.requireNonNull(scene, "scene");
    }

    /** Returns to the previous scene, or home when there is none. */
    public SceneId back() {
        current = history.isEmpty() ? home : history.pop();
        return current;
    }

    /** Clears the way back and shows home. */
    public void home() {
        history.clear();
        current = home;
    }

    public boolean atHome() {
        return current == home;
    }
}
