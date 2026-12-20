package org.wynnvets.listeners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for the pure parts of {@link RankChangeListener}: the
 * {@link RankChangeListener#classify(String, String)} rules that name a rank change, and the dedup
 * helpers ({@code wasRecent}, {@code recordRecent}, {@code prune}) that remember the changes
 * recently sent, for a TTL and up to a capacity, so a repeat is not sent twice. The dedup state is
 * static, so every test ends with {@code clearForTesting()}.
 */
class RankChangeListenerTest {

    @AfterEach
    void resetDedupState() {
        RankChangeListener.clearForTesting();
    }

    @Test
    void recruitToRecruitIsKick() {
        assertEquals("kick", RankChangeListener.classify("Recruit", "Recruit"));
    }

    @Test
    void recruiterToRecruitIsBan() {
        // Per the source comment: every non-Recruit→Recruit demotion is treated
        // as a ban request, even the routine Recruiter→Recruit case.
        assertEquals("ban", RankChangeListener.classify("Recruiter", "Recruit"));
    }

    @Test
    void captainToCaptainIsMote() {
        // Same-rank non-Recruit self-loop is a "mote" signal.
        assertEquals("mote", RankChangeListener.classify("Captain", "Captain"));
    }

    @Test
    void recruitToRecruiterReturnsNull() {
        // Real promotion away from Recruit matches none of the rules.
        assertNull(RankChangeListener.classify("Recruit", "Recruiter"));
    }

    // ----- Dedup helpers (wasRecent / recordRecent / prune) -----

    @Test
    void wasRecent_tellsEveryFieldApart() {
        RankChangeListener.recordRecent("wenweia", "metrafish", "Captain", "Recruit");
        assertTrue(RankChangeListener.wasRecent("wenweia", "metrafish", "Captain", "Recruit"));
        assertFalse(
                RankChangeListener.wasRecent("nazzae", "metrafish", "Captain", "Recruit"), "actor");
        assertFalse(
                RankChangeListener.wasRecent("wenweia", "holidaze", "Captain", "Recruit"),
                "target");
        assertFalse(
                RankChangeListener.wasRecent("wenweia", "metrafish", "Chief", "Recruit"),
                "old rank");
        assertFalse(
                RankChangeListener.wasRecent("wenweia", "metrafish", "Captain", "Captain"),
                "new rank");
    }

    @Test
    void prune_removesEntriesPastTtl() {
        RankChangeListener.recordRecent("wenweia", "metrafish", "Captain", "Captain");
        assertTrue(RankChangeListener.wasRecent("wenweia", "metrafish", "Captain", "Captain"));

        // Drive `now` past the TTL boundary without sleeping — prune() takes
        // `now` as a parameter precisely so we can test the expiry rule.
        long ttlMs = TimeUnit.SECONDS.toMillis(30);
        RankChangeListener.prune(System.currentTimeMillis() + ttlMs + 1_000L);

        assertFalse(RankChangeListener.wasRecent("wenweia", "metrafish", "Captain", "Captain"));
    }

    @Test
    void recordRecent_atCapacity_evictsOldest() {
        // MAX_DEDUP_ENTRIES = 50. Fill it, then add one more; the first
        // fingerprint should be evicted and the newest retained.
        for (int i = 0; i < 50; i++) {
            RankChangeListener.recordRecent("a" + i, "metrafish", "Captain", "Captain");
        }
        assertTrue(RankChangeListener.wasRecent("a0", "metrafish", "Captain", "Captain"));

        RankChangeListener.recordRecent("a50", "metrafish", "Captain", "Captain");

        assertFalse(RankChangeListener.wasRecent("a0", "metrafish", "Captain", "Captain"));
        assertTrue(RankChangeListener.wasRecent("a50", "metrafish", "Captain", "Captain"));
        // A mid-deque entry that wasn't first-in should still be present.
        assertTrue(RankChangeListener.wasRecent("a25", "metrafish", "Captain", "Captain"));
    }
}
