package org.wynnvets.api;

import com.google.gson.JsonObject;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import org.wynnvets.Vetsmod;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;

/**
 * Owns the two v1 WebSocket connections and every frame vetsmod sends on them.
 *
 * <p>Inbound carries the frames vetsmod sends and the server's replies to them. Outbound carries
 * what the server pushes: relayed chat, the {@code server_info} hello, and the frames only an
 * authenticated socket gets ({@code staff_online} / {@code staff_offline}, {@code anni_state} and
 * {@code warning}).</p>
 *
 * <p>The sockets authenticate separately. The outbound one sends the key only after the inbound
 * ack confirms a member tier, and only to a server that gives every member tier every chat type
 * ({@link #sendOutboundAuthIfReady()}). {@code vetsmod_networking.md} §1 says why, and covers
 * request ids and what a lost reply means.</p>
 *
 * <p>The send methods are safe from any thread. Listeners and callbacks normally run off the render
 * thread.</p>
 */
public final class V1ApiManager {

    private static final String INBOUND_BASE = "wss://api.wynnvets.org/v1/inbound";
    private static final URI OUTBOUND_URI = URI.create("wss://api.wynnvets.org/v1/outbound");

    // Package-private for unit tests. See V1ApiManagerFramesTest and
    // V1ApiManagerOutboundAuthTest.
    static volatile WsClient inboundClient;
    static volatile WsClient outboundClient;

    /** Whether the current outbound socket's {@code server_info} carried {@code chat_tiers:
     *  "all"}: every member tier gets every chat type. */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static volatile boolean outboundAuthOffered = false;

    /** Whether the latest auth ack on the current inbound socket confirmed a member tier. Each
     *  inbound (re)connect clears it, so after a server restart the outbound socket waits for the
     *  fresh ack. */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static volatile boolean inboundMemberTier = false;

    /** Whether the outbound socket holds an authenticated session with a chat channel, as
     *  {@link OutboundAckRouter} recorded it, so that {@link #endOutboundSession()} logs out only
     *  a session that exists. */
    static volatile boolean outboundAuthenticated = false;

    /** Whether the server knows the {@code unregister} frame ({@code server_info}'s
     *  {@code unregister: true}). */
    // Package-private for unit tests. See V1ApiManagerFramesTest.
    static volatile boolean serverSupportsUnregister = false;

    /** The register frame re-sent on every inbound (re)connect, or {@code null} when the player is
     *  not registered. */
    private static volatile JsonObject pendingRegistration;

    private static final CopyOnWriteArrayList<Consumer<JsonObject>> outboundListeners =
            new CopyOnWriteArrayList<>();

    /** See {@link #addInboundListener}. */
    private static final CopyOnWriteArrayList<Consumer<JsonObject>> inboundListeners =
            new CopyOnWriteArrayList<>();

    /** See {@link #addInboundPostConnectListener}. */
    private static final CopyOnWriteArrayList<Runnable> inboundPostConnectListeners =
            new CopyOnWriteArrayList<>();

    /** The callbacks waiting for an ack: every staff action's, and a chat relay's against a server
     *  that echoes request ids. A callback leaves this map when its ack arrives
     *  ({@link InboundAckRouter}), its socket dies ({@link #onInboundSocketLost}), its deadline
     *  passes ({@link #expire}) or {@link #disconnect()} runs, and whichever removes it answers
     *  it. */
    // Package-private for InboundAckRouter, which answers it.
    static final PendingAcks pendingAcks = new PendingAcks();

    /** Whether {@code server_info} advertised {@code req_echo}: the server echoes a frame's
     *  {@code req} in its reply. {@link InboundAckRouter} also clears it when an id-less
     *  staff-action ack proves otherwise (the server was rolled back and its hello has not
     *  arrived yet). */
    static volatile boolean helloEchoesReq = false;

    /** Whether an ack on the current inbound socket has carried a {@code req}, which proves the
     *  server echoes ids even if its hello was missed. */
    static volatile boolean ackEchoedReq = false;

    /** Held while a callback is registered and its frame handed to the socket, so that callbacks
     *  are registered in the order their frames go out. Pairing acks eldest first, against a
     *  server that echoes no ids, relies on it. */
    private static final Object SEND_LOCK = new Object();

    /** Runs each pending ack's deadline ({@link #expire}). Lives as long as the game. */
    private static final ScheduledExecutorService ACK_DEADLINES =
            Executors.newSingleThreadScheduledExecutor(
                    r -> {
                        Thread t = new Thread(r, "VetsMod-AckDeadline");
                        t.setDaemon(true);
                        return t;
                    });

    private V1ApiManager() {}

    private static String getModVersion() {
        return FabricLoader.getInstance()
                .getModContainer(Vetsmod.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    /** Opens both connections, unless they are open already. Called only on a Wynncraft join, by
     *  {@link org.wynnvets.listeners.ServerConnectionListener ServerConnectionListener}. */
    public static void connect() {
        if (inboundClient != null) return;
        outboundAuthOffered = false;
        serverSupportsUnregister = false;
        inboundMemberTier = false;
        outboundAuthenticated = false;
        helloEchoesReq = false;
        ackEchoedReq = false;
        OutboundAckRouter.reset();

        URI inboundUri = URI.create(INBOUND_BASE + "?version=" + getModVersion());
        // Built into a local, which the on-connect callback below uses, so a disconnect() that
        // nulls the field while the callback runs cannot make it dereference null.
        WsClient inbound =
                new WsClient(
                        inboundUri,
                        "inbound",
                        json -> {
                            // `type` is tested first: most typed replies carry `status` too, which
                            // is otherwise what marks an ack.
                            if (json.has("type")) {
                                for (Consumer<JsonObject> listener : inboundListeners) {
                                    try {
                                        listener.accept(json);
                                    } catch (Exception e) {
                                        VetsLogger.warn(
                                                "Inbound listener error: {}", e.getMessage());
                                    }
                                }
                                return;
                            }

                            InboundAckRouter.route(json);
                        });

        inbound.setOnConnectCallback(
                () -> {
                    // A reconnect is a new server session, possibly on another server version, so
                    // neither the last ack's tier nor its request-id echo still holds.
                    inboundMemberTier = false;
                    ackEchoedReq = false;
                    String storedKey = VetsConfig.getString(VetsConfigKeys.VETS_AUTH_KEY);
                    if (storedKey != null && !storedKey.isEmpty()) {
                        SessionAuthState.expectingAuthAck = true;
                        JsonObject auth = V1Frames.auth(storedKey);
                        inbound.send(auth);
                        VetsLogger.debug("Re-sent auth frame on inbound (re)connect");
                    }
                    JsonObject reg = pendingRegistration;
                    if (reg != null) {
                        inbound.send(reg);
                        VetsLogger.debug("Re-sent pending registration on inbound reconnect");
                    }
                    // After auth: the server handles one socket's frames in the order they were
                    // sent, so a frame a listener sends here is handled as authenticated.
                    for (Runnable listener : inboundPostConnectListeners) {
                        try {
                            listener.run();
                        } catch (Exception e) {
                            VetsLogger.warn(
                                    "Inbound post-connect listener error: {}", e.getMessage());
                        }
                    }
                });

        inbound.setOnLostCallback(V1ApiManager::onInboundSocketLost);

        WsClient outbound =
                new WsClient(OUTBOUND_URI, "outbound", V1ApiManager::handleOutboundFrame);
        // The hello usually arrives before the socket is installed, when the send it triggers finds
        // no socket, so try again once it is installed.
        outbound.setOnConnectCallback(V1ApiManager::sendOutboundAuthIfReady);
        outbound.setOnLostCallback(V1ApiManager::onOutboundSocketLost);
        outboundClient = outbound;

        inboundClient = inbound;
        inbound.connect();
        outboundClient.connect();
        VetsLogger.debug("V1 API connections initiated");
    }

    /** Closes both connections until the next {@link #connect()}, clears the confirmed-staff state
     *  and answers every callback still waiting. */
    public static void disconnect() {
        outboundAuthOffered = false;
        serverSupportsUnregister = false;
        inboundMemberTier = false;
        outboundAuthenticated = false;
        helloEchoesReq = false;
        ackEchoedReq = false;
        OutboundAckRouter.reset();
        StaffRanksPoller.clearLiveOverlay();
        WsClient inbound = inboundClient;
        if (inbound != null) {
            inboundClient = null;
            inbound.close();
        }
        if (outboundClient != null) {
            outboundClient.close();
            outboundClient = null;
        }
        SessionAuthState.confirmedStaff = false;
        SessionAuthState.confirmedStaffRank = "";
        // A relay's line was already echoed and may have been delivered, so it gets the
        // outcome-unknown ack, which its callback keeps quiet about.
        for (PendingAcks.Entry entry : pendingAcks.drainAll()) {
            answer(entry, entry.kind() == PendingAcks.Kind.RELAY ? lostAck() : drainError());
        }
        VetsLogger.debug("V1 API connections closed");
    }

    /** Whether the server echoes request ids. While it does not, {@link InboundAckRouter} pairs
     *  staff-action acks with callbacks eldest first. */
    static boolean serverEchoesReq() {
        return helloEchoesReq || ackEchoedReq;
    }

    /**
     * Called by the inbound {@link WsClient} when the socket of {@code generation} closed, failed
     * or was replaced. No ack to a frame sent on it can arrive on another socket, so every
     * callback waiting on it, or on an older one, is answered with {@link #lostAck()}.
     * {@link #helloEchoesReq} stays: the next outbound hello rewrites it.
     */
    // Package-private for unit tests. See V1ApiManagerFramesTest.
    static void onInboundSocketLost(long generation) {
        ackEchoedReq = false;
        SessionAuthState.expectingAuthAck = false;
        List<PendingAcks.Entry> lost = pendingAcks.failGeneration(generation);
        if (!lost.isEmpty()) {
            VetsLogger.debug(
                    "Inbound socket {} lost with {} ack(s) unanswered", generation, lost.size());
        }
        for (PendingAcks.Entry entry : lost) {
            answer(entry, lostAck());
        }
    }

    /**
     * Answers the callback registered under {@code req} with {@link #timeoutAck()} if it is still
     * waiting; an ack that arrives later is dropped. Applies to a callback registered while
     * {@link #serverEchoesReq()} held, or when it holds now. Without ids the callback is left
     * waiting, since its late ack would be paired with the next caller's callback.
     */
    // Package-private for unit tests. See V1ApiManagerFramesTest.
    static void expire(String req) {
        answer(pendingAcks.expire(req, serverEchoesReq()), timeoutAck());
    }

    /** Answers {@code entry}'s callback with {@code ack}. Call it only with an entry just removed
     *  from {@link #pendingAcks}, so that each callback is answered once; a {@code null} entry,
     *  which another path took first, is ignored. */
    static void answer(PendingAcks.Entry entry, JsonObject ack) {
        if (entry == null) {
            return;
        }
        try {
            entry.callback().accept(ack);
        } catch (Exception e) {
            VetsLogger.warn("Staff-action callback error: {}", e.getMessage());
        }
    }

    /**
     * Handles one frame from the outbound socket. An untyped {@code {"status":...}} frame is the
     * reply to this socket's own {@code auth}; {@code server_info} and the staff presence frames
     * are handled here; everything else fans out to the outbound listeners.
     */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static void handleOutboundFrame(JsonObject json) {
        if (!json.has("type") && json.has("status")) {
            OutboundAckRouter.route(json);
            return;
        }
        if (json.has("type")) {
            String frameType = json.get("type").getAsString();
            if ("server_info".equals(frameType)) {
                boolean unauthEnabled =
                        json.has("unauth_enabled") && json.get("unauth_enabled").getAsBoolean();
                org.wynnvets.guild.SessionAuthWarning.onServerInfo(unauthEnabled);
                helloEchoesReq = Json.isTrue(json, "req_echo");
                outboundAuthOffered = offersAllChatTiers(json);
                serverSupportsUnregister = offersUnregister(json);
                sendOutboundAuthIfReady();
                return;
            }
            if ("staff_online".equals(frameType) || "staff_offline".equals(frameType)) {
                handleStaffPresenceFrame(frameType, json);
                return;
            }
        }
        for (Consumer<JsonObject> listener : outboundListeners) {
            try {
                listener.accept(json);
            } catch (Exception e) {
                VetsLogger.warn("Outbound listener error: {}", e.getMessage());
            }
        }
    }

    /** Whether a {@code server_info} hello says every member tier gets every chat type. A server
     *  without the key filters chat per tier. */
    private static boolean offersAllChatTiers(JsonObject serverInfo) {
        return "all".equals(Json.stringOrNull(serverInfo, "chat_tiers"));
    }

    /**
     * Called by the outbound {@link WsClient} when its socket is lost: the session and the hello's
     * {@code chat_tiers} offer die with it. The request-id and unregister capabilities stay, since
     * they gate the inbound socket, which an outbound-only drop says nothing about.
     */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static void onOutboundSocketLost(long generation) {
        outboundAuthOffered = false;
        outboundAuthenticated = false;
    }

    /** Whether a {@code server_info} hello says the server knows the {@code unregister} frame. */
    private static boolean offersUnregister(JsonObject serverInfo) {
        return Json.isTrue(serverInfo, "unregister");
    }

    /** Whether an auth ack's {@code tier} is one the server gives a chat channel, so not
     *  {@code other}. */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static boolean isMemberTier(String tier) {
        return "member".equals(tier) || "waitlist".equals(tier) || "honourary".equals(tier);
    }

    /**
     * Called by {@link InboundAckRouter} on every ok inbound auth ack. A member tier authenticates
     * the outbound socket too; any other tier ends a session made under an earlier one.
     */
    static void onInboundAuthOk(String tier) {
        inboundMemberTier = isMemberTier(tier);
        if (inboundMemberTier) {
            sendOutboundAuthIfReady();
        } else {
            endOutboundSession();
        }
    }

    /**
     * Called by {@link InboundAckRouter} on an inbound auth failure. A verdict on the key ends the
     * outbound session too; a transient one (temporary-server could not reach dazebot) leaves it,
     * since it says nothing about the key.
     */
    static void onInboundAuthFailed(String detail) {
        inboundMemberTier = false;
        if (!OutboundAckRouter.isTransient(detail)) {
            endOutboundSession();
        }
    }

    /**
     * Logs the outbound socket out, if it is authenticated, by sending an {@code auth} frame with
     * an empty key: temporary-server refuses it and treats it as a logout (protocol §1.8). The
     * socket then gets the unauthenticated feed and no longer counts as a staff session.
     */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static void endOutboundSession() {
        if (!outboundAuthenticated) {
            return;
        }
        WsClient client = outboundClient;
        if (client == null || !client.isConnected()) {
            return;
        }
        outboundAuthenticated = false;
        OutboundAckRouter.expectLogout();
        client.send(V1Frames.auth(""));
        VetsLogger.debug("Logged the outbound socket out: no member tier confirmed");
    }

    /** Sends the stored key on the outbound socket if {@link #sendOutboundAuth(String)}'s
     *  conditions hold. Call it whenever one of them may have become true. */
    static void sendOutboundAuthIfReady() {
        if (!outboundAuthOffered || !inboundMemberTier) {
            return;
        }
        sendOutboundAuth(VetsConfig.getString(VetsConfigKeys.VETS_AUTH_KEY));
    }

    /**
     * Sends an {@code auth} frame on the outbound socket if the server offers every tier every chat
     * type, the inbound ack confirmed a member tier, there is a key and the socket is up. Unlike
     * {@link #sendAuth(String)} it leaves {@code expectingAuthAck} alone: that flag is about the
     * inbound socket, and this reply goes to {@link OutboundAckRouter}.
     */
    // Package-private for unit tests. See V1ApiManagerOutboundAuthTest.
    static void sendOutboundAuth(String key) {
        if (!outboundAuthOffered || !inboundMemberTier || key == null || key.isEmpty()) {
            return;
        }
        WsClient client = outboundClient;
        if (client == null || !client.isConnected()) {
            return;
        }
        client.send(V1Frames.auth(key));
        VetsLogger.debug("Sent auth frame on outbound");
    }

    /**
     * Registers this client in the server's presence list, now if the inbound socket is up and
     * again on every reconnect until {@link #clearRegistration()} or
     * {@link #sendUnregistration(String)}.
     *
     * @param uuid the player's Minecraft UUID, with dashes
     * @param tier one of {@code guild}, {@code waitlist}, {@code honourary}
     */
    public static void sendRegistration(String uuid, String username, String tier) {
        JsonObject payload = V1Frames.register(uuid, username, tier);
        pendingRegistration = payload;

        WsClient client = connectedInbound();
        if (client != null) {
            client.send(payload);
            VetsLogger.debug(
                    "Sent registration: {} ({}…, tier={})",
                    username,
                    uuid.length() >= 8 ? uuid.substring(0, 8) : uuid,
                    tier);
        }
    }

    /** Forgets the registration without sending anything, for a disconnect: the server drops the
     *  entry itself when the socket closes. */
    public static void clearRegistration() {
        pendingRegistration = null;
    }

    /** The tier this client is registered under ({@code guild}, {@code waitlist} or
     *  {@code honourary}), or {@code null} when it is not registered. */
    public static String registeredTier() {
        JsonObject reg = pendingRegistration;
        return reg == null ? null : tierOf(reg);
    }

    private static String tierOf(JsonObject registration) {
        com.google.gson.JsonElement tier = registration.get("tier");
        return tier != null && tier.isJsonPrimitive() ? tier.getAsString() : null;
    }

    /**
     * Retracts this client's presence registration, for a player who is no longer eligible. The
     * registration is always forgotten, so that no reconnect repeats it.
     *
     * <p>A server that does not know the {@code unregister} frame answers it with a
     * {@code Missing required fields} error that has no {@code req}, which could be taken for
     * another frame's reply, so it is sent none. Without the frame, the server's entry goes when
     * the socket closes.</p>
     *
     * @param reason why, for the debug log only
     */
    public static void sendUnregistration(String reason) {
        JsonObject cached = pendingRegistration;
        if (cached == null) {
            return;
        }
        pendingRegistration = null;
        boolean sent = false;
        WsClient client = connectedInbound();
        if (client != null && serverSupportsUnregister) {
            client.send(V1Frames.unregister());
            sent = true;
        }
        VetsLogger.debug(
                "Retracted presence registration (tier={}, reason={}, sent={})",
                tierOf(cached),
                reason,
                sent);
    }

    /**
     * Authenticates the inbound socket with the user's key. {@link InboundAckRouter} handles the
     * reply, which ends in
     * {@link org.wynnvets.guild.GuildStateManager#onAuthSuccess(String)
     * GuildStateManager#onAuthSuccess(String)} or
     * {@link org.wynnvets.guild.GuildStateManager#onAuthFailure(String)
     * GuildStateManager#onAuthFailure(String)}. Nothing is sent while the socket is down: the
     * stored key goes out on the next connect.
     *
     * @param key the key issued by dazebot's {@code /vetsmod}
     */
    public static void sendAuth(String key) {
        if (key == null || key.isEmpty()) {
            return;
        }
        WsClient client = connectedInbound();
        if (client == null) {
            VetsLogger.debug("sendAuth: inbound not connected; key will be sent on reconnect");
            return;
        }
        SessionAuthState.expectingAuthAck = true;
        JsonObject payload = V1Frames.auth(key);
        client.send(payload);
        VetsLogger.debug("Sent auth frame ({}…)", key.length() >= 6 ? key.substring(0, 6) : key);
    }

    /**
     * Tells the server whether this player is in a Wynncraft world queue.
     *
     * @param world the target world (e.g. {@code NA30}), or empty
     */
    public static void sendQueueStatus(boolean queued, String world) {
        WsClient client = connectedInbound();
        if (client == null) {
            return;
        }
        JsonObject payload = V1Frames.queueStatus(queued, world);
        client.send(payload);
        VetsLogger.debug("Sent queue_status: queued={}, world={}", queued, world);
    }

    /**
     * Sends a chat line to the server. Dropped, with a debug line, while the inbound socket is
     * down; a caller that echoes the line must check {@link #isInboundConnected()} first.
     *
     * @param type one of {@code guild}, {@code queue}, {@code waitlist}, {@code honourary}
     * @param rank the sender's guild rank. temporary-server rejects a {@code guild} or
     *     {@code queue} frame without a Wynncraft guild rank; the other two types may leave it
     *     empty
     * @param username the sender's real username, except that a {@code guild} line whose hover
     *     text was missing carries the name shown in chat, which may be a nickname
     */
    public static void sendInbound(String type, String rank, String username, String message) {
        WsClient client = connectedInbound();
        if (client == null) {
            VetsLogger.debug("Inbound WebSocket not connected, dropping message");
            return;
        }

        JsonObject payload = V1Frames.inbound(type, rank, username, message);

        client.send(payload);
    }

    /**
     * Sends a chat line typed by this player ({@code waitlist}, {@code queue} or
     * {@code honourary}) and reports its fate to {@code onAck}: the server's ack, or an error ack
     * made here when the socket is down, the socket is lost or no reply comes within 15 s.
     *
     * <p>A server that does not echo request ids would broadcast the {@code req} key to every
     * client, so it gets a frame without one, and {@code onAck} then hears only a frame that could
     * not be written.</p>
     */
    public static void sendInbound(
            String type, String rank, String username, String message, Consumer<JsonObject> onAck) {
        WsClient client = connectedInbound();
        if (client == null) {
            VetsLogger.debug("Inbound WebSocket not connected, dropping message");
            answerQuietly(onAck, notConnectedError());
            return;
        }
        JsonObject payload = V1Frames.inbound(type, rank, username, message);
        if (serverEchoesReq()) {
            sendTracked(client, payload, onAck, PendingAcks.Kind.RELAY);
            return;
        }
        client.sendAsync(payload)
                .thenAccept(
                        written -> {
                            if (!written) {
                                answerQuietly(onAck, drainError());
                            }
                        });
    }

    /**
     * Reports a guild rank change seen in chat. The server removes the duplicates that other
     * clients report and sends the alert on (temporary-server's {@code v1_protocol.md} §1.9).
     *
     * @param actor the player who set the rank
     * @param target the player whose rank changed
     * @param fromRank the previous rank, as Wynncraft names it ({@code Recruit} to {@code Owner})
     * @param classification one of {@code ban}, {@code kick}, {@code mote}
     */
    public static void sendRankChange(
            String actor, String target, String fromRank, String toRank, String classification) {
        WsClient client = connectedInbound();
        if (client == null) {
            VetsLogger.debug("Inbound WebSocket not connected, dropping rank_change");
            return;
        }
        JsonObject payload = V1Frames.rankChange(actor, target, fromRank, toRank, classification);
        client.send(payload);
        VetsLogger.debug(
                "Sent rank_change: {} set {} {} -> {} ({})",
                actor,
                target,
                fromRank,
                toRank,
                classification);
    }

    /** Sends the tab list's guild entries, so that the server also knows of online members who
     *  don't run vetsmod. */
    public static void sendTabList(List<TabListEntry> entries) {
        WsClient client = connectedInbound();
        if (client == null) {
            return;
        }

        JsonObject payload = V1Frames.tabList(entries);
        client.send(payload);
        VetsLogger.debug("Sent tablist with {} guild entries", entries.size());
    }

    /** One guild member in the tab list, and the world they are on. */
    public record TabListEntry(String server, String username) {}

    /**
     * Hands {@code frame} to the inbound socket if it is connected. Not for register, auth or
     * staff-action frames, which have bookkeeping of their own.
     *
     * @return whether the socket was up, which does not confirm delivery
     */
    public static boolean sendInboundIfConnected(JsonObject frame) {
        WsClient client = connectedInbound();
        if (client == null) {
            return false;
        }
        client.send(frame);
        return true;
    }

    /** The inbound client if it is connected, else {@code null}. Every sender calls this once and
     *  keeps the result, because {@link #disconnect()} on another thread may null the field between
     *  a check and a send. */
    private static WsClient connectedInbound() {
        WsClient client = inboundClient;
        return client != null && client.isConnected() ? client : null;
    }

    /** Passes a {@code staff_online} / {@code staff_offline} frame to {@link StaffRanksPoller}. A
     *  {@code staff_offline} may carry a null {@code username}; the poller then resolves the
     *  {@code uuid}. */
    private static void handleStaffPresenceFrame(String type, JsonObject json) {
        String username = Json.stringOrEmpty(json, "username");
        String uuid = Json.stringOrNull(json, "uuid");
        if ("staff_online".equals(type)) {
            StaffRanksPoller.applyLiveStaffEvent(
                    username, uuid, Json.stringOrEmpty(json, "rank"), true);
        } else {
            StaffRanksPoller.applyLiveStaffEvent(username, uuid, null, false);
        }
    }

    /**
     * Registers a listener for every outbound frame except the ones this class handles itself
     * ({@link #handleOutboundFrame}). It runs on the thread that delivers the socket's frames.
     */
    public static void addOutboundListener(Consumer<JsonObject> listener) {
        outboundListeners.add(listener);
    }

    /** Removes a previously registered outbound listener. */
    public static void removeOutboundListener(Consumer<JsonObject> listener) {
        outboundListeners.remove(listener);
    }

    /**
     * Registers a listener for every inbound frame with a {@code type}, so it must pick out its own
     * types. It runs on the thread that delivers the socket's frames; hand anything that touches
     * game state to the render thread.
     */
    public static void addInboundListener(Consumer<JsonObject> listener) {
        inboundListeners.add(listener);
    }

    /**
     * Registers a callback for every inbound (re)connect, run after the auth and registration
     * frames were handed to the socket. Use it to pull again what may have changed while the socket
     * was down, such as the anni snapshot. It runs on the thread that completes the connect; hand
     * anything that touches game state to the render thread.
     */
    public static void addInboundPostConnectListener(Runnable listener) {
        inboundPostConnectListeners.add(listener);
    }

    /**
     * Sends a staff-action frame ({@code caution_check}, {@code caution_add}, {@code warn_add},
     * {@code eject_add}, {@code check_membership}, {@code laurels_set}) or {@code sudoku_submit},
     * which shares its ack path, and passes the reply to {@code callback}.
     *
     * <p>The server decides who may send one. A session it does not treat as staff gets an error
     * ack, except that {@code check_membership} also answers an authenticated Returners member and
     * {@code sudoku_submit} anyone whose Discord account is known. Check
     * {@link #isConfirmedStaff()} first to spare a non-staff user the round trip.</p>
     *
     * <p>{@code callback} runs once. Without a reply it gets an error ack made here, and one with
     * {@code outcome_unknown} means the server may have acted. It can run on the caller's thread
     * (the socket is down), the socket's, the deadline thread or the disconnecting one, so hand
     * game-state work to the render thread.</p>
     *
     * @param fields frame-specific fields. Don't include {@code type}, which would replace the
     *     frame's
     * @param callback gets {@code {"status":"ok",...}}, {@code {"status":"would_trigger",...}} (a
     *     caution preflight) or {@code {"status":"error","detail":...}}; may be {@code null}
     */
    public static void sendStaffActionFrame(
            String type, JsonObject fields, Consumer<JsonObject> callback) {
        WsClient client = connectedInbound();
        if (client == null) {
            if (callback != null) callback.accept(notConnectedError());
            return;
        }
        // Even a frame with no callback gets a req, so that its ack is dropped as unknown instead
        // of being paired with another caller's callback.
        sendTracked(
                client, V1Frames.staffAction(type, fields), callback, PendingAcks.kindFor(type));
    }

    /** Sends {@code frame} with a fresh request id, registers {@code callback}, if any, under it
     *  and schedules its deadline. */
    private static void sendTracked(
            WsClient client,
            JsonObject frame,
            Consumer<JsonObject> callback,
            PendingAcks.Kind kind) {
        String req;
        CompletableFuture<Boolean> sent;
        synchronized (SEND_LOCK) {
            req =
                    callback != null
                            ? pendingAcks.register(
                                    callback, client.generation(), kind, serverEchoesReq())
                            : PendingAcks.newReq();
            sent = client.sendAsync(V1Frames.withReq(frame, req));
        }
        VetsLogger.debug("Sent {} frame (req {})", frame.get("type").getAsString(), req);
        if (callback == null) {
            return;
        }
        ACK_DEADLINES.schedule(() -> expire(req), kind.timeoutMs, TimeUnit.MILLISECONDS);
        // A frame that never went out gets no ack: take its callback back and answer it now. If an
        // ack or a drain took it first, complete() returns null and it has already been answered.
        sent.thenAccept(
                written -> {
                    if (!written) {
                        answer(pendingAcks.complete(req), drainError());
                    }
                });
        // A disconnect() may have drained the callbacks before this one was registered, and nothing
        // else would ever answer it.
        if (inboundClient != client) {
            answer(pendingAcks.complete(req), drainError());
        }
    }

    /** Whether the server confirmed this user as staff in its latest auth ack. False until then,
     *  and after an auth failure or a disconnect. Gate staff actions on this:
     *  {@link org.wynnvets.guild.GuildStateManager#isStaff() GuildStateManager#isStaff()} reads a
     *  local rank cache the user can edit. */
    public static boolean isConfirmedStaff() {
        return SessionAuthState.confirmedStaff;
    }

    /** The server-confirmed guild rank ({@code strategist}, {@code chief} or {@code owner}), or an
     *  empty string when the user is not confirmed staff. */
    public static String confirmedStaffRank() {
        return SessionAuthState.confirmedStaffRank;
    }

    public static boolean isInboundConnected() {
        return connectedInbound() != null;
    }

    /** The error ack for a frame that was not sent because the inbound socket is down. */
    private static JsonObject notConnectedError() {
        JsonObject err = new JsonObject();
        err.addProperty("status", "error");
        err.addProperty("detail", "Inbound WebSocket not connected.");
        return err;
    }

    /** Answers a callback that was never registered in {@link #pendingAcks}, so no other path
     *  can answer it, with the same guard as {@link #answer}. */
    private static void answerQuietly(Consumer<JsonObject> callback, JsonObject ack) {
        try {
            callback.accept(ack);
        } catch (Exception e) {
            VetsLogger.warn("Ack callback error: {}", e.getMessage());
        }
    }

    /** The error ack for a frame that was never written, or whose reply the player left before. */
    private static JsonObject drainError() {
        JsonObject err = new JsonObject();
        err.addProperty("status", "error");
        err.addProperty("detail", "Connection closed before reply.");
        return err;
    }

    /** The error ack for a frame whose socket was lost after it was written. The server may have
     *  acted on it, so it carries {@code outcome_unknown}, whose value is the cause a staff line
     *  shows. */
    static JsonObject lostAck() {
        return unknownOutcomeAck("Connection lost before reply.", "connection lost");
    }

    /** The error ack for a frame whose deadline passed with no reply; {@code outcome_unknown}, like
     *  {@link #lostAck()}. */
    static JsonObject timeoutAck() {
        return unknownOutcomeAck("No reply from the vets server.", "no reply");
    }

    private static JsonObject unknownOutcomeAck(String detail, String cause) {
        JsonObject err = new JsonObject();
        err.addProperty("status", "error");
        err.addProperty("detail", detail);
        err.addProperty("outcome_unknown", cause);
        return err;
    }
}
