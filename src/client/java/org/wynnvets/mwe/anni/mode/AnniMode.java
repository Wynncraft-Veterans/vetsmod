package org.wynnvets.mwe.anni.mode;

import java.util.Locale;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;

/**
 * The three anni modes a player can run in.
 *
 * <ul>
 *   <li>{@link #SILENT} — nothing on screen and no pings. The only mode allowed
 *       while {@code /stream} is active.</li>
 *   <li>{@link #PASSIVE} — the boss bar and the player highlights. The default
 *       for enrichment-eligible players.</li>
 *   <li>{@link #AGGRESSIVE} — everything in PASSIVE plus zone lines, the
 *       scroll-spot waypoint, the ghosts prompt and chat alerts.</li>
 * </ul>
 *
 * <p>The stored form is the lowercase string in {@link VetsConfigKeys#VETS_ANNI_MODE},
 * converted by {@link #fromConfig()} and {@link #toConfigValue()}. Read it afresh rather
 * than keeping an enum value around.</p>
 */
public enum AnniMode {
    SILENT,
    PASSIVE,
    AGGRESSIVE;

    /** The current mode, from {@link VetsConfigKeys#VETS_ANNI_MODE}. An empty or unknown value (a
     *  hand-edited config.json) reads as {@link #SILENT}. */
    public static AnniMode fromConfig() {
        return fromString(VetsConfig.getString(VetsConfigKeys.VETS_ANNI_MODE));
    }

    /** Convert a config-shaped string back into the enum. {@code null}
     *  or unknown → {@link #SILENT}. Case-insensitive. A dotless {@code ı} reads as {@code i}:
     *  an older build folded with the JVM's default locale, so under a Turkish or Azeri
     *  default it wrote {@code passıve} and {@code aggressıve}. */
    public static AnniMode fromString(String value) {
        if (value == null) return SILENT;
        switch (value.toLowerCase(Locale.ROOT).replace('\u0131', 'i')) {
            case "passive":
                return PASSIVE;
            case "aggressive":
                return AGGRESSIVE;
            case "silent":
            default:
                return SILENT;
        }
    }

    /** The lowercase string stored in {@link VetsConfigKeys#VETS_ANNI_MODE}, which is also the word
     *  {@code /wv anni <mode>} takes. Renaming one orphans stored configs. */
    public String toConfigValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
