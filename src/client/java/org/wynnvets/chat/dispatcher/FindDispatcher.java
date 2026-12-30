package org.wynnvets.chat.dispatcher;

import com.wynntils.core.components.Handlers;
import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.wynnvets.subsystem.Subsystem;

/**
 * Runs batches of {@code /find} lookups on {@link DispatchCoordinator}'s dispatch thread, and
 * recognises each reply, so it can be hidden and the next lookup sent.
 */
public final class FindDispatcher {

    /** The server value recorded when {@code /find} says the player is on a private server. */
    public static final String PRIVATE_SERVER = "PRIVATE";

    static final ConcurrentLinkedQueue<FindBatch> FIND_BATCH_QUEUE = new ConcurrentLinkedQueue<>();

    private static final Object FIND_RESPONSE_LOCK = new Object();
    private static volatile AwaitingFindResponse awaitingFindResponse;
    private static final long FIND_RESPONSE_WAIT_MS = 6_000L;

    private FindDispatcher() {}

    // ──────────────────────────── Public API ────────────────────────────

    /**
     * Queues a batch of {@code /find} lookups for the shared dispatch thread
     * ({@link DispatchCoordinator} has the order).
     *
     * <p>{@code resultFuture} completes with username to server: the lower-cased server name,
     * {@link #PRIVATE_SERVER}, or {@code null} when the player is offline or no reply came in
     * time. With no names or no local player it completes with an empty map, and with the
     * exception if the batch throws. Once vetsmod {@linkplain DispatchCoordinator#stopped() stops}
     * it is cancelled.</p>
     */
    public static void enqueueFindBatch(
            List<String> usernames, CompletableFuture<Map<String, String>> resultFuture) {
        if (usernames == null || usernames.isEmpty()) {
            resultFuture.complete(Map.of());
            return;
        }

        FIND_BATCH_QUEUE.add(new FindBatch(new ArrayList<>(usernames), resultFuture));
        DispatchCoordinator.startBatchIfIdle();
    }

    // ──────────────────────────── Find-batch dispatch ────────────────────────────

    /** Looks up each name of a batch in turn, then completes its future, or cancels it. */
    static void processFindBatch(FindBatch batch) {
        Minecraft minecraft = McUtils.mc();
        LocalPlayer player = minecraft.player;

        if (player == null) {
            batch.resultFuture().complete(Map.of());
            return;
        }

        Map<String, String> results = new LinkedHashMap<>();

        for (String username : batch.usernames()) {
            if (DispatchCoordinator.stopped()) {
                break;
            }
            String server = tryFindUser(minecraft, player, username);
            results.put(username, server);
            // Wynntils command queue handles rate-limiting between sends
        }

        // Asked again after the last send, which the render thread can have refused.
        if (DispatchCoordinator.stopped()) {
            batch.resultFuture().cancel(false);
            return;
        }
        batch.resultFuture().complete(results);
    }

    /**
     * Sends one {@code /find} on the render thread and waits for its reply. Returns the value
     * {@link #enqueueFindBatch} documents.
     */
    private static String tryFindUser(Minecraft minecraft, LocalPlayer player, String username) {
        CountDownLatch submitted = new CountDownLatch(1);
        AtomicBoolean commandSent = new AtomicBoolean(false);
        String usernameLower = username.toLowerCase(Locale.ROOT);

        Runnable send =
                () -> {
                    try {
                        if (player.connection == null || DispatchCoordinator.stopped()) {
                            return;
                        }

                        synchronized (FIND_RESPONSE_LOCK) {
                            awaitingFindResponse = new AwaitingFindResponse(usernameLower);
                        }

                        Handlers.Command.queueCommand("find " + username);
                        commandSent.set(true);
                    } finally {
                        submitted.countDown();
                    }
                };
        minecraft.execute(() -> Subsystem.COMMANDS.attempt(send));

        try {
            if (!submitted.await(2, TimeUnit.SECONDS)) {
                clearAwaitingFind(usernameLower);
                return null;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            clearAwaitingFind(usernameLower);
            return null;
        }

        if (!commandSent.get()) {
            clearAwaitingFind(usernameLower);
            return null;
        }

        return waitForFindResponse(usernameLower);
    }

    /**
     * Blocks until the chat hook signals the reply, else {@code null} after
     * {@link #FIND_RESPONSE_WAIT_MS}.
     */
    private static String waitForFindResponse(String usernameLower) {
        long deadline = System.currentTimeMillis() + FIND_RESPONSE_WAIT_MS;

        synchronized (FIND_RESPONSE_LOCK) {
            while (true) {
                AwaitingFindResponse awaiting = awaitingFindResponse;
                if (awaiting != null
                        && awaiting.usernameLower.equals(usernameLower)
                        && awaiting.resultReady) {
                    awaitingFindResponse = null;
                    return awaiting.server;
                }

                long remaining = deadline - System.currentTimeMillis();
                if (remaining <= 0) {
                    clearAwaitingFind(usernameLower);
                    return null;
                }

                try {
                    FIND_RESPONSE_LOCK.wait(remaining);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    clearAwaitingFind(usernameLower);
                    return null;
                }
            }
        }
    }

    private static void clearAwaitingFind(String usernameLower) {
        synchronized (FIND_RESPONSE_LOCK) {
            AwaitingFindResponse awaiting = awaitingFindResponse;
            if (awaiting != null && awaiting.usernameLower.equals(usernameLower)) {
                awaitingFindResponse = null;
            }
        }
    }

    // ──────────────────────────── Find-response suppression ────────────────────────────

    /**
     * Whether an incoming line is the reply to the {@code /find} being awaited, which the chat
     * hook then hides. Runs on the render thread and signals the dispatch thread.
     */
    public static boolean shouldSuppressFindResponse(String message) {
        AwaitingFindResponse awaiting = awaitingFindResponse;
        if (awaiting == null) {
            return false;
        }

        String target = awaiting.usernameLower;
        String reply = parseFindReply(stripFormattingAndPua(message), target);
        if (reply == null) {
            return false;
        }
        signalFindResponse(target, reply.isEmpty() ? null : reply);
        return true;
    }

    /**
     * What a sanitised {@code /find} reply line says about {@code target} (lower case): the
     * server, lower-cased; {@link #PRIVATE_SERVER}; {@code ""} for not online (or no server
     * given); or {@code null} when the line is not a reply about {@code target}. A reply opens
     * with the queried name (after the space the stripped glyph run leaves), so the line must
     * start with {@code target}: a longer name that merely ends with it is another player's
     * reply.
     */
    // Package-private for unit tests. See FindDispatcherTest.
    static String parseFindReply(String sanitized, String target) {
        String line = sanitized.stripLeading().toLowerCase(Locale.ROOT);

        // "username is currently on server XX##"
        String onlineMarker = target + " is currently on server ";
        if (line.startsWith(onlineMarker)) {
            String afterMarker = line.substring(onlineMarker.length()).trim();
            return afterMarker.split("\\s")[0];
        }

        // "username is currently on a private server."
        if (line.startsWith(target + " is currently on a private server")) {
            return PRIVATE_SERVER;
        }

        // "username is not currently online"
        if (line.startsWith(target + " is not currently online")) {
            return "";
        }

        return null;
    }

    private static void signalFindResponse(String usernameLower, String server) {
        synchronized (FIND_RESPONSE_LOCK) {
            AwaitingFindResponse awaiting = awaitingFindResponse;
            if (awaiting != null && awaiting.usernameLower.equals(usernameLower)) {
                awaiting.server = server;
                awaiting.resultReady = true;
                FIND_RESPONSE_LOCK.notifyAll();
            }
        }
    }

    /**
     * Reduces a {@code /find} reply to its prose for matching: no {@code §x} codes, no invisible
     * characters.
     *
     * <p>Wider than {@link org.wynnvets.chat.PillCodec#isCustomGlyph(int) PillCodec.isCustomGlyph}
     * on purpose: nothing reads a codepoint after this, so every surrogate, format and unassigned
     * one goes too.</p>
     */
    // Package-private for unit tests. See FindDispatcherTest.
    static String stripFormattingAndPua(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            int len = Character.charCount(cp);

            if (cp == '\u00a7' && i + 1 < text.length()) {
                i += 2;
                continue;
            }

            int type = Character.getType(cp);
            if (type == Character.PRIVATE_USE
                    || type == Character.SURROGATE
                    || type == Character.UNASSIGNED
                    || type == Character.FORMAT) {
                i += len;
                continue;
            }

            sb.appendCodePoint(cp);
            i += len;
        }
        return sb.toString();
    }

    // ──────────────────────────── Internal records ────────────────────────────

    record FindBatch(List<String> usernames, CompletableFuture<Map<String, String>> resultFuture) {}

    private static final class AwaitingFindResponse {
        private final String usernameLower;
        private volatile String server;
        private volatile boolean resultReady;

        private AwaitingFindResponse(String usernameLower) {
            this.usernameLower = usernameLower;
        }
    }
}
