package game.bullbear.presentation.scene;

import game.bullbear.presentation.navigation.Route;
import java.util.Optional;

/** One scene per frame of the Bullbear scene map. */
public enum SceneId {
    /** 01 The desk: home. */
    DESK("01"),
    /** 02 At the monitor: the terminal's title screen. */
    MONITOR("02"),
    /** 02a Sign a new contract? */
    NEW_CONTRACT("02a"),
    /** 03 Ledger: settings. */
    LEDGER("03"),
    /** 04 Contract: how to play. */
    TERMS("04"),
    /** 05 Charm idol. */
    IDOL("05"),
    /** 06 Door: quit? */
    DOOR("06"),
    /** 06a Left the room. */
    LEFT_ROOM("06a"),
    /** 07 Round start: interest paid before the news. */
    ROUND_START("07"),
    /** 08 News: news.net. */
    NEWS("08", Route.NEWS),
    /** 09 Stocks: stocks.exe. */
    STOCKS("09", Route.STOCKS),
    /** 10 Confirm purchase. */
    CONFIRM("10"),
    /** 11 Market reveal. */
    REVEAL("11"),
    /** 12 Round result. */
    RESULT("12"),
    /** 12a Round result: round 3, which closes the stage. */
    RESULT_FINAL("12a"),
    /** 13 Bank: bank.exe. */
    BANK("13", Route.BANK),
    /** 13a Bank: confirm deposit. */
    BANK_CONFIRM("13a"),
    /** 13b Bank: deposited. */
    BANK_DONE("13b"),
    /** 14 Shop: shop.exe. */
    SHOP("14", Route.SHOP),
    /** 14a Shop: bought. */
    SHOP_BOUGHT("14a"),
    /** 15 Stage review: after round 3. */
    STAGE_REVIEW("15"),
    /** 16 Stage cleared: on the monitor. */
    CLEARED("16"),
    /** 16a Stage cleared: the desk. */
    CLEARED_DESK("16a"),
    /** 17 Game over: on the monitor. */
    GAME_OVER("17"),
    /** 17a Game over: the desk. */
    VOID_DESK("17a"),
    /** 18 Victory: on the monitor. */
    VICTORY("18"),
    /** 18a Victory: the desk. */
    PAID_DESK("18a"),
    /** 19 Endless round: keep going after victory. */
    ENDLESS("19");

    private final String frame;
    private final Route app;

    SceneId(String frame) {
        this(frame, null);
    }

    SceneId(String frame, Route app) {
        this.frame = frame;
        this.app = app;
    }

    /** The terminal app this scene is, if any, for the taskbar. */
    public Optional<Route> app() {
        return Optional.ofNullable(app);
    }

    /** A scene by its enum name, for buttons whose target arrives in a later frame. */
    public static Optional<SceneId> forName(String name) {
        for (SceneId scene : values()) {
            if (scene.name().equals(name)) {
                return Optional.of(scene);
            }
        }
        return Optional.empty();
    }

    /** The scene that opens a terminal app from the taskbar, once it exists. */
    public static Optional<SceneId> forApp(Route route) {
        for (SceneId scene : values()) {
            if (scene.app == route) {
                return Optional.of(scene);
            }
        }
        return Optional.empty();
    }

    /** The frame number in the scene map. */
    public String frame() {
        return frame;
    }
}
