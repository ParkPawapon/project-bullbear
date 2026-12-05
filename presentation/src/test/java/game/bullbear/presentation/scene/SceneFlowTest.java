package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SceneFlowTest {
    private final SceneFlow flow = new SceneFlow(SceneId.DESK);

    @Test
    void startsAtHome() {
        assertEquals(SceneId.DESK, flow.current());
        assertTrue(flow.atHome());
    }

    @Test
    void backAtHomeStaysHome() {
        assertEquals(SceneId.DESK, flow.back());
        assertEquals(SceneId.DESK, flow.back());
    }

    @Test
    void openingTheCurrentSceneLeavesNoExtraStep() {
        flow.open(SceneId.DESK);
        assertEquals(SceneId.DESK, flow.back());
        assertTrue(flow.atHome());
    }

    @Test
    void replaceShowsASceneAndHomeClearsTheWayBack() {
        flow.replace(SceneId.DESK);
        flow.home();
        assertTrue(flow.atHome());
    }

    @Test
    void rejectsMissingScenesWithoutMoving() {
        assertThrows(NullPointerException.class, () -> flow.open(null));
        assertThrows(NullPointerException.class, () -> flow.replace(null));
        assertThrows(NullPointerException.class, () -> new SceneFlow(null));
        assertEquals(SceneId.DESK, flow.current());
    }

    @Test
    void everySceneNamesItsFrame() {
        for (SceneId scene : SceneId.values()) {
            assertFalse(scene.frame().isBlank());
        }
    }
}
