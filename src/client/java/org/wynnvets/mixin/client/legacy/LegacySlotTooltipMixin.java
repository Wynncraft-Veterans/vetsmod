package org.wynnvets.mixin.client.legacy;

import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.debug.dump.TooltipCapture;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.mixin.client.accessors.AbstractWidgetAccessor;
import org.wynnvets.mixin.client.accessors.TooltipAccessor;

/**
 * Rewrites a container slot's tooltip for a legacy item, as {@link LegacyItemTooltipMixin}
 * does for the tooltips that reach {@code GuiGraphicsExtractor}.
 *
 * <p>Each slot widget sets its own {@link Tooltip} just before handing it on to be drawn, and
 * Wynntils replaces it there with one built from the lines its event chain left. This hook reads
 * those lines back through {@link TooltipAccessor}, and when
 * {@link LegacyItemHandler#processTooltip} rewrites them, sets a tooltip built from the
 * rewritten copy in its place, with the gold border once the server's new tooltip styles have
 * been seen. Every pass is recorded for the item-dump tool ({@link TooltipCapture}).</p>
 *
 * <p>{@code priority = 1100} applies it after Wynntils' hook at the same call (default 1000), so
 * it runs after Wynntils has set its tooltip, and not at all when Wynntils cancels the draw.</p>
 */
// 26.4: added with the slot widgets, whose tooltips no longer reach LegacyItemTooltipMixin.
@Mixin(value = SlotWidget.class, priority = 1100)
public abstract class LegacySlotTooltipMixin {

    @Shadow @Final private Slot slot;

    @Inject(
            method =
                    "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/components/AbstractWidget;"
                                            + "extractTooltipForNextRenderPass("
                                            + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void vetsmod$recolorLegacySlotTooltip(
            GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (!ServerConnectionListener.onWynncraft() || !slot.hasItem()) return;
        Tooltip tooltip = ((AbstractWidgetAccessor) (Object) this).vetsmod$getTooltip().get();
        if (tooltip == null) return;
        TooltipAccessor read = (TooltipAccessor) tooltip;
        List<Component> components = new ArrayList<>();
        if (read.vetsmod$getTitle() != null) components.add(read.vetsmod$getTitle());
        components.addAll(read.vetsmod$getMessages());
        Identifier background = tooltip.style();

        List<Component> modified = LegacyItemHandler.processTooltip(components);
        if (modified == components) {
            TooltipCapture.record(
                    true,
                    LegacyItemHandler.currentItemStack,
                    components,
                    components,
                    false,
                    false,
                    background,
                    LegacyItemHandler.lastProcessedWasLegacy);
            return;
        }
        // BEGIN PATCH(old-server-compat): Revert to just lastProcessedWasLegacy check.
        Identifier border =
                LegacyItemHandler.lastProcessedWasLegacy
                                && LegacyItemHandler.newTooltipStylesAvailable
                        ? LegacyItemHandler.legacyBorder()
                        : background;
        // END PATCH(old-server-compat)
        Tooltip rewritten = Tooltip.createForItem(modified, slot.getItem());
        TooltipAccessor write = (TooltipAccessor) rewritten;
        write.vetsmod$setSplitLines(read.vetsmod$getSplitLines());
        write.vetsmod$setStyle(border);
        ((SlotWidget) (Object) this).setTooltip(rewritten);
        TooltipCapture.record(
                true,
                LegacyItemHandler.currentItemStack,
                components,
                modified,
                true,
                false,
                border,
                LegacyItemHandler.lastProcessedWasLegacy);
        LegacyItemHandler.screenshotIfRequested(McUtils.mc().font, modified, border);
    }
}
