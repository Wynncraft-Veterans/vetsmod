package org.wynnvets.mixin.client.legacy;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.listeners.ServerConnectionListener;

/**
 * Detects whether the server sends new-format tooltip styles, and captures the
 * hovered item's foil state, stack and slot.
 *
 * <p>The {@code updateQuickCrafting} hook sets the sticky
 * {@link org.wynnvets.items.LegacyItemHandler#newTooltipStylesAvailable
 * LegacyItemHandler.newTooltipStylesAvailable} flag when a container-screen
 * slot holds an item carrying a {@code tooltip_style} data component. The
 * {@code extractContents} hook records the hovered item's foil state and stack
 * for the tooltip pipeline and the hovered slot for the item-dump tool, and
 * clears all three when nothing is hovered.</p>
 *
 * <p>Highlight drawing for legacy items is handled by
 * {@link org.wynnvets.listeners.LegacyHighlightEventListener} via the Wynntils
 * event bus, which draws OVER any Wynntils rarity highlight at
 * {@code EventPriority.LOWEST}.</p>
 */
@Mixin(AbstractContainerScreen.class)
public abstract class LegacyHighlightMixin {

    @Shadow
    protected abstract SlotWidget getHoveredSlot();

    // 26.4: renderSlot moved into SlotWidget. extractSlots calls updateQuickCrafting once for
    // each active slot every frame, as renderSlots called renderSlot.
    @Inject(
            method =
                    "updateQuickCrafting(Lnet/minecraft/client/gui/components/inventory/SlotWidget;)V",
            at = @At("HEAD"))
    private void vetsmod$detectNewTooltipStyles(SlotWidget slotWidget, CallbackInfo ci) {
        if (!ServerConnectionListener.onWynncraft()) return;
        ItemStack stack = slotWidget.slot().getItem();
        if (stack.isEmpty()) return;
        // BEGIN PATCH(old-server-compat): Remove this block.
        if (!LegacyItemHandler.newTooltipStylesAvailable
                && stack.has(DataComponents.TOOLTIP_STYLE)) {
            LegacyItemHandler.newTooltipStylesAvailable = true;
        }
        // END PATCH(old-server-compat)
    }

    // 26.4: renderTooltip is gone; each slot widget extracts its own tooltip inside
    // extractContents, so the hovered item is captured at its head, before any of them.
    @Inject(
            method = "extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void vetsmod$captureHoveredItem(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        SlotWidget hoveredWidget = ServerConnectionListener.onWynncraft() ? getHoveredSlot() : null;
        Slot hoveredSlot = hoveredWidget == null ? null : hoveredWidget.slot();
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            LegacyItemHandler.setHoveredItem(hoveredSlot.getItem());
            LegacyItemHandler.currentHoveredSlot = hoveredSlot;
        } else {
            LegacyItemHandler.currentItemHasFoil = false;
            LegacyItemHandler.currentItemStack = ItemStack.EMPTY;
            LegacyItemHandler.currentHoveredSlot = null;
        }
    }
}
