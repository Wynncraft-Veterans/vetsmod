package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.InventoryKeyPressEvent;
import com.wynntils.mc.event.ItemTooltipRenderEvent;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.logging.VetsLogger;

/**
 * Sets item-context fields ({@link LegacyItemHandler#currentItemStack},
 * {@link LegacyItemHandler#currentItemHasFoil}) via the Wynntils event bus.
 *
 * <p>Subscribes at {@link EventPriority#NORMAL} to capture the item before any downstream
 * handler. Wynntils posts the event for container slots only, the slot the keyboard has
 * selected among them, which {@code LegacyHighlightMixin}'s mouse-only capture misses. Actual
 * tooltip modification is deferred to
 * {@link org.wynnvets.mixin.client.legacy.LegacySlotTooltipMixin LegacySlotTooltipMixin}, which
 * runs after the entire event chain and thus cannot be overwritten by later Wynntils handlers
 * (e.g. {@code onTooltipPreFinalize} at LOWEST). The item-stack tooltips outside containers
 * (chat items, for one) are recorded and rewritten by
 * {@link org.wynnvets.mixin.client.legacy.LegacyItemTooltipMixin LegacyItemTooltipMixin}.</p>
 */
public final class LegacyTooltipEventListener {

    private static final LegacyTooltipEventListener INSTANCE = new LegacyTooltipEventListener();

    private LegacyTooltipEventListener() {}

    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered LegacyTooltipEventHandler on Wynntils event bus");
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public void onItemTooltipRender(ItemTooltipRenderEvent event) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        // LegacyHighlightMixin records only the slot under the mouse; this event also fires for
        // the one the keyboard selected.
        ItemStack stack = event.getItemStack();
        if (stack != null && !stack.isEmpty()) LegacyItemHandler.setHoveredItem(stack);
    }

    /**
     * Detects when the Wynntils screenshot keybind is pressed in an inventory
     * screen.  Arms a short-lived latch consumed by the legacy screenshot handler so the
     * mixin can take its own screenshot after applying legacy modifications.  The latch is
     * armed only when the hovered slot holds a legacy item, because only then will the mixin
     * rewrite the tooltip and consume it; and it expires after about a second, so a press that
     * no tooltip pass picks up (such as the compare view, which bypasses the mixin) cannot
     * fire on a later, unrelated tooltip.
     *
     * <p>Wynntils processes this same event in {@code KeyBindManager} and
     * passes it to {@code ItemScreenshotFeature.onInventoryPress}, which
     * stores the slot for the next render frame.  By the time our tooltip
     * mixin runs, the physical key state may already
     * be released, so we capture the press here instead of polling.</p>
     */
    @SubscribeEvent
    public void onInventoryKeyPress(InventoryKeyPressEvent event) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        for (KeyMapping km : McUtils.options().keyMappings) {
            if (km.getName().contains("screenshotItem")) {
                if (km.matches(event.getKeyEvent())) {
                    SlotWidget hovered = event.getHoveredSlot();
                    Slot slot = hovered == null ? null : hovered.slot();
                    if (slot == null
                            || !slot.hasItem()
                            || !LegacyItemHandler.isLegacyItem(slot.getItem())) {
                        VetsLogger.debug(
                                "Screenshot keybind pressed over no legacy item; not latched");
                    } else {
                        LegacyItemHandler.notifyScreenshotKeyPressed();
                        VetsLogger.debug(
                                "Screenshot keybind press detected via InventoryKeyPressEvent");
                    }
                }
                return;
            }
        }
    }
}
