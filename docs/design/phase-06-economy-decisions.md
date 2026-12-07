# Phase 06 economy decisions

This record captures the Phase 06 economy contract, approved design revisions relative to Phase 02, and the Phase 07 integration seams. Provisional tuning values remain isolated in `EconomyTuning.provisional()` and are not claimed as final balanced gameplay defaults.

## Design contract decisions (E01–E15)

| ID | Status | Resolution and implementation |
|---|---|---|
| E01–E02 | Approved | Whole `CoinAmount` (`long >= 0`), signed settlement profit/loss, cumulative protected bank with zero withdrawal or negative deposit paths. |
| E03–E04 | Approved | Marginal progressive tiers computed in `BigInteger`, floored once after summing tier numerators, bounded by `interestCap`, with additive positive `minimumIncome` (`RoundCreditCalculator`). |
| E05 | Approved | Absolute round 1 (`key.ordinal() == 1`) receives zero interest and zero minimum income because starting wallet funds the opening round. Stage 2+ round 1 (`ordinal > 1`) receives eligible credit. Active `GameSession` rejects `startingCoin <= 0`. |
| E06 | Approved | Round credit is evaluated and applied inside `GameSession.openRound` once per `ROUND_ENTRY -> PLANNING` transition before planning opens. |
| E07 | Approved | Deposits are permitted only in `PLANNING` and `POST_RESULT`, subject to the Option B planning reserve rule below. |
| E08 | Approved | `GameSession.financialView()` and `GameSession.previewDeposit(...)` are strictly read-only and never mutate `GameRun` or consume market/news/shop RNG. |
| E09 | Approved | Existing `PortfolioPayout` rounding, positive-profit-only special currency `RewardPolicy`, and campaign stage goal schedule semantics remain unchanged. |
| E10 | Approved | Candidate tuning values live in `EconomyTuning.provisional()`; production/test callers supply explicit `EconomyRules` instances. |
| E11 | Approved | Duplicate/stale `openRound` or `continueRound` rejects with `WRONG_PHASE` or `STALE_INPUT` without payment; `GameSession.deposit(key, amount, requestId)` provides bounded 64-entry idempotency for retryable callers. |
| E12–E13 | Approved | Exact checked arithmetic (`ArithmeticException` mapped to `GameRejection(NUMERICAL_LIMIT)`) with zero silent clamping and zero random or wall-clock income. |
| E14–E15 | Approved | `GAME_OVER`, `VICTORY`, and `FINISHED` reject entry credits; `GameSession` never accepts player-supplied credit, interest, or next endless goal amounts. |

## Approved architecture decisions

### ADR-06-01: Planning full-deposit soft-lock resolution (Option B)

- **Context**: In Phase 02, `GameRun.deposit` allowed depositing the entire spendable wallet (`nextWallet == 0`) during both `PLANNING` and `POST_RESULT`. However, `GAME_DESIGN.md` requires three positive investments per stage (no round skipping), and round-entry income is paid only when opening the next round. Depositing to zero during `PLANNING` therefore created an unrecoverable planning deadlock.
- **Decision (Option B, user-approved)**: Reject deposits that reduce `wallet` to `0` during `PLANNING` (`GameRejection.Reason.PLANNING_RESERVE_REQUIRED`), requiring at least `1 Coin` to remain spendable for the current round's investment. Full deposits to `wallet == 0` remain legal in `POST_RESULT` (including round 3's final deposit window), because the subsequent `openRound` grants `minimumIncome` (`>= 1`) + interest to restore investability.
- **Consequences**: `GameRun.deposit`, `FinancialView.snapshot`, and `FinancialView.previewDeposit` enforce this rule consistently. `GameRunTest.wholeCoinDepositionConservesFundsAndDoesNotReserveDrafts` was updated from full planning deposit acceptance to verifying `PLANNING_RESERVE_REQUIRED` in `PLANNING` and full-wallet deposit in `POST_RESULT`.

### ADR-06-02: Minimal trusted `EndlessGoalPolicy`

- **Context**: `GameRun.closeStage` and `GameRun.chooseEndless` require a strictly increasing `CoinAmount` goal for endless stages (stage 8+), while Phase 06 rule E15 forbids accepting player-supplied goal amounts at the `GameSession` boundary.
- **Decision**: Add `EconomyRules.EndlessGoalPolicy(int growthBps, CoinAmount minimumStep)` inside `EconomyRules`. `GameSession.chooseEndless(RoundKey)` and `GameSession.closeStage(RoundKey)` (when advancing from a met endless stage) compute the next goal internally using exact `BigInteger` arithmetic (`max(floor(current * (10000 + growthBps) / 10000), current + minimumStep)`) and reject `Long.MAX_VALUE` overflow with `GameRejection(NUMERICAL_LIMIT)` while preserving the prior `VICTORY` or `POST_RESULT` state.
- **Consequences**: Endless transitions work end-to-end through production `GameSession` without adding a progression engine or accepting untrusted caller goals.

## Candidate policy values (`EconomyTuning.provisional()`)

| Parameter | Candidate value | Status |
|---|---|---|
| Version | `phase06-candidate-v1` | Provisional |
| Marginal tiers (Coin -> BPS) | `0–500 -> 200` (2%), `500–1,500 -> 300` (3%), `1,500–3,000 -> 400` (4%), `3,000–5,000 -> 500` (5%), `>5,000 -> 600` (6%) | Provisional |
| Interest cap | `300 Coin` per eligible round (reached at `6,667 Coin` bank) | Provisional |
| Minimum income | `20 Coin` additive per eligible round | Provisional |
| Maximum eligible credit | `320 Coin` per eligible round (`6,400 Coin` across 20 eligible rounds in 21-round campaign) | Provisional |
| Endless goal policy | `growthBps = 2,500` (+25%), `minimumStep = 100 Coin` | Provisional |

## Phase 07 handoff seams

- **Deposit & entry commands**: `GameSession.deposit(RoundKey, CoinAmount)`, `GameSession.deposit(RoundKey, CoinAmount, String)`, `GameSession.openFirstRound(RoundKey)`, `GameSession.openRound(RoundKey)` in [GameSession.java](file:///c:/Users/fruct/Desktop/project-bullbear/application/src/main/java/game/bullbear/application/game/GameSession.java).
- **Authoritative money & phase owner**: `GameRun` in [GameRun.java](file:///c:/Users/fruct/Desktop/project-bullbear/domain/src/main/java/game/bullbear/domain/game/GameRun.java) (`PLANNING_RESERVE_REQUIRED` in [GameRejection.java](file:///c:/Users/fruct/Desktop/project-bullbear/domain/src/main/java/game/bullbear/domain/game/GameRejection.java)).
- **Pure policy & calculator**: `EconomyRules`, `EconomyTuning`, `RoundCreditCalculator` in `domain/src/main/java/game/bullbear/domain/economy/`.
- **Safe projections & preview**: `FinancialView.Snapshot`, `FinancialView.EntryCredit`, `FinancialView.NextCreditEstimate`, `FinancialView.DepositPreview` in [FinancialView.java](file:///c:/Users/fruct/Desktop/project-bullbear/application/src/main/java/game/bullbear/application/game/FinancialView.java).
- **Special-currency reward contract**: `PortfolioPayout.RewardPolicy` (`provisional()`: 1 unit per started `100` Coin positive settled net profit, cap `10`) in [PortfolioPayout.java](file:///c:/Users/fruct/Desktop/project-bullbear/domain/src/main/java/game/bullbear/domain/game/PortfolioPayout.java) — unchanged.
- **Charm extension points for Phase 07**:
  - Information charms: hook into `GameRun.unlockSource` / visible-news count before `NewsRoundSession.prepare(key)` inside `openRound`.
  - Settlement / multiplier charms: apply inside `GameSession.acceptCommitted` before `GameRun.settle(settlement)` using a frozen snapshot of owned charms.
  - Banking charms (only if Phase 07 approves): inject via `RoundCreditCalculator` / `EconomyRules` before `openRound` applies `RoundEntry`, keeping once-only application and explicit caps.

[Banking architecture](../architecture/banking-economy.md) · [Decisions log](../architecture/decisions.md)
