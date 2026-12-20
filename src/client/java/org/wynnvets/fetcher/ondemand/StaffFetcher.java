package org.wynnvets.fetcher.ondemand;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.api.VetsApi;
import org.wynnvets.chat.RankDisplayMap;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;

/**
 * Fetcher for {@code /wv staff}: the staff temporary-server lists as online at
 * {@code GET /v1/outbound/staff}, sorted by rank, then name. Each name is followed by its rank's
 * display label ({@code RankDisplayMap}) and its world.
 */
public final class StaffFetcher {
    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    private StaffFetcher() {}

    /** Fetches and formats the list, or a red line when it cannot be read. Never fails. */
    public static CompletableFuture<MutableComponent> fetchOnlineStaff() {
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(VetsApi.STAFF)
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

        return HTTP_CLIENT
                .sendAsync(request, HttpClients.text())
                .thenApply(
                        response -> {
                            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                                VetsLogger.debug("Staff fetch failed: {}", response.statusCode());
                                return Component.literal(
                                                "Failed to fetch stewards (Status: "
                                                        + response.statusCode()
                                                        + ")")
                                        .withStyle(ChatFormatting.RED);
                            }

                            try {
                                List<StaffEntry> onlineStaff = parseOnlineStaff(response.body());
                                if (onlineStaff.isEmpty()) {
                                    return Component.literal("No stewards are currently online.")
                                            .withStyle(ChatFormatting.YELLOW);
                                }

                                return formatOnlineStaff(onlineStaff);
                            } catch (Exception e) {
                                return Component.literal(
                                                "Error parsing steward data: " + e.getMessage())
                                        .withStyle(ChatFormatting.RED);
                            }
                        })
                .exceptionally(
                        e ->
                                Component.literal("Error fetching steward data: " + e.getMessage())
                                        .withStyle(ChatFormatting.RED));
    }

    private static List<StaffEntry> parseOnlineStaff(String responseBody) {
        JsonArray staffMembers = Json.GSON.fromJson(responseBody, JsonArray.class);
        if (staffMembers == null) {
            return List.of();
        }

        List<StaffEntry> parsed = new ArrayList<>();
        for (JsonElement element : staffMembers) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject staffMember = element.getAsJsonObject();
            String username = Json.stringOrNull(staffMember, "username");
            if (username == null || username.isBlank()) {
                continue;
            }

            if (!isOnline(staffMember)) {
                continue;
            }

            String rank = normalizeRank(Json.stringOrNull(staffMember, "rank"));
            String world =
                    firstNonBlank(
                            Json.stringOrNull(staffMember, "world"),
                            Json.stringOrNull(staffMember, "server"));

            parsed.add(new StaffEntry(username, rank, world));
        }

        parsed.sort(
                Comparator.comparingInt((StaffEntry entry) -> rankOrder(entry.rank()))
                        .thenComparing(entry -> entry.username().toLowerCase(Locale.ROOT)));

        return parsed;
    }

    private static MutableComponent formatOnlineStaff(List<StaffEntry> onlineStaff) {
        MutableComponent message =
                Component.literal("Online stewards (" + onlineStaff.size() + "): ")
                        .withStyle(ChatFormatting.GREEN);

        for (int i = 0; i < onlineStaff.size(); i++) {
            StaffEntry entry = onlineStaff.get(i);

            message.append(Component.literal(entry.username()).withStyle(ChatFormatting.AQUA));

            if (!entry.rank().isBlank()) {
                // The sort used the raw rank; the label is for display only.
                String label = RankDisplayMap.displayFor(entry.rank()).toUpperCase(Locale.ROOT);
                message.append(
                        Component.literal(" [" + label + "]").withStyle(ChatFormatting.GOLD));
            }

            if (entry.world() != null && !entry.world().isBlank()) {
                message.append(
                        Component.literal(" (" + entry.world() + ")")
                                .withStyle(ChatFormatting.GRAY));
            }

            if (i < onlineStaff.size() - 1) {
                message.append(Component.literal(", ").withStyle(ChatFormatting.GREEN));
            }
        }

        return message;
    }

    private static boolean isOnline(JsonObject staffMember) {
        if (staffMember.has("online") && !staffMember.get("online").isJsonNull()) {
            return staffMember.get("online").getAsBoolean();
        }

        if (staffMember.has("isOnline") && !staffMember.get("isOnline").isJsonNull()) {
            return staffMember.get("isOnline").getAsBoolean();
        }

        String status = Json.stringOrNull(staffMember, "status");
        if (status != null) {
            if (status.equalsIgnoreCase("online")) {
                return true;
            }
            if (status.equalsIgnoreCase("offline")) {
                return false;
            }
        }

        String world =
                firstNonBlank(
                        Json.stringOrNull(staffMember, "world"),
                        Json.stringOrNull(staffMember, "server"));
        if (world != null) {
            return true;
        }

        return true;
    }

    private static String normalizeRank(String rank) {
        if (rank == null) {
            return "";
        }
        // Kept raw for rankOrder; RankDisplayMap supplies the label at render time.
        return rank.trim().toLowerCase(Locale.ROOT);
    }

    private static int rankOrder(String rank) {
        switch (rank) {
            case "owner":
                return 0;
            case "chief":
                return 1;
            case "strategist":
                return 2;
            // A retired rank. A stray captain still gets a sensible slot.
            case "captain":
                return 3;
            default:
                return 4;
        }
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }

    private record StaffEntry(String username, String rank, String world) {}
}
