package org.wynnvets.rendering.colors;

import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;

/**
 * Draws its {@link #MARKER_COLOR} and {@link #GREY_MARKER_COLOR} characters in a moving two-colour
 * gradient, and passes every other character through. The font renderer calls {@link #accept} every
 * frame, so the gradient moves without a tick of its own.
 *
 * <p>{@link org.wynnvets.mixin.client.chat.AnimatedChatMixin AnimatedChatMixin} wraps every line
 * added to chat in one, built from {@link #effectiveDefaultStart()} and
 * {@link #effectiveDefaultEnd()}, so a builder animates text just by giving it a marker colour.
 * That pair is fixed when the line is wrapped, while the grey pair is read every frame, so of the
 * text already in chat, switching {@code colorBlindMode} recolours only the grey until the chat is
 * laid out again.</p>
 */
public class AnimatedGradientSequence implements FormattedCharSequence {

    /** Marks a character to animate in the pair this was built with. */
    public static final int MARKER_COLOR = 0x00DEAD;

    /** As {@link #MARKER_COLOR}, for the grey pair {@code /wv list} uses in its grey list. */
    public static final int GREY_MARKER_COLOR = 0x00DEAF;

    public static final int DEFAULT_START_COLOR = ShaderColorPalette.DARK_AQUA;
    public static final int DEFAULT_END_COLOR = 0xAADDFF;
    public static final int DEFAULT_GREY_START_COLOR = 0x888888;
    public static final int DEFAULT_GREY_END_COLOR = 0xBBBBBB;
    public static final int DEFAULT_CYCLE_TIME_MS = 3000;

    // CVD-friendly variants. The default cyan pair differs by ~5 units of
    // luminance (255 scale); for protan/deutan users the alternation
    // collapses to a single tone. Same cyan/blue family, ~90 units of
    // luminance delta — still subtle, but the shimmer is now perceptible.
    public static final int CV_DEFAULT_START_COLOR = 0x6699BB;
    public static final int CV_DEFAULT_END_COLOR = 0xDDF0FF;
    public static final int CV_GREY_START_COLOR = 0x666666;
    public static final int CV_GREY_END_COLOR = 0xCCCCCC;

    /** Start colour for the supporter shimmer, honouring {@code colorBlindMode}. */
    public static int effectiveDefaultStart() {
        return VetsConfig.get(VetsConfigKeys.COLOR_BLIND_MODE)
                ? CV_DEFAULT_START_COLOR
                : DEFAULT_START_COLOR;
    }

    /** End colour for the supporter shimmer, honouring {@code colorBlindMode}. */
    public static int effectiveDefaultEnd() {
        return VetsConfig.get(VetsConfigKeys.COLOR_BLIND_MODE)
                ? CV_DEFAULT_END_COLOR
                : DEFAULT_END_COLOR;
    }

    /** Start colour for the grey supporter shimmer {@code /wv list} gives supporters in its
     *  grey-coloured list, honouring {@code colorBlindMode}. */
    public static int effectiveGreyStart() {
        return VetsConfig.get(VetsConfigKeys.COLOR_BLIND_MODE)
                ? CV_GREY_START_COLOR
                : DEFAULT_GREY_START_COLOR;
    }

    /** End colour for the grey supporter shimmer {@code /wv list} gives supporters in its
     *  grey-coloured list, honouring {@code colorBlindMode}. */
    public static int effectiveGreyEnd() {
        return VetsConfig.get(VetsConfigKeys.COLOR_BLIND_MODE)
                ? CV_GREY_END_COLOR
                : DEFAULT_GREY_END_COLOR;
    }

    // ── Thread-local animation context ──────────────────────────────────

    /** Set and cleared but never read: every wrapper is built from the effective defaults. If the
     *  pair goes, keep the {@code finally} that clears it in
     *  {@link org.wynnvets.chat.LocalChatDispatch LocalChatDispatch}: it also restores the flag
     *  that marks a line as the mod's own. */
    private static final ThreadLocal<AnimConfig> CURRENT_CONFIG = new ThreadLocal<>();

    /** Records animation colours for this thread. Nothing reads them. */
    public static void beginAnimation(int startColor, int endColor, int cycleTimeMs) {
        CURRENT_CONFIG.set(new AnimConfig(startColor, endColor, cycleTimeMs));
    }

    /** Clears the thread-local animation context. */
    public static void endAnimation() {
        CURRENT_CONFIG.remove();
    }

    // ── Instance fields ─────────────────────────────────────────────────

    private final FormattedCharSequence delegate;
    private final int startColor;
    private final int endColor;
    private final int cycleTimeMs;

    /** Pre-computed count of marker characters (badge chars are excluded). */
    private final int animatedCharCount;

    public AnimatedGradientSequence(
            FormattedCharSequence delegate, int startColor, int endColor, int cycleTimeMs) {
        this.delegate = delegate;
        this.startColor = startColor;
        this.endColor = endColor;
        this.cycleTimeMs = cycleTimeMs;

        int[] count = {0};
        delegate.accept(
                (index, style, cp) -> {
                    if (isAnyMarker(style)) count[0]++;
                    return true;
                });
        this.animatedCharCount = count[0];
    }

    // ── FormattedCharSequence ───────────────────────────────────────────

    @Override
    public boolean accept(FormattedCharSink sink) {
        if (animatedCharCount == 0) {
            return delegate.accept(sink);
        }

        float time = (System.currentTimeMillis() % cycleTimeMs) / (float) cycleTimeMs;
        int[] animIdx = {0};

        return delegate.accept(
                (index, style, cp) -> {
                    if (isAnyMarker(style)) {
                        float charPhase =
                                animatedCharCount <= 1
                                        ? 0f
                                        : animIdx[0] / (float) (animatedCharCount - 1);

                        // Wave: the gradient slides across the text over time.
                        float phase = (charPhase + time) % 1.0f;
                        // Ping-pong so the gradient oscillates between the two colours.
                        float t = phase < 0.5f ? phase * 2.0f : 2.0f - phase * 2.0f;

                        int start, end;
                        if (isGreyMarker(style)) {
                            start = effectiveGreyStart();
                            end = effectiveGreyEnd();
                        } else {
                            start = startColor;
                            end = endColor;
                        }
                        int color = ColorMath.interpolateRgb(start, end, t);
                        style = style.withColor(TextColor.fromRgb(color));
                        animIdx[0]++;
                    }
                    return sink.accept(index, style, cp);
                });
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private static boolean isAnyMarker(Style style) {
        TextColor color = style.getColor();
        return color != null
                && (color.getValue() == MARKER_COLOR || color.getValue() == GREY_MARKER_COLOR);
    }

    private static boolean isGreyMarker(Style style) {
        TextColor color = style.getColor();
        return color != null && color.getValue() == GREY_MARKER_COLOR;
    }

    // ── Config record ───────────────────────────────────────────────────

    public record AnimConfig(int startColor, int endColor, int cycleTimeMs) {}
}
