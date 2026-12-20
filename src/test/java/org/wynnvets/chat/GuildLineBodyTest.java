package org.wynnvets.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link GuildLineBody#header} and {@link GuildLineBody#baseStyle}, the header and the
 * body style {@link org.wynnvets.chat.rewriter.GuildEmoteRewriter GuildEmoteRewriter} rebuilds a
 * native line with. The body is the server's own colour only when its plain fragments agree on
 * it. By the time a rewriter sees a native line, Wynntils' mention highlighting has split the
 * player's name out in its own colour, and taking that colour would paint the whole body.
 */
class GuildLineBodyTest {

    private static final String HEADER = "Rank Name: ";
    private static final Style HEADER_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_AQUA);
    private static final Style BODY = Style.EMPTY.withColor(ChatFormatting.AQUA);
    private static final Style MENTION = BODY.withColor(ChatFormatting.YELLOW);
    private static final Style FALLBACK = Style.EMPTY.withColor(ChatFormatting.WHITE);

    private static MutableComponent line(Component... body) {
        MutableComponent root =
                Component.empty().append(Component.literal(HEADER).setStyle(HEADER_STYLE));
        for (Component part : body) {
            root.append(part);
        }
        return root;
    }

    private static Style baseStyle(Component root) {
        return GuildLineBody.baseStyle(root, HEADER.length(), FALLBACK);
    }

    @Test
    void aHeader_endsInOneSpace_evenWhenTheServerWrappedTheLineAfterIt() {
        Component line = line(Component.literal("hello").setStyle(BODY));
        assertEquals(HEADER, GuildLineBody.header(line, HEADER.length()).getString());

        String name = "Rank Name:";
        Component wrapped =
                Component.empty()
                        .append(Component.literal(name).setStyle(HEADER_STYLE))
                        .append(Component.literal("\nhello").setStyle(BODY));
        assertEquals(HEADER, GuildLineBody.header(wrapped, name.length()).getString());
    }

    @Test
    void aBodyInOneStyle_keepsIt() {
        assertEquals(BODY, baseStyle(line(Component.literal("hello there").setStyle(BODY))));
    }

    @Test
    void aBodyWynntilsSplitForAMention_fallsBack_ratherThanTakingTheMentionColour() {
        Component root =
                line(
                        Component.literal("Steve").setStyle(MENTION),
                        Component.literal(" did you see this").setStyle(BODY));
        assertEquals(FALLBACK, baseStyle(root));
    }

    @Test
    void anInteractiveFragment_suchAsAnItemShare_doesNotCount() {
        Style item =
                Style.EMPTY
                        .withColor(ChatFormatting.LIGHT_PURPLE)
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("Item")));
        Component root =
                line(
                        Component.literal("look at ").setStyle(BODY),
                        Component.literal("[Item]").setStyle(item),
                        Component.literal(" nice").setStyle(BODY));
        assertEquals(BODY, baseStyle(root));
    }

    @Test
    void blankFragmentsDoNotCount() {
        Component root =
                line(
                        Component.literal(" ").setStyle(Style.EMPTY),
                        Component.literal("hello").setStyle(BODY));
        assertEquals(BODY, baseStyle(root));
    }

    @Test
    void aBodyWithNoPlainFragment_fallsBack() {
        assertEquals(FALLBACK, baseStyle(line()));
    }
}
