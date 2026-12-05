package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.theme.Plate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class VoidDeskTest {
    @Test
    void theMissedGoalStepsBackToTheDarkDesk() {
        assertEquals(Optional.of(SceneId.VOID_DESK), StageMoment.VOID.desk());
        assertEquals("17a", SceneId.VOID_DESK.frame());
        assertTrue(Plate.DESK_VOID.path().endsWith("desk-void.png"));
    }

    @Test
    void theCardOffersAllThreeWaysOn() {
        var strings = new UiStrings();
        String key = StageMoment.VOID.key();
        for (String part :
                new String[] {
                    "card.title",
                    "card.text",
                    "card.note",
                    "leave",
                    "sign",
                    "voice.pull",
                    "voice.desk"
                }) {
            assertTrue(strings.has(key + "." + part), part);
        }
    }
}
