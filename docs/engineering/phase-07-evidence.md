# BB-P07 · Charm shop and investigation integration

## Integration with Phase 06

The two original Phase 07 commits were replayed on main at 82ed6e7. The shop uses the same GameRun as banking. GameSession.openRound retains the Phase 06 credit policy and prepares news from the current passive effects. The integration test opens a round, deposits Coin, purchases a passive charm and a Truth Lens, reveals a visible report, settles three investments and verifies cumulative bank credit and charm carry into stage two.

The original branch evidence below describes the earlier base. Catalog tuning, campaign balance and connecting the desktop preview to the live session remain open.

The integration candidate, including the UI fixes from PR #80, passed all 448 tests and the Gradle architecture, coverage, formatting and static analysis gates on Windows x64 with Temurin 21.0.12. The desktop launcher smoke printed FOUNDATION_SMOKE_OK. GAME_DESIGN.md matched the original SHA-256.

## Original branch evidence

**Partial delivery** · Windows x64 · 2026-12-07 (Asia/Bangkok)

## Baseline

The first work pass used main at `48b554a` and verified 314 tests. The Phase 05 branch subsequently became available. This integration builds on `bf045eec524460e98cc1e9acd0d51c92713ab911` from `feature/phase-05-investment-settlement`. Its upstream evidence records 352 tests. The initial checkout had no staged changes. This delivery stages only the Phase 07 code, tests and this report.

Phase 05 provides a serialized GameSession, prepared news and market, PortfolioPayout, trusted reward policy, retry and shop rotation acceptance. Phase 06 banking remains pending. GameSession can open the first round without caller-supplied income and retains the trusted later-round credit seam. The full-wallet deposit hazard, interest, minimum income and stage progression verification remain Phase 06 dependencies.

GAME_DESIGN.md SHA-256 before and after was `B604FB3EA4AE95AC3942F52FDD089CF4D06DFC39D1A9820288FF96B20BFC06D0`. Wrapper, lock files, verification metadata and coverage thresholds are unchanged.

## Delivered

| Area | Implementation |
|---|---|
| Catalog | ShopItem contains 18 provisional passives and one Truth Lens with bilingual text, price and rarity. Defensive, focus, bank and temporary-access variants are deferred. |
| Purchase | GameSession.withCharmShop enables the headless shop. GameRun owns price lookup, stable phase guard, round and offer checks, duplicate and capacity limits, special debit and slot vacancy. A separate two-slot Truth Lens inventory follows the PDF candidate. Purchases debit special currency. Existing GameSession construction retains Phase 05 behavior. |
| Rotation | ShopOffers calls ShopSampler for this catalog. Independent addressed draws, canonical IDs, tier weights 50/28/15/6, no duplicates or owned passives, and empty slots when exhausted. Rotation publishes with accepted payout. |
| News | An access charm extends the current safe projection from the frozen edition. Locked sources are resolved against the original initial-source set. Count, credibility and gain are read at the next preparation. Previously accepted history stays unchanged. Count is capped at edition capacity, credibility preserves higher base values and relative gain is bounded by the existing market impact limit. |
| Investment | Lock freezes eligible bonus using exact allocation ratios. Apply a maximum 3000 bps to strictly positive base net Coin profit, floor once, preserve per-stock returns and expose the separate increment. Award special once from final net profit using the Phase 05 reward policy. |
| Investigation | GameSession.investigate requires planning, current round, a visible unresolved handle and an owned unit. It prepares a bounded observation, consumes one unit on the original run and publishes the observation under the session lock. A reveal applies only to its article handle. Hidden and missing handles share a rejection reason. Active observations clear with acceptance and subsequent preparation. Market input, reputation and accepted history use their existing paths. |
| Preview | GameSession.charmShop localizes current offers and reports price, remaining special or a rejection reason, inventory counts and capacity. Preview and purchase use the same aggregate checks. |

The catalog and thresholds are provisional. Review pricing, reward interaction and news tuning before merge.

## Verification

Microsoft JDK 21.0.13.1, checked-in Gradle 9.9.3 on Windows x64. The latest local `gradlew.bat --offline clean check` passed architecture, tests, Spotless, SpotBugs and JaCoCo. There were 366 tests with zero failures, errors or skips (101 domain, 39 application, 201 presentation, 25 desktop).

- CharmShopIntegrationTest exercises real reward-to-purchase, currency separation, stale and insufficient special rejection, once-only rotation, access projection without changing frozen market outcomes, separate profit bonus and reward accounting, read-only localized purchase quotes and the charged lens. Lens checks cover hidden, missing and invalid handles or units, repeat use, closed round, unchanged history before acceptance and unchanged market returns.
- CharmEffectsTest compares 10,001 payouts to a BigDecimal oracle and tests concentration boundaries, stacking and overflow.
- ShopSamplerTest verifies catalog-order independence over 1,000 revisions. With the full catalog, seed 77 first-slot counts over revisions 0–9999 were 5090 common, 2815 uncommon, 1524 rare and 571 epic. These sample counts describe offer generation before ownership filtering.
- Gitleaks 8.30.1 found no secrets in the final domain/src and application/src working trees. The earlier Windows foundation launcher and OSV checks applied to the first pass. Hosted CI, final platform smoke and refreshed dependency advisory checks remain pending.

```powershell
.\gradlew.bat clean check
.\gradlew.bat :application:test --tests '*CharmShopIntegrationTest' --tests '*ShopSamplerTest' :domain:test --tests '*CharmEffectsTest'
Get-FileHash GAME_DESIGN.md
```

## Remaining

A full legal stage with accepted banking, campaign/endless replay, injected-failure and race coverage for investigation, and balance trials remain open. Reconcile Phase 06 with the same GameRun before claiming a full vertical slice, and obtain design and independent review before sign-off.
