package org.wynnvets.fetcher.polling;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import org.wynnvets.api.VetsApi;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;

/**
 * A flat {@code string -> string} JSON map, fetched from the VetsMod server on a schedule and
 * published as an immutable snapshot. {@link PolledJson} owns the fetch, error policy and snapshot;
 * this class adds the flat-map parse and the key normaliser.
 *
 * <p><b>The key normaliser is applied at ingest and at lookup, from one field.</b> Applying it on
 * one side only would break name resolution with no failing fetch and no log line.</p>
 *
 * <p><b>Before the first successful parse</b> {@link #snapshot()} is an empty map and
 * {@link #get(String)} returns {@code null}. {@code OnlineMemberService.merge()} has no cold-start
 * branch and depends on exactly that.</p>
 */
public final class PolledJsonMap {

    private static final int REFRESH_INTERVAL_MINUTES = 5;
    private static final int REQUEST_TIMEOUT_SECONDS = 5;

    /**
     * UUID → current username, from {@code GET /v1/outbound/roster}.
     *
     * <p>Wynncraft's {@code /v3/guild/{name}} endpoint can return stale usernames for guild
     * members. The VetsMod server resolves each member's UUID against the Minecraft Services
     * API and exposes the corrected mapping here. Keys are stored as the server spells them;
     * {@code OnlineMemberService.merge()} canonicalises them itself.</p>
     */
    public static final PolledJsonMap GUILD_ROSTER =
            new PolledJsonMap(
                    VetsApi.ROSTER,
                    UnaryOperator.identity(),
                    "VetsMod-GuildRosterCache",
                    "guild roster",
                    "members",
                    REFRESH_INTERVAL_MINUTES,
                    REQUEST_TIMEOUT_SECONDS);

    /**
     * Stale Wynncraft tab-list username → UUID, from {@code GET /v1/outbound/aliases}.
     *
     * <p>Per temporary-server, its guild-roster poller builds this map from the {@code legacyName}
     * field of the Wynncraft v3 guild payload. That pairs the usernames Wynncraft's tab list may
     * still show after a player renames their Mojang account with their UUIDs. Keys are folded to
     * {@link Locale#ROOT} on both sides.</p>
     */
    public static final PolledJsonMap WYNN_ALIASES =
            new PolledJsonMap(
                    VetsApi.ALIASES,
                    key -> key.toLowerCase(Locale.ROOT),
                    "VetsMod-WynnAliasCache",
                    "wynn aliases",
                    "entries",
                    REFRESH_INTERVAL_MINUTES,
                    REQUEST_TIMEOUT_SECONDS);

    private final UnaryOperator<String> keyNormalizer;
    private final String label;
    private final String itemNoun;
    private final PolledJson<Map<String, String>> poll;

    /**
     * Builds one polled map. Only the two constants above are meant to exist; a test builds its
     * own to see the state before the first parse, which a static cannot be returned to.
     *
     * @param uri the endpoint to poll
     * @param keyNormalizer applied to every key, at ingest and at lookup alike
     * @param threadName the poller thread's name, used verbatim
     * @param label what this map is called in log lines, lowercase and mid-sentence
     * @param itemNoun what one entry is called in the "loaded: N x" line
     * @param periodMinutes how often to re-fetch
     * @param timeoutSeconds per-request timeout
     */
    // Package-private for unit tests. See PolledJsonMapTest.
    PolledJsonMap(
            URI uri,
            UnaryOperator<String> keyNormalizer,
            String threadName,
            String label,
            String itemNoun,
            int periodMinutes,
            int timeoutSeconds) {
        this.keyNormalizer = keyNormalizer;
        this.label = label;
        this.itemNoun = itemNoun;
        this.poll =
                new PolledJson<>(
                        uri,
                        threadName,
                        label,
                        periodMinutes,
                        timeoutSeconds,
                        Map.of(),
                        this::parseEntries);
    }

    /** Starts the periodic fetch. Idempotent. */
    public void start() {
        poll.start();
    }

    /**
     * The whole published snapshot: unmodifiable, and empty until the first successful parse. It
     * is one volatile read, so a caller that iterates the result sees one generation; reading
     * it again mid-loop could give another.
     */
    public Map<String, String> snapshot() {
        return poll.snapshot();
    }

    /**
     * Looks one key up, normalizing it the same way ingest did.
     *
     * @param key the raw key, in whatever spelling the caller has
     * @return the mapped value, or {@code null} if the key is absent, blank, or the map has
     *     not loaded yet
     */
    public String get(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        return poll.snapshot().get(keyNormalizer.apply(key));
    }

    // Package-private for unit tests. See PolledJsonMapTest.
    void parse(String jsonResponse) {
        poll.publish(jsonResponse);
    }

    private Map<String, String> parseEntries(String jsonResponse) {
        JsonObject obj = Json.GSON.fromJson(jsonResponse, JsonObject.class);
        if (obj == null) {
            return null;
        }

        Map<String, String> newValues = new ConcurrentHashMap<>();
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            if (entry.getValue().isJsonPrimitive()) {
                String value = entry.getValue().getAsString();
                if (value != null && !value.isEmpty()) {
                    newValues.put(keyNormalizer.apply(entry.getKey()), value);
                }
            }
        }

        Map<String, String> values = Map.copyOf(newValues);
        VetsLogger.debug("{} loaded: {} {}", label, values.size(), itemNoun);
        return values;
    }
}
