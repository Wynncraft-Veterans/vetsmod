package org.wynnvets.guild;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.wynnvets.guild.GuildChecker.GuildCheckResult;

/**
 * Tests for {@link GuildChecker.GuildCheckResult} — the persisted-value
 * mapping, not the surrounding checker.
 *
 * <p>The numbers are a storage contract, not an implementation detail:
 * {@code VetsConfigKeys.VETS_GUILD_CHECK_RESULT} ({@code "vetsGuildCheckResult"})
 * writes {@code persistedValue} into the player's config as a raw long and
 * reads it back through {@code fromPersistedValue}. Changing a number
 * silently re-interprets every existing user's stored result. The assertions
 * below therefore compare against the four literals and never against
 * {@code ordinal()} — the two coincide today, which is exactly what would
 * make a later "just use ordinal()" simplification look safe and be a time
 * bomb.</p>
 *
 * <p>NOTE: only the nested enum is exercised. {@link GuildChecker}'s own
 * methods reach {@code VetsConfig}, and {@code completeCheck} schedules a task on Wynntils'
 * tick scheduler and calls {@code GuildLifecycle}, which reaches {@code Minecraft} and, through
 * {@code GuildStateManager}, Wynntils.</p>
 */
class GuildCheckResultTest {

    // ── fromPersistedValue ────────────────────────────────────────────

    @Test
    void fromPersistedValue_roundTripsEveryConstant() {
        assertSame(GuildCheckResult.UNKNOWN, GuildCheckResult.fromPersistedValue(0L));
        assertSame(GuildCheckResult.RETURNERS, GuildCheckResult.fromPersistedValue(1L));
        assertSame(GuildCheckResult.OTHER_GUILD, GuildCheckResult.fromPersistedValue(2L));
        assertSame(GuildCheckResult.GUILDLESS, GuildCheckResult.fromPersistedValue(3L));
    }

    @Test
    void fromPersistedValue_unrecognisedFallsBackToUnknown() {
        // The loop returns UNKNOWN rather than throwing, so a config written by
        // a newer build degrades to "not checked yet" instead of crashing.
        assertSame(GuildCheckResult.UNKNOWN, GuildCheckResult.fromPersistedValue(4L));
        assertSame(GuildCheckResult.UNKNOWN, GuildCheckResult.fromPersistedValue(-1L));
        assertSame(GuildCheckResult.UNKNOWN, GuildCheckResult.fromPersistedValue(Long.MAX_VALUE));
        assertSame(GuildCheckResult.UNKNOWN, GuildCheckResult.fromPersistedValue(Long.MIN_VALUE));
    }

    // ── contradicts ───────────────────────────────────────────────────

    /** What the recheck poll keeps: each stored result against the Wynntils data it agrees with. */
    @Test
    void contradicts_isFalseWhenWynntilsAgrees() {
        assertFalse(GuildCheckResult.RETURNERS.contradicts(true, "Returners"));
        assertFalse(GuildCheckResult.OTHER_GUILD.contradicts(true, "Some Other Guild"));
    }

    /** What the recheck poll clears: a result from a guild change while disconnected. */
    @Test
    void contradicts_isTrueWhenWynntilsDisagrees() {
        assertTrue(GuildCheckResult.RETURNERS.contradicts(true, "Some Other Guild"), "moved");
        assertTrue(GuildCheckResult.OTHER_GUILD.contradicts(true, "Returners"), "joined us");
        assertTrue(GuildCheckResult.GUILDLESS.contradicts(true, "Returners"), "joined a guild");
    }

    @Test
    void contradicts_unknownDisagreesWithNothing() {
        assertFalse(GuildCheckResult.UNKNOWN.contradicts(true, "Returners"));
    }

    // ── isDefinitive ──────────────────────────────────────────────────

    /** What lets a finished check retract a guild registration: it says the player is not ours. */
    @Test
    void isDefinitive_isTrueForOtherGuildAndGuildless() {
        assertTrue(GuildCheckResult.OTHER_GUILD.isDefinitive());
        assertTrue(GuildCheckResult.GUILDLESS.isDefinitive());
    }

    /** What never retracts: a Returners answer, and no answer (a parse miss; a timeout stores
     *  nothing, so the result before it stays). */
    @Test
    void isDefinitive_isFalseForReturnersAndUnknown() {
        assertFalse(GuildCheckResult.RETURNERS.isDefinitive());
        assertFalse(GuildCheckResult.UNKNOWN.isDefinitive());
    }
}
