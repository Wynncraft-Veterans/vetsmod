package org.wynnvets.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Pins {@link HttpClients#text()}: an answer comes as text, and one over the limit fails. */
class HttpClientsTest {

    // JDT can't see that answer() and start() return this same server.
    @SuppressWarnings("resource")
    private static HttpResponse<String> get(byte[] body) throws Exception {
        try (LocalHttpServer server =
                new LocalHttpServer().answer("/", exchange -> send(exchange, body)).start()) {
            return HttpClients.standard()
                    .send(
                            HttpRequest.newBuilder().uri(server.uri("/")).GET().build(),
                            HttpClients.text());
        }
    }

    private static void send(HttpExchange exchange, byte[] body) throws IOException {
        exchange.sendResponseHeaders(200, body.length == 0 ? -1 : body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    @Test
    void anAnswerComesAsText() throws Exception {
        assertEquals("‼ hé", get("‼ hé".getBytes(StandardCharsets.UTF_8)).body());
        assertEquals("", get(new byte[0]).body());
    }

    @Test
    void anAnswerAtTheLimitIsReadAndOneOverItFails() throws Exception {
        byte[] body = new byte[HttpClients.MAX_TEXT_BYTES];
        Arrays.fill(body, (byte) 'a');
        assertEquals(body.length, get(body).body().length());

        assertThrows(IOException.class, () -> get(Arrays.copyOf(body, body.length + 1)));
    }
}
