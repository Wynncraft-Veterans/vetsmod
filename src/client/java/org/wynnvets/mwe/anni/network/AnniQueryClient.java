package org.wynnvets.mwe.anni.network;

import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.TimeUnit;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Client for the {@code anni_query} pull: {@link #query()} sends the frame and queues a future,
 * and {@link #onResponse(JsonObject)} resolves the head of the queue.
 *
 * <p>The anni frames carry no request id, so this client, {@link AnniRsvpClient} and
 * {@link AnniScrollspotClient} pair replies with requests by order alone. temporary-server answers
 * a socket's frames in the order they were sent, so the pairing holds as long as every reply
 * arrives before its deadline. A lost or late reply, or two concurrent calls whose frames go out
 * in the opposite order to their futures, shifts the replies that follow onto a neighbour's
 * future, until the queue drains or a deadline drops the future left over. Each call sends its own
 * frame; nothing coalesces them.</p>
 *
 * <p>A non-null snapshot also goes to {@link AnniSnapshotCache#update(AnniSnapshot)}, so a pull
 * refreshes the same surfaces as a push. A null one never clears the cache.</p>
 */
public final class AnniQueryClient {

    /** Deadline after which {@link #query()}'s future resolves {@code null}. temporary-server
     *  gives its own fetch 3 s ({@code ANNI_QUERY_FETCH_TIMEOUT_SECONDS}); the rest is for the
     *  round trip. */
    private static final long QUERY_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(8);

    private static final ConcurrentLinkedDeque<CompletableFuture<AnniSnapshot>> pendingQueries =
            new ConcurrentLinkedDeque<>();

    private AnniQueryClient() {}

    /**
     * Asks temporary-server for the snapshot of the account this session authenticated.
     *
     * <p>Completes with {@code null} when the socket is down, when the server has no snapshot (an
     * unauthenticated session, or a player vets-anni doesn't know), and after 8 seconds. The
     * reply's {@code stale} flag, set when vets-anni didn't answer and the server sent its cached
     * copy, is ignored: any snapshot counts as current.</p>
     */
    public static CompletableFuture<AnniSnapshot> query() {
        CompletableFuture<AnniSnapshot> future = new CompletableFuture<>();
        pendingQueries.addLast(future);
        boolean dispatched = AnniWsSender.sendAnniQuery();
        if (!dispatched) {
            // Nothing was sent, so drop the future before the next reply can land on it.
            pendingQueries.remove(future);
            future.complete(null);
            return future;
        }
        // Return the exceptionally stage, not the future: orTimeout fails the future at the
        // deadline, and the stage turns that into null.
        return future.orTimeout(QUERY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .exceptionally(
                        ex -> {
                            pendingQueries.remove(future);
                            return null;
                        });
    }

    /** Called by {@link AnniWsHandler} for every received
     *  {@code anni_query_response} frame. */
    public static void onResponse(JsonObject json) {
        CompletableFuture<AnniSnapshot> head = pendingQueries.pollFirst();
        if (head == null) {
            VetsLogger.debug(
                    "anni_query_response with empty queue: error={}",
                    json.has("error") ? json.get("error") : "n/a");
            return;
        }
        AnniSnapshot snapshot = null;
        if (json.has("snapshot") && !json.get("snapshot").isJsonNull()) {
            try {
                snapshot = AnniSnapshot.fromJson(json.getAsJsonObject("snapshot"));
            } catch (Exception e) {
                VetsLogger.warn("anni_query_response parse failed: {}", e.getMessage());
                snapshot = null;
            }
        }
        if (snapshot != null) {
            // Before completing, so the caller's continuation sees the cache already updated.
            AnniSnapshotCache.update(snapshot);
        }
        head.complete(snapshot);
    }
}
