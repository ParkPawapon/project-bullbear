package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.navigation.Route;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.StakeDraft;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;

/** 13 Bank: bank.exe. Deposits are irreversible; interest goes to the wallet. */
final class BankScene implements SceneView {
    static final String[] ACCOUNT = {"banked", "goal"};
    static final String[] INCOME = {"interest", "income"};

    private static final String DEPOSIT_COLUMN = "deposit";
    private static final float COLUMN = (Terminal.SCREEN.width() - 20 - 4 - 24 - 14) / 2;

    @Override
    public void build(Group root, SceneContext context) {
        depositButton(context, depositColumn(draw(root, context, "bank.voice")));
    }

    /** Draws bank.exe; its deposit column shows the deposit state. */
    static RoundChrome.Window draw(Group root, SceneContext context, String voice) {
        var strings = context.strings();
        var window = RoundChrome.open(root, context, strings.get("bank.window"), Route.BANK, voice);
        var body = window.body();
        body.pad(10, 12, 10, 12);

        var account = column(context, strings.get("bank.account"));
        for (String row : ACCOUNT) {
            account.add(leader(context, row)).height(26).row();
        }
        var progress = new Table();
        progress.setBackground(
                Terminal.box(context, 0, PixelTheme.AMBER_DIM, 1, Outline.Style.DASHED));
        progress.add(
                Terminal.amber(context, strings.get("bank.progress"), 17, PixelTheme.AMBER_DIM));
        account.add(progress).height(22).padTop(2).padBottom(2).row();
        for (String row : INCOME) {
            account.add(leader(context, row)).height(26).row();
        }
        account.add(
                        context.ui()
                                .paragraph(
                                        strings.get("bank.note"),
                                        FontFamily.TERMINAL,
                                        18,
                                        PixelTheme.AMBER_DIM))
                .width(COLUMN)
                .padTop(4)
                .row();

        var deposit = column(context, strings.get("bank.deposit"));
        deposit.add(
                        RoundChrome.leader(
                                context, strings.get("bank.wallet"), strings.get("value.coin"), 20))
                .height(26)
                .row();
        deposit.add(Terminal.amber(context, strings.get("bank.amount"), 19, PixelTheme.AMBER_DIM))
                .padTop(2)
                .row();
        var session = context.session();
        deposit.add(
                        Terminal.field(
                                context,
                                session.deposit(),
                                StakeDraft.MAX_DIGITS,
                                session::typeDeposit))
                .height(44)
                .padTop(4)
                .row();
        var warning = new Table();
        warning.setBackground(Terminal.box(context, 0, PixelTheme.AMBER, 2, Outline.Style.SOLID));
        warning.pad(5, 8, 5, 8);
        warning.add(
                        context.ui()
                                .paragraph(
                                        strings.get("bank.permanent"),
                                        FontFamily.TERMINAL,
                                        19,
                                        PixelTheme.AMBER))
                .width(COLUMN - 20);
        deposit.add(warning).padTop(6).row();

        var columns = new Table();
        columns.add(account).width(COLUMN).top().padRight(14);
        columns.add(deposit).width(COLUMN).top();
        body.add(columns).growX().top().row();
        body.add().expandY().row();
        body.add(RoundChrome.divider(context)).growX().row();
        var foot = new Table();
        foot.add(Terminal.amber(context, strings.get("bank.open"), 19, PixelTheme.AMBER_DIM))
                .expandX()
                .left();
        var done = Terminal.button(context, strings.get("bank.done"), false);
        foot.add(done).height(44);
        body.add(foot).growX().padTop(6);
        Terminal.wire(context, done, context::back);
        deposit.setName(DEPOSIT_COLUMN);
        return window;
    }

    /** The deposit column of a drawn bank.exe. */
    static Table depositColumn(RoundChrome.Window window) {
        return window.body().findActor(DEPOSIT_COLUMN);
    }

    /** What a logged deposit shows in place of DEPOSIT: the note and ANOTHER. */
    static void logged(SceneContext context, Table deposit) {
        var strings = context.strings();
        var row = new Table();
        row.add(Terminal.amber(context, strings.get("bank.logged"), 20, PixelTheme.AMBER))
                .expandX()
                .left();
        var another = Terminal.button(context, strings.get("bank.another"), false);
        row.add(another).height(44);
        deposit.add(row).growX().padTop(8).row();
        Terminal.wire(context, another, () -> context.replace(SceneId.BANK));
    }

    /** The DEPOSIT button under the warning; it asks before banking. */
    static void depositButton(SceneContext context, Table deposit) {
        var button = Terminal.button(context, context.strings().get("bank.deposit.button"), true);
        deposit.add(button).height(44).left().fill(false, false).padTop(8).row();
        var feedback = Terminal.amber(context, "", 18, PixelTheme.AMBER_DIM);
        deposit.add(feedback).left().row();
        Terminal.wire(
                context,
                button,
                () -> {
                    if (context.session().hasDepositDraft()) {
                        context.open(SceneId.BANK_CONFIRM);
                    } else {
                        feedback.setText(context.strings().get("bank.deposit.required"));
                    }
                });
    }

    private static Table leader(SceneContext context, String row) {
        var strings = context.strings();
        return RoundChrome.leader(
                context, strings.get("bank." + row), strings.get("bank." + row + ".value"), 20);
    }

    private static Table column(SceneContext context, String title) {
        var column = new Table();
        column.top().left();
        column.defaults().growX().left();
        column.add(Terminal.amber(context, title, 23, PixelTheme.AMBER)).row();
        column.add(RoundChrome.divider(context)).padTop(2).padBottom(4).row();
        return column;
    }
}
