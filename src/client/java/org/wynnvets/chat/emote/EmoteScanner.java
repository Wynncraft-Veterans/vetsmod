package org.wynnvets.chat.emote;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the emotes in a run of chat text. It is the only matcher: {@link EmoteFormatter} and
 * {@link EmoteResolver} both scan with it, so no matching rule is written twice.
 *
 * <p>A {@code :name:} token follows wynnmod's {@code EmojiFeature.injectEmojis}, so both mods
 * agree on what a token is. A run is scanned for tokens only if it has at least two colons. A
 * token needs no word boundary around it, and the closing colon of a name no row has opens the
 * next candidate, so {@code a:zz:smile:} finds {@code :smile:} and {@code 12:30:45} finds
 * nothing. Discord's {@code :x::skin-tone-N:} is one token: the tone is folded into
 * {@code x}'s span, where it draws nothing, as a toned emoji draws as its base.</p>
 *
 * <p>The text between tokens is matched against {@code emoji.tsv}'s sequences, longest first. A
 * single emoji also takes a {@code U+FE0F} that follows it, which draws nothing. A match whose
 * row is {@code none} is left as text whole, rather than drawing a shorter emoji inside it. Only
 * what Discord's client has already turned into Unicode is matched: no ASCII emoticon is in the
 * table, and a character whose default presentation is text, such as {@code U+203C}, matches only
 * when {@code U+FE0F} follows it. Private-use text is in no sequence, so it is never touched.</p>
 */
final class EmoteScanner {

    private static final char VARIATION_SELECTOR = '\uFE0F';
    private static final String SKIN_TONE = ":skin-tone-";
    private static final int FIRST_TONE = 0x1F3FB;
    private static final int LAST_TONE = 0x1F3FF;

    /**
     * One emote in a run.
     *
     * @param start where its text starts in the run
     * @param end the index just past its text
     * @param row the row it draws
     * @param glyph what its span shows: a single emoji's own text, else the row's render, with a
     *     folded tone after it
     * @param name what its hover names, without colons, or {@code null} when the row has no name
     * @param token whether it was typed as a {@code :name:} token
     */
    record Match(
            int start, int end, EmojiTable.Row row, String glyph, String name, boolean token) {}

    private EmoteScanner() {}

    /**
     * Finds the emotes in one run of text, in order.
     *
     * @param table the table to match against
     * @param run the run
     * @param tokens whether to find {@code :name:} tokens, or only Unicode emoji
     * @return the matches, none overlapping
     */
    static List<Match> scan(EmojiTable table, String run, boolean tokens) {
        List<Match> found = tokens ? tokens(table, run) : List.of();
        List<Match> all = new ArrayList<>();
        int cursor = 0;
        for (Match token : found) {
            unicode(table, run, cursor, token.start(), all);
            all.add(token);
            cursor = token.end();
        }
        unicode(table, run, cursor, run.length(), all);
        return all;
    }

    private static List<Match> tokens(EmojiTable table, String run) {
        List<Match> found = new ArrayList<>();
        if (run.indexOf(':') < 0 || run.indexOf(':') == run.lastIndexOf(':')) return found;
        int open = -1;
        for (int i = 0; i < run.length(); i++) {
            if (run.charAt(i) != ':') continue;
            EmojiTable.Row row = open < 0 ? null : table.byName(run.substring(open + 1, i));
            if (row == null || !row.drawable()) {
                open = i;
                continue;
            }
            Match token = fold(run, open, i + 1, row);
            found.add(token);
            i = token.end() - 1;
            open = -1;
        }
        return found;
    }

    /** A token, with Discord's {@code :skin-tone-N:} after it folded in. */
    private static Match fold(String run, int start, int end, EmojiTable.Row row) {
        int digit = end + SKIN_TONE.length();
        boolean toned =
                !row.custom()
                        && digit + 1 < run.length()
                        && run.regionMatches(true, end, SKIN_TONE, 0, SKIN_TONE.length())
                        && run.charAt(digit) >= '1'
                        && run.charAt(digit) <= '5'
                        && run.charAt(digit + 1) == ':'
                        && row.render().codePoints().noneMatch(EmoteScanner::isTone);
        if (!toned) return new Match(start, end, row, row.render(), row.name(), true);
        int tone = FIRST_TONE + run.charAt(digit) - '1';
        return new Match(
                start,
                digit + 2,
                row,
                row.render() + Character.toString(tone),
                row.name() + "::skin-tone-" + run.charAt(digit),
                true);
    }

    private static void unicode(EmojiTable table, String run, int from, int to, List<Match> out) {
        int index = from;
        while (index < to) {
            EmojiTable.Hit hit = table.longest(run, index, to);
            if (hit == null) {
                index += Character.charCount(run.codePointAt(index));
                continue;
            }
            EmojiTable.Row row = hit.row();
            int end = hit.end();
            if (row.drawable()) {
                if (row.single()
                        && end < to
                        && run.charAt(end) == VARIATION_SELECTOR
                        && !row.sequence().endsWith(String.valueOf(VARIATION_SELECTOR))) {
                    end++;
                }
                String glyph = row.single() ? run.substring(index, end) : row.render();
                out.add(new Match(index, end, row, glyph, row.name(), false));
            }
            index = end;
        }
    }

    private static boolean isTone(int codePoint) {
        return codePoint >= FIRST_TONE && codePoint <= LAST_TONE;
    }
}
