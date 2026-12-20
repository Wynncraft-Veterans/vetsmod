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
 *
 * <p>NOTE: neither method touches a Minecraft or Wynntils API, and loading
 * {@link WynntilsEventListener} needs no running client; see {@link RankChangeListenerTest} for
 * what to do if that stops being true.</p>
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
        WynntilsEventListener.recordSentFingerprint("SpoilerSteve", first);
        assertTrue(WynntilsEventListener.wasSentRecently("SpoilerSteve", first));
        assertFalse(
                WynntilsEventListener.wasSentRecently(
                        "SpoilerSteve", SpoilerCodec.encodeSpoilers("||omw||")));
    }

    @Test
    void theLineAfterAnItemShareIsItsOwn() {
        WynntilsEventListener.recordSentFingerprint("ItemSteve", ITEM_SHARE);
        assertTrue(WynntilsEventListener.wasSentRecently("ItemSteve", ITEM_SHARE));
        assertFalse(WynntilsEventListener.wasSentRecently("ItemSteve", "anyone want this?"));
        assertFalse(
                WynntilsEventListener.wasSentRecently("ItemSteve", Character.toString(0xF0043)));
    }
}
