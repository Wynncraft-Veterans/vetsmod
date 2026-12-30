package org.wynnvets.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.wynntils.mc.extension.EntityRenderStateExtension;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.fetcher.polling.SupportersPoller;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.mwe.anni.outline.AnniOutlineRegistry;
import org.wynnvets.mwe.anni.outline.AnniOutlineTicker;
import org.wynnvets.rendering.nametag.NametagAnimator;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.util.BetaCompat;
import org.wynnvets.util.ModCompat;

/**
 * Recolours player nametags, by replacing the {@code nameTag} of each player's per-frame
 * {@link AvatarRenderState}.
 *
 * <p>While the anni highlight gate holds ({@link AnniOutlineTicker#isOutlineSuppressionActive()}),
 * a player in the {@link AnniOutlineRegistry} gets their tier's colour
 * ({@link AnniOutlineRegistry.Entry#nametagFormatting()}) and everyone else dark grey. Otherwise a
 * supporter gets the animated gradient ({@link NametagAnimator}), which therefore gives way to
 * the role colour until the gate closes.</p>
 *
 * <p><b>Why at the TAIL of {@code extractRenderState}.</b> Wynntils' {@code HEAD} hook on
 * {@code submitNameDisplay} reads {@code state.nameTag}, and when it draws the nametag itself
 * (with a gear line for the hovered player, or an account line for a Wynntils user) it cancels
 * vanilla's. Changed while the state is extracted, the nametag is already ours when Wynntils
 * reads it, whatever the order of the hooks on {@code submitNameDisplay}.</p>
 *
 * <p><b>wynnmod.</b> Its {@code PlayerNametagFeature} ("Wynncraft Rank") wraps the
 * {@code submitNameDisplay} call in the bridge method, and before that call swaps
 * {@code state.nameTag} for a cached copy with a rank icon and without our per-character
 * colours. {@link #vetsmod$reapplyAfterWrap} wraps the same call to put them back. This mixin's
 * priority of 900 is applied before wynnmod's default 1000, which makes ours the inner wrap: it
 * runs after wynnmod's change and before the draw. {@link NametagAnimator#tryAnimate} recolours
 * the username alone, so the icon stays.</p>
 */
@Mixin(value = AvatarRenderer.class, priority = 900)
public class NametagMixin {

    /** Applies the override to the state vanilla has just filled in (see the class Javadoc). */
    @Inject(
            method =
                    "extractRenderState("
                            + "Lnet/minecraft/world/entity/Avatar;"
                            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;"
                            + "F)V",
            at = @At("TAIL"))
    private void vetsmod$rewriteNameTag(
            Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (ServerConnectionListener.enabledOnWynncraft()) {
            vetsmod$applyOverride(state, () -> entity, false);
        }
    }

    /**
     * Applies the override again just before vanilla draws the nametag, for wynnmod (see the
     * class Javadoc). The entity comes from Wynntils' {@code EntityRenderStateExtension}, which
     * Wynntils fills in at the RETURN of {@code EntityRenderer.extractRenderState}.
     */
    @WrapOperation(
            method =
                    "submitNameDisplay("
                            + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;"
                            + ")V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/entity/player/AvatarRenderer;submitNameDisplay("
                                            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;"
                                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                                            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                                            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;"
                                            + ")V"))
    private void vetsmod$reapplyAfterWrap(
            AvatarRenderer<?> instance,
            AvatarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState,
            Operation<Void> original) {
        if (ServerConnectionListener.enabledOnWynncraft()) {
            // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
            // call wynntils$getEntity() on it.
            vetsmod$applyOverride(
                    state, () -> BetaCompat.getEntity((EntityRenderStateExtension) state), true);
            // END PATCH(wynntils-beta7-compat)
        }
        original.call(instance, state, poseStack, submitNodeCollector, cameraRenderState);
    }

    /**
     * Applies the anni colour, or else the supporter gradient, to {@code state.nameTag}.
     *
     * <p>The anni colour is applied at both call sites: the second writes an equal component.
     * The gradient is applied at one only, as a second pass would take its base colour from the
     * first one's output:</p>
     * <ul>
     *   <li>without wynnmod, at the TAIL;</li>
     *   <li>with it ({@link ModCompat#WYNNMOD_PRESENT}), in the wrap. wynnmod's cache is keyed on
     *       {@code state.nameTag}, and each frame's gradient is a new component, so a gradient
     *       set at the TAIL would keep missing the cache and wynnmod's icon would flicker.</li>
     * </ul>
     *
     * @param entity   gives the state's entity; {@code null} from the wrap if Wynntils never
     *                 recorded it. Asked only when there is something to apply, inside the guard
     * @param fromWrap whether the wrap is calling, rather than the TAIL inject
     */
    @Unique
    private static void vetsmod$applyOverride(
            AvatarRenderState state, Supplier<Entity> entity, boolean fromWrap) {
        if (state.nameTag == null) return;
        if (Subsystem.NAMETAGS.call(() -> vetsmod$applyAnniColour(state, entity), false)) return;
        if (fromWrap != ModCompat.WYNNMOD_PRESENT) return;
        Subsystem.SUPPORTER_GLINTS.run(() -> vetsmod$applyGradient(state, entity));
    }

    /** Applies the anni colour while the gate holds, and says whether it did. */
    @Unique
    private static boolean vetsmod$applyAnniColour(
            AvatarRenderState state, Supplier<Entity> entity) {
        if (!AnniOutlineTicker.isOutlineSuppressionActive()) return false;
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_NAMETAGS_ENABLED)) return false;
        String username = vetsmod$username(entity.get());
        if (username == null) return false;

        AnniOutlineRegistry.Entry anni = AnniOutlineRegistry.getEntry(username);
        ChatFormatting fmt = (anni != null) ? anni.nametagFormatting() : ChatFormatting.DARK_GRAY;
        String original = state.nameTag.getString();
        // Wynncraft puts the team colour in the text itself, as a leading §-code ("§aSteve"), and
        // vanilla's text renderer lets that win over our Style, so the codes are stripped.
        // /wv debug trigger nametagsDump shows them, with § as &, in its original= column.
        String stripped = ChatFormatting.stripFormatting(original);
        if (stripped == null || stripped.isEmpty()) stripped = original;
        state.nameTag = Component.literal(stripped).withStyle(fmt);
        return true;
    }

    /** Applies the gradient to a supporter's nametag. */
    @Unique
    private static void vetsmod$applyGradient(AvatarRenderState state, Supplier<Entity> entity) {
        String username = vetsmod$username(entity.get());
        if (username == null) return;
        if (!SupportersPoller.isSupporter(username)) return;
        if (!VetsConfig.get(VetsConfigKeys.SHOW_SUPPORTER_GLINTS)) return;

        Component animated = NametagAnimator.tryAnimate(state.nameTag, username);
        if (animated != null) {
            state.nameTag = animated;
        }
    }

    /** The player's name, or {@code null} for what is not a player of the client's. */
    @Unique
    private static String vetsmod$username(Entity entity) {
        return entity instanceof AbstractClientPlayer player
                ? player.getGameProfile().name()
                : null;
    }
}
