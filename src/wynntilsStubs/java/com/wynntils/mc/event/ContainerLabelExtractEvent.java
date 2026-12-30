// BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete the
// whole src/wynntilsStubs source set.
package com.wynntils.mc.event;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.Event;

/** Compile-only stand-in for the event Wynntils called {@code ContainerLabelRenderEvent}. */
public abstract class ContainerLabelExtractEvent extends Event {
    public abstract AbstractContainerScreen<?> getScreen();

    public abstract static class ContainerLabel extends ContainerLabelExtractEvent {
        public abstract Component getContainerLabel();

        public abstract void setContainerLabel(Component containerLabel);
    }

    public abstract static class InventoryLabel extends ContainerLabelExtractEvent {
        public abstract Component getInventoryLabel();

        public abstract void setInventoryLabel(Component inventoryLabel);
    }
}
// END PATCH(wynntils-beta7-compat)
