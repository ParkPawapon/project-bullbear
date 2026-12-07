package game.bullbear.domain.charm;

import static game.bullbear.domain.charm.ShopItem.*;
import static game.bullbear.domain.news.NewsSourceId.*;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.Investment.Allocation;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.junit.jupiter.api.Test;

class CharmEffectsTest {
    @Test
    void catalogUsesExistingPassiveTypesAndBothLanguages() {
        var defs =
                Arrays.stream(ShopItem.values())
                        .filter(i -> !i.consumable())
                        .map(ShopItem::passive)
                        .toList();
        var catalog =
                new GameCatalog(
                        NewsTuning.provisional().sources().stream()
                                .map(s -> s.definition())
                                .toList(),
                        defs);
        assertEquals(18, catalog.charms().size());
        assertEquals(3, defs.stream().map(d -> d.category()).distinct().count());
        for (var item : ShopItem.values()) {
            assertTrue(item.price().units() > 0);
            assertFalse(item.label().en().isBlank());
            assertFalse(item.label().th().isBlank());
            assertFalse(item.description().en().isBlank());
            assertFalse(item.description().th().isBlank());
            if (!item.consumable())
                assertEquals(item.price(), catalog.charms().get(item.id()).price());
        }
        assertThrows(IllegalStateException.class, FACT_LENS::passive);
        assertThrows(IllegalArgumentException.class, () -> new CharmEffects(List.of(FACT_LENS)));
        assertThrows(IllegalArgumentException.class, () -> new CharmEffects(List.of(REL_A, REL_A)));
    }

    @Test
    void sourceModifiersRespectTargetsAndRealEditionLimit() {
        var effects = new CharmEffects(List.of(INFO_BRIEF, INFO_NETWORK, ACCESS_1, REL_A, GAIN_E));
        assertEquals(5, effects.articleCount(3, 6));
        assertEquals(6, effects.articleCount(5, 6));
        assertEquals(Set.of(A, B, C, E), effects.sources(Set.of(B, C, E)));
        assertEquals(
                Set.of(A, B, C, D, E),
                new CharmEffects(List.of(ACCESS_2, ACCESS_1)).sources(Set.of(A, B, C)));
        assertThrows(IllegalArgumentException.class, () -> effects.sources(Set.of(A)));
        assertEquals(9500, effects.credibility(A, 9200));
        assertEquals(9800, effects.credibility(A, 9800));
        assertEquals(9200, effects.credibility(B, 9200));
        assertEquals(0, effects.magnitude(E, 0, 2500));
        assertEquals(2500, effects.magnitude(E, 2400, 2500));
        assertEquals(101, effects.magnitude(B, 101, 2500));
        assertEquals(126, effects.magnitude(E, 101, 2500));
        assertThrows(IllegalArgumentException.class, () -> effects.articleCount(7, 6));
        assertThrows(IllegalArgumentException.class, () -> effects.credibility(A, -1));
        assertThrows(IllegalArgumentException.class, () -> effects.magnitude(E, 4, 3));
    }

    private static Allocation stake(long... coins) {
        var map = new EnumMap<StockId, CoinAmount>(StockId.class);
        for (int i = 0; i < coins.length; i++)
            map.put(StockId.values()[i], new CoinAmount(coins[i]));
        return new Allocation(map);
    }

    @Test
    void exactRatioBoundariesAndStacking() {
        var items = new ArrayList<>(List.of(PROFIT_SINGLE, PROFIT_DIV3, PROFIT_PAIR, PROFIT_DIV5));
        var e = new CharmEffects(items);
        items.clear();
        assertEquals(2000, e.bonusBps(stake(Long.MAX_VALUE, 0)));
        assertEquals(1500, e.bonusBps(stake(70, 30)));
        assertEquals(0, e.bonusBps(stake(71, 29)));
        assertEquals(
                1500,
                e.bonusBps(
                        stake(
                                4_500_000_000_000_000_000L,
                                2_000_000_000_000_000_000L,
                                1_000_000_000_000_000_000L)));
        assertEquals(0, e.bonusBps(stake(61, 20, 19)));
        assertEquals(3000, e.bonusBps(stake(30, 20, 20, 20, 10)));
        assertEquals(1500, e.bonusBps(stake(31, 20, 20, 20, 9)));
        assertThrows(IllegalArgumentException.class, () -> e.bonusBps(stake(0)));
        assertEquals(0, new CharmEffects(List.of()).bonusBps(stake(100)));
    }

    @Test
    void independentDecimalOracleAndOverflow() {
        var e = new CharmEffects(List.of(PROFIT_DIV3, PROFIT_DIV5));
        var frozen = e.freeze(stake(20, 20, 20, 20, 20));
        for (int base = 0; base <= 10000; base++) {
            long extra =
                    BigDecimal.valueOf(Math.max(0, base - 100))
                            .multiply(new BigDecimal("0.30"))
                            .setScale(0, RoundingMode.DOWN)
                            .longValueExact();
            assertEquals(new CoinAmount(base + extra), frozen.apply(new CoinAmount(base)));
        }
        assertThrows(ArithmeticException.class, () -> frozen.apply(new CoinAmount(Long.MAX_VALUE)));
    }
}
