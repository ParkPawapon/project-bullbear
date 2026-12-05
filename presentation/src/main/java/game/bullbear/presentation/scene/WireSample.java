package game.bullbear.presentation.scene;

import game.bullbear.domain.news.NewsSourceId;
import game.bullbear.domain.stock.StockId;
import java.util.List;
import java.util.Locale;

/**
 * The wire as the design shows it: three sources on the line, two placeholder stories each, and two
 * locked sources. These are display samples, not generated news.
 */
public final class WireSample {
    /** One story's direction and stock; its headline stays a placeholder. */
    public record Story(StockId stock, boolean up) {
        public String claim() {
            return (up ? "\u25b2 " : "\u25bc ") + stock.name().toUpperCase(Locale.ROOT);
        }
    }

    /** A visible source and the stories it carries this round. */
    public record Source(NewsSourceId id, List<Story> stories) {}

    public static final List<Source> VISIBLE =
            List.of(
                    new Source(
                            NewsSourceId.A,
                            List.of(
                                    new Story(StockId.STABLE, true),
                                    new Story(StockId.GROWTH, false))),
                    new Source(
                            NewsSourceId.B,
                            List.of(
                                    new Story(StockId.VOLATILE, true),
                                    new Story(StockId.FOLLOWER, true))),
                    new Source(
                            NewsSourceId.C,
                            List.of(
                                    new Story(StockId.WILDCARD, false),
                                    new Story(StockId.GROWTH, true))));

    public static final List<NewsSourceId> LOCKED = List.of(NewsSourceId.D, NewsSourceId.E);

    private WireSample() {}
}
