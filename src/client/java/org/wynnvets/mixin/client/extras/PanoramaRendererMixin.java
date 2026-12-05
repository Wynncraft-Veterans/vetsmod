package org.wynnvets.mixin.client.extras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.CubeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.wynnvets.extras.panorama.ExtrasPanorama;

/**
 * Draws the Vetlas panorama of {@code /wv extras panorama}.
 *
 * <p>{@code Panorama.extractRenderState} turns the panorama and lays vanilla's overlay over it,
 * behind the main menu, every screen opened with no world, and the screens shown while a world
 * loads; {@code GuiRenderer.render} then draws its cube map at the turn it was given.
 * {@link ExtrasPanorama#draw} decides which cube map that one call draws: Vetlas's while the egg
 * is on and retro is off, else the renderer's own, so the turn and the overlay stay vanilla's.
 * The body is one call into code that throws only what the renderer's own draw throws.</p>
 */
// 26.4: PanoramaRenderer is gone. Panorama extracts the turn and GuiRenderer, which now holds the
// stock cube map, draws it; the class keeps its name, which the extras docs and tests use.
@Mixin(GuiRenderer.class)
public abstract class PanoramaRendererMixin {

    /** Hands the panorama's cube map draw to {@link ExtrasPanorama#draw}. */
    @WrapOperation(
            method = "render()V",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/renderer/CubeMap;render(FF)V"))
    private void vetsmod$extrasPanorama(
            CubeMap cubeMap, float pitch, float yaw, Operation<Void> original) {
        ExtrasPanorama.draw(McUtils.mc(), cubeMap, drawn -> original.call(drawn, pitch, yaw));
    }
}
