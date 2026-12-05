package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.theme.Plate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PaidDeskTest {
    @Test
    void victoryStepsBackToTheWarmDesk() {
        assertEquals(Optional.of(SceneId.PAID_DESK), StageMoment.PAID.desk());
        assertEquals("18a", SceneId.PAID_DESK.frame());
        assertTrue(Plate.DESK_PAID.path().endsWith("desk-paid.png"));
    }

    @Test
    void theCardOffersToFinishOrKeepGoing() {
        var strings = new UiStrings();
        String key = StageMoment.PAID.key();
        for (String part :
                new String[] {
                    "card.title",
                    "card.text",
                    "card.note",
                    "finish",
                    "keep",
                    "voice.pull",
                    "voice.desk"
                }) {
            assertTrue(strings.has(key + "." + part), part);
        }
    }
}
