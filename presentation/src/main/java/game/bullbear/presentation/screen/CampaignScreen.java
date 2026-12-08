package game.bullbear.presentation.screen;

import static game.bullbear.domain.game.GamePhase.PLANNING;
import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static game.bullbear.presentation.theme.PixelTheme.*;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.UIUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import game.bullbear.application.game.GameSession;
import game.bullbear.application.game.InvestmentView;
import game.bullbear.application.game.ProgressionView;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.Investment;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunId;
import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.FoundationSkin;
import game.bullbear.presentation.ui.Ui;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Functional campaign panels using the existing canvas, skin, input and session. */
public final class CampaignScreen extends ScreenAdapter {
    private enum Page {
        NEWS,
        STOCKS,
        BANK,
        SHOP,
        RESULT
    }

    private record Confirmation(String prompt, Runnable action, Page after) {}

    private final Supplier<GameSession> createSession;
    private final Stage stage;
    private final Ui ui;
    private final Table root = new Table();
    private final Table content = new Table();
    private final ScrollPane scroll = new ScrollPane(content);
    private final FocusRing focus = new FocusRing();
    private final List<Focusable> controls = new ArrayList<>();
    private final Map<StockId, String> draft = new EnumMap<>(StockId.class);
    private GameSession session;
    private long lastRunId;
    private long depositNumber;
    private RoundKey draftKey;
    private Page page = Page.NEWS;
    private String depositText = "";
    private String status = "";
    private Confirmation confirmation;

    public CampaignScreen(Skin skin, Supplier<GameSession> createSession) {
        this.createSession = createSession;
        ui = new Ui(skin);
        stage = new Stage(new FitViewport(CANVAS_WIDTH, CANVAS_HEIGHT));
        try {
            root.setFillParent(true);
            root.top().left().pad(34);
            root.defaults().left().padBottom(7);
            content.top().left().pad(8);
            content.defaults().left().padBottom(7);
            scroll.setScrollingDisabled(true, false);
            scroll.setFadeScrollBars(false);
            stage.addActor(root);
            bindKeyboard();
            rebuild();
        } catch (RuntimeException | Error failure) {
            stage.dispose();
            throw failure;
        }
    }

    private void rebuild() {
        stage.unfocusAll();
        focus.reset();
        controls.clear();
        root.clearChildren();
        content.clearChildren();
        if (session == null) {
            header("BULLBEAR", "NORMAL CAMPAIGN");
            text("Read the wire, choose your stake and bank enough Coin before the bell.");
            button(content, "Start new run", this::start);
            button(content, "Exit", () -> Gdx.app.exit());
        } else {
            var state = session.current(EN);
            var progress = session.progression(EN).orElseThrow();
            header(
                    progress.stage().title(),
                    "NORMAL   |   ROUND "
                            + state.game().key().round()
                            + " / 3"
                            + "   |   WALLET "
                            + state.game().wallet().units()
                            + "   |   BANK "
                            + state.game().bank().units()
                            + " / "
                            + state.game().goal().units()
                            + "   |   SPECIAL "
                            + state.game().special().units());
            if (!state.game().key().equals(draftKey)) {
                draftKey = state.game().key();
                draft.clear();
                depositText = "";
            }
            if (confirmation != null) {
                displayConfirmation();
            } else {
                display(state, progress);
            }
        }
        root.add(scroll).width(1184).expandY().fillY().top().row();
        root.add(ui.paragraph(status, FontFamily.TERMINAL, 20, PAPER)).width(1160).height(29).row();
        root.validate();
        scroll.layout();
        scroll.setScrollY(0);
        scroll.updateVisualScroll();
        stage.setScrollFocus(scroll);
    }

    private void header(String title, String subtitle) {
        root.add(ui.text(title, FontFamily.ENGRAVED, 42, CREAM)).row();
        root.add(ui.text(subtitle, FontFamily.TERMINAL, 22, AMBER)).row();
    }

    private void display(InvestmentView.Current state, ProgressionView progress) {
        var key = state.game().key();
        switch (state.game().phase()) {
            case ROUND_ENTRY -> {
                text(progress.stage().briefing());
                if (key.ordinal() > 1) {
                    session.financialView()
                            .conditionalNextCredit()
                            .ifPresent(
                                    credit ->
                                            text(
                                                    "Next credit estimate: "
                                                            + credit.estimatedTotal().units()
                                                            + " Coin"));
                }
                button(
                        content,
                        "Open round",
                        () -> perform(() -> session.openRound(key), Page.NEWS));
            }
            case PLANNING, POST_RESULT -> {
                boolean planning = state.game().phase() == PLANNING;
                var tabs = new Table();
                tabs.defaults().padRight(12);
                if (planning) {
                    tab(tabs, "News", Page.NEWS);
                    tab(tabs, "Stocks", Page.STOCKS);
                } else {
                    tab(tabs, "Result", Page.RESULT);
                }
                tab(tabs, "Bank", Page.BANK);
                tab(tabs, "Shop", Page.SHOP);
                content.add(tabs).row();
                switch (page) {
                    case NEWS -> news(state);
                    case STOCKS -> stocks(state);
                    case BANK -> bank(key, progress);
                    case SHOP -> shop(key);
                    case RESULT -> result(state, progress);
                }
            }
            case INVESTMENT_COMMITTED -> {
                text("The stake is locked. Retry will use the same market and news.");
                button(
                        content,
                        "Retry settlement",
                        () -> perform(() -> session.retrySettlement(key), Page.RESULT));
            }
            case VICTORY, GAME_OVER, FINISHED, LIMIT_REACHED -> ending(progress);
        }
    }

    private void news(InvestmentView.Current state) {
        var view = state.planningNews().orElseThrow();
        var key = view.key();
        text(
                "SOURCES   "
                        + String.join(
                                "   ",
                                view.sources().stream()
                                        .map(
                                                source ->
                                                        source.id().name()
                                                                + (source.accessible()
                                                                        ? " open"
                                                                        : " locked"))
                                        .toList()));
        var lenses = state.game().truthLenses();
        if (view.articles().isEmpty()) {
            text("No reports from accessible sources this round.");
        }
        for (var article : view.articles()) {
            var claim = article.claim();
            text(
                    claim.source().name()
                            + " | "
                            + claim.stock().name()
                            + " | "
                            + claim.polarity().name()
                            + "   "
                            + article.headline());
            var tested =
                    view.investigations().stream()
                            .filter(
                                    observation ->
                                            observation.article().claim().id().equals(claim.id()))
                            .findFirst();
            if (tested.isPresent()) {
                text(
                        tested.orElseThrow().authentic()
                                ? "Truth Lens: authentic"
                                : "Truth Lens: false");
            } else if (!lenses.isEmpty()) {
                button(
                        "Investigate report",
                        () ->
                                perform(
                                        () ->
                                                session.investigate(
                                                        key, lenses.getFirst(), claim.id(), EN),
                                        Page.NEWS));
            }
        }
    }

    private void stocks(InvestmentView.Current state) {
        text("Enter a whole Coin stake for each stock you want to buy.");
        for (var stock : StockId.values()) {
            var quote = state.market().quotes().get(stock);
            String last =
                    quote.lastReturnBps().isPresent()
                            ? formatReturn(quote.lastReturnBps().getAsInt())
                            : "first round";
            var row = new Table();
            row.add(ui.text(stock.name() + "   " + last, FontFamily.TERMINAL, 24, CREAM))
                    .width(310);
            var field = field(draft.getOrDefault(stock, ""), value -> draft.put(stock, value));
            field.setName("stake-" + stock.name());
            row.add(field).width(210).height(36);
            content.add(row).row();
        }
        button(
                content,
                "Review investment",
                () ->
                        perform(
                                () -> {
                                    var amounts = new EnumMap<StockId, CoinAmount>(StockId.class);
                                    draft.forEach(
                                            (stock, amount) -> {
                                                if (!amount.isEmpty()) {
                                                    amounts.put(stock, coin(amount));
                                                }
                                            });
                                    var allocation = new Investment.Allocation(amounts);
                                    if (allocation.total().units() == 0) {
                                        throw new IllegalArgumentException(
                                                "Choose at least one positive stake.");
                                    }
                                    var key = state.game().key();
                                    session.previewInvestment(key, allocation);
                                    confirmation =
                                            new Confirmation(
                                                    "Invest "
                                                            + allocation.total().units()
                                                            + " Coin?",
                                                    () ->
                                                            session.confirmInvestment(
                                                                    key, allocation),
                                                    Page.RESULT);
                                },
                                Page.STOCKS));
    }

    private void bank(RoundKey key, ProgressionView progress) {
        var bank = session.financialView();
        text(
                progress.finalDepositWindow()
                        ? "Final deposit window for this stage."
                        : "Bank deposits are permanent.");
        text(
                "Still needed: "
                        + progress.goalGap().units()
                        + " Coin   |   Maximum deposit: "
                        + bank.maxDepositAmount().units()
                        + " Coin");
        bank.conditionalNextCredit()
                .ifPresent(
                        credit ->
                                text(
                                        "Estimated credit next round: "
                                                + credit.estimatedTotal().units()
                                                + " Coin"));
        if (!bank.canDeposit()) {
            text("A deposit is unavailable at the current wallet balance or round phase.");
            return;
        }
        var field = field(depositText, value -> depositText = value);
        field.setName("deposit");
        content.add(field).width(210).height(36).row();
        button(
                content,
                "Preview deposit",
                () ->
                        perform(
                                () -> {
                                    var amount = coin(depositText);
                                    var preview = session.previewDeposit(key, amount);
                                    if (!preview.allowed()) {
                                        throw new GameRejection(
                                                preview.rejectionReason().orElseThrow());
                                    }
                                    String request = "deposit-" + ++depositNumber;
                                    confirmation =
                                            new Confirmation(
                                                    "Deposit "
                                                            + amount.units()
                                                            + " Coin permanently?   "
                                                            + "Wallet after: "
                                                            + preview.resultingWallet().units()
                                                            + "   Bank after: "
                                                            + preview.resultingBank().units(),
                                                    () -> {
                                                        session.deposit(key, amount, request);
                                                        depositText = "";
                                                    },
                                                    Page.BANK);
                                },
                                Page.BANK));
    }

    private void shop(RoundKey key) {
        var shop = session.charmShop(EN);
        text(
                "PASSIVES "
                        + shop.ownedPassives()
                        + " / "
                        + shop.passiveCapacity()
                        + "   |   TRUTH LENS "
                        + shop.ownedTruthLenses()
                        + " / "
                        + shop.truthLensCapacity());
        for (var slot : shop.slots()) {
            if (slot.offer().isEmpty()) {
                text("Slot " + slot.id().number() + " is empty until settlement.");
                continue;
            }
            var offer = slot.offer().orElseThrow();
            text(
                    offer.name()
                            + "   |   "
                            + offer.rarity().name()
                            + "   |   "
                            + offer.price().units()
                            + " Special");
            text(offer.description());
            if (offer.rejection().isPresent()) {
                text(rejectionText(offer.rejection().orElseThrow()));
            } else {
                button(
                        "Buy " + offer.name(),
                        () ->
                                perform(
                                        () ->
                                                session.buyCharm(
                                                        key,
                                                        shop.revision(),
                                                        slot.id(),
                                                        offer.id()),
                                        Page.SHOP));
            }
        }
    }

    private void result(InvestmentView.Current state, ProgressionView progress) {
        var receipt = state.lastResult().orElseThrow();
        text(
                "Settled "
                        + receipt.invested().units()
                        + " Coin   |   Returned "
                        + receipt.returned().units()
                        + "   |   Net "
                        + signed(receipt.netProfit())
                        + "   |   Reward "
                        + receipt.reward().units()
                        + " Special");
        for (var stock : receipt.stocks()) {
            text(
                    stock.stock().name()
                            + "   "
                            + formatReturn(stock.move().returnBps())
                            + "   |   Stake "
                            + stock.invested().units()
                            + "   |   Returned "
                            + stock.returned().units());
        }
        var key = state.game().key();
        if (progress.nextEndlessStageExceedsLimit()) {
            progressionLimit(key);
        } else if (progress.finalDepositWindow()) {
            text("Final deposit window. Still needed: " + progress.goalGap().units() + " Coin.");
            button(
                    content,
                    "Close stage",
                    () ->
                            perform(
                                    () -> {
                                        if (progress.goalGap().units() > 0) {
                                            confirmation =
                                                    new Confirmation(
                                                            "The bank is below the goal. Closing ends this run.",
                                                            () -> session.closeStage(key),
                                                            Page.RESULT);
                                        } else {
                                            session.closeStage(key);
                                        }
                                    },
                                    Page.RESULT));
        } else {
            button(
                    content,
                    "Next round",
                    () -> perform(() -> session.continueRound(key), Page.NEWS));
        }
        if (key.endless()) {
            button(
                    content,
                    "End endless",
                    () ->
                            perform(
                                    () -> {
                                        confirmation =
                                                new Confirmation(
                                                        "Finish endless play and keep the campaign win?",
                                                        () -> session.finish(key),
                                                        Page.RESULT);
                                    },
                                    Page.RESULT));
        }
    }

    private void ending(ProgressionView progress) {
        var summary = progress.summary().orElseThrow();
        String outcome =
                switch (summary.outcome()) {
                    case CAMPAIGN_VICTORY, CAMPAIGN_FINISHED -> "CAMPAIGN WON";
                    case CAMPAIGN_GOAL_MISSED -> "GOAL MISSED";
                    case ENDLESS_GOAL_MISSED -> "ENDLESS GOAL MISSED";
                    case ENDLESS_FINISHED -> "ENDLESS FINISHED";
                    case LIMIT_REACHED -> "PROGRESSION LIMIT REACHED";
                };
        text(outcome);
        text(
                "Best completed stage: "
                        + progress.bestCompletedStage()
                        + "   |   Accepted rounds: "
                        + summary.totals().acceptedRounds()
                        + "   |   Net investment result: "
                        + summary.totals().netProfitCoin()
                        + " Coin");
        text(
                "Invested "
                        + summary.totals().investedCoin()
                        + " Coin   |   Round credits "
                        + summary.totals().roundCreditCoin()
                        + " Coin   |   Special earned "
                        + summary.totals().earnedSpecial()
                        + "   |   Special spent "
                        + summary.totals().spentSpecial());
        if (progress.nextEndlessStageExceedsLimit()) {
            progressionLimit(progress.key());
        } else if (summary.outcome() == ProgressionView.Outcome.CAMPAIGN_VICTORY) {
            button(
                    content,
                    "Continue endless",
                    () -> perform(() -> session.chooseEndless(progress.key()), Page.NEWS));
            button(
                    content,
                    "End campaign",
                    () -> perform(() -> session.finish(progress.key()), Page.RESULT));
        } else {
            button(content, "Start new run", this::start);
        }
    }

    private void progressionLimit(RoundKey key) {
        text("No higher stage or bank goal can be represented. Your completed stages are kept.");
        button(
                content,
                "Finish at progression limit",
                () -> perform(() -> session.finishAtProgressionLimit(key), Page.RESULT));
    }

    private void start() {
        perform(
                () -> {
                    var next = createSession.get();
                    next.start(new RunId(++lastRunId));
                    session = next;
                },
                Page.NEWS);
    }

    private void displayConfirmation() {
        var pending = confirmation;
        text(pending.prompt());
        button(
                content,
                "Confirm",
                () -> {
                    confirmation = null;
                    perform(pending.action(), pending.after());
                });
        button(
                content,
                "Cancel",
                () -> {
                    confirmation = null;
                    rebuild();
                });
    }

    private void perform(Runnable action, Page after) {
        try {
            status = "";
            action.run();
            page = after;
        } catch (GameRejection rejected) {
            status = rejectionText(rejected.reason());
        } catch (ArithmeticException | IllegalArgumentException invalid) {
            status = "Enter a positive whole Coin amount that fits the available balance.";
        }
        rebuild();
    }

    private static String rejectionText(GameRejection.Reason reason) {
        return switch (reason) {
            case WRONG_PHASE, STALE_INPUT ->
                    "This action is no longer available in the current round.";
            case INSUFFICIENT_COIN -> "Insufficient Coin.";
            case INSUFFICIENT_SPECIAL -> "Insufficient Special currency.";
            case PLANNING_RESERVE_REQUIRED -> "Leave at least 1 Coin in the wallet for this round.";
            case INVENTORY_FULL -> "Inventory is full.";
            case DUPLICATE_CHARM -> "You already own this charm.";
            case CLAIM_UNAVAILABLE -> "This report cannot be investigated.";
            case NUMERICAL_LIMIT ->
                    "The game reached a numerical limit. Review the available actions.";
            default -> "This action could not be completed. Review the current round.";
        };
    }

    private static CoinAmount coin(String value) {
        return new CoinAmount(Long.parseLong(value));
    }

    private static String signed(long amount) {
        return amount > 0 ? "+" + amount : Long.toString(amount);
    }

    private static String formatReturn(int bps) {
        return java.math.BigDecimal.valueOf(bps, 2).toPlainString() + "%";
    }

    private void text(String value) {
        content.add(ui.paragraph(value, FontFamily.TERMINAL, 24, CREAM)).width(1140).row();
    }

    private void tab(Table tabs, String label, Page target) {
        button(
                tabs,
                label,
                () -> {
                    page = target;
                    status = "";
                    rebuild();
                });
    }

    private void button(String label, Runnable invoke) {
        button(content, label, invoke);
    }

    private void button(Table group, String label, Runnable invoke) {
        var button = new Table();
        var normal = ui.fill(BAR);
        var highlighted = ui.fill(AMBER_DARK);
        button.setBackground(normal);
        button.pad(5, 16, 5, 16);
        button.add(ui.text(label, FontFamily.TERMINAL, 23, AMBER_BRIGHT));
        button.setName(label);
        var control =
                new Focusable(
                        button,
                        invoke,
                        active -> button.setBackground(active ? highlighted : normal));
        button.addListener(
                new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        if (button.getStage() == stage) {
                            invoke.run();
                        }
                    }

                    @Override
                    public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                        super.enter(event, x, y, pointer, from);
                        control.pointer(true);
                    }

                    @Override
                    public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
                        super.exit(event, x, y, pointer, to);
                        control.pointer(false);
                    }
                });
        controls.add(control);
        group.add(button).height(36);
        if (group == content) {
            group.row();
        }
    }

    private TextField field(String value, Consumer<String> changed) {
        var style =
                new TextField.TextFieldStyle(
                        ui.skin().getFont(FoundationSkin.INPUT_FONT),
                        color(CREAM),
                        ui.fill(AMBER),
                        ui.fill(AMBER_DARK),
                        ui.fill(BAR));
        style.cursor.setMinWidth(2);
        style.focusedBackground = ui.fill(AMBER_DEEP);
        var field = new TextField(value, style);
        field.setTextFieldFilter((input, c) -> c >= '0' && c <= '9');
        field.setFocusTraversal(false);
        field.setMaxLength(19);
        field.addListener(
                new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        changed.accept(field.getText());
                    }
                });
        field.addCaptureListener(
                new InputListener() {
                    @Override
                    public boolean keyDown(InputEvent event, int keycode) {
                        if ((UIUtils.ctrl() && keycode == Keys.V)
                                || (UIUtils.shift() && keycode == Keys.INSERT)) {
                            String clipboard = Gdx.app.getClipboard().getContents();
                            int length = field.getText().length() - field.getSelection().length();
                            if (clipboard == null
                                    || !clipboard.matches("[0-9]{1,19}")
                                    || length + clipboard.length() > 19) {
                                event.cancel();
                                return true;
                            }
                        }
                        return false;
                    }
                });
        controls.add(new Focusable(field, () -> {}, active -> {}));
        return field;
    }

    private void bindKeyboard() {
        stage.addListener(
                new InputListener() {
                    @Override
                    public boolean keyDown(InputEvent event, int keycode) {
                        if (keycode == Keys.ESCAPE && confirmation != null) {
                            confirmation = null;
                            rebuild();
                            return true;
                        }
                        if (keycode != Keys.TAB) {
                            return false;
                        }
                        focus.move(controls, UIUtils.shift() ? -1 : 1, stage.getKeyboardFocus());
                        var reached = focus.current(controls);
                        stage.setKeyboardFocus(reached instanceof TextField ? reached : null);
                        if (reached != null && reached.isDescendantOf(content)) {
                            var here = reached.localToAscendantCoordinates(content, new Vector2());
                            scroll.scrollTo(
                                    here.x, here.y, reached.getWidth(), reached.getHeight());
                        }
                        return true;
                    }

                    @Override
                    public boolean keyUp(InputEvent event, int keycode) {
                        return (keycode == Keys.ENTER || keycode == Keys.SPACE)
                                && focus.press(controls, stage.getKeyboardFocus());
                    }
                });
    }

    /** Exercise the same controls the player sees against the regular starting balances. */
    public void verifyGameplay() {
        click("Start new run");
        for (int round = 1; round <= RoundKey.ROUNDS_PER_STAGE; round++) {
            click("Open round");
            click("Stocks");
            enterDigits("stake-STABLE", "1");
            click("Review investment");
            click("Confirm");
            if (round == 1) {
                click("Bank");
                enterDigits("deposit", "150");
                click("Preview deposit");
                click("Confirm");
                click("Shop");
                click("Result");
            }
            click(round < RoundKey.ROUNDS_PER_STAGE ? "Next round" : "Close stage");
        }
        var active = session.progression(EN).orElseThrow();
        if (active.key().stage() != 2
                || active.bank().units() != 150
                || !active.stage().profileId().equals("information-war")) {
            throw new IllegalStateException("Campaign controls did not settle and close stage one");
        }
        stage.act(0);
        stage.draw();
    }

    private void enterDigits(String label, String digits) {
        click(label);
        if (!(stage.getKeyboardFocus() instanceof TextField)) {
            throw new IllegalStateException("Campaign field did not receive focus: " + label);
        }
        for (int i = 0; i < digits.length(); i++) {
            stage.keyTyped(digits.charAt(i));
        }
    }

    private void click(String label) {
        var actor = root.findActor(label);
        if (actor == null) {
            throw new IllegalStateException("Missing campaign control: " + label);
        }
        if (actor.isDescendantOf(content)) {
            var local = actor.localToAscendantCoordinates(content, new Vector2());
            scroll.scrollTo(local.x, local.y, actor.getWidth(), actor.getHeight());
            scroll.updateVisualScroll();
        }
        stage.act(0);
        var point =
                actor.localToStageCoordinates(
                        new Vector2(actor.getWidth() / 2, actor.getHeight() / 2));
        stage.stageToScreenCoordinates(point);
        if (!stage.touchDown((int) point.x, (int) point.y, 0, 0)) {
            throw new IllegalStateException(
                    "Campaign control did not receive a pointer event: " + label);
        }
        stage.touchUp((int) point.x, (int) point.y, 0, 0);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(background());
        stage.act(Math.min(delta, 0.1f));
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
