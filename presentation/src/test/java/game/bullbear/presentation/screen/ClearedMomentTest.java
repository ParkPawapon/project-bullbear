package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.scene.StageOutcome;
import org.junit.jupiter.api.Test;

class ClearedMomentTest {
    @Test
    void theClearedStageHasItsVerdictAndFootnote() {
        var strings = new UiStrings();
        String key = StageMoment.CLEARED.key();
        for (String part : new String[] {"title", "detail", "line", "footnote", "voice.screen"}) {
            assertTrue(strings.has(key + "." + part), part);
        }
        assertTrue(StageMoment.CLEARED.footnote());
        assertEquals("moment.cleared", key);
    }

    @Test
    void aMetGoalBeforeTheLastStageClearsIt() {
        assertEquals(SceneId.CLEARED, StageOutcome.MET.closes(1));
        assertEquals("16", SceneId.CLEARED.frame());
    }
}
