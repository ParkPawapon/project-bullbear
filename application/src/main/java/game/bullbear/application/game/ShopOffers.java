package game.bullbear.application.game;

import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.Shop;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Deterministic offers from the supplied catalog. An empty catalog remains unavailable. */
final class ShopOffers {
    private enum Draw {
        INITIAL,
        ROUND_END
    }

    private final List<CharmDefinition.Id> ids;
    private final AddressedRandom random;

    ShopOffers(GameCatalog catalog, long seed) {
        ids =
                catalog.charms().keySet().stream()
                        .sorted(Comparator.comparing(CharmDefinition.Id::value))
                        .toList();
        random = new AddressedRandom("bullbear-shop-rng-v1", seed, fingerprint(ids));
    }

    List<Optional<CharmDefinition.Id>> initial(int slots) {
        return ids.isEmpty()
                ? java.util.Collections.nCopies(slots, Optional.empty())
                : offers(1, Draw.INITIAL, slots);
    }

    Optional<Shop.Rotation> rotation(RoundKey key, Shop shop) {
        if (ids.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(
                new Shop.Rotation(
                        shop.revision(),
                        offers(key.ordinal(), Draw.ROUND_END, shop.slots().size())));
    }

    private List<Optional<CharmDefinition.Id>> offers(long ordinal, Draw channel, int slots) {
        return IntStream.range(0, slots)
                .mapToObj(
                        slot ->
                                Optional.of(
                                        ids.get(
                                                random.draw(
                                                        ordinal,
                                                        channel,
                                                        "offer",
                                                        slot,
                                                        ids.size()))))
                .toList();
    }

    private static String fingerprint(List<CharmDefinition.Id> ids) {
        String encoded =
                ids.stream()
                        .map(CharmDefinition.Id::value)
                        .map(id -> id.length() + ":" + id)
                        .collect(Collectors.joining());
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(encoded.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("JDK is missing SHA-256", unavailable);
        }
    }
}
