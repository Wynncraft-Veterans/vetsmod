package org.wynnvets.mixin.client;

import com.wynntils.mc.extension.EntityExtension;
import com.wynntils.utils.colors.CustomColor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.wynnvets.listeners.ServerConnectionListener;

/**
 * Makes {@link Entity#isCurrentlyGlowing()} true for an entity that has a Wynntils glow colour
 * ({@link EntityExtension#getGlowColor()}), so that a player Wynncraft gives no glow can be
 * outlined too. {@link org.wynnvets.mwe.anni.outline.AnniOutlineTicker AnniOutlineTicker} sets
 * the colours; an entity it has not touched has {@link CustomColor#NONE}, so no other gate is
 * needed here.
 *
 * <p>This may be redundant: vanilla draws an outline whenever
 * {@code EntityRenderState.outlineColor} is not 0, and Wynntils' {@code EntityRendererMixin}
 * writes the glow colour there itself. Outlines without this mixin have not been tried in
 * game.</p>
 */
@Mixin(Entity.class)
public class EntityGlowingMixin {

    @Inject(method = "isCurrentlyGlowing()Z", at = @At("HEAD"), cancellable = true)
    private void vetsmod$forceGlowForOverrideColor(CallbackInfoReturnable<Boolean> cir) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        if (((EntityExtension) this).getGlowColor() != CustomColor.NONE) {
            cir.setReturnValue(true);
        }
    }
}
