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

/**
 * Hooks the inner {@code setTooltipForNextFrame} overload that component-list
 * tooltips funnel through, and the two item-stack overloads, where the lines are
 * read after Wynntils has rebuilt them (and may have wrapped them in
 * {@code Collections.unmodifiableList}). Container slots reach neither:
 * each slot widget builds its own tooltip, which
 * {@link LegacySlotTooltipMixin} rewrites the same way. Not every
 * item tooltip reaches them: one drawn through {@code GuiGraphicsExtractor#tooltip}
 * directly bypasses them, as Wynntils' hold-to-compare view does, and so do vanilla's
 * recipe-book tooltips, which {@code RecipeButton} and {@code GhostSlots} set as widget
 * tooltips.
 *
 * <p>Runs <em>after</em> the entire Wynntils event chain (including handlers
 * at LOWEST priority that may replace the tooltip list), so VetsMod's
 * modifications cannot be overwritten by downstream event handlers.</p>
 *
 * <p>When {@link LegacyItemHandler#processTooltip} rewrites the tooltip, the call is
 * cancelled and re-invoked with the rewritten copy (and the gold border, once the server's
 * new tooltip styles have been seen); a reentry guard lets that second call through. Every
 * pass is also recorded for the item-dump tool ({@link TooltipCapture}). The item-stack
 * overloads hand the rewritten lines and the border straight on, with no second call.</p>
 *
 * <p>{@code priority = 900} makes the item-stack wrap the inner one under Wynntils' wrap of
 * the same call (default 1000), so it sees the lines after Wynntils' event chain.</p>
 */
@Mixin(value = GuiGraphicsExtractor.class, priority = 900)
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
        if (!ServerConnectionListener.onWynncraft()) return;
        boolean reentry = vetsmod$processing;
        if (reentry) {
            TooltipCapture.record(
                    false,
                    LegacyItemHandler.currentItemStack,
                    components,
                    components,
                    false,
                    true,
                    background,
                    LegacyItemHandler.lastProcessedWasLegacy);
            return;
        }

        List<Component> modified = LegacyItemHandler.processTooltip(components);
        if (modified != components) {
            ci.cancel();
            vetsmod$processing = true;
            try {
                // BEGIN PATCH(old-server-compat): Revert to just lastProcessedWasLegacy check.
                Identifier border =
                        LegacyItemHandler.lastProcessedWasLegacy
                                        && LegacyItemHandler.newTooltipStylesAvailable
                                ? LegacyItemHandler.legacyBorder()
                                : background;
                // END PATCH(old-server-compat)
                TooltipCapture.record(
                        true,
                        LegacyItemHandler.currentItemStack,
                        components,
                        modified,
                        true,
                        false,
                        border,
                        LegacyItemHandler.lastProcessedWasLegacy);
                ((GuiGraphicsExtractor) (Object) this)
                        .setTooltipForNextFrame(font, modified, image, mouseX, mouseY, border);
                LegacyItemHandler.screenshotIfRequested(font, modified, border);
            } finally {
                vetsmod$processing = false;
            }
        } else {
            TooltipCapture.record(
                    true,
                    LegacyItemHandler.currentItemStack,
                    components,
                    components,
                    false,
                    false,
                    background,
                    LegacyItemHandler.lastProcessedWasLegacy);
        }
    }

    // 26.4: the item-stack overloads (chat item hovers among them) no longer call the overload
    // above; they turn the lines into components themselves, so the lines and the border are
    // rewritten there.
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
            @Local(argsOnly = true) Font font,
            @Local(argsOnly = true) ItemStack stack,
            @Share("vetsmod$border") LocalRef<Identifier> border) {
        if (!ServerConnectionListener.onWynncraft()) return original.call(components, image);
        Identifier background = stack.get(DataComponents.TOOLTIP_STYLE);
        List<Component> modified = LegacyItemHandler.processTooltip(components);
        if (modified == components) {
            TooltipCapture.record(
                    true,
                    LegacyItemHandler.currentItemStack,
                    components,
                    components,
                    false,
                    false,
                    background,
                    LegacyItemHandler.lastProcessedWasLegacy);
            return original.call(components, image);
        }
        // BEGIN PATCH(old-server-compat): Revert to just lastProcessedWasLegacy check.
        Identifier legacyBorder =
                LegacyItemHandler.lastProcessedWasLegacy
                                && LegacyItemHandler.newTooltipStylesAvailable
                        ? LegacyItemHandler.legacyBorder()
                        : background;
        // END PATCH(old-server-compat)
        border.set(legacyBorder);
        TooltipCapture.record(
                true,
                LegacyItemHandler.currentItemStack,
                components,
                modified,
                true,
                false,
                legacyBorder,
                LegacyItemHandler.lastProcessedWasLegacy);
        LegacyItemHandler.screenshotIfRequested(font, modified, legacyBorder);
        return original.call(modified, image);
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
        if (!ServerConnectionListener.onWynncraft()) return style;
        Identifier legacyBorder = border.get();
        return legacyBorder != null ? legacyBorder : style;
    }
}
