package org.wynnvets.chat.dispatcher;

import com.wynntils.core.components.Handlers;
import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.wynnvets.logging.VetsLogger;

/**
 * Handles the actual {@code /msg} fanout dispatch and server-feedback suppression
 * for the staff chat system ({@code /v}).
 *
 * <p>All dispatch is serialized on the shared single-threaded executor owned
 * by {@link DispatchCoordinator}.  The suppression ACK system keeps at most one
 * {@code /msg} awaiting a reply at a time; one whose wait times out is abandoned,
 * not cancelled, so its reply can still arrive later.</p>
 */
public final class MessageFanoutDispatcher {

    private static final String PRIVATE_SEPARATOR_GLYPH = "\uE003";
    private static final long SUPPRESSION_TTL_MS = 15000L;
    private static final long OFFLINE_GUIDANCE_SUPPRESSION_WINDOW_MS = 4000L;
    private static final long INTER_SEND_DELAY_MS = 600L;
    private static final long SUPPRESSION_WAIT_MS = 5_000L;
    private static final int MAX_DISPATCH_ATTEMPTS = 3;

    // Suppression state. The pending queue and the offline-guidance window are touched
    // from the render thread; awaitingSuppression is shared with the dispatch thread
    // under SUPPRESSION_ACK_LOCK. One awaiting slot suffices because dispatch is
    // single-threaded.
    private static final ConcurrentLinkedQueue<PendingSuppression> PENDING_SUPPRESSIONS =
            new ConcurrentLinkedQueue<>();
    private static final Object SUPPRESSION_ACK_LOCK = new Object();
    private static volatile AwaitingSuppression awaitingSuppression;
    private static volatile long suppressOfflineGuidanceUntilMs;

    private MessageFanoutDispatcher() {}

    // ──────────────────────────── Batch processing ────────────────────────────

    /**
     * Drains all queued /msg broadcasts, sending each to every other online staff member
     * in the feed, in order. Staff list is fetched once per batch; offline users are
     * tracked and skipped. With no local player it drops the queued broadcasts without
     * fetching the feed, so the executor does not loop on them.
     */
    static void processMessageBatch() {
        try {
            Minecraft minecraft = McUtils.mc();
            LocalPlayer selfPlayer = minecraft.player;

            if (selfPlayer == null) {
                VetsLogger.warn("Cannot dispatch staff broadcast: player is null");
                DispatchCoordinator.MESSAGE_QUEUE.clear();
                return;
            }

            List<String> staffUsernames = DispatchCoordinator.fetchOnlineStaffUsernames();

            // Remove self from recipients
            staffUsernames.removeIf(u -> DispatchCoordinator.isSelfRecipient(u, selfPlayer));

            if (staffUsernames.isEmpty()) {
                // Drain the queue and warn once
                while (DispatchCoordinator.MESSAGE_QUEUE.poll() != null) {
                    // drained
                }
                DispatchCoordinator.showNoRecipientsWarning(
                        DispatchCoordinator.NoRecipientsCause.NOBODY_HERE);
                return;
            }

            // Track users confirmed offline during this batch
            Set<String> offlineUsers = new HashSet<>();
            boolean deliveredAnyMessageToAnyone = false;

            String message;
            while ((message = DispatchCoordinator.MESSAGE_QUEUE.poll()) != null) {
                String payload = DispatchCoordinator.LOCK_PREFIX + message;
                boolean deliveredThisMessage = false;

                for (String recipient : staffUsernames) {
                    String recipientLower = recipient.toLowerCase(Locale.ROOT);

                    if (offlineUsers.contains(recipientLower)) {
                        continue;
                    }

                    FeedbackResult result = dispatchWithRetries(minecraft, recipient, payload);

                    switch (result) {
                        case DELIVERED:
                            deliveredThisMessage = true;
                            break;
                        case OFFLINE:
                            offlineUsers.add(recipientLower);
                            VetsLogger.debug(
                                    "Staff member {} is offline, skipping for remaining messages",
                                    recipient);
                            break;
                        case FAILED:
                            VetsLogger.warn(
                                    "Failed to deliver message to {} after {} attempts",
                                    recipient,
                                    MAX_DISPATCH_ATTEMPTS);
                            break;
                    }

                    // Wynntils command queue handles rate-limiting between sends
                }

                if (deliveredThisMessage) {
                    deliveredAnyMessageToAnyone = true;
                }
            }

            if (!deliveredAnyMessageToAnyone) {
                // Every recipient was offline or never replied.
                DispatchCoordinator.showNoRecipientsWarning(
                        DispatchCoordinator.NoRecipientsCause.NOBODY_HERE);
            }
        } catch (Exception e) {
            VetsLogger.warn("Failed to dispatch staff /v broadcast batch: {}", e.getMessage());
            // Drain remaining messages to avoid retrying a failed batch indefinitely
            while (DispatchCoordinator.MESSAGE_QUEUE.poll() != null) {
                // drained
            }
            // The staff feed could not be read (fetchOnlineStaffUsernames throws on any
            // transport failure).
            DispatchCoordinator.showNoRecipientsWarning(
                    DispatchCoordinator.NoRecipientsCause.API_UNREACHABLE);
        }
    }

    // ──────────────────────────── Single-message dispatch ────────────────────────────

    private enum FeedbackResult {
        DELIVERED,
        OFFLINE,
        FAILED
    }

    /**
     * Attempts to send a single /msg to one recipient with retries.
     * Returns the outcome so the caller can track offline users and delivery status.
     */
    private static FeedbackResult dispatchWithRetries(
            Minecraft minecraft, String recipient, String payload) {
        for (int attempt = 1; attempt <= MAX_DISPATCH_ATTEMPTS; attempt++) {
            FeedbackResult result = tryDispatchOnce(minecraft, recipient, payload);

            if (result == FeedbackResult.DELIVERED || result == FeedbackResult.OFFLINE) {
                return result;
            }

            // FAILED (no feedback in time, or the send was not confirmed) — retry after a delay
            if (attempt < MAX_DISPATCH_ATTEMPTS) {
                VetsLogger.debug(
                        "No /msg feedback for {} attempt {}. Retrying...", recipient, attempt);
                DispatchCoordinator.sleepQuietly(INTER_SEND_DELAY_MS);
            }
        }

        return FeedbackResult.FAILED;
    }

    /**
     * Sends a single /msg command and waits for the server's feedback to determine the result.
     * Because dispatch is single-threaded, only one awaiting suppression exists at a time.
     */
    private static FeedbackResult tryDispatchOnce(
            Minecraft minecraft, String recipient, String payload) {
        AtomicBoolean commandSent = new AtomicBoolean(false);
        AtomicBoolean skippedSelf = new AtomicBoolean(false);
        CountDownLatch submitted = new CountDownLatch(1);
        String recipientLower = recipient.toLowerCase(Locale.ROOT);

        minecraft.execute(
                () -> {
                    try {
                        LocalPlayer player = minecraft.player;
                        if (player == null || player.connection == null) {
                            return;
                        }

                        if (DispatchCoordinator.isSelfRecipient(recipient, player)) {
                            skippedSelf.set(true);
                            return;
                        }

                        synchronized (SUPPRESSION_ACK_LOCK) {
                            queueSuppression(recipient, payload);
                            awaitingSuppression = new AwaitingSuppression(recipientLower, payload);
                        }

                        Handlers.Command.queueCommand("msg " + recipient + " " + payload);
                        commandSent.set(true);
                    } finally {
                        submitted.countDown();
                    }
                });

        try {
            if (!submitted.await(2, TimeUnit.SECONDS)) {
                return FeedbackResult.FAILED;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return FeedbackResult.FAILED;
        }

        if (skippedSelf.get()) {
            clearAwaitingIfMatches(recipientLower, payload);
            return FeedbackResult.DELIVERED;
        }

        if (!commandSent.get()) {
            clearAwaitingIfMatches(recipientLower, payload);
            return FeedbackResult.FAILED;
        }

        return waitForFeedback(recipientLower, payload);
    }

    /**
     * Blocks until the suppression system signals that server feedback was received
     * (delivered or offline), or until {@link #SUPPRESSION_WAIT_MS} passes or the wait is
     * interrupted (FAILED).
     */
    private static FeedbackResult waitForFeedback(String usernameLower, String lockPayload) {
        long deadlineMs = System.currentTimeMillis() + SUPPRESSION_WAIT_MS;

        synchronized (SUPPRESSION_ACK_LOCK) {
            while (true) {
                AwaitingSuppression awaiting = awaitingSuppression;
                if (awaiting != null
                        && awaiting.matches(usernameLower, lockPayload)
                        && awaiting.resultReady) {
                    awaitingSuppression = null;
                    return awaiting.offline ? FeedbackResult.OFFLINE : FeedbackResult.DELIVERED;
                }

                long remainingMs = deadlineMs - System.currentTimeMillis();
                if (remainingMs <= 0) {
                    clearAwaitingIfMatches(usernameLower, lockPayload);
                    return FeedbackResult.FAILED;
                }

                try {
                    SUPPRESSION_ACK_LOCK.wait(remainingMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    clearAwaitingIfMatches(usernameLower, lockPayload);
                    return FeedbackResult.FAILED;
                }
            }
        }
    }

    private static void clearAwaitingIfMatches(String usernameLower, String lockPayload) {
        synchronized (SUPPRESSION_ACK_LOCK) {
            AwaitingSuppression awaiting = awaitingSuppression;
            if (awaiting != null && awaiting.matches(usernameLower, lockPayload)) {
                awaitingSuppression = null;
            }
        }
    }

    // ──────────────────────────── Suppression (direct caller: DispatchCoordinator)
    // ────────────────────────────

    /**
     * Reached from {@link org.wynnvets.mixin.client.chat.ChatLogMixin ChatLogMixin} on the render
     * thread for incoming chat messages that reach its system-message hooks
     * ({@code ChatComponent#addServerSystemMessage} and {@code #addClientSystemMessage}) without
     * being cancelled by an earlier suppression step in them. Matches outbound /msg echo lines and
     * offline-player errors, suppresses them from display, and signals the dispatch thread so it
     * can proceed strategically.
     *
     * <p>Checks, in the order the code tries them:</p>
     * <ol>
     *   <li>Offline guidance — within a short window after an offline-recipient error,
     *       the server's follow-up guidance lines ("be sure to use exact names..." and
     *       similar) are suppressed outright. Nothing is signalled.</li>
     *   <li>Payload echo — the normalised payload is looked for as a plain substring,
     *       then as a censored variant (Wynncraft's profanity filter can replace
     *       characters with {@code *}), then as a token subsequence. Any of the three
     *       counts only if the line also names the recipient or carries the 🔐 lock
     *       prefix.</li>
     *   <li>Lock prefix + recipient with no payload match — e.g. when Wynntils
     *       rewrites coordinates in the echo Component.</li>
     *   <li>An offline-recipient error naming the recipient. A line that matches here
     *       is signalled as offline, whatever else it matched, and opens the
     *       offline-guidance window.</li>
     * </ol>
     *
     * <p>Items 2 to 4 are tried against each pending suppression in turn, oldest
     * first; the first entry that any of them matches is consumed, with its duplicates,
     * and signalled.</p>
     *
     * @param message    the whole line
     * @param serverText its text if the server wrote it, else {@code null}
     *     ({@link org.wynnvets.chat.ChatChannels#serverText ChatChannels.serverText}). Items 1 and
     *     4 read only this, so a player's line cannot mark a recipient offline
     */
    public static boolean shouldSuppressFeedback(String message, String serverText) {
        if (message == null || message.isEmpty()) {
            cleanupExpired();
            return false;
        }

        long now = System.currentTimeMillis();
        String lower = message.toLowerCase(Locale.ROOT);
        String serverLower = serverText == null ? "" : serverText.toLowerCase(Locale.ROOT);
        String lockPrefixLower = DispatchCoordinator.LOCK_PREFIX.toLowerCase(Locale.ROOT);

        if (now <= suppressOfflineGuidanceUntilMs && isOfflineGuidanceMessage(serverLower)) {
            return true;
        }

        Iterator<PendingSuppression> iterator = PENDING_SUPPRESSIONS.iterator();
        while (iterator.hasNext()) {
            PendingSuppression pending = iterator.next();

            if (now - pending.createdAtMs > SUPPRESSION_TTL_MS) {
                iterator.remove();
                continue;
            }

            boolean payloadEchoMatch = containsNormalizedPayload(message, pending.lockPayload);
            boolean recipientMatch = isOutboundRecipientTarget(lower, pending.usernameLower);
            boolean lockPrefixPresent = lower.contains(lockPrefixLower);
            boolean isDirectMessageEcho = payloadEchoMatch && (recipientMatch || lockPrefixPresent);

            // Fallback: if payload comparison fails (e.g. Wynntils rewrites coordinates
            // in the Component before we see it), still accept when both the lock prefix
            // and the expected recipient are present. The 🔐 prefix marks all VetsMod
            // /v traffic, incoming included, so it does not by itself identify our own
            // echo; the recipient check (the name after the private-message separator)
            // is what is meant to.
            if (!isDirectMessageEcho && lockPrefixPresent && recipientMatch) {
                isDirectMessageEcho = true;
            }

            boolean isOfflineRecipientError =
                    isOfflineRecipientMessage(serverLower, pending.usernameLower);

            if (!isDirectMessageEcho && !isOfflineRecipientError) {
                continue;
            }

            iterator.remove();
            removeDuplicateSuppressions(pending);

            if (isOfflineRecipientError) {
                suppressOfflineGuidanceUntilMs = now + OFFLINE_GUIDANCE_SUPPRESSION_WINDOW_MS;
            }

            signalFeedbackReceived(
                    pending.usernameLower, pending.lockPayload, isOfflineRecipientError);
            return true;
        }

        return false;
    }

    // ──────────────────────────── Suppression internals ────────────────────────────

    private static void queueSuppression(String username, String payload) {
        cleanupExpired();
        PENDING_SUPPRESSIONS.add(
                new PendingSuppression(
                        username.toLowerCase(Locale.ROOT), payload, System.currentTimeMillis()));
    }

    private static void removeDuplicateSuppressions(PendingSuppression matched) {
        Iterator<PendingSuppression> iterator = PENDING_SUPPRESSIONS.iterator();
        while (iterator.hasNext()) {
            PendingSuppression pending = iterator.next();
            if (pending.usernameLower.equals(matched.usernameLower)
                    && pending.lockPayload.equals(matched.lockPayload)) {
                iterator.remove();
            }
        }
    }

    /**
     * Signals the dispatch thread that feedback was received for a pending message.
     * Distinguishes between delivery confirmation and offline-user detection.
     */
    private static void signalFeedbackReceived(
            String usernameLower, String lockPayload, boolean isOffline) {
        synchronized (SUPPRESSION_ACK_LOCK) {
            AwaitingSuppression awaiting = awaitingSuppression;
            if (awaiting == null) {
                return;
            }

            if (awaiting.matches(usernameLower, lockPayload)) {
                awaiting.offline = isOffline;
                awaiting.resultReady = true;
                SUPPRESSION_ACK_LOCK.notifyAll();
            }
        }
    }

    // ──────────────────────────── Message matching ────────────────────────────

    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static boolean isOutboundRecipientTarget(String lowerMessage, String usernameLower) {
        int separatorIndex = lowerMessage.indexOf(PRIVATE_SEPARATOR_GLYPH);
        if (separatorIndex < 0) {
            return false;
        }

        int colonIndex = lowerMessage.indexOf(':', separatorIndex + 1);
        if (colonIndex <= separatorIndex) {
            return false;
        }

        String recipientSegment = lowerMessage.substring(separatorIndex + 1, colonIndex);
        return recipientSegment.contains(usernameLower);
    }

    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static boolean isOfflineRecipientMessage(String lowerMessage, String usernameLower) {
        return lowerMessage.startsWith(usernameLower + " is not online")
                || lowerMessage.startsWith(usernameLower + " is not currently online");
    }

    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static boolean isOfflineGuidanceMessage(String lowerMessage) {
        return lowerMessage.contains("be sure to use exact names, prediction does not work if")
                || lowerMessage.contains("the user is on a separate server");
    }

    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static boolean containsNormalizedPayload(String message, String payload) {
        if (message == null || message.isEmpty() || payload == null || payload.isEmpty()) {
            return false;
        }

        String normalizedMessage = normalizeForEchoComparison(message);
        String normalizedPayload = normalizeForEchoComparison(payload);
        if (normalizedPayload.isEmpty()) {
            return false;
        }

        if (normalizedMessage.contains(normalizedPayload)) {
            return true;
        }

        if (containsCensoredVariant(normalizedMessage, normalizedPayload)) {
            return true;
        }

        List<String> messageTokens = extractEchoTokens(normalizedMessage);
        List<String> payloadTokens = extractEchoTokens(normalizedPayload);
        if (messageTokens.isEmpty() || payloadTokens.isEmpty()) {
            return false;
        }

        return containsTokenSubsequence(messageTokens, payloadTokens);
    }

    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static List<String> extractEchoTokens(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        input.codePoints()
                .forEach(
                        cp -> {
                            if (Character.isLetterOrDigit(cp)) {
                                current.appendCodePoint(Character.toLowerCase(cp));
                            } else if (!current.isEmpty()) {
                                tokens.add(current.toString());
                                current.setLength(0);
                            }
                        });

        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }

        return tokens;
    }

    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static boolean containsTokenSubsequence(
            List<String> messageTokens, List<String> payloadTokens) {
        int messageIndex = 0;
        int payloadIndex = 0;

        while (messageIndex < messageTokens.size() && payloadIndex < payloadTokens.size()) {
            if (messageTokens.get(messageIndex).equals(payloadTokens.get(payloadIndex))) {
                payloadIndex++;
            }
            messageIndex++;
        }

        return payloadIndex == payloadTokens.size();
    }

    /**
     * Checks whether {@code message} contains a censored variant of {@code payload}.
     * Wynncraft's profanity filter replaces characters with {@code *}, so
     * "hello" might echo back as "h***o". This matches when every non-{@code *}
     * character in the candidate region equals the corresponding payload character.
     */
    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static boolean containsCensoredVariant(String message, String payload) {
        if (payload.isEmpty()) {
            return false;
        }

        int payloadLen = payload.length();

        outer:
        for (int start = 0; start <= message.length() - payloadLen; start++) {
            for (int i = 0; i < payloadLen; i++) {
                char mc = message.charAt(start + i);
                char pc = payload.charAt(i);
                if (mc != '*' && mc != pc) {
                    continue outer;
                }
            }
            return true;
        }

        return false;
    }

    /**
     * Reduces a chat line to the lowercase run of visible characters, so an
     * outbound {@code /msg} can be compared against the server's echo of it.
     *
     * <p><b>Deliberately wider than
     * {@link org.wynnvets.chat.PillCodec#isCustomGlyph(int)
     * PillCodec.isCustomGlyph}.</b> On top of {@code PRIVATE_USE} it drops
     * {@code CONTROL}, {@code FORMAT}, {@code SURROGATE}, unassigned codepoints
     * with no plane bound, and all whitespace. That also drops what the canonical
     * predicate keeps outside the BMP: unassigned codepoints in the planes
     * Unicode allocates in, such as an emoji newer than the JDK. The echo comes back
     * re-wrapped, re-spaced and re-badged, so anything invisible has to go before
     * the two sides can be compared at all. Pinned by
     * {@code MessageFanoutDispatcherTest.normalize_stripsUnassignedCodepointsInsideTheBmpToo},
     * which is the one case that discriminates the bound.</p>
     */
    // Package-private for unit tests. See MessageFanoutDispatcherTest.
    static String normalizeForEchoComparison(String input) {
        StringBuilder normalized = new StringBuilder(input.length());
        input.codePoints()
                .forEach(
                        cp -> {
                            int type = Character.getType(cp);
                            if (Character.isWhitespace(cp)
                                    || type == Character.PRIVATE_USE
                                    || type == Character.CONTROL
                                    || type == Character.FORMAT
                                    || type == Character.SURROGATE
                                    || type == Character.UNASSIGNED) {
                                return;
                            }

                            normalized.appendCodePoint(Character.toLowerCase(cp));
                        });
        return normalized.toString();
    }

    private static void cleanupExpired() {
        long now = System.currentTimeMillis();
        Iterator<PendingSuppression> iterator = PENDING_SUPPRESSIONS.iterator();
        while (iterator.hasNext()) {
            PendingSuppression pending = iterator.next();
            if (now - pending.createdAtMs > SUPPRESSION_TTL_MS) {
                iterator.remove();
            }
        }
    }

    // ──────────────────────────── Internal records ────────────────────────────

    private record PendingSuppression(String usernameLower, String lockPayload, long createdAtMs) {}

    private static final class AwaitingSuppression {
        private final String usernameLower;
        private final String lockPayload;
        private boolean offline;
        private boolean resultReady;

        private AwaitingSuppression(String usernameLower, String lockPayload) {
            this.usernameLower = usernameLower;
            this.lockPayload = lockPayload;
        }

        private boolean matches(String otherUsernameLower, String otherLockPayload) {
            return this.usernameLower.equals(otherUsernameLower)
                    && this.lockPayload.equals(otherLockPayload);
        }
    }
}
