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
 * <p>The line is cut where {@link GuildChatLine#parseServerLine} says its body starts. The header
 * before it is kept fragment by fragment, so the name keeps its nick hover and Wynntils still
 * reads the line as guild chat. The body is rebuilt as {@link ServerGuildChatRewriter} rebuilds
 * one ({@link GuildLineBody}): interactive fragments such as an item share kept, the server's
 * continuations stripped, spoilers decoded, so a line with both never reaches
 * {@link SpoilerRewriter}, whose path across fragments drops an item's hover. Its text keeps the
 * server's colour when its plain fragments share one ({@link GuildLineBody#baseStyle}). It is
 * dispatched with the guild badge's style for its wrap markers and no badge of its own, since it
 * already has the server's. As with {@link ServerGuildChatRewriter}'s lines, the dispatch passes
 * Wynntils again, so a mention in it chimes twice, and from inside a packet's task it is queued,
 * so it can land after a later line of the same batch.</p>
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
