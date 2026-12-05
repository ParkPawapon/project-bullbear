package game.bullbear.presentation.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.bullbear.domain.stock.StockId;
import game.bullbear.presentation.UiStrings;
import game.bullbear.presentation.scene.StakeDraft;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfirmLinesTest {
    private final UiStrings strings = new UiStrings();
    private final List<StockId> order = List.of(StockId.values());

    @Test
    void withNothingTypedTheDesignsExampleShows() {
        var lines = ConfirmScene.lines(strings, new StakeDraft(), order);
        assertEquals(
                List.of(
                        new ConfirmScene.Line("STABLE", "[Coin]"),
                        new ConfirmScene.Line("VOLATILE", "[Coin]"),
                        new ConfirmScene.Line("WILDCARD", "[Coin]")),
                lines);
    }

    @Test
    void typedAmountsAreListedInCatalogOrder() {
        var draft = new StakeDraft();
        draft.type(StockId.FOLLOWER, "40");
        draft.type(StockId.GROWTH, "15");
        assertEquals(
                List.of(
                        new ConfirmScene.Line("GROWTH", "15 Coin"),
                        new ConfirmScene.Line("FOLLOWER", "40 Coin")),
                ConfirmScene.lines(strings, draft, order));
    }
}
