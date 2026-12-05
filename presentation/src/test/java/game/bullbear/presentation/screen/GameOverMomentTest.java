package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.scene.StageOutcome;
import org.junit.jupiter.api.Test;

class GameOverMomentTest {
    @Test
    void fallingShortOpensTheGameOver() {
        assertEquals(SceneId.GAME_OVER, StageOutcome.SHORT.closes(1));
        assertEquals(SceneId.GAME_OVER, StageOutcome.SHORT.closes(7));
        assertEquals("17", SceneId.GAME_OVER.frame());
    }

    @Test
    void theVoidContractHasItsVerdictWithoutAFootnote() {
        var strings = new UiStrings();
        String key = StageMoment.VOID.key();
        for (String part : new String[] {"title", "detail", "line", "voice.screen"}) {
            assertTrue(strings.has(key + "." + part), part);
        }
        assertFalse(StageMoment.VOID.footnote());
        assertEquals("GOAL MISSED.", strings.get(key + ".title"));
    }
}
