package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;

/** 13b Bank: deposited. The deposit is logged; ANOTHER starts over, DONE goes back. */
final class BankDoneScene implements SceneView {
    @Override
    public void build(Group root, SceneContext context) {
        var window = BankScene.draw(root, context, "bank.voice.done");
        BankScene.logged(context, BankScene.depositColumn(window));
    }
}
