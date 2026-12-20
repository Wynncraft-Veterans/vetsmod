package org.wynnvets.chat.emote;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.wynnvets.logging.VetsLogger;

/**
 * The emotes vetsmod can draw: the Unicode emoji of {@code emoji.tsv}, which a generator writes
 * from Noto Emoji, Discord's names and Unicode's emoji data, and the vetscord emotes of
 * {@code emotes.tsv}, added by hand. It is the only loader of either file and the only lookup
 * over them: a longest match over sequences, and a name lookup in which a vetscord emote's name
 * wins over Discord's.
 *
 * <p>Both files share one format and this one parser. {@code #} lines are comments and blank
 * lines are skipped; every other line is {@code sequence<TAB>render<TAB>names}:</p>
 * <ul>
 *   <li><b>sequence</b>: what to match in chat text, as uppercase hex codepoints separated by
 *       spaces; empty for a vetscord emote, which is only ever typed by name.</li>
 *   <li><b>render</b>: what the span draws. For a single emoji (one base, with any
 *       {@code U+FE0F} or skin tone) it is the sequence itself; for any other sequence it is one
 *       codepoint in {@code U+F000–F3FF}, in the {@code vetsmod:emoji} font; for a vetscord emote
 *       one in {@code U+F400–F5FF}, in the {@code vetsmod:emote} font. {@code none} is a Discord
 *       name Noto cannot draw: vetsmod leaves it as text, and the row stays so the server can
 *       still convert the name.</li>
 *   <li><b>names</b>: Discord's names, without colons, primary name first; matched with a
 *       {@link Locale#ROOT} fold.</li>
 * </ul>
 *
 * <p>A malformed row fails the whole parse, so the real-file test turns a bad edit into a failed
 * build. At runtime a table that will not load logs one warning and leaves every emote as text.
 * The table is loaded once, the first time it is wanted, which can be on the thread that
 * delivers the outbound socket's frames; the holder's class initialisation publishes it
 * safely, and it is immutable after that.</p>
 */
public final class EmojiTable {

    /** The first and last codepoint the generator gives a sequence. */
    // Package-private for unit tests. See EmojiTableTest and EmoteFormatterTest.
    static final int SEQUENCE_FIRST = 0xF000;

    // Package-private for unit tests. See EmojiTableTest and EmoteFormatterTest.
    static final int SEQUENCE_LAST = 0xF3FF;

    /** The first and last codepoint a vetscord emote may take, written by hand in its row. */
    // Package-private for unit tests. See EmojiTableTest.
    static final int CUSTOM_FIRST = 0xF400;

    // Package-private for unit tests. See EmojiTableTest.
    static final int CUSTOM_LAST = 0xF5FF;

    private static final String UNICODE_FILE = "/emoji.tsv";
    private static final String CUSTOM_FILE = "/emotes.tsv";
    private static final String NONE = "none";
    private static final Pattern HEX = Pattern.compile("[0-9A-F]{4,6}");

    /**
     * One row of either file.
     *
     * @param sequence the text it matches, or empty for a vetscord emote
     * @param render the text its span draws, or {@code null} for {@code none}
     * @param names its names, primary first, as written
     */
    public record Row(String sequence, String render, List<String> names) {

        /** Copies the names. */
        public Row {
            names = List.copyOf(names);
        }

        /**
         * Whether it is a vetscord emote, drawn in the {@code vetsmod:emote} font.
         *
         * @return {@code true} for a row of {@code emotes.tsv}'s shape
         */
        public boolean custom() {
            return sequence.isEmpty();
        }

        /**
         * Whether vetsmod draws it at all.
         *
         * @return {@code false} for a {@code none} row
         */
        public boolean drawable() {
            return render != null;
        }

        /**
         * Whether it draws its own codepoints, as a single emoji does, rather than one stand-in.
         *
         * @return {@code true} when the render is the sequence
         */
        public boolean single() {
            return sequence.equals(render);
        }

        /**
         * Its primary name.
         *
         * @return the first name, or {@code null} for a sequence Discord has no name for
         */
        public String name() {
            return names.isEmpty() ? null : names.get(0);
        }
    }

    /**
     * A longest match: the row and where its text ends.
     *
     * @param row the row matched
     * @param end the index just past the match
     */
    record Hit(Row row, int end) {}

    /** One step of the sequence trie. */
    private static final class Node {
        final Map<Integer, Node> next = new HashMap<>();
        Row row;
    }

    private static final class Holder {
        static final EmojiTable INSTANCE = load();
    }

    private final List<Row> rows;
    private final Node root = new Node();
    private final Map<String, Row> byName = new HashMap<>();

    private EmojiTable(List<Row> rows) {
        this.rows = List.copyOf(rows);
        for (Row row : this.rows) {
            if (row.custom()) addNames(row);
        }
        for (Row row : this.rows) {
            if (row.custom()) continue;
            addNames(row);
            Node node = root;
            for (int cp : row.sequence().codePoints().toArray()) {
                node = node.next.computeIfAbsent(cp, key -> new Node());
            }
            node.row = row;
        }
    }

    private void addNames(Row row) {
        for (String name : row.names()) {
            byName.putIfAbsent(fold(name), row);
        }
    }

    /**
     * The table, loaded the first time it is wanted.
     *
     * @return the table; empty if the files would not load
     */
    public static EmojiTable get() {
        return Holder.INSTANCE;
    }

    /**
     * Every row, the vetscord emotes first, each file in its own order.
     *
     * @return the rows
     */
    public List<Row> rows() {
        return rows;
    }

    /**
     * The row a name belongs to, a vetscord emote's before Discord's.
     *
     * @param name a name, without colons, in any case
     * @return the row, or {@code null} when no row has the name
     */
    public Row byName(String name) {
        return byName.get(fold(name));
    }

    /**
     * The longest sequence starting at {@code start} and ending by {@code limit}.
     *
     * @param text the text
     * @param start where the match must start
     * @param limit where it must end by
     * @return the match, or {@code null} when no sequence starts there
     */
    Hit longest(String text, int start, int limit) {
        Node node = root;
        Hit best = null;
        int index = start;
        while (index < limit) {
            int cp = text.codePointAt(index);
            node = node.next.get(cp);
            if (node == null) break;
            index += Character.charCount(cp);
            if (node.row != null) best = new Hit(node.row, index);
        }
        return best;
    }

    private static EmojiTable load() {
        try (InputStream custom = open(CUSTOM_FILE);
                InputStream unicode = open(UNICODE_FILE)) {
            EmojiTable table = parse(custom, unicode);
            VetsLogger.debug("Emotes: loaded {} rows", table.rows.size());
            return table;
        } catch (IOException | RuntimeException e) {
            VetsLogger.warn("Emotes: could not load the emoji tables; emotes stay text", e);
            return new EmojiTable(List.of());
        }
    }

    private static InputStream open(String file) throws IOException {
        InputStream in = EmojiTable.class.getResourceAsStream(file);
        if (in == null) throw new FileNotFoundException(file + " not found in resources");
        return in;
    }

    /**
     * Parses the files into one table.
     *
     * @param files the files' contents, in any order
     * @return the table
     * @throws IOException when a file cannot be read
     * @throws IllegalArgumentException for a malformed row, a sequence given twice, or a name
     *     given twice in one file
     */
    // Package-private for unit tests. See EmojiTableTest.
    static EmojiTable parse(InputStream... files) throws IOException {
        List<Row> custom = new ArrayList<>();
        List<Row> unicode = new ArrayList<>();
        Set<String> sequences = new HashSet<>();
        for (InputStream file : files) {
            Set<String> names = new HashSet<>();
            BufferedReader reader =
                    new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8));
            int number = 0;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                number++;
                if (line.isBlank() || line.startsWith("#")) continue;
                Row row = row(line, number);
                for (String name : row.names()) {
                    if (!names.add(fold(name))) throw malformed(number, "a second " + name);
                }
                if (row.custom()) {
                    custom.add(row);
                } else if (sequences.add(row.sequence())) {
                    unicode.add(row);
                } else {
                    throw malformed(number, "a sequence already given");
                }
            }
        }
        custom.addAll(unicode);
        return new EmojiTable(custom);
    }

    private static Row row(String line, int number) {
        String[] columns = line.split("\t", -1);
        if (columns.length != 3) throw malformed(number, columns.length + " columns, not 3");
        String sequence = codepoints(columns[0], number);
        String render = columns[1].equals(NONE) ? null : codepoints(columns[1], number);
        List<String> names = columns[2].isEmpty() ? List.of() : List.of(columns[2].split(" ", -1));
        for (String name : names) {
            if (name.isEmpty() || name.indexOf(':') >= 0) {
                throw malformed(number, "the name \"" + name + "\"");
            }
        }
        if (sequence.isEmpty()) {
            if (render == null || !isOne(render, CUSTOM_FIRST, CUSTOM_LAST) || names.isEmpty()) {
                throw malformed(number, "a vetscord emote takes one U+F400-F5FF and a name");
            }
        } else if (render != null
                && !render.equals(sequence)
                && !isOne(render, SEQUENCE_FIRST, SEQUENCE_LAST)) {
            throw malformed(number, "a render neither the sequence nor one U+F000-F3FF");
        }
        return new Row(sequence, render, names);
    }

    private static String codepoints(String column, int number) {
        if (column.isEmpty()) return column;
        StringBuilder text = new StringBuilder();
        for (String hex : column.split(" ", -1)) {
            int cp = HEX.matcher(hex).matches() ? Integer.parseInt(hex, 16) : -1;
            if (!Character.isValidCodePoint(cp)) throw malformed(number, "the codepoint " + hex);
            text.appendCodePoint(cp);
        }
        return text.toString();
    }

    private static boolean isOne(String text, int first, int last) {
        return text.codePointCount(0, text.length()) == 1
                && text.codePointAt(0) >= first
                && text.codePointAt(0) <= last;
    }

    private static IllegalArgumentException malformed(int number, String what) {
        return new IllegalArgumentException("line " + number + ": " + what);
    }

    private static String fold(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
