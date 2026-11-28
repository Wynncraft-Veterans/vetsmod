package org.wynnvets.mwe.anni.mode;

import com.wynntils.utils.mc.McUtils;
import java.time.Instant;
import net.minecraft.client.Minecraft;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;

/**
 * Resets the anni mode to {@link AnniModeManager#preferredMode()} once
 * the anni window closes (T+30 min after the announced stamp).
 *
 * <p>Subscribes to {@link AnniSnapshotCache}; every push or pull that
 * lands a snapshot checks whether the window has closed. The listener runs on
 * whichever thread stored the snapshot, so it only queues the check as a
 * client-thread task ({@code McUtils.mc().execute}, as {@code FlashTracker} and
 * {@code AggressiveAlertDispatcher} do). Every anni-mode write then happens on the
 * client thread, alongside the command and {@code /stream} writers. temporary-server
 * checks for changed snapshots every ~10 s in its own hot window and ~5 min outside it,
 * pushing {@code anni_state} only for a snapshot that changed, and vetsmod's
 * {@link org.wynnvets.fetcher.polling.AnniSnapshotPoller AnniSnapshotPoller} adds a
 * 30 s query while inside the 90-minute bar window. At the T+30 m edge the change that
 * gets pushed is vets-anni nulling the stamp (see "Anchor tracking" below), so the reset
 * lands on that push, typically within ~10 s. The poller's bar window has long closed by
 * then and plays no part.</p>
 *
 * <p>The server sends {@code anni_state} only to an authenticated outbound socket, which
 * vetsmod opens only for a confirmed member tier. A player with no key, or tier
 * {@code other}, gets no push: {@code AnniSnapshotPoller} stops once the announced stamp
 * passes, so their reset waits for the next snapshot pull, in practice the next inbound
 * (re)connect.</p>
 *
 * <p>Delegates the target selection to
 * {@link AnniModeManager#preferredMode()} rather than hard-coding
 * SILENT — this preserves a user's explicit pick across the window
 * boundary while still returning still-defaulted users to the correct
 * eligibility default.</p>
 *
 * <p>Anchor tracking — vets-anni keeps sending {@code stamp_epoch} until
 * {@link AnniWindows#HOT_WINDOW_AFTER_SECONDS} after the start and then sends
 * {@code null}, so the first snapshot past the edge is also the first without a
 * stamp. We therefore cache the most recent non-null stamp and key the
 * window-close check off that, otherwise the check would lose its anchor at
 * exactly the moment it is needed.</p>
 *
 * <p>One-shot per anni cycle: {@link #lastKnownStamp} is cleared, inside the
 * client-thread task, as soon as
 * {@link org.wynnvets.mwe.anni.state.AnniWindows#hotWindowClosed AnniWindows#hotWindowClosed}
 * returns true, <b>whether or not a transition was attempted and whether or not it
 * succeeded</b> — the clear sits
 * after the {@code if}, not inside it. So a reset that {@code transitionTo}
 * refuses (the {@code /stream} mutex) is not retried on the next snapshot; the
 * anchor is already gone. Nothing fires again until the NEXT anni is announced
 * and a non-null stamp is observed.</p>
 *
 * <p>Idempotent registration via {@link #register()} — call once at
 * client init.</p>
 */
public final class AnniWindowWatcher {

    private static volatile boolean registered = false;
    private static volatile Long lastKnownStamp = null;

    private AnniWindowWatcher() {}

    /** Wire the snapshot-cache listener. Safe to call repeatedly. */
    public static void register() {
        if (registered) return;
        registered = true;
        AnniSnapshotCache.addListener(AnniWindowWatcher::onSnapshot);
        VetsLogger.debug("AnniWindowWatcher registered");
    }

    private static void onSnapshot(AnniSnapshot snapshot) {
        if (snapshot == null) return;
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(() -> apply(snapshot));
    }

    /** The window-close check, on the client thread. Tasks run in the order queued, so
     *  snapshots are checked in the order they were stored. */
    private static void apply(AnniSnapshot snapshot) {
        AnniSnapshot.Event event = snapshot.event();
        Long stamp = event != null ? event.stampEpoch() : null;
        if (stamp != null) {
            lastKnownStamp = stamp;
        }

        Long anchor = lastKnownStamp;
        if (anchor == null) return;
        long now = Instant.now().getEpochSecond();
        if (!AnniWindows.hotWindowClosed(anchor, now)) return;

        AnniMode target = AnniModeManager.preferredMode();
        if (AnniMode.fromConfig() != target) {
            AnniModeManager.transitionTo(target, AnniModeManager.Source.AUTO_WINDOW_CLOSE);
        }
        // Clear so we don't keep checking against this stamp until a
        // new one is observed (next anni's announcement).
        lastKnownStamp = null;
    }
}
