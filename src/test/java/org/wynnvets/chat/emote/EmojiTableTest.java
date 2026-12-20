package org.wynnvets.chat.emote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.wynnvets.chat.PillCodec;
import org.wynnvets.chat.spoiler.SpoilerCodec;

/**
 * The shipped emote files, read as the game reads them: {@code emoji.tsv} and {@code emotes.tsv}
 * through {@link EmojiTable#parse}, and the {@code vetsmod:emoji} font with its sheets. A bad
 * regeneration or a bad hand edit fails here rather than in game: a row the parser rejects, a
 * glyph with no cell, a cell that would advance more than eight units, a stand-in codepoint
 * outside vetsmod's range, or a vetscord emote with no art. The credits for the three sources
 * are checked here too.
 *
 * <p>Every file is on the test runtime classpath: {@code src/client/resources} holds the tables
 * and the credits, {@code src/main/resources} the font and its sheets.</p>
 */
class EmojiTableTest {

    private static final String EMOJI_FONT = "/assets/vetsmod/font/emoji.json";
    private static final String EMOTE_FONT = "/assets/vetsmod/font/emote.json";

    /** The skin tones, which the space provider draws as nothing, as it does U+FE0F. */
    private static final int FIRST_TONE = 0x1F3FB;

    private static final int LAST_TONE = 0x1F3FF;
    private static final int VARIATION_SELECTOR = 0xFE0F;

    /** The units a cell is tall, as every bitmap provider declares it. */
    private static final int CELL_UNITS = 8;

    private static final List<String> CREDIT_HEADINGS =
            List.of(
                    "Noto Emoji: https://github.com/googlefonts/noto-emoji",
                    "discord_emoji: https://github.com/xCykrix/discord_emoji",
                    "Unicode emoji data: https://www.unicode.org/");

    private static byte[] bytes(String file) throws IOException {
        try (InputStream in = EmojiTableTest.class.getResourceAsStream(file)) {
            assertNotNull(in, file + " is on the test classpath");
            return in.readAllBytes();
        }
    }

    private static InputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private static InputStream file(String file) throws IOException {
        return new ByteArrayInputStream(bytes(file));
    }

    private static EmojiTable real() throws IOException {
        return EmojiTable.parse(file("/emotes.tsv"), file("/emoji.tsv"));
    }

    private static JsonObject json(String file) throws IOException {
        return JsonParser.parseString(new String(bytes(file), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static List<JsonObject> providers(JsonObject font) {
        List<JsonObject> providers = new ArrayList<>();
        for (JsonElement provider : font.getAsJsonArray("providers")) {
            providers.add(provider.getAsJsonObject());
        }
        return providers;
    }

    private static String cps(int... codePoints) {
        StringBuilder text = new StringBuilder();
        for (int cp : codePoints) {
            text.appendCodePoint(cp);
        }
        return text.toString();
    }

    private static String hex(int cp) {
        return Integer.toHexString(cp).toUpperCase(Locale.ROOT);
    }

    private static boolean isPrivateUse(int cp) {
        return Character.getType(cp) == Character.PRIVATE_USE;
    }

    private static boolean zeroAdvance(int cp) {
        return cp == VARIATION_SELECTOR || (cp >= FIRST_TONE && cp <= LAST_TONE);
    }

    /** The classpath file of a bitmap provider's {@code vetsmod:font/...} sheet. */
    private static String sheetFile(String id) {
        int colon = id.indexOf(':');
        return "/assets/" + id.substring(0, colon) + "/textures/" + id.substring(colon + 1);
    }

    /**
     * Every cell a font's bitmap providers give, by codepoint, after checking each provider's
     * metrics and grid and each cell's geometry ({@link #checkCell}).
     */
    private static Map<Integer, String> cells(JsonObject font) throws IOException {
        Map<Integer, String> cells = new HashMap<>();
        for (JsonObject provider : providers(font)) {
            if (!provider.get("type").getAsString().equals("bitmap")) continue;
            String id = provider.get("file").getAsString();
            assertEquals(CELL_UNITS, provider.get("height").getAsInt(), id + " height");
            assertEquals(CELL_UNITS, provider.get("ascent").getAsInt(), id + " ascent");
            JsonArray chars = provider.getAsJsonArray("chars");
            List<int[]> rows = new ArrayList<>();
            for (JsonElement row : chars) {
                rows.add(row.getAsString().codePoints().toArray());
            }
            int columns = rows.get(0).length;
            for (int[] row : rows) {
                assertEquals(columns, row.length, id + ": every chars row is as long as the first");
            }
            BufferedImage sheet;
            try (InputStream in = new ByteArrayInputStream(bytes(sheetFile(id)))) {
                sheet = ImageIO.read(in);
            }
            assertNotNull(sheet, id + " decodes");
            assertTrue(sheet.getColorModel().hasAlpha(), id + " has alpha");
            assertEquals(0, sheet.getWidth() % columns, id + " width");
            assertEquals(0, sheet.getHeight() % rows.size(), id + " height");
            int cellPx = sheet.getWidth() / columns;
            assertEquals(cellPx, sheet.getHeight() / rows.size(), id + ": cells are square");
            assertEquals(0, cellPx % CELL_UNITS, id + ": a cell is a whole number of px per unit");
            for (int r = 0; r < rows.size(); r++) {
                for (int c = 0; c < columns; c++) {
                    int cp = rows.get(r)[c];
                    if (cp == 0) continue;
                    String where = id + " U+" + hex(cp);
                    assertNull(cells.put(cp, where), where + " has one cell");
                    checkCell(sheet, c * cellPx, r * cellPx, cellPx, where);
                }
            }
        }
        return cells;
    }

    /**
     * One cell: its art in the lower-left seven units, white with real alpha, and its rightmost
     * non-transparent column at seven units, so Minecraft gives it an advance of eight units.
     */
    private static void checkCell(BufferedImage sheet, int x0, int y0, int cellPx, String where) {
        int scale = cellPx / CELL_UNITS;
        int rightmost = -1;
        boolean art = false;
        for (int y = 0; y < cellPx; y++) {
            for (int x = 0; x < cellPx; x++) {
                int argb = sheet.getRGB(x0 + x, y0 + y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                if (y < scale) fail(where + ": its top unit is clear");
                if ((argb & 0xFFFFFF) != 0xFFFFFF) fail(where + ": its pixels are white");
                rightmost = Math.max(rightmost, x);
                art |= alpha > 1;
            }
        }
        assertTrue(art, where + " has art");
        int trimmed = rightmost + 1;
        assertEquals(7 * scale, trimmed, where + ": its width is pinned at seven units");
        // Minecraft's bitmap advance, from BitmapProvider: the trimmed width in units, plus one.
        assertEquals(
                CELL_UNITS,
                (int) (0.5 + trimmed * ((float) CELL_UNITS / cellPx)) + 1,
                where + " advance");
    }

    // ── The tables ──────────────────────────────────────────────────────

    @Test
    void theShippedTablesParse_andAreWhatTheGameLoads() throws IOException {
        EmojiTable table = real();

        assertFalse(table.rows().isEmpty());
        assertEquals(
                table.rows(),
                EmojiTable.get().rows(),
                "the game's own load reads the same rows, rather than falling back to none");
    }

    @Test
    void theNamesTheEmoteTestsUseAreDiscords() throws IOException {
        EmojiTable table = real();

        assertEquals(cps(0x1F642), table.byName("slight_smile").sequence());
        assertEquals(cps(0x1F604), table.byName("smile").sequence());
        assertEquals(cps(0x1F440), table.byName("eyes").sequence());
        assertEquals(cps(0x1F44D), table.byName("thumbsup").sequence());
        assertEquals(cps(0x1F468, 0x200D, 0x1F4BB), table.byName("man_technologist").sequence());
        assertEquals(table.byName("smile"), table.byName("SMILE"), "names fold");
    }

    @Test
    void aBareTextPresentationCharacterIsNoRow_onlyItsEmojiForm() throws IOException {
        EmojiTable table = real();

        for (int cp : new int[] {0x00A9, 0x00AE, 0x203C, 0x2122, 0x2764, '1', '#'}) {
            EmojiTable.Hit hit = table.longest(cps(cp), 0, Character.charCount(cp));
            assertNull(hit, "U+" + hex(cp));
        }
        EmojiTable.Hit heart = table.longest(cps(0x2764, VARIATION_SELECTOR), 0, 2);
        assertNotNull(heart);
        assertEquals("heart", heart.row().name());
    }

    @Test
    void aVetscordEmoteWinsANameOverDiscord_andComesFirst() throws IOException {
        EmojiTable table = EmojiTable.parse(stream("\tF400\tvetsheart eyes\n"), file("/emoji.tsv"));
        EmojiTable.Row eyes = table.byName("Eyes");

        assertTrue(eyes.custom());
        assertEquals(cps(0xF400), eyes.render());
        assertEquals("vetsheart", eyes.name());
        assertTrue(table.rows().get(0).custom(), "vetscord emotes come first");
        EmojiTable.Hit unicode = table.longest(cps(0x1F440), 0, 2);
        assertNotNull(unicode, "Discord's eyes still match as Unicode");
        assertFalse(unicode.row().custom());
    }

    @Test
    void aMalformedRowFailsTheWholeParse() {
        for (String bad :
                List.of(
                        "1F642\t1F642\n",
                        "1F642\t1F642\tsmile\textra\n",
                        "1f642\t1f642\tsmile\n",
                        "1F642\t1F642\tsm:ile\n",
                        "1F642\t1F642\tsmile  grin\n",
                        "1F468 200D 1F4BB\tE000\tbad_render\n",
                        "\tF000\tnot_a_custom_codepoint\n",
                        "\tF400\t\n",
                        "1F642\t1F642\ta\n1F642\t1F642\tb\n",
                        "1F642\t1F642\ta\n1F604\t1F604\tA\n")) {
            assertThrows(IllegalArgumentException.class, () -> EmojiTable.parse(stream(bad)), bad);
        }
    }

    @Test
    void commentsAndBlankLinesAreSkipped() throws IOException {
        EmojiTable table = EmojiTable.parse(stream("# a comment\n\n#\tF400\tcommented\n"));

        assertTrue(table.rows().isEmpty());
    }

    @Test
    void everyVetscordEmoteRowIsCustom_withItsOwnCodepoint() throws IOException {
        EmojiTable custom = EmojiTable.parse(file("/emotes.tsv"));
        Set<String> renders = new HashSet<>();

        for (EmojiTable.Row row : custom.rows()) {
            assertTrue(row.custom(), row.name() + ": emotes.tsv holds only vetscord emotes");
            assertTrue(renders.add(row.render()), row.name() + ": its codepoint is its own");
        }
    }

    // ── The private-use tripwire ────────────────────────────────────────

    @Test
    void everyPrivateUseCodepointIsInVetsmodsOwnRange() throws IOException {
        for (EmojiTable.Row row : real().rows()) {
            String what = row.custom() ? row.name() : row.sequence();
            row.sequence()
                    .codePoints()
                    .forEach(
                            cp ->
                                    assertFalse(
                                            isPrivateUse(cp),
                                            what + ": chat's PUA is never matched"));
            if (!row.drawable() || row.single()) continue;
            int cp = row.render().codePointAt(0);
            int first = row.custom() ? EmojiTable.CUSTOM_FIRST : EmojiTable.SEQUENCE_FIRST;
            int last = row.custom() ? EmojiTable.CUSTOM_LAST : EmojiTable.SEQUENCE_LAST;
            assertTrue(cp >= first && cp <= last, what + " U+" + hex(cp));
        }
        for (int cp : cells(json(EMOJI_FONT)).keySet()) {
            if (!isPrivateUse(cp)) continue;
            assertTrue(
                    cp >= EmojiTable.SEQUENCE_FIRST && cp <= EmojiTable.SEQUENCE_LAST,
                    "emoji.json U+" + hex(cp));
        }
    }

    @Test
    void vetsmodsRangeMissesThePillsTheSpoilersAndArethusa() {
        // Planes 15 and 16 (Arethusa) are above the BMP, where the range ends.
        assertTrue(EmojiTable.CUSTOM_LAST < 0xF8FF, "the range is in the BMP's private use area");
        assertTrue(EmojiTable.SEQUENCE_LAST < EmojiTable.CUSTOM_FIRST);
        for (char pill :
                new char[] {
                    PillCodec.LOWER_ALPHABET_BASE,
                    PillCodec.DIGIT_BASE,
                    PillCodec.UPPER_ALPHABET_BASE
                }) {
            assertTrue(pill + 0x100 < EmojiTable.SEQUENCE_FIRST, "U+" + hex(pill));
        }
        assertTrue(SpoilerCodec.SPOILER_START > EmojiTable.CUSTOM_LAST);
        assertTrue(SpoilerCodec.SPOILER_END > EmojiTable.CUSTOM_LAST);
    }

    // ── The font ────────────────────────────────────────────────────────

    @Test
    void everyGlyphTheTableDrawsHasACell() throws IOException {
        Set<Integer> cells = cells(json(EMOJI_FONT)).keySet();

        for (EmojiTable.Row row : real().rows()) {
            if (row.custom() || !row.drawable()) continue;
            row.render()
                    .codePoints()
                    .filter(cp -> !zeroAdvance(cp))
                    .forEach(
                            cp ->
                                    assertTrue(
                                            cells.contains(cp),
                                            row.sequence() + ": U+" + hex(cp) + " has a cell"));
        }
    }

    @Test
    void theSpaceProviderComesFirst_andDrawsTheSelectorAndTheTonesAsNothing() throws IOException {
        JsonObject space = providers(json(EMOJI_FONT)).get(0);

        assertEquals("space", space.get("type").getAsString());
        Map<Integer, Integer> advances = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : space.getAsJsonObject("advances").entrySet()) {
            String key = entry.getKey();
            assertEquals(1, key.codePointCount(0, key.length()), key);
            advances.put(key.codePointAt(0), entry.getValue().getAsInt());
        }
        Map<Integer, Integer> expected = new HashMap<>();
        expected.put(VARIATION_SELECTOR, 0);
        for (int tone = FIRST_TONE; tone <= LAST_TONE; tone++) {
            expected.put(tone, 0);
        }
        assertEquals(expected, advances);
    }

    @Test
    void everySheetsCellsAreEightUnitsWithTheWidthPinned() throws IOException {
        assertFalse(cells(json(EMOJI_FONT)).isEmpty());
    }

    @Test
    void unifontIsTheOnlyFallback_andTheLast() throws IOException {
        List<JsonObject> providers = providers(json(EMOJI_FONT));
        JsonObject last = providers.get(providers.size() - 1);

        assertEquals("reference", last.get("type").getAsString());
        assertEquals("minecraft:include/unifont", last.get("id").getAsString());
        assertEquals(
                1,
                providers.stream()
                        .filter(p -> p.get("type").getAsString().equals("reference"))
                        .count());
    }

    @Test
    void everyVetscordEmoteHasACellInTheEmoteFont() throws IOException {
        List<EmojiTable.Row> custom = EmojiTable.parse(file("/emotes.tsv")).rows();
        if (EmojiTableTest.class.getResource(EMOTE_FONT) == null) {
            assertEquals(List.of(), custom, "a vetscord emote needs emote.json to draw");
            return;
        }
        JsonObject font = json(EMOTE_FONT);
        Map<Integer, String> cells = cells(font);
        for (JsonObject provider : providers(font)) {
            assertEquals("bitmap", provider.get("type").getAsString(), "emote.json is art only");
        }
        for (EmojiTable.Row row : custom) {
            assertTrue(cells.containsKey(row.render().codePointAt(0)), row.name() + " has a cell");
        }
    }

    // ── The credits ─────────────────────────────────────────────────────

    @Test
    void creditsCarryTheWordingTheTermsRequire() throws IOException {
        String credits = new String(bytes("/retro/credits.txt"), StandardCharsets.UTF_8);
        for (String heading : CREDIT_HEADINGS) {
            assertTrue(credits.contains(heading), "credits.txt: " + heading);
        }
        for (String terms :
                List.of(
                        "SIL Open Font License, Version 1.1",
                        "MIT License",
                        "UNICODE LICENSE V3")) {
            assertTrue(credits.contains(terms), "credits.txt: " + terms);
        }
        String readme = Files.readString(Path.of("README.md"));
        for (String heading : CREDIT_HEADINGS) {
            assertTrue(readme.contains(heading), "README.md: " + heading);
        }
    }
}
