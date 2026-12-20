package org.wynnvets.api;

import com.google.gson.JsonObject;
import org.wynnvets.chat.dispatcher.DispatchCoordinator;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;

/**
 * Routes the inbound socket's untyped {@code {"status":...}} acks, by the first rule that fits:
 *
 * <ol>
 *   <li>An ack with a request id ({@code req}) goes to the callback registered under it, or is
 *       dropped when there is none. A chat relay refused because the session has no auth is also
 *       handled as an auth failure.</li>
 *   <li>A staff-action-shaped ack without an id comes from a server that echoes none and goes to
 *       the eldest waiting staff callback, or is dropped. From such a server so does an error ack,
 *       while a staff callback waits and no auth ack is due.</li>
 *   <li>An auth ack, recognised by its {@code tier} key, a pending auth frame or an auth-failure
 *       detail, updates {@link SessionAuthState} and {@link GuildStateManager}.</li>
 *   <li>Any other error is logged, and any other ok ack is dropped.</li>
 * </ol>
 */
final class InboundAckRouter {

    private InboundAckRouter() {}

    /** Routes one inbound frame. Call it only for a frame with no {@code type}: most typed frames
     *  carry {@code status} too and would be misread as acks. */
    static void route(JsonObject json) {
        if (!json.has("status")) return;
        String status = json.get("status").getAsString();
        boolean wasAuthAck = SessionAuthState.expectingAuthAck;

        // Never an auth ack: vetsmod sends no req on auth frames.
        String req = Json.stringOrNull(json, "req");
        if (req != null) {
            V1ApiManager.ackEchoedReq = true;
            PendingAcks.Entry entry = V1ApiManager.pendingAcks.complete(req);
            if (entry == null) {
                VetsLogger.debug("Ack for an unknown or answered request {}: {}", req, json);
                return;
            }
            V1ApiManager.answer(entry, json);
            // A relay refused for its auth says the session's auth is gone, not just that the line
            // failed. A staff-action callback reports its own error.
            if (entry.kind() == PendingAcks.Kind.RELAY && !"ok".equals(status)) {
                String detail = Json.optString(json, "detail", "unknown");
                if (isAuthFailureDetail(detail)) {
                    onAuthFailureAck(detail);
                }
            }
            return;
        }

        // From here the ack carries no id.
        boolean legacy = !V1ApiManager.serverEchoesReq();

        // Staff-action ack shapes: a commit carries `kind` and `triggered`, a check
        // `total_points`, a preflight the status "would_trigger", and a membership check only
        // `target_uuid`. An error ack may belong to another frame, but against a server without ids
        // a waiting staff callback takes it, or a refused command would never answer. The `tier`
        // test keeps auth acks out should they ever gain one of these keys.
        boolean isAuthShaped = json.has("tier");
        boolean staffShaped =
                !isAuthShaped
                        && (json.has("kind")
                                || json.has("triggered")
                                || json.has("total_points")
                                || json.has("target_uuid")
                                || "would_trigger".equals(status));
        if (staffShaped && !legacy) {
            // Every staff-action frame carries a req and an echoing server returns it, so this
            // server does not echo: it was rolled back and its hello has not arrived yet.
            VetsLogger.info("Staff-action ack without a request id: the server does not echo ids");
            V1ApiManager.helloEchoesReq = false;
            V1ApiManager.ackEchoedReq = false;
            legacy = true;
        }
        boolean staffOrphanError =
                legacy
                        && "error".equals(status)
                        && !wasAuthAck
                        && V1ApiManager.pendingAcks.hasStaff();
        if (staffShaped || staffOrphanError) {
            PendingAcks.Entry entry = legacy ? V1ApiManager.pendingAcks.pollEldestStaff() : null;
            if (entry != null) {
                V1ApiManager.answer(entry, json);
                return;
            }
            VetsLogger.debug("Staff-action ack with no callback to answer: {}", json);
            return;
        }

        if ("ok".equals(status) && json.has("tier")) {
            SessionAuthState.expectingAuthAck = false;
            // "other" is UnlockManager's TIER_OTHER.
            String tier = Json.optString(json, "tier", "other");
            if (tier.isBlank()) tier = "other";
            long now = System.currentTimeMillis();
            VetsConfig.setString(VetsConfigKeys.VETS_AUTH_TIER, tier);
            VetsConfig.setLong(VetsConfigKeys.VETS_AUTH_VERIFIED_AT, now);
            boolean wasStaff = SessionAuthState.confirmedStaff;
            SessionAuthState.confirmedStaff =
                    json.has("is_staff")
                            && !json.get("is_staff").isJsonNull()
                            && json.get("is_staff").getAsBoolean();
            if (SessionAuthState.confirmedStaff
                    && json.has("staff_rank")
                    && !json.get("staff_rank").isJsonNull()) {
                SessionAuthState.confirmedStaffRank = json.get("staff_rank").getAsString();
            } else {
                SessionAuthState.confirmedStaffRank = "";
            }
            // A demotion without a world change, which resets this cache itself.
            if (wasStaff && !SessionAuthState.confirmedStaff) {
                DispatchCoordinator.resetStaffChatEligibilityCache();
            }
            // The next scheduled poll may be two minutes away.
            StaffRanksPoller.refreshNow();
            GuildStateManager.onAuthSuccess(tier);
            V1ApiManager.onInboundAuthOk(tier);
            return;
        }
        if (!"ok".equals(status)) {
            String detail = json.has("detail") ? json.get("detail").getAsString() : "unknown";
            if (wasAuthAck || isAuthFailureDetail(detail)) {
                onAuthFailureAck(detail);
            } else {
                VetsLogger.warn("Inbound API error: {}", detail);
            }
        }
    }

    /** Whether an error detail says the key was refused, or that the session holds no auth. */
    private static boolean isAuthFailureDetail(String detail) {
        return detail.startsWith("auth rejected") || detail.startsWith("Authentication required");
    }

    private static void onAuthFailureAck(String detail) {
        SessionAuthState.expectingAuthAck = false;
        boolean wasStaff = SessionAuthState.confirmedStaff;
        SessionAuthState.confirmedStaff = false;
        SessionAuthState.confirmedStaffRank = "";
        if (wasStaff) {
            DispatchCoordinator.resetStaffChatEligibilityCache();
        }
        V1ApiManager.onInboundAuthFailed(detail);
        GuildStateManager.onAuthFailure(detail);
    }
}
