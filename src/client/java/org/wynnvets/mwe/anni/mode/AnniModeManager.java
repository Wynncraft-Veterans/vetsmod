package org.wynnvets.mwe.anni.mode;

import com.wynntils.core.components.Models;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;

/**
 * Owns every change of the anni mode: {@link #transitionTo(AnniMode, Source)} holds the only write
 * of {@link VetsConfigKeys#VETS_ANNI_MODE}, refuses passive and aggressive while the player is
 * streaming, and prints the feedback. Write the key anywhere else and that mutex can be bypassed.
 *
 * <p>Other packages read the mode through {@link #current()}. In this package
 * {@link AnniWindowWatcher}, {@link StreamerModeChatDetector} and this class also read
 * {@link AnniMode#fromConfig()} directly.</p>
 *
 * <p>An explicit {@code /wv anni <mode>} pick is remembered in a key of its own, so the automatic
 * transitions (see {@link Source}) can force a mode for a while and {@link #preferredMode()} still
 * knows what to go back to. {@code .claude/vetsmod_mwe_anni.md}, "Mode state", has the table of
 * the three keys.</p>
 */
public final class AnniModeManager {

    /** Why a transition was requested — controls feedback wording and
     *  the DEBUG bypass. */
    public enum Source {
        /** A {@code /wv anni <mode>} command or button. The only source that records the mode as
         *  the player's own pick. */
        USER_COMMAND,
        /** {@link AnniWindowWatcher} at the end of the anni window, restoring
         *  {@link #preferredMode()}. */
        AUTO_WINDOW_CLOSE,
        /** {@link StreamerModeChatDetector} observed a stream-on line. */
        AUTO_STREAM_ACTIVATED,
        /** {@link StreamerModeChatDetector} observed a stream-off line and restores
         *  {@link #preferredMode()}. */
        AUTO_STREAM_DEACTIVATED,
        /** {@link #applyStartupDefaultIfNeeded()}. */
        AUTO_STARTUP_DEFAULT,
        /** {@code /wv debug tree anni mode set …}: skips the {@code /stream} mutex, so a mode can
         *  be tested while recording. Not recorded as the player's pick. */
        DEBUG_BYPASS_MUTEX,
    }

    private AnniModeManager() {}

    /** The current mode, read fresh from {@link VetsConfig}. */
    public static AnniMode current() {
        return AnniMode.fromConfig();
    }

    /**
     * Changes the mode, unless the target is PASSIVE or AGGRESSIVE and the player is streaming
     * ({@link Source#DEBUG_BYPASS_MUTEX} skips that check). A refusal leaves the config untouched.
     *
     * <p>What the player sees depends on the source. {@link Source#USER_COMMAND} prints the
     * reason for a refusal, and it and {@link Source#DEBUG_BYPASS_MUTEX} print "Anni mode: X (was
     * Y)" on success, also when the mode was already X. The {@code AUTO_*} sources only log: the
     * stream detector prints its own message and the other two should stay silent.</p>
     *
     * @return {@code true} if the config was written; {@code false} if the mutex refused the
     *         transition or {@code target} was {@code null}
     */
    public static boolean transitionTo(AnniMode target, Source source) {
        if (target == null) return false;
        AnniMode previous = current();
        boolean wantsActive = target != AnniMode.SILENT;
        boolean streamActive = wantsActive && source != Source.DEBUG_BYPASS_MUTEX && isInStream();
        if (streamActive) {
            // The automatic sources decline without chat: the player asked for nothing.
            if (source == Source.USER_COMMAND) {
                ChatUtils.sendLocalMessage(
                        Component.literal(
                                        "You have /stream, which is incompatible with vetsmod anni"
                                                + " features, active.")
                                .withStyle(ChatFormatting.RED)
                                .append(
                                        Component.literal(" We would strongly prefer you use ")
                                                .withStyle(ChatFormatting.GRAY))
                                .append(
                                        Component.literal("/toggle ghosts NONE")
                                                .withStyle(ChatFormatting.AQUA))
                                .append(
                                        Component.literal(
                                                        " instead, which does the same thing"
                                                                + " without hiding you from"
                                                                + " organisers!")
                                                .withStyle(ChatFormatting.GRAY)));
            } else {
                VetsLogger.debug(
                        "Anni mode transition refused ({} -> {}, source={}): /stream active",
                        previous.toConfigValue(),
                        target.toConfigValue(),
                        source);
            }
            return false;
        }

        VetsConfig.setString(VetsConfigKeys.VETS_ANNI_MODE, target.toConfigValue());

        // Remember the pick, so preferredMode() can restore it after an automatic transition has
        // overwritten VETS_ANNI_MODE.
        if (source == Source.USER_COMMAND) {
            VetsConfig.set(VetsConfigKeys.VETS_ANNI_MODE_USER_SET, true);
            VetsConfig.setString(VetsConfigKeys.VETS_ANNI_USER_MODE, target.toConfigValue());
        }

        // No confirmation for the automatic sources; see the Javadoc.
        switch (source) {
            case AUTO_STREAM_ACTIVATED:
            case AUTO_STREAM_DEACTIVATED:
            case AUTO_WINDOW_CLOSE:
            case AUTO_STARTUP_DEFAULT:
                VetsLogger.debug(
                        "Anni mode auto-changed {} -> {} (source={})",
                        previous.toConfigValue(),
                        target.toConfigValue(),
                        source);
                return true;
            default:
                break;
        }
        ChatUtils.sendLocalMessage(
                Component.literal("Anni mode: ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(
                                Component.literal(target.toConfigValue())
                                        .withStyle(modeColor(target)))
                        .append(Component.literal(" (was ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(
                                Component.literal(previous.toConfigValue())
                                        .withStyle(modeColor(previous)))
                        .append(Component.literal(")").withStyle(ChatFormatting.DARK_GRAY)));
        return true;
    }

    /**
     * The mode the player should be in when nothing overrides it: their remembered pick if they
     * ever made one, else PASSIVE for an enrichment-eligible player and SILENT for anyone else.
     */
    public static AnniMode preferredMode() {
        if (VetsConfig.get(VetsConfigKeys.VETS_ANNI_MODE_USER_SET)) {
            return AnniMode.fromString(VetsConfig.getString(VetsConfigKeys.VETS_ANNI_USER_MODE));
        }
        return GuildStateManager.isEligibleForEnrichment() ? AnniMode.PASSIVE : AnniMode.SILENT;
    }

    /**
     * Applies the eligibility default to a player who never picked a mode, in either direction.
     * Does nothing once they have picked one.
     *
     * <p>Called from {@link org.wynnvets.guild.GuildLifecycle GuildLifecycle} on world join and
     * after each guild check, and from {@link org.wynnvets.guild.UnlockManager UnlockManager} on an
     * ok auth ack. An auth failure doesn't call it, so a transient one can't make the boss bar
     * flicker mid-anni. While the player is streaming the change is refused, and
     * {@link StreamerModeChatDetector} applies it on stream-off.</p>
     */
    public static void applyStartupDefaultIfNeeded() {
        if (VetsConfig.get(VetsConfigKeys.VETS_ANNI_MODE_USER_SET)) return;
        AnniMode target =
                GuildStateManager.isEligibleForEnrichment() ? AnniMode.PASSIVE : AnniMode.SILENT;
        if (AnniMode.fromConfig() == target) return;
        transitionTo(target, Source.AUTO_STARTUP_DEFAULT);
    }

    /** {@code true} if either Wynntils' streamer-mode signal OR our
     *  chat-line backup detector indicates the user is streaming. */
    private static boolean isInStream() {
        return Models.StreamerMode.isInStream() || StreamerModeChatDetector.lastSeenInStream();
    }

    private static ChatFormatting modeColor(AnniMode mode) {
        switch (mode) {
            case PASSIVE:
                return ChatFormatting.GREEN;
            case AGGRESSIVE:
                return ChatFormatting.RED;
            case SILENT:
            default:
                return ChatFormatting.WHITE;
        }
    }
}
