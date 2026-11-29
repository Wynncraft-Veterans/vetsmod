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
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;
import org.wynnvets.util.PlayerNames;

/**
 * Gates the staff-only chat commands ({@code /v}, {@code /a}, {@code /encourage}) on staff
 * eligibility, and owns the single outbound dispatch thread that drives the {@code /v} fan-out
 * and the {@code /find} batches, handing each command to the render thread and waiting for its
 * reply, or a timeout, before the next.
 *
 * <p>Formerly {@code CommandDispatcher}.</p>
 *
 * <p>The {@code /v} fan-out runs in {@link MessageFanoutDispatcher}, where it goes out as
 * {@code /msg}, and the {@code /find} batches in {@link FindDispatcher}.  At most one command
 * at a time is awaiting its reply, which is why each suppression system needs only a single
 * awaiting slot.
 * A command whose wait times out is abandoned, not cancelled, so its reply can still
 * arrive while a later command is being awaited. A retry resends the same recipient
 * and payload, so a late echo of the earlier {@code /msg} attempt, arriving while the
 * retry is awaited, is taken as the retry's. A late {@code /find} reply counts only for the
 * name it opens with, so it is credited to the awaited name only if it is that name's.</p>
 *
 * <p>{@code /v} fan-out and both chat-hook suppression checks are entered through this
 * class. {@code /find} batches are not: callers outside this package enqueue them on
 * {@link FindDispatcher#enqueueFindBatch} directly and read
 * {@link FindDispatcher#PRIVATE_SERVER} there too.</p>
 *
 * <h3>Architecture — Threading and Data Flow</h3>
 * <pre>
 *   Render Thread                   Dispatch Thread            ChatLogMixin (Render Thread)
 *   ─────────────                   ───────────────            ────────────────────────────
 *
 *   /v command entered
 *        │
 *        ├─► eligibility gate: auth-ack fast path,
 *        │    else the cache, else an async staff-feed
 *        │    check, after which the steps below run
 *        │    on the VetsMod-StaffPresenceCheck thread
 *        │
 *        ▼
 *   enqueueAndDispatch(msg)
 *        │
 *        ├─► MESSAGE_QUEUE.add(msg)
 *        │
 *        ▼
 *   startBatchIfIdle()
 *        │                           processBatch()
 *        └─► DISPATCH_EXECUTOR ──►      │
 *                                       ├─► MessageFanoutDispatcher
 *                                       │     .processMessageBatch()
 *                                       │       │
 *                                       │       ├─► fetchOnlineStaffUsernames()
 *                                       │       │     (HTTP GET → staff API)
 *                                       │       │
 *                                       │       └─► for each recipient:
 *                                       │             ├─► minecraft.execute → render thread:
 *                                       │             │     queueSuppression()
 *                                       │             │     awaitingSuppression = ...
 *                                       │             │     /msg recipient 🔐message
 *                                       │             └─► wait on SUPPRESSION_ACK_LOCK
 *                                       │                         ▲
 *                                       │                         │ notifyAll()
 *                                       │                         │
 *                                       │              shouldSuppressFeedback(msg) ◄── ChatLogMixin
 *                                       │                  │
 *                                       │                  ├─► match echo / offline error
 *                                       │                  └─► signalFeedbackReceived()
 *                                       │
 *                                       └─► FindDispatcher
 *                                             .processFindBatch()
 *                                               │
 *                                               └─► for each username:
 *                                                     ├─► minecraft.execute → render thread:
 *                                                     │     awaitingFindResponse = ...
 *                                                     │     /find username
 *                                                     └─► wait on FIND_RESPONSE_LOCK
 *                                                                 ▲
 *                                                                 │ notifyAll()
 *                                                                 │
 *                                                  shouldSuppressFindResponse(msg) ◄── ChatLogMixin
 * </pre>
 *
 * <h3>Key Invariants</h3>
 * <ul>
 *   <li>At most one command awaiting its reply at a time (single-threaded executor
 *       plus {@link MessageFanoutDispatcher}'s and {@link FindDispatcher}'s bounded waits).</li>
 *   <li>/msg broadcasts take priority over /find batches: each dispatch pass handles
 *       queued /msg broadcasts before it starts on queued /find batches. A /msg that
 *       arrives while a pass is working through /find batches waits for that pass to
 *       finish, by design: {@code /wv list world} queues one batch for every name, so a
 *       yield between batches would not shorten the wait.</li>
 *   <li>Echo matching pairs signals: the payload with either the recipient named in
 *       the line's header or the 🔐 lock prefix, or the prefix with the recipient. The
 *       prefix alone is not enough, but a plain payload match always carries it, since
 *       the payload starts with it. Offline-recipient errors match on the recipient's
 *       name and an offline phrase. See
 *       {@link MessageFanoutDispatcher#shouldSuppressFeedback}.</li>
 *   <li>Offline users are tracked per-batch and skipped for remaining messages.</li>
 *   <li>A gated call skips the staff-feed check while the auth ack confirms staff, or
 *       once an earlier gated call has confirmed this player since
 *       {@link #resetStaffChatEligibilityCache()} last cleared the cache. A failed check
 *       is not cached.</li>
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

    // Single-threaded executor. With MessageFanoutDispatcher's and FindDispatcher's
    // wait-for-reply, at most one of this class's commands is awaiting a reply at a time;
    // a command whose wait times out is abandoned, not cancelled, so its reply can still
    // arrive later.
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
     * Sends /v chat once this player is known to be staff: either the v1 auth ack flagged
     * this session as staff ({@link V1ApiManager#isConfirmedStaff()}), or an earlier gated
     * call already confirmed it since the eligibility cache was last cleared
     * ({@link #resetStaffChatEligibilityCache()}). Otherwise, unless another check is
     * already running, the WV online staff feed is checked on a background thread
     * ({@code VetsMod-StaffPresenceCheck}), which sends the message if the player is
     * listed. The message is dropped, with a notice naming the cause
     * ({@link StaffWaitCause}), if another check is running or the player is not listed yet
     * (in progress), or the check fails (unsuccessful).
     */
    public static void dispatchStaffChatWithEligibilityGate(
            String displayName, String message, String rank) {
        if (message == null || message.isBlank()) {
            return;
        }

        // Fast path: the v1 auth ack already told us the server resolved this
        // session as staff against the canonical roster. Skip the WAPI-probe
        // wait entirely -- the recipient-side rewriter consults its own
        // (push-fed) staff cache, so as long as auth succeeded, fanout will
        // be transformed correctly on the receiver. A receiver whose outbound socket is
        // authenticated gets the sender's staff_online push at once. One whose socket is not
        // (no key, or a non-member tier) has only StaffRanksPoller's fetches, the 2-minute
        // poll and the refresh on its own auth ack, so it can lack a newly authenticated
        // sender's rank until its next poll, and shows that sender's lines as plain private
        // messages until then.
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
     * Runs the given action once this player is known to be staff, by the same tests and
     * the same cache as {@link #dispatchStaffChatWithEligibilityGate}, and drops it with the
     * same {@link StaffWaitCause} notice in the same cases. When the feed has to be checked,
     * the action is scheduled back on the render thread; otherwise it runs on the caller's
     * thread.
     */
    public static void executeWithStaffEligibilityGate(Runnable action) {
        // Fast path: same rationale as dispatchStaffChatWithEligibilityGate.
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
                                if (!listed) {
                                    showStaffOnlineStatusWaitMessage(StaffWaitCause.IN_PROGRESS);
                                    return;
                                }

                                selfSeenInStaffFeedThisWorld = true;
                                McUtils.mc().execute(action);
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
     * Clears the staff-eligibility cache shared by
     * {@link #dispatchStaffChatWithEligibilityGate} and
     * {@link #executeWithStaffEligibilityGate}, and releases their in-flight guard. The
     * next gated call then re-checks the feed, unless the auth ack confirms staff or a
     * check already running when this was called has since succeeded: such a check is
     * not cancelled, and its success refills the cache.
     */
    public static void resetStaffChatEligibilityCache() {
        selfSeenInStaffFeedThisWorld = false;
        SELF_PRESENCE_CHECK_IN_FLIGHT.set(false);
    }

    /**
     * Delegates to {@link MessageFanoutDispatcher#shouldSuppressFeedback}.
     */
    public static boolean shouldSuppressFeedback(String message, String serverText) {
        return MessageFanoutDispatcher.shouldSuppressFeedback(message, serverText);
    }

    /**
     * Delegates to {@link FindDispatcher#shouldSuppressFindResponse}.
     */
    public static boolean shouldSuppressFindResponse(String message) {
        return FindDispatcher.shouldSuppressFindResponse(message);
    }

    // ──────────────────────────── Batch dispatch ────────────────────────────

    /**
     * Enqueues a message for broadcast and starts a dispatch pass if one isn't already running.
     * Multiple rapid calls safely enqueue; the single dispatch thread drains them in order.
     */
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

    /**
     * Coordinates the shared dispatch executor: drains /msg broadcasts first, then any
     * queued /find batches.  Both use the same single thread to guarantee serial command
     * dispatch to Wynncraft.
     */
    private static void processBatch() {
        try {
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

    // ──────────────────────────── Helpers (some package-private, for
    // MessageFanoutDispatcher) ────────────────────────────

    static void showNoRecipientsWarning(NoRecipientsCause cause) {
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

    static boolean sleepQuietly(long delayMs) {
        try {
            Thread.sleep(delayMs);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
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
