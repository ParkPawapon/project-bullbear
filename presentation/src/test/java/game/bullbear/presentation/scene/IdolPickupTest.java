package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class IdolPickupTest {
    @Test
    void thePanelShowsTheIdolLastPickedUp() {
        var session = new UiSession();
        assertEquals("owl", session.idol());
        session.pickUp("bull");
        assertEquals("bull", session.idol());
    }

    @Test
    void onlyDeskIdolsCanBePickedUp() {
        var session = new UiSession();
        assertThrows(IllegalArgumentException.class, () -> session.pickUp("cat"));
        assertEquals("owl", session.idol());
    }

    @Test
    void everyIdolSaysWhatItDoes() {
        var strings = new UiStrings();
        for (var idol : DeskLayout.IDOLS) {
            assertTrue(strings.has("idol." + idol.key() + ".description"), idol.key());
        }
        assertEquals(
                "[charm name] · Multiplier charm", strings.format("idol.panel.kind", "Multiplier"));
    }
}
