package org.wynnvets.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests for {@link MojangApi#getUserUUID}: the name is URL-encoded into the path, so a name the
 * player mistyped with a space or a URL delimiter neither throws nor asks about a shorter name.
 */
class MojangApiTest {

    private static final String BASE = "https://api.mojang.com/users/profiles/minecraft/";

    @Test
    void spaceAndPipe_areEncodedInsteadOfThrowing() {
        assertEquals(BASE + "Steve+Alex", MojangApi.getUserUUID("Steve Alex").toString());
        assertEquals(BASE + "Steve%7C", MojangApi.getUserUUID("Steve|").toString());
    }

    @Test
    void hashAndQuestionMark_stayPartOfTheName() {
        assertEquals(BASE + "Steve%23Alex", MojangApi.getUserUUID("Steve#Alex").toString());
        assertEquals(BASE + "Steve%3FAlex", MojangApi.getUserUUID("Steve?Alex").toString());
    }
}
