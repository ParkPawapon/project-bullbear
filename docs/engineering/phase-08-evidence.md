# Phase 08 verification

## Baseline

Windows x64, Temurin 21.0.12+8 and Gradle Wrapper 9.9.3. The isolated checkout started clean at `df6c87e81668382a01f159f3f301be86c596b7df` on `feature/phase-08-progression`. This includes Phase 06 (`82ed6e7`), Phase 07 and the integrated UI fixes. The original checkout had a local Gradle Wrapper edit and untracked editor and submission files.

`gradlew.bat --console=plain clean check` exited 0 on the base, using the local Gradle cache. The XML reports contain 448 passing tests (160 domain, 50 application, 213 presentation and 25 desktop), with no failures, errors or skips. Original design SHA-256 is `b604fb3ea4ae95ac3942f52fdd089cf4d06dfc39d1a9820288ff96b20bfc06d0`.

## Shared contracts

| Contract | Owning code | Baseline coverage | State |
|---|---|---|---|
| Identities, five stocks, goals and decisions | `domain.game.RoundKey`, `StockId`, `GameRules`, `GameRun` | `ValueContractsTest`, `GameRunTest` | VERIFIED |
| Lock, settlement, market acceptance and retry | `application.game.GameSession`, `domain.game.GameRun`, `PortfolioPayout`, `application.news.NewsRoundSession` | `ActiveInvestmentTest` | VERIFIED |
| Frozen news, hidden contributions and access | `application.news.NewsRoundSession`, `domain.news.NewsEngine` | `NewsRoundSessionTest`, `NewsEntitlementIntegrationTest` | VERIFIED |
| Opening credit, irreversible deposits and positive planning reserve | `application.game.GameSession`, `FinancialView`, `domain.economy.RoundCreditCalculator` | `BankingEconomySessionTest` | VERIFIED |
| Shop rotation, passive preparation/commitment effects and charged reveal | `application.game.GameSession`, `ShopOffers`, `domain.game.GameRun`, `CharmEffects` | `CharmShopIntegrationTest`, `ShopSamplerTest`, `CharmEffectsTest` | VERIFIED |
| Safe projections | `GameSnapshot`, `InvestmentView`, `NewsView`, `FinancialView`, `CharmShopView` | Session, news, banking and shop integration tests | VERIFIED |
| Economy/market/news identity | `EconomyRules`, `MarketRules`, `NewsRules` fingerprints | Existing engine tests and replay experiments | VERIFIED |
| Release Normal goals and starting configuration | `GameRules` is supplied by callers. Committed goal schedules are in test/experiment code. | No approved desktop composition | MISSING |
| Boss runtime inputs, portable replay envelope and live desktop adapter | The desktop uses the existing preview scene state | Existing deterministic diagnostics are not a player replay or live desktop adapter | MISSING |

The desktop continues to own window and render resources. Application coordinates existing commands; the domain owns balances and lifecycle. Approval of candidate content and tuning is open. Baseline author and economy test fixtures do not establish a released Normal balance.

## Local implementation

| Task | Verified evidence | Pending |
|---|---|---|
| BB-P08-01–04 | Existing Phase 06/07 contracts mapped. Normal goals, seven profiles, English/Thai briefings and bounded preparation logic verified by `DesktopCampaignTest` and `StagePressureTest`. | Human review of pressure and goals. |
| BB-P08-05–08 | Real three-round finalization, 21-round victory, endless entry/failure/finish, aggregate accounting, restart and explicit numeric-limit acceptance verified. | Exceptional market-index exhaustion still follows the prior locked-settlement retry contract. |
| BB-P08-09 | A 99-command typed recording/replay recomputes a controlled seven-stage win and one endless round using Normal pressure. It includes a purchase, reveal and stale/rejected commands. | No user replay files or private-state equality claim. |
| BB-P08-10 | Installed Windows launcher smoke uses pointer and typed-key events against the real Scene2D campaign. It completes three real settlements, deposits 150 Coin, opens the shop and closes stage one into the stage-two briefing. It also renders the original walkthrough. | English desktop typography. Thai stage/briefing data is available in the application; Thai shaping is pending. |
| BB-P08-11 | 8,000 production-policy simulations, 164,412 accepted settlements and verified accounting invariants. See [balance report](../design/phase-08-balance-report.md). | Human playtest, broader strategy coverage and deep endless balance. |
| BB-P08-12 | Optional persistent history, achievements and seed challenges are deferred. | Approval and scope selection. |
| BB-P08-13–14 | Clean Windows gate, installed-launcher smoke, source integrity and application/API documentation. | Hosted CI, macOS and independent platform/player review. |

## Windows verification

- `gradlew.bat --console=plain --no-build-cache clean check :desktop:installDist` exited 0. XML totals were **461 passed**, 0 failed, 0 errors and 0 skipped (165 domain, 56 application, 213 presentation, 27 desktop).
- `gradlew.bat --console=plain :desktop:run --args=--smoke-test` and the installed `desktop/build/install/bullbear/bin/bullbear.bat --smoke-test` each printed `FOUNDATION_SMOKE_OK`.
- `python .github/scripts/audit_dependencies.py` found zero known advisories in the configured 227 Maven coordinates. The wrapper, dependency locks, verification pins and gate thresholds were preserved.
- The controlled replay at seed 77 used configuration ID `000f7fbd13527f6d9b577943483fc4b3e27dd751c1305c6c79ab705a1df5ae26` and receipt SHA-256 `2f1cf1d8aa5b9385132dd78982b3c30c7de3a3c3715d2f6a53112125187c6097`.
- `GAME_DESIGN.md` retained its original byte hash. Phase 08 changes are local to the isolated worktree.

## Ubuntu WSLg and source integrity

- Ubuntu 26.04 x64 under WSL used a separate exported source tree and verified Temurin 21.0.12+8 against the vendor SHA-256. `./gradlew --no-daemon --console=plain --no-build-cache clean check :desktop:installDist` exited 0 with **461 tests passed**, 0 failures, 0 errors and 0 skips.
- `LIBGL_ALWAYS_SOFTWARE=1 desktop/build/install/bullbear/bin/bullbear --smoke-test` printed `FOUNDATION_SMOKE_OK`. The WSL replay used the same 99 commands and returned the same configuration and receipt digests as Windows.
- Gitleaks 8.30.1 found no leaks when scanning the exported source tree. The scan excluded VCS metadata, build outputs, editor settings and the separate course submission files.

## Handoff

The Windows build can play the live Normal loop. The Phase 09 owner can use [the command and projection map](../architecture/progression-and-replay.md). Human balance and accessibility, remaining Thai desktop presentation and unavailable external validation stay open.
