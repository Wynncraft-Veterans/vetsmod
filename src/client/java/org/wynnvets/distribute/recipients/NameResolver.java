package org.wynnvets.distribute.recipients;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.core.components.Models;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.wynnvets.api.WynnCraftApi;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;
import org.wynnvets.util.Uuids;

/**
 * Reads the player's guild from the Wynncraft API ({@link WynnCraftApi#guildInfo}) and maps its
 * members to their <em>tile names</em>, the names the Members GUI shows.
 *
 * <p>Wynncraft freezes a member's name onto their tile, so a renamed member's tile shows the old
 * one. The payload has both, as {@code members.<rank>.<currentName>.legacyName}; a member without a
 * {@code legacyName} never renamed, and their tile shows the current name. Tile names are not
 * unique: one member's legacy name can be another's current one.</p>
 *
 * <p>{@link #fetchGuild()} makes the request, and the other methods read its answer, so a run
 * fetches once and everything it works out comes from the same roster. Nothing here throws or
 * completes exceptionally: after any failure (Wynntils not ready, no guild, no network, an
 * unexpected payload) they give the input unchanged or an empty collection.</p>
 */
public final class NameResolver {

    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private NameResolver() {}

    /**
     * The guild's payload, fetched afresh, or {@code null} on any failure, which the methods below
     * read as a guild without members.
     */
    public static CompletableFuture<String> fetchGuild() {
        if (!GuildStateManager.isWynntilsReady()) {
            return CompletableFuture.completedFuture(null);
        }
        String guildName = Models.Guild.getGuildName();
        if (guildName == null || guildName.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(WynnCraftApi.guildInfo(guildName))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
        return HTTP_CLIENT
                .sendAsync(request, HttpClients.text())
                .thenApply(
                        response -> {
                            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                                VetsLogger.debug(
                                        "NameResolver: wapi returned {} for guild [{}]",
                                        response.statusCode(),
                                        guildName);
                                return null;
                            }
                            return response.body();
                        })
                .exceptionally(
                        e -> {
                            VetsLogger.debug("NameResolver: guild read failed: {}", e.getMessage());
                            return null;
                        });
    }

    /**
     * Every member's tile name. Not deduplicated: two members whose tile names coincide each have
     * an entry.
     *
     * @param body what {@link #fetchGuild()} gave, which may be {@code null}
     */
    public static List<String> extractAllLegacyNames(String body) {
        List<String> names = new ArrayList<>();
        forEachGuildMember(
                body,
                (currentName, member) -> {
                    String legacy = Json.stringOrNull(member, "legacyName");
                    // member is null for a malformed entry, which keeps its current name.
                    names.add(legacy != null ? legacy : currentName);
                    return false;
                });
        return names;
    }

    /**
     * Every member's tile name, keyed by their lower-cased current <em>and</em> legacy names, for
     * matching text that may predate a rename, such as a guild log entry.
     *
     * @param body what {@link #fetchGuild()} gave, which may be {@code null}
     */
    public static Map<String, String> extractNameIndex(String body) {
        Map<String, String> index = new HashMap<>();
        forEachGuildMember(
                body,
                (currentName, member) -> {
                    String legacy = Json.stringOrNull(member, "legacyName");
                    String legacyName = legacy != null ? legacy : currentName;
                    index.put(currentName.toLowerCase(Locale.ROOT), legacyName);
                    index.put(legacyName.toLowerCase(Locale.ROOT), legacyName);
                    return false;
                });
        return index;
    }

    /**
     * Every member's tile name, keyed by their undashed, lower-case UUID. A member without a
     * {@code uuid} in the payload is left out.
     *
     * @param body what {@link #fetchGuild()} gave, which may be {@code null}
     */
    static Map<String, String> extractUuidToLegacyName(String body) {
        Map<String, String> map = new HashMap<>();
        forEachGuildMember(
                body,
                (currentName, member) -> {
                    if (member == null) return false;
                    // wapi may send a UUID dashed or undashed.
                    String uuid = Json.stringOrNull(member, "uuid");
                    if (uuid == null) return false;
                    String legacy = Json.stringOrNull(member, "legacyName");
                    map.put(Uuids.normalizeUndashed(uuid), legacy != null ? legacy : currentName);
                    return false;
                });
        return map;
    }

    /**
     * The tile name of the member whose current or legacy name equals {@code input}, ignoring
     * case, or {@code input} itself if there is none.
     *
     * @param body what {@link #fetchGuild()} gave, which may be {@code null}
     */
    public static String findLegacyName(String body, String input) {
        String lowerInput = input.toLowerCase(Locale.ROOT);
        // A box, so the lambda can publish its hit; it starts at the not-found fallback.
        String[] result = {input};
        forEachGuildMember(
                body,
                (currentName, member) -> {
                    // A malformed entry never matches, not even by its current name.
                    if (member == null) return false;
                    String legacyName = Json.stringOrNull(member, "legacyName");
                    if (currentName.toLowerCase(Locale.ROOT).equals(lowerInput)) {
                        result[0] = legacyName != null ? legacyName : currentName;
                        return true;
                    }
                    if (legacyName != null
                            && legacyName.toLowerCase(Locale.ROOT).equals(lowerInput)) {
                        // The payload's spelling, not the input's.
                        result[0] = legacyName;
                        return true;
                    }
                    return false;
                });
        return result[0];
    }

    /** Callback invoked once per guild member by {@link #forEachGuildMember}.
     *  Return {@code true} to stop traversal early. */
    @FunctionalInterface
    private interface MemberHandler {
        boolean accept(String currentName, /* nullable */ JsonObject member);
    }

    /**
     * Calls {@code handler} for each {@code members.<rank>.<currentName>} entry of a guild payload,
     * with {@code null} for one that is not an object. A parse error ends the walk quietly, so the
     * caller keeps whatever it had collected by then.
     */
    private static void forEachGuildMember(String body, MemberHandler handler) {
        try {
            JsonElement root = Json.GSON.fromJson(body, JsonElement.class);
            if (root == null || !root.isJsonObject()) return;
            JsonElement membersEl = root.getAsJsonObject().get("members");
            if (membersEl == null || !membersEl.isJsonObject()) return;
            for (Map.Entry<String, JsonElement> rankBucket :
                    membersEl.getAsJsonObject().entrySet()) {
                if ("total".equals(rankBucket.getKey())) continue;
                JsonElement bucketEl = rankBucket.getValue();
                if (bucketEl == null || !bucketEl.isJsonObject()) continue;
                for (Map.Entry<String, JsonElement> memberEntry :
                        bucketEl.getAsJsonObject().entrySet()) {
                    String currentName = memberEntry.getKey();
                    JsonElement memberEl = memberEntry.getValue();
                    JsonObject member =
                            (memberEl != null && memberEl.isJsonObject())
                                    ? memberEl.getAsJsonObject()
                                    : null;
                    if (handler.accept(currentName, member)) return;
                }
            }
        } catch (Exception e) {
            VetsLogger.debug("NameResolver: parse error: {}", e.getMessage());
        }
    }
}
