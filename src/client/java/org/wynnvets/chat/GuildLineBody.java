package org.wynnvets.chat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * A native guild chat line cut where its body starts, the offset
 * {@link GuildChatLine#parseServerLine} gives, for the rewriters that rebuild one:
 * {@link org.wynnvets.chat.rewriter.ServerGuildChatRewriter ServerGuildChatRewriter} and
 * {@link org.wynnvets.chat.rewriter.GuildEmoteRewriter GuildEmoteRewriter}. Each method flattens
 * the line through {@link NickResolver#flattenComponent}, and a fragment the offset falls inside
 * is split there.
 */
public final class GuildLineBody {

    private GuildLineBody() {}

    /**
     * The fragments before the body, each in its own resolved style, so the badge, pill and name
     * keep their fonts, colours and hovers. It always ends in a space: when the server wrapped the
     * line right after the name, the wrap stood for that space, and {@link #extract} strips it.
     *
     * @param root the original chat Component
     * @param bodyCharStart char offset in the flattened string where the body begins
     * @return the header
     */
    public static MutableComponent header(Component root, int bodyCharStart) {
        MutableComponent result = Component.empty();
        for (NickResolver.FlatPart part : parts(root, bodyCharStart, false)) {
            result.append(Component.literal(part.text()).setStyle(part.style()));
        }
        if (!result.getString().endsWith(" ")) result.append(" ");
        return result;
    }

    /**
     * The style the body's text is drawn in: the one style its fragments that are neither
     * interactive nor wrap structure share, so the server's body colour is kept. When they don't
     * share one it is {@code fallback}. Wynntils' mention highlighting, for one, has already split
     * the player's name out of a native line in its own colour by the time a rewriter sees it;
     * the rebuilt line passes Wynntils again, which highlights the name anew.
     *
     * @param root the original chat Component
     * @param bodyCharStart char offset in the flattened string where the body begins
     * @param fallback the style for a body with no such fragment, or whose fragments differ
     * @return the style
     */
    public static Style baseStyle(Component root, int bodyCharStart, Style fallback) {
        Style shared = null;
        for (NickResolver.FlatPart part : parts(root, bodyCharStart, true)) {
            if (isInteractive(part.style())
                    || part.text().isBlank()
                    || MessageBodyFormatter.isWrapStructure(part.text())) {
                continue;
            }
            if (shared == null) {
                shared = part.style();
            } else if (!shared.equals(part.style())) {
                return fallback;
            }
        }
        return shared != null ? shared : fallback;
    }

    /**
     * Extracts the message body from the original component tree, preserving
     * click and hover events from interactive elements (links, items).
     * Non-interactive text is processed through {@link MessageBodyFormatter#formatMessageBody}
     * for marker stripping and URL detection, and for its emotes when {@code emotes} is set.
     *
     * @param root           the original chat Component
     * @param bodyCharStart  char offset in the flattened string where the body begins
     * @param defaultStyle   style for non-interactive body text
     * @param emotes         whether non-interactive body text gets its emotes
     * @return a component containing the message body with preserved interactivity
     */
    public static MutableComponent extract(
            Component root, int bodyCharStart, Style defaultStyle, boolean emotes) {
        MutableComponent result = Component.empty();
        StringBuilder accumulated = new StringBuilder();

        for (NickResolver.FlatPart frag : parts(root, bodyCharStart, true)) {
            String text = frag.text();
            if (isInteractive(frag.style()) && !MessageBodyFormatter.isWrapStructure(text)) {
                if (accumulated.length() > 0) {
                    result.append(
                            MessageBodyFormatter.formatMessageBody(
                                    accumulated.toString(), defaultStyle, emotes));
                    accumulated.setLength(0);
                }
                result.append(Component.literal(text).setStyle(frag.style()));
            } else {
                accumulated.append(text);
            }
        }

        if (accumulated.length() > 0) {
            result.append(
                    MessageBodyFormatter.formatMessageBody(
                            accumulated.toString(), defaultStyle, emotes));
        }

        return result;
    }

    /** The flattened fragments before the body, or from it on, split at its start. */
    private static List<NickResolver.FlatPart> parts(
            Component root, int bodyCharStart, boolean body) {
        List<NickResolver.FlatPart> all = new ArrayList<>();
        NickResolver.flattenComponent(root, root.getStyle(), all);

        List<NickResolver.FlatPart> parts = new ArrayList<>();
        int charOffset = 0;
        for (NickResolver.FlatPart frag : all) {
            int fragEnd = charOffset + frag.text().length();
            int cut = Math.clamp(bodyCharStart - charOffset, 0, frag.text().length());
            String text = body ? frag.text().substring(cut) : frag.text().substring(0, cut);
            if (!text.isEmpty()) parts.add(new NickResolver.FlatPart(text, frag.style()));
            charOffset = fragEnd;
        }
        return parts;
    }

    private static boolean isInteractive(Style style) {
        return style.getClickEvent() != null || style.getHoverEvent() != null;
    }
}
