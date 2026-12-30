package org.wynnvets.guild;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests for {@link GuildStateManager#firstKnownRank}, which picks the rank a queued Returner's
 * {@code /g} line is relayed with. temporary-server refuses the line without one.
 */
class RelayRankTest {

    @Test
    void wynntilsRankWins() {
        assertEquals("Captain", GuildStateManager.firstKnownRank("Captain", "chief", "Recruit"));
    }

    @Test
    void theConfirmedStaffRankComesNext_writtenAsWynntilsWritesIt() {
        assertEquals("Chief", GuildStateManager.firstKnownRank("", "chief", "Recruiter"));
    }

    @Test
    void theLastKnownRankIsTheLastResort() {
        assertEquals("Recruiter", GuildStateManager.firstKnownRank("", "", "Recruiter"));
    }
}
