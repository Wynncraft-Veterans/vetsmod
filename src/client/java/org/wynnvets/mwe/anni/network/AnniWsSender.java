package org.wynnvets.mwe.anni.network;

import com.google.gson.JsonObject;
import java.util.List;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.logging.VetsLogger;

/**
 * Sends the anni frames on the v1 inbound socket: {@code anni_query}, {@code anni_scrollspot_set},
 * {@code anni_rsvp} and {@code anni_party_observation}. The replies come back as typed inbound
 * frames, which {@link AnniWsHandler} routes.
 *
 * <p>Each method returns whether the socket was up and took the frame
 * ({@link V1ApiManager#sendInboundIfConnected(JsonObject)}), which does not confirm delivery. No
 * frame names the player: temporary-server uses the UUID of the authenticated session, so a client
 * can't act as someone else, and an unauthenticated one gets an error back.</p>
 */
public final class AnniWsSender {

    private AnniWsSender() {}

    /** Sends an {@code anni_query}: "give me my own snapshot". Use
     *  {@link AnniQueryClient#query()}, which pairs the reply. */
    public static boolean sendAnniQuery() {
        JsonObject payload = new JsonObject();
        payload.addProperty("type", "anni_query");
        if (!V1ApiManager.sendInboundIfConnected(payload)) {
            VetsLogger.debug("sendAnniQuery: inbound not connected");
            return false;
        }
        VetsLogger.debug("Sent anni_query");
        return true;
    }

    /**
     * Sends an {@code anni_scrollspot_set}: pins or, with any coordinate null, clears the scroll
     * spot of the player's party. vets-anni accepts it only from the party's host. Use
     * {@link AnniScrollspotClient}, which pairs the reply.
     */
    public static boolean sendAnniScrollspotSet(Integer x, Integer y, Integer z) {
        JsonObject payload = new JsonObject();
        payload.addProperty("type", "anni_scrollspot_set");
        boolean clear = x == null || y == null || z == null;
        if (clear) {
            payload.add("scroll_spot", com.google.gson.JsonNull.INSTANCE);
        } else {
            JsonObject spot = new JsonObject();
            spot.addProperty("x", x);
            spot.addProperty("y", y);
            spot.addProperty("z", z);
            payload.add("scroll_spot", spot);
        }
        if (!V1ApiManager.sendInboundIfConnected(payload)) {
            VetsLogger.debug("sendAnniScrollspotSet: inbound not connected");
            return false;
        }
        if (clear) {
            VetsLogger.debug("Sent anni_scrollspot_set: clear");
        } else {
            VetsLogger.debug("Sent anni_scrollspot_set: {} {} {}", x, y, z);
        }
        return true;
    }

    /**
     * Sends an {@code anni_rsvp} for the next anni. vets-anni runs the code a Discord
     * {@code \rsvp} runs, the public confirmation line included. Use {@link AnniRsvpClient}, which
     * pairs the reply.
     *
     * @param notice {@code "hard"}, {@code "soft"}, or {@code "revoke"}
     */
    public static boolean sendAnniRsvp(String notice) {
        JsonObject payload = new JsonObject();
        payload.addProperty("type", "anni_rsvp");
        payload.addProperty("notice", notice);
        if (!V1ApiManager.sendInboundIfConnected(payload)) {
            VetsLogger.debug("sendAnniRsvp: inbound not connected");
            return false;
        }
        VetsLogger.debug("Sent anni_rsvp: {}", notice);
        return true;
    }

    /**
     * Sends an {@code anni_party_observation}: the player's current Wynncraft party. The caller has
     * already checked that an organiser is in it and that the anni is near
     * ({@link org.wynnvets.listeners.PartyRosterListener PartyRosterListener}). Nothing waits for
     * the reply.
     *
     * <p>Names rather than UUIDs, because Wynncraft shows party members by username only;
     * vets-anni resolves them.</p>
     *
     * @param memberUsernames every party member, the leader and the local player included
     * @param leaderUsername  the party leader, or {@code ""} if not in a party, which the server
     *                        ignores
     * @param world           the Wynncraft world name (e.g. {@code WC1})
     */
    public static boolean sendAnniPartyObservation(
            List<String> memberUsernames, String leaderUsername, String world) {
        JsonObject payload = new JsonObject();
        payload.addProperty("type", "anni_party_observation");
        com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
        if (memberUsernames != null) {
            for (String name : memberUsernames) {
                if (name != null && !name.isEmpty()) {
                    arr.add(name);
                }
            }
        }
        payload.add("party_member_usernames", arr);
        payload.addProperty("leader_username", leaderUsername != null ? leaderUsername : "");
        payload.addProperty("world", world != null ? world : "");
        if (!V1ApiManager.sendInboundIfConnected(payload)) {
            VetsLogger.debug("sendAnniPartyObservation: inbound not connected");
            return false;
        }
        VetsLogger.debug(
                "Sent anni_party_observation: leader={}, members={}, world={}",
                leaderUsername,
                arr.size(),
                world);
        return true;
    }
}
