package org.wynnvets.mwe.anni.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests for {@link AnniWindows} — the anni window edges and the two predicates
 * that are genuinely shared.
 *
 * <p>Each edge is tried on the edge itself and one second either side: a fixture that
 * samples only the middle of a window cannot tell {@code <=} from {@code <}.</p>
 *
 * <p>{@code now} is injected, following {@code PartyRosterListenerTest}. Nothing
 * in the subject reads a clock, so nothing here needs to fake one.</p>
 */
class AnniWindowsTest {

    /** Arbitrary — only deltas matter. */
    private static final long NOW = 1_700_000_000L;

    /** Both edges and the middle, as {@code secondsUntil} (i.e. {@code stamp - now}). */
    private static final long[] BOUNDARY = {-1801L, -1800L, -1799L, 0L, 7199L, 7200L, 7201L};

    // ── inHotWindow ───────────────────────────────────────────────────

    @Test
    void inHotWindow_openEdgeIsInclusive() {
        assertTrue(AnniWindows.inHotWindow(7199L));
        assertTrue(AnniWindows.inHotWindow(7200L), "T-2h exactly is in the window");
        assertFalse(AnniWindows.inHotWindow(7201L), "one second earlier is out");
    }

    @Test
    void inHotWindow_closeEdgeIsInclusive() {
        assertFalse(AnniWindows.inHotWindow(-1801L), "one second past T+30m is out");
        assertTrue(AnniWindows.inHotWindow(-1800L), "T+30m exactly is in the window");
        assertTrue(AnniWindows.inHotWindow(-1799L));
    }

    // ── hotWindowClosed, the watcher's inverted arrangement ───────────

    @Test
    void hotWindowClosed_isTheComplementOfInHotWindowOnceTheWindowHasOpened() {
        for (long secondsUntil : BOUNDARY) {
            // Before the open edge the window is neither open nor closed: it has yet to open.
            boolean opened = secondsUntil <= AnniWindows.HOT_WINDOW_BEFORE_SECONDS;
            assertEquals(
                    opened && !AnniWindows.inHotWindow(secondsUntil),
                    AnniWindows.hotWindowClosed(NOW + secondsUntil, NOW),
                    "boundary value " + secondsUntil);
        }
    }
}
