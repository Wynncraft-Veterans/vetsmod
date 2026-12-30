package org.wynnvets.distribute;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.commands.CommandUsage;
import org.wynnvets.distribute.command.NameOrSelectorArgument;
import org.wynnvets.distribute.distributor.GraidsDistributor;
import org.wynnvets.distribute.distributor.MemberSlotPresser;
import org.wynnvets.distribute.distributor.ObjectivesDistributor;
import org.wynnvets.distribute.distributor.RandomDistributor;
import org.wynnvets.distribute.distributor.SplitDistributor;
import org.wynnvets.distribute.opener.GuildManageOpener;
import org.wynnvets.distribute.recipients.NameResolver;
import org.wynnvets.distribute.recipients.NoAspectsFilter;
import org.wynnvets.distribute.walker.MembersListSearcher;
import org.wynnvets.fetcher.polling.PolledJsonMap;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.util.BetaCompat;

/**
 * The {@code /wv distribute <name|@selector> <aspects|tomes|emeralds> <count>} command: its
 * Brigadier tree, its two gates and the literal-name send. Each {@code @}-selector hands the
 * command to a class in {@code distributor/} ({@link #SELECTORS}).
 *
 * <p>A literal-name send resolves the name to the one on the player's tile ({@link NameResolver}),
 * so a renamed player is found by either name. {@link GuildManageOpener} then opens the Members
 * menu, {@link MembersListSearcher} finds the tile and {@link MemberSlotPresser} sends to it. On an
 * aspects run, a member on the NoAspects opt-out list ({@link NoAspectsFilter}) is refused here
 * and skipped by every selector.</p>
 *
 * <p>What {@code <count>} means depends on the target:</p>
 * <ul>
 *   <li>a literal name: presses, all to that player;</li>
 *   <li>{@code @random}: recipients, picked at random and sent one each
 *       ({@link RandomDistributor});</li>
 *   <li>{@code @objectives}: total rewards, split evenly over the members who completed their
 *       guild objective ({@link ObjectivesDistributor});</li>
 *   <li>{@code @graids}: total rewards, in proportion to each member's graids in the guild log
 *       ({@link GraidsDistributor});</li>
 *   <li>{@code @split}: total rewards, a third to each of the three pools above, in a fixed order
 *       ({@link SplitDistributor}).</li>
 * </ul>
 *
 * <p>Staff of any guild see the command ({@link GuildStateManager#isStaffOfAnyGuild()}); only a
 * chief or owner may run it ({@link #ensureChief()}). An accepted command becomes a run, which
 * starts at once or queues ({@link DistributeRuns#submit}).</p>
 */
public final class DistributeCommands {

    /** Bounds on {@code <count>}. The unsigned-byte cap keeps a mistyped "500 aspects" from
     *  spamming the server. */
    private static final int COUNT_MIN = 1;

    private static final int COUNT_MAX = 255;

    /** Common counts surfaced in the {@code <count>} suggester. */
    private static final int[] COMMON_COUNTS = {1, 5, 10, 25, 50, 100};

    /** The usage lines' shared start, up to the resource. */
    private static final String USAGE_PREFIX = "/wv distribute <name|@selector> ";

    /** The usage line for a node above the resource. */
    private static final String USAGE = USAGE_PREFIX + "<aspects|tomes|emeralds> <count>";

    /** A selector head's entry point. */
    @FunctionalInterface
    private interface SelectorDispatch {
        void dispatch(int count, MemberSlotPresser.Resource resource);
    }

    /** One {@code @}-selector: the token as typed, and the head it hands the command to. */
    private record Selector(String token, SelectorDispatch head) {}

    /**
     * The {@code @}-selectors. Row order carries no meaning: dispatch matches a whole token,
     * ignoring case, and Brigadier sorts the suggestions.
     */
    private static final List<Selector> SELECTORS =
            List.of(
                    new Selector("@random", RandomDistributor::dispatch),
                    new Selector("@objectives", ObjectivesDistributor::dispatch),
                    new Selector("@graids", GraidsDistributor::dispatch),
                    new Selector("@split", SplitDistributor::dispatch));

    private DistributeCommands() {}

    /**
     * Builds the {@code distribute} literal. Each node short of {@code <count>} prints a red usage
     * line when typed bare ({@link org.wynnvets.commands.CommandUsage CommandUsage}), so an
     * unfinished command stays on the client instead of going to the server.
     */
    public static LiteralArgumentBuilder<FabricClientCommandSource> buildCommandTree() {
        return ClientCommands.literal("distribute")
                // Wider than the executor's chief gate: see ensureChief.
                .requires(src -> GuildStateManager.isStaffOfAnyGuild())
                .executes(CommandUsage.usage(USAGE))
                .then(
                        ClientCommands.argument("name", NameOrSelectorArgument.nameOrSelector())
                                .suggests(DistributeCommands::suggestGuildMembers)
                                .executes(CommandUsage.usage(USAGE))
                                .then(resourceLeaf("aspects", MemberSlotPresser.Resource.ASPECTS))
                                .then(resourceLeaf("tomes", MemberSlotPresser.Resource.TOMES))
                                .then(
                                        resourceLeaf(
                                                "emeralds", MemberSlotPresser.Resource.EMERALDS)));
    }

    /** Builds one {@code <literal> <count>} branch under the {@code name} argument. */
    private static LiteralArgumentBuilder<FabricClientCommandSource> resourceLeaf(
            String literal, MemberSlotPresser.Resource resource) {
        return ClientCommands.literal(literal)
                .executes(CommandUsage.usage(USAGE_PREFIX + literal + " <count>"))
                .then(
                        ClientCommands.argument(
                                        "count", IntegerArgumentType.integer(COUNT_MIN, COUNT_MAX))
                                .suggests(DistributeCommands::suggestCounts)
                                .executes(ctx -> distribute(ctx, resource)));
    }

    // ── Executor ─────────────────────────────────────────────────────────

    private static int distribute(
            CommandContext<FabricClientCommandSource> ctx, MemberSlotPresser.Resource resource) {
        if (!ensureChief()) return 0;
        String name = NameOrSelectorArgument.get(ctx, "name");
        int count = IntegerArgumentType.getInteger(ctx, "count");

        for (Selector selector : SELECTORS) {
            if (selector.token().equalsIgnoreCase(name)) {
                DistributeRuns.submit(
                        "distribution", () -> selector.head().dispatch(count, resource));
                return 1;
            }
        }
        // A Minecraft username can't contain '@', so an unmatched '@' token is a mistyped
        // selector: refuse it here, before any lookup or menu.
        if (name.startsWith("@")) {
            ChatUtils.sendLocalMessage(
                    Component.literal(unknownSelectorMessage(name)).withStyle(ChatFormatting.RED));
            return 0;
        }
        DistributeRuns.submit("distribution", () -> startSingleTarget(name, resource, count));
        return 1;
    }

    /** The literal-name run: its lookups, then {@link #dispatchSingleTarget}. */
    private static void startSingleTarget(
            String name, MemberSlotPresser.Resource resource, int count) {
        // Wait for both lookups before opening the menu: a refusal once the
        // menu is up would confuse.
        int generation = DistributeRuns.generation();
        CompletableFuture<String> guild = NameResolver.fetchGuild();
        CompletableFuture<String> resolveF =
                guild.thenApply(body -> NameResolver.findLegacyName(body, name));
        CompletableFuture<Set<String>> excludeF =
                NoAspectsFilter.fetchExcludedLegacyNames(resource.gatedByNoAspects(), guild);
        resolveF.thenCombine(
                excludeF,
                (resolved, excludeNames) -> {
                    Managers.TickScheduler.scheduleLater(
                            DistributeRuns.fenced(
                                    generation,
                                    () ->
                                            dispatchSingleTarget(
                                                    name, resolved, excludeNames, resource, count)),
                            0);
                    return null;
                });
    }

    /**
     * Refuses an opted-out target; otherwise arms the searcher and opens the Members menu. Runs on
     * the client thread.
     *
     * @param resolved the target's tile name, or {@code name} itself if it could not be resolved
     * @param excludeNames the opted-out members' tile names, empty unless the resource is aspects
     */
    private static void dispatchSingleTarget(
            String name,
            String resolved,
            Set<String> excludeNames,
            MemberSlotPresser.Resource resource,
            int count) {
        // `resolved` catches a current-name or tile-name input. The literal
        // input only adds the case where it is one member's tile name but
        // resolved to a different member.
        String optedOutForm = null;
        if (excludeNames.contains(name)) optedOutForm = name;
        else if (resolved != null && excludeNames.contains(resolved)) optedOutForm = resolved;
        if (optedOutForm != null) {
            DistributeRuns.refuse(
                    optedOutForm
                            + " has opted out of receiving aspects. !noaspects remove "
                            + optedOutForm
                            + " can fix that if it is an error.");
            return;
        }
        // The literal input matches if the user typed the tile name; the
        // alternative covers a renamed player typed by current name.
        MembersListSearcher.armSearch(
                name,
                slot ->
                        MemberSlotPresser.fire(
                                slot, resource, count, name, DistributeCommands::endSingleTarget),
                DistributeCommands::endSingleTargetSearch,
                false);
        if (resolved != null && !resolved.equalsIgnoreCase(name)) {
            MembersListSearcher.addAlternative(resolved);
        }
        GuildManageOpener.openManageMembers();
    }

    /**
     * The single-target send's completion: close the Members menu and end the run. A send that
     * lost the menu (the presser's "Send stopped" exit) stops the run instead, as the
     * multi-recipient send loop's next pop does.
     */
    private static void endSingleTarget() {
        if (MembersGui.currentByTitle() == null) {
            DistributeRuns.stop("the Members menu is not open");
            return;
        }
        MembersGui.closeIfOpen();
        DistributeRuns.finished();
    }

    /**
     * The single-target search's not-found handler. A search that gave up with the Members menu
     * still up closes it and ends the run; one that lost the menu stops the run, as the
     * multi-recipient send loop does.
     */
    private static void endSingleTargetSearch() {
        if (MembersGui.currentByTitle() == null) {
            DistributeRuns.stop("the Members menu is not open");
            return;
        }
        endSingleTarget();
    }

    /**
     * The refusal for an {@code @} token that matches no {@link #SELECTORS} row. The tokens are
     * listed sorted, as tab-completion shows them, so a row's position in the table stays
     * meaningless.
     */
    private static String unknownSelectorMessage(String typed) {
        String valid =
                SELECTORS.stream().map(Selector::token).sorted().collect(Collectors.joining(", "));
        return "Unknown selector " + typed + ". Choose from " + valid + ".";
    }

    // ── Suggestion providers ─────────────────────────────────────────────

    /**
     * Suggests the {@code @}-selectors and the guild's current usernames. The usernames come from
     * Wynntils' cached member list; when that is empty this requests a refresh, so the first
     * keystrokes may offer the selectors alone.
     */
    private static CompletableFuture<Suggestions> suggestGuildMembers(
            CommandContext<FabricClientCommandSource> ctx, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);

        // No selector reads the member cache, so they are offered regardless.
        for (Selector selector : SELECTORS) {
            if (selector.token().startsWith(remaining)) {
                builder.suggest(selector.token());
            }
        }

        if (!GuildStateManager.isWynntilsReady()) {
            return builder.buildFuture();
        }
        Set<String> members = Models.Guild.getGuildMembers();
        if (members.isEmpty()) {
            Models.Guild.requestGuildMembers();
            return builder.buildFuture();
        }
        // BEGIN PATCH(wynntils-beta-watch-4044): TODO: remove once Wynntils' #4044 has landed
        // and been handled, or was closed.
        if (GuildStateManager.isReturners()) {
            BetaCompat.checkGuildMembers(
                    members.size(), PolledJsonMap.GUILD_ROSTER.snapshot().size());
        }
        // END PATCH(wynntils-beta-watch-4044)
        for (String name : members) {
            if (name.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    }

    /** Suggests {@link #COMMON_COUNTS}; {@code IntegerArgumentType} has no suggestions of its
     *  own. */
    private static CompletableFuture<Suggestions> suggestCounts(
            CommandContext<FabricClientCommandSource> ctx, SuggestionsBuilder builder) {
        for (int n : COMMON_COUNTS) {
            builder.suggest(n);
        }
        return builder.buildFuture();
    }

    // ── Permission ───────────────────────────────────────────────────────

    /**
     * The Chief/Owner check, with a red line when it fails. That line is the normal answer for
     * staff below chief, whom {@code .requires} lets see the command.
     */
    private static boolean ensureChief() {
        if (GuildStateManager.isChiefOfAnyGuild()) return true;
        ChatUtils.sendLocalMessage(
                Component.literal("You must be a guild Chief or Owner to use /wv distribute.")
                        .withStyle(ChatFormatting.RED));
        return false;
    }
}
