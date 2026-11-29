package org.wynnvets.rendering.territory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.wynnvets.util.Json;

/**
 * Pins how {@link TerritoryLineManager#boundsIn} reads the territory API's answer: the corners in
 * order, and nothing for a territory the answer does not describe as expected.
 */
class TerritoryLineManagerTest {

    private static Map<String, int[]> boundsIn(String answer) {
        return TerritoryLineManager.boundsIn(Json.GSON.fromJson(answer, JsonObject.class));
    }

    @Test
    void theCornersComeLowestFirstWhicheverWayTheAnswerHasThem() {
        Map<String, int[]> bounds =
                boundsIn(
                        """
                        {
                          "Fort Hegea": {"location": {"start": [10, -20], "end": [-5, 40]}},
                          "Ragni": {"location": {"start": [0, 0], "end": [1, 1]}}
                        }
                        """);
        assertEquals(Set.of("hegea"), bounds.keySet(), "only the aliases' territories");
        assertArrayEquals(new int[] {-5, -20, 10, 40}, bounds.get("hegea"));
    }

    @Test
    void aTerritoryDescribedAnyOtherWayIsLeftOutAndTheOthersAreNot() {
        Map<String, int[]> bounds =
                boundsIn(
                        """
                        {
                          "Forest of Eyes": 5,
                          "Corkus Sea Cove": {"location": null},
                          "Royal Barracks": {"location": {"start": [1], "end": [2, 3]}},
                          "Contested District": {"location": {"start": ["a", 1], "end": [2, 3]}},
                          "Fort Hegea": {"location": {"start": [1, 2], "end": [3, 4]}}
                        }
                        """);
        assertEquals(Set.of("hegea"), bounds.keySet());
        assertEquals(Map.of(), boundsIn("{}"));
    }

    @Test
    void thereAreNoBoundsBeforeAFetch() {
        assertNull(TerritoryLineManager.getBounds("hegea"));
    }
}
