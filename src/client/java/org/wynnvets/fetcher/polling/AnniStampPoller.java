package org.wynnvets.fetcher.polling;

import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.wynnvets.api.VetsApi;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;

/**
 * Background poller and last-good cache for the announced annihilation timestamp
 * ({@code GET /v1/outbound/stamp}), in epoch seconds.
 *
 * <p>Its one reader is {@link org.wynnvets.fetcher.ondemand.StampFetcher StampFetcher}'s legacy
 * {@code /wv anni} text, when its own live fetch yields no countdown. That fetch also writes here
 * ({@link #updateFromExternalFetch(long)}). Everything else anni reads the snapshot's stamp
 * instead.</p>
 *
 * <p>A 200 with an empty body means no anni is announced and stores {@code 0}. A failed fetch or a
 * body that does not parse keeps the last value.</p>
 */
public final class AnniStampPoller {
    private static final int REFRESH_INTERVAL_MINUTES = 5;

    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private static final HttpRequest STAMP_REQUEST =
            HttpRequest.newBuilder()
                    .uri(VetsApi.STAMP)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

    /** {@code 0} until the first stamp, and again once the server announces none. */
    private static volatile long latestStamp = 0L;

    private static final PollingService SERVICE =
            new PollingService(
                    "VetsMod-AnniStampPoller",
                    () -> {
                        try {
                            fetchAndStore();
                        } catch (Exception e) {
                            VetsLogger.warn("Error fetching anni stamp: {}", e.getMessage());
                        }
                    },
                    0,
                    REFRESH_INTERVAL_MINUTES,
                    TimeUnit.MINUTES);

    private AnniStampPoller() {}

    /** Starts the periodic sweep. Idempotent; safe to call repeatedly. */
    public static void start() {
        SERVICE.start();
    }

    /** The last known stamp in epoch seconds, or {@code 0} for none. */
    public static long getLatestStamp() {
        return latestStamp;
    }

    /** Stores a stamp fetched elsewhere, {@code 0} for none announced. */
    public static void updateFromExternalFetch(long stamp) {
        latestStamp = stamp;
    }

    private static void fetchAndStore() {
        try {
            HttpResponse<String> response = HTTP_CLIENT.send(STAMP_REQUEST, HttpClients.text());

            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                VetsLogger.debug("Anni stamp fetch returned status {}", response.statusCode());
                return;
            }

            String body = response.body() == null ? "" : response.body().trim();
            if (body.isEmpty()) {
                // No anni is announced.
                latestStamp = 0L;
                return;
            }

            try {
                long parsed = Long.parseLong(body);
                latestStamp = parsed;
            } catch (NumberFormatException e) {
                VetsLogger.debug("Anni stamp body unparseable: {}", body);
            }
        } catch (Exception e) {
            VetsLogger.debug("Failed to fetch anni stamp: {}", e.getMessage());
        }
    }
}
