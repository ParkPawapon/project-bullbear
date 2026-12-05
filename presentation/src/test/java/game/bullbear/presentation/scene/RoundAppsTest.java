package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.navigation.Route;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RoundAppsTest {
    @Test
    void appScenesAreFoundByTheirTaskbarRoute() {
        for (SceneId scene : SceneId.values()) {
            scene.app().ifPresent(route -> assertEquals(Optional.of(scene), SceneId.forApp(route)));
        }
        assertEquals(Optional.empty(), SceneId.forApp(Route.HOME));
        assertEquals(Optional.empty(), SceneId.ROUND_START.app());
    }

    @Test
    void everyTerminalAppHasATaskbarLabel() {
        var strings = new UiStrings();
        for (Route route : Route.values()) {
            if (route != Route.HOME) {
                assertTrue(
                        strings.has("app." + route.name().toLowerCase(Locale.ROOT)), route.name());
            }
        }
    }

    @Test
    void theRoundOpensFromTheTerminal() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.MONITOR);
        flow.open(SceneId.ROUND_START);
        assertEquals("07", SceneId.ROUND_START.frame());
        assertEquals(SceneId.MONITOR, flow.back());
    }
}
