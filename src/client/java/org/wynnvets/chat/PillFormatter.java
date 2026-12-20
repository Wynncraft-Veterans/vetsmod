package org.wynnvets.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.wynnvets.rendering.colors.AnimatedGradientSequence;
import org.wynnvets.rendering.colors.GradientTextBuilder;

/**
 * Colours a rank pill built by {@link PillCodec#encodeRemote(String)}.
 *
 * <p>The caller says whether the sender is a supporter. A supporter's pill takes the animation
 * marker colour while {@code showSupporterGlints} is on, and
 * {@link org.wynnvets.mixin.client.chat.AnimatedChatMixin AnimatedChatMixin} turns that into the
 * moving gradient at render time. Every other pill takes the flat base style.</p>
 */
public final class PillFormatter {

    private PillFormatter() {}

    /**
     * Styles one pill, in the default font.
     *
     * @param pillText    the encoded pill, or a plain label, which no caller passes today
     * @param username    unused
     * @param baseStyle   the style, whose colour a supporter's pill replaces
     * @param isSupporter whether the sender is a supporter
     * @return the pill
     */
    public static MutableComponent formatPill(
            String pillText, String username, Style baseStyle, boolean isSupporter) {
        // ── Supporter ──────────────────────────────────────────────────
        if (isSupporter
                && org.wynnvets.config.VetsConfig.get(
                        org.wynnvets.config.VetsConfigKeys.SHOW_SUPPORTER_GLINTS)) {
            if (containsCustomFontGlyph(pillText)) {
                // One component for the whole pill: a per-character gradient would split the
                // frame glyphs from the letters they sit behind.
                return Component.literal(pillText)
                        .setStyle(
                                baseStyle
                                        .withColor(
                                                TextColor.fromRgb(
                                                        AnimatedGradientSequence.MARKER_COLOR))
                                        .withoutShadow());
            }

            // A plain-text label has no frame to split, so it is marked per character.
            return GradientTextBuilder.linear(
                    pillText,
                    AnimatedGradientSequence.MARKER_COLOR,
                    AnimatedGradientSequence.MARKER_COLOR,
                    baseStyle);
        }

        // ── Default → flat style ──────────────────────────────────────
        if (containsCustomFontGlyph(pillText)) {
            return Component.literal(pillText).setStyle(baseStyle.withoutShadow());
        }
        return Component.literal(pillText).setStyle(baseStyle);
    }

    /** Whether any codepoint of {@code text} is {@link PillCodec#isCustomGlyph glyph art}. */
    private static boolean containsCustomFontGlyph(String text) {
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            if (PillCodec.isCustomGlyph(codePoint)) {
                return true;
            }
            index += Character.charCount(codePoint);
        }
        return false;
    }
}
