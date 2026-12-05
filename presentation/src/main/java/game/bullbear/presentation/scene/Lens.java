package game.bullbear.presentation.scene;

import java.util.Locale;

/** The room's lens filter, a tweak of the design: how coarse the dither over the room is. */
public enum Lens {
    /** The design's default: 3-unit dither cells. */
    FINE(""),
    /** Coarser 5-unit dither cells. */
    CHUNKY("-chunky", true),
    /** The clean drawing, without the lens. */
    OFF("-off", false);

    private final String suffix;
    private final boolean dithered;

    Lens(String suffix) {
        this(suffix, true);
    }

    Lens(String suffix, boolean dithered) {
        this.suffix = suffix;
        this.dithered = dithered;
    }

    /** The suffix of this lens's plate files. */
    public String suffix() {
        return suffix;
    }

    /** Whether the plates are dithered, so they scale without smoothing. */
    public boolean dithered() {
        return dithered;
    }

    /** The name the ledger shows. */
    public String label() {
        return name().toUpperCase(Locale.ROOT);
    }

    /** The next lens, wrapping round, as the ledger's select steps. */
    public Lens next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
