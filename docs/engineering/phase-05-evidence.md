# Phase 05 verification evidence

Verification date 2026-12-06 (Asia/Bangkok). Status `COMPLETE_LOCAL_WITH_EXTERNAL_PENDING`. Source baseline `e2f1c5b23630e3fd11543aea0a0a9c8f9f4df8de`. The original `GAME_DESIGN.md` SHA-256 at entry and closure is `b604fb3ea4ae95ac3942f52fdd089cf4d06dfc39d1a9820288ff96b20bfc06d0`. The Git index is empty and the existing Wrapper comment and editor directory were present before this phase.

## Prerequisites and scope

| Contract | Baseline finding and Phase 05 use |
|---|---|
| Run and money | Verified `GameSession`, `GameRun`, `RoundKey`, positive `Investment.Commitment`, immutable snapshots and `GameRun.settle`. Reused the checked ledger and deposit paths. |
| Market | Verified accepted predecessor, preparation, five effective returns and bounded history in `MarketEngine` and `MarketSession`. Phase 05 consumes the effective return of the accepted successor. |
| News | Verified the Phase 04 real frozen edition, full signed impacts, authorized observations and bounded history. Only the owning proposal can produce the detached successor. |
| Shop | Verified `Shop.Rotation`, revision and complete replacement. The baseline had no default authored shop pool. The headless command rotates a supplied catalog and leaves an empty catalog unavailable. Catalog fixtures in tests are synthetic. |
| Round entry | Verified that the starting wallet covers round one. Later rounds use the trusted entry-credit contract and fixture inputs until Phase 06 supplies the production calculation. |
| Build | Windows x64 Temurin 21.0.12+8 and Gradle Wrapper 9.9.3. Before changes, `clean check --no-build-cache` passed 314 tests. |

The desktop uses the existing preview. The headless first round uses actual market/news and finance. The checked multi-round tests and experiment use supplied test entry conditions. No payout comes from a test-supplied or desktop placeholder outcome.

## Build and local runtime

Windows `gradlew.bat --console=plain --no-build-cache clean check build :desktop:installDist :desktop:archiveAppImage` passed with 55 executed tasks. Spotless, `verifyArchitecture`, JaCoCo thresholds and the eight configured high-confidence SpotBugs jobs passed. The installed Java launcher and bundled Windows app-image each produced `FOUNDATION_SMOKE_OK` with an isolated preference directory.

Ubuntu 26.04 x64 under WSL used a separate exported source tree and Temurin 21.0.12+8 with the published SHA-256 verified before extraction. `./gradlew --no-daemon --console=plain --no-build-cache clean check build :desktop:installDist` passed with 51 executed and one up-to-date task. The installed launcher produced `FOUNDATION_SMOKE_OK` under WSLg. Its 352-test counts matched Windows and the non-timing replay reports matched line for line. [Adoptium release](https://github.com/adoptium/temurin21-binaries/releases/tag/jdk-21.0.12%2B8)

| Module | Tests | Failures/errors/skips | Covered lines |
|---|---:|---:|---:|
| Domain | 97 | 0 | 1389/1400 |
| Application | 29 | 0 | 430/453 |
| Presentation | 201 | 0 | 444/2669 |
| Desktop | 25 | 0 | 174/260 |
| Total | **352** | **0** | |

Windows conventional ZIP SHA-256 `e3637a45a7b2aa8de9060b399c2df8ac0e8638659c1e7db58415132bec67bc7a`. Windows bundled app-image ZIP SHA-256 `ee900db64f3aea8d1849b031d10cc265e3e9f00f2fc731bcc44028406a002182`. These hashes identify the measured candidates.

Independent native Linux, macOS arm64 and x64, ARM64, a GitHub Actions run for this change, native installers and signing/notarization require external verification. See [platform support](../foundation/platform-support.md).

## Requirement and failure coverage

| Phase 05 coverage | Evidence |
|---|---|
| INV-01, 02, 12 · allocation and risk | `ActiveInvestmentTest.draftExposureIsPureAndConfirmationRechecksSpendableCoin`, `PortfolioPayoutTest.rejectsMalformedMoneyAndKeepsLongRangeIntermediatesExact`, and the existing domain value tests. Tests preserve planning on invalid, over-budget and stale commands. |
| INV-03, 04, 05, 13 · real market and news | `realFrozenHiddenNewsAffectsSettlementButDoesNotAppearInPublicReadModels`, `sameSeedReplaysAcrossAllocationOrderVisibilityAndLanguage`, and `effectiveCapsDriveMoneyAndFinalDepositPrecedesCampaignAssessment`. Actual hidden influence changes the market relative to a test-only visible control. Public projection excludes hidden IDs, text and effects. |
| INV-06, 07, 08 · arithmetic | `PortfolioPayoutTest` covers one- and multi-stock fixtures, exact residual order, configured reward thresholds, zero and total-loss edges, maximum amounts, and a 10,000-case independent decimal oracle. |
| INV-09, 10, 11 · transaction/provenance | `realMarketAndLedgerFailuresRetainTheSameCommitmentAndNoAcceptedChanges`, `concurrentConfirmationsCanPublishOnlyOneResult`, `detachedAcceptancePreservesTheLiveOwnerUntilItsSuccessorIsChosen`, and the prior domain failed-settlement/shop tests. Witness failures are actual configured market index exhaustion, payout overflow, wallet overflow and special-balance overflow. They preserve the lock, prior accepted history, and offer revision without crediting the wallet or special balance. Duplicate acceptance and foreign candidates are rejected. |
| INV-14, 15 · boundaries | The final-deposit test uses genuine accepted settlements, supplied test entry credits and an exact bank/goal match. The empty-catalog test verifies unavailable offers and no fabricated rotation. Phase 06 owns entry policy and Phase 07 owns purchase/effects. |
| INV-16–18 · replay, portability and bounds | The deterministic corpus, bounded market/news structures, retained single result, existing Phase 04 eviction coverage, build/package gates and measured performance below. |

The live engines are deterministic, and configuration cannot change during a lock. The natural numerical faults tested here remain unsuccessful on an unchanged retry. Detached acceptance tests also verify that rejecting a foreign proposal allows the valid owner proposal to be staged. No test-only switch or callback is installed in the production transaction.

## Deterministic diagnostics

On Windows, compile test classes and invoke the diagnostics directly:

```powershell
.\gradlew.bat :application:testClasses
$cp = 'application/build/classes/java/test;application/build/classes/java/main;domain/build/classes/java/main'
java -Xmx384m -cp $cp game.bullbear.application.game.InvestmentExperiment
java -Xmx384m -cp $cp game.bullbear.application.game.InvestmentExperiment --benchmark
```

On POSIX use `./gradlew` and colon separators. The replay uses seeds 0–499 and 21 rounds per seed, with real equal-weight settlements. Eight strategy checks use the same accepted market moves. Each counterfactual stake is picked using public inputs and an independent `BigDecimal` arithmetic oracle validates the results. The fixture supplies test-only opening funds, fixed deposits and later-round entry amounts. Its market fingerprint is `44030c16db9dfd0ebd240bc040753e473c6edfd7ab98434e44987285a6e44fa9` and its news fingerprint is `12db881ca199d79a4cbb0aaae4fa38e194753d2810321939784b97ccf06d0913`.

- **10,500** real accepted rounds and **84,000** strategy oracle cases, with zero hard invariant violations or numerical failures in this corpus. Replay SHA-256 `4115aa4c04068684c785a6699c75d294b5df1e4e696f1bbd1ee39ea101f36068`. Maximum wallet 100,856 Coin, maximum observed index 9,128,840,059,857 ticks, and up to 21 retained editions or market rounds per fixture run.
- At a common 1,000 Coin stake, the equal strategy had 5,321 positive, 52 zero and 5,127 negative outcomes. Its p5/p50/p95 settled net Coin were −105/1/100. The higher-volatility single-stock comparison spread was −204/−1/193. The equal strategy produced 4,383 cases with a positive leg but negative net result and tracked 2,049 repeated positive remainders. Shared exposure still permits joint losses.
- The one-Coin Stable case settled to break-even all 10,500 times, including 5,251 raw gains and 5,245 raw losses. The full-wallet sensitivity check reached the provisional reward cap 4,715 times. These are observations for tuning in Phases 06 and 07.
- Windows benchmark with 1,000 warm-up and 9,500 measured rounds, Temurin 21, `-Xmx384m`. Confirmation p50/p95/p99/max was 11,700/34,900/62,600/1,874,200 ns. The standalone equal-portfolio payout was 1,100/2,900/6,000/238,700 ns. Confirmation includes real market/news, preflight and ledger publication. These diagnostics do not impose timing thresholds. Allocation is bounded to five stocks, a single pending context, one latest accepted result and the existing history caps. Linux/native heap pressure and campaign balancing were outside the measurement.

## Integrity and handoff

The existing OSV inventory query completed against 227 Maven coordinates and returned zero known advisory matches. Its scope covers the configured Maven inventory. Gitleaks 8.30.1 found zero leaks in the 21 changed Phase 05 source, test and documentation files. `jdeps -s` reports only `java.base` for domain and `java.base` plus domain for application. The application JAR excludes the diagnostic runner and tests. Dependency versions, lockfiles, verification metadata and CI policy are preserved. GitHub Actions run `47617605997` belongs to the baseline.

[Architecture](../architecture/investment-settlement.md) · [Decisions and next phases](../design/phase-05-investment-decisions.md) · [Original design traceability](../design/traceability.md)
