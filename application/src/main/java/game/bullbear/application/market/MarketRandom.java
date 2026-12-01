package game.bullbear.application.market;

import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.market.MarketDraws;
import game.bullbear.domain.market.MarketRules;

/** Draw addresses are independent of invocation order, player actions and run identity. */
public final class MarketRandom implements MarketDraws {
    private final AddressedRandom random;

    public MarketRandom(long rootSeed, MarketRules rules) {
        random = new AddressedRandom("bullbear-market-rng-v1", rootSeed, rules.fingerprint());
    }

    @Override
    public int draw(long ordinal, Channel channel, String subject, int drawIndex, int bound) {
        return random.draw(ordinal, channel, subject, drawIndex, bound);
    }
}
