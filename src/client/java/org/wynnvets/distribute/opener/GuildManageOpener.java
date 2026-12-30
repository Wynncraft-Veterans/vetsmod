package org.wynnvets.distribute.opener;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.MenuEvent;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.distribute.command.OutboundCommand;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.ContainerScreens;

/**
 * Opens the Guild Management GUI's Members or Guild Log view: sends {@code /guild manage}, then
 * clicks the right tile in the {@code "<guild>: Manage"} menu.
 *
 * <ul>
 *   <li>{@link #openManageMembers()} cancels the Manage menu in
 *       {@link MenuEvent.MenuOpenedEvent.Pre}, so it never flashes up, and clicks the fixed
 *       {@link #MEMBERS_SLOT}, as Wynntils' {@code GuildBankHotkeyFeature} does.</li>
 *   <li>{@link #openGuildLog()} lets the Manage menu render and finds the Guild Log tile by its
 *       hover name, because its slot is not fixed: Wynntils hard-codes none, and Wynncraft has
 *       moved the Manage tiles before. It does not send {@code /guild log}, which Wynncraft drops
 *       shortly after a menu close ({@code vetsmod_distribute.md} §6 point 1).</li>
 * </ul>
 *
 * <p>Neither reports whether it worked. A caller learns of a failed open from its own timeout (the
 * searcher's watchdog, the Members walker's or the log walker's), and none of those disarms the
 * arm here: it waits, through any other menus, until a Manage menu opens, {@link #ARM_TTL_MS} has
 * passed or {@link #cancel()} is called on a disconnect.</p>
 */
public final class GuildManageOpener {

    /** Title shown on the GUI opened by {@code /guild manage}. */
    private static final Pattern MANAGE_TITLE_PATTERN = Pattern.compile(".+: Manage");

    /** Hover-name pattern that identifies the Guild Log tile in the
     *  Manage GUI. Mirrors Wynntils'
     *  {@code CustomGuildLogScreenFeature.GUILD_LOG_ITEM_PATTERN}. */
    private static final Pattern GUILD_LOG_ITEM_PATTERN = Pattern.compile("§7§lGuild Log");

    /** Top-left slot of the Manage GUI — the "Manage Members" key icon. */
    private static final int MEMBERS_SLOT = 0;

    /** An arm older than this is cleared, unused, when the next menu opens: its
     *  {@code /guild manage} went unanswered. 10 s, below the searcher's 15 s watchdog, so an
     *  arm a run has given up on cannot catch a much later Manage menu. Chosen, not observed.
     *  Checked lazily, so no timer runs. */
    private static final long ARM_TTL_MS = 10_000;

    private enum Target {
        MEMBERS,
        LOG
    }

    private static final GuildManageOpener INSTANCE = new GuildManageOpener();

    /** What we're navigating to, or {@code null}. {@code MEMBERS} is consumed by the next Manage
     *  menu to open, {@code LOG} once such a menu's content has been scanned. */
    private static volatile Target target = null;

    /** {@link System#nanoTime()} when {@link #target} was last set. */
    private static volatile long armedAtNanos;

    /** Container id of the Manage menu we're driving (Log path only). */
    private static volatile int manageContainerId = -1;

    private GuildManageOpener() {}

    /** Registers this opener on Wynntils' event bus, which exists from
     *  {@link org.wynnvets.VetsmodClient#onClientStarted() VetsmodClient.onClientStarted()} on. */
    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered GuildManageOpener on Wynntils event bus");
    }

    /** Disarms the open without running any callback, and drops a {@code /guild manage} still
     *  waiting in Wynntils' queue, for
     *  {@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()} on a
     *  disconnect. */
    public static void cancel() {
        target = null;
        manageContainerId = -1;
        OutboundCommand.dropQueued("guild manage");
    }

    /** Sends {@code /guild manage}, ahead of anything queued ({@link OutboundCommand}), and arms
     *  the intercept that goes straight on from the Manage menu to the Members menu. */
    public static void openManageMembers() {
        target = Target.MEMBERS;
        armedAtNanos = System.nanoTime();
        manageContainerId = -1;
        OutboundCommand.queueFront("guild manage");
    }

    /** Sends {@code /guild manage}, ahead of anything queued ({@link OutboundCommand}), and arms
     *  the scan that clicks the Manage menu's Guild Log tile. */
    public static void openGuildLog() {
        target = Target.LOG;
        armedAtNanos = System.nanoTime();
        manageContainerId = -1;
        OutboundCommand.queueFront("guild manage");
    }

    /** Whether an arm is live, clearing one older than {@link #ARM_TTL_MS}. */
    private static boolean armLive() {
        if (target == null) return false;
        if (System.nanoTime() - armedAtNanos <= ARM_TTL_MS * 1_000_000L) return true;
        VetsLogger.debug("GuildManageOpener: {} arm expired unanswered", target);
        target = null;
        manageContainerId = -1;
        return false;
    }

    @SubscribeEvent
    public void onMenuOpenPre(MenuEvent.MenuOpenedEvent.Pre event) {
        if (!armLive() || target != Target.MEMBERS) return;

        StyledText title = StyledText.fromComponent(event.getTitle());
        if (!title.matches(MANAGE_TITLE_PATTERN)) {
            VetsLogger.debug(
                    "GuildManageOpener: title [{}] did not match Manage pattern; arm kept",
                    title.getString());
            return;
        }
        target = null;

        try {
            event.setCanceled(true);
        } catch (LinkageError e) {
            // The menu shows for a moment, and the click below still leaves it.
            VetsLogger.debug("GuildManageOpener: this event can no longer be cancelled", e);
        }

        AbstractContainerMenu container =
                event.getMenuType().create(event.getContainerId(), McUtils.inventory());
        ContainerUtils.clickOnSlot(
                MEMBERS_SLOT,
                event.getContainerId(),
                InputConstants.MOUSE_BUTTON_LEFT,
                container.getItems());
    }

    @SubscribeEvent
    public void onMenuOpenPost(MenuEvent.MenuOpenedEvent.Post event) {
        if (!armLive() || target != Target.LOG) return;
        if (manageContainerId != -1) return;
        StyledText title = StyledText.fromComponent(event.getTitle());
        if (!title.matches(MANAGE_TITLE_PATTERN)) return;
        manageContainerId = event.getContainerId();
        VetsLogger.debug(
                "GuildManageOpener: Manage menu open (id={}), waiting for items to find Log tile",
                manageContainerId);
    }

    @SubscribeEvent
    public void onSetContent(ContainerSetContentEvent.Post event) {
        if (target != Target.LOG) return;
        if (event.getContainerId() != manageContainerId) return;

        AbstractContainerScreen<?> screen = ContainerScreens.currentWithId(manageContainerId);
        if (screen == null) return;

        List<ItemStack> items = screen.getMenu().getItems();
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;
            StyledText hover = StyledText.fromComponent(stack.getHoverName());
            if (hover.matches(GUILD_LOG_ITEM_PATTERN)) {
                VetsLogger.debug("GuildManageOpener: Guild Log tile at slot {}, clicking", slot);
                ContainerUtils.clickOnSlot(
                        slot, manageContainerId, InputConstants.MOUSE_BUTTON_LEFT, items);
                target = null;
                manageContainerId = -1;
                return;
            }
        }
        // No tile to click: close the Manage menu we opened rather than leave
        // it on screen. The log walker's overall timeout then stops the run.
        VetsLogger.debug("GuildManageOpener: Guild Log tile not found in Manage items, closing");
        LocalPlayer player = McUtils.player();
        if (player != null) player.closeContainer();
        target = null;
        manageContainerId = -1;
    }
}
