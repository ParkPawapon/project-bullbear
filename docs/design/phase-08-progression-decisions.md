# Phase 08 progression decisions

The project lead delegated Normal-mode and boss-rule selection for this implementation. These settings define the first playable Normal profile. They are held fixed during a run and remain subject to human playtest feedback.

## Normal campaign

- Starting wallet is **1,000 Coin**, with an empty bank and zero Special. Sources A, B and C start accessible. The shop displays three slots, passive inventory holds four charms, and the Phase 07 Truth Lens inventory holds two units.
- Bank goals are **150, 350, 600, 900, 1,250, 1,700 and 2,300 Coin**. The Phase 06 exploratory schedule established the order of magnitude. With the integrated engine, the deposit-and-1-Coin policy finishes stage seven with 2,230 Coin, while some visible-news policies clear 2,300. See the controlled [balance results](phase-08-balance-report.md).
- Three accepted settlements and an explicit stage close are required at every stage. The final deposit window stays open after settlement three. The cumulative bank decides pass/fail. Neither the target nor the bank is reset on stage advance.
- The current Phase 03–07 market, news, payout, reward, credit, reserve and shop policies remain the economic baseline. Normal selects the authored preparation schedule below. Existing headless construction defaults to the neutral schedule for compatibility.
- Optional Easy/Hard profiles, persistent replay files, daily challenges and achievements are outside this increment.

## Public stage pressure

| Stage | Public profile | Applied before or during round preparation |
|---|---|---|
| 1 | Opening Bell | Baseline preparation, including identical seed draws |
| 2 | Information War | Add 1,200 bps to the related-report chance, leaving room for the configured event-news chance |
| 3 | The Volatility Trap | Multiply stock-specific noise by 1.20. The common market component follows the baseline |
| 4 | The Silent Market | Remove one base report down to the existing edition minimum. Apply passive article bonuses afterward. Preserve source authorizations |
| 5 | Credit Crisis | Subtract 45 bps from regime drift before each stock's existing mood beta |
| 6 | Black Swan | Use up to 400 bps of unused occurrence probability for one existing negative event. Keep the original occurrence and selection intervals |
| 7 | The Final Bell | Add 650 bps of related-report chance and multiply stock-specific noise by 1.10 |

Drift and volatility operate inside the existing market caps. A supplementary adverse event still uses an ordinary event ID, selection weights and a single causal occurrence. Report relationships retain existing truth and causal deduplication rules. Reopening a screen, previewing a decision and retrying settlement cannot reroll a prepared round.

## Endless and replay

Stage eight requires an explicit choice after victory. Endless repeats the six pressure profiles from stage two through seven. The Phase 06 growth rule is preserved: the greater of the floor of 125 percent of the previous goal or the previous goal plus 100 Coin. If the next stage number or goal cannot be represented, the successful run can be finalized as `LIMIT_REACHED` while keeping its campaign victory and completed stage.

Developer replay records and reruns typed commands under the same configuration ID, seed and run ID. The receipt fingerprint covers authoritative settlements and safe projections. The active player view contains no seed or private market candidate. This increment distributes no replay files or mid-run saves.
