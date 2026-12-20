package org.wynnvets.fetcher.lookup;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Cooldown gate for the legacy {@code api.mojang.com} provider.
 *
 * <p>Mojang rate-limits that endpoint hard, per client IP. After a 429,
 * {@link org.wynnvets.fetcher.lookup.providers.MojangLegacyProvider MojangLegacyProvider} skips
 * itself until the cooldown ends, so the cascade does not keep spending the quota. Mojang Services
 * has its own rate limit and no cooldown here.</p>
 */
public final class MojangCooldown {

    private static final Duration DEFAULT_COOLDOWN = Duration.ofSeconds(60);

    private static final AtomicLong cooldownUntilEpochMs = new AtomicLong(0L);

    private MojangCooldown() {}

    public static boolean isCoolingDown() {
        return System.currentTimeMillis() < cooldownUntilEpochMs.get();
    }

    // Package-private for unit tests. See MojangCooldownTest.
    static long remainingMs() {
        long delta = cooldownUntilEpochMs.get() - System.currentTimeMillis();
        return Math.max(0L, delta);
    }

    /**
     * Records a 429. The longest-active cutoff wins (never shortens). Pass
     * null to use {@link #DEFAULT_COOLDOWN}.
     */
    public static void record429(Duration retryAfter) {
        Duration d = retryAfter == null ? DEFAULT_COOLDOWN : retryAfter;
        long candidate = System.currentTimeMillis() + d.toMillis();
        cooldownUntilEpochMs.accumulateAndGet(candidate, Math::max);
    }

    /** Ends the cooldown. */
    // Package-private for unit tests. See MojangCooldownTest.
    static void clear() {
        cooldownUntilEpochMs.set(0L);
    }
}
