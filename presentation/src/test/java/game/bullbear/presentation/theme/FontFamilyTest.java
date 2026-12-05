package game.bullbear.presentation.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class FontFamilyTest {
    @ParameterizedTest
    @CsvSource({
        "TERMINAL, 19, 20",
        "TERMINAL, 24, 24",
        "TERMINAL, 108, 72",
        "TYPEWRITER, 11, 12",
        "TYPEWRITER, 18, 20",
        "ENGRAVED, 36, 76"
    })
    void picksTheSmallestBakedSizeThatFits(FontFamily family, float logical, int baked) {
        assertEquals(baked, family.bakedSizeFor(logical));
    }

    @Test
    void scalesTheDoubleDensityFontToTheLogicalSize() {
        assertEquals(0.5f, FontFamily.TERMINAL.scaleFor(24), 1e-6);
        assertEquals(18f / 40f, FontFamily.TYPEWRITER.scaleFor(18), 1e-6);
        assertEquals(108f / 144f, FontFamily.TERMINAL.scaleFor(108), 1e-6);
    }

    @Test
    void rejectsSizesThatCannotBeDrawn() {
        assertThrows(IllegalArgumentException.class, () -> FontFamily.TERMINAL.bakedSizeFor(0));
        assertThrows(
                IllegalArgumentException.class, () -> FontFamily.TERMINAL.bakedSizeFor(Float.NaN));
    }

    @ParameterizedTest
    @EnumSource(FontFamily.class)
    void everyBakedFontShipsItsDescriptorAndPage(FontFamily family) {
        for (int size : family.sizes()) {
            String name = family.fontName(size);
            assertNotNull(getClass().getResource("/assets/fonts/" + name + ".fnt"), name);
            assertNotNull(getClass().getResource("/assets/fonts/" + name + ".png"), name);
        }
    }

    @ParameterizedTest
    @EnumSource(Plate.class)
    void everyPlateShipsItsImage(Plate plate) {
        assertNotNull(getClass().getResource("/" + plate.path()), plate.path());
        assertEquals("plate." + plate.name().toLowerCase(java.util.Locale.ROOT), plate.key());
        assertNotNull(plate.filter());
    }
}
