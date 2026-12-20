package org.wynnvets.distribute.distributor;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.MenuEvent;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.MembersGui;
import org.wynnvets.logging.VetsLogger;

/**
 * Sends a resource to one member by pressing a hotbar key on their tile in the Members GUI, once
 * per unit. The keys 1, 2 and 3 are hotbar buttons 0, 1 and 2, sent as {@code ContainerInput.SWAP}
 * clicks; the server takes each press as one send, of 1 Aspect, 1 Guild Tome or 1024 Emeralds.
 *
 * <p>Wynncraft refreshes the menu after every send, and silently drops a press made before that
 * refresh lands: the player asks for {@code count=N} and one reward line appears. So each press
 * waits for the refresh of the one before it, plus {@link #PRESS_DELAY_TICKS}, rather than for a
 * fixed delay. The refresh has been observed as the menu reopening under a new container id
 * ({@link MenuEvent.MenuOpenedEvent.Pre}); the contents re-sent under the same id
 * ({@link ContainerSetContentEvent.Post}) are accepted too.</p>
 */
public final class MemberSlotPresser {

    /** A resource to send, with the hotbar button that sends it and its name in chat lines. */
    public enum Resource {
        ASPECTS(0, "Aspect"),
        TOMES(1, "Tome"),
        EMERALDS(2, "Emerald");

        private final int hotbarButton;
        private final String displayName;

        Resource(int hotbarButton, String displayName) {
            this.hotbarButton = hotbarButton;
            this.displayName = displayName;
        }

        public int hotbarButton() {
            return hotbarButton;
        }

        public String displayName() {
            return displayName;
        }

        /** Whether the NoAspects opt-out list applies to this resource: {@code true} for
         *  {@link #ASPECTS} only. Opted-out members still get tomes and emeralds. */
        public boolean gatedByNoAspects() {
            return this == ASPECTS;
        }
    }

    /** Settle buffer after every confirmed refresh, before the next press or, after the last,
     *  before {@code onComplete}. Gives the server some breathing room and keeps the cadence
     *  humane. */
    private static final int PRESS_DELAY_TICKS = 4;

    /** How long to wait for a refresh before giving up on the batch with a chat line. About two
     *  seconds, which covers a generous network round trip. */
    private static final int REFRESH_TIMEOUT_TICKS = 40;

    private static final MemberSlotPresser INSTANCE = new MemberSlotPresser();

    // The in-flight batch. pendingContainerId is only for a debug line.
    private static volatile int pendingSlot;
    private static volatile Resource pendingResource;
    private static volatile int pendingTotal;
    private static volatile int pendingSent;
    private static volatile int pendingContainerId;
    private static volatile boolean awaitingRefresh;

    /** The name on the tile the batch's first press went to; empty until one has arrived. */
    private static volatile String pendingTile = "";

    /** Monotonic token so a stale scheduled timeout doesn't trip a later run. */
    private static volatile int timeoutToken;

    /** Run when the batch ends, however it ends, except through {@link #cancel()}. Always taken
     *  by {@link #takePendingOnComplete()}, so no exit can clear it unrun. */
    private static volatile Runnable pendingOnComplete;

    private MemberSlotPresser() {}

    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered MemberSlotPresser on Wynntils event bus");
    }

    /** Disarms the press batch without running any callback, for
     *  {@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()} on a
     *  disconnect. */
    public static void cancel() {
        clearPending();
    }

    /**
     * Presses {@code resource}'s key {@code count} times on {@code slot} of the open Members menu,
     * then runs {@code onComplete}. The batch ends early, with a yellow line saying how many
     * presses went out, if no Members menu is open when a press is due, if the slot has come to
     * hold another member, or if a refresh is not seen within {@link #REFRESH_TIMEOUT_TICKS};
     * {@code onComplete} runs then too. The menu is left open, for the callback to go on in or
     * close.
     *
     * @param recipientName only for the "Sending" chat line
     */
    public static void fire(
            int slot, Resource resource, int count, String recipientName, Runnable onComplete) {
        if (count <= 0) {
            if (onComplete != null) onComplete.run();
            return;
        }
        pendingOnComplete = onComplete;
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Sending "
                                        + count
                                        + "x "
                                        + resource.displayName()
                                        + " to "
                                        + recipientName
                                        + "…")
                        .withStyle(ChatFormatting.AQUA));
        sendPressAndArm(slot, resource, count, 0);
    }

    private static void sendPressAndArm(int slot, Resource resource, int total, int sent) {
        AbstractContainerScreen<?> screen = MembersGui.currentByTitle();
        if (screen == null) {
            // The callback runs, as the timeout's does: a chained caller
            // (DistributionQueue) then finds the menu gone and stops the run.
            stop(sent, total, "the Members menu is not open");
            return;
        }

        int containerId = screen.getMenu().containerId;
        List<ItemStack> items = screen.getMenu().getItems();
        // A refresh can put another member under the slot. A tile that has not
        // arrived yet says nothing, so it is not held against the batch.
        String tile = MembersGui.tileName(items.get(slot));
        if (sent == 0 || pendingTile.isEmpty()) {
            pendingTile = tile;
        } else if (!tile.isEmpty() && !tile.equals(pendingTile)) {
            stop(sent, total, "the menu now has " + tile + " there");
            return;
        }
        ContainerUtils.pressKeyOnSlot(slot, containerId, resource.hotbarButton(), items);
        VetsLogger.debug(
                "MemberSlotPresser: sent press {}/{} on slot {} of container {}",
                sent + 1,
                total,
                slot,
                containerId);

        pendingSlot = slot;
        pendingResource = resource;
        pendingTotal = total;
        pendingSent = sent + 1;
        pendingContainerId = containerId;
        awaitingRefresh = true;
        armRefreshTimeout(sent + 1, total);
    }

    /** Ends the batch early, saying why, and runs its callback. */
    private static void stop(int sent, int total, String why) {
        VetsLogger.debug("MemberSlotPresser: stopped after {}/{} presses: {}", sent, total, why);
        ChatUtils.sendLocalMessage(
                Component.literal("Send stopped after " + sent + "/" + total + ": " + why + ".")
                        .withStyle(ChatFormatting.YELLOW));
        Runnable cb = takePendingOnComplete();
        if (cb != null) cb.run();
    }

    private static void armRefreshTimeout(int sentSoFar, int total) {
        final int myToken = ++timeoutToken;
        Managers.TickScheduler.scheduleLater(
                () -> {
                    if (!awaitingRefresh) return;
                    if (myToken != timeoutToken) return;
                    VetsLogger.debug(
                            "MemberSlotPresser: refresh wait timed out after {}/{} presses",
                            sentSoFar,
                            total);
                    ChatUtils.sendLocalMessage(
                            Component.literal(
                                            "Send timed out after "
                                                    + sentSoFar
                                                    + "/"
                                                    + total
                                                    + " (server didn't refresh the menu).")
                                    .withStyle(ChatFormatting.YELLOW));
                    // The callback runs, so a chained caller goes on past this
                    // recipient rather than stalling.
                    Runnable cb = takePendingOnComplete();
                    if (cb != null) cb.run();
                },
                REFRESH_TIMEOUT_TICKS);
    }

    /** Takes a Members menu opening, under whatever new container id, as the refresh. */
    @SubscribeEvent
    public void onMenuOpenPre(MenuEvent.MenuOpenedEvent.Pre event) {
        if (!awaitingRefresh) return;
        if (!StyledText.fromComponent(event.getTitle()).matches(MembersGui.TITLE_PATTERN)) return;
        VetsLogger.debug(
                "MemberSlotPresser: refresh observed via MenuOpened (new id={}, prev={})",
                event.getContainerId(),
                pendingContainerId);
        onRefreshObserved();
    }

    /** Takes a re-send of the open Members menu's contents, under the same id, as the refresh. */
    @SubscribeEvent
    public void onSetContent(ContainerSetContentEvent.Post event) {
        if (!awaitingRefresh) return;
        AbstractContainerScreen<?> screen = MembersGui.currentByTitle();
        if (screen == null) return;
        if (event.getContainerId() != screen.getMenu().containerId) return;
        VetsLogger.debug(
                "MemberSlotPresser: refresh observed via SetContent (id={})",
                event.getContainerId());
        onRefreshObserved();
    }

    private static void onRefreshObserved() {
        awaitingRefresh = false;
        final int slot = pendingSlot;
        final Resource resource = pendingResource;
        final int total = pendingTotal;
        final int sent = pendingSent;
        Managers.TickScheduler.scheduleLater(
                () -> {
                    if (sent >= total) {
                        VetsLogger.debug(
                                "MemberSlotPresser: completed {} presses on slot {}", total, slot);
                        Runnable cb = takePendingOnComplete();
                        if (cb != null) cb.run();
                    } else {
                        sendPressAndArm(slot, resource, total, sent);
                    }
                },
                PRESS_DELAY_TICKS);
    }

    /** Captures the batch's callback, then tears the batch down; the caller runs what this
     *  returns. Every exit goes through here, so the teardown can never drop the callback. */
    private static Runnable takePendingOnComplete() {
        Runnable cb = pendingOnComplete;
        clearPending();
        return cb;
    }

    private static void clearPending() {
        awaitingRefresh = false;
        pendingResource = null;
        pendingOnComplete = null;
        // Bumping the token cancels any in-flight timeout for the
        // run we're tearing down.
        timeoutToken++;
    }
}
