package game.bullbear.presentation.scene;

import game.bullbear.domain.charm.CharmCategory;
import java.util.BitSet;
import java.util.List;

/**
 * The shop's four slots and which are sold, as the design shows them. A sold slot stays empty until
 * the next investment restocks the shelf. Names and prices stay placeholders.
 */
public final class ShopShelf {
    /** The category of each slot, left to right. */
    public static final List<CharmCategory> SLOTS =
            List.of(
                    CharmCategory.INFORMATION,
                    CharmCategory.SOURCE_SPECIFIC,
                    CharmCategory.CONDITIONAL_MULTIPLIER,
                    CharmCategory.INFORMATION);

    /** The design opens with the last slot already sold. */
    static final int OPENS_SOLD = 3;

    private final BitSet sold = new BitSet(SLOTS.size());
    private boolean bought;

    public ShopShelf() {
        sold.set(OPENS_SOLD);
    }

    public boolean sold(int slot) {
        check(slot);
        return sold.get(slot);
    }

    /** Whether the player has bought something since the shelf was last stocked. */
    public boolean bought() {
        return bought;
    }

    /** Empties an open slot; a sold one stays as it is. Returns whether the slot was open. */
    public boolean buy(int slot) {
        check(slot);
        if (sold.get(slot)) {
            return false;
        }
        sold.set(slot);
        bought = true;
        return true;
    }

    /** Fills every slot again, as each investment does. */
    public void restock() {
        sold.clear();
        bought = false;
    }

    private static void check(int slot) {
        if (slot < 0 || slot >= SLOTS.size()) {
            throw new IllegalArgumentException("No shop slot " + slot);
        }
    }
}
