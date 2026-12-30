package org.wynnvets.mixin.client.legacy;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.wynntils.features.inventory.ItemScreenshotFeature;
import java.util.List;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;

/**
 * Puts a legacy item's rewritten tooltip in Wynntils' item screenshot. Wynntils takes the
 * screenshot from inside its own tooltip event, before {@link LegacySlotTooltipMixin} rewrites
 * the tooltip, so this rewrites the lines and border Wynntils is about to draw. The rest, from
 * the drawing to the clipboard and the saved file, stays Wynntils'.
 *
 * <p><b>It is in the non-required config</b>, {@code vetsmod.wynntils.mixins.json}: if Wynntils
 * changes {@code takeScreenshot}, the screenshot shows the tooltip as it was before the rewrite,
 * and the game goes on. With {@code require = 1} a renamed method is a warning in the log; with 0
 * nothing would say so.</p>
 */
@Mixin(value = ItemScreenshotFeature.class, remap = false)
public class LegacyScreenshotMixin {

    @WrapMethod(method = "takeScreenshot", require = 1)
    private void vetsmod$screenshotLegacyTooltip(
            Screen screen,
            SlotWidget hoveredSlot,
            List<Component> lines,
            Identifier border,
            Operation<Void> original) {
        LegacyItemHandler.RewrittenTooltip rewritten = null;
        if (ServerConnectionListener.enabledOnWynncraft()) {
            rewritten =
                    Subsystem.LEGACY_TOOLTIPS.call(
                            () -> LegacyItemHandler.rewriteTooltip(lines, border), null);
        }
        if (rewritten == null) {
            original.call(screen, hoveredSlot, lines, border);
        } else {
            original.call(screen, hoveredSlot, rewritten.lines(), rewritten.border());
        }
    }
}
