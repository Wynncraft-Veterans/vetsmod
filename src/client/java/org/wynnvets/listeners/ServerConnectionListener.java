package org.wynnvets.listeners;

import com.wynntils.core.components.Managers;
import com.wynntils.core.mod.ConnectionManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.wynnvets.VetsmodSwitch;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.OutboundDisplayHandler;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.fetcher.polling.PollingService;
import org.wynnvets.guild.GuildLifecycle;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.subsystem.Subsystem;

/**
 * Registers Fabric client networking callbacks for server join and disconnect events.
 *
 * <p>vetsmod does nothing off Wynncraft, and nothing anywhere while it is turned off
 * ({@link VetsmodSwitch}): on any other server, and in singleplayer, its hooks, commands, pollers
 * and sockets all stay idle. {@link #enabledOnWynncraft()} is the one test they share, and
 * {@code WynncraftGateTripwireTest} fails the build on a hook that does not ask it. On a Wynncraft
 * join, {@link #start()} opens the v1 WebSockets and has the pollers catch up. On disconnect,
 * {@link #stop()} closes the sockets and clears the per-connection guild, auth and world-join
 * state through {@link org.wynnvets.guild.GuildLifecycle#reset() GuildLifecycle.reset()}, so that
 * it is re-evaluated when the player reconnects to a server, and ends any {@code /wv distribute}
 * run and its queue
 * ({@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()}). Turning
 * vetsmod on or off on Wynncraft runs the same two.</p>
 */
public final class ServerConnectionListener {

    private ServerConnectionListener() {}

    /** Whether Wynntils' core components are safe to touch. */
    private static volatile boolean clientStarted = false;

    /** Called first in the {@code CLIENT_STARTED} phase; {@link #onWynncraft()} is false before. */
    public static void clientStarted() {
        clientStarted = true;
    }

    /**
     * Whether vetsmod acts now: it is turned on ({@link VetsmodSwitch#isEnabled()}), its
     * {@link Subsystem#CORE} works, and {@link #onWynncraft()}. Every hook asks this, not
     * {@link #onWynncraft()}. Safe on any thread and at any time, as that is.
     */
    public static boolean enabledOnWynncraft() {
        return clientStarted && Subsystem.CORE.isOn() && VetsmodSwitch.isEnabled() && onWynncraft();
    }

    /**
     * Whether Wynntils reports a connection to Wynncraft, whether or not vetsmod is turned on.
     * Wynntils sets its connection state when it starts connecting to a Wynncraft host, before
     * login, and keeps it across a world transfer, so this is already true when Fabric's join
     * callback runs. Safe on any thread and at any time: before {@code CLIENT_STARTED} it answers
     * {@code false} without touching Wynntils, whose core components must not be loaded that early
     * ({@link org.wynnvets.VetsmodClient VetsmodClient} says why). It also answers {@code false}
     * once {@link Subsystem#CORE} is off, which a Wynntils without this call turns it.
     */
    public static boolean onWynncraft() {
        return clientStarted
                && Subsystem.CORE.call(
                        () ->
                                Managers.Connection.getConnectionState()
                                        != ConnectionManager.ConnectionState.DISCONNECTED,
                        false);
    }

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> {
                    if (!enabledOnWynncraft()) {
                        VetsLogger.debug(
                                "Joined a server Wynntils does not report as Wynncraft, or vetsmod"
                                        + " is turned off; vetsmod stays idle");
                        return;
                    }
                    Subsystem.CORE.run(() -> start());
                    VetsLogger.debug("Connected to server");
                });

        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> {
                    // BEGIN PATCH(old-server-compat): Remove this line.
                    LegacyItemHandler.newTooltipStylesAvailable = false;
                    // END PATCH(old-server-compat)
                    Subsystem.CORE.cleanUp(() -> stop());
                    VetsLogger.debug("Disconnected from server, guild state reset");
                });
    }

    /** What a Wynncraft join starts: the v1 WebSockets, and the pollers catching up. */
    public static void start() {
        V1ApiManager.connect();
        PollingService.pollStaleNow();
        OutboundDisplayHandler.register();
    }

    /** What leaving a server ends: guild, auth and world-join state, the sockets and any run. */
    public static void stop() {
        // On its own, since the sockets must close even when it fails.
        Subsystem.CORE.cleanUp(() -> GuildLifecycle.reset());
        V1ApiManager.disconnect();
        OutboundDisplayHandler.unregister();
        OutboundDisplayHandler.clearCaches();
        DistributeRuns.reset();
    }
}
