package org.wynnvets.mixin.client.retro;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.wynnvets.retro.render.RetroSlots;

/**
 * Keeps retro's inert slots from showing the highlight or a tooltip.
 *
 * <p>Each slot widget draws its own highlight and tooltip from whether the mouse is over it or
 * the keyboard has selected it, not from {@code getHoveredSlot}, so
 * {@link RetroHoveredSlotMixin} alone would leave an inert slot lit. All four reads ask
 * {@link RetroSlots#hovered} about the widget's slot, as {@link RetroHoveredSlotMixin} does for
 * clicks and keys. Only the slot under the mouse or the selected one is asked, and the call does
 * nothing while the retro pack is not live on Wynncraft.</p>
 */
// 26.4: added with the slot widgets, which took the highlight and the tooltip over from
// AbstractContainerScreen's hovered slot.
@Mixin(SlotWidget.class)
public abstract class RetroSlotWidgetMixin {

    @Shadow @Final private Slot slot;

    /** Hands the widget's hover state, when set, to {@link RetroSlots#hovered}. */
    @ModifyExpressionValue(
            method = {
                "extractSlotHighlight(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V",
                "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"
            },
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/components/inventory/SlotWidget;isHovered()Z"),
            require = 2)
    private boolean vetsmod$skipRetroInertSlot(boolean hovered) {
        return hovered && vetsmod$live();
    }

    /** Hands the widget's keyboard focus, when set, to {@link RetroSlots#hovered}. */
    @ModifyExpressionValue(
            method = {
                "extractSlotHighlight(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V",
                "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"
            },
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/components/inventory/SlotWidget;isFocused()Z"),
            require = 2)
    private boolean vetsmod$skipRetroInertFocus(boolean focused) {
        return focused && vetsmod$live();
    }

    /** Whether the widget's slot is not one of retro's inert slots. */
    private boolean vetsmod$live() {
        return !(McUtils.screen() instanceof AbstractContainerScreen<?> screen)
                || RetroSlots.hovered(screen, slot) != null;
    }
}
