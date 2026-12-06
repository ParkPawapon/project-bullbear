# Phase 05 investment decisions

| Decision | Resolution |
|---|---|
| D05-01, 02, 06, 07, 22 | Existing whole Coin types and positive committed allocations are authoritative. Settlement uses Phase 03 effective return bps. Conversion failures reject without rounding a balance down to a limit. Fees and effects remain outside this phase. |
| D05-03 | Accepted for Phase 05. Round aggregate payout to nearest whole Coin with ties upward. Assign residual to largest remainders, with canonical order Stable, Growth, Volatile, Follower, Wildcard on ties. |
| D05-04, 05 | Provisional. For positive net Coin profit `G`, reward `min(10, 1 + floor((G − 1)/100))`. Loss and break-even earn zero. A small raw gain that rounds to zero also earns zero. |
| D05-08–11, 15–17, 20 | Accepted in memory. The real market and full news prepare at entry. The commitment freezes access and debits once. A failed settlement retains the lock. Duplicate successful commands reject and the accepted result remains readable. Retain one latest result and reuse bounded accepted histories. |
| D05-12, 21 | Provisional exposure labels. More than 75% in one stock is concentrated, 50% through 75% moderate, and below 50% distributed. Empty draft has no concentration, and an empty wallet has no utilization ratio. Exposure shows the committed principal and cannot estimate future losses. |
| D05-13 | Accepted movements, payouts and authorized news observations are visible. Hidden contributions and exact attribution residuals stay private. |
| D05-14, 19 | Keep the final deposit window. Rotate all slots once for a supplied active catalog. With no approved offers, the shop stays unavailable. |
| D05-18 | Keep the Java, wrapper, CI, dependency locks and verification configuration. |

The minimum positive reward favors some small wins, while rounding can turn tiny market gains and losses into break-even rounds. Differences between fixed allocations use the same market outcomes in the diagnostic corpus. They do not measure attainability of campaign goals under Phase 06 economics. Final policy and tuning remain with the following phases.

| Phase | Handoff |
|---|---|
| 06 | Add the approved interest and entry-income policy at the trusted `enterRound` seam. Use settled Coin delta and current wallet/bank from the session. A post-settlement deposit remains legal. |
| 07 | Provide approved charm definitions and purchases. A deterministic offer path already accepts a supplied catalog. Future payout effects apply at the locked-portfolio settlement boundary, and access changes belong before the authorized-news freeze. |
| 08 | Continue from the current key, final deposit window and campaign result. Define a player-facing policy for finite index/wallet bounds, along with any approved endless, boss or replay mechanics. |
| 09 | Render planning read models and accepted results. Animation can interpolate accepted chart endpoints, with keyboard focus, skip and reduced-motion support. Keep signs and text readable independently of color. Revisiting the result reads the existing snapshot. |
| 10 | Use the replay and rounding diagnostics as regression evidence, then balance against full playtests and run the release checks. |
