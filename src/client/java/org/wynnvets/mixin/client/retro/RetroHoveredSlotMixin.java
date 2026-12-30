package org.wynnvets.mixin.client.retro;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.wynnvets.retro.render.RetroSlots;

/**
 * Keeps retro's inert slots from answering the mouse or the keyboard.
 *
 * <p>{@code getHoveredSlot} is how a container screen finds the slot under the mouse for clicks,
 * drags and number keys, and {@code getFocusedSlotWidget} the slot the keyboard has selected, so a
 * slot neither returns takes no item. {@link RetroSlots#hovered} says which slots are inert: none
 * while the retro pack is not live on Wynncraft. The highlight and the tooltip ask the slot's own
 * widget instead, which {@link RetroSlotWidgetMixin} answers the same way.</p>
 */
@Mixin(AbstractContainerScreen.class)
public abstract class RetroHoveredSlotMixin {

    /** Hands the slot under the mouse to {@link RetroSlots#hovered}. */
    @ModifyReturnValue(
            method = "getHoveredSlot()Lnet/minecraft/client/gui/components/inventory/SlotWidget;",
            at = @At("RETURN"))
    private SlotWidget vetsmod$skipRetroInertSlots(SlotWidget widget) {
        return vetsmod$unlessInert(widget);
    }

    /** Hands the slot the keyboard has selected to {@link RetroSlots#hovered}. */
    @ModifyReturnValue(
            method =
                    "getFocusedSlotWidget()Lnet/minecraft/client/gui/components/inventory/SlotWidget;",
            at = @At("RETURN"))
    private SlotWidget vetsmod$skipRetroInertFocus(SlotWidget widget) {
        return vetsmod$unlessInert(widget);
    }

    @Unique
    private SlotWidget vetsmod$unlessInert(SlotWidget widget) {
        return widget == null
                        || RetroSlots.hovered(
                                        (AbstractContainerScreen<?>) (Object) this, widget.slot())
                                != null
                ? widget
                : null;
    }
}
