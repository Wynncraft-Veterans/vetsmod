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
import org.wynnvets.laurels.LaurelBadges;
import org.wynnvets.listeners.PartyRosterListener;
import org.wynnvets.listeners.RankChangeListener;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.listeners.WynntilsEventListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.AnniPartyReporter;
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
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.subsystem.SubsystemNotice;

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
 * <p>Each step runs through its part's {@link Subsystem#start}, so that a Wynntils update which
 * breaks one part leaves the game and the other parts running. Only what uses nothing from Wynntils
 * and must not be skipped runs bare: the config, and the flag that {@code CLIENT_STARTED} sets.</p>
 *
 * <p>Some of the order in {@link #onInitializeClient()} matters: {@code VetsConfig.load()} reads
 * only the keys already registered, so {@code DebugConfigManager.init()} comes first, and the
 * debug-logging restore and {@code GuildStateManager.loadPersistedState()} read what it loaded;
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

        DebugConfigManager.init();
        VetsConfig.load();

        restorePersistedDebugLogging();

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> onClientStarted());
        // First of the guarded steps, so that it can tell the player about the rest.
        SubsystemNotice.register();

        Subsystem.CORE.start(() -> GuildStateManager.loadPersistedState());
        Subsystem.LEGACY_TOOLTIPS.start(() -> ItemDefinitions.load());

        Subsystem.CHAT.start(() -> OutboundDisplayHandler.register());
        Subsystem.ANNI_ALERTS.start(() -> AnniWsHandler.register());
        Subsystem.ANNI_ALERTS.start(() -> AnniWindowWatcher.register());
        Subsystem.ANNI_BOSS_BAR.start(() -> VetsBossBarManager.register());
        Subsystem.OUTLINES.start(() -> AnniOutlineRegistry.register());
        Subsystem.OUTLINES.start(() -> AnniOutlineTicker.register());
        // Before AggressiveAlertDispatcher and GhostsPromptHandler, so that they read this tick's
        // flag: Fabric runs an event's listeners in registration order.
        Subsystem.ANNI_AGGRESSIVE.start(() -> AnniAggressiveTicker.register());
        Subsystem.ANNI_ALERTS.start(() -> AggressiveAlertDispatcher.register());
        Subsystem.ANNI_AGGRESSIVE.start(() -> AnniZoneLineRenderer.register());
        Subsystem.ANNI_AGGRESSIVE.start(() -> GhostsPromptHandler.register());
        // Each poll asks first, so nothing is fetched off Wynncraft. A join catches up.
        Subsystem.CORE.start(
                () -> PollingService.pollOnlyWhile(ServerConnectionListener::enabledOnWynncraft));
        Subsystem.ANNI_AGGRESSIVE.start(() -> AnniZone.start());
        Subsystem.SUPPORTER_GLINTS.start(() -> SupportersPoller.start());
        Subsystem.CHAT.start(() -> StaffRanksPoller.start());
        Subsystem.ANNI_ALERTS.start(() -> AnniStampPoller.start());
        Subsystem.ANNI_ALERTS.start(() -> AnniSnapshotPoller.start());
        Subsystem.CHAT.start(() -> PolledJsonMap.GUILD_ROSTER.start());
        Subsystem.CHAT.start(() -> PolledJsonMap.WYNN_ALIASES.start());
        Subsystem.LAURELS.start(() -> LaurelPoller.start());
        Subsystem.CORE.start(() -> ServerConnectionListener.register());
        Subsystem.TERRITORY_LINES.start(() -> TerritoryLineRenderer.register());
        // Retro's HUD replaces vanilla's HUD elements, which Fabric takes before the client has
        // started. The replacements reach Wynntils only while drawing.
        Subsystem.RETRO.start(() -> RetroHud.register());
        Subsystem.DEBUG.start(() -> DebugKeyHandler.register());

        // Register the /wv command tree (and standalone /motd alias). Fabric asks at each login,
        // so another server's login gets a tree without them. A Wynncraft login gets it while
        // vetsmod is off too, since /wv config turns it back on; CommandRegistry gates the rest.
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> {
                    // With CORE off this cannot be asked, and /wv config must stay.
                    if (ServerConnectionListener.onWynncraft() || !Subsystem.CORE.isOn()) {
                        Subsystem.COMMANDS.start(() -> CommandRegistry.register(dispatcher));
                    }
                });
        Subsystem.COMMANDS.start(() -> CommandCompletionSync.register());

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
     *       once, and that listener's part of vetsmod is off until the game restarts.</li>
     *   <li>A first touch of {@code Models} constructs {@code ServerListModel}, which at once
     *       schedules a server-list update on a pool thread. If that thread reaches
     *       {@code Managers} before Wynntils' entrypoint has created the bus, {@code Managers}'
     *       static initialiser fails, and Wynntils' own entrypoint then dies with
     *       {@code NoClassDefFoundError}. This has crashed the client, and {@link Subsystem} cannot
     *       prevent it, since the failure is Wynntils' own.</li>
     * </ul>
     *
     * <p>Wynntils' bus calls listeners of equal priority in the order they registered, so the order
     * here is kept as it is.</p>
     */
    private static void onClientStarted() {
        ServerConnectionListener.clientStarted();
        // Gives each listener it registers a part of its own.
        Subsystem.CORE.start(() -> WynntilsEventListener.register());
        Subsystem.DISTRIBUTE.start(() -> GuildManageOpener.register());
        Subsystem.DISTRIBUTE.start(() -> MembersListSearcher.register());
        Subsystem.DISTRIBUTE.start(() -> MembersListWalker.register());
        Subsystem.DISTRIBUTE.start(() -> GuildLogWalker.register());
        Subsystem.DISTRIBUTE.start(() -> MemberSlotPresser.register());
        Subsystem.RANK_ALERTS.start(() -> RankChangeListener.register());
        Subsystem.ANNI_PARTY.start(() -> PartyRosterListener.register());
        Subsystem.QUEUE.start(() -> QueueDetector.register());
        // Touches Services.MapData.
        Subsystem.ANNI_AGGRESSIVE.start(() -> ScrollSpotMarkerProvider.register());
        Subsystem.ANNI_PARTY.start(() -> AnniPartyReporter.register());
        Subsystem.QUEUE.start(() -> QueueStatusReporter.register());
        Subsystem.LAURELS.start(() -> LaurelBadges.checkHooked());
        // Retro's Wynntils settings: its tick reaches Managers, so it registers here. It waits
        // for Wynntils to load its features, at the end of the first resource reload.
        Subsystem.RETRO.start(() -> WynntilsConfigOverrides.register());
        // Retro's downloads (the old clients' textures, Old Detlas): off-thread, while retro is on.
        Subsystem.RETRO.start(() -> RetroModeManager.startUp());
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
