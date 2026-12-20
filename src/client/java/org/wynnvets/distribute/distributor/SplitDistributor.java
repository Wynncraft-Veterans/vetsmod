package org.wynnvets.distribute.distributor;

import com.wynntils.core.components.Managers;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.DistributeRuns;

/**
 * {@code /wv distribute @split <resource> <count>}: gives each of the three pools a third of
 * {@code <count>}, the remainder going to random pools, and runs them one after another.
 *
 * <p>The order is fixed: {@link GraidsDistributor}, {@link ObjectivesDistributor}, then
 * {@link RandomDistributor}. The graids phase reads the guild log, which keeps only the 100 or so
 * newest entries, and aspect sends add entries of their own, so a phase run before it would push
 * graid records out.</p>
 *
 * <p>A pool with nothing to give is skipped without opening a menu, and one that finds nobody to
 * send to still starts the next. A phase that stops or is refused ends the whole chain
 * ({@code vetsmod_distribute.md} §7).</p>
 */
public final class SplitDistributor {

    private static final Random RNG = new Random();

    /** Gap before an objectives or random phase starts, on top of Wynntils' own 7-tick command
     *  spacing: it gives the close packet of a phase that ended on the Members menu time to
     *  land. */
    private static final int PHASE_DELAY_TICKS = 10;

    private SplitDistributor() {}

    public static void dispatch(int count, MemberSlotPresser.Resource resource) {
        int[] pools = splitCount(count);

        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Splitting "
                                        + count
                                        + "x "
                                        + resource.displayName()
                                        + ": "
                                        + pools[0]
                                        + " @graids, "
                                        + pools[1]
                                        + " @objectives, "
                                        + pools[2]
                                        + " @random")
                        .withStyle(ChatFormatting.AQUA));

        // Chained backwards, so each phase already knows its successor. An empty
        // pool collapses into its successor's runnable. The gap goes before every
        // objectives or random phase, even one that runs first.
        final Runnable terminal =
                () -> {
                    ChatUtils.sendLocalMessage(
                            Component.literal("Split distribution complete.")
                                    .withStyle(ChatFormatting.GREEN));
                    DistributeRuns.finished();
                };

        final int generation = DistributeRuns.generation();
        final Runnable randomPhase =
                pools[2] > 0
                        ? delayed(
                                generation,
                                () -> RandomDistributor.dispatch(pools[2], resource, terminal))
                        : terminal;

        final Runnable objectivesPhase =
                pools[1] > 0
                        ? delayed(
                                generation,
                                () ->
                                        ObjectivesDistributor.dispatch(
                                                pools[1], resource, randomPhase))
                        : randomPhase;

        final Runnable graidsPhase =
                pools[0] > 0
                        ? () -> GraidsDistributor.dispatch(pools[0], resource, objectivesPhase)
                        : objectivesPhase;

        graidsPhase.run();
    }

    /** Wraps {@code body} to start {@link #PHASE_DELAY_TICKS} after the wrapper is run, unless a
     *  disconnect has come since {@code generation} was read. */
    private static Runnable delayed(int generation, Runnable body) {
        return () ->
                Managers.TickScheduler.scheduleLater(
                        DistributeRuns.fenced(generation, body), PHASE_DELAY_TICKS);
    }

    /**
     * Splits {@code count} over the pools, in the order graids, objectives, random: a third each,
     * with the remainder going to random pools.
     */
    // Package-private for unit tests. See SplitDistributorTest.
    static int[] splitCount(int count) {
        int base = count / 3;
        int remainder = count % 3;
        int[] pools = {base, base, base};
        if (remainder > 0) {
            List<Integer> indices = new ArrayList<>(List.of(0, 1, 2));
            Collections.shuffle(indices, RNG);
            for (int i = 0; i < remainder; i++) {
                pools[indices.get(i)] += 1;
            }
        }
        return pools;
    }
}
