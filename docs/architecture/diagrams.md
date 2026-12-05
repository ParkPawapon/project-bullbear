# Current foundation diagrams

Arrows in the first diagram represent direct Gradle project dependencies. The domain API is visible through the Java Library contract of `application`. The desktop backend is declared only in `desktop`.

```mermaid
flowchart TD
    Desktop["desktop · game.bullbear.desktop"]
    Presentation["presentation · game.bullbear.presentation"]
    Application["application · game.bullbear.application.catalog"]
    Domain["domain · game.bullbear.domain"]
    Desktop --> Presentation
    Desktop --> Application
    Presentation --> Application
    Application --> Domain
```

The launcher loads desktop preferences and constructs the catalog and game. The game owns the screen and skin, and the screen owns its stage and scene flow. Each scene is built by its own view over a room plate.

```mermaid
classDiagram
    class DesktopLauncher {
        +main(args)
    }
    class LauncherOptions {
        <<enumeration>>
        INTERACTIVE
        HELP
        VERSION
        DIAGNOSTICS
        SMOKE_TEST
        parse(args)
    }
    class GameDesignCatalog {
        +stockIds() List~StockId~
        +sourceIds() List~NewsSourceId~
        +charmCategories() List~CharmCategory~
    }
    class StockId {
        <<enumeration>>
        STABLE
        GROWTH
        VOLATILE
        FOLLOWER
        WILDCARD
    }
    class NewsSourceId {
        <<enumeration>>
        A
        B
        C
        D
        E
    }
    class CharmCategory {
        <<enumeration>>
        INFORMATION
        SOURCE_SPECIFIC
        CONDITIONAL_MULTIPLIER
    }
    class FoundationGame {
        +create()
        +render()
        +dispose()
        +smokeFrameRendered() boolean
    }
    class FoundationSkin {
        +create(plates) Skin
    }
    class GameScreen {
        +show()
        +render(delta)
        +resize(width, height)
        +hide()
        +dispose()
    }
    class SceneFlow {
        -current SceneId
        +open(scene)
        +back() SceneId
        +home()
    }
    class SceneId {
        <<enumeration>>
        DESK ... ENDLESS
        +frame() String
        +app() Optional~Route~
    }
    class UiSession {
        +hasSave() boolean
        +round() int
        +stage() int
        +settings() LedgerSettings
        +stake() StakeDraft
        +shelf() ShopShelf
    }
    Game <|-- FoundationGame
    ScreenAdapter <|-- GameScreen
    DesktopLauncher ..> LauncherOptions
    DesktopLauncher ..> DesktopDirectories
    DesktopLauncher ..> SettingsStore
    DesktopLauncher ..> DesktopDiagnostics
    SettingsStore ..> DesktopSettings
    DesktopLauncher ..> FoundationGame : constructs
    DesktopLauncher ..> GameDesignCatalog : constructs
    FoundationGame --> GameDesignCatalog
    FoundationGame *-- GameScreen
    FoundationGame *-- OwnedResources
    FoundationGame ..> FoundationSkin
    FoundationGame *-- Skin
    FoundationSkin ..> PixelTheme
    FoundationSkin ..> Skin : creates
    GameScreen --> Skin : borrows
    GameScreen *-- Stage
    GameScreen *-- SceneFlow
    GameScreen ..> SceneView : builds
    SceneFlow --> SceneId
    GameScreen ..> UiSession : scenes read and update
    SceneId --> Route : taskbar app
    GameDesignCatalog --> StockId
    GameDesignCatalog --> NewsSourceId
    GameDesignCatalog --> CharmCategory
```

The [architecture overview](overview.md) documents future package ownership. These diagrams correspond to the Phase 01.1 source.
