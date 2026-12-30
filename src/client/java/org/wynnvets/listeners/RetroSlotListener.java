package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.SlotRenderEvent;
import com.wynntils.mc.event.SlotWidgetExtractEvent;
import com.wynntils.utils.mc.McUtils;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.retro.render.RetroSlotValues;
import org.wynnvets.retro.render.RetroSlots;
import org.wynnvets.util.BetaCompat;

/**
 * Subscribes to Wynntils' {@link SlotWidgetExtractEvent.Pre} to paint retro's panel slots
 * ({@link RetroSlots#paintIfPanel}) before anything else draws on a slot.
 *
 * <p>{@link EventPriority#HIGHEST} puts the panel under Wynntils' highlights
 * ({@code ItemHighlightFeature}, at {@code HIGH}) and under {@link LegacyHighlightEventListener}
 * ({@code LOWEST}), and the slot's item is drawn after the event. {@code receiveCanceled} paints
 * a slot another listener cancels too (Wynntils' streamer mode hides some slots at
 * {@code HIGHEST}): cancelling hides the item, not the slot's frame in the container's
 * texture.</p>
 *
 * <p>{@link SlotWidgetExtractEvent.Post}, after the slot's item, draws a value retro's title
 * dropped ({@link RetroSlotValues#drawValue}).</p>
 */
public final class RetroSlotListener {

    private static final RetroSlotListener INSTANCE = new RetroSlotListener();

    private RetroSlotListener() {}

    public static void register() {
        // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
        // register INSTANCE alone and delete OldNames.
        WynntilsMod.registerEventListener(
                BetaCompat.hasNewEvent("SlotWidgetExtractEvent", "SlotRenderEvent")
                        ? INSTANCE
                        : new OldNames());
        // END PATCH(wynntils-beta7-compat)
        VetsLogger.debug("Registered RetroSlotListener on Wynntils event bus");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void onSlotExtractPre(SlotWidgetExtractEvent.Pre event) {
        RetroSlots.paintIfPanel(
                event.getGuiGraphics(),
                McUtils.screen(),
                event.getSlot(),
                event.itemX(),
                event.itemY());
    }

    @SubscribeEvent
    public void onSlotExtractPost(SlotWidgetExtractEvent.Post event) {
        RetroSlotValues.drawValue(
                event.getGuiGraphics(),
                McUtils.screen(),
                event.getSlot(),
                event.itemX(),
                event.itemY());
    }

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
    // delete this class.
    /** This listener under the event names Wynntils used up to beta.7. */
    public static final class OldNames {

        @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
        public void onSlotRenderPre(SlotRenderEvent.Pre event) {
            RetroSlots.paintIfPanel(
                    event.getGuiGraphics(),
                    McUtils.screen(),
                    event.getSlot(),
                    event.itemX(),
                    event.itemY());
        }

        @SubscribeEvent
        public void onSlotRenderPost(SlotRenderEvent.Post event) {
            RetroSlotValues.drawValue(
                    event.getGuiGraphics(),
                    McUtils.screen(),
                    event.getSlot(),
                    event.itemX(),
                    event.itemY());
        }
    }
    // END PATCH(wynntils-beta7-compat)
}
