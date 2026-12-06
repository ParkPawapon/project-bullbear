package game.bullbear.domain.game;

import static game.bullbear.domain.stock.StockId.GROWTH;
import static game.bullbear.domain.stock.StockId.STABLE;
import static game.bullbear.domain.stock.StockId.VOLATILE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.domain.stock.StockId;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PortfolioPayoutTest {
    private static final PortfolioPayout.RewardPolicy REWARDS =
            PortfolioPayout.RewardPolicy.provisional();

    @ParameterizedTest
    @CsvSource({
        "100,0,100,0",
        "100,1000,110,1",
        "100,-1000,90,0",
        "1,5000,2,1",
        "1,-5000,1,0",
        "1,4999,1,0",
        "1,-5001,0,0",
        "100,-10000,0,0",
        "100,882,109,1",
        "1000,1000,1100,1",
        "1000,1010,1101,2",
        "1000,-1,1000,0",
        "500,-10,500,0",
        "500,10,501,1"
    })
    void roundsReturnedPrincipalRatherThanSignedProfit(
            long stake, int bps, long payout, long reward) {
        var result = settle(Map.of(STABLE, stake), Map.of(STABLE, bps));
        assertEquals(payout, result.totalReturned().units());
        assertEquals(payout - stake, result.netProfit());
        assertEquals(reward, result.reward().units());
    }

    @ParameterizedTest
    @CsvSource({
        "-100,0",
        "0,0",
        "1,1",
        "99,1",
        "100,1",
        "101,2",
        "200,2",
        "201,3",
        "900,9",
        "901,10",
        "1000,10",
        "1001,10",
        "9223372036854775807,10"
    })
    void rewardIsBasedOnSettledNetProfit(long profit, long expected) {
        assertEquals(expected, REWARDS.award(profit).units());
    }

    @Test
    void residualCoinsFollowRemaindersThenCanonicalOrder() {
        var stakes = Map.of(STABLE, 1L, GROWTH, 1L, VOLATILE, 1L);
        var tie = settle(stakes, Map.of(STABLE, 6000, GROWTH, 6000, VOLATILE, 6000));
        assertEquals(Map.of(STABLE, coin(2), GROWTH, coin(2), VOLATILE, coin(1)), tie.returned());
        var ranked = settle(stakes, Map.of(STABLE, 1000, GROWTH, 4000, VOLATILE, 3000));
        assertEquals(
                Map.of(STABLE, coin(1), GROWTH, coin(2), VOLATILE, coin(1)), ranked.returned());
        var exactLeg = settle(Map.of(STABLE, 10L, GROWTH, 1L), Map.of(GROWTH, 5000));
        assertEquals(Map.of(STABLE, coin(10), GROWTH, coin(2)), exactLeg.returned());
        assertThrows(UnsupportedOperationException.class, () -> exactLeg.returned().clear());
    }

    @Test
    void weightedProfitAndPerLegPayoutsReconcile() {
        var fractional =
                settle(Map.of(STABLE, 25L, GROWTH, 15L), Map.of(STABLE, 882, GROWTH, -375));
        assertEquals(Map.of(STABLE, coin(27), GROWTH, coin(15)), fractional.returned());
        assertEquals(2, fractional.netProfit());
        var weighted =
                settle(Map.of(STABLE, 90L, GROWTH, 10L), Map.of(STABLE, 1000, GROWTH, -1000));
        assertEquals(800, weighted.settledReturnBps());
        var offset = settle(Map.of(STABLE, 40L, GROWTH, 50L), Map.of(STABLE, 2500, GROWTH, -2000));
        assertEquals(0, offset.netProfit());
        assertEquals(SpecialCurrencyAmount.ZERO, offset.reward());
        var negativeHalfTie = settle(Map.of(STABLE, 1L, GROWTH, 1L), Map.of(STABLE, -5000));
        assertEquals(2, negativeHalfTie.totalReturned().units());
    }

    @Test
    void rejectsMalformedMoneyAndKeepsLongRangeIntermediatesExact() {
        var maximum = settle(Map.of(STABLE, Long.MAX_VALUE - 1, GROWTH, 1L), Map.of());
        assertEquals(Long.MAX_VALUE, maximum.totalReturned().units());
        assertEquals(0, maximum.settledReturnBps());
        assertThrows(
                ArithmeticException.class,
                () -> settle(Map.of(STABLE, Long.MAX_VALUE), Map.of(STABLE, 1)));
        assertThrows(
                ArithmeticException.class,
                () -> settle(Map.of(STABLE, Long.MAX_VALUE, GROWTH, 1L), Map.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> settle(Map.of(STABLE, 1L), Map.of(STABLE, -10_001)));
        assertThrows(
                IllegalArgumentException.class,
                () -> settle(Map.of(STABLE, 1L), Map.of(VOLATILE, 10_001)));
        assertThrows(IllegalArgumentException.class, () -> settle(Map.of(STABLE, 0L), Map.of()));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        PortfolioPayout.calculate(
                                allocation(Map.of(STABLE, 1L)), Map.of(STABLE, 0), REWARDS));
        assertThrows(IllegalArgumentException.class, () -> new PortfolioPayout.RewardPolicy(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new PortfolioPayout.RewardPolicy(1, 0));
        assertEquals(
                Long.MAX_VALUE,
                new PortfolioPayout.RewardPolicy(1, Long.MAX_VALUE).award(Long.MAX_VALUE).units());
    }

    @Test
    void tenThousandPortfoliosMatchIndependentDecimalOracleAndConservation() {
        var random = new Random(50505);
        var stocks = StockId.values();
        for (int i = 0; i < 10_000; i++) {
            var stakes = new LinkedHashMap<StockId, Long>();
            var returns = new LinkedHashMap<StockId, Integer>();
            int count = i % stocks.length + 1;
            for (int j = stocks.length - 1; j >= 0; j--) {
                var stock = stocks[(i + j) % stocks.length];
                returns.put(stock, random.nextInt(-5000, 5001));
                if (j < count) {
                    stakes.put(stock, random.nextLong(1, 10000));
                }
            }
            var result = settle(stakes, returns);
            compareOracle(stakes, returns, result, i);
            assertEquals(
                    result, settle(stakes.reversed(), returns.reversed()), "order in case " + i);
            var first = stakes.firstEntry().getKey();
            var improved = new HashMap<>(returns);
            improved.compute(first, (stock, bps) -> bps + 1);
            var improvement = settle(stakes, improved);
            assertTrue(
                    improvement.totalReturned().compareTo(result.totalReturned()) >= 0,
                    "payout in case " + i);
            assertTrue(
                    improvement.reward().units() >= result.reward().units(), "reward in case " + i);
            if (count < stocks.length) {
                var unselected =
                        returns.keySet().stream()
                                .filter(s -> !stakes.containsKey(s))
                                .findFirst()
                                .orElseThrow();
                var alternative = new HashMap<>(returns);
                alternative.put(unselected, 10_000);
                assertEquals(result, settle(stakes, alternative), "unselected in case " + i);
            }
            long totalStake = result.stake().units();
            int equalBps = returns.get(first);
            var uniform = new EnumMap<StockId, Integer>(StockId.class);
            for (var stock : stocks) {
                uniform.put(stock, equalBps);
            }
            assertEquals(
                    settle(Map.of(first, totalStake), uniform).totalReturned(),
                    settle(stakes, uniform).totalReturned(),
                    "split in case " + i);
        }
    }

    private static void compareOracle(
            Map<StockId, Long> stakes,
            Map<StockId, Integer> returns,
            PortfolioPayout.Result result,
            int i) {
        String test = "portfolio " + i;
        var exactTotal = BigDecimal.ZERO;
        long returned = 0;
        long net = 0;
        long totalStake = 0;
        for (var entry : stakes.entrySet()) {
            long stake = entry.getValue();
            var factor = BigDecimal.ONE.add(BigDecimal.valueOf(returns.get(entry.getKey()), 4));
            var exactLeg = BigDecimal.valueOf(stake).multiply(factor);
            long actualLeg = result.returned().get(entry.getKey()).units();
            assertTrue(
                    exactLeg.subtract(BigDecimal.valueOf(actualLeg)).abs().compareTo(BigDecimal.ONE)
                            < 0,
                    test);
            exactTotal = exactTotal.add(exactLeg);
            returned += actualLeg;
            net += actualLeg - stake;
            totalStake += stake;
        }
        assertEquals(exactTotal.setScale(0, RoundingMode.HALF_UP).longValueExact(), returned, test);
        assertEquals(returned, result.totalReturned().units(), test);
        assertEquals(net, result.netProfit(), test);
        assertEquals(totalStake, result.stake().units(), test);
        assertTrue(net >= -totalStake, test);
        assertEquals(net > 0, result.reward().units() > 0, test);
        assertTrue(result.reward().units() <= REWARDS.maximumAward(), test);
    }

    private static PortfolioPayout.Result settle(
            Map<StockId, Long> stakes, Map<StockId, Integer> effective) {
        var all = new LinkedHashMap<StockId, Integer>(effective);
        for (var stock : StockId.values()) {
            all.putIfAbsent(stock, 0);
        }
        return PortfolioPayout.calculate(allocation(stakes), all, REWARDS);
    }

    private static Investment.Allocation allocation(Map<StockId, Long> units) {
        var stakes = new LinkedHashMap<StockId, CoinAmount>();
        units.forEach((stock, value) -> stakes.put(stock, coin(value)));
        return new Investment.Allocation(stakes);
    }

    private static CoinAmount coin(long units) {
        return new CoinAmount(units);
    }
}
