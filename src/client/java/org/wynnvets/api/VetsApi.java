package org.wynnvets.api;

import java.net.URI;

/**
 * URIs of temporary-server's HTTP endpoints at {@code api.wynnvets.org}. The WebSocket URIs are in
 * {@link V1ApiManager}.
 */
public final class VetsApi {

    private VetsApi() {}

    /** UUID of the VETS guild as reported by the WynnCraft API. */
    public static final String GUILD_UUID = "a36bd64c-c053-4727-872d-b0d0729f474a";

    // ── Information endpoints ─────────────────────────────────────────

    /** GET the message of the day. */
    public static final URI MOTD = URI.create("https://api.wynnvets.org/v1/outbound/motd");

    /** GET the guild-specific message of the day (for members/waitlist/honourary). */
    public static final URI GUILD_MOTD =
            URI.create("https://api.wynnvets.org/v1/outbound/guild_motd");

    /** GET return event information. */
    public static final URI RETURN = URI.create("https://api.wynnvets.org/v1/outbound/return");

    /** GET the annihilation event timestamp. */
    public static final URI STAMP = URI.create("https://api.wynnvets.org/v1/outbound/stamp");

    // ── Staff & supporter endpoints ───────────────────────────────────

    /** GET the confirmed staff who are online now, with their ranks. */
    public static final URI STAFF = URI.create("https://api.wynnvets.org/v1/outbound/staff");

    /** GET the list of users who receive special supporter styling. */
    public static final URI SUPPORTERS =
            URI.create("https://api.wynnvets.org/v1/outbound/supporters");

    /** GET the vets laurel standings: which member holds which place in which metric. */
    public static final URI LAURELS = URI.create("https://api.wynnvets.org/v1/outbound/laurels");

    /** GET the day's sudoku puzzle. */
    public static final URI SUDOKU = URI.create("https://api.wynnvets.org/v1/outbound/sudoku");

    /**
     * GET every member ranked by an all-time metric.
     *
     * @param metric the metric's wire name, {@code xp} or {@code graids}
     */
    public static URI leaderboard(String metric) {
        return URI.create("https://api.wynnvets.org/v1/outbound/leaderboard/" + metric);
    }

    /** GET the list of currently connected VetsMod users. */
    public static final URI LIST = URI.create("https://api.wynnvets.org/v1/outbound/list");

    /** GET every guild member's current username by UUID, which the server resolves against
     *  Mojang. */
    public static final URI ROSTER = URI.create("https://api.wynnvets.org/v1/outbound/roster");

    /** GET the UUIDs of renamed players by the old name Wynncraft still shows. */
    public static final URI ALIASES = URI.create("https://api.wynnvets.org/v1/outbound/aliases");

    /** GET the members who opted out of aspects, as {@code {"uuid", "username"}} objects. See
     *  {@link org.wynnvets.distribute.recipients.NoAspectsFilter NoAspectsFilter}. */
    public static final URI NO_ASPECTS =
            URI.create("https://api.wynnvets.org/v1/outbound/no-aspects");

    // ── External links ────────────────────────────────────────────────

    /** Link to the WynnVets annihilation schedule page. */
    public static final URI ANNI = URI.create("https://wynnvets.org/anni");
}
