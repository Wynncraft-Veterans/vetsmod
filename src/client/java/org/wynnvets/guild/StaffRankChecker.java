package org.wynnvets.guild;

import com.wynntils.core.components.Handlers;
import java.util.Locale;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;

/**
 * Finds out whether the player is Captain or above in their guild by sending {@code /gu rank},
 * whose refusal differs for those who may use it.
 *
 * <p>The answer is stored and refreshed once a day. A check that times out keeps the stored flag
 * but still counts as the day's check, so a slow command queue does not demote a real staff member
 * and an unreadable reply is not asked for again at every world join.</p>
 *
 * <p>The flag does not say which guild it was for: a player who has changed guild keeps it until
 * the next check, so a caller that must not trust a non-Returner also tests the guild. It is a
 * local file the user can edit; {@link GuildStateManager#isConfirmedStaff()} is the server's
 * word.</p>
 */
final class StaffRankChecker {

    // ── Constants ──────────────────────────────────────────────────────

    /** How long to wait for the reply, counting the time the command waits in Wynntils' queue. */
    private static final long STAFF_RANK_TIMEOUT_MS = 10_000L;

    private static final long STAFF_CHECK_COOLDOWN_MS = 24 * 60 * 60 * 1_000L;

    /** How long after the reply a repeat of it is still hidden. */
    private static final long SUPPRESSION_GRACE_MS = 500L;

    // ── State ──────────────────────────────────────────────────────────

    private static boolean isStaff = false;
    private static long lastStaffCheckTime = 0;
    private static boolean waitingForStaffRankCheck = false;
    private static boolean isModInitiatedStaffRankCheck = false;
    private static long staffRankRequestTime = 0;
    private static long staffRankSuppressUntil = 0;

    private StaffRankChecker() {}

    // ── Queries ────────────────────────────────────────────────────────

    static boolean isStaff() {
        return isStaff;
    }

    static boolean isCheckingStaffStatus() {
        return waitingForStaffRankCheck;
    }

    /** Whether a check is running, or ended so recently that a repeat of its reply is still
     *  hidden. */
    static boolean isProcessingModStaffRankCheck() {
        if (isModInitiatedStaffRankCheck) return true;
        return staffRankSuppressUntil > 0 && System.currentTimeMillis() < staffRankSuppressUntil;
    }

    // ── Lifecycle ──────────────────────────────────────────────────────

    static void loadPersistedState() {
        isStaff = VetsConfig.get(VetsConfigKeys.VETS_IS_STAFF);
        long persistedCheckTime = VetsConfig.getLong(VetsConfigKeys.VETS_LAST_STAFF_CHECK);
        long now = System.currentTimeMillis();
        lastStaffCheckTime =
                (persistedCheckTime >= 0 && persistedCheckTime <= now) ? persistedCheckTime : 0;
    }

    /** Drops a check that a disconnect cut short, keeping the stored flag. */
    static void reset() {
        staffRankSuppressUntil = 0;
        isStaff = VetsConfig.get(VetsConfigKeys.VETS_IS_STAFF);
        long persistedCheckTime = VetsConfig.getLong(VetsConfigKeys.VETS_LAST_STAFF_CHECK);
        long now = System.currentTimeMillis();
        lastStaffCheckTime =
                (persistedCheckTime >= 0 && persistedCheckTime <= now) ? persistedCheckTime : 0;
        waitingForStaffRankCheck = false;
        isModInitiatedStaffRankCheck = false;
        staffRankRequestTime = 0;
    }

    // ── Refresh logic ──────────────────────────────────────────────────

    static boolean checkedWithin(long ms) {
        return lastStaffCheckTime > 0 && System.currentTimeMillis() - lastStaffCheckTime < ms;
    }

    /**
     * Starts a check if the last one is over {@link #STAFF_CHECK_COOLDOWN_MS} old.
     *
     * @param forceRefresh starts one whatever its age
     * @return whether a check was started; {@code false} while one is running
     */
    static synchronized boolean refreshStaffStatusIfNeeded(boolean forceRefresh) {
        if (waitingForStaffRankCheck) {
            return false;
        }

        long now = System.currentTimeMillis();
        boolean hasRecentCheck =
                lastStaffCheckTime > 0 && (now - lastStaffCheckTime) < STAFF_CHECK_COOLDOWN_MS;
        if (!forceRefresh && hasRecentCheck) {
            return false;
        }

        sendStaffRankCheckCommand();
        return true;
    }

    // ── Response processing ────────────────────────────────────────────

    /** Reads one chat line for the running check, if any, and ends a check that has run out of
     *  time. {@code null} does only the latter. */
    static void processMessage(String message) {
        String safeMessage = message == null ? "" : message;

        if (waitingForStaffRankCheck
                && System.currentTimeMillis() - staffRankRequestTime > STAFF_RANK_TIMEOUT_MS) {
            waitingForStaffRankCheck = false;
            isModInitiatedStaffRankCheck = false;
            markStaffCheckCompletedNow();
        }

        if (!waitingForStaffRankCheck) {
            return;
        }

        if (isStaffRankUnauthorizedResponse(safeMessage)) {
            setStaffStatus(false);
            completeCheck();
            VetsLogger.debug("Staff rank check result: not staff");
        } else if (isNotInGuildResponse(safeMessage)) {
            setStaffStatus(false);
            completeCheck();
            VetsLogger.debug("Staff rank check result: not in a guild, so not staff");
        } else if (isStaffRankAuthorizedResponse(safeMessage)) {
            setStaffStatus(true);
            completeCheck();
            VetsLogger.debug("Staff rank check result: is staff");
        }
    }

    // ── Guild change ───────────────────────────────────────────────────

    /** Drops the staff flag of a player who left their guild or was found guildless, and makes the
     *  next refresh check at once instead of waiting out the day. */
    static void clearForGuildChange() {
        if (!shouldClearStaffFlag(isStaff, true)) {
            return;
        }
        setStaffStatus(false);
        lastStaffCheckTime = 0;
        VetsConfig.setLong(VetsConfigKeys.VETS_LAST_STAFF_CHECK, 0L);
        VetsLogger.debug("Staff flag cleared: guild left or guildless; recheck due");
    }

    // Package-private for unit tests. See StaffRankCheckerTest.
    static boolean shouldClearStaffFlag(boolean cachedStaff, boolean guildLeftOrGuildless) {
        return cachedStaff && guildLeftOrGuildless;
    }

    // ── Internals ──────────────────────────────────────────────────────

    private static void setStaffStatus(boolean value) {
        isStaff = value;
        VetsConfig.set(VetsConfigKeys.VETS_IS_STAFF, value);
    }

    private static void markStaffCheckCompletedNow() {
        lastStaffCheckTime = System.currentTimeMillis();
        VetsConfig.setLong(VetsConfigKeys.VETS_LAST_STAFF_CHECK, lastStaffCheckTime);
    }

    private static void completeCheck() {
        waitingForStaffRankCheck = false;
        isModInitiatedStaffRankCheck = false;
        staffRankSuppressUntil = System.currentTimeMillis() + SUPPRESSION_GRACE_MS;
        markStaffCheckCompletedNow();
    }

    private static void sendStaffRankCheckCommand() {
        waitingForStaffRankCheck = true;
        isModInitiatedStaffRankCheck = true;
        staffRankRequestTime = System.currentTimeMillis();

        Handlers.Command.queueCommand("gu rank");
        VetsLogger.debug("Staff rank check queued via Wynntils command queue");
    }

    // Package-private for unit tests. See StaffRankCheckerTest.
    static boolean isStaffRankUnauthorizedResponse(String message) {
        if (message == null) return false;
        String lower = message.toLowerCase(Locale.ROOT);
        return lower.startsWith("you must be a")
                && lower.contains("captain")
                && lower.contains("to use this command");
    }

    // Package-private for unit tests. See StaffRankCheckerTest.
    static boolean isStaffRankAuthorizedResponse(String message) {
        if (message == null) return false;
        String lower = message.toLowerCase(Locale.ROOT);
        return lower.startsWith("invalid arguments, try:") && lower.contains("rank [name] [rank]");
    }

    /** What Wynncraft answers from a player in no guild: {@code You must be in a guild to use
     *  this.} */
    // Package-private for unit tests. See StaffRankCheckerTest.
    static boolean isNotInGuildResponse(String message) {
        if (message == null) return false;
        return message.toLowerCase(Locale.ROOT).startsWith("you must be in a guild");
    }

    /** Whether a chat line is any of the three replies to {@code /gu rank}. */
    // Package-private for unit tests. See StaffRankCheckerTest.
    static boolean isStaffRankReply(String message) {
        return isStaffRankUnauthorizedResponse(message)
                || isStaffRankAuthorizedResponse(message)
                || isNotInGuildResponse(message);
    }
}
