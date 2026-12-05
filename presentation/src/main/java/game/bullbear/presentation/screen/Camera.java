package game.bullbear.presentation.screen;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import game.bullbear.presentation.theme.PixelTheme;

/** The camera move between the desk and the monitor, as the room drawing defines it. */
final class Camera {
    /** The design pushes in by 2.5 and shifts the frame by (-375, -220) from its top-left. */
    static final float ZOOM = 2.5f;

    static final float SHIFT_X = -375;
    static final float SHIFT_Y = -220;
    static final float SECONDS = 1.1f;

    private Camera() {}

    /** The bottom-left stage position of the plate when the camera is at the monitor. */
    static float pushedX() {
        return SHIFT_X;
    }

    static float pushedY() {
        return PixelTheme.CANVAS_HEIGHT - (PixelTheme.CANVAS_HEIGHT * ZOOM + SHIFT_Y);
    }

    static void pushIn(Actor plate, Actor overlay, Runnable arrived) {
        plate.setOrigin(0, 0);
        overlay.addAction(Actions.fadeOut(0.25f));
        plate.addAction(
                Actions.sequence(
                        Actions.parallel(
                                Actions.moveTo(pushedX(), pushedY(), SECONDS, Interpolation.pow3),
                                Actions.scaleTo(ZOOM, ZOOM, SECONDS, Interpolation.pow3)),
                        Actions.run(arrived)));
    }

    static void pullOut(Actor plate, Actor overlay, Runnable settled) {
        plate.setOrigin(0, 0);
        plate.setPosition(pushedX(), pushedY());
        plate.setScale(ZOOM);
        overlay.getColor().a = 0;
        overlay.addAction(Actions.delay(SECONDS * 0.7f, Actions.fadeIn(0.3f)));
        plate.addAction(
                Actions.sequence(
                        Actions.parallel(
                                Actions.moveTo(0, 0, SECONDS, Interpolation.pow3),
                                Actions.scaleTo(1, 1, SECONDS, Interpolation.pow3)),
                        Actions.run(settled)));
    }
}
