package org.wynnvets.mixin.client.accessors;

import java.util.List;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads a slot widget's item tooltip back as lines, and sets the border and line layout of the
 * one {@link org.wynnvets.mixin.client.legacy.LegacySlotTooltipMixin LegacySlotTooltipMixin}
 * builds in its place.
 *
 * <p>{@link Tooltip#createForItem} splits the item's lines into a title (the first) and the
 * messages (the rest), and takes the border from the item's {@code tooltip_style}; nothing on
 * {@link Tooltip} gives the lines back or sets the border. Wynntils builds its tooltip the same
 * way and turns {@code splitLines} off, so a rebuilt one copies that too. The
 * {@code vetsmod$} prefix keeps the methods clear of Wynntils' own accessor on
 * {@link Tooltip}.</p>
 */
@Mixin(Tooltip.class)
public interface TooltipAccessor {

    @Accessor("title")
    Component vetsmod$getTitle();

    @Accessor("messages")
    List<Component> vetsmod$getMessages();

    @Accessor("splitLines")
    boolean vetsmod$getSplitLines();

    @Mutable
    @Accessor("splitLines")
    void vetsmod$setSplitLines(boolean splitLines);

    @Mutable
    @Accessor("style")
    void vetsmod$setStyle(Identifier style);
}
