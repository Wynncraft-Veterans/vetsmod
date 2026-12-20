package org.wynnvets.util;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;

/**
 * The mod's shared HTTP transport: one {@link HttpClient}, and the two bounded ways to read an
 * answer, {@link #text()} and {@link #bytesWithin}.
 *
 * <p><b>Never close the client {@link #standard()} returns:</b> no {@code close()},
 * {@code shutdown()} or {@code shutdownNow()}, and no try-with-resources, which Java allows
 * because {@link HttpClient} is {@link AutoCloseable}. A closed client refuses every new request
 * for good, so one call would end the HTTP of every subsystem that shares it until the game
 * restarts.</p>
 *
 * <p>{@link org.wynnvets.mwe.anni.zone.AnniZone AnniZone} and
 * {@link org.wynnvets.api.WsClient WsClient} keep clients of their own, with a 10 s connect
 * timeout and no pinned HTTP version.</p>
 */
public final class HttpClients {

    /** Many times the largest answer any endpoint the mod reads gives. */
    // Package-private for unit tests. See HttpClientsTest.
    static final int MAX_TEXT_BYTES = 16 << 20;

    private static final HttpClient STANDARD =
            HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();

    /**
     * The one client: {@code HTTP_1_1}, a 5 s connect timeout and every other setting at its
     * default, so it does not follow redirects. Every call returns the same instance.
     */
    public static HttpClient standard() {
        return STANDARD;
    }

    /**
     * The body handler for an answer read as text, in place of
     * {@link HttpResponse.BodyHandlers#ofString()}: the same, but an answer of over
     * {@link #MAX_TEXT_BYTES} bytes fails the exchange, so that none can use up the game's memory.
     */
    public static HttpResponse.BodyHandler<String> text() {
        return answer ->
                new Capped<>(HttpResponse.BodyHandlers.ofString().apply(answer), MAX_TEXT_BYTES);
    }

    /** Passes a body on until it is over a size, and then fails it. */
    private static final class Capped<T> implements HttpResponse.BodySubscriber<T> {

        private final HttpResponse.BodySubscriber<T> body;
        private long left;
        private Flow.Subscription subscription;

        Capped(HttpResponse.BodySubscriber<T> body, long max) {
            this.body = body;
            this.left = max;
        }

        @Override
        public CompletionStage<T> getBody() {
            return body.getBody();
        }

        @Override
        public void onSubscribe(Flow.Subscription subscription) {
            this.subscription = subscription;
            body.onSubscribe(subscription);
        }

        @Override
        public void onNext(List<ByteBuffer> part) {
            for (ByteBuffer buffer : part) left -= buffer.remaining();
            if (left >= 0) {
                body.onNext(part);
            } else {
                subscription.cancel();
                body.onError(new IOException("the answer is too long"));
            }
        }

        @Override
        public void onError(Throwable failure) {
            body.onError(failure);
        }

        @Override
        public void onComplete() {
            body.onComplete();
        }
    }

    /**
     * Sends {@code request} over {@link #standard()} and waits at most {@code within} for the whole
     * answer, body included. A request's own timeout ends when the headers arrive, so alone it
     * would let a slow body run on; an exchange that takes longer is cancelled. Only an answer that
     * {@code wanted} accepts, from its status and headers, has its body read: any other's is
     * discarded unread.
     *
     * @param request the request
     * @param wanted whether an answer's body is read
     * @param within how long the whole exchange may take
     * @return the answer, its body {@code null} unless {@code wanted} accepted it
     * @throws IOException when the exchange fails, takes longer than {@code within}, or the thread
     *     is interrupted
     */
    public static HttpResponse<byte[]> bytesWithin(
            HttpRequest request, Predicate<HttpResponse.ResponseInfo> wanted, Duration within)
            throws IOException {
        CompletableFuture<HttpResponse<byte[]>> exchange =
                STANDARD.sendAsync(
                        request,
                        answer ->
                                wanted.test(answer)
                                        ? HttpResponse.BodySubscribers.ofByteArray()
                                        : HttpResponse.BodySubscribers.replacing(null));
        try {
            return exchange.get(within.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            exchange.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("interrupted reading " + request.uri(), e);
        } catch (TimeoutException e) {
            exchange.cancel(true);
            throw new IOException(request.uri() + " took over " + within, e);
        } catch (ExecutionException e) {
            throw new IOException(request.uri() + " failed", e.getCause());
        }
    }

    private HttpClients() {}
}
