package game.bullbear.presentation.scene;

import game.bullbear.domain.stock.StockId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The movement lines the design draws while the market moves. They are illustrative shapes in a 360
 * × 44 box, not market data.
 */
public final class RevealSample {
    public static final float WIDTH = 360;
    public static final float HEIGHT = 44;

    private static final Map<StockId, float[]> LINES = new EnumMap<>(StockId.class);

    static {
        LINES.put(StockId.STABLE, new float[] {22, 21, 23, 20, 22, 19, 21, 18, 20, 17});
        LINES.put(StockId.GROWTH, new float[] {30, 26, 28, 20, 22, 15, 18, 12, 14, 9});
        LINES.put(StockId.VOLATILE, new float[] {22, 8, 34, 12, 38, 6, 30, 16, 40, 10});
        LINES.put(StockId.FOLLOWER, new float[] {18, 20, 24, 22, 27, 25, 30, 28, 32, 34});
        LINES.put(StockId.WILDCARD, new float[] {22, 24, 10, 36, 20, 42, 4, 28, 14, 38});
    }

    private RevealSample() {}

    /**
     * The line for a stock as x, y pairs from the box's top-left, one point every 40 units, so it
     * can be drawn left to right.
     */
    public static List<float[]> points(StockId stock) {
        float[] heights = LINES.get(stock);
        if (heights == null) {
            throw new IllegalArgumentException("No line for " + stock);
        }
        var points = new java.util.ArrayList<float[]>();
        float step = WIDTH / (heights.length - 1);
        for (int index = 0; index < heights.length; index++) {
            points.add(new float[] {index * step, heights[index]});
        }
        return List.copyOf(points);
    }
}
