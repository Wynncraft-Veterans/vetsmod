package org.wynnvets.extras.emotes;

import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.guild.GuildStateManager;

/**
 * The emotes easter egg: while {@code /wv extras emotes} is on, emoji and Discord
 * {@code :shortcodes:} in vets chat draw in Noto Emoji Bold. Only vets-scoped lines get them:
 * VETS' native guild chat, the server's guild, queue, waitlist, honourary and bridge lines, the
 * {@code /wg} and queue echoes, staff alerts and {@code /v}. See {@code vetsmod_extras.md}.
 *
 * <p>The drawing is {@link org.wynnvets.chat.emote.EmoteFormatter EmoteFormatter}'s, called by
 * each vets-scoped line's builder when {@link #applies()} passes, and by
 * {@link org.wynnvets.chat.rewriter.GuildEmoteRewriter GuildEmoteRewriter} for a guild line the
 * other rewriters leave as the server sent it. The setting is read as each line is built, so
 * turning the egg on or off needs no reload; lines already in chat stay as they were drawn.</p>
 */
public final class ExtrasEmotes {

    private ExtrasEmotes() {}

    /**
     * Whether the egg is on, whatever the guild is.
     *
     * @return the stored setting
     */
    public static boolean isOn() {
        return VetsConfig.get(VetsConfigKeys.EXTRAS_EMOTES);
    }

    /**
     * Turns the egg on or off, from the next line on.
     *
     * @param on whether emotes draw in vets chat
     */
    public static void setOn(boolean on) {
        VetsConfig.set(VetsConfigKeys.EXTRAS_EMOTES, on);
    }

    /**
     * Whether a vets-scoped line built now gets its emotes: the egg is on and the mod is unlocked.
     * The one gate every call site asks.
     *
     * @return {@code true} when emotes draw
     */
    public static boolean applies() {
        return isOn() && GuildStateManager.isUnlocked();
    }
}
