package org.wynnvets.mwe.anni.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.wynntils.utils.mc.McUtils;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.network.AnniScrollspotClient;

/**
 * The three scroll-spot host writes, {@code set <x> <y> <z>}, {@code here} and {@code clear}.
 *
 * <p>They live under {@code /wv debug tree anni scrollspot}, registered by
 * {@link org.wynnvets.debug.anni.AnniDebugCommands AnniDebugCommands}, and not under
 * {@code /wv anni}: only a few hosts use them, and rarely (user decision).</p>
 *
 * <p>The debug node has already checked that debug is on and that the player is staff or an
 * organiser. The check here, {@link GuildStateManager#isAuthenticatedThisSession()}, only gives a
 * clear message early: without a session the server can't tell who is asking. The decision is
 * vets-anni's, which accepts the write only from the party's host, and its reason for a refusal is
 * shown as it came.</p>
 */
public final class AnniScrollspotCommand {

    private AnniScrollspotCommand() {}

    public static int set(CommandContext<FabricClientCommandSource> ctx) {
        int x = IntegerArgumentType.getInteger(ctx, "x");
        int y = IntegerArgumentType.getInteger(ctx, "y");
        int z = IntegerArgumentType.getInteger(ctx, "z");
        return dispatchSet(x, y, z);
    }

    public static int here(CommandContext<FabricClientCommandSource> ctx) {
        Minecraft mc = McUtils.mc();
        LocalPlayer player = mc != null ? mc.player : null;
        if (player == null) {
            reply("Location Error: We can't figure out where you are.", ChatFormatting.RED);
            return 0;
        }
        BlockPos pos = player.blockPosition();
        return dispatchSet(pos.getX(), pos.getY(), pos.getZ());
    }

    public static int clear(CommandContext<FabricClientCommandSource> ctx) {
        if (!ensureAuthenticated()) return 0;
        reply("Clearing scroll spot…", ChatFormatting.GRAY);
        AnniScrollspotClient.clear().thenAccept(ack -> renderAck(ack, null));
        return 1;
    }

    // ── Internals ──────────────────────────────────────────────────────

    private static int dispatchSet(int x, int y, int z) {
        if (!ensureAuthenticated()) return 0;
        reply("Pinning scroll spot to " + x + " " + y + " " + z + "…", ChatFormatting.GRAY);
        String coord = x + " " + y + " " + z;
        AnniScrollspotClient.set(x, y, z).thenAccept(ack -> renderAck(ack, coord));
        return 1;
    }

    private static boolean ensureAuthenticated() {
        if (GuildStateManager.isAuthenticatedThisSession()) return true;
        reply("You aren't authenticated (~vetsmod on vetscord).", ChatFormatting.RED);
        return false;
    }

    /** Renders the ack on the client thread. {@code ack} is {@code null} when no reply came before
     *  the deadline. */
    private static void renderAck(AnniScrollspotClient.Ack ack, String coord) {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(
                () -> {
                    if (ack == null) {
                        reply("Vets API error: Scroll spot request failed.", ChatFormatting.RED);
                        VetsLogger.debug("scrollspot ack null: no reply before the deadline");
                        return;
                    }
                    if (ack.ok()) {
                        String body =
                                coord != null
                                        ? "Scroll spot set to " + coord + "."
                                        : "Scroll spot cleared.";
                        reply(body, ChatFormatting.GREEN);
                    } else {
                        String detail = ack.detail() != null ? ack.detail() : "unknown error";
                        reply("Scroll spot rejected: " + detail, ChatFormatting.RED);
                    }
                });
    }

    private static void reply(String text, ChatFormatting style) {
        ChatUtils.sendLocalMessage(Component.literal(text).withStyle(style));
    }
}
