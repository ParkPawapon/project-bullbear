package game.bullbear.application.game;

import static game.bullbear.application.game.ActiveInvestmentTest.*;
import static game.bullbear.domain.charm.ShopItem.*;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.domain.news.HeadlineCatalog.Language.TH;
import static game.bullbear.domain.news.NewsSourceId.A;
import static game.bullbear.domain.news.NewsSourceId.B;
import static game.bullbear.domain.news.NewsSourceId.C;
import static game.bullbear.domain.news.NewsSourceId.D;
import static game.bullbear.domain.stock.StockId.STABLE;
import static org.junit.jupiter.api.Assertions.*;

import game.bullbear.application.market.MarketRandom;
import game.bullbear.application.random.AddressedRandom;
import game.bullbear.domain.game.*;
import game.bullbear.domain.market.MarketEngine;
import game.bullbear.domain.news.NewsEngine;
import game.bullbear.domain.news.NewsTuning;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CharmShopIntegrationTest {
    @Test
    void shopReadLocalizesTheSameOfferAndUsesPurchaseValidationWithoutCharging() {
        var session = session(77, 10);
        var key = session.start(RUN).key();
        var before = session.openFirstRound(key);
        var en = session.charmShop(EN);
        var th = session.charmShop(TH);
        var slot = en.slots().getFirst();
        var offer = slot.offer().orElseThrow();
        assertEquals(FACT_LENS.id(), offer.id());
        assertTrue(offer.consumable());
        assertEquals(offer.id(), th.slots().getFirst().offer().orElseThrow().id());
        assertNotEquals(offer.name(), th.slots().getFirst().offer().orElseThrow().name());
        assertEquals(before, session.view().orElseThrow());
        assertThrows(UnsupportedOperationException.class, () -> en.slots().clear());
        var bought = session.buyCharm(key, en.revision(), slot.id(), offer.id());
        assertEquals(offer.specialAfterPurchase().orElseThrow(), bought.special());
        assertTrue(session.charmShop(EN).slots().getFirst().offer().isEmpty());
        assertEquals(1, session.charmShop(EN).ownedTruthLenses());
    }

    @Test
    void earnsSpecialOnTheRealSettlementPathThenBuysFromTheNewEdition() {
        for (long seed = 0; seed < 128; seed++) {
            var session = session(seed, 0);
            var key = session.start(RUN).key();
            session.openFirstRound(key);
            var settled =
                    session.confirmInvestment(
                            key, new Investment.Allocation(Map.of(STABLE, new CoinAmount(1000))));
            var offers = session.view().orElseThrow().shop();
            for (int index = 0; index < offers.slots().size(); index++) {
                var offer = offers.slots().get(index);
                if (offer.isEmpty()
                        || valueOf(offer.orElseThrow().value()).price().units()
                                > settled.reward().units()) {
                    continue;
                }
                var item = valueOf(offer.orElseThrow().value());
                var bought =
                        session.buyCharm(
                                key, offers.revision(), new Shop.SlotId(index + 1), item.id());
                assertEquals(
                        settled.reward().units() - item.price().units(), bought.special().units());
                assertEquals(settled.walletAfterSettlement(), bought.wallet());
                assertEquals(1, bought.charms().size() + bought.truthLenses().size());
                return;
            }
        }
        fail("Expected a seed with a real reward and an affordable offer");
    }

    @Test
    void settlementPaysTheFrozenBonusAndAwardsSpecialFromFinalProfit() {
        for (long seed = 0; seed < 128; seed++) {
            var session = session(seed, 10);
            var before = session.openFirstRound(session.start(RUN).key());
            var offer = java.util.Optional.of(PROFIT_SINGLE.id());
            int index = before.shop().slots().indexOf(offer);
            if (index < 0) {
                continue;
            }
            var bought =
                    session.buyCharm(
                            before.key(), 0, new Shop.SlotId(index + 1), offer.orElseThrow());
            var result =
                    session.confirmInvestment(
                            before.key(),
                            new Investment.Allocation(Map.of(STABLE, new CoinAmount(1000))));
            long base = result.stocks().stream().mapToLong(stock -> stock.returned().units()).sum();
            long expected = Math.max(0, base - 1000) / 5;
            assertEquals(expected, result.charmBonus().units());
            assertEquals(base + expected, result.returned().units());
            assertEquals(REWARDS.award(base + expected - 1000), result.reward());
            assertEquals(bought.special().plus(result.reward()), result.specialAfterSettlement());
            if (expected > 0) {
                return;
            }
        }
        fail("Expected a profitable single holding with Diamond Hands");
    }

    @Test
    void accessUnlocksOnlyOneSourceAndDoesNotChangeTheFrozenMarket() {
        for (long seed = 0; seed < 128; seed++) {
            var left = session(seed, 10);
            var before = left.openFirstRound(left.start(RUN).key());
            var offer = java.util.Optional.of(ACCESS_1.id());
            int index = before.shop().slots().indexOf(offer);
            if (index < 0) {
                continue;
            }
            var right = session(seed, 10);
            var control = right.openFirstRound(right.start(RUN).key());
            var after =
                    left.buyCharm(before.key(), 0, new Shop.SlotId(index + 1), offer.orElseThrow());
            assertEquals(Set.of(A, B, C, D), after.visibleSources());
            assertTrue(after.visibleNews().containsAll(before.visibleNews()));
            assertEquals(
                    left.current(EN).planningNews().orElseThrow().articles().stream()
                            .map(a -> a.claim())
                            .toList(),
                    after.visibleNews());
            var allocation = new Investment.Allocation(Map.of(STABLE, new CoinAmount(1000)));
            var bought = left.confirmInvestment(before.key(), allocation);
            var plain = right.confirmInvestment(control.key(), allocation);
            assertEquals(plain.stocks(), bought.stocks());
            return;
        }
        fail("Expected at least one offer for the first access charm");
    }

    @Test
    void buysWithSpecialOnlyAndRotatesAfterSettlement() {
        var session = session(77, 10);
        var start = session.start(RUN);
        var key = start.key();
        var before = session.openFirstRound(key);
        var slot = new Shop.SlotId(2);
        var offer = before.shop().slots().get(1).orElseThrow();
        var after = session.buyCharm(key, before.shop().revision(), slot, offer);
        var item = valueOf(offer.value());
        assertEquals(before.wallet(), after.wallet());
        assertEquals(before.bank(), after.bank());
        assertEquals(10 - item.price().units(), after.special().units());
        assertEquals(offer, after.charms().getFirst().definitionId());
        assertTrue(after.shop().slots().get(1).isEmpty());
        assertEquals(before.shop().revision(), after.shop().revision());
        assertThrows(GameRejection.class, () -> session.buyCharm(key, 0, slot, offer));
        assertEquals(after, session.view().orElseThrow());
        session.confirmInvestment(
                key, new Investment.Allocation(Map.of(STABLE, new CoinAmount(500))));
        var result = session.current(EN);
        assertEquals(1, result.game().shop().revision());
        assertFalse(
                result.game().shop().slots().stream()
                        .flatMap(java.util.Optional::stream)
                        .anyMatch(offer::equals));
        assertThrows(GameRejection.class, () -> session.retrySettlement(key));
        assertEquals(result, session.current(EN));
    }

    @Test
    void lensChargesOnceAndRevealsOnlyOneVisibleArticleWithoutChangingSettlement() {
        long seed = 77;
        var session = session(seed, 10);
        var key = session.start(RUN).key();
        session.openFirstRound(key);
        var purchased = session.buyCharm(key, 0, new Shop.SlotId(1), FACT_LENS.id());
        var unit = purchased.truthLenses().getFirst();
        assertEquals(9, purchased.special().units());
        assertTrue(purchased.charms().isEmpty());
        var before = session.current(EN);
        var news = before.planningNews().orElseThrow();
        assertTrue(news.investigations().isEmpty());
        var handle = news.articles().getFirst().claim().id();
        var market = new MarketEngine(MARKET);
        var prepared = market.prepare(market.initial(RUN), key, new MarketRandom(seed, MARKET));
        var newsRules = NewsTuning.provisional();
        var draws = new AddressedRandom("bullbear-news-rng-v1", seed, newsRules.fingerprint());
        var canonical = new NewsEngine(newsRules).prepare(prepared, draws::draw);
        var hidden =
                canonical.articles().stream()
                        .filter(report -> !ACCESS.contains(report.claim().source()))
                        .findFirst()
                        .orElseThrow()
                        .claim()
                        .id();
        for (var inaccessible : List.of(hidden, new NewsClaim.Id("missing"))) {
            assertEquals(
                    GameRejection.Reason.CLAIM_UNAVAILABLE,
                    assertThrows(
                                    GameRejection.class,
                                    () -> session.investigate(key, unit, inaccessible, EN))
                            .reason());
        }
        assertThrows(
                GameRejection.class,
                () -> session.investigate(key, new CharmDefinition.InstanceId(999), handle, EN));
        assertEquals(before, session.current(EN));
        var observation = session.investigate(key, unit, handle, EN);
        var after = session.current(EN);
        assertEquals(handle, observation.article().claim().id());
        assertTrue(after.game().truthLenses().isEmpty());
        assertEquals(List.of(observation), after.planningNews().orElseThrow().investigations());
        assertEquals(before.newsHistory(), after.newsHistory());
        assertThrows(GameRejection.class, () -> session.investigate(key, unit, handle, EN));
        assertEquals(after, session.current(EN));
        var control = session(seed, 10);
        control.openFirstRound(control.start(RUN).key());
        var allocation = new Investment.Allocation(Map.of(STABLE, new CoinAmount(1000)));
        var result = session.confirmInvestment(key, allocation);
        assertEquals(control.confirmInvestment(key, allocation).stocks(), result.stocks());
        assertTrue(result.observations().observations().contains(observation));
        assertTrue(session.current(EN).planningNews().isEmpty());
        assertThrows(GameRejection.class, () -> session.investigate(key, unit, handle, EN));
    }

    @Test
    void insufficientSpecialLeavesStateUntouched() {
        var session = session(77, 0);
        var key = session.start(RUN).key();
        var before = session.openFirstRound(key);
        var offer = before.shop().slots().getFirst().orElseThrow();
        assertEquals(
                GameRejection.Reason.INSUFFICIENT_SPECIAL,
                assertThrows(
                                GameRejection.class,
                                () -> session.buyCharm(key, 0, new Shop.SlotId(1), offer))
                        .reason());
        assertEquals(before, session.view().orElseThrow());
    }

    @Test
    void appliesBankCreditAndCarriesThePurchasedCharmPastStageClose() {
        var session = session(77, 10);
        var first = session.openFirstRound(session.start(RUN).key());
        var key = first.key();
        var bank = new CoinAmount(500);
        var deposited = session.deposit(key, bank, "shop-bank-deposit");
        assertEquals(bank, deposited.bank());
        assertEquals(deposited, session.deposit(key, bank, "shop-bank-deposit"));
        assertEquals(first.special(), deposited.special());

        var offers = session.charmShop(EN);
        var lensSlot = offers.slots().getFirst();
        var passiveSlot = offers.slots().get(1);
        var lens = session.buyCharm(key, offers.revision(), lensSlot.id(), FACT_LENS.id());
        var purchased =
                session.buyCharm(
                        key,
                        offers.revision(),
                        passiveSlot.id(),
                        passiveSlot.offer().orElseThrow().id());
        assertEquals(bank, purchased.bank());
        assertEquals(deposited.wallet(), purchased.wallet());
        var article = session.current(EN).planningNews().orElseThrow().articles().getFirst();
        var observation =
                session.investigate(key, lens.truthLenses().getFirst(), article.claim().id(), EN);
        var allocation = new Investment.Allocation(Map.of(STABLE, new CoinAmount(1)));
        assertTrue(
                session.confirmInvestment(key, allocation)
                        .observations()
                        .observations()
                        .contains(observation));

        for (int round = 2; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
            var entry = session.continueRound(key);
            key = entry.key();
            var opened = session.openRound(key);
            var credit = session.financialView().lastEntryCredit().orElseThrow();
            assertEquals(new CoinAmount(10), credit.interest());
            assertEquals(new CoinAmount(20), credit.minimumIncome());
            assertEquals(entry.wallet().plus(credit.total()), opened.wallet());
            assertTrue(session.current(EN).planningNews().orElseThrow().investigations().isEmpty());
            session.confirmInvestment(key, allocation);
        }

        var nextStage = session.closeStage(key);
        assertEquals(2, nextStage.key().stage());
        assertEquals(purchased.charms(), nextStage.charms());
        assertTrue(nextStage.truthLenses().isEmpty());
        assertEquals(bank, nextStage.bank());
        var opened = session.openRound(nextStage.key());
        assertEquals(nextStage.wallet().plus(new CoinAmount(30)), opened.wallet());
    }

    private static GameSession session(long seed, long special) {
        var rules =
                new GameRules(
                        List.of(10L, 20L, 30L, 40L, 50L, 60L, 70L).stream()
                                .map(CoinAmount::new)
                                .toList(),
                        new CoinAmount(1000),
                        new SpecialCurrencyAmount(special),
                        ACCESS,
                        4,
                        3);
        return GameSession.withCharmShop(rules, seed, MARKET, NewsTuning.provisional(), REWARDS);
    }
}
