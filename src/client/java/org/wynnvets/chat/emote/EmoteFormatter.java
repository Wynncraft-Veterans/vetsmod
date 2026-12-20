package org.wynnvets.chat.emote;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Draws the emotes in a run of chat text, for the lines vetsmod builds. Whether a line gets them
 * is its caller's decision ({@link org.wynnvets.extras.emotes.ExtrasEmotes#applies()
 * ExtrasEmotes.applies()} on a vets line); nothing here reads a setting.
 *
 * <p>Each match ({@link EmoteScanner}) becomes a span in the line's own style, so it takes the
 * line's colour:</p>
 * <ul>
 *   <li>A Unicode emoji becomes a span in the {@code vetsmod:emoji} font at once: a single emoji
 *       keeps its own text, any other sequence becomes its one stand-in codepoint.</li>
 *   <li>A {@code :name:} token becomes a <b>pending</b> segment instead: the token's own text
 *       and a {@code U+2060} word joiner, in the {@code vetsmod:emote_pending} font, which draws
 *       the joiner as nothing and the rest as plain text. {@link EmoteResolver} turns it into the
 *       emote when the line reaches the chat HUD, after wynnmod has replaced the tokens it knows,
 *       so wynnmod's emoji win. Without the joiner a bare {@code :eyes:} part would read as the end
 *       of a line's header to Wynntils' mention and coordinate highlighting, which stop there. The
 *       narrowest token, such as {@code :a:}, is 10 units wide and the glyph that replaces it 8,
 *       so a line wrapped around it never grows.</li>
 * </ul>
 *
 * <p>Every span gets a two-line hover, {@code :name:} and its source in dark grey, and is never
 * bold, since a bold glyph advances one pixel more. The hover's first line starts with a colon:
 * a bare word of 3 to 16 characters would read as a player's name to WynnExtras, which opens
 * that player's profile on a click. A sequence Discord has no name for is named by its
 * codepoints, {@code U+} and all, for the same reason.</p>
 */
public final class EmoteFormatter {

    private static final FontDescription EMOJI_FONT = font("vetsmod:emoji");
    private static final FontDescription EMOTE_FONT = font("vetsmod:emote");

    /** The font of a pending segment: zero width for the joiner, then {@code minecraft:default}. */
    static final FontDescription PENDING_FONT = font("vetsmod:emote_pending");

    /** The joiner that ends a pending segment. */
    static final String MARKER = "\u2060";

    private static final Style SOURCE_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_GRAY);

    /** Whether a pending segment has been built this session, which wakes the resolver. */
    private static volatile boolean emitted;

    private EmoteFormatter() {}

    private static FontDescription font(String id) {
        return new FontDescription.Resource(Identifier.parse(id));
    }

    /**
     * Whether a run of text holds anything this class would draw.
     *
     * @param text the text
     * @return {@code true} when it has an emoji or a known {@code :name:} token
     */
    public static boolean containsEmote(String text) {
        return !EmoteScanner.scan(EmojiTable.get(), text, true).isEmpty();
    }

    /**
     * Appends a run of message text: Unicode emoji as spans, {@code :name:} tokens as pending
     * segments, the rest as literals in {@code base}.
     *
     * @param parent the component to append to
     * @param run the text
     * @param base the run's style
     */
    public static void append(MutableComponent parent, String run, Style base) {
        append(parent, run, base, true);
    }

    /**
     * Appends a sender's name: Unicode emoji as spans, the rest as literals in {@code base}. A
     * name is not a message, so a {@code :name:} in it stays text.
     *
     * @param parent the component to append to
     * @param name the name
     * @param base the name's style
     */
    public static void appendName(MutableComponent parent, String name, Style base) {
        append(parent, name, base, false);
    }

    private static void append(MutableComponent parent, String run, Style base, boolean tokens) {
        List<EmoteScanner.Match> matches = EmoteScanner.scan(EmojiTable.get(), run, tokens);
        if (matches.isEmpty()) {
            parent.append(Component.literal(run).setStyle(base));
            return;
        }
        int cursor = 0;
        for (EmoteScanner.Match match : matches) {
            if (match.start() > cursor) {
                appendBefore(parent, run.substring(cursor, match.start()), base);
            }
            if (match.token()) {
                String token = run.substring(match.start(), match.end());
                parent.append(
                        Component.literal(token + MARKER).setStyle(base.withFont(PENDING_FONT)));
                emitted = true;
            } else {
                parent.append(span(match, base));
            }
            cursor = match.end();
        }
        if (cursor < run.length()) {
            parent.append(Component.literal(run.substring(cursor)).setStyle(base));
        }
    }

    /**
     * Appends the text before a match. Cut off there, a part ending in a colon and at most one
     * space reads to Wynntils as the end of a line's header, where its mention and coordinate
     * highlighting stop, though the whole line would not have. So that colon and space go in a
     * pending segment of their own: the joiner keeps it from reading so, and {@link EmoteResolver}
     * makes it plain text again.
     */
    private static void appendBefore(MutableComponent parent, String text, Style base) {
        int colon = headerColon(text);
        if (colon < 0) {
            parent.append(Component.literal(text).setStyle(base));
            return;
        }
        if (colon > 0) {
            parent.append(Component.literal(text.substring(0, colon)).setStyle(base));
        }
        parent.append(
                Component.literal(text.substring(colon) + MARKER)
                        .setStyle(base.withFont(PENDING_FONT)));
        emitted = true;
    }

    /**
     * Where the colon starts that would make {@code text} match Wynntils' end-of-header pattern,
     * {@code .*:\s?}, or {@code -1}.
     */
    private static int headerColon(String text) {
        int end = text.length();
        if (end > 0 && isRegexSpace(text.charAt(end - 1))) end--;
        return end > 0 && text.charAt(end - 1) == ':' ? end - 1 : -1;
    }

    /** Whether a Java regex {@code \s} matches the character, without the Unicode flag. */
    private static boolean isRegexSpace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r';
    }

    /**
     * Whether a pending segment has been built since the game started. Until one has, no line
     * can hold one, so {@link org.wynnvets.mixin.client.chat.EmoteResolveMixin EmoteResolveMixin}
     * skips the walk: one read per line while the feature has never been on.
     *
     * @return {@code true} once a pending segment has been built
     */
    public static boolean emittedAny() {
        return emitted;
    }

    /**
     * A row's glyph, alone, as {@code /wv debug trigger emotesDump} lists it.
     *
     * @param row a drawable row
     * @return its span, in the default style
     */
    public static MutableComponent glyph(EmojiTable.Row row) {
        return span(row.render(), row, row.name(), Style.EMPTY);
    }

    /**
     * The span a match draws as, in {@code base}: the one place a span is styled, for this class
     * and for {@link EmoteResolver}.
     */
    static MutableComponent span(EmoteScanner.Match match, Style base) {
        return span(match.glyph(), match.row(), match.name(), base);
    }

    private static MutableComponent span(
            String glyph, EmojiTable.Row row, String name, Style base) {
        Component hover =
                Component.literal(name != null ? ":" + name + ":" : codepoints(row.sequence()))
                        .append(
                                Component.literal(
                                                row.custom() ? "\nvetscord emote" : "\nNoto Emoji")
                                        .setStyle(SOURCE_STYLE));
        Style style =
                base.withFont(row.custom() ? EMOTE_FONT : EMOJI_FONT)
                        .withBold(false)
                        .withHoverEvent(new HoverEvent.ShowText(hover));
        return Component.literal(glyph).setStyle(style);
    }

    /** A sequence's codepoints as {@code U+1F468 U+200D U+1F4BB}. */
    private static String codepoints(String sequence) {
        return sequence.codePoints()
                .mapToObj(cp -> String.format(Locale.ROOT, "U+%04X", cp))
                .collect(Collectors.joining(" "));
    }
}
