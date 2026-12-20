package org.wynnvets.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Uuids}: each spelling it reads and writes, and what it refuses.
 */
class UuidsTest {

    // Metrafish's account UUID — a stable real-world value with no
    // ambiguity between dashed and undashed forms.
    private static final String DASHED = "bb171c68-7080-4d02-be7b-cc2d5dcbcd82";
    private static final String UNDASHED = "bb171c6870804d02be7bcc2d5dcbcd82";
    private static final UUID EXPECTED = UUID.fromString(DASHED);

    @Test
    void parse_dashedUuid_parses() {
        assertEquals(EXPECTED, Uuids.parse(DASHED));
    }

    @Test
    void parse_undashedUuid_trimsWhitespace() {
        assertEquals(EXPECTED, Uuids.parse("  " + UNDASHED + "\n"));
    }

    @Test
    void parse_readsBothSpellingsOfMinecraftsIntArray() {
        UUID expected = UUID.fromString("085d0e58-29d4-44aa-8379-92a4568a59d6");
        assertEquals(expected, Uuids.parse("[I;140316248,701777066,-2089184604,1451907542]"));
        assertEquals(
                expected, Uuids.parse(" [I; 140316248, 701777066, -2089184604, 1451907542]\n"));
    }

    @Test
    void parse_anythingElseIsNullRatherThanAThrow() {
        for (String bad :
                new String[] {
                    null,
                    "",
                    " \t\n",
                    "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz", // 32 characters, not hex
                    "bb171c687080",
                    "bb171c6870804d02be7bcc2d5dcbcd", // 30
                    "bb171c6870804d02be7bcc2d5dcbcd8200", // 34
                    "[L;1,2,3,4]",
                    "[I;1,2,3]",
                    "[I;1,2,3,4,5]",
                    "[I;1,2,3,4",
                    "[I;1,,3,4]",
                    "[I;-,2,3,4]",
                    "[I;+1,2,3,4]",
                    "[I;1, 2,3,4]", // neither spelling's spacing
                    "[I;2147483648,0,0,0]", // past an int
                    "[I;\u0661,2,3,4]" // an Arabic-Indic digit
                }) {
            assertNull(Uuids.parse(bad), String.valueOf(bad));
        }
    }

    // ----- normalizeUndashed -----

    @Test
    void normalizeUndashed_stripsDashesAndLowercases() {
        assertEquals(
                "aaaaaaaabbbbccccddddeeeeeeeeeeee",
                Uuids.normalizeUndashed("AAAAAAAA-BBBB-CCCC-DDDD-EEEEEEEEEEEE"));
        assertEquals(
                "aaaaaaaabbbbccccddddeeeeeeeeeeee",
                Uuids.normalizeUndashed("aaaaaaaabbbbccccddddeeeeeeeeeeee"),
                "an already-normalised uuid is idempotent");
    }

    @Test
    void normalizeUndashed_nullBecomesEmptyStringNotNull() {
        // A caller may key a map or set by the result, where a null would poison the
        // index rather than simply missing.
        assertEquals("", Uuids.normalizeUndashed(null));
    }

    @Test
    void normalizeUndashed_lowercasesWithLocaleRoot() {
        // Under a Turkish default, a default-locale fold would turn I into a dotless i.
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr"));
        try {
            assertEquals("ii", Uuids.normalizeUndashed("I-I"));
        } finally {
            Locale.setDefault(saved);
        }
    }

    // ----- isUndashedLowercase -----

    @Test
    void isUndashedLowercase_acceptsOnlyThirtyTwoLowercaseHexDigits() {
        assertTrue(Uuids.isUndashedLowercase(UNDASHED));
        assertFalse(Uuids.isUndashedLowercase(DASHED));
        assertFalse(Uuids.isUndashedLowercase(UNDASHED.toUpperCase(Locale.ROOT)));
        assertFalse(Uuids.isUndashedLowercase(UNDASHED.substring(1)));
        assertFalse(Uuids.isUndashedLowercase("zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"));
        assertFalse(Uuids.isUndashedLowercase(null));
    }

    // ----- toUndashed -----

    @Test
    void toUndashed_dropsTheDashes() {
        assertEquals(UNDASHED, Uuids.toUndashed(EXPECTED));
    }
}
