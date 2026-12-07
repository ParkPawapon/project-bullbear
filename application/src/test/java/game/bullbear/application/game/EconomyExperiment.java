package game.bullbear.application.game;

import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.stock.StockId.FOLLOWER;
import static game.bullbear.domain.stock.StockId.GROWTH;
import static game.bullbear.domain.stock.StockId.STABLE;
import static game.bullbear.domain.stock.StockId.VOLATILE;
import static game.bullbear.domain.stock.StockId.WILDCARD;

import game.bullbear.application.news.NewsView;
import game.bullbear.domain.economy.EconomyRules;
import game.bullbear.domain.economy.EconomyTuning;
import game.bullbear.domain.economy.RoundCreditCalculator;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameCatalog;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsSourceId;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Reproducible headless balance and strategy runner using only public GameSession commands and
 * public read projections. Zero hidden news or future market truth is accessed.
 */
public final class EconomyExperiment {
    private static final int CALIBRATION_START = 0;
    private static final int VALIDATION_START = 10_000;
    private static final int DEFAULT_SEEDS = 500;
    private static final long INITIAL_WALLET = 1_000L;
    private static final Set<NewsSourceId> INITIAL_SOURCES =
            Set.of(NewsSourceId.A, NewsSourceId.B, NewsSourceId.C);
    private static final List<CoinAmount> PLAYABLE_NO_CHARM_GOALS =
            List.of(
                    new CoinAmount(150),
                    new CoinAmount(350),
                    new CoinAmount(600),
                    new CoinAmount(900),
                    new CoinAmount(1_250),
                    new CoinAmount(1_650),
                    new CoinAmount(2_100));
    private static final List<CoinAmount> MODERATE_GOALS =
            List.of(
                    new CoinAmount(200),
                    new CoinAmount(500),
                    new CoinAmount(1_000),
                    new CoinAmount(1_800),
                    new CoinAmount(3_000),
                    new CoinAmount(4_500),
                    new CoinAmount(6_500));
    private static final List<CoinAmount> CANDIDATE_HIGH_GOALS =
            List.of(
                    new CoinAmount(500),
                    new CoinAmount(1_250),
                    new CoinAmount(2_500),
                    new CoinAmount(4_500),
                    new CoinAmount(7_500),
                    new CoinAmount(12_000),
                    new CoinAmount(18_000));

    enum Strategy {
        S01_NO_DEPOSIT,
        S02_DEPOSIT_FIRST,
        S03_CONSERVATIVE,
        S04_BALANCED,
        S05_AGGRESSIVE,
        S06_NEWS_DRIVEN,
        S07_BANKER,
        S08_RANDOM_BASELINE,
        S09_TINY_STAKE,
        S10_FINAL_ROUND_GOAL
    }

    record Profile(String name, long startingWallet, List<CoinAmount> goals) {}

    record StrategyReport(
            Strategy strategy,
            int runs,
            int wins,
            int losses,
            int censored,
            int[] stageReach,
            int[] stageClear,
            int[] terminalStageHistogram,
            double meanFinalBank,
            long medianFinalBank,
            long p95FinalBank,
            long maxFinalBank,
            double meanFailureGoalGap,
            long medianFailureGoalGap,
            double meanOpeningWallet,
            int zeroWalletPostResultCount,
            int zeroWalletRecoveryCount,
            int planningDeadEndCount,
            double meanInterest,
            long medianInterest,
            long p95Interest,
            int capHits,
            long totalInterest,
            long totalFixedIncome,
            long totalMinted,
            long totalNetMarketPnl,
            long totalDeposited,
            long totalSpecialRewards,
            int tinyStakeCount,
            int tinyStakeWinCount,
            int tinyStakeRewardCount,
            long preFinalDeposits,
            long finalWindowDeposits,
            double meanInvestedFractionPct,
            double creditDependencyPct) {}

    record SuiteResult(
            String profileName,
            String setName,
            int seedStart,
            int seedCount,
            String marketFingerprint,
            String newsFingerprint,
            String economyFingerprint,
            List<StrategyReport> strategies,
            long violations,
            String replaySha256) {}

    private EconomyExperiment() {}

    public static void main(String[] args) {
        boolean benchmark = Arrays.equals(args, new String[] {"--benchmark"});
        if (args.length > 0 && !benchmark) {
            throw new IllegalArgumentException("Expected no arguments or --benchmark");
        }
        long startNs = benchmark ? System.nanoTime() : 0L;
        MarketRules market = MarketTuning.provisional();
        NewsRules news = NewsTuning.provisional();
        PortfolioPayout.RewardPolicy rewards = PortfolioPayout.RewardPolicy.provisional();
        EconomyRules economy = EconomyTuning.provisional();

        var profiles =
                List.of(
                        new Profile("PLAYABLE_NO_CHARM", INITIAL_WALLET, PLAYABLE_NO_CHARM_GOALS),
                        new Profile("MODERATE_CAMPAIGN", INITIAL_WALLET, MODERATE_GOALS),
                        new Profile("CANDIDATE_HIGH", INITIAL_WALLET, CANDIDATE_HIGH_GOALS));
        var masterDigest = sha256();
        for (Profile profile : profiles) {
            SuiteResult cal =
                    runSuite(
                            profile,
                            "CALIBRATION",
                            CALIBRATION_START,
                            DEFAULT_SEEDS,
                            market,
                            news,
                            rewards,
                            economy);
            SuiteResult val =
                    runSuite(
                            profile,
                            "VALIDATION",
                            VALIDATION_START,
                            DEFAULT_SEEDS,
                            market,
                            news,
                            rewards,
                            economy);
            printSuite(cal);
            printSuite(val);
            updateDigest(masterDigest, cal.replaySha256() + "|" + val.replaySha256());
        }
        String overallSha = HexFormat.of().formatHex(masterDigest.digest());
        System.out.println("overallCanonicalSha256=" + overallSha);
        if (benchmark) {
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            Runtime rt = Runtime.getRuntime();
            long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
            System.out.printf(
                    Locale.ROOT, "benchmark elapsedMs=%d approxUsedHeapMb=%d%n", elapsedMs, usedMb);
        }
    }

    static SuiteResult runSuite(
            Profile profile,
            String setName,
            int seedStart,
            int seedCount,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy) {
        GameRules gameRules =
                new GameRules(
                        profile.goals(),
                        new CoinAmount(profile.startingWallet()),
                        SpecialCurrencyAmount.ZERO,
                        INITIAL_SOURCES,
                        3,
                        2);
        GameCatalog catalog = catalogFrom(news);
        MessageDigest suiteDigest = sha256();
        updateDigest(
                suiteDigest,
                profile.name()
                        + "|"
                        + setName
                        + "|"
                        + seedStart
                        + "|"
                        + seedCount
                        + "|"
                        + market.fingerprint()
                        + "|"
                        + news.fingerprint()
                        + "|"
                        + economy.fingerprint());
        long totalViolations = 0L;
        var reports = new ArrayList<StrategyReport>(Strategy.values().length);
        for (Strategy strategy : Strategy.values()) {
            Accumulator acc = new Accumulator(seedCount);
            for (int offset = 0; offset < seedCount; offset++) {
                long seed = (long) seedStart + offset;
                RunStats runStats =
                        simulateRun(
                                strategy,
                                seed,
                                profile,
                                gameRules,
                                catalog,
                                market,
                                news,
                                rewards,
                                economy,
                                suiteDigest);
                totalViolations += runStats.violations;
                acc.record(runStats);
            }
            reports.add(acc.toReport(strategy));
        }
        String replaySha = HexFormat.of().formatHex(suiteDigest.digest());
        return new SuiteResult(
                profile.name(),
                setName,
                seedStart,
                seedCount,
                market.fingerprint(),
                news.fingerprint(),
                economy.fingerprint(),
                List.copyOf(reports),
                totalViolations,
                replaySha);
    }

    private static RunStats simulateRun(
            Strategy strategy,
            long seed,
            Profile profile,
            GameRules gameRules,
            GameCatalog catalog,
            MarketRules market,
            NewsRules news,
            PortfolioPayout.RewardPolicy rewards,
            EconomyRules economy,
            MessageDigest digest) {
        GameSession session =
                new GameSession(gameRules, catalog, seed, market, news, rewards, economy);
        Random strategyRng = new Random(seed * 0x9E3779B97F4A7C15L + strategy.ordinal() * 131L);
        RunStats stats = new RunStats();
        RoundKey key = session.start(new RunId(1)).key();

        BigInteger expectedWalletPlusBank = BigInteger.valueOf(profile.startingWallet());
        long previousBank = 0L;
        boolean postResultWasZero = false;

        for (int stage = 1; stage <= RoundKey.CAMPAIGN_STAGES; stage++) {
            stats.stageReach[stage - 1]++;
            for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
                if (stage == 1 && round == 1) {
                    session.openFirstRound(key);
                } else {
                    session.openRound(key);
                }
                FinancialView.Snapshot opened = session.financialView();
                var entry = opened.lastEntryCredit().orElseThrow();
                stats.openingWalletSum += opened.wallet().units();
                stats.openingCount++;
                if (postResultWasZero) {
                    stats.zeroWalletRecoveryCount++;
                    postResultWasZero = false;
                }

                // Independent BigInteger oracle check on every round opening.
                RoundCreditCalculator.Credit oracle =
                        (stage == 1 && round == 1)
                                ? RoundCreditCalculator.Credit.initialRound()
                                : oracleCredit(previousBank, economy);
                if (!entry.interest().equals(oracle.interest())
                        || !entry.minimumIncome().equals(oracle.minimumIncome())
                        || !entry.total().equals(oracle.total())) {
                    stats.violations++;
                }
                if (entry.interest().units() > economy.interestCap().units()) {
                    stats.violations++;
                }
                if (!(stage == 1 && round == 1)) {
                    stats.interestSamples.add(entry.interest().units());
                    stats.totalInterest += entry.interest().units();
                    stats.totalFixedIncome += entry.minimumIncome().units();
                    if (entry.capped()) {
                        stats.capHits++;
                    }
                    expectedWalletPlusBank =
                            expectedWalletPlusBank.add(BigInteger.valueOf(entry.total().units()));
                }

                // Planning deposit (public views only, respecting Option B reserve).
                long planningDeposit =
                        choosePlanningDeposit(strategy, opened, strategyRng, session);
                if (planningDeposit > 0) {
                    var afterDep = session.deposit(key, new CoinAmount(planningDeposit));
                    if (afterDep.bank().units() < previousBank) {
                        stats.violations++;
                    }
                    previousBank = afterDep.bank().units();
                    stats.totalDeposited += planningDeposit;
                    stats.preFinalDeposits += planningDeposit;
                }

                FinancialView.Snapshot readyToInvest = session.financialView();
                if (readyToInvest.wallet().units() == 0) {
                    stats.planningDeadEndCount++;
                    stats.censored = true;
                    break;
                }

                InvestmentView.Current current = session.current(EN);
                Investment.Allocation allocation =
                        chooseAllocation(
                                strategy,
                                readyToInvest.wallet().units(),
                                current.planningNews().orElseThrow(),
                                catalog,
                                strategyRng);
                long stakeUnits = allocation.total().units();
                stats.investedFractionSum +=
                        (100.0 * stakeUnits) / (double) readyToInvest.wallet().units();
                stats.investedFractionCount++;
                boolean isTiny = stakeUnits == 1L;
                if (isTiny) {
                    stats.tinyStakeCount++;
                }

                InvestmentView.Result settled = session.confirmInvestment(key, allocation);
                FinancialView.Snapshot post = session.financialView();
                long netPnl = settled.netProfit();
                stats.totalNetMarketPnl += netPnl;
                if (netPnl > 0) {
                    stats.positiveMarketWins += netPnl;
                }
                if (isTiny && netPnl > 0) {
                    stats.tinyStakeWinCount++;
                }
                if (isTiny && settled.reward().units() > 0) {
                    stats.tinyStakeRewardCount++;
                }
                expectedWalletPlusBank = expectedWalletPlusBank.add(BigInteger.valueOf(netPnl));

                // Exact BigInteger accounting check after settlement.
                BigInteger actualSum =
                        BigInteger.valueOf(post.wallet().units())
                                .add(BigInteger.valueOf(post.bank().units()))
                                .add(BigInteger.valueOf(post.lockedStake().units()));
                if (!actualSum.equals(expectedWalletPlusBank)) {
                    stats.violations++;
                }

                // Post-result deposit (round 3 counts as final window).
                long postDeposit = choosePostResultDeposit(strategy, post, round, strategyRng);
                if (postDeposit > 0) {
                    var afterPostDep = session.deposit(key, new CoinAmount(postDeposit));
                    if (afterPostDep.bank().units() < previousBank) {
                        stats.violations++;
                    }
                    previousBank = afterPostDep.bank().units();
                    stats.totalDeposited += postDeposit;
                    if (round == RoundKey.ROUNDS_PER_STAGE) {
                        stats.finalWindowDeposits += postDeposit;
                    } else {
                        stats.preFinalDeposits += postDeposit;
                    }
                }

                FinancialView.Snapshot endOfRound = session.financialView();
                if (endOfRound.wallet().units() == 0) {
                    stats.zeroWalletPostResultCount++;
                    postResultWasZero = true;
                }

                if (round < RoundKey.ROUNDS_PER_STAGE) {
                    key = session.continueRound(key).key();
                }
            }
            if (stats.censored) {
                break;
            }
            var closed = session.closeStage(key);
            if (closed.phase() == GamePhase.GAME_OVER) {
                stats.terminalStage = stage;
                stats.won = false;
                stats.finalBank = closed.bank().units();
                stats.failureGoalGap = Math.max(0L, closed.goal().units() - closed.bank().units());
                stats.totalSpecialRewards = closed.special().units();
                break;
            }
            stats.stageClear[stage - 1]++;
            if (closed.phase() == GamePhase.VICTORY) {
                stats.terminalStage = RoundKey.CAMPAIGN_STAGES + 1;
                stats.won = true;
                stats.finalBank = closed.bank().units();
                stats.totalSpecialRewards = closed.special().units();
                break;
            }
            key = closed.key();
        }
        FinancialView.Snapshot finalSnap = session.financialView();
        BigInteger finalActual =
                BigInteger.valueOf(finalSnap.wallet().units())
                        .add(BigInteger.valueOf(finalSnap.bank().units()));
        if (!finalActual.equals(expectedWalletPlusBank)) {
            stats.violations++;
        }
        if (finalSnap.bank().units() != stats.totalDeposited) {
            stats.violations++;
        }
        updateDigest(
                digest,
                strategy.name()
                        + ":"
                        + seed
                        + ":"
                        + stats.won
                        + ":"
                        + stats.terminalStage
                        + ":"
                        + finalSnap.wallet().units()
                        + ":"
                        + finalSnap.bank().units()
                        + ":"
                        + finalSnap.special().units());
        return stats;
    }

    private static long choosePlanningDeposit(
            Strategy strategy, FinancialView.Snapshot snap, Random rng, GameSession session) {
        long maxPlanning = snap.maxDepositAmount().units();
        if (maxPlanning <= 0) {
            return 0L;
        }
        long wallet = snap.wallet().units();
        return switch (strategy) {
            case S02_DEPOSIT_FIRST -> {
                // Verify read-only preview agrees with Option B before depositing max allowed.
                var preview = session.previewDeposit(snap.key(), new CoinAmount(maxPlanning));
                if (!preview.allowed()) {
                    yield 0L;
                }
                yield maxPlanning;
            }
            case S07_BANKER -> wallet > 20 ? Math.min(maxPlanning, (wallet - 10) / 2) : 0L;
            case S08_RANDOM_BASELINE -> rng.nextInt(4) == 0 ? 1L + rng.nextLong(maxPlanning) : 0L;
            default -> 0L;
        };
    }

    private static long choosePostResultDeposit(
            Strategy strategy, FinancialView.Snapshot snap, int round, Random rng) {
        long wallet = snap.wallet().units();
        if (wallet <= 0 || !snap.canDeposit()) {
            return 0L;
        }
        long remainingGoal = snap.remainingGoal().units();
        return switch (strategy) {
            case S01_NO_DEPOSIT -> 0L;
            case S02_DEPOSIT_FIRST, S09_TINY_STAKE -> wallet;
            case S03_CONSERVATIVE ->
                    round == RoundKey.ROUNDS_PER_STAGE && remainingGoal > 0
                            ? Math.min(wallet, remainingGoal)
                            : wallet / 2L;
            case S04_BALANCED ->
                    round == RoundKey.ROUNDS_PER_STAGE && remainingGoal > 0
                            ? Math.min(wallet, remainingGoal)
                            : (wallet * 40L) / 100L;
            case S05_AGGRESSIVE ->
                    round == RoundKey.ROUNDS_PER_STAGE
                            ? (remainingGoal > 0 ? Math.min(wallet, remainingGoal) : wallet / 4L)
                            : 0L;
            case S06_NEWS_DRIVEN ->
                    round == RoundKey.ROUNDS_PER_STAGE && remainingGoal > 0
                            ? Math.min(wallet, remainingGoal)
                            : (wallet * 40L) / 100L;
            case S07_BANKER ->
                    round == RoundKey.ROUNDS_PER_STAGE && remainingGoal > 0
                            ? Math.min(wallet, remainingGoal)
                            : (wallet * 70L) / 100L;
            case S08_RANDOM_BASELINE ->
                    round == RoundKey.ROUNDS_PER_STAGE
                                    && remainingGoal > 0
                                    && wallet >= remainingGoal
                            ? remainingGoal
                            : (rng.nextBoolean() ? 1L + rng.nextLong(wallet) : 0L);
            case S10_FINAL_ROUND_GOAL ->
                    round == RoundKey.ROUNDS_PER_STAGE
                            ? (remainingGoal > 0 ? Math.min(wallet, remainingGoal) : wallet / 2L)
                            : 0L;
        };
    }

    private static Investment.Allocation chooseAllocation(
            Strategy strategy, long wallet, NewsView news, GameCatalog catalog, Random rng) {
        var amounts = new EnumMap<StockId, CoinAmount>(StockId.class);
        switch (strategy) {
            case S01_NO_DEPOSIT -> amounts.put(STABLE, coin(Math.max(1L, Math.min(wallet, 100L))));
            case S02_DEPOSIT_FIRST, S09_TINY_STAKE -> amounts.put(STABLE, coin(1L));
            case S03_CONSERVATIVE -> amounts.put(STABLE, coin(Math.max(1L, wallet / 4L)));
            case S04_BALANCED -> {
                long budget = Math.max(1L, wallet / 2L);
                if (budget >= 3L) {
                    long leg = budget / 3L;
                    amounts.put(STABLE, coin(leg));
                    amounts.put(GROWTH, coin(leg));
                    amounts.put(FOLLOWER, coin(budget - 2L * leg));
                } else {
                    amounts.put(STABLE, coin(budget));
                }
            }
            case S05_AGGRESSIVE -> {
                long budget = Math.max(1L, (wallet * 80L) / 100L);
                amounts.put(VOLATILE, coin(Math.max(1L, budget / 2L)));
                if (budget > 1L) {
                    amounts.put(WILDCARD, coin(budget - budget / 2L));
                }
            }
            case S06_NEWS_DRIVEN -> {
                long budget = Math.max(1L, (wallet * 60L) / 100L);
                var scores = new EnumMap<StockId, Long>(StockId.class);
                for (StockId s : StockId.values()) {
                    scores.put(s, 0L);
                }
                for (NewsView.Article article : news.articles()) {
                    long cred =
                            catalog.sources()
                                    .get(article.claim().source())
                                    .credibilityBasisPoints();
                    long signed =
                            article.claim().polarity() == NewsClaim.Polarity.POSITIVE
                                    ? cred
                                    : -cred;
                    scores.compute(article.claim().stock(), (k, v) -> v + signed);
                }
                StockId best = STABLE;
                long bestScore = Long.MIN_VALUE;
                for (StockId s : StockId.values()) {
                    if (scores.get(s) > bestScore) {
                        bestScore = scores.get(s);
                        best = s;
                    }
                }
                if (bestScore > 0) {
                    amounts.put(best, coin(budget));
                } else {
                    amounts.put(STABLE, coin(1L));
                }
            }
            case S07_BANKER -> {
                long budget = Math.max(1L, wallet / 2L);
                amounts.put(STABLE, coin(budget));
            }
            case S08_RANDOM_BASELINE -> {
                StockId[] all = StockId.values();
                StockId pick = all[rng.nextInt(all.length)];
                long stake = 1L + rng.nextLong(wallet);
                amounts.put(pick, coin(stake));
            }
            case S10_FINAL_ROUND_GOAL -> {
                long budget = Math.max(1L, (wallet * 50L) / 100L);
                amounts.put(GROWTH, coin(budget));
            }
        }
        return new Investment.Allocation(amounts);
    }

    private static RoundCreditCalculator.Credit oracleCredit(long bank, EconomyRules rules) {
        BigInteger remaining = BigInteger.valueOf(bank);
        BigInteger prev = BigInteger.ZERO;
        BigInteger numerator = BigInteger.ZERO;
        for (EconomyRules.Tier tier : rules.tiers()) {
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
        BigInteger rawInterest = numerator.divide(BigInteger.valueOf(EconomyRules.BASIS_POINTS));
        BigInteger cap = BigInteger.valueOf(rules.interestCap().units());
        boolean capped =
                cap.signum() == 0 ? rawInterest.signum() > 0 : rawInterest.compareTo(cap) >= 0;
        CoinAmount interest = new CoinAmount(rawInterest.min(cap).longValueExact());
        CoinAmount min = rules.minimumIncome();
        return new RoundCreditCalculator.Credit(
                interest, min, interest.plus(min), capped, false, List.of());
    }

    private static GameCatalog catalogFrom(NewsRules news) {
        var sources = news.sources().stream().map(NewsRules.Source::definition).toList();
        return new GameCatalog(sources, List.of());
    }

    private static CoinAmount coin(long units) {
        return new CoinAmount(units);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Missing SHA-256", e);
        }
    }

    private static void updateDigest(MessageDigest digest, String line) {
        digest.update(line.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');
    }

    private static void printSuite(SuiteResult suite) {
        System.out.printf(
                Locale.ROOT,
                "SUITE profile=%s set=%s seeds=%d..%d violations=%d replaySha256=%s%n",
                suite.profileName(),
                suite.setName(),
                suite.seedStart(),
                suite.seedStart() + suite.seedCount() - 1,
                suite.violations(),
                suite.replaySha256());
        System.out.printf(
                Locale.ROOT,
                "  fingerprints market=%s news=%s economy=%s%n",
                suite.marketFingerprint(),
                suite.newsFingerprint(),
                suite.economyFingerprint());
        for (StrategyReport r : suite.strategies()) {
            double winRate = 100.0 * r.wins() / (double) Math.max(1, r.runs() - r.censored());
            System.out.printf(
                    Locale.ROOT,
                    "  %-20s runs=%d win=%d (%.1f%%) loss=%d cens=%d reach=%s clear=%s hist=%s finalBank(mean=%.1f med=%d p95=%d max=%d) failGap(mean=%.1f med=%d) openW(mean=%.1f) zeroPost=%d zeroRec=%d deadEnd=%d int(mean=%.2f med=%d p95=%d cap=%d) totInt=%d totMin=%d mint=%d mktPnl=%d dep=%d (pre=%d fin=%d) spec=%d tiny(n=%d w=%d rew=%d) invFrac=%.1f%% creditDep=%.1f%%%n",
                    r.strategy(),
                    r.runs(),
                    r.wins(),
                    winRate,
                    r.losses(),
                    r.censored(),
                    Arrays.toString(r.stageReach()),
                    Arrays.toString(r.stageClear()),
                    Arrays.toString(r.terminalStageHistogram()),
                    r.meanFinalBank(),
                    r.medianFinalBank(),
                    r.p95FinalBank(),
                    r.maxFinalBank(),
                    r.meanFailureGoalGap(),
                    r.medianFailureGoalGap(),
                    r.meanOpeningWallet(),
                    r.zeroWalletPostResultCount(),
                    r.zeroWalletRecoveryCount(),
                    r.planningDeadEndCount(),
                    r.meanInterest(),
                    r.medianInterest(),
                    r.p95Interest(),
                    r.capHits(),
                    r.totalInterest(),
                    r.totalFixedIncome(),
                    r.totalMinted(),
                    r.totalNetMarketPnl(),
                    r.totalDeposited(),
                    r.preFinalDeposits(),
                    r.finalWindowDeposits(),
                    r.totalSpecialRewards(),
                    r.tinyStakeCount(),
                    r.tinyStakeWinCount(),
                    r.tinyStakeRewardCount(),
                    r.meanInvestedFractionPct(),
                    r.creditDependencyPct());
        }
    }

    private static final class RunStats {
        final int[] stageReach = new int[RoundKey.CAMPAIGN_STAGES];
        final int[] stageClear = new int[RoundKey.CAMPAIGN_STAGES];
        final List<Long> interestSamples = new ArrayList<>();
        boolean won;
        boolean censored;
        int terminalStage;
        long finalBank;
        long failureGoalGap;
        long openingWalletSum;
        int openingCount;
        int zeroWalletPostResultCount;
        int zeroWalletRecoveryCount;
        int planningDeadEndCount;
        long totalInterest;
        long totalFixedIncome;
        int capHits;
        long totalNetMarketPnl;
        long positiveMarketWins;
        long totalDeposited;
        long preFinalDeposits;
        long finalWindowDeposits;
        long totalSpecialRewards;
        int tinyStakeCount;
        int tinyStakeWinCount;
        int tinyStakeRewardCount;
        double investedFractionSum;
        int investedFractionCount;
        long violations;
    }

    private static final class Accumulator {
        private final int runs;
        private final int[] stageReach = new int[RoundKey.CAMPAIGN_STAGES];
        private final int[] stageClear = new int[RoundKey.CAMPAIGN_STAGES];
        private final int[] histogram = new int[RoundKey.CAMPAIGN_STAGES + 2];
        private final List<Long> finalBanks = new ArrayList<>();
        private final List<Long> failGaps = new ArrayList<>();
        private final List<Long> interestSamples = new ArrayList<>();
        private int wins;
        private int losses;
        private int censored;
        private long openingWalletSum;
        private int openingCount;
        private int zeroWalletPostResultCount;
        private int zeroWalletRecoveryCount;
        private int planningDeadEndCount;
        private long totalInterest;
        private long totalFixedIncome;
        private int capHits;
        private long totalNetMarketPnl;
        private long positiveMarketWins;
        private long totalDeposited;
        private long preFinalDeposits;
        private long finalWindowDeposits;
        private long totalSpecialRewards;
        private int tinyStakeCount;
        private int tinyStakeWinCount;
        private int tinyStakeRewardCount;
        private double investedFractionSum;
        private int investedFractionCount;

        Accumulator(int runs) {
            this.runs = runs;
        }

        void record(RunStats s) {
            for (int i = 0; i < RoundKey.CAMPAIGN_STAGES; i++) {
                stageReach[i] += s.stageReach[i];
                stageClear[i] += s.stageClear[i];
            }
            if (s.censored) {
                censored++;
            } else if (s.won) {
                wins++;
                histogram[RoundKey.CAMPAIGN_STAGES + 1]++;
            } else {
                losses++;
                histogram[s.terminalStage]++;
                failGaps.add(s.failureGoalGap);
            }
            finalBanks.add(s.finalBank);
            interestSamples.addAll(s.interestSamples);
            openingWalletSum += s.openingWalletSum;
            openingCount += s.openingCount;
            zeroWalletPostResultCount += s.zeroWalletPostResultCount;
            zeroWalletRecoveryCount += s.zeroWalletRecoveryCount;
            planningDeadEndCount += s.planningDeadEndCount;
            totalInterest += s.totalInterest;
            totalFixedIncome += s.totalFixedIncome;
            capHits += s.capHits;
            totalNetMarketPnl += s.totalNetMarketPnl;
            positiveMarketWins += s.positiveMarketWins;
            totalDeposited += s.totalDeposited;
            preFinalDeposits += s.preFinalDeposits;
            finalWindowDeposits += s.finalWindowDeposits;
            totalSpecialRewards += s.totalSpecialRewards;
            tinyStakeCount += s.tinyStakeCount;
            tinyStakeWinCount += s.tinyStakeWinCount;
            tinyStakeRewardCount += s.tinyStakeRewardCount;
            investedFractionSum += s.investedFractionSum;
            investedFractionCount += s.investedFractionCount;
        }

        StrategyReport toReport(Strategy strategy) {
            long[] bankArr = finalBanks.stream().mapToLong(Long::longValue).sorted().toArray();
            long[] gapArr = failGaps.stream().mapToLong(Long::longValue).sorted().toArray();
            long[] intArr = interestSamples.stream().mapToLong(Long::longValue).sorted().toArray();
            long totalMinted = totalInterest + totalFixedIncome;
            long denom = runs * INITIAL_WALLET + totalMinted + positiveMarketWins;
            double creditDep = denom == 0 ? 0.0 : (100.0 * totalMinted) / (double) denom;
            return new StrategyReport(
                    strategy,
                    runs,
                    wins,
                    losses,
                    censored,
                    stageReach,
                    stageClear,
                    histogram,
                    mean(bankArr),
                    percentile(bankArr, 50),
                    percentile(bankArr, 95),
                    bankArr.length == 0 ? 0L : bankArr[bankArr.length - 1],
                    mean(gapArr),
                    percentile(gapArr, 50),
                    openingCount == 0 ? 0.0 : openingWalletSum / (double) openingCount,
                    zeroWalletPostResultCount,
                    zeroWalletRecoveryCount,
                    planningDeadEndCount,
                    mean(intArr),
                    percentile(intArr, 50),
                    percentile(intArr, 95),
                    capHits,
                    totalInterest,
                    totalFixedIncome,
                    totalMinted,
                    totalNetMarketPnl,
                    totalDeposited,
                    totalSpecialRewards,
                    tinyStakeCount,
                    tinyStakeWinCount,
                    tinyStakeRewardCount,
                    preFinalDeposits,
                    finalWindowDeposits,
                    investedFractionCount == 0
                            ? 0.0
                            : investedFractionSum / (double) investedFractionCount,
                    creditDep);
        }

        private static double mean(long[] sorted) {
            if (sorted.length == 0) {
                return 0.0;
            }
            double sum = 0.0;
            for (long v : sorted) {
                sum += v;
            }
            return sum / sorted.length;
        }

        private static long percentile(long[] sorted, int p) {
            if (sorted.length == 0) {
                return 0L;
            }
            int idx = Math.min(sorted.length - 1, Math.max(0, (sorted.length * p + 99) / 100 - 1));
            return sorted[idx];
        }
    }
}
