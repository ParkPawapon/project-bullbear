package game.bullbear.desktop;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnglishOnlyLauncherTest {
    @Test
    void theThaiPreviewIsNoLongerALauncherOption() {
        assertThrows(
                IllegalArgumentException.class,
                () -> LauncherOptions.parse(new String[] {"--thai-preview"}));
    }
}
