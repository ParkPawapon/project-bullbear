package game.bullbear.presentation.scene;

import game.bullbear.domain.stock.StockId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What the player has typed into stocks.exe this round. It is kept so the screens can show it
 * again; nothing is bought or checked here.
 */
public final class StakeDraft {
    /** The most digits a field accepts. */
    public static final int MAX_DIGITS = 9;

    private final Map<StockId, String> typed = new EnumMap<>(StockId.class);

    public String typed(StockId stock) {
        return typed.getOrDefault(Objects.requireNonNull(stock, "stock"), "");
    }

    /** Keeps only digits, without leading zeros, up to {@link #MAX_DIGITS}. */
    public void type(StockId stock, String text) {
        Objects.requireNonNull(stock, "stock");
        var digits = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (character >= '0' && character <= '9' && digits.length() < MAX_DIGITS) {
                if (!(digits.isEmpty() && character == '0')) {
                    digits.append(character);
                }
            }
        }
        if (digits.isEmpty()) {
            typed.remove(stock);
        } else {
            typed.put(stock, digits.toString());
        }
    }

    /** The stocks with an amount typed, in catalog order; zero and blank are left out. */
    public List<StockId> chosen(List<StockId> order) {
        return order.stream().filter(typed::containsKey).toList();
    }

    public void clear() {
        typed.clear();
    }
}
