package game.bullbear.application.news;

import game.bullbear.application.market.MarketRandom;
import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.charm.CharmEffects;
import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.GameRun;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.market.MarketEngine.PreparedRound;
import game.bullbear.domain.market.MarketEngine.Resolution;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketSnapshot;
import game.bullbear.domain.market.MarketState;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import game.bullbear.domain.news.NewsDraws;
import game.bullbear.domain.news.NewsEdition;
import game.bullbear.domain.news.NewsEngine;
import game.bullbear.domain.news.NewsRules;
import game.bullbear.domain.news.NewsSourceId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** Trusted headless owner. It never advances the authoritative financial game run. */
public final class NewsRoundSession {
    private record Accepted(MarketState market, NewsHistory news) {}

    private record Prepared(PreparedRound market, NewsEdition edition) {}

    /** Opaque candidate. The owning session alone can promote it. */
    public static final class Proposal {
        private final Prepared prepared;
        private final Resolution market;
        private final Set<NewsSourceId> authorized;

        private Proposal(Prepared prepared, Resolution market, Set<NewsSourceId> authorized) {
            this.prepared = prepared;
            this.market = market;
            this.authorized = Set.copyOf(authorized);
        }

        Resolution market() {
            return market;
        }
    }

    private final NewsRules rules;
    private final MarketEngine market;
    private final NewsDraws newsDraws;
    private final MarketRandom marketDraws;
    private final Function<RoundKey, Set<NewsSourceId>> entitlements;
    private final GameRun game;
    private final StageProfile.Schedule schedule;
    private Accepted accepted;
    private Prepared prepared;
    private Proposal resolved;
    private Map<NewsClaim.Id, Boolean> investigated = Map.of();

    public NewsRoundSession(
            RunId runId, long seed, GameRules gameRules, MarketRules marketRules, NewsRules rules) {
        this(
                runId,
                seed,
                marketRules,
                rules,
                initialAccess(gameRules),
                null,
                StageProfile.Schedule.BASELINE);
    }

    /** Reads access from the existing game owner on its coordinator thread. */
    public static NewsRoundSession withGameAccess(
            RunId runId, long seed, GameRun game, MarketRules marketRules, NewsRules rules) {
        return withGameAccess(
                runId, seed, game, marketRules, rules, StageProfile.Schedule.BASELINE);
    }

    public static NewsRoundSession withGameAccess(
            RunId runId,
            long seed,
            GameRun game,
            MarketRules marketRules,
            NewsRules rules,
            StageProfile.Schedule schedule) {
        Objects.requireNonNull(game);
        return new NewsRoundSession(
                runId,
                seed,
                marketRules,
                rules,
                key -> {
                    var snapshot = game.snapshot();
                    if (!snapshot.key().equals(key)) {
                        throw unavailable();
                    }
                    return snapshot.visibleSources();
                },
                game,
                schedule);
    }

    private NewsRoundSession(
            RunId runId,
            long seed,
            MarketRules marketRules,
            NewsRules rules,
            Function<RoundKey, Set<NewsSourceId>> entitlements,
            GameRun game,
            StageProfile.Schedule schedule) {
        this.rules = Objects.requireNonNull(rules);
        this.market = new MarketEngine(marketRules);
        this.newsDraws =
                new AddressedRandom("bullbear-news-rng-v1", seed, rules.fingerprint())::draw;
        this.marketDraws = new MarketRandom(seed, marketRules);
        this.entitlements = entitlements;
        this.game = game;
        this.schedule = Objects.requireNonNull(schedule);
        this.accepted = new Accepted(market.initial(runId), NewsHistory.empty());
    }

    private NewsRoundSession(NewsRoundSession previous, Accepted next) {
        rules = previous.rules;
        market = previous.market;
        newsDraws = previous.newsDraws;
        marketDraws = previous.marketDraws;
        entitlements = previous.entitlements;
        game = previous.game;
        schedule = previous.schedule;
        accepted = next;
    }

    public synchronized void prepare(RoundKey key) {
        prepare(key, new CharmEffects(List.of()));
    }

    public synchronized void prepare(RoundKey key, CharmEffects effects) {
        if (prepared != null && prepared.edition().key().equals(key)) {
            return;
        }
        var pressure = schedule.at(key.stage());
        var context = market.prepare(accepted.market(), key, marketDraws, pressure);
        var edition = new NewsEngine(rules, effects).prepare(context, newsDraws, pressure);
        prepared = new Prepared(context, edition);
        investigated = Map.of();
    }

    public synchronized NewsView view(RoundKey key, Language language) {
        Prepared current = requirePrepared(key);
        Set<NewsSourceId> access = access(key);
        List<NewsView.Article> articles =
                current.edition().articles().stream()
                        .filter(article -> access.contains(article.claim().source()))
                        .map(article -> NewsView.project(article, language))
                        .toList();
        var sources =
                rules.sources().stream()
                        .map(
                                source ->
                                        new NewsView.Source(
                                                source.id(),
                                                source.label().select(language),
                                                access.contains(source.id())))
                        .toList();
        var observations =
                articles.stream()
                        .filter(article -> investigated.containsKey(article.claim().id()))
                        .map(
                                article ->
                                        new NewsView.Observation(
                                                article, investigated.get(article.claim().id())))
                        .toList();
        return new NewsView(key, articles, sources, observations);
    }

    /** Charges an owned unit and publishes only the selected visible article's existing truth. */
    public synchronized NewsView.Observation investigate(
            RoundKey key, CharmDefinition.InstanceId unit, NewsClaim.Id handle, Language language) {
        Objects.requireNonNull(language);
        if (game == null || resolved != null) {
            throw new GameRejection(GameRejection.Reason.WRONG_PHASE);
        }
        var access = access(key);
        var report =
                requirePrepared(key).edition().articles().stream()
                        .filter(article -> access.contains(article.claim().source()))
                        .filter(article -> article.claim().id().equals(handle))
                        .findFirst()
                        .orElseThrow(
                                () -> new GameRejection(GameRejection.Reason.CLAIM_UNAVAILABLE));
        if (investigated.containsKey(handle)) {
            throw new GameRejection(GameRejection.Reason.CLAIM_UNAVAILABLE);
        }
        var result =
                new NewsView.Observation(NewsView.project(report, language), report.authentic());
        var next = new LinkedHashMap<>(investigated);
        next.put(handle, result.authentic());
        var preparedObservations = Map.copyOf(next);
        game.consumeTruthLens(key, unit);
        investigated = preparedObservations;
        return result;
    }

    public synchronized NewsView.Article article(
            RoundKey key, NewsClaim.Id handle, Language language) {
        return view(key, language).articles().stream()
                .filter(a -> a.claim().id().equals(handle))
                .findFirst()
                .orElseThrow(NewsRoundSession::unavailable);
    }

    public synchronized Proposal resolve(RoundKey key) {
        Prepared current = requirePrepared(key);
        if (resolved == null) {
            Set<NewsSourceId> access = access(key);
            var proposal = market.resolve(current.market(), current.edition().impacts());
            resolved = new Proposal(current, proposal, access);
        }
        return resolved;
    }

    public synchronized MarketSnapshot accept(Proposal proposal) {
        accepted = validateAcceptance(proposal);
        prepared = null;
        resolved = null;
        investigated = Map.of();
        return accepted.market().snapshot();
    }

    /** Stages an accepted successor without publishing observations or mutating this owner. */
    public synchronized NewsRoundSession afterAcceptance(Proposal proposal) {
        return new NewsRoundSession(this, validateAcceptance(proposal));
    }

    private Accepted validateAcceptance(Proposal proposal) {
        if (proposal == null || proposal != resolved || proposal.prepared != prepared) {
            throw unavailable();
        }
        var nextMarket = market.accept(accepted.market(), proposal.market);
        var nextHistory =
                accepted.news()
                        .append(
                                prepared.edition(),
                                proposal.authorized,
                                rules.settings().historyCapacity());
        return new Accepted(nextMarket, nextHistory);
    }

    public synchronized MarketSnapshot marketView() {
        return accepted.market().snapshot();
    }

    public synchronized NewsView.History history(Language language) {
        Objects.requireNonNull(language);
        return accepted.news().project(language);
    }

    public synchronized NewsView.AcceptedEdition latestObservation(Language language) {
        return accepted.news().latest(Objects.requireNonNull(language));
    }

    synchronized NewsEdition edition(RoundKey key) {
        return requirePrepared(key).edition();
    }

    private Set<NewsSourceId> access(RoundKey key) {
        return resolved == null ? entitlements.apply(key) : resolved.authorized;
    }

    private Prepared requirePrepared(RoundKey key) {
        if (prepared == null || !prepared.edition().key().equals(key)) {
            throw unavailable();
        }
        return prepared;
    }

    private static Function<RoundKey, Set<NewsSourceId>> initialAccess(GameRules rules) {
        Set<NewsSourceId> sources = rules.initialSources();
        return key -> sources;
    }

    private static IllegalArgumentException unavailable() {
        return new IllegalArgumentException("Requested news is unavailable");
    }
}
