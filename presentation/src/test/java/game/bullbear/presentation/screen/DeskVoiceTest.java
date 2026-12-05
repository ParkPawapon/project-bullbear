package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.DeskLayout;
import game.bullbear.presentation.scene.HoverState;
import org.junit.jupiter.api.Test;

class DeskVoiceTest {
    private final UiStrings strings = new UiStrings();
    private final HoverState hover = new HoverState();

    @Test
    void theIdleLineGreetsThePlayer() {
        assertEquals("idle", DeskScene.line(strings, hover, "idle"));
    }

    @Test
    void everyDeskObjectAndIdolHasItsOwnLine() {
        for (var object : DeskLayout.OBJECTS) {
            hover.enter(object.key());
            assertFalse(DeskScene.line(strings, hover, "idle").isBlank(), object.key());
        }
        for (var idol : DeskLayout.IDOLS) {
            hover.enter(idol.key());
            assertFalse(DeskScene.line(strings, hover, "idle").isBlank(), idol.key());
            assertTrue(strings.has("idol." + idol.key() + ".name"), idol.key());
            assertTrue(strings.has("idol." + idol.key() + ".category"), idol.key());
        }
    }

    @Test
    void idolTagsNameTheirCharmCategory() {
        assertEquals("Information charm", strings.format("idol.tag.hint", "Information"));
    }
}
