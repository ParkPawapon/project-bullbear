package game.bullbear.presentation.scene;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** A terminal menu: which items can be chosen and which one the cursor marks. */
public final class TerminalMenu {
    private final Map<String, Boolean> items = new LinkedHashMap<>();
    private String cursor;

    /** {@code enabled} lists, in order, whether each of {@code ids} can be chosen. */
    public TerminalMenu(List<String> ids, List<Boolean> enabled) {
        if (ids.size() != enabled.size() || ids.isEmpty()) {
            throw new IllegalArgumentException("Each menu item needs one enabled flag");
        }
        for (int index = 0; index < ids.size(); index++) {
            if (items.put(Objects.requireNonNull(ids.get(index)), enabled.get(index)) != null) {
                throw new IllegalArgumentException("Duplicate menu item " + ids.get(index));
            }
        }
        cursor =
                items.entrySet().stream()
                        .filter(Map.Entry::getValue)
                        .map(Map.Entry::getKey)
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("No item can be chosen"));
    }

    public String cursor() {
        return cursor;
    }

    public boolean enabled(String id) {
        return Boolean.TRUE.equals(items.get(id));
    }

    public boolean marked(String id) {
        return id.equals(cursor);
    }

    /** Moves the cursor to an item that can be chosen; returns whether it moved. */
    public boolean point(String id) {
        if (!enabled(id) || id.equals(cursor)) {
            return false;
        }
        cursor = id;
        return true;
    }
}
