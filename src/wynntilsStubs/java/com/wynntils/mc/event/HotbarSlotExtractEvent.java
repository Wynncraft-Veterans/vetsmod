// BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete the
// whole src/wynntilsStubs source set.
package com.wynntils.mc.event;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Compile-only stand-in for the event Wynntils called {@code HotbarSlotRenderEvent}. */
public abstract class HotbarSlotExtractEvent extends Event {
    public abstract GuiGraphicsExtractor getGuiGraphics();

    public abstract ItemStack getItemStack();

    public abstract int getX();

    public abstract int getY();

    public abstract static class Post extends HotbarSlotExtractEvent {}
}
// END PATCH(wynntils-beta7-compat)
