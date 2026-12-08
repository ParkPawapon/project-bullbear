package game.bullbear.domain.game;

import game.bullbear.domain.news.NewsSourceId;
import java.util.List;
import java.util.Set;

/** Normal campaign starting state. These values are held fixed for a run. */
public final class CampaignTuning {
    private static final GameRules NORMAL =
            new GameRules(
                    List.of(150L, 350L, 600L, 900L, 1_250L, 1_700L, 2_300L).stream()
                            .map(CoinAmount::new)
                            .toList(),
                    new CoinAmount(1_000),
                    SpecialCurrencyAmount.ZERO,
                    Set.of(NewsSourceId.A, NewsSourceId.B, NewsSourceId.C),
                    4,
                    3);

    private CampaignTuning() {}

    public static GameRules normal() {
        return NORMAL;
    }
}
