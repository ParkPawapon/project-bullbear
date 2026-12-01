# Phase 04 news intelligence

The Java-only `domain.news` package generates complete fictional editions. It reuses the stock and source enums, structural `NewsClaim` and `GameCatalog.SourceDefinition`, and the market engine's event references and signed impact limit. `application.news` owns headless coordination, authorized views and post-acceptance history. Its only reference to the financial game owner is a read of the matching `GameRun.snapshot()` for access. `presentation` and `desktop` still compose the existing shell.

```mermaid
classDiagram
    direction LR
    class NewsRoundSession
    class GameRun
    class MarketEngine
    class NewsEngine
    class NewsRules
    class HeadlineCatalog
    class NewsEdition
    class Article["NewsEdition.Article"]
    class NewsClaim
    class MarketImpact
    class Accepted["NewsRoundSession.Accepted"]
    class Prepared["NewsRoundSession.Prepared"]
    class MarketState
    class PreparedRound
    class Proposal["NewsRoundSession.Proposal"]
    class Resolution
    class NewsHistory
    class NewsView
    NewsRoundSession *-- "1" NewsEngine
    NewsRoundSession *-- "1" MarketEngine
    NewsRoundSession *-- "1" Accepted
    NewsRoundSession *-- "0..1" Prepared
    NewsRoundSession *-- "0..1" Proposal
    NewsRoundSession ..> GameRun : optional trusted access
    NewsRoundSession ..> NewsView : projects
    NewsEngine --> "1" NewsRules
    NewsRules --> "1" HeadlineCatalog
    NewsEngine ..> PreparedRound
    NewsEngine ..> NewsEdition
    Accepted *-- "1" MarketState
    Accepted *-- "1" NewsHistory
    Prepared *-- "1" PreparedRound
    Prepared *-- "1" NewsEdition
    Proposal --> "1" Prepared
    Proposal *-- "1" Resolution
    NewsEdition *-- "1..8" Article
    Article *-- "1" NewsClaim
    NewsEdition *-- "1..8" MarketImpact : operative impacts
```

```mermaid
sequenceDiagram
    participant C as Trusted coordinator
    participant S as NewsRoundSession
    participant M as MarketEngine
    participant N as NewsEngine
    participant A as GameRun snapshot or configured access
    C->>S: prepare(round key)
    S->>M: prepare(accepted predecessor, key, market draws)
    M-->>S: private market context
    S->>N: prepare(context, news draws)
    N-->>S: frozen edition and complete impacts
    C->>S: view(key, language)
    S->>A: read matching access
    S-->>C: authorized headlines and known source labels
    C->>S: resolve(key)
    S->>A: capture trusted access
    S->>M: resolve(context, all operative impacts)
    alt Invalid market proposal
        M-->>S: failure
        S-->>C: accepted state preserved, frozen edition reusable
    else Valid market proposal
        S-->>C: opaque candidate, access frozen
        C->>S: accept(candidate)
        S->>M: check exact predecessor and obtain candidate state
        Note over S: Compute new authorized history and lifetime counts
        S-->>C: promote one accepted pair and return safe market snapshot
    end
```

## State and access

| Boundary | Data and authority |
|---|---|
| Prepare | `MarketEngine` validates absolute next-round identity against the accepted predecessor. `NewsRoundSession` creates the edition once and retains only one active context. Preparing the same active key reuses it. |
| Plan | `NewsView` maps only accessible claims, headline, category and descriptive source information. The normal configured harness takes its three initial sources from `GameRules.initialSources()`. An optional trusted adapter reads access from a real `GameRun` with the same key. That run and the adapter operate on the existing coordinator thread. |
| Resolve | The owner passes all operative impacts, regardless of access, to the exact cached market context. The first successful resolution captures the authorized source set. Retrying returns the same opaque `Proposal`. |
| Accept | The owner requires the exact proposal and prepared context. The pure market acceptance checks predecessor identity. The owner computes the next news history first, then swaps the combined market and news state and discards preparation. Duplicate, stale and foreign proposals fail before publication. |
| Read accepted | `NewsHistory` stores only authorized observation fields plus truth. It retains up to the configured count of recent editions. Accuracy uses checked lifetime counts for authorized, revealed independent primary claims. An empty sample displays unknown. |

The active DTO has no internal article, source reliability roll, severity multiplier, event identifier, cause, root seed, impact, total edition size or candidate quote. Public handles use the known ordinal and opaque addressed draws, without global slot indices. Unknown and inaccessible handles return the same generic error. Event-linked reports use the same public category and wording available to ordinary fictional reports. Public reports convey the claim. Only trusted acceptance exposes what was accurate. Later access cannot expose previously inaccessible historical observations. Accepted market returns can still provide indirect information about hidden influences.

## Generation and replay

`NewsRules` validates the complete set of five sources and the magnitude of every source/severity combination. It checks a bilingual catalog with bounded capacity and enough distinct eligible premises for every stock and direction. `HeadlineCatalog` canonicalizes template IDs and checks binary pairs. Content is held in immutable Java data and loaded without filesystem or network access. The original stock labels remain the formatting arguments.

1. Draw a total edition size and source for each slot. Slot zero is always independent. Subsequent slots can report on a previous binary premise or a compatible prepared market event. Ineligible slots become ordinary selections without retry.
2. Ordinary primary selection draws stock, direction, eligible category and template. It cannot reuse a premise for the same stock within the edition. A known event's corresponding premise is reserved at its affected stocks so it cannot generate an extra independent event shock.
3. Authenticity is `draw < reliabilityBps`. For a primary claim it resolves the sign. For related and event coverage it chooses whether the source publishes the accurate side of an already-known premise. Related reports preserve one actual binary outcome across all publications. Only the primary's influence is operative.
4. Calculate magnitude as `(baseBps × severityPermille + 500) / 1000`, using widened integer arithmetic, then apply the resolved sign. Configurations with zero or more than 3000 bps after rounding are rejected. One impact is emitted per primary. Market handles per-stock signed sums, the ±1800 bps combined cap, event attribution and final return caps.
5. Catalog event topics must match the actual event direction and cover its stock targets. Event and related reports contribute zero additional impacts. In particular the same fundamental event cannot be counted again because several sources reported it.

`AddressedRandom` shares the Phase 03 byte encoding with a different namespace, `bullbear-news-rng-v1`, and the news rules digest. It hashes the UTF-8 length-prefixed namespace, signed 64-bit root seed, raw SHA-256 rules digest, the 64-bit absolute round ordinal, separate length-prefixed channel and subject and signed 32-bit slot. Integers are big-endian. The first eight SHA-256 digest bytes seed the existing `SimulationRandom.seeded` for each bounded draw. Market keeps its Phase 03 namespace and byte-for-byte golden result. News does not consume the market's addresses. Run identity validates ownership and scopes handles to a run, while draw addresses use absolute ordinal for replay. Changes to rules may generate a new edition because the rules fingerprint participates in the draw addresses. Adding a later slot to the same address space does not shift existing draws.

The news fingerprint is SHA-256 of canonical field bytes, each prefixed with its UTF-8 byte length in decimal and a colon. Fields include schema/version, settings, source definitions in A–E order, ordered severity weights, primary patterns in key order, and event topics in ID order. Sorted target sets use market stock order. Bilingual strings participate in the fingerprint. Choosing a display language after preparation changes only the strings shown. See the [design tuning](../design/phase-04-news-design-addendum.md) and [test evidence](../engineering/phase-04-evidence.md) for the rules identity and checks.

## Future financial and intelligence use cases

Phase 05 should keep the prepared market/edition pair with the existing `GameSession` coordinator. When an actual `Investment.Commitment` validates, freeze access, resolve the market and construct a complete `Investment.Settlement` keyed to that commitment. Under the same owner, precompute the next accepted market and authorized news state, let `GameRun.settle` perform its checked transition, then install the already-prepared immutable market/news pair and publish. If settlement fails, discard the candidate and keep the same frozen market context and truth. The headless `accept` path proves market/news atomicity. The financial transaction will need its own integration tests.

Phase 07 will need to validate a visible opaque handle in the active round before consuming a fact-check item and authorizing a one-article truth reveal atomically. No caller-provided reveal flag is an entitlement. Extra publications, improved reliability and stronger influence apply to the next frozen edition with validated bounds. Visibility grants can show existing articles before lock. A payout multiplier belongs to settlement, while a fact-check result changes the player's information alone.
