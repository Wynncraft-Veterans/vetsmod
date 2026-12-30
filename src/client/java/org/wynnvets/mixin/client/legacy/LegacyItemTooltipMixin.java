package org.wynnvets.mixin.client.legacy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.debug.dump.TooltipCapture;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;

/**
 * Rewrites a legacy item's tooltip ({@link LegacyItemHandler#rewriteTooltip}) on its way through
 * {@code GuiGraphicsExtractor#setTooltipForNextFrame}: in the overload that takes a list of lines,
 * and in the two that take an item stack, which chat item hovers use. Those two also record the
 * stack as the hovered item ({@link LegacyItemHandler#setHoveredItem}). Wynntils posts no tooltip
 * event on these paths, so nothing overwrites the rewrite.
 *
 * <p>Some item tooltips never come this way:</p>
 * <ul>
 *   <li>container slots', which {@link LegacySlotTooltipMixin} rewrites;</li>
 *   <li>those drawn with {@code GuiGraphicsExtractor#tooltip} directly, as Wynntils'
 *       hold-to-compare view does, and the widget tooltips of vanilla's recipe book, which are
 *       not rewritten.</li>
 * </ul>
 *
 * <p>In the lines overload a rewrite cancels the call and makes it again with the rewritten copy
 * (the lines given may be unmodifiable) and the gold border, once the server's new tooltip styles
 * have been seen; {@code vetsmod$processing} lets that second call through. The item-stack
 * overloads are handed the new lines and border in place. Every pass is recorded for the
 * item-dump tool ({@link TooltipCapture}).</p>
 */
@Mixin(GuiGraphicsExtractor.class)
public class LegacyItemTooltipMixin {

    @Unique private boolean vetsmod$processing = false;

    @Inject(
            method =
                    "setTooltipForNextFrame("
                            + "Lnet/minecraft/client/gui/Font;"
                            + "Ljava/util/List;"
                            + "Ljava/util/Optional;"
                            + "II"
                            + "Lnet/minecraft/resources/Identifier;"
                            + ")V",
            at = @At("HEAD"),
            cancellable = true)
    private void vetsmod$recolorLegacyTooltip(
            Font font,
            List<Component> components,
            Optional<TooltipComponent> image,
            int mouseX,
            int mouseY,
            Identifier background,
            CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        if (vetsmod$processing) {
            Subsystem.LEGACY_TOOLTIPS.run(
                    () ->
                            TooltipCapture.record(
                                    false,
                                    LegacyItemHandler.currentItemStack,
                                    components,
                                    components,
                                    false,
                                    true,
                                    background,
                                    LegacyItemHandler.lastProcessedWasLegacy));
            return;
        }

        LegacyItemHandler.RewrittenTooltip rewritten =
                Subsystem.LEGACY_TOOLTIPS.call(
                        () -> LegacyItemHandler.rewriteTooltip(components, background), null);
        if (rewritten == null) return;
        // Outside the guard: a failure in the game's own code is the game's.
        ci.cancel();
        vetsmod$processing = true;
        try {
            ((GuiGraphicsExtractor) (Object) this)
                    .setTooltipForNextFrame(
                            font, rewritten.lines(), image, mouseX, mouseY, rewritten.border());
        } finally {
            vetsmod$processing = false;
        }
    }

    // The item-stack overloads don't call the one above: they turn the lines into components
    // themselves.
    @WrapOperation(
            method = {
                "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
                "setTooltipForNextFrame("
                        + "Lnet/minecraft/client/gui/Font;"
                        + "Lnet/minecraft/world/item/ItemStack;"
                        + "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;"
                        + "II)V"
            },
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
                                            + "createTooltipComponents(Ljava/util/List;Ljava/util/Optional;)"
                                            + "Ljava/util/List;"),
            require = 2)
    private List<ClientTooltipComponent> vetsmod$recolorLegacyItemStackTooltip(
            List<Component> components,
            Optional<TooltipComponent> image,
            Operation<List<ClientTooltipComponent>> original,
            @Local(argsOnly = true) ItemStack stack,
            @Share("vetsmod$border") LocalRef<Identifier> border) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return original.call(components, image);
        LegacyItemHandler.RewrittenTooltip rewritten =
                Subsystem.LEGACY_TOOLTIPS.call(
                        () -> {
                            // Nothing else records this stack: Wynntils posts
                            // ItemTooltipExtractEvent for container slots only, so the rewrite
                            // would judge this tooltip by the last slot hovered.
                            LegacyItemHandler.setHoveredItem(stack);
                            return LegacyItemHandler.rewriteTooltip(
                                    components, stack.get(DataComponents.TOOLTIP_STYLE));
                        },
                        null);
        if (rewritten == null) return original.call(components, image);
        border.set(rewritten.border());
        return original.call(rewritten.lines(), image);
    }

    /** Gives an item-stack tooltip the border its rewrite chose, if it was rewritten. */
    @ModifyArg(
            method = {
                "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
                "setTooltipForNextFrame("
                        + "Lnet/minecraft/client/gui/Font;"
                        + "Lnet/minecraft/world/item/ItemStack;"
                        + "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;"
                        + "II)V"
            },
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrameInternal("
                                            + "Lnet/minecraft/client/gui/Font;"
                                            + "Ljava/util/List;"
                                            + "II"
                                            + "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;"
                                            + "Lnet/minecraft/resources/Identifier;"
                                            + "ZI)V"),
            index = 5,
            require = 2)
    private Identifier vetsmod$legacyItemStackBorder(
            Identifier style, @Share("vetsmod$border") LocalRef<Identifier> border) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return style;
        Identifier legacyBorder = border.get();
        return legacyBorder != null ? legacyBorder : style;
    }
}
