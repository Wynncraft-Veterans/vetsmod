package org.wynnvets.chat;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Encoder and decoder for rank pills, the rounded badges before a name in guild chat and in
 * vetsmod's own chat output.
 *
 * <p>A pill is spelled in Private Use Area codepoints that Wynncraft's resource pack draws as
 * badge art. The text carries no colour: that is the {@link Style} whoever built the component
 * put on it. A codepoint means nothing on its own, only inside its frame (U+E003 is the letter
 * {@code d} in a server pill and the separator in a private message), so decode from the frame
 * inward. {@code .claude/vetsmod_pua_pills.md} has every sequence, codepoint by codepoint, and the
 * chat logs they were read from.</p>
 *
 * <ul>
 *   <li>{@link #encodeRemote(String)}, a light label on a dark field, is for chat that comes over
 *       the WebSocket, and for lines the mod should visibly mark as its own.</li>
 *   <li>{@link #encodeLocal(String, Style)}, a dark label on a light field, looks like Wynncraft's
 *       own guild pill. It is for rewriting a line that came through the guild channel, and for
 *       the {@code /v} pill.</li>
 *   <li>{@link #decodeServerPill(String)} reads Wynncraft's rank pill. The mod never builds
 *       one.</li>
 * </ul>
 *
 * <p>Both encoded styles need the default font: never put one in {@code chat/prefix}.</p>
 *
 * @see ChatLogger#rankMap() the lookup table of known server pills
 * @see PillFormatter which colours the {@code encodeRemote} style
 */
public final class PillCodec {

    // ── Letter blocks ─────────────────────────────────────────────────

    /** Base of the lowercase block: {@code 'a'} is U+E000. */
    public static final char LOWER_ALPHABET_BASE = '\uE000';

    /** Base of the digit block: {@code '0'} is U+E030. */
    public static final char DIGIT_BASE = '\uE030';

    /** Base of the uppercase block: {@code 'A'} is U+E040. */
    public static final char UPPER_ALPHABET_BASE = '\uE040';

    // ── Server rank pill (decode only) ────────────────────────────────

    private static final char SERVER_PILL_OPEN = '\uE062';
    private static final int SERVER_PILL_CLOSE = 0xD0002;

    /** Width marker is encoded as {@code WIDTH_BASE - pixels}. */
    private static final int SERVER_WIDTH_BASE = 0xD0000;

    /**
     * Lower bound for a plausible width marker (a label 256 px wide), which tells the marker
     * apart from a stray supplementary codepoint.
     */
    private static final int SERVER_WIDTH_MIN = 0xCFF00;

    // ── Remote style: light on dark ───────────────────────────────────

    private static final char REMOTE_FRAME_OPEN = '\uE06B';
    private static final char REMOTE_FRAME_CLOSE = '\uE06C';

    // ── Local style: dark on light ────────────────────────────────────

    private static final String LOCAL_FRAME_OPEN = "\uE010\u2064";
    private static final String LOCAL_FRAME_SEGMENT = "\uE00F\uE012";
    private static final String LOCAL_FRAME_CLOSE = "\uE011";

    private PillCodec() {}

    // ── Encoding ──────────────────────────────────────────────────────

    /**
     * Encodes {@code label} as a light-on-dark pill, all one colour, which the caller chooses.
     *
     * <p>Input that already contains private-use codepoints is returned unchanged, since a
     * waitlist or honourary self-message arrives with its pill already built. Characters outside
     * {@code A-Z} are dropped: the frame has no digits, and a raw character would draw as plain
     * text inside the badge art.</p>
     *
     * @param label the ASCII label, in any case
     * @return the pill, {@code label} unchanged if already encoded, or an empty string for null
     */
    public static String encodeRemote(String label) {
        if (label == null) {
            return "";
        }
        if (isEncoded(label)) {
            return label;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(REMOTE_FRAME_OPEN);
        for (char c : label.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                sb.append((char) (UPPER_ALPHABET_BASE + (c - 'A')));
            }
        }
        sb.append(REMOTE_FRAME_CLOSE);
        return sb.toString();
    }

    /**
     * Encodes {@code label} as a dark-on-light pill.
     *
     * <p>Unlike {@link #encodeRemote(String)} it cannot pass an already encoded label through:
     * the frame and the letters take different styles, and a bare string doesn't say which is
     * which.</p>
     *
     * @param label      the ASCII label, in any case; anything outside {@code A-Z} is dropped
     * @param frameStyle the style of the frame glyphs; the letters are always black
     * @return the pill, or an empty frame for a null label
     */
    public static MutableComponent encodeLocal(String label, Style frameStyle) {
        Style letterStyle = Style.EMPTY.withColor(ChatFormatting.BLACK).withoutShadow();
        MutableComponent component = Component.empty();
        component.append(Component.literal(LOCAL_FRAME_OPEN).setStyle(frameStyle));

        String upper = label == null ? "" : label.toUpperCase(Locale.ROOT);
        for (int i = 0; i < upper.length(); i++) {
            char letter = upper.charAt(i);
            if (letter < 'A' || letter > 'Z') {
                continue;
            }
            component.append(Component.literal(LOCAL_FRAME_SEGMENT).setStyle(frameStyle));
            component.append(
                    Component.literal(String.valueOf((char) (UPPER_ALPHABET_BASE + (letter - 'A'))))
                            .setStyle(letterStyle));
        }

        component.append(Component.literal(LOCAL_FRAME_CLOSE).setStyle(frameStyle));
        return component;
    }

    // ── Decoding ──────────────────────────────────────────────────────

    /**
     * Decodes the first server rank pill in {@code text}, wherever it starts: in guild chat the
     * guild badge and a run of hex digit glyphs come before it, in codepoints from the same letter
     * blocks.
     *
     * <p>Every pill captured so far spells its label in lowercase. Uppercase and digit glyphs are
     * accepted too, so a rank Wynncraft spells differently still decodes. Any other glyph inside
     * the frame, or a missing terminator, means no pill.</p>
     *
     * @param text a chat fragment that may contain a pill; null is allowed
     * @return the label in lowercase, such as {@code "strategist"}, or {@code null}
     */
    public static String decodeServerPill(String text) {
        if (text == null) {
            return null;
        }
        int i = text.indexOf(SERVER_PILL_OPEN);
        if (i < 0) {
            return null;
        }
        i++; // step past the opener (a BMP char)

        StringBuilder label = new StringBuilder();
        boolean sawWidthMarker = false;

        while (i < text.length()) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);

            if (cp == SERVER_PILL_CLOSE) {
                return label.length() > 0 ? label.toString() : null;
            }
            if (!sawWidthMarker && cp >= SERVER_WIDTH_MIN && cp < SERVER_WIDTH_BASE) {
                sawWidthMarker = true;
                continue;
            }

            int lower = cp - LOWER_ALPHABET_BASE;
            if (lower >= 0 && lower < 26) {
                label.append((char) ('a' + lower));
                continue;
            }
            int upper = cp - UPPER_ALPHABET_BASE;
            if (upper >= 0 && upper < 26) {
                label.append((char) ('a' + upper)); // folded to lowercase
                continue;
            }
            int digit = cp - DIGIT_BASE;
            if (digit >= 0 && digit < 10) {
                label.append((char) ('0' + digit));
                continue;
            }
            return null; // glyph we don't recognise — not a pill we can trust
        }
        return null; // ran off the end without a terminator
    }

    // ── Predicates ────────────────────────────────────────────────────

    /**
     * Whether {@code codePoint} is one Wynncraft's resource pack draws as art rather than text:
     * private use (pill and badge glyphs), or unassigned in planes 4 to 13 (the width and kern
     * markers and the pill terminator, which its space font keys in planes 12 and 13).
     *
     * <p>Keep the plane bound. "Unassigned" is the running JDK's answer, and players type
     * characters newer than it: an emoji from a later Unicode version, or a stray U+0378, would
     * give a plain line a rank indicator or lose a character to {@link #stripCustomGlyphs}.
     * Unicode allocates only in planes 0 to 3 and 14, so in planes 4 to 13 every JDK agrees.</p>
     *
     * <p>{@link #isEncoded(String)} asks a narrower question.</p>
     */
    public static boolean isCustomGlyph(int codePoint) {
        int type = Character.getType(codePoint);
        int plane = codePoint >>> 16;
        return type == Character.PRIVATE_USE
                || (type == Character.UNASSIGNED && plane >= 4 && plane <= 13);
    }

    /**
     * Removes every {@link #isCustomGlyph(int)} codepoint from {@code text}; null gives an empty
     * string.
     */
    public static String stripCustomGlyphs(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (!isCustomGlyph(cp)) {
                sb.appendCodePoint(cp);
            }
            i += charCount;
        }
        return sb.toString();
    }

    /**
     * Whether {@code text} holds a private-use codepoint, so it is already a pill and must not be
     * encoded again.
     *
     * <p>It does not use {@link #isCustomGlyph(int)}: that also accepts the server pill's width
     * marker and terminator, which are unassigned rather than private use, and
     * {@link #encodeRemote(String)} would hand back a label carrying one unpilled. Pinned by
     * {@code PillCodecTest.isEncoded_ignoresTheServerPillMarkersBecauseTheyAreUnassignedNotPua}.
     * </p>
     */
    public static boolean isEncoded(String text) {
        if (text == null) {
            return false;
        }
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            if (Character.getType(cp) == Character.PRIVATE_USE) {
                return true;
            }
            i += Character.charCount(cp);
        }
        return false;
    }
}
