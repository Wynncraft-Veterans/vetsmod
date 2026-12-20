package org.wynnvets.commands;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.utils.mc.McUtils;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.dispatcher.GuildChatDispatcher;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.Json;

/**
 * The {@code /caution}, {@code /caution-go}, {@code /warn} and {@code /eject} commands, and the
 * caution history under {@code /wv check}. The first four are not in the Brigadier tree:
 * {@link GuildChatDispatcher#intercept} catches them and calls the handlers here.
 *
 * <p>temporary-server and dazebot own the points, the thresholds, the DM to the target and the
 * blocklist. The client sends a staff-action frame, shows the reply, and when the reply reports
 * {@code triggered="eject"} sends the guild command it suggests. Any of the four can end that
 * way, since a caution or a warning can cross the ban threshold.</p>
 *
 * <p>So everything here is gated on {@link GuildStateManager#isConfirmedStaff()}, the server's own
 * answer, and never on the local {@code /gu rank} cache, which can be stale or spoofed.</p>
 */
public final class CautionCommands {

    private CautionCommands() {}

    // ── Top-level command bodies ────────────────────────────────────────

    /**
     * {@code /caution <username> [message]}. The server commits it, unless one more caution would
     * cross the warning or eject threshold: then it commits nothing and replies
     * {@code would_trigger}, which prints a confirm prompt carrying the message.
     *
     * @param args the text after the command word
     */
    public static void runCaution(String args) {
        ParsedArgs parsed = parseTwoPart(args);
        if (parsed.target.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /caution <username> [message]")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        JsonObject fields = new JsonObject();
        fields.addProperty("target_username", parsed.target);
        // No `confirm` field, which is what asks the server to check first.
        if (!parsed.rest.isEmpty()) fields.addProperty("message", parsed.rest);
        V1ApiManager.sendStaffActionFrame(
                "caution_add",
                fields,
                ack ->
                        McUtils.mc()
                                .execute(
                                        () ->
                                                renderCautionPreflightOrCommit(
                                                        parsed.target, parsed.rest, ack)));
    }

    /**
     * {@code /caution-go <username> [message]}: commits a caution without asking. The confirm
     * prompt's buttons fill it in, and staff may type it.
     */
    public static void runCautionGo(String args) {
        ParsedArgs parsed = parseTwoPart(args);
        if (parsed.target.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /caution-go <username> [warning message]")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        JsonObject fields = new JsonObject();
        fields.addProperty("target_username", parsed.target);
        fields.addProperty("confirm", true);
        if (!parsed.rest.isEmpty()) fields.addProperty("message", parsed.rest);

        V1ApiManager.sendStaffActionFrame(
                "caution_add",
                fields,
                ack ->
                        McUtils.mc()
                                .execute(
                                        () ->
                                                renderCommitResult(
                                                        "caution",
                                                        parsed.target,
                                                        parsed.rest,
                                                        ack)));
    }

    /** {@code /warn <username> [message]}: a formal warning, which always DMs the target. */
    public static void runWarn(String args) {
        ParsedArgs parsed = parseTwoPart(args);
        if (parsed.target.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /warn <username> [message]")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        JsonObject fields = new JsonObject();
        fields.addProperty("target_username", parsed.target);
        if (!parsed.rest.isEmpty()) fields.addProperty("message", parsed.rest);

        V1ApiManager.sendStaffActionFrame(
                "warn_add",
                fields,
                ack ->
                        McUtils.mc()
                                .execute(
                                        () ->
                                                renderCommitResult(
                                                        "warning",
                                                        parsed.target,
                                                        parsed.rest,
                                                        ack)));
    }

    /**
     * {@code /eject <username> <message>}: the server adds six points, DMs the target and
     * blocklists them, then suggests {@code /gu kick} or {@code /gu rank ... recruit} by the
     * staff member's own rank, which the client never judges. The message is required: an eject
     * always carries a formal reason.
     *
     * <p>The guild command goes to the name that was typed. A reply that names another player is
     * put to the staff member instead ({@link NameMismatch}).</p>
     */
    public static void runEject(String args) {
        ParsedArgs parsed = parseTwoPart(args);
        if (parsed.target.isEmpty() || parsed.rest.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /eject <username> <message>")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        JsonObject fields = new JsonObject();
        fields.addProperty("target_username", parsed.target);
        fields.addProperty("message", parsed.rest);

        V1ApiManager.sendStaffActionFrame(
                "eject_add",
                fields,
                ack ->
                        McUtils.mc()
                                .execute(
                                        () ->
                                                renderCommitResult(
                                                        "eject", parsed.target, parsed.rest, ack)));
    }

    /**
     * Prints a player's caution points and recent staff actions, the data Discord's
     * {@code ~warnings} shows, under {@code /wv check}'s other output. Silent when the player isn't
     * confirmed staff, since both entry points have refused them already.
     */
    public static void runCheckCautions(String username) {
        if (username == null || username.isBlank()) return;
        if (!GuildStateManager.isConfirmedStaff()) return;

        JsonObject fields = new JsonObject();
        fields.addProperty("target_username", username);
        V1ApiManager.sendStaffActionFrame(
                "caution_check",
                fields,
                ack -> McUtils.mc().execute(() -> renderCautionHistory(username, ack)));
    }

    // ── Response rendering ──────────────────────────────────────────────

    private static void renderCautionPreflightOrCommit(
            String target, String requestedMessage, JsonObject ack) {
        String status = Json.optString(ack, "status", "error");
        if ("would_trigger".equals(status)) {
            String trigger = Json.optString(ack, "trigger", "warning");
            int currentPoints = Json.optInt(ack, "current_points", 0);
            String resolved = Json.optString(ack, "target_username", target);

            MutableComponent line =
                    Component.literal("⚠ ")
                            .withStyle(ChatFormatting.RED)
                            .append(
                                    Component.literal("Adding this caution will trigger a formal ")
                                            .withStyle(ChatFormatting.YELLOW))
                            .append(
                                    Component.literal(trigger.toUpperCase(Locale.ROOT))
                                            .withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(" against ").withStyle(ChatFormatting.YELLOW))
                            .append(Component.literal(resolved).withStyle(ChatFormatting.GOLD))
                            .append(
                                    Component.literal(" (currently " + currentPoints + " pts).")
                                            .withStyle(ChatFormatting.GRAY));
            ChatUtils.sendLocalMessage(line);

            // The buttons fill the chat box rather than run the command: a click that ran it
            // would skip GuildChatDispatcher.intercept, the only handler of /caution-go. They
            // carry the reason because the server dropped it with the would_trigger reply.
            boolean haveReason = !requestedMessage.isEmpty();
            MutableComponent prompt = Component.literal("  ").withStyle(ChatFormatting.GRAY);
            if (haveReason) {
                prompt.append(
                        ChatUtils.clickSuggest(
                                "[Confirm and send]",
                                "/caution-go " + resolved + " " + requestedMessage,
                                "Click to fill /caution-go with your reason, then press Enter to send.",
                                ChatFormatting.GREEN));
            } else {
                prompt.append(
                                ChatUtils.clickSuggest(
                                        "[Send generic warning]",
                                        "/caution-go " + resolved,
                                        "Click to fill /caution-go, then press Enter to send a generic warning DM.",
                                        ChatFormatting.GREEN))
                        .append(Component.literal("  ").withStyle(ChatFormatting.GRAY))
                        .append(
                                ChatUtils.clickSuggest(
                                        "[Type a custom warning]",
                                        "/caution-go " + resolved + " ",
                                        "This will fill /caution-go, which you can use to type your warning-text.",
                                        ChatFormatting.AQUA));
            }
            ChatUtils.sendLocalMessage(prompt);
            return;
        }
        renderCommitResult("caution", target, requestedMessage, ack);
    }

    private static void renderCommitResult(
            String requestedKind, String target, String requestedMessage, JsonObject ack) {
        // The socket was lost or no reply came: the commit may have landed, and a retry would
        // add points and send another DM, so say to check rather than "failed".
        String unknownCause = Json.stringOrNull(ack, "outcome_unknown");
        if (unknownCause != null) {
            ChatUtils.sendLocalMessage(
                    Component.literal(unknownOutcomeLine(requestedKind, target, unknownCause))
                            .withStyle(ChatFormatting.RED));
            return;
        }
        String status = Json.optString(ack, "status", "error");
        if (!"ok".equals(status)) {
            String detail = Json.optString(ack, "detail", "unknown error");
            ChatUtils.sendLocalMessage(
                    Component.literal("[" + requestedKind + "] failed: " + detail)
                            .withStyle(ChatFormatting.RED));
            return;
        }

        String resolved = Json.optString(ack, "target_username", target);
        String triggered = Json.optString(ack, "triggered", "none");
        int newTotal = Json.optInt(ack, "new_total", -1);
        boolean blocklisted =
                ack.has("blocklisted")
                        && !ack.get("blocklisted").isJsonNull()
                        && ack.get("blocklisted").getAsBoolean();
        String suggested =
                ack.has("suggested_dispatch") && !ack.get("suggested_dispatch").isJsonNull()
                        ? ack.get("suggested_dispatch").getAsString()
                        : "";

        ChatFormatting headerColor =
                switch (triggered) {
                    case "eject" -> ChatFormatting.RED;
                    case "warning" -> ChatFormatting.GOLD;
                    default -> ChatFormatting.YELLOW;
                };
        String headerLabel =
                switch (triggered) {
                    case "eject" -> "EJECTED";
                    case "warning" -> "WARNED";
                    default -> "Cautioned";
                };

        MutableComponent line =
                Component.literal(headerLabel + " ")
                        .withStyle(headerColor)
                        .append(Component.literal(resolved).withStyle(ChatFormatting.AQUA));
        if (newTotal >= 0) {
            line.append(
                    Component.literal(
                                    " (now "
                                            + newTotal
                                            + " caution pt"
                                            + (newTotal == 1 ? "" : "s")
                                            + ")")
                            .withStyle(ChatFormatting.GRAY));
        }
        if (blocklisted) {
            line.append(Component.literal(" [added to blocklist]").withStyle(ChatFormatting.RED));
        }
        ChatUtils.sendLocalMessage(line);

        if (!requestedMessage.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("  > " + requestedMessage).withStyle(ChatFormatting.GRAY));
        }

        if ("eject".equals(triggered) && !suggested.isEmpty()) {
            dispatchEjectAction(suggested, target, resolved);
        }
    }

    /**
     * The line for a commit whose outcome is unknown (its socket was lost, or no reply came in
     * time), with {@code cause} as the ack's {@code outcome_unknown} gives it. Nothing is
     * dispatched in game: an eject that went through has to be acted on by hand.
     */
    // Package-private for unit tests. See CautionCommandsTest.
    static String unknownOutcomeLine(String kind, String target, String cause) {
        String line = "[" + kind + "] Outcome unknown (" + cause + ") - run /wv check " + target;
        return "eject".equals(kind)
                ? line + "; if it went through, kick or demote them yourself"
                : line + " before retrying";
    }

    private static void renderCautionHistory(String requestedUsername, JsonObject ack) {
        ChatUtils.beginNewBlock();

        String status = Json.optString(ack, "status", "error");
        if (!"ok".equals(status)) {
            String detail = Json.optString(ack, "detail", "unknown error");
            ChatUtils.sendLocalMessage(
                    Component.literal("Caution history lookup failed: " + detail)
                            .withStyle(ChatFormatting.GRAY));
            return;
        }

        String resolved = Json.optString(ack, "target_username", requestedUsername);
        int total = Json.optInt(ack, "total_points", 0);

        ChatFormatting totalColor;
        if (total >= 6) totalColor = ChatFormatting.RED;
        else if (total >= 3) totalColor = ChatFormatting.GOLD;
        else if (total > 0) totalColor = ChatFormatting.YELLOW;
        else totalColor = ChatFormatting.GREEN;

        MutableComponent header =
                Component.literal("Caution history -- ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(resolved).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal(" -- ").withStyle(ChatFormatting.GRAY))
                        .append(
                                Component.literal(total + " pt" + (total == 1 ? "" : "s"))
                                        .withStyle(totalColor));
        ChatUtils.sendLocalMessage(header);

        JsonArray entries =
                ack.has("entries") && ack.get("entries").isJsonArray()
                        ? ack.get("entries").getAsJsonArray()
                        : new JsonArray();

        if (entries.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("  (no entries)").withStyle(ChatFormatting.GRAY));
            return;
        }

        int shown = 0;
        for (JsonElement el : entries) {
            if (!el.isJsonObject() || shown >= 10) break;
            JsonObject e = el.getAsJsonObject();
            String kind = Json.optString(e, "kind", "?");
            int points = Json.optInt(e, "points", 0);
            String actor = Json.optString(e, "actor_username_at_time", "?");
            String created = Json.optString(e, "created_at", "");
            String snippet = Json.optString(e, "message", "");

            ChatFormatting kindColor =
                    switch (kind) {
                        case "eject" -> ChatFormatting.RED;
                        case "warning" -> ChatFormatting.GOLD;
                        case "caution" -> ChatFormatting.YELLOW;
                        default -> ChatFormatting.GRAY;
                    };
            MutableComponent row =
                    Component.literal("  • ")
                            .withStyle(ChatFormatting.GRAY)
                            .append(
                                    Component.literal(kind + " (+" + points + ")")
                                            .withStyle(kindColor))
                            .append(
                                    Component.literal(" by " + actor)
                                            .withStyle(ChatFormatting.AQUA));
            if (!created.isEmpty()) {
                String shortDate = created.length() >= 10 ? created.substring(0, 10) : created;
                row.append(Component.literal(" " + shortDate).withStyle(ChatFormatting.DARK_GRAY));
            }
            ChatUtils.sendLocalMessage(row);
            if (!snippet.isEmpty()) {
                String trim = snippet.length() > 100 ? snippet.substring(0, 100) + "..." : snippet;
                ChatUtils.sendLocalMessage(
                        Component.literal("    > " + trim).withStyle(ChatFormatting.GRAY));
            }
            shown++;
        }
        if (entries.size() > shown) {
            ChatUtils.sendLocalMessage(
                    Component.literal("  ... and " + (entries.size() - shown) + " older entries.")
                            .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    // ── /eject in-game dispatch ─────────────────────────────────────────

    private static void dispatchEjectAction(String suggested, String typed, String resolved) {
        LocalPlayer player = McUtils.player();
        if (player == null || player.connection == null) {
            VetsLogger.warn("Eject dispatch: no live player connection");
            return;
        }
        String command = ejectCommand(suggested, resolved);
        if (command == null) {
            VetsLogger.warn("Eject dispatch: unknown suggestion {}", suggested);
            return;
        }
        if (NameMismatch.differs(typed, resolved)) {
            NameMismatch.ask(
                    typed,
                    resolved,
                    command,
                    "It is recorded against them; only the guild command was not sent.");
            return;
        }
        String note =
                "demote".equals(suggested) ? " (owners will see a kick ping on discord)." : "";
        ChatUtils.sendLocalMessage(
                Component.literal("Dispatching /" + command + note).withStyle(ChatFormatting.RED));
        GuildChatDispatcher.sendCommandBypassed(command);
    }

    /** The guild command an ack's {@code suggested_dispatch} means, or {@code null} for one this
     *  build does not know. */
    // Package-private for unit tests. See CautionCommandsTest.
    static String ejectCommand(String suggested, String name) {
        return switch (suggested) {
            case "kick" -> "gu kick " + name;
            case "demote" -> "gu rank " + name + " recruit";
            default -> null;
        };
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private record ParsedArgs(String target, String rest) {}

    /** The first word, a player name, and the rest, the message. Either may be empty. */
    private static ParsedArgs parseTwoPart(String args) {
        if (args == null) return new ParsedArgs("", "");
        String trimmed = args.trim();
        if (trimmed.isEmpty()) return new ParsedArgs("", "");
        int sp = trimmed.indexOf(' ');
        if (sp < 0) return new ParsedArgs(trimmed, "");
        return new ParsedArgs(trimmed.substring(0, sp), trimmed.substring(sp + 1).trim());
    }
}
