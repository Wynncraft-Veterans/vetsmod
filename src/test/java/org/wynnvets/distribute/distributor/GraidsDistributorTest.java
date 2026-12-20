package org.wynnvets.distribute.distributor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link GraidsDistributor}'s proportional share split.
 *
 * <p>Unlike its two siblings this split is <b>proportional</b>: a participant
 * with twice the guild-raid count gets twice the share, floored, with the
 * leftover handed out as a random {@code +1}. What makes it testable despite
 * the shuffle is that the shuffle only picks <em>who</em> gets a bonus — the
 * queue is emitted in the order of the sorted {@code participants} list
 * (frequency descending, then name case-insensitively), never in bonus-pool
 * order. So the name sequence is deterministic in every case where no share
 * lands on zero, and the tests assert it.</p>
 *
 * <p>{@code filterIndex}, the NoAspects opt-out, is covered at the foot of this
 * class. {@code countGraidFrequencies}, which reads the names off Wynntils'
 * {@code GuildLogItem}s, is not covered.</p>
 *
 * <p>NOTE: {@link GraidsDistributor} imports Wynntils, but its static state is
 * a {@code String} and a {@code Random}, so nothing loads
 * during class-init. The same holds for {@link DistributionQueue}, whose nested
 * {@code Distribution} record these tests name: it declares no static state
 * at all, and no supertypes.</p>
 */
class GraidsDistributorTest {

    /** Insertion-ordered so the fixture reads in a fixed order — the method
     *  sorts regardless, which is part of what is being asserted. */
    private static Map<String, Integer> freq(Object... pairs) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
        return map;
    }

    private static List<String> names(Deque<DistributionQueue.Distribution> queue) {
        List<String> out = new ArrayList<>();
        for (DistributionQueue.Distribution d : queue) {
            out.add(d.legacyName());
        }
        return out;
    }

    private static List<Integer> counts(Deque<DistributionQueue.Distribution> queue) {
        List<Integer> out = new ArrayList<>();
        for (DistributionQueue.Distribution d : queue) {
            out.add(d.count());
        }
        return out;
    }

    private static int sum(Deque<DistributionQueue.Distribution> queue) {
        int total = 0;
        for (DistributionQueue.Distribution d : queue) {
            total += d.count();
        }
        return total;
    }

    // ----- The queue order is deterministic even though the bonus is not -----

    @Test
    void queueIsOrderedByFrequencyDescending() {
        Deque<DistributionQueue.Distribution> queue =
                GraidsDistributor.buildDistribution(freq("low", 1, "high", 3, "mid", 2), 12);

        assertEquals(
                List.of("high", "mid", "low"),
                names(queue),
                "the visit order comes from the sorted participants list, not the bonus pool");
    }

    @Test
    void equalFrequenciesTieBreakOnNameCaseInsensitively() {
        // compareToIgnoreCase, so "Metrafish" sorts after "holidaze" rather than before
        // it as a plain compareTo would put every capitalised name first.
        Deque<DistributionQueue.Distribution> queue =
                GraidsDistributor.buildDistribution(freq("Metrafish", 2, "holidaze", 2), 4);

        assertEquals(List.of("holidaze", "Metrafish"), names(queue));
    }

    // ----- Shares are proportional, not equal -----

    @Test
    void sharesAreProportionalToParticipation() {
        // 3:1 participation over 8 rewards is 6:2, not 4:4. This is the whole
        // difference from the objectives and split distributors.
        Deque<DistributionQueue.Distribution> queue =
                GraidsDistributor.buildDistribution(freq("a", 3, "b", 1), 8);

        assertEquals(List.of("a", "b"), names(queue));
        assertEquals(List.of(6, 2), counts(queue));
    }

    // ----- The remainder -----

    @Test
    void theRemainderIsHandedOutAsAPlusOneAndTheOrderStillHolds() {
        // Equal frequencies over 4 rewards: everyone floors to 1 and one
        // participant draws the extra. Which one is random; where they appear
        // in the queue is not.
        Deque<DistributionQueue.Distribution> queue =
                GraidsDistributor.buildDistribution(freq("c", 1, "a", 1, "b", 1), 4);

        assertEquals(
                List.of("a", "b", "c"), names(queue), "alphabetical, since all frequencies tie");
        assertEquals(4, sum(queue));

        List<Integer> sorted = new ArrayList<>(counts(queue));
        sorted.sort(null);
        assertEquals(List.of(1, 1, 2), sorted);
    }

    @Test
    void everyParticipantDrawsAtMostOneBonus() {
        // The loop indexes a shuffled pool of distinct names, so no name can be
        // picked twice however large the remainder is.
        for (int trial = 0; trial < 50; trial++) {
            Deque<DistributionQueue.Distribution> queue =
                    GraidsDistributor.buildDistribution(freq("a", 1, "b", 1, "c", 1), 5);
            for (int count : counts(queue)) {
                assertTrue(count <= 2, "floor 1 plus at most one bonus, got " + count);
            }
            assertEquals(5, sum(queue));
        }
    }

    @Test
    void theTotalIsConservedAcrossAWideRange() {
        Map<String, Integer> participants = freq("a", 5, "b", 3, "c", 2, "d", 1);
        for (int count = 1; count <= 120; count++) {
            assertEquals(
                    count,
                    sum(GraidsDistributor.buildDistribution(participants, count)),
                    "count " + count);
        }
    }

    // ----- Zero shares are dropped -----

    @Test
    void aParticipantWithAZeroShareDisappearsWhileTheRestKeepTheirOrder() {
        // 3 rewards over 12 participations: a floors to 2, b to 0, and the one
        // leftover goes to a random one of the two. Either b draws it and follows
        // a, or a draws it and b, left with nothing, is not queued. Repeated so
        // that both draws come up.
        List<DistributionQueue.Distribution> aDrew =
                List.of(new DistributionQueue.Distribution("a", 3));
        List<DistributionQueue.Distribution> bDrew =
                List.of(
                        new DistributionQueue.Distribution("a", 2),
                        new DistributionQueue.Distribution("b", 1));
        Set<List<DistributionQueue.Distribution>> seen = new HashSet<>();
        for (int trial = 0; trial < 50; trial++) {
            seen.add(List.copyOf(GraidsDistributor.buildDistribution(freq("a", 11, "b", 1), 3)));
        }
        assertEquals(Set.of(aDrew, bDrew), seen);
    }

    // ----- filterIndex: the NoAspects opt-out, applied to the name index -----

    /** Two lookup keys per member — current and legacy, both lowercased — each
     *  mapping to that member's canonical legacy name. */
    private static Map<String, String> index(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @Test
    void filterIndex_anEmptyExcludeSetKeepsEveryEntry() {
        Map<String, String> idx = index("oldsteve", "OldSteve", "steve", "OldSteve");

        assertEquals(idx, GraidsDistributor.filterIndex(idx, Set.of()));
    }

    @Test
    void filterIndex_excludingAMemberDropsBothOfTheirLookupKeys() {
        // Both keys carry the same canonical value, so excluding by value is
        // what makes an opted-out member unreachable from either spelling —
        // and so unmatchable by a graid-log username token.
        Map<String, String> out =
                GraidsDistributor.filterIndex(
                        index("oldsteve", "OldSteve", "steve", "OldSteve", "alex", "Alex"),
                        Set.of("OldSteve"));

        assertEquals(Map.of("alex", "Alex"), out);
    }

    @Test
    void filterIndex_theExcludeSetIsMatchedAgainstTheValueNotTheKey() {
        // Excluding a lookup key filters nothing. NoAspectsFilter resolves its
        // opt-out UUIDs to legacy names precisely so it lands on the value side.
        Map<String, String> idx = index("oldsteve", "OldSteve", "steve", "OldSteve");

        assertEquals(idx, GraidsDistributor.filterIndex(idx, Set.of("oldsteve")));
    }
}
