package org.wynnvets.chat.rewriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Pins {@link EncourageUpdateRewriter#announcedVersion}, which decides for both entry points
 * whether a line is a staff {@code /encourage} broadcast: the one-line text a relayed frame
 * carries, and the wrapped text of Wynncraft's own guild channel.
 *
 * <p>Only the pure helper runs here: the entry points reach the staff roster, the mod container
 * and the chat HUD. Loading the class is safe: its static state is two patterns.</p>
 */
class EncourageUpdateRewriterTest {

    private static final String CURRENT =
            "⚠⚠⚠ If you had vetsmod, you would see a rainbow! For more info, use ~vetsmod in"
                    + " #bot-commands on vetscord. (v1.2.6) ⚠⚠⚠";

    /** Wynncraft's continuation prefix, which opens every line of a wrapped message but the first. */
    private static final String CONTINUATION =
            new StringBuilder()
                    .appendCodePoint(0xCFFFC)
                    .appendCodePoint(0xE001)
                    .appendCodePoint(0xD0006)
                    .append(' ')
                    .toString();

    @Test
    void aRelayedBroadcastGivesItsVersion() {
        assertEquals("1.2.6", EncourageUpdateRewriter.announcedVersion(CURRENT));
    }

    @Test
    void theEarlierWordingGivesItsVersion() {
        assertEquals(
                "0.9.4",
                EncourageUpdateRewriter.announcedVersion(
                        "⚠⚠⚠ If you are using vetsmod, it's outdated (current version 0.9.4) ⚠⚠⚠"));
    }

    @Test
    void aWrappedBroadcastGivesItsVersionWhetherOrNotTheWrapKeptTheSpace() {
        assertEquals(
                "1.2.6",
                EncourageUpdateRewriter.announcedVersion(
                        CURRENT.replace("would see", "would\n" + CONTINUATION + "see")
                                .replace("in #bot", "in \n" + CONTINUATION + "#bot")));
    }

    @Test
    void aLineThatOnlyQuotesTheBroadcastIsNotOne() {
        assertNull(EncourageUpdateRewriter.announcedVersion("look: " + CURRENT));
        assertNull(EncourageUpdateRewriter.announcedVersion(CURRENT + " lol"));
        assertNull(EncourageUpdateRewriter.announcedVersion("hello"));
    }
}
