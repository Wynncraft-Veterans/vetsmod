package org.wynnvets.chat.emote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link EmoteFormatter} and the {@link EmoteScanner} rules it applies, over the real
 * {@code emoji.tsv}: which text becomes a span, a stand-in or a pending segment, which stays
 * text, and how each span is styled. Two patterns are copied from other mods, so a change to
 * either shows here: Wynntils' end-of-header pattern, which a pending segment must not match,
 * and WynnExtras' hover-name pattern, which no hover may match.
 */
class EmoteFormatterTest {

    private static final Style BASE = Style.EMPTY.withColor(ChatFormatting.AQUA);
    private static final FontDescription EMOJI =
            new FontDescription.Resource(Identifier.parse("vetsmod:emoji"));

    /** Wynntils v5.0.0-beta.1, ChatMentionFeature, ChatCoordinatesFeature and others. */
    private static final Pattern END_OF_HEADER_PATTERN = Pattern.compile(".*:\\s?");

    /** WynnExtras origin/builder 839aeee, ChatClickMixin. */
    private static final Pattern HOVER_PLAYER_PATTERN =
            Pattern.compile("^([A-Za-z0-9_]{3,16})(?:\\n|$)");

    private static String cps(int... codePoints) {
        StringBuilder text = new StringBuilder();
        for (int cp : codePoints) {
            text.appendCodePoint(cp);
        }
        return text.toString();
    }

    private static List<Component> append(String text) {
        MutableComponent root = Component.empty();
        EmoteFormatter.append(root, text, BASE);
        return root.getSiblings();
    }

    private static Component only(String text) {
        List<Component> parts = append(text);
        assertEquals(1, parts.size(), text);
        return parts.get(0);
    }

    private static String hover(Component span) {
        HoverEvent event = span.getStyle().getHoverEvent();
        assertNotNull(event, span.getString() + " has a hover");
        return ((HoverEvent.ShowText) event).value().getString();
    }

    private static void assertSpan(Component span, String text, String hover) {
        assertEquals(text, span.getString());
        assertEquals(EMOJI, span.getStyle().getFont());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.AQUA), span.getStyle().getColor());
        assertEquals(hover, hover(span));
    }

    private static void assertText(String text) {
        assertFalse(EmoteFormatter.containsEmote(text), text);
        Component part = only(text);
        assertEquals(text, part.getString());
        assertEquals(BASE, part.getStyle(), text);
    }

    private static String renderOf(String name) {
        return EmojiTable.get().byName(name).render();
    }

    private static void assertStandIn(String glyph) {
        assertEquals(1, glyph.codePointCount(0, glyph.length()), glyph);
        int cp = glyph.codePointAt(0);
        assertTrue(cp >= EmojiTable.SEQUENCE_FIRST && cp <= EmojiTable.SEQUENCE_LAST);
    }

    // ── Unicode emoji ───────────────────────────────────────────────────

    @Test
    void aSingleEmojiKeepsItsOwnText_inTheEmojiFontAndTheLinesColour() {
        List<Component> parts = append("hi " + cps(0x1F642) + "!");

        assertEquals(3, parts.size());
        assertEquals("hi ", parts.get(0).getString());
        assertEquals(BASE, parts.get(0).getStyle());
        assertSpan(parts.get(1), cps(0x1F642), ":slight_smile:\nNoto Emoji");
        assertEquals("!", parts.get(2).getString());
    }

    @Test
    void aSingleTakesTheSelectorAfterIt() {
        assertSpan(only(cps(0x2B50, 0xFE0F)), cps(0x2B50, 0xFE0F), ":star:\nNoto Emoji");
        assertSpan(only(cps(0x2764, 0xFE0F)), cps(0x2764, 0xFE0F), ":heart:\nNoto Emoji");
    }

    @Test
    void aTonedEmojiIsOneSpan_ofItsOwnText() {
        String toned = cps(0x1F44D, 0x1F3FC);

        assertSpan(only(toned), toned, ":thumbsup_tone2:\nNoto Emoji");
    }

    @Test
    void anyOtherSequenceBecomesOneStandIn() {
        String technologist = cps(0x1F468, 0x200D, 0x1F4BB);
        Component span = only(technologist);

        assertStandIn(span.getString());
        assertSpan(span, renderOf("man_technologist"), ":man_technologist:\nNoto Emoji");
        assertSpan(only(cps(0x1F1FA, 0x1F1F8)), renderOf("flag_us"), ":flag_us:\nNoto Emoji");
        assertSpan(only(cps('1', 0xFE0F, 0x20E3)), renderOf("one"), ":one:\nNoto Emoji");
        assertStandIn(only(cps('1', 0xFE0F, 0x20E3)).getString());
    }

    @Test
    void aStandaloneTone_whichDiscordHasNoNameFor_isNamedByItsCodepoint() {
        Component span = only(cps(0x1F3FB));

        assertStandIn(span.getString());
        assertEquals("U+1F3FB\nNoto Emoji", hover(span));
        assertSpan(only(cps('1', 0x20E3)), renderOf("one"), "U+0031 U+20E3\nNoto Emoji");
    }

    @Test
    void aTextPresentationCharacterStaysText_untilASelectorFollowsIt() {
        assertText(cps(0x203C) + " " + cps(0x00A9) + " " + cps(0x00AE) + " " + cps(0x2122));
        assertText(cps(0x2764) + " 1 # *");
        assertSpan(only(cps(0x203C, 0xFE0F)), cps(0x203C, 0xFE0F), ":bangbang:\nNoto Emoji");
    }

    @Test
    void emoticonsStayText() {
        for (String emoticon : List.of(":)", ":(", ":D", ":P", ";)", ":'(", "<3", "xD", ":) :(")) {
            assertText(emoticon);
        }
    }

    @Test
    void privateUseTextIsUntouched() {
        assertText(cps(0xF000, 0xF3FF, 0xF400, 0xE001, 0xF600) + " :" + cps(0xF000) + ":");
    }

    // ── Tokens ──────────────────────────────────────────────────────────

    @Test
    void aKnownTokenBecomesAPendingSegment_whichTheResolverWillDraw() {
        List<Component> parts = append("hi :smile: there");

        assertEquals(3, parts.size());
        assertEquals("hi ", parts.get(0).getString());
        Component pending = parts.get(1);
        assertEquals(":smile:" + EmoteFormatter.MARKER, pending.getString());
        assertEquals(EmoteFormatter.PENDING_FONT, pending.getStyle().getFont());
        assertEquals(
                TextColor.fromLegacyFormat(ChatFormatting.AQUA), pending.getStyle().getColor());
        assertNull(pending.getStyle().getHoverEvent(), "the resolver gives it its hover");
        assertEquals(" there", parts.get(2).getString());
        assertTrue(EmoteFormatter.emittedAny());
    }

    @Test
    void tokensAreMatchedWhateverTheirCase() {
        assertEquals(":SMILE:" + EmoteFormatter.MARKER, only(":SMILE:").getString());
    }

    @Test
    void anUnknownName_aTimeAndABareColonPairStayText() {
        for (String text : List.of(":notanemote:", "12:30:45", "a::b", "::", ": smile :")) {
            assertText(text);
        }
    }

    @Test
    void aClosingColonReopensTheNextCandidate_andNoWordBoundaryIsNeeded() {
        List<Component> parts = append("x:zz:smile:");

        assertEquals(2, parts.size());
        assertEquals("x:zz", parts.get(0).getString());
        assertEquals(":smile:" + EmoteFormatter.MARKER, parts.get(1).getString());
        assertEquals(EmoteFormatter.PENDING_FONT, parts.get(1).getStyle().getFont());
    }

    @Test
    void aTokenFoundStartsTheSearchAfresh_soItsClosingColonOpensNothing() {
        // :b: is Discord's, so the token ends there and smile: has no opening colon.
        List<Component> parts = append("a:b:smile:");

        assertEquals(3, parts.size());
        assertEquals("a", parts.get(0).getString());
        assertEquals(":b:" + EmoteFormatter.MARKER, parts.get(1).getString());
        assertEquals("smile:", parts.get(2).getString());
    }

    @Test
    void aSkinToneTokenFoldsIntoTheTokenBeforeIt() {
        String token = ":thumbsup::skin-tone-3:";

        assertEquals(token + EmoteFormatter.MARKER, only(token).getString());
    }

    @Test
    void tokensAndUnicodeMix_eachInItsOwnPart() {
        List<Component> parts = append(cps(0x1F642) + ":eyes:" + cps(0x1F642));

        assertEquals(3, parts.size());
        assertEquals(EMOJI, parts.get(0).getStyle().getFont());
        assertEquals(EmoteFormatter.PENDING_FONT, parts.get(1).getStyle().getFont());
        assertEquals(EMOJI, parts.get(2).getStyle().getFont());
    }

    @Test
    void aNameGetsItsUnicodeEmoji_butNoTokens() {
        MutableComponent root = Component.empty();
        EmoteFormatter.appendName(root, cps(0x1F642) + ":smile:", BASE);
        List<Component> parts = root.getSiblings();

        assertEquals(2, parts.size());
        assertSpan(parts.get(0), cps(0x1F642), ":slight_smile:\nNoto Emoji");
        assertEquals(":smile:", parts.get(1).getString());
        assertEquals(BASE, parts.get(1).getStyle());
    }

    // ── What other mods read ────────────────────────────────────────────

    @Test
    void aPendingSegmentDoesNotEndAHeaderForWynntils() {
        assertTrue(END_OF_HEADER_PATTERN.matcher(":eyes:").matches(), "the bare token would");
        for (String token : List.of(":eyes:", ":smile:", ":thumbsup::skin-tone-3:")) {
            String segment = only(token).getString();
            assertFalse(END_OF_HEADER_PATTERN.matcher(segment).matches(), segment);
        }
    }

    @Test
    void aColonBeforeAnEmote_goesInAPendingSegment_soNoPartEndsAHeaderForWynntils() {
        String smile = cps(0x1F642);
        for (String text :
                List.of(
                        "hey Steve, look: " + smile + " nice",
                        "hey Steve, look: :eyes: cool",
                        "hey Steve, look:" + smile)) {
            for (Component part : append(text)) {
                String drawn = part.getString();
                assertFalse(END_OF_HEADER_PATTERN.matcher(drawn).matches(), text + " / " + drawn);
            }
        }

        List<Component> parts = append("look: " + smile);
        assertEquals(3, parts.size());
        assertEquals("look", parts.get(0).getString());
        assertEquals(BASE, parts.get(0).getStyle());
        assertEquals(": " + EmoteFormatter.MARKER, parts.get(1).getString());
        assertEquals(BASE.withFont(EmoteFormatter.PENDING_FONT), parts.get(1).getStyle());
        assertSpan(parts.get(2), smile, ":slight_smile:\nNoto Emoji");
    }

    @Test
    void aColonAfterTheLastEmoteStaysAsTheWholeLineWouldHaveIt() {
        String smile = cps(0x1F642);
        List<Component> parts = append(smile + " look:");
        assertEquals(2, parts.size());
        assertEquals(" look:", parts.get(1).getString());
        assertEquals(BASE, parts.get(1).getStyle());
    }

    @Test
    void noHoverReadsAsAPlayersNameToWynnExtras() {
        for (String text :
                List.of(
                        cps(0x1F642),
                        cps(0x1F3FB),
                        cps('1', 0x20E3),
                        cps(0x1F468, 0x200D, 0x1F4BB),
                        cps(0x1F44D, 0x1F3FC))) {
            String hover = hover(only(text));
            assertFalse(HOVER_PLAYER_PATTERN.matcher(hover).find(), hover);
            assertTrue(hover.startsWith(":") || hover.startsWith("U+"), hover);
        }
    }

    // ── Style ───────────────────────────────────────────────────────────

    @Test
    void aSpanIsNeverBold_sinceABoldGlyphAdvancesFurther() {
        Style bold = BASE.withBold(true).withItalic(true);
        MutableComponent root = Component.empty();
        EmoteFormatter.append(root, cps(0x1F642), bold);
        Style span = root.getSiblings().get(0).getStyle();

        assertFalse(span.isBold());
        assertTrue(span.isItalic(), "the rest of the line's style stays");
    }

    @Test
    void aRunWithNoEmoteIsOneLiteral_inItsOwnStyle() {
        assertText("just some text, nothing to draw");
        assertText("");
    }

    @Test
    void theGlyphForTheDumpIsTheRowsRender() {
        EmojiTable.Row technologist = EmojiTable.get().byName("man_technologist");

        assertEquals(technologist.render(), EmoteFormatter.glyph(technologist).getString());
        assertEquals(EMOJI, EmoteFormatter.glyph(technologist).getStyle().getFont());
    }

    // ── The pending font ────────────────────────────────────────────────

    @Test
    void thePendingFontDrawsTheJoinerAsNothing_andTheRestAsDefault() throws IOException {
        assertEquals(
                new FontDescription.Resource(Identifier.parse("vetsmod:emote_pending")),
                EmoteFormatter.PENDING_FONT);
        byte[] bytes;
        try (InputStream in =
                EmoteFormatterTest.class.getResourceAsStream(
                        "/assets/vetsmod/font/emote_pending.json")) {
            assertNotNull(in, "emote_pending.json is on the test classpath");
            bytes = in.readAllBytes();
        }
        for (byte b : bytes) {
            assertTrue(b >= 0, "emote_pending.json is ASCII, its joiner an escape");
        }
        JsonObject font =
                JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray providers = font.getAsJsonArray("providers");
        assertEquals(2, providers.size());
        JsonObject space = providers.get(0).getAsJsonObject();
        assertEquals("space", space.get("type").getAsString());
        JsonObject advances = space.getAsJsonObject("advances");
        assertEquals(1, advances.size());
        assertEquals(0, advances.get(EmoteFormatter.MARKER).getAsInt());
        JsonObject reference = providers.get(1).getAsJsonObject();
        assertEquals("reference", reference.get("type").getAsString());
        assertEquals("minecraft:default", reference.get("id").getAsString());
        assertEquals(cps(0x2060), EmoteFormatter.MARKER);
    }
}
