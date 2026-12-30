package org.wynnvets.chat.dispatcher;

import com.google.gson.JsonObject;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.BannedChars;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.OutboundDisplayHandler;
import org.wynnvets.chat.RankDisplayMap;
import org.wynnvets.chat.spoiler.SpoilerCodec;
import org.wynnvets.commands.CautionCommands;
import org.wynnvets.commands.InviteGate;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.fetcher.ondemand.UserInfoFetcher;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.mode.StreamerModeChatDetector;
import org.wynnvets.queue.QueueStateManager;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.subsystem.SubsystemNotice;
import org.wynnvets.util.Json;

/**
 * Routes the commands the mod handles itself on their way to the server: guild chat ({@code /g}),
 * honourary chat ({@code /wg}), the staff chat commands, the invite gate, and the cautions.
 * {@link #intercept} is the list, and {@code .claude/vetsmod_commands.md} §2 tabulates it.
 *
 * <p>Called from {@link org.wynnvets.mixin.client.chat.GuildChatCommandMixin
 * GuildChatCommandMixin}. Each handler returns {@code true} to cancel the command, or
 * {@code false} to let it go to the server.</p>
 */
public final class GuildChatDispatcher {

    /**
     * What a 256-character {@code /msg <name> } has left for a 16-character name and the lock,
     * which counts as two.
     */
    private static final int STAFF_CHAT_MAX_LENGTH = 232;

    /** Wynncraft drops a longer {@code /g} line without a reply. Characters, not bytes. */
    private static final int GUILD_CHAT_MAX_LENGTH = 253;

    /** One less than a guild line, for the alert marker {@code /a} puts in front. */
    private static final int ANNOUNCE_MAX_LENGTH = GUILD_CHAT_MAX_LENGTH - 1;

    /**
     * temporary-server's {@code MAX_MESSAGE_LENGTH}. It cuts a longer relay without a word, and
     * with it the end of a spoiler's block, which then no longer decodes.
     */
    private static final int RELAY_MAX_LENGTH = 256;

    private static final String GUILDLESS_SELF_RANK =
            "\uE010\uE056\uE040\uE048\uE053\uE04B\uE048\uE052\uE053\uE011";
    private static final String HONOURARY_SELF_RANK =
            "\uE010\uE047\uE04E\uE04D\uE04E\uE054\uE051\uE040\uE051\uE058\uE011";

    // The mixin intercepts every ClientPacketListener.sendCommand call, not
    // just typed ones, so vetsmod-issued sendCommands would otherwise bounce
    // back through intercept() and re-enter the same handler that issued
    // them (e.g. /wv invite-force \u2192 forceDispatch \u2192 "gu invite ..." \u2192
    // re-intercepted as a typed /gu invite \u2192 InviteGate runs the gate again
    // and blocks the very dispatch the bypass was meant to perform).
    private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private GuildChatDispatcher() {}

    /**
     * Sends {@code command} to the server without {@link #intercept} seeing it. Use it for any
     * command the mod issues that matches one of the intercepted prefixes. Does nothing with no
     * player or connection.
     */
    public static void sendCommandBypassed(String command) {
        if (McUtils.player() == null || McUtils.player().connection == null) return;
        BYPASS.set(Boolean.TRUE);
        try {
            McUtils.player().connection.sendCommand(command);
        } finally {
            BYPASS.set(Boolean.FALSE);
        }
    }

    /**
     * Handles {@code command} if it is one of the mod's. Off Wynncraft nothing is, so the
     * prefixes keep their meaning on other servers.
     *
     * @param command the command, without its leading {@code /}
     * @return {@code true} to cancel the command, {@code false} to let it go to the server
     */
    public static boolean intercept(String command) {
        if (BYPASS.get() || !ServerConnectionListener.enabledOnWynncraft()) return false;
        // Before the isUnlocked() check below: handleGuildChat has its own.
        if (command.regionMatches(true, 0, "g ", 0, 2)) {
            return handleGuildChat(command.substring(2));
        }

        // Wynncraft handles the rest for a player outside the community, as if the mod
        // weren't installed.
        if (!GuildStateManager.isUnlocked()) {
            return false;
        }

        if (command.regionMatches(true, 0, "wg ", 0, 3)) {
            return handleHonouraryChat(command.substring(3));
        }

        // /v, /a and /encourage go to the server while the local rank cache doesn't show staff,
        // and the cache is refreshed for the next try. From here on the bare word matches too
        // (argsAfter): typed chat arrives trimmed, and a bare /v must reach its usage line.
        String args;
        if ((args = argsAfter(command, "v")) != null) {
            if (!staffOrRefresh()) return false;
            return handleStaffChat(args.trim());
        }
        if ((args = argsAfter(command, "a")) != null) {
            if (!staffOrRefresh()) return false;
            return handleAnnounce(args.trim());
        }
        if ((args = argsAfter(command, "encourage")) != null) {
            if (!staffOrRefresh()) return false;
            return handleEncourage(args.trim());
        }
        // Gated on the server's own answer, and refuses with a message instead of passing through.
        if ((args = argsAfter(command, "wv check")) != null) {
            if (!GuildStateManager.isConfirmedStaff()) {
                ChatUtils.sendLocalMessage(
                        Component.literal("/wv check is restricted to authenticated stewards.")
                                .withStyle(ChatFormatting.RED));
                return true;
            }
            return handleWvCheck(args.trim());
        }

        // Only a Returners member can invite to Returners, so anyone else's goes to the server,
        // which answers it. InviteGate sends the invite itself when it allows it.
        if (command.regionMatches(true, 0, "gu invite ", 0, 10)) {
            if (!GuildStateManager.isReturners()) return false;
            String target = extractFirstToken(command.substring(10));
            if (target.isEmpty()) return false;
            InviteGate.checkInvite(target);
            return true;
        }
        if (command.regionMatches(true, 0, "guild invite ", 0, 13)) {
            if (!GuildStateManager.isReturners()) return false;
            String target = extractFirstToken(command.substring(13));
            if (target.isEmpty()) return false;
            InviteGate.checkInvite(target);
            return true;
        }

        // A caution can end in a real /gu kick or /gu rank, so these need the server's own
        // isConfirmedStaff(), never the local rank cache. /caution-go is /caution without the
        // preflight: the confirm prompt's buttons put it in the chat box for staff to send, since a
        // button that ran it would skip this hook.
        if ((args = argsAfter(command, "caution-go")) != null) {
            if (!GuildStateManager.isConfirmedStaff()) return false;
            CautionCommands.runCautionGo(args);
            return true;
        }
        if ((args = argsAfter(command, "caution")) != null) {
            if (!GuildStateManager.isConfirmedStaff()) return false;
            CautionCommands.runCaution(args);
            return true;
        }
        if ((args = argsAfter(command, "warn")) != null) {
            if (!GuildStateManager.isConfirmedStaff()) return false;
            CautionCommands.runWarn(args);
            return true;
        }
        if ((args = argsAfter(command, "eject")) != null) {
            if (!GuildStateManager.isConfirmedStaff()) return false;
            CautionCommands.runEject(args);
            return true;
        }
        return false;
    }

    /**
     * The arguments after {@code word} in a typed command, ignoring case: {@code ""} when the
     * command is the bare word, the rest after {@code word + " "}, or {@code null} when it is
     * some other command. {@code "caution-go x"} is therefore not {@code "caution"}, and
     * {@code "vote"} is not {@code "v"}.
     */
    // Package-private for unit tests. See GuildChatDispatcherTest.
    static String argsAfter(String command, String word) {
        if (command.equalsIgnoreCase(word)) return "";
        int n = word.length();
        if (command.length() > n
                && command.charAt(n) == ' '
                && command.regionMatches(true, 0, word, 0, n)) {
            return command.substring(n + 1);
        }
        return null;
    }

    private static boolean staffOrRefresh() {
        if (GuildStateManager.isStaff()) return true;
        GuildStateManager.refreshStaffStatusIfNeeded(true);
        return false;
    }

    /** The first word of {@code args}, or an empty string. */
    private static String extractFirstToken(String args) {
        String trimmed = args.trim();
        if (trimmed.isEmpty()) return "";
        int sp = trimmed.indexOf(' ');
        return sp < 0 ? trimmed : trimmed.substring(0, sp);
    }

    // ── /g — Guild chat ─────────────────────────────────────────────────

    /**
     * Handles {@code /g <message>}.
     *
     * <p>A waitlister's line, and a Returner's while they sit in a world queue, is relayed over
     * the WebSocket. Any other Returner's goes to the game server, re-sent with its spoilers
     * encoded if it has any, or refused if that passes Wynncraft's 253 characters. Anyone else's
     * is left alone.</p>
     */
    private static boolean handleGuildChat(String message) {
        // Waitlist (guildless) relay
        if (GuildStateManager.isGuildless() && GuildStateManager.isWaitlistUnlocked()) {
            VetsLogger.debug("Intercepted /g for waitlist bridge relay");
            String outMessage =
                    !Boolean.FALSE.equals(VetsConfig.getTriState(VetsConfigKeys.HANDLE_SPOILERS))
                            ? SpoilerCodec.encodeSpoilers(message)
                            : message;
            relayWaitlistChat(outMessage);
            return true;
        }

        // The game server drops /g while the client sits in a world queue.
        if (GuildStateManager.isReturners() && QueueStateManager.isInQueue()) {
            VetsLogger.debug("Intercepted /g for queued-Returners bridge relay");
            String outMessage =
                    !Boolean.FALSE.equals(VetsConfig.getTriState(VetsConfigKeys.HANDLE_SPOILERS))
                            ? SpoilerCodec.encodeSpoilers(message)
                            : message;
            relayQueuedReturnersChat(outMessage);
            return true;
        }

        // Returners spoiler encoding
        if (GuildStateManager.isReturners()
                && !Boolean.FALSE.equals(VetsConfig.getTriState(VetsConfigKeys.HANDLE_SPOILERS))
                && SpoilerCodec.containsPipeSpoiler(message)) {
            String encoded = SpoilerCodec.encodeSpoilers(message);
            if (encoded.length() > GUILD_CHAT_MAX_LENGTH) {
                refuseEncodedSpoilers("Wynn's", GUILD_CHAT_MAX_LENGTH);
                return true;
            }
            sendCommandBypassed("g " + encoded);
            return true;
        }

        return false; // let normal /g pass through
    }

    // ── /wg — Honourary guild chat ──────────────────────────────────────

    private static boolean handleHonouraryChat(String message) {
        if (GuildStateManager.isHonouraryUnlocked()) {
            VetsLogger.debug("Intercepted /wg for honourary bridge relay");
            String outMessage =
                    !Boolean.FALSE.equals(VetsConfig.getTriState(VetsConfigKeys.HANDLE_SPOILERS))
                            ? SpoilerCodec.encodeSpoilers(message)
                            : message;
            relayHonouraryChat(outMessage);
        } else {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "This feature is restricted to honourary users. If you think you"
                                            + " should have /wg, follow ~vetsmod in #bot-commands"
                                            + " to fix your perms.")
                            .withStyle(ChatFormatting.RED));
        }
        return true;
    }

    // ── /v — Staff chat ─────────────────────────────────────────────────

    private static boolean handleStaffChat(String message) {
        if (StreamerModeChatDetector.isInStream()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Cannot send /v messages while in /stream mode.")
                            .withStyle(ChatFormatting.RED));
            return true;
        }

        if (message.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /v <message>").withStyle(ChatFormatting.RED));
            return true;
        }

        if (message.length() > STAFF_CHAT_MAX_LENGTH) {
            refuseTooLong("/v", STAFF_CHAT_MAX_LENGTH);
            return true;
        }

        dispatchStaffChat(message);
        return true;
    }

    // ── /a — Staff announcement ─────────────────────────────────────────

    private static boolean handleAnnounce(String message) {
        if (message.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /a <message>").withStyle(ChatFormatting.RED));
            return true;
        }

        if (message.length() > ANNOUNCE_MAX_LENGTH) {
            refuseTooLong("/a", ANNOUNCE_MAX_LENGTH);
            return true;
        }

        DispatchCoordinator.executeWithStaffEligibilityGate(
                () -> sendCommandBypassed("g \u203C" + message));
        return true;
    }

    // ── /encourage — Encourage update ───────────────────────────────────

    private static boolean handleEncourage(String version) {
        if (version.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /encourage <version>").withStyle(ChatFormatting.RED));
            return true;
        }

        DispatchCoordinator.executeWithStaffEligibilityGate(
                () ->
                        sendCommandBypassed(
                                "g \u26A0\u26A0\u26A0 If you had vetsmod, you would see a rainbow! For more info, use ~vetsmod in #bot-commands on vetscord. (v"
                                        + version
                                        + ") \u26A0\u26A0\u26A0"));
        return true;
    }

    // ── /wv check — Player lookup ───────────────────────────────────────

    private static boolean handleWvCheck(String playerName) {
        if (playerName.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Usage: /wv check <playerName>")
                            .withStyle(ChatFormatting.RED));
            return true;
        }

        UserInfoFetcher.checkUser(playerName);
        // The same caution history Discord's ~warnings shows.
        CautionCommands.runCheckCautions(playerName);
        return true;
    }

    // ── Shared helpers ──────────────────────────────────────────────────

    private static void refuseTooLong(String command, int limit) {
        ChatUtils.sendLocalMessage(
                Component.literal(command + " messages are limited to " + limit + " characters.")
                        .withStyle(ChatFormatting.RED));
    }

    /** For a line that only encoding its spoilers has made too long for {@code whose} limit. */
    private static void refuseEncodedSpoilers(String whose, int limit) {
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Encoding your spoilers would exceed "
                                        + whose
                                        + " "
                                        + limit
                                        + " character limit.")
                        .withStyle(ChatFormatting.RED));
    }

    /**
     * Strips the {@link org.wynnvets.chat.BannedChars BannedChars} from a relay's text: a relayed
     * line skips Wynncraft's chat filter, and its local echo skips the server's.
     *
     * <p>Call it after {@code encodeSpoilers}, which strips the spoilers' content as it encodes
     * them, and never on the rank, whose pill is made of soft-set glyphs.</p>
     *
     * @return the text to relay, or {@code null} for a line to neither send nor echo: one with only
     *     whitespace left, or, with a red line, one over {@link #RELAY_MAX_LENGTH}
     */
    private static String relayText(String message) {
        String text = BannedChars.stripAll(message);
        if (text.isBlank()) {
            VetsLogger.debug("Dropped a relay line left blank by the banned-character strip");
            return null;
        }
        // The server trims before it cuts, and a Wynntils chat tab puts spaces in front.
        if (text.strip().length() > RELAY_MAX_LENGTH) {
            refuseEncodedSpoilers("the relay's", RELAY_MAX_LENGTH);
            return null;
        }
        return text;
    }

    /**
     * Whether a relay may go ahead, with a red "Not sent" line when the inbound socket is down.
     * {@link org.wynnvets.api.V1ApiManager#sendInbound V1ApiManager#sendInbound} drops a frame
     * silently then, so the local echo would show a line nobody received. A frame the server
     * refuses later is reported by {@link #onRelayAck}.
     */
    private static boolean relayConnected() {
        if (V1ApiManager.isInboundConnected()) return true;
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Not sent: vetsmod is not connected to the vets API right now."
                                        + " Try again in a few seconds.")
                        .withStyle(ChatFormatting.RED));
        return false;
    }

    private static void relayWaitlistChat(String message) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) return;
        if (!relayConnected()) return;
        String text = relayText(message);
        if (text == null) return;

        String username = resolveUsername(minecraft);
        OutboundDisplayHandler.queuePendingSelfMessage(username, text);
        ChatUtils.sendGuildChatMessage(GUILDLESS_SELF_RANK, username, text);
        V1ApiManager.sendInbound(
                "waitlist", "Waitlist", username, text, ack -> onRelayAck(username, text, ack));
    }

    /**
     * Follows the local echo of a relay the server refused with a red line, and drops the queued
     * self-message so it cannot swallow a later identical line. Silent when the outcome is
     * unknown (a lost socket or no reply), since the line may have been delivered. Runs on
     * whichever thread answered, so it moves to the client thread.
     */
    private static void onRelayAck(String username, String text, JsonObject ack) {
        String refusal = relayRefusalLine(ack);
        if (refusal == null) return;
        VetsLogger.debug("Relay refused by the server: {}", ack);
        McUtils.mc()
                .execute(
                        () -> {
                            OutboundDisplayHandler.dropPendingSelfMessage(username, text);
                            ChatUtils.sendLocalMessage(
                                    Component.literal(refusal).withStyle(ChatFormatting.RED));
                        });
    }

    /**
     * The red line for a relay's ack: {@code Not delivered (<reason>)} for a refusal, or
     * {@code null} for an ok ack or one whose outcome is unknown. The reason names the known
     * server and client details briefly; any other detail is shown as sent, without a trailing
     * period and cut to 80 characters.
     */
    // Package-private for unit tests. See GuildChatDispatcherTest.
    static String relayRefusalLine(JsonObject ack) {
        if ("ok".equals(Json.optString(ack, "status", "error"))
                || Json.optString(ack, "outcome_unknown", null) != null) {
            return null;
        }
        return "Not delivered (" + refusalReason(Json.optString(ack, "detail", "")) + ")";
    }

    private static final int REFUSAL_DETAIL_MAX = 80;

    private static String refusalReason(String detail) {
        if (detail.equals("Inbound processing is disabled")) return "relay paused";
        if (detail.startsWith("Authentication required") || detail.startsWith("auth rejected")) {
            return "not authenticated";
        }
        if (detail.startsWith("Your tier (")) return "not allowed for your tier";
        if (detail.equals("Server busy")) return "server busy";
        if (detail.equals("Connection closed before reply.")
                || detail.equals("Inbound WebSocket not connected.")) {
            return "connection closed";
        }
        String reason = detail.endsWith(".") ? detail.substring(0, detail.length() - 1) : detail;
        if (reason.isBlank()) return "refused";
        return reason.length() > REFUSAL_DETAIL_MAX
                ? reason.substring(0, REFUSAL_DETAIL_MAX - 1) + "\u2026"
                : reason;
    }

    /**
     * Relays a queued Returner's guild line, with a local echo in place of the server's.
     *
     * <p>The frame's type is {@code queue} rather than {@code guild}: a client drops a relayed
     * {@code guild} line for a Returner, who has it from the game already, and nobody has this
     * one. temporary-server posts it to Discord as {@code [Guild]}, like any guild line.
     * It rejects a {@code queue} frame with no rank, so a player whose rank nothing knows
     * ({@link GuildStateManager#relayRank()}) gets a red "Not sent" line and no echo.</p>
     */
    private static void relayQueuedReturnersChat(String message) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) return;
        if (!relayConnected()) return;
        String text = relayText(message);
        if (text == null) return;

        String rank = GuildStateManager.relayRank();
        if (rank.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "Not sent: your guild rank isn't known yet. "
                                            + (Subsystem.GUILD_RANK.isOn()
                                                    ? "Wynntils reads it when you join a world. If"
                                                            + " that didn't work, join with a"
                                                            + " different character."
                                                    : SubsystemNotice.offUntilUpdated(
                                                            Subsystem.GUILD_RANK)))
                            .withStyle(ChatFormatting.RED));
            return;
        }

        String username = resolveUsername(minecraft);
        OutboundDisplayHandler.queuePendingSelfMessage(username, text);
        // The echo's pill shows the display label; the frame keeps the raw rank, which
        // older clients whitelist and receivers remap (RankDisplayMap).
        ChatUtils.sendGuildChatMessage(RankDisplayMap.displayFor(rank), username, text);
        V1ApiManager.sendInbound(
                "queue", rank, username, text, ack -> onRelayAck(username, text, ack));
    }

    private static void relayHonouraryChat(String message) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) return;
        if (!relayConnected()) return;
        String text = relayText(message);
        if (text == null) return;

        String username = resolveUsername(minecraft);
        OutboundDisplayHandler.queuePendingSelfMessage(username, text);
        ChatUtils.sendHonouraryChatMessage(HONOURARY_SELF_RANK, username, text);
        V1ApiManager.sendInbound(
                "honourary", "Honourary", username, text, ack -> onRelayAck(username, text, ack));
    }

    private static void dispatchStaffChat(String typed) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) return;
        // The echo renders this text locally. DispatchCoordinator refuses a blank result.
        String message = BannedChars.stripHard(typed);

        String username = resolveUsername(minecraft);
        // With no rank known for the player, the echo's pill falls back to the lowest staff one.
        String rank =
                StaffRanksPoller.confirmedRankFor(username)
                        .orElseGet(
                                () -> {
                                    String selfRank = GuildStateManager.selfStaffRank();
                                    return (selfRank == null || selfRank.isEmpty())
                                            ? "strategist"
                                            : selfRank;
                                });

        DispatchCoordinator.dispatchStaffChatWithEligibilityGate(username, message, rank);
    }

    private static String resolveUsername(Minecraft minecraft) {
        String username = GuildStateManager.playerName();
        if (username == null || username.isEmpty()) {
            username = minecraft.player.getName().getString();
        }
        return username;
    }
}
