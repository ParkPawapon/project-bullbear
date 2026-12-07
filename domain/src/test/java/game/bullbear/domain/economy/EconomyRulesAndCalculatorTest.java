package game.bullbear.domain.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.domain.economy.EconomyRules.EndlessGoalPolicy;
import game.bullbear.domain.economy.EconomyRules.Tier;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EconomyRulesAndCalculatorTest {
    private static final EconomyRules CANDIDATE = EconomyTuning.provisional();
    private static final EndlessGoalPolicy ENDLESS = new EndlessGoalPolicy(2_500, coin(100));

    @Test
    void validatesConfigurationBoundariesAndDefensiveCopies() {
        assertThrows(NullPointerException.class, () -> new Tier(null, 100));
        assertThrows(IllegalArgumentException.class, () -> new Tier(Optional.of(coin(0)), 100));
        assertThrows(IllegalArgumentException.class, () -> new Tier(Optional.empty(), -1));
        assertThrows(IllegalArgumentException.class, () -> new Tier(Optional.empty(), 10_001));
        assertThrows(IllegalArgumentException.class, () -> new EndlessGoalPolicy(-1, coin(1)));
        assertThrows(IllegalArgumentException.class, () -> new EndlessGoalPolicy(10_001, coin(1)));
        assertThrows(IllegalArgumentException.class, () -> new EndlessGoalPolicy(100, coin(0)));
        assertThrows(NullPointerException.class, () -> new EndlessGoalPolicy(100, null));

        var mutableTiers =
                new ArrayList<>(
                        List.of(
                                new Tier(Optional.of(coin(500)), 200),
                                new Tier(Optional.empty(), 300)));
        var rules = new EconomyRules("test-v1", mutableTiers, coin(300), coin(20), ENDLESS);
        mutableTiers.clear();
        assertEquals(2, rules.tiers().size());
        assertThrows(UnsupportedOperationException.class, () -> rules.tiers().clear());

        assertThrows(
                IllegalArgumentException.class,
                () -> new EconomyRules(" ", rules.tiers(), coin(300), coin(20), ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () -> new EconomyRules("v1", List.of(), coin(300), coin(20), ENDLESS));
        assertThrows(
                NullPointerException.class,
                () -> new EconomyRules("v1", null, coin(300), coin(20), ENDLESS));
        var withNull = new ArrayList<Tier>();
        withNull.add(null);
        assertThrows(
                NullPointerException.class,
                () -> new EconomyRules("v1", withNull, coin(300), coin(20), ENDLESS));

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EconomyRules(
                                "v1",
                                List.of(
                                        new Tier(Optional.of(coin(100)), 100),
                                        new Tier(Optional.of(coin(100)), 200),
                                        new Tier(Optional.empty(), 300)),
                                coin(300),
                                coin(20),
                                ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EconomyRules(
                                "v1",
                                List.of(
                                        new Tier(Optional.of(coin(200)), 100),
                                        new Tier(Optional.of(coin(100)), 200),
                                        new Tier(Optional.empty(), 300)),
                                coin(300),
                                coin(20),
                                ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EconomyRules(
                                "v1",
                                List.of(
                                        new Tier(Optional.empty(), 100),
                                        new Tier(Optional.empty(), 200)),
                                coin(300),
                                coin(20),
                                ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EconomyRules(
                                "v1",
                                List.of(new Tier(Optional.of(coin(100)), 100)),
                                coin(300),
                                coin(20),
                                ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EconomyRules(
                                "v1",
                                List.of(
                                        new Tier(Optional.of(coin(100)), 300),
                                        new Tier(Optional.empty(), 200)),
                                coin(300),
                                coin(20),
                                ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () -> new EconomyRules("v1", rules.tiers(), coin(300), coin(0), ENDLESS));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EconomyRules(
                                "v1", rules.tiers(), coin(Long.MAX_VALUE), coin(1), ENDLESS));

        var tooMany = new ArrayList<Tier>();
        for (int i = 1; i <= EconomyRules.MAX_TIERS; i++) {
            tooMany.add(new Tier(Optional.of(coin(i * 10L)), 100));
        }
        tooMany.add(new Tier(Optional.empty(), 100));
        assertThrows(
                IllegalArgumentException.class,
                () -> new EconomyRules("v1", tooMany, coin(300), coin(20), ENDLESS));
    }

    @Test
    void fingerprintIdentifiesPolicyChangesAndEqualsMatchesContent() {
        var copy =
                new EconomyRules(
                        CANDIDATE.version(),
                        CANDIDATE.tiers(),
                        CANDIDATE.interestCap(),
                        CANDIDATE.minimumIncome(),
                        CANDIDATE.endlessGoal());
        assertEquals(CANDIDATE, copy);
        assertEquals(CANDIDATE.hashCode(), copy.hashCode());
        assertEquals(CANDIDATE.fingerprint(), copy.fingerprint());

        var higherCap =
                new EconomyRules(
                        CANDIDATE.version(),
                        CANDIDATE.tiers(),
                        coin(301),
                        CANDIDATE.minimumIncome(),
                        CANDIDATE.endlessGoal());
        assertNotEquals(CANDIDATE, higherCap);
        assertNotEquals(CANDIDATE.fingerprint(), higherCap.fingerprint());

        var higherMin =
                new EconomyRules(
                        CANDIDATE.version(),
                        CANDIDATE.tiers(),
                        CANDIDATE.interestCap(),
                        coin(21),
                        CANDIDATE.endlessGoal());
        assertNotEquals(CANDIDATE.fingerprint(), higherMin.fingerprint());
        assertTrue(CANDIDATE.toString().contains("phase06-candidate-v1"));
    }

    @ParameterizedTest
    @CsvSource({
        "0,0,20,20,false",
        "1,0,20,20,false",
        "19,0,20,20,false",
        "49,0,20,20,false",
        "50,1,20,21,false",
        "51,1,20,21,false",
        "99,1,20,21,false",
        "100,2,20,22,false",
        "101,2,20,22,false",
        "250,5,20,25,false",
        "449,8,20,28,false",
        "499,9,20,29,false",
        "500,10,20,30,false",
        "501,10,20,30,false",
        "533,10,20,30,false",
        "534,11,20,31,false",
        "999,24,20,44,false",
        "1000,25,20,45,false",
        "1499,39,20,59,false",
        "1500,40,20,60,false",
        "1501,40,20,60,false",
        "1524,40,20,60,false",
        "1525,41,20,61,false",
        "1999,59,20,79,false",
        "2000,60,20,80,false",
        "2499,79,20,99,false",
        "2500,80,20,100,false",
        "2900,96,20,116,false",
        "2999,99,20,119,false",
        "3000,100,20,120,false",
        "3001,100,20,120,false",
        "3019,100,20,120,false",
        "3020,101,20,121,false",
        "3999,149,20,169,false",
        "4000,150,20,170,false",
        "4999,199,20,219,false",
        "5000,200,20,220,false",
        "5001,200,20,220,false",
        "5016,200,20,220,false",
        "5017,201,20,221,false",
        "5999,259,20,279,false",
        "6000,260,20,280,false",
        "6665,299,20,319,false",
        "6666,299,20,319,false",
        "6667,300,20,320,true",
        "6668,300,20,320,true",
        "7000,300,20,320,true",
        "10000,300,20,320,true",
        "1000000,300,20,320,true",
        "2147483647,300,20,320,true",
        "9223372036854775806,300,20,320,true",
        "9223372036854775807,300,20,320,true"
    })
    void candidateAppendixAFixturesMatchExactIntegerArithmetic(
            long bank,
            long expectedInterest,
            long expectedMinimum,
            long expectedTotal,
            boolean capped) {
        var credit = RoundCreditCalculator.calculateEligible(coin(bank), CANDIDATE);
        assertEquals(coin(expectedInterest), credit.interest());
        assertEquals(coin(expectedMinimum), credit.minimumIncome());
        assertEquals(coin(expectedTotal), credit.total());
        assertEquals(capped, credit.capped());
        assertFalse(credit.initialRoundExempt());
        assertEquals(oracleCandidate(bank), credit.interest().units());
        assertThrows(UnsupportedOperationException.class, () -> credit.tiers().clear());
    }

    @Test
    void initialRoundExemptionAppliesOnlyToAbsoluteRoundOne() {
        var runId = new RunId(1);
        var r1 =
                RoundCreditCalculator.calculateForRound(
                        new RoundKey(runId, 1, 1), coin(5000), CANDIDATE);
        assertTrue(r1.initialRoundExempt());
        assertEquals(CoinAmount.ZERO, r1.interest());
        assertEquals(CoinAmount.ZERO, r1.minimumIncome());
        assertEquals(CoinAmount.ZERO, r1.total());

        var r2 =
                RoundCreditCalculator.calculateForRound(
                        new RoundKey(runId, 1, 2), coin(5000), CANDIDATE);
        assertFalse(r2.initialRoundExempt());
        assertEquals(coin(200), r2.interest());
        assertEquals(coin(20), r2.minimumIncome());
        assertEquals(coin(220), r2.total());

        var s2r1 =
                RoundCreditCalculator.calculateForRound(
                        new RoundKey(runId, 2, 1), coin(5000), CANDIDATE);
        assertFalse(s2r1.initialRoundExempt());
        assertEquals(coin(220), s2r1.total());

        var s8r1 =
                RoundCreditCalculator.calculateForRound(
                        new RoundKey(runId, 8, 1), coin(0), CANDIDATE);
        assertFalse(s8r1.initialRoundExempt());
        assertEquals(coin(20), s8r1.total());
    }

    @Test
    void zeroCapAndZeroRatesStillGrantMinimumIncome() {
        var zeroCap =
                new EconomyRules("zero-cap", CANDIDATE.tiers(), CoinAmount.ZERO, coin(15), ENDLESS);
        var atZero = RoundCreditCalculator.calculateEligible(CoinAmount.ZERO, zeroCap);
        assertEquals(CoinAmount.ZERO, atZero.interest());
        assertEquals(coin(15), atZero.minimumIncome());
        assertFalse(atZero.capped());

        var atPositive = RoundCreditCalculator.calculateEligible(coin(500), zeroCap);
        assertEquals(CoinAmount.ZERO, atPositive.interest());
        assertEquals(coin(15), atPositive.total());
        assertTrue(atPositive.capped());

        var zeroRates =
                new EconomyRules(
                        "zero-rates",
                        List.of(new Tier(Optional.empty(), 0)),
                        coin(100),
                        coin(12),
                        ENDLESS);
        var fromRates = RoundCreditCalculator.calculateEligible(coin(1_000_000), zeroRates);
        assertEquals(CoinAmount.ZERO, fromRates.interest());
        assertEquals(coin(12), fromRates.total());
        assertFalse(fromRates.capped());
    }

    @Test
    void tenThousandBalancesMatchIndependentOracleAndAreMonotonic() {
        var random = new Random(60606L);
        long[] boundarySeeds = {
            0,
            1,
            49,
            50,
            51,
            499,
            500,
            501,
            533,
            534,
            1499,
            1500,
            1501,
            1525,
            2999,
            3000,
            3001,
            3020,
            4999,
            5000,
            5001,
            5017,
            6665,
            6666,
            6667,
            6668,
            Integer.MAX_VALUE,
            Long.MAX_VALUE - 1,
            Long.MAX_VALUE
        };
        for (long bank : boundarySeeds) {
            verifyCandidateAgainstOracle(bank);
        }
        for (int i = 0; i < 10_000; i++) {
            long bank =
                    i < 3_000
                            ? random.nextLong(0, 10_000)
                            : (i < 6_000
                                    ? random.nextLong(0, 1_000_000_000L)
                                    : random.nextLong(0, Long.MAX_VALUE));
            verifyCandidateAgainstOracle(bank);
        }
    }

    @Test
    void twoThousandRandomOrderedPoliciesMatchIndependentOracle() {
        var random = new Random(60607L);
        for (int i = 0; i < 2_000; i++) {
            int tierCount = 1 + random.nextInt(6);
            var tiers = new ArrayList<Tier>(tierCount);
            long upper = 0;
            int rate = 0;
            for (int t = 0; t < tierCount; t++) {
                rate = Math.min(10_000, rate + random.nextInt(500));
                if (t == tierCount - 1) {
                    tiers.add(new Tier(Optional.empty(), rate));
                } else {
                    upper += 1 + random.nextLong(5_000);
                    tiers.add(new Tier(Optional.of(coin(upper)), rate));
                }
            }
            long cap = random.nextLong(0, 10_000);
            long min = 1 + random.nextLong(500);
            var rules = new EconomyRules("rand-" + i, tiers, coin(cap), coin(min), ENDLESS);
            long bank =
                    i % 5 == 0 ? Long.MAX_VALUE : random.nextLong(0, Math.max(20_000L, upper * 2));
            var actual = RoundCreditCalculator.calculateEligible(coin(bank), rules);
            long expectedInterest = oracleGeneral(bank, rules);
            assertEquals(expectedInterest, actual.interest().units(), "policy " + i);
            assertEquals(min, actual.minimumIncome().units(), "min " + i);
            assertEquals(expectedInterest + min, actual.total().units(), "total " + i);
            assertTrue(actual.interest().units() <= cap, "cap " + i);
            if (bank < Long.MAX_VALUE) {
                var next = RoundCreditCalculator.calculateEligible(coin(bank + 1), rules);
                assertTrue(
                        next.interest().compareTo(actual.interest()) >= 0,
                        "monotonicity at policy " + i);
            }
        }
    }

    @Test
    void endlessGoalPolicyEnforcesStrictIncreaseAndGuardsOverflow() {
        assertEquals(coin(125), ENDLESS.nextGoal(coin(25)));
        assertEquals(coin(1250), ENDLESS.nextGoal(coin(1000)));
        var stepOnly = new EndlessGoalPolicy(0, coin(100));
        assertEquals(coin(Long.MAX_VALUE), stepOnly.nextGoal(coin(Long.MAX_VALUE - 100)));
        assertThrows(ArithmeticException.class, () -> stepOnly.nextGoal(coin(Long.MAX_VALUE)));
        assertThrows(ArithmeticException.class, () -> ENDLESS.nextGoal(coin(Long.MAX_VALUE - 100)));
        assertThrows(ArithmeticException.class, () -> ENDLESS.nextGoal(coin(Long.MAX_VALUE)));
        assertThrows(
                ArithmeticException.class,
                () ->
                        new EndlessGoalPolicy(10_000, coin(1))
                                .nextGoal(coin(Long.MAX_VALUE / 2 + 1)));
    }

    private static void verifyCandidateAgainstOracle(long bank) {
        var current = RoundCreditCalculator.calculateEligible(coin(bank), CANDIDATE);
        long oracle = oracleCandidate(bank);
        assertEquals(oracle, current.interest().units(), "bank=" + bank);
        assertEquals(20L, current.minimumIncome().units(), "bank=" + bank);
        assertEquals(oracle + 20L, current.total().units(), "bank=" + bank);
        assertTrue(current.interest().units() >= 0 && current.interest().units() <= 300L);
        if (bank < Long.MAX_VALUE) {
            var next = RoundCreditCalculator.calculateEligible(coin(bank + 1), CANDIDATE);
            assertTrue(next.interest().compareTo(current.interest()) >= 0, "bank=" + bank);
        }
    }

    private static long oracleCandidate(long bank) {
        BigInteger b = BigInteger.valueOf(bank);
        BigInteger b1 = b.min(BigInteger.valueOf(500));
        BigInteger b2 =
                b.subtract(BigInteger.valueOf(500))
                        .max(BigInteger.ZERO)
                        .min(BigInteger.valueOf(1000));
        BigInteger b3 =
                b.subtract(BigInteger.valueOf(1500))
                        .max(BigInteger.ZERO)
                        .min(BigInteger.valueOf(1500));
        BigInteger b4 =
                b.subtract(BigInteger.valueOf(3000))
                        .max(BigInteger.ZERO)
                        .min(BigInteger.valueOf(2000));
        BigInteger b5 = b.subtract(BigInteger.valueOf(5000)).max(BigInteger.ZERO);
        BigInteger numerator =
                b1.multiply(BigInteger.valueOf(200))
                        .add(b2.multiply(BigInteger.valueOf(300)))
                        .add(b3.multiply(BigInteger.valueOf(400)))
                        .add(b4.multiply(BigInteger.valueOf(500)))
                        .add(b5.multiply(BigInteger.valueOf(600)));
        return numerator
                .divide(BigInteger.valueOf(10_000))
                .min(BigInteger.valueOf(300))
                .longValueExact();
    }

    private static long oracleGeneral(long bank, EconomyRules rules) {
        BigInteger remaining = BigInteger.valueOf(bank);
        BigInteger prev = BigInteger.ZERO;
        BigInteger numerator = BigInteger.ZERO;
        for (Tier tier : rules.tiers()) {
            BigInteger width =
                    tier.upperLimit().isPresent()
                            ? BigInteger.valueOf(tier.upperLimit().get().units()).subtract(prev)
                            : remaining;
            BigInteger slice = remaining.min(width).max(BigInteger.ZERO);
            numerator = numerator.add(slice.multiply(BigInteger.valueOf(tier.rateBps())));
            remaining = remaining.subtract(slice);
            if (tier.upperLimit().isPresent()) {
                prev = BigInteger.valueOf(tier.upperLimit().get().units());
            }
        }
        return numerator
                .divide(BigInteger.valueOf(10_000))
                .min(BigInteger.valueOf(rules.interestCap().units()))
                .longValueExact();
    }

    private static CoinAmount coin(long units) {
        return new CoinAmount(units);
    }
}
