package org.wynnvets.distribute.distributor;

import com.wynntils.core.components.Managers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.distribute.opener.GuildManageOpener;
import org.wynnvets.distribute.recipients.NameResolver;
import org.wynnvets.distribute.recipients.NoAspectsFilter;
import org.wynnvets.guild.GuildStateManager;

/**
 * {@code /wv distribute @random <resource> <count>}: picks {@code <count>} random guild members, or
 * everyone if there are fewer, and sends each of them one of the resource in a single menu session.
 *
 * <p>The pool is {@link NameResolver#extractAllLegacyNames} rather than
 * {@code Models.Guild.getGuildMembers()}: it holds the names the Members GUI tiles show, so a
 * renamed member needs no lookup per pick, which a fast search on a small guild could outrun.
 * Members whose tile names coincide are one entry ({@link #distinctIgnoringCase}).</p>
 */
public final class RandomDistributor {

    private static final Random RNG = new Random();

    private RandomDistributor() {}

    /** The command's entry point: the run finishes when this head does. */
    public static void dispatch(int count, MemberSlotPresser.Resource resource) {
        dispatch(count, resource, DistributeRuns::finished);
    }

    /**
     * As the two-argument form, but runs {@code onComplete} when this head is done, whether or not
     * it found anybody to send to, so {@link SplitDistributor} can chain its phases. A stopped run
     * ends without it ({@code vetsmod_distribute.md} §7).
     */
    public static void dispatch(
            int count, MemberSlotPresser.Resource resource, Runnable onComplete) {
        if (!GuildStateManager.isWynntilsReady()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Wynntils isn't ready yet - cannot read guild roster.")
                            .withStyle(ChatFormatting.RED));
            if (onComplete != null) onComplete.run();
            return;
        }

        int generation = DistributeRuns.generation();
        CompletableFuture<String> guild = NameResolver.fetchGuild();
        guild.thenApply(NameResolver::extractAllLegacyNames)
                .thenAcceptBoth(
                        NoAspectsFilter.fetchExcludedLegacyNames(
                                resource.gatedByNoAspects(), guild),
                        (roster, exclude) -> {
                            List<String> legacyNames = filterNames(roster, exclude);
                            // The read worked and everyone on it opted out: a retry can't help.
                            boolean allOptedOut = legacyNames.isEmpty() && !roster.isEmpty();
                            // Hop to the tick thread: the futures usually complete on an
                            // HTTP one.
                            Managers.TickScheduler.scheduleLater(
                                    DistributeRuns.fenced(
                                            generation,
                                            () ->
                                                    beginPicks(
                                                            legacyNames,
                                                            allOptedOut,
                                                            count,
                                                            resource,
                                                            onComplete)),
                                    0);
                        });
    }

    /** The roster without the opted-out names; {@code names} itself when nobody opted out. */
    // Package-private for unit tests. See RandomDistributorTest.
    static List<String> filterNames(List<String> names, Set<String> exclude) {
        if (exclude.isEmpty()) return names;
        List<String> out = new ArrayList<>(names.size());
        for (String name : names) {
            if (!exclude.contains(name)) out.add(name);
        }
        return out;
    }

    /** Keeps each name once, ignoring case (folded with {@link Locale#ROOT}), in its first
     *  spelling and position. Two members whose tile names coincide are one tile: the searcher
     *  stops at the first that matches, so picking both would send that tile two and the other
     *  member none. */
    // Package-private for unit tests. See RandomDistributorTest.
    static List<String> distinctIgnoringCase(List<String> names) {
        Set<String> seen = new HashSet<>();
        List<String> out = new ArrayList<>(names.size());
        for (String name : names) {
            if (seen.add(name.toLowerCase(Locale.ROOT))) out.add(name);
        }
        return out;
    }

    private static void beginPicks(
            List<String> legacyNames,
            boolean allOptedOut,
            int count,
            MemberSlotPresser.Resource resource,
            Runnable onComplete) {
        if (legacyNames.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    allOptedOut
                                            ? "All eligible recipients have opted out of"
                                                    + " receiving aspects."
                                            : "Could not read guild roster from wapi - try again.")
                            .withStyle(ChatFormatting.YELLOW));
            if (onComplete != null) onComplete.run();
            return;
        }

        List<String> shuffled = distinctIgnoringCase(legacyNames);
        Collections.shuffle(shuffled, RNG);
        int picks = Math.min(count, shuffled.size());
        // <count> is recipients here, not presses, so each gets exactly one.
        Deque<DistributionQueue.Distribution> queue = new ArrayDeque<>();
        for (String name : shuffled.subList(0, picks)) {
            queue.add(new DistributionQueue.Distribution(name, 1));
        }

        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Picking "
                                        + picks
                                        + " random members for "
                                        + resource.displayName()
                                        + "…")
                        .withStyle(ChatFormatting.AQUA));

        // Arm before opening the menu, so the searcher can bind on its
        // MenuOpenedEvent.Pre.
        DistributionQueue.processNext(queue, resource, onComplete, "RandomDistributor", false);
        GuildManageOpener.openManageMembers();
    }
}
