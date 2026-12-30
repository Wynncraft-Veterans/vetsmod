// BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete the
// whole src/wynntilsStubs source set.
package com.wynntils.mc.event;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Compile-only stand-in for the event Wynntils called {@code ItemTooltipRenderEvent}. */
public abstract class ItemTooltipExtractEvent extends Event {
    public abstract ItemStack getItemStack();
}
// END PATCH(wynntils-beta7-compat)
