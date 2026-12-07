package game.bullbear.application.game;

import game.bullbear.domain.charm.ShopItem;
import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.Shop;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import java.util.List;
import java.util.Optional;

/** Localized offers with a read-only quote from the same validation used by purchase. */
public record CharmShopView(
        RoundKey key,
        long revision,
        SpecialCurrencyAmount special,
        List<Slot> slots,
        int passiveCapacity,
        int truthLensCapacity,
        int ownedPassives,
        int ownedTruthLenses) {
    public CharmShopView {
        slots = List.copyOf(slots);
    }

    public record Slot(Shop.SlotId id, Optional<Offer> offer) {}

    public record Offer(
            CharmDefinition.Id id,
            boolean consumable,
            ShopItem.Rarity rarity,
            SpecialCurrencyAmount price,
            String name,
            String description,
            Optional<SpecialCurrencyAmount> specialAfterPurchase,
            Optional<GameRejection.Reason> rejection) {}
}
