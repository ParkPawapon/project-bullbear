package game.bullbear.application.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.bullbear.domain.economy.EconomyTuning;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.NewsTuning;
import java.util.List;
import org.junit.jupiter.api.Test;

class EconomyExperimentTest {
    @Test
    void pairedTenStrategySliceIsDeterministicAndConservesAccounting() {
        var profile =
                new EconomyExperiment.Profile(
                        "TEST_SLICE",
                        1_000L,
                        List.of(
                                new CoinAmount(200),
                                new CoinAmount(500),
                                new CoinAmount(1_000),
                                new CoinAmount(1_800),
                                new CoinAmount(3_000),
                                new CoinAmount(4_500),
                                new CoinAmount(6_500)));
        var first =
                EconomyExperiment.runSuite(
                        profile,
                        "TEST_CAL",
                        0,
                        5,
                        MarketTuning.provisional(),
                        NewsTuning.provisional(),
                        PortfolioPayout.RewardPolicy.provisional(),
                        EconomyTuning.provisional());
        var second =
                EconomyExperiment.runSuite(
                        profile,
                        "TEST_CAL",
                        0,
                        5,
                        MarketTuning.provisional(),
                        NewsTuning.provisional(),
                        PortfolioPayout.RewardPolicy.provisional(),
                        EconomyTuning.provisional());
        assertEquals(0L, first.violations());
        assertEquals(first.replaySha256(), second.replaySha256());
        assertEquals(10, first.strategies().size());
        // S01_NO_DEPOSIT cannot pass positive bank goals.
        assertEquals(0, first.strategies().getFirst().wins());
        for (var report : first.strategies()) {
            assertEquals(0, report.censored());
            assertEquals(0, report.planningDeadEndCount());
        }
    }
}
