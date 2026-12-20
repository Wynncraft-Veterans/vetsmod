package org.wynnvets.chat;

import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;

/**
 * Shows a {@code warning} frame: the formal warning or eject notice temporary-server sends to the
 * warned player, under a "⚠ WARNING ⚠" banner with the actor's name and, when sent, the caution
 * points.
 *
 * <p>There is no check that the frame is for this player, and none is possible: the client
 * doesn't always know its own UUID on the server. temporary-server sends it only to that player's
 * authenticated sockets. A Discord DM carries the same text, for a player who is offline.</p>
 */
public final class WarningFrameRenderer {

    private WarningFrameRenderer() {}

    /**
     * Prints the frame in chat. An eject has the same shape as a warning, in red and with a line
     * about the blocklist.
     */
    public static void render(JsonObject json) {
        String triggered = Json.optString(json, "triggered", "warning");
        String actor = Json.optString(json, "actor", "staff");
        String message = Json.optString(json, "message", "");
        int pointsAfter = Json.optInt(json, "points_after", -1);

        boolean isEject = "eject".equalsIgnoreCase(triggered);
        ChatFormatting bannerColor = isEject ? ChatFormatting.RED : ChatFormatting.GOLD;
        ChatFormatting bodyColor = ChatFormatting.YELLOW;

        MutableComponent line = Component.literal("⚠ WARNING ⚠").withStyle(bannerColor);
        if (!message.isEmpty()) {
            line.append(Component.literal(" " + message).withStyle(bodyColor));
        }

        StringBuilder tail = new StringBuilder("\nIssued by ").append(actor).append(".");
        if (pointsAfter >= 0) {
            tail.append(" You now have ")
                    .append(pointsAfter)
                    .append(" caution point")
                    .append(pointsAfter == 1 ? "" : "s")
                    .append(".");
        }
        if (isEject) {
            tail.append(" You have been added to the blocklist.");
        }
        line.append(Component.literal(tail.toString()).withStyle(ChatFormatting.GRAY));

        ChatUtils.sendLocalMessage(line, Prepend.DEFAULT);
        VetsLogger.info(
                "Rendered {} frame from {} (points_after={})", triggered, actor, pointsAfter);
    }
}
