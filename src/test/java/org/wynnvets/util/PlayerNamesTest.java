package org.wynnvets.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins what {@link PlayerNames} takes for a username: the whole text, and nothing a command reads.
 */
class PlayerNamesTest {

    @Test
    void aUsernameIsThreeToSixteenLettersDigitsOrUnderscores() {
        for (String name : new String[] {"Bob", "_akaPasta", "Wenweia_16_chars", "007"}) {
            assertTrue(PlayerNames.isUsername(name), name);
        }
    }

    @Test
    void nothingElseIsOne() {
        for (String text :
                new String[] {
                    null,
                    "",
                    "ab",
                    "seventeen_letters",
                    "two words",
                    "a-b-c",
                    "Bob\n",
                    " Bob",
                    "Bób",
                    "11111111-2222-3333-4444-555555555555"
                }) {
            assertFalse(PlayerNames.isUsername(text), String.valueOf(text));
        }
    }
}
