package org.wynnvets.mwe.anni.aggressive;

import java.time.Instant;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.mode.AnniMode;
import org.wynnvets.mwe.anni.mode.AnniModeManager;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;
import org.wynnvets.subsystem.Subsystem;

/**
 * Computes, once per client tick, whether aggressive-mode features are on: on Wynncraft, mode
 * {@link AnniMode#AGGRESSIVE}, and the stamp between T-2h and T+30m
 * ({@link AnniWindows#inHotWindow(long)}). Each feature reads {@link #isAggressiveActive()} at the
 * top of its hot path and then its own config key.
 *
 * <p>There is no zone condition: aggressive features follow the time window, not the player's
 * position (user decision).</p>
 *
 * <p>Fails closed: a tick that throws turns the features off.
 * {@link org.wynnvets.mwe.anni.outline.AnniOutlineTicker AnniOutlineTicker} keeps its last value
 * instead.</p>
 */
public final class AnniAggressiveTicker {

    private static volatile boolean registered = false;
    private static volatile boolean aggressiveActive = false;

    private AnniAggressiveTicker() {}

    public static void register() {
        if (registered) return;
        registered = true;
        ClientTickEvents.END_CLIENT_TICK.register(
                client -> Subsystem.ANNI_AGGRESSIVE.run(() -> tick()));
        VetsLogger.debug("AnniAggressiveTicker registered");
    }

    /** {@code true} while aggressive-mode features should run, as of the last tick. A volatile
     *  read, safe from any thread. Off for good once {@link Subsystem#ANNI_AGGRESSIVE} is,
     *  which is how one broken aggressive feature takes the others with it. */
    public static boolean isAggressiveActive() {
        return aggressiveActive && Subsystem.ANNI_AGGRESSIVE.isOn();
    }

    private static void tick() {
        try {
            aggressiveActive = computeGate();
        } catch (Exception e) {
            VetsLogger.debug("AnniAggressiveTicker.tick failed: {}", e.getMessage());
            aggressiveActive = false;
        }
    }

    private static boolean computeGate() {
        if (!ServerConnectionListener.enabledOnWynncraft()) return false;
        if (AnniModeManager.current() != AnniMode.AGGRESSIVE) return false;
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) return false;
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) return false;
        Long stamp = event.stampEpoch();
        if (stamp == null) return false;

        long now = Instant.now().getEpochSecond();
        long delta = stamp - now;
        return AnniWindows.inHotWindow(delta);
    }
}
