package game.bullbear.application.game;

import static game.bullbear.application.game.ActiveInvestmentTest.ACCESS;
import static game.bullbear.application.game.ActiveInvestmentTest.MARKET;
import static game.bullbear.application.game.ActiveInvestmentTest.REWARDS;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.stock.StockId.GROWTH;
import static game.bullbear.domain.stock.StockId.STABLE;
import static game.bullbear.domain.stock.StockId.VOLATILE;

import game.bullbear.application.news.NewsView;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

/** Explicit headless diagnostics using synthetic run rules and the actual Phase 03–05 engines. */
public final class InvestmentExperiment {
    private static final int SEEDS = 500;
    private static final int ROUNDS = RoundKey.CAMPAIGN_STAGES * RoundKey.ROUNDS_PER_STAGE;
    private static final int CASES = SEEDS * ROUNDS;
    private static final int WARMUP = 1000;
    private static final long BUDGET = 1000;
    private static final StockId[] STOCKS = StockId.values();

    private enum Strategy {
        DEFENSIVE,
        SPECULATIVE,
        EQUAL,
        MIXED,
        VISIBLE_SIGNAL,
        ONE_COIN,
        HALF_WALLET,
        FULL_WALLET
    }

    private InvestmentExperiment() {}

    public static void main(String[] args) throws java.security.NoSuchAlgorithmException {
        boolean timing = Arrays.equals(args, new String[] {"--benchmark"});
        if (args.length > 0 && !timing) {
            throw new IllegalArgumentException("Expected no arguments or --benchmark");
        }
        var checksum = MessageDigest.getInstance("SHA-256");
        var metrics = new EnumMap<Strategy, Metrics>(Strategy.class);
        for (var strategy : Strategy.values()) {
            metrics.put(strategy, new Metrics());
        }
        var confirmTime = new long[CASES - WARMUP];
        var payoutTime = new long[CASES - WARMUP];
        long maxWallet = 0;
        long maxIndex = 0;
        int sample = 0;
        int maxMarketHistory = 0;
        int maxNewsHistory = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            var session = ActiveInvestmentTest.configured(seed, 100_000, 0, ACCESS, MARKET, true);
            var key = ActiveInvestmentTest.open(session);
            for (int ordinal = 1; ordinal <= ROUNDS; ordinal++) {
                var before = session.current(EN);
                long wallet = before.game().wallet().units();
                var news = before.planningNews().orElseThrow();
                var equal = allocation(Strategy.EQUAL, news, wallet);
                long start = timing ? System.nanoTime() : 0;
                var result = session.confirmInvestment(key, equal);
                if (timing && sample >= WARMUP) {
                    confirmTime[sample - WARMUP] = System.nanoTime() - start;
                }
                var after = session.current(EN);
                var returns = new EnumMap<StockId, Integer>(StockId.class);
                for (var leg : result.stocks()) {
                    returns.put(leg.stock(), leg.move().returnBps());
                    maxIndex = Math.max(maxIndex, leg.move().afterTicks());
                }
                require(
                        after.market().sequence() == ordinal
                                && after.game().shop().revision() == ordinal,
                        seed,
                        ordinal,
                        "market/shop sequence");
                require(
                        after.game().phase() == GamePhase.POST_RESULT
                                && after.game().commitment().isEmpty()
                                && after.game().bank().equals(before.game().bank())
                                && after.game().wallet().units() == wallet + result.netProfit()
                                && after.game()
                                        .special()
                                        .equals(before.game().special().plus(result.reward())),
                        seed,
                        ordinal,
                        "financial conservation");
                require(
                        after.newsHistory().editions().getLast().equals(result.observations())
                                && result.observations().observations().stream()
                                        .allMatch(
                                                o -> ACCESS.contains(o.article().claim().source())),
                        seed,
                        ordinal,
                        "authorized news");
                maxWallet = Math.max(maxWallet, after.game().wallet().units());
                maxMarketHistory = Math.max(maxMarketHistory, after.market().history().size());
                maxNewsHistory = Math.max(maxNewsHistory, after.newsHistory().editions().size());
                update(
                        checksum,
                        seed
                                + ":"
                                + ordinal
                                + ":"
                                + after.game().wallet().units()
                                + ":"
                                + after.game().bank().units()
                                + ":"
                                + after.game().special().units()
                                + ":"
                                + after.game().shop().slots());
                for (var leg : result.stocks()) {
                    update(checksum, leg.toString());
                }
                for (var observation : result.observations().observations()) {
                    update(
                            checksum,
                            observation.article().claim().id().value()
                                    + ":"
                                    + observation.authentic());
                }
                for (var strategy : Strategy.values()) {
                    var stake =
                            strategy == Strategy.EQUAL ? equal : allocation(strategy, news, wallet);
                    start = timing ? System.nanoTime() : 0;
                    var payout = PortfolioPayout.calculate(stake, returns, REWARDS);
                    if (timing && strategy == Strategy.EQUAL && sample >= WARMUP) {
                        payoutTime[sample - WARMUP] = System.nanoTime() - start;
                    }
                    metrics.get(strategy).add(stake, returns, payout, sample, seed, ordinal);
                    if (strategy == Strategy.EQUAL) {
                        require(
                                result.returned().equals(payout.totalReturned()),
                                seed,
                                ordinal,
                                "active payout");
                    }
                }
                sample++;
                if (key.round() == RoundKey.ROUNDS_PER_STAGE) {
                    // Fixed test goals and trusted test entry inputs are independent of outcomes.
                    session.deposit(key, new CoinAmount(25));
                    var next = session.closeCampaignStage(key);
                    if (ordinal == ROUNDS) {
                        require(
                                next.phase() == GamePhase.VICTORY,
                                seed,
                                ordinal,
                                "campaign closure");
                        continue;
                    }
                    key = next.key();
                } else {
                    key = session.continueRound(key).key();
                }
                session.enterRound(key, CoinAmount.ZERO, CoinAmount.ZERO);
            }
        }
        System.out.printf(
                Locale.ROOT,
                "seeds=0..%d rounds=%d oracleCases=%d rejected=0 overflow=0 violations=0%n",
                SEEDS - 1,
                sample,
                sample * Strategy.values().length);
        System.out.println("market=" + MARKET.fingerprint());
        System.out.println("news=" + NewsTuning.provisional().fingerprint());
        System.out.printf(
                Locale.ROOT,
                "maxWallet=%d maxIndexTicks=%d marketHistory=%d newsHistory=%d%n",
                maxWallet,
                maxIndex,
                maxMarketHistory,
                maxNewsHistory);
        metrics.forEach(InvestmentExperiment::report);
        System.out.println("replaySha256=" + HexFormat.of().formatHex(checksum.digest()));
        if (timing) {
            System.out.printf(Locale.ROOT, "warmup=%d measured=%d%n", WARMUP, confirmTime.length);
            latency("confirm", confirmTime);
            latency("payout", payoutTime);
        }
    }

    private static Investment.Allocation allocation(Strategy strategy, NewsView news, long wallet) {
        long stake =
                switch (strategy) {
                    case ONE_COIN -> 1;
                    case HALF_WALLET -> wallet / 2;
                    case FULL_WALLET -> wallet;
                    default -> BUDGET;
                };
        return switch (strategy) {
            case DEFENSIVE, ONE_COIN, HALF_WALLET, FULL_WALLET ->
                    ActiveInvestmentTest.allocation(Map.of(STABLE, stake));
            case SPECULATIVE -> ActiveInvestmentTest.allocation(Map.of(VOLATILE, stake));
            case MIXED ->
                    ActiveInvestmentTest.allocation(Map.of(STABLE, stake / 2, GROWTH, stake / 2));
            case VISIBLE_SIGNAL -> {
                var stock =
                        news.articles().stream()
                                .filter(
                                        a ->
                                                a.claim().polarity()
                                                        == game.bullbear.domain.game.NewsClaim
                                                                .Polarity.POSITIVE)
                                .map(a -> a.claim().stock())
                                .findFirst()
                                .orElse(STABLE);
                yield ActiveInvestmentTest.allocation(Map.of(stock, stake));
            }
            case EQUAL -> {
                var equal = new EnumMap<StockId, Long>(StockId.class);
                for (var stock : STOCKS) {
                    equal.put(stock, stake / STOCKS.length);
                }
                yield ActiveInvestmentTest.allocation(equal);
            }
        };
    }

    private static void update(MessageDigest digest, String line) {
        digest.update(line.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');
    }

    private static void require(boolean valid, int seed, int round, String issue) {
        if (!valid) {
            throw new AssertionError(issue + " at seed " + seed + " round " + round);
        }
    }

    private static long percentile(long[] sorted, int percentile) {
        return sorted[(sorted.length * percentile + 99) / 100 - 1];
    }

    private static void latency(String label, long[] times) {
        Arrays.sort(times);
        System.out.printf(
                Locale.ROOT,
                "%s ns p50=%d p95=%d p99=%d max=%d%n",
                label,
                percentile(times, 50),
                percentile(times, 95),
                percentile(times, 99),
                times[times.length - 1]);
    }

    private static void report(Strategy strategy, Metrics stats) {
        Arrays.sort(stats.net);
        System.out.printf(
                Locale.ROOT,
                "%s gain=%d zero=%d loss=%d min=%d p5=%d p50=%d p95=%d max=%d mean=%.3f payout=%d meanBps=%.3f reward=%d cap=%d stake=%d rawProfit=%s roundingDrift=%s roundedUpLegs=%d tiedRemainders=%d positiveLegNetLoss=%d rawGainSettledZero=%d rawLossSettledZero=%d%n",
                strategy,
                stats.wins,
                CASES - stats.wins - stats.losses,
                stats.losses,
                stats.net[0],
                percentile(stats.net, 5),
                percentile(stats.net, 50),
                percentile(stats.net, 95),
                stats.net[CASES - 1],
                stats.sum / (double) CASES,
                stats.payout,
                stats.bps / (double) CASES,
                stats.reward,
                stats.capHits,
                stats.stake,
                stats.rawProfit.toPlainString(),
                BigDecimal.valueOf(stats.sum).subtract(stats.rawProfit).toPlainString(),
                stats.roundedUpLegs,
                stats.tiedRemainders,
                stats.positiveLegNetLoss,
                stats.rawGainSettledZero,
                stats.rawLossSettledZero);
    }

    private static final class Metrics {
        final long[] net = new long[CASES];
        BigDecimal rawProfit = BigDecimal.ZERO;
        long sum, payout, bps, reward, stake;
        int wins,
                losses,
                capHits,
                roundedUpLegs,
                tiedRemainders,
                positiveLegNetLoss,
                rawGainSettledZero,
                rawLossSettledZero;

        void add(
                Investment.Allocation allocation,
                Map<StockId, Integer> returns,
                PortfolioPayout.Result result,
                int sample,
                int seed,
                int ordinal) {
            BigDecimal exact = BigDecimal.ZERO;
            long total = 0;
            boolean positiveLeg = false;
            var remainders = new java.util.HashSet<BigDecimal>();
            for (var entry : allocation.amounts().entrySet()) {
                BigDecimal rate = BigDecimal.valueOf(returns.get(entry.getKey()), 4);
                BigDecimal leg =
                        BigDecimal.valueOf(entry.getValue().units())
                                .multiply(BigDecimal.ONE.add(rate));
                long paid = result.returned().get(entry.getKey()).units();
                var fraction = leg.remainder(BigDecimal.ONE);
                if (fraction.signum() != 0 && !remainders.add(fraction.stripTrailingZeros())) {
                    tiedRemainders++;
                }
                if (BigDecimal.valueOf(paid).compareTo(leg) > 0) {
                    roundedUpLegs++;
                }
                exact = exact.add(leg);
                total += paid;
                positiveLeg |= paid > entry.getValue().units();
                require(
                        BigDecimal.valueOf(paid).subtract(leg).abs().compareTo(BigDecimal.ONE) < 0,
                        seed,
                        ordinal,
                        "leg rounding");
            }
            long profit = result.netProfit();
            require(
                    total == exact.setScale(0, RoundingMode.HALF_UP).longValueExact()
                            && total == result.totalReturned().units()
                            && result.reward().equals(REWARDS.award(profit)),
                    seed,
                    ordinal,
                    "decimal oracle");
            net[sample] = profit;
            sum += profit;
            payout += total;
            bps += result.settledReturnBps();
            stake += result.stake().units();
            var raw = exact.subtract(BigDecimal.valueOf(result.stake().units()));
            rawProfit = rawProfit.add(raw);
            reward += result.reward().units();
            wins += profit > 0 ? 1 : 0;
            losses += profit < 0 ? 1 : 0;
            capHits += result.reward().units() == REWARDS.maximumAward() ? 1 : 0;
            positiveLegNetLoss += positiveLeg && profit < 0 ? 1 : 0;
            rawGainSettledZero += profit == 0 && raw.signum() > 0 ? 1 : 0;
            rawLossSettledZero += profit == 0 && raw.signum() < 0 ? 1 : 0;
        }
    }
}
