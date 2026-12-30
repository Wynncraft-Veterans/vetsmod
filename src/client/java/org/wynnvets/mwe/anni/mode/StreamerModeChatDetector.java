package org.wynnvets.mwe.anni.mode;

import com.wynntils.core.components.Models;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.subsystem.Subsystem;

/**
 * Second detector for {@code /stream}, next to Wynntils' {@code Models.StreamerMode.isInStream()}.
 *
 * <p>Wynntils recognises streamer mode by its boss bar. That can lag the chat line, or miss if the
 * bar changes, so this class watches the lines Wynncraft prints when the player toggles
 * {@code /stream}. {@link AnniModeManager#transitionTo} treats a positive from either as
 * streaming.</p>
 *
 * <p>The lines are matched at the start of
 * {@link org.wynnvets.chat.ChatChannels#serverText ChatChannels.serverText}, so a player can't
 * fake one. "Streamer mode was enabled" turns it on and "Streamer mode disabled", without the
 * "was", turns it off.</p>
 *
 * <p>Stream-on switches an active mode to silent; otherwise our boss bar would collide with
 * Wynntils' {@code StreamerModeBar}. Stream-off restores {@link AnniModeManager#preferredMode()},
 * but only after a stream-on seen by this class. If Wynntils' signal hasn't cleared yet the
 * restore is refused and not retried here: the mode stays silent until the next automatic
 * transition or {@code /wv anni <mode>}.</p>
 */
public final class StreamerModeChatDetector {

    private static final String PATTERN_ON = "Streamer mode was enabled";
    private static final String PATTERN_OFF = "Streamer mode disabled";

    private static volatile boolean lastSeenInStream = false;

    private StreamerModeChatDetector() {}

    /** Whether Wynntils says the player is streaming. If an update has taken its answer away, the
     *  last toggle seen in chat decides. */
    public static boolean isInStream() {
        return Subsystem.CHAT.attempt(() -> Models.StreamerMode.isInStream(), lastSeenInStream);
    }

    /** Whether the last toggle seen in chat turned streaming on. {@code false} until one is
     *  seen. */
    public static boolean lastSeenInStream() {
        return lastSeenInStream;
    }

    /**
     * Observes an incoming chat line, from
     * {@link org.wynnvets.mixin.client.chat.ChatLogMixin ChatLogMixin}.
     *
     * @param serverText the line's text if the server wrote it, else {@code null}
     */
    public static void observe(String serverText) {
        if (serverText == null) return;

        if (serverText.startsWith(PATTERN_ON)) {
            handleStreamOn();
        } else if (serverText.startsWith(PATTERN_OFF)) {
            handleStreamOff();
        }
    }

    private static void handleStreamOn() {
        boolean was = lastSeenInStream;
        lastSeenInStream = true;
        if (was) return;
        // A silent player has nothing to switch off, so they get no message.
        AnniMode current = AnniMode.fromConfig();
        if (current == AnniMode.SILENT) {
            VetsLogger.debug("StreamerModeChatDetector: stream-on detected (already silent)");
            return;
        }
        boolean flipped =
                AnniModeManager.transitionTo(
                        AnniMode.SILENT, AnniModeManager.Source.AUTO_STREAM_ACTIVATED);
        if (flipped) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/stream activated")
                            .withStyle(ChatFormatting.RED)
                            .append(Component.literal(". ").withStyle(ChatFormatting.DARK_RED))
                            .append(
                                    Component.literal("We have switched your anni mode to ")
                                            .withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("silent").withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(". (").withStyle(ChatFormatting.GRAY))
                            .append(
                                    Component.literal("/toggle ghosts off")
                                            .withStyle(ChatFormatting.AQUA))
                            .append(
                                    Component.literal(
                                                    " does the same thing as stream, but without the incompatibility and without hiding you from organisers).")
                                            .withStyle(ChatFormatting.GRAY)));
        }
    }

    private static void handleStreamOff() {
        if (!lastSeenInStream) return;
        lastSeenInStream = false;
        AnniMode target = AnniModeManager.preferredMode();
        if (target == AnniMode.SILENT) {
            VetsLogger.debug(
                    "StreamerModeChatDetector: stream-off detected (preferred=silent, nothing to restore)");
            return;
        }
        if (AnniMode.fromConfig() == target) {
            VetsLogger.debug(
                    "StreamerModeChatDetector: stream-off detected (already at preferred={})",
                    target.toConfigValue());
            return;
        }
        boolean flipped =
                AnniModeManager.transitionTo(
                        target, AnniModeManager.Source.AUTO_STREAM_DEACTIVATED);
        if (!flipped) return;
        ChatFormatting colour =
                target == AnniMode.AGGRESSIVE ? ChatFormatting.RED : ChatFormatting.GREEN;
        ChatUtils.sendLocalMessage(
                Component.literal("/stream deactivated")
                        .withStyle(ChatFormatting.GREEN)
                        .append(
                                Component.literal("! We have switched your anni mode back to ")
                                        .withStyle(ChatFormatting.DARK_GREEN))
                        .append(Component.literal(target.toConfigValue()).withStyle(colour))
                        .append(Component.literal(".").withStyle(ChatFormatting.GRAY)));
    }
}
