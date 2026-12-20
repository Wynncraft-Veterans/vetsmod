package org.wynnvets.api;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** URI of Mojang's username-to-UUID endpoint. */
public final class MojangApi {

    private MojangApi() {}

    /** GET a player's UUID by username. The name comes from user input, so it is encoded: a raw
     *  space would make {@code URI.create} throw, and a {@code #} or {@code ?} would cut the name
     *  short and look up another player. */
    public static URI getUserUUID(String userName) {
        return URI.create(
                "https://api.mojang.com/users/profiles/minecraft/"
                        + URLEncoder.encode(userName, StandardCharsets.UTF_8));
    }
}
