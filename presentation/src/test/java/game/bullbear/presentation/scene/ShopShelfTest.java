package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.domain.charm.CharmCategory;
import org.junit.jupiter.api.Test;

class ShopShelfTest {
    private final ShopShelf shelf = new ShopShelf();

    @Test
    void opensAsTheDesignShowsItWithTheLastSlotSold() {
        assertFalse(shelf.sold(0));
        assertTrue(shelf.sold(ShopShelf.OPENS_SOLD));
        assertFalse(shelf.bought());
    }

    @Test
    void buyingEmptiesASlotOnce() {
        assertTrue(shelf.buy(0));
        assertTrue(shelf.sold(0));
        assertTrue(shelf.bought());
        assertFalse(shelf.buy(0));
        assertFalse(shelf.buy(ShopShelf.OPENS_SOLD));
    }

    @Test
    void restockingFillsEverySlot() {
        shelf.buy(1);
        shelf.restock();
        for (int slot = 0; slot < ShopShelf.SLOTS.size(); slot++) {
            assertFalse(shelf.sold(slot));
        }
        assertFalse(shelf.bought());
    }

    @Test
    void slotsCoverEveryCharmCategoryAndRejectStrangers() {
        for (CharmCategory category : CharmCategory.values()) {
            assertTrue(ShopShelf.SLOTS.contains(category), category.name());
        }
        assertThrows(IllegalArgumentException.class, () -> shelf.sold(4));
        assertThrows(IllegalArgumentException.class, () -> shelf.buy(-1));
    }
}
