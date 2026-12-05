package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LedgerDraftSettingsTest {
    @Test
    void turningAudioOffRetainsTheChosenPreviewVolume() {
        var settings = new LedgerSettings();
        settings.toggleSound();
        settings.setVolume(23);
        settings.toggleSound();
        assertFalse(settings.volumeEnabled());
        settings.toggleSound();
        assertTrue(settings.volumeEnabled());
        assertEquals(23, settings.volume());
    }
}
