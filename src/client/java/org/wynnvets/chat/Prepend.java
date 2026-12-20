package org.wynnvets.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * The badges a chat line can open with. Heavily inspired by pixlze's guild-api.
 *
 * <p>A badge used again within {@value #MAX_LINES_BEFORE_REBADGE} chat lines is drawn as a compact
 * block indicator, as Wynncraft does for its own guild chat.</p>
 *
 * <p>That state is static and for the render thread only: pass the {@code Prepend} to
 * {@link LocalChatDispatch#dispatchBadged}, which picks the badge there. {@link #get()} advances
 * the state, so call it only for a badge that is drawn; {@link #blockIndicatorStyle()} reads a
 * badge's style without touching it.</p>
 */
public enum Prepend {
    DEFAULT(
            buildDefaultBadge(),
            Component.literal("󏿼󐀆")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.GOLD)
                                    .withoutShadow())),
    GUILD(
            Component.literal("\uDAFF\uDFFC\uE006\uDAFF\uDFFF\uE002\uDAFF\uDFFE")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.AQUA)
                                    .withoutShadow()),
            Component.literal("\uDAFF\uDFFC\uE001\uDB00\uDC06")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.AQUA)
                                    .withoutShadow())),
    GUILD_HONOURARY(
            Component.literal("\uDAFF\uDFFC\uE013\uDAFF\uDFFF\uE002\uDAFF\uDFFE")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.BLUE)
                                    .withoutShadow()),
            Component.literal("\uDAFF\uDFFC\uE001\uDB00\uDC06")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.BLUE)
                                    .withoutShadow())),
    /** The {@code /v} staff-channel badge: {@link #GUILD}'s glyphs in red, deduplicated apart
     *  from it, so a {@code /v} line after a guild line still gets its full badge. */
    STAFF_CHANNEL(
            Component.literal("\uDAFF\uDFFC\uE006\uDAFF\uDFFF\uE002\uDAFF\uDFFE")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.RED)
                                    .withoutShadow()),
            Component.literal("\uDAFF\uDFFC\uE001\uDB00\uDC06")
                    .append(" ")
                    .setStyle(
                            Style.EMPTY
                                    .withFont(
                                            new FontDescription.Resource(
                                                    Identifier.parse("chat/prefix")))
                                    .withColor(ChatFormatting.RED)
                                    .withoutShadow())),
    EMPTY(Component.empty());

    private static final int MAX_LINES_BEFORE_REBADGE = 18;
    private static final String DEFAULT_PREFIX = "\uDAFF\uDFFC\uE008\uDAFF\uDFFF\uE002\uDAFF\uDFFE";
    private static final String DEFAULT_PILL_FRAME_OPEN = "\uE010\u2064";
    private static final String DEFAULT_PILL_FRAME_SEGMENT = "\uE00F\uE012";
    private static final String DEFAULT_PILL_FRAME_CLOSE = "\uE011";

    private static Prepend lastPrepend = null;
    private static int linesSinceBadge = 0;

    private final MutableComponent badge;
    private final MutableComponent blockIndicator;

    Prepend(MutableComponent badge) {
        this.badge = badge;
        this.blockIndicator = badge;
    }

    Prepend(MutableComponent badge, MutableComponent blockIndicator) {
        this.badge = badge;
        this.blockIndicator = blockIndicator;
    }

    /**
     * This badge, or its compact block indicator when the same badge was drawn within the last
     * {@value #MAX_LINES_BEFORE_REBADGE} lines. Every call counts as a drawn badge; for the style
     * alone, use {@link #blockIndicatorStyle()}.
     *
     * @return a fresh copy
     */
    public MutableComponent get() {
        if (this == lastPrepend && linesSinceBadge < MAX_LINES_BEFORE_REBADGE) {
            return blockIndicator.copy();
        }
        lastPrepend = this;
        linesSinceBadge = 0;
        return badge.copy();
    }

    /**
     * The style of this prepend's compact block indicator: the {@code chat/prefix} font and the
     * badge colour, without shadow ({@link #EMPTY}'s is empty). Unlike {@link #get()}, it never
     * touches the dedup state.
     *
     * @return the indicator's root style
     */
    public Style blockIndicatorStyle() {
        return blockIndicator.getStyle();
    }

    /** Counts {@code lines} newly rendered chat lines toward the deduplication. */
    public static void addRenderedLines(int lines) {
        linesSinceBadge += lines;
    }

    /**
     * Makes the next {@link #get()} on any badge return the full one, whatever was drawn recently.
     * Call it at the start of a command response, to set it apart from the one before it.
     */
    public static void resetDedup() {
        lastPrepend = null;
        linesSinceBadge = 0;
    }

    private static MutableComponent buildDefaultBadge() {
        Style rootStyle = Style.EMPTY.withColor(ChatFormatting.GOLD).withoutShadow();
        Style prefixStyle =
                Style.EMPTY
                        .withFont(new FontDescription.Resource(Identifier.parse("chat/prefix")))
                        .withColor(ChatFormatting.GOLD)
                        .withoutShadow();
        Style pillFrameStyle = Style.EMPTY.withColor(ChatFormatting.GOLD).withoutShadow();
        Style pillTextStyle = Style.EMPTY.withColor(ChatFormatting.DARK_GRAY).withoutShadow();

        MutableComponent badge = Component.empty().setStyle(rootStyle);
        badge.append(Component.literal(DEFAULT_PREFIX).setStyle(prefixStyle));
        badge.append(Component.literal(" ").setStyle(pillFrameStyle));
        badge.append(Component.literal(DEFAULT_PILL_FRAME_OPEN).setStyle(pillFrameStyle));

        appendDefaultPillGlyph(badge, '\uE055', pillFrameStyle, pillTextStyle);
        appendDefaultPillGlyph(badge, '\uE044', pillFrameStyle, pillTextStyle);
        appendDefaultPillGlyph(badge, '\uE053', pillFrameStyle, pillTextStyle);
        appendDefaultPillGlyph(badge, '\uE052', pillFrameStyle, pillTextStyle);
        appendDefaultPillGlyph(badge, '\uE04C', pillFrameStyle, pillTextStyle);
        appendDefaultPillGlyph(badge, '\uE04E', pillFrameStyle, pillTextStyle);
        appendDefaultPillGlyph(badge, '\uE043', pillFrameStyle, pillTextStyle);

        badge.append(Component.literal(DEFAULT_PILL_FRAME_CLOSE).setStyle(pillFrameStyle));
        badge.append(Component.literal(" ").setStyle(pillFrameStyle));
        return badge;
    }

    private static void appendDefaultPillGlyph(
            MutableComponent target, char glyph, Style frameStyle, Style textStyle) {
        target.append(Component.literal(DEFAULT_PILL_FRAME_SEGMENT).setStyle(frameStyle));
        target.append(Component.literal(String.valueOf(glyph)).setStyle(textStyle));
    }
}
