package org.wynnvets.rendering.territory;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;

/**
 * The territories {@code /wv line} can outline, which of them are on, and their bounds, for
 * {@link TerritoryLineRenderer} to draw. Nothing is saved, so every line is off at start-up.
 *
 * <p>The bounds come from the Wynncraft API, once a session, the first time a line is turned on,
 * and arrive off the render thread. Until then, or if the request fails, a line that is on draws
 * nothing; the next line turned on asks again.</p>
 *
 * <p><b>Credit:</b> The territory data format (Wynncraft API
 * {@code /v3/guild/list/territory}, {@code location.start}/{@code location.end}
 * coordinate structure) and the bounds normalisation strategy are borrowed from
 * avomod2's {@code TerritoryData} and {@code TerritoryOutlineRenderer} by
 * Avicia ({@code cf.avicia.avomod2}).</p>
 */
public final class TerritoryLineManager {

    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private static final Map<String, String> LINE_ALIASES =
            Map.of(
                    "church", "Forest of Eyes",
                    "scrap", "Corkus Sea Cove",
                    "bat", "Royal Barracks",
                    "hegea", "Fort Hegea",
                    "lighthouse", "Contested District");

    /** Active toggle state per alias. */
    private static final ConcurrentHashMap<String, Boolean> activeLines = new ConcurrentHashMap<>();

    /** Each alias's {@link #getBounds bounds}, or {@code null} before they are fetched. */
    private static volatile Map<String, int[]> bounds = null;

    private static volatile boolean fetchInProgress = false;

    private TerritoryLineManager() {}

    /**
     * Turns a territory's line on or off and says so in chat.
     *
     * @param alias a key of {@link #getAliases()}; any other does nothing
     */
    public static void toggle(String alias) {
        String territoryName = LINE_ALIASES.get(alias);
        if (territoryName == null) return;

        boolean nowActive = !activeLines.getOrDefault(alias, false);
        activeLines.put(alias, nowActive);

        if (nowActive && bounds == null && !fetchInProgress) {
            fetchTerritoryData();
        }

        ChatUtils.sendLocalMessage(
                Component.literal("Territory line for ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(
                                Component.literal(territoryName)
                                        .withStyle(
                                                nowActive
                                                        ? ChatFormatting.GREEN
                                                        : ChatFormatting.RED))
                        .append(
                                Component.literal(nowActive ? " Enabled" : " Disabled")
                                        .withStyle(
                                                nowActive
                                                        ? ChatFormatting.GREEN
                                                        : ChatFormatting.RED)));
    }

    public static boolean isActive(String alias) {
        return activeLines.getOrDefault(alias, false);
    }

    public static boolean hasAnyActive() {
        for (Boolean v : activeLines.values()) {
            if (v) return true;
        }
        return false;
    }

    /** Each alias {@code /wv line} takes, and the Wynncraft territory it names. */
    public static Map<String, String> getAliases() {
        return LINE_ALIASES;
    }

    /**
     * Returns the territory bounds as {@code [startX, startZ, endX, endZ]}
     * (min/max normalised), or {@code null} if data is unavailable.
     */
    public static int[] getBounds(String alias) {
        Map<String, int[]> fetched = bounds;
        return fetched == null ? null : fetched.get(alias);
    }

    /**
     * Reads the bounds of every alias's territory out of the API's answer, which is worked through
     * here, once, rather than while a frame is drawn. A territory it does not describe as expected
     * is left out.
     */
    // Package-private for unit tests. See TerritoryLineManagerTest.
    static Map<String, int[]> boundsIn(JsonObject territories) {
        Map<String, int[]> found = new HashMap<>();
        LINE_ALIASES.forEach(
                (alias, name) -> {
                    if (!territories.has(name)) return;
                    try {
                        JsonObject location =
                                territories.getAsJsonObject(name).getAsJsonObject("location");
                        JsonArray start = location.getAsJsonArray("start");
                        JsonArray end = location.getAsJsonArray("end");
                        found.put(
                                alias,
                                new int[] {
                                    Math.min(start.get(0).getAsInt(), end.get(0).getAsInt()),
                                    Math.min(start.get(1).getAsInt(), end.get(1).getAsInt()),
                                    Math.max(start.get(0).getAsInt(), end.get(0).getAsInt()),
                                    Math.max(start.get(1).getAsInt(), end.get(1).getAsInt())
                                });
                    } catch (RuntimeException e) {
                        VetsLogger.warn("No bounds for {}: {}", name, e.toString());
                    }
                });
        return found;
    }

    private static void fetchTerritoryData() {
        fetchInProgress = true;
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create("https://api.wynncraft.com/v3/guild/list/territory"))
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

        HTTP_CLIENT
                .sendAsync(request, HttpClients.text())
                .thenAccept(
                        response -> {
                            if (response.statusCode() == HttpURLConnection.HTTP_OK) {
                                JsonObject territories =
                                        Json.GSON.fromJson(response.body(), JsonObject.class);
                                bounds = boundsIn(territories);
                                VetsLogger.info(
                                        "Territory data loaded ({} territories)",
                                        territories.size());
                            } else {
                                VetsLogger.warn(
                                        "Failed to fetch territory data (Status: {})",
                                        response.statusCode());
                            }
                            fetchInProgress = false;
                        })
                .exceptionally(
                        e -> {
                            VetsLogger.error("Error fetching territory data: {}", e.getMessage());
                            fetchInProgress = false;
                            return null;
                        });
    }
}
