package game.bullbear.presentation.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.badlogic.gdx.graphics.Texture.TextureFilter;
import game.bullbear.presentation.scene.LedgerSettings;
import game.bullbear.presentation.scene.Lens;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LensPlatesTest {
    @ParameterizedTest
    @EnumSource(Lens.class)
    void everyLensedPlateShipsForEveryLens(Lens lens) {
        for (Plate plate : Plate.values()) {
            assertNotNull(getClass().getResource("/" + plate.path(lens)), plate.path(lens));
        }
    }

    @Test
    void theGlassIsTheSameThroughEveryLens() {
        for (Lens lens : Lens.values()) {
            assertEquals(Plate.CRT_GLASS.key(), Plate.CRT_GLASS.key(lens));
            assertEquals(TextureFilter.Linear, Plate.CRT_GLASS.filter(lens));
        }
    }

    @Test
    void theChunkyLensHasItsOwnPlates() {
        assertEquals("plate.desk-chunky", Plate.DESK.key(Lens.CHUNKY));
        assertEquals("assets/plates/desk-c2-chunky.png", Plate.DESK.path(Lens.CHUNKY));
        assertEquals(TextureFilter.Nearest, Plate.DESK.filter(Lens.CHUNKY));
    }

    @Test
    void theLedgerStepsThroughTheLensesFromFine() {
        var settings = new LedgerSettings();
        assertEquals(Lens.FINE, settings.lens());
        for (int step = 0; step < Lens.values().length; step++) {
            settings.nextLens();
        }
        assertEquals(Lens.FINE, settings.lens());
        assertEquals("CHUNKY", Lens.CHUNKY.label());
    }
}
