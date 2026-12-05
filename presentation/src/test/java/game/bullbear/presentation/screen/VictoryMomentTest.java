package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.scene.StageOutcome;
import game.bullbear.presentation.scene.UiSession;
import org.junit.jupiter.api.Test;

class VictoryMomentTest {
    @Test
    void meetingTheLastStagesGoalIsVictory() {
        assertEquals(SceneId.VICTORY, StageOutcome.MET.closes(UiSession.STAGES));
        assertEquals(SceneId.CLEARED, StageOutcome.MET.closes(UiSession.STAGES - 1));
        assertEquals("18", SceneId.VICTORY.frame());
    }

    @Test
    void thePaidContractHasItsVerdict() {
        var strings = new UiStrings();
        String key = StageMoment.PAID.key();
        for (String part : new String[] {"title", "detail", "line", "voice.screen"}) {
            assertTrue(strings.has(key + "." + part), part);
        }
        assertEquals("PAID IN FULL.", strings.get(key + ".title"));
    }
}
