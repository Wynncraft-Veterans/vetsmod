package org.wynnvets.distribute.recipients;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.wynnvets.api.VetsApi;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;
import org.wynnvets.util.Uuids;

/**
 * Fetches the members who opted out of aspects, as tile names for {@code /wv distribute} to filter
 * on. Staff keep the list with nazbot's {@code !noaspects}, mostly for members who already own
 * every aspect they can get.
 *
 * <p>{@link VetsApi#NO_ASPECTS} serves {@code {uuid, username}} pairs. The UUID is the key, because
 * it survives renames, and {@link NameResolver} turns it into the member's tile name.</p>
 *
 * <p>Fails open: any failure gives an empty set, which filters nobody, so a flaky list never blocks
 * the command.</p>
 */
public final class NoAspectsFilter {

    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private NoAspectsFilter() {}

    /** As the two-argument form, for a run that doesn't read the guild itself. */
    public static CompletableFuture<Set<String>> fetchExcludedLegacyNames(boolean gated) {
        return fetchExcludedLegacyNames(gated, gated ? NameResolver.fetchGuild() : null);
    }

    /**
     * Fetches the opted-out members' tile names. Never completes exceptionally.
     *
     * @param gated whether the run's resource honours the list
     *     ({@code MemberSlotPresser.Resource#gatedByNoAspects()}). If not, this makes no request
     *     and returns a completed empty set, so a caller combining it with another future runs on
     *     that future's thread
     * @param guild the run's {@link NameResolver#fetchGuild()}, unused unless {@code gated}
     */
    public static CompletableFuture<Set<String>> fetchExcludedLegacyNames(
            boolean gated, CompletableFuture<String> guild) {
        if (!gated) {
            VetsLogger.debug("NoAspectsFilter: resource is not gated, skipping the opt-out fetch");
            return CompletableFuture.completedFuture(Set.of());
        }
        return fetchExcludedUuids()
                .thenCombine(
                        guild.thenApply(NameResolver::extractUuidToLegacyName),
                        NoAspectsFilter::buildExcludedNames);
    }

    // Package-private for unit tests. See NoAspectsFilterTest.
    static Set<String> buildExcludedNames(
            Set<String> excludedUuids, Map<String, String> uuidToLegacy) {
        if (excludedUuids.isEmpty() || uuidToLegacy.isEmpty()) {
            return Set.of();
        }
        Set<String> excludedNames = new HashSet<>();
        for (String uuid : excludedUuids) {
            String legacy = uuidToLegacy.get(uuid);
            // No name: the member has left the guild, which the list allows, or
            // their wapi entry has no usable uuid, and then they are not filtered.
            if (legacy != null) {
                excludedNames.add(legacy);
            }
        }
        return excludedNames;
    }

    private static CompletableFuture<Set<String>> fetchExcludedUuids() {
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(VetsApi.NO_ASPECTS)
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
        return HTTP_CLIENT
                .sendAsync(request, HttpClients.text())
                .thenApply(
                        response -> {
                            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                                VetsLogger.debug(
                                        "NoAspectsFilter: API returned {}", response.statusCode());
                                return Set.<String>of();
                            }
                            return parseUuids(response.body());
                        })
                .exceptionally(
                        e -> {
                            VetsLogger.warn("NoAspectsFilter: fetch failed: {}", e.getMessage());
                            return Set.of();
                        });
    }

    // Package-private for unit tests. See NoAspectsFilterTest.
    static Set<String> parseUuids(String body) {
        try {
            JsonElement root = Json.GSON.fromJson(body, JsonElement.class);
            if (root == null || !root.isJsonArray()) return Set.of();
            JsonArray array = root.getAsJsonArray();
            Set<String> uuids = new HashSet<>();
            for (int i = 0; i < array.size(); i++) {
                JsonElement el = array.get(i);
                if (el == null || !el.isJsonObject()) continue;
                JsonObject obj = el.getAsJsonObject();
                if (!obj.has("uuid") || obj.get("uuid").isJsonNull()) continue;
                String uuid = obj.get("uuid").getAsString();
                if (uuid != null && !uuid.isEmpty()) {
                    // Undashed, to compare with extractUuidToLegacyName's keys.
                    uuids.add(Uuids.normalizeUndashed(uuid));
                }
            }
            return uuids;
        } catch (Exception e) {
            VetsLogger.debug("NoAspectsFilter: parse error: {}", e.getMessage());
            return Set.of();
        }
    }
}
