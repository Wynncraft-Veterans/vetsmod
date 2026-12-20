package org.wynnvets.fetcher.ondemand;

import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.api.VetsApi;
import org.wynnvets.chat.LegacyTextParser;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;

/**
 * Fetches the VetsMod message of the day and the guild's, each as one chat component. The futures
 * never complete exceptionally: a request that fails gives {@link #UNAVAILABLE_LINE}.
 */
public final class MotdFetcher {
    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    /** Shown in place of the MOTD when the request fails or the API answers with an error.
     *  Non-empty on purpose: the callers' empty-guild-MOTD fallback must not fire for it. */
    private static final String UNAVAILABLE_LINE =
            "MOTD Unavailable: Unable to reach the vets API, which may be down.";

    private MotdFetcher() {}

    /** The VetsMod message of the day. */
    public static CompletableFuture<MutableComponent> fetchMotd() {
        return fetchFromUri(VetsApi.MOTD);
    }

    /** The guild's message of the day, an empty component when none is set. */
    public static CompletableFuture<MutableComponent> fetchGuildMotd() {
        return fetchFromUri(VetsApi.GUILD_MOTD);
    }

    private static CompletableFuture<MutableComponent> fetchFromUri(java.net.URI uri) {
        HttpRequest request =
                HttpRequest.newBuilder().uri(uri).timeout(Duration.ofSeconds(5)).GET().build();

        return HTTP_CLIENT
                .sendAsync(request, HttpClients.text())
                .thenApply(
                        response -> {
                            if (response.statusCode() == HttpURLConnection.HTTP_OK) {
                                return LegacyTextParser.literalWithUrls(
                                        response.body(), Style.EMPTY);
                            } else {
                                VetsLogger.debug(
                                        "MOTD fetch from {} returned status {}",
                                        uri,
                                        response.statusCode());
                                return Component.literal(UNAVAILABLE_LINE);
                            }
                        })
                .exceptionally(
                        e -> {
                            VetsLogger.debug("MOTD fetch from {} failed: {}", uri, e.toString());
                            return Component.literal(UNAVAILABLE_LINE);
                        });
    }
}
