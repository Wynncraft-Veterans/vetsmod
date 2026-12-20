package org.wynnvets.guild;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link StaffRankChecker}'s three response predicates — the pure half of the
 * {@code /gu rank} handshake.
 *
 * <p>All three are fragment tests, not a parse: three fragments for the unauthorized reply,
 * two for the authorized one, one for the not-in-a-guild one. The first must start the
 * lower-cased line, and the others may be anywhere in it. What is pinned is that the real server
 * lines match, that each fragment is needed, that a reply quoted after a name does not match, and
 * that no two predicates fire on one real line.</p>
 *
 * <p>All three fold case with {@link Locale#ROOT}. With the JVM's default locale, a Turkish or
 * Azeri default turns the server's real "Invalid" into "ınvalid", so a staff player would
 * never be recognised; the locale section at the bottom pins that.</p>
 *
 * <p>NOTE: only the predicates are exercised. {@code processMessage},
 * {@code reset} and {@code loadPersistedState} all reach {@code VetsConfig},
 * and {@code refreshStaffStatusIfNeeded} queues through Wynntils
 * {@code Handlers.Command}.</p>
 */
class StaffRankCheckerTest {

    /** What Wynncraft sends a non-staff player who runs {@code /gu rank}. */
    private static final String UNAUTHORIZED =
            "You must be a Captain or higher to use this command!";

    /** What it sends a staff player: the argument-usage hint, because
     *  {@code /gu rank} with no arguments is incomplete rather than forbidden. */
    private static final String AUTHORIZED = "Invalid arguments, try: /gu rank [name] [rank]";

    /** What it sends a player in no guild (captured in game, aqua). */
    private static final String NOT_IN_GUILD = "You must be in a guild to use this.";

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    private static final Locale ORIGINAL_DEFAULT = Locale.getDefault();

    @AfterEach
    void restoreDefaultLocale() {
        Locale.setDefault(ORIGINAL_DEFAULT);
    }

    // ----- isStaffRankUnauthorizedResponse -----

    @Test
    void unauthorized_matchesTheRealServerLine() {
        assertTrue(StaffRankChecker.isStaffRankUnauthorizedResponse(UNAUTHORIZED));
    }

    @Test
    void unauthorized_requiresAllThreeFragments() {
        assertFalse(
                StaffRankChecker.isStaffRankUnauthorizedResponse(
                        "You must be a Chief or higher to use this command!"),
                "the rank word is load-bearing");
        assertFalse(
                StaffRankChecker.isStaffRankUnauthorizedResponse("You must be a Captain!"),
                "without the trailing clause it is not the /gu rank refusal");
        assertFalse(
                StaffRankChecker.isStaffRankUnauthorizedResponse(
                        "Captain Holidaze asked you to use this command"),
                "without the opening clause either");
    }

    // ----- isStaffRankAuthorizedResponse -----

    @Test
    void authorized_matchesTheRealServerLine() {
        assertTrue(StaffRankChecker.isStaffRankAuthorizedResponse(AUTHORIZED));
    }

    @Test
    void authorized_requiresBothFragments() {
        assertFalse(
                StaffRankChecker.isStaffRankAuthorizedResponse("Invalid arguments, try: /gu list"),
                "the usage hint must name the rank arguments");
        assertFalse(
                StaffRankChecker.isStaffRankAuthorizedResponse("/gu rank [name] [rank]"),
                "the bare usage line without the error prefix is not a response");
    }

    // ----- isNotInGuildResponse -----

    @Test
    void notInGuild_matchesTheCapturedLine() {
        assertTrue(StaffRankChecker.isNotInGuildResponse(NOT_IN_GUILD));
    }

    @Test
    void notInGuild_rejectsTheOtherTwoRepliesAndNoise() {
        assertFalse(StaffRankChecker.isNotInGuildResponse(UNAUTHORIZED));
        assertFalse(StaffRankChecker.isNotInGuildResponse(AUTHORIZED));
        assertFalse(StaffRankChecker.isNotInGuildResponse("You must be a member to use this."));
    }

    // ----- isStaffRankReply -----

    @Test
    void staffRankReply_coversAllThreeRepliesAndNothingElse() {
        assertTrue(StaffRankChecker.isStaffRankReply(UNAUTHORIZED));
        assertTrue(StaffRankChecker.isStaffRankReply(AUTHORIZED));
        assertTrue(StaffRankChecker.isStaffRankReply(NOT_IN_GUILD));
        assertFalse(StaffRankChecker.isStaffRankReply("Guild Since: 2020-01-01"));
        assertFalse(StaffRankChecker.isStaffRankReply(null));
        assertFalse(StaffRankChecker.isStaffRankReply(""));
    }

    @Test
    void staffRankReply_rejectsAReplyQuotedAfterAName() {
        assertFalse(StaffRankChecker.isStaffRankReply("Metrafish: " + UNAUTHORIZED));
        assertFalse(StaffRankChecker.isStaffRankReply("Metrafish: " + AUTHORIZED));
        assertFalse(StaffRankChecker.isStaffRankReply("Metrafish: " + NOT_IN_GUILD));
    }

    // ----- The three are disjoint on real input -----

    @Test
    void noTwoPredicatesFireOnOneRealLine() {
        // processMessage checks unauthorized first and treats authorized as an
        // else-branch, so an overlap would silently resolve to "not staff".
        assertFalse(StaffRankChecker.isStaffRankAuthorizedResponse(UNAUTHORIZED));
        assertFalse(StaffRankChecker.isStaffRankUnauthorizedResponse(AUTHORIZED));
        assertFalse(StaffRankChecker.isStaffRankUnauthorizedResponse(NOT_IN_GUILD));
        assertFalse(StaffRankChecker.isStaffRankAuthorizedResponse(NOT_IN_GUILD));
    }

    // ----- Default-locale case folding -----

    @Test
    void authorized_survivesATurkishDefaultLocaleOnTheRealServerLine() {
        // "Invalid" starts with an uppercase I, which a Turkish default folds to
        // the dotless U+0131. Folding with the default locale would leave the
        // line without "invalid arguments, try:", so a staff player would never
        // be recognised as staff. Locale.ROOT keeps the I an i.
        Locale.setDefault(TURKISH);
        assertTrue(StaffRankChecker.isStaffRankAuthorizedResponse(AUTHORIZED));
    }
}
