package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DemoShelfBoundaryTest {
    @Test
    void outOfRangeSelectionsDoNotChangeTheShelf() {
        var shelf = new ShopShelf();
        assertThrows(IllegalArgumentException.class, () -> shelf.buy(ShopShelf.SLOTS.size()));
        assertFalse(shelf.sold(0));
        assertFalse(shelf.bought());
    }
}
