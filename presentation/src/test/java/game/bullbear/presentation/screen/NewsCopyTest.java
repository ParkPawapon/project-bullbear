package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class NewsCopyTest {
    private final UiStrings strings = new UiStrings();

    @Test
    void theWireCountsSourcesOnTheLine() {
        assertEquals(
                "3 OF 5 SOURCES ON THE LINE · NOT ALL OF THEM TELL THE TRUTH",
                strings.format("news.line", 3, 5));
    }

    @Test
    void sourcesAreNamedByLetter() {
        assertEquals("SOURCE A", strings.format("news.source", "A"));
        assertEquals("SOURCE D · NO SIGNAL", strings.format("news.locked", "D"));
    }
}
