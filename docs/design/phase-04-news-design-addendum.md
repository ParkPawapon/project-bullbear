# Phase 04 news design addendum

The [original Thai game design](../../GAME_DESIGN.md) specifies five sources, three initially available, unequal credibility and impact, and hidden news that still affects price. Phase 04 applies these requirements against the [Phase 03 market](../architecture/market-simulation.md). The edition and market candidate are headless. The provisional rules set neither economic rewards nor financial difficulty.

| Decision | Adopted Phase 04 policy |
|---|---|
| D4-01 | False news inverts the direction of its contribution. Final returns also use the market background and other signals. Confirm this interpretation at design review. |
| D4-02–03 | Draw all source publications before checking the three initial entitlements from `GameRules`. Keep the same five IDs A through E. |
| D4-04–05 | Use integer bps and sample source weights with replacement. Multiple articles may come from the same outlet. |
| D4-06–07 | Freeze authenticity before planning. News and market use separate address namespaces. |
| D4-08–10 | One primary impact per premise and stock. Opposite claims about one binary premise cannot both be accurate. Reports about the market's event never apply its effect a second time. |
| D4-11–12 | Project authorized claims from the frozen full edition. A trusted access change can reveal a current article before the lock without altering any outcomes. |
| D4-13–14 | Reveal authorized observations after acceptance. Store 21 recent accepted editions by default and use lifetime independent-claim counts for source reputation. |
| D4-15–16 | Future reliability or magnitude modifiers apply before the next preparation. Authored English and Thai content is offline. |
| D4-17–20 | Use an isolated owner for real market/news acceptance. Keep tuning validated and runtime dependencies as before. Investigation, economic rewards and charm effects remain future mechanics. |

## Source and edition tuning

| ID | English label | Thai label | Reliability (bps) | Base influence (bps) | Selection weight |
|---|---|---|---:|---:|---:|
| A | Ledger Wire | เลดเจอร์ไวร์ | 9000 | 350 | 24 |
| B | Market Desk | มาร์เก็ตเดสก์ | 7600 | 600 | 23 |
| C | Rumor Circuit | รูเมอร์เซอร์กิต | 5600 | 1050 | 20 |
| D | Sector Brief | เซกเตอร์บรีฟ | 8200 | 650 | 18 |
| E | Signal Vault | ซิกแนลวอลต์ | 6800 | 900 | 15 |

A is the most credible and has the smallest effect. C has the strongest base influence and the least reliable stated direction. Access and credibility are independent. There is no requirement to draw at least one visible report. The configured three-source set comes from the existing owner. The A/B/C experiment uses that set as a fixture. Active UI defaults await integration.

Each edition draws 3–6 total publications uniformly. Slot zero is an ordinary independent article. Other slots have a 2500 bps related-report band and a disjoint 2000 bps real-event coverage band. A report band without eligible content falls back to an independent claim. Ordinary stock and directional choices are uniform. On each fixed stock/direction pair, selection is uniform over eligible categories and then over eligible templates within the category. Primary severity is routine 750‰, normal 1000‰, significant 1250‰ and breaking 1500‰, drawn with respective weights 25/50/20/5. Those tiers provide a single multiplier. Breaking does not further adjust the headline direction or the price formula.

`NewsTuning` authors 36 bilingual ordinary claims covering earnings, corporate developments, products, regulation, sectors, analyst outlook, rumors, crises and milestones. Scoped examples distinguish Stable's demand reports from Follower credit, Volatile output, and Growth or Wildcard research. The Aurora contract and spring pilot have explicitly opposite headlines for a shared binary proposition in the same edition. Each occurrence is scoped to its stock and current edition. The catalog also authors 16 event topics with affirmative and disputing wording, for 68 selectable bilingual claim patterns in all. The topic wording can appear as an ordinary claim when that same fundamental event is absent. This allows outlets to make claims without disclosing whether an actual Phase 03 event occurred. A topic only attaches to a compatible actual event and an affected stock.

A primary article samples the source's reliability directly as authenticity. An analyst or rumor is authentic when its directional premise is valid in the game model. For a related report or event, the source uses the same credibility threshold to decide whether its statement reflects the known premise. Those reports are a separate observation type and do not inflate the independent source-accuracy sample. Published text communicates the source's claim and never marks its pre-acceptance authenticity.

## Traceability and later phases

| Source | Phase 04 evidence or future ownership |
|---|---|
| GD-07, GD-12 | Exact signed influence under all four truth and claim combinations. The original also describes news affecting directional probability. The adopted reading applies to contribution. A false headline can be outweighed by the background or other claims. |
| GD-08–11 | Five weighted sources, three configured entitlements, all operative hidden effects applied, and independent credibility/magnitude tuning. Money profit rates remain settlement design. |
| GD-25–26 | Five market estimates and authorized news observations are available after headless acceptance. Financial result and presentation belong to Phase 05 and later. |
| GD-18, GD-30 | Fact checking, access modifiers, reliability bonuses and influence modifiers have documented Phase 07 boundaries. |
| Thai news experience | Both locales pass content formatting tests. Final news terminal UI and mixed-script rendering belong to Phase 09. |

To tune content, keep stable source IDs, add a unique key and proposition, preserve one `{company}` placeholder in both locales, and check compatible stock coverage in each direction. Add new event topics only with a matching real event definition and appropriate scope. Review changed fingerprints and repeat the fixed-seed experiment. Treat sample accuracy, capped effects and visible coverage as tuning evidence. Campaign strategy and player enjoyment need integrated economic playtests.

[Implementation and replay](../architecture/news-intelligence.md) · [Verification](../engineering/phase-04-evidence.md)
