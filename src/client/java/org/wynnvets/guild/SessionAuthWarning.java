package org.wynnvets.guild;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.TickDelays;

/**
 * Warns the player once per session, {@link #WARNING_DELAY_MS} after the first world join, when
 * vetsmod is not authenticated and they would probably want to know:
 *
 * <ol>
 *   <li><b>Authenticated</b>: no warning.</li>
 *   <li><b>A stored key, not verified</b>: red if the server rejected it, yellow if the socket is
 *       down. Nothing while the verdict is still on its way, since the auth reply prints its own
 *       line.</li>
 *   <li><b>No key, in Returners</b>: yellow or red, depending on whether the server currently
 *       allows unauthenticated chat.</li>
 *   <li><b>No key, not in Returners</b>: no warning, which would only be noise.</li>
 * </ol>
 */
public final class SessionAuthWarning {

    /** Whether the server says it allows unauthenticated chat. True until it has said, so that a
     *  late frame leads to the gentler of the two texts. */
    private static volatile boolean unauthEnabled = true;

    private static final AtomicBoolean firedThisSession = new AtomicBoolean(false);

    /** Bumped by every {@link #reset()}, so a warning scheduled before a disconnect cannot
     *  fire into the next session's state. */
    private static final AtomicInteger generation = new AtomicInteger();

    public static final String DISCORD_INVITE_URL = "https://wynnvets.org/discord";

    /** Gives the auth round trip and the {@code server_info} frame time to land. */
    private static final long WARNING_DELAY_MS = 5_000L;

    private SessionAuthWarning() {}

    /** Takes the unauth toggle from a {@code server_info} frame. */
    public static void onServerInfo(boolean unauthEnabled) {
        SessionAuthWarning.unauthEnabled = unauthEnabled;
        VetsLogger.debug("server_info: unauth_enabled={}", unauthEnabled);
    }

    /** Forgets everything about the session, on disconnect. */
    public static void reset() {
        firedThisSession.set(false);
        unauthEnabled = true;
        generation.incrementAndGet();
    }

    /** Schedules the warning. Only the first call of a session does anything. */
    public static void scheduleOnceForThisSession() {
        if (!firedThisSession.compareAndSet(false, true)) {
            return;
        }
        final int myGeneration = generation.get();
        TickDelays.runAfter(
                WARNING_DELAY_MS,
                "Session-auth warning",
                () -> {
                    if (myGeneration != generation.get()) return;
                    try {
                        fireWarningIfApplicable();
                    } catch (Exception e) {
                        VetsLogger.debug("SessionAuthWarning fire failed: {}", e.getMessage());
                    }
                });
    }

    private static void fireWarningIfApplicable() {
        if (GuildStateManager.isAuthenticatedThisSession()) {
            return;
        }

        boolean hasKey = GuildStateManager.hasStoredAuthKey();
        boolean inReturners = GuildStateManager.isReturners();

        if (hasKey) {
            if (UnlockManager.keyRejectedByAuthAck()) {
                String reason = UnlockManager.lastAuthFailureReason();
                String reasonSuffix = reason.isEmpty() ? "" : " (" + reason + ")";
                ChatUtils.sendLocalMessage(
                        withDiscordLink(
                                "Your stored vetsmod key was rejected"
                                        + reasonSuffix
                                        + ". Run ~vetsmod in #bot-commands to issue a new one.",
                                ChatFormatting.RED));
            } else if (!V1ApiManager.isInboundConnected()) {
                ChatUtils.sendLocalMessage(
                        Component.literal(
                                        "Couldn't verify your vetsmod key: Unable to reach the"
                                                + " vets API, which may be down.")
                                .withStyle(ChatFormatting.YELLOW));
            }
            return;
        }

        if (inReturners) {
            if (unauthEnabled) {
                ChatUtils.sendLocalMessage(
                        withDiscordLink(
                                "vetsmod is running unauthenticated. Vets chat still works "
                                        + "for now, but authentication will become mandatory soon. "
                                        + "Run ~vetsmod in #bot-commands to /unlock.",
                                ChatFormatting.YELLOW));
            } else {
                ChatUtils.sendLocalMessage(
                        withDiscordLink(
                                "You aren't authenticated. Vetsmod cannot send or receive "
                                        + "VETS chat or use guild-specific features until you "
                                        + "/unlock. Run ~vetsmod in #bot-commands to get a key.",
                                ChatFormatting.RED));
            }
            return;
        }
    }

    /** {@code text} in {@code color}, followed by a clickable {@link #DISCORD_INVITE_URL}. */
    public static MutableComponent withDiscordLink(String text, ChatFormatting color) {
        MutableComponent body = Component.literal(text).withStyle(color);
        MutableComponent link =
                Component.literal(" [" + DISCORD_INVITE_URL + "]")
                        .setStyle(
                                Style.EMPTY
                                        .withColor(ChatFormatting.AQUA)
                                        .withUnderlined(true)
                                        .withClickEvent(
                                                new ClickEvent.OpenUrl(
                                                        java.net.URI.create(DISCORD_INVITE_URL))));
        return body.append(link);
    }
}
