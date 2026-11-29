package org.wynnvets;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import org.wynnvets.chat.OutboundDisplayHandler;
import org.wynnvets.commands.CommandCompletionSync;
import org.wynnvets.commands.CommandRegistry;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.debug.DebugConfigManager;
import org.wynnvets.debug.dump.DebugKeyHandler;
import org.wynnvets.distribute.distributor.MemberSlotPresser;
import org.wynnvets.distribute.opener.GuildManageOpener;
import org.wynnvets.distribute.walker.GuildLogWalker;
import org.wynnvets.distribute.walker.MembersListSearcher;
import org.wynnvets.distribute.walker.MembersListWalker;
import org.wynnvets.fetcher.polling.AnniSnapshotPoller;
import org.wynnvets.fetcher.polling.AnniStampPoller;
import org.wynnvets.fetcher.polling.LaurelPoller;
import org.wynnvets.fetcher.polling.PolledJsonMap;
import org.wynnvets.fetcher.polling.PollingService;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.fetcher.polling.SupportersPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.items.ItemDefinitions;
import org.wynnvets.listeners.PartyRosterListener;
import org.wynnvets.listeners.RankChangeListener;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.listeners.WynntilsEventListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.ScrollSpotMarkerProvider;
import org.wynnvets.mwe.anni.aggressive.AggressiveAlertDispatcher;
import org.wynnvets.mwe.anni.aggressive.AnniAggressiveTicker;
import org.wynnvets.mwe.anni.aggressive.GhostsPromptHandler;
import org.wynnvets.mwe.anni.bossbar.VetsBossBarManager;
import org.wynnvets.mwe.anni.mode.AnniWindowWatcher;
import org.wynnvets.mwe.anni.network.AnniWsHandler;
import org.wynnvets.mwe.anni.outline.AnniOutlineRegistry;
import org.wynnvets.mwe.anni.outline.AnniOutlineTicker;
import org.wynnvets.mwe.anni.zone.AnniZone;
import org.wynnvets.mwe.anni.zone.AnniZoneLineRenderer;
import org.wynnvets.queue.QueueDetector;
import org.wynnvets.queue.QueueStatusReporter;
import org.wynnvets.rendering.territory.TerritoryLineRenderer;
import org.wynnvets.retro.RetroModeManager;
import org.wynnvets.retro.WynntilsConfigOverrides;
import org.wynnvets.retro.render.RetroHud;

/**
 * Client-side entry point for the VetsMod Fabric mod. Fabric creates it and calls
 * {@link #onInitializeClient()}, which bootstraps the client in two phases:
 *
 * <ol>
 *   <li>{@link #onInitializeClient()} runs during the game's start-up, before Wynntils' own
 *       entrypoint in production: configuration and guild state, item definitions, the
 *       WebSocket listeners, the pollers, the tick, render and server-connection hooks, and the
 *       callback through which Fabric builds the {@code /wv} command tree (via
 *       {@link org.wynnvets.commands.CommandRegistry CommandRegistry}). The WebSockets
 *       themselves open only at a Wynncraft join
 *       ({@link org.wynnvets.listeners.ServerConnectionListener ServerConnectionListener}).</li>
 *   <li>{@link #onClientStarted()} runs once the game has started: the steps that need
 *       Wynntils' event bus or one of its core components, with {@code AnniPartyReporter} and
 *       {@code QueueStatusReporter} beside them. Its Javadoc says why the two phases are kept
 *       apart.</li>
 * </ol>
 *
 * <p>Some of the order in {@link #onInitializeClient()} matters: {@code DebugConfigManager.init()},
 * {@code VetsConfig.load()}, the debug-logging restore and
 * {@code GuildStateManager.loadPersistedState()} each read what the one before set up;
 * {@code AnniAggressiveTicker} registers before the {@code END_CLIENT_TICK} listeners that read
 * its flag; and the socket listeners register here, before any server join can open a socket,
 * so they are in place before the first handshake completes. {@code VetsConfig.load()} must also
 * stay in this phase: Fabric calls this method inside Minecraft's constructor, before the game's
 * first resource reload, and that reload's retro pack
 * ({@link org.wynnvets.retro.pack.RetroPackInjector RetroPackInjector}) reads
 * {@link VetsConfigKeys#RETRO_TEXTURES}. The rest is today's order, kept as it is.</p>
 */
public class VetsmodClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        VetsLogger.info("Client initializing");

        // Initialise debug config keys *before* VetsConfig.load() so that any
        // persisted debug settings are picked up when config values are read.
        DebugConfigManager.init();
        VetsConfig.load();

        // Restore persisted debug logging if enabled within the last 3 days
        restorePersistedDebugLogging();

        GuildStateManager.loadPersistedState();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> onClientStarted());
        ItemDefinitions.load();

        OutboundDisplayHandler.register();
        AnniWsHandler.register();
        AnniWindowWatcher.register();
        VetsBossBarManager.register();
        AnniOutlineRegistry.register();
        AnniOutlineTicker.register();
        // S5 — aggressive-mode components. AnniAggressiveTicker computes the
        // per-tick "is aggressive active" flag the aggressive-mode components
        // read. Registering it before AggressiveAlertDispatcher and
        // GhostsPromptHandler, its readers on the same END_CLIENT_TICK event,
        // means they see this tick's value (Fabric runs a phase's listeners in
        // registration order); readers on other hooks are not ordered by this.
        // ScrollSpotMarkerProvider is deferred to CLIENT_STARTED (onClientStarted
        // below) — touching Wynntils' Models class here can crash the game (see
        // the comment there).
        AnniAggressiveTicker.register();
        AggressiveAlertDispatcher.register();
        AnniZoneLineRenderer.register();
        GhostsPromptHandler.register();
        // Each poll asks first, so nothing is fetched off Wynncraft. A join catches up.
        PollingService.pollOnlyWhile(ServerConnectionListener::onWynncraft);
        AnniZone.start();
        SupportersPoller.start();
        StaffRanksPoller.start();
        AnniStampPoller.start();
        AnniSnapshotPoller.start();
        PolledJsonMap.GUILD_ROSTER.start();
        PolledJsonMap.WYNN_ALIASES.start();
        LaurelPoller.start();
        ServerConnectionListener.register();
        TerritoryLineRenderer.register();
        // Retro's HUD replaces vanilla's HUD elements, which Fabric takes before the client has
        // started. The replacements reach Wynntils only while drawing.
        RetroHud.register();
        DebugKeyHandler.register();

        // Register the /wv command tree (and standalone /motd alias). Fabric asks at each login,
        // so another server's login gets a tree without them.
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> {
                    if (ServerConnectionListener.onWynncraft()) {
                        CommandRegistry.register(dispatcher, registryAccess);
                    }
                });
        CommandCompletionSync.register();

        VetsLogger.info("Client initialized");
    }

    /**
     * The second phase of the bootstrap. Most of its steps need Wynntils' event bus or one of its
     * core components; {@code AnniPartyReporter}'s snapshot listener reaches {@code Models.Party};
     * {@code QueueStatusReporter} needs neither. {@link #onInitializeClient()} registers it as a
     * {@code ClientLifecycleEvents.CLIENT_STARTED} listener, which Fabric runs once, on the game
     * thread, when {@code Minecraft.run()} begins. Every mod's client entrypoint has run by then,
     * so Wynntils' {@code WynntilsMod.init} has created its event bus; Wynntils' features start
     * later.
     *
     * <p>Nothing that {@link #onInitializeClient()} runs may touch Wynntils' event bus or a
     * Wynntils core component ({@code Models}, {@code Managers}, {@code Handlers},
     * {@code Services}). In production, Fabric Loader runs client entrypoints in mod-id order, so
     * vetsmod's runs before Wynntils', while the bus is still null:</p>
     * <ul>
     *   <li>{@code WynntilsMod.registerEventListener} throws a {@code NullPointerException} at
     *       once, and Fabric fails the game's start-up with it.</li>
     *   <li>A first touch of {@code Models} constructs {@code ServerListModel}, which at once
     *       schedules a server-list update on a pool thread. If that thread reaches
     *       {@code Managers} before Wynntils' entrypoint has created the bus, {@code Managers}'
     *       static initialiser fails, and Wynntils' own entrypoint then dies with
     *       {@code NoClassDefFoundError}. That crashed the client on 2026-06-18.</li>
     * </ul>
     *
     * <p>Wynntils' bus calls listeners of equal priority in the order they registered, so the order
     * here is kept as it is.</p>
     */
    private static void onClientStarted() {
        ServerConnectionListener.clientStarted();
        WynntilsEventListener.register();
        GuildManageOpener.register();
        MembersListSearcher.register();
        MembersListWalker.register();
        GuildLogWalker.register();
        MemberSlotPresser.register();
        RankChangeListener.register();
        PartyRosterListener.register();
        QueueDetector.register();
        // S5 — ScrollSpotMarkerProvider.register() touches `Models.Marker`, a
        // Wynntils core component, so it runs here and never in
        // onInitializeClient. In production, onInitializeClient runs before
        // Wynntils' entrypoint (`com.wynntils.fabric.WynntilsModFabric`) has
        // created its event bus, and a first touch of `Models` there starts the
        // `ServerListModel` -> `Managers` race in this method's Javadoc. If the
        // race is lost, `Managers.<clinit>` fails, `Managers` stays unusable and
        // Wynntils' own init dies, as the client did on 2026-06-18.
        ScrollSpotMarkerProvider.register();
        // S7 — AnniPartyReporter.register() itself touches no Wynntils class, and
        // its snapshot listener reaches Models.Party only through
        // PartyRosterListener.requestRecapture(), which defers the read to a
        // render-thread task. Snapshots arrive only over the sockets, which open
        // at a Wynncraft join, or from a /wv debug tree anni command, both after
        // CLIENT_STARTED, so this placement is kept beside the
        // other Wynntils-facing registrations rather than needed. The reporter
        // subscribes to AnniSnapshotCache and fires
        // PartyRosterListener.requestRecapture() on organiser-set transitions
        // and on the first snapshot update inside the anni window, so a
        // window-open mid-static-party does not go silent.
        org.wynnvets.mwe.anni.AnniPartyReporter.register();
        QueueStatusReporter.register();
        // Retro's Wynntils settings: its tick reaches Managers, so it registers here. It waits
        // for Wynntils to load its features, at the end of the first resource reload.
        WynntilsConfigOverrides.register();
        // Retro's downloads (the old clients' textures, Old Detlas): off-thread, while retro is on.
        RetroModeManager.startUp();
    }

    /**
     * Turns debug logging back on if {@code /wv debug true} turned it on less than three days ago.
     * If that was three days ago or more, clears the stored time instead. The time is stored as
     * {@link VetsConfigKeys#VETS_DEBUG_ENABLED_AT} in {@code config.json}, which
     * {@link VetsConfig#load()} reads, so this runs after it.
     */
    private static void restorePersistedDebugLogging() {
        long debugEnabledAt = VetsConfig.getLong(VetsConfigKeys.VETS_DEBUG_ENABLED_AT);
        if (debugEnabledAt > 0) {
            long threeDaysMs = 3L * 24 * 60 * 60 * 1000;
            if (System.currentTimeMillis() - debugEnabledAt < threeDaysMs) {
                VetsLogger.setDebugEnabled(true);
                VetsLogger.info(
                        "Debug logging restored (enabled {} hours ago)",
                        (System.currentTimeMillis() - debugEnabledAt) / 3_600_000);
            } else {
                VetsConfig.setLong(VetsConfigKeys.VETS_DEBUG_ENABLED_AT, 0L);
                VetsLogger.info("Debug logging expired after 3 days, auto-disabled");
            }
        }
    }
}
