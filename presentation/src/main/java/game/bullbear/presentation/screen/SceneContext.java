package game.bullbear.presentation.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import game.bullbear.application.catalog.GameDesignCatalog;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.Box;
import game.bullbear.presentation.scene.SceneFlow;
import game.bullbear.presentation.scene.SceneId;
import game.bullbear.presentation.scene.UiSession;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.theme.Plate;
import game.bullbear.presentation.ui.Caption;
import game.bullbear.presentation.ui.Ui;
import java.util.ArrayList;
import java.util.List;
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
    private final List<Focusable> focusables = new ArrayList<>();
    private final UiSession session = new UiSession();
    private boolean steppingBack;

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

    public UiSession session() {
        return session;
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

    /** Shows {@code scene} in place of the current one, so back skips the current one. */
    public void replace(SceneId scene) {
        flow.replace(Objects.requireNonNull(scene, "scene"));
        open.accept(scene);
    }

    /** Leaves the current scene and shows {@code scene} in place of the one before it. */
    public void replaceWithin(SceneId scene) {
        flow.back();
        replace(scene);
    }

    /** Starts again from the desk and opens {@code scene}, so back leads to the desk. */
    public void restart(SceneId scene) {
        flow.home();
        open.accept(Objects.requireNonNull(scene, "scene"));
    }

    /** Returns to the desk and forgets the way back, as after leaving the room. */
    public void flowHome() {
        flow.home();
        open.accept(flow.current());
    }

    public void exit() {
        exit.run();
    }

    /**
     * A plate's texture through the current lens. The default lens is loaded at start; another
     * lens's plates load the first time they are shown and stay in the skin, which owns them.
     */
    public Texture texture(Plate plate) {
        var lens = session.settings().lens();
        var skin = ui.skin();
        String key = plate.key(lens);
        if (!skin.has(key, Texture.class)) {
            var texture = new Texture(Gdx.files.classpath(plate.path(lens)));
            texture.setFilter(plate.filter(lens), plate.filter(lens));
            skin.add(key, texture);
        }
        return skin.get(key, Texture.class);
    }

    /** The full-frame room plate. */
    public Image plate(Plate plate) {
        var image = new Image(texture(plate));
        image.setBounds(0, 0, PixelTheme.CANVAS_WIDTH, PixelTheme.CANVAS_HEIGHT);
        return image;
    }

    /** An invisible clickable area over part of the room. */
    public Actor hotspot(Group root, Box box, String name, Runnable press) {
        return hotspot(root, box, name, press, lit -> {});
    }

    /** A clickable area that also lights while the pointer or keyboard focus is on it. */
    public Actor hotspot(
            Group root, Box box, String name, Runnable press, Consumer<Boolean> hover) {
        var area = new Actor();
        area.setName(name);
        area.setBounds(box.x(), box.stageY(), box.width(), box.height());
        root.addActor(area);
        return control(area, press, hover);
    }

    /** Makes a widget clickable and reachable by keyboard; hover reports pointer and focus. */
    public <T extends Actor> T control(T actor, Runnable press, Consumer<Boolean> hover) {
        actor.setTouchable(Touchable.enabled);
        var focusable = new Focusable(actor, press, hover);
        actor.addListener(
                new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        press.run();
                    }

                    @Override
                    public void enter(
                            InputEvent event, float x, float y, int pointer, Actor fromActor) {
                        super.enter(event, x, y, pointer, fromActor);
                        if (pointer == -1
                                && (fromActor == null || !fromActor.isDescendantOf(actor))) {
                            focusable.pointer(true);
                        }
                    }

                    @Override
                    public void exit(
                            InputEvent event, float x, float y, int pointer, Actor toActor) {
                        super.exit(event, x, y, pointer, toActor);
                        if (pointer == -1 && (toActor == null || !toActor.isDescendantOf(actor))) {
                            focusable.pointer(false);
                        }
                    }
                });
        focusables.add(focusable);
        return actor;
    }

    /** Set when the camera steps back from the monitor, so the desk can play the pull-out. */
    public void stepBackFromMonitor() {
        steppingBack = true;
    }

    /** Whether the desk is being reached by stepping back; reading it clears it. */
    public boolean takeStepBack() {
        boolean value = steppingBack;
        steppingBack = false;
        return value;
    }

    List<Focusable> focusables() {
        return focusables;
    }

    void resetFocus() {
        focusables.clear();
    }

    public Caption caption(Group root, String line) {
        var caption = new Caption(ui, strings.get("caption.heading"), line);
        root.addActor(caption);
        return caption;
    }
}
