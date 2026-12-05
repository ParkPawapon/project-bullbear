package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClearedDeskTest {
    @Test
    void theClearedStageSteppsBackToItsDesk() {
        assertEquals(Optional.of(SceneId.CLEARED_DESK), StageMoment.CLEARED.desk());
        assertEquals("16a", SceneId.CLEARED_DESK.frame());
    }

    @Test
    void theCardAndVoicesAreWritten() {
        var strings = new UiStrings();
        String key = StageMoment.CLEARED.key();
        for (String part :
                new String[] {"card.title", "card.text", "next", "voice.pull", "voice.desk"}) {
            assertTrue(strings.has(key + "." + part), part);
        }
        assertTrue(strings.has("moment.replay"));
    }

    @Test
    void sittingBackDownStartsTheRoundWithTheDeskBehindIt() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.CLEARED);
        flow.open(SceneId.CLEARED_DESK);
        flow.home();
        flow.open(SceneId.ROUND_START);
        assertEquals(SceneId.DESK, flow.back());
    }
}
