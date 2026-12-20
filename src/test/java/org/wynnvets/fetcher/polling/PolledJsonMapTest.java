package org.wynnvets.fetcher.polling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.wynnvets.api.VetsApi;

/**
 * Normalizer symmetry, the cold-cache contract and the snapshot rules of {@link PolledJsonMap}.
 *
 * <p>One field decides how keys are spelled on <em>both</em> sides of the map, and the two
 * instances disagree about what that field should be: {@link PolledJsonMap#WYNN_ALIASES} folds
 * case, {@link PolledJsonMap#GUILD_ROSTER} does not. Get that asymmetric and stale-named players
 * stop resolving in {@code /wv list} with no failed fetch and no log line to point at it.</p>
 *
 * <p>Only {@link PolledJsonMap#parse(String)} and the reads are exercised, not the request. The
 * two instances under test are the real production constants, reset to empty after each case.</p>
 */
class PolledJsonMapTest {

    @AfterEach
    void resetBothMaps() {
        PolledJsonMap.GUILD_ROSTER.parse("{}");
        PolledJsonMap.WYNN_ALIASES.parse("{}");
    }

    @Test
    void aliasKeysAreFoldedOnBothSides() {
        PolledJsonMap.WYNN_ALIASES.parse("{\"OldSteve\": \"uuid-1\", \"ALEX\": \"uuid-2\"}");

        // Ingest folded the key, so every spelling of it has to resolve.
        assertEquals("uuid-1", PolledJsonMap.WYNN_ALIASES.get("OldSteve"));
        assertEquals("uuid-1", PolledJsonMap.WYNN_ALIASES.get("oldsteve"));
        assertEquals("uuid-1", PolledJsonMap.WYNN_ALIASES.get("OLDSTEVE"));
        assertEquals("uuid-2", PolledJsonMap.WYNN_ALIASES.get("alex"), "keys stay apart");
    }

    @Test
    void rosterKeysAreNotFolded() {
        PolledJsonMap.GUILD_ROSTER.parse("{\"A1B2-C3D4\": \"Metrafish\"}");

        // The keys stay as the server spells them; OnlineMemberService.overlayRoster puts each
        // into UUID.toString()'s form itself.
        assertEquals(Map.of("A1B2-C3D4", "Metrafish"), PolledJsonMap.GUILD_ROSTER.snapshot());
        assertEquals("Metrafish", PolledJsonMap.GUILD_ROSTER.get("A1B2-C3D4"));
        assertNull(PolledJsonMap.GUILD_ROSTER.get("a1b2-c3d4"));
    }

    @Test
    void aColdInstanceIsAnEmptyMapAndANullGet() {
        // merge() has no cold-start branch and depends on both halves of this. The two
        // production constants cannot be returned to their cold state once any case has run,
        // hence a fresh instance rather than an assertion on GUILD_ROSTER.
        PolledJsonMap cold =
                new PolledJsonMap(
                        VetsApi.ROSTER,
                        UnaryOperator.identity(),
                        "VetsMod-Test-ColdInstance",
                        "cold instance",
                        "items",
                        5,
                        5);

        assertTrue(cold.snapshot().isEmpty(), "a never-parsed map should be empty, not null");
        assertNull(cold.get("anything"));
    }

    @Test
    void anEmptyPayloadPublishesAnEmptyMap() {
        PolledJsonMap.GUILD_ROSTER.parse("{\"uuid-1\": \"Metrafish\"}");
        PolledJsonMap.GUILD_ROSTER.parse("{}");

        // An emptied roster must replace the old one rather than be treated as a failed
        // fetch; the server sends {} when it knows of no members.
        assertTrue(PolledJsonMap.GUILD_ROSTER.snapshot().isEmpty());
        assertNull(PolledJsonMap.GUILD_ROSTER.get("uuid-1"));
    }

    @Test
    void snapshotHandsBackOneStableReference() {
        PolledJsonMap.GUILD_ROSTER.parse("{\"uuid-1\": \"Metrafish\"}");
        Map<String, String> first = PolledJsonMap.GUILD_ROSTER.snapshot();
        assertSame(
                first,
                PolledJsonMap.GUILD_ROSTER.snapshot(),
                "two reads between polls must hand back the same map");

        // A caller holding a snapshot must not see the next poll land mid-iteration.
        PolledJsonMap.GUILD_ROSTER.parse("{\"uuid-2\": \"Holidaze\"}");
        assertEquals(
                Map.of("uuid-1", "Metrafish"),
                first,
                "a held snapshot was mutated by the next poll");
        assertEquals(Map.of("uuid-2", "Holidaze"), PolledJsonMap.GUILD_ROSTER.snapshot());
    }

    @Test
    void anUnparseableBodyLeavesThePreviousSnapshotInPlace() {
        PolledJsonMap.GUILD_ROSTER.parse("{\"uuid-1\": \"Metrafish\"}");
        PolledJsonMap.GUILD_ROSTER.parse("not json at all");
        assertEquals(Map.of("uuid-1", "Metrafish"), PolledJsonMap.GUILD_ROSTER.snapshot());
    }

    @Test
    void nonPrimitiveAndEmptyValuesAreDropped() {
        PolledJsonMap.GUILD_ROSTER.parse(
                "{\"uuid-1\": \"Metrafish\", \"uuid-2\": \"\", \"uuid-3\": {\"nested\": 1},"
                        + " \"uuid-4\": [1, 2]}");
        assertEquals(Map.of("uuid-1", "Metrafish"), PolledJsonMap.GUILD_ROSTER.snapshot());
    }
}
