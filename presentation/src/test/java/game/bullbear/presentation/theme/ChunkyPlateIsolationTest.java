package game.bullbear.presentation.theme;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.presentation.scene.Lens;
import org.junit.jupiter.api.Test;

class ChunkyPlateIsolationTest {
    @Test
    void chunkyUsesDifferentRoomArtAndReusesTheCrtGlass() {
        assertNotEquals(Plate.DESK.path(Lens.FINE), Plate.DESK.path(Lens.CHUNKY));
        assertEquals(Plate.CRT_GLASS.path(Lens.FINE), Plate.CRT_GLASS.path(Lens.CHUNKY));
        assertEquals(Lens.CHUNKY, Lens.FINE.next());
    }
}
