package game.bullbear.domain.game;

import game.bullbear.domain.charm.CharmEffects.FrozenBonus;
import game.bullbear.domain.stock.StockId;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;

/** Exact whole-Coin accounting for effective, already bounded market returns. */
public final class PortfolioPayout {
    public static final int BASIS_POINTS = 10_000;
    private static final BigInteger BASIS = BigInteger.valueOf(BASIS_POINTS);
    private static final BigInteger HALF_BASIS = BASIS.shiftRight(1);

    private PortfolioPayout() {}

    public record RewardPolicy(long profitStepCoin, long maximumAward) {
        public RewardPolicy {
            if (profitStepCoin <= 0 || maximumAward <= 0) {
                throw new IllegalArgumentException("Reward step and cap must be positive");
            }
        }

        public static RewardPolicy provisional() {
            return new RewardPolicy(100, 10);
        }

        public SpecialCurrencyAmount award(long netProfit) {
            if (netProfit <= 0) {
                return SpecialCurrencyAmount.ZERO;
            }
            return new SpecialCurrencyAmount(
                    Math.min(maximumAward, 1 + (netProfit - 1) / profitStepCoin));
        }
    }

    public record Result(
            CoinAmount stake,
            CoinAmount totalReturned,
            Map<StockId, CoinAmount> returned,
            SpecialCurrencyAmount reward,
            CoinAmount charmBonus) {
        public Result {
            var ordered = new EnumMap<StockId, CoinAmount>(StockId.class);
            ordered.putAll(Map.copyOf(returned));
            returned = Collections.unmodifiableMap(ordered);
        }

        public long netProfit() {
            return totalReturned.units() - stake.units();
        }

        /** Rounded display return on settled Coin, with ties away from zero. */
        public int settledReturnBps() {
            var principal = BigInteger.valueOf(stake.units());
            long profit = netProfit();
            int magnitude =
                    BigInteger.valueOf(profit)
                            .abs()
                            .multiply(BASIS)
                            .add(principal.shiftRight(1))
                            .divide(principal)
                            .intValueExact();
            return profit < 0 ? -magnitude : magnitude;
        }
    }

    private record Leg(StockId stock, long quotient, int remainder) {}

    public static Result calculate(
            Investment.Allocation allocation,
            Map<StockId, Integer> returnsBps,
            RewardPolicy rewards) {
        return calculate(allocation, returnsBps, rewards, Optional.empty());
    }

    public static Result calculate(
            Investment.Allocation allocation,
            Map<StockId, Integer> returnsBps,
            RewardPolicy rewards,
            Optional<FrozenBonus> effects) {
        CoinAmount stake = allocation.total();
        if (stake.units() == 0) {
            throw new IllegalArgumentException("A positive stake is required");
        }
        if (!returnsBps.keySet().equals(EnumSet.allOf(StockId.class))) {
            throw new IllegalArgumentException("One return per stock is required");
        }

        var numerator = BigInteger.ZERO;
        long floorTotal = 0;
        var legs = new ArrayList<Leg>(StockId.values().length);
        for (var stock : StockId.values()) {
            int signAdjustedBps = returnsBps.get(stock);
            if (signAdjustedBps < -BASIS_POINTS || signAdjustedBps > BASIS_POINTS) {
                throw new IllegalArgumentException("Return is outside the supported range");
            }
            var amount = allocation.amounts().get(stock);
            if (amount == null) {
                continue;
            }
            var legNumerator =
                    BigInteger.valueOf(amount.units())
                            .multiply(BigInteger.valueOf(BASIS_POINTS + signAdjustedBps));
            numerator = numerator.add(legNumerator);
            var parts = legNumerator.divideAndRemainder(BASIS);
            long quotient = parts[0].longValueExact();
            floorTotal = Math.addExact(floorTotal, quotient);
            legs.add(new Leg(stock, quotient, parts[1].intValueExact()));
        }

        long payout = numerator.add(HALF_BASIS).divide(BASIS).longValueExact();
        int residual = Math.toIntExact(payout - floorTotal);
        // StockId declaration order is the accounting tie order, independent of map insertion.
        legs.sort(Comparator.comparingInt(Leg::remainder).reversed().thenComparing(Leg::stock));
        var returned = new EnumMap<StockId, CoinAmount>(StockId.class);
        for (int index = 0; index < legs.size(); index++) {
            var leg = legs.get(index);
            long units = leg.quotient() + (index < residual ? 1 : 0);
            returned.put(leg.stock(), new CoinAmount(units));
        }
        var base = new CoinAmount(payout);
        var bonus = effects.map(effect -> effect.bonus(base)).orElse(CoinAmount.ZERO);
        var total = base.plus(bonus);
        return new Result(
                stake, total, returned, rewards.award(total.units() - stake.units()), bonus);
    }
}
