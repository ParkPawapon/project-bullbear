package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import game.bullbear.domain.stock.StockId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StakeDraftTest {
    private final StakeDraft draft = new StakeDraft();
    private final List<StockId> order = List.of(StockId.values());

    @Test
    void keepsOnlyDigitsWithoutLeadingZeros() {
        draft.type(StockId.STABLE, "0 12a3");
        assertEquals("123", draft.typed(StockId.STABLE));
    }

    @Test
    void zeroOrBlankLeavesAStockOut() {
        draft.type(StockId.GROWTH, "000");
        draft.type(StockId.VOLATILE, "");
        assertEquals("", draft.typed(StockId.GROWTH));
        assertEquals(List.of(), draft.chosen(order));
    }

    @Test
    void chosenStocksFollowTheCatalogOrder() {
        draft.type(StockId.WILDCARD, "5");
        draft.type(StockId.STABLE, "7");
        assertEquals(List.of(StockId.STABLE, StockId.WILDCARD), draft.chosen(order));
        draft.clear();
        assertEquals(List.of(), draft.chosen(order));
    }

    @Test
    void capsTheNumberOfDigits() {
        draft.type(StockId.FOLLOWER, "12345678901234");
        assertEquals(StakeDraft.MAX_DIGITS, draft.typed(StockId.FOLLOWER).length());
        assertThrows(NullPointerException.class, () -> draft.type(null, "1"));
    }

    @Test
    void stocksIsTheTaskbarsTradingApp() {
        assertEquals(
                Optional.of(SceneId.STOCKS),
                SceneId.forApp(game.bullbear.presentation.navigation.Route.STOCKS));
        assertEquals(Optional.of(SceneId.STOCKS), SceneId.forName("STOCKS"));
        assertEquals(Optional.empty(), SceneId.forName("NOT_A_SCENE"));
    }
}
