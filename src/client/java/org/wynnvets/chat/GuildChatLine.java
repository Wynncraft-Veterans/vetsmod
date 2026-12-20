package org.wynnvets.chat;

/**
 * Splits a Wynncraft guild chat line into its rank indicator, display name and
 * body.
 *
 * <p>Every guild chat line arrives as {@code <rank pill glyphs> <display name>:
 * <body>}. The rank indicator is a run of custom-font glyphs; the display name
 * is whatever sits between the <em>last</em> such glyph and the first colon,
 * trimmed — it may contain spaces, e.g. {@code "Salted/Some Nickname"}. That
 * header scan is shared, and the private {@code rankIndicatorEnd} is the only
 * copy of it.</p>
 *
 * <h2>Two parsers, three deliberate differences</h2>
 *
 * <p>{@link #parse} serves the rewriters that only need the name and the body
 * text ({@code EncourageUpdateRewriter}, {@code StaffGuildAlertRewriter}).
 * {@link #parseServerLine} serves {@code ServerGuildChatRewriter} and
 * {@code GuildEmoteRewriter}, which rebuild the line from the original
 * {@code Component} tree and therefore need
 * an offset into the untouched string rather than a cleaned-up copy. The two are
 * <b>not</b> interchangeable, and each of the last three rows below is
 * load-bearing:</p>
 *
 * <table border="1">
 *   <caption>Where the two parsers disagree</caption>
 *   <tr><th>Cell</th><th>{@code parse}</th><th>{@code parseServerLine}</th></tr>
 *   <tr>
 *     <td>{@code null} input</td>
 *     <td>returns {@code null}</td>
 *     <td>not accepted: its two callers never pass {@code null}, so it takes no
 *         guard</td>
 *   </tr>
 *   <tr>
 *     <td>the body</td>
 *     <td>a substring, handed back ready to use</td>
 *     <td>a char offset the caller slices, so it still lines up with the
 *         component tree's own character positions</td>
 *   </tr>
 *   <tr>
 *     <td>the rank indicator</td>
 *     <td>discarded</td>
 *     <td>returned — it carries the pill the caller decodes</td>
 *   </tr>
 *   <tr>
 *     <td>whitespace after the colon</td>
 *     <td>{@code trim()}, so every character at or below {@code U+0020}, at both
 *         ends. Note {@code trim()} is not {@code strip()}: a body starting with
 *         {@code U+2003} EM SPACE keeps it</td>
 *     <td>advances past literal {@code ' '} only, and only at the start — so a
 *         body beginning with a tab or a newline keeps it</td>
 *   </tr>
 * </table>
 *
 * <p>The null row is not one of the differences anything relies on:
 * {@code ServerGuildChatRewriter} and {@code GuildEmoteRewriter} reach
 * {@link #parseServerLine} only from the mixin, with a string it has already
 * dereferenced, so it needs no guard and would behave the same with one. The other three rows and
 * {@code GuildChatLineTest} are what stop a future "helpful" fix from quietly
 * unifying the two.</p>
 */
public final class GuildChatLine {

    /** A guild chat line reduced to its display name and its body text. */
    public record Parsed(String username, String message) {}

    /**
     * A guild chat line reduced to its rank indicator, display name and the char
     * offset where the body begins in the original string.
     */
    public record ServerParsed(String rankIndicator, String username, int bodyCharStart) {}

    private GuildChatLine() {}

    /**
     * Parses a guild chat line into its display name and trimmed body.
     *
     * @param message the raw chat line; {@code null} and empty both yield {@code null}
     * @return the parsed line, or {@code null} if it is not guild chat
     */
    public static Parsed parse(String message) {
        if (message == null || message.isEmpty()) {
            return null;
        }

        int colonIndex = message.indexOf(':');
        if (colonIndex <= 0) {
            return null;
        }

        int lastGlyphEnd = rankIndicatorEnd(message, colonIndex);
        if (lastGlyphEnd < 0) {
            return null;
        }

        String username = message.substring(lastGlyphEnd, colonIndex).trim();
        if (username.isEmpty()) {
            return null;
        }

        String messageContent = message.substring(colonIndex + 1).trim();
        return new Parsed(username, messageContent);
    }

    /**
     * Parses a guild chat line into its rank indicator, display name and body
     * offset, leaving the body itself in the caller's string.
     *
     * <p>Takes no {@code null} guard, by the table in the class docs.</p>
     *
     * @param message the raw chat line
     * @return the parsed line, or {@code null} if it is not guild chat
     * @throws NullPointerException if {@code message} is {@code null}
     */
    public static ServerParsed parseServerLine(String message) {
        int colonIndex = message.indexOf(':');
        if (colonIndex <= 0) {
            return null;
        }

        int lastGlyphEnd = rankIndicatorEnd(message, colonIndex);
        if (lastGlyphEnd < 0) {
            return null;
        }

        String username = message.substring(lastGlyphEnd, colonIndex).trim();
        if (username.isEmpty()) {
            return null;
        }

        String rankIndicator = message.substring(0, lastGlyphEnd);
        int bodyStart = colonIndex + 1;
        while (bodyStart < message.length() && message.charAt(bodyStart) == ' ') {
            bodyStart++;
        }
        return new ServerParsed(rankIndicator, username, bodyStart);
    }

    /**
     * Returns the char index just past the last custom-font glyph before
     * {@code colonIndex}, or {@code -1} if there is none or it leaves no room
     * for a display name.
     *
     * <p>What counts as a custom glyph is {@link PillCodec#isCustomGlyph(int)};
     * the plane bound in it is what stops an ordinary chat line, an emoji newer
     * than the JDK included, from acquiring a rank indicator it never had.</p>
     */
    private static int rankIndicatorEnd(String message, int colonIndex) {
        int lastGlyphEnd = -1;
        int idx = 0;
        while (idx < colonIndex) {
            int cp = message.codePointAt(idx);
            int charCount = Character.charCount(cp);
            if (PillCodec.isCustomGlyph(cp)) {
                lastGlyphEnd = idx + charCount;
            }
            idx += charCount;
        }

        return lastGlyphEnd > 0 && lastGlyphEnd < colonIndex ? lastGlyphEnd : -1;
    }
}
