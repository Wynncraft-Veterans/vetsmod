package org.wynnvets.fetcher.lookup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link MojangCooldown}: the default length of a cooldown, the length a 429 names, and
 * that of two cooldowns the one that ends later holds. The state is static and the clock real, so
 * each test ends with {@code clear()} and reads what remains with seconds to spare.
 */
class MojangCooldownTest {

    @AfterEach
    void resetState() {
        MojangCooldown.clear();
    }

    @Test
    void defaultState_notCoolingDown_remainingMsZero() {
        assertFalse(MojangCooldown.isCoolingDown());
        assertEquals(0L, MojangCooldown.remainingMs());
    }

    @Test
    void record429_nullDuration_appliesDefault60s() {
        MojangCooldown.record429(null);
        assertTrue(MojangCooldown.isCoolingDown());
        long remaining = MojangCooldown.remainingMs();
        // Default is 60s. Allow a wall-clock second between record and read.
        assertTrue(remaining > 55_000L, "expected > 55_000ms, got " + remaining);
        assertTrue(remaining <= 60_000L, "expected <= 60_000ms, got " + remaining);
    }

    @Test
    void record429_explicitDuration_applies() {
        MojangCooldown.record429(Duration.ofSeconds(120));
        long remaining = MojangCooldown.remainingMs();
        assertTrue(remaining > 60_000L, "expected > 60_000ms, got " + remaining);
        assertTrue(remaining <= 120_000L, "expected <= 120_000ms, got " + remaining);
    }

    @Test
    void record429_longestWins_neverShortens() {
        MojangCooldown.record429(Duration.ofSeconds(30));
        MojangCooldown.record429(Duration.ofSeconds(5));
        long remaining = MojangCooldown.remainingMs();
        // The 5s record must not have shrunk the existing 30s cutoff.
        assertTrue(
                remaining > 25_000L,
                "expected > 25_000ms (30s window minus a tiny epsilon), got " + remaining);
        MojangCooldown.record429(Duration.ofSeconds(90));
        assertTrue(MojangCooldown.remainingMs() > 60_000L, "a longer one extends it");
    }
}
