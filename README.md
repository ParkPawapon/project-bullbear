# Bullbear

Bullbear is a fictional investing roguelite for desktop computers. The launcher opens the playable Normal campaign. Use `--preview` to open the original desk and [scene map](https://www.figma.com/design/oSLBmIgVWxejnK8EfrD0YD) walkthrough.

ตัวเกมระยะ Foundation เปิดหน้าต่างและสลับหน้าได้ ระบบลงทุนและระบบเล่นจริงอยู่ในเฟสถัดไป

## Choose your device

| Device | Start here |
|---|---|
| Windows PC, x86_64 | [Windows](#windows) |
| Mac with Apple Silicon or Intel | [macOS](#macos) |
| Linux PC, x86_64, including WSLg | [Linux](#linux) |
| Android, iPhone, iPad, Chromebook, or browser | Read the project on GitHub. The runnable game targets desktop Java with OpenGL. |

Windows and Linux ARM64 remain conditional targets. See the [platform notes](docs/foundation/platform-support.md) for observed coverage.

## Requirements

- A Java 21 JDK that matches your device architecture. Set `JAVA_HOME` when using multiple JDKs.
- Git and network access on the first build to download the pinned toolchain. Use the wrapper from the project root.
- A desktop session and OpenGL-compatible driver for the game window. `clean check` runs without graphics.

Clone the repository and run the commands for your device from its root.

```sh
git clone https://github.com/ParkPawapon/project-bullbear.git
cd project-bullbear
```

## Windows

In PowerShell, run these commands from the project root. In Command Prompt, use `gradlew.bat` in place of `.\gradlew.bat`.

```powershell
.\gradlew.bat --version
.\gradlew.bat :desktop:run
.\gradlew.bat clean check
.\gradlew.bat build :desktop:installDist
```

Start the installed distribution with `.\desktop\build\install\bullbear\bin\bullbear.bat`.

## macOS

Install Java 21 for your Mac. `uname -m` reports `arm64` on Apple Silicon and `x86_64` on Intel. Build the archive on the target Mac so the launcher includes `-XstartOnFirstThread`.

```sh
./gradlew :desktop:run
./gradlew clean check
./gradlew build :desktop:installDist
./desktop/build/install/bullbear/bin/bullbear
```

## Linux

Use an X11 or Xwayland session with working OpenGL to open the workspace. The same commands work in a WSLg session with a Linux JDK.

```sh
./gradlew :desktop:run
./gradlew clean check
./gradlew build :desktop:installDist
./desktop/build/install/bullbear/bin/bullbear
```

## Controls and diagnostics

Click the objects on the desk: the monitor plays, the ledger opens settings, the contract explains the terms and the door quits. Escape steps back to the previous scene.

- Use `--args=--help` with `:desktop:run` to check the launch arguments without graphics.
- Use `--args=--smoke-test` with `:desktop:run` for a real frame and clean exit. A successful run prints `FOUNDATION_SMOKE_OK`. Give cached runs up to 60 seconds.
- Run `spotlessApply` through the wrapper to apply the Java formatter.

## Modules

| Module | Responsibility |
|---|---|
| `domain` | Java identities for the design concepts |
| `application` | Immutable design catalog |
| `presentation` | The desk and terminal scenes, drawn over pre-rendered room plates |
| `desktop` | Native launch and distribution |

[Original design](GAME_DESIGN.md) · [Traceability](docs/design/traceability.md) · [Architecture](docs/architecture/overview.md) · [Verification](docs/foundation/verification.md)

## Scenes

With `--preview`, every frame of the scene map has a scene. The desk is home: the monitor plays, the ledger opens settings, the contract shows the terms, an idol explains its charm and the door asks before you leave. On the monitor a round runs round start → news.net → stocks.exe → confirm → market reveal → result, with bank.exe and shop.exe beside them; round three closes the stage through the review into stage cleared, game over or victory, and victory can continue into endless rounds.

The screens show the design's placeholder values (`[Coin]`, `[goal]`, `[headline]`). They keep only interface state such as typed amounts, the shop's sold slots and the ledger's choices; the live campaign uses the domain for rules, balances and outcomes. The walkthrough's stage review lets you pick which sample ending to see. The ledger's LENS row switches the room between the design's fine, chunky and clean lens.

## CI archives and contributions

Choose the artifact for your OS in a successful [main workflow run](https://github.com/ParkPawapon/project-bullbear/actions/workflows/ci.yml). Each download contains a Gradle ZIP and its SHA-256 file. Extract the artifact bundle and then the distribution ZIP. Run the launcher inside `bin/` using Java 21.

See the [contribution policy](CONTRIBUTING.md) for branch codes and reviews and the [security policy](SECURITY.md) for private reports.

## Phase 01.1 engineering tools

Run `clean check` for JUnit, Spotless, module boundaries, JaCoCo coverage and SpotBugs. Run `:desktop:cyclonedxDirectBom` to generate the desktop runtime SBOM. Run `:desktop:archiveAppImage` to build a native candidate with Java bundled. Run from the target operating system and JVM architecture.

Use `--args=--diagnostics` to print logical and framebuffer dimensions and sampled frame timing. The game is English only.

See the [engineering runbook](docs/engineering/phase-01.1-runbook.md) for local settings, crash reports, release candidates, and dependency maintenance. [Verification evidence](docs/engineering/phase-01.1-evidence.md)

## Phase 02 core domain

Run the `:domain:test` and `:application:test` tasks for the headless run, economy, visibility and progression tests. [Core model](docs/architecture/domain-model.md) · [State machine](docs/architecture/game-state-machine.md) · [Phase 02 evidence](docs/engineering/phase-02-evidence.md)

## Phase 04 news intelligence

The headless engine generates bilingual fictional news and applies the full edition's operative influences to the seeded stock market. Run `clean check` for the deterministic news, access and market tests. [Architecture](docs/architecture/news-intelligence.md) · [Design](docs/design/phase-04-news-design-addendum.md) · [Verification and experiment commands](docs/engineering/phase-04-evidence.md)

## Phase 05 investment and settlement

The headless `GameSession` validates a portfolio, locks the stake, resolves the frozen market and news, and settles whole-Coin returns once. The desktop preview uses its existing sample flow. Run `:domain:test :application:test` for portfolio arithmetic, failure handling and full headless round tests. [Architecture](docs/architecture/investment-settlement.md) · [Design decisions](docs/design/phase-05-investment-decisions.md) · [Verification](docs/engineering/phase-05-evidence.md)

## Phase 06 banking and economy

The headless engine enforces irreversible wallet-to-bank deposits (with an Option B 1-Coin planning reserve), marginal progressive interest, cap, additive minimum round income, read-only financial projections, and deterministic endless goal progression. Run `clean check` for oracle, integration, replay, and balance tests. [Architecture](docs/architecture/banking-economy.md) · [Economy decisions](docs/design/phase-06-economy-decisions.md) · [Balance report](docs/design/phase-06-balance-report.md) · [Evidence](docs/engineering/phase-06-evidence.md) · [Runbook](docs/engineering/phase-06-runbook.md)

## Phase 07 charm shop and investigation

The headless `GameSession.withCharmShop` factory composes the banking engine with passive charms, special-currency purchases, shop rotation and the charged Truth Lens. Phase 08 connects the live desktop to this factory. [Integration and verification](docs/engineering/phase-07-evidence.md)

## Phase 08 campaign

Run `.\gradlew.bat :desktop:run` and select **Start new run**. Open the briefing, read the wire, review a stake and confirm it. Use **Bank** and **Shop** from planning or results. After the third settlement, deposit before selecting **Close stage**. Seven successful stages offer an explicit endless choice. Use Tab and Shift+Tab to focus controls and Enter to activate a button. The historic layout is available with `--args=--preview`.

[Rules and goals](docs/design/phase-08-progression-decisions.md) · [Architecture and replay](docs/architecture/progression-and-replay.md) · [Verification](docs/engineering/phase-08-evidence.md)
