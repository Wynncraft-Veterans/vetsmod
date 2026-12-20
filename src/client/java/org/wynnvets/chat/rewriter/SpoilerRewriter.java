package org.wynnvets.chat.rewriter;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.MessageBodyFormatter;
import org.wynnvets.chat.NickResolver;
import org.wynnvets.chat.Prepend;
import org.wynnvets.chat.spoiler.SpoilerCodec;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;

/**
 * Replaces the encoded spoilers of a line that no earlier rewriter took, from any channel, with
 * hoverable "[Spoiler]" labels. A line vetsmod builds itself gets its labels from
 * {@link org.wynnvets.chat.spoiler.SpoilerFormatter SpoilerFormatter}, through
 * {@link MessageBodyFormatter#formatMessageBody}.
 */
public final class SpoilerRewriter {

    private static final Style SPOILER_LABEL_STYLE = Style.EMPTY.withColor(ChatFormatting.GREEN);

    private SpoilerRewriter() {}

    /**
     * Rewrites a line that holds an encoded spoiler, unless {@code handleSpoilers} is off.
     *
     * @param component     the original chat component
     * @param messageString its plain text
     * @return {@code true} if it was rewritten, so the original must be cancelled
     */
    public static boolean tryRewrite(Component component, String messageString) {
        if (Boolean.FALSE.equals(VetsConfig.getTriState(VetsConfigKeys.HANDLE_SPOILERS))) {
            VetsLogger.debug("SpoilerRewriter: skipped — handleSpoilers config disabled");
            return false;
        }
        if (!SpoilerCodec.containsEncodedSpoiler(messageString)) {
            return false;
        }

        VetsLogger.debug(
                "SpoilerRewriter: rewriting message with encoded spoiler (len={})",
                messageString.length());
        MutableComponent result = rebuildWithDecodedSpoilers(component);
        LocalChatDispatch.dispatchToChat(result, Prepend.GUILD.blockIndicatorStyle());
        return true;
    }

    // ── Component rebuild ─────────────────────────────────────────────

    /**
     * Rebuilds the line. Where a fragment holds a whole spoiler, only the spoiler changes and every
     * other fragment keeps its style. A line the server wrapped, or whose spoiler is split between
     * fragments, goes to {@link #rebuildCrossFragmentSpoilers}.
     */
    private static MutableComponent rebuildWithDecodedSpoilers(Component component) {
        List<NickResolver.FlatPart> fragments = new ArrayList<>();
        NickResolver.flattenComponent(component, component.getStyle(), fragments);

        // A line the server wrapped always takes the cross-fragment path, which strips the
        // continuation markers: kept, they would get a second one when the line is wrapped again.
        boolean anySingleFragmentHasSpoiler = false;
        boolean hasServerWrapping = false;
        for (NickResolver.FlatPart frag : fragments) {
            if (SpoilerCodec.containsEncodedSpoiler(frag.text())) {
                anySingleFragmentHasSpoiler = true;
            }
            if (frag.text().contains("\n")) {
                hasServerWrapping = true;
            }
        }

        if (!anySingleFragmentHasSpoiler || hasServerWrapping) {
            VetsLogger.debug(
                    "SpoilerRewriter: using cross-fragment path (singleFrag={}, serverWrap={})",
                    anySingleFragmentHasSpoiler,
                    hasServerWrapping);
            return rebuildCrossFragmentSpoilers(fragments);
        }

        VetsLogger.debug(
                "SpoilerRewriter: using single-fragment fast path ({} fragments)",
                fragments.size());
        MutableComponent result = Component.empty();
        for (NickResolver.FlatPart frag : fragments) {
            if (!SpoilerCodec.containsEncodedSpoiler(frag.text())) {
                result.append(Component.literal(frag.text()).setStyle(frag.style()));
                continue;
            }

            int cursor = 0;
            String text = frag.text();
            while (cursor < text.length()) {
                int start = text.indexOf(SpoilerCodec.SPOILER_START, cursor);
                if (start < 0) {
                    result.append(Component.literal(text.substring(cursor)).setStyle(frag.style()));
                    break;
                }
                int end = text.indexOf(SpoilerCodec.SPOILER_END, start + 1);
                if (end < 0) {
                    result.append(Component.literal(text.substring(cursor)).setStyle(frag.style()));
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
                    result.append(
                            Component.literal(text.substring(cursor, emitEnd))
                                    .setStyle(frag.style()));
                }

                String encoded = text.substring(start + 1, end);
                String decoded = SpoilerCodec.decodeContent(encoded);
                Style hoverStyle =
                        SPOILER_LABEL_STYLE.withHoverEvent(
                                new HoverEvent.ShowText(Component.literal(decoded)));
                result.append(Component.literal("[Spoiler]").setStyle(hoverStyle));

                cursor = end + 1;
                // Skip wrapper suffix
                if (cursor < text.length() && text.charAt(cursor) == ']') {
                    cursor++;
                }
            }
        }
        return result;
    }

    /**
     * Keeps the fragments up to the first colon (badge, pill, name) and joins the text after it
     * into one body for {@link MessageBodyFormatter#formatMessageBody}, which strips the
     * continuation markers and so makes a split spoiler whole. The body loses its own colours,
     * clicks and hovers, an item's included. A line with no colon comes back unchanged.
     */
    private static MutableComponent rebuildCrossFragmentSpoilers(
            List<NickResolver.FlatPart> fragments) {
        MutableComponent result = Component.empty();

        // Find the colon that separates the prefix (rank/name) from the body.
        int colonFragIdx = -1;
        int colonInFrag = -1;
        for (int i = 0; i < fragments.size(); i++) {
            int pos = fragments.get(i).text().indexOf(':');
            if (pos >= 0) {
                colonFragIdx = i;
                colonInFrag = pos;
                break;
            }
        }

        if (colonFragIdx < 0) {
            // No colon found — pass through unchanged.
            for (NickResolver.FlatPart frag : fragments) {
                result.append(Component.literal(frag.text()).setStyle(frag.style()));
            }
            return result;
        }

        // Emit prefix fragments (before the colon fragment) as-is.
        for (int i = 0; i < colonFragIdx; i++) {
            result.append(
                    Component.literal(fragments.get(i).text()).setStyle(fragments.get(i).style()));
        }

        // Split the colon fragment: prefix up to and including ": ", body after.
        NickResolver.FlatPart colonFrag = fragments.get(colonFragIdx);
        int bodyStart = colonInFrag + 1;
        boolean hadSpace = false;
        if (bodyStart < colonFrag.text().length() && colonFrag.text().charAt(bodyStart) == ' ') {
            bodyStart++;
            hadSpace = true;
        }
        result.append(
                Component.literal(colonFrag.text().substring(0, bodyStart))
                        .setStyle(colonFrag.style()));
        // Ensure a space follows the colon even when the fragment boundary
        // falls right after ":" (Wynncraft often starts a new style there).
        if (!hadSpace) {
            result.append(Component.literal(" ").setStyle(colonFrag.style()));
        }

        // Accumulate body text from remaining fragments.
        StringBuilder bodyBuilder = new StringBuilder();
        bodyBuilder.append(colonFrag.text().substring(bodyStart));
        for (int i = colonFragIdx + 1; i < fragments.size(); i++) {
            bodyBuilder.append(fragments.get(i).text());
        }

        result.append(
                MessageBodyFormatter.formatMessageBody(
                        bodyBuilder.toString(), ChatUtils.RANK_STYLE));

        return result;
    }
}
