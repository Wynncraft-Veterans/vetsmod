package org.wynnvets.fetcher.lookup;

/**
 * One provider's answer inside the {@link PlayerLookup} cascade: a hit, which stops it, a definite
 * miss, a transient miss or an abstention. {@link PlayerLookup} says how the misses combine into
 * a {@link FailureReason}.
 */
public record ProviderOutcome(LookupResult hit, boolean isDefiniteMiss, boolean isAbstain) {

    private static final ProviderOutcome NOT_FOUND = new ProviderOutcome(null, true, false);
    private static final ProviderOutcome TRANSIENT = new ProviderOutcome(null, false, false);
    private static final ProviderOutcome ABSTAIN = new ProviderOutcome(null, false, true);

    public boolean isHit() {
        return hit != null;
    }

    public static ProviderOutcome hit(LookupResult result) {
        return new ProviderOutcome(result, false, false);
    }

    /** Upstream definitively said "no such player" (404, {@code success: false}, etc.). */
    public static ProviderOutcome notFound() {
        return NOT_FOUND;
    }

    /** Upstream returned 429, 5xx, timeout, or threw — outcome unknown. */
    public static ProviderOutcome transientMiss() {
        return TRANSIENT;
    }

    /**
     * This provider could not be asked, or cannot say whether the name exists (socket down, not
     * confirmed staff). It counts as neither a definite nor a transient miss, so the other
     * providers decide the cascade's ending; if every provider abstains the cascade ends
     * {@link FailureReason#ALL_PROVIDERS_TRANSIENT}, having learned nothing.
     */
    public static ProviderOutcome abstain() {
        return ABSTAIN;
    }
}
