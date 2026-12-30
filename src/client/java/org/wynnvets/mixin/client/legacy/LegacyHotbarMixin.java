package org.wynnvets.mixin.client.legacy;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.items.LegacyHighlightPainter;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;

/**
 * Draws the legacy-item highlight on the in-game HUD's hotbar slots
 * ({@link LegacyHighlightPainter#paintIfLegacy}). In inventory and container screens
 * {@link org.wynnvets.listeners.LegacyHighlightEventListener LegacyHighlightEventListener} draws
 * the same highlight.
 */
@Mixin(Hud.class)
public class LegacyHotbarMixin {

    @Inject(
            method =
                    "extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II"
                            + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V",
            at = @At("HEAD"))
    private void vetsmod$renderLegacyHotbarHighlight(
            GuiGraphicsExtractor guiGraphics,
            int x,
            int y,
            Player player,
            ItemStack stack,
            int seed,
            CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.LEGACY_HIGHLIGHT.run(
                () -> LegacyHighlightPainter.paintIfLegacy(guiGraphics, stack, x, y));
    }
}
