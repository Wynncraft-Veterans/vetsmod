package org.wynnvets.chat.spoiler;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.chat.emote.EmoteFormatter;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;

/**
 * Processes PUA-encoded spoiler blocks ({@code \uF600…\uF601}) in chat
 * messages, replacing them with hoverable "[Spoiler]" labels.
 */
public final class SpoilerFormatter {

    private static final Style SPOILER_LABEL_STYLE = Style.EMPTY.withColor(ChatFormatting.GREEN);

    private SpoilerFormatter() {}

    /**
     * Appends text to the parent component, replacing PUA-encoded spoiler
     * blocks with hoverable spoiler labels.  Non-spoiler segments are
     * appended as plain literals with the given style, with their emotes when
     * {@code emotes} is set ({@link org.wynnvets.chat.emote.EmoteFormatter#append
     * EmoteFormatter.append}); a spoiler's hover text never gets them.
     *
     * @param parent    the component to append to
     * @param text      the raw text that may contain PUA-encoded spoiler blocks
     * @param textStyle the style applied to non-spoiler text
     * @param emotes    whether to draw the non-spoiler text's emotes
     */
    public static void appendWithSpoilers(
            MutableComponent parent, String text, Style textStyle, boolean emotes) {
        if (Boolean.FALSE.equals(VetsConfig.getTriState(VetsConfigKeys.HANDLE_SPOILERS))) {
            appendPlain(parent, text, textStyle, emotes);
            return;
        }

        if (!SpoilerCodec.containsEncodedSpoiler(text)) {
            appendPlain(parent, text, textStyle, emotes);
            return;
        }

        VetsLogger.debug(
                "SpoilerFormatter: processing text with encoded spoiler (len={})", text.length());

        int cursor = 0;
        while (cursor < text.length()) {
            int start = text.indexOf(SpoilerCodec.SPOILER_START, cursor);
            if (start < 0) {
                appendPlain(parent, text.substring(cursor), textStyle, emotes);
                break;
            }
            int end = text.indexOf(SpoilerCodec.SPOILER_END, start + 1);
            if (end < 0) {
                appendPlain(parent, text.substring(cursor), textStyle, emotes);
                break;
            }

            // Strip [Spoiler: ] wrapper if present around the PUA block.
            int emitEnd = start;
            if (start >= SpoilerCodec.WRAPPER_PREFIX.length()
                    && text.startsWith(
                            SpoilerCodec.WRAPPER_PREFIX,
                            start - SpoilerCodec.WRAPPER_PREFIX.length())) {
                emitEnd = start - SpoilerCodec.WRAPPER_PREFIX.length();
            }
            if (emitEnd > cursor) {
                appendPlain(parent, text.substring(cursor, emitEnd), textStyle, emotes);
            }

            String encoded = text.substring(start + 1, end);
            String decoded = SpoilerCodec.decodeContent(encoded);
            Style hoverStyle =
                    SPOILER_LABEL_STYLE.withHoverEvent(
                            new HoverEvent.ShowText(Component.literal(decoded)));
            parent.append(Component.literal("[Spoiler]").setStyle(hoverStyle));

            cursor = end + 1;
            // Skip wrapper suffix
            if (cursor < text.length() && text.charAt(cursor) == ']') {
                cursor++;
            }
        }
    }

    private static void appendPlain(
            MutableComponent parent, String text, Style textStyle, boolean emotes) {
        if (emotes) {
            EmoteFormatter.append(parent, text, textStyle);
        } else {
            parent.append(Component.literal(text).setStyle(textStyle));
        }
    }
}
