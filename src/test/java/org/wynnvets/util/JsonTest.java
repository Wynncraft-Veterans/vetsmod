package org.wynnvets.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Json}'s field accessors: {@code optString}, its two conveniences
 * {@code stringOrNull} and {@code stringOrEmpty}, and {@code optInt}; and its strict boolean
 * tests, {@code isTrue} and {@code isFalse}, which answer only for a JSON boolean.
 *
 * <p>Each accessor answers its fallback for a missing key, a JSON null, a wrong-typed value (an
 * object or a two-element array) and a {@code null} receiver. A primitive of another type is not
 * a wrong type to Gson, so it is read. {@link Json}'s Javadoc lists the rest of Gson's leniencies,
 * which are Gson's behaviour and not pinned.</p>
 *
 * <p>A wrong type and a {@code null} receiver also log a warning. That is not asserted: there is
 * no log-capture library on the test classpath, and a seam for it would be a structural change
 * made for a test.</p>
 */
class JsonTest {

    private static JsonObject withValue(JsonElement value) {
        JsonObject obj = new JsonObject();
        obj.add("k", value);
        return obj;
    }

    private static JsonObject withString(String value) {
        JsonObject obj = new JsonObject();
        obj.addProperty("k", value);
        return obj;
    }

    private static JsonObject withNumber(Number value) {
        JsonObject obj = new JsonObject();
        obj.addProperty("k", value);
        return obj;
    }

    /** Two elements, because Gson reads an array of one as its element. */
    private static JsonArray twoElements() {
        JsonArray a = new JsonArray();
        a.add("a");
        a.add("b");
        return a;
    }

    // ----- optString: present values -----

    @Test
    void optString_coercesPrimitivesRatherThanRejectingThem() {
        // getAsString on a number or a boolean returns its text, so a payload
        // that types a field wrongly-but-primitively is accepted silently — no
        // fallback and no warn, because to Gson it is not wrongly typed.
        JsonObject number = new JsonObject();
        number.addProperty("k", 42);
        assertEquals("42", Json.optString(number, "k", "fb"));

        JsonObject bool = new JsonObject();
        bool.addProperty("k", true);
        assertEquals("true", Json.optString(bool, "k", "fb"));
    }

    // ----- The two conveniences -----

    @Test
    void theThreeStringEntryPointsDifferOnlyOnWhatTheMissAnswers() {
        // The conveniences are optString with a fixed fallback and nothing more, so
        // the three are pinned side by side: each reads a present value the same
        // way, and each miss gives that entry point's own fallback.
        JsonObject present = withString("value");
        assertEquals("value", Json.optString(present, "k", "fb"));
        assertEquals("value", Json.stringOrNull(present, "k"));
        assertEquals("value", Json.stringOrEmpty(present, "k"));

        // Present-but-empty is a value at all three, not a miss.
        JsonObject empty = withString("");
        assertEquals("", Json.optString(empty, "k", "fb"));
        assertEquals("", Json.stringOrNull(empty, "k"));
        assertEquals("", Json.stringOrEmpty(empty, "k"));

        // A miss, a JSON null, a wrong type and a null receiver each give that entry
        // point's own fallback.
        for (JsonObject miss :
                new JsonObject[] {
                    new JsonObject(),
                    withValue(JsonNull.INSTANCE),
                    withValue(new JsonObject()),
                    withValue(twoElements()),
                    null
                }) {
            assertEquals("fb", Json.optString(miss, "k", "fb"));
            assertNull(Json.stringOrNull(miss, "k"));
            assertEquals("", Json.stringOrEmpty(miss, "k"));
        }
    }

    // ----- optInt -----

    @Test
    void optInt_fallsBackOnAMissAWrongTypeAndANullReceiver() {
        assertEquals(-1, Json.optInt(new JsonObject(), "k", -1), "missing");
        assertEquals(-1, Json.optInt(withValue(JsonNull.INSTANCE), "k", -1), "json null");
        assertEquals(-1, Json.optInt(withValue(new JsonObject()), "k", -1), "object");
        assertEquals(-1, Json.optInt(withValue(twoElements()), "k", -1), "2-array");
        assertEquals(-1, Json.optInt(withString("not a number"), "k", -1), "not a number");
        assertEquals(-1, Json.optInt(null, "k", -1), "null receiver");
    }

    @Test
    void optInt_readsANumberOrANumericString() {
        assertEquals(42, Json.optInt(withNumber(42), "k", -1));
        assertEquals(42, Json.optInt(withString("42"), "k", -1));
    }

    // ----- isTrue and isFalse -----

    @Test
    void isTrueAndIsFalse_answerOnlyForTheirOwnJsonBoolean() {
        JsonObject yes = new JsonObject();
        yes.addProperty("k", true);
        JsonObject no = new JsonObject();
        no.addProperty("k", false);

        assertTrue(Json.isTrue(yes, "k"));
        assertFalse(Json.isFalse(yes, "k"));
        assertTrue(Json.isFalse(no, "k"));
        assertFalse(Json.isTrue(no, "k"));
    }

    @Test
    void isTrueAndIsFalse_neverCoerceAndAnswerFalseForAnythingElse() {
        JsonObject[] others = {
            new JsonObject(),
            withValue(JsonNull.INSTANCE),
            withString("true"),
            withString("false"),
            withNumber(1),
            withNumber(0),
            withValue(new JsonObject()),
            null
        };
        for (JsonObject other : others) {
            assertFalse(Json.isTrue(other, "k"), String.valueOf(other));
            assertFalse(Json.isFalse(other, "k"), String.valueOf(other));
        }
    }
}
