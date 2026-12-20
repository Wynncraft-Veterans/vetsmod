package org.wynnvets.fetcher.ondemand;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.api.VetsApi;
import org.wynnvets.fetcher.polling.AnniStampPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.network.AnniQueryClient;
import org.wynnvets.mwe.anni.render.AnniCommandRenderer;
import org.wynnvets.mwe.anni.render.AnniMotdRenderer;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.util.HttpClients;

/**
 * Fetches what {@code /wv anni} and the world-join message say about the next annihilation: the
 * cached anni snapshot as {@link AnniCommandRenderer} or {@link AnniMotdRenderer} renders it, else
 * a countdown to the stamp from {@code GET /v1/outbound/stamp}. {@code vetsmod_mwe_anni.md}
 * §"{@code /wv anni} render dispatch" owns the terminal states.
 *
 * <p>With a cold cache both send an {@link AnniQueryClient#query()} pull, but only for a vet
 * ({@link GuildStateManager#isEligibleForEnrichment()}): both renderers decline an external user's
 * announced snapshot. A pull names no UUID, so temporary-server answers it without a snapshot until
 * an {@code /unlock} key has authenticated the inbound socket.</p>
 */
public final class StampFetcher {
    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private StampFetcher() {}

    /**
     * The world-join message. Resolves to {@code null} when there is nothing to show: no anni is
     * announced, its stamp has passed, or the stamp fetch failed.
     */
    public static CompletableFuture<MutableComponent> fetchStampAndCreateMessage() {
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot != null) {
            MutableComponent line = AnniMotdRenderer.render(snapshot);
            if (line != null) {
                return CompletableFuture.completedFuture(line);
            }
            // The renderer declined: no announced stamp ahead, or an external user.
        } else if (GuildStateManager.isEligibleForEnrichment()) {
            // For the boss bar and the aggressive alerts, which would otherwise wait for the next
            // anni_state push: minutes away outside the hot window, and never for a player whose
            // outbound socket is unauthenticated. Not awaited, so this join shows the stamp text.
            AnniQueryClient.query();
        }
        return fetchSimple();
    }

    /**
     * The {@code /wv anni} answer. Each list element is its own {@code [VETSMOD]} chat block, so
     * that the render of the last two hours can set its mode switch apart. Never resolves to
     * {@code null} or an empty list.
     */
    public static CompletableFuture<List<MutableComponent>>
            fetchStampAndCreateAnniCommandMessage() {
        AnniSnapshot cached = AnniSnapshotCache.latest();
        if (cached != null) {
            List<MutableComponent> rendered = AnniCommandRenderer.render(cached);
            if (rendered != null) {
                return CompletableFuture.completedFuture(rendered);
            }
            // The renderer declined: an announced anni and an external user, who has no use for
            // the anni.wynnvets.org dashboard.
            return legacyFallback();
        }
        if (!GuildStateManager.isEligibleForEnrichment()) {
            // Only a vet pulls; see the class Javadoc.
            return legacyFallback();
        }
        // Cold cache. The pull resolves null on every failure: a socket that is down or has no
        // key, a player vets-anni does not know, its own deadline.
        return AnniQueryClient.query()
                .thenCompose(
                        pulled -> {
                            if (pulled != null) {
                                List<MutableComponent> rendered =
                                        AnniCommandRenderer.render(pulled);
                                if (rendered != null) {
                                    return CompletableFuture.completedFuture(rendered);
                                }
                            }
                            return legacyFallback();
                        });
    }

    /**
     * The countdown as a single block: from a live fetch, else from {@link AnniStampPoller}'s
     * last-good stamp, else the red "not yet been announced" line. That line therefore also covers
     * a failed fetch with no stamp ahead in the cache.
     */
    private static CompletableFuture<List<MutableComponent>> legacyFallback() {
        return fetchSimple()
                .thenApply(
                        message -> {
                            if (message != null) {
                                return List.of(message);
                            }
                            // Built once: a stamp that elapses between a "still in the
                            // future?" check and the render would otherwise yield null.
                            MutableComponent cached =
                                    createMessageForStamp(AnniStampPoller.getLatestStamp());
                            if (cached != null) {
                                return List.of(cached);
                            }
                            return List.of(
                                    (MutableComponent)
                                            Component.literal(
                                                            "The next annihilation has not yet been announced")
                                                    .withStyle(ChatFormatting.RED));
                        });
    }

    /**
     * The countdown from a live stamp fetch, or {@code null} when the stamp is past or missing or
     * the request fails. A stamp it reads is also stored in {@link AnniStampPoller}, as is
     * {@code 0} for an empty body.
     */
    public static CompletableFuture<MutableComponent> fetchSimple() {
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(VetsApi.STAMP)
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

        return HTTP_CLIENT
                .sendAsync(request, HttpClients.text())
                .thenApply(
                        response -> {
                            if (response.statusCode() == HttpURLConnection.HTTP_OK) {
                                String body = response.body().trim();
                                if (body.isEmpty()) {
                                    // No anni is announced.
                                    AnniStampPoller.updateFromExternalFetch(0L);
                                    return null;
                                }
                                try {
                                    long stamp = Long.parseLong(body);
                                    AnniStampPoller.updateFromExternalFetch(stamp);
                                    return createMessageForStamp(stamp);
                                } catch (NumberFormatException e) {
                                    VetsLogger.warn(
                                            "Failed to parse annihilation stamp: {}",
                                            e.getMessage());
                                    return null;
                                }
                            } else {
                                VetsLogger.warn(
                                        "Failed to fetch annihilation stamp (Status: {})",
                                        response.statusCode());
                                return null;
                            }
                        })
                .exceptionally(
                        e -> {
                            VetsLogger.error(
                                    "Error fetching annihilation stamp: {}", e.getMessage());
                            return null;
                        });
    }

    /** The countdown to {@code stamp}, in epoch seconds, or {@code null} once it has passed. */
    private static MutableComponent createMessageForStamp(long stamp) {
        long currentTime = System.currentTimeMillis() / 1000; // Convert to seconds
        long timeDiff = stamp - currentTime;

        if (timeDiff <= 0) {
            return null;
        }

        long totalMinutes = timeDiff / 60;
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;

        if (totalMinutes < 60) {
            return createShortMessage((int) totalMinutes);
        } else {
            return createLongMessage((int) hours, (int) minutes);
        }
    }

    /** The countdown while at least an hour is left. */
    private static MutableComponent createLongMessage(int hours, int minutes) {
        MutableComponent line1 =
                Component.literal("Annihilation ")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(
                                Component.literal("returns in ")
                                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD))
                        .append(
                                Component.literal(hours + " hours " + minutes + " mins")
                                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                        .append(
                                Component.literal("!")
                                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));

        MutableComponent line2 =
                Component.literal("\nPlease remember to show up one hour early or RSVP.")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withBold(false));

        MutableComponent line3 =
                Component.literal("\n")
                        .append(
                                Component.literal("For more info, visit ")
                                        .withStyle(
                                                Style.EMPTY
                                                        .withColor(ChatFormatting.DARK_RED)
                                                        .withBold(false)))
                        .append(
                                Component.literal("this page")
                                        .withStyle(
                                                Style.EMPTY
                                                        .withColor(ChatFormatting.RED)
                                                        .withItalic(true)
                                                        .withUnderlined(true)
                                                        .withBold(false)
                                                        .withClickEvent(
                                                                new ClickEvent.OpenUrl(
                                                                        URI.create(
                                                                                VetsApi.ANNI
                                                                                        .toString())))))
                        .append(
                                Component.literal("!")
                                        .withStyle(
                                                Style.EMPTY
                                                        .withColor(ChatFormatting.DARK_RED)
                                                        .withBold(false)));

        return line1.append(line2).append(line3);
    }

    /** The countdown inside the last hour. */
    private static MutableComponent createShortMessage(int minutes) {
        MutableComponent line1 =
                Component.literal("Annihilation is in ")
                        .withStyle(ChatFormatting.RED)
                        .append(Component.literal(minutes + " mins").withStyle(ChatFormatting.RED))
                        .append(Component.literal("!").withStyle(ChatFormatting.DARK_RED));

        MutableComponent line2 =
                Component.literal("\nClick ")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY).withBold(false))
                        .append(
                                Component.literal("here")
                                        .withStyle(
                                                Style.EMPTY
                                                        .withColor(ChatFormatting.DARK_GRAY)
                                                        .withBold(false)
                                                        .withClickEvent(
                                                                new ClickEvent.OpenUrl(
                                                                        URI.create(
                                                                                VetsApi.ANNI
                                                                                        .toString())))))
                        .append(
                                Component.literal(" for more info!")
                                        .withStyle(
                                                Style.EMPTY
                                                        .withColor(ChatFormatting.DARK_GRAY)
                                                        .withBold(false)));

        return line1.append(line2);
    }
}
