package org.wynnvets.mwe.anni.network;

import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.TimeUnit;
import org.wynnvets.logging.VetsLogger;

/**
 * Client for the {@code anni_scrollspot_set} host write behind
 * {@code /wv debug tree anni scrollspot}. Works as {@link AnniQueryClient} does, with the same
 * reply-pairing risk, and resolves to an {@link Ack}, or to {@code null} at the deadline.
 */
public final class AnniScrollspotClient {

    /** Deadline for the round trip, for the same reason as {@link AnniRsvpClient}'s. */
    private static final long ACK_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(8);

    private static final ConcurrentLinkedDeque<CompletableFuture<Ack>> pending =
            new ConcurrentLinkedDeque<>();

    private AnniScrollspotClient() {}

    /** Set the local user's party's scroll spot. */
    public static CompletableFuture<Ack> set(int x, int y, int z) {
        return dispatch(x, y, z);
    }

    /** Clear the local user's party's scroll spot. */
    public static CompletableFuture<Ack> clear() {
        return dispatch(null, null, null);
    }

    private static CompletableFuture<Ack> dispatch(Integer x, Integer y, Integer z) {
        CompletableFuture<Ack> future = new CompletableFuture<>();
        pending.addLast(future);
        boolean dispatched = AnniWsSender.sendAnniScrollspotSet(x, y, z);
        if (!dispatched) {
            pending.remove(future);
            future.complete(new Ack(false, "not connected"));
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
     *  {@code anni_scrollspot_response} frame. */
    public static void onResponse(JsonObject json) {
        CompletableFuture<Ack> head = pending.pollFirst();
        if (head == null) {
            VetsLogger.debug("anni_scrollspot_response with empty queue: {}", json);
            return;
        }
        String status =
                json.has("status") && !json.get("status").isJsonNull()
                        ? json.get("status").getAsString()
                        : "error";
        String detail =
                json.has("detail") && !json.get("detail").isJsonNull()
                        ? json.get("detail").getAsString()
                        : null;
        head.complete(new Ack("ok".equals(status), detail));
    }

    /** Server ack — {@code ok} flag + optional human-readable {@code detail}
     *  surfaced from vets-anni on failure (e.g. "only the party host can set
     *  scroll_spot"). */
    public record Ack(boolean ok, String detail) {}
}
