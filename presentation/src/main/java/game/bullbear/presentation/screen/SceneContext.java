package game.bullbear.presentation.screen;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import game.bullbear.application.catalog.GameDesignCatalog;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.Box;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import game.bullbear.presentation.ui.Caption;
import game.bullbear.presentation.ui.Ui;
import java.util.Objects;
import java.util.function.Consumer;

/** What a scene needs: the toolkit, the copy, the way to other scenes and a way out. */
public final class SceneContext {
    private final Ui ui;
    private final UiStrings strings;
    private final SceneFlow flow;
    private final GameDesignCatalog catalog;
    private final String version;
    private final Consumer<SceneId> open;
    private final Runnable back;
    private final Runnable exit;

    SceneContext(
            Ui ui,
            UiStrings strings,
            SceneFlow flow,
            GameDesignCatalog catalog,
            String version,
            Consumer<SceneId> open,
            Runnable back,
            Runnable exit) {
        this.ui = ui;
        this.strings = strings;
        this.flow = flow;
        this.catalog = catalog;
        this.version = version;
        this.open = open;
        this.back = back;
        this.exit = exit;
    }

    public Ui ui() {
        return ui;
    }

    public UiStrings strings() {
        return strings;
    }

    public SceneFlow flow() {
        return flow;
    }

    public GameDesignCatalog catalog() {
        return catalog;
    }

    public String version() {
        return version;
    }

    public void open(SceneId scene) {
        open.accept(Objects.requireNonNull(scene, "scene"));
    }

    public void back() {
        back.run();
    }

    public void exit() {
        exit.run();
    }

    /** The full-frame room plate. */
    public Image plate(Plate plate) {
        var image = new Image(ui.skin().get(plate.key(), Texture.class));
        image.setBounds(0, 0, PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
        return image;
    }

    /** An invisible clickable area over part of the room. */
    public Actor hotspot(Group root, Box box, String name, Runnable press) {
        var area = new Actor();
        area.setName(name);
        area.setBounds(box.x(), box.stageY(), box.width(), box.height());
        area.addListener(
                new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        press.run();
                    }
                });
        root.addActor(area);
        return area;
    }

    public Caption caption(Group root, String line) {
        var caption = new Caption(ui, strings.get("caption.heading"), line);
        root.addActor(caption);
        return caption;
    }
}
