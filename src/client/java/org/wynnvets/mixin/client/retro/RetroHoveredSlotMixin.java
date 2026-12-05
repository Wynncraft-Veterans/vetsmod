package org.wynnvets.mixin.client.retro;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.wynnvets.retro.render.RetroSlots;

/**
 * Keeps retro's inert slots from answering the mouse or the keyboard.
 *
 * <p>{@code getHoveredSlot} is how a container screen finds the slot under the mouse for clicks,
 * drags and number keys, and {@code getFocusedSlotWidget} the slot the keyboard has selected for
 * the selection and number keys, so a slot neither returns takes no item. The highlight and the
 * tooltip ask the slot's own widget instead, which {@link RetroSlotWidgetMixin} answers the same
 * way. While the retro pack is live on Wynncraft, {@link RetroSlots#hovered} drops the inventory
 * slots the pack's image edits painted over (the crafting grid, result and offhand), and empty
 * panel slots that never take an item. Each body is one call into code that does nothing while
 * the pack is not live on Wynncraft.</p>
 */
@Mixin(AbstractContainerScreen.class)
public abstract class RetroHoveredSlotMixin {

    /** Hands the slot under the mouse to {@link RetroSlots#hovered}. */
    // 26.4: getHoveredSlot(double, double) returning a Slot became getHoveredSlot() returning the
    // slot's widget; the widget goes, or not, with the slot RetroSlots answers for.
    @ModifyReturnValue(
            method = "getHoveredSlot()Lnet/minecraft/client/gui/components/inventory/SlotWidget;",
            at = @At("RETURN"))
    private SlotWidget vetsmod$skipRetroInertSlots(SlotWidget widget) {
        return vetsmod$unlessInert(widget);
    }

    /** Hands the slot the keyboard has selected to {@link RetroSlots#hovered}. */
    // 26.4: added with keyboard navigation between slots, which 1.21.11 did not have.
    @ModifyReturnValue(
            method =
                    "getFocusedSlotWidget()Lnet/minecraft/client/gui/components/inventory/SlotWidget;",
            at = @At("RETURN"))
    private SlotWidget vetsmod$skipRetroInertFocus(SlotWidget widget) {
        return vetsmod$unlessInert(widget);
    }

    private SlotWidget vetsmod$unlessInert(SlotWidget widget) {
        return widget == null
                        || RetroSlots.hovered(
                                        (AbstractContainerScreen<?>) (Object) this, widget.slot())
                                != null
                ? widget
                : null;
    }
}
