package org.wynnvets.extras.emotes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link EmotesCommand}'s answer. The tree is {@code ExtrasCommandsTest}'s, and the
 * command itself is not run: it writes the stored setting and answers through Wynntils' chat.
 */
class EmotesCommandTest {

    private static final String ON =
            "Emotes are on: emoji, and emoji names between colons, draw as Noto Emoji in vets"
                    + " chat.";
    private static final String OFF =
            "Emotes are off: vets chat shows emoji as the server sends them.";

    @Test
    void eachAnswerSaysWhetherTheyAreOnAndThatOnlyVetsChatGetsThem() {
        assertEquals(ON, EmotesCommand.line(true).getString());
        assertEquals(OFF, EmotesCommand.line(false).getString());
    }

    @Test
    void bothAnswersAreGreen() {
        for (boolean on : new boolean[] {true, false}) {
            Component line = EmotesCommand.line(on);
            assertEquals(
                    TextColor.fromLegacyFormat(ChatFormatting.GREEN), line.getStyle().getColor());
        }
    }

    @Test
    void noAnswerHoldsAWordBetweenColons_whichWouldReadAsAShortcode() {
        for (boolean on : new boolean[] {true, false}) {
            String text = EmotesCommand.line(on).getString();
            assertFalse(text.matches(".*:[A-Za-z0-9_+-]+:.*"), text);
        }
    }
}
