package org.wynnvets.chat.rewriter;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.wynnvets.chat.ChatChannels;
import org.wynnvets.chat.GuildChatLine;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.MessageBodyFormatter;
import org.wynnvets.extras.emotes.ExtrasEmotes;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.guild.GuildStateManager;

/**
 * Rewrites incoming guild chat alerts from staff that begin with the double-bang marker.
 */
public final class StaffGuildAlertRewriter {

    private static final String ALERT_PREFIX = "‼";
    private static final String SHOUT_SYMBOL_PREFIX =
            "\uDAFF\uDFFC\uE015\uDAFF\uDFFF\uE002\uDAFF\uDFFE";
    private static final String ALERT_FRAME_OPEN = "\uE010\u2064";
    private static final String ALERT_FRAME_SEGMENT = "\uE00F\uE012";
    private static final String ALERT_FRAME_CLOSE = "\uE011";

    private static final Style SHOUT_PREFIX_STYLE =
            Style.EMPTY
                    .withFont(new FontDescription.Resource(Identifier.parse("chat/prefix")))
                    .withColor(ChatFormatting.LIGHT_PURPLE)
                    .withoutShadow();
    private static final Style ALERT_FRAME_STYLE =
            Style.EMPTY.withColor(ChatFormatting.DARK_PURPLE);
    private static final Style ALERT_TEXT_STYLE = Style.EMPTY.withColor(ChatFormatting.WHITE);
    private static final Style ALERT_BODY_STYLE =
            Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE);
    private static final Style ALERT_BODY_BOLD_STYLE = ALERT_BODY_STYLE.withBold(true);

    private StaffGuildAlertRewriter() {}

    /**
     * Attempts to display an outbound WebSocket guild or queue message as a
     * staff alert.
     *
     * <p>Unlike {@link #tryRewrite}, this variant works with pre-parsed fields
     * from the outbound JSON (no Minecraft {@link Component} parsing needed).
     * {@link org.wynnvets.chat.OutboundDisplayHandler OutboundDisplayHandler}
     * calls it for each {@code guild} or {@code queue} frame that passes its
     * gates: chat this client does not also see in Wynncraft's own guild
     * channel. For a Returner that is queue relays, plus guild frames while
     * queued; a waitlist- or honourary-unlocked user gets both types. Those
     * users get them because the outbound socket authenticates only against a server
     * advertising {@code chat_tiers: "all"}, which gives every member tier every chat
     * type; an older temporary-server's tier filter would have withheld both types
     * from them.</p>
     *
     * @param username the sender's username (already resolved by the server)
     * @param message  the message body (may start with {@code ‼})
     * @return {@code true} if the message was displayed as an alert
     */
    public static boolean tryRewriteOutbound(String username, String message) {
        if (!isCurrentStaffSender(username)) {
            return false;
        }

        String trimmed = message.stripLeading();
        if (!trimmed.startsWith(ALERT_PREFIX)) {
            return false;
        }

        String alertMessage = trimmed.substring(ALERT_PREFIX.length()).stripLeading();
        boolean boldBody = alertMessage.startsWith("!");
        if (boldBody) {
            alertMessage = alertMessage.substring(1).stripLeading();
        }

        Style bodyStyle = boldBody ? ALERT_BODY_BOLD_STYLE : ALERT_BODY_STYLE;

        MutableComponent body =
                Component.empty()
                        .append(Component.literal(SHOUT_SYMBOL_PREFIX).setStyle(SHOUT_PREFIX_STYLE))
                        .append(Component.literal(" ").setStyle(bodyStyle))
                        .append(buildAlertPill())
                        .append(Component.literal(": ").setStyle(bodyStyle))
                        .append(
                                MessageBodyFormatter.formatMessageBody(
                                        alertMessage, bodyStyle, ExtrasEmotes.applies()));

        LocalChatDispatch.dispatchToChat(body, SHOUT_PREFIX_STYLE);
        return true;
    }

    /**
     * Attempts to rewrite a guild chat message as a staff alert.
     *
     * @param message       the original chat component (used to resolve nicknames via hover text)
     * @param messageString the raw chat line
     * @return {@code true} if the message was rewritten (caller should cancel)
     */
    public static boolean tryRewrite(Component message, String messageString) {
        GuildChatLine.Parsed parsed = ChatChannels.guildLine(message, messageString);
        if (parsed == null || !isCurrentStaffSender(parsed.username())) {
            return false;
        }

        String trimmed = parsed.message().stripLeading();
        if (!trimmed.startsWith(ALERT_PREFIX)) {
            return false;
        }

        String alertMessage = trimmed.substring(ALERT_PREFIX.length()).stripLeading();
        boolean boldBody = alertMessage.startsWith("!");
        if (boldBody) {
            alertMessage = alertMessage.substring(1).stripLeading();
        }

        Style bodyStyle = boldBody ? ALERT_BODY_BOLD_STYLE : ALERT_BODY_STYLE;
        // Any guild's staff can alert their own guild: only an alert in VETS' gets emotes.
        boolean emotes = ExtrasEmotes.applies() && GuildStateManager.isVetsGuildChat();

        MutableComponent body =
                Component.empty()
                        .append(Component.literal(SHOUT_SYMBOL_PREFIX).setStyle(SHOUT_PREFIX_STYLE))
                        .append(Component.literal(" ").setStyle(bodyStyle))
                        .append(buildAlertPill())
                        .append(Component.literal(": ").setStyle(bodyStyle))
                        .append(
                                MessageBodyFormatter.formatMessageBody(
                                        alertMessage, bodyStyle, emotes));

        LocalChatDispatch.dispatchToChat(body, SHOUT_PREFIX_STYLE);
        return true;
    }

    private static MutableComponent buildAlertPill() {
        MutableComponent pill = Component.empty();

        pill.append(Component.literal(ALERT_FRAME_OPEN).setStyle(ALERT_FRAME_STYLE));
        appendAlertGlyph(pill, '\uE040'); // A
        appendAlertGlyph(pill, '\uE04B'); // L
        appendAlertGlyph(pill, '\uE044'); // E
        appendAlertGlyph(pill, '\uE051'); // R
        appendAlertGlyph(pill, '\uE053'); // T
        pill.append(Component.literal(ALERT_FRAME_CLOSE).setStyle(ALERT_FRAME_STYLE));

        return pill;
    }

    private static void appendAlertGlyph(MutableComponent pill, char glyph) {
        pill.append(Component.literal(ALERT_FRAME_SEGMENT).setStyle(ALERT_FRAME_STYLE));
        pill.append(Component.literal(String.valueOf(glyph)).setStyle(ALERT_TEXT_STYLE));
    }

    private static boolean isCurrentStaffSender(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }

        String normalized = username.trim();
        if (StaffRanksPoller.confirmedRankFor(normalized).isPresent()) {
            return true;
        }

        String[] variants = normalized.split("/");
        for (String variant : variants) {
            String candidate = variant.trim();
            if (!candidate.isEmpty() && StaffRanksPoller.confirmedRankFor(candidate).isPresent()) {
                return true;
            }
        }

        return false;
    }
}
