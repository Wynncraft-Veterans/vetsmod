package org.wynnvets.items;

import com.wynntils.utils.mc.McUtils;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.wynnvets.logging.VetsLogger;

/**
 * Names the vanilla enchantment a legacy item carries, in the first of these forms that its
 * tooltip has room for:
 *
 * <ol>
 *   <li>On the powder page (page 2) of a new-format item, a boxed LEGACY ENCHANTMENTS block.</li>
 *   <li>On a V2-era item, whose tooltip shows Minecraft's own enchantment line without its
 *       level, the level added to that line.</li>
 *   <li>On any other tooltip without pages, which is an unidentified item's, a plain text
 *       entry.</li>
 * </ol>
 *
 * <p>The enchantment is read from the stack's {@code minecraft:enchantments} component. On
 * new-format items Wynncraft hides it from the tooltip with {@code minecraft:tooltip_display},
 * but every page's stack still carries it. Modern items carry the component with an empty map,
 * so a non-empty one marks a legacy item, unlike {@link ItemStack#hasFoil()}, which
 * {@code enchantment_glint_override} also sets.</p>
 *
 * <h2>The block</h2>
 * <p>It is laid out like Wynncraft's POWDER SOCKETS block above it. The count is always
 * {@code 1/1}: an item could only ever have one enchantment.</p>
 *
 * <pre>
 *   POWDER SOCKETS        1/1     &lt;- Wynncraft's
 *
 *   ◈ Water II
 *                                 &lt;- inserted from here down
 *   LEGACY ENCHANTMENTS   1/1
 *
 *   ◈ Knockback I
 * </pre>
 *
 * <p>The header is two layers of {@code banner/box} glyphs, encoded as
 * {@link NewFormatRenderer#LEGACY_BOX_BACKGROUND} describes. The back-kern between the layers
 * and the padding before the count are measured with {@link Font#width}, since each glyph's
 * width comes from Wynncraft's resource pack.</p>
 *
 * <p>The cursor is moved with the {@code minecraft:space} font's signed advances: the code point
 * {@code U+D0000 + n} moves it {@code n} pixels, left when {@code n} is negative. Only the
 * count's padding is drawn in that font; the kerns inside the {@code banner/box} and
 * {@code tooltip/socket} runs rely on those fonts resolving the same code points, as Wynntils'
 * {@code BannerBoxFont} does.</p>
 */
final class LegacyEnchantmentRenderer {

    private static final FontDescription BANNER_BOX_FONT = NewFormatRenderer.BANNER_BOX_FONT;
    private static final FontDescription SPACE_FONT = NewFormatRenderer.SPACE_FONT;
    private static final FontDescription SOCKET_FONT =
            new FontDescription.Resource(Identifier.parse("tooltip/socket"));
    private static final FontDescription PAGE_FONT =
            new FontDescription.Resource(Identifier.parse("tooltip/page"));
    private static final FontDescription WYNNCRAFT_FONT =
            new FontDescription.Resource(Identifier.parse("language/wynncraft"));
    private static final FontDescription DEFAULT_FONT =
            new FontDescription.Resource(Identifier.parse("default"));

    /** Base of the {@code minecraft:space} font's signed-advance range. */
    private static final int SPACE_BASE = 0xD0000;

    /** Opening edge of a box in the {@code banner/box} font. */
    private static final char BOX_START = (char) 0xE060;

    /** Box-fill segment drawn behind a space, or behind any character outside A-Z. */
    private static final char BOX_SPACE = (char) 0xE061;

    /** Closing edge of a box in the {@code banner/box} font. */
    private static final char BOX_END = (char) 0xE062;

    /** Background (box fill) alphabet origin — {@code U+E030} is 'A'. */
    private static final char BOX_BG_A = (char) 0xE030;

    /** Foreground (text) alphabet origin — {@code U+E000} is 'A'. */
    private static final char BOX_FG_A = (char) 0xE000;

    /** Trailing terminator Wynncraft appends after a boxed label's lettering. */
    private static final String BOX_TERMINATOR = new String(Character.toChars(0xD0002));

    /**
     * Header label. Uppercase only: {@link #boxGlyph} encodes A-Z and turns anything
     * else into the alphabet's space glyph.
     */
    private static final String HEADER_LABEL = "LEGACY ENCHANTMENTS";

    /** Colour of Wynncraft's own POWDER SOCKETS box fill. */
    private static final int BOX_FILL = 0xFFF2B3;

    /** Indent Wynntils' item-guess block gives its child lines. */
    private static final String GUESS_INDENT = "    ";

    /** Colour of the leading bullet on Wynntils' item-guess lines. */
    private static final ChatFormatting BULLET_COLOR = ChatFormatting.GREEN;

    /** Shadow colour of Wynncraft's boxed labels; see {@link NewFormatRenderer#BOX_SHADOW}. */
    private static final int BOX_SHADOW = NewFormatRenderer.BOX_SHADOW;

    /**
     * The powder element whose {@code tooltip/socket} sprite and colour an enchantment borrows,
     * through Wynncraft's skill elements: strength is Earth, intelligence Water, defence Fire.
     */
    private enum Element {
        EARTH((char) 0xE001, ChatFormatting.DARK_GREEN),
        WATER((char) 0xE003, ChatFormatting.AQUA),
        FIRE((char) 0xE004, ChatFormatting.RED);

        final char sprite;
        final ChatFormatting color;

        Element(char sprite, ChatFormatting color) {
            this.sprite = sprite;
            this.color = color;
        }
    }

    /**
     * The six enchantments Wynncraft ever applied to items, by registry path. Any other is shown
     * in Earth's sprite and colour ({@link #elementFor}) rather than dropped.
     */
    private static final Map<String, Element> ENCHANT_ELEMENTS =
            Map.of(
                    "sharpness", Element.EARTH,
                    "thorns", Element.EARTH,
                    "knockback", Element.WATER,
                    "feather_falling", Element.WATER,
                    "fire_aspect", Element.FIRE,
                    "blast_protection", Element.FIRE);

    private LegacyEnchantmentRenderer() {}

    // ── Public entry point ─────────────────────────────────────────────

    /**
     * Names the enchantment in {@code lines}, in the first form the tooltip has room for (see the
     * class Javadoc).
     *
     * @return {@code true} if the tooltip was changed; {@code false} also when the stack
     *     carries no enchantment
     */
    static boolean showEnchantment(List<Component> lines, ItemStack stack) {
        Holder<Enchantment> enchantment = firstEnchantment(stack);
        if (enchantment == null) return false;
        if (insertEnchantmentBlock(lines, stack, enchantment)) return true;
        if (addLevelToVanillaLine(lines, stack, enchantment)) return true;
        return appendTextEntry(lines, stack, enchantment);
    }

    /**
     * Appends the enchantment as a plain two-line text entry, styled like Wynntils' item-guess
     * block:
     *
     * <pre>
     *   - Possibilities:                                    &lt;- Wynntils'
     *       - Lv. 8 [7 ✦]: Bolt, Fatigue, Thief's Dagger
     *   - Legacy:                                           &lt;- inserted
     *       - Enchantment: Thorns II
     * </pre>
     *
     * <p>It goes at the end of the tooltip's content, above any F3+H debug lines, which on an
     * unidentified item is normally just below the item-guess block. Going by position rather
     * than by the word "Possibilities" works in every locale, and with that block off.</p>
     *
     * <p>A tooltip with the page indicator's font is left alone: pages 1 and 3 of a paged item
     * reach here too, and only its powder page names the enchantment.</p>
     *
     * @return {@code true} if the entry was appended
     */
    private static boolean appendTextEntry(
            List<Component> lines, ItemStack stack, Holder<Enchantment> holder) {
        for (Component line : lines) {
            if (NewFormatRenderer.containsFont(line, PAGE_FONT)) return false;
        }

        String name = enchantmentLabel(stack, holder);
        Element element = elementFor(holder);

        int at = LegacyTooltipRenderer.debugLinesStart(lines);
        lines.add(at, bulletLine("", "Legacy:", null, null));
        lines.add(at + 1, bulletLine(GUESS_INDENT, "Enchantment: ", name, element.color));
        VetsLogger.debug("appendTextEntry: named '{}' at line {}", name, at);
        return true;
    }

    /**
     * Builds one "- Label: value" line in Wynntils' item-guess styling: a green
     * bullet, a grey label, and an optional value in the enchantment's element
     * colour.
     */
    private static MutableComponent bulletLine(
            String indent, String label, String value, ChatFormatting valueColor) {
        MutableComponent text = Component.literal(label).withStyle(ChatFormatting.GRAY);
        if (value != null) {
            text.append(Component.literal(value).withStyle(valueColor));
        }
        return Component.literal(indent)
                .setStyle(Style.EMPTY.withFont(DEFAULT_FONT))
                .append(Component.literal("- ").withStyle(BULLET_COLOR))
                .append(text);
    }

    /**
     * Adds the level to Minecraft's own enchantment line, which Wynncraft's resource pack leaves
     * without one (see {@link #enchantmentLabel(ItemStack, Holder)}).
     *
     * @return {@code true} if a matching line was found and replaced
     */
    private static boolean addLevelToVanillaLine(
            List<Component> lines, ItemStack stack, Holder<Enchantment> holder) {
        String bare = holder.value().description().getString().strip();
        String full = enchantmentLabel(stack, holder);
        if (bare.equals(full)) return false;

        for (int i = 0; i < lines.size(); i++) {
            String plain = ChatFormatting.stripFormatting(lines.get(i).getString());
            if (plain == null || !plain.strip().equals(bare)) continue;

            // Keep vanilla's own styling; only fall back to grey if it carried none.
            Style style = lines.get(i).getStyle();
            if (style.getColor() == null) style = style.withColor(ChatFormatting.GRAY);
            lines.set(i, Component.literal(full).setStyle(style));
            VetsLogger.debug("addLevelToVanillaLine: '{}' -> '{}' at line {}", bare, full, i);
            return true;
        }
        return false;
    }

    /**
     * Inserts the LEGACY ENCHANTMENTS block after the powder block, if this
     * tooltip is page 2.
     *
     * <p>An item with sockets (0/3, say) is recognised by its socket sprites. An item with
     * none (0/0) draws no sprite, only the line "This item has no available Powder
     * Sockets", so there it is the POWDER SOCKETS header itself, read back from its glyphs
     * ({@link LegacyLoreText#isPowderSocketsHeader}), and the block goes after the last
     * content line before the page indicator.</p>
     *
     * @return {@code true} if the block was inserted
     */
    private static boolean insertEnchantmentBlock(
            List<Component> lines, ItemStack stack, Holder<Enchantment> enchantment) {
        // Page 2 is identified by the powder socket sprites; pages 1 and 3 have
        // none.  The banner/box line above them is the POWDER SOCKETS header,
        // whose rendered width is the alignment reference for our own header.
        int firstSocket = -1;
        int lastSocket = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (NewFormatRenderer.containsFont(lines.get(i), SOCKET_FONT)) {
                if (firstSocket < 0) firstSocket = i;
                lastSocket = i;
            }
        }

        int header = -1;
        int insertAt;
        if (firstSocket >= 0) {
            for (int i = firstSocket - 1; i >= 0; i--) {
                if (NewFormatRenderer.containsFont(lines.get(i), BANNER_BOX_FONT)) {
                    header = i;
                    break;
                }
            }
            insertAt = lastSocket + 1;
        } else {
            header = findPowderHeader(lines);
            insertAt = header < 0 ? -1 : endOfPowderContent(lines, header);
        }
        if (header < 0) return false;

        Font font = McUtils.mc().font;
        if (font == null) return false;

        String name = enchantmentLabel(stack, enchantment);
        Element element = elementFor(enchantment);

        int targetWidth = font.width(lines.get(header));
        List<Component> block =
                List.of(
                        Component.empty(),
                        buildHeaderLine(font, targetWidth),
                        Component.empty(),
                        buildEntryLine(name, element));

        lines.addAll(insertAt, block);
        VetsLogger.debug(
                "insertEnchantmentBlock: inserted '{}' at line {} (header at {}, targetWidth={})",
                name,
                insertAt,
                header,
                targetWidth);
        return true;
    }

    /**
     * Returns the index of the POWDER SOCKETS header line, or {@code -1} when no boxed line
     * spells it. Only reached when the tooltip has no socket sprite at all.
     */
    private static int findPowderHeader(List<Component> lines) {
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            if (NewFormatRenderer.containsFont(line, BANNER_BOX_FONT)
                    && LegacyLoreText.isPowderSocketsHeader(line.getString())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Returns where the block goes on a socketless powder page: just after the last
     * non-blank line below the header and above the page indicator and any F3+H debug lines.
     * The block opens with its own blank line, so it sits one line below that content, as
     * it does under the empty sockets of a 0/3 item.
     */
    private static int endOfPowderContent(List<Component> lines, int header) {
        int end = Math.min(lines.size(), LegacyTooltipRenderer.debugLinesStart(lines));
        for (int i = header + 1; i < end; i++) {
            if (NewFormatRenderer.containsFont(lines.get(i), PAGE_FONT)) {
                end = i;
                break;
            }
        }
        int last = end - 1;
        while (last > header && isBlankLine(lines.get(last))) last--;
        return last + 1;
    }

    /** A line with no visible text once formatting, spacing glyphs and kerns are stripped. */
    private static boolean isBlankLine(Component line) {
        String plain =
                LegacyItemHandler.normalizeName(ChatFormatting.stripFormatting(line.getString()));
        return plain == null || plain.isBlank();
    }

    // ── Enchantment lookup ─────────────────────────────────────────────

    /**
     * Returns the stack's enchantment holder, or {@code null} when it has none.
     * Legacy items only ever carry one; if a stack somehow carries several, the
     * first in iteration order wins.
     */
    static Holder<Enchantment> firstEnchantment(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments == null || enchantments.isEmpty()) return null;
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            return holder;
        }
        return null;
    }

    /**
     * Returns a plain "Sharpness I"-style label for the stack's enchantment, or
     * {@code null} when it has none.  Used by the item-dump debug tool.
     */
    static String enchantmentLabel(ItemStack stack) {
        Holder<Enchantment> holder = firstEnchantment(stack);
        if (holder == null) return null;
        return enchantmentLabel(stack, holder);
    }

    /**
     * Formats the stack's level of {@code holder} as "Sharpness I".
     *
     * <p>Not with {@link Enchantment#getFullname}, which takes the numeral from the
     * {@code enchantment.level.N} translation keys: Wynncraft's resource pack blanks those, so it
     * gives {@code "Sharpness "}, with a trailing space and no numeral.</p>
     */
    private static String enchantmentLabel(ItemStack stack, Holder<Enchantment> holder) {
        int level =
                stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
                        .getLevel(holder);
        return holder.value().description().getString().strip() + " " + roman(level);
    }

    /**
     * Roman numeral for an enchantment level. Vanilla enchantments cap at V, and
     * the six Wynncraft ever applied cap lower still; anything beyond falls back
     * to the plain number rather than rendering nothing.
     */
    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }

    /** Falls back to Earth for an enchantment outside the known six. */
    private static Element elementFor(Holder<Enchantment> holder) {
        String path = holder.unwrapKey().map(key -> key.identifier().getPath()).orElse("");
        return ENCHANT_ELEMENTS.getOrDefault(path, Element.EARTH);
    }

    // ── Line construction ──────────────────────────────────────────────

    /**
     * Builds the boxed header with its right-aligned "1/1" count, padded so the
     * count's right edge lands exactly where the POWDER SOCKETS count does.
     */
    private static MutableComponent buildHeaderLine(Font font, int targetWidth) {
        String background = boxBackground(HEADER_LABEL);
        String foreground = boxForeground(HEADER_LABEL);

        // Measure each layer separately: the back-kern is derived from the background
        // layer's width, so it has to be known before the box can be assembled.
        int startWidth = font.width(styled(String.valueOf(BOX_START), BANNER_BOX_FONT));
        int backgroundWidth = font.width(styled(background, BANNER_BOX_FONT));
        int foregroundWidth = font.width(styled(foreground, BANNER_BOX_FONT));

        // The background run opens with a 1px back-kern of its own (see boxBackground), so its
        // first segment is drawn a pixel left of where the run starts. The lettering has to start
        // there too: drawn 1px off the background, the letters read as bold. Wynncraft's POWDER
        // SOCKETS box has the same extra pixel (-84, where we measure 83).
        int backKern = -(backgroundWidth + 1);
        int boxAdvance = startWidth + backgroundWidth + backKern + foregroundWidth;

        // No font of its own: the lettering inherits banner/box from the run it is appended
        // to, which is where the letter alphabet lives (see boxForeground).
        MutableComponent lettering =
                Component.literal(foreground)
                        .setStyle(
                                Style.EMPTY
                                        .withColor(ChatFormatting.BLACK)
                                        .withShadowColor(BOX_SHADOW));
        MutableComponent box =
                Component.empty()
                        .setStyle(Style.EMPTY.withColor(BOX_FILL).withShadowColor(BOX_SHADOW))
                        .append(
                                Component.literal(BOX_START + background + spacer(backKern))
                                        .setStyle(Style.EMPTY.withFont(BANNER_BOX_FONT))
                                        .append(lettering));

        MutableComponent count =
                Component.literal("1/1")
                        .setStyle(
                                Style.EMPTY
                                        .withColor(ChatFormatting.GRAY)
                                        .withFont(WYNNCRAFT_FONT));

        int padding = targetWidth - boxAdvance - font.width(count);

        return Component.empty()
                .setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withFont(DEFAULT_FONT))
                .append(box)
                .append(
                        Component.literal(spacer(padding))
                                .setStyle(Style.EMPTY.withFont(SPACE_FONT)))
                .append(count);
    }

    /** Wraps a raw PUA run in the font needed to measure or draw it. */
    private static MutableComponent styled(String text, FontDescription font) {
        return Component.literal(text).setStyle(Style.EMPTY.withFont(font));
    }

    /**
     * Builds the single entry line: element socket sprite, a space, then the
     * enchantment name in that element's colour.
     */
    private static MutableComponent buildEntryLine(String name, Element element) {
        return Component.empty()
                .setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withFont(WYNNCRAFT_FONT))
                .append(
                        Component.empty()
                                .setStyle(
                                        Style.EMPTY
                                                .withColor(ChatFormatting.WHITE)
                                                .withFont(DEFAULT_FONT))
                                .append(
                                        Component.literal(element.sprite + spacer(-1))
                                                .setStyle(Style.EMPTY.withFont(SOCKET_FONT)))
                                .append(Component.literal(" "))
                                .append(
                                        Component.literal(name)
                                                .setStyle(
                                                        Style.EMPTY
                                                                .withColor(element.color)
                                                                .withFont(DEFAULT_FONT))));
    }

    // ── PUA encoding helpers ───────────────────────────────────────────

    /**
     * Encodes the background layer: the bracket-and-fill run that draws the box
     * itself, one segment per character, each preceded by a 1px back-kern so the
     * segments tile seamlessly.  Excludes the opening bracket, which is measured
     * on its own — everything here is what the back-kern must cancel.
     */
    private static String boxBackground(String label) {
        StringBuilder background = new StringBuilder();
        for (int i = 0; i < label.length(); i++) {
            background.append(spacer(-1)).append(boxGlyph(label.charAt(i), BOX_BG_A, BOX_SPACE));
        }
        return background.append(spacer(-1)).append(BOX_END).toString();
    }

    /**
     * Encodes the foreground layer: the label's letters, drawn on top of the box
     * once the back-kern has returned the cursor to the bracket's interior.
     *
     * <p>The letters must be drawn in {@code banner/box}, which they inherit from the run they are
     * appended to. In {@code minecraft:default} the same code points (U+E000 and up) are an
     * unrelated block of glyphs.</p>
     */
    private static String boxForeground(String label) {
        StringBuilder foreground = new StringBuilder();
        for (int i = 0; i < label.length(); i++) {
            foreground.append(boxGlyph(label.charAt(i), BOX_FG_A, ' '));
        }
        return foreground.append(BOX_TERMINATOR).toString();
    }

    /**
     * Maps an uppercase letter onto one of the box alphabets. Anything that is
     * not A-Z renders as the alphabet's space glyph.
     */
    private static char boxGlyph(char c, char origin, char space) {
        if (c >= 'A' && c <= 'Z') return (char) (origin + (c - 'A'));
        return space;
    }

    /**
     * Encodes a horizontal cursor movement of {@code advance} pixels as a
     * {@code minecraft:space} font codepoint. Negative values move left.
     */
    private static String spacer(int advance) {
        return new String(Character.toChars(SPACE_BASE + advance));
    }
}
