package org.wynnvets.mwe.anni.network;

import com.google.gson.JsonObject;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Routes the anni frames that arrive on the two v1 sockets. Other frame types are left for other
 * listeners.
 *
 * <ul>
 *   <li>{@code anni_state} (outbound socket): a pushed snapshot, stored in
 *       {@link AnniSnapshotCache}. The server sends it only to an authenticated outbound socket,
 *       so never to a player with no key or tier {@code other}.</li>
 *   <li>{@code anni_query_response}, {@code anni_scrollspot_response} and
 *       {@code anni_rsvp_response} (inbound socket): handed to {@link AnniQueryClient},
 *       {@link AnniScrollspotClient} and {@link AnniRsvpClient}.</li>
 *   <li>{@code anni_party_observation_response} (inbound socket): logged only; nothing waits for
 *       it.</li>
 * </ul>
 */
public final class AnniWsHandler {

    private static volatile boolean registered = false;

    private AnniWsHandler() {}

    /** Wires the listeners and a snapshot pull on every inbound (re)connect. Idempotent. Call it
     *  before {@link V1ApiManager#connect()} can run. */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        V1ApiManager.addInboundListener(AnniWsHandler::onInbound);
        V1ApiManager.addOutboundListener(AnniWsHandler::onOutbound);
        // Without this pull the cache would stay as it was before a dropped socket: the server
        // pushes only changes, and only to an authenticated outbound socket, and
        // AnniSnapshotPoller runs only inside the anni window.
        V1ApiManager.addInboundPostConnectListener(AnniQueryClient::query);
        VetsLogger.debug("AnniWsHandler registered");
    }

    private static void onOutbound(JsonObject json) {
        if (json == null || !json.has("type")) {
            return;
        }
        if ("anni_state".equals(json.get("type").getAsString())) {
            handleAnniState(json);
        }
    }

    private static void onInbound(JsonObject json) {
        if (json == null || !json.has("type")) {
            return;
        }
        String type = json.get("type").getAsString();
        if ("anni_query_response".equals(type)) {
            AnniQueryClient.onResponse(json);
        } else if ("anni_scrollspot_response".equals(type)) {
            AnniScrollspotClient.onResponse(json);
        } else if ("anni_rsvp_response".equals(type)) {
            AnniRsvpClient.onResponse(json);
        } else if ("anni_party_observation_response".equals(type)) {
            // PartyRosterListener sends and forgets, so there is no future to resolve.
            String status = json.has("status") ? json.get("status").getAsString() : "?";
            String detail =
                    json.has("detail") && !json.get("detail").isJsonNull()
                            ? json.get("detail").getAsString()
                            : null;
            if ("ok".equals(status)) {
                VetsLogger.debug("anni_party_observation_response: ok");
            } else {
                VetsLogger.debug("anni_party_observation_response: {} — {}", status, detail);
            }
        }
    }

    private static void handleAnniState(JsonObject json) {
        if (!json.has("snapshot") || json.get("snapshot").isJsonNull()) {
            VetsLogger.debug("anni_state with null snapshot — ignoring");
            return;
        }
        JsonObject snapJson = json.getAsJsonObject("snapshot");
        AnniSnapshot snapshot;
        try {
            snapshot = AnniSnapshot.fromJson(snapJson);
        } catch (Exception e) {
            VetsLogger.warn("anni_state parse failed: {}", e.getMessage());
            return;
        }
        AnniSnapshotCache.update(snapshot);
    }
}
