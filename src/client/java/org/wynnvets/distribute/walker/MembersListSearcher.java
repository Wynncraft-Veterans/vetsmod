package org.wynnvets.distribute.walker;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.mc.event.MenuEvent;
import com.wynntils.mc.event.ScreenClosedEvent;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.distribute.MembersGui;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.ContainerScreens;

/**
 * Pages through the {@code "<guild>: Members"} GUI until it finds a player's tile, then hands the
 * tile's slot to a callback.
 *
 * <p>The search binds the menu's container id when it opens, and scans a page once its slot
 * updates have settled ({@link #SCAN_DELAY_TICKS}). It pages forward first and, when there is no
 * Next Page left, backward: a multi-recipient run searches from whatever page the last recipient
 * left the menu on, so the target can sit on an earlier one. If neither direction finds it, the
 * sweep is run once more, in case a half-updated page hid the tile.</p>
 *
 * <p>The search gives up through the not-found handler after that, at the page cap, when the
 * Members menu is lost, or when the watchdog fires. If the server closes the menu, the run stops
 * instead.</p>
 *
 * <p>Names are compared with the tile's unformatted hover name, ignoring case. That is the member's
 * legacy name if they have one ({@link org.wynnvets.distribute.recipients.NameResolver
 * NameResolver}); {@link #addAlternative} adds a second name to accept.</p>
 */
public final class MembersListSearcher {

    /** Cap on page clicks per sweep, against a runaway loop. Covers a full forward run and a full
     *  backward one on a max-size guild. */
    private static final int MAX_PAGES = 60;

    /** Cap on rebinds per search, so a menu that keeps reopening under new ids can't hold the
     *  searcher for ever. */
    private static final int MAX_REBIND_ATTEMPTS = 3;

    /** Debounce: a page is scanned this many ticks after its <em>last</em> slot update. Wynncraft's
     *  {@code SetSlot} packets for one page can cross a tick boundary, and a scan one tick after
     *  the first update read a half-updated page and missed the player. */
    private static final int SCAN_DELAY_TICKS = 2;

    /** Pause before the retry sweep. On a multi-page guild that sweep's clicks make the server send
     *  the later pages again, which gets round a stale first read; on a single page it only
     *  rescans. */
    private static final int RETRY_DELAY_TICKS = 10;

    /** One retry catches the usual stale-data miss; more would only delay the verdict. */
    private static final int MAX_RETRY_ATTEMPTS = 1;

    /** Hard limit on one search, ~15 s. A 4-page guild swept both ways with a retry should finish
     *  in under 10 s, so reaching this means something is stuck, such as a dropped click. Counted
     *  from {@link #armSearch}, so a search armed before its menu opens has that covered too. */
    private static final int WATCHDOG_TICKS = 300;

    private enum Direction {
        FORWARD,
        BACKWARD
    }

    private static final MembersListSearcher INSTANCE = new MembersListSearcher();

    /** Human-readable label for chat messages; non-null iff armed. */
    private static volatile String displayQuery = null;

    /** Lowercased set of acceptable names; {@link #addAlternative} can add
     *  to it after arming. */
    private static final Set<String> queryLower = ConcurrentHashMap.newKeySet();

    /** Container id of the Members menu we're currently driving. */
    private static volatile int membersContainerId = -1;

    private static volatile int pagesClicked = 0;

    /** Bumped by every {@link #scheduleScan()} and {@link #stop()}; a scheduled scan runs only if
     *  it still holds the latest value. */
    private static volatile int scanToken = 0;

    private static volatile Direction direction = Direction.FORWARD;

    /** Rebinds so far in this search; see {@link #MAX_REBIND_ATTEMPTS}. */
    private static volatile int rebindAttempts = 0;

    /** Retry sweeps so far in this search; see {@link #MAX_RETRY_ATTEMPTS}. */
    private static volatile int retryAttempts = 0;

    /** Bumped by every {@link #armSearch} and {@link #stop()}; the watchdog and the retry's delay
     *  do nothing once the value they captured is stale, so neither outlives its search. */
    private static volatile int watchdogToken = 0;

    /** Callback invoked when the armed name is located. */
    private static volatile SlotMatchHandler matchHandler = null;

    /** Run when the search gives up, or {@code null}. A server-sent close of the menu
     *  ({@link #onMenuClose}) stops the run without it. */
    private static volatile Runnable notFoundHandler = null;

    /** Receives the slot of the matched tile in the open Members menu, once the search has ended.
     *  Read the container from the live screen, and again for anything done later: a send's refresh
     *  can replace its id. */
    @FunctionalInterface
    public interface SlotMatchHandler {
        void onMatch(int slot);
    }

    private MembersListSearcher() {}

    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered MembersListSearcher on Wynntils event bus");
    }

    /** Disarms the search without running any callback, for
     *  {@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()} on a
     *  disconnect. */
    public static void cancel() {
        stop();
    }

    /**
     * Arms the searcher for {@code name}, replacing any search in progress without running its
     * callbacks.
     *
     * @param handler run when the name is found; must not be null
     * @param onNotFound run when the search gives up, or {@code null}
     * @param bindOpenMenu whether to start at once in a Members menu that is already open.
     *     {@code false} when the caller is about to open a fresh one, which would replace it; the
     *     search then waits for that one to open
     */
    public static void armSearch(
            String name, SlotMatchHandler handler, Runnable onNotFound, boolean bindOpenMenu) {
        displayQuery = name;
        queryLower.clear();
        if (name != null && !name.isEmpty()) {
            queryLower.add(name.toLowerCase(Locale.ROOT));
        }
        matchHandler = handler;
        notFoundHandler = onNotFound;
        pagesClicked = 0;
        rebindAttempts = 0;
        retryAttempts = 0;
        direction = Direction.FORWARD;

        // The watchdog covers a stall in which no further event arrives: the menu
        // never opens, a page click is dropped, or another screen replaces the
        // menu. It can't be relied on when a scheduled task throws: Wynntils'
        // TickSchedulerManager doesn't catch, and runs that task again every tick.
        final int myWatchdog = ++watchdogToken;
        Managers.TickScheduler.scheduleLater(
                () -> {
                    if (myWatchdog != watchdogToken) return;
                    if (displayQuery == null) return;
                    VetsLogger.debug(
                            "MembersListSearcher: watchdog timeout for [{}] after {} ticks",
                            displayQuery,
                            WATCHDOG_TICKS);
                    ChatUtils.sendLocalMessage(
                            Component.literal("Search for " + displayQuery + " timed out.")
                                    .withStyle(ChatFormatting.YELLOW));
                    invokeNotFound();
                },
                WATCHDOG_TICKS);

        AbstractContainerScreen<?> open = bindOpenMenu ? MembersGui.currentByTitle() : null;
        if (open != null) {
            membersContainerId = open.getMenu().containerId;
            scheduleScan();
        } else {
            membersContainerId = -1;
        }
    }

    /**
     * Adds another name for the armed search to accept, such as a renamed player's tile name. Does
     * nothing when no search is armed.
     */
    public static void addAlternative(String name) {
        if (displayQuery == null) return;
        if (name == null || name.isEmpty()) return;
        if (queryLower.add(name.toLowerCase(Locale.ROOT))) {
            VetsLogger.debug(
                    "MembersListSearcher: added alternative [{}] for [{}]", name, displayQuery);
        }
    }

    private static void stop() {
        displayQuery = null;
        queryLower.clear();
        membersContainerId = -1;
        pagesClicked = 0;
        rebindAttempts = 0;
        retryAttempts = 0;
        direction = Direction.FORWARD;
        matchHandler = null;
        notFoundHandler = null;
        // Bump tokens so any pending scan or watchdog task fires into
        // the void instead of acting on the cleared state.
        scanToken++;
        watchdogToken++;
    }

    @SubscribeEvent
    public void onMenuOpenPre(MenuEvent.MenuOpenedEvent.Pre event) {
        if (displayQuery == null) return;
        // Already bound. A menu that replaces ours is picked up by
        // scanAndPaginate's rebind, if a scan runs; otherwise the watchdog ends
        // the search.
        if (membersContainerId != -1) return;
        StyledText title = StyledText.fromComponent(event.getTitle());
        if (!title.matches(MembersGui.TITLE_PATTERN)) return;
        // Don't cancel — the menu must render so the player can see results
        // and so getMenu().getItems() reflects what the server sends.
        membersContainerId = event.getContainerId();
        VetsLogger.debug(
                "MembersListSearcher: armed for [{}] in menu id={}",
                displayQuery,
                membersContainerId);
    }

    @SubscribeEvent
    public void onMenuClose(MenuEvent.MenuClosedEvent event) {
        if (displayQuery == null) return;
        if (event.getContainerId() != membersContainerId) return;
        // Wynntils posts this only for a close sent by the server; the player's
        // Esc posts nothing here (see onScreenClosed). Stop the run rather than
        // call the not-found handler: the event comes before vanilla tears the
        // screen down, so the handler would still see a Members menu and go on.
        VetsLogger.debug(
                "MembersListSearcher: menu closed mid-search, stopping [{}]", displayQuery);
        stop();
        DistributeRuns.stop("the Members menu closed");
    }

    /**
     * Notices a client-side close of the bound menu, such as the player's Esc, which posts no
     * {@link MenuEvent.MenuClosedEvent}: any screen closing while a search is bound schedules the
     * usual scan, whose lost-menu branch then ends the search about {@link #SCAN_DELAY_TICKS}
     * later. A close of some other screen just costs one scan of the page.
     */
    @SubscribeEvent
    public void onScreenClosed(ScreenClosedEvent.Post event) {
        if (displayQuery == null) return;
        if (membersContainerId == -1) return;
        scheduleScan();
    }

    @SubscribeEvent
    public void onSetContent(ContainerSetContentEvent.Post event) {
        if (displayQuery == null) return;
        if (event.getContainerId() != membersContainerId) return;
        scheduleScan();
    }

    /**
     * Wynncraft turns a page in place, with a {@code SetSlot} packet per changed slot instead of a
     * fresh {@code SetContent}, and can send the page buttons before the tiles. So a tile triggers
     * a scan as well as either button, and {@link #scheduleScan()} waits for the last of them. A
     * stream that pauses for longer can still be scanned half-updated; the backward sweep or the
     * retry may then catch what was missed.
     */
    @SubscribeEvent
    public void onSetSlot(ContainerSetSlotEvent.Post event) {
        if (displayQuery == null) return;
        if (event.getContainerId() != membersContainerId) return;
        int slot = event.getSlot();
        if (slot == MembersGui.NEXT_PAGE_SLOT
                || slot == MembersGui.PREVIOUS_PAGE_SLOT
                || MembersGui.isTileSlot(slot)) {
            scheduleScan();
        }
    }

    /** Schedules a scan {@link #SCAN_DELAY_TICKS} from now, superseding any not yet run. */
    private static void scheduleScan() {
        final int myToken = ++scanToken;
        Managers.TickScheduler.scheduleLater(
                () -> {
                    if (myToken != scanToken) return;
                    if (displayQuery == null) return;
                    scanAndPaginate();
                },
                SCAN_DELAY_TICKS);
    }

    private static void scanAndPaginate() {
        if (displayQuery == null) return;

        AbstractContainerScreen<?> screen = ContainerScreens.currentWithId(membersContainerId);
        if (screen == null) {
            // Our menu was closed on this side (the player's Esc), or the server
            // replaced it without closing ours, as a refresh can between a send and
            // the next recipient's first scan. Rebind if a Members menu is open.
            AbstractContainerScreen<?> reopened = MembersGui.currentByTitle();
            if (reopened != null && rebindAttempts < MAX_REBIND_ATTEMPTS) {
                rebindAttempts++;
                int newId = reopened.getMenu().containerId;
                VetsLogger.debug(
                        "MembersListSearcher: rebinding from container {} to {} "
                                + "(attempt {}/{}) for [{}]",
                        membersContainerId,
                        newId,
                        rebindAttempts,
                        MAX_REBIND_ATTEMPTS,
                        displayQuery);
                membersContainerId = newId;
                scheduleScan();
                return;
            }
            // The handler tells the two cases apart: with no Members menu left it
            // stops the run, and with one still up (rebinds used up) it goes on.
            VetsLogger.debug(
                    "MembersListSearcher: lost Members menu mid-search for [{}], giving up",
                    displayQuery);
            invokeNotFound();
            return;
        }

        List<ItemStack> items = screen.getMenu().getItems();

        if (scanVisiblePageForMatch(items)) return;

        if (pagesClicked >= MAX_PAGES) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Could not find " + displayQuery + " (reached page limit).")
                            .withStyle(ChatFormatting.YELLOW));
            invokeNotFound();
            return;
        }

        if (!advancePagination(items)) {
            if (retryAttempts < MAX_RETRY_ATTEMPTS) {
                retryAttempts++;
                VetsLogger.debug(
                        "MembersListSearcher: sweep exhausted for [{}], "
                                + "retrying from page 1 in {} ticks (attempt {}/{})",
                        displayQuery,
                        RETRY_DELAY_TICKS,
                        retryAttempts,
                        MAX_RETRY_ATTEMPTS);
                // Page 1 again, so the retry's Next clicks make the server send
                // page 2 onwards afresh. The page cap restarts too.
                pagesClicked = 0;
                direction = Direction.FORWARD;
                // Capture the live token, without bumping it (that would disarm
                // this search's own watchdog): if the search ends inside the
                // delay, the hop must not scan whatever search armed next.
                final int myWatchdog = watchdogToken;
                Managers.TickScheduler.scheduleLater(
                        () -> {
                            if (myWatchdog != watchdogToken) return;
                            scheduleScan();
                        },
                        RETRY_DELAY_TICKS);
                return;
            }
            stopNotFound();
        }
    }

    /**
     * Looks for an armed name among the current page's tiles. On a hit, ends the search, runs the
     * match handler and returns {@code true}.
     */
    private static boolean scanVisiblePageForMatch(List<ItemStack> items) {
        for (int slot = 0; slot < items.size(); slot++) {
            if (!MembersGui.isTileSlot(slot)) continue;

            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;

            String plain = MembersGui.tileName(stack);
            if (queryLower.contains(plain.toLowerCase(Locale.ROOT))) {
                VetsLogger.debug("MembersListSearcher: matched [{}] at slot {}", plain, slot);
                SlotMatchHandler handler = matchHandler;
                stop();
                handler.onMatch(slot);
                return true;
            }
        }
        return false;
    }

    /**
     * Clicks to the next page in the current direction, turning from forward to backward when there
     * is no Next Page. Returns {@code false} when no page is left to visit.
     */
    private static boolean advancePagination(List<ItemStack> items) {
        if (direction == Direction.FORWARD) {
            if (MembersGui.clickPaginationIfPresent(
                    items,
                    MembersGui.NEXT_PAGE_SLOT,
                    MembersGui.NEXT_PAGE_PATTERN,
                    membersContainerId)) {
                pagesClicked++;
                return true;
            }
            // Turn round, for the pages before the one the search started on.
            direction = Direction.BACKWARD;
            if (MembersGui.clickPaginationIfPresent(
                    items,
                    MembersGui.PREVIOUS_PAGE_SLOT,
                    MembersGui.PREVIOUS_PAGE_PATTERN,
                    membersContainerId)) {
                pagesClicked++;
                return true;
            }
            return false;
        }
        if (MembersGui.clickPaginationIfPresent(
                items,
                MembersGui.PREVIOUS_PAGE_SLOT,
                MembersGui.PREVIOUS_PAGE_PATTERN,
                membersContainerId)) {
            pagesClicked++;
            return true;
        }
        // At page 1 going backward: every page has been visited.
        return false;
    }

    private static void stopNotFound() {
        ChatUtils.sendLocalMessage(
                Component.literal("Could not find " + displayQuery + " in members list.")
                        .withStyle(ChatFormatting.YELLOW));
        invokeNotFound();
    }

    private static void invokeNotFound() {
        Runnable handler = notFoundHandler;
        stop();
        if (handler != null) handler.run();
    }
}
