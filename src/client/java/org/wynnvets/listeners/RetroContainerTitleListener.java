package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.ContainerLabelExtractEvent;
import com.wynntils.mc.event.ContainerLabelRenderEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.retro.render.RetroContainerTitles;
import org.wynnvets.util.BetaCompat;

/**
 * Subscribes to Wynntils' {@link ContainerLabelExtractEvent.ContainerLabel}, which Wynntils posts
 * as a container screen draws its title, so retro can draw its own title there, and to the
 * {@link ContainerLabelExtractEvent.InventoryLabel} posted right after it, for the player
 * inventory's label.
 *
 * <p>{@link RetroContainerTitles#relabel} gives retro's label, deciding the screen first unless its
 * background already did ({@link org.wynnvets.mixin.client.retro.RetroContainerBackgroundMixin
 * RetroContainerBackgroundMixin}); the decision is what lets {@link RetroSlotListener} paint that
 * screen's slot fills. It sets no colour: Wynntils passes vanilla's label grey on.
 * {@link RetroContainerTitles#relabelInventory} then blanks the inventory's label on a screen that
 * keeps Wynncraft's. Default priority: no Wynntils feature listens to these events.</p>
 */
public final class RetroContainerTitleListener {

    private static final RetroContainerTitleListener INSTANCE = new RetroContainerTitleListener();

    private RetroContainerTitleListener() {}

    public static void register() {
        // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
        // register INSTANCE alone and delete OldNames.
        WynntilsMod.registerEventListener(
                BetaCompat.hasNewEvent("ContainerLabelExtractEvent", "ContainerLabelRenderEvent")
                        ? INSTANCE
                        : new OldNames());
        // END PATCH(wynntils-beta7-compat)
        VetsLogger.debug("Registered RetroContainerTitleListener on Wynntils event bus");
    }

    @SubscribeEvent
    public void onContainerLabel(ContainerLabelExtractEvent.ContainerLabel event) {
        event.setContainerLabel(
                RetroContainerTitles.relabel(event.getScreen(), event.getContainerLabel()));
    }

    @SubscribeEvent
    public void onInventoryLabel(ContainerLabelExtractEvent.InventoryLabel event) {
        event.setInventoryLabel(
                RetroContainerTitles.relabelInventory(
                        event.getScreen(), event.getInventoryLabel()));
    }

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
    // delete this class.
    /** This listener under the event names Wynntils used up to beta.7. */
    public static final class OldNames {

        @SubscribeEvent
        public void onContainerLabel(ContainerLabelRenderEvent.ContainerLabel event) {
            event.setContainerLabel(
                    RetroContainerTitles.relabel(event.getScreen(), event.getContainerLabel()));
        }

        @SubscribeEvent
        public void onInventoryLabel(ContainerLabelRenderEvent.InventoryLabel event) {
            event.setInventoryLabel(
                    RetroContainerTitles.relabelInventory(
                            event.getScreen(), event.getInventoryLabel()));
        }
    }
    // END PATCH(wynntils-beta7-compat)
}
