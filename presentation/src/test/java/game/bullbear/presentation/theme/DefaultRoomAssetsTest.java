package game.bullbear.presentation.theme;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DefaultRoomAssetsTest {
    @Test
    void roomPlatesAreClasspathResources() {
        for (Plate plate : Plate.values()) {
            assertNotNull(getClass().getClassLoader().getResource(plate.path()), plate.name());
        }
    }
}
