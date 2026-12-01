package game.bullbear.domain.news;

/** Unbiased bounded draws at an explicit publication address. */
@FunctionalInterface
public interface NewsDraws {
    enum Channel {
        COUNT,
        SOURCE,
        TARGET,
        CATEGORY,
        DIRECTION,
        TRUTH,
        SEVERITY,
        TEMPLATE,
        FOLLOWUP,
        RELATED_PRIMARY,
        EVENT_TARGET,
        PUBLIC_HANDLE
    }

    int draw(long roundOrdinal, Channel channel, String subject, int slot, int bound);
}
