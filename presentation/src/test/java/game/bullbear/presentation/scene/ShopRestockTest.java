package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.presentation.UiStrings;
import org.junit.jupiter.api.Test;

class ShopRestockTest {
    @Test
    void theNextRoundRestocksTheShop() {
        var session = new UiSession();
        session.shelf().buy(0);
        assertTrue(session.shelf().bought());
        session.nextRound();
        assertFalse(session.shelf().sold(0));
        assertFalse(session.shelf().bought());
    }

    @Test
    void theBoughtShopIsAVariantWithItsOwnLine() {
        var strings = new UiStrings();
        assertEquals("14a", SceneId.SHOP_BOUGHT.frame());
        assertTrue(strings.get("shop.voice.bought").startsWith("Bought."));
    }
}
