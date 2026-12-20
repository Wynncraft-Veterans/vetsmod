package org.wynnvets.mwe.anni.command;

import com.mojang.brigadier.context.CommandContext;
import com.wynntils.utils.mc.McUtils;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.network.AnniQueryClient;
import org.wynnvets.mwe.anni.network.AnniRsvpClient;
import org.wynnvets.mwe.anni.render.AnniHoverBuilder;

/**
 * {@code /wv anni rsvp <hard|soft|revoke>}: sends the RSVP, waits for the ack and prints the
 * result. The {@code [Hard]} and {@code [Soft]} buttons of {@code /wv anni}
 * ({@link org.wynnvets.mwe.anni.render.AnniStatusSections AnniStatusSections}) suggest this
 * command, and {@code /wv debug tree anni rsvp} runs the same methods.
 *
 * <p>The {@link GuildStateManager#isAuthenticatedThisSession()} check is there for a clear message
 * and not for security: the server takes the player's identity from its own session. The flag
 * outlives a dropped socket, so a send can still fail after it passes.</p>
 */
public final class AnniRsvpCommand {

    private AnniRsvpCommand() {}

    public static int hard(CommandContext<FabricClientCommandSource> ctx) {
        return dispatch("hard");
    }

    public static int soft(CommandContext<FabricClientCommandSource> ctx) {
        return dispatch("soft");
    }

    public static int revoke(CommandContext<FabricClientCommandSource> ctx) {
        return dispatch("revoke");
    }

    // ── Internals ──────────────────────────────────────────────────────

    private static int dispatch(String notice) {
        if (!ensureAuthenticated()) return 0;
        reply("Sending " + label(notice) + " RSVP…", ChatFormatting.GRAY);
        AnniRsvpClient.send(notice).thenAccept(ack -> renderAck(notice, ack));
        return 1;
    }

    private static boolean ensureAuthenticated() {
        if (GuildStateManager.isAuthenticatedThisSession()) return true;
        reply(
                "You aren't authenticated (~vetsmod on vetscord). For now, use the discord \\rsvp on discord (or use ~vetsmod).",
                ChatFormatting.RED);
        return false;
    }

    /** Renders the ack on the client thread. {@code ack} is {@code null} when no reply came before
     *  the deadline. */
    private static void renderAck(String notice, AnniRsvpClient.Ack ack) {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(
                () -> {
                    if (ack == null) {
                        reply("Vets API error: RSVP request failed.", ChatFormatting.RED);
                        VetsLogger.debug("rsvp ack null: no reply before the deadline");
                        return;
                    }
                    if (ack.ok()) {
                        ChatUtils.sendLocalMessage(successComponent(notice, ack));
                        // Refresh the cached snapshot, or /wv anni and the boss bar keep showing
                        // the old state until the push, which a player whose outbound socket
                        // isn't authenticated never gets. After a revoke of nothing too: it
                        // usually means the cache shows an RSVP that was withdrawn on Discord.
                        AnniQueryClient.query();
                    } else {
                        String detail = ack.detail() != null ? ack.detail() : "unknown error";
                        reply("RSVP rejected: " + detail, ChatFormatting.RED);
                    }
                });
    }

    /**
     * The success line. {@code hard} and {@code soft} give "You have &lt;TOKEN&gt; RSVP'd for the
     * next anni.", the token coloured by {@link AnniHoverBuilder#noticeColor(String)}. A
     * {@code revoke} gives "Your RSVP has been withdrawn.", or "You had no active RSVP to
     * withdraw." (the Discord command's wording) when the ack says so; an older server sends no
     * {@code result} and gets the first.
     */
    // Package-private for unit tests. See AnniRsvpCommandTest.
    static MutableComponent successComponent(String notice, AnniRsvpClient.Ack ack) {
        if (isNothingToWithdraw(notice, ack)) {
            return Component.literal("You had no active RSVP to withdraw.")
                    .withStyle(ChatFormatting.GRAY);
        }
        if ("revoke".equals(notice)) {
            return Component.literal("Your RSVP has been withdrawn.")
                    .withStyle(ChatFormatting.GRAY);
        }
        MutableComponent token =
                Component.literal(label(notice)).withStyle(AnniHoverBuilder.noticeColor(notice));
        return Component.literal("You have ")
                .withStyle(ChatFormatting.GRAY)
                .append(token)
                .append(
                        Component.literal(" RSVP'd for the next anni.")
                                .withStyle(ChatFormatting.GRAY));
    }

    /** A revoke the server answered with {@code result == "nothing_to_withdraw"}. */
    private static boolean isNothingToWithdraw(String notice, AnniRsvpClient.Ack ack) {
        return "revoke".equals(notice) && ack != null && "nothing_to_withdraw".equals(ack.result());
    }

    private static String label(String notice) {
        if ("hard".equals(notice)) return "HARD";
        if ("soft".equals(notice)) return "SOFT";
        return notice == null ? "?" : notice.toUpperCase(Locale.ROOT);
    }

    private static void reply(String text, ChatFormatting style) {
        ChatUtils.sendLocalMessage(Component.literal(text).withStyle(style));
    }
}
