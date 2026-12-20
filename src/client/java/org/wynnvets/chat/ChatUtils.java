package org.wynnvets.chat;

import com.wynntils.utils.mc.McUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.wynnvets.chat.emote.EmoteFormatter;
import org.wynnvets.extras.emotes.ExtrasEmotes;
import org.wynnvets.fetcher.polling.SupportersPoller;

/**
 * Centralized utility for sending formatted chat messages to the local player.
 * Heavily inspired by pixlze's guild-api
 *
 * <p>Mod-initiated chat output goes through this class's send methods, which prefix a
 * {@link Prepend} badge and hand the line to {@link LocalChatDispatch}; a chat rewriter that has
 * rebuilt a whole line calls {@link LocalChatDispatch} itself. The guild-style send methods
 * produce {@code <badge> <pill> <username>: <message>}.</p>
 */
public final class ChatUtils {

    /**
     * Style used for the rank pill, separator and message body of guild chat (the
     * counterpart of {@link #HONOURARY_RANK_STYLE}).
     */
    public static final Style RANK_STYLE = Style.EMPTY.withColor(ChatFormatting.AQUA);

    /** Style used for the display-name portion of guild chat. */
    public static final Style NAME_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_AQUA);

    /** Style used for the rank pill / separator / message body of honourary chat. */
    public static final Style HONOURARY_RANK_STYLE =
            Style.EMPTY.withColor(ChatFormatting.DARK_AQUA);

    /**
     * Style used for the display-name portion of honourary chat. It is one off aqua (0x55FFFF), a
     * difference no eye sees, because hspmod takes a line in that exact colour for guild chat: an
     * HSP member running both mods would otherwise leak bridge lines into HSP's own chat bridge.
     */
    public static final Style HONOURARY_NAME_STYLE =
            Style.EMPTY.withColor(TextColor.fromRgb(0x56FFFF));

    /** Red style for the {@code /v} staff-channel pill frame, separator and message body. */
    public static final Style ADMIN_RANK_STYLE = Style.EMPTY.withColor(ChatFormatting.RED);

    /** Dark-red style for {@code /v} staff-channel display names. */
    public static final Style ADMIN_NAME_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_RED);

    private ChatUtils() {}

    // ── Simple messages ────────────────────────────────────────────────

    /** Shows a mod message under the {@link Prepend#DEFAULT} badge. */
    public static void sendLocalMessage(Component message) {
        sendLocalMessage(message, Prepend.DEFAULT);
    }

    /**
     * As {@link #sendLocalMessage(Component)}, but always with the full badge, which sets a command
     * response apart from the one before it. Use it for the first line of a response and
     * {@link #sendLocalMessage(Component)} for the rest, which then get the compact indicator.
     */
    public static void sendLocalMessageNewBlock(Component message) {
        LocalChatDispatch.dispatchBadged(Prepend.DEFAULT, message, false, true);
    }

    /**
     * Marks the start of a new render block for a run of {@link #sendLocalMessage} lines that
     * follows: the next badge is the full one ({@link Prepend#resetDedup()}). The reset is queued
     * on the render thread, so it stays in order with the dispatches that follow it, which a
     * direct {@code Prepend.resetDedup()} from a worker thread would not.
     */
    public static void beginNewBlock() {
        McUtils.mc().execute(Prepend::resetDedup);
    }

    /** Shows a mod message under the given badge. */
    public static void sendLocalMessage(Component message, Prepend prepend) {
        LocalChatDispatch.dispatchBadged(prepend, message, false, false);
    }

    /**
     * A button that fills the chat box, for the player to send with Enter.
     *
     * @param text the button
     * @param suggestion what it fills the chat box with
     * @param hover its hover text
     * @param color its colour
     */
    public static MutableComponent clickSuggest(
            String text, String suggestion, String hover, ChatFormatting color) {
        return Component.literal(text)
                .withStyle(
                        Style.EMPTY
                                .withColor(color)
                                .withClickEvent(new ClickEvent.SuggestCommand(suggestion))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal(hover))));
    }

    // ── Guild-style messages (<badge> <pill> <username>: <message>) ───

    /**
     * Shows {@code <guild badge> <pill> <displayName>: <message>} in the guild-chat styling.
     *
     * @param rank the rank label, or an already encoded pill; may be empty for no pill
     */
    public static void sendGuildChatMessage(String rank, String displayName, String message) {
        boolean emotes = ExtrasEmotes.applies();
        sendGuildStyleLine(
                Prepend.GUILD,
                RANK_STYLE,
                NAME_STYLE,
                rank,
                displayName,
                MessageBodyFormatter.formatMessageBody(message, RANK_STYLE, emotes),
                emotes);
    }

    /**
     * {@link #sendGuildChatMessage} in the honourary styling: its own badge glyph, and the rank and
     * name colours swapped, so it is told apart from Returners guild chat.
     *
     * <p>It is for {@code /wg} echoes and for every relayed line an honourary-unlocked client
     * shows. The viewer's unlock decides, not the frame's type: another viewer gets an
     * {@code honourary} frame through {@link #sendGuildChatMessage}.</p>
     */
    public static void sendHonouraryChatMessage(String rank, String displayName, String message) {
        boolean emotes = ExtrasEmotes.applies();
        sendGuildStyleLine(
                Prepend.GUILD_HONOURARY,
                HONOURARY_RANK_STYLE,
                HONOURARY_NAME_STYLE,
                rank,
                displayName,
                MessageBodyFormatter.formatMessageBody(message, HONOURARY_RANK_STYLE, emotes),
                emotes);
    }

    /**
     * Sends a guild-chat–style message in the red {@code /v} staff-channel styling with a
     * custom pre-styled rank pill component. The badge is {@link Prepend#STAFF_CHANNEL}, whose
     * dedup is separate from {@link Prepend#GUILD}'s.
     */
    public static void sendGuildChatMessageRed(
            Component rankComponent, String displayName, String message) {
        MutableComponent body = Component.empty();

        if (rankComponent != null && !rankComponent.getString().trim().isEmpty()) {
            body.append(rankComponent).append(" ");
        }

        body.append(Component.literal(displayName).setStyle(ADMIN_NAME_STYLE))
                .append(Component.literal(": ").setStyle(ADMIN_RANK_STYLE))
                .append(
                        MessageBodyFormatter.formatMessageBody(
                                message, ADMIN_RANK_STYLE, ExtrasEmotes.applies()));

        LocalChatDispatch.dispatchBadged(Prepend.STAFF_CHANNEL, body, false, false);
    }

    /**
     * {@link #sendGuildChatMessage} with an already built body, such as animated text. The body and
     * the name get no emotes.
     */
    public static void sendGuildChatMessageWithBody(
            String rank, String displayName, Component bodyComponent) {
        sendGuildStyleLine(
                Prepend.GUILD, RANK_STYLE, NAME_STYLE, rank, displayName, bodyComponent, false);
    }

    /** {@link #sendGuildChatMessageWithBody} in the honourary styling. */
    public static void sendHonouraryChatMessageWithBody(
            String rank, String displayName, Component bodyComponent) {
        sendGuildStyleLine(
                Prepend.GUILD_HONOURARY,
                HONOURARY_RANK_STYLE,
                HONOURARY_NAME_STYLE,
                rank,
                displayName,
                bodyComponent,
                false);
    }

    /**
     * Builds and dispatches {@code <badge> <pill> <displayName>: <message>} for the guild and
     * honourary senders above, which differ only in badge, styles and how the message is built.
     *
     * @param nameEmotes whether to draw the name's Unicode emoji as emotes
     */
    private static void sendGuildStyleLine(
            Prepend prepend,
            Style rankStyle,
            Style nameStyle,
            String rank,
            String displayName,
            Component message,
            boolean nameEmotes) {
        String normalizedRank = rank == null ? "" : rank.trim();

        // The waitlist and honourary self-echoes pass a pill, which comes back as it is.
        String pillText = normalizedRank.isEmpty() ? "" : encodePillIfAscii(normalizedRank);

        MutableComponent body = Component.empty();

        boolean isSupporter = !pillText.isEmpty() && SupportersPoller.isSupporter(displayName);

        if (!pillText.isEmpty()) {
            body.append(PillFormatter.formatPill(pillText, displayName, rankStyle, isSupporter))
                    .append(" ");
        }

        appendName(body, displayName, nameStyle, nameEmotes);
        body.append(Component.literal(": ").setStyle(rankStyle)).append(message);

        LocalChatDispatch.dispatchBadged(prepend, body, isSupporter, false);
    }

    /** Shows a {@code /v} line, the sender's own echo or a received one. */
    public static void sendStaffChannelMessage(String displayName, String message, String rank) {
        sendGuildChatMessageRed(buildStaffPillComponent(rank), displayName, message);
    }

    /**
     * The red {@code /v} pill, labelled with the rank's {@link RankDisplayMap#vTagFor /v tag}, or
     * {@code "staff"} for a rank without one: the sender's own echo can come before their rank is
     * known.
     */
    public static Component buildStaffPillComponent(String rank) {
        String vTag = RankDisplayMap.vTagFor(rank);
        String label = vTag != null ? vTag : "staff";
        return buildFramedPill(label, ADMIN_RANK_STYLE.withoutShadow());
    }

    /**
     * A dark-on-light pill, {@link PillCodec}'s local style, for a line that came through
     * Wynncraft's own guild channel or staff chat.
     *
     * @param label      the ASCII label, in any case
     * @param frameStyle the style of the frame; the letters are black
     */
    public static MutableComponent buildFramedPill(String label, Style frameStyle) {
        return PillCodec.encodeLocal(label, frameStyle);
    }

    /**
     * A light-on-dark pill, {@link PillCodec}'s remote style, for a relayed line. An already
     * encoded pill is returned unchanged.
     */
    public static String encodePillIfAscii(String text) {
        return PillCodec.encodeRemote(text);
    }

    /**
     * Appends a sender's name in {@code style}, with its Unicode emoji drawn as emotes when
     * {@code emotes} is set: a relayed Discord name can hold them.
     */
    private static void appendName(
            MutableComponent body, String displayName, Style style, boolean emotes) {
        if (emotes) {
            EmoteFormatter.appendName(body, displayName, style);
        } else {
            body.append(Component.literal(displayName).setStyle(style));
        }
    }
}
