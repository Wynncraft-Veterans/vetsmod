package org.wynnvets.chat.emote;

import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.guild.GuildStateManager;

/**
 * Whether vets chat draws its emotes: while {@code showEmotes} is on, as it is by default, emoji
 * and Discord {@code :shortcodes:} in vets chat draw in Noto Emoji Bold. Only vets-scoped lines
 * get them: VETS' native guild chat, the server's guild, queue, waitlist, honourary and bridge
 * lines, the {@code /wg} and queue echoes, staff alerts and {@code /v}. See
 * {@code vetsmod_emotes.md}.
 *
 * <p>The drawing is {@link EmoteFormatter}'s, called by each vets-scoped line's builder when
 * {@link #applies()} passes, and by {@link org.wynnvets.chat.rewriter.GuildEmoteRewriter
 * GuildEmoteRewriter} for a guild line the other rewriters leave as the server sent it. The
 * setting is read as each line is built, so changing it with {@code /wv config} needs no reload;
 * lines already in chat stay as they were drawn.</p>
 */
public final class EmoteGate {

    private EmoteGate() {}

    /** Whether {@code showEmotes} is on, whatever the guild is. */
    public static boolean isOn() {
        return VetsConfig.get(VetsConfigKeys.SHOW_EMOTES);
    }

    /**
     * Whether a vets-scoped line built now gets its emotes: the setting is on and the mod is
     * unlocked. The one gate every call site asks.
     */
    public static boolean applies() {
        return isOn() && GuildStateManager.isUnlocked();
    }
}
