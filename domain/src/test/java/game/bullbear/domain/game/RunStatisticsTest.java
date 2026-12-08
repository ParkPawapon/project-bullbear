package game.bullbear.domain.game;

import static game.bullbear.domain.stock.StockId.STABLE;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.domain.stock.StockId;
import java.math.BigInteger;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RunStatisticsTest {
    @Test
    void turnoverRemainsExactBeyondTheWalletMaximumAndIgnoresRejectedSettlement() {
        var rules = GameFixtures.rules(Long.MAX_VALUE, 0);
        var run = GameRun.start(new RunId(1), rules, GameFixtures.catalog());
        var stake = new CoinAmount(Long.MAX_VALUE);
        var allocation = new Investment.Allocation(Map.of(STABLE, stake));
        var movements = new EnumMap<StockId, Investment.Movement>(StockId.class);
        for (var stock : StockId.values()) {
            movements.put(stock, Investment.Movement.FLAT);
        }
        for (int round = 1; round <= 2; round++) {
            var key = run.snapshot().key();
            run.enter(new RoundEntry(key, CoinAmount.ZERO, CoinAmount.ZERO, List.of()));
            run.commit(key, allocation);
            var settlement =
                    new Investment.Settlement(
                            new Investment.Commitment(key, allocation),
                            movements,
                            Map.of(STABLE, stake),
                            SpecialCurrencyAmount.ZERO,
                            Optional.empty());
            run.settle(settlement);
            var accepted = run.statistics();
            assertThrows(GameRejection.class, () -> run.settle(settlement));
            assertEquals(accepted, run.statistics());
            if (round == 1) {
                run.continueRound(key);
            }
        }
        var totals = run.statistics();
        assertEquals(
                BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.TWO), totals.investedCoin());
        assertEquals(BigInteger.ZERO, totals.netProfitCoin());
        assertEquals(2, totals.flatRounds());
        assertEquals(stake, run.snapshot().wallet());
    }
}
