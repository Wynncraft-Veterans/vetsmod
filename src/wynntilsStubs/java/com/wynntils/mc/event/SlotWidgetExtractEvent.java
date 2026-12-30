// BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete the
// whole src/wynntilsStubs source set.
package com.wynntils.mc.event;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.Event;

/** Compile-only stand-in for the event Wynntils called {@code SlotRenderEvent}. */
public abstract class SlotWidgetExtractEvent extends Event {
    public abstract GuiGraphicsExtractor getGuiGraphics();

    public abstract Slot getSlot();

    public abstract int itemX();

    public abstract int itemY();

    public abstract static class Pre extends SlotWidgetExtractEvent {}

    public abstract static class Post extends SlotWidgetExtractEvent {}
}
// END PATCH(wynntils-beta7-compat)
