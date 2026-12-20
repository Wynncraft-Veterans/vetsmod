package org.wynnvets.guild;

import com.wynntils.core.components.Models;
import com.wynntils.utils.mc.McUtils;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.player.LocalPlayer;
import org.apache.commons.lang3.StringUtils;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.dispatcher.DispatchCoordinator;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.mode.AnniModeManager;
import org.wynnvets.util.TickDelays;

/**
 * The world-join flow and the disconnect reset: what runs when the player enters a Wynncraft world,
 * when Wynntils or vetsmod's own {@code /gu stats} check reports the player's guild afterwards, and
 * when the player leaves the server.
 *
 * <p>Two sources report the guild after a world join, and neither is there at once: Wynntils' scan
 * of the character menu, which {@link #scheduleGuildRecheck()} waits for, and vetsmod's
 * {@code /gu stats}, which {@link #scheduleDelayedGuildCheck()} sends. Both run a few seconds later
 * and give up if the player has left, or has joined another world that started its own.</p>
 *
 * <p>The world-join and guild handlers run on the client thread.</p>
 */
public final class GuildLifecycle {

    // The poll for Wynntils' guild scan. See scheduleGuildRecheck().
    private static final long GUILD_RECHECK_DELAY_MS = 3_000L;
    private static final int GUILD_RECHECK_MAX_ATTEMPTS = 3;
    private static final long GUILD_RECHECK_INTERVAL_MS = 2_000L;

    /** Gives Wynntils time to send its own world-join commands before our {@code /gu stats}. */
    private static final long GUILD_CHECK_WORLD_JOIN_DELAY_MS = 5_000L;

    // Whether the player has entered a world since connecting.
    // Package-private for GuildStateManager.canExecuteCommands, which reports it.
    static volatile boolean enteredWorld = false;

    // Bumped each time a recheck poll or a delayed /gu stats check is scheduled; a task that
    // finds a newer number stops, so a quick world hop runs only the latest join's.
    private static final AtomicInteger recheckGeneration = new AtomicInteger();
    private static final AtomicInteger delayedCheckGeneration = new AtomicInteger();

    private GuildLifecycle() {}

    /** Runs vetsmod's world-join work. Called by
     *  {@link org.wynnvets.listeners.WynntilsEventListener} each time the player enters a Wynncraft
     *  world, so also after a world hop. */
    public static void onEnteredWorld() {
        enteredWorld = true;
        DispatchCoordinator.resetStaffChatEligibilityCache();

        LocalPlayer player = McUtils.player();

        // Before anything below reads isReturners(), drop a stored guild check result that cannot
        // be this player's: it is kept per install, so an alt in another guild would otherwise
        // register as Returners.
        if (player != null) {
            GuildChecker.clearResultIfOwnedByOtherAccount(player.getName().getString());
        }
        boolean contradictedAtJoin =
                GuildStateManager.wynntilsReady
                        && GuildChecker.worldJoinShouldClear(
                                GuildChecker.getResult(),
                                Models.Guild.isInGuild(),
                                Models.Guild.getGuildName())
                        && GuildChecker.clearResultIfContradicted(
                                true, Models.Guild.getGuildName());

        if (player != null && GuildStateManager.playerName.equals(StringUtils.EMPTY)) {
            GuildStateManager.playerName = player.getName().getString();
        }

        SessionAuthWarning.scheduleOnceForThisSession();

        long currentTime = System.currentTimeMillis();
        if (currentTime - WorldJoinAnnouncer.lastMotdFetchTime
                > WorldJoinAnnouncer.MOTD_FETCH_COOLDOWN_MS) {
            WorldJoinAnnouncer.lastMotdFetchTime = currentTime;
            WorldJoinAnnouncer.fetchAndDisplayMotd();
        }

        if (GuildStateManager.isReturners()) {
            WorldJoinAnnouncer.fetchAndDisplayStampMessage();
        }

        GuildStateManager.refreshStaffStatusIfNeeded(false);

        GuildStateManager.sendRegistrationIfReady();
        if (contradictedAtJoin) {
            // The cleared Returners result may have registered this player as guild in an
            // earlier world of this session.
            GuildStateManager.reconcileRegistration(true, "contradicted");
        }

        VetsLogger.debug(
                "onEnteredWorld: guild={}, guildless={}, returners={}",
                Models.Guild.getGuildName(),
                GuildStateManager.isGuildless(),
                GuildStateManager.isReturners());

        if (VetsConfig.get(VetsConfigKeys.MORE_RELIABLE_GUILD_CHECK)) {
            scheduleDelayedGuildCheck();
        }

        // No guild yet may only mean that Wynntils' scan has not landed.
        if (GuildStateManager.wynntilsReady && !Models.Guild.isInGuild()) {
            scheduleGuildRecheck();
        }

        // Every event that can change eligibility runs this again, except an auth failure or a
        // newly stored key, so that a transient failure does not make the bar flicker.
        AnniModeManager.applyStartupDefaultIfNeeded();
    }

    /** Re-evaluates everything that depends on the guild after Wynntils reports a change, dropping
     *  vetsmod's own guild check result, which the change made stale. */
    public static void onGuildInfoUpdated() {
        GuildChecker.clearResult();
        reevaluateGuildState();
    }

    /** Prints what a Returners member is still owed (the anni stamp, the MOTD), and refreshes the
     *  presence registration and the default anni mode. */
    private static void reevaluateGuildState() {
        VetsLogger.debug(
                "onGuildInfoUpdated: guild={}, guildless={}, returners={}",
                Models.Guild.getGuildName(),
                GuildStateManager.isGuildless(),
                GuildStateManager.isReturners());

        if (GuildStateManager.isReturners()) {
            if (!WorldJoinAnnouncer.stampDisplayedThisSession) {
                WorldJoinAnnouncer.fetchAndDisplayStampMessage();
            }

            // The flag is set for the standard MOTD too, so learning the guild after world join
            // does not print a second MOTD.
            if (enteredWorld && !WorldJoinAnnouncer.guildMotdDisplayedThisSession) {
                VetsLogger.debug("Guild info now available — re-fetching guild MOTD");
                WorldJoinAnnouncer.fetchAndDisplayMotd();
            }

            GuildStateManager.sendRegistrationIfReady();
        }

        AnniModeManager.applyStartupDefaultIfNeeded();
    }

    /** Handles Wynntils' {@code GuildEvent.Joined}, which it posts for the "You have joined" chat
     *  line, after recording the new guild. A waitlister who joined another guild loses their
     *  registration here. */
    public static void onGuildJoined() {
        onGuildInfoUpdated();
        if (GuildStateManager.isReturners()) {
            ReturnersReauth.onJoinedReturners();
        }
        GuildStateManager.reconcileRegistration(true, "joined");
    }

    /**
     * Handles Wynntils' {@code GuildEvent.Left}: a leave, or a kick seen while online.
     *
     * <p>Wynntils posts the event <i>before</i> it clears its guild name, so reading the guild now
     * would still see Returners and register the player again. The re-evaluation therefore waits
     * one tick.</p>
     */
    public static void onGuildLeft() {
        GuildChecker.clearResult();
        StaffRankChecker.clearForGuildChange();
        TickDelays.runAfter(
                0,
                "Guild left",
                () -> {
                    reevaluateGuildState();
                    GuildStateManager.reconcileRegistration(true, "left");
                });
    }

    /**
     * Polls Wynntils' guild data until it reports a guild: {@link #GUILD_RECHECK_MAX_ATTEMPTS}
     * times, from {@link #GUILD_RECHECK_DELAY_MS} on. When it does, vetsmod's own check result is
     * dropped only if it disagrees, so a {@code /gu stats} answer that came first is kept, and
     * guild state is re-evaluated.
     */
    private static void scheduleGuildRecheck() {
        int generation = recheckGeneration.incrementAndGet();
        TickDelays.runAfter(
                GUILD_RECHECK_DELAY_MS, "Guild recheck", () -> recheckAttempt(generation, 1));
    }

    /** One attempt of that poll, counted from 1; it schedules the next. */
    private static void recheckAttempt(int generation, int attempt) {
        if (generation != recheckGeneration.get()) {
            VetsLogger.debug("Guild recheck superseded by a later world join's");
            return;
        }
        if (!GuildStateManager.wynntilsReady || !enteredWorld) {
            VetsLogger.debug(
                    "Guild recheck aborted: wynntilsReady={}, enteredWorld={}",
                    GuildStateManager.wynntilsReady,
                    enteredWorld);
            return;
        }

        boolean inGuild = Models.Guild.isInGuild();
        String name = Models.Guild.getGuildName();
        VetsLogger.debug(
                "Guild recheck attempt {}/{}: inGuild={}, name={}",
                attempt,
                GUILD_RECHECK_MAX_ATTEMPTS,
                inGuild,
                name);

        if (inGuild) {
            VetsLogger.info("Guild info now available after recheck: {}", name);
            boolean cleared = GuildChecker.clearResultIfContradicted(true, name);
            reevaluateGuildState();
            if (cleared) {
                withdrawContradictedRegistration();
            }
            return;
        }

        if (attempt < GUILD_RECHECK_MAX_ATTEMPTS) {
            TickDelays.runAfter(
                    GUILD_RECHECK_INTERVAL_MS,
                    "Guild recheck",
                    () -> recheckAttempt(generation, attempt + 1));
            return;
        }

        VetsLogger.debug("Guild recheck exhausted — player appears genuinely guildless");
    }

    /** Clears everything that belongs to one connection. Called on disconnect. */
    public static void reset() {
        WorldJoinAnnouncer.lastMotdFetchTime = 0;
        WorldJoinAnnouncer.guildMotdDisplayedThisSession = false;
        WorldJoinAnnouncer.stampDisplayedThisSession = false;
        enteredWorld = false;
        V1ApiManager.clearRegistration();
        StaffRankChecker.reset();
        GuildChecker.reset();
        UnlockManager.reset();
        ReturnersReauth.reset();
        SessionAuthWarning.reset();
        DispatchCoordinator.resetStaffChatEligibilityCache();
    }

    /** Replaces a registration caused by a guild check result that Wynntils has just contradicted.
     *  Wynntils named another guild, so the loss is definitive. */
    private static void withdrawContradictedRegistration() {
        GuildStateManager.sendRegistrationIfReady();
        GuildStateManager.reconcileRegistration(true, "contradicted");
    }

    /**
     * Called by {@link GuildChecker} when its {@code /gu stats} check ends, with or without an
     * answer. Only a result that puts the player outside Returners retracts a {@code guild}
     * registration, such as that of a member kicked while offline. A timeout stores nothing, so
     * the result read here is then the previous one.
     */
    static void onGuildCheckCompleted() {
        GuildChecker.GuildCheckResult result = GuildChecker.getResult();
        VetsLogger.debug("onGuildCheckCompleted: result={}", result);

        GuildStateManager.sendRegistrationIfReady();
        GuildStateManager.reconcileRegistration(result.isDefinitive(), "guild-check");

        if (result == GuildChecker.GuildCheckResult.RETURNERS
                && !WorldJoinAnnouncer.stampDisplayedThisSession) {
            WorldJoinAnnouncer.fetchAndDisplayStampMessage();
        }

        AnniModeManager.applyStartupDefaultIfNeeded();
    }

    /** Sends vetsmod's own {@code /gu stats} {@link #GUILD_CHECK_WORLD_JOIN_DELAY_MS} from now, if
     *  the player is still on this world. */
    private static void scheduleDelayedGuildCheck() {
        int generation = delayedCheckGeneration.incrementAndGet();
        TickDelays.runAfter(
                GUILD_CHECK_WORLD_JOIN_DELAY_MS,
                "Delayed guild check",
                () -> {
                    if (generation != delayedCheckGeneration.get()) {
                        VetsLogger.debug("Delayed guild check superseded by a later world join's");
                        return;
                    }
                    if (!GuildStateManager.wynntilsReady || !enteredWorld) {
                        VetsLogger.debug(
                                "Delayed guild check aborted: wynntilsReady={}, enteredWorld={}",
                                GuildStateManager.wynntilsReady,
                                enteredWorld);
                        return;
                    }

                    if (!Models.WorldState.onWorld()) {
                        VetsLogger.debug("Delayed guild check aborted: not on world");
                        return;
                    }
                    GuildChecker.refreshGuildStatus();
                });
    }
}
