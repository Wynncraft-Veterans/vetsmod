package org.wynnvets.config;

/**
 * Which keys the player can set with {@code /wv config}, how that command types them, and the
 * valid values of the keys that take a fixed set of names. Colour names are {@link NamedColor}'s.
 */
public final class VetsConfigSchema {
    /** Valid values for {@link VetsConfigKeys#VETS_ANNI_ROLE_STYLE}. */
    public static final String[] VALID_ROLE_STYLES = {
        "descriptive", "short", "formal",
    };

    /** Valid values for {@link VetsConfigKeys#VETS_ANNI_FLASH_INTENSITY}. */
    public static final String[] VALID_FLASH_INTENSITIES = {
        "subtle", "normal", "strong",
    };

    /** The keys {@code /wv config} can set, in the order it lists them. */
    public static final String[] USER_CONFIG_KEYS = {
        VetsConfigKeys.ENABLED,
        VetsConfigKeys.LEGACY_ITEM_HIGHLIGHTING,
        VetsConfigKeys.LEGACY_ITEM_SHOW_ENCHANTMENTS,
        VetsConfigKeys.LEGACY_ITEM_UNDERROLLING,
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_TOP,
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_TOP_OPACITY,
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM,
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM_OPACITY,
        VetsConfigKeys.LEGACY_ITEM_FOREGROUND_SPRITE,
        VetsConfigKeys.LEGACY_ITEM_FOREGROUND_COLOR,
        VetsConfigKeys.PRINT_MOTD,
        VetsConfigKeys.PRINT_ANNI,
        VetsConfigKeys.VETS_ANNI_SHOW_HOVER_DETAILS,
        VetsConfigKeys.VETS_ANNI_PROMPT_RSVP,
        VetsConfigKeys.VETS_ANNI_SHOW_PREDICTION,
        VetsConfigKeys.VETS_ANNI_ROLE_STYLE,
        VetsConfigKeys.VETS_ANNI_BOSSBAR_ENABLED,
        VetsConfigKeys.VETS_ANNI_FLASH_INTENSITY,
        VetsConfigKeys.VETS_ANNI_FLASH_SOUND,
        VetsConfigKeys.VETS_ANNI_OUTLINES_ENABLED,
        VetsConfigKeys.VETS_ANNI_NAMETAGS_ENABLED,
        VetsConfigKeys.VETS_ANNI_ZONE_LINES,
        VetsConfigKeys.VETS_ANNI_SCROLL_WAYPOINT,
        VetsConfigKeys.VETS_ANNI_CHAT_ALERTS,
        VetsConfigKeys.VETS_ANNI_GHOSTS_PROMPT,
        VetsConfigKeys.VETS_ANNI_PARTY_REPORT_ENABLED,
        VetsConfigKeys.PRINT_BRIDGE_MESSAGES,
        VetsConfigKeys.PRINT_SUCCESSFUL_AUTH,
        VetsConfigKeys.SHOW_SUPPORTER_GLINTS,
        VetsConfigKeys.COLOR_BLIND_MODE,
        VetsConfigKeys.HANDLE_SPOILERS,
        VetsConfigKeys.SHOW_EMOTES,
        VetsConfigKeys.MORE_RELIABLE_GUILD_CHECK,
    };

    /**
     * The user-facing keys that take {@code true}, {@code false} or {@code null} (the default
     * behaviour).
     */
    // Package-private for unit tests. See VetsConfigSchemaTest.
    static final String[] TRISTATE_KEYS = {
        VetsConfigKeys.HANDLE_SPOILERS,
    };

    /** The user-facing string keys. Internal string keys are not listed here. */
    // Package-private for unit tests. See VetsConfigSchemaTest.
    static final String[] STRING_CONFIG_KEYS = {
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_TOP,
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM,
        VetsConfigKeys.LEGACY_ITEM_FOREGROUND_SPRITE,
        VetsConfigKeys.LEGACY_ITEM_FOREGROUND_COLOR,
        VetsConfigKeys.VETS_ANNI_ROLE_STYLE,
        VetsConfigKeys.VETS_ANNI_FLASH_INTENSITY,
    };

    /** The user-facing integer keys, stored as longs. Each is a percentage, 0 to 100. */
    // Package-private for unit tests. See VetsConfigSchemaTest.
    static final String[] INT_CONFIG_KEYS = {
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_TOP_OPACITY,
        VetsConfigKeys.LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM_OPACITY,
    };

    /** Valid sprite names for {@link VetsConfigKeys#LEGACY_ITEM_FOREGROUND_SPRITE}, matching
     *  the Wynntils {@code HighlightTexture} enum order (parallel to
     *  {@link org.wynnvets.items.LegacyHighlightSprite LegacyHighlightSprite}'s textures). */
    public static final String[] VALID_SPRITES = {
        "wynn",
        "tag",
        "circle_transparent",
        "circle_opaque",
        "circle_outline_large",
        "circle_outline_small",
        "box_transparent",
        "box_opaque",
        "box_gradient_1",
        "box_gradient_2",
    };

    /**
     * The valid values of a string key that takes neither a colour nor a sprite name, or
     * {@code null} for any other key. {@code /wv config} validates and suggests from it.
     */
    public static String[] fixedValuesOf(String key) {
        if (VetsConfigKeys.VETS_ANNI_ROLE_STYLE.equals(key)) return VALID_ROLE_STYLES;
        if (VetsConfigKeys.VETS_ANNI_FLASH_INTENSITY.equals(key)) return VALID_FLASH_INTENSITIES;
        return null;
    }

    /**
     * Whether {@code value} is one of {@code key}'s {@link #fixedValuesOf fixed values}. The
     * match is exact, so the caller lower-cases first; {@code false} for a key with no list.
     */
    public static boolean isFixedValue(String key, String value) {
        String[] fixed = fixedValuesOf(key);
        if (fixed == null) return false;
        for (String v : fixed) {
            if (v.equals(value)) return true;
        }
        return false;
    }

    public static boolean isUserConfigKey(String key) {
        for (String userKey : USER_CONFIG_KEYS) {
            if (userKey.equals(key)) return true;
        }
        return false;
    }

    public static boolean isTriStateKey(String key) {
        for (String tsKey : TRISTATE_KEYS) {
            if (tsKey.equals(key)) return true;
        }
        return false;
    }

    public static boolean isStringKey(String key) {
        for (String sk : STRING_CONFIG_KEYS) {
            if (sk.equals(key)) return true;
        }
        return false;
    }

    public static boolean isIntKey(String key) {
        for (String ik : INT_CONFIG_KEYS) {
            if (ik.equals(key)) return true;
        }
        return false;
    }

    private VetsConfigSchema() {}
}
