package org.wynnvets.distribute.distributor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link ObjectivesDistributor}'s two pure halves —
 * {@code hasCompletedObjective}, which reads a member tile's lore, and
 * {@code buildDistribution}, which turns a completer list into a send queue.
 *
 * <p>The input is section-sign-stripped lore lines. The producer side
 * ({@code MembersListWalker}) is Wynntils-bound and untestable; the consumer
 * side is plain strings.</p>
 *
 * <p>{@code buildDistribution} shuffles, so its assertions are invariants and
 * multisets rather than positions. Every count assertion below sorts before
 * comparing, so none of them depends on which recipient drew a bonus.</p>
 *
 * <p>NOTE: {@link ObjectivesDistributor} imports Wynntils {@code Managers}, but
 * its static state is a {@code String}, a {@code Pattern} and a {@code Random},
 * so nothing loads during class-init. The same holds for
 * {@link DistributionQueue}, whose nested {@code Distribution} record these tests
 * name: it declares no static state at all, and no supertypes.</p>
 */
class ObjectivesDistributorTest {

    private static final String HEADER = "Guild Objective:";

    private static List<Integer> sortedCounts(Deque<DistributionQueue.Distribution> queue) {
        List<Integer> counts = new ArrayList<>();
        for (DistributionQueue.Distribution d : queue) {
            counts.add(d.count());
        }
        counts.sort(null);
        return counts;
    }

    private static List<String> names(Deque<DistributionQueue.Distribution> queue) {
        List<String> out = new ArrayList<>();
        for (DistributionQueue.Distribution d : queue) {
            out.add(d.legacyName());
        }
        out.sort(null);
        return out;
    }

    // ----- hasCompletedObjective: the header -----

    @Test
    void missingHeaderIsNotCompleted() {
        // A freshly-joined recruit has no objective section at all.
        assertFalse(ObjectivesDistributor.hasCompletedObjective(List.of()));
        assertFalse(
                ObjectivesDistributor.hasCompletedObjective(
                        List.of("Rank: Recruit", "- Gather Ores: 200/200")),
                "the progress line alone is not enough — the scan is header-anchored");
    }

    @Test
    void headerWithNothingAfterItIsNotCompleted() {
        assertFalse(ObjectivesDistributor.hasCompletedObjective(List.of(HEADER)));
        assertFalse(ObjectivesDistributor.hasCompletedObjective(List.of(HEADER, "", "  ")));
    }

    // ----- hasCompletedObjective: what follows the header -----

    @Test
    void blankSeparatorLinesAfterTheHeaderAreSkipped() {
        assertTrue(
                ObjectivesDistributor.hasCompletedObjective(
                        List.of(HEADER, "", "   ", "- Gather Ores: 200/200")));
    }

    @Test
    void aNonBlankNonMatchingLineAfterTheHeaderBailsImmediately() {
        // The sharp edge: the scan does not keep looking. If the tile ever puts
        // the streak line first, a genuinely completed objective on the next
        // line is never read.
        assertFalse(
                ObjectivesDistributor.hasCompletedObjective(
                        List.of(HEADER, "- Streak: 76", "- Gather Ores: 200/200")),
                "a real progress line below an unrecognised one is never reached");
        assertFalse(
                ObjectivesDistributor.hasCompletedObjective(
                        List.of(HEADER, "Objective complete!", "- Gather Ores: 200/200")));
    }

    // ----- hasCompletedObjective: the comparison -----

    @Test
    void completionIsGreaterOrEqualNotEqual() {
        assertTrue(ObjectivesDistributor.hasCompletedObjective(List.of(HEADER, "- Ores: 200/200")));
        assertTrue(
                ObjectivesDistributor.hasCompletedObjective(List.of(HEADER, "- Ores: 240/200")),
                "overshooting still counts as complete");
        assertFalse(
                ObjectivesDistributor.hasCompletedObjective(List.of(HEADER, "- Ores: 199/200")));
    }

    @Test
    void anUnparseableNumberIsSwallowedRatherThanPropagated() {
        // The pattern accepts any run of digits, so a value past Integer.MAX
        // reaches parseInt. The catch turns it into "not completed" instead of
        // throwing out of the walk callback and killing the whole distribution.
        assertFalse(
                ObjectivesDistributor.hasCompletedObjective(
                        List.of(HEADER, "- Ores: 99999999999/1")),
                "NumberFormatException becomes false, not an escape");
    }

    @Test
    void theFirstMatchingLineDecidesEvenIfALaterOneWouldDisagree() {
        assertFalse(
                ObjectivesDistributor.hasCompletedObjective(
                        List.of(HEADER, "- Ores: 1/200", "- Logs: 200/200")),
                "the method returns on the first line that matches the pattern");
    }

    // ----- buildDistribution -----

    @Test
    void buildDistribution_remainderBecomesAPlusOneBonus() {
        Deque<DistributionQueue.Distribution> queue =
                ObjectivesDistributor.buildDistribution(List.of("a", "b", "c"), 7);

        assertEquals(3, queue.size());
        assertEquals(
                List.of(2, 2, 3),
                sortedCounts(queue),
                "base 2 each, and the single leftover goes to one shuffled winner");
        assertEquals(List.of("a", "b", "c"), names(queue));
    }

    @Test
    void buildDistribution_recipientsWhoWouldGetZeroAreDropped() {
        // N < K: base is 0, so only the bonus winner is queued. Visiting the rest just to send
        // them nothing would cost a menu search each. Repeated so that every completer's draw is
        // all but certain to come up.
        Set<String> winners = new HashSet<>();
        for (int trial = 0; trial < 200; trial++) {
            Deque<DistributionQueue.Distribution> queue =
                    ObjectivesDistributor.buildDistribution(List.of("a", "b", "c"), 1);
            assertEquals(List.of(1), sortedCounts(queue));
            winners.addAll(names(queue));
        }
        assertEquals(Set.of("a", "b", "c"), winners, "the bonus is drawn, not given to the first");
    }

    @Test
    void buildDistribution_totalIsAlwaysConserved() {
        List<String> completers = List.of("a", "b", "c", "d", "e", "f", "g");
        for (int total = 0; total <= 64; total++) {
            Deque<DistributionQueue.Distribution> queue =
                    ObjectivesDistributor.buildDistribution(completers, total);
            int sum = 0;
            for (DistributionQueue.Distribution d : queue) {
                sum += d.count();
            }
            assertEquals(total, sum, "the queue must hand out exactly what it was given: " + total);
        }
    }

    @Test
    void buildDistribution_countsNeverDifferByMoreThanOneAmongQueuedRecipients() {
        List<String> completers = List.of("a", "b", "c", "d", "e", "f", "g");
        for (int total = 1; total <= 64; total++) {
            List<Integer> counts =
                    sortedCounts(ObjectivesDistributor.buildDistribution(completers, total));
            assertTrue(
                    counts.get(counts.size() - 1) - counts.get(0) <= 1,
                    "spread must stay within one for total " + total + ": " + counts);
        }
    }
}
