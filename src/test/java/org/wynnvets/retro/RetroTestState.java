package org.wynnvets.retro;

/**
 * Lets a suite in another package reach what {@code org.wynnvets.retro} keeps package-private.
 * {@code RetroPackResourcesTest} and {@code GenerationStepsTest} reset {@link RetroModeManager}'s
 * session state: the latch a failed generation sets, and the report a generation records.
 */
public final class RetroTestState {

    private RetroTestState() {}

    /** Resets {@link RetroModeManager}'s session state, the latch included. */
    public static void clear() {
        RetroModeManager.clearForTesting();
    }
}
