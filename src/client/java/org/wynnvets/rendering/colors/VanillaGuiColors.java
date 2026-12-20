package org.wynnvets.rendering.colors;

/**
 * The colours of vanilla's container screens that the mod draws in, as opaque ARGB
 * ({@code 0xAARRGGBB}) for {@code GuiGraphicsExtractor}, read off vanilla's
 * {@code gui/container/inventory.png}.
 *
 * <p>Every constant has alpha {@code 0xFF}, which {@code VanillaGuiColorsTest} pins.
 * {@code GuiGraphicsExtractor.text} skips a colour whose alpha is 0 and {@code fill} blends one in
 * at alpha 0, so an RGB value passed where they take ARGB draws nothing at all.</p>
 *
 * <p>Constants only, so no {@code <clinit>} and no Minecraft class loads with this one.</p>
 */
public final class VanillaGuiColors {

    /** A slot's light bottom and right edge. */
    public static final int SLOT_HIGHLIGHT = 0xFFFFFFFF;

    private VanillaGuiColors() {}
}
