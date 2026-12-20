package org.wynnvets.listeners;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.wynnvets.chat.spoiler.SpoilerCodec;

/**
 * Tests for the check that stops {@link WynntilsEventListener#onGuildChat} relaying one guild line
 * twice ({@code wasSentRecently}, {@code recordSentFingerprint}): it must know a second copy of a
 * line from the sender's next one, since a line it wrongly matches is not relayed to Discord. The
 * state is static, so each test has a sender of its own.
 */
class WynntilsEventListenerTest {

    /** Planes 15 and 16, the codepoints Wynntils writes a shared item in. */
    private static final String ITEM_SHARE =
            Character.toString(0xF0041) + Character.toString(0x100042);

    @Test
    void aCopyThatDiffersInWrappingIsNotSentAgain() {
        WynntilsEventListener.recordSentFingerprint("Steve", "anni at the usual place");
        String wrapped = "anni at the\n" + Character.toString(0xE001) + " usual place";
        assertTrue(WynntilsEventListener.wasSentRecently("steve", wrapped));
        assertFalse(WynntilsEventListener.wasSentRecently("Metrafish", wrapped));
    }

    @Test
    void twoSpoilersFromOneSenderAreTwoLines() {
        String first = SpoilerCodec.encodeSpoilers("||boss is at X||");
        WynntilsEventListener.recordSentFingerprint("Alex", first);
        assertTrue(WynntilsEventListener.wasSentRecently("Alex", first));
        assertFalse(
                WynntilsEventListener.wasSentRecently(
                        "Alex", SpoilerCodec.encodeSpoilers("||omw||")));
    }

    @Test
    void theLineAfterAnItemShareIsItsOwn() {
        WynntilsEventListener.recordSentFingerprint("Zuri", ITEM_SHARE);
        assertTrue(WynntilsEventListener.wasSentRecently("Zuri", ITEM_SHARE));
        assertFalse(WynntilsEventListener.wasSentRecently("Zuri", "anyone want this?"));
        assertFalse(WynntilsEventListener.wasSentRecently("Zuri", Character.toString(0xF0043)));
    }
}
