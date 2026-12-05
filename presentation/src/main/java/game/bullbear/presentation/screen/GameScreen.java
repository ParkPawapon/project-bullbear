package game.bullbear.presentation.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import game.bullbear.application.catalog.GameDesignCatalog;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StageMoment;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import game.bullbear.presentation.ui.Ui;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The one screen: a fixed 1280 × 720 stage that shows the current scene. */
public final class GameScreen extends ScreenAdapter {
    private final Stage stage;
    private final Color background = PixelTheme.background();
    private final SceneFlow flow = new SceneFlow(SceneId.DESK);
    private final Map<SceneId, SceneView> scenes = new EnumMap<>(SceneId.class);
    private final Group layer = new Group();
    private final SceneContext context;
    private int focus = -1;
    private boolean disposed;

    public GameScreen(Skin skin, UiStrings strings, GameDesignCatalog catalog, String version) {
        stage = new Stage(new FitViewport(PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT));
        try {
            context =
                    new SceneContext(
                            new Ui(skin),
                            strings,
                            flow,
                            catalog,
                            version,
                            this::open,
                            this::back,
                            () -> Gdx.app.exit());
            register();
            stage.addActor(layer);
            showCurrent();
            bindKeyboard();
        } catch (RuntimeException | Error failure) {
            try {
                dispose();
            } catch (RuntimeException | Error cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    private void register() {
        scenes.put(SceneId.DESK, new DeskScene());
        scenes.put(SceneId.MONITOR, new MonitorScene());
        scenes.put(SceneId.NEW_CONTRACT, new NewContractScene());
        scenes.put(SceneId.LEDGER, new LedgerScene());
        scenes.put(SceneId.TERMS, new TermsScene());
        scenes.put(SceneId.IDOL, new IdolScene());
        scenes.put(SceneId.DOOR, new DoorScene());
        scenes.put(SceneId.LEFT_ROOM, new LeftRoomScene());
        scenes.put(SceneId.ROUND_START, new RoundStartScene());
        scenes.put(SceneId.NEWS, new NewsScene());
        scenes.put(SceneId.STOCKS, new StocksScene());
        scenes.put(SceneId.CONFIRM, new ConfirmScene());
        scenes.put(SceneId.REVEAL, new RevealScene());
        scenes.put(SceneId.RESULT, new ResultScene(false));
        scenes.put(SceneId.RESULT_FINAL, new ResultScene(true));
        scenes.put(SceneId.BANK, new BankScene());
        scenes.put(SceneId.BANK_CONFIRM, new BankConfirmScene());
        scenes.put(SceneId.BANK_DONE, new BankDoneScene());
        scenes.put(SceneId.SHOP, new ShopScene(false));
        scenes.put(SceneId.SHOP_BOUGHT, new ShopScene(true));
        scenes.put(SceneId.STAGE_REVIEW, new StageReviewScene());
        scenes.put(SceneId.CLEARED, new MomentScreenScene(StageMoment.CLEARED));
        scenes.put(SceneId.GAME_OVER, new MomentScreenScene(StageMoment.VOID));
        scenes.put(SceneId.VICTORY, new MomentScreenScene(StageMoment.PAID));
        scenes.put(
                SceneId.PAID_DESK,
                new MomentDeskScene(
                        StageMoment.PAID,
                        Plate.DESK_PAID,
                        440,
                        List.of(
                                new MomentDeskScene.Choice(
                                        "moment.replay",
                                        PixelTheme.INK_HEAVY,
                                        0,
                                        context -> context.open(SceneId.VICTORY)),
                                new MomentDeskScene.Choice(
                                        "moment.paid.finish",
                                        PixelTheme.INK_HEAVY,
                                        0,
                                        context -> {
                                            context.session().newContract();
                                            context.flowHome();
                                        }),
                                new MomentDeskScene.Choice(
                                        "moment.paid.keep",
                                        PixelTheme.SEAL,
                                        -1.5f,
                                        context ->
                                                SceneId.forName("ENDLESS")
                                                        .ifPresent(
                                                                scene -> {
                                                                    context.session().nextStage();
                                                                    context.restart(scene);
                                                                })))));
        scenes.put(
                SceneId.VOID_DESK,
                new MomentDeskScene(
                        StageMoment.VOID,
                        Plate.DESK_VOID,
                        440,
                        List.of(
                                new MomentDeskScene.Choice(
                                        "moment.replay",
                                        PixelTheme.INK_HEAVY,
                                        0,
                                        context -> context.open(SceneId.GAME_OVER)),
                                new MomentDeskScene.Choice(
                                        "moment.void.leave",
                                        PixelTheme.INK_HEAVY,
                                        0,
                                        context -> {
                                            context.session().newContract();
                                            context.flowHome();
                                        }),
                                new MomentDeskScene.Choice(
                                        "moment.void.sign",
                                        PixelTheme.SEAL,
                                        -1.5f,
                                        context -> {
                                            context.session().newContract();
                                            context.restart(SceneId.ROUND_START);
                                        }))));
        scenes.put(
                SceneId.CLEARED_DESK,
                new MomentDeskScene(
                        StageMoment.CLEARED,
                        Plate.DESK_CLEARED,
                        420,
                        List.of(
                                new MomentDeskScene.Choice(
                                        "moment.replay",
                                        PixelTheme.INK_HEAVY,
                                        0,
                                        context -> context.open(SceneId.CLEARED)),
                                new MomentDeskScene.Choice(
                                        "moment.cleared.next",
                                        PixelTheme.SEAL,
                                        -1.5f,
                                        context -> {
                                            context.session().nextStage();
                                            context.restart(SceneId.ROUND_START);
                                        }))));
        for (SceneId scene : SceneId.values()) {
            if (!scenes.containsKey(scene)) {
                throw new IllegalStateException("No view for scene " + scene);
            }
        }
    }

    private void open(SceneId scene) {
        flow.open(scene);
        showCurrent();
    }

    private void back() {
        flow.back();
        showCurrent();
    }

    private void showCurrent() {
        stage.setKeyboardFocus(null);
        stage.setScrollFocus(null);
        layer.clearChildren();
        layer.clearActions();
        layer.getColor().a = 1;
        layer.setSize(PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
        focus = -1;
        context.resetFocus();
        scenes.get(flow.current()).build(layer, context);
    }

    SceneId current() {
        return flow.current();
    }

    /** Shows a scene directly, without a way back to the one before it. */
    void display(SceneId scene) {
        flow.replace(scene);
        showCurrent();
    }

    private void bindKeyboard() {
        stage.addListener(
                new InputListener() {
                    private boolean shift;

                    @Override
                    public boolean keyDown(InputEvent event, int keycode) {
                        if (keycode == Keys.SHIFT_LEFT || keycode == Keys.SHIFT_RIGHT) {
                            shift = true;
                        }
                        if (keycode == Keys.TAB) {
                            moveFocus(shift ? -1 : 1);
                            return true;
                        }
                        if (keycode == Keys.ESCAPE && !flow.atHome()) {
                            back();
                            return true;
                        }
                        return false;
                    }

                    @Override
                    public boolean keyUp(InputEvent event, int keycode) {
                        if (keycode == Keys.SHIFT_LEFT || keycode == Keys.SHIFT_RIGHT) {
                            shift = false;
                        }
                        if (keycode == Keys.ENTER || keycode == Keys.SPACE) {
                            return pressFocused();
                        }
                        return false;
                    }
                });
    }

    /** Moves keyboard focus through the scene's controls; focus lights them like the pointer. */
    void moveFocus(int step) {
        var targets = context.focusables();
        if (targets.isEmpty()) {
            return;
        }
        if (focus >= 0 && focus < targets.size()) {
            targets.get(focus).hover().accept(false);
        }
        focus =
                focus < 0
                        ? (step > 0 ? 0 : targets.size() - 1)
                        : Math.floorMod(focus + step, targets.size());
        targets.get(focus).hover().accept(true);
    }

    /** Presses the focused control, as Enter or Space does. */
    boolean pressFocused() {
        var targets = context.focusables();
        if (focus < 0 || focus >= targets.size()) {
            return false;
        }
        targets.get(focus).press().run();
        return true;
    }

    /** Builds every scene through the same views the player reaches, then returns home. */
    public void verifyNavigation() {
        for (int pass = 0; pass < 2; pass++) {
            for (SceneId scene : SceneId.values()) {
                display(scene);
                stage.act(0);
                if (!layer.hasChildren()) {
                    throw new IllegalStateException("Scene " + scene + " drew nothing");
                }
            }
        }
        flow.home();
        showCurrent();
        if (Gdx.input.getInputProcessor() != stage) {
            throw new IllegalStateException("Game input processor detached");
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(background);
        stage.getViewport().apply();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            stage.getViewport().update(width, height, true);
        }
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        if (!disposed) {
            disposed = true;
            try {
                hide();
            } finally {
                stage.dispose();
            }
        }
    }
}
