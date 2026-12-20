package org.wynnvets.chat;

import java.util.Locale;
import java.util.Map;

/**
 * What the mod shows for a raw Wynncraft guild rank: Strategist, Chief and Owner are all
 * {@code "Steward"}, Captain and Recruiter are {@code "Returner"}. The guild has no captains any
 * more, so a stray one is not staff.
 *
 * <p>Only the display changes. Frames carry the raw rank, the only values vetsmod 0.14.x clients
 * accept.</p>
 */
public final class RankDisplayMap {

    private static final Map<String, String> DISPLAY =
            Map.of(
                    "recruit", "Recruit",
                    "recruiter", "Returner",
                    "captain", "Returner",
                    "strategist", "Steward",
                    "chief", "Steward",
                    "owner", "Steward");

    private RankDisplayMap() {}

    /** The display label for {@code rawRank}, in any case, or the rank itself if it is unknown. */
    public static String displayFor(String rawRank) {
        if (rawRank == null) {
            return null;
        }
        String key = rawRank.trim().toLowerCase(Locale.ROOT);
        return DISPLAY.getOrDefault(key, rawRank);
    }

    /**
     * The label of a {@code /v} line's pill: {@code "staff"} for a Strategist, {@code "owner"} for
     * a Chief or Owner, {@code null} for anything else.
     */
    public static String vTagFor(String rawRank) {
        if (rawRank == null) {
            return null;
        }
        String key = rawRank.trim().toLowerCase(Locale.ROOT);
        if ("strategist".equals(key)) {
            return "staff";
        }
        if ("chief".equals(key) || "owner".equals(key)) {
            return "owner";
        }
        return null;
    }
}
