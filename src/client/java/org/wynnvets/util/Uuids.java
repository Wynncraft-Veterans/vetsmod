package org.wynnvets.util;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.UUIDUtil;

/**
 * UUID helpers for the spellings a UUID comes in.
 *
 * <p>{@link #parse} reads a UUID and answers {@code null} for what it cannot read.
 * {@link #normalizeUndashed} does not validate: it only makes two spellings comparable as text.
 * Its form has no dashes and {@link UUID#toString()}'s has, so compare two strings in one form or
 * the other, never one of each. For the int array itself, use Minecraft's {@link UUIDUtil}.</p>
 */
public final class Uuids {

    /** The int array Minecraft stores a UUID as, in either spelling it prints: with a space before
     *  every element or before none. */
    private static final Pattern INT_ARRAY =
            Pattern.compile("\\[I;( ?)(-?\\d+),\\1(-?\\d+),\\1(-?\\d+),\\1(-?\\d+)]");

    private Uuids() {}

    /**
     * Parses a UUID spelled with dashes, without them, or as Minecraft prints its int array:
     * {@code [I;a,b,c,d]}, as {@code Tag.toString} writes it, or {@code [I; a, b, c, d]}, as the
     * {@code /data} display does. The text is trimmed. {@code null} for anything else.
     */
    public static UUID parse(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        try {
            Matcher array = INT_ARRAY.matcher(s);
            if (array.matches()) {
                int[] ints = new int[4];
                for (int i = 0; i < 4; i++) {
                    ints[i] = Integer.parseInt(array.group(i + 2));
                }
                return UUIDUtil.uuidFromIntArray(ints);
            }
            if (s.length() == 32) {
                s =
                        s.substring(0, 8)
                                + "-"
                                + s.substring(8, 12)
                                + "-"
                                + s.substring(12, 16)
                                + "-"
                                + s.substring(16, 20)
                                + "-"
                                + s.substring(20);
            }
            return UUID.fromString(s);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Strips every dash and lowercases with {@link Locale#ROOT}, so the dashed and undashed
     * spellings of one UUID compare equal as text. It does not validate: any other text is changed
     * the same way, and {@code null} becomes {@code ""}, never {@code null}.
     */
    public static String normalizeUndashed(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("-", "").toLowerCase(Locale.ROOT);
    }

    /**
     * Whether {@code value} is exactly 32 characters of {@code [0-9a-f]}, the form
     * {@link #normalizeUndashed} gives a UUID. {@code false} for {@code null}.
     */
    public static boolean isUndashedLowercase(String value) {
        return value != null && value.length() == 32 && value.matches("[0-9a-f]{32}");
    }

    /** {@code uuid}'s lowercase spelling without dashes. Throws {@link NullPointerException} for
     *  {@code null}. */
    public static String toUndashed(UUID uuid) {
        return uuid.toString().replace("-", "");
    }
}
