package org.wynnvets.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.net.URI;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

/**
 * Pins which clicks {@link ClickSafety} leaves in a server's text: the ones that only offer, with a
 * command to run turned into one to send, wherever in the tree they sit.
 */
class ClickSafetyTest {

    /** The click left on the one part of a component that had {@code click}. */
    private static ClickEvent left(ClickEvent click) {
        Component text = Component.literal("x").setStyle(Style.EMPTY.withClickEvent(click));
        MutableComponent out = ClickSafety.withoutActions(text);
        assertEquals("x", out.getString());
        return out.getSiblings().getFirst().getStyle().getClickEvent();
    }

    @Test
    void clicksThatOnlyOfferAreKept() {
        for (ClickEvent click :
                new ClickEvent[] {
                    new ClickEvent.OpenUrl(URI.create("https://www.wynnvets.org/")),
                    new ClickEvent.SuggestCommand("/wv extras sudoku"),
                    new ClickEvent.CopyToClipboard("345 45 -1315")
                }) {
            assertEquals(click, left(click));
        }
    }

    @Test
    void aCommandToRunBecomesOneToSend() {
        assertEquals(
                new ClickEvent.SuggestCommand("/gu leave"),
                left(new ClickEvent.RunCommand("/gu leave")));
        assertEquals(
                new ClickEvent.SuggestCommand("/gu leave"),
                left(new ClickEvent.RunCommand("gu leave")),
                "Minecraft runs it without the slash too");
    }

    @Test
    void anyOtherClickIsDropped() {
        assertNull(left(new ClickEvent.ChangePage(2)));
        assertNull(left(null));
    }

    @Test
    void aClickIsFoundOnAParentAChildAndAnArgument() {
        ClickEvent run = new ClickEvent.RunCommand("/a");
        Style clicked = Style.EMPTY.withClickEvent(run);
        MutableComponent parent =
                Component.literal("parent ")
                        .setStyle(clicked)
                        .append(Component.literal("child "))
                        .append(
                                Component.translatableWithFallback(
                                        "no.such.key",
                                        "argument %s",
                                        Component.literal("here").setStyle(clicked)));

        MutableComponent out = ClickSafety.withoutActions(parent);

        assertEquals("parent child argument here", out.getString());
        out.visitUnbounded(
                (style, text) -> {
                    assertEquals(new ClickEvent.SuggestCommand("/a"), style.getClickEvent(), text);
                    return java.util.Optional.empty();
                },
                Style.EMPTY);
    }

    @Test
    void theRestOfAStyleIsKept() {
        HoverEvent hover = new HoverEvent.ShowText(Component.literal("why"));
        Style style =
                Style.EMPTY
                        .withColor(ChatFormatting.DARK_AQUA)
                        .withItalic(true)
                        .withHoverEvent(hover);
        MutableComponent out =
                ClickSafety.withoutActions(
                        Component.literal("a").setStyle(style).append(Component.literal("b")));
        for (Component part : out.getSiblings()) {
            assertEquals(style, part.getStyle(), "a child inherits it");
        }
        assertEquals(2, out.getSiblings().size());
    }
}
