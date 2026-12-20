package org.wynnvets.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pins {@link WsClient}'s loss hook: which socket events report a lost socket, and with which
 * {@link WsClient#generation()}. Stub sockets are installed through
 * {@link WsClient#installSocket}, the success branch of a real handshake, so nothing connects.
 * The client points at a closed local port and is closed after each test, which cancels any
 * reconnect a test schedules before it can run. Also pins that a frame the handler throws on, one
 * over the size limit, or one lost with its socket costs neither the connection nor the next frame.
 */
class WsClientLossTest {

    /** A socket that does nothing and records whether it was aborted; its input reports closed
     *  only when a test says so. */
    private static final class StubSocket implements WebSocket {
        boolean aborted;
        boolean inputClosed;

        @Override
        public CompletableFuture<WebSocket> sendText(CharSequence data, boolean last) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendBinary(ByteBuffer data, boolean last) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendPing(ByteBuffer message) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendPong(ByteBuffer message) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendClose(int statusCode, String reason) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public void request(long n) {}

        @Override
        public String getSubprotocol() {
            return "";
        }

        @Override
        public boolean isOutputClosed() {
            return false;
        }

        @Override
        public boolean isInputClosed() {
            return inputClosed;
        }

        @Override
        public void abort() {
            aborted = true;
        }
    }

    private WsClient client;
    private final List<Long> lost = new ArrayList<>();
    private int connects;

    @BeforeEach
    void makeClient() {
        client = new WsClient(URI.create("ws://127.0.0.1:1/"), "test", json -> {});
        client.setOnLostCallback(lost::add);
        client.setOnConnectCallback(() -> connects++);
    }

    @AfterEach
    void closeClient() {
        client.close();
    }

    @Test
    void anInstalledSocketIsConnectedAndRunsTheOnConnectCallbackOnce() {
        client.installSocket(new StubSocket());
        assertEquals(1, client.generation());
        assertTrue(client.isConnected());
        assertEquals(1, connects);
    }

    @Test
    void theCurrentSocketClosingIsReportedOnceWithItsGeneration() {
        StubSocket socket = new StubSocket();
        client.installSocket(socket);
        client.onClose(socket, WebSocket.NORMAL_CLOSURE, "bye");
        client.onClose(socket, WebSocket.NORMAL_CLOSURE, "bye again");
        assertEquals(List.of(1L), lost);
        assertFalse(client.isConnected());
        assertEquals(1, client.reconnectsScheduled(), "one reconnect for the one loss");
    }

    @Test
    void theCurrentSocketFailingIsReportedWithItsGeneration() {
        StubSocket socket = new StubSocket();
        client.installSocket(socket);
        client.onError(socket, new RuntimeException("boom"));
        assertEquals(List.of(1L), lost);
        assertTrue(socket.aborted);
        assertEquals(1, client.reconnectsScheduled());
    }

    @Test
    void aFrameTheHandlerThrowsOnDoesNotEndTheConnection() {
        List<String> seen = new ArrayList<>();
        WsClient throwing =
                new WsClient(
                        URI.create("ws://127.0.0.1:1/"),
                        "test",
                        json -> {
                            seen.add(json.get("type").getAsString());
                            throw new IllegalStateException("boom");
                        });
        try {
            StubSocket socket = new StubSocket();
            throwing.installSocket(socket);
            throwing.onText(socket, "{\"type\": \"a\"}", true);
            throwing.onText(socket, "{\"type\": [\"b\", \"c\"]}", true);
            throwing.onText(socket, "{\"type\": \"d\"}", true);
            assertEquals(List.of("a", "d"), seen, "the second has no text to read");
            assertTrue(throwing.isConnected());
            assertFalse(socket.aborted);
        } finally {
            throwing.close();
        }
    }

    @Test
    void aFrameOverTheLimitIsDroppedAndTheNextOneIsNot() {
        List<String> seen = new ArrayList<>();
        WsClient counting =
                new WsClient(
                        URI.create("ws://127.0.0.1:1/"),
                        "test",
                        json -> seen.add(json.get("type").getAsString()));
        try {
            StubSocket socket = new StubSocket();
            counting.installSocket(socket);
            String half = " ".repeat(WsClient.MAX_TEXT_CHARS / 2);
            counting.onText(socket, "{\"type\": \"long\"}" + half, false);
            counting.onText(socket, half, false);
            counting.onText(socket, "{\"type\": \"its last part\"}", true);
            counting.onText(socket, "{\"type\": \"next\"", false);
            counting.onText(socket, "}", true);
            assertEquals(List.of("next"), seen);
        } finally {
            counting.close();
        }
    }

    @Test
    void aFrameLostWithItsSocketDoesNotReachTheNextOnes() {
        List<String> seen = new ArrayList<>();
        WsClient counting =
                new WsClient(
                        URI.create("ws://127.0.0.1:1/"),
                        "test",
                        json -> seen.add(json.get("type").getAsString()));
        try {
            for (String lost : List.of("{\"half\": ", " ".repeat(WsClient.MAX_TEXT_CHARS + 1))) {
                StubSocket first = new StubSocket();
                counting.onOpen(first);
                counting.installSocket(first);
                counting.onText(first, lost, false);
                StubSocket next = new StubSocket();
                counting.onOpen(next);
                counting.installSocket(next);
                counting.onText(next, "{\"type\": \"hello\"}", true);
            }
            assertEquals(List.of("hello", "hello"), seen);
        } finally {
            counting.close();
        }
    }

    @Test
    void aReplacedSocketIsAbortedAndReportedAndItsLateCloseIsNot() {
        // A replaced socket's late close must not schedule a reconnect: that reconnect's install
        // would abort the healthy socket.
        StubSocket first = new StubSocket();
        StubSocket second = new StubSocket();
        client.installSocket(first);
        client.installSocket(second);
        assertTrue(first.aborted);
        assertEquals(List.of(1L), lost);
        client.onClose(first, WebSocket.NORMAL_CLOSURE, "late");
        client.onError(first, new RuntimeException("late"));
        assertEquals(List.of(1L), lost, "a stale socket reports nothing");
        assertTrue(client.isConnected(), "the healthy socket is still installed");
        assertEquals(2, client.generation());
        assertEquals(0, client.reconnectsScheduled(), "no second connection");
    }

    @Test
    void aSocketThatClosesBeforeItIsInstalledIsNotInstalled() {
        // The JDK can deliver onClose before the handshake's future completes. The close then
        // finds no current socket, so it schedules no reconnect; the install must not then
        // install the dead socket for the rest of the session.
        StubSocket socket = new StubSocket();
        client.onClose(socket, 1012, "service restart");
        assertEquals(0, client.reconnectsScheduled(), "the early close cannot reconnect");
        client.installSocket(socket);
        assertFalse(client.isConnected());
        assertTrue(socket.aborted);
        assertEquals(0, client.generation());
        assertEquals(List.of(0L), lost, "what its frames set is cleared; it held no acks");
        assertEquals(1, client.reconnectsScheduled(), "the install schedules the reconnect");
        assertEquals(0, connects, "nor runs the on-connect callback");
    }

    @Test
    void aDeadSocketBesideALiveOneLeavesTheLiveOneAlone() {
        StubSocket live = new StubSocket();
        client.installSocket(live);
        StubSocket dead = new StubSocket();
        dead.inputClosed = true;
        client.installSocket(dead);
        assertTrue(client.isConnected(), "the live socket stays installed");
        assertEquals(List.of(), lost, "and is not reported lost");
        assertEquals(1, client.generation());
    }

    @Test
    void aSocketWhoseInputAlreadyClosedIsNotInstalled() {
        StubSocket socket = new StubSocket();
        socket.inputClosed = true;
        client.installSocket(socket);
        assertFalse(client.isConnected());
        assertTrue(socket.aborted);
        assertEquals(1, client.reconnectsScheduled());
        assertEquals(0, connects);
    }

    @Test
    void closingTheClientReportsNothing() {
        StubSocket socket = new StubSocket();
        client.installSocket(socket);
        client.close();
        client.onClose(socket, WebSocket.NORMAL_CLOSURE, "after close");
        assertEquals(List.of(), lost);
    }
}
