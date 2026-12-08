# Phase 08 Normal balance experiment

## Method

The runner executes the actual market, news, banking, item, settlement and progression commands. Each policy uses the same 500 calibration seeds (`0..499`) and 500 validation seeds (`10000..10499`) for the same goal schedule with and without boss pressure. It uses only player-visible reports, quotes, balance, inventory and offer views. A missing command or accounting invariant would stop the runner.

- **Deposit only** settles one Coin in Stable each round, then banks the full wallet.
- **Equal weight** stakes half the wallet across all five stocks, banks one sixth of the remaining wallet, and tops up toward the goal after round three.
- **Visible signal** stakes half the wallet on the strongest sum of visible directional reports and banks one third plus a final top-up.
- **Signal and charms** plays visible signals while buying the cheapest affordable legal offer and using an owned Truth Lens on the first visible report. An authorized reveal can reverse the signal.

```powershell
.\gradlew.bat :application:testClasses
$cp = 'application/build/classes/java/test;application/build/classes/java/main;domain/build/classes/java/main'
java -Xmx512m -cp $cp game.bullbear.application.game.CampaignBalanceExperiment 500
```

## Validation results

Each table cell is based on 500 runs. Net P&L excludes credits and deposits. The bank and P&L values are medians over terminal runs, including failures.

| Policy | Wins, no boss | Wins, Normal | Normal median bank | Normal median net P&L | Normal failed at stage 6 / stage 7 |
|---|---:|---:|---:|---:|---:|
| Deposit only | 0/500 | 0/500 | 2,230 | 0 | 0 / 500 |
| Equal weight | 0/500 | 0/500 | 1,690 | -11 | 269 / 231 |
| Visible signal | 59/500 | 52/500 | 2,132 | +53 | 19 / 429 |
| Signal and charms | 78/500 | 74/500 | 2,153 | +70 | 17 / 409 |

Visible signal won 10.4 percent on Normal (95 percent Wilson interval 8.0–13.4 percent). Signal and charms won 14.8 percent (12.0–18.2 percent). The intervals describe these fixed policies and seeds and do not measure uncertainty for human players or isolate a causal effect of the boss rules.

Total across configurations and splits was **8,000 runs, 164,412 accepted rounds, 18,939 purchases and 13,185 reveals**. The runner observed no failures of its opening-credit, deposit, shop-revision, reward or summary reconciliation checks. Under Normal validation, the item policy made 4,688 purchases and 3,247 reveals. The deposit-only policy reached exactly 2,230 Coin with both schedules.

## Interpretation

A release balance target has not been set. The tested deposit-only policy consistently falls 70 Coin short of the last goal. Fixed equal-weight play struggles to retain enough liquidity and get above the last two targets, while both visible-news policies can win. The result motivates comparison with human choices rather than an assertion that equal-weight play is generally ineffective or that 14.8 percent is a player win rate.

The experiment ends at campaign victory or failure. Endless growth and the technical limit exit have separate lifecycle tests. Thai desktop typography, external platforms and a human playtest remain pending.
