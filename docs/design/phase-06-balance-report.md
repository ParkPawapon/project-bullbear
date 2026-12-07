# Phase 06 balance and strategy experiment report

Report generated from headless execution of `game.bullbear.application.game.EconomyExperiment` on Windows 11 (`Temurin 21.0.12.1+1`, `-Xmx512m`). All runs invoke only public `GameSession` commands and read only public `InvestmentView.Current` and `FinancialView.Snapshot` projections.

## Frozen experiment configuration

| Component | Identity / Fingerprint | Key values |
|---|---|---|
| Market | `44030c16db9dfd0ebd240bc040753e473c6edfd7ab98434e44987285a6e44fa9` | `MarketTuning.provisional()` (`phase03-v1`, 5 stocks, 6 regimes, return bounds `-5000..+6000` bps) |
| News | `12db881ca199d79a4cbb0aaae4fa38e194753d2810321939784b97ccf06d0913` | `NewsTuning.provisional()` (`phase04-v1`, 3–6 articles, 3 visible sources A/B/C) |
| Economy | `50748d190bc075dddb510558ab68cdaef3f6815efeee7847a5327fc3f797fb26` | `EconomyTuning.provisional()` (`phase06-candidate-v1`, tiers 2%–6%, cap `300`, min income `20`) |
| Rewards | `PortfolioPayout.RewardPolicy.provisional()` | `1` special per started `100` Coin positive settled net profit, cap `10` |
| Starting state | `startingCoin = 1,000`, `bank = 0`, `special = 0` | No Phase 07 charms or shop purchases |
| Goal profile `PLAYABLE_NO_CHARM` | `[150, 350, 600, 900, 1250, 1650, 2100]` | Tuned exploratory curve reachable without charms |
| Goal profile `MODERATE_CAMPAIGN` | `[200, 500, 1000, 1800, 3000, 4500, 6500]` | Moderate curve calibrated before charm effects |
| Goal profile `CANDIDATE_HIGH` | `[500, 1250, 2500, 4500, 7500, 12000, 18000]` | Illustrative high curve from Section 05 |
| Seed sets | Calibration `0..499` (500 seeds); Validation `10000..10499` (500 seeds) | Disjoint paired sets per strategy and profile |

Total executed runs: **30,000 full campaign runs** (10 strategies × 500 seeds × 2 seed sets × 3 profiles).
Observed accounting violations: **0**. Censored runs: **0**. Planning dead-ends under Option B: **0**.
Benchmark runtime (`--benchmark`, `-Xmx512m`): **35,269 ms** total, **65 MB** approx used heap.
Overall canonical SHA-256 (verified identical across two independent runs): `0b098170c0e941ae5c28986dce66311fed278fb52dfa8d0949cc8cb23d0b6818`.

## Measured results — `PLAYABLE_NO_CHARM` validation set (`10000..10499`)

Replay SHA-256: `ec6bd18265a50624fa10c251c8f69ca25c9eddcf5297269ab56bafc840d53ab5` (Calibration SHA-256: `2fb732850a63cbb20875687e8e36a97fd54dfa5ea0c7324c07eb9e7a6758478c`).

| Strategy | Wins | Max stage reached | Bank mean / med / p95 / max | Total minted (Int + Min) | Net market P&L | Special | Zero-post / recovered | Final-window share |
|---|---:|---:|---|---:|---:|---:|---:|---:|
| `S01_NO_DEPOSIT` | 0/500 (0.0%) | 1 (500) | `0.0 / 0 / 0 / 0` | `20,000` (`0 + 20,000`) | `-551` | `659` | `0 / 0` | `0.00%` |
| `S02_DEPOSIT_FIRST` | 500/500 (100.0%) | 7 (500) | `2,230.0 / 2,230 / 2,230 / 2,230` | `615,000` (`415,000 + 200,000`) | `0` | `0` | `10,500 / 10,000` | `0.31%` |
| `S03_CONSERVATIVE` | 347/500 (69.4%) | 7 (500) | `2,091.8 / 2,100 / 2,100 / 2,100` | `563,295` (`363,295 + 200,000`) | `-1,150` | `4,229` | `157 / 0` | `26.94%` |
| `S04_BALANCED` | 195/500 (39.0%) | 7 (500) | `2,057.7 / 2,076 / 2,100 / 2,199` | `541,638` (`341,638 + 200,000`) | `-1,695` | `4,886` | `306 / 0` | `29.92%` |
| `S05_AGGRESSIVE` | 55/500 (11.0%) | 7 (162) | `1,578.4 / 1,532 / 2,100 / 2,100` | `296,228` (`124,788 + 171,440`) | `+7,853` | `5,049` | `447 / 2` | `100.00%` |
| `S06_NEWS_DRIVEN` | 361/500 (72.2%) | 7 (495) | `2,107.3 / 2,100 / 2,317 / 2,549` | `559,690` (`359,990 + 199,700`) | `+34,493` | `4,750` | `139 / 0` | `28.53%` |
| `S07_BANKER` | 500/500 (100.0%) | 7 (500) | `2,187.8 / 2,190 / 2,263 / 2,311` | `603,838` (`403,838 + 200,000`) | `-524` | `3,802` | `0 / 0` | `9.62%` |
| `S08_RANDOM_BASELINE` | 194/500 (38.8%) | 7 (448) | `1,923.6 / 1,959 / 2,169 / 2,721` | `515,216` (`318,696 + 196,520`) | `-1,664` | `4,480` | `71 / 70` | `19.02%` |
| `S09_TINY_STAKE` | 500/500 (100.0%) | 7 (500) | `2,230.0 / 2,230 / 2,230 / 2,230` | `615,000` (`415,000 + 200,000`) | `0` | `0` | `10,500 / 10,000` | `19.69%` |
| `S10_FINAL_ROUND_GOAL` | 33/500 (6.6%) | 7 (165) | `1,606.5 / 1,556 / 2,100 / 2,100` | `303,506` (`129,246 + 174,260`) | `+4,456` | `4,720` | `468 / 1` | `100.00%` |

*(Calibration `0..499` matched closely: `S06_NEWS_DRIVEN` 69.8% win, `+33,033` net market P&L, `bankMax = 2,600`; `S03_CONSERVATIVE` 70.4%; `S04_BALANCED` 41.8%; `S08_RANDOM_BASELINE` 42.4%; `S05_AGGRESSIVE` 9.8%; `S10_FINAL_ROUND_GOAL` 7.6%; `S02`/`S07`/`S09` 100.0%.)*

## Measured results — `MODERATE_CAMPAIGN` validation set (`10000..10499`)

Replay SHA-256: `ad28c762e10c9f0fb8d3379e21fd647354e7fd103d6a155383640c36777e086c` (Calibration SHA-256: `d83dcb7296331e2d7df4500dce84e52d6bbd7ef55cfb8de789f6941c7bdb03b5`).

| Strategy | Wins | Max stage reached | Bank mean / med / p95 / max | Total minted (Int + Min) | Net market P&L | Special | Zero-post / recovered | Final-window share |
|---|---:|---:|---|---:|---:|---:|---:|---:|
| `S01_NO_DEPOSIT` | 0/500 | 1 | `0.0 / 0 / 0 / 0` | `20,000` (`0 + 20,000`) | `-551` | `659` | `0 / 0` | `0.00%` |
| `S02_DEPOSIT_FIRST` | 0/500 | 4 | `1,571.0 / 1,571 / 1,571 / 1,571` | `285,500` (`175,500 + 110,000`) | `0` | `0` | `6,000 / 5,500` | `0.25%` |
| `S03_CONSERVATIVE` | 0/500 | 4 | `1,514.7 / 1,513 / 1,569 / 1,618` | `258,294` (`148,294 + 110,000`) | `-952` | `2,408` | `500 / 0` | `24.56%` |
| `S04_BALANCED` | 0/500 | 4 | `1,490.5 / 1,488 / 1,580 / 1,656` | `247,079` (`137,079 + 110,000`) | `-1,812` | `2,785` | `500 / 0` | `28.27%` |
| `S05_AGGRESSIVE` | 0/500 | 5 (23 runs) | `1,344.6 / 1,303 / 1,782 / 2,690` | `165,098` (`57,438 + 107,660`) | `+7,184` | `3,279` | `501 / 1` | `100.00%` |
| `S06_NEWS_DRIVEN` | 0/500 | 5 (6 runs) | `1,556.1 / 1,549 / 1,735 / 2,148` | `254,039` (`143,679 + 110,360`) | `+24,004` | `2,717` | `500 / 0` | `28.65%` |
| `S07_BANKER` | 0/500 | 4 | `1,558.4 / 1,557 / 1,611 / 1,641` | `279,579` (`169,579 + 110,000`) | `-359` | `2,123` | `500 / 0` | `7.76%` |
| `S08_RANDOM_BASELINE` | 0/500 | 5 (2 runs) | `1,365.7 / 1,380 / 1,579 / 2,158` | `238,492` (`128,552 + 109,940`) | `-3,541` | `2,611` | `39 / 33` | `16.46%` |
| `S09_TINY_STAKE` | 0/500 | 4 | `1,571.0 / 1,571 / 1,571 / 1,571` | `285,500` (`175,500 + 110,000`) | `0` | `0` | `6,000 / 5,500` | `13.43%` |
| `S10_FINAL_ROUND_GOAL` | 0/500 | 5 (5 runs) | `1,334.0 / 1,324 / 1,639 / 2,234` | `164,180` (`56,280 + 107,900`) | `+2,823` | `3,016` | `502 / 2` | `100.00%` |

## Measured results — `CANDIDATE_HIGH` validation set (`10000..10499`)

Replay SHA-256: `c898e4ee07af3a42287da2d3dee29c5eb9bc2fc875083461dbcc67269fc46dc7` (Calibration SHA-256: `d54f0c6674f421316bc8a3df5fc45fa6d39425ba9c5a195b506d92771eea6dbb`).

| Strategy | Wins | Max stage reached | Bank mean / med / p95 / max | Total minted | Net market P&L | Special |
|---|---:|---:|---|---:|---:|---:|
| `S01_NO_DEPOSIT` | 0/500 | 1 | `0.0 / 0 / 0 / 0` | `20,000` | `-551` | `659` |
| `S02_DEPOSIT_FIRST` | 0/500 | 2 | `1,237.0 / 1,237 / 1,237 / 1,237` | `118,500` | `0` | `0` |
| `S03_CONSERVATIVE` | 0/500 | 3 (16 runs) | `1,204.3 / 1,198 / 1,243 / 1,447` | `102,846` | `-703` | `1,315` |
| `S04_BALANCED` | 0/500 | 3 (35 runs) | `1,195.5 / 1,183 / 1,414 / 1,474` | `99,329` | `-1,604` | `1,465` |
| `S05_AGGRESSIVE` | 0/500 | 3 (109 runs) | `1,172.6 / 1,120 / 1,571 / 2,025` | `82,004` | `+4,314` | `1,842` |
| `S06_NEWS_DRIVEN` | 0/500 | 3 (188 runs) | `1,289.1 / 1,222 / 1,543 / 1,741` | `125,393` | `+19,163` | `1,655` |
| `S07_BANKER` | 0/500 | 3 (81 runs) | `1,254.9 / 1,228 / 1,432 / 1,461` | `127,615` | `-158` | `1,212` |
| `S08_RANDOM_BASELINE` | 0/500 | 3 (81 runs) | `1,065.3 / 1,087 / 1,408 / 1,603` | `103,430` | `-2,780` | `1,445` |
| `S09_TINY_STAKE` | 0/500 | 2 | `1,237.0 / 1,237 / 1,237 / 1,237` | `118,500` | `0` | `0` |
| `S10_FINAL_ROUND_GOAL` | 0/500 | 3 (78 runs) | `1,154.8 / 1,128 / 1,498 / 1,753` | `77,168` | `+224` | `1,675` |

## Key observations and limitations

1. **Passive economy ceiling vs stage goals**: Under `EconomyTuning.provisional()` (`2%–6%`, cap `300`, `M = 20`) and `1,000` starting Coin without Phase 07 charms, purely passive strategies (`S02_DEPOSIT_FIRST`, `S09_TINY_STAKE`) accumulate `1,237` Coin by Stage 2, `1,571` Coin by Stage 4, and `2,230` Coin by Stage 7. Consequently:
   - On `CANDIDATE_HIGH` (`500..18,000`) and `MODERATE_CAMPAIGN` (`200..6,500`), win rate is **0.0%** without charms because even `S06_NEWS_DRIVEN` (`+24,004` net P&L across 500 runs) tops out at Stage 5 (`2,148` Coin).
   - On `PLAYABLE_NO_CHARM` (`150..2,100`), `S02`/`S09` reach `2,230 >= 2,100` (100% passive win, `spec = 0`), while `S06_NEWS_DRIVEN` reaches `72.2%` with `max = 2,549` Coin and `4,750` special currency. Setting Stage 7 around `2,300` Coin (above the `2,230` passive ceiling) ensures pure deposit-only play cannot guarantee victory without market profit or Phase 07 charms.
2. **Interest cap (`300` Coin at `6,667` bank)**: Across all 30,000 non-charm runs, `capHits = 0`, because bank balances stayed at or below `2,721` Coin.
3. **Tiny-stake (`1` Coin) rounding behavior**: Across `10,500` tiny-stake rounds in `S02`/`S09` on `PLAYABLE_NO_CHARM`, `tinyWin = 0` and `tinyRew = 0` (`netPnl = 0`). Because `STABLE` returns stay inside `(-5000, +5000)` bps, `round(1 * (1 + r))` evaluates to `1`, preventing 1-Coin special-reward farming on low-volatility stocks while enabling post-result zero-liquidity recovery (`zeroRec = 10,000`).
4. **Option B soft-lock elimination**: Under ADR-06-01, `planningDeadEnds = 0` across all 30,000 runs.
5. **No-deposit baseline (`S01`)**: Clears 0 stages (`bank = 0`), confirming bank-only goal evaluation.
6. **Limitations**: Experiments omit Phase 07 charm purchases/effects and human adaptive bet sizing; results are diagnostic tuning evidence, not a playtest certification.

## Recommendations for Phase 07–08 tuning

- Keep `EconomyTuning.provisional()` rates (`2%–6%`, cap `300`, `M = 20`) unchanged entering Phase 07 so charm multipliers and source unlocks can be evaluated against this baseline.
- Once Phase 07 charms are wired, test a Stage 7 goal just above the `2,230` Coin passive deposit ceiling (e.g., `2,300+` Coin for `1,000` starting Coin) to require real investment skill or charm synergy rather than pure passive interest accumulation.