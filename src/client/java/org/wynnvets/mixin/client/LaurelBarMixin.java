package org.wynnvets.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.wynntils.features.players.CustomNametagRendererFeature;
import com.wynntils.services.leaderboard.LeaderboardService;
import com.wynntils.services.leaderboard.type.LeaderboardBadge;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.wynnvets.laurels.LaurelBadges;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;

/**
 * Draws the vets laurels on Wynntils' leaderboard badge bar, so they get its layout, rotation,
 * sneak dimming and config gates unchanged. Two {@code @WrapOperation}s on
 * {@code CustomNametagRendererFeature.submitBadges}: the first appends our badges to the list
 * Wynntils reads, the second swaps in our sheet when one of them is drawn. The model, the
 * encoding and the failure modes are in {@code vetsmod_laurels.md}; the logic is
 * {@link LaurelBadges}'s.
 *
 * <p><b>This mixin is in the non-required config</b>, {@code vetsmod.wynntils.mixins.json},
 * with {@code require = 0} on both wraps, so a Wynntils refactor of {@code submitBadges} costs the
 * laurels and not the game. {@code remap = false} marks the target as Wynntils' own class; with
 * Minecraft unobfuscated nothing is remapped either way.</p>
 */
@Mixin(value = CustomNametagRendererFeature.class, remap = false)
public class LaurelBarMixin {

    @WrapOperation(
            // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
            // keep submitBadges alone.
            method = {"submitBadges", "drawBadges"},
            // END PATCH(wynntils-beta7-compat)
            require = 0,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/wynntils/services/leaderboard/LeaderboardService;"
                                            + "getPlayerBadges(Ljava/util/UUID;)"
                                            + "Ljava/util/List;"))
    private List<LeaderboardBadge> vetsmod$appendLaurels(
            LeaderboardService service, UUID uuid, Operation<List<LeaderboardBadge>> original) {
        List<LeaderboardBadge> badges = original.call(service, uuid);
        return ServerConnectionListener.enabledOnWynncraft()
                ? Subsystem.LAURELS.call(() -> LaurelBadges.withLaurels(badges, uuid), badges)
                : badges;
    }

    // Matched by name alone; RenderUtils has one submitLeaderboardBadge.
    @WrapOperation(
            // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
            // keep submitBadges and the @At on submitLeaderboardBadge alone.
            method = {"submitBadges", "drawBadges"},
            require = 0,
            at = {
                @At(
                        value = "INVOKE",
                        target =
                                "Lcom/wynntils/utils/render/RenderUtils;"
                                        + "submitLeaderboardBadge"),
                @At(
                        value = "INVOKE",
                        target =
                                "Lcom/wynntils/utils/render/RenderUtils;"
                                        + "renderLeaderboardBadge")
            })
    // END PATCH(wynntils-beta7-compat)
    private void vetsmod$drawLaurel(
            PoseStack poseStack,
            OrderedSubmitNodeCollector collector,
            EntityRenderState entityState,
            CameraRenderState cameraState,
            Identifier texture,
            float width,
            float height,
            float uOffset,
            float vOffset,
            float u,
            float v,
            float textureWidth,
            float textureHeight,
            float customOffset,
            float horizontalShift,
            float verticalShift,
            Operation<Void> original) {
        boolean ours =
                ServerConnectionListener.enabledOnWynncraft()
                        && Subsystem.LAURELS.call(() -> LaurelBadges.onBadgeDrawn(uOffset), false);
        original.call(
                poseStack,
                collector,
                entityState,
                cameraState,
                ours ? LaurelBadges.TEXTURE : texture,
                width,
                height,
                ours ? LaurelBadges.sheetU(uOffset) : uOffset,
                vOffset,
                u,
                v,
                ours ? LaurelBadges.TEXTURE_WIDTH : textureWidth,
                ours ? LaurelBadges.TEXTURE_HEIGHT : textureHeight,
                customOffset,
                horizontalShift,
                verticalShift);
    }
}
