package org.wynnvets.config;

import com.wynntils.utils.render.Texture;
import java.util.Set;

/**
 * The look of a legacy item's slot highlight, resolved from the {@code legacyItem*} settings. A
 * highlight has two layers: a vertical colour gradient, each end with its own opacity, and a
 * tinted Wynntils highlight sprite over it. The colour {@code transparent} draws nothing,
 * whatever the opacity.
 */
public final class LegacyItemStyle {

    /** Parallel to {@link VetsConfigSchema#VALID_SPRITES} (same index = same sprite). */
    private static final Texture[] FOREGROUND_TEXTURES = {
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

    private LegacyItemStyle() {}

    // ── Colour validation ──────────────────────────────────────────────

    public static Set<String> getColorNames() {
        return NamedColor.getNames();
    }

    public static boolean isValidColor(String value) {
        return NamedColor.isValid(value);
    }

    public static boolean isValidSprite(String value) {
        if (value == null) return false;
        for (String s : VetsConfigSchema.VALID_SPRITES) {
            if (s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    // ── Resolved rendering values ─────────────────────────────────────

    /** The gradient's top colour as ARGB. An unknown colour name falls back to orange. */
    public static int getBackgroundGradientTopColor() {
        String name = VetsConfig.getString(VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_TOP);
        int rgb = NamedColor.getRgbOrDefault(name, 0xFFA500);
        int opacity =
                (int)
                        VetsConfig.getLong(
                                VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_TOP_OPACITY);
        if ("transparent".equalsIgnoreCase(name)) return 0x00000000;
        return NamedColor.withAlpha(rgb, opacity);
    }

    /** The gradient's bottom colour as ARGB. An unknown colour name falls back to crimson. */
    public static int getBackgroundGradientBottomColor() {
        String name = VetsConfig.getString(VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM);
        int rgb = NamedColor.getRgbOrDefault(name, 0xDC143C);
        int opacity =
                (int)
                        VetsConfig.getLong(
                                VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM_OPACITY);
        if ("transparent".equalsIgnoreCase(name)) return 0x00000000;
        return NamedColor.withAlpha(rgb, opacity);
    }

    /** The sprite's tint as opaque ARGB. An unknown colour name falls back to orange. */
    public static int getForegroundColor() {
        String name = VetsConfig.getString(VetsConfigKeys.LEGACY_ITEM_FOREGROUND_COLOR);
        if (name != null) {
            if ("transparent".equalsIgnoreCase(name)) return 0x00000000;
            Integer rgb = NamedColor.getRgb(name);
            if (rgb != null) return 0xFF000000 | rgb;
        }
        return 0xFFFFA500;
    }

    /** A colour name's RGB, with no alpha, for chat. An unknown name falls back to orange. */
    public static int getColorRgb(String name) {
        return NamedColor.getRgbOrDefault(name, 0xFFA500);
    }

    /** The highlight sprite. An unknown name falls back to {@link Texture#HIGHLIGHT_WYNN}. */
    public static Texture getForegroundTexture() {
        String name = VetsConfig.getString(VetsConfigKeys.LEGACY_ITEM_FOREGROUND_SPRITE);
        if (name != null) {
            for (int i = 0; i < VetsConfigSchema.VALID_SPRITES.length; i++) {
                if (VetsConfigSchema.VALID_SPRITES[i].equalsIgnoreCase(name))
                    return FOREGROUND_TEXTURES[i];
            }
        }
        return Texture.HIGHLIGHT_WYNN;
    }
}
