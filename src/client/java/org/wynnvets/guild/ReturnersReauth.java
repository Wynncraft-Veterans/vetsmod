package org.wynnvets.guild;

import java.util.concurrent.atomic.AtomicInteger;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.TickDelays;

/**
 * Re-sends the auth frame when the player joins Returners mid-session, so the server's session
 * picks up the member tier.
 *
 * <p>temporary-server fixes a session's tier when it handles the auth frame, and vetsmod otherwise
 * sends that frame only when the inbound socket connects. A waitlister who joins Returners
 * mid-session would keep the waitlist tier until the next connection, and the server would refuse
 * their world-queue {@code /g}. dazebot resolves the tier from Discord roles on every auth and
 * grants the member role within its 2 to 5 minute role-sync loops, so there is one attempt at the
 * join and one {@link #RETRY_DELAY_MS} later, each only while the tier is not yet
 * {@code member}.</p>
 *
 * <p>A failed frame ends the server's session. The first attempt keeps a
 * {@linkplain #isTransient transient} failure out of chat, since the retry is still to come; the
 * retry reports any failure, so a session it lost does not go unnoticed.</p>
 *
 * <p>Everything here runs on the client thread. The predicates, the window and the fence touch no
 * Minecraft or Wynntils class, so that they can be unit-tested.</p>
 */
final class ReturnersReauth {

    /** How long after the join the retry runs: past the slow end of dazebot's 2 to 5 minute
     *  role-sync loops. */
    // Package-private for unit tests. See ReturnersReauthTest.
    static final long RETRY_DELAY_MS = 330_000L;

    /** How long after the retry the join's re-auth still counts as in progress: time for the
     *  retry's ack to come back. */
    private static final long ACK_GRACE_MS = 30_000L;

    private static final AtomicInteger generation = new AtomicInteger();

    /** When {@link #isInProgress()} ends, or 0 when no join has happened on this connection. */
    private static volatile long inProgressUntilMs = 0L;

    private ReturnersReauth() {}

    /** Whether an attempt should send the auth frame. An empty tier (not authenticated) counts as
     *  not member. */
    static boolean shouldReauth(
            boolean hasKey, boolean socketUp, String tier, boolean keyRejected) {
        return hasKey && socketUp && !keyRejected && !UnlockManager.TIER_MEMBER.equals(tier);
    }

    /** Whether an auth failure means temporary-server could not get dazebot's answer, rather than
     *  that the key is bad. Such a detail starts {@code auth rejected: introspection}. */
    static boolean isTransient(String detail) {
        return detail != null && detail.startsWith("auth rejected: introspection");
    }

    /** The count of {@link #reset()}s, for {@link #fenced}. */
    // Package-private for unit tests. See ReturnersReauthTest.
    static int generation() {
        return generation.get();
    }

    /** Wraps {@code body} so it runs only if no {@link #reset()} has come since
     *  {@code generation} was read from {@link #generation()}. */
    // Package-private for unit tests. See ReturnersReauthTest.
    static Runnable fenced(int generation, Runnable body) {
        return () -> {
            if (generation == ReturnersReauth.generation.get()) {
                body.run();
            } else {
                VetsLogger.debug("ReturnersReauth: dropped a retry from before a disconnect");
            }
        };
    }

    /** Drops any scheduled retry and closes the in-progress window, on disconnect. */
    static void reset() {
        generation.incrementAndGet();
        inProgressUntilMs = 0L;
    }

    /** Whether the player joined Returners on this connection and the retry, or its ack, may still
     *  raise their tier to {@code member}. */
    static boolean isInProgress() {
        return inProgressAt(System.currentTimeMillis(), inProgressUntilMs);
    }

    // Package-private for unit tests. See ReturnersReauthTest.
    static boolean inProgressAt(long nowMs, long untilMs) {
        return nowMs < untilMs;
    }

    /** The end of the window a Returners join at {@code joinedAtMs} opens. */
    // Package-private for unit tests. See ReturnersReauthTest.
    static long windowEnd(long joinedAtMs) {
        return joinedAtMs + RETRY_DELAY_MS + ACK_GRACE_MS;
    }

    // Package-private for unit tests. See ReturnersReauthTest.
    static void openWindowUntil(long untilMs) {
        inProgressUntilMs = untilMs;
    }

    /** Makes the first attempt and schedules the retry. */
    static void onJoinedReturners() {
        openWindowUntil(windowEnd(System.currentTimeMillis()));
        attempt(false);
        TickDelays.runAfter(
                RETRY_DELAY_MS,
                "Returners re-auth retry",
                fenced(
                        generation(),
                        () -> {
                            // Ticks can run late: end the window a grace after the retry itself.
                            openWindowUntil(System.currentTimeMillis() + ACK_GRACE_MS);
                            attempt(true);
                        }));
    }

    private static void attempt(boolean retry) {
        if (!GuildLifecycle.enteredWorld || (retry && !GuildStateManager.isReturners())) {
            return;
        }
        String tier = UnlockManager.currentTier();
        if (!shouldReauth(
                UnlockManager.hasStoredKey(),
                V1ApiManager.isInboundConnected(),
                tier,
                UnlockManager.keyRejectedByAuthAck())) {
            return;
        }
        VetsLogger.info(
                "Joined Returners with auth tier '{}'; re-sending the auth frame{}",
                tier,
                retry ? " (retry)" : "");
        UnlockManager.reauth(!retry);
    }
}
