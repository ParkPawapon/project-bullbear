package game.bullbear.domain.economy;

import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.RoundKey;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Pure exact integer calculator for progressive bank interest and round-entry income. */
public final class RoundCreditCalculator {
    private static final BigInteger BASIS = BigInteger.valueOf(EconomyRules.BASIS_POINTS);

    public record TierBreakdown(
            CoinAmount lowerBound,
            Optional<CoinAmount> upperBound,
            int rateBps,
            CoinAmount applicableBank) {
        public TierBreakdown {
            Objects.requireNonNull(lowerBound);
            Objects.requireNonNull(upperBound);
            Objects.requireNonNull(applicableBank);
        }
    }

    public record Credit(
            CoinAmount interest,
            CoinAmount minimumIncome,
            CoinAmount total,
            boolean capped,
            boolean initialRoundExempt,
            List<TierBreakdown> tiers) {
        public Credit {
            Objects.requireNonNull(interest);
            Objects.requireNonNull(minimumIncome);
            Objects.requireNonNull(total);
            tiers = List.copyOf(tiers);
            if (!total.equals(interest.plus(minimumIncome))) {
                throw new IllegalArgumentException(
                        "Total credit must equal interest plus minimum income");
            }
        }

        public static Credit initialRound() {
            return new Credit(
                    CoinAmount.ZERO, CoinAmount.ZERO, CoinAmount.ZERO, false, true, List.of());
        }
    }

    private RoundCreditCalculator() {}

    public static Credit calculateForRound(RoundKey key, CoinAmount bank, EconomyRules rules) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(bank);
        Objects.requireNonNull(rules);
        if (key.ordinal() == 1) {
            return Credit.initialRound();
        }
        return calculateEligible(bank, rules);
    }

    public static Credit calculateEligible(CoinAmount bank, EconomyRules rules) {
        Objects.requireNonNull(bank);
        Objects.requireNonNull(rules);
        BigInteger bankUnits = BigInteger.valueOf(bank.units());
        BigInteger previousUpper = BigInteger.ZERO;
        BigInteger numerator = BigInteger.ZERO;
        List<TierBreakdown> breakdown = new ArrayList<>(rules.tiers().size());
        for (EconomyRules.Tier tier : rules.tiers()) {
            BigInteger portion;
            if (tier.upperLimit().isPresent()) {
                BigInteger upper = BigInteger.valueOf(tier.upperLimit().get().units());
                portion = bankUnits.min(upper).subtract(previousUpper).max(BigInteger.ZERO);
                breakdown.add(
                        new TierBreakdown(
                                new CoinAmount(previousUpper.longValueExact()),
                                tier.upperLimit(),
                                tier.rateBps(),
                                new CoinAmount(portion.longValueExact())));
                previousUpper = upper;
            } else {
                portion = bankUnits.subtract(previousUpper).max(BigInteger.ZERO);
                breakdown.add(
                        new TierBreakdown(
                                new CoinAmount(previousUpper.longValueExact()),
                                Optional.empty(),
                                tier.rateBps(),
                                new CoinAmount(portion.longValueExact())));
            }
            numerator = numerator.add(portion.multiply(BigInteger.valueOf(tier.rateBps())));
        }
        BigInteger rawInterest = numerator.divide(BASIS);
        BigInteger capUnits = BigInteger.valueOf(rules.interestCap().units());
        boolean capped =
                capUnits.signum() == 0
                        ? rawInterest.signum() > 0
                        : rawInterest.compareTo(capUnits) >= 0;
        CoinAmount interest = new CoinAmount(rawInterest.min(capUnits).longValueExact());
        CoinAmount minimum = rules.minimumIncome();
        CoinAmount total = interest.plus(minimum);
        return new Credit(interest, minimum, total, capped, false, breakdown);
    }
}
