package org.wynnvets.distribute.distributor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link SplitDistributor}'s three-way pool split.
 *
 * <p>{@code splitCount} returns an {@code int[]} of length 3, one pool per phase
 * ({@code @graids}, {@code @objectives}, {@code @random}), and it
 * <b>shuffles</b> — the remainder is handed to a random subset of the three
 * pools, not to the first ones. Two invariants, swept over the whole
 * brigadier-reachable range, fix every split up to the order of its pools: the
 * total is conserved and no two pools differ by more than one.</p>
 *
 * <p>NOTE: {@link SplitDistributor} imports Wynntils {@code Managers}, but its
 * static state is a {@code Random} and an {@code int}, so nothing loads during
 * class-init.</p>
 */
class SplitDistributorTest {

    /** Brigadier bounds the command's count argument to this range. */
    private static final int MAX_REACHABLE_COUNT = 255;

    private static int sum(int[] pools) {
        return pools[0] + pools[1] + pools[2];
    }

    private static int[] sorted(int[] pools) {
        int[] copy = pools.clone();
        Arrays.sort(copy);
        return copy;
    }

    // ----- The two invariants that matter -----

    @Test
    void totalIsConservedAcrossTheWholeReachableRange() {
        for (int count = 0; count <= MAX_REACHABLE_COUNT; count++) {
            assertEquals(count, sum(SplitDistributor.splitCount(count)), "count " + count);
        }
    }

    @Test
    void poolsNeverDifferByMoreThanOne() {
        for (int count = 0; count <= MAX_REACHABLE_COUNT; count++) {
            int[] pools = sorted(SplitDistributor.splitCount(count));
            assertTrue(
                    pools[2] - pools[0] <= 1,
                    "spread must stay within one for count "
                            + count
                            + ": "
                            + Arrays.toString(pools));
        }
    }

    @Test
    void theBonusReachesEveryPoolAcrossRepeatedDraws() {
        // Guards against the shuffle degenerating — a fixed-index remainder
        // would still satisfy every invariant above.
        boolean[] seen = new boolean[3];
        for (int trial = 0; trial < 200; trial++) {
            int[] pools = SplitDistributor.splitCount(1);
            for (int i = 0; i < 3; i++) {
                if (pools[i] == 1) {
                    seen[i] = true;
                }
            }
        }
        assertTrue(seen[0] && seen[1] && seen[2], "each pool must be reachable by the bonus");
    }
}
