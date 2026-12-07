package game.bullbear.domain.economy;

import game.bullbear.domain.economy.EconomyRules.EndlessGoalPolicy;
import game.bullbear.domain.economy.EconomyRules.Tier;
import game.bullbear.domain.game.CoinAmount;
import java.util.List;
import java.util.Optional;

/** Provisional candidate economy parameters for Phase 06 verification and experiments. */
public final class EconomyTuning {
    private static final EconomyRules PROVISIONAL =
            new EconomyRules(
                    "phase06-candidate-v1",
                    List.of(
                            new Tier(Optional.of(new CoinAmount(500)), 200),
                            new Tier(Optional.of(new CoinAmount(1_500)), 300),
                            new Tier(Optional.of(new CoinAmount(3_000)), 400),
                            new Tier(Optional.of(new CoinAmount(5_000)), 500),
                            new Tier(Optional.empty(), 600)),
                    new CoinAmount(300),
                    new CoinAmount(20),
                    new EndlessGoalPolicy(2_500, new CoinAmount(100)));

    private EconomyTuning() {}

    public static EconomyRules provisional() {
        return PROVISIONAL;
    }
}
