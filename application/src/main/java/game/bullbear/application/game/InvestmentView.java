package game.bullbear.application.game;

import game.bullbear.application.news.NewsView;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameSnapshot;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.market.MarketSnapshot;
import game.bullbear.domain.stock.StockId;
import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** Player data exposed by the active session. Prepared candidates stay inside the owner. */
public final class InvestmentView {
    private static final BigInteger BASIS = BigInteger.valueOf(PortfolioPayout.BASIS_POINTS);

    private InvestmentView() {}

    static Risk risk(GameSnapshot game, Investment.Allocation allocation) {
        var stake = allocation.total();
        long largest =
                allocation.amounts().values().stream().mapToLong(CoinAmount::units).max().orElse(0);
        var principal = BigInteger.valueOf(stake.units());
        var largestScaled = BigInteger.valueOf(largest).multiply(BASIS);
        return new Risk(
                game.key(),
                stake,
                game.wallet().minus(stake),
                ratio(BigInteger.valueOf(stake.units()).multiply(BASIS), game.wallet().units()),
                ratio(largestScaled, stake.units()),
                allocation.amounts().size(),
                stake.units() == 0
                        ? Optional.empty()
                        : Optional.of(concentration(largestScaled, principal)),
                game.bank(),
                game.goal(),
                new CoinAmount(Math.max(0, game.goal().units() - game.bank().units())));
    }

    private static OptionalInt ratio(BigInteger numerator, long denominator) {
        return denominator == 0
                ? OptionalInt.empty()
                : OptionalInt.of(numerator.divide(BigInteger.valueOf(denominator)).intValueExact());
    }

    private static Concentration concentration(BigInteger largestScaled, BigInteger principal) {
        if (largestScaled.compareTo(principal.multiply(BigInteger.valueOf(7500))) > 0) {
            return Concentration.CONCENTRATED;
        }
        return largestScaled.compareTo(principal.multiply(BigInteger.valueOf(5000))) >= 0
                ? Concentration.MODERATE
                : Concentration.DISTRIBUTED;
    }

    public enum Concentration {
        DISTRIBUTED,
        MODERATE,
        CONCENTRATED
    }

    public record Risk(
            RoundKey key,
            CoinAmount invested,
            CoinAmount remainingWallet,
            OptionalInt walletUtilizationBps,
            OptionalInt largestAllocationBps,
            int selectedStocks,
            Optional<Concentration> concentration,
            CoinAmount bank,
            CoinAmount goal,
            CoinAmount goalGap) {
        public CoinAmount maximumPrincipalAtRisk() {
            return invested;
        }
    }

    public enum Outcome {
        WIN,
        LOSS,
        BREAK_EVEN
    }

    public record StockResult(
            StockId stock,
            MarketSnapshot.PriceMove move,
            CoinAmount invested,
            CoinAmount returned) {
        public long netProfit() {
            return returned.units() - invested.units();
        }
    }

    public record Result(
            RoundKey key,
            CoinAmount invested,
            CoinAmount returned,
            int settledReturnBps,
            CoinAmount walletBeforeLock,
            CoinAmount walletAfterSettlement,
            CoinAmount bank,
            CoinAmount goal,
            SpecialCurrencyAmount reward,
            SpecialCurrencyAmount specialAfterSettlement,
            List<StockResult> stocks,
            NewsView.AcceptedEdition observations,
            CoinAmount charmBonus) {
        public Result {
            stocks = List.copyOf(stocks);
        }

        public long netProfit() {
            return returned.units() - invested.units();
        }

        public Outcome outcome() {
            return switch (Long.signum(netProfit())) {
                case 1 -> Outcome.WIN;
                case -1 -> Outcome.LOSS;
                default -> Outcome.BREAK_EVEN;
            };
        }
    }

    public record Current(
            GameSnapshot game,
            MarketSnapshot market,
            Optional<NewsView> planningNews,
            NewsView.History newsHistory,
            Optional<Result> lastResult) {}
}
