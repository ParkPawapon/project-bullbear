package game.bullbear.domain.charm;

import static game.bullbear.domain.charm.ShopItem.Effect.*;

import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment.Allocation;
import game.bullbear.domain.news.NewsSourceId;
import java.math.BigInteger;
import java.util.*;

/** Pure calculations on a snapshot of passives. Never grants access or credits a wallet. */
public final class CharmEffects {
    private final Set<ShopItem> items;

    public CharmEffects(Collection<ShopItem> passives) {
        items = Set.copyOf(passives);
        if (items.size() != passives.size() || items.stream().anyMatch(ShopItem::consumable)) {
            throw new IllegalArgumentException("Expected distinct passives");
        }
    }

    public int articleCount(int base, int maximum) {
        if (base < 1 || base > maximum || maximum > 8)
            throw new IllegalArgumentException("Invalid edition bounds");
        int extra =
                items.stream().filter(i -> i.effect() == ARTICLES).mapToInt(ShopItem::amount).sum();
        return Math.min(maximum, base + Math.min(2, extra));
    }

    /**
     * Resolve both access ordinals against the original locked set, independent of acquisition
     * order.
     */
    public Set<NewsSourceId> sources(Set<NewsSourceId> initial) {
        if (initial.size() != GameRules.INITIAL_SOURCE_COUNT)
            throw new IllegalArgumentException("Invalid initial access");
        var visible = EnumSet.copyOf(initial);
        var locked = List.copyOf(EnumSet.complementOf(visible));
        for (var item : items)
            if (item.effect() == ACCESS) visible.add(locked.get(item.amount() - 1));
        return Collections.unmodifiableSet(visible);
    }

    private int targeted(ShopItem.Effect effect, NewsSourceId source) {
        Objects.requireNonNull(source);
        return items.stream()
                .filter(i -> i.effect() == effect && i.target().orElseThrow() == source)
                .mapToInt(ShopItem::amount)
                .sum();
    }

    public int credibility(NewsSourceId source, int base) {
        if (base < 0 || base > 10000) throw new IllegalArgumentException("Invalid probability");
        return Math.min(Math.max(9500, base), base + Math.min(1500, targeted(RELIABILITY, source)));
    }

    /** Input is the unsigned magnitude after Phase 04 severity rounding, before signing. */
    public int magnitude(NewsSourceId source, int base, int maximum) {
        if (base < 0 || base > maximum) throw new IllegalArgumentException("Invalid magnitude");
        int gain = Math.min(2500, targeted(GAIN, source));
        return (int) Math.min(maximum, base * (10000L + gain) / 10000);
    }

    public int bonusBps(Allocation allocation) {
        long total = allocation.total().units();
        if (total == 0) throw new IllegalArgumentException("Empty allocation");
        int count = allocation.amounts().size();
        long largest = Collections.max(allocation.amounts().values()).units();
        int sum = 0;
        for (var item : items) {
            boolean eligible =
                    switch (item.effect()) {
                        case SINGLE -> count == 1;
                        case PAIR -> count == 2 && within(largest, total, 70);
                        case DIV3 -> count >= 3 && within(largest, total, 60);
                        case DIV5 -> count == 5 && within(largest, total, 30);
                        default -> false;
                    };
            if (eligible) sum += item.amount();
        }
        return Math.min(3000, sum);
    }

    private static boolean within(long largest, long total, int percent) {
        return BigInteger.valueOf(largest)
                        .multiply(BigInteger.valueOf(100))
                        .compareTo(BigInteger.valueOf(total).multiply(BigInteger.valueOf(percent)))
                <= 0;
    }

    public FrozenBonus freeze(Allocation allocation) {
        return new FrozenBonus(allocation.total(), bonusBps(allocation));
    }

    public static final class FrozenBonus {
        private final CoinAmount stake;
        private final int bps;

        private FrozenBonus(CoinAmount stake, int bps) {
            this.stake = stake;
            this.bps = bps;
        }

        public CoinAmount bonus(CoinAmount baseReturn) {
            long profit = Math.max(0, baseReturn.units() - stake.units());
            return new CoinAmount(
                    BigInteger.valueOf(profit)
                            .multiply(BigInteger.valueOf(bps))
                            .divide(BigInteger.valueOf(10000))
                            .longValueExact());
        }

        public CoinAmount apply(CoinAmount baseReturn) {
            return baseReturn.plus(bonus(baseReturn));
        }
    }
}
