package org.wynnvets.chat.rewriter;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatChannels;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.GuildChatLine;
import org.wynnvets.chat.GuildLineBody;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.Prepend;
import org.wynnvets.chat.emote.EmoteFormatter;
import org.wynnvets.extras.emotes.ExtrasEmotes;
import org.wynnvets.guild.GuildStateManager;

/**
 * Draws the emotes of {@code /wv extras emotes} in a line of VETS' guild chat that
 * {@link ServerGuildChatRewriter} left as the server sent it: a Recruit's, an unknown rank's, a
 * supporter's while glints are off, the player's own {@code /g} echo, and a line with a spoiler.
 *
 * <p>The header is kept fragment by fragment, so the name keeps its nick hover and Wynntils still
 * reads the line as guild chat. The body is rebuilt ({@link GuildLineBody}) with interactive
 * fragments kept, the server's text colour and spoilers decoded. The line goes out with no badge
 * added, since it already has the server's.</p>
 *
 * <p>Two costs, shared with {@link ServerGuildChatRewriter}: the new line passes Wynntils again, so
 * a mention in it chimes twice, and from inside a packet's task it is queued, so it can land after
 * a later line of the same batch.</p>
 */
public final class GuildEmoteRewriter {

    private GuildEmoteRewriter() {}

    /**
     * Rewrites a line of VETS' guild chat that holds an emote, while emotes apply.
     *
     * @param component the original chat component
     * @param messageString its plain text
     * @return {@code true} if rewritten (caller should cancel the original)
     */
    public static boolean tryRewrite(Component component, String messageString) {
        if (!ExtrasEmotes.applies() || !GuildStateManager.isVetsGuildChat()) return false;
        GuildChatLine.ServerParsed parsed = GuildChatLine.parseServerLine(messageString);
        if (parsed == null) return false;
        int bodyStart = parsed.bodyCharStart();
        if (!EmoteFormatter.containsEmote(messageString.substring(bodyStart))) return false;
        if (!ChatChannels.isGuild(component)) return false;

        MutableComponent line =
                GuildLineBody.header(component, bodyStart)
                        .append(
                                GuildLineBody.extract(
                                        component,
                                        bodyStart,
                                        GuildLineBody.baseStyle(
                                                component, bodyStart, ChatUtils.RANK_STYLE),
                                        true));
        LocalChatDispatch.dispatchToChat(line, Prepend.GUILD.blockIndicatorStyle());
        return true;
    }
}
