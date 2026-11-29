package org.wynnvets.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;

/**
 * Manages a single WebSocket connection with automatic reconnection.
 *
 * <p>Used for both the inbound and outbound v1 API endpoints. The inbound
 * connection sends messages and receives acknowledgements; the outbound
 * connection passively receives messages from the server.</p>
 */
public class WsClient implements WebSocket.Listener {

    private static final long RECONNECT_DELAY_MS = 3000;
    private static final long PING_INTERVAL_MS = 30000;

    /** The WebSocket factory every {@code WsClient} shares. One per instance meant two per
     *  server join, none of them released; one shared client removes that without touching
     *  {@link #close()}. Deliberately not {@link org.wynnvets.util.HttpClients HttpClients}'
     *  shared client, whose class doc says why. Never close or shut it down: every later
     *  {@code WsClient} connects through it. */
    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    /** Serialises outgoing frames. Unlike {@link Json#GSON} it keeps null members, so a
     *  frame can send an explicit JSON null, as the scroll-spot clear's {@code scroll_spot}
     *  does (temporary-server protocol §1.12). HTML-escaping stays at its default, so every
     *  frame without a null is byte-identical to before. A builder's
     *  {@code addProperty(key, (String) null)} now reaches the wire as {@code null}. */
    private static final Gson FRAME_GSON = new GsonBuilder().serializeNulls().create();

    private final URI uri;
    private final String label;
    private final Consumer<JsonObject> messageHandler;
    private final AtomicReference<WebSocket> wsRef = new AtomicReference<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicBoolean connecting = new AtomicBoolean(false);
    private final AtomicBoolean pingScheduled = new AtomicBoolean(false);

    /** Many times the largest frame either socket carries. */
    // Package-private for unit tests. See WsClientLossTest.
    static final int MAX_TEXT_CHARS = 4 << 20;

    private final StringBuilder textBuffer = new StringBuilder();

    /** Whether the frame now arriving is over {@link #MAX_TEXT_CHARS}, and so is dropped. */
    private boolean textTooLong;

    private final ScheduledExecutorService scheduler;
    private volatile Runnable onConnectCallback;
    private volatile LongConsumer onLostCallback;

    /** Counts the sockets this client has installed; the current socket's number is
     *  {@link #generation()}. Read with {@link #wsRef} under {@link #installLock}, so a lost
     *  socket is reported with its own number. */
    private final AtomicLong generation = new AtomicLong();

    private final Object installLock = new Object();

    /** How many reconnects this client has scheduled. */
    private final AtomicInteger reconnectsScheduled = new AtomicInteger();

    /** The last socket whose close or error arrived while it was not the current socket: one
     *  {@link #installSocket} has yet to install, or a stale one (harmless, never installed
     *  again). Read and written under {@link #installLock}. */
    private WebSocket lostBeforeInstall;

    /** A socket and the sender that serialises its writes. */
    private record SocketSender(WebSocket ws, SerializedSender sender) {}

    /** The current socket's sender, replaced the first time a send meets a new socket (see
     *  {@link #senderFor}). */
    private volatile SocketSender socketSender;

    /**
     * @param uri            the WebSocket endpoint URI
     * @param label          a human-readable label for logging
     * @param messageHandler callback invoked on each complete JSON text frame
     */
    public WsClient(URI uri, String label, Consumer<JsonObject> messageHandler) {
        this.uri = uri;
        this.label = label;
        this.messageHandler = messageHandler;
        this.scheduler =
                Executors.newSingleThreadScheduledExecutor(
                        r -> {
                            Thread t = new Thread(r, "VetsMod-WS-" + label);
                            t.setDaemon(true);
                            return t;
                        });
    }

    /**
     * Sets a callback to be invoked every time the WebSocket (re)connects.
     * Used by {@link V1ApiManager} to re-send the auth and registration frames, and run
     * its post-connect listeners, after each (re)connect.
     */
    public void setOnConnectCallback(Runnable callback) {
        this.onConnectCallback = callback;
    }

    /**
     * Sets a callback invoked with a socket's {@link #generation()} when that socket is lost:
     * it closed or failed while it was the current socket, or a newer socket replaced it. Not
     * invoked by {@link #close()}. Runs on the thread that reports the loss, before the
     * reconnect is scheduled. Used by {@link V1ApiManager} to fail the acks still waiting on
     * that socket, which can never arrive on another.
     */
    public void setOnLostCallback(LongConsumer callback) {
        this.onLostCallback = callback;
    }

    /** How many reconnects this client has scheduled, for tests: a lost socket must schedule
     *  exactly one, and a stale socket's late close none. */
    // Package-private for unit tests. See WsClientLossTest.
    int reconnectsScheduled() {
        return reconnectsScheduled.get();
    }

    /** The number of the current socket: 1 for the first this client installed, one more for
     *  each after. 0 before the first. */
    public long generation() {
        return generation.get();
    }

    /** Opens the WebSocket connection. Safe to call multiple times. */
    public void connect() {
        if (closed.get()) return;
        if (!connecting.compareAndSet(false, true)) return;

        HTTP_CLIENT
                .newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .buildAsync(uri, this)
                .whenComplete(
                        (ws, ex) -> {
                            connecting.set(false);
                            if (ex != null) {
                                VetsLogger.debug(
                                        "[{}] WebSocket connect failed: {}",
                                        label,
                                        ex.getMessage());
                                scheduleReconnect();
                            } else {
                                installSocket(ws);
                            }
                        });
    }

    /**
     * Makes {@code ws}, whose handshake just completed, the current socket, then starts the ping
     * and runs the on-connect callback. A socket it replaces is aborted and reported lost. A
     * socket that already closed or failed is not installed: the JDK can deliver its
     * {@code onClose} or {@code onError} before the handshake's future completes, when no
     * reconnect was scheduled for it, so it is aborted and a reconnect is scheduled here. Frames
     * it delivered before dying (an outbound hello, say) were still handled, so when no other
     * socket is current the loss hook runs too, with the current generation: nothing can have
     * been sent on the dead socket, and the hook clears what that server's frames set.
     */
    // Package-private for unit tests. See WsClientLossTest.
    void installSocket(WebSocket ws) {
        long installed = 0;
        WebSocket old = null;
        boolean deadOnArrival;
        boolean noneCurrent = false;
        synchronized (installLock) {
            deadOnArrival = lostBeforeInstall == ws || ws.isInputClosed();
            lostBeforeInstall = null;
            if (deadOnArrival) {
                noneCurrent = wsRef.get() == null;
                installed = generation.get();
            } else {
                installed = generation.incrementAndGet();
                old = wsRef.getAndSet(ws);
            }
        }
        if (deadOnArrival) {
            VetsLogger.debug("[{}] WebSocket closed before it was installed; reconnecting", label);
            try {
                ws.abort();
            } catch (Exception e) {
                VetsLogger.debug("[{}] Dead socket abort failed: {}", label, e.getMessage());
            }
            if (noneCurrent) {
                fireLost(installed);
            }
            scheduleReconnect();
            return;
        }
        if (old != null) {
            VetsLogger.warn(
                    "[{}] Replacing existing WebSocket connection (possible dual-connection)",
                    label);
            try {
                old.abort();
            } catch (Exception e) {
                VetsLogger.debug("[{}] Old connection abort failed: {}", label, e.getMessage());
            }
            fireLost(installed - 1);
        }
        // close() may have run while the handshake was in flight. It
        // sets closed before it clears wsRef, so once this socket is
        // installed either close() takes it or this check sees closed.
        if (closed.get()) {
            abandonLateSocket(ws);
            return;
        }
        VetsLogger.debug("[{}] WebSocket connected", label);
        if (!schedulePing()) {
            // close() ran after the check above, so this client is
            // closed: no callback either.
            abandonLateSocket(ws);
            return;
        }
        Runnable cb = onConnectCallback;
        if (cb != null) {
            try {
                cb.run();
            } catch (Exception e) {
                VetsLogger.debug("[{}] onConnect callback error: {}", label, e.getMessage());
            }
        }
    }

    /** Sends a JSON text frame without waiting for it: {@link #sendAsync} with the result
     *  ignored. Dropped silently if not connected. */
    public void send(JsonObject json) {
        sendAsync(json);
    }

    /**
     * Queues a JSON text frame on the current socket. Writes on one socket go out one at a
     * time in submit order ({@link SerializedSender}), so frames from different threads no
     * longer collide in the JDK socket's one-outstanding-send rule.
     *
     * @return completes {@code true} once the frame was handed to the socket (not a delivery
     *     receipt), and {@code false} when there is no socket, the write failed, or the socket's
     *     send queue was full
     */
    public CompletableFuture<Boolean> sendAsync(JsonObject json) {
        WebSocket ws = wsRef.get();
        if (ws == null) return CompletableFuture.completedFuture(false);
        return senderFor(ws).submit(toWire(json));
    }

    /** The text a frame is sent as ({@link #FRAME_GSON}). */
    // Package-private for unit tests. See V1ApiManagerFramesTest.
    static String toWire(JsonObject json) {
        return FRAME_GSON.toJson(json);
    }

    /** The sender for {@code ws}, made the first time a send meets it. A new socket gets a new
     *  sender, so the writes still queued for a dead one fail rather than replay on it. */
    private SerializedSender senderFor(WebSocket ws) {
        SocketSender current = socketSender;
        if (current != null && current.ws() == ws) return current.sender();
        synchronized (this) {
            current = socketSender;
            if (current == null || current.ws() != ws) {
                current =
                        new SocketSender(
                                ws, new SerializedSender(label, text -> ws.sendText(text, true)));
                socketSender = current;
            }
            return current.sender();
        }
    }

    /** Returns true if a WebSocket connection is currently open. */
    public boolean isConnected() {
        WebSocket ws = wsRef.get();
        return ws != null && !ws.isOutputClosed();
    }

    /** Permanently closes the connection and stops the reconnect scheduler. A handshake
     *  still in flight has its socket uninstalled and aborted as soon as it completes,
     *  without the ping or the on-connect callback. */
    public void close() {
        closed.set(true);
        scheduler.shutdownNow();
        WebSocket ws = wsRef.getAndSet(null);
        if (ws != null) {
            try {
                ws.sendClose(WebSocket.NORMAL_CLOSURE, "client closing");
            } catch (Exception e) {
                VetsLogger.debug("[{}] WebSocket close send failed: {}", label, e.getMessage());
            }
        }
    }

    // ── WebSocket.Listener ────────────────────────────────────────────

    @Override
    public void onOpen(WebSocket webSocket) {
        // The last socket may have been lost with a frame half read.
        textBuffer.setLength(0);
        textTooLong = false;
        webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        if (textBuffer.length() + data.length() > MAX_TEXT_CHARS) textTooLong = true;
        if (textTooLong) {
            textBuffer.setLength(0);
        } else {
            textBuffer.append(data);
        }
        if (last) {
            String text = textBuffer.toString();
            textBuffer.setLength(0);
            if (textTooLong) {
                textTooLong = false;
                VetsLogger.warn("[{}] Dropped a frame over {} characters", label, MAX_TEXT_CHARS);
            } else {
                handleText(text);
            }
        }
        webSocket.request(1);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletionStage<?> onPong(WebSocket webSocket, ByteBuffer message) {
        webSocket.request(1);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
        VetsLogger.debug("[{}] WebSocket closed: {} {}", label, statusCode, reason);
        if (uninstall(webSocket)) {
            scheduleReconnect();
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        VetsLogger.debug("[{}] WebSocket error: {}", label, error.getMessage());
        boolean wasCurrent = uninstall(webSocket);
        try {
            webSocket.abort();
        } catch (Exception e) {
            VetsLogger.debug("[{}] WebSocket abort on error failed: {}", label, e.getMessage());
        }
        if (wasCurrent) {
            scheduleReconnect();
        }
    }

    // ── Internal ──────────────────────────────────────────────────────

    private void handleText(String text) {
        try {
            JsonObject json = Json.GSON.fromJson(text, JsonObject.class);
            if (json != null && messageHandler != null) {
                messageHandler.accept(json);
            }
        } catch (JsonSyntaxException e) {
            VetsLogger.debug("[{}] Invalid JSON from server: {}", label, e.getMessage());
        } catch (RuntimeException e) {
            // A field of another type than the handler reads, say. Let out, it would end the
            // connection.
            VetsLogger.warn("[{}] Could not handle a frame: {}", label, e.toString());
        }
    }

    /**
     * Uninstalls {@code ws} and reports it lost if it is still the current socket, returning
     * whether it was. A stale socket's late close or error (one already replaced, or already
     * taken by {@link #close()}) changes nothing: before, it scheduled a second connection, whose
     * install aborted the healthy socket. A socket not installed yet is remembered, so
     * {@link #installSocket} does not install it.
     */
    private boolean uninstall(WebSocket ws) {
        long lost;
        synchronized (installLock) {
            if (wsRef.get() != ws) {
                lostBeforeInstall = ws;
                return false;
            }
            wsRef.set(null);
            lost = generation.get();
        }
        fireLost(lost);
        return true;
    }

    private void fireLost(long lostGeneration) {
        LongConsumer cb = onLostCallback;
        if (cb == null) return;
        try {
            cb.accept(lostGeneration);
        } catch (Exception e) {
            VetsLogger.warn("[{}] onLost callback error: {}", label, e.getMessage());
        }
    }

    private void scheduleReconnect() {
        if (closed.get()) return;
        try {
            scheduler.schedule(this::connect, RECONNECT_DELAY_MS, TimeUnit.MILLISECONDS);
            reconnectsScheduled.incrementAndGet();
        } catch (RejectedExecutionException e) {
            // close() shut the scheduler down after the check above: no reconnect is wanted.
        }
    }

    /** Uninstalls and aborts a socket whose handshake finished on a closed client. */
    private void abandonLateSocket(WebSocket ws) {
        wsRef.compareAndSet(ws, null);
        try {
            ws.abort();
        } catch (Exception e) {
            VetsLogger.debug("[{}] Late-handshake abort failed: {}", label, e.getMessage());
        }
    }

    /** Starts the keepalive ping, once per client: the task reads the live socket on each
     *  run, so a reconnect needs no new one. Returns {@code false} if the client has been
     *  closed, including when {@link #close()} shut the scheduler down first. */
    private boolean schedulePing() {
        if (closed.get()) return false;
        if (!pingScheduled.compareAndSet(false, true)) return true;
        try {
            scheduler.scheduleAtFixedRate(
                    () -> {
                        WebSocket ws = wsRef.get();
                        if (ws != null && !ws.isOutputClosed()) {
                            try {
                                ws.sendPing(ByteBuffer.allocate(0));
                            } catch (Exception e) {
                                VetsLogger.debug(
                                        "[{}] WebSocket ping failed: {}", label, e.getMessage());
                            }
                        }
                    },
                    PING_INTERVAL_MS,
                    PING_INTERVAL_MS,
                    TimeUnit.MILLISECONDS);
            return true;
        } catch (RejectedExecutionException e) {
            return false;
        }
    }
}
