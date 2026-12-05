package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Actor;
import java.util.function.Consumer;

/** A control the keyboard can reach: focus lights it the way the pointer does. */
record Focusable(Actor actor, Runnable press, Consumer<Boolean> hover) {}
