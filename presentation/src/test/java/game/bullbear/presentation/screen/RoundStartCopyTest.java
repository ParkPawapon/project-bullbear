package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.navigation.Route;
import org.junit.jupiter.api.Test;

class RoundStartCopyTest {
    @Test
    void theRoundListsWhatWasPaidIntoTheWallet() {
        var strings = new UiStrings();
        for (String row : RoundStartScene.PAID) {
            assertTrue(strings.has("round.paid." + row), row);
        }
        assertEquals("[Coin]", strings.get("value.coin"));
    }

    @Test
    void theTaskbarOffersTheFourTerminalApps() {
        assertEquals(4, RoundChrome.APPS.size());
        assertTrue(RoundChrome.APPS.contains(Route.NEWS));
        assertTrue(RoundChrome.APPS.contains(Route.SHOP));
    }
}
