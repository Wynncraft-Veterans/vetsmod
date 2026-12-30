package org.wynnvets.subsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link SubsystemNotice}: what its line blames, what it lists, and where it points, and
 * the address test that stands in for Wynntils'.
 */
class SubsystemNoticeTest {

    private static String line(boolean coreOn, Subsystem.Failure... failures) {
        return SubsystemNotice.line(List.of(failures), coreOn, "5.0.0-beta.8").getString();
    }

    @Test
    void itNamesWynntilsAndEveryPartThatIsOff() {
        String line =
                line(
                        true,
                        new Subsystem.Failure(Subsystem.LEGACY_TOOLTIPS, true, true),
                        new Subsystem.Failure(Subsystem.NAMETAGS, true, true));

        assertTrue(line.contains("Wynntils 5.0.0-beta.8 changed"), line);
        assertTrue(
                line.contains(
                        "off: "
                                + Subsystem.LEGACY_TOOLTIPS.displayName()
                                + ", "
                                + Subsystem.NAMETAGS.displayName()),
                line);
        assertTrue(line.endsWith("https://modrinth.com/mod/vetsmod/versions"), line);
    }

    @Test
    void itDoesNotCallAPartThatStillWorksOff() {
        Subsystem.Failure damaged = new Subsystem.Failure(Subsystem.CHAT, true, false);

        String line = line(true, damaged);
        assertFalse(line.contains("off: "), line);
        assertTrue(line.contains("only in part: " + Subsystem.CHAT.displayName()), line);

        line = line(true, damaged, new Subsystem.Failure(Subsystem.SUDOKU, true, true));
        assertTrue(line.contains("off: " + Subsystem.SUDOKU.displayName()), line);
        assertTrue(line.contains("only in part: " + Subsystem.CHAT.displayName()), line);
    }

    @Test
    void itDoesNotBlameWynntilsForAFaultOfVetsmods() {
        String line =
                line(
                        true,
                        new Subsystem.Failure(Subsystem.LAURELS, true, true),
                        new Subsystem.Failure(Subsystem.SUDOKU, false, true));

        assertFalse(line.contains("Wynntils"), line);
        assertTrue(line.contains(Subsystem.SUDOKU.displayName()), line);
    }

    @Test
    void withCoreOffItSaysThatVetsmodHasStopped() {
        String line =
                line(
                        false,
                        new Subsystem.Failure(Subsystem.NAMETAGS, true, true),
                        new Subsystem.Failure(Subsystem.CORE, true, true));

        assertTrue(line.contains("so everything is off, the bridge included"), line);
        assertEquals(-1, line.indexOf(Subsystem.NAMETAGS.displayName()), line);
    }

    @Test
    void itKnowsWynncraftByItsAddress() {
        for (String address :
                List.of("play.wynncraft.com", "WYNNCRAFT.com:25565", "eu.wynncraft.net"))
            assertTrue(SubsystemNotice.isWynncraft(address), address);
        for (String address : List.of("localhost", "notwynncraft.com", "wynncraft.com.example.org"))
            assertFalse(SubsystemNotice.isWynncraft(address), address);
    }
}
