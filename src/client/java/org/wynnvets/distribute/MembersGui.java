package org.wynnvets.distribute;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.text.StyledText;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.ContainerScreens;

/**
 * The layout of Wynncraft's {@code "<guild>: Members"} GUI: its title, its two page buttons, which
 * slots hold player heads, and how a page button is clicked. It mirrors Wynntils'
 * {@code GuildMemberListContainer}; when Wynncraft changes the menu, this is the one file to check
 * against upstream.
 *
 * <h2>Title or container id?</h2>
 * <p>"Is the Members menu open?" has two predicates, and swapping one for the other breaks the
 * path it exists for, because Wynncraft refreshes the menu after every send, sometimes under a new
 * container id:</p>
 * <ul>
 *   <li>By title, {@link #currentByTitle()}, for a job that must survive that refresh or has no
 *       usable id: the presser's presses and refresh check, {@link #closeIfOpen()}, and the
 *       searcher's re-arm and rebind.</li>
 *   <li>By id, {@link ContainerScreens#currentWithId(int)}, for the searcher's and the walker's
 *       scans. They bound an id when the menu opened, and a mismatch is their signal that it is
 *       gone: the searcher rebinds, the walker stops the run.</li>
 * </ul>
 */
public final class MembersGui {

    /** Mirrors {@code GuildMemberListContainer.TITLE_PATTERN}. */
    public static final Pattern TITLE_PATTERN = Pattern.compile(".+: Members");

    /** Mirrors {@code GuildMemberListContainer.getNextItemSlot()}. */
    public static final int NEXT_PAGE_SLOT = 28;

    /** Mirrors {@code GuildMemberListContainer.NEXT_PAGE_PATTERN}. */
    public static final Pattern NEXT_PAGE_PATTERN = Pattern.compile("§a§lNext Page");

    /** Mirrors {@code GuildMemberListContainer.getPreviousItemSlot()}. */
    public static final int PREVIOUS_PAGE_SLOT = 10;

    /** Mirrors {@code GuildMemberListContainer.PREVIOUS_PAGE_PATTERN}. */
    public static final Pattern PREVIOUS_PAGE_PATTERN = Pattern.compile("§a§lPrevious Page");

    // GuildMemberListContainer's ContainerBounds(0, 2, 4, 8). Private because a
    // caller that wants the area wants isTileSlot.
    private static final int BOUNDS_START_ROW = 0;
    private static final int BOUNDS_END_ROW = 4;
    private static final int BOUNDS_START_COL = 2;
    private static final int BOUNDS_END_COL = 8;

    /**
     * Whether {@code slot} is one of the menu's player-head tiles: rows 0–4 × cols 2–8 of the
     * 9-wide grid. Both page buttons sit outside it, in column 1. Only the arithmetic is checked,
     * not the menu's size; a negative slot is never a tile.
     */
    public static boolean isTileSlot(int slot) {
        int row = slot / 9;
        int col = slot % 9;
        return row >= BOUNDS_START_ROW
                && row <= BOUNDS_END_ROW
                && col >= BOUNDS_START_COL
                && col <= BOUNDS_END_COL;
    }

    /** The member name a tile shows, without formatting; empty for no tile. */
    public static String tileName(ItemStack tile) {
        return tile.isEmpty()
                ? ""
                : StyledText.fromComponent(tile.getHoverName()).getStringWithoutFormatting();
    }

    /**
     * Whether a Next or Previous click has landed: {@code now}, the page as scanned (tile slot to
     * name), is non-empty and no slot in it still holds the name it held in {@code before}, the
     * page the click was made from. A slot keeping its name means the old page, or one only partly
     * updated, is still showing.
     *
     * <p>Slot by slot rather than by name set, because tile names are not unique: one member's
     * legacy name can be another's current name, and the two tiles can sit on consecutive pages.
     * Only the same name in the same slot on consecutive pages still reads as not turned.</p>
     */
    public static boolean pageTurned(Map<Integer, String> before, Map<Integer, String> now) {
        if (now.isEmpty()) return false;
        for (Map.Entry<Integer, String> tile : now.entrySet()) {
            if (tile.getValue().equals(before.get(tile.getKey()))) return false;
        }
        return true;
    }

    /**
     * The open Members screen, found by title whatever its container id, or {@code null} if the
     * screen on top is something else. The class Javadoc says when to match on the id instead.
     */
    public static AbstractContainerScreen<?> currentByTitle() {
        return ContainerScreens.currentWithTitle(TITLE_PATTERN);
    }

    /**
     * Closes the Members menu if it is the screen on top ({@link #currentByTitle()}), so it never
     * closes a screen the player has opened since. {@code LocalPlayer.closeContainer()} also sends
     * the server a close packet, without which a later inventory click would be refused as one in
     * a mismatching container.
     */
    public static void closeIfOpen() {
        AbstractContainerScreen<?> screen = currentByTitle();
        LocalPlayer player = McUtils.player();
        if (screen == null || player == null) return;
        VetsLogger.debug(
                "MembersGui: closing the Members menu (screen id={}, containerMenu id={})",
                screen.getMenu().containerId,
                player.containerMenu.containerId);
        player.closeContainer();
    }

    /**
     * Left-clicks {@code slot} in {@code containerId} if it holds an item whose hover name matches
     * {@code pattern}, and returns whether it did. {@code false} means the button is not there:
     * the last page for Next, page 1 for Previous.
     *
     * @param items the item list from {@code screen.getMenu().getItems()}
     * @param slot {@link #NEXT_PAGE_SLOT} or {@link #PREVIOUS_PAGE_SLOT}
     * @param pattern the matching {@link #NEXT_PAGE_PATTERN} or {@link #PREVIOUS_PAGE_PATTERN}
     * @param containerId the caller's bound Members container id
     */
    public static boolean clickPaginationIfPresent(
            List<ItemStack> items, int slot, Pattern pattern, int containerId) {
        if (slot >= items.size()) return false;
        StyledText name = StyledText.fromComponent(items.get(slot).getHoverName());
        if (!name.matches(pattern)) return false;
        ContainerUtils.clickOnSlot(slot, containerId, InputConstants.MOUSE_BUTTON_LEFT, items);
        return true;
    }

    private MembersGui() {}
}
