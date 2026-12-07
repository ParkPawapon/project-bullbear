package game.bullbear.application.shop;

import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.charm.ShopItem;
import game.bullbear.domain.charm.ShopItem.Rarity;
import game.bullbear.domain.game.GameRules;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Produces immutable candidates only. Publication belongs to settlement acceptance. */
public final class ShopSampler {
    private enum Channel {
        TIER,
        ITEM
    }

    private final List<ShopItem> catalog;
    private final AddressedRandom random;

    public ShopSampler(long seed, List<ShopItem> items) {
        if (Set.copyOf(items).size() != items.size())
            throw new IllegalArgumentException("Duplicate shop item");
        catalog = items.stream().sorted(Comparator.comparing(ShopItem::name)).toList();
        random = new AddressedRandom("bullbear-shop-v1", seed, fingerprint(catalog));
    }

    private static String fingerprint(List<ShopItem> items) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (var item : items) {
                var row =
                        item.name()
                                + "|"
                                + item.price().units()
                                + "|"
                                + item.rarity()
                                + "|"
                                + item.rarity().weight()
                                + "|"
                                + item.effect()
                                + "|"
                                + item.amount()
                                + "|"
                                + item.target().map(Enum::name).orElse("")
                                + "\n";
                digest.update(row.getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public List<Optional<ShopItem>> sample(long revision, int slots, Set<ShopItem> ownedPassives) {
        // Reuse the aggregate's capacity check without constructing any offers.
        GameRules.validateCapacity(slots);
        if (revision < 0) throw new IllegalArgumentException("Negative revision");
        long ordinal = Math.incrementExact(revision);
        if (ownedPassives.stream().anyMatch(ShopItem::consumable))
            throw new IllegalArgumentException("Expected passive ownership");
        var pool = new EnumMap<Rarity, List<ShopItem>>(Rarity.class);
        for (var item : catalog)
            if (!ownedPassives.contains(item))
                pool.computeIfAbsent(item.rarity(), ignored -> new ArrayList<>()).add(item);
        var result = new ArrayList<Optional<ShopItem>>();
        for (int slot = 1; slot <= slots; slot++) {
            if (pool.isEmpty()) {
                result.add(Optional.empty());
                continue;
            }
            var tier = select(pool.keySet(), ordinal, slot);
            var options = pool.get(tier);
            int index = random.draw(ordinal, Channel.ITEM, tier.name(), slot, options.size());
            result.add(Optional.of(options.remove(index)));
            if (options.isEmpty()) pool.remove(tier);
        }
        return List.copyOf(result);
    }

    private Rarity select(Set<Rarity> tiers, long ordinal, int slot) {
        int total = tiers.stream().mapToInt(Rarity::weight).sum();
        int ticket = random.draw(ordinal, Channel.TIER, "shop", slot, total);
        for (var tier : tiers) {
            ticket -= tier.weight();
            if (ticket < 0) return tier;
        }
        throw new IllegalStateException("Invalid tier weights");
    }
}
