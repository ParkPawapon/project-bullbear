package game.bullbear.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.scene.DeskLayout;
import java.util.MissingResourceException;
import org.junit.jupiter.api.Test;

class UiStringsTest {
    private final UiStrings strings = new UiStrings();

    @Test
    void readsUtf8EnglishCopy() {
        assertEquals("You’re back. The terminal’s warm.", strings.get("desk.voice.back"));
        assertEquals("BULLBEAR", strings.get("title"));
    }

    @Test
    void everyDeskObjectHasATag() {
        for (var object : DeskLayout.OBJECTS) {
            assertTrue(strings.has("tag." + object.key() + ".title"), object.key());
            assertTrue(strings.has("tag." + object.key() + ".hint"), object.key());
        }
    }

    @Test
    void shipsOnlyTheEnglishBundle() {
        assertNull(getClass().getResource("/game/bullbear/presentation/ui_th.properties"));
        assertFalse(strings.has("missing.key"));
        assertThrows(MissingResourceException.class, () -> strings.get("missing.key"));
    }
}
