package org.wynnvets.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link NamedColor}'s lookups and {@link NamedColor#withAlpha}.
 *
 * <p>Its only consumer, {@code LegacyItemStyle}, reads {@code VetsConfig}, which cannot
 * initialise in a test.</p>
 *
 * <p>{@code isValid} and {@code getRgb} fold case with {@link Locale#ROOT}, so they
 * answer the same under any default locale;
 * {@link #isValid_survivesATurkishDefaultLocale} pins it.</p>
 */
class NamedColorTest {

    // ── isValid ───────────────────────────────────────────────────────

    @Test
    void isValid_knownNameCaseInsensitive() {
        assertTrue(NamedColor.isValid("gold"));
        assertTrue(NamedColor.isValid("GOLD"));
        assertTrue(NamedColor.isValid("GoLd"));
    }

    @Test
    void isValid_survivesATurkishDefaultLocale() {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr"));
        try {
            assertTrue(NamedColor.isValid("WHITE"), "the I folds to i, not the dotless one");
            assertEquals(0xFFFFFF, NamedColor.getRgb("WHITE"));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void isValid_nullAndUnknown() {
        assertFalse(NamedColor.isValid(null), "null short-circuits before the map lookup");
        assertFalse(NamedColor.isValid(""));
        assertFalse(NamedColor.isValid("puce"));
    }

    // ── getRgb ────────────────────────────────────────────────────────

    @Test
    void getRgb_returnsTheStoredRgb() {
        assertEquals(0xFFAA00, NamedColor.getRgb("gold"));
        assertEquals(0xFFAA00, NamedColor.getRgb("GOLD"), "lookup folds case");
    }

    @Test
    void getRgb_unknownIsNullNotADefault() {
        // The miss signal is null, distinguishable from a real 0x000000 entry.
        // getRgbOrDefault is the only place a fallback is applied.
        assertNull(NamedColor.getRgb("puce"));
        assertNull(NamedColor.getRgb(null));
    }

    // ── getRgbOrDefault ───────────────────────────────────────────────

    @Test
    void getRgbOrDefault_hitIgnoresTheDefault() {
        assertEquals(0xFFAA00, NamedColor.getRgbOrDefault("gold", 0xDC143C));
    }

    @Test
    void getRgbOrDefault_missAndNullTakeTheDefault() {
        assertEquals(0xDC143C, NamedColor.getRgbOrDefault("puce", 0xDC143C));
        assertEquals(0xDC143C, NamedColor.getRgbOrDefault(null, 0xDC143C));
    }

    // ── withAlpha ─────────────────────────────────────────────────────

    @Test
    void withAlpha_endpointsOfTheOpacityRange() {
        assertEquals(0x00FFAA00, NamedColor.withAlpha(0xFFAA00, 0), "0% → alpha 0x00");
        assertEquals(0xFFFFAA00, NamedColor.withAlpha(0xFFAA00, 100), "100% → alpha 0xFF");
    }

    @Test
    void withAlpha_roundsHalfUp() {
        // 50 * 255 / 100 = 127.5 exactly. Math.round is floor(x + 0.5), so the
        // tie goes up to 128 (0x80), not down to 127.
        assertEquals(0x80FFAA00, NamedColor.withAlpha(0xFFAA00, 50), "50% rounds up to 0x80");
        // 1 * 2.55 = 2.55 → 3; 69 * 2.55 = 175.95 → 176 (0xB0).
        assertEquals(0x03FFAA00, NamedColor.withAlpha(0xFFAA00, 1));
        assertEquals(0xB0FFAA00, NamedColor.withAlpha(0xFFAA00, 69), "the default 69% opacity");
    }

    @Test
    void withAlpha_clampsOutOfRangeOpacity() {
        assertEquals(0x00FFAA00, NamedColor.withAlpha(0xFFAA00, -20), "negative clamps to 0%");
        assertEquals(0xFFFFAA00, NamedColor.withAlpha(0xFFAA00, 250), "above 100 clamps to 100%");
    }
}
