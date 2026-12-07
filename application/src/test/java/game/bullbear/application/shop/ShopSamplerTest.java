package game.bullbear.application.shop;

import static game.bullbear.domain.charm.ShopItem.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class ShopSamplerTest {
    @Test
    void seededFirstSlotUsesTierWeightsAcrossEditions() {
        var sampler = new ShopSampler(77, List.of(values()));
        assertEquals(
                List.of(Optional.of(FACT_LENS), Optional.of(REL_C), Optional.of(GAIN_C)),
                sampler.sample(0, 3, Set.of()));
        var counts = new EnumMap<Rarity, Integer>(Rarity.class);
        for (int revision = 0; revision < 10_000; revision++) {
            var first = sampler.sample(revision, 3, Set.of()).getFirst().orElseThrow();
            counts.merge(first.rarity(), 1, Integer::sum);
        }
        assertEquals(
                Map.of(
                        Rarity.COMMON,
                        5090,
                        Rarity.UNCOMMON,
                        2815,
                        Rarity.RARE,
                        1524,
                        Rarity.EPIC,
                        571),
                counts);
    }

    @Test
    void canonicalAndReplayable() {
        var items = List.of(values());
        var a = new ShopSampler(77, items);
        var b = new ShopSampler(77, items.reversed());
        for (int revision = 0; revision < 1000; revision++) {
            var offers = a.sample(revision, 3, Set.of(REL_A));
            assertEquals(offers, b.sample(revision, 3, Set.of(REL_A)));
            assertEquals(3, offers.stream().flatMap(Optional::stream).distinct().count());
            assertFalse(offers.contains(Optional.of(REL_A)));
        }
        assertNotEquals(a.sample(0, 8, Set.of()), a.sample(1, 8, Set.of()));
    }

    @Test
    void exhaustedPoolAndBadInputs() {
        var s = new ShopSampler(1, List.of(REL_A, FACT_LENS));
        assertEquals(
                List.of(Optional.of(FACT_LENS), Optional.empty()), s.sample(0, 2, Set.of(REL_A)));
        assertEquals(
                List.of(Optional.empty()), new ShopSampler(1, List.of()).sample(1, 1, Set.of()));
        assertThrows(
                IllegalArgumentException.class, () -> new ShopSampler(1, List.of(REL_A, REL_A)));
        assertThrows(IllegalArgumentException.class, () -> s.sample(-1, 1, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> s.sample(1, 0, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> s.sample(1, 1, Set.of(FACT_LENS)));
        assertThrows(UnsupportedOperationException.class, () -> s.sample(1, 1, Set.of()).clear());
    }
}
