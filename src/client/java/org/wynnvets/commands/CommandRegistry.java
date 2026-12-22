package org.wynnvets.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.CommandNode;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.VetsmodSwitch;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.debug.DebugCommands;
import org.wynnvets.distribute.DistributeCommands;
import org.wynnvets.extras.ExtrasCommands;
import org.wynnvets.fetcher.ondemand.LeaderboardFetcher;
import org.wynnvets.fetcher.ondemand.ListFetcher;
import org.wynnvets.fetcher.ondemand.MotdFetcher;
import org.wynnvets.fetcher.ondemand.ReturnFetcher;
import org.wynnvets.fetcher.ondemand.StaffFetcher;
import org.wynnvets.fetcher.ondemand.StampFetcher;
import org.wynnvets.fetcher.ondemand.UserInfoFetcher;
import org.wynnvets.fetcher.ondemand.WorldListFetcher;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.laurels.LaurelCommands;
import org.wynnvets.laurels.LaurelMetric;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.command.AnniRsvpCommand;
import org.wynnvets.mwe.anni.mode.AnniMode;
import org.wynnvets.mwe.anni.mode.AnniModeManager;
import org.wynnvets.rendering.territory.TerritoryLineManager;
import org.wynnvets.retro.RetroCommands;

/**
 * Builds and registers the {@code /wv} command tree and {@code /motd}. The handlers here check
 * their gate, print a refusal, and hand the work to a fetcher.
 *
 * <p>Fabric calls {@link #register} on every login, so the tree is built afresh each time. A
 * {@code .requires} gate is tested live when a command is typed, but tab completion reads a copy
 * that {@link CommandCompletionSync} keeps up to date.</p>
 *
 * <p>While vetsmod is turned off ({@link VetsmodSwitch}), every command here is refused but
 * {@code /wv config}, which turns it back on ({@link ConfigCommands} refuses its other keys).
 * {@link #register} adds that gate to each {@code /wv} subtree itself, so a new one gets it too. A
 * refused {@code /motd} goes to the server, as it would without vetsmod.</p>
 */
public final class CommandRegistry {

    /** How recently a staff-rank check must have finished for {@code /wv list world} to refuse
     *  a non-steward rather than check again. */
    private static final long LIST_WORLD_RECHECK_WINDOW_MS = 60_000L;

    /** The {@code /wv} root literal, which {@link CommandCompletionSync} also looks up. */
    static final String WV = "wv";

    /** The {@code /motd} root literal. */
    static final String MOTD = "motd";

    /** The root literals {@link #register} adds, for {@link CommandCompletionSync}. */
    static final List<String> ROOTS = List.of(WV, MOTD);

    /** The one {@code /wv} subtree a turned-off vetsmod keeps. */
    private static final String CONFIG = "config";

    private CommandRegistry() {}

    // ── Registration ────────────────────────────────────────────────────

    /** Adds the client commands to a new login's dispatcher. */
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(
                ClientCommands.literal(MOTD)
                        .requires(src -> VetsmodSwitch.isEnabled())
                        .executes(CommandRegistry::motd));

        // Every /wv subtree, ungated: the loop below gates and mounts them.
        LiteralArgumentBuilder<FabricClientCommandSource> subtrees =
                ClientCommands.literal(WV)
                        // /wv help
                        .then(
                                ClientCommands.literal("help")
                                        .executes(HelpCommands::help)
                                        .then(
                                                ClientCommands.literal("config")
                                                        .executes(HelpCommands::helpConfig))
                                        .then(
                                                ClientCommands.literal("check")
                                                        .executes(HelpCommands::helpCheck))
                                        .then(
                                                ClientCommands.literal("laurels")
                                                        .executes(HelpCommands::helpLaurels))
                                        .then(
                                                ClientCommands.literal("return")
                                                        .executes(HelpCommands::helpReturn))
                                        .then(
                                                ClientCommands.literal("staff")
                                                        .executes(HelpCommands::helpStaff))
                                        .then(
                                                ClientCommands.literal("list")
                                                        .executes(HelpCommands::helpList))
                                        .then(
                                                ClientCommands.literal("motd")
                                                        .executes(HelpCommands::helpMotd))
                                        .then(
                                                ClientCommands.literal("anni")
                                                        .executes(HelpCommands::helpAnni))
                                        .then(
                                                ClientCommands.literal("line")
                                                        .executes(HelpCommands::helpLine))
                                        .then(
                                                ClientCommands.literal("retro")
                                                        .executes(HelpCommands::helpRetro))
                                        .then(
                                                ClientCommands.literal("debug")
                                                        .executes(HelpCommands::helpDebug)
                                                        .then(
                                                                ClientCommands.literal("set")
                                                                        .executes(
                                                                                HelpCommands
                                                                                        ::helpDebugSet))
                                                        .then(
                                                                ClientCommands.literal("trigger")
                                                                        .executes(
                                                                                HelpCommands
                                                                                        ::helpDebugTrigger))))

                        // /wv check <playerName>
                        .then(
                                ClientCommands.literal("check")
                                        .requires(src -> GuildStateManager.isConfirmedStaff())
                                        .then(
                                                ClientCommands.argument(
                                                                "playerName",
                                                                StringArgumentType.string())
                                                        .executes(CommandRegistry::check)))

                        // /wv invite-force <playerName>: InviteGate's [Invite anyway]
                        // button runs it, and staff may type it.
                        .then(
                                ClientCommands.literal("invite-force")
                                        .requires(src -> GuildStateManager.isConfirmedStaff())
                                        .then(
                                                ClientCommands.argument(
                                                                "playerName",
                                                                StringArgumentType.string())
                                                        .executes(CommandRegistry::inviteForce)))

                        // /wv return
                        .then(
                                ClientCommands.literal("return")
                                        .executes(CommandRegistry::returnInfo))

                        // /wv list, /wv list world|xp|graids
                        .then(
                                ClientCommands.literal("list")
                                        .executes(CommandRegistry::list)
                                        .then(
                                                ClientCommands.literal("world")
                                                        .executes(CommandRegistry::listWorld))
                                        .then(
                                                ClientCommands.literal("xp")
                                                        .executes(
                                                                ctx ->
                                                                        listLeaderboard(
                                                                                ctx,
                                                                                LaurelMetric.XP)))
                                        .then(
                                                ClientCommands.literal("graids")
                                                        .executes(
                                                                ctx ->
                                                                        listLeaderboard(
                                                                                ctx,
                                                                                LaurelMetric
                                                                                        .GRAIDS))))

                        // /wv staff
                        .then(ClientCommands.literal("staff").executes(CommandRegistry::staff))

                        // /wv motd
                        .then(ClientCommands.literal("motd").executes(CommandRegistry::motd))

                        // /wv anni
                        .then(
                                ClientCommands.literal("anni")
                                        .executes(CommandRegistry::anni)
                                        .then(
                                                ClientCommands.literal("silent")
                                                        .executes(
                                                                ctx ->
                                                                        anniMode(
                                                                                ctx,
                                                                                AnniMode.SILENT)))
                                        .then(
                                                ClientCommands.literal("passive")
                                                        .executes(
                                                                ctx ->
                                                                        anniMode(
                                                                                ctx,
                                                                                AnniMode.PASSIVE)))
                                        .then(
                                                ClientCommands.literal("aggressive")
                                                        .executes(
                                                                ctx ->
                                                                        anniMode(
                                                                                ctx,
                                                                                AnniMode
                                                                                        .AGGRESSIVE)))
                                        .then(
                                                ClientCommands.literal("rsvp")
                                                        .then(
                                                                ClientCommands.literal("hard")
                                                                        .executes(
                                                                                AnniRsvpCommand
                                                                                        ::hard))
                                                        .then(
                                                                ClientCommands.literal("soft")
                                                                        .executes(
                                                                                AnniRsvpCommand
                                                                                        ::soft))
                                                        .then(
                                                                ClientCommands.literal("revoke")
                                                                        .executes(
                                                                                AnniRsvpCommand
                                                                                        ::revoke))))
                        // The scrollspot command is under /wv debug tree anni, since only a few
                        // staff hosts use it.

                        // /wv config
                        .then(
                                ClientCommands.literal("config")
                                        .executes(ConfigCommands::configList)
                                        .then(
                                                ClientCommands.argument(
                                                                "key", StringArgumentType.word())
                                                        .suggests(
                                                                ConfigCommands.SUGGEST_CONFIG_KEYS)
                                                        .executes(ConfigCommands::configGet)
                                                        .then(
                                                                ClientCommands.argument(
                                                                                "value",
                                                                                StringArgumentType
                                                                                        .word())
                                                                        .suggests(
                                                                                ConfigCommands
                                                                                        .SUGGEST_CONFIG_VALUES)
                                                                        .executes(
                                                                                ConfigCommands
                                                                                        ::configSet))))

                        // /wv line church|scrap|bat|hegea|lighthouse
                        .then(
                                ClientCommands.literal("line")
                                        .then(
                                                ClientCommands.literal("church")
                                                        .executes(ctx -> lineToggle(ctx, "church")))
                                        .then(
                                                ClientCommands.literal("scrap")
                                                        .executes(ctx -> lineToggle(ctx, "scrap")))
                                        .then(
                                                ClientCommands.literal("bat")
                                                        .executes(ctx -> lineToggle(ctx, "bat")))
                                        .then(
                                                ClientCommands.literal("hegea")
                                                        .executes(ctx -> lineToggle(ctx, "hegea")))
                                        .then(
                                                ClientCommands.literal("lighthouse")
                                                        .executes(
                                                                ctx ->
                                                                        lineToggle(
                                                                                ctx,
                                                                                "lighthouse"))))

                        // /wv debug — full sub-tree built by DebugCommands
                        .then(DebugCommands.buildCommandTree())

                        // /wv distribute — full sub-tree built by DistributeCommands
                        .then(DistributeCommands.buildCommandTree())

                        // /wv laurels — full sub-tree built by LaurelCommands
                        .then(LaurelCommands.buildCommandTree())

                        // /wv retro — full sub-tree built by RetroCommands
                        .then(RetroCommands.buildCommandTree())

                        // /wv extras — full sub-tree built by ExtrasCommands
                        .then(ExtrasCommands.buildCommandTree());

        LiteralArgumentBuilder<FabricClientCommandSource> wv = ClientCommands.literal(WV);
        for (CommandNode<FabricClientCommandSource> subtree : subtrees.getArguments()) {
            if (subtree.getName().equals(CONFIG)) {
                wv.then(subtree);
            } else {
                wv.then(whileEnabled(subtree));
            }
        }
        dispatcher.register(wv);
    }

    /**
     * A copy of {@code node}, children and all, that a turned-off vetsmod refuses on top of its
     * own gate. The tree has no redirects, so the copy is exact.
     */
    private static ArgumentBuilder<FabricClientCommandSource, ?> whileEnabled(
            CommandNode<FabricClientCommandSource> node) {
        Predicate<FabricClientCommandSource> own = node.getRequirement();
        ArgumentBuilder<FabricClientCommandSource, ?> copy =
                node.createBuilder().requires(src -> VetsmodSwitch.isEnabled() && own.test(src));
        node.getChildren().forEach(copy::then);
        return copy;
    }

    // ── Command handlers ────────────────────────────────────────────────

    private static int check(CommandContext<FabricClientCommandSource> ctx) {
        if (!GuildStateManager.isConfirmedStaff()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/wv check is restricted to authenticated stewards.")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }

        String playerName = StringArgumentType.getString(ctx, "playerName");
        UserInfoFetcher.checkUser(playerName);
        CautionCommands.runCheckCautions(playerName);
        return 1;
    }

    private static int inviteForce(CommandContext<FabricClientCommandSource> ctx) {
        if (!GuildStateManager.isConfirmedStaff()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/wv invite-force is restricted to authenticated stewards.")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        String playerName = StringArgumentType.getString(ctx, "playerName");
        InviteGate.forceDispatch(playerName);
        ChatUtils.sendLocalMessage(
                Component.literal("Dispatching ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(
                                Component.literal("/gu invite " + playerName)
                                        .withStyle(ChatFormatting.YELLOW))
                        .append(
                                Component.literal(" (vetsmod gate bypassed).")
                                        .withStyle(ChatFormatting.GOLD)));
        return 1;
    }

    private static int motd(CommandContext<FabricClientCommandSource> ctx) {
        boolean useGuildMotd =
                GuildStateManager.isReturners()
                        || (GuildStateManager.isGuildless()
                                && GuildStateManager.isWaitlistUnlocked())
                        || GuildStateManager.isHonouraryUnlocked();

        if (useGuildMotd) {
            MotdFetcher.fetchGuildMotd()
                    .thenAccept(
                            guildMotd -> {
                                String text = guildMotd.getString();
                                if (text != null && !text.isEmpty()) {
                                    ChatUtils.sendLocalMessageNewBlock(guildMotd);
                                } else {
                                    MotdFetcher.fetchMotd()
                                            .thenAccept(
                                                    motd ->
                                                            ChatUtils.sendLocalMessageNewBlock(
                                                                    motd));
                                }
                            });
        } else {
            MotdFetcher.fetchMotd().thenAccept(motd -> ChatUtils.sendLocalMessageNewBlock(motd));
        }
        return 1;
    }

    private static int returnInfo(CommandContext<FabricClientCommandSource> ctx) {
        if (!GuildStateManager.areFeaturesEnabled()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/wv return is restricted to vets members.")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        ReturnFetcher.fetchReturn()
                .thenAccept(returnInfo -> ChatUtils.sendLocalMessageNewBlock(returnInfo));
        return 1;
    }

    private static int staff(CommandContext<FabricClientCommandSource> ctx) {
        if (!GuildStateManager.isUnlocked()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/wv staff is restricted to vets members.")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }

        StaffFetcher.fetchOnlineStaff()
                .thenAccept(staffInfo -> ChatUtils.sendLocalMessageNewBlock(staffInfo));
        return 1;
    }

    /**
     * Whether {@code /wv list}, {@code xp} or {@code graids} may run, with a refusal if not.
     * {@code /wv list world} has a staff gate of its own.
     */
    private static boolean listAllowed() {
        if (GuildStateManager.isUnlocked()) return true;
        ChatUtils.sendLocalMessage(
                Component.literal("/wv list is restricted to vets members.")
                        .withStyle(ChatFormatting.RED));
        return false;
    }

    private static int list(CommandContext<FabricClientCommandSource> ctx) {
        if (!listAllowed()) return 0;

        // Not a new block: the list that follows opens one.
        ChatUtils.sendLocalMessage(
                Component.literal("Looking up online members...").withStyle(ChatFormatting.GREEN));

        ListFetcher.fetchList()
                .thenAccept(listInfo -> ChatUtils.sendLocalMessageNewBlock(listInfo));
        return 1;
    }

    private static int listLeaderboard(
            CommandContext<FabricClientCommandSource> ctx, LaurelMetric metric) {
        if (!listAllowed()) return 0;

        LeaderboardFetcher.fetchLeaderboard(metric)
                .thenAccept(leaderboard -> ChatUtils.sendLocalMessageNewBlock(leaderboard));
        return 1;
    }

    private static int listWorld(CommandContext<FabricClientCommandSource> ctx) {
        boolean isCurrentlyStaff = GuildStateManager.isStaff();
        // A non-steward's call forces a re-check, so a fresh promotion is caught, unless a
        // check finished within the last minute: that call gets the refusal below instead
        // of another "still checking".
        boolean refreshStarted =
                GuildStateManager.refreshStaffStatusIfNeeded(
                        !isCurrentlyStaff
                                && !GuildStateManager.staffCheckedWithin(
                                        LIST_WORLD_RECHECK_WINDOW_MS));

        if (refreshStarted || GuildStateManager.isCheckingStaffStatus()) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "We are still checking your permissions, please retry in a moment.")
                            .withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        // The cached staff flag is not tracked per guild (see StaffRankChecker), so staff
        // also has to be in Returners: the flag alone is not enough.
        if (!GuildStateManager.isStaff() || !GuildStateManager.isReturners()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/wv list world is restricted to stewards.")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }

        WorldListFetcher.fetchWorldList();
        return 1;
    }

    private static int anni(CommandContext<FabricClientCommandSource> ctx) {
        StampFetcher.fetchStampAndCreateAnniCommandMessage()
                // A failed stage would otherwise skip thenAccept and print nothing;
                // fold it into the "unavailable" line instead.
                .exceptionally(
                        ex -> {
                            VetsLogger.warn("/wv anni failed: {}", ex.getMessage());
                            return null;
                        })
                .thenAccept(
                        blocks -> {
                            if (blocks == null || blocks.isEmpty()) {
                                ChatUtils.sendLocalMessageNewBlock(
                                        Component.literal(
                                                        "Annihilation timer is currently unavailable.")
                                                .withStyle(ChatFormatting.YELLOW));
                                return;
                            }
                            // Each block gets its own [VETSMOD] prefix — the imminent render
                            // uses this to break out the "Change Anni Mode?" UI visually.
                            for (net.minecraft.network.chat.MutableComponent block : blocks) {
                                ChatUtils.sendLocalMessageNewBlock(block);
                            }
                        });
        return 1;
    }

    private static int anniMode(CommandContext<FabricClientCommandSource> ctx, AnniMode target) {
        AnniModeManager.transitionTo(target, AnniModeManager.Source.USER_COMMAND);
        return 1;
    }

    private static int lineToggle(CommandContext<FabricClientCommandSource> ctx, String alias) {
        if (!GuildStateManager.areFeaturesEnabled()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("/wv line is restricted to vets members.")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        TerritoryLineManager.toggle(alias);
        return 1;
    }
}
