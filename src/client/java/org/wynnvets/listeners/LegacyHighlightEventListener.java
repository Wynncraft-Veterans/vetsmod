package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.SlotRenderEvent;
import com.wynntils.mc.event.SlotWidgetExtractEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.items.LegacyHighlightPainter;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.util.BetaCompat;

/**
 * Subscribes to Wynntils' {@link SlotWidgetExtractEvent.Pre} to draw legacy-item
 * highlights that render OVER any Wynntils rarity highlights.
 *
 * <p>Registered at {@link EventPriority#LOWEST} so it runs after Wynntils'
 * {@code ItemHighlightFeature} (which subscribes at {@code HIGH}), effectively
 * replacing Wynntils' highlight with our configurable gradient + sprite.</p>
 */
public final class LegacyHighlightEventListener {

    private static final LegacyHighlightEventListener INSTANCE = new LegacyHighlightEventListener();

    private LegacyHighlightEventListener() {}

    public static void register() {
        // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
        // register INSTANCE alone, delete OldNames, and move paint into its one handler.
        WynntilsMod.registerEventListener(
                BetaCompat.hasNewEvent("SlotWidgetExtractEvent", "SlotRenderEvent")
                        ? INSTANCE
                        : new OldNames());
        // END PATCH(wynntils-beta7-compat)
        VetsLogger.debug("Registered LegacyHighlightEventHandler on Wynntils event bus");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onSlotExtractPre(SlotWidgetExtractEvent.Pre event) {
        Subsystem.LEGACY_HIGHLIGHT.run(
                () -> paint(event.getGuiGraphics(), event.getSlot(), event.itemX(), event.itemY()));
    }

    private static void paint(GuiGraphicsExtractor guiGraphics, Slot slot, int x, int y) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        LegacyHighlightPainter.paintIfLegacy(guiGraphics, slot.getItem(), x, y);
    }

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
    // delete this class.
    /** This listener under the event names Wynntils used up to beta.7. */
    public static final class OldNames {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onSlotRenderPre(SlotRenderEvent.Pre event) {
            Subsystem.LEGACY_HIGHLIGHT.run(
                    () ->
                            paint(
                                    event.getGuiGraphics(),
                                    event.getSlot(),
                                    event.itemX(),
                                    event.itemY()));
        }
    }
    // END PATCH(wynntils-beta7-compat)
}
