package org.wynnvets.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link TooltipRealigner}, on line shapes seen in item dumps. {@code [+5]} stands for
 * the offset glyph that moves 5 px, every other character is 10 px wide, and {@code =} is a
 * divider. The layouts are 100 px wide, so theirs is {@code [+45]=}.
 */
class TooltipRealignerTest {

    private static final Pattern OFFSET = Pattern.compile("\\[([+-]\\d+)]");

    /** A name line that makes a tooltip 120 px wide: 10 px more on each side. */
    private static final String WIDE_NAME = "Twelve chars";

    private static String encode(String shape) {
        return OFFSET.matcher(shape)
                .replaceAll(
                        m ->
                                Character.toString(
                                        TooltipRealigner.SPACE_BASE
                                                + Integer.parseInt(m.group(1))));
    }

    private static Component line(String shape) {
        MutableComponent line = Component.literal(encode(shape));
        return shape.contains("=")
                ? line.setStyle(Style.EMPTY.withFont(NewFormatRenderer.DIVIDER_FONT))
                : line;
    }

    private static int offset(int codePoint) {
        return codePoint - TooltipRealigner.SPACE_BASE;
    }

    private static int width(Component line) {
        return line.getString().codePoints().map(c -> c < 0x10000 ? 10 : offset(c)).sum();
    }

    /** Lays the body out under a name line and a blank line, and re-aligns the whole. */
    private static List<Component> realigned(String name, List<Component> body) {
        List<Component> lines = new ArrayList<>(List.of(line(name), Component.empty()));
        lines.addAll(body);
        TooltipRealigner.realign(lines, TooltipRealignerTest::width);
        return lines.subList(2, lines.size());
    }

    /** Checks what a line becomes in a tooltip that got 20 px wider, below the first divider. */
    private static void assertBelowDivider(String expected, String shape) {
        List<Component> body = List.of(line("[+45]="), line("Edge[+40]12"), line(shape));
        assertEquals(encode(expected), realigned(WIDE_NAME, body).get(2).getString(), shape);
    }

    /** Checks what a line becomes in a tooltip that got 20 px wider, above the first divider. */
    private static void assertAboveDivider(String expected, String shape) {
        List<Component> body = List.of(line(shape), line("[+45]="), line("Edge[+40]12"));
        assertEquals(encode(expected), realigned(WIDE_NAME, body).get(0).getString(), shape);
    }

    @Test
    void centredLinesMoveByHalf() {
        assertBelowDivider("[+10][+45]=", "[+45]=");
        assertBelowDivider("[+10][+15]Sealed.", "[+15]Sealed.");
        assertBelowDivider("[+10][+0]Ten chars.", "[+0]Ten chars.");
        assertBelowDivider("[+10][+35]...[+7]F[-17]", "[+35]...[+7]F[-17]");
        // Wynncraft's page dots: out to the key's icon first, then back to the dots.
        assertBelowDivider("[+10][+35][+48]F[-58]...", "[+35][+48]F[-58]...");
        // A row of skill numbers can end at the very edge, by its padding.
        assertBelowDivider("[+10][+9]0[+14]0[+14]0[+14]0[+9]", "[+9]0[+14]0[+14]0[+14]0[+9]");
    }

    @Test
    void rightAlignedTextMovesAllTheWay() {
        assertBelowDivider("Level[+30][+20]12", "Level[+30]12");
        assertBelowDivider("Level[-50][+80][+20]12", "Level[-50][+80]12");
        assertBelowDivider("[-1]*[+3]Level[+18][+20]12", "[-1]*[+3]Level[+18]12");
        assertBelowDivider("Speed[+20][+20]12*[-9][+9]", "Speed[+20]12*[-9][+9]");
        assertBelowDivider("[+20][+80]4@", "[+80]4@");
        assertAboveDivider("Health[+20][+20]12", "Health[+20]12");
    }

    @Test
    void leftAlignedLinesStay() {
        assertBelowDivider("Normal", "Normal");
        assertBelowDivider("Ten chars.", "Ten chars.");
        assertBelowDivider("Level[+20]12", "Level[+20]12");
        // Its icon hangs out to the left.
        assertBelowDivider("[-1]*[+3]Level", "[-1]*[+3]Level");
        // Reaches the edge, but with no gap wide enough to have a value after it.
        assertBelowDivider("*[+5]Level[+5]123", "*[+5]Level[+5]123");
        // Two columns of powders, padded to the edge.
        assertBelowDivider("Air[+20]Ice[+20]", "Air[+20]Ice[+20]");
    }

    @Test
    void aboveTheDividerASmallOrUnevenIndentStays() {
        assertAboveDivider("[+2]Recipes", "[+2]Recipes");
        assertAboveDivider("[+2][+1]Jeweling.[+4]", "[+2][+1]Jeweling.[+4]");
        assertAboveDivider("[+5][-4]$[+6]Price", "[+5][-4]$[+6]Price");
        assertAboveDivider("[+25]Sealed.", "[+25]Sealed.");
        assertAboveDivider("[+10][+15]Sealed.", "[+15]Sealed.");
        // Centred too: halving lost a pixel.
        assertAboveDivider("[+10][+14]Sealed.[+1]", "[+14]Sealed.[+1]");
    }

    @Test
    void theHeaderStays() {
        List<Component> lines =
                new ArrayList<>(
                        List.of(
                                line("[-4000]Bow[-4000]"),
                                line("[-16]*[+4]" + WIDE_NAME)
                                        .copy()
                                        .setStyle(
                                                Style.EMPTY.withFont(
                                                        NewFormatRenderer.EMBLEM_FRAME_FONT)),
                                line("[+38]Boxes[+12]"),
                                Component.empty(),
                                line("[+45]="),
                                line("Edge[+40]12")));
        TooltipRealigner.realign(lines, TooltipRealignerTest::width);
        assertEquals(encode("[+38]Boxes[+12]"), lines.get(2).getString());
        assertEquals(encode("[+9][+45]="), lines.get(4).getString());
    }

    @Test
    void aTooltipThatIsNotWiderOrHasNoDividerStays() {
        List<Component> body = List.of(line("[+45]="), line("Edge[+40]12"));
        assertEquals(body, realigned("Ten chars.", body));
        List<Component> plain = List.of(line("[+15]Sealed."), line("Edge[+40]12"));
        assertEquals(plain, realigned(WIDE_NAME, plain));
    }

    @Test
    void theLayoutWidthIsReadFromTheDividerAndTheRightEdge() {
        assertEquals(100, layoutWidth("[+45]=", "Edge[+40]12"));
        assertEquals(101, layoutWidth("[+45]=", "Edge[+41]12"));
        assertEquals(101, layoutWidth("[+45]=", "Edge[+41]12", "Loot[+41]34", "Ten chars."));
        assertEquals(100, layoutWidth("[+45]=", "Normal"), "nothing at the edge");
        assertEquals(0, layoutWidth("Edge[+40]12"), "no divider");
    }

    private static int layoutWidth(String... shapes) {
        List<Component> lines = List.of(shapes).stream().map(TooltipRealignerTest::line).toList();
        return TooltipRealigner.layoutWidth(lines, TooltipRealignerTest::width);
    }

    @Test
    void theTextKeepsItsStyles() {
        Style gold = Style.EMPTY.withColor(ChatFormatting.GOLD);
        Style gray = Style.EMPTY.withColor(ChatFormatting.GRAY);
        Component value =
                Component.empty()
                        .append(Component.literal(encode("Edge[+40]")).setStyle(gold))
                        .append(Component.literal("1").setStyle(gray))
                        .append(Component.literal("2").setStyle(gold));
        Component moved = realigned(WIDE_NAME, List.of(line("[+45]="), value)).get(1);
        assertEquals(
                List.of(
                        Component.literal(encode("Edge[+40]")).setStyle(gold),
                        Component.literal(encode("[+20]"))
                                .setStyle(Style.EMPTY.withFont(NewFormatRenderer.SPACE_FONT)),
                        Component.literal("1").setStyle(gray),
                        Component.literal("2").setStyle(gold)),
                moved.getSiblings());
    }
}
