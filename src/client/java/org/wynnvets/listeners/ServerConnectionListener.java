package org.wynnvets.listeners;

import com.wynntils.core.components.Managers;
import com.wynntils.core.mod.ConnectionManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.OutboundDisplayHandler;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.fetcher.polling.PollingService;
import org.wynnvets.guild.GuildLifecycle;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.logging.VetsLogger;

/**
 * Registers Fabric client networking callbacks for server join and disconnect events.
 *
 * <p>vetsmod does nothing off Wynncraft: on any other server, and in singleplayer, its hooks,
 * commands, pollers and sockets all stay idle. {@link #onWynncraft()} is the one test they share,
 * and {@code WynncraftGateTripwireTest} fails the build on a hook that does not ask it. On a
 * Wynncraft join, the v1 WebSockets open and the pollers catch up. On disconnect, it closes
 * the sockets and clears the per-connection guild, auth and world-join state through
 * {@link org.wynnvets.guild.GuildLifecycle#reset() GuildLifecycle.reset()}, so that it is
 * re-evaluated when the player reconnects to a server, and ends any {@code /wv distribute} run
 * and its queue
 * ({@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()}).</p>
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
     * Whether Wynntils reports a connection to Wynncraft. Wynntils sets its connection state when
     * it starts connecting to a Wynncraft host, before login, and keeps it across a world
     * transfer, so this is already true when Fabric's join callback runs. Safe on any thread and
     * at any time: before {@code CLIENT_STARTED} it answers {@code false} without touching
     * Wynntils, whose core components must not be loaded that early
     * ({@link org.wynnvets.VetsmodClient VetsmodClient} says why).
     */
    public static boolean onWynncraft() {
        return clientStarted
                && Managers.Connection.getConnectionState()
                        != ConnectionManager.ConnectionState.DISCONNECTED;
    }

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> {
                    if (!onWynncraft()) {
                        VetsLogger.debug(
                                "Joined a server Wynntils does not report as Wynncraft; vetsmod"
                                        + " stays idle");
                        return;
                    }
                    V1ApiManager.connect();
                    PollingService.pollStaleNow();
                    OutboundDisplayHandler.register();
                    VetsLogger.debug("Connected to server");
                });

        // Reset the flag when disconnecting
        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> {
                    // Reset guild info when disconnecting
                    GuildLifecycle.reset();
                    // BEGIN PATCH(old-server-compat): Remove this line.
                    LegacyItemHandler.newTooltipStylesAvailable = false;
                    // END PATCH(old-server-compat)
                    V1ApiManager.disconnect();
                    OutboundDisplayHandler.unregister();
                    OutboundDisplayHandler.clearCaches();
                    DistributeRuns.reset();
                    VetsLogger.debug("Disconnected from server, guild state reset");
                });
    }
}
