package org.wynnvets.debug.anni;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;

/**
 * The {@code zone} and {@code registry} handlers of {@code /wv debug tree anni}, which drive the
 * player highlight overlay: {@code AnniOutlineTicker}'s in-zone override and
 * {@code AnniOutlineRegistry}'s entries. The next snapshot rebuild replaces registry changes.
 *
 * <p>Every handler opens with {@code AnniDebugCommands.requireDebug}.</p>
 */
final class AnniHighlightDebugCommands {

    private AnniHighlightDebugCommands() {}

    /** {@code zone <enter|exit>}: {@code enter} makes the highlight gate's zone check pass wherever
     *  the player is, and {@code exit} goes back to the real check. The gate's other conditions
     *  still apply, and no other surface reads the override. Not persisted. */
    static int zone(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;
        String action = StringArgumentType.getString(ctx, "action");
        boolean enter = "enter".equalsIgnoreCase(action);
        boolean exit = "exit".equalsIgnoreCase(action);
        if (!enter && !exit) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni zone: action must be enter or exit")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        org.wynnvets.mwe.anni.outline.AnniOutlineTicker.setForceInZone(enter);
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "anni zone "
                                        + action.toLowerCase(Locale.ROOT)
                                        + ": forceInZone="
                                        + enter
                                        + " (S4 highlights gate)")
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code registry set <username> <role>}: puts one player into the registry, as an own-party
     *  member in the role's colour, or as another vets party's member for the role {@code other}.
     *  Highlights only show while the gate holds, so the reply says whether it does. */
    static int registrySet(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        String username = StringArgumentType.getString(ctx, "username");
        String role = StringArgumentType.getString(ctx, "role");

        if (username == null || username.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni registry set: username cannot be empty")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }

        org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.Entry entry;
        String normalised = role == null ? "" : role.trim();
        if ("other".equalsIgnoreCase(normalised)) {
            entry = org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.debugOtherPartyEntry();
        } else {
            // An unknown role gives grey, which is worth testing too.
            entry =
                    org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.debugOwnPartyEntry(
                            normalised);
        }
        org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.debugSet(username, entry);

        boolean gateActive =
                org.wynnvets.mwe.anni.outline.AnniOutlineTicker.isOutlineSuppressionActive();
        ChatFormatting fmt = entry.nametagFormatting();
        String roleLabel =
                entry.role() == null
                        ? entry.tier().name().toLowerCase(Locale.ROOT)
                        : entry.role().toUpperCase(Locale.ROOT);
        Component msg =
                Component.literal("anni registry set: ")
                        .withStyle(ChatFormatting.GREEN)
                        .append(Component.literal(username).withStyle(fmt))
                        .append(
                                Component.literal(" -> " + roleLabel)
                                        .withStyle(ChatFormatting.GREEN));
        if (gateActive) {
            msg =
                    msg.copy()
                            .append(
                                    Component.literal("  [gate active]")
                                            .withStyle(ChatFormatting.GRAY));
        } else {
            msg =
                    msg.copy()
                            .append(
                                    Component.literal(
                                                    "  [gate INACTIVE - flip outlines/nametags on, set a non-silent mode, "
                                                            + "inject a snapshot, and /wv debug tree anni zone enter]")
                                            .withStyle(ChatFormatting.YELLOW));
        }
        ChatUtils.sendLocalMessage(msg);
        return 1;
    }

    /** {@code registry clear <username>}: drops one entry, injected or real. */
    static int registryClear(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;
        String username = StringArgumentType.getString(ctx, "username");
        org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.debugRemove(username);
        ChatUtils.sendLocalMessage(
                Component.literal("anni registry clear: " + username)
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code registry clearall}: drops every entry, real ones included. */
    static int registryClearAll(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;
        int n = org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.size();
        org.wynnvets.mwe.anni.outline.AnniOutlineRegistry.clearAll();
        ChatUtils.sendLocalMessage(
                Component.literal("anni registry clear all: dropped " + n + " entries")
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }
}
