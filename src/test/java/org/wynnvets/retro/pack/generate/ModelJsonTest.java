package org.wynnvets.retro.pack.generate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link ModelJson}'s reading: what a model's file names and draws. The files it writes
 * are pinned by {@link GenerationStepsTest}.
 */
class ModelJsonTest {

    @Test
    void aModelsFileNamesItsSlotsAndItsParent() {
        ModelJson.Named named =
                ModelJson.read(
                        """
                        {
                          "parent": "minecraft:item/generated",
                          "textures": {
                            "a": "minecraft:item/a",
                            "b": "#a",
                            "c": {"sprite": "minecraft:item/c", "atlas": "minecraft:blocks"}
                          }
                        }
                        """
                                .getBytes(StandardCharsets.UTF_8));

        assertEquals("minecraft:item/generated", named.parent());
        assertEquals(
                Map.of("a", "minecraft:item/a", "b", "#a", "c", "minecraft:item/c"), named.slots());
    }

    @Test
    void aModelWithNeitherNamesNothing() {
        ModelJson.Named named = ModelJson.read("{}".getBytes(StandardCharsets.UTF_8));

        assertNull(named.parent());
        assertEquals(Map.of(), named.slots());
    }

    @Test
    void whatAModelDrawsFollowsItsReferencesAndLeavesItsParticleOut() {
        assertEquals(
                Set.of("minecraft:item/a"),
                ModelJson.drawn(
                        Map.of(
                                "a", "minecraft:item/a",
                                "b", "#a",
                                "particle", "minecraft:block/dirt")));
        assertEquals(
                Set.of("minecraft:block/dirt"),
                ModelJson.drawn(Map.of("a", "#particle", "particle", "minecraft:block/dirt")),
                "a slot that draws the particle's texture does draw it");
        assertEquals(Set.of(), ModelJson.drawn(Map.of("particle", "minecraft:block/dirt")));
    }

    @Test
    void aReferenceThatLeadsNowhereDrawsNothing() {
        assertEquals(Set.of(), ModelJson.drawn(Map.of("a", "#gone")));
        assertEquals(Set.of(), ModelJson.drawn(Map.of("a", "#b", "b", "#a")), "a loop ends");
    }
}
