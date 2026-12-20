package org.wynnvets.mwe.anni.outline;

import java.util.Locale;
import net.minecraft.ChatFormatting;

/**
 * The role colours for the highlight overlay and for chat: {@code
 * AnniOutlineRegistry#ownPartyEntry} takes the outline and nametag colour from here, and {@link
 * org.wynnvets.mwe.anni.render.AnniHoverBuilder#roleColor AnniHoverBuilder#roleColor} the colour of
 * a role in chat.
 *
 * <p>The spec names vanilla {@link ChatFormatting} codes rather than hex values, so an outline is
 * derived from the code and matches the same colour in chat.</p>
 *
 * <p>The boss bar has its own table, {@code VetsBossBarContentBuilder.roleColor}, which differs on
 * purpose ({@code TANK} is blue and {@code FILL} dark aqua there). Keep the two separate.</p>
 */
public final class AnniOutlinePalette {

    private AnniOutlinePalette() {}

    /** The colour of a role code (case-insensitive):
     *  <ul>
     *    <li>{@code FILL} → {@code §f} white</li>
     *    <li>{@code TANK} → {@code §b} aqua</li>
     *    <li>{@code HEAL} / {@code HEALER} → {@code §a} green</li>
     *    <li>{@code TERTIARY} → {@code §d} light purple</li>
     *    <li>{@code SECONDARY} → {@code §e} yellow</li>
     *    <li>{@code PRIMARY} → {@code §c} red</li>
     *  </ul>
     *  Unknown or null → light grey, the colour of the other-vets-party tier, so a party member
     *  with an unrecognised role still doesn't read as an outsider. */
    public static ChatFormatting chatFormattingForRole(String role) {
        if (role == null) return ChatFormatting.GRAY;
        switch (role.toUpperCase(Locale.ROOT)) {
            case "FILL":
                return ChatFormatting.WHITE;
            case "TANK":
                return ChatFormatting.AQUA;
            case "HEAL":
            case "HEALER":
                return ChatFormatting.GREEN;
            case "TERTIARY":
                return ChatFormatting.LIGHT_PURPLE;
            case "SECONDARY":
                return ChatFormatting.YELLOW;
            case "PRIMARY":
                return ChatFormatting.RED;
            default:
                return ChatFormatting.GRAY;
        }
    }
}
