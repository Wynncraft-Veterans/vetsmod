package org.wynnvets.chat.emote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link EmoteResolver}: the pending segments {@link EmoteFormatter} builds become
 * emotes, or plain text again, and every other node is kept as it came, over the real
 * {@code emoji.tsv}. Lines are built as vetsmod builds them, through
 * {@link EmoteFormatter#append}, except where a test stands in for what wynnmod or the wrap does
 * to a line before it is resolved.
 */
class EmoteResolverTest {

    private static final Style BASE = Style.EMPTY.withColor(ChatFormatting.AQUA);
    private static final FontDescription EMOJI =
            new FontDescription.Resource(Identifier.parse("vetsmod:emoji"));

    private static String cps(int... codePoints) {
        StringBuilder text = new StringBuilder();
        for (int cp : codePoints) {
            text.appendCodePoint(cp);
        }
        return text.toString();
    }

    private static MutableComponent line(String body) {
        MutableComponent line = Component.empty();
        EmoteFormatter.append(line, body, BASE);
        return line;
    }

    private static MutableComponent pending(String text) {
        return unmarked(text + EmoteFormatter.MARKER);
    }

    /** Pending text without the joiner, as the first piece of a token the wrap split. */
    private static MutableComponent unmarked(String text) {
        return Component.literal(text).setStyle(BASE.withFont(EmoteFormatter.PENDING_FONT));
    }

    /** Every node of a tree, in document order, with the style it draws in. */
    private static List<Drawn> drawn(Component root) {
        List<Drawn> out = new ArrayList<>();
        collect(root, Style.EMPTY, out);
        return out;
    }

    private record Drawn(Component node, Style style) {}

    private static void collect(Component node, Style inherited, List<Drawn> out) {
        Style style = node.getStyle().applyTo(inherited);
        out.add(new Drawn(node, style));
        for (Component child : node.getSiblings()) {
            collect(child, style, out);
        }
    }

    /** The one node drawn in the emoji font. */
    private static Drawn glyph(Component root) {
        List<Drawn> glyphs =
                drawn(root).stream().filter(d -> EMOJI.equals(d.style().getFont())).toList();
        assertEquals(1, glyphs.size(), root.getString());
        return glyphs.get(0);
    }

    private static boolean anyPending(Component root) {
        return drawn(root).stream()
                .anyMatch(d -> EmoteFormatter.PENDING_FONT.equals(d.style().getFont()));
    }

    private static String hover(Style style) {
        HoverEvent event = style.getHoverEvent();
        assertNotNull(event);
        return ((HoverEvent.ShowText) event).value().getString();
    }

    @Test
    void aPendingTokenBecomesItsGlyph_inTheLinesColourWithItsHover() {
        Component resolved = EmoteResolver.resolve(line("hi :smile: there"));
        Drawn glyph = glyph(resolved);

        assertEquals("hi " + cps(0x1F604) + " there", resolved.getString());
        assertEquals(cps(0x1F604), glyph.node().getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.AQUA), glyph.style().getColor());
        assertEquals(":smile:\nNoto Emoji", hover(glyph.style()));
        assertFalse(anyPending(resolved));
    }

    @Test
    void aColonKeptApartBeforeAToken_isPlainTextAgain_andTheTokenStillResolves() {
        Component resolved = EmoteResolver.resolve(line("look: :smile: and look::smile:"));

        assertEquals("look: " + cps(0x1F604) + " and look:" + cps(0x1F604), resolved.getString());
        assertFalse(anyPending(resolved));
        assertFalse(resolved.getString().contains(EmoteFormatter.MARKER));
    }

    @Test
    void aTokenNoRowDraws_isTextAgain_withoutItsJoiner() {
        MutableComponent line = Component.empty().append(pending(":notanemote:"));
        Component resolved = EmoteResolver.resolve(line);

        assertEquals(":notanemote:", resolved.getString());
        assertFalse(anyPending(resolved));
        assertEquals(
                TextColor.fromLegacyFormat(ChatFormatting.AQUA),
                drawn(resolved).get(drawn(resolved).size() - 1).style().getColor());
    }

    @Test
    void aTokenTheWrapSplitAcrossALineBreak_stillResolves_whereItStarts() {
        // The wrap keeps each piece's style, and the joiner stays with the token's end.
        MutableComponent line =
                Component.empty()
                        .append(Component.literal("look ").setStyle(BASE))
                        .append(unmarked(":smi"))
                        .append(Component.literal("\n"))
                        .append(Component.literal("  "))
                        .append(pending("le: ok"));
        Component resolved = EmoteResolver.resolve(line);

        assertEquals("look " + cps(0x1F604) + "\n   ok", resolved.getString());
        assertFalse(anyPending(resolved));
    }

    @Test
    void pendingTextAGapWithoutALineBreakSplits_isNotJoined() {
        MutableComponent line =
                Component.empty()
                        .append(unmarked(":smi"))
                        .append(Component.literal(" "))
                        .append(pending("le:"));
        Component resolved = EmoteResolver.resolve(line);

        assertEquals(":smi le:", resolved.getString());
        assertFalse(anyPending(resolved));
    }

    @Test
    void segmentsARebuildMerged_eachResolve() {
        MutableComponent line =
                Component.empty()
                        .append(
                                Component.literal(
                                                ":smile:"
                                                        + EmoteFormatter.MARKER
                                                        + ":eyes:"
                                                        + EmoteFormatter.MARKER)
                                        .setStyle(BASE.withFont(EmoteFormatter.PENDING_FONT)));
        Component resolved = EmoteResolver.resolve(line);

        assertEquals(cps(0x1F604, 0x1F440), resolved.getString());
        long glyphs =
                drawn(resolved).stream().filter(d -> EMOJI.equals(d.style().getFont())).count();
        assertEquals(2, glyphs);
    }

    @Test
    void everyOtherNodeIsKeptAsTheSameObject_anObjectIncluded() {
        Component head =
                Component.object(
                        new AtlasSprite(
                                Identifier.parse("minecraft:gui"),
                                Identifier.parse("minecraft:hud/heart/full")));
        Component name = Component.literal("Salted").setStyle(BASE.withBold(true));
        MutableComponent line = Component.empty().append(head).append(name).append(": ");
        EmoteFormatter.append(line, ":eyes:", BASE);
        Component resolved = EmoteResolver.resolve(line);

        assertSame(head, resolved.getSiblings().get(0));
        assertSame(name, resolved.getSiblings().get(1));
        assertSame(line.getSiblings().get(2), resolved.getSiblings().get(2));
    }

    @Test
    void aGlyphIsNeverBold_evenInABoldLine() {
        MutableComponent line = Component.empty().setStyle(Style.EMPTY.withBold(true));
        EmoteFormatter.append(line, ":smile:", BASE);
        Drawn glyph = glyph(EmoteResolver.resolve(line));

        assertFalse(glyph.style().isBold());
    }

    @Test
    void aLineWithNothingPendingIsReturnedAsIs_soResolvingTwiceChangesNothing() {
        MutableComponent plain = Component.literal("no emotes here").setStyle(BASE);
        assertSame(plain, EmoteResolver.resolve(plain));

        Component once = EmoteResolver.resolve(line("hi :smile: and " + cps(0x1F642)));
        assertSame(once, EmoteResolver.resolve(once));
    }

    @Test
    void aSegmentWynnmodReplaced_isLeftAlone() {
        Component wynnmod =
                Component.literal("A")
                        .setStyle(
                                BASE.withFont(
                                        new FontDescription.Resource(
                                                Identifier.parse("wynnmod:texture"))));
        MutableComponent line = Component.empty().append(wynnmod);
        EmoteFormatter.append(line, " and :eyes:", BASE);
        Component resolved = EmoteResolver.resolve(line);

        assertSame(wynnmod, resolved.getSiblings().get(0));
        assertTrue(resolved.getString().endsWith(cps(0x1F440)), resolved.getString());
    }

    @Test
    void aSkinToneTokenDrawsTheTonedEmoji() {
        Component resolved = EmoteResolver.resolve(line(":thumbsup::skin-tone-3:"));
        Drawn glyph = glyph(resolved);

        assertEquals(cps(0x1F44D, 0x1F3FD), glyph.node().getString());
        assertEquals(":thumbsup::skin-tone-3:\nNoto Emoji", hover(glyph.style()));
    }

    @Test
    void aSequenceTokenDrawsItsStandIn() {
        Drawn glyph = glyph(EmoteResolver.resolve(line(":man_technologist:")));

        assertEquals(
                EmojiTable.get().byName("man_technologist").render(), glyph.node().getString());
    }
}
