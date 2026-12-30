package org.wynnvets.mwe.anni.state;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.wynnvets.logging.VetsLogger;

/**
 * Process-wide cache of the latest anni snapshot for the local player. Surfaces read
 * {@link #latest()}, or subscribe with {@link #addListener(Consumer)}.
 *
 * <p>Three paths write here: the {@code anni_state} push
 * ({@link org.wynnvets.mwe.anni.network.AnniWsHandler AnniWsHandler}), the {@code anni_query} pull
 * ({@link org.wynnvets.mwe.anni.network.AnniQueryClient AnniQueryClient}) and the
 * {@code /wv debug tree anni} harness. The two frame paths skip a missing or null snapshot, so a
 * server reply never clears the cache; only the harness's {@code snapshot clear} stores
 * {@code null}.</p>
 *
 * <p>One player only. temporary-server answers a pull for the account its session authenticated,
 * which is the {@code /unlock} key's account and not necessarily the one logged in. Snapshots of
 * other players would need a cache of their own.</p>
 *
 * <p>Listeners run on whichever thread called {@link #update}: the one delivering WebSocket
 * frames, or the render thread for a debug injection. Move game work to the render thread with
 * {@code McUtils.mc().execute(...)}.</p>
 */
public final class AnniSnapshotCache {

    private static volatile AnniSnapshot latest;
    private static volatile long fetchedAtEpochMs = 0L;

    private static final CopyOnWriteArrayList<Consumer<AnniSnapshot>> listeners =
            new CopyOnWriteArrayList<>();

    private AnniSnapshotCache() {}

    /**
     * The most recently received snapshot, or {@code null}: before the first one, and at any later
     * point after the debug harness cleared it, so every caller must guard. {@link AnniSnapshots}
     * does that for the four fields it reads.
     */
    public static AnniSnapshot latest() {
        return latest;
    }

    /**
     * Stores the snapshot and notifies every listener. {@code null} is stored and passed on as "no
     * snapshot", so listeners must accept it. One listener's failure is logged and does not stop
     * the others.
     */
    public static void update(AnniSnapshot snapshot) {
        long now = System.currentTimeMillis();
        long gapMs = fetchedAtEpochMs == 0L ? -1L : now - fetchedAtEpochMs;
        latest = snapshot;
        fetchedAtEpochMs = now;
        VetsLogger.debug("AnniSnapshotCache.update: gap_ms={}", gapMs);
        for (Consumer<AnniSnapshot> listener : listeners) {
            try {
                listener.accept(snapshot);
            } catch (Exception | LinkageError e) {
                VetsLogger.warn("AnniSnapshotCache listener error: {}", e.getMessage());
            }
        }
    }

    /** Subscribe to snapshot-change events. */
    public static void addListener(Consumer<AnniSnapshot> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }
}
