# Phase 04 verification evidence

Verification date 2026-12-01 (Asia/Bangkok). **Status** `COMPLETE_LOCAL_WITH_EXTERNAL_PENDING`.

## Baseline

Baseline `a48fb4ef1694005bbc7ff22700c1dcfe76a80a25` on `main`. Windows `gradlew.bat --console=plain --no-build-cache clean check` passed all 105 baseline tests with 47 tasks executed. The actual Wrapper is Gradle 9.9.3. Java is Temurin 21.0.12+8, libGDX is 1.14.2 and LWJGL is 3.3.3. The pre-existing local editor directory and Wrapper timestamp comment were retained. The baseline [Phase 03 hosted workflow](https://github.com/ParkPawapon/project-bullbear/actions/runs/46166981955) belongs to the prior revision.

| Contract | Existing owner | Phase 04 reuse |
|---|---|---|
| Five stocks and sources | `StockId`, `NewsSourceId`, `GameCatalog.SourceDefinition` | Same IDs and source definition record. News configuration adds labels and selection weights. |
| Source permissions | `GameRules.initialSources()`, `GameRun.snapshot().visibleSources()` | Configured seed runs and trusted current-run snapshots use the actual entitlement owner. |
| Run and round | `RunId`, `RoundKey` | Shared ordinal method uses the existing three-round stage rule. The game retains authority over its financial state. |
| RNG and event | `SimulationRandom`, `MarketRandom`, `MarketEngine.PreparedRound`, `EventRef` | Share the byte-level seed derivation with distinct namespaces. Reuse the exact prepared event and predecessor. |
| Signed impact | `MarketImpact`, `MarketEngine` | One impact per primary, using the actual 3000 bps and 64-effect contract. The market still owns per-stock 1800 bps combined clamping and return bounds. |
| Safe snapshot | `GameSnapshot`, `NewsClaim`, `MarketSnapshot` | Project new allowlisted DTOs and reuse the safe claim and accepted market model. |
| Verification | `clean check`, `build`, `:desktop:installDist` and installed `--smoke-test` | Existing test, static analysis, coverage and architecture gates. |

## Gates and platform results

| Gate | Status | Evidence |
|---|---|---|
| G0 baseline | PASS | Actual local build, version, source hash and contract audit above. |
| G1 architecture | PASS | `verifyArchitecture` and installed JAR dependency inspection. |
| G2 correctness | PASS | Exact truth thresholds, coherent related claims, signed rounding and cap ownership. |
| G3 integration | PASS | Real matched market outcomes, hidden-only rounds, actual entitlement changes, duplicate acceptance rejection and unchanged financial snapshot. |
| G4 security | PASS locally | Scoped Gitleaks, live Maven advisory inventory, strict dependency verification and test projections. |
| G5 statistics | PASS | 105,000 fixed-seed rounds with zero hard invariant failures and exact cross-platform report equality. |
| G6 performance | PASS locally | 2,000 warm-up and 10,000 individually measured rounds. News history eviction also checked on a 100-round path. |
| G7 build and runtime | PASS locally | Windows and Ubuntu on WSL built and ran graphical smoke from the installed launcher. |
| G8 closure | PASS locally | Original design hash, unchanged index and scoped diff verified. Architecture, source decision and handoff documented. |

- Native Windows 11 Pro x64 build 26300 ran `gradlew.bat --console=plain --no-build-cache clean check build :desktop:installDist` and exited 0 in 22 seconds with all 52 tasks executed.
- Ubuntu 26.04 x86-64 on WSL2 kernel `6.18.33.2-microsoft-standard-WSL2` ran `env -u DISPLAY -u WAYLAND_DISPLAY ./gradlew --no-daemon --console=plain --no-build-cache clean check build :desktop:installDist` on an independent source copy. The completed run exited 0 in 26 seconds with 51 tasks executed and one up-to-date. Both systems used Temurin 21.0.12+8. A transient WSL service startup timeout cleared on retry.
- Installed Windows and WSLg launchers each exited 0 with `FOUNDATION_SMOKE_OK` from separate working directories and isolated preferences. The smoke verifies rendering and navigation through the existing routes. Thai news content was checked as Unicode in headless tests. The desktop placeholder behavior is exercised by the unchanged smoke suite.
- `jdeps -s` found only `java.base` for domain and `java.base` plus domain for application. The installed JARs contained 21 and 14 production news class files, respectively. Their listings contained no experiment, test, original design, prompt or editor settings. The existing Gradle deprecation warning remains.

| Windows distribution | Bytes | SHA-256 |
|---|---:|---|
| `bullbear-0.1.0.zip` | 13,898,232 | `D05970EFF2887EB1715D7E31C77D942AF7632322AAFD3CFD8981A8AA169B1D8F` |
| `bullbear-0.1.0.tar` | 14,465,024 | `7363ACC11AF4090CA2E820A4E68AA226E4E15FDD74323492AB0C31A2D017C62B` |

### Tests and static coverage

Both systems passed **128 tests** with zero failures, errors or skips. Phase 04 adds 23 tests. The final Windows reports provide these coverage counts.

| Scope | Tests | Lines | Branches |
|---|---:|---:|---:|
| domain | 66 | 1324/1335 (99.18%) | 409/441 (92.74%) |
| application | 22 | 221/223 (99.10%) | 53/56 (94.64%) |
| presentation | 18 | 41/357 (11.48%) | 8/92 (8.70%) |
| desktop | 22 | 173/261 (66.28%) | 54/95 (56.84%) |
| `domain.news` | 14 | 549/557 (98.56%) | 183/209 (87.56%) |
| `application.news` production surface | 9 | 151/151 (100%) | 35/38 (92.11%) |

Module-relative evidence is under `build/test-results/test/`, `build/reports/jacoco/test/` and `build/reports/spotbugs/`. Spotless, JaCoCo thresholds, module validation and all eight SpotBugs reports passed. No high-confidence SpotBugs findings were recorded.

### Security and integrity

- `python .github/scripts/audit_dependencies.py` returned zero known advisories for the 225 Maven coordinates in the pinned inventory on the verification date. The resulting summary is `build/reports/security/osv.txt`. Its scope is the Maven inventory. JDK, GitHub Actions and embedded native binary advisories have separate vendor coverage.
- Gitleaks 8.30.1 scanned the scoped Phase 04 source, tests and documentation using redaction. No leaks were found.
- Build scripts, dependency selections, locks, verification checksums and license notices retained their existing repository versions. The Unix wrapper remains executable. The SHA-256 of `GAME_DESIGN.md` was `B604FB3EA4AE95AC3942F52FDD089CF4D06DFC39D1A9820288FF96B20BFC06D0` before and after. `git diff --check` passed. The Git index remained empty and local HEAD stayed at baseline. No commits or remote mutations occurred.

## Requirement and scenario traceability

| IDs | Result and evidence |
|---|---|
| NWS-01, NWS-06, T4-001–018 | PASS. `NewsRulesTest.defaultsReuseFiveSourceDefinitionsAndCoverAllFictionalCompaniesInBothLanguages`, `invalidCountsSourceProfilesAndWeightsAreRejected`, `magnitudeValidatesRoundedZeroAndPerEffectEnvelopeAndRoundsTiesUp`, and the existing `GameRules` and `GameSession` coverage. Source IDs remain typed and fixed. |
| NWS-09, T4-019–030 | PASS. `NewsRulesTest.invalidCatalogTemplatesCannotFailLaterDuringGeneration`, content Unicode/formatting and profile checks, and `NewsEngineTest` coherent binary and event coverage. Severity contributes exactly one multiplier. |
| NWS-02, NWS-11, T4-031–048 | PASS. `NewsRoundSessionTest.goldenAddressedDrawsEditionAndMarketReturnsReplayAcrossOperatingSystems`, `changedEntitlementsAndLocaleCannotRerollAndNewRunHasNoHistory`, and `NewsEngineTest.extendingCountKeepsEarlierSlotsAndRepeatedSourcesWithoutRepeatingAProposition`. The existing market vector verifies unchanged market namespace. Replay owner rejects foreign candidates. |
| NWS-03–04, T4-049–070 | PASS. `NewsEngineTest` covers threshold boundaries, all four signed cases, cancellation, caps and a bearish influence that leaves the stock up. `NewsRulesTest` covers half-up rounding and checked input envelope before conversion. |
| NWS-08, T4-071–078 | PASS. `NewsEngineTest.relatedContradictionAndCorroborationHaveOneOperativeCause`, `multipleEventReportsRetainOneRealFundamentalShockAndNoIndependentImpact`, `fabricatedDuplicateAndMismatchedReportsAreRejectedByEdition`, and real reordered cancellation. |
| NWS-05, NWS-12, T4-079–092 | PASS. `NewsRoundSessionTest` compares full, empty and visible-only impacts against identical real market preparation. Hidden-only changes the market. Stale/foreign and numerical-limit failures preserve both accepted states. `NewsEntitlementIntegrationTest` confirms headless acceptance does not change financial state. |
| NWS-07, NWS-10, T4-093–114 | PASS. `NewsRoundSessionTest` verifies safe DTO and generic errors, immutable history, bounded eviction, exact counters and only authorized truth. `NewsEntitlementIntegrationTest.realUnlockChangesOnlyProjectionAndPostLockUnlockDoesNotRevealPastTruth` uses the actual Phase 02 entitlement operation. The 100-round experiment verifies bounded retention past the campaign. |
| NWS-14, T4-115–121, T4-127–130 | PASS locally. Full Windows and WSL builds, verified package runs, XML/static analysis, SHA-256 design check, no staged diff and scoped scans. Additional target validation remains external. |
| NWS-15, T4-122–126, STAT-01–20 | PASS for headless evidence. See the deterministic report, matched-stock and replay results, collection retention and benchmark below. |
| NWS-13, T4-131–132 | PASS for handoff. The [architecture](../architecture/news-intelligence.md) records what the future financial and fact-check use cases must validate. The [design addendum](../design/phase-04-news-design-addendum.md) records the provisional interpretation of false news and later-phase boundaries. |

## Reproducible statistics

Run from the repository root.

```powershell
.\gradlew.bat :application:testClasses
$newsClasses = 'application/build/classes/java/test;application/build/classes/java/main;domain/build/classes/java/main'
java -Xmx384m -cp $newsClasses game.bullbear.application.news.NewsExperiment
java -Xmx384m -cp $newsClasses game.bullbear.application.news.NewsExperiment --benchmark
```

On POSIX, use `./gradlew` and separate the three class directories with `:`. The runner is test-only and independent of JUnit at runtime. No-argument mode uses the default Phase 03 and Phase 04 rule fingerprints, 5,000 fixed integer seeds 0–4,999 and 21 sequential rounds per seed. Initial access uses A/B/C. At each round, resolve an empty and a full impact list against the same prepared market state. Advance the full candidate before the next round. For independent accuracy compare observed probability to profile credibility with `max(0.005, 5√(p(1−p)/n))`. Report related and event results separately. Treat chain observations as descriptive.

- 473,007 headlines averaged 4.5048 per edition. All five stock targets appeared at similar frequencies. The 1,380 zero-visible rounds made up 1.3143% of the corpus. The engine applied 144,330 inaccessible operative influences and selected all 68 templates.
- The 108,521 incorrect primary claims inverted signed influence. Primary accuracy for all five sources fell within the predeclared tolerance. The strongest individual template accounted for 5.10% of publications. Same-stock opposing independent headlines occurred in 47.98% of editions. This is a Phase 05 playtest review point for how often visible choices feel contradictory.
- 10,413 of 525,000 stock-rounds hit the combined news clamp (1.98%). Final return clamping increased from 12 to 80 with news (about 0.02% of the full sample). No per-effect cap violations or duplicated operative causes were recorded. Five nonzero matched influences did not move the effective return further due to final saturation.
- 608 paired replay rounds produced identical edition/market outcomes with different access sets and locale reads. Duplicate acceptance was rejected 608 times. A 100-round path retained only 21 news editions while keeping lifetime observed counts.
- Both systems produced byte-identical normalized output. With LF line endings and trailing newline omitted, SHA-256 is `228FBECB56A02920D713F4577D6710DC6C7003176306E0B0839F2D4650DC8C8A`.

<details>
<summary>Full deterministic statistics report</summary>

```text
rules=phase04-v1 news=12db881ca199d79a4cbb0aaae4fa38e194753d2810321939784b97ccf06d0913 market=44030c16db9dfd0ebd240bc040753e473c6edfd7ab98434e44987285a6e44fa9 seeds=0..4999 roundsPerSeed=21
rounds=105000 publications=473007 sizes=[0, 0, 0, 26119, 26198, 26240, 26443, 0, 0] mean=4.5048 visibleCounts=[1380, 9550, 25695, 32684, 22793, 10519, 2379, 0, 0] zeroVisiblePct=1.3143
hiddenEffects=144330 roundsWithHidden=82979 hiddenOnly=1380 independentConflictRounds=50375 relatedContradictions=8064
positive=218726 meanBps=692.650 negative=218920 meanAbsBps=692.957 falseInversions=108521 meanAbsBps=810.482
A total=113826 (0.24064) primary=94800/105357 (0.89980 target=0.9000 within=true) related=4752/5268 event=2880/3201
B total=108454 (0.22929) primary=76014/100227 (0.75842 target=0.7600 within=true) related=3740/4923 event=2543/3304
C total=94753 (0.20032) primary=49224/87732 (0.56107 target=0.5600 within=true) related=2460/4382 event=1484/2639
D total=85060 (0.17983) primary=64480/78760 (0.81869 target=0.8200 within=true) related=3231/3914 event=1965/2386
E total=70914 (0.14992) primary=44607/65570 (0.68030 target=0.6800 within=true) related=2257/3295 event=1404/2049
STABLE targets=94774 signedPositive=43826 signedNegative=43873
GROWTH targets=95198 signedPositive=43790 signedNegative=43803
VOLATILE targets=93823 signedPositive=43724 signedNegative=43668
FOLLOWER targets=94547 signedPositive=43497 signedNegative=43902
WILDCARD targets=94665 signedPositive=43889 signedNegative=43674
moods={BULL=23715, BEAR=19825, SIDEWAYS=35846, HIGH_VOLATILITY=14988, CRASH=5285, RECOVERY=5341} categories={EARNINGS=48601, CORPORATE=49012, PRODUCT=48571, REGULATION=49071, SECTOR=49184, OPINION=47686, RUMOR=47883, CRISIS=48418, MILESTONE=71002, MARKET_EVENT=13579} severities={breaking=21911, normal=219161, routine=109224, significant=87350}
uniqueTemplates=68 highestFrequency=[partner=24115, contingency=24033, analyst-up=23923, partner-stall=23768, analyst-down=23763]
matchedStocks=525000 nonzeroInfluence=307525 movedInInfluenceDirection=307520 signChanges=92556 meanAbsDeltaBps=444.338
effectCaps=0 combinedNewsClamps=10413 baselineReturnClamps=12 newsReturnClamps=80
indexMin=36600383385 indexMax=13630057939012 hardViolations=0 duplicateOperativeCauses=0 duplicateFundamentalShocks=0
replay=608 staleRejected=608 localeAndAccessMismatches=0 retainedHistory=21 longestPath=100
```

</details>

### Benchmark and external validation

Windows 11 x64, Intel Core Ultra 9 285K, Temurin 21.0.12+8 and a 384 MiB heap cap. Use 2,000 warm-up rounds and 10,000 measured rounds on default 21-round paths. Samples are individually timed with `System.nanoTime()`. The clock does not select game inputs. Preparation measures the eager impact validation and mapping together with market and news preparation. Retrieval measures access to the immutable impact list. Accept includes market predecessor validation and building the next history, with the next states held together by the actual session owner.

| Operation | p50 ms | p95 ms | p99 ms |
|---|---:|---:|---:|
| Prepare market and news, including eager impact mapping | 0.022500 | 0.048700 | 0.079300 |
| Project authorized headlines | 0.000300 | 0.001100 | 0.003100 |
| Retrieve frozen impacts | 0.000000 | 0.000100 | 0.000100 |
| Resolve actual market | 0.003000 | 0.007100 | 0.016100 |
| Validate and prepare acceptance | 0.001300 | 0.002700 | 0.008000 |
| Total | 0.027300 | 0.059100 | 0.106500 |

The retrieval median is below the observed timer resolution. The overall p95 is below the 5 ms exploratory target for this host. The measurement covers no graphical rendering, process startup or game-economy latency.

Phase 04 hosted GitHub Actions, independent native Linux, macOS Intel and Apple Silicon, Windows/Linux ARM64, release signing and native installer verification remain external. Phase 05 still needs the real financial transaction and player choice playtests. Phase 07 owns authorized investigation and charm effects. Phase 09 owns the final news terminal and Thai glyph rendering.
