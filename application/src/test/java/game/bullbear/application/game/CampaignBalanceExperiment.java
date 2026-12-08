package game.bullbear.application.game;

import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.stock.StockId.STABLE;

import game.bullbear.domain.economy.EconomyTuning;
import game.bullbear.domain.game.CampaignTuning;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.NewsClaim;
import game.bullbear.domain.game.PortfolioPayout;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.NewsTuning;
import game.bullbear.domain.stock.StockId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Paired calibration and validation using the production Normal rules and player-safe inputs. */
public final class CampaignBalanceExperiment {
    private enum Strategy {
        DEPOSIT_ONLY,
        EQUAL_WEIGHT,
        VISIBLE_SIGNAL,
        SIGNAL_AND_CHARMS
    }

    private CampaignBalanceExperiment() {}

    public static void main(String[] args) {
        int seeds = args.length == 0 ? 500 : Integer.parseInt(args[0]);
        if (seeds < 1 || seeds > 2_000) {
            throw new IllegalArgumentException("Use between 1 and 2000 seeds per split");
        }
        System.out.println(
                "schedule,split,policy,n,wins,accepted_rounds,purchases,reveals,"
                        + "bank_p10,bank_p50,bank_p90,net_p10,net_p50,net_p90,stage_failures_1_to_7");
        for (var schedule : StageProfile.Schedule.values()) {
            for (int start : new int[] {0, 10_000}) {
                for (var strategy : Strategy.values()) {
                    experiment(schedule, strategy, start, seeds);
                }
            }
        }
    }

    private static void experiment(
            StageProfile.Schedule schedule, Strategy strategy, int start, int seeds) {
        long[] banks = new long[seeds];
        long[] profits = new long[seeds];
        int[] failures = new int[RoundKey.CAMPAIGN_STAGES];
        int wins = 0;
        int purchases = 0;
        int reveals = 0;
        int rounds = 0;
        for (int i = 0; i < seeds; i++) {
            var result = run(schedule, strategy, start + i);
            banks[i] = result.bank();
            profits[i] = result.profit();
            purchases += result.purchases();
            reveals += result.reveals();
            rounds += result.rounds();
            if (result.failedStage() == 0) {
                wins++;
            } else {
                failures[result.failedStage() - 1]++;
            }
        }
        Arrays.sort(banks);
        Arrays.sort(profits);
        System.out.printf(
                Locale.ROOT,
                "%s,%d,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%s%n",
                schedule,
                start,
                strategy,
                seeds,
                wins,
                rounds,
                purchases,
                reveals,
                quantile(banks, 10),
                quantile(banks, 50),
                quantile(banks, 90),
                quantile(profits, 10),
                quantile(profits, 50),
                quantile(profits, 90),
                Arrays.toString(failures).replace(", ", "/"));
    }

    private static RunResult run(StageProfile.Schedule schedule, Strategy strategy, long seed) {
        var rules = CampaignTuning.normal();
        var game =
                GameSession.withCharmShop(
                        rules,
                        seed,
                        MarketTuning.provisional(),
                        NewsTuning.provisional(),
                        PortfolioPayout.RewardPolicy.provisional(),
                        EconomyTuning.provisional(),
                        schedule);
        var state = game.start(new RunId(1));
        int purchases = 0;
        int reveals = 0;
        int rounds = 0;
        long profit = 0;
        while (state.phase() == GamePhase.ROUND_ENTRY) {
            var key = state.key();
            var before = game.openRound(key);
            var credit = game.financialView().lastEntryCredit().orElseThrow();
            check(state.wallet().plus(credit.total()).equals(before.wallet()), "entry credit");
            check(before.wallet().units() > 0, "planning wallet");
            if (strategy == Strategy.SIGNAL_AND_CHARMS) {
                var shop = game.charmShop(EN);
                var candidate =
                        shop.slots().stream()
                                .filter(
                                        slot ->
                                                slot.offer().isPresent()
                                                        && slot.offer()
                                                                .orElseThrow()
                                                                .rejection()
                                                                .isEmpty())
                                .min(
                                        Comparator.comparingLong(
                                                slot ->
                                                        slot.offer()
                                                                .orElseThrow()
                                                                .price()
                                                                .units()));
                if (candidate.isPresent()) {
                    var slot = candidate.orElseThrow();
                    var offer = slot.offer().orElseThrow();
                    var bought = game.buyCharm(key, shop.revision(), slot.id(), offer.id());
                    check(
                            bought.wallet().equals(before.wallet())
                                    && bought.bank().equals(before.bank())
                                    && bought.special()
                                            .equals(offer.specialAfterPurchase().orElseThrow()),
                            "purchase currency");
                    purchases++;
                }
                var now = game.current(EN);
                var stories = now.planningNews().orElseThrow().articles();
                var lenses = now.game().truthLenses();
                if (!lenses.isEmpty() && !stories.isEmpty()) {
                    game.investigate(key, lenses.getFirst(), stories.getFirst().claim().id(), EN);
                    reveals++;
                }
            }
            var current = game.current(EN);
            var allocation = allocation(current, strategy);
            var result = game.confirmInvestment(key, allocation);
            var settled = game.view().orElseThrow();
            profit += result.netProfit();
            rounds++;
            check(
                    result.walletAfterSettlement().units()
                            == before.wallet().units()
                                    - allocation.total().units()
                                    + result.returned().units(),
                    "settlement money");
            check(
                    settled.shop().revision() == current.game().shop().revision() + 1,
                    "shop revision");
            check(result.netProfit() > 0 || result.reward().units() == 0, "reward sign");

            long remaining = Math.max(0, settled.goal().units() - settled.bank().units());
            long deposit =
                    switch (strategy) {
                        case DEPOSIT_ONLY -> settled.wallet().units();
                        case EQUAL_WEIGHT -> settled.wallet().units() / 6;
                        case VISIBLE_SIGNAL, SIGNAL_AND_CHARMS -> settled.wallet().units() / 3;
                    };
            if (key.round() == RoundKey.ROUNDS_PER_STAGE) {
                deposit = Math.max(deposit, Math.min(remaining, settled.wallet().units()));
            }
            if (deposit > 0) {
                var deposited =
                        game.deposit(key, new CoinAmount(deposit), "round-" + key.ordinal());
                check(
                        deposited.bank().units() == settled.bank().units() + deposit
                                && deposited.wallet().units() == settled.wallet().units() - deposit,
                        "deposit");
            }
            state =
                    key.round() == RoundKey.ROUNDS_PER_STAGE
                            ? game.closeStage(key)
                            : game.continueRound(key);
        }
        var summary = game.progression(EN).orElseThrow().summary().orElseThrow();
        check(
                summary.totals().acceptedRounds() == rounds
                        && summary.totals().netProfitCoin().longValueExact() == profit,
                "summary");
        return new RunResult(
                state.phase() == GamePhase.VICTORY ? 0 : state.key().stage(),
                state.bank().units(),
                profit,
                rounds,
                purchases,
                reveals);
    }

    private static Investment.Allocation allocation(
            InvestmentView.Current state, Strategy strategy) {
        long wallet = state.game().wallet().units();
        if (strategy == Strategy.DEPOSIT_ONLY) {
            return new Investment.Allocation(Map.of(STABLE, new CoinAmount(1)));
        }
        if (strategy == Strategy.EQUAL_WEIGHT) {
            var amounts = new EnumMap<StockId, CoinAmount>(StockId.class);
            long amount = Math.min(wallet, Math.max(1, wallet / 2));
            var stocks = StockId.values();
            for (int i = 0; i < stocks.length; i++) {
                amounts.put(
                        stocks[i],
                        new CoinAmount(
                                amount / stocks.length + (i < amount % stocks.length ? 1 : 0)));
            }
            return new Investment.Allocation(amounts);
        }
        var edition = state.planningNews().orElseThrow();
        var scores = new EnumMap<StockId, Integer>(StockId.class);
        for (var article : edition.articles()) {
            int polarity = article.claim().polarity() == NewsClaim.Polarity.POSITIVE ? 1 : -1;
            for (var observation : edition.investigations()) {
                if (observation.article().claim().id().equals(article.claim().id())
                        && !observation.authentic()) {
                    polarity = -polarity;
                }
            }
            scores.merge(article.claim().stock(), polarity, Integer::sum);
        }
        StockId best = STABLE;
        for (var stock : StockId.values()) {
            if (scores.getOrDefault(stock, 0) > scores.getOrDefault(best, 0)) {
                best = stock;
            }
        }
        return new Investment.Allocation(Map.of(best, new CoinAmount(Math.max(1, wallet / 2))));
    }

    private static long quantile(long[] values, int percentile) {
        return values[(values.length - 1) * percentile / 100];
    }

    private static void check(boolean invariant, String name) {
        if (!invariant) {
            throw new IllegalStateException("Campaign accounting check failed: " + name);
        }
    }

    private record RunResult(
            int failedStage, long bank, long profit, int rounds, int purchases, int reveals) {}
}
