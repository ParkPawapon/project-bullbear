package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import org.junit.jupiter.api.Test;

class FinalResultCopyTest {
    private final UiStrings strings = new UiStrings();

    @Test
    void theThirdRoundClosesTheStage() {
        assertEquals("CLOSE STAGE", strings.get("result.next.final"));
        assertEquals("STAGE n · ROUND 3/3", strings.get("round.label.final"));
        assertNotEquals(strings.get("result.voice"), strings.get("result.voice.final"));
    }

    @Test
    void theFinalResultIsAVariantOfTheResultFrame() {
        assertEquals("12a", SceneId.RESULT_FINAL.frame());
    }
}
