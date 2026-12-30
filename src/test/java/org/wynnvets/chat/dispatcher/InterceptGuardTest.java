package org.wynnvets.chat.dispatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Tests for which commands {@link InterceptGuard} stops while the bridge is broken: a word that
 * merely starts like one of vetsmod's must reach the server, and every command that
 * {@link GuildChatDispatcher#intercept} takes must be known, or what a player meant for staff would
 * go out. The second reads the dispatcher's source.
 */
class InterceptGuardTest {

    /** The commands the dispatcher takes that Wynncraft has too. */
    private static final Set<String> SHARED = Set.of("g", "gu", "guild");

    @Test
    void theWordEndsAtTheFirstSpaceAndIgnoresCase() {
        assertEquals("v", InterceptGuard.word("v meet at the bank"));
        assertEquals("v", InterceptGuard.word("V hello"));
        assertEquals("caution-go", InterceptGuard.word("Caution-Go Steve"));
        assertEquals("wg", InterceptGuard.word("wg"));
        assertEquals("vote", InterceptGuard.word("vote yes"));
    }

    @Test
    void everyCommandTheDispatcherTakesIsKnown() throws IOException {
        String source =
                Files.readString(
                        Path.of(
                                "src/client/java/org/wynnvets/chat/dispatcher/GuildChatDispatcher.java"));
        Set<String> taken =
                Pattern.compile("(?:argsAfter\\(command, |regionMatches\\(true, 0, )\"([a-z-]+)")
                        .matcher(source)
                        .results()
                        .map(match -> match.group(1))
                        .collect(Collectors.toCollection(TreeSet::new));
        // Fabric's /wv tree has it too, and it holds nothing private.
        assertTrue(taken.remove("wv"));

        Set<String> known = new TreeSet<>(InterceptGuard.OWN);
        known.addAll(SHARED);
        assertEquals(known, taken);
    }
}
