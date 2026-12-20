package org.wynnvets.chat.spoiler;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.wynnvets.chat.BannedChars;
import org.wynnvets.chat.PillCodec;
import org.wynnvets.logging.VetsLogger;

/**
 * Encodes and decodes spoiler content between Discord-style {@code ||text||}
 * markers and PUA-encoded form (U+F600–U+F700 range).
 *
 * <p>Encoding scheme:
 * <ul>
 *   <li>{@code \uF600} — start of spoiler block</li>
 *   <li>{@code \uF601} — end of spoiler block</li>
 *   <li>{@code \uF602}–{@code \uF6FF} — direct encoding of chars 0–253</li>
 *   <li>{@code \uF700} — escape prefix for chars ≥ 254, followed by 3 base-254 digits</li>
 * </ul>
 *
 * <p>For ASCII spoiler content (the common case), each character maps to exactly
 * one PUA char and the two delimiters stand in for the four {@code |}.
 * {@link #encodeSpoilers} also adds the visible {@link #WRAPPER_PREFIX}/
 * {@link #WRAPPER_SUFFIX} framing, so a message containing a spoiler comes out
 * longer than it went in, and a caller enforcing a length limit must check the
 * encoded form.</p>
 *
 * <p>Spoiler content goes past Wynncraft's chat filter in encoded form, so this
 * class strips {@link org.wynnvets.chat.BannedChars BannedChars}' hard and soft
 * sets on both sides: from the content before it is encoded, and from the
 * decoded text. Both sides also drop a custom glyph above the Basic
 * Multilingual Plane and any unpaired surrogate; see
 * {@code dropSupplementaryGlyphs}.</p>
 */
public final class SpoilerCodec {

    /** Marks the start of a PUA-encoded spoiler block. */
    public static final char SPOILER_START = '\uF600';

    /** Marks the end of a PUA-encoded spoiler block. */
    public static final char SPOILER_END = '\uF601';

    /**
     * Visible wrapper placed around PUA-encoded spoiler blocks so that
     * vanilla / non-vetsmod clients see {@code [Spoiler: ]} instead of
     * invisible PUA characters.
     */
    public static final String WRAPPER_PREFIX = "[Spoiler: ";

    public static final String WRAPPER_SUFFIX = "]";

    /** Base codepoint for direct character encoding (chars 0–253). */
    private static final char ENCODE_BASE = '\uF602';

    /** Escape prefix for characters ≥ 254, followed by 3 base-254 digits. */
    private static final char ESCAPE = '\uF700';

    /** Direct encoding covers chars 0 through DIRECT_MAX (inclusive). */
    private static final int DIRECT_MAX = 253;

    /** Radix for base-254 extended encoding. */
    private static final int RADIX = 254;

    private static final Pattern PIPE_SPOILER = Pattern.compile("\\|\\|(.+?)\\|\\|");

    private SpoilerCodec() {}

    /** Whether {@code text} holds a {@code ||spoiler||} with something in it. */
    public static boolean containsPipeSpoiler(String text) {
        return text != null && PIPE_SPOILER.matcher(text).find();
    }

    /** Whether {@code text} holds an encoded block, its start and its end. */
    public static boolean containsEncodedSpoiler(String text) {
        if (text == null) {
            return false;
        }
        int start = text.indexOf(SPOILER_START);
        return start >= 0 && text.indexOf(SPOILER_END, start + 1) > start;
    }

    /** Whether {@code codePoint} is one an encoded spoiler block is written in. */
    public static boolean isSpoilerCodePoint(int codePoint) {
        return codePoint >= SPOILER_START && codePoint <= ESCAPE;
    }

    /**
     * Replaces each {@code ||spoiler||} with its encoded block inside the visible wrapper. A
     * message with none comes back unchanged.
     */
    public static String encodeSpoilers(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        Matcher matcher = PIPE_SPOILER.matcher(message);
        if (!matcher.find()) {
            return message;
        }

        VetsLogger.debug("SpoilerCodec.encodeSpoilers: input=\"{}\"", message);
        StringBuilder sb = new StringBuilder();
        int lastEnd = 0;
        matcher.reset();
        while (matcher.find()) {
            sb.append(message, lastEnd, matcher.start());
            sb.append(WRAPPER_PREFIX);
            sb.append(SPOILER_START);
            encodeContent(matcher.group(1), sb);
            sb.append(SPOILER_END);
            sb.append(WRAPPER_SUFFIX);
            VetsLogger.debug(
                    "SpoilerCodec.encodeSpoilers: encoded spoiler content=\"{}\"",
                    matcher.group(1));
            lastEnd = matcher.end();
        }
        sb.append(message, lastEnd, message.length());
        String result = sb.toString();
        VetsLogger.debug("SpoilerCodec.encodeSpoilers: output length={}", result.length());
        return result;
    }

    /**
     * Decodes a PUA-encoded content string (without start/end delimiters) back
     * to plaintext, without {@link org.wynnvets.chat.BannedChars BannedChars}'
     * hard or soft set.
     *
     * <p>An escape decodes only when its three digits are in U+F602–U+F6FF and
     * their value is at most U+FFFF, so it can produce only what
     * {@code encodeContent} writes. Any other escape is dropped whole, all four
     * code units. A block typed by hand, or by another encoder, therefore can't
     * reach an arbitrary character through the escape. Two escapes can still
     * spell a surrogate pair, so the decoded text then loses any supplementary
     * custom glyph and unpaired surrogate as well.</p>
     */
    public static String decodeContent(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < encoded.length()) {
            char ch = encoded.charAt(i);
            if (ch == ESCAPE) {
                if (i + 3 < encoded.length()) {
                    int d0 = encoded.charAt(i + 1) - ENCODE_BASE;
                    int d1 = encoded.charAt(i + 2) - ENCODE_BASE;
                    int d2 = encoded.charAt(i + 3) - ENCODE_BASE;
                    int value = DIRECT_MAX + 1 + d0 + d1 * RADIX + d2 * RADIX * RADIX;
                    if (isDigit(d0) && isDigit(d1) && isDigit(d2) && value <= Character.MAX_VALUE) {
                        sb.append((char) value);
                    } else {
                        VetsLogger.debug(
                                "SpoilerCodec.decodeContent: invalid escape at index {}", i);
                    }
                    i += 4;
                } else {
                    VetsLogger.debug(
                            "SpoilerCodec.decodeContent: truncated escape at index {}, remaining={}",
                            i,
                            encoded.length() - i);
                    i++;
                }
            } else if (ch >= ENCODE_BASE && ch < ESCAPE) {
                sb.append((char) (ch - ENCODE_BASE));
                i++;
            } else {
                VetsLogger.debug(
                        "SpoilerCodec.decodeContent: unexpected char U+{} at index {}",
                        String.format("%04X", (int) ch),
                        i);
                i++;
            }
        }
        String decoded = dropSupplementaryGlyphs(BannedChars.stripAll(sb.toString()));
        VetsLogger.debug(
                "SpoilerCodec.decodeContent: decoded \"{}\" (len={})", decoded, decoded.length());
        return decoded;
    }

    /**
     * Drops what a spoiler must never carry above the Basic Multilingual Plane: a custom glyph
     * ({@link PillCodec#isCustomGlyph(int)}: private use, or unassigned in planes 4 to 13, where
     * Wynncraft's markers live) and any surrogate left unpaired. Emoji survive, one newer than
     * the JDK's Unicode included. An escape carries at most U+FFFF, but two escapes can
     * spell a surrogate pair, which is how such a glyph would otherwise get through; dropping it
     * here keeps the decoder's range as it is, so temporary-server's mirror stays conservative.
     */
    private static String dropSupplementaryGlyphs(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            int units = Character.charCount(cp);
            boolean lone = units == 1 && Character.isSurrogate(text.charAt(i));
            if (!lone && !(cp > 0xFFFF && PillCodec.isCustomGlyph(cp))) {
                out.appendCodePoint(cp);
            }
            i += units;
        }
        return out.toString();
    }

    private static boolean isDigit(int digit) {
        return digit >= 0 && digit < RADIX;
    }

    /**
     * Replaces each encoded block, with the wrapper around it, with {@code ||spoiler||}. A
     * {@code ]} straight after a block is taken for the wrapper's.
     */
    public static String decodeToDiscord(String text) {
        if (text == null || !containsEncodedSpoiler(text)) {
            return text;
        }
        StringBuilder sb = new StringBuilder();
        int cursor = 0;
        while (cursor < text.length()) {
            int start = text.indexOf(SPOILER_START, cursor);
            if (start < 0) {
                sb.append(text, cursor, text.length());
                break;
            }
            int end = text.indexOf(SPOILER_END, start + 1);
            if (end < 0) {
                sb.append(text, cursor, text.length());
                break;
            }

            // Strip [Spoiler: ] wrapper if present around the PUA block.
            int emitEnd = start;
            if (start >= WRAPPER_PREFIX.length()
                    && text.startsWith(WRAPPER_PREFIX, start - WRAPPER_PREFIX.length())) {
                emitEnd = start - WRAPPER_PREFIX.length();
            }
            sb.append(text, cursor, emitEnd);
            sb.append("||").append(decodeContent(text.substring(start + 1, end))).append("||");
            cursor = end + 1;
            // Skip wrapper suffix
            if (cursor < text.length() && text.charAt(cursor) == ']') {
                cursor++;
            }
        }
        return sb.toString();
    }

    private static void encodeContent(String content, StringBuilder sb) {
        // Strip before encoding: once encoded, Wynncraft's chat filter can't see them.
        String text = dropSupplementaryGlyphs(BannedChars.stripAll(content));
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c <= DIRECT_MAX) {
                sb.append((char) (ENCODE_BASE + c));
            } else {
                int adjusted = c - (DIRECT_MAX + 1);
                sb.append(ESCAPE);
                sb.append((char) (ENCODE_BASE + adjusted % RADIX));
                sb.append((char) (ENCODE_BASE + (adjusted / RADIX) % RADIX));
                sb.append((char) (ENCODE_BASE + adjusted / (RADIX * RADIX)));
            }
        }
    }
}
