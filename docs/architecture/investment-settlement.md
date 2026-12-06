# Investment and settlement

Phase 05 connects the actual market and news to the active headless game. The desktop still uses the catalog and its existing UI preview. An active `GameSession` is constructed with game and market rules, news rules, a reward policy, a catalog, and a replay seed supplied by trusted composition. None of the player commands takes those inputs.

```mermaid
flowchart TD
    desktop --> presentation
    desktop --> application
    presentation --> application
    application --> domain
    subgraph application
        Session[GameSession]
        Rounds[NewsRoundSession]
        Offers[ShopOffers]
        Views[InvestmentView]
        Session --> Rounds
        Session --> Offers
        Session --> Views
    end
    subgraph domain
        Run[GameRun and Investment]
        Markets[MarketEngine]
        News[NewsEngine]
        Payout[PortfolioPayout]
    end
    Session --> Run
    Session --> Payout
    Rounds --> Markets
    Rounds --> News
```

## Commands and accepted state

`start(RunId)` establishes the existing `ROUND_ENTRY`. `openFirstRound(RoundKey)` freezes the real market context and edition before planning. It uses the starting wallet from `GameRules`. Later-round credit belongs to the package-private `enterRound(RoundKey, CoinAmount, CoinAmount)` seam. `continueRound` and `closeCampaignStage` preserve the existing structural transitions. `deposit` preserves the wallet-to-bank-only rule and works during planning and after settlement, including the final deposit window.

`previewInvestment` reads the current wallet and the typed, immutable `Investment.Allocation`. It returns invested Coin, remaining wallet, exposure and goal gap. `confirmInvestment` passes the same typed allocation to `GameRun.commit`, which rechecks the current wallet and locks funds once. A separate `retrySettlement(RoundKey)` derives the result from the existing commitment whenever a recoverable failure leaves it pending. Repeated confirmation, stale keys and retry after acceptance are rejected using the existing error convention.

```mermaid
sequenceDiagram
    participant Client
    participant Session as GameSession
    participant Run as GameRun
    participant Rounds as NewsRoundSession
    participant Payout as PortfolioPayout
    Client->>Session: openFirstRound(key)
    Session->>Rounds: prepare from accepted market and full news
    Session->>Run: enter with authorized claims
    Client->>Session: confirmInvestment(key, allocation)
    Session->>Run: validate and lock stake
    Session->>Rounds: resolve frozen round and stage successor
    Rounds-->>Session: detached market and authorized history
    Session->>Payout: exact payout from all five effective returns
    Session->>Session: prepare shop rotation and public result
    Session->>Run: validate and apply settlement
    Session->>Session: install successor and result under the same monitor
    Session-->>Client: accepted result
```

`NewsRoundSession.afterAcceptance` validates the owning proposal and predecessor without updating the live instance. It returns a detached successor with accepted market and news. `GameRun.settle` computes and validates the next balances, shop and result before its first write. Once it succeeds, `GameSession` installs the detached successor and final view with two reference assignments. Every active command and public snapshot uses the same monitor. The active owner exposes immutable snapshots. Its original structural-only constructor remains available to the Phase 02 callers.

```mermaid
sequenceDiagram
    participant Client
    participant Session as GameSession
    participant Run as GameRun
    Client->>Session: confirmInvestment(key, allocation)
    alt Invalid or stale command
        Session-->>Client: rejection, planning remains
    else Valid lock followed by failed settlement
        Session->>Run: lock once
        Session-->>Client: numerical limit or settlement unavailable
        Client->>Session: retrySettlement(same key)
        Session->>Session: use same prepared context and locked stake
    end
```

```mermaid
stateDiagram-v2
    [*] --> ROUND_ENTRY
    ROUND_ENTRY --> PLANNING: trusted entry
    PLANNING --> PLANNING: preview or deposit
    PLANNING --> INVESTMENT_COMMITTED: valid lock
    INVESTMENT_COMMITTED --> INVESTMENT_COMMITTED: acceptance fails
    INVESTMENT_COMMITTED --> POST_RESULT: all state accepted
    POST_RESULT --> POST_RESULT: result reads or deposit
    POST_RESULT --> ROUND_ENTRY: explicit continue or successful stage close
    POST_RESULT --> GAME_OVER: final deposit window closed below goal
    POST_RESULT --> VICTORY: final campaign goal met
```

Run identity, round ordinal, expected phase, owning market predecessor and immutable rules govern acceptance. The aggregate freezes deposit, shop interactions and access while a stake is locked. Calculation or preflight failures leave the original commitment pending and every accepted balance/history/offer revision unchanged. Deterministic numerical exhaustion can make that commitment unrecoverable under the same rules. The transaction guarantee covers this in-memory process and expected Java failures. Save and crash recovery belong to later work.

## Accounting and public data

For each leg, `PortfolioPayout` forms `stake × (10000 + effectiveReturnBps)` with `BigInteger`. It rounds the combined payout to whole Coin, nearest with ties upward. Integer residual goes to the largest positive remainders, with StockId declaration order breaking ties. Two one-Coin legs returning +5000 bps pay three Coin total, split as two and one in canonical order. Net profit is payout minus stake. A zero-bps accepted movement is `FLAT`. The displayed portfolio return uses settled net Coin and signed nearest rounding with ties away from zero. The underlying market enforces its configured bounds before payout, and the pure calculator also validates the mathematical long-only range.

The reward is zero for break-even or loss. The provisional positive-profit schedule is one special unit per started 100 Coin of net profit, capped at ten per investment. Current and accepted views distinguish `walletBeforeLock` and `walletAfterSettlement`. A later deposit changes the current wallet and bank while the accepted result remains stable. All five results include accepted before/after indices and effective bps. Unselected stocks show zero stake and payout.

Planning and committed views show authorized claims and previous accepted market data. Accepted observations come from the frozen entitlement, and only after settlement. The current history can be requested in English or Thai, while the retained settlement stores its English observation snapshot. Internal news editions, raw effects, identifiers of inaccessible articles, seeds and market attributions stay inside the owning logic. The observed price movement still reflects hidden legitimate effects.

`ShopOffers` draws from the supplied charm catalog using a separate addressed random namespace. An active catalog gets deterministic initial offers and a complete rotation per accepted investment. The existing slot contract allows repeated definitions. An empty catalog has unavailable slots and no revision change. Phase 07 owns actual content, purchases, effects and any revised duplication policy.

[Decisions and next-phase boundaries](../design/phase-05-investment-decisions.md) · [Verification](../engineering/phase-05-evidence.md)
