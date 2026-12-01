package game.bullbear.application.news;

import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.news.NewsSourceId;
import java.util.Set;
import java.util.stream.IntStream;

public final class NewsTestFixtures {
    public static final RunId RUN = new RunId(1);

    private NewsTestFixtures() {}

    public static RoundKey key(int ordinal) {
        int perStage = RoundKey.ROUNDS_PER_STAGE;
        return new RoundKey(RUN, (ordinal - 1) / perStage + 1, (ordinal - 1) % perStage + 1);
    }

    public static GameRules gameRules(Set<NewsSourceId> sources) {
        var goals =
                IntStream.rangeClosed(1, RoundKey.CAMPAIGN_STAGES)
                        .mapToObj(CoinAmount::new)
                        .toList();
        return new GameRules(goals, new CoinAmount(100), SpecialCurrencyAmount.ZERO, sources, 2, 2);
    }
}
