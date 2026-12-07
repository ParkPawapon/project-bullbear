package game.bullbear.domain.economy;

import game.bullbear.domain.game.CoinAmount;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/** Immutable validated economy rules and canonical replay identity. */
public final class EconomyRules {
    public static final int BASIS_POINTS = 10_000;
    public static final int MAX_TIERS = 16;
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{0,63}");

    public record Tier(Optional<CoinAmount> upperLimit, int rateBps) {
        public Tier {
            Objects.requireNonNull(upperLimit);
            if (upperLimit.isPresent() && upperLimit.get().units() <= 0) {
                throw new IllegalArgumentException("Tier upper limit must be positive");
            }
            if (rateBps < 0 || rateBps > BASIS_POINTS) {
                throw new IllegalArgumentException(
                        "Tier rate must be between 0 and " + BASIS_POINTS + " bps");
            }
        }
    }

    public record EndlessGoalPolicy(int growthBps, CoinAmount minimumStep) {
        public EndlessGoalPolicy {
            if (growthBps < 0 || growthBps > BASIS_POINTS) {
                throw new IllegalArgumentException(
                        "Endless growth must be between 0 and " + BASIS_POINTS + " bps");
            }
            Objects.requireNonNull(minimumStep);
            if (minimumStep.units() <= 0) {
                throw new IllegalArgumentException("Endless minimum step must be positive");
            }
        }

        public CoinAmount nextGoal(CoinAmount currentGoal) {
            BigInteger current = BigInteger.valueOf(Objects.requireNonNull(currentGoal).units());
            BigInteger scaled =
                    current.multiply(BigInteger.valueOf((long) BASIS_POINTS + growthBps))
                            .divide(BigInteger.valueOf(BASIS_POINTS));
            BigInteger stepped = current.add(BigInteger.valueOf(minimumStep.units()));
            return new CoinAmount(scaled.max(stepped).longValueExact());
        }
    }

    private final String version;
    private final List<Tier> tiers;
    private final CoinAmount interestCap;
    private final CoinAmount minimumIncome;
    private final EndlessGoalPolicy endlessGoal;
    private final String fingerprint;

    public EconomyRules(
            String version,
            List<Tier> tiers,
            CoinAmount interestCap,
            CoinAmount minimumIncome,
            EndlessGoalPolicy endlessGoal) {
        if (!IDENTIFIER.matcher(Objects.requireNonNull(version)).matches()) {
            throw new IllegalArgumentException("Invalid economy version identifier");
        }
        this.version = version;
        this.tiers = validateTiers(tiers);
        this.interestCap = Objects.requireNonNull(interestCap);
        this.minimumIncome = Objects.requireNonNull(minimumIncome);
        if (minimumIncome.units() <= 0) {
            throw new IllegalArgumentException("Minimum income must be positive");
        }
        if (BigInteger.valueOf(interestCap.units())
                        .add(BigInteger.valueOf(minimumIncome.units()))
                        .compareTo(BigInteger.valueOf(Long.MAX_VALUE))
                > 0) {
            throw new IllegalArgumentException(
                    "Interest cap plus minimum income exceeds Coin range");
        }
        this.endlessGoal = Objects.requireNonNull(endlessGoal);
        this.fingerprint = calculateFingerprint();
    }

    private static List<Tier> validateTiers(List<Tier> input) {
        List<Tier> copy = List.copyOf(Objects.requireNonNull(input));
        if (copy.isEmpty() || copy.size() > MAX_TIERS) {
            throw new IllegalArgumentException("Tier count must be between 1 and " + MAX_TIERS);
        }
        long previousUpper = 0;
        int previousRate = -1;
        for (int index = 0; index < copy.size(); index++) {
            Tier tier = copy.get(index);
            boolean last = index == copy.size() - 1;
            if (last) {
                if (tier.upperLimit().isPresent()) {
                    throw new IllegalArgumentException("Final tier must be open-ended");
                }
            } else {
                CoinAmount upper =
                        tier.upperLimit()
                                .orElseThrow(
                                        () ->
                                                new IllegalArgumentException(
                                                        "Only the final tier may be open-ended"));
                if (upper.units() <= previousUpper) {
                    throw new IllegalArgumentException(
                            "Tier thresholds must be strictly increasing");
                }
                previousUpper = upper.units();
            }
            if (tier.rateBps() < previousRate) {
                throw new IllegalArgumentException("Progressive tier rates must be nondecreasing");
            }
            previousRate = tier.rateBps();
        }
        return copy;
    }

    public String version() {
        return version;
    }

    public List<Tier> tiers() {
        return tiers;
    }

    public CoinAmount interestCap() {
        return interestCap;
    }

    public CoinAmount minimumIncome() {
        return minimumIncome;
    }

    public EndlessGoalPolicy endlessGoal() {
        return endlessGoal;
    }

    public String fingerprint() {
        return fingerprint;
    }

    private String calculateFingerprint() {
        List<String> fields = new ArrayList<>();
        add(
                fields,
                "bullbear-economy-rules-v1",
                version,
                interestCap.units(),
                minimumIncome.units(),
                endlessGoal.growthBps(),
                endlessGoal.minimumStep().units(),
                tiers.size());
        for (Tier tier : tiers) {
            add(
                    fields,
                    tier.upperLimit().map(limit -> Long.toString(limit.units())).orElse("OPEN"),
                    tier.rateBps());
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String field : fields) {
                byte[] utf8 = field.getBytes(StandardCharsets.UTF_8);
                digest.update(Integer.toString(utf8.length).getBytes(StandardCharsets.US_ASCII));
                digest.update((byte) ':');
                digest.update(utf8);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("JDK is missing SHA-256", unavailable);
        }
    }

    private static void add(List<String> fields, Object... values) {
        for (Object value : values) {
            fields.add(value.toString());
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EconomyRules that
                && version.equals(that.version)
                && tiers.equals(that.tiers)
                && interestCap.equals(that.interestCap)
                && minimumIncome.equals(that.minimumIncome)
                && endlessGoal.equals(that.endlessGoal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(version, tiers, interestCap, minimumIncome, endlessGoal);
    }

    @Override
    public String toString() {
        return "EconomyRules[version="
                + version
                + ", tiers="
                + tiers.size()
                + ", interestCap="
                + interestCap.units()
                + ", minimumIncome="
                + minimumIncome.units()
                + "]";
    }
}
