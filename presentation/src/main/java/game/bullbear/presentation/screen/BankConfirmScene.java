package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.SceneId;

/** 13a Bank: confirm deposit. One more check before an irreversible deposit. */
final class BankConfirmScene implements SceneView {
    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var window = BankScene.draw(root, context, "bank.voice");
        BankScene.depositButton(context, BankScene.depositColumn(window));
        Question.ask(
                context,
                window.screen(),
                title(strings, context.session().deposit()),
                strings.get("bank.confirm.warning"),
                strings.get("bank.confirm.cancel"),
                context::back,
                strings.get("bank.confirm.bank"),
                () -> confirm(context));
    }

    private static void confirm(SceneContext context) {
        if (!context.session().hasDepositDraft()) {
            context.back();
            return;
        }
        context.session().commitDepositPreview();
        context.replaceWithin(SceneId.BANK_DONE);
    }

    /** Names the amount typed, or the placeholder when none was. */
    static String title(UiStrings strings, String typed) {
        String amount =
                typed.isEmpty()
                        ? strings.get("value.coin")
                        : strings.format("confirm.amount", typed);
        return strings.format("bank.confirm.title", amount);
    }
}
