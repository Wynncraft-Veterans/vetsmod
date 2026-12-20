package org.wynnvets.fetcher.ondemand;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps an online guild member listed for a grace period after every source has lost them, so they
 * do not flicker out of {@code /wv list} while they switch worlds or sit in a queue. Safe to call
 * from any thread.
 */
public final class OnlineGuildCache {

    /** How long a player stays listed after they were last seen. */
    private static final long GRACE_PERIOD_MS = 30_000L;

    /** Keyed by the lowercased name, so spellings that differ only in case share an entry. */
    private static final ConcurrentHashMap<String, Entry> SEEN = new ConcurrentHashMap<>();

    private record Entry(String displayName, long lastSeenMs) {}

    private OnlineGuildCache() {}

    /** Records that the given players are online now. */
    public static void markSeen(Set<String> usernames) {
        long now = System.currentTimeMillis();
        for (String name : usernames) {
            SEEN.put(name.toLowerCase(Locale.ROOT), new Entry(name, now));
        }
    }

    /**
     * The names seen within the grace period that are not in {@code currentlyOnline} (compared
     * ignoring case), in their original case. Drops the expired ones.
     */
    public static Set<String> getGracePeriodNames(Set<String> currentlyOnline) {
        long now = System.currentTimeMillis();
        Set<String> currentLower = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        currentLower.addAll(currentlyOnline);

        Set<String> result = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        SEEN.entrySet().removeIf(e -> now - e.getValue().lastSeenMs > GRACE_PERIOD_MS);

        for (Entry entry : SEEN.values()) {
            if (!currentLower.contains(entry.displayName)) {
                result.add(entry.displayName);
            }
        }

        return result;
    }
}
