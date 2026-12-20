package org.wynnvets.distribute.distributor;

import com.wynntils.core.components.Managers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.distribute.MembersGui;
import org.wynnvets.distribute.opener.GuildManageOpener;
import org.wynnvets.distribute.recipients.NoAspectsFilter;
import org.wynnvets.distribute.walker.MembersListWalker;
import org.wynnvets.logging.VetsLogger;

/**
 * {@code /wv distribute @objectives <resource> <count>}: walks the Members GUI, finds the members
 * who completed their guild objective, and splits {@code <count>} rewards evenly over them. The
 * remainder goes out as +1 to random completers, and a member left at zero is not visited.
 *
 * <p>A member's tile lore holds, near the bottom, the lines:</p>
 * <pre>
 * Guild Objective:
 * - &lt;objective name&gt;: &lt;current&gt;/&lt;total&gt;
 * - Streak: N
 * </pre>
 * <p>The first non-blank line after the header decides. A tile without the header, such as a
 * freshly joined recruit's, counts as not completed.</p>
 */
public final class ObjectivesDistributor {

    /** Header line that precedes the objective progress in member tiles. */
    private static final String OBJECTIVE_HEADER = "Guild Objective:";

    /** Pattern for the objective progress line, e.g.
     *  {@code "- Gather Ores: 200/200"}. The streak line ("- Streak: 76")
     *  has no slash and is correctly excluded by this pattern. */
    private static final Pattern OBJECTIVE_PROGRESS = Pattern.compile("^- .+?: (\\d+)/(\\d+)$");

    private static final Random RNG = new Random();

    private ObjectivesDistributor() {}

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
        // The opt-out fetch overlaps the much slower walk, whose callback then
        // waits for it. The 0-tick delay is there for the thread: a fetch that
        // finishes after the walk completes on an HTTP one.
        int generation = DistributeRuns.generation();
        CompletableFuture<Set<String>> excludeF =
                NoAspectsFilter.fetchExcludedLegacyNames(resource.gatedByNoAspects());
        MembersListWalker.armWalk(
                "the objectives walk timed out",
                members ->
                        excludeF.thenAccept(
                                excludeNames ->
                                        Managers.TickScheduler.scheduleLater(
                                                DistributeRuns.fenced(
                                                        generation,
                                                        () ->
                                                                onWalkComplete(
                                                                        members,
                                                                        count,
                                                                        resource,
                                                                        onComplete,
                                                                        excludeNames)),
                                                0)));
        GuildManageOpener.openManageMembers();
    }

    private static void onWalkComplete(
            List<MembersListWalker.MemberEntry> members,
            int count,
            MemberSlotPresser.Resource resource,
            Runnable onComplete,
            Set<String> excludeNames) {
        // Completion first, then the opt-out, so a pool of only opted-out
        // completers is told apart from one nobody completed.
        List<String> completers = new ArrayList<>();
        int optedOutCompleters = 0;
        for (MembersListWalker.MemberEntry m : members) {
            if (!hasCompletedObjective(m.loreLines())) continue;
            if (excludeNames.contains(m.legacyName())) {
                optedOutCompleters++;
            } else {
                completers.add(m.legacyName());
            }
        }
        if (optedOutCompleters > 0) {
            VetsLogger.debug(
                    "ObjectivesDistributor: skipped {} opted-out completers", optedOutCompleters);
        }
        VetsLogger.debug(
                "ObjectivesDistributor: {} / {} members completed their objective",
                completers.size(),
                members.size());

        if (completers.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    optedOutCompleters > 0
                                            ? "All eligible recipients have opted out of"
                                                    + " receiving aspects."
                                            : "No members have completed their guild objective.")
                            .withStyle(ChatFormatting.YELLOW));
            MembersGui.closeIfOpen();
            if (onComplete != null) onComplete.run();
            return;
        }

        Deque<DistributionQueue.Distribution> queue = buildDistribution(completers, count);
        if (queue.isEmpty()) {
            // Defensive: only for a count of 0, which Brigadier's bounds exclude.
            MembersGui.closeIfOpen();
            if (onComplete != null) onComplete.run();
            return;
        }

        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Distributing "
                                        + count
                                        + "x "
                                        + resource.displayName()
                                        + " across "
                                        + completers.size()
                                        + " objective-completers…")
                        .withStyle(ChatFormatting.AQUA));

        DistributionQueue.processNext(queue, resource, onComplete, "ObjectivesDistributor", true);
    }

    /**
     * Splits {@code total} evenly over {@code completers}, which must not be empty; the remainder
     * goes out as +1 to random ones. Anyone left at zero is dropped.
     */
    // Package-private for unit tests. See ObjectivesDistributorTest.
    static Deque<DistributionQueue.Distribution> buildDistribution(
            List<String> completers, int total) {
        int k = completers.size();
        int base = total / k;
        int remainder = total % k;

        // Shuffle once; the first `remainder` slots get the bonus +1.
        List<String> shuffled = new ArrayList<>(completers);
        Collections.shuffle(shuffled, RNG);

        Deque<DistributionQueue.Distribution> queue = new ArrayDeque<>();
        for (int i = 0; i < shuffled.size(); i++) {
            int perUser = base + (i < remainder ? 1 : 0);
            if (perUser <= 0) continue;
            queue.add(new DistributionQueue.Distribution(shuffled.get(i), perUser));
        }
        return queue;
    }

    /**
     * Whether the first non-blank line after the {@code Guild Objective:} header is a progress line
     * ({@link #OBJECTIVE_PROGRESS}) with {@code current >= total}.
     */
    // Package-private for unit tests. See ObjectivesDistributorTest.
    static boolean hasCompletedObjective(List<String> loreLines) {
        boolean afterHeader = false;
        for (String line : loreLines) {
            if (afterHeader) {
                Matcher m = OBJECTIVE_PROGRESS.matcher(line);
                if (m.matches()) {
                    try {
                        int current = Integer.parseInt(m.group(1));
                        int total = Integer.parseInt(m.group(2));
                        return current >= total;
                    } catch (NumberFormatException e) {
                        return false;
                    }
                }
                // A blank separator is skipped; anything else here is no
                // progress line, so not completed.
                if (!line.isBlank()) return false;
            }
            if (line.equals(OBJECTIVE_HEADER)) {
                afterHeader = true;
            }
        }
        return false;
    }
}
