package org.wynnvets.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

/**
 * Tests for the {@code /wv help} pages: which index rows each gate shows and in what order, how a
 * row's command, arguments and description are coloured, and the {@code Requires:} footer's
 * colour. Two pages are compared whole, sibling by sibling, since between them they hold every
 * kind of row; the other pages' wording is not pinned.
 *
 * <p>The build halves take their gates as parameters, so nothing here reaches
 * {@code GuildStateManager}, whose Wynntils models are not bootstrapped in a test.</p>
 */
class HelpCommandsTest {

    /** What each gated {@link HelpCommands.Access} must render the requirement in. PUBLIC is
     *  not here: an ungated page's footer stays WHITE. */
    private static final Map<HelpCommands.Access, ChatFormatting> ACCESS_COLOURS =
            new LinkedHashMap<>(
                    Map.of(
                            HelpCommands.Access.DENIED, ChatFormatting.RED,
                            HelpCommands.Access.GRANTED, ChatFormatting.GREEN,
                            HelpCommands.Access.CONFIRMED, ChatFormatting.AQUA));

    /** One expected sibling: its colour, whether it is bold, and its exact text. */
    private record Sibling(ChatFormatting colour, boolean bold, String text) {}

    private static Sibling sib(ChatFormatting colour, String text) {
        return new Sibling(colour, false, text);
    }

    private static Sibling boldSib(ChatFormatting colour, String text) {
        return new Sibling(colour, true, text);
    }

    private static void assertPage(MutableComponent page, Sibling... expected) {
        List<Component> actual = page.getSiblings();
        assertEquals(
                expected.length,
                actual.size(),
                "sibling count — a mismatch means appends were merged or split, which"
                        + " changes the tree even when the rendered text is unchanged");
        for (int i = 0; i < expected.length; i++) {
            Component sibling = actual.get(i);
            assertEquals(expected[i].text(), sibling.getString(), "sibling " + i + " text");
            assertEquals(
                    TextColor.fromLegacyFormat(expected[i].colour()).getValue(),
                    sibling.getStyle().getColor().getValue(),
                    "sibling " + i + " colour");
            assertEquals(expected[i].bold(), sibling.getStyle().isBold(), "sibling " + i + " bold");
        }
    }

    /**
     * The command names on an index page, in order.
     *
     * <p>A row with arguments is two siblings — a YELLOW command and the GOLD
     * argument run that follows it — so the two are rejoined here. The whole
     * advertised form is what {@link #expectedRows} states; splitting the colour
     * must not split the row. A GOLD sibling that does not directly follow a YELLOW one
     * is a heading, not an argument run, and is skipped.</p>
     */
    private static List<String> rowsOf(MutableComponent page) {
        List<String> rows = new ArrayList<>();
        boolean afterHead = false;
        for (Component sibling : page.getSiblings()) {
            int colour = sibling.getStyle().getColor().getValue();
            if (colour == TextColor.YELLOW.getValue()) {
                rows.add(sibling.getString());
                afterHead = true;
            } else if (afterHead
                    && colour == TextColor.GOLD.getValue()
                    && !sibling.getStyle().isBold()) {
                rows.set(rows.size() - 1, rows.getLast() + sibling.getString());
                afterHead = false;
            } else {
                afterHead = false;
            }
        }
        return rows;
    }

    /**
     * The rows bare {@code /wv help} should advertise, restated independently of
     * the production order so that regrouping the table by gate fails here.
     */
    private static List<String> expectedRows(
            boolean unlocked,
            boolean staff,
            boolean staffOfAnyGuild,
            boolean featuresEnabled,
            boolean confirmedStaff) {
        List<String> rows = new ArrayList<>();
        rows.add("/wv help");
        rows.add("/wv anni");
        rows.add("/wv config [<key> [<value>]]");
        rows.add("/wv motd");
        rows.add("/wv retro [on|off|parts|only]");
        if (unlocked) {
            rows.add("/wv list");
            rows.add("/wv list <xp|graids>");
        }
        if (staff) {
            rows.add("/wv list world");
        }
        if (unlocked) {
            rows.add("/wv staff");
        }
        if (staffOfAnyGuild) {
            rows.add("/wv distribute <name|@selector> <type> <count>");
        }
        if (featuresEnabled) {
            rows.add("/wv return");
            rows.add("/wv line <church|scrap|bat|hegea|lighthouse>");
        }
        if (confirmedStaff) {
            rows.add("/wv check <player>");
            rows.add("/wv laurels <update|return>");
        }
        rows.add("/wv debug");
        return rows;
    }

    private static String describe(int mask) {
        return "anniTools="
                + ((mask & 1) != 0)
                + " unlocked="
                + ((mask & 2) != 0)
                + " staff="
                + ((mask & 4) != 0)
                + " staffOfAnyGuild="
                + ((mask & 8) != 0)
                + " featuresEnabled="
                + ((mask & 16) != 0)
                + " confirmedStaff="
                + ((mask & 32) != 0);
    }

    /** {@code buildHelp} with bit {@code 1 << i} of {@code mask} as its {@code i}th gate. */
    private static MutableComponent helpFor(int mask) {
        return HelpCommands.buildHelp(
                (mask & 1) != 0,
                (mask & 2) != 0,
                (mask & 4) != 0,
                (mask & 8) != 0,
                (mask & 16) != 0,
                (mask & 32) != 0);
    }

    // ----- help(): the index page and its six gates -----

    /** Every gate false — only the six unconditional rows survive. */
    @Test
    void helpPage_withNoGate_pinsItsSixteenSiblings() {
        assertPage(
                HelpCommands.buildHelp(false, false, false, false, false, false),
                boldSib(ChatFormatting.GOLD, "Commands\n"),
                sib(
                        ChatFormatting.GRAY,
                        "Use /wv help <command> for details on a specific command.\n\n"),
                sib(ChatFormatting.YELLOW, "/wv help"),
                sib(ChatFormatting.GRAY, " - Show this help message\n"),
                sib(ChatFormatting.YELLOW, "/wv anni"),
                sib(ChatFormatting.GRAY, " - Show anni timer\n"),
                sib(ChatFormatting.YELLOW, "/wv config "),
                sib(ChatFormatting.GOLD, "[<key> [<value>]]"),
                sib(ChatFormatting.GRAY, " - View or change mod settings\n"),
                sib(ChatFormatting.YELLOW, "/wv motd"),
                sib(ChatFormatting.GRAY, " - Show the message of the day\n"),
                sib(ChatFormatting.YELLOW, "/wv retro "),
                sib(ChatFormatting.GOLD, "[on|off|parts|only]"),
                sib(ChatFormatting.GRAY, " - Show Wynncraft in 2013 Minecraft art\n"),
                sib(ChatFormatting.YELLOW, "/wv debug"),
                sib(ChatFormatting.GRAY, " - Diagnostics & debug tools"));
    }

    /**
     * All sixty-four gate combinations, each against its exact ordered row set.
     * Row order is gate-interleaved — five unconditional rows, then the gated
     * ones, then {@code /wv debug}; {@code /wv list world} sits between the
     * unlocked list rows and {@code /wv staff} — so grouping a table by gate
     * would reorder the page and fail here rather than in review. {@code anniTools} changes only a
     * row's text, which {@link #anniRowPointsAtTheAnniPageOnlyWithAnniTools} pins.
     */
    @Test
    void gateMatrix_allSixtyFourCombinationsProduceTheirExactRowSet() {
        for (int mask = 0; mask < 64; mask++) {
            assertEquals(
                    expectedRows(
                            (mask & 2) != 0,
                            (mask & 4) != 0,
                            (mask & 8) != 0,
                            (mask & 16) != 0,
                            (mask & 32) != 0),
                    rowsOf(helpFor(mask)),
                    describe(mask));
        }
    }

    /** The {@code /wv anni} row's description, the sibling after its head. */
    private static String anniRowText(MutableComponent page) {
        List<Component> siblings = page.getSiblings();
        for (int i = 0; i < siblings.size() - 1; i++) {
            if (siblings.get(i).getString().equals("/wv anni")) {
                return siblings.get(i + 1).getString();
            }
        }
        throw new AssertionError("no /wv anni row");
    }

    /**
     * A vet or an authenticated player is pointed at the modes and RSVP; an
     * unauthenticated non-member keeps the plain timer row, whatever the other
     * gates say.
     */
    @Test
    void anniRowPointsAtTheAnniPageOnlyWithAnniTools() {
        for (int mask = 0; mask < 64; mask++) {
            assertEquals(
                    (mask & 1) != 0
                            ? " - Show anni timer; /wv help anni for modes & RSVP\n"
                            : " - Show anni timer\n",
                    anniRowText(helpFor(mask)),
                    describe(mask));
        }
    }

    // ----- two detail pages -----

    /**
     * The {@code /wv list} <em>detail</em> page, whose heading is {@code "/wv list\n"}.
     * It is a different page from the {@code "/wv list"} row on the index. The
     * rankings row ends on a DARK_GRAY clarification.
     */
    @Test
    void helpListPage_pinsItsEightSiblings() {
        assertPage(
                HelpCommands.buildHelpList(HelpCommands.Access.CONFIRMED),
                sib(ChatFormatting.YELLOW, "/wv list\n"),
                sib(
                        ChatFormatting.GRAY,
                        "Show online Returners members and some basic info about them.\n"),
                sib(ChatFormatting.YELLOW, "/wv list "),
                sib(ChatFormatting.GOLD, "<xp|graids>\n"),
                sib(
                        ChatFormatting.GRAY,
                        "Rank the guild's members by all-time guild XP or guild raids, like /gu"
                                + " list.\n"),
                sib(
                        ChatFormatting.DARK_GRAY,
                        "XP counts every stint in the guild, so it can be higher than /gu"
                                + " list's.\n"),
                sib(ChatFormatting.GRAY, "Requires: "),
                sib(ChatFormatting.AQUA, "Veteran (Returners, waitlist, or honourary)"));
    }

    /** The rsvp row is there only for an authenticated session, the gate its command checks. */
    @Test
    void helpAnniPage_offersRsvpOnlyWhenAuthenticated() {
        List<String> open = List.of("/wv anni\n", "/wv anni <silent|passive|aggressive>\n");
        assertEquals(open, rowsOf(HelpCommands.buildHelpAnni(false)));

        List<String> withRsvp = new ArrayList<>(open);
        withRsvp.add("/wv anni rsvp <hard|soft|revoke>\n");
        assertEquals(withRsvp, rowsOf(HelpCommands.buildHelpAnni(true)));
    }

    // ----- the Requires: footer -----

    /** The requirement run: the last sibling of every page that carries a footer. */
    private static void assertRequirement(
            MutableComponent page, ChatFormatting colour, String label, String context) {
        Component requirement = page.getSiblings().getLast();
        assertEquals(label, requirement.getString(), context + " label");
        assertEquals(
                TextColor.fromLegacyFormat(colour).getValue(),
                requirement.getStyle().getColor().getValue(),
                context + " colour");
    }

    /**
     * The footer answers <em>can I run this?</em>, so its colour tracks the viewer
     * and not the command.
     *
     * <p>The label says which permission is wanted; the colour says whether the
     * reader has it, and on what authority: RED denied, GREEN granted by the local
     * signal, AQUA confirmed by the server.</p>
     */
    @Test
    void requiresFooter_coloursEachAccessStateOnEveryGatedPage() {
        for (HelpCommands.Access access : ACCESS_COLOURS.keySet()) {
            ChatFormatting expected = ACCESS_COLOURS.get(access);
            String context = access + " ";
            assertRequirement(
                    HelpCommands.buildHelpCheck(access), expected, "Staff", context + "check");
            assertRequirement(
                    HelpCommands.buildHelpLaurels(access), expected, "Staff", context + "laurels");
            assertRequirement(
                    HelpCommands.buildHelpReturn(access),
                    expected,
                    "Returners guild member",
                    context + "return");
            assertRequirement(
                    HelpCommands.buildHelpStaff(access), expected, "Unlocked", context + "staff");
            assertRequirement(
                    HelpCommands.buildHelpList(access),
                    expected,
                    "Veteran (Returners, waitlist, or honourary)",
                    context + "list");
            assertRequirement(
                    HelpCommands.buildHelpLine(access),
                    expected,
                    "Returners guild member",
                    context + "line");
        }
        assertRequirement(
                HelpCommands.buildHelpMotd(), ChatFormatting.WHITE, "None (public)", "motd");
    }

    /**
     * {@code access(met, confirmed)} is the whole of the resolution, and the pair
     * it is least obvious about is {@code (false, true)}: a server that has
     * granted the permission outranks a local cache that has not caught up, so
     * that pair is CONFIRMED and not DENIED.
     */
    @Test
    void access_resolvesAllFourSignalPairs() {
        assertEquals(HelpCommands.Access.DENIED, HelpCommands.access(false, false));
        assertEquals(HelpCommands.Access.GRANTED, HelpCommands.access(true, false));
        assertEquals(HelpCommands.Access.CONFIRMED, HelpCommands.access(true, true));
        assertEquals(
                HelpCommands.Access.CONFIRMED,
                HelpCommands.access(false, true),
                "a server-confirmed permission outranks a stale local signal");
    }
}
