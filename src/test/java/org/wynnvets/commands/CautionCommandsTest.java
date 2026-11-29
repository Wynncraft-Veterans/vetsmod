package org.wynnvets.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the line a staff commit gets when its outcome is unknown (its socket was lost, or no reply
 * came in time): it says to check before retrying, and for an eject to act by hand. Also pins the
 * guild command an eject sends, and when the name it would go to is put to the player first.
 */
class CautionCommandsTest {

    @Test
    void aCautionOrWarningWithAnUnknownOutcomeSaysToCheckBeforeRetrying() {
        assertEquals(
                "[warning] Outcome unknown (connection lost) - run /wv check Steve before retrying",
                CautionCommands.unknownOutcomeLine("warning", "Steve", "connection lost"));
        assertEquals(
                "[caution] Outcome unknown (no reply) - run /wv check Steve before retrying",
                CautionCommands.unknownOutcomeLine("caution", "Steve", "no reply"));
    }

    @Test
    void anEjectWithAnUnknownOutcomeSaysToActByHand() {
        assertEquals(
                "[eject] Outcome unknown (no reply) - run /wv check Steve; if it went through, kick"
                        + " or demote them yourself",
                CautionCommands.unknownOutcomeLine("eject", "Steve", "no reply"));
    }

    @Test
    void anEjectSendsTheGuildCommandTheServerSuggestsOrNone() {
        assertEquals("gu kick Steve", CautionCommands.ejectCommand("kick", "Steve"));
        assertEquals("gu rank Steve recruit", CautionCommands.ejectCommand("demote", "Steve"));
        assertNull(CautionCommands.ejectCommand("promote", "Steve"));
    }

    @Test
    void onlyAnotherNameIsPutToThePlayer() {
        assertFalse(NameMismatch.differs("steve", "Steve"), "case is the server's");
        assertTrue(NameMismatch.differs("Steve", "Alex"));
        assertTrue(NameMismatch.differs("OldName", "NewName"), "an old name");
        assertTrue(NameMismatch.differs("11111111-2222-3333-4444-555555555555", "Steve"));
    }
}
