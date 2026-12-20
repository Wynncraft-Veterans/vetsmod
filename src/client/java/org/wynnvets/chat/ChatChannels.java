package org.wynnvets.chat;

import com.wynntils.core.components.Handlers;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.type.RecipientType;
import net.minecraft.network.chat.Component;

/**
 * Who a chat line is from, by the Wynncraft channel Wynntils says it came through, so that text a
 * player wrote is never taken for the server's, or for another player's.
 */
public final class ChatChannels {

    private ChatChannels() {}

    /**
     * Reads a line from the guild channel, with the sender's real name where the line shows a
     * nickname.
     *
     * <p>The channel matters: any other can put a name where the sender's goes. A private message
     * to a staff member parses as one from them.</p>
     *
     * @param line the chat component, whose hover text holds the real name
     * @param text its raw text
     * @return the sender and the body, or {@code null} for a line from anywhere else
     */
    public static GuildChatLine.Parsed guildLine(Component line, String text) {
        GuildChatLine.Parsed parsed = GuildChatLine.parse(text);
        if (parsed == null) return null;
        if (!isGuild(line)) return null;
        return new GuildChatLine.Parsed(
                NickResolver.realUsernameOrFallback(line, parsed.username()), parsed.message());
    }

    /**
     * Whether a line came through the guild channel: the player's own guild, whichever guild
     * that is.
     *
     * @param line the chat component
     * @return {@code true} for a line of guild chat
     */
    public static boolean isGuild(Component line) {
        return channelOf(StyledText.fromComponent(line)) == RecipientType.GUILD;
    }

    /**
     * The text of a line the server itself wrote, without its badge, other glyph art and
     * formatting. A badge does not make it a player's: the server can answer a guild or party
     * command under that channel's badge, but only a player's line has a name and a colon.
     *
     * @return the trimmed text, or {@code null} for a line in a channel whose text players choose,
     *     and for one of glyph art alone
     */
    public static String serverText(Component line) {
        StyledText text = StyledText.fromComponent(line);
        String plain = text.getStringWithoutFormatting();
        boolean aPlayers =
                switch (channelOf(text)) {
                    case INFO, CLIENTSIDE, GAME_MESSAGE -> false;
                    default -> plain.indexOf(':') >= 0;
                };
        if (aPlayers) return null;
        String stripped = PillCodec.stripCustomGlyphs(plain).trim();
        return stripped.isEmpty() && !plain.isBlank() ? null : stripped;
    }

    private static RecipientType channelOf(StyledText line) {
        return Handlers.Chat.getRecipientType(line);
    }
}
