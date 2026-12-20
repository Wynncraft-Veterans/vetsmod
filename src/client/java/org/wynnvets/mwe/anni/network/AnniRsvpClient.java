package org.wynnvets.mwe.anni.network;

import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.TimeUnit;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Client for the {@code anni_rsvp} frame behind {@code /wv anni rsvp}. Works as
 * {@link AnniQueryClient} does, with the same reply-pairing risk for two RSVPs sent close together,
 * and resolves to an {@link Ack}, or to {@code null} at the deadline.
 */
public final class AnniRsvpClient {

    /** Deadline for the round trip. temporary-server forwards the write to vets-anni with a 5 s
     *  timeout per phase of the HTTP request ({@code ANNI_SNAPSHOT_REQUEST_TIMEOUT_SECONDS}), so
     *  8 s covers the usual case but not the slowest one the server can take. */
    private static final long ACK_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(8);

    private static final ConcurrentLinkedDeque<CompletableFuture<Ack>> pending =
            new ConcurrentLinkedDeque<>();

    /** The last {@code hard} / {@code soft} / {@code revoke} sent, for {@code rsvpDump}. */
    private static volatile String lastAttemptedNotice;

    /** Last completed ack, for {@code rsvpDump}. Null until the first. */
    private static volatile Ack lastAck;

    private AnniRsvpClient() {}

    /** Sends an {@code anni_rsvp} frame.
     *
     *  @param notice {@code hard}, {@code soft} or {@code revoke} */
    public static CompletableFuture<Ack> send(String notice) {
        lastAttemptedNotice = notice;
        CompletableFuture<Ack> future = new CompletableFuture<>();
        pending.addLast(future);
        boolean dispatched = AnniWsSender.sendAnniRsvp(notice);
        if (!dispatched) {
            pending.remove(future);
            Ack ack = new Ack(false, "not connected");
            lastAck = ack;
            future.complete(ack);
            return future;
        }
        // The exceptionally stage resolves to null at the deadline; see AnniQueryClient.query.
        return future.orTimeout(ACK_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .exceptionally(
                        ex -> {
                            pending.remove(future);
                            return null;
                        });
    }

    /** Called by {@link AnniWsHandler} for every received
     *  {@code anni_rsvp_response} frame. */
    public static void onResponse(JsonObject json) {
        CompletableFuture<Ack> head = pending.pollFirst();
        if (head == null) {
            VetsLogger.debug("anni_rsvp_response with empty queue: {}", json);
            return;
        }
        Ack ack = parseAck(json);
        lastAck = ack;
        head.complete(ack);
    }

    /**
     * Reads an {@code anni_rsvp_response} frame: {@code status} ({@code ok} or anything else,
     * a missing one counting as an error), the optional {@code detail} and the optional string
     * {@code result}. Each optional field reads as {@code null} when absent, JSON null or not
     * a string, which is what an older server sends for {@code result}.
     */
    // Package-private for unit tests. See AnniRsvpClientTest.
    static Ack parseAck(JsonObject json) {
        String status = optionalString(json, "status");
        return new Ack(
                "ok".equals(status),
                optionalString(json, "detail"),
                optionalString(json, "result"));
    }

    private static String optionalString(JsonObject json, String key) {
        return json.has(key)
                        && json.get(key).isJsonPrimitive()
                        && json.get(key).getAsJsonPrimitive().isString()
                ? json.get(key).getAsString()
                : null;
    }

    /**
     * Server ack: the {@code ok} flag, an optional human-readable {@code detail} surfaced from
     * vets-anni on failure (e.g. "RSVP is closed (within 90 min of anni)"), and an optional
     * {@code result} on success: {@code "recorded"}, {@code "withdrawn"} or
     * {@code "nothing_to_withdraw"} (a revoke with no active RSVP). {@code result} is
     * {@code null} from a server that predates the field.
     */
    public record Ack(boolean ok, String detail, String result) {
        /** An ack with no {@code result}, as an older server or a local failure gives. */
        public Ack(boolean ok, String detail) {
            this(ok, detail, null);
        }
    }

    /** {@code /wv debug trigger rsvpDump}: logs the auth state, the number of RSVPs in flight, the
     *  last attempt and ack, and the snapshot's {@code rsvp} block. */
    public static void debugDump() {
        VetsLogger.info("--- rsvpDump ---");
        VetsLogger.info(
                "authenticated_this_session={} pending={} last_attempt={} last_ack={}",
                GuildStateManager.isAuthenticatedThisSession(),
                pending.size(),
                lastAttemptedNotice,
                lastAck);
        AnniSnapshot snap = AnniSnapshotCache.latest();
        if (snap == null) {
            VetsLogger.info("snapshot=null");
            return;
        }
        AnniSnapshot.Rsvp r = snap.rsvp();
        if (r == null) {
            VetsLogger.info("snapshot.rsvp=null (no active RSVP)");
        } else {
            VetsLogger.info(
                    "snapshot.rsvp.notice={} updated_at={} revoked={}",
                    r.notice(),
                    r.updatedAt(),
                    r.revoked());
        }
    }
}
