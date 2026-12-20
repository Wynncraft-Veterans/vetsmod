package org.wynnvets.chat.dispatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.wynnvets.util.Json;

/**
 * Pins who a {@code /v} goes to, given the staff feed ({@link
 * DispatchCoordinator#onlineStaffUsernames}): its online entries, as long as their names are ones a
 * {@code /msg} can be sent to.
 */
class DispatchCoordinatorTest {

    private static List<String> namesIn(String feed) {
        return DispatchCoordinator.onlineStaffUsernames(Json.GSON.fromJson(feed, JsonArray.class));
    }

    @Test
    void anEntryIsLeftOutOnlyWhenItSaysItIsOffline() {
        assertEquals(
                List.of("Online", "IsOnline", "Status", "Unsaid"),
                namesIn(
                        """
                        [
                          {"username": "Online", "online": true},
                          {"username": "Offline", "online": false},
                          {"username": "IsOnline", "isOnline": true},
                          {"username": "IsOffline", "isOnline": false},
                          {"username": "Status", "status": "online"},
                          {"username": "StatusOff", "status": "OFFLINE"},
                          {"username": "Unsaid"}
                        ]
                        """));
    }

    @Test
    void anEntryWhoseNameIsNoUsernameIsLeftOut() {
        assertEquals(
                List.of("Steve"),
                namesIn(
                        """
                        [
                          {"username": "Steve"},
                          {"username": "Zuri I quit, says"},
                          {"username": "a"},
                          {"username": ""},
                          {"username": null},
                          {"name": "Alex"},
                          "Alex"
                        ]
                        """));
    }

    @Test
    void aFeedOfAnyLengthReachesNoMoreThanTheLimit() {
        JsonArray feed = new JsonArray();
        for (int i = 0; i < DispatchCoordinator.MAX_RECIPIENTS + 5; i++) {
            JsonObject entry = new JsonObject();
            entry.addProperty("username", "Staff_" + i);
            feed.add(entry);
        }
        List<String> names = DispatchCoordinator.onlineStaffUsernames(feed);
        assertEquals(DispatchCoordinator.MAX_RECIPIENTS, names.size());
        assertEquals("Staff_0", names.getFirst());
    }
}
