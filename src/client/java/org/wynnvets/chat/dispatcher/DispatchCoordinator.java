package org.wynnvets.chat.dispatcher;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.utils.mc.McUtils;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.api.VetsApi;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;
import org.wynnvets.util.PlayerNames;

/**
 * Gates the staff-only chat commands ({@code /v}, {@code /a}, {@code /encourage}) on staff
 * eligibility, and owns the one thread that sends the {@code /v} fan-out
 * ({@link MessageFanoutDispatcher}, as {@code /msg}) and the {@code /find} batches
 * ({@link FindDispatcher}).
 *
 * <pre>
 *   caller's thread                  VetsMod-StaffOutboundDispatch       render thread
 *
 *   /v, after the gate
 *     -&gt; MESSAGE_QUEUE ----------+
 *   FindDispatcher                 |
 *     .enqueueFindBatch            +-&gt; processBatch()
 *     -&gt; FIND_BATCH_QUEUE -------+     for each recipient or name:
 *                                          Minecraft.execute ----------&gt; sends /msg or /find
 *                                          waits on its lock &lt;---------- ChatLogMixin: reply
 *                                          (or times out)                hidden, notifyAll()
 * </pre>
 *
 * <ul>
 *   <li>At most one command awaits its reply at a time, so each dispatcher needs a single awaiting
 *       slot. A command that times out is abandoned, not cancelled: its reply can still arrive
 *       while a later command is awaited. A retry resends the same recipient and payload, so a late
 *       {@code /msg} echo counts for the retry. A {@code /find} reply counts only for the name it
 *       opens with.</li>
 *   <li>Each pass sends every queued {@code /msg} before any {@code /find} batch. A {@code /v}
 *       typed while a {@code /find} batch runs waits for the pass to end; {@code /wv list world}
 *       queues one batch for every name, so yielding between batches would not help.</li>
 *   <li>The gate asks the staff feed only when neither the auth ack nor an earlier check has
 *       confirmed the player. A failed check is not remembered: the next command asks again.</li>
 *   <li>Nothing more goes out once vetsmod {@linkplain #stopped() stops}. Each send asks on the
 *       render thread, a pass drops what is queued and cancels each {@code /find} batch's future,
 *       and a feed check that ends afterwards does nothing.</li>
 * </ul>
 */
public final class DispatchCoordinator {

    static final String LOCK_PREFIX = "🔐";

    /** More than the staff there are, so only a feed gone wrong reaches it. */
    // Package-private for unit tests. See DispatchCoordinatorTest.
    static final int MAX_RECIPIENTS = 60;

    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private static final HttpRequest STAFF_REQUEST =
            HttpRequest.newBuilder()
                    .uri(VetsApi.STAFF)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

    // One thread, so commands go to Wynncraft one at a time.
    private static final ExecutorService DISPATCH_EXECUTOR =
            Executors.newSingleThreadExecutor(
                    r -> {
                        Thread t = new Thread(r, "VetsMod-StaffOutboundDispatch");
                        t.setDaemon(true);
                        return t;
                    });

    // FIFO queue of messages waiting to be broadcast to all staff.
    static final ConcurrentLinkedQueue<String> MESSAGE_QUEUE = new ConcurrentLinkedQueue<>();

    // Whether a dispatch pass is currently running on the executor.
    private static final AtomicBoolean BATCH_IN_PROGRESS = new AtomicBoolean(false);

    // Staff-eligibility cache shared by both gates: set by the auth-ack fast path or a
    // successful feed check, cleared by resetStaffChatEligibilityCache(). While the
    // in-flight flag is set, a gated call that needs a feed check is dropped; the reset
    // clears the flag too.
    private static volatile boolean selfSeenInStaffFeedThisWorld;
    private static final AtomicBoolean SELF_PRESENCE_CHECK_IN_FLIGHT = new AtomicBoolean(false);

    /**
     * Why a {@code /v} broadcast reached nobody. The notice is yellow and names the cause, so
     * the player is not told the API is down when it is not.
     */
    enum NoRecipientsCause {
        /**
         * The staff list was empty once the player was removed, every listed member was offline,
         * or the {@code /msg} got no reply from anyone.
         */
        NOBODY_HERE("Nobody saw your message (nobody here)"),
        /** The staff feed could not be read, so nobody could be sent to. */
        API_UNREACHABLE("Nobody saw your message (API unreachable)");

        private final String message;

        NoRecipientsCause(String message) {
            this.message = message;
        }

        /** The notice text, without styling. */
        String message() {
            return message;
        }
    }

    /**
     * Why a gated staff command was dropped before the player was confirmed as staff. The
     * notice is yellow and names the cause.
     */
    enum StaffWaitCause {
        /** Another eligibility check is running, or the feed does not list the player yet. */
        IN_PROGRESS("Message not deliverable (permission verification in progress)"),
        /** The eligibility check threw: the feed was unreachable or unreadable. */
        UNSUCCESSFUL("Message not deliverable (permission verification unsuccessful)");

        private final String message;

        StaffWaitCause(String message) {
            this.message = message;
        }

        /** The notice text, without styling. */
        String message() {
            return message;
        }
    }

    private DispatchCoordinator() {}

    // ──────────────────────────── Public API ────────────────────────────

    /**
     * Shows a {@code /v} line locally and sends it to the online staff, once this player is known
     * to be staff.
     *
     * <p>The v1 auth ack ({@link V1ApiManager#isConfirmedStaff()}) or an earlier confirmed call
     * answers at once. Otherwise the staff feed is read on a {@code VetsMod-StaffPresenceCheck}
     * thread, which then sends the message itself. The message is dropped with a
     * {@link StaffWaitCause} notice when another check is already running, the feed doesn't list
     * the player, or the check fails.</p>
     */
    public static void dispatchStaffChatWithEligibilityGate(
            String displayName, String message, String rank) {
        if (message == null || message.isBlank()) {
            return;
        }

        // The server has already confirmed this session as staff. A receiver with no authenticated
        // outbound socket learns that only from StaffRanksPoller's 2-minute poll, and until then
        // sees this sender's lines as plain private messages.
        if (V1ApiManager.isConfirmedStaff()) {
            selfSeenInStaffFeedThisWorld = true;
            ChatUtils.sendStaffChannelMessage(displayName, message, rank);
            enqueueAndDispatch(message);
            return;
        }

        if (selfSeenInStaffFeedThisWorld) {
            ChatUtils.sendStaffChannelMessage(displayName, message, rank);
            enqueueAndDispatch(message);
            return;
        }

        if (!SELF_PRESENCE_CHECK_IN_FLIGHT.compareAndSet(false, true)) {
            showStaffOnlineStatusWaitMessage(StaffWaitCause.IN_PROGRESS);
            return;
        }

        new Thread(
                        () -> {
                            try {
                                boolean listed =
                                        selfSeenInStaffFeedThisWorld
                                                || isSelfListedInOnlineStaffFeed();
                                if (stopped()) {
                                    return;
                                }
                                if (!listed) {
                                    showStaffOnlineStatusWaitMessage(StaffWaitCause.IN_PROGRESS);
                                    return;
                                }

                                selfSeenInStaffFeedThisWorld = true;
                                ChatUtils.sendStaffChannelMessage(displayName, message, rank);
                                enqueueAndDispatch(message);
                            } catch (Exception e) {
                                VetsLogger.warn(
                                        "Failed to verify online staff status for /v: {}",
                                        e.getMessage());
                                showStaffOnlineStatusWaitMessage(StaffWaitCause.UNSUCCESSFUL);
                            } finally {
                                SELF_PRESENCE_CHECK_IN_FLIGHT.set(false);
                            }
                        },
                        "VetsMod-StaffPresenceCheck")
                .start();
    }

    /**
     * Runs {@code action} once this player is known to be staff, with the same checks, shared
     * answer and notices as {@link #dispatchStaffChatWithEligibilityGate}. It runs on the caller's
     * thread, or on the render thread when the feed had to be read first.
     */
    public static void executeWithStaffEligibilityGate(Runnable action) {
        if (V1ApiManager.isConfirmedStaff()) {
            selfSeenInStaffFeedThisWorld = true;
            action.run();
            return;
        }

        if (selfSeenInStaffFeedThisWorld) {
            action.run();
            return;
        }

        if (!SELF_PRESENCE_CHECK_IN_FLIGHT.compareAndSet(false, true)) {
            showStaffOnlineStatusWaitMessage(StaffWaitCause.IN_PROGRESS);
            return;
        }

        new Thread(
                        () -> {
                            try {
                                boolean listed =
                                        selfSeenInStaffFeedThisWorld
                                                || isSelfListedInOnlineStaffFeed();
                                if (stopped()) {
                                    return;
                                }
                                if (!listed) {
                                    showStaffOnlineStatusWaitMessage(StaffWaitCause.IN_PROGRESS);
                                    return;
                                }

                                selfSeenInStaffFeedThisWorld = true;
                                McUtils.mc()
                                        .execute(
                                                () -> {
                                                    if (!stopped()) action.run();
                                                });
                            } catch (Exception e) {
                                VetsLogger.warn(
                                        "Failed to verify online staff status: {}", e.getMessage());
                                showStaffOnlineStatusWaitMessage(StaffWaitCause.UNSUCCESSFUL);
                            } finally {
                                SELF_PRESENCE_CHECK_IN_FLIGHT.set(false);
                            }
                        },
                        "VetsMod-StaffPresenceCheck")
                .start();
    }

    /**
     * Forgets that this player was confirmed as staff, for both gates, and releases their
     * in-flight guard. A check already running is not cancelled, and its success is remembered
     * again.
     */
    public static void resetStaffChatEligibilityCache() {
        selfSeenInStaffFeedThisWorld = false;
        SELF_PRESENCE_CHECK_IN_FLIGHT.set(false);
    }

    /** See {@link MessageFanoutDispatcher#shouldSuppressFeedback}. */
    public static boolean shouldSuppressFeedback(String message, String serverText) {
        return MessageFanoutDispatcher.shouldSuppressFeedback(message, serverText);
    }

    /** See {@link FindDispatcher#shouldSuppressFindResponse}. */
    public static boolean shouldSuppressFindResponse(String message) {
        return FindDispatcher.shouldSuppressFindResponse(message);
    }

    // ──────────────────────────── Batch dispatch ────────────────────────────

    /** Queues a message for every online staff member and starts a pass if none is running. */
    private static void enqueueAndDispatch(String message) {
        if (message == null || message.isBlank()) {
            return;
        }

        MESSAGE_QUEUE.add(message);
        startBatchIfIdle();
    }

    static void startBatchIfIdle() {
        if (BATCH_IN_PROGRESS.compareAndSet(false, true)) {
            DISPATCH_EXECUTOR.submit(DispatchCoordinator::processBatch);
        }
        // If already running, the running pass will pick up queued messages.
    }

    /** One pass: every queued message, then every queued {@code /find} batch. */
    private static void processBatch() {
        try {
            if (stopped()) {
                dropQueued();
                return;
            }

            if (!MESSAGE_QUEUE.isEmpty()) {
                MessageFanoutDispatcher.processMessageBatch();
            }

            FindDispatcher.FindBatch findBatch;
            while ((findBatch = FindDispatcher.FIND_BATCH_QUEUE.poll()) != null) {
                try {
                    FindDispatcher.processFindBatch(findBatch);
                } catch (Exception e) {
                    VetsLogger.warn("Failed to process find batch: {}", e.getMessage());
                    findBatch.resultFuture().completeExceptionally(e);
                }
            }
        } finally {
            BATCH_IN_PROGRESS.set(false);
            if (!MESSAGE_QUEUE.isEmpty() || !FindDispatcher.FIND_BATCH_QUEUE.isEmpty()) {
                startBatchIfIdle();
            }
        }
    }

    /** Drops every queued message and cancels every queued {@code /find} batch. */
    private static void dropQueued() {
        MESSAGE_QUEUE.clear();
        FindDispatcher.FindBatch findBatch;
        while ((findBatch = FindDispatcher.FIND_BATCH_QUEUE.poll()) != null) {
            findBatch.resultFuture().cancel(false);
        }
    }

    // ──────────────────────────── Helpers (some package-private, for
    // MessageFanoutDispatcher) ────────────────────────────

    /**
     * Whether vetsmod has stopped acting, turned off or off Wynncraft
     * ({@link ServerConnectionListener#enabledOnWynncraft()}). Asked on the render thread just
     * before a send, it is exact, as turning vetsmod off happens there too.
     */
    static boolean stopped() {
        return !ServerConnectionListener.enabledOnWynncraft();
    }

    static void showNoRecipientsWarning(NoRecipientsCause cause) {
        if (stopped()) return;
        ChatUtils.sendLocalMessage(
                Component.literal(cause.message()).withStyle(ChatFormatting.YELLOW));
    }

    private static void showStaffOnlineStatusWaitMessage(StaffWaitCause cause) {
        ChatUtils.sendLocalMessage(
                Component.literal(cause.message()).withStyle(ChatFormatting.YELLOW));
    }

    /**
     * Whether the online staff feed lists the local player. A transport failure is not "not
     * listed": a non-200 reply or a body that is not a JSON array throws, so the caller's
     * exception arm reports it as an unsuccessful check.
     */
    private static boolean isSelfListedInOnlineStaffFeed() throws Exception {
        LocalPlayer selfPlayer = McUtils.player();
        if (selfPlayer == null) {
            return false;
        }

        JsonArray staffMembers = fetchStaffFeed();

        for (JsonElement element : staffMembers) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject staffMember = element.getAsJsonObject();
            if (!isOnlineStaffMember(staffMember)) {
                continue;
            }

            String username = Json.stringOrNull(staffMember, "username");
            if (username == null || username.isBlank()) {
                continue;
            }

            if (isSelfRecipient(username, selfPlayer)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Reads the staff feed as a JSON array. Throws {@link IOException} on a non-200 reply or a
     * body that is not a JSON array, so no transport problem reads as an empty or unlisted feed.
     */
    private static JsonArray fetchStaffFeed() throws Exception {
        HttpResponse<String> response = HTTP_CLIENT.send(STAFF_REQUEST, HttpClients.text());
        if (response.statusCode() != HttpURLConnection.HTTP_OK) {
            throw new IOException("staff feed returned HTTP " + response.statusCode());
        }

        JsonArray staffMembers = Json.GSON.fromJson(response.body(), JsonArray.class);
        if (staffMembers == null) {
            throw new IOException("staff feed body was not a JSON array");
        }
        return staffMembers;
    }

    /**
     * Fetches staff usernames from the API, dropping entries marked offline (by an
     * {@code online}, {@code isOnline} or {@code status} field); an entry with none
     * of those fields is kept. Throws {@link IOException} when the feed cannot be read (see
     * {@link #fetchStaffFeed}), so the caller can tell an unreachable feed from an empty one.
     */
    static List<String> fetchOnlineStaffUsernames() throws Exception {
        return onlineStaffUsernames(fetchStaffFeed());
    }

    /**
     * The usernames of the online entries of a staff feed, at most {@link #MAX_RECIPIENTS}. An
     * entry whose name is no username is dropped: the name goes into a {@code /msg}, where a space
     * would start the message.
     */
    // Package-private for unit tests. See DispatchCoordinatorTest.
    static List<String> onlineStaffUsernames(JsonArray staffMembers) {
        List<String> usernames = new ArrayList<>();
        for (JsonElement element : staffMembers) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject staffMember = element.getAsJsonObject();
            if (!isOnlineStaffMember(staffMember)) {
                continue;
            }

            String username = Json.stringOrNull(staffMember, "username");
            if (!PlayerNames.isUsername(username)) {
                continue;
            }
            if (usernames.size() == MAX_RECIPIENTS) {
                VetsLogger.warn("Staff feed lists over {} online members", MAX_RECIPIENTS);
                break;
            }
            usernames.add(username);
        }

        return usernames;
    }

    private static boolean isOnlineStaffMember(JsonObject staffMember) {
        if (staffMember.has("online") && !staffMember.get("online").isJsonNull()) {
            return staffMember.get("online").getAsBoolean();
        }

        if (staffMember.has("isOnline") && !staffMember.get("isOnline").isJsonNull()) {
            return staffMember.get("isOnline").getAsBoolean();
        }

        String status = Json.stringOrNull(staffMember, "status");
        if (status != null) {
            if (status.equalsIgnoreCase("online")) {
                return true;
            }
            if (status.equalsIgnoreCase("offline")) {
                return false;
            }
        }

        String world =
                firstNonBlank(
                        Json.stringOrNull(staffMember, "world"),
                        Json.stringOrNull(staffMember, "server"));
        if (world != null) {
            return true;
        }

        return true;
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }

    static void sleepQuietly(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ──────────────────────────── Identity matching ────────────────────────────

    static boolean isSelfRecipient(String recipient, LocalPlayer player) {
        if (recipient == null || recipient.isBlank() || player == null) {
            return false;
        }

        if (matchesIdentityVariant(recipient, GuildStateManager.playerName())) {
            return true;
        }

        if (matchesIdentityVariant(recipient, player.getGameProfile().name())) {
            return true;
        }

        return matchesIdentityVariant(recipient, player.getName().getString());
    }

    private static boolean matchesIdentityVariant(String recipient, String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return false;
        }

        String[] variants = candidate.split("/");
        for (String variant : variants) {
            String normalizedVariant = variant.trim();
            if (!normalizedVariant.isEmpty() && recipient.equalsIgnoreCase(normalizedVariant)) {
                return true;
            }
        }

        return false;
    }
}
