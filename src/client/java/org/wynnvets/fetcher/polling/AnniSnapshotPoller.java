package org.wynnvets.fetcher.polling;

import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.network.AnniQueryClient;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;

/**
 * Refreshes the cached anni snapshot every {@value #POLL_INTERVAL_SECONDS} seconds during the last
 * 90 minutes before an anni, by {@link AnniQueryClient#query()}.
 *
 * <p>It backs up the server's {@code anni_state} push, which reaches only an authenticated outbound
 * socket: a player with no key, or of tier {@code other}, gets none.</p>
 *
 * <p>The gate reads the stamp of the snapshot already cached, so this poller never fills a cold
 * cache; {@code vetsmod_mwe_anni.md} §"Snapshot pipeline" lists what does. It therefore loses
 * nothing by waiting a full period before its first tick, which no other schedule does, and
 * {@link PollingService#pollStaleNow()} skips it for that delay.</p>
 *
 * <p>It shares {@link AnniWindows#BAR_WINDOW_SECONDS} with the boss bar but polls up to the stamp
 * itself, where the bar stops earlier ({@code vetsmod_mwe_anni.md} §"Anni time windows").</p>
 *
 * <p>The debug harness holds the scheduled pull while a snapshot it injected stands, since a reply
 * would overwrite it. Other pulls, such as the one after connecting or after an RSVP, still replace
 * the snapshot and leave the hold standing.</p>
 */
public final class AnniSnapshotPoller {

    /** The agreed ceiling: a snapshot is at most 30 s old during the anni window. */
    private static final int POLL_INTERVAL_SECONDS = 30;

    private static final PollingService SERVICE =
            new PollingService(
                    "VetsMod-AnniSnapshotPoller",
                    AnniSnapshotPoller::tick,
                    POLL_INTERVAL_SECONDS,
                    POLL_INTERVAL_SECONDS,
                    TimeUnit.SECONDS);

    /** Set after the debug harness writes the cache by hand, and cleared by its
     *  {@code snapshot clear}, {@code snapshot refresh} and {@code guess}, and by
     *  {@code /wv debug false}, so turning debug mode back on doesn't bring a hold back.
     *  {@link #tick()} also ignores it while debug mode is off. */
    private static volatile boolean debugHold = false;

    private AnniSnapshotPoller() {}

    /** Holds or releases the scheduled pull for a debug-injected snapshot; see
     *  {@link #debugHold}. For the debug harness and {@code /wv debug false} only. */
    public static void setDebugHold(boolean hold) {
        debugHold = hold;
    }

    /** Starts the poll. Idempotent. */
    public static void start() {
        if (SERVICE.start()) {
            VetsLogger.debug("AnniSnapshotPoller started");
        }
    }

    private static void tick() {
        try {
            if (debugHold && VetsLogger.isDebugEnabled()) {
                return;
            }
            if (!inAnniWindow()) {
                return;
            }
            AnniQueryClient.query();
        } catch (Exception e) {
            VetsLogger.debug("AnniSnapshotPoller tick failed: {}", e.getMessage());
        }
    }

    /** Whether the cached snapshot's stamp is in the future and inside the bar window. */
    private static boolean inAnniWindow() {
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) {
            return false;
        }
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) {
            return false;
        }
        Long stamp = event.stampEpoch();
        if (stamp == null) {
            return false;
        }
        long secondsUntilAnni = stamp - Instant.now().getEpochSecond();
        return secondsUntilAnni > 0 && secondsUntilAnni <= AnniWindows.BAR_WINDOW_SECONDS;
    }
}
