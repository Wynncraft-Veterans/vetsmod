package org.wynnvets.mwe.anni.zone;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.wynnvets.fetcher.polling.PollingService;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;

/**
 * The anni zone: 48-block circles around the locations that Wynncraft's
 * {@code https://api.wynncraft.com/v3/map/world-events} lists for event {@code a63b2c02},
 * refreshed every 60 s.
 *
 * <p>The part of the response that is read (probed 2026-06-16):</p>
 * <pre>
 * [
 *   {
 *     "internalName": "a63b2c02",
 *     "name": "Prelude to Annihilation",
 *     "location": [
 *       {
 *         "event":  { "x": 315, "y": 31, "z": -1291 },
 *         "spawn":  { "x": 350, "y": 29, "z": -1291 },
 *         "reward": { "x": 348, "y": 29, "z": -1292 },
 *         "radius": 48
 *       }
 *     ]
 *   }, ...
 * ]
 * </pre>
 *
 * <p>{@code event} is the centre. The radius comes from the spec, not from the response, which
 * agrees with it today.</p>
 *
 * <p>A failed or empty refresh keeps the previous centres, so an API blip doesn't throw everyone
 * out of the zone. Before the first successful one, nobody is in it.</p>
 */
public final class AnniZone {

    private static final String API_URL = "https://api.wynncraft.com/v3/map/world-events";
    private static final String ANNI_INTERNAL_NAME = "a63b2c02";

    /** Disc radius in blocks, from the spec. */
    private static final double DISC_RADIUS = 48.0;

    private static final double DISC_RADIUS_SQ = DISC_RADIUS * DISC_RADIUS;

    private static final long REFRESH_INTERVAL_SECONDS = 60L;
    private static final long HTTP_TIMEOUT_SECONDS = 10L;

    /** Not {@link HttpClients#standard()}: this endpoint gets a 10 s connect timeout and no HTTP
     *  version pin. */
    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(HTTP_TIMEOUT_SECONDS))
                    .build();

    private static volatile List<DiscCentre> centres = Collections.emptyList();
    private static volatile boolean cold = true;

    private static final PollingService SERVICE =
            new PollingService(
                    "vetsmod-anni-zone",
                    AnniZone::refresh,
                    0L,
                    REFRESH_INTERVAL_SECONDS,
                    TimeUnit.SECONDS);

    private AnniZone() {}

    /** Starts the poller, whose first pull runs at once. Idempotent. */
    public static void start() {
        if (SERVICE.start()) VetsLogger.debug("AnniZone started");
    }

    /** Whether block position (x, z) is inside the anni zone. Also {@code false} before the first
     *  successful fetch. */
    public static boolean isInZone(double x, double z) {
        if (cold) return false;
        for (DiscCentre c : centres) {
            double dx = x - c.x;
            double dz = z - c.z;
            if (dx * dx + dz * dz <= DISC_RADIUS_SQ) return true;
        }
        return false;
    }

    /** {@code true} until the first successful fetch. Tells a {@code false} from {@link #isInZone}
     *  that means "unknown" from one that means "outside"; only the zone dump asks. */
    public static boolean isCold() {
        return cold;
    }

    /** The cached discs, as an immutable copy. Empty before the first successful fetch. */
    public static List<Disc> getDiscs() {
        List<DiscCentre> snap = centres;
        if (snap.isEmpty()) return Collections.emptyList();
        List<Disc> out = new ArrayList<>(snap.size());
        for (DiscCentre c : snap) {
            out.add(new Disc(c.x, c.z, DISC_RADIUS));
        }
        return Collections.unmodifiableList(out);
    }

    /** One zone disc: centre (x, z) and radius in blocks. Flat, since the zone has no height
     *  limit. */
    public static final class Disc {
        private final double x;
        private final double z;
        private final double radius;

        public Disc(double x, double z, double radius) {
            this.x = x;
            this.z = z;
            this.radius = radius;
        }

        public double x() {
            return x;
        }

        public double z() {
            return z;
        }

        public double radius() {
            return radius;
        }
    }

    // ── Internals ───────────────────────────────────────────────────────

    private static void refresh() {
        try {
            HttpRequest req =
                    HttpRequest.newBuilder()
                            .uri(URI.create(API_URL))
                            .timeout(Duration.ofSeconds(HTTP_TIMEOUT_SECONDS))
                            .GET()
                            .build();
            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpClients.text());
            if (resp.statusCode() != 200) {
                VetsLogger.debug("AnniZone refresh: HTTP {}", resp.statusCode());
                return;
            }
            List<DiscCentre> parsed = parse(resp.body());
            if (parsed.isEmpty()) {
                VetsLogger.debug("AnniZone refresh: no anni event in response");
                return;
            }
            centres = parsed;
            cold = false;
            VetsLogger.debug("AnniZone refresh: {} centre(s)", parsed.size());
        } catch (Exception e) {
            // The previous centres stay.
            VetsLogger.debug("AnniZone refresh failed: {}", e.getMessage());
        }
    }

    private static List<DiscCentre> parse(String body) {
        try {
            JsonElement root = JsonParser.parseString(body);
            if (!root.isJsonArray()) return Collections.emptyList();
            JsonArray events = root.getAsJsonArray();
            for (JsonElement e : events) {
                if (!e.isJsonObject()) continue;
                JsonObject obj = e.getAsJsonObject();
                if (!obj.has("internalName")) continue;
                if (!ANNI_INTERNAL_NAME.equals(obj.get("internalName").getAsString())) continue;
                return parseLocations(obj);
            }
        } catch (Exception ex) {
            VetsLogger.debug("AnniZone.parse error: {}", ex.getMessage());
        }
        return Collections.emptyList();
    }

    private static List<DiscCentre> parseLocations(JsonObject event) {
        List<DiscCentre> result = new ArrayList<>();
        JsonElement locEl = event.get("location");
        if (locEl == null || !locEl.isJsonArray()) return result;
        JsonArray arr = locEl.getAsJsonArray();
        for (JsonElement entry : arr) {
            if (!entry.isJsonObject()) continue;
            JsonObject loc = entry.getAsJsonObject();
            JsonElement evtCoord = loc.get("event");
            if (evtCoord == null || !evtCoord.isJsonObject()) continue;
            JsonObject xyz = evtCoord.getAsJsonObject();
            try {
                double x = xyz.get("x").getAsDouble();
                double z = xyz.get("z").getAsDouble();
                result.add(new DiscCentre(x, z));
            } catch (Exception ex) {
                VetsLogger.debug("AnniZone.parseLocations: bad xyz: {}", ex.getMessage());
            }
        }
        return result;
    }

    /** Centre of one disc. */
    private static final class DiscCentre {
        final double x;
        final double z;

        DiscCentre(double x, double z) {
            this.x = x;
            this.z = z;
        }
    }
}
