package org.wynnvets.mixin.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.mwe.anni.outline.AnniOutlineRegistry;
import org.wynnvets.mwe.anni.outline.AnniOutlineTicker;
import org.wynnvets.subsystem.Subsystem;

/**
 * Removes the outline of every player who is not in the {@link AnniOutlineRegistry}, while the
 * anni highlight gate holds ({@link AnniOutlineTicker#isOutlineSuppressionActive()}) and
 * {@link VetsConfigKeys#VETS_ANNI_OUTLINES_ENABLED} is on.
 *
 * <p>An {@link EntityRenderState#outlineColor} of 0 means no outline. Returning 0 from
 * {@code Entity.getTeamColor()} would not do: {@code extractRenderState} passes that through
 * {@code ARGB.opaque}, and opaque 0 draws a solid black outline.</p>
 *
 * <p>Wynntils' {@code EntityRendererMixin} also writes {@code outlineColor} at this TAIL, but the
 * order does not matter: it writes only for an entity with a glow colour, and
 * {@link AnniOutlineTicker} gives one only to registry members, whom this skips. The ticker runs
 * once per client tick, so for up to a tick after a player joins or leaves the registry neither
 * or both can act on them.</p>
 */
@Mixin(EntityRenderer.class)
public class EntityOutlineColorMixin {

    @Inject(
            method =
                    "extractRenderState("
                            + "Lnet/minecraft/world/entity/Entity;"
                            + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                            + "F)V",
            at = @At("TAIL"))
    private void vetsmod$suppressOutsiderOutline(
            Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.OUTLINES.run(() -> vetsmod$removeOutsiderOutline(entity, state));
    }

    @Unique
    private static void vetsmod$removeOutsiderOutline(Entity entity, EntityRenderState state) {
        if (!AnniOutlineTicker.isOutlineSuppressionActive()) return;
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_OUTLINES_ENABLED)) return;
        if (!(entity instanceof AbstractClientPlayer player)) return;

        String username = player.getGameProfile().name();
        if (username == null) return;

        if (AnniOutlineRegistry.getEntry(username) != null) return;

        state.outlineColor = 0;
    }
}
