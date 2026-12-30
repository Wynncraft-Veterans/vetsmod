package org.wynnvets.items;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.wynnvets.config.LegacyItemStyle;
import org.wynnvets.retro.RetroModeManager;
import org.wynnvets.retro.manifest.RetroPart;
import org.wynnvets.subsystem.Subsystem;

/**
 * The legacy-item slot highlight: a configurable background gradient with a sprite drawn over
 * it, sized to a 16&times;16 slot.
 *
 * <p>Two render paths call it:
 * {@link org.wynnvets.mixin.client.legacy.LegacyHotbarMixin LegacyHotbarMixin} for the HUD
 * hotbar, and {@link org.wynnvets.listeners.LegacyHighlightEventListener
 * LegacyHighlightEventListener} for inventory and container screens. The guards are in here, so
 * the callers add none: {@link LegacyItemHandler#isLegacyItem} also covers the
 * {@code legacyItemHighlighting} setting.</p>
 *
 * <p>While the retro pack is live with its {@code highlights} part on
 * ({@link RetroModeManager#isPartLive}) the highlight is only an
 * outlined circle, in the configured foreground colour: no gradient, and
 * the player's saved style is left alone. Once {@link Subsystem#LEGACY_SPRITE} is off there is no
 * circle to draw, so the gradient is drawn then too.</p>
 */
public final class LegacyHighlightPainter {

    private LegacyHighlightPainter() {}

    /**
     * Draws the legacy highlight over the 16&times;16 slot at {@code (x, y)}, if {@code stack}
     * is a legacy item and the feature is on. Does nothing otherwise.
     *
     * @param guiGraphics the graphics context to draw into
     * @param stack       the stack in the slot
     * @param x           the slot's left edge, in GUI-scaled pixels
     * @param y           the slot's top edge, in GUI-scaled pixels
     */
    public static void paintIfLegacy(
            GuiGraphicsExtractor guiGraphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        if (!LegacyItemHandler.isLegacyItem(stack)) return;

        boolean retro = RetroModeManager.isPartLive(RetroPart.HIGHLIGHTS);
        if (!retro || !Subsystem.LEGACY_SPRITE.isOn()) {
            guiGraphics.fillGradient(
                    x,
                    y,
                    x + 16,
                    y + 16,
                    LegacyItemStyle.getBackgroundGradientTopColor(),
                    LegacyItemStyle.getBackgroundGradientBottomColor());
        }
        Subsystem.LEGACY_SPRITE.run(() -> LegacyHighlightSprite.draw(guiGraphics, retro, x, y));
    }
}
