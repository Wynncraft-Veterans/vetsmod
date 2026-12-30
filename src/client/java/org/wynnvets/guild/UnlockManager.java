package org.wynnvets.guild;

import com.wynntils.utils.mc.McUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.mode.AnniModeManager;
import org.wynnvets.subsystem.Subsystem;

/**
 * The player's vetsmod key and what the server said about it on this connection.
 *
 * <p>The key is stored in {@link VetsConfig}, and {@link V1ApiManager} sends it each time the
 * inbound socket connects. A tier unlocks features only through an ok auth ack on this connection;
 * nothing but the key is restored from disk.</p>
 *
 * <p>Acks arrive on the socket's thread. They write the volatile fields there and hand everything
 * else to the client thread.</p>
 */
final class UnlockManager {

    // The tiers dazebot can resolve for a key: keep in sync with its lib/staff/verify_keys.py.
    static final String TIER_MEMBER = "member";

    static final String TIER_WAITLIST = "waitlist";
    static final String TIER_HONOURARY = "honourary";
    static final String TIER_OTHER = "other";

    // Loose bounds that only catch paste errors. dazebot issues 43 characters.
    private static final int MIN_KEY_LENGTH = 32;
    private static final int MAX_KEY_LENGTH = 200;

    // ── Transient session state ────────────────────────────────────────

    /** The tier of the latest ok auth ack. An auth failure, a newly stored key and a disconnect
     *  empty it; the last two also clear the three fields below. */
    private static volatile String currentTier = "";

    private static volatile boolean authVerifiedThisSession = false;

    /** The detail of the last auth failure, as the server sent it. It can also be an
     *  "Authentication required" refusal of some other frame. */
    private static volatile String lastAuthFailureReason = "";

    /** Whether that failure was a verdict on the key ({@code auth rejected: <reason>}). */
    private static volatile boolean keyRejectedByAuthAck = false;

    /** Whether the user ran {@code /unlock} and has not seen its result, which is then shown
     *  whatever {@link VetsConfigKeys#PRINT_SUCCESSFUL_AUTH} says. It survives a disconnect: a key
     *  typed off Wynncraft is first sent at the next Wynncraft join. */
    private static volatile boolean pendingUnlockNotify = false;

    /** Whether the ack now awaited answers a quiet {@link #reauth(boolean)}. */
    private static volatile boolean quietReauth = false;

    private UnlockManager() {}

    // ── Queries ────────────────────────────────────────────────────────

    static boolean hasStoredKey() {
        String key = VetsConfig.getString(VetsConfigKeys.VETS_AUTH_KEY);
        return key != null && !key.isEmpty();
    }

    static String currentTier() {
        return currentTier;
    }

    static boolean isAuthenticatedThisSession() {
        return authVerifiedThisSession;
    }

    static String lastAuthFailureReason() {
        return lastAuthFailureReason;
    }

    static boolean keyRejectedByAuthAck() {
        return keyRejectedByAuthAck;
    }

    static boolean isWaitlistUnlocked() {
        return authVerifiedThisSession && TIER_WAITLIST.equals(currentTier);
    }

    static boolean isHonouraryUnlocked() {
        return authVerifiedThisSession && TIER_HONOURARY.equals(currentTier);
    }

    // ── Lifecycle ──────────────────────────────────────────────────────

    static void loadPersistedState() {
        currentTier = "";
        authVerifiedThisSession = false;
        lastAuthFailureReason = "";
        keyRejectedByAuthAck = false;
    }

    /** Forgets the session on disconnect, but not the key or {@link #pendingUnlockNotify}. */
    static void reset() {
        currentTier = "";
        authVerifiedThisSession = false;
        lastAuthFailureReason = "";
        keyRejectedByAuthAck = false;
        quietReauth = false;
    }

    // ── Unlock command ────────────────────────────────────────────────

    /** Whether {@code key} has the length and the URL-safe base64 characters of a key. */
    static boolean isKeyShaped(String key) {
        if (key.length() < MIN_KEY_LENGTH || key.length() > MAX_KEY_LENGTH) {
            return false;
        }
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            boolean ok =
                    (c >= 'a' && c <= 'z')
                            || (c >= 'A' && c <= 'Z')
                            || (c >= '0' && c <= '9')
                            || c == '_'
                            || c == '-';
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** See {@link GuildStateManager#tryUnlock}. A string that is not {@linkplain #isKeyShaped
     *  shaped} like a key is not stored, so a typo does not replace a good key. */
    static GuildStateManager.UnlockAttemptResult tryUnlock(String key) {
        if (key == null || key.isEmpty()) {
            return GuildStateManager.UnlockAttemptResult.MISSING_KEY;
        }
        if (!isKeyShaped(key)) {
            return GuildStateManager.UnlockAttemptResult.MALFORMED;
        }

        VetsConfig.setString(VetsConfigKeys.VETS_AUTH_KEY, key);
        currentTier = "";
        authVerifiedThisSession = false;
        lastAuthFailureReason = "";
        keyRejectedByAuthAck = false;
        pendingUnlockNotify = true;
        quietReauth = false;

        V1ApiManager.sendAuth(key);
        VetsLogger.debug(
                "Auth key stored ({}…), auth frame dispatched",
                key.length() >= 6 ? key.substring(0, 6) : key);

        return GuildStateManager.UnlockAttemptResult.STORED_VERIFYING;
    }

    /**
     * Re-sends the stored key, if there is one and the inbound socket is up.
     *
     * @param quiet keeps a {@linkplain ReturnersReauth#isTransient transient} failure out of chat;
     *     a verdict on the key is shown either way
     */
    static void reauth(boolean quiet) {
        String key = VetsConfig.getString(VetsConfigKeys.VETS_AUTH_KEY);
        if (key == null || key.isEmpty() || !V1ApiManager.isInboundConnected()) {
            return;
        }
        // Never quiet while an /unlock result is pending: this frame's quiet flag would
        // otherwise also cover that one's ack.
        quietReauth = quiet && !pendingUnlockNotify;
        V1ApiManager.sendAuth(key);
    }

    // ── Auth acks ──────────────────────────────────────────────────────

    static void onAuthSuccess(String tier) {
        currentTier = tier == null ? TIER_OTHER : tier;
        authVerifiedThisSession = true;
        lastAuthFailureReason = "";
        keyRejectedByAuthAck = false;
        quietReauth = false;
        VetsLogger.info("Auth verified by server: tier={}", currentTier);
        McUtils.mc().execute(() -> Subsystem.CORE.run(() -> showAuthSuccess()));
    }

    /** The client-thread half of {@link #onAuthSuccess}. An ack that lands before there is a player
     *  shows nothing and leaves {@link #pendingUnlockNotify} for the next one. */
    private static void showAuthSuccess() {
        boolean configWantsPrint = VetsConfig.get(VetsConfigKeys.PRINT_SUCCESSFUL_AUTH);
        LocalPlayer player = McUtils.player();
        if (player != null && (pendingUnlockNotify || configWantsPrint)) {
            boolean answersUnlock = pendingUnlockNotify;
            pendingUnlockNotify = false;
            Component msg =
                    Component.literal("Authentication verified - tier: " + currentTier)
                            .withStyle(ChatFormatting.GREEN);
            if (answersUnlock || McUtils.screen() != null) {
                // Wynncraft redraws the action bar with health and mana at once, so the answer to
                // /unlock would be gone before it can be read. An open screen, such as class
                // selection at login, hides the action bar but not chat.
                ChatUtils.sendLocalMessage(msg);
            } else {
                player.sendOverlayMessage(msg);
            }
            // Off until the next failure, so that a reconnect does not print it again.
            if (configWantsPrint) {
                VetsConfig.set(VetsConfigKeys.PRINT_SUCCESSFUL_AUTH, false);
            }
        }

        GuildStateManager.sendRegistrationIfReady();
        // The new tier may no longer support a waitlist or honourary registration.
        GuildStateManager.reconcileRegistration(false, "auth");
        AnniModeManager.applyStartupDefaultIfNeeded();
    }

    /** Handles an auth failure: the server ends the session on one, so the tier goes whatever the
     *  cause. A {@linkplain ReturnersReauth#isTransient transient} failure of a quiet
     *  {@link #reauth} is only logged, and does not count as a rejected key, so that
     *  {@link ReturnersReauth}'s retry still runs. */
    static void onAuthFailure(String detail) {
        boolean quiet = quietReauth && ReturnersReauth.isTransient(detail);
        quietReauth = false;
        currentTier = "";
        authVerifiedThisSession = false;
        // Queued only after the tier is cleared, which it reads.
        McUtils.mc()
                .execute(
                        () ->
                                Subsystem.CORE.run(
                                        () ->
                                                GuildStateManager.reconcileRegistration(
                                                        false, "auth")));
        lastAuthFailureReason = detail == null ? "unknown" : detail;
        keyRejectedByAuthAck = !quiet && detail != null && detail.startsWith("auth rejected");
        // The line below answers /unlock. A quiet failure never had one to answer: see reauth().
        pendingUnlockNotify = false;
        VetsLogger.warn("Auth rejected by server: {}", lastAuthFailureReason);
        if (quiet) {
            VetsLogger.warn("Returners re-auth failed transiently; its retry will try again");
            return;
        }

        // So that the recovery is announced too.
        VetsConfig.set(VetsConfigKeys.PRINT_SUCCESSFUL_AUTH, true);

        String reason = lastAuthFailureReason;
        McUtils.mc()
                .execute(
                        () ->
                                ChatUtils.sendLocalMessage(
                                        Component.literal(
                                                        "Authentication failed: "
                                                                + reason
                                                                + ". Try `~vetsmod` in"
                                                                + " #bot-commands at"
                                                                + " https://wynnvets.org/discord"
                                                                + " to issue a new key?")
                                                .withStyle(ChatFormatting.RED)));
    }
}
