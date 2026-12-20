package org.wynnvets.distribute.walker;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.mc.event.MenuEvent;
import com.wynntils.mc.event.ScreenClosedEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.distribute.MembersGui;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.ContainerScreens;

/**
 * Walks every page of the {@code "<guild>: Members"} GUI and collects each tile's name and lore,
 * for callers that need what only the tiles show: guild objectives
 * ({@link org.wynnvets.distribute.distributor.ObjectivesDistributor ObjectivesDistributor}) and
 * objective streaks ({@link org.wynnvets.laurels.StreakCrawl StreakCrawl}).
 *
 * <p>It binds and scans as {@link MembersListSearcher} does, but only pages forward: the walk
 * starts on page 1 of a menu its caller opens right after {@link #armWalk}. When there is no Next
 * Page left it calls back with everything collected. A walk that loses its menu, or makes no
 * progress for {@link #STALL_TICKS}, stops the run instead
 * ({@link org.wynnvets.distribute.DistributeRuns#stop(String) DistributeRuns.stop}) and never calls
 * back.</p>
 */
public final class MembersListWalker {

    /** Hard cap on page clicks per walk to bound runaway loops. */
    private static final int MAX_PAGES = 30;

    /** A walk that has not moved on (armed, bound to its menu or clicked a page) for this long,
     *  ~10 s, has stalled and stops the run. Chosen, not observed: well above a page turn's round
     *  trip, and the same as {@code GuildLogWalker}'s overall timeout. */
    private static final int STALL_TICKS = 200;

    /** Debounce before {@link #scanAndPaginate()}, counted from the <em>last</em> trigger. Copied
     *  from {@code MembersListSearcher}'s constant of the same name, for the same reason. */
    private static final int SCAN_DELAY_TICKS = 2;

    /** One member's tile: their tile name and the unformatted lore lines. */
    public record MemberEntry(String legacyName, List<String> loreLines) {}

    /** Called once, when the walk has reached the last page or {@link #MAX_PAGES}. */
    @FunctionalInterface
    public interface Completion {
        void onComplete(List<MemberEntry> members);
    }

    private static final MembersListWalker INSTANCE = new MembersListWalker();

    private static volatile boolean active = false;
    private static volatile int membersContainerId = -1;
    private static volatile int pagesClicked = 0;

    /** Bumped by every {@link #scheduleScan()} and every {@link #stop()}; a scheduled scan
     *  runs only if it is still the latest. */
    private static volatile int scanToken = 0;

    private static volatile Completion completion = null;

    /** The reason the stall watchdog stops the run with, set by {@link #armWalk} and cleared by
     *  {@link #stop()}. */
    private static volatile String timeoutReason = null;

    private static final List<MemberEntry> collected = new ArrayList<>();

    /** The page the last Next click was made from, tile slot to name, or {@code null} before
     *  the first click; see {@link #advanceOrFinish}. */
    private static volatile Map<Integer, String> tilesAtLastClick = null;

    /** Bumped by every {@link #armStallWatchdog()} and every {@link #stop()}, so only the
     *  latest watchdog of a live walk can fire. */
    private static volatile int stallToken = 0;

    private MembersListWalker() {}

    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered MembersListWalker on Wynntils event bus");
    }

    /** Disarms the walk without running any callback, for
     *  {@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()} on a
     *  disconnect. */
    public static void cancel() {
        stop();
    }

    /**
     * Arms the walk for the next Members menu to open. The caller then opens it, through
     * {@link org.wynnvets.distribute.opener.GuildManageOpener#openManageMembers()
     * GuildManageOpener.openManageMembers()}.
     *
     * @param timeoutReason what the run is stopped with if the walk stalls, in the form
     *     {@link org.wynnvets.distribute.DistributeRuns#stop(String) DistributeRuns.stop} takes,
     *     e.g. {@code "the objectives walk timed out"}
     * @param onComplete called with the members collected, only the first of any whose tile names
     *     coincide. Short of the whole roster if the walk ended at {@link #MAX_PAGES}, or scanned a
     *     page before all its tiles had arrived
     */
    public static void armWalk(String timeoutReason, Completion onComplete) {
        active = true;
        completion = onComplete;
        MembersListWalker.timeoutReason = timeoutReason;
        pagesClicked = 0;
        scanToken++;
        collected.clear();
        tilesAtLastClick = null;
        // Bind only on the next MenuOpenedEvent.Pre: the caller opens a fresh
        // menu right after arming, so one already open is about to be replaced.
        membersContainerId = -1;
        armStallWatchdog();
    }

    private static void stop() {
        active = false;
        completion = null;
        timeoutReason = null;
        membersContainerId = -1;
        pagesClicked = 0;
        scanToken++;
        collected.clear();
        tilesAtLastClick = null;
        stallToken++;
    }

    /**
     * Ends the walk without its callback and stops the run with {@code reason}, closing the
     * Members menu first when {@code closeMenu} is set and one is still on top.
     */
    private static void abandon(String reason, boolean closeMenu) {
        VetsLogger.debug(
                "MembersListWalker: abandoning walk ({}) after {} members",
                reason,
                collected.size());
        stop();
        if (closeMenu) MembersGui.closeIfOpen();
        DistributeRuns.stop(reason);
    }

    /** (Re)starts the {@link #STALL_TICKS} watchdog; a later call or {@link #stop()}
     *  supersedes it. */
    private static void armStallWatchdog() {
        final int myToken = ++stallToken;
        Managers.TickScheduler.scheduleLater(
                () -> {
                    if (myToken != stallToken || !active) return;
                    abandon(timeoutReason, true);
                },
                STALL_TICKS);
    }

    @SubscribeEvent
    public void onMenuOpenPre(MenuEvent.MenuOpenedEvent.Pre event) {
        if (!active) return;
        if (membersContainerId != -1) return;
        if (!StyledText.fromComponent(event.getTitle()).matches(MembersGui.TITLE_PATTERN)) return;
        membersContainerId = event.getContainerId();
        VetsLogger.debug("MembersListWalker: bound to menu id={}", membersContainerId);
        armStallWatchdog();
    }

    @SubscribeEvent
    public void onMenuClose(MenuEvent.MenuClosedEvent event) {
        if (!active) return;
        if (event.getContainerId() != membersContainerId) return;
        // Wynntils posts this only for a close sent by the server; onScreenClosed
        // notices the player's Esc.
        abandon("the Members menu closed", false);
    }

    /**
     * Notices a client-side close of the bound menu, such as the player's Esc, which posts no
     * {@link MenuEvent.MenuClosedEvent}: any screen closing during a bound walk schedules the
     * usual scan, which then finds the menu gone and stops the run.
     */
    @SubscribeEvent
    public void onScreenClosed(ScreenClosedEvent.Post event) {
        if (!active) return;
        if (membersContainerId == -1) return;
        scheduleScan();
    }

    @SubscribeEvent
    public void onSetContent(ContainerSetContentEvent.Post event) {
        if (!active) return;
        if (event.getContainerId() != membersContainerId) return;
        scheduleScan();
    }

    @SubscribeEvent
    public void onSetSlot(ContainerSetSlotEvent.Post event) {
        if (!active) return;
        if (event.getContainerId() != membersContainerId) return;
        int slot = event.getSlot();
        if (slot != MembersGui.NEXT_PAGE_SLOT && !MembersGui.isTileSlot(slot)) return;
        scheduleScan();
    }

    /** Schedules a scan {@link #SCAN_DELAY_TICKS} from now, superseding any scan not yet run.
     *  Each call posts its own lambda: the scheduler keys tasks by their {@code Runnable}. */
    private static void scheduleScan() {
        final int myToken = ++scanToken;
        Managers.TickScheduler.scheduleLater(
                () -> {
                    if (myToken != scanToken) return;
                    scanAndPaginate();
                },
                SCAN_DELAY_TICKS);
    }

    private static void scanAndPaginate() {
        if (!active) return;

        AbstractContainerScreen<?> screen = ContainerScreens.currentWithId(membersContainerId);
        if (screen == null) {
            abandon("the Members menu is not open", true);
            return;
        }

        List<ItemStack> items = screen.getMenu().getItems();

        Map<Integer, String> pageTiles = collectVisiblePage(items);
        advanceOrFinish(items, pageTiles);
    }

    /**
     * Adds the current page's tiles to {@link #collected}, skipping names already there (a re-scan
     * of the page), and returns the page, tile slot to name.
     */
    private static Map<Integer, String> collectVisiblePage(List<ItemStack> items) {
        Map<Integer, String> pageTiles = new HashMap<>();
        for (int slot = 0; slot < items.size(); slot++) {
            if (!MembersGui.isTileSlot(slot)) continue;

            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;

            String name = MembersGui.tileName(stack);
            pageTiles.put(slot, name);
            if (anyMatchesName(name)) continue;

            collected.add(new MemberEntry(name, readLore(stack)));
        }
        return pageTiles;
    }

    /**
     * Clicks Next Page, or finishes the walk when there is none or at {@link #MAX_PAGES}. After a
     * click it does neither until {@link MembersGui#pageTurned} says the page has changed, so a
     * re-scan of the old page, or of one only partly updated, cannot click twice. A click that
     * never lands ends the walk through the stall watchdog.
     */
    private static void advanceOrFinish(List<ItemStack> items, Map<Integer, String> pageTiles) {
        if (tilesAtLastClick != null && !MembersGui.pageTurned(tilesAtLastClick, pageTiles)) {
            VetsLogger.debug("MembersListWalker: page not turned yet, not clicking again");
            return;
        }
        if (pagesClicked >= MAX_PAGES) {
            finishWalk();
            return;
        }

        if (!MembersGui.clickPaginationIfPresent(
                items,
                MembersGui.NEXT_PAGE_SLOT,
                MembersGui.NEXT_PAGE_PATTERN,
                membersContainerId)) {
            finishWalk();
            return;
        }
        pagesClicked++;
        tilesAtLastClick = pageTiles;
        armStallWatchdog();
    }

    private static boolean anyMatchesName(String name) {
        for (MemberEntry e : collected) {
            if (e.legacyName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private static List<String> readLore(ItemStack stack) {
        ItemLore lore = stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        List<String> out = new ArrayList<>(lore.lines().size());
        for (Component line : lore.lines()) {
            out.add(StyledText.fromComponent(line).getStringWithoutFormatting());
        }
        return out;
    }

    private static void finishWalk() {
        VetsLogger.debug(
                "MembersListWalker: walk complete — {} members across {} page clicks",
                collected.size(),
                pagesClicked);
        Completion cb = completion;
        List<MemberEntry> snapshot = new ArrayList<>(collected);
        stop();
        if (cb != null) cb.onComplete(snapshot);
    }
}
