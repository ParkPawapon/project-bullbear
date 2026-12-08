# Phase 08 progression and replay

```mermaid
flowchart LR
    DesktopLauncher --> FoundationGame
    FoundationGame --> CampaignScreen
    CampaignScreen --> GameSession
    CampaignReplay --> GameSession
    GameSession --> GameRun
    GameSession --> NewsRoundSession
    GameSession --> ProgressionView
    GameRun --> RunStatistics
    NewsRoundSession --> StageProfile
    NewsRoundSession --> MarketEngine
    NewsRoundSession --> NewsEngine
```

## Start and command authority

`DesktopLauncher.campaign(seed)` composes `CampaignTuning.normal()` and `StageProfile.Schedule.NORMAL` with the existing market, news, economy and reward rules. A new run instance receives its own seed and run ID. Normal launches the live campaign, while `--preview` opens the historical visual walkthrough.

| Player flow | Application API |
|---|---|
| Briefing and progress | `GameSession.campaignStages(language)`, `progression(language)`. The same frozen stage schedule supplies UI and preparation. |
| Entry credit and news | `openRound(key)` preflights the Phase 06 credit and freezes one prepared edition and market context using the public stage pressure and existing passive effects. After preparation, `current(language)` exposes authorized reports. |
| Position and settlement | `previewInvestment(key, allocation)`, `confirmInvestment(key, allocation)`, `retrySettlement(key)`. The session accepts one settled result, payout, reward, market/news state and shop rotation. |
| Shop and investigation | `charmShop(language)`, `buyCharm(key, revision, slot, offer)`, `investigate(key, unit, article, language)`. Guards use current round, offer or item instance identity. |
| Bank | `financialView()`, `previewDeposit(key, amount)`, `deposit(key, amount, requestId)`. The planning reserve and final deposit window use the original economy contract. |
| Progression | `continueRound(key)` after rounds one and two. `closeStage(key)` after round three. `chooseEndless(key)` or `finish(key)` at victory. `finishAtProgressionLimit(key)` if a successful stage or campaign cannot advance within existing numeric bounds. |
| Summary | `ProgressionView.summary()` is available at victory and terminal outcomes. `RunStatistics` changes only on accepted opening credits, settlements and purchases. Totals use wide exact integers. |

`GameRun` owns balances and state. `GameSession` serializes commands and builds safe views. Presentation stores only typed input, focus, navigation and confirmations. Pressing or scrolling through the UI cannot apply game rules outside the session.

## Preparation and identity

`NewsRoundSession` reads the freeze-ready `StageProfile` using the current `RoundKey`. Both engines receive it for preparation. The market stores the drift delta with its prepared inputs, and news applies the bounded count and related-report policy before projecting authorized reports. Originals remain eligible for the existing event and report causality checks.

`CampaignReplay.record` executes developer-supplied intents and captures the observed acknowledgement or rejection. `CampaignReplay.play` executes the resulting tape again and validates every acknowledgement. The tape is immutable and bounded to 4,096 commands. Configuration identity binds market, news and economy fingerprints, reward, starting configuration, shop IDs and effect values, and the campaign/endless profile sequence. Receipt fields use length-prefixed UTF-8 scalars in stable order, with absolute run, stage and round IDs. The resulting digest identifies the recorded safe receipts, not the engine's private state. No seed, tape or future candidate is part of the player view.

## Phase 09 handoff

Keep the application APIs above. `CampaignScreen` presents the working flows and shares the original skin and fixed viewport. The upstream asset preview remains selectable. The shipped desktop font is English; Thai stage/briefing localization is available in the application API. Thai shaping and the final visual/audio treatment need their own native validation.
