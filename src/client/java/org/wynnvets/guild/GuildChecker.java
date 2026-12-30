package org.wynnvets.guild;

import com.wynntils.core.components.Handlers;
import com.wynntils.utils.mc.McUtils;
import java.util.Locale;
import net.minecraft.client.player.LocalPlayer;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.TickDelays;

/**
 * Finds out the player's guild by sending {@code /gu stats} and reading its chat output, which is
 * kept out of the player's chat.
 *
 * <p>Wynntils' own guild name can stay empty for minutes after a world join. This asks the server
 * directly and stores the result for {@value #GUILD_CHECK_EXPIRY_DAYS} days, with the account that
 * made it. While it is valid it beats Wynntils in {@link GuildStateManager#isReturners()} and
 * {@link GuildStateManager#isGuildless()}.</p>
 *
 * <p>The command goes through Wynntils' command queue, which spaces it from other commands. A
 * {@code /gu rank} reply can still arrive in the middle of the output.</p>
 */
public final class GuildChecker {

    // ── Result enum ────────────────────────────────────────────────────

    // Public for GuildDiagnostics, which reports the cached result.
    public enum GuildCheckResult {
        UNKNOWN(0),
        RETURNERS(1),
        OTHER_GUILD(2),
        GUILDLESS(3);

        final long persistedValue;

        GuildCheckResult(long persistedValue) {
            this.persistedValue = persistedValue;
        }

        static GuildCheckResult fromPersistedValue(long value) {
            for (GuildCheckResult r : values()) {
                if (r.persistedValue == value) return r;
            }
            return UNKNOWN;
        }

        /** Whether this result disagrees with {@code guildName}, the guild Wynntils has the player
         *  in. */
        boolean contradicts(String guildName) {
            return switch (this) {
                case UNKNOWN -> false;
                case RETURNERS -> !RETURNERS_GUILD_NAME.equals(guildName);
                case OTHER_GUILD -> RETURNERS_GUILD_NAME.equals(guildName);
                case GUILDLESS -> true;
            };
        }

        /** Whether this result puts the player outside Returners for certain. {@code UNKNOWN},
         *  which an unreadable answer stores, does not. */
        boolean isDefinitive() {
            return this == OTHER_GUILD || this == GUILDLESS;
        }
    }

    // ── Constants ──────────────────────────────────────────────────────

    private static final String RETURNERS_GUILD_NAME = "Returners";

    /** How long to wait for the whole reply. A check that runs out stores nothing. */
    private static final long GUILD_CHECK_TIMEOUT_MS = 10_000L;

    private static final int GUILD_CHECK_EXPIRY_DAYS = 3;

    private static final long GUILD_CHECK_EXPIRY_MS =
            GUILD_CHECK_EXPIRY_DAYS * 24L * 60L * 60L * 1_000L;

    /** How long after the result the rest of the {@code /gu stats} output is still hidden. */
    private static final long SUPPRESSION_GRACE_MS = 2_000L;

    // ── State ──────────────────────────────────────────────────────────

    private static volatile boolean waitingForGuildCheck = false;
    private static volatile boolean isModInitiatedGuildCheck = false;
    private static volatile long guildCheckRequestTime = 0;
    private static volatile long guildCheckSuppressUntil = 0;

    /** The last unrecognised non-empty line seen during a check — the
     *  candidate guild name that precedes "Guild Since:". */
    private static volatile String lastNonEmptyCandidate = null;

    // ── Persisted state ────────────────────────────────────────────────

    private static GuildCheckResult cachedResult = GuildCheckResult.UNKNOWN;
    private static long lastGuildCheckTime = 0;

    private GuildChecker() {}

    // ── Queries ────────────────────────────────────────────────────────

    // Public for GuildDiagnostics, which reports whether the result has expired.
    public static boolean hasValidResult() {
        if (cachedResult == GuildCheckResult.UNKNOWN) return false;
        long elapsed = System.currentTimeMillis() - lastGuildCheckTime;
        return elapsed >= 0 && elapsed < GUILD_CHECK_EXPIRY_MS;
    }

    // Public for GuildDiagnostics, which reports the cached result.
    public static GuildCheckResult getResult() {
        return cachedResult;
    }

    // Public for GuildDiagnostics, which reports the result's age.
    public static long getLastCheckTime() {
        return lastGuildCheckTime;
    }

    // ── Lifecycle ──────────────────────────────────────────────────────

    static void loadPersistedState() {
        long persistedResult = VetsConfig.getLong(VetsConfigKeys.VETS_GUILD_CHECK_RESULT);
        cachedResult = GuildCheckResult.fromPersistedValue(persistedResult);

        long persistedTime = VetsConfig.getLong(VetsConfigKeys.VETS_LAST_GUILD_CHECK);
        long now = System.currentTimeMillis();
        lastGuildCheckTime = (persistedTime >= 0 && persistedTime <= now) ? persistedTime : 0;

        if (cachedResult != GuildCheckResult.UNKNOWN) {
            long elapsed = now - lastGuildCheckTime;
            if (elapsed < 0 || elapsed >= GUILD_CHECK_EXPIRY_MS) {
                cachedResult = GuildCheckResult.UNKNOWN;
                VetsLogger.debug("Guild check result expired on load");
            }
        }

        VetsLogger.debug(
                "GuildChecker loaded: result={}, age={}s",
                cachedResult,
                lastGuildCheckTime > 0 ? (now - lastGuildCheckTime) / 1000 : "n/a");

        // isReturners() is already read in the hub and at class selection, before any world join.
        clearResultIfOwnedByOtherAccount(accountName());
    }

    static void reset() {
        waitingForGuildCheck = false;
        isModInitiatedGuildCheck = false;
        guildCheckRequestTime = 0;
        guildCheckSuppressUntil = 0;
        lastNonEmptyCandidate = null;

        loadPersistedState();
    }

    /** Forgets the result after a guild join or leave, which makes it stale. */
    static void clearResult() {
        forgetResult();
        VetsLogger.debug("GuildChecker result cleared (Wynntils guild event)");
    }

    /**
     * Forgets the result if {@code guildName}, the guild Wynntils has the player in, contradicts
     * it, as after a guild change while offline.
     *
     * @return whether it did, so the caller can withdraw a registration the result caused
     */
    static boolean clearResultIfContradicted(String guildName) {
        GuildCheckResult result = cachedResult;
        if (!result.contradicts(guildName)) {
            VetsLogger.debug("GuildChecker result {} kept: Wynntils' guild data agrees", result);
            return false;
        }
        forgetResult();
        VetsLogger.debug("GuildChecker result {} cleared: Wynntils reports {}", result, guildName);
        return true;
    }

    /**
     * Whether a world join may clear the result on Wynntils' word: only a {@code RETURNERS} one,
     * and only when Wynntils names another guild. Wynntils' guild name may be left over from an
     * earlier scan then (a disconnect does not reset it, and a guildless player's scan never
     * overwrites it), so any other result waits for the {@code /gu stats} check.
     */
    // Package-private for unit tests. See GuildCheckerOwnerTest.
    static boolean worldJoinShouldClear(
            GuildCheckResult stored, boolean wynntilsInGuild, String wynntilsGuildName) {
        return stored == GuildCheckResult.RETURNERS
                && wynntilsInGuild
                && !RETURNERS_GUILD_NAME.equals(wynntilsGuildName);
    }

    /** The account now playing. Known before any world join, unlike
     *  {@link GuildStateManager#playerName()}. */
    static String accountName() {
        return McUtils.mc().getUser().getName();
    }

    /** Whether another account than {@code current} made a stored result. An empty owner, from a
     *  config written before the owner was recorded, is taken to be {@code current}. */
    // Package-private for unit tests. See GuildCheckerOwnerTest.
    static boolean ownedByOtherAccount(String owner, String current) {
        return !owner.isEmpty() && !owner.equalsIgnoreCase(current);
    }

    /**
     * Forgets a result that another account made. The result is stored per install, so after a
     * switch to an alt the main's {@code RETURNERS} would make the alt a Returners member until the
     * next successful check.
     *
     * @param currentName the account now playing; empty or {@code null} does nothing
     */
    static void clearResultIfOwnedByOtherAccount(String currentName) {
        if (currentName == null
                || currentName.isEmpty()
                || cachedResult == GuildCheckResult.UNKNOWN) {
            return;
        }
        String owner = VetsConfig.getString(VetsConfigKeys.VETS_GUILD_CHECK_OWNER);
        if (ownedByOtherAccount(owner, currentName)) {
            GuildCheckResult result = cachedResult;
            forgetResult();
            VetsLogger.debug(
                    "GuildChecker result {} cleared: made by {}, not {}",
                    result,
                    owner,
                    currentName);
        } else if (owner.isEmpty()) {
            VetsConfig.setString(VetsConfigKeys.VETS_GUILD_CHECK_OWNER, currentName);
        }
    }

    private static void forgetResult() {
        cachedResult = GuildCheckResult.UNKNOWN;
        lastGuildCheckTime = 0;
        VetsConfig.setLong(VetsConfigKeys.VETS_GUILD_CHECK_RESULT, 0L);
        VetsConfig.setLong(VetsConfigKeys.VETS_LAST_GUILD_CHECK, 0L);
        VetsConfig.setString(VetsConfigKeys.VETS_GUILD_CHECK_OWNER, "");
    }

    // ── Refresh logic ──────────────────────────────────────────────────

    /**
     * Starts a guild check. Render thread only.
     *
     * @return {@code false} if one is already running
     */
    // Public for GuildDiagnostics, which starts a check on demand.
    public static synchronized boolean refreshGuildStatus() {
        if (waitingForGuildCheck) {
            return false;
        }

        waitingForGuildCheck = true;
        isModInitiatedGuildCheck = true;
        // A new check ends any earlier check's grace, so that grace's pending clear, which
        // compares this value, leaves the new check's flag alone.
        guildCheckSuppressUntil = 0;
        guildCheckRequestTime = System.currentTimeMillis();
        lastNonEmptyCandidate = null;

        Handlers.Command.queueCommand("gu stats");
        VetsLogger.debug("Guild check queued via Wynntils command queue");
        return true;
    }

    // ── Response processing ────────────────────────────────────────────

    /**
     * Reads one chat line for the running check, if any, and ends a check that has run out of time.
     * The guild's name is on a line of its own, recognised only once the {@code Guild Since:} line
     * follows it.
     *
     * @param message the text of a line the server wrote, or {@code null} for any other line, which
     *     only the time limit looks at
     * @return whether the line is the check's own output and must not be shown
     */
    static boolean processAndShouldSuppress(String message) {
        if (!waitingForGuildCheck && message != null && isInSuppressionGrace()) {
            return isGuildStatsOutputLine(message) || message.trim().isEmpty();
        }

        if (!waitingForGuildCheck) {
            return false;
        }

        if (System.currentTimeMillis() - guildCheckRequestTime > GUILD_CHECK_TIMEOUT_MS) {
            VetsLogger.debug("Guild check timed out");
            completeCheck();
            return false;
        }

        if (message == null) {
            return false;
        }

        String trimmed = message.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);

        if (StaffRankChecker.isNotInGuildResponse(trimmed)) {
            setResult(GuildCheckResult.GUILDLESS);
            completeCheck();
            VetsLogger.debug("Guild check result: guildless");
            return isModInitiatedGuildCheck;
        }

        if (lower.startsWith("guild since:")) {
            if (lastNonEmptyCandidate != null) {
                if (lastNonEmptyCandidate.equalsIgnoreCase(RETURNERS_GUILD_NAME)) {
                    setResult(GuildCheckResult.RETURNERS);
                    VetsLogger.debug("Guild check result: Returners");
                } else {
                    setResult(GuildCheckResult.OTHER_GUILD);
                    VetsLogger.debug("Guild check result: other guild ({})", lastNonEmptyCandidate);
                }
            } else {
                VetsLogger.warn("Guild check: saw 'Guild Since:' without candidate name");
                setResult(GuildCheckResult.UNKNOWN);
            }
            completeCheck();
            return isModInitiatedGuildCheck;
        }

        if (isGuildStatsOutputLine(trimmed)) {
            return isModInitiatedGuildCheck;
        }

        if (trimmed.isEmpty()) {
            return isModInitiatedGuildCheck;
        }

        // Any other short line may be the guild's name.
        if (!StaffRankChecker.isStaffRankReply(trimmed)
                && trimmed.length() < 60
                && !trimmed.contains(":")) {
            lastNonEmptyCandidate = trimmed;
            return isModInitiatedGuildCheck;
        }

        return false;
    }

    // ── Internals ──────────────────────────────────────────────────────

    private static void setResult(GuildCheckResult result) {
        cachedResult = result;
        lastGuildCheckTime = System.currentTimeMillis();
        VetsConfig.setLong(VetsConfigKeys.VETS_GUILD_CHECK_RESULT, result.persistedValue);
        VetsConfig.setLong(VetsConfigKeys.VETS_LAST_GUILD_CHECK, lastGuildCheckTime);
        LocalPlayer player = McUtils.player();
        VetsConfig.setString(
                VetsConfigKeys.VETS_GUILD_CHECK_OWNER,
                player == null ? "" : player.getName().getString());
        if (result == GuildCheckResult.GUILDLESS) {
            // A cached staff flag cannot hold for a player in no guild (a kick while offline
            // sends no Left event). Not on OTHER_GUILD, which says nothing about the rank.
            StaffRankChecker.clearForGuildChange();
        }
    }

    private static void completeCheck() {
        waitingForGuildCheck = false;
        // Keep isModInitiatedGuildCheck true during grace period for suppression
        guildCheckSuppressUntil = System.currentTimeMillis() + SUPPRESSION_GRACE_MS;

        long graceEnd = guildCheckSuppressUntil;
        TickDelays.runAfter(
                SUPPRESSION_GRACE_MS,
                "Guild check grace",
                () -> {
                    if (guildCheckSuppressUntil == graceEnd) {
                        isModInitiatedGuildCheck = false;
                    }
                });

        GuildLifecycle.onGuildCheckCompleted();
    }

    private static boolean isInSuppressionGrace() {
        return guildCheckSuppressUntil > 0 && System.currentTimeMillis() < guildCheckSuppressUntil;
    }

    private static boolean isGuildStatsOutputLine(String message) {
        String lower = message.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("guild since:")
                || lower.startsWith("owner:")
                || lower.startsWith("guild level:")
                || lower.startsWith("needed xp:")
                || lower.startsWith("guild rank:")
                || lower.startsWith("total members:");
    }
}
