package game.bullbear.presentation;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** English copy for the scenes. The game ships no language choice. */
public final class UiStrings {
    static final String BUNDLE = "game.bullbear.presentation.ui";
    private final ResourceBundle bundle =
            ResourceBundle.getBundle(
                    BUNDLE,
                    Locale.ROOT,
                    ResourceBundle.Control.getNoFallbackControl(
                            ResourceBundle.Control.FORMAT_PROPERTIES));

    public String get(String key) {
        return bundle.getString(key);
    }

    /** A message with {0}-style arguments. */
    public String format(String key, Object... arguments) {
        return new MessageFormat(get(key), Locale.ENGLISH).format(arguments);
    }

    public boolean has(String key) {
        return bundle.containsKey(key);
    }
}
