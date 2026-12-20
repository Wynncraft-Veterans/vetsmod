package org.wynnvets.api;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * URIs of the public Wynncraft API (v3).
 *
 * @see <a href="https://docs.wynncraft.com/docs/modules/player.html">WynnCraft API Docs</a>
 */
public final class WynnCraftApi {

    private WynnCraftApi() {}

    /** GET a player's statistics and guild membership. */
    public static URI playerInfo(UUID uuid) {
        return URI.create(String.format("https://api.wynncraft.com/v3/player/%s", uuid));
    }

    /** GET the same by username or dashed UUID string; the endpoint accepts both. */
    public static URI playerInfo(String nameOrUuid) {
        return URI.create(
                "https://api.wynncraft.com/v3/player/"
                        + URLEncoder.encode(nameOrUuid, StandardCharsets.UTF_8));
    }

    /** GET a guild's details and member roster by guild name. */
    public static URI guildInfo(String guildName) {
        return URI.create(
                String.format(
                        "https://api.wynncraft.com/v3/guild/%s",
                        // URLEncoder.encode uses form-encoding (space → '+'); URL path
                        // segments require '%20' per RFC 3986. Wynncraft's guild endpoint
                        // 404s on '+', so translate. Literal '+' inputs are pre-encoded
                        // as '%2B' by URLEncoder and are unaffected by this replace.
                        URLEncoder.encode(guildName, StandardCharsets.UTF_8).replace("+", "%20")));
    }
}
