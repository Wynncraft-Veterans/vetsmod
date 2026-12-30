package org.wynnvets.chat;

import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.rewriter.EncourageUpdateRewriter;
import org.wynnvets.chat.rewriter.StaffGuildAlertRewriter;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.queue.QueueStateManager;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.util.Json;

/**
 * Shows the chat temporary-server relays over the outbound WebSocket in the player's chat.
 *
 * <p>A {@code warning} frame goes straight to {@link WarningFrameRenderer}. Any other frame shows
 * only while {@link VetsConfigKeys#PRINT_BRIDGE_MESSAGES} is on, and only to a Returner, a
 * guildless waitlister or an honourary member. These gates read this client's settings and state;
 * which frames arrive is temporary-server's decision, and it sends an authenticated member every
 * type of chat.</p>
 *
 * <p>Each line must show once, so three checks drop a repeat: the frame's UUID, a line this
 * player just sent and has seen echoed, and {@link #seenNatively}.</p>
 *
 * <p>Frames arrive on the socket's delivery thread, so the caches are locked.</p>
 */
public final class OutboundDisplayHandler {

    private static final int MAX_PENDING_SELF_MESSAGES = 50;
    private static final long SELF_MESSAGE_TTL_MS = TimeUnit.SECONDS.toMillis(30);

    private static final Deque<PendingSelfMessage> pendingSelfMessages = new ArrayDeque<>();
    private static final Object pendingSelfLock = new Object();

    private static Consumer<JsonObject> registeredListener;

    // A frame can arrive twice, over two overlapping sockets during a reconnect.
    private static final int MAX_RECENT_UUIDS = 200;
    private static final long UUID_TTL_MS = TimeUnit.SECONDS.toMillis(10);
    private static final LinkedHashMap<String, Long> recentUuids =
            new LinkedHashMap<>(MAX_RECENT_UUIDS + 1, 0.75f, false);
    private static final Object recentUuidLock = new Object();

    private OutboundDisplayHandler() {}

    /**
     * Registers the outbound listener, if it isn't already. Called at client init, before any
     * socket opens, and on every server join, since the disconnect handler unregisters it.
     */
    public static void register() {
        if (registeredListener != null) {
            return;
        }
        registeredListener = OutboundDisplayHandler::onOutboundMessage;
        V1ApiManager.addOutboundListener(registeredListener);
        VetsLogger.debug("Outbound display handler registered");
    }

    public static void unregister() {
        if (registeredListener != null) {
            V1ApiManager.removeOutboundListener(registeredListener);
            registeredListener = null;
        }
    }

    /**
     * Remembers a line this player just sent and saw echoed, so its copy from the server is
     * dropped.
     */
    public static void queuePendingSelfMessage(String username, String message) {
        if (username == null || username.isEmpty() || message == null || message.isEmpty()) {
            return;
        }
        synchronized (pendingSelfLock) {
            long now = System.currentTimeMillis();
            pruneExpiredSelfMessages(now);
            if (pendingSelfMessages.size() >= MAX_PENDING_SELF_MESSAGES) {
                pendingSelfMessages.pollFirst();
            }
            pendingSelfMessages.addLast(new PendingSelfMessage(username, message, now));
        }
    }

    /**
     * Forgets the oldest remembered line from {@code username} with exactly {@code message}.
     * Called when the server refused that relay, so the entry cannot swallow a later identical
     * line.
     *
     * @return whether there was one
     */
    public static boolean dropPendingSelfMessage(String username, String message) {
        synchronized (pendingSelfLock) {
            Iterator<PendingSelfMessage> it = pendingSelfMessages.iterator();
            while (it.hasNext()) {
                PendingSelfMessage pending = it.next();
                if (pending.username.equalsIgnoreCase(username)
                        && pending.message.equals(message)) {
                    it.remove();
                    return true;
                }
            }
        }
        return false;
    }

    /** Clears both caches, on disconnect. */
    public static void clearCaches() {
        synchronized (pendingSelfLock) {
            pendingSelfMessages.clear();
        }

        synchronized (recentUuidLock) {
            recentUuids.clear();
        }
    }

    private static void onOutboundMessage(JsonObject json) {
        // Ahead of every gate: the server sends a warning only to the warned player, who must see
        // it even with bridge messages or the rest of the chat off.
        if ("warning".equals(Json.stringOrEmpty(json, "type"))) {
            Subsystem.CHAT.attempt(() -> WarningFrameRenderer.render(json));
            return;
        }
        Subsystem.CHAT.run(() -> display(json));
    }

    private static void display(JsonObject json) {
        if (!VetsConfig.get(VetsConfigKeys.PRINT_BRIDGE_MESSAGES)) {
            return;
        }

        if (!shouldDisplayMessages()) {
            return;
        }

        String uuid = Json.stringOrEmpty(json, "uuid");
        if (!uuid.isEmpty() && isDuplicateUuid(uuid)) {
            VetsLogger.debug("onOutboundMessage: duplicate UUID suppressed [{}]", uuid);
            return;
        }

        String type = Json.stringOrEmpty(json, "type");
        String rawRank = Json.stringOrEmpty(json, "rank");
        // Only the bridge frames relayed from Discord carry pill_display, the label to show.
        // Every other frame has the raw rank.
        String pillDisplay = Json.stringOrEmpty(json, "pill_display");
        // displayFor hands back a rank it does not know as it is, so either may have line breaks.
        String rank =
                oneLine(
                        pillDisplay.isEmpty() && !rawRank.isEmpty()
                                ? RankDisplayMap.displayFor(rawRank)
                                : pillDisplay);
        // Other people's free text, which an older client or server may not have stripped. A
        // bridge body keeps the soft set, which Discord admins may send on purpose, and its line
        // breaks; a name may not have any, or it could pass for two lines.
        String username = oneLine(BannedChars.stripAll(Json.stringOrEmpty(json, "username")));
        String rawMessage = Json.stringOrEmpty(json, "message");
        String message =
                "bridge".equals(type)
                        ? BannedChars.stripHard(rawMessage)
                        : BannedChars.stripAll(rawMessage);

        if (username.isEmpty() || message.isBlank()) {
            return;
        }

        if (shouldSuppressSelfMessage(username, message, type)) {
            return;
        }

        if (seenNatively(type, GuildStateManager.isReturners(), QueueStateManager.isInQueue())) {
            return;
        }

        // Staff lines with a display of their own. ChatLogMixin gives the same two rewriters the
        // copy a Returner reads in the game.
        if (("guild".equals(type) || "queue".equals(type))
                && (EncourageUpdateRewriter.tryRewriteOutbound(username, message)
                        || StaffGuildAlertRewriter.tryRewriteOutbound(username, message))) {
            return;
        }

        if (GuildStateManager.isHonouraryUnlocked()) {
            ChatUtils.sendHonouraryChatMessage(rank, username, message);
        } else {
            ChatUtils.sendGuildChatMessage(rank, username, message);
        }
    }

    /**
     * Whether the player already sees this relayed line in the game's own channel, so showing
     * the relay would show it twice: a {@code guild} line for a Returner who is in a world. A
     * queued Returner's guild channel is silent, so the relay shows; every other type
     * ({@code queue}, {@code waitlist}, {@code honourary}, {@code bridge}) reaches no player
     * natively and always shows.
     */
    // Package-private for unit tests. See OutboundDisplayHandlerTest.
    static boolean seenNatively(String type, boolean returners, boolean inQueue) {
        return returners && "guild".equals(type) && !inQueue;
    }

    private static boolean shouldDisplayMessages() {
        if (GuildStateManager.isReturners()) {
            return true;
        }
        if (GuildStateManager.isGuildless() && GuildStateManager.isWaitlistUnlocked()) {
            return true;
        }
        if (GuildStateManager.isHonouraryUnlocked()) {
            return true;
        }
        return false;
    }

    private static boolean shouldSuppressSelfMessage(String username, String message, String type) {
        // Every type this client can send. A bridge line comes from Discord.
        if (!"guild".equals(type)
                && !"queue".equals(type)
                && !"waitlist".equals(type)
                && !"honourary".equals(type)) {
            return false;
        }

        synchronized (pendingSelfLock) {
            long now = System.currentTimeMillis();
            pruneExpiredSelfMessages(now);

            Iterator<PendingSelfMessage> it = pendingSelfMessages.iterator();
            while (it.hasNext()) {
                PendingSelfMessage pending = it.next();
                if (pending.username.equalsIgnoreCase(username)
                        && pending.message.equals(message)) {
                    it.remove();
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether this UUID was seen within the TTL. Records it if not. */
    private static boolean isDuplicateUuid(String uuid) {
        synchronized (recentUuidLock) {
            long now = System.currentTimeMillis();
            // Prune expired entries
            Iterator<Map.Entry<String, Long>> it = recentUuids.entrySet().iterator();
            while (it.hasNext()) {
                if (now - it.next().getValue() > UUID_TTL_MS) {
                    it.remove();
                } else {
                    break; // insertion-ordered, remaining are newer
                }
            }
            if (recentUuids.containsKey(uuid)) {
                return true;
            }
            if (recentUuids.size() >= MAX_RECENT_UUIDS) {
                // Remove eldest
                it = recentUuids.entrySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
            recentUuids.put(uuid, now);
            return false;
        }
    }

    private static void pruneExpiredSelfMessages(long nowMs) {
        while (!pendingSelfMessages.isEmpty()) {
            PendingSelfMessage head = pendingSelfMessages.peekFirst();
            if (head == null || nowMs - head.createdAtMs <= SELF_MESSAGE_TTL_MS) {
                return;
            }
            pendingSelfMessages.pollFirst();
        }
    }

    /** {@code text} with each run of white space, line breaks included, as one space. */
    // Package-private for unit tests. See OutboundDisplayHandlerTest.
    static String oneLine(String text) {
        return text.replaceAll("\\s+", " ").trim();
    }

    private static final class PendingSelfMessage {
        final String username;
        final String message;
        final long createdAtMs;

        PendingSelfMessage(String username, String message, long createdAtMs) {
            this.username = username;
            this.message = message;
            this.createdAtMs = createdAtMs;
        }
    }
}
