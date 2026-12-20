package org.wynnvets.debug.anni;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.wynntils.utils.mc.McUtils;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.commands.CommandUsage;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * {@code /wv debug tree anni …}: a harness that reproduces every anni surface without waiting for a
 * real anni. {@code .claude/vetsmod_mwe_anni.md}, "Debug harness", lists every leaf.
 *
 * <p>This class builds the tree and holds the two gates, with the {@code flash},
 * {@code scrollspot}, {@code rsvp}, {@code alert} and {@code mode set} handlers. The rest are in
 * {@link AnniSnapshotDebugCommands} and {@link AnniHighlightDebugCommands}, and the tab-completion
 * providers in {@link AnniDebugSuggestions}.</p>
 *
 * <p>Every handler opens with {@link #requireDebug}. That is a mode flag, which any player turns on
 * with {@code /wv debug true}, and not a permission: the tree tab-completes either way. The
 * {@code scrollspot} handlers also ask {@code requireStaffOrOrganiser}. Both are there for a clear
 * message; whatever reaches the server is checked there.</p>
 *
 * <p>A node typed without its argument prints a red usage line, so the line never reaches the
 * server as an invalid command. A bare container ({@code snapshot}, {@code mode},
 * {@code scrollspot}, {@code rsvp}, {@code registry}) still goes to the server.</p>
 */
public final class AnniDebugCommands {

    private AnniDebugCommands() {}

    /** Builds the {@code anni} literal, which
     *  {@link org.wynnvets.debug.DebugCommands#buildCommandTree() DebugCommands} mounts under
     *  {@code /wv debug tree}. */
    public static LiteralArgumentBuilder<FabricClientCommandSource> buildCommandTree() {
        return ClientCommands.literal("anni")
                .then(
                        ClientCommands.literal("snapshot")
                                .then(
                                        ClientCommands.literal("inject")
                                                .executes(
                                                        usage(
                                                                "snapshot inject file <name> | preset <name> | <json>"))
                                                // Brigadier tries literals before the
                                                // greedyString argument, so `inject file …` and
                                                // `inject preset …` never end up as JSON.
                                                .then(
                                                        ClientCommands.literal("file")
                                                                .executes(
                                                                        usage(
                                                                                "snapshot inject file <name>"))
                                                                .then(
                                                                        ClientCommands.argument(
                                                                                        "name",
                                                                                        StringArgumentType
                                                                                                .word())
                                                                                .suggests(
                                                                                        AnniDebugSuggestions
                                                                                                .SUGGEST_DUMP_FILES)
                                                                                .executes(
                                                                                        AnniSnapshotDebugCommands
                                                                                                ::snapshotInjectFile)))
                                                .then(
                                                        ClientCommands.literal("preset")
                                                                .executes(
                                                                        usage(
                                                                                "snapshot inject preset <name>"))
                                                                .then(
                                                                        ClientCommands.argument(
                                                                                        "name",
                                                                                        StringArgumentType
                                                                                                .word())
                                                                                .suggests(
                                                                                        AnniDebugSuggestions
                                                                                                .SUGGEST_PRESETS)
                                                                                .executes(
                                                                                        AnniSnapshotDebugCommands
                                                                                                ::snapshotInjectPreset)))
                                                .then(
                                                        ClientCommands.argument(
                                                                        "json",
                                                                        StringArgumentType
                                                                                .greedyString())
                                                                .executes(
                                                                        AnniSnapshotDebugCommands
                                                                                ::snapshotInject)))
                                .then(
                                        ClientCommands.literal("dump")
                                                .executes(AnniSnapshotDebugCommands::snapshotDump))
                                .then(
                                        ClientCommands.literal("clear")
                                                .executes(AnniSnapshotDebugCommands::snapshotClear))
                                .then(
                                        ClientCommands.literal("refresh")
                                                .executes(
                                                        AnniSnapshotDebugCommands
                                                                ::snapshotRefresh)))
                .then(ClientCommands.literal("guess").executes(AnniSnapshotDebugCommands::guess))
                .then(
                        ClientCommands.literal("external")
                                .executes(usage("external <auto|true|false>"))
                                .then(
                                        ClientCommands.argument("mode", StringArgumentType.word())
                                                .suggests(
                                                        AnniDebugSuggestions.SUGGEST_EXTERNAL_MODES)
                                                .executes(AnniSnapshotDebugCommands::externalSet)))
                .then(
                        ClientCommands.literal("time")
                                .executes(usage("time <seconds>"))
                                .then(
                                        ClientCommands.argument(
                                                        "seconds", StringArgumentType.word())
                                                .suggests(AnniDebugSuggestions.SUGGEST_TIME_OFFSETS)
                                                .executes(AnniSnapshotDebugCommands::timeSet)))
                .then(
                        ClientCommands.literal("zone")
                                .executes(usage("zone <enter|exit>"))
                                .then(
                                        ClientCommands.argument("action", StringArgumentType.word())
                                                .suggests(AnniDebugSuggestions.SUGGEST_ZONE_ACTIONS)
                                                .executes(AnniHighlightDebugCommands::zone)))
                .then(
                        ClientCommands.literal("flash")
                                .executes(usage("flash <role|party|world|rsvp>"))
                                .then(
                                        ClientCommands.argument("field", StringArgumentType.word())
                                                .suggests(AnniDebugSuggestions.SUGGEST_FLASH_FIELDS)
                                                .executes(AnniDebugCommands::flash)))
                .then(
                        ClientCommands.literal("mode")
                                .then(
                                        ClientCommands.literal("set")
                                                .executes(
                                                        usage(
                                                                "mode set <silent|passive|aggressive>"))
                                                .then(
                                                        ClientCommands.argument(
                                                                        "mode",
                                                                        StringArgumentType.word())
                                                                .suggests(
                                                                        AnniDebugSuggestions
                                                                                .SUGGEST_MODES)
                                                                .executes(
                                                                        AnniDebugCommands
                                                                                ::modeSet))))
                // Kept out of `/wv anni`, where it would clutter everyone's tab-complete for the
                // few hosts who use it. `set`, `here` and `clear` write to the server;
                // `localinject` and `localclear` only change the marker.
                .then(
                        ClientCommands.literal("scrollspot")
                                .then(
                                        ClientCommands.literal("set")
                                                .executes(usage("scrollspot set <x> <y> <z>"))
                                                .then(
                                                        ClientCommands.argument(
                                                                        "x",
                                                                        com.mojang.brigadier
                                                                                .arguments
                                                                                .IntegerArgumentType
                                                                                .integer())
                                                                .executes(
                                                                        usage(
                                                                                "scrollspot set <x> <y> <z>"))
                                                                .then(
                                                                        ClientCommands.argument(
                                                                                        "y",
                                                                                        com.mojang
                                                                                                .brigadier
                                                                                                .arguments
                                                                                                .IntegerArgumentType
                                                                                                .integer())
                                                                                .executes(
                                                                                        usage(
                                                                                                "scrollspot set <x> <y> <z>"))
                                                                                .then(
                                                                                        ClientCommands
                                                                                                .argument(
                                                                                                        "z",
                                                                                                        com
                                                                                                                .mojang
                                                                                                                .brigadier
                                                                                                                .arguments
                                                                                                                .IntegerArgumentType
                                                                                                                .integer())
                                                                                                .executes(
                                                                                                        AnniDebugCommands
                                                                                                                ::scrollspotSet)))))
                                .then(
                                        ClientCommands.literal("here")
                                                .executes(AnniDebugCommands::scrollspotHere))
                                .then(
                                        ClientCommands.literal("clear")
                                                .executes(AnniDebugCommands::scrollspotClear))
                                .then(
                                        ClientCommands.literal("localinject")
                                                .executes(
                                                        usage("scrollspot localinject <x> <y> <z>"))
                                                .then(
                                                        ClientCommands.argument(
                                                                        "x",
                                                                        com.mojang.brigadier
                                                                                .arguments
                                                                                .IntegerArgumentType
                                                                                .integer())
                                                                .executes(
                                                                        usage(
                                                                                "scrollspot localinject <x> <y> <z>"))
                                                                .then(
                                                                        ClientCommands.argument(
                                                                                        "y",
                                                                                        com.mojang
                                                                                                .brigadier
                                                                                                .arguments
                                                                                                .IntegerArgumentType
                                                                                                .integer())
                                                                                .executes(
                                                                                        usage(
                                                                                                "scrollspot localinject <x> <y> <z>"))
                                                                                .then(
                                                                                        ClientCommands
                                                                                                .argument(
                                                                                                        "z",
                                                                                                        com
                                                                                                                .mojang
                                                                                                                .brigadier
                                                                                                                .arguments
                                                                                                                .IntegerArgumentType
                                                                                                                .integer())
                                                                                                .executes(
                                                                                                        AnniDebugCommands
                                                                                                                ::scrollspotLocalInject)))))
                                .then(
                                        ClientCommands.literal("localclear")
                                                .executes(AnniDebugCommands::scrollspotLocalClear)))
                .then(
                        ClientCommands.literal("alert")
                                .executes(usage("alert <role|world|party|rsvp|zone|world_ready>"))
                                .then(
                                        ClientCommands.argument("field", StringArgumentType.word())
                                                .suggests(AnniDebugSuggestions.SUGGEST_ALERT_FIELDS)
                                                .executes(AnniDebugCommands::alert)))
                // The same handlers as `/wv anni rsvp`. No staff check: it only touches the
                // caller's own RSVP.
                .then(
                        ClientCommands.literal("rsvp")
                                .then(
                                        ClientCommands.literal("hard")
                                                .executes(AnniDebugCommands::rsvpHard))
                                .then(
                                        ClientCommands.literal("soft")
                                                .executes(AnniDebugCommands::rsvpSoft))
                                .then(
                                        ClientCommands.literal("revoke")
                                                .executes(AnniDebugCommands::rsvpRevoke)))
                // Wiped by the next snapshot rebuild: run it again after `snapshot inject`.
                .then(
                        ClientCommands.literal("registry")
                                .then(
                                        ClientCommands.literal("set")
                                                .executes(usage("registry set <username> <role>"))
                                                .then(
                                                        ClientCommands.argument(
                                                                        "username",
                                                                        StringArgumentType.word())
                                                                .executes(
                                                                        usage(
                                                                                "registry set <username> <role>"))
                                                                .then(
                                                                        ClientCommands.argument(
                                                                                        "role",
                                                                                        StringArgumentType
                                                                                                .word())
                                                                                .suggests(
                                                                                        AnniDebugSuggestions
                                                                                                .SUGGEST_REGISTRY_ROLES)
                                                                                .executes(
                                                                                        AnniHighlightDebugCommands
                                                                                                ::registrySet))))
                                .then(
                                        ClientCommands.literal("clear")
                                                .executes(usage("registry clear <username>"))
                                                .then(
                                                        ClientCommands.argument(
                                                                        "username",
                                                                        StringArgumentType.word())
                                                                .executes(
                                                                        AnniHighlightDebugCommands
                                                                                ::registryClear)))
                                .then(
                                        ClientCommands.literal("clearall")
                                                .executes(
                                                        AnniHighlightDebugCommands
                                                                ::registryClearAll)));
    }

    /** The command of a node typed without its argument: a red usage line. It works with debug
     *  logging off too. */
    private static Command<FabricClientCommandSource> usage(String rest) {
        return CommandUsage.usage("/wv debug tree anni " + rest);
    }

    // ──────────────────────────────────────────────────────────── gating

    /** Returns 0, after saying that debug logging is required, when it is off; otherwise -1 and the
     *  caller goes on. */
    // Package-private for the sibling handler classes, which open every handler with it.
    static int requireDebug(CommandContext<FabricClientCommandSource> ctx) {
        if (VetsLogger.isDebugEnabled()) {
            return -1; // sentinel: caller proceeds
        }
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "anni debug commands require debug logging - run /wv debug true first")
                        .withStyle(ChatFormatting.RED));
        return 0;
    }

    /** Returns 0, after a refusal in chat, unless the player is vetsmod staff or an organiser of
     *  the current anni; otherwise -1. UX only: vets-anni checks that the writer is the party's
     *  host. */
    private static int requireStaffOrOrganiser(CommandContext<FabricClientCommandSource> ctx) {
        if (GuildStateManager.isStaff() || isLocalPlayerOrganiser()) {
            return -1;
        }
        ChatUtils.sendLocalMessage(
                Component.literal("scrollspot is for party hosts / staff only.")
                        .withStyle(ChatFormatting.RED));
        return 0;
    }

    /** Whether the cached snapshot's {@code organisers} list the local player. An injected snapshot
     *  counts as well as a real one. */
    private static boolean isLocalPlayerOrganiser() {
        AnniSnapshot snap = AnniSnapshotCache.latest();
        if (snap == null) return false;
        Minecraft mc = McUtils.mc();
        if (mc == null || mc.player == null) return false;
        String localUuid = mc.player.getUUID().toString();
        for (String orgUuid : snap.organisers()) {
            if (orgUuid != null && orgUuid.equalsIgnoreCase(localUuid)) {
                return true;
            }
        }
        return false;
    }

    // ───────────────────────────────────────── handlers

    /** {@code flash <role|party|world|rsvp>}: plays the boss bar's change pulse and ping. */
    private static int flash(CommandContext<FabricClientCommandSource> ctx) {
        int gate = requireDebug(ctx);
        if (gate == 0) return 0;
        String field = StringArgumentType.getString(ctx, "field");
        String normalised = field == null ? "" : field.toLowerCase(Locale.ROOT);
        switch (normalised) {
            case "role":
            case "party":
            case "world":
            case "rsvp":
                org.wynnvets.mwe.anni.bossbar.FlashTracker.forceFlash(normalised);
                ChatUtils.sendLocalMessage(
                        Component.literal("anni flash " + normalised + " triggered")
                                .withStyle(ChatFormatting.GREEN));
                return 1;
            default:
                ChatUtils.sendLocalMessage(
                        Component.literal(
                                        "anni flash: field must be one of role|party|world|rsvp, got "
                                                + field)
                                .withStyle(ChatFormatting.RED));
                return 0;
        }
    }

    /** {@code scrollspot set <x> <y> <z>}: pins the party's scroll spot on the server. */
    private static int scrollspotSet(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        if (requireStaffOrOrganiser(ctx) == 0) return 0;
        return org.wynnvets.mwe.anni.command.AnniScrollspotCommand.set(ctx);
    }

    /** {@code scrollspot here}: pins it at the player's position. */
    private static int scrollspotHere(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        if (requireStaffOrOrganiser(ctx) == 0) return 0;
        return org.wynnvets.mwe.anni.command.AnniScrollspotCommand.here(ctx);
    }

    /** {@code scrollspot clear}: clears it on the server. */
    private static int scrollspotClear(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        if (requireStaffOrOrganiser(ctx) == 0) return 0;
        return org.wynnvets.mwe.anni.command.AnniScrollspotCommand.clear(ctx);
    }

    /** {@code scrollspot localinject <x> <y> <z>}: moves the marker on this client only. */
    private static int scrollspotLocalInject(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        if (requireStaffOrOrganiser(ctx) == 0) return 0;
        int x = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "x");
        int y = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "y");
        int z = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "z");
        org.wynnvets.mwe.anni.ScrollSpotMarkerProvider.get().debugSet(x, y, z);
        ChatUtils.sendLocalMessage(
                Component.literal("scrollspot local-inject: " + x + " " + y + " " + z)
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code scrollspot localclear}: removes the marker on this client, wherever it came from,
     *  until the next snapshot update recomputes it. */
    private static int scrollspotLocalClear(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        if (requireStaffOrOrganiser(ctx) == 0) return 0;
        org.wynnvets.mwe.anni.ScrollSpotMarkerProvider.get().debugClear();
        ChatUtils.sendLocalMessage(
                Component.literal("scrollspot local cleared").withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code rsvp hard}: {@code /wv anni rsvp hard} behind the debug gate. The two below do the
     *  same for {@code soft} and {@code revoke}. */
    private static int rsvpHard(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        return org.wynnvets.mwe.anni.command.AnniRsvpCommand.hard(ctx);
    }

    private static int rsvpSoft(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        return org.wynnvets.mwe.anni.command.AnniRsvpCommand.soft(ctx);
    }

    private static int rsvpRevoke(CommandContext<FabricClientCommandSource> ctx) {
        if (requireDebug(ctx) == 0) return 0;
        return org.wynnvets.mwe.anni.command.AnniRsvpCommand.revoke(ctx);
    }

    /** {@code alert <field>}: prints one aggressive-mode chat alert with made-up values. Skips the
     *  aggressive gate and the per-field cooldown. */
    private static int alert(CommandContext<FabricClientCommandSource> ctx) {
        int gate = requireDebug(ctx);
        if (gate == 0) return 0;
        String field = StringArgumentType.getString(ctx, "field").toLowerCase(Locale.ROOT);
        org.wynnvets.mwe.anni.aggressive.AggressiveAlertDispatcher.forceAlert(field);
        ChatUtils.sendLocalMessage(
                Component.literal("anni alert " + field + " triggered")
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code mode set <silent|passive|aggressive>}: sets the mode even while streaming. */
    private static int modeSet(CommandContext<FabricClientCommandSource> ctx) {
        int gate = requireDebug(ctx);
        if (gate == 0) return 0;
        String mode = StringArgumentType.getString(ctx, "mode").toLowerCase(Locale.ROOT);
        if (!"silent".equals(mode) && !"passive".equals(mode) && !"aggressive".equals(mode)) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni mode set: mode must be silent|passive|aggressive")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        org.wynnvets.mwe.anni.mode.AnniModeManager.transitionTo(
                org.wynnvets.mwe.anni.mode.AnniMode.fromString(mode),
                org.wynnvets.mwe.anni.mode.AnniModeManager.Source.DEBUG_BYPASS_MUTEX);
        return 1;
    }
}
