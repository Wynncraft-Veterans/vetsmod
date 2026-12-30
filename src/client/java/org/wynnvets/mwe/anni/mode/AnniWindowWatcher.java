package org.wynnvets.mwe.anni.mode;

import com.wynntils.utils.mc.McUtils;
import java.time.Instant;
import net.minecraft.client.Minecraft;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;
import org.wynnvets.subsystem.Subsystem;

/**
 * Resets the anni mode to {@link AnniModeManager#preferredMode()} once the anni window closes, 30
 * minutes after the announced stamp.
 *
 * <p>Checked on every snapshot that reaches {@link AnniSnapshotCache}, not on a timer. At T+30m
 * vets-anni nulls the stamp and that change is pushed, so the reset normally lands within seconds
 * of it. A player whose outbound socket isn't authenticated gets no push, so theirs waits for the
 * next pull, usually the next (re)connect.</p>
 *
 * <p>The snapshot that reports the closed window therefore has no stamp of its own, so the check
 * runs against the last non-null stamp seen, {@link #lastKnownStamp}.</p>
 *
 * <p>One attempt per anni: the anchor is cleared as soon as the window has closed, even when
 * {@link AnniModeManager#transitionTo} refuses the change because the player is streaming.</p>
 *
 * <p>The check runs as a client-thread task, so every mode write happens on that thread, alongside
 * the command's and the {@code /stream} detector's.</p>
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
        mc.execute(() -> Subsystem.ANNI_ALERTS.attempt(() -> apply(snapshot)));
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
        // One-shot: nothing to check until the next anni's stamp is seen.
        lastKnownStamp = null;
    }
}
