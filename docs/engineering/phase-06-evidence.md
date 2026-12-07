# Phase 06 verification evidence

Verification date 2026-12-07 (Asia/Bangkok). Status `COMPLETE_LOCAL_WITH_EXTERNAL_PENDING`.
Baseline HEAD `4350755` (`feat(investment): settle portfolios and award profit rewards`), clean working tree on `main`.
`GAME_DESIGN.md` SHA-256 before and after: `b604fb3ea4ae95ac3942f52fdd089cf4d06dfc39d1a9820288ff96b20bfc06d0`.

## Baseline audit and discrepancies vs task brief

| Item | Task brief assumption | Actual repository observation |
|---|---|---|
| Gradle wrapper | 8.14.8 | **9.9.3** |
| Git working tree | Uncommitted teammate changes | **Clean** at `4350755` before Phase 06 edits |
| JDK 21 on Windows host | Default system `java` | System `PATH` has Temurin **25.0.4**; Temurin **21.0.12.1+1** (`javac`, without `jpackage.exe` or `jdeps.exe`) located at `C:\Users\fruct\.vscode\extensions\redhat.java-1.56.0-win32-x64\jre\21.0.12.1-win32-x86_64` |
| Baseline tests | 352 | **352** passed (`domain` 97, `application` 29, `presentation` 201, `desktop` 25; 0 fail/err/skip) |
| Deposit & round-entry seams | `GameRun.deposit`, package-private `enterRound` | Verified in `GameRun` and `GameSession`; Phase 06 replaced test-only `enterRound` with production `openRound`, bounded 64-entry idempotent `deposit(..., requestId)`, `closeStage`, `chooseEndless`, `finish`, `financialView`, and `previewDeposit` |
| `GameRunTest` impact | Full planning deposit legal in Phase 02 | Updated `wholeCoinDepositionConservesFundsAndDoesNotReserveDrafts` per approved Option B ADR-06-01 |

## Build, test, and coverage gates

Command executed with `$env:JAVA_HOME` pointing to Temurin `21.0.12.1+1`:

```powershell
.\gradlew.bat --console=plain --no-build-cache clean check build :desktop:installDist
```

Result: **BUILD SUCCESSFUL** (52/52 tasks: 51 executed, 1 up-to-date). Spotless formatting, `verifyArchitecture`, JaCoCo line/branch thresholds, and all 8 SpotBugs high-confidence jobs passed.

| Module | Baseline tests | Final tests | Fail / Err / Skip | Final JaCoCo lines | Final JaCoCo branches |
|---|---:|---:|---:|---:|---:|
| `domain` | 97 | 156 | 0 / 0 / 0 | 1554/1568 (99.11%) | 498/537 |
| `application` | 29 | 39 | 0 / 0 / 0 | 627/657 (95.43%) | 154/176 |
| `presentation` | 201 | 201 | 0 / 0 / 0 | 444/2669 (16.64%) | 153/510 |
| `desktop` | 25 | 25 | 0 / 0 / 0 | 174/260 (66.92%) | 56/92 |
| **Total** | **352** | **421** | **0 / 0 / 0** | | |

## Independent calculation oracle, replay, and experiment evidence

- **Appendix A exact fixtures**: All **52** fixtures (`F01`–`F52`) passed in `EconomyRulesAndCalculatorTest`.
- **Independent `BigInteger` calculation oracle**: **12,029** randomized/boundary cases (`29` explicit boundaries + `10,000` random nonnegative balances up to `Long.MAX_VALUE` + `2,000` random valid ordered policies) passed with **0 mismatches** and verified monotonicity and caps (`EconomyRulesAndCalculatorTest`).
- **Transaction fixtures (`TX01`–`TX25`) & fault injection**: Verified in `BankingEconomySessionTest` (including isolated non-production calculator/preparation fault seams, concurrent `openRound` race, `Long.MAX_VALUE` bank & wallet boundaries, full 7-stage campaign victory, endless progression/overflow, terminal safety, and deterministic replay with interleaved rejected commands/previews).
- **Balance experiment (`EconomyExperiment`)**: **30,000** full campaign runs across 10 strategies × 500 calibration (`0..499`) + 500 validation (`10000..10499`) seeds × 3 goal profiles (`PLAYABLE_NO_CHARM`, `MODERATE_CAMPAIGN`, `CANDIDATE_HIGH`), **0** accounting violations, **0** censored runs, **0** planning dead-ends, `35,269 ms`, `65 MB` approx used heap. Repeated independent runs produced identical overall canonical SHA-256 `0b098170c0e941ae5c28986dce66311fed278fb52dfa8d0949cc8cb23d0b6818`.

## Distribution, security, and platform matrix

- **Windows distribution ZIP**: `desktop/build/distributions/bullbear-0.1.0.zip` SHA-256 `15139fcae5f68af0d63bfe74deb6dd7547632b0223225f767c37cc95dfab6b66`.
- **Installed launcher smoke (Windows 11 x64)**: Executed `bullbear.bat --help` (exit `0`) and `bullbear.bat --smoke-test` (printed `FOUNDATION_SMOKE_OK`, exit `0`) from an isolated temporary directory and `LOCALAPPDATA`.
- **Diff & dependency hygiene**: `git diff --check` exited `0`; `gradle/libs.versions.toml`, `gradle/verification-metadata.xml`, and `*.lockfile` are unmodified.
- **Checks NOT RUN / blocked by missing local tools**:
  - **OSV (`python .github/scripts/audit_dependencies.py`)**: **NOT RUN** — no Python interpreter installed (only Windows Store `python.exe` app-execution stub).
  - **Gitleaks**: **NOT RUN** — `gitleaks` binary is not installed on this host.
  - **`jdeps` & Bundled app-image (`:desktop:archiveAppImage`)**: **NOT RUN** — `jdeps.exe` and `jpackage.exe` are absent in the VS Code Temurin 21 installation (`verifyArchitecture` verified module boundaries).
  - **External platforms**: Native Linux, WSLg, macOS (`arm64` / `x86_64`), Windows/Linux `arm64`, and GitHub Actions CI are **NOT RUN / PENDING**.

## Appendix B & C traceability

| Verification range | Evidence location |
|---|---|
| `T001`–`T008` (Baseline & ownership) | `GameRun`, `GameSession`, `phase-06-evidence.md`, `GAME_DESIGN.md` SHA-256 check |
| `T009`–`T025` (Economy config & replay ID) | `EconomyRules`, `EconomyTuning`, `EconomyRulesAndCalculatorTest`, `BankingEconomySessionTest` |
| `T026`–`T044` (Interest & independent oracle) | `RoundCreditCalculator`, `EconomyRulesAndCalculatorTest` (`F01`–`F52`, 12,029 oracle cases) |
| `T045`–`T073` (Deposit & Option B reserve) | `GameRun.deposit`, `GameRunTest`, `BankingEconomySessionTest` |
| `T074`–`T105` (Once-only round entry & faults) | `GameSession.openRound`, `BankingEconomySessionTest`, `ActiveInvestmentTest` |
| `T106`–`T123` (Stage goals, campaign, endless, terminal) | `GameRun`, `GameSession`, `EconomyRules.EndlessGoalPolicy`, `BankingEconomySessionTest` |
| `T124`–`T138` (Financial projections & preview) | `FinancialView`, `GameSession.financialView`, `GameSession.previewDeposit`, `BankingEconomySessionTest` |
| `T139`–`T154` (Headless vertical slice & replay) | `BankingEconomySessionTest`, `ActiveInvestmentTest`, `EconomyExperimentTest` |
| `T155`–`T164` (Balance & strategy experiments) | `EconomyExperiment`, `EconomyExperimentTest`, `phase-06-balance-report.md` |
| `T165`–`T176` (Engineering gates & docs) | `clean check` (421 tests, Spotless, SpotBugs, JaCoCo, `verifyArchitecture`), `bullbear.bat --smoke-test`, Phase 06 docs |

## Phase 07 handoff paths

- Economy rules & calculator: `domain/src/main/java/game/bullbear/domain/economy/{EconomyRules,EconomyTuning,RoundCreditCalculator}.java`
- Aggregate & rejection reasons: `domain/src/main/java/game/bullbear/domain/game/{GameRun,GameRejection}.java`
- Session & projections: `application/src/main/java/game/bullbear/application/game/{GameSession,FinancialView}.java`
- Balance & experiment runner: `application/src/test/java/game/bullbear/application/game/{EconomyExperiment,EconomyExperimentTest}.java`

[Banking architecture](../architecture/banking-economy.md) · [Economy decisions](../design/phase-06-economy-decisions.md) · [Balance report](../design/phase-06-balance-report.md) · [Runbook](phase-06-runbook.md)