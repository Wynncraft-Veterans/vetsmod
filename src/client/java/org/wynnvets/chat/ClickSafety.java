package org.wynnvets.chat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Takes the clicks that act at once out of text a server sent as a component, which may hold any
 * that Minecraft has.
 */
public final class ClickSafety {

    private ClickSafety() {}

    /**
     * Copies {@code text}, keeping the clicks that only offer: links, which Minecraft asks about,
     * a filled chat box and a copy to the clipboard. One that runs a command fills the chat box
     * with it instead, and any other is dropped.
     *
     * @param text a component from a server
     * @return the copy, which holds only literal text
     */
    public static MutableComponent withoutActions(Component text) {
        List<NickResolver.FlatPart> parts = new ArrayList<>();
        NickResolver.flattenComponent(text, Style.EMPTY, parts);
        MutableComponent out = Component.empty();
        for (NickResolver.FlatPart part : parts) {
            Style style = part.style();
            out.append(
                    Component.literal(part.text())
                            .setStyle(style.withClickEvent(offer(style.getClickEvent()))));
        }
        return out;
    }

    private static ClickEvent offer(ClickEvent click) {
        return switch (click) {
            case ClickEvent.OpenUrl url -> url;
            case ClickEvent.SuggestCommand suggest -> suggest;
            case ClickEvent.CopyToClipboard copy -> copy;
            case ClickEvent.RunCommand run ->
                    new ClickEvent.SuggestCommand(
                            run.command().startsWith("/") ? run.command() : "/" + run.command());
            case null, default -> null;
        };
    }
}
