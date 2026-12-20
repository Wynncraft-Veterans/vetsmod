package org.wynnvets.laurels;

/**
 * One of the four vets metrics a laurel is awarded for, with its wire name and its column of
 * {@code laurels.png}.
 *
 * <p>The column is a field of its own rather than {@link #ordinal()}, so reordering the constants
 * cannot re-map the sheet. The wire names are the server's: {@code GET /v1/outbound/laurels} uses
 * all four, and {@code xp} and {@code graids} are also the path segment of
 * {@code /v1/outbound/leaderboard/<metric>}. See {@code vetsmod_laurels.md}.</p>
 */
public enum LaurelMetric {
    /** Cumulative guild XP. */
    XP("xp", 0),
    /** Guild raids completed for the guild. */
    GRAIDS("graids", 1),
    /** The weekly objective streak. */
    STREAK("streak", 2),
    /** The weekly return, set by hand. */
    RETURN("return", 3);

    private final String wireName;
    private final int column;

    LaurelMetric(String wireName, int column) {
        this.wireName = wireName;
        this.column = column;
    }

    /** The name the server uses for this metric, lowercase. */
    public String wireName() {
        return wireName;
    }

    /** The zero-based column of {@code laurels.png} that draws this metric. */
    public int column() {
        return column;
    }

    /**
     * Looks a metric up by its wire name. The match is exact; the server always writes lowercase.
     *
     * @param wireName the name from the server, which may be {@code null}
     * @return the metric, or {@code null} for {@code null} or a name this client does not know
     */
    public static LaurelMetric fromWire(String wireName) {
        for (LaurelMetric metric : values()) {
            if (metric.wireName.equals(wireName)) {
                return metric;
            }
        }
        return null;
    }
}
