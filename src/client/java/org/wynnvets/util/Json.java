package org.wynnvets.util;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.wynnvets.logging.VetsLogger;

/**
 * The mod's shared {@link Gson}, and tolerant reads of one field from an already parsed
 * {@link JsonObject}. A class that needs a configured {@code Gson} (pretty-printing, explicit
 * nulls) builds its own.
 *
 * <p>{@link #optString}, {@link #stringOrNull}, {@link #stringOrEmpty} and {@link #optInt} share
 * one policy. A missing key or a JSON null is normal and gives the fallback silently. A value of
 * the wrong type, or a {@code null} object, gives the fallback and logs a warning, so one bad
 * field neither throws away the rest of its payload nor goes unnoticed. Every occurrence warns;
 * nothing throttles it.</p>
 *
 * <p>Gson converts more than it rejects. These are read as values, with no fallback and no
 * warning:</p>
 *
 * <ul>
 *   <li>a one-element array, as its element: {@code ["x"]} gives {@code "x"} (a longer array is
 *       the wrong type);</li>
 *   <li>a number or boolean read as a string: {@code 42} gives {@code "42"};</li>
 *   <li>for an int, an integer string ({@code "42"}), a decimal, truncated toward zero
 *       ({@code -3.9} gives {@code -3}), and an out-of-range number, narrowed
 *       ({@code 4294967298} gives {@code 2}).</li>
 * </ul>
 *
 * <p>{@link #isTrue} and {@link #isFalse} are strict instead: they never convert and never
 * warn.</p>
 */
public final class Json {

    /**
     * A plain {@code new Gson()}: it escapes HTML and leaves out nulls when it writes. Thread-safe.
     * Outgoing WebSocket frames use {@code WsClient}'s own serialiser instead, which keeps nulls.
     */
    public static final Gson GSON = new Gson();

    private Json() {}

    /**
     * {@code key} as a string, or {@code fallback}; see the class Javadoc for when it falls back.
     *
     * @param obj      the object to read; {@code null} falls back and warns
     * @param key      the field name
     * @param fallback the value to return instead; may be {@code null}
     */
    public static String optString(JsonObject obj, String key, String fallback) {
        if (obj == null) {
            VetsLogger.warn("Json.optString: null object reading '{}'; using the fallback", key);
            return fallback;
        }
        if (!obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        try {
            return obj.get(key).getAsString();
        } catch (RuntimeException e) {
            VetsLogger.warn(
                    "Json.optString: '{}' is not a string ({}); using the fallback",
                    key,
                    e.getClass().getSimpleName());
            return fallback;
        }
    }

    /** {@link #optString} with {@code null} as the fallback. */
    public static String stringOrNull(JsonObject obj, String key) {
        return optString(obj, key, null);
    }

    /**
     * {@link #optString} with {@code ""} as the fallback, for a caller that need not tell a missing
     * field from an empty one.
     */
    public static String stringOrEmpty(JsonObject obj, String key) {
        return optString(obj, key, "");
    }

    /**
     * {@code key} as an {@code int}, or {@code fallback}; see the class Javadoc for when it falls
     * back and what it converts.
     *
     * @param obj      the object to read; {@code null} falls back and warns
     * @param key      the field name
     * @param fallback the value to return instead
     */
    public static int optInt(JsonObject obj, String key, int fallback) {
        if (obj == null) {
            VetsLogger.warn("Json.optInt: null object reading '{}'; using the fallback", key);
            return fallback;
        }
        if (!obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        try {
            return obj.get(key).getAsInt();
        } catch (RuntimeException e) {
            VetsLogger.warn(
                    "Json.optInt: '{}' is not an int ({}); using the fallback",
                    key,
                    e.getClass().getSimpleName());
            return fallback;
        }
    }

    /**
     * Whether {@code key} is the JSON boolean {@code true}, the form of a capability flag: a
     * server without the key lacks the capability. A missing key, any other value and a
     * {@code null} receiver all answer {@code false}, silently. Unlike the accessors above it
     * never coerces, so the string {@code "true"} is not {@code true}.
     */
    public static boolean isTrue(JsonObject obj, String key) {
        return isBoolean(obj, key, true);
    }

    /**
     * Whether {@code key} is the JSON boolean {@code false}: an explicit "no", which a missing key
     * is not. Otherwise as {@link #isTrue}.
     */
    public static boolean isFalse(JsonObject obj, String key) {
        return isBoolean(obj, key, false);
    }

    private static boolean isBoolean(JsonObject obj, String key, boolean expected) {
        JsonElement value = obj == null ? null : obj.get(key);
        return value != null
                && value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isBoolean()
                && value.getAsBoolean() == expected;
    }
}
