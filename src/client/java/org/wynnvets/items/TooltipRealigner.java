package org.wynnvets.items;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Fits a rewritten new-format tooltip to its new width.
 *
 * <p>Wynncraft and Wynntils lay a tooltip out for its widest line. Offset glyphs
 * ({@link NewFormatRenderer#SPACE_FONT}) centre some lines and push the values to the right edge.
 * The name prefix and the LEGACY box can make the tooltip wider than that, which would leave all
 * of these too far left. {@link #realign} moves centred lines by half the extra width and
 * right-aligned values by all of it.</p>
 *
 * <h2>Telling the lines apart</h2>
 * <p>Nothing marks how a line is aligned, so it is read from its offsets:</p>
 * <ul>
 *   <li>The header, down to the first blank line, stays: it is placed beside the emblem.</li>
 *   <li>A line that ends at the right edge is right-aligned after its last gap of
 *       {@link #MIN_GAP} or more, or as a whole if it opens past the middle, as the reroll line
 *       does.</li>
 *   <li>From the first divider down, any other line that opens with an offset is centred.</li>
 *   <li>Above it are also left-aligned lines with a small indent: a price, or what an ingredient
 *       is for. There a line is centred only if it opens with more than {@link #MAX_INDENT} and
 *       has as much room on its other side.</li>
 *   <li>The rest is left-aligned, and stays.</li>
 * </ul>
 */
final class TooltipRealigner {

    /** The code point of the offset glyph that moves the cursor by 0; the one for n is n after. */
    // Package-private for unit tests. See TooltipRealignerTest.
    static final int SPACE_BASE = 0xD0000;

    /** The furthest an offset glyph moves the cursor, either way. */
    private static final int MAX_OFFSET = 4096;

    /** The widest indent of a left-aligned line: that of an ingredient's professions. */
    private static final int MAX_INDENT = 3;

    /** The least room Wynntils leaves between a label and its right-aligned value. */
    private static final int MIN_GAP = 8;

    private TooltipRealigner() {}

    /**
     * Re-aligns the lines in place if the tooltip has become wider than its layout. A tooltip
     * without a divider is plain text, and is left as it is.
     *
     * @param width measures a line, as {@code Font.width} does
     */
    static void realign(List<Component> lines, ToIntFunction<Component> width) {
        int layout = layoutWidth(lines, width);
        if (layout == 0) return;
        int extra = lines.stream().mapToInt(width).max().orElse(0) - layout;
        if (extra <= 0) return;
        boolean belowDivider = false;
        for (int i = headerEnd(lines); i < lines.size(); i++) {
            Component line = lines.get(i);
            belowDivider |= isDivider(line);
            lines.set(i, realigned(line, belowDivider, layout, extra, width.applyAsInt(line)));
        }
    }

    /**
     * Returns the width the tooltip was laid out for, or 0 if it has no divider. A divider is
     * always centred, so twice its offset plus its own width gives the layout's width. Halving
     * may have lost a pixel, and the right-aligned lines, which end at the very edge, tell.
     */
    static int layoutWidth(List<Component> lines, ToIntFunction<Component> width) {
        for (Component line : lines) {
            if (!isDivider(line)) continue;
            int even = Offsets.of(line).lead() + width.applyAsInt(line);
            int[] ends = lines.stream().filter(l -> !isDivider(l)).mapToInt(width).toArray();
            return count(ends, even + 1) > count(ends, even) ? even + 1 : even;
        }
        return 0;
    }

    private static int count(int[] ends, int edge) {
        int count = 0;
        for (int end : ends) if (end == edge) count++;
        return count;
    }

    private static boolean isDivider(Component line) {
        return NewFormatRenderer.containsFont(line, NewFormatRenderer.DIVIDER_FONT);
    }

    /** Returns the index of the blank line under the header, or the line count without one. */
    private static int headerEnd(List<Component> lines) {
        int i = Math.max(0, NewFormatRenderer.findNameLine(lines));
        while (i < lines.size() && !lines.get(i).getString().isBlank()) i++;
        return i;
    }

    private static Component realigned(
            Component line, boolean belowDivider, int layout, int extra, int end) {
        Offsets offsets = Offsets.of(line);
        int lead = offsets.lead();
        if (end == layout) {
            if (lead > layout / 2) return insertSpace(line, 0, extra);
            if (lead <= MAX_INDENT && offsets.valueAt() > 0) {
                return insertSpace(line, offsets.valueAt(), extra);
            }
        }
        boolean centred =
                belowDivider
                        ? offsets.leads() || isDivider(line)
                        : lead > MAX_INDENT && Math.abs(lead + end - layout) <= 1;
        return centred ? insertSpace(line, 0, extra / 2) : line;
    }

    /** Returns a copy of the line, moved by {@code pixels} from index {@code at} of its text on. */
    private static Component insertSpace(Component line, int at, int pixels) {
        MutableComponent copy = Component.empty();
        int[] start = {0};
        line.visitUnbounded(
                (Style style, String text) -> {
                    int split = at - start[0];
                    start[0] += text.length();
                    if (split >= 0 && split < text.length()) {
                        if (split > 0) {
                            String before = text.substring(0, split);
                            copy.append(Component.literal(before).setStyle(style));
                        }
                        copy.append(NewFormatRenderer.space(pixels));
                        text = text.substring(split);
                    }
                    copy.append(Component.literal(text).setStyle(style));
                    return Optional.empty();
                },
                Style.EMPTY);
        return copy;
    }

    /**
     * What a line's offset glyphs say of its alignment. Neighbouring offsets count as their sum,
     * since Wynncraft goes back to the left edge and out again where Wynntils makes one step.
     *
     * @param leads whether the line opens with an offset, of 0 or more
     * @param lead the offset it opens with, or 0
     * @param valueAt the index of the text after the last gap of {@link #MIN_GAP} or more, or -1
     *     if there is no such gap or nothing is drawn after it
     */
    private record Offsets(boolean leads, int lead, int valueAt) {

        private static Offsets of(Component line) {
            String text = line.getString();
            int lead = 0;
            int gap = 0;
            int valueAt = -1;
            boolean drawn = false;
            boolean opens = false;
            for (int i = 0; i < text.length(); ) {
                int codePoint = text.codePointAt(i);
                int offset = codePoint - SPACE_BASE;
                if (Math.abs(offset) <= MAX_OFFSET) {
                    gap += offset;
                    opens |= !drawn;
                } else {
                    if (!drawn) lead = gap;
                    else if (gap >= MIN_GAP) valueAt = i;
                    drawn = true;
                    gap = 0;
                }
                i += Character.charCount(codePoint);
            }
            return new Offsets(opens && lead >= 0, lead, gap >= MIN_GAP ? -1 : valueAt);
        }
    }
}
