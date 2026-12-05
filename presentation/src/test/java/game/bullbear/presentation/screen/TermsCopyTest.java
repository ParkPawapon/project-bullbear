package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import org.junit.jupiter.api.Test;

class TermsCopyTest {
    private final UiStrings strings = new UiStrings();

    @Test
    void theContractListsEveryTermInOrder() {
        for (int term = 1; term <= TermsScene.TERMS; term++) {
            assertFalse(strings.get("terms." + term).isBlank(), "term " + term);
        }
        assertFalse(strings.has("terms." + (TermsScene.TERMS + 1)));
        assertTrue(strings.get("terms.1").startsWith("A run has seven stages"));
    }

    @Test
    void puttingTheContractDownReturnsToTheDesk() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.TERMS);
        assertEquals("04", SceneId.TERMS.frame());
        assertEquals(SceneId.DESK, flow.back());
    }
}
