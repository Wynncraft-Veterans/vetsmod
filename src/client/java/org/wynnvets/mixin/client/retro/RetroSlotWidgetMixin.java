package org.wynnvets.mixin.client.retro;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.wynnvets.retro.render.RetroSlots;

/**
 * Keeps retro's inert slots from showing the highlight or a tooltip.
 *
 * <p>Each slot widget draws its own highlight and tooltip from whether the mouse is over it or the
 * keyboard has selected it, not from {@code getHoveredSlot}, so {@link RetroHoveredSlotMixin} alone
 * would leave an inert slot lit. All four reads ask {@link RetroSlots#hovered} about the widget's
 * slot, and only once the mouse or the keyboard is on it.</p>
 */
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
    @Unique
    private boolean vetsmod$live() {
        return !(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> screen)
                || RetroSlots.hovered(screen, slot) != null;
    }
}
