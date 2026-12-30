package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.HotbarSlotExtractEvent;
import com.wynntils.mc.event.HotbarSlotRenderEvent;
import com.wynntils.mc.event.SlotRenderEvent;
import com.wynntils.mc.event.SlotWidgetExtractEvent;
import com.wynntils.utils.mc.McUtils;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.retro.render.RetroSlotIcons;
import org.wynnvets.util.BetaCompat;

/**
 * Subscribes to Wynntils' {@link SlotWidgetExtractEvent.Post} and
 * {@link HotbarSlotExtractEvent.Post} to draw over a slot's item what its stub cannot say while
 * the retro pack is live ({@link RetroSlotIcons}): an unidentified gear box's type, a mastery
 * tome's type and glint, and the Ability Tree button's glint. Both are posted after the slot's
 * item is drawn, where Wynntils' own {@code UnidentifiedItemIconFeature} draws its icon, which
 * retro turns off.
 */
public final class RetroSlotIconListener {

    private static final RetroSlotIconListener INSTANCE = new RetroSlotIconListener();

    private RetroSlotIconListener() {}

    public static void register() {
        // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
        // register INSTANCE alone and delete OldNames.
        WynntilsMod.registerEventListener(
                BetaCompat.hasNewEvent("SlotWidgetExtractEvent", "SlotRenderEvent")
                        ? INSTANCE
                        : new OldNames());
        // END PATCH(wynntils-beta7-compat)
        VetsLogger.debug("Registered RetroSlotIconListener on Wynntils event bus");
    }

    @SubscribeEvent
    public void onSlotExtractPost(SlotWidgetExtractEvent.Post event) {
        RetroSlotIcons.drawOverSlot(
                event.getGuiGraphics(),
                McUtils.screen(),
                event.getSlot(),
                event.itemX(),
                event.itemY());
    }

    @SubscribeEvent
    public void onHotbarSlotExtractPost(HotbarSlotExtractEvent.Post event) {
        RetroSlotIcons.drawOverHotbarSlot(
                event.getGuiGraphics(), event.getItemStack(), event.getX(), event.getY());
    }

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
    // delete this class.
    /** This listener under the event names Wynntils used up to beta.7. */
    public static final class OldNames {

        @SubscribeEvent
        public void onSlotRenderPost(SlotRenderEvent.Post event) {
            RetroSlotIcons.drawOverSlot(
                    event.getGuiGraphics(),
                    McUtils.screen(),
                    event.getSlot(),
                    event.itemX(),
                    event.itemY());
        }

        @SubscribeEvent
        public void onHotbarSlotRenderPost(HotbarSlotRenderEvent.Post event) {
            RetroSlotIcons.drawOverHotbarSlot(
                    event.getGuiGraphics(), event.getItemStack(), event.getX(), event.getY());
        }
    }
    // END PATCH(wynntils-beta7-compat)
}
