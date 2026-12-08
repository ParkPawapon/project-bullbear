package game.bullbear.domain.game;

import java.math.BigInteger;

/** Exact cumulative totals over accepted commands. Amounts are in their smallest game units. */
public record RunStatistics(
        long acceptedRounds,
        long profitableRounds,
        long losingRounds,
        BigInteger investedCoin,
        BigInteger netProfitCoin,
        BigInteger interestCoin,
        BigInteger minimumIncomeCoin,
        BigInteger earnedSpecial,
        BigInteger spentSpecial) {

    static final RunStatistics EMPTY =
            new RunStatistics(
                    0,
                    0,
                    0,
                    BigInteger.ZERO,
                    BigInteger.ZERO,
                    BigInteger.ZERO,
                    BigInteger.ZERO,
                    BigInteger.ZERO,
                    BigInteger.ZERO);

    public long flatRounds() {
        return acceptedRounds - profitableRounds - losingRounds;
    }

    public BigInteger roundCreditCoin() {
        return interestCoin.add(minimumIncomeCoin);
    }

    RunStatistics enter(RoundEntry entry) {
        return new RunStatistics(
                acceptedRounds,
                profitableRounds,
                losingRounds,
                investedCoin,
                netProfitCoin,
                interestCoin.add(BigInteger.valueOf(entry.interest().units())),
                minimumIncomeCoin.add(BigInteger.valueOf(entry.minimumIncome().units())),
                earnedSpecial,
                spentSpecial);
    }

    RunStatistics settle(GameSnapshot.Result result) {
        long profit = result.profitOrLoss();
        return new RunStatistics(
                acceptedRounds + 1,
                profitableRounds + (profit > 0 ? 1 : 0),
                losingRounds + (profit < 0 ? 1 : 0),
                investedCoin.add(
                        BigInteger.valueOf(result.investment().allocation().total().units())),
                netProfitCoin.add(BigInteger.valueOf(profit)),
                interestCoin,
                minimumIncomeCoin,
                earnedSpecial.add(BigInteger.valueOf(result.reward().units())),
                spentSpecial);
    }

    RunStatistics purchase(long price) {
        return new RunStatistics(
                acceptedRounds,
                profitableRounds,
                losingRounds,
                investedCoin,
                netProfitCoin,
                interestCoin,
                minimumIncomeCoin,
                earnedSpecial,
                spentSpecial.add(BigInteger.valueOf(price)));
    }
}
