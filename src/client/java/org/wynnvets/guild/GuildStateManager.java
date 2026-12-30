package org.wynnvets.guild;

import com.wynntils.core.components.Models;
import com.wynntils.models.guild.type.GuildRank;
import com.wynntils.utils.mc.McUtils;
import java.util.Locale;
import net.minecraft.client.player.LocalPlayer;
import org.apache.commons.lang3.StringUtils;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.subsystem.Subsystem;

/**
 * The player's guild, staff and unlock status: whether they are a Returner, guildless, unlocked
 * or eligible for the enriched vets-anni experience, their staff standing and bearer-key auth
 * state, and the presence registration those decide.
 *
 * <p>Reads guild affiliation from two sources. vetsmod's own {@code /gu stats} check
 * ({@link GuildChecker}, persisted) wins while its result is valid; otherwise it is read
 * live from Wynntils' {@code Models.Guild}, which Wynntils fills from its character-info
 * menu scan and from guild join/leave chat lines. Returners membership is one route through
 * vetsmod's feature gates; a waitlist or honourary unlock ({@link #isWaitlistUnlocked()},
 * {@link #isHonouraryUnlocked()}) is another, and each feature chooses which of the
 * predicates below it gates on.</p>
 *
 * <p>This is the way into the package from outside it: it passes calls on to
 * {@link StaffRankChecker}, {@link GuildChecker} and {@link UnlockManager}, which hold the state.
 * What happens on a world join and a disconnect is in {@link GuildLifecycle}.</p>
 */
public final class GuildStateManager {

    private static final String RETURNERS_GUILD_NAME = "Returners";

    // Package-private for GuildLifecycle. See isWynntilsReady().
    static volatile boolean wynntilsReady = false;

    // Package-private for GuildLifecycle, which captures it on world join.
    static volatile String playerName = StringUtils.EMPTY;

    private GuildStateManager() {}

    /** Whether Wynntils' own init has run, so its event bus and {@code Models} exist. */
    public static boolean isWynntilsReady() {
        return wynntilsReady;
    }

    /**
     * Whether the player is a chief or the owner of some guild, which is who may run
     * {@code /wv distribute}.
     *
     * <p>The server-confirmed rank is tried first, because Wynntils' live rank is {@code null}
     * until its character-menu scan lands, shortly after the first world join of a launch, and a
     * Returners chief would be refused until then. The live rank covers chiefs the server does not
     * confirm, such as another guild's.</p>
     */
    public static boolean isChiefOfAnyGuild() {
        return isChiefOrOwner(confirmedStaffRank()) || isChiefOrOwner(selfStaffRank());
    }

    /**
     * Whether the player is server-confirmed vets staff, or Captain or above in whatever guild
     * they are in. {@code /wv distribute} is shown to these players; {@link #isChiefOfAnyGuild()}
     * decides who may run it.
     */
    public static boolean isStaffOfAnyGuild() {
        return isConfirmedStaff() || !selfStaffRank().isEmpty();
    }

    private static boolean isChiefOrOwner(String rank) {
        return "chief".equals(rank) || "owner".equals(rank);
    }

    /**
     * The name of the player's rank as Wynntils knows it, such as {@code Captain}, or an empty
     * string while it does not: outside a guild, and until its character-menu scan lands, which may
     * not happen in a whole session ({@link LastKnownRank}).
     */
    public static String liveRank() {
        if (!wynntilsReady) return StringUtils.EMPTY;
        // The name and not the rank, as a guarded lambda must not return a Wynntils type.
        return Subsystem.GUILD_RANK.call(
                () -> {
                    GuildRank rank = Models.Guild.getGuildRank();
                    return rank == null ? StringUtils.EMPTY : rank.getName();
                },
                StringUtils.EMPTY);
    }

    /**
     * The rank to put on a line vetsmod relays for a Returner, such as {@code Captain}, or an empty
     * string if nothing knows it. While Wynntils does not, it is the staff rank the server
     * confirmed, or else {@link LastKnownRank}, and so for a label only.
     */
    public static String relayRank() {
        return firstKnownRank(liveRank(), confirmedStaffRank(), LastKnownRank.get());
    }

    // Package-private for unit tests. See RelayRankTest.
    static String firstKnownRank(String live, String confirmedStaff, String lastKnown) {
        if (!live.isEmpty()) return live;
        // The server's is in lower case, and a frame carries it as Wynntils writes it.
        return confirmedStaff.isEmpty() ? lastKnown : StringUtils.capitalize(confirmedStaff);
    }

    /** Whether the player is in the Returners guild; {@code false} while that is not known yet, as
     *  early in a session. */
    public static boolean isReturners() {
        if (GuildChecker.hasValidResult()) {
            return GuildChecker.getResult() == GuildChecker.GuildCheckResult.RETURNERS;
        }
        if (!wynntilsReady) return false;
        return RETURNERS_GUILD_NAME.equals(
                Subsystem.CORE.call(() -> Models.Guild.getGuildName(), null));
    }

    /**
     * Whether the in-game guild chat the player reads belongs to VETS, and so gets vetsmod's
     * treatment (rank relabelling, supporter glints).
     *
     * <p>Wynncraft's guild channel carries only the player's own guild, and its rank pills do not
     * say which guild that is, so Returners membership is the whole test. An honourary member in
     * another guild fails it: that channel is not ours, and they get vets chat over the WebSocket
     * instead. While the guild is not known yet a Returner sees Wynncraft's own pills, the harmless
     * way to be wrong.</p>
     */
    public static boolean isVetsGuildChat() {
        return isReturners();
    }

    /** Whether the player is in no guild. {@code true} while that is not known yet, so a guild
     *  member can read as guildless early in a session. */
    public static boolean isGuildless() {
        if (GuildChecker.hasValidResult()) {
            return GuildChecker.getResult() == GuildChecker.GuildCheckResult.GUILDLESS;
        }
        if (!wynntilsReady) return true;
        return !Subsystem.CORE.call(() -> Models.Guild.isInGuild(), false);
    }

    /** Whether the player is in Returners or has a waitlist or honourary unlock. */
    public static boolean isUnlocked() {
        return isReturners()
                || UnlockManager.isWaitlistUnlocked()
                || UnlockManager.isHonouraryUnlocked();
    }

    /** Whether the key authenticated with the waitlist tier this session. A caller that means a
     *  real waitlister also checks {@link #isGuildless()}. */
    public static boolean isWaitlistUnlocked() {
        return UnlockManager.isWaitlistUnlocked();
    }

    /** Whether the key authenticated with the honourary tier this session. */
    public static boolean isHonouraryUnlocked() {
        return UnlockManager.isHonouraryUnlocked();
    }

    /**
     * Whether the player gets the enriched annihilation features: in Returners, guildless with a
     * waitlist unlock, or with an honourary unlock. Others get the plain countdown, and silent as
     * their default anni mode.
     */
    public static boolean isEligibleForEnrichment() {
        if (isReturners()) return true;
        if (isGuildless() && isWaitlistUnlocked()) return true;
        return isHonouraryUnlocked();
    }

    /** Whether the Returners-only features are on. Most other features use {@link #isUnlocked()} or
     *  the tier predicates. */
    public static boolean areFeaturesEnabled() {
        return isReturners();
    }

    /** See {@link #isWynntilsReady()}. Called once, by
     *  {@link org.wynnvets.listeners.WynntilsEventListener#register()}. */
    public static void setWynntilsReady() {
        wynntilsReady = true;
    }

    /** Whether the player has entered a world since connecting. The guild may still be unknown
     *  then. */
    public static boolean canExecuteCommands() {
        return GuildLifecycle.enteredWorld;
    }

    public static String playerName() {
        return playerName;
    }

    /**
     * Whether the cached {@code /gu rank} check last found the player to be Captain or above, in
     * whatever guild they were in then.
     *
     * <p>Good enough to show or hide something. It is a local file the user can edit, so anything
     * that acts on another member uses {@link #isConfirmedStaff()}.</p>
     */
    public static boolean isStaff() {
        return StaffRankChecker.isStaff();
    }

    /**
     * Whether the server confirmed the player as staff in its latest auth ack. The only staff
     * signal fit for {@code /caution}, {@code /warn} and {@code /eject}, whose replies can make
     * this client send a real {@code /gu kick} or {@code /gu rank}. An auth failure or leaving the
     * server clears it; storing a new key does not, until that key's ack arrives.
     */
    public static boolean isConfirmedStaff() {
        return V1ApiManager.isConfirmedStaff();
    }

    /** The server-confirmed guild rank ({@code strategist}, {@code chief} or {@code owner}), or an
     *  empty string when the user is not confirmed staff. */
    public static String confirmedStaffRank() {
        return V1ApiManager.confirmedStaffRank();
    }

    /** Wynntils' live guild rank in lower case for a pill, {@code captain} and above; otherwise, or
     *  while it is not known, an empty string. */
    public static String selfStaffRank() {
        String rank = liveRank().toLowerCase(Locale.ROOT);
        return switch (rank) {
            case "captain", "strategist", "chief", "owner" -> rank;
            default -> StringUtils.EMPTY;
        };
    }

    /** Restores the stored staff-rank and guild-check results. Call once the config is loaded. */
    public static void loadPersistedState() {
        StaffRankChecker.loadPersistedState();
        GuildChecker.loadPersistedState();
        UnlockManager.loadPersistedState();
    }

    /** Whether vetsmod's own {@code /gu rank} is waiting for its reply. */
    public static boolean isCheckingStaffStatus() {
        return StaffRankChecker.isCheckingStaffStatus();
    }

    /** Like {@link #isCheckingStaffStatus()}, but also for a moment after the reply, so that a
     *  repeat of it is hidden too. */
    public static boolean isProcessingModStaffRankCheck() {
        return StaffRankChecker.isProcessingModStaffRankCheck();
    }

    /**
     * Starts a {@code /gu rank} check if the last one is over a day old.
     *
     * @param forceRefresh starts one whatever its age
     * @return whether a check was started; {@code false} while one is running
     */
    public static boolean refreshStaffStatusIfNeeded(boolean forceRefresh) {
        return StaffRankChecker.refreshStaffStatusIfNeeded(forceRefresh);
    }

    /** Whether a staff-rank check finished within the last {@code ms} milliseconds. */
    public static boolean staffCheckedWithin(long ms) {
        return StaffRankChecker.checkedWithin(ms);
    }

    /**
     * Feeds a chat line to the staff rank check.
     *
     * @param message the text of a line the server wrote, or {@code null} for any other line
     */
    public static void processMessage(String message) {
        if (playerName.equals(StringUtils.EMPTY)) {
            LocalPlayer player = McUtils.player();
            if (player != null) {
                playerName = player.getName().getString();
            }
        }

        StaffRankChecker.processMessage(message);
    }

    /** Whether a chat line is a reply to {@code /gu rank}. */
    public static boolean isStaffRankReply(String message) {
        return StaffRankChecker.isStaffRankReply(message);
    }

    /**
     * Feeds a chat line to the {@code /gu stats} check.
     *
     * @param message the text of a line the server wrote, or {@code null} for any other line
     * @return {@code true} if the line belongs to the check's own output and must not be shown
     */
    public static boolean processGuildCheckMessage(String message) {
        return GuildChecker.processAndShouldSuppress(message);
    }

    /** What {@link #tryUnlock} did locally. The server's verdict on the key comes later. */
    public enum UnlockAttemptResult {
        MISSING_KEY,
        /** Not the length or characters of a key, so it was not stored. */
        MALFORMED,
        /** Stored; its auth frame is sent now, or on the next connect. */
        STORED_VERIFYING,
    }

    /** Stores a vetsmod key and sends it to the server. The verdict is shown to the player when it
     *  arrives. */
    public static UnlockAttemptResult tryUnlock(String key) {
        return UnlockManager.tryUnlock(key);
    }

    /** Whether {@code key} looks like a vetsmod key, by the test {@link #tryUnlock} applies. */
    public static boolean isUnlockKeyShaped(String key) {
        return UnlockManager.isKeyShaped(key);
    }

    /** Called by {@link org.wynnvets.api.InboundAckRouter InboundAckRouter} on an ok auth ack, on
     *  the socket's thread. */
    public static void onAuthSuccess(String tier) {
        UnlockManager.onAuthSuccess(tier);
    }

    /** Called by {@link org.wynnvets.api.InboundAckRouter InboundAckRouter}, on the socket's
     *  thread, when the key is rejected, or when the server refuses some other frame because the
     *  session is not authenticated. */
    public static void onAuthFailure(String detail) {
        UnlockManager.onAuthFailure(detail);
    }

    /** Whether the stored key has been accepted on this connection. */
    public static boolean isAuthenticatedThisSession() {
        return UnlockManager.isAuthenticatedThisSession();
    }

    /** Whether a key is stored, valid or not. */
    public static boolean hasStoredAuthKey() {
        return UnlockManager.hasStoredKey();
    }

    /** Whether the server rejected the stored key itself, as opposed to failing to check it. */
    public static boolean isStoredKeyRejected() {
        return UnlockManager.keyRejectedByAuthAck();
    }

    /** The authenticated tier ({@code member}, {@code waitlist}, {@code honourary} or
     *  {@code other}), or an empty string while not authenticated. */
    public static String currentAuthTier() {
        return UnlockManager.currentTier();
    }

    public static boolean isAuthTierMember() {
        return UnlockManager.TIER_MEMBER.equals(UnlockManager.currentTier());
    }

    /** Whether the player joined Returners so recently that {@link ReturnersReauth} may still raise
     *  their tier to {@code member}. */
    public static boolean isReturnersReauthDue() {
        return ReturnersReauth.isInProgress()
                && ReturnersReauth.shouldReauth(
                        UnlockManager.hasStoredKey(),
                        V1ApiManager.isInboundConnected(),
                        UnlockManager.currentTier(),
                        UnlockManager.keyRejectedByAuthAck());
    }

    /** Why the last auth attempt failed, in the server's words, or an empty string. It can also be
     *  an "Authentication required" refusal of some other frame. */
    public static String lastAuthFailureReason() {
        return UnlockManager.lastAuthFailureReason();
    }

    /**
     * Registers the player in the server's presence list if they qualify, and does nothing
     * otherwise. It never retracts, because it cannot tell a player who does not qualify from one
     * whose guild is not known yet; {@link #reconcileRegistration} does that, from events that mark
     * a loss.
     */
    public static void sendRegistrationIfReady() {
        LocalPlayer player = McUtils.player();
        if (player == null) return;

        String uuid = player.getUUID().toString();
        String username = player.getName().getString();

        String tier =
                registrationTier(
                        isReturners(), isHonouraryUnlocked(), isGuildless(), isWaitlistUnlocked());
        if (tier == null) {
            return;
        }

        V1ApiManager.sendRegistration(uuid, username, tier);
    }

    /** The tier to register the player under, or {@code null} for none. */
    // Package-private for unit tests. See RegistrationTierTest.
    static String registrationTier(
            boolean returners,
            boolean honouraryUnlocked,
            boolean guildless,
            boolean waitlistUnlocked) {
        if (returners) return "guild";
        if (honouraryUnlocked) return "honourary";
        if (guildless && waitlistUnlocked) return "waitlist";
        return null;
    }

    /** The test {@link #reconcileRegistration} applies to the tier the player qualifies for now and
     *  the one they are registered under, either of them {@code null} for none. */
    // Package-private for unit tests. See RegistrationTierTest.
    static boolean shouldRetract(String tierNow, String cachedTier, boolean definitive) {
        return tierNow == null && cachedTier != null && (definitive || !"guild".equals(cachedTier));
    }

    /**
     * Retracts the player's presence registration if they no longer qualify for any. Client thread.
     *
     * @param definitive whether the caller knows the guild has changed. An unknown guild reads like
     *     a lost one, so without this a {@code guild} registration is kept. A waitlist or honourary
     *     one rests on the auth tier alone and is retracted either way
     * @param reason for the debug log
     */
    public static void reconcileRegistration(boolean definitive, String reason) {
        String cached = V1ApiManager.registeredTier();
        if (cached == null) return;
        String tierNow =
                registrationTier(
                        isReturners(), isHonouraryUnlocked(), isGuildless(), isWaitlistUnlocked());
        if (shouldRetract(tierNow, cached, definitive)) {
            V1ApiManager.sendUnregistration(reason);
        }
    }
}
