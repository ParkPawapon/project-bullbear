package game.bullbear.application.news;

import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.news.HeadlineCatalog.Language.TH;

import game.bullbear.application.market.MarketRandom;
import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketEngine.Resolution;
import game.bullbear.domain.market.MarketImpact;
import game.bullbear.domain.market.MarketRegime;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.NewsDraws;
import game.bullbear.domain.news.NewsEdition;
import game.bullbear.domain.news.NewsEdition.Article;
import game.bullbear.domain.news.NewsEngine;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsSourceId;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Fixed-seed report and local benchmark, invoked explicitly after testClasses. */
public final class NewsExperiment {
    private static final int SEEDS = 5000;
    private static final int ROUNDS = 21;
    private static final Set<NewsSourceId> INITIAL =
            Set.of(NewsSourceId.A, NewsSourceId.B, NewsSourceId.C);
    private static final Set<NewsSourceId> ALTERNATE =
            Set.of(NewsSourceId.A, NewsSourceId.D, NewsSourceId.E);
    private static final MarketRules MARKET_RULES = MarketTuning.provisional();
    private static final NewsRules NEWS_RULES = NewsTuning.provisional();
    private static final MarketEngine MARKET = new MarketEngine(MARKET_RULES);
    private static final NewsEngine NEWS = new NewsEngine(NEWS_RULES);

    private NewsExperiment() {}

    public static void main(String[] args) {
        if (args.length == 0) {
            statistics();
        } else if (Arrays.equals(args, new String[] {"--benchmark"})) {
            benchmark();
        } else {
            throw new IllegalArgumentException("Expected no arguments or --benchmark");
        }
    }

    private static void statistics() {
        print(
                "rules=%s news=%s market=%s seeds=0..%d roundsPerSeed=%d",
                NEWS_RULES.version(),
                NEWS_RULES.fingerprint(),
                MARKET_RULES.fingerprint(),
                SEEDS - 1,
                ROUNDS);
        var sample = new Sample();
        for (long seed = 0; seed < SEEDS; seed++) {
            var state = MARKET.initial(NewsTestFixtures.key(1).runId());
            var marketDraws = new MarketRandom(seed, MARKET_RULES);
            var newsDraws = newsDraws(seed);
            for (int ordinal = 1; ordinal <= ROUNDS; ordinal++) {
                RoundKey key = NewsTestFixtures.key(ordinal);
                var prepared = MARKET.prepare(state, key, marketDraws);
                var edition = NEWS.prepare(prepared, newsDraws);
                var baseline = MARKET.resolve(prepared, List.of());
                var result = MARKET.resolve(prepared, edition.impacts());
                sample.add(prepared, edition, baseline, result);
                state = MARKET.accept(state, result);
                require(state.snapshot().sequence() == ordinal, "Market acceptance sequence");
            }
        }
        sample.report();
        replayAndHistory();
    }

    private static void replayAndHistory() {
        int replayed = 0;
        int staleRejected = 0;
        int longest = 100;
        for (long seed = 0; seed < 128; seed++) {
            var runId = NewsTestFixtures.key(1).runId();
            var a =
                    new NewsRoundSession(
                            runId,
                            seed,
                            NewsTestFixtures.gameRules(INITIAL),
                            MARKET_RULES,
                            NEWS_RULES);
            var b =
                    new NewsRoundSession(
                            runId,
                            seed,
                            NewsTestFixtures.gameRules(ALTERNATE),
                            MARKET_RULES,
                            NEWS_RULES);
            for (int ordinal = 1; ordinal <= (seed == 0 ? longest : 4); ordinal++) {
                var key = NewsTestFixtures.key(ordinal);
                a.prepare(key);
                b.prepare(key);
                var english = a.view(key, EN);
                var thai = a.view(key, TH);
                require(
                        english.articles().stream()
                                .map(NewsView.Article::claim)
                                .toList()
                                .equals(
                                        thai.articles().stream()
                                                .map(NewsView.Article::claim)
                                                .toList()),
                        "Locale changed claims");
                require(
                        english.articles().stream()
                                .allMatch(article -> INITIAL.contains(article.claim().source())),
                        "Hidden article appeared");
                require(
                        a.edition(key).articles().equals(b.edition(key).articles()),
                        "Edition replay mismatch");
                require(
                        a.edition(key).impacts().equals(b.edition(key).impacts()),
                        "Entitlements changed impacts");
                var proposal = a.resolve(key);
                require(proposal == a.resolve(key), "Resolution did not freeze");
                require(
                        a.accept(proposal).equals(b.accept(b.resolve(key))),
                        "Market replay mismatch");
                try {
                    a.accept(proposal);
                    throw new AssertionError("Duplicate approval advanced accepted state");
                } catch (IllegalArgumentException expected) {
                    staleRejected++;
                }
                var history = a.history(EN);
                require(
                        history.editions().size()
                                == Math.min(ordinal, NEWS_RULES.settings().historyCapacity()),
                        "News history capacity");
                require(history.editions().getLast().key().equals(key), "News history key");
                require(
                        history.editions().getLast().observations().stream()
                                .map(NewsView.Observation::article)
                                .toList()
                                .equals(english.articles()),
                        "Reveal mismatch");
                replayed++;
            }
        }
        print(
                "replay=%d staleRejected=%d localeAndAccessMismatches=0 retainedHistory=%d longestPath=%d",
                replayed, staleRejected, NEWS_RULES.settings().historyCapacity(), longest);
    }

    private static void benchmark() {
        int warmup = 2000;
        int samples = 10000;
        long[][] timings = new long[6][samples];
        var runId = NewsTestFixtures.key(1).runId();
        var state = MARKET.initial(runId);
        var history = NewsHistory.empty();
        var marketDraws = new MarketRandom(0, MARKET_RULES);
        var newsDraws = newsDraws(0);
        long checksum = 0;
        for (int i = 0; i < warmup + samples; i++) {
            int ordinal = i % ROUNDS + 1;
            if (i > 0 && ordinal == 1) {
                state = MARKET.initial(runId);
                history = NewsHistory.empty();
                marketDraws = new MarketRandom(i / ROUNDS, MARKET_RULES);
                newsDraws = newsDraws(i / ROUNDS);
            }
            var key = NewsTestFixtures.key(ordinal);
            long start = System.nanoTime();
            var prepared = MARKET.prepare(state, key, marketDraws);
            var edition = NEWS.prepare(prepared, newsDraws);
            long preparedAt = System.nanoTime();
            List<NewsView.Article> visible =
                    edition.articles().stream()
                            .filter(a -> INITIAL.contains(a.claim().source()))
                            .map(a -> NewsView.project(a, EN))
                            .toList();
            long projectedAt = System.nanoTime();
            var impacts = edition.impacts();
            long mappedAt = System.nanoTime();
            var candidate = MARKET.resolve(prepared, impacts);
            long resolvedAt = System.nanoTime();
            var nextMarket = MARKET.accept(state, candidate);
            var nextHistory =
                    history.append(edition, INITIAL, NEWS_RULES.settings().historyCapacity());
            long acceptedAt = System.nanoTime();
            state = nextMarket;
            history = nextHistory;
            checksum +=
                    state.snapshot().sequence()
                            + visible.size()
                            + impacts.size()
                            + state.snapshot().quotes().get(StockId.STABLE).indexTicks();
            if (i >= warmup) {
                int sample = i - warmup;
                timings[0][sample] = preparedAt - start;
                timings[1][sample] = projectedAt - preparedAt;
                timings[2][sample] = mappedAt - projectedAt;
                timings[3][sample] = resolvedAt - mappedAt;
                timings[4][sample] = acceptedAt - resolvedAt;
                timings[5][sample] = acceptedAt - start;
            }
        }
        require(
                history.project(EN).editions().getLast().key().ordinal()
                        == state.snapshot().sequence(),
                "Benchmark acceptance");
        print("benchmark warmup=%d samples=%d checksum=%d", warmup, samples, checksum);
        var names =
                List.of(
                        "prepare_market_and_edition_into_impacts",
                        "project_visible",
                        "read_frozen_impacts",
                        "resolve_market",
                        "validate_and_accept",
                        "total");
        for (int i = 0; i < timings.length; i++) {
            long[] times = timings[i];
            Arrays.sort(times);
            print(
                    "%s p50=%.6f ms p95=%.6f ms p99=%.6f ms",
                    names.get(i),
                    percentile(times, 50),
                    percentile(times, 95),
                    percentile(times, 99));
        }
    }

    private static double percentile(long[] sorted, int percent) {
        return sorted[(sorted.length * percent + 99) / 100 - 1] / 1_000_000.0;
    }

    private static NewsDraws newsDraws(long seed) {
        return new AddressedRandom("bullbear-news-rng-v1", seed, NEWS_RULES.fingerprint())::draw;
    }

    private static void print(String format, Object... arguments) {
        System.out.printf(Locale.ROOT, format + "%n", arguments);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class Sample {
        private final int[] lengths = new int[9];
        private final int[] visibleLengths = new int[9];
        private final EnumMap<NewsSourceId, Counts> sources = new EnumMap<>(NewsSourceId.class);
        private final EnumMap<StockId, StockCounts> stocks = new EnumMap<>(StockId.class);
        private final EnumMap<Category, Integer> categories = new EnumMap<>(Category.class);
        private final EnumMap<MarketRegime, Integer> moods = new EnumMap<>(MarketRegime.class);
        private final Map<String, Integer> severities = new HashMap<>();
        private final Map<String, Integer> patterns = new HashMap<>();
        private int publications;
        private int rounds;
        private int hiddenEffects;
        private int hiddenOnly;
        private int roundsWithHidden;
        private int contradictoryEditions;
        private int relatedContradictions;
        private int falseEffects;
        private long falseAbsoluteSum;
        private int positive;
        private int negative;
        private long positiveSum;
        private long negativeAbsoluteSum;
        private int combinedCaps;
        private int effectCaps;
        private int baselineReturnCaps;
        private int newsReturnCaps;
        private int nonzeroMatched;
        private int changedSign;
        private int matchedDirection;
        private long absoluteDelta;
        private long minIndex = Long.MAX_VALUE;
        private long maxIndex;

        Sample() {
            NewsRules.SOURCES.forEach(s -> sources.put(s, new Counts()));
            MarketRules.STOCKS.forEach(s -> stocks.put(s, new StockCounts()));
        }

        void add(
                MarketEngine.PreparedRound prepared,
                NewsEdition edition,
                Resolution baseline,
                Resolution result) {
            rounds++;
            publications += edition.articles().size();
            lengths[edition.articles().size()]++;
            moods.merge(prepared.planning().mood(), 1, Integer::sum);
            var positiveClaims = EnumSet.noneOf(StockId.class);
            var negativeClaims = EnumSet.noneOf(StockId.class);
            var ids = new HashSet<>();
            var owners = new HashMap<String, Article>();
            var impacts = new EnumMap<StockId, Integer>(StockId.class);
            int visible = 0;
            int hidden = 0;
            for (var article : edition.articles()) {
                require(ids.add(article.claim().id()), "Duplicate public ID");
                var source = sources.get(article.claim().source());
                source.add(article);
                categories.merge(article.category(), 1, Integer::sum);
                patterns.merge(article.templateId(), 1, Integer::sum);
                var stock = article.claim().stock();
                stocks.get(stock).targets++;
                boolean accessible = INITIAL.contains(article.claim().source());
                visible += accessible ? 1 : 0;
                switch (article.kind()) {
                    case PRIMARY -> {
                        require(
                                owners.putIfAbsent(article.cause(), article) == null,
                                "Duplicate primary");
                        boolean bullish =
                                article.claim().polarity()
                                        == game.bullbear.domain.game.NewsClaim.Polarity.POSITIVE;
                        (bullish ? positiveClaims : negativeClaims).add(stock);
                        require(
                                (article.signedBps() > 0) == (bullish == article.authentic()),
                                "Truth inversion");
                        accumulateImpact(article, stock);
                        impacts.merge(stock, article.signedBps(), Integer::sum);
                        hidden += accessible ? 0 : 1;
                    }
                    case RELATED -> {
                        Article owner = owners.get(article.cause());
                        boolean sameClaim =
                                owner != null
                                        && owner.claim().polarity() == article.claim().polarity();
                        require(
                                owner != null
                                        && sameClaim == (owner.authentic() == article.authentic())
                                        && article.signedBps() == 0,
                                "Inconsistent proposition");
                        relatedContradictions += sameClaim ? 0 : 1;
                    }
                    case EVENT ->
                            require(
                                    article.event()
                                                    .orElseThrow()
                                                    .equals(
                                                            prepared.event()
                                                                    .orElseThrow()
                                                                    .reference())
                                            && article.signedBps() == 0,
                                    "Event report duplicated a fundamental shock");
                }
            }
            require(edition.impacts().size() == owners.size(), "Unexpected operative impact count");
            visibleLengths[visible]++;
            hiddenEffects += hidden;
            roundsWithHidden += hidden > 0 ? 1 : 0;
            hiddenOnly += visible == 0 && hidden > 0 ? 1 : 0;
            positiveClaims.retainAll(negativeClaims);
            contradictoryEditions += positiveClaims.isEmpty() ? 0 : 1;
            for (StockId stock : MarketRules.STOCKS) {
                compare(stock, impacts.getOrDefault(stock, 0), baseline, result);
            }
        }

        private void accumulateImpact(Article article, StockId stock) {
            int impact = article.signedBps();
            int magnitude = Math.abs(impact);
            require(
                    magnitude > 0 && magnitude <= MarketImpact.MAX_ABSOLUTE_BPS,
                    "Market impact bounds");
            effectCaps += magnitude == MarketImpact.MAX_ABSOLUTE_BPS ? 1 : 0;
            if (!article.authentic()) {
                falseEffects++;
                falseAbsoluteSum += magnitude;
            }
            if (impact > 0) {
                positive++;
                positiveSum += impact;
                stocks.get(stock).positive++;
            } else {
                negative++;
                negativeAbsoluteSum += magnitude;
                stocks.get(stock).negative++;
            }
            severities.merge(article.severity().orElseThrow().id(), 1, Integer::sum);
        }

        private void compare(StockId stock, int raw, Resolution baseline, Resolution result) {
            var base = baseline.attribution().get(stock);
            var actual = result.attribution().get(stock);
            var settings = MARKET_RULES.settings();
            int cap = settings.newsCapBps();
            int expected = Math.clamp(raw, -cap, cap);
            require(actual.newsBps() == expected && base.newsBps() == 0, "Aggregate cap ownership");
            require(
                    base.eventBps() == actual.eventBps() && base.ownBps() == actual.ownBps(),
                    "Background changed");
            int baseReturn = base.effectiveBps();
            int actualReturn = actual.effectiveBps();
            int delta = actualReturn - baseReturn;
            long ticks = result.proposedRound().moves().get(stock).afterTicks();
            require(ticks >= 10_000 && ticks <= 1_000_000_000_000_000_000L, "Index bounds");
            minIndex = Math.min(minIndex, ticks);
            maxIndex = Math.max(maxIndex, ticks);
            require(
                    actualReturn
                            == Math.clamp(
                                    base.rawBps() + expected,
                                    settings.minReturnBps(),
                                    settings.maxReturnBps()),
                    "Monotonic matched market outcome");
            combinedCaps += expected != raw ? 1 : 0;
            baselineReturnCaps += base.clampAdjustmentBps() == 0 ? 0 : 1;
            newsReturnCaps += actual.clampAdjustmentBps() == 0 ? 0 : 1;
            nonzeroMatched += expected == 0 ? 0 : 1;
            matchedDirection +=
                    delta != 0 && Integer.signum(delta) == Integer.signum(expected) ? 1 : 0;
            changedSign += Integer.signum(baseReturn) != Integer.signum(actualReturn) ? 1 : 0;
            absoluteDelta += Math.abs(delta);
        }

        void report() {
            print(
                    "rounds=%d publications=%d sizes=%s mean=%.4f visibleCounts=%s zeroVisiblePct=%.4f",
                    rounds,
                    publications,
                    Arrays.toString(lengths),
                    (double) publications / rounds,
                    Arrays.toString(visibleLengths),
                    100.0 * visibleLengths[0] / rounds);
            print(
                    "hiddenEffects=%d roundsWithHidden=%d hiddenOnly=%d independentConflictRounds=%d relatedContradictions=%d",
                    hiddenEffects,
                    roundsWithHidden,
                    hiddenOnly,
                    contradictoryEditions,
                    relatedContradictions);
            print(
                    "positive=%d meanBps=%.3f negative=%d meanAbsBps=%.3f falseInversions=%d meanAbsBps=%.3f",
                    positive,
                    (double) positiveSum / positive,
                    negative,
                    (double) negativeAbsoluteSum / negative,
                    falseEffects,
                    (double) falseAbsoluteSum / falseEffects);
            for (var profile : NEWS_RULES.sources()) {
                var c = sources.get(profile.id());
                double observed = (double) c.primaryCorrect / c.primary;
                double expected = profile.definition().credibilityBasisPoints() / 10000.0;
                double tolerance =
                        Math.max(0.005, 5 * Math.sqrt(expected * (1 - expected) / c.primary));
                print(
                        "%s total=%d (%.5f) primary=%d/%d (%.5f target=%.4f within=%s) related=%d/%d event=%d/%d",
                        profile.id(),
                        c.total,
                        (double) c.total / publications,
                        c.primaryCorrect,
                        c.primary,
                        observed,
                        expected,
                        Math.abs(observed - expected) <= tolerance,
                        c.relatedCorrect,
                        c.related,
                        c.eventCorrect,
                        c.event);
            }
            for (var entry : stocks.entrySet()) {
                var c = entry.getValue();
                print(
                        "%s targets=%d signedPositive=%d signedNegative=%d",
                        entry.getKey(), c.targets, c.positive, c.negative);
            }
            print(
                    "moods=%s categories=%s severities=%s",
                    moods, categories, new java.util.TreeMap<>(severities));
            var leading =
                    patterns.entrySet().stream()
                            .sorted(
                                    Map.Entry.<String, Integer>comparingByValue()
                                            .reversed()
                                            .thenComparing(Map.Entry.comparingByKey()))
                            .limit(5)
                            .toList();
            print("uniqueTemplates=%d highestFrequency=%s", patterns.size(), leading);
            print(
                    "matchedStocks=%d nonzeroInfluence=%d movedInInfluenceDirection=%d signChanges=%d meanAbsDeltaBps=%.3f",
                    rounds * stocks.size(),
                    nonzeroMatched,
                    matchedDirection,
                    changedSign,
                    absoluteDelta / (double) (rounds * stocks.size()));
            print(
                    "effectCaps=%d combinedNewsClamps=%d baselineReturnClamps=%d newsReturnClamps=%d",
                    effectCaps, combinedCaps, baselineReturnCaps, newsReturnCaps);
            print(
                    "indexMin=%d indexMax=%d hardViolations=0 duplicateOperativeCauses=0 duplicateFundamentalShocks=0",
                    minIndex, maxIndex);
        }
    }

    private static final class StockCounts {
        private int targets;
        private int positive;
        private int negative;
    }

    private static final class Counts {
        private int total;
        private int primary;
        private int primaryCorrect;
        private int related;
        private int relatedCorrect;
        private int event;
        private int eventCorrect;

        void add(Article article) {
            int correct = article.authentic() ? 1 : 0;
            total++;
            switch (article.kind()) {
                case PRIMARY -> {
                    primary++;
                    primaryCorrect += correct;
                }
                case RELATED -> {
                    related++;
                    relatedCorrect += correct;
                }
                case EVENT -> {
                    event++;
                    eventCorrect += correct;
                }
            }
        }
    }
}
