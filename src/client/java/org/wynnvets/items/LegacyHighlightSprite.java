package org.wynnvets.items;

import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.wynnvets.config.LegacyItemStyle;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.config.VetsConfigSchema;

/**
 * The sprite of the legacy-item highlight: one of Wynntils' highlight textures, drawn with
 * Wynntils' {@link RenderUtils}. {@link LegacyHighlightPainter} calls it through
 * {@link org.wynnvets.subsystem.Subsystem#LEGACY_SPRITE LEGACY_SPRITE}. Everything of Wynntils'
 * that the highlight draws with is in here, so that losing it loses only the sprite.
 */
final class LegacyHighlightSprite {

    /** Parallel to {@link VetsConfigSchema#VALID_SPRITES} (same index = same sprite). */
    private static final Texture[] TEXTURES = {
        Texture.HIGHLIGHT_WYNN,
        Texture.HIGHLIGHT_TAG,
        Texture.HIGHLIGHT_CIRCLE_TRANSPARENT,
        Texture.HIGHLIGHT_CIRCLE_OPAQUE,
        Texture.HIGHLIGHT_CIRCLE_OUTLINE_LARGE,
        Texture.HIGHLIGHT_CIRCLE_OUTLINE_SMALL,
        Texture.HIGHLIGHT_BOX_TRANSPARENT,
        Texture.HIGHLIGHT_BOX_OPAQUE,
        Texture.HIGHLIGHT_BOX_GRADIENT_1,
        Texture.HIGHLIGHT_BOX_GRADIENT_2,
    };

    private LegacyHighlightSprite() {}

    /**
     * Draws the sprite over the 16&times;16 slot at {@code (x, y)}, in the configured colour.
     *
     * @param retro whether to draw retro's outlined circle rather than the configured sprite
     */
    static void draw(GuiGraphicsExtractor guiGraphics, boolean retro, int x, int y) {
        RenderUtils.drawSprite(
                guiGraphics,
                retro ? Texture.HIGHLIGHT_CIRCLE_OUTLINE_LARGE : configured(),
                CustomColor.fromARGBInt(LegacyItemStyle.getForegroundColor()),
                x - 10,
                y - 10,
                36,
                36);
    }

    /** The configured sprite. An unknown name falls back to {@link Texture#HIGHLIGHT_WYNN}. */
    private static Texture configured() {
        String name = VetsConfig.getString(VetsConfigKeys.LEGACY_ITEM_FOREGROUND_SPRITE);
        if (name != null) {
            for (int i = 0; i < VetsConfigSchema.VALID_SPRITES.length; i++) {
                if (VetsConfigSchema.VALID_SPRITES[i].equalsIgnoreCase(name)) return TEXTURES[i];
            }
        }
        return Texture.HIGHLIGHT_WYNN;
    }
}
