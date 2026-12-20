package org.wynnvets.fetcher.ondemand;

import com.google.gson.JsonObject;
import com.wynntils.utils.mc.McUtils;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.wynnvets.api.WynnCraftApi;
import org.wynnvets.datamodels.Guild;
import org.wynnvets.datamodels.MembershipSnapshot;
import org.wynnvets.datamodels.User;
import org.wynnvets.datamodels.UserUUID;
import org.wynnvets.fetcher.lookup.FailureReason;
import org.wynnvets.fetcher.lookup.LookupResult;
import org.wynnvets.fetcher.lookup.PlayerLookup;
import org.wynnvets.fetcher.lookup.providers.VetsSnapshotProvider;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;
import org.wynnvets.util.Uuids;

/**
 * Fetcher for {@code /wv check}: resolves the name, gathers the Wynncraft profile, the dazebot
 * membership snapshot and the guild rosters that check the profile's guild, and hands them to
 * {@link CheckReportRenderer}.
 */
public final class UserInfoFetcher {
    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private UserInfoFetcher() {}

    private static MembershipSnapshot snapshotUnavailable() {
        // The renderer takes a null discord as "no snapshot". blocklist_reason is left out too:
        // the renderer would print it after "(snapshot unavailable", and the reason the request
        // failed is not known here.
        JsonObject stub = new JsonObject();
        stub.addProperty("target_uuid", "");
        stub.addProperty("target_username", "");
        stub.addProperty("stage_2_active", false);
        stub.addProperty("blocklisted", false);
        stub.addProperty("in_returners_guild", false);
        return Json.GSON.fromJson(stub, MembershipSnapshot.class);
    }

    /**
     * Renders the {@code /wv check} block for {@code playerName}. A lookup that finds nobody gives
     * one error line instead. A profile, roster or snapshot that could not be read only costs the
     * lines it feeds, which say so.
     */
    public static void checkUser(String playerName) {
        PlayerLookup.resolve(playerName)
                .thenAccept(
                        lookup -> {
                            if (lookup.isSuccess()) {
                                fetchAndRender(playerName, lookup);
                                return;
                            }
                            if (lookup.failureReason() == FailureReason.PLAYER_NOT_FOUND) {
                                CheckReportRenderer.renderError(
                                        "No lookup source returned anyone named '"
                                                + playerName
                                                + "'.");
                                return;
                            }
                            CheckReportRenderer.renderError(
                                    "Could not look up '"
                                            + playerName
                                            + "'. All APIs appear to be down?");
                        });
    }

    private static void fetchAndRender(String requestedName, LookupResult lookup) {
        UUID uuid = lookup.uuid();
        String canonical = lookup.canonicalName() != null ? lookup.canonicalName() : requestedName;
        UserUUID synthUuid = makeUserUUID(uuid, canonical);

        // The cascade's hit may already carry one of the two. A snapshot comes only with a Vets
        // hit, and PlayerLookup asks Wynncraft first, so it is usually requested here.
        CompletableFuture<User> wynnFuture =
                lookup.wynnProfile() != null
                        ? CompletableFuture.completedFuture(lookup.wynnProfile())
                        : fetchWynnProfileByUuid(uuid);

        CompletableFuture<MembershipSnapshot> snapFuture =
                lookup.vetsSnapshot() != null
                        ? CompletableFuture.completedFuture(lookup.vetsSnapshot())
                        : VetsSnapshotProvider.requestSnapshot(canonical)
                                .thenApply(s -> s != null ? s : snapshotUnavailable());

        wynnFuture.thenCompose(
                user -> {
                    // >>> PATCH BEGIN: WYNN-STALE-WORKAROUND (2026-07-11)
                    // Reason: /v3/player/{uuid}.guild ~12h stale for offline players.
                    // Remove: when Wynncraft invalidates the player endpoint on
                    //   officer-write events, or exposes a webhook, or an offline-player
                    //   spot-check shows <10min staleness.
                    // Imports used only by this workaround: org.wynnvets.datamodels.Guild.
                    // Asked for every profile rather than only where the payload names Returners
                    // (user.isInVets(), the gate to restore on removal): while Wynncraft's caches
                    // catch up with a rejoin, the payload can name another guild. It costs one
                    // extra /v3/guild/Returners fetch for a target outside Returners.
                    CompletableFuture<ReturnersRosterProbe.ReturnersMembership> returnersFuture =
                            (user != null)
                                    ? ReturnersRosterProbe.returnersMembership(synthUuid.id)
                                    : CompletableFuture.completedFuture(
                                            ReturnersRosterProbe.ReturnersMembership.unknown());
                    // <<< PATCH END: WYNN-STALE-WORKAROUND
                    // >>> PATCH BEGIN: WYNN-STALE-WORKAROUND (2026-07-11)
                    // Reason/Remove: see the first workaround block in this class.
                    // The roster of the guild the payload names, unless that is Returners, which
                    // returnersFuture covers. A null answer means none was asked.
                    Guild payloadGuild = user != null ? user.getGuild() : null;
                    CompletableFuture<ReturnersRosterProbe.ReturnersMembership> otherGuildFuture =
                            (payloadGuild != null
                                            && payloadGuild.getName() != null
                                            && !"Returners".equals(payloadGuild.getName()))
                                    ? ReturnersRosterProbe.otherGuildMembership(
                                            payloadGuild.getName(), synthUuid.id)
                                    : CompletableFuture.completedFuture(null);
                    // <<< PATCH END: WYNN-STALE-WORKAROUND
                    // Render once all three have completed, so the joins below never block the
                    // thread that completed the last of them, which can be the one that delivers
                    // inbound WebSocket frames. An exceptional input skips the render.
                    return CompletableFuture.allOf(returnersFuture, snapFuture, otherGuildFuture)
                            .thenApply(
                                    ignored -> {
                                        // A roster that could not be read comes back as UNKNOWN,
                                        // never as absence.
                                        ReturnersRosterProbe.ReturnersMembership returners =
                                                returnersFuture.join();
                                        ReturnersRosterProbe.ReturnersMembership otherGuild =
                                                otherGuildFuture.join();
                                        MembershipSnapshot snapshot = snapFuture.join();
                                        McUtils.mc()
                                                .execute(
                                                        () ->
                                                                CheckReportRenderer.renderCheck(
                                                                        requestedName,
                                                                        synthUuid,
                                                                        user,
                                                                        returners,
                                                                        otherGuild,
                                                                        snapshot));
                                        return null;
                                    });
                });
    }

    private static CompletableFuture<User> fetchWynnProfileByUuid(UUID uuid) {
        HttpRequest req =
                HttpRequest.newBuilder()
                        .uri(WynnCraftApi.playerInfo(uuid))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
        return HTTP_CLIENT
                .sendAsync(req, HttpClients.text())
                .thenApply(
                        resp ->
                                resp.statusCode() == HttpURLConnection.HTTP_OK
                                        ? Json.GSON.fromJson(resp.body(), User.class)
                                        : null)
                .exceptionally(e -> null);
    }

    private static UserUUID makeUserUUID(UUID uuid, String name) {
        UserUUID u = new UserUUID();
        u.id = Uuids.toUndashed(uuid);
        u.name = name;
        return u;
    }
}
