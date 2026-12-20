package org.wynnvets.distribute.walker;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.features.ui.CustomGuildLogScreenFeature;
import com.wynntils.handlers.wrappedscreen.WrappedScreen;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.mc.event.MenuEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.models.items.items.gui.GuildLogItem;
import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.ContainerScreens;

/**
 * Collects every {@link GuildLogItem} of the {@code "<guild>'s Log: <category>"} GUI while Wynntils
 * turns its pages.
 *
 * <p>Wynntils' {@code GuildLogHolder} wraps the log screen and clicks Next Page as each full batch
 * of 32 entries lands. No Wynntils API exposes the holder, so this class listens to the same
 * {@code ContainerSetSlotEvent.Post} events and calls the walk finished after
 * {@link #SETTLE_TICKS} without a new entry. It never clicks a page itself.</p>
 *
 * <h2>Only a wrapped log is paged</h2>
 * <p>Wynntils wraps the log only when its {@code CustomGuildLogScreenFeature} accepts the screen.
 * The feature is on by default only in some Wynntils profiles, and its shift setting can refuse:
 * that compares against a shift flag which only a click through the game's own container path
 * updates, and {@code GuildManageOpener}'s raw click packet does not. So {@code @graids} refuses up
 * front when the feature is off ({@link #wynntilsLogScreenEnabled()}), and the walk refuses soon
 * after binding when the log was not wrapped ({@link #checkWrapped()}), rather than count only the
 * first page.</p>
 *
 * <h2>How a walk ends</h2>
 * <p>When the settle timer, or once bound the overall timeout, runs out, the walk closes the log
 * and calls {@link Completion}. If the log is gone by then, if the server closed it, or if it never
 * opened, the walk stops the run instead ({@link DistributeRuns#stop(String)}), so nothing is sent
 * from a log that was cut short.</p>
 */
public final class GuildLogWalker {

    /** Mirrors {@code GuildLogHolder.TITLE_PATTERN}. */
    private static final Pattern LOG_TITLE_PATTERN = Pattern.compile(".+'s? Log: (.+)");

    /** No new log item for this many ticks &rArr; walk is done. Picked
     *  long enough to cover Wynntils' inter-page request delay
     *  ({@code REQUEST_TIMEOUT = 5} + {@code FORCED_LOAD_DELAY = 20}). */
    private static final int SETTLE_TICKS = 40;

    /** Safety cap, ~10 s from the arm: a walk still going this long ends. A bound log still on
     *  top is closed and what was collected is delivered; a log that never opened, or is no
     *  longer on top, stops the run instead. */
    private static final int OVERALL_TIMEOUT_TICKS = 200;

    /** Ticks after the bind before checking that Wynntils wrapped the log. Wynntils wraps on
     *  the same {@code MenuOpenedEvent.Post} the walk binds on, in no defined order, so the
     *  check waits until that event has certainly finished. */
    private static final int WRAP_CHECK_TICKS = 2;

    /** The red line for a log Wynntils opened but did not wrap. */
    private static final String NOT_WRAPPED =
            "Graid-based distribution requires a Wynntils feature that did not open the guild"
                    + " log (Custom Guild Log Screen).";

    /** Called once with the entries collected, when the walk ends with its log still on top.
     *  Never called when the walk stops or refuses the run. */
    @FunctionalInterface
    public interface Completion {
        void onComplete(List<GuildLogItem> entries);
    }

    private static final GuildLogWalker INSTANCE = new GuildLogWalker();

    private static volatile boolean active = false;
    private static volatile int containerId = -1;
    private static volatile Completion completion = null;
    private static final List<GuildLogItem> collected = new ArrayList<>();

    /** Ticks since the walk was armed. Counted here because the player entity's {@code tickCount}
     *  restarts on a respawn or world change. */
    private static volatile int ticks = 0;

    /** {@link #ticks} at the last new entry, or at the bind before one has landed; -1 until the
     *  walk binds. The settle timer measures from this. */
    private static volatile int lastItemTick = -1;

    /** {@link #ticks} at the bind, for the wrap check; -1 once the check has run. */
    private static volatile int bindTick = -1;

    private GuildLogWalker() {}

    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered GuildLogWalker on Wynntils event bus");
    }

    /** Disarms the walk without running any callback, for
     *  {@link org.wynnvets.distribute.DistributeRuns#reset() DistributeRuns.reset()} on a
     *  disconnect. */
    public static void cancel() {
        stop();
    }

    /**
     * Arms the walk for the next guild log to open. The caller then opens it, through
     * {@link org.wynnvets.distribute.opener.GuildManageOpener#openGuildLog()
     * GuildManageOpener.openGuildLog()}.
     */
    public static void armWalk(Completion onComplete) {
        active = true;
        bindTick = -1;
        completion = onComplete;
        containerId = -1;
        collected.clear();
        lastItemTick = -1;
        ticks = 0;
        VetsLogger.debug("GuildLogWalker: armed, awaiting menu open");
    }

    private static void stop() {
        active = false;
        completion = null;
        containerId = -1;
        collected.clear();
        lastItemTick = -1;
        ticks = 0;
    }

    @SubscribeEvent
    public void onMenuOpenPost(MenuEvent.MenuOpenedEvent.Post event) {
        if (!active) return;
        if (containerId != -1) return;
        String titleText = StyledText.fromComponent(event.getTitle()).getStringWithoutFormatting();
        if (!StyledText.fromComponent(event.getTitle()).matches(LOG_TITLE_PATTERN)) {
            VetsLogger.debug(
                    "GuildLogWalker: ignored menu open id={} title=[{}] (no log-title match)",
                    event.getContainerId(),
                    titleText);
            return;
        }
        containerId = event.getContainerId();
        // Set the last-item tick to "now" so we don't immediately settle
        // before any items have had time to arrive.
        lastItemTick = ticks;
        bindTick = ticks;
        VetsLogger.debug("GuildLogWalker: bound to menu id={} title=[{}]", containerId, titleText);
    }

    @SubscribeEvent
    public void onMenuClose(MenuEvent.MenuClosedEvent event) {
        if (!active) return;
        if (event.getContainerId() != containerId) return;
        // Wynntils posts this only for a close sent by the server, so pages may
        // be missing. The player's Esc posts nothing here: the settle timer then
        // finds the log gone.
        VetsLogger.debug("GuildLogWalker: menu closed mid-walk after {} entries", collected.size());
        stop();
        DistributeRuns.stop("the guild log closed");
    }

    @SubscribeEvent
    public void onSetSlot(ContainerSetSlotEvent.Post event) {
        if (!active) return;
        if (event.getContainerId() != containerId) return;
        ItemStack stack = event.getItemStack();
        Optional<GuildLogItem> opt = Models.Item.asWynnItem(stack, GuildLogItem.class);
        if (opt.isEmpty()) return;

        GuildLogItem item = opt.get();
        // Dedupe by (instant, first-line-text), in case the same entry
        // arrives in more than one SetSlot packet.
        if (alreadyCollected(item)) return;
        collected.add(item);
        lastItemTick = ticks;
    }

    @SubscribeEvent
    public void onTick(TickEvent event) {
        if (!active) return;
        int now = ++ticks;
        // The wrap check runs first, and at the cap if that comes sooner, so a
        // log bound just before the cap is checked before the cap delivers it.
        if (containerId != -1
                && bindTick >= 0
                && (now - bindTick >= WRAP_CHECK_TICKS || now > OVERALL_TIMEOUT_TICKS)) {
            bindTick = -1;
            if (!checkWrapped()) return;
        }
        // Outside the bound check below, so a walk whose log never opened ends
        // too. That stops the run: an empty list would read as a log without
        // graids.
        if (now > OVERALL_TIMEOUT_TICKS) {
            VetsLogger.debug(
                    "GuildLogWalker: overall timeout reached (boundId={}, {} entries)",
                    containerId,
                    collected.size());
            if (containerId == -1) {
                stop();
                DistributeRuns.stop("the guild log did not open");
                return;
            }
            finishWalk();
            return;
        }
        if (containerId == -1) return;
        if (lastItemTick >= 0 && now - lastItemTick > SETTLE_TICKS) {
            VetsLogger.debug("GuildLogWalker: settled after {} entries", collected.size());
            finishWalk();
        }
    }

    private static boolean alreadyCollected(GuildLogItem item) {
        for (GuildLogItem existing : collected) {
            if (!existing.getLogInstant().equals(item.getLogInstant())) continue;
            if (existing.getLogInfo().isEmpty() || item.getLogInfo().isEmpty()) continue;
            if (existing.getLogInfo().get(0).equals(item.getLogInfo().get(0))) return true;
        }
        return false;
    }

    private static void finishWalk() {
        Completion cb = completion;
        List<GuildLogItem> snapshot = new ArrayList<>(collected);
        int boundId = containerId;
        stop();
        if (!closeLogIfOnTop(boundId)) {
            // The player closed the log, or a respawn did: what is on top now is
            // not ours to close, and pages may be missing.
            VetsLogger.debug(
                    "GuildLogWalker: log id={} gone at the end of the walk ({} entries)",
                    boundId,
                    snapshot.size());
            DistributeRuns.stop("the guild log closed");
            return;
        }
        if (cb != null) cb.onComplete(snapshot);
    }

    /**
     * Whether Wynntils' Custom Guild Log Screen feature is enabled, without which nothing pages
     * the log (see the class Javadoc). {@code false} when the check itself fails:
     * {@code getFeatureInstance} throws for an unregistered feature.
     */
    public static boolean wynntilsLogScreenEnabled() {
        try {
            return Managers.Feature.getFeatureInstance(CustomGuildLogScreenFeature.class)
                    .isEnabled();
        } catch (RuntimeException | LinkageError e) {
            VetsLogger.debug("GuildLogWalker: could not read CustomGuildLogScreenFeature: {}", e);
            return false;
        }
    }

    /**
     * The wrap check; {@code true} to carry on. An unwrapped log still on top would never be paged,
     * so it is closed and the run refused. A log no longer on top (the player's Esc) is a lost
     * menu, not a Wynntils problem, so the run stops.
     */
    private static boolean checkWrapped() {
        int boundId = containerId;
        if (isWrapped(boundId)) return true;
        stop();
        if (ContainerScreens.currentWithId(boundId) == null) {
            VetsLogger.debug("GuildLogWalker: log id={} gone before the wrap check", boundId);
            DistributeRuns.stop("the guild log closed");
            return false;
        }
        VetsLogger.debug("GuildLogWalker: log id={} not wrapped by Wynntils", boundId);
        LocalPlayer player = McUtils.player();
        if (player != null) player.closeContainer();
        DistributeRuns.refuse(NOT_WRAPPED);
        return false;
    }

    /** Whether the screen on top is Wynntils' wrap of the log bound as {@code boundId}. */
    private static boolean isWrapped(int boundId) {
        return McUtils.screen() instanceof WrappedScreen wrapped
                && wrapped.getWrappedScreenInfo().containerId() == boundId;
    }

    /**
     * Closes the log bound as {@code boundId} if it is still the screen on top, and returns
     * whether it was. Wynntils' wrap of the log goes through {@code clientSideCloseContainer()}:
     * the wrapped-screen teardown sends the one close packet, and the call also resets
     * {@code containerMenu}. The unwrapped log goes through {@code closeContainer()}, which sends
     * the close itself.
     */
    private static boolean closeLogIfOnTop(int boundId) {
        LocalPlayer player = McUtils.player();
        if (player == null) return false;
        if (isWrapped(boundId)) {
            player.clientSideCloseContainer();
            return true;
        }
        if (ContainerScreens.currentWithId(boundId) != null) {
            player.closeContainer();
            return true;
        }
        return false;
    }
}
