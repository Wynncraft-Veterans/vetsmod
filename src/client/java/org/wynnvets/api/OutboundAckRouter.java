package org.wynnvets.api;

import com.google.gson.JsonObject;
import java.util.concurrent.atomic.AtomicInteger;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;
import org.wynnvets.util.TickDelays;

/**
 * Routes the outbound socket's untyped {@code {"status":...}} frames, all of them replies to the
 * {@code auth} frame {@link V1ApiManager#sendOutboundAuth(String)} sends.
 *
 * <p>Separate from {@link InboundAckRouter} because this ack only says what the server will push to
 * this socket. It must not touch {@link SessionAuthState}, the unlock tier, the staff-chat
 * eligibility cache or anni mode, and a failure here is never shown to the player: the inbound ack
 * has already reported the key's verdict. A transient failure gets one retry, and another only
 * after an ok ack or a {@link #reset()}.</p>
 */
final class OutboundAckRouter {

    /** How long after a transient outbound auth failure the one retry runs. */
    private static final long RETRY_DELAY_MS = 30_000L;

    private static final AtomicInteger generation = new AtomicInteger();

    /** Run on every ok ack: the server replays no presence to a newly authenticated socket, so the
     *  staff overlay is reset and refetched. A field so that a test can stub the fetch. */
    static Runnable onAuthenticated = StaffRanksPoller::onOutboundAuthenticated;

    /** Whether the next error ack answers {@code endOutboundSession}'s empty-key logout. */
    private static volatile boolean loggingOut = false;

    /** Whether the one transient retry has been spent. */
    private static volatile boolean retryUsed = false;

    private OutboundAckRouter() {}

    static void route(JsonObject json) {
        if (!json.has("status")) return;
        String status = Json.stringOrEmpty(json, "status");
        if ("ok".equals(status)) {
            retryUsed = false;
            loggingOut = false;
            String wsTier = Json.stringOrNull(json, "ws_tier");
            V1ApiManager.outboundAuthenticated = wsTier != null && !wsTier.isBlank();
            onAuthenticated.run();
            if (wsTier == null || wsTier.isBlank()) {
                // The inbound ack confirmed a member tier, so dazebot's answer changed since. The
                // server now sends this socket no chat; the next re-auth or reconnect corrects it.
                VetsLogger.info(
                        "Outbound auth ok but tier {} has no chat channel: no relayed chat will"
                                + " arrive until the next re-auth",
                        Json.optString(json, "tier", "other"));
            } else {
                VetsLogger.debug(
                        "Outbound auth ok: tier={} ws_tier={} staff={}",
                        Json.optString(json, "tier", "?"),
                        wsTier,
                        Json.optString(json, "is_staff", "?"));
            }
            return;
        }
        String detail = Json.optString(json, "detail", "unknown");
        V1ApiManager.outboundAuthenticated = false;
        if (loggingOut) {
            loggingOut = false;
            VetsLogger.debug("Outbound session ended: {}", detail);
            return;
        }
        VetsLogger.warn("Outbound auth rejected: {}", detail);
        if (isTransient(detail) && !retryUsed) {
            retryUsed = true;
            int gen = generation();
            TickDelays.runAfter(
                    RETRY_DELAY_MS,
                    "outbound auth retry",
                    fenced(gen, V1ApiManager::sendOutboundAuthIfReady));
        }
    }

    /** Whether an auth failure means temporary-server could not get dazebot's answer, rather than
     *  that the key is bad. The same test as {@code ReturnersReauth.isTransient}, which is
     *  package-private in {@code org.wynnvets.guild}. */
    static boolean isTransient(String detail) {
        return detail != null && detail.startsWith("auth rejected: introspection");
    }

    /** The count of {@link #reset()}s, for {@link #fenced}. */
    static int generation() {
        return generation.get();
    }

    /** Wraps {@code body} so it runs only if no {@link #reset()} came since {@code gen} was read
     *  from {@link #generation()}. */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static Runnable fenced(int gen, Runnable body) {
        return () -> {
            if (gen == generation.get()) {
                body.run();
            } else {
                VetsLogger.debug("OutboundAckRouter: dropped a retry from before a reconnect");
            }
        };
    }

    /** Marks the next error ack as the answer to a deliberate logout, so it is not warned about or
     *  retried. */
    static void expectLogout() {
        loggingOut = true;
    }

    /** Drops any scheduled retry and allows one again. Called when the player joins or leaves
     *  Wynncraft, not when the socket reconnects by itself. */
    static void reset() {
        generation.incrementAndGet();
        retryUsed = false;
        loggingOut = false;
    }

    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static boolean retryUsed() {
        return retryUsed;
    }
}
