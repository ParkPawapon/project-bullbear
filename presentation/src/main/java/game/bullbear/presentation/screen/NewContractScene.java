package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Group;
import game.bullbear.presentation.scene.SceneId;

/** 02a Sign a new contract? Starting over with a save asks first. */
final class NewContractScene implements SceneView {
    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var screen = new MonitorScene().terminal(root, context, MonitorScene.NEW);
        Question.ask(
                context,
                screen,
                strings.get("contract.new.title"),
                strings.get("contract.new.warning"),
                strings.get("contract.new.cancel"),
                context::back,
                strings.get("contract.new.sign"),
                () -> {
                    context.session().newContract();
                    context.restart(SceneId.ROUND_START);
                });
    }
}
