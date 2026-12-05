package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class LedgerSettingsTest {
    private final LedgerSettings settings = new LedgerSettings();

    @Test
    void opensWithTheDesignsDefaults() {
        assertFalse(settings.sound());
        assertEquals(80, settings.volume());
        assertEquals("1280 × 720", settings.window());
        assertTrue(settings.motion());
        assertEquals(40, settings.grain());
        assertFalse(settings.diagnostics());
    }

    @Test
    void volumeIsOnlyAvailableWithSound() {
        assertFalse(settings.volumeEnabled());
        settings.toggleSound();
        assertTrue(settings.volumeEnabled());
    }

    @Test
    void slidersStayWithinZeroToAHundred() {
        settings.setVolume(140);
        settings.setGrain(-5);
        assertEquals(100, settings.volume());
        assertEquals(0, settings.grain());
    }

    @Test
    void windowSizesWrapRound() {
        for (int step = 0; step < LedgerSettings.WINDOWS.size(); step++) {
            settings.nextWindow();
        }
        assertEquals(LedgerSettings.WINDOWS.getFirst(), settings.window());
    }

    @Test
    void togglesFlipAndTheSessionKeepsOneLedger() {
        settings.toggleMotion();
        settings.toggleDiagnostics();
        assertFalse(settings.motion());
        assertTrue(settings.diagnostics());
        var session = new UiSession();
        assertSame(session.settings(), session.settings());
    }

    @Test
    void theLedgerOffersNoLanguageChoice() {
        var strings = new UiStrings();
        assertFalse(strings.has("ledger.language"));
        assertTrue(strings.has("ledger.settings"));
        assertTrue(strings.has("ledger.close"));
    }
}
