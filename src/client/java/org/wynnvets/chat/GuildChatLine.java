package org.wynnvets.chat;

/**
 * Splits a Wynncraft guild chat line, {@code <rank pill glyphs> <display name>: <body>}. The name
 * is the trimmed text between the first colon and the last custom-font glyph before it, and may
 * hold spaces ({@code "Salted/Some Nickname"}).
 *
 * <p>Neither parser tells the channels apart, since every channel's badge is such a glyph. Read a
 * line through {@link ChatChannels#guildLine} when the name will be trusted as the sender's.</p>
 *
 * <p>The two parsers differ in the body, and {@code GuildChatLineTest} pins that:</p>
 * <ul>
 *   <li>{@link #parse} returns it ready to use, after {@link String#trim()}, so without any
 *       character up to U+0020 at either end.</li>
 *   <li>{@link #parseServerLine} returns the offset it starts at, past literal spaces only, for a
 *       caller that rebuilds the line from its {@code Component} tree and needs positions that
 *       still match the tree's. It returns the rank indicator as well, which holds the pill.</li>
 * </ul>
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
     * The line's display name and trimmed body, or {@code null} for a null or empty string and for
     * one that is not shaped like guild chat.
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
     * The line's rank indicator, display name and body offset, or {@code null} if it is not shaped
     * like guild chat.
     *
     * @param message the raw chat line, never null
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
     * The index just past the last {@link PillCodec#isCustomGlyph custom glyph} before
     * {@code colonIndex}, or {@code -1} if there is none or it leaves no room for a name.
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
