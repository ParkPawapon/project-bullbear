# Banking and economy engine

Phase 06 implements the authoritative progressive interest policy, fixed minimum round income, irreversible deposit guards, deterministic endless goal policy, and player-safe financial projections across `domain.economy` and `application.game`. `GameRun` remains the single mutable owner of wallet, protected bank, special currency, locked stake, and run lifecycle, while `GameSession` serializes all active commands under its monitor and computes all round credits internally.

```mermaid
flowchart TD
    desktop["desktop / composition root"] --> presentation["presentation / libGDX shell"]
    desktop --> application
    presentation --> application
    application --> domain
    subgraph application["application.game"]
        Session["GameSession"]
        View["FinancialView"]
        InvestView["InvestmentView"]
        Rounds["NewsRoundSession"]
        Session --> View
        Session --> InvestView
        Session --> Rounds
    end
    subgraph domain["domain.economy and domain.game"]
        Run["GameRun"]
        Rules["EconomyRules"]
        Tuning["EconomyTuning"]
        Calc["RoundCreditCalculator"]
        Coin["CoinAmount"]
        Session --> Run
        Session --> Rules
        Session --> Calc
        Tuning --> Rules
        Calc --> Rules
        Calc --> Coin
        Rules --> Coin
    end
```

## Ownership and boundaries

| Component | Module | Responsibility | Forbidden |
|---|---|---|---|
| `EconomyRules`, `EconomyTuning` | `domain.economy` | Immutable tier thresholds, integer BPS rates, cap, fixed minimum income, `EndlessGoalPolicy`, SHA-256 `fingerprint()` | Mutable lists, floats, UI, RNG, system clock |
| `RoundCreditCalculator` | `domain.economy` | Pure exact `BigInteger` marginal interest, single floor, cap, additive minimum income, initial absolute round exemption | Mutating `GameRun`, reading market/news/time |
| `GameRun` | `domain.game` | Single source of truth for wallet, bank, special currency, locked stake, phase, Option B `PLANNING_RESERVE_REQUIRED` deposit guard | Arbitrary credit calculation, withdrawal APIs |
| `GameSession` | `application.game` | Authoritative `openRound`, `openFirstRound`, `deposit` (and bounded 64-entry idempotent overload), `closeStage`, `chooseEndless`, `finish`, `financialView`, `previewDeposit` | Accepting caller-supplied interest, credit, or next endless goal |
| `FinancialView` | `application.game` | Immutable `Snapshot`, `EntryCredit`, `NextCreditEstimate`, and pure `DepositPreview` without mutating state or RNG | Exposing hidden news, raw impacts, seeds, or mutating balances |

## Deposit and round-entry sequences

```mermaid
sequenceDiagram
    participant C as Client or headless driver
    participant S as GameSession
    participant D as GameRun
    participant N as NewsRoundSession
    C->>S: deposit(key, amount [, requestId])
    alt requestId seen with same key and amount
        S-->>C: stored GameSnapshot (no second debit)
    else requestId seen with mismatch
        S-->>C: GameRejection(STALE_INPUT)
    else new intent
        S->>D: deposit(key, amount)
        alt stable phase, amount <= wallet, not (PLANNING and wallet - amount == 0), no bank overflow
            D->>D: commit wallet - amount and bank + amount
            D-->>S: updated state
            S-->>C: accepted GameSnapshot
        else invalid or reserve violated
            D-->>S: GameRejection or IllegalArgumentException
            S-->>C: rejection, unchanged state and RNG
        end
    end
```

```mermaid
sequenceDiagram
    participant C as Client or headless driver
    participant S as GameSession
    participant Calc as RoundCreditCalculator
    participant N as NewsRoundSession
    participant D as GameRun
    C->>S: openRound(key)
    S->>S: require ROUND_ENTRY and matching key
    S->>Calc: calculateForRound(key, state.bank(), economy)
    Calc-->>S: Credit (0+0 on ordinal 1; interest + minimumIncome otherwise)
    S->>S: preflight wallet.plus(credit.total())
    S->>N: prepare(key) and extract claims
    S->>D: enter(RoundEntry(key, interest, minimumIncome, claims))
    D-->>S: PLANNING state
    S-->>C: accepted GameSnapshot
```

## State transitions and failure boundaries

```mermaid
stateDiagram-v2
    [*] --> ROUND_ENTRY: start(runId)
    ROUND_ENTRY --> PLANNING: openFirstRound / openRound (credit applied once)
    ROUND_ENTRY --> ROUND_ENTRY: failure before enter (state preserved for retry)
    PLANNING --> PLANNING: deposit leaving wallet >= 1 / previewDeposit
    PLANNING --> INVESTMENT_COMMITTED: confirmInvestment(positive stake)
    INVESTMENT_COMMITTED --> INVESTMENT_COMMITTED: settlement failure / retrySettlement
    INVESTMENT_COMMITTED --> POST_RESULT: atomic settlement accepted
    POST_RESULT --> POST_RESULT: deposit (full wallet allowed) / previewDeposit
    POST_RESULT --> ROUND_ENTRY: continueRound (rounds 1 or 2)
    POST_RESULT --> ROUND_ENTRY: closeStage (round 3 stages 1-6 or endless met)
    POST_RESULT --> VICTORY: closeStage (round 3 stage 7 goal met)
    POST_RESULT --> GAME_OVER: closeStage (round 3 bank < goal)
    VICTORY --> ROUND_ENTRY: chooseEndless (trusted EndlessGoalPolicy)
    VICTORY --> FINISHED: finish
    POST_RESULT --> FINISHED: finish (endless settled boundary)
```

## Exact interest and accounting formulas

For authoritative protected bank $B \ge 0$, denominator $D = 10{,}000$, ordered tiers with upper limits $u_i$ and nondecreasing rates $r_i \in [0, 10{,}000]$, cap $K \ge 0$, and minimum income $M > 0$:

```text
portion_i = max(0, min(B, u_i) - u_{i-1})    (with u_0 = 0 and final tier unbounded)
N         = sum_i (portion_i * r_i)          (exact BigInteger sum)
I         = min(K, floor(N / 10000))         (floored once after summing numerators)
C         = (key.ordinal() == 1) ? 0 : I + M (checked addition into CoinAmount)
```

Accounting identities hold across every transition in exact integer arithmetic (`BigInteger` when $W + B > \text{Long.MAX\_VALUE}$):

- Deposit $d$: $W' = W - d$, $B' = B + d$, $L' = L$, $S' = S$
- Eligible round entry: $W' = W + I + M$, $B' = B$, $L' = 0$, $S' = S$
- Commit stake $a$: $W' = W - a$, $L' = L + a$, $B' = B$
- Settlement payout $p$: $W' = W + p$, $L' = 0$, $B' = B$, $S' = S + \text{reward}(\max(0, p - a))$

[Economy decisions](phase-06-economy-decisions.md) · [Balance report](phase-06-balance-report.md) · [Verification evidence](phase-06-evidence.md)
