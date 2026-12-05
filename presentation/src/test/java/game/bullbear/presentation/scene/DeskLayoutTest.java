package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeskLayoutTest {
    @ParameterizedTest
    @CsvSource({
        "300, 200, 2, monitor",
        "300, 500, 2, ledger",
        "600, 500, 2, contract",
        "80, 100, 2, door",
        "600, 300, 2, owl",
        "700, 300, 2, bull",
        "140, 500, 3, raven",
        "900, 560, 4, eye"
    })
    void findsTheObjectUnderThePointer(float x, float y, int idols, String expected) {
        assertEquals(expected, DeskLayout.hit(x, y, idols));
    }

    @Test
    void emptyWallHitsNothing() {
        assertNull(DeskLayout.hit(1200, 40, 4));
        assertNull(DeskLayout.hit(600, 300, 0));
        assertNull(DeskLayout.hit(140, 500, 2));
    }

    @Test
    void idolCountIsBounded() {
        assertEquals(0, DeskLayout.idols(0).size());
        assertEquals(DeskLayout.IDOLS, DeskLayout.idols(4));
        assertThrows(IllegalArgumentException.class, () -> DeskLayout.idols(-1));
        assertThrows(IllegalArgumentException.class, () -> DeskLayout.idols(5));
    }

    @Test
    void everyObjectFitsTheFrame() {
        for (var object : DeskLayout.OBJECTS) {
            assertTrue(object.box().x() >= 0 && object.box().x() + object.box().width() <= 1280);
            assertTrue(object.box().stageY() >= 0);
        }
    }
}
