package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.ItemTooltipRenderEvent;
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
 * handler. Wynntils' item screenshot is one, at {@code LOW}, and
 * {@link org.wynnvets.mixin.client.legacy.LegacyScreenshotMixin LegacyScreenshotMixin} rewrites it
 * for this item.</p>
 *
 * <p>Wynntils posts the event for container slots only, the slot the keyboard has
 * selected among them, which {@code LegacyHighlightMixin}'s mouse-only capture misses. Actual
 * tooltip modification is deferred to
 * {@link org.wynnvets.mixin.client.legacy.LegacySlotTooltipMixin LegacySlotTooltipMixin}, which
 * runs after the entire event chain and thus cannot be overwritten by later Wynntils handlers
 * (e.g. {@code BulkBuyFeature}'s, at {@code LOW}). The item-stack tooltips outside containers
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
}
