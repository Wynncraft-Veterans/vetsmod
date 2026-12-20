package org.wynnvets.chat;

import com.wynntils.utils.mc.McUtils;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.wynnvets.rendering.colors.AnimatedGradientSequence;

/**
 * Puts a mod-built chat line on the player's chat HUD. It wraps the line in Wynncraft's block style
 * for the chat width, counts the lines it renders for {@link Prepend}'s badge deduplication, and
 * displays it on the render thread. With no player the line is dropped.
 *
 * <p>While the line is displayed an internal-dispatch flag is set on that thread, so the chat hooks
 * it passes through don't log it, parse it, rewrite it or relay it. The flag is restored in a
 * {@code finally} block, which must stay: a display that threw would otherwise leave every later
 * line on the thread taken for the mod's own.</p>
 *
 * <p>{@link Prepend}'s state is confined to the render thread by {@link #dispatchBadged}, which
 * chooses the badge, applies the new-block reset and counts the lines inside one
 * {@code Minecraft.execute} task, so they keep the order of the tasks. {@code Minecraft.execute}
 * runs a task inline when it is called on the render thread outside any running task, and queues it
 * otherwise (from another thread, or from inside a task such as packet handling).</p>
 */
public final class LocalChatDispatch {

    private static final ThreadLocal<Boolean> INTERNAL_CHAT_DISPATCH =
            ThreadLocal.withInitial(() -> false);

    private LocalChatDispatch() {}

    /** Whether this thread is displaying a mod-built chat line. */
    public static boolean isInternalDispatch() {
        return Boolean.TRUE.equals(INTERNAL_CHAT_DISPATCH.get());
    }

    // ── Block-message wrapping ──────────────────────────────────────────

    /**
     * Wraps a message in Wynncraft's block-message style: continuation lines are
     * prefixed with the compact block indicator ({@code \uDAFF\uDFFC\uE001\uDB00\uDC06})
     * in the {@code chat/prefix} font, matching the visual style of server-wrapped
     * guild chat.
     *
     * <p>Uses {@link StringSplitter#splitLines(FormattedText, int, Style)}
     * to word-wrap to the current chat width.</p>
     *
     * @param message      the full message component (badge + body)
     * @param prependStyle the style for the continuation prefix (inherits colour from the badge)
     * @return the wrapped message with {@code \n}-separated lines
     */
    private static Component wrapBlockMessage(Component message, Style prependStyle) {
        Minecraft minecraft = McUtils.mc();
        Font font = minecraft.font;
        StringSplitter splitter = font.getSplitter();

        int chatWidth = ChatComponent.getWidth(minecraft.options.chatWidth().get());

        // Build the continuation prefix: block marker + space, styled like the badge
        Style continuationStyle = MessageBodyFormatter.CHAT_PREFIX_STYLE;
        TextColor prependColor = prependStyle.getColor();
        if (prependColor != null) {
            continuationStyle = continuationStyle.withColor(prependColor);
        }
        MutableComponent continuation =
                Component.literal(MessageBodyFormatter.GUILD_PREPEND_COMPACT)
                        .append(" ")
                        .setStyle(continuationStyle);

        List<FormattedText> lines = splitter.splitLines(message, chatWidth, message.getStyle());

        if (lines.size() <= 1) {
            return message;
        }

        MutableComponent wrapped = toComponent(lines.get(0));
        for (int i = 1; i < lines.size(); i++) {
            wrapped.append("\n");
            wrapped.append(continuation.copy()).append(toComponent(lines.get(i)));
        }
        return wrapped;
    }

    private static MutableComponent toComponent(FormattedText text) {
        MutableComponent result = Component.empty();
        text.visitUnbounded(
                (style, content) -> {
                    if (!content.isEmpty()) {
                        result.append(Component.literal(content).setStyle(style));
                    }
                    return java.util.Optional.empty();
                },
                Style.EMPTY);
        return result;
    }

    /**
     * Counts the number of rendered lines a component will occupy in chat and
     * updates {@link Prepend}'s badge deduplication counter.
     */
    private static void countRenderedLines(Component message) {
        Minecraft minecraft = McUtils.mc();
        int chatWidth = ChatComponent.getWidth(minecraft.options.chatWidth().get());
        int lineCount =
                ComponentRenderUtils.wrapComponents(message, chatWidth, minecraft.font).size();
        Prepend.addRenderedLines(lineCount);
    }

    /**
     * Counts a server line toward {@link Prepend}'s badge deduplication, so the full badge returns
     * after enough of them have scrolled the last one away. {@code ChatLogMixin} calls it for each
     * line its rewriters left on screen. A mod-built line is skipped, since its dispatch counted
     * it. A call from another thread is queued on the render thread.
     */
    public static void countServerLine(Component message) {
        if (isInternalDispatch()) {
            return;
        }
        Minecraft minecraft = McUtils.mc();
        if (minecraft.isSameThread()) {
            countRenderedLines(message);
        } else {
            minecraft.execute(() -> countRenderedLines(message));
        }
    }

    // ── Dispatch ───────────────────────────────────────────────────────

    /**
     * As {@link #dispatchToChat}, with the animated gradient context set. The context is not what
     * animates the line: {@link org.wynnvets.mixin.client.chat.AnimatedChatMixin AnimatedChatMixin}
     * wraps every new chat line without reading it, and the wrapper recolours only characters in a
     * marker colour.
     */
    public static void dispatchAnimatedChat(Component message, Style prependStyle) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) {
            return;
        }

        minecraft.execute(
                () -> {
                    if (minecraft.player != null) {
                        Component wrapped = wrapBlockMessage(message, prependStyle);
                        countRenderedLines(wrapped);
                        displayInternal(minecraft, wrapped, true);
                    }
                });
    }

    /**
     * Displays a line that already carries its badge, or has none. Safe from any thread.
     *
     * @param message      the full line
     * @param prependStyle the style of the markers on its continuation lines, usually the badge's
     */
    public static void dispatchToChat(Component message, Style prependStyle) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) {
            return;
        }

        minecraft.execute(
                () -> {
                    if (minecraft.player != null) {
                        Component wrapped = wrapBlockMessage(message, prependStyle);
                        countRenderedLines(wrapped);
                        displayInternal(minecraft, wrapped, false);
                    }
                });
    }

    /**
     * Displays a line that opens with {@code prepend}'s badge. Safe from any thread: the badge is
     * chosen on the render thread, in the same task that counts and displays the line. With no
     * player the dedup state is left alone.
     *
     * @param prepend  the badge to open the line with
     * @param body     the line after the badge
     * @param animated whether to set the animated gradient context
     *                 (see {@link #dispatchAnimatedChat})
     * @param newBlock whether to {@link Prepend#resetDedup()} first, so this line gets the full
     *                 badge
     */
    public static void dispatchBadged(
            Prepend prepend, Component body, boolean animated, boolean newBlock) {
        Minecraft minecraft = McUtils.mc();
        if (minecraft.player == null) {
            return;
        }

        minecraft.execute(
                () -> {
                    if (minecraft.player != null) {
                        if (newBlock) {
                            Prepend.resetDedup();
                        }
                        MutableComponent badge = prepend.get();
                        Component full = Component.empty().append(badge).append(body);
                        Component wrapped = wrapBlockMessage(full, badge.getStyle());
                        countRenderedLines(wrapped);
                        displayInternal(minecraft, wrapped, animated);
                    }
                });
    }

    /**
     * Displays {@code wrapped} with the internal-dispatch flag set, and, when {@code animated},
     * the animated gradient context. Both are restored in the {@code finally} block. Render
     * thread only, with a non-null player.
     */
    private static void displayInternal(Minecraft minecraft, Component wrapped, boolean animated) {
        boolean previous = INTERNAL_CHAT_DISPATCH.get();
        INTERNAL_CHAT_DISPATCH.set(true);
        if (animated) {
            AnimatedGradientSequence.beginAnimation(
                    AnimatedGradientSequence.effectiveDefaultStart(),
                    AnimatedGradientSequence.effectiveDefaultEnd(),
                    AnimatedGradientSequence.DEFAULT_CYCLE_TIME_MS);
        }
        try {
            minecraft.player.sendSystemMessage(wrapped);
        } finally {
            if (animated) {
                AnimatedGradientSequence.endAnimation();
            }
            INTERNAL_CHAT_DISPATCH.set(previous);
        }
    }
}
