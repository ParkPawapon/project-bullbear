package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.presentation.navigation.Route;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class RoundAppNavContractTest {
    @Test
    void roundToolbarProvidesEachApplicationOnce() {
        assertEquals(
                EnumSet.of(Route.NEWS, Route.STOCKS, Route.BANK, Route.SHOP),
                EnumSet.copyOf(RoundChrome.APPS));
        assertEquals(4, RoundChrome.APPS.size());
    }
}
