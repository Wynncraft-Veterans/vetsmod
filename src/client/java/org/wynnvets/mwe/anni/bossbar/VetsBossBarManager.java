package org.wynnvets.mwe.anni.bossbar;

import com.wynntils.utils.mc.McUtils;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.BossEvent;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mixin.client.accessors.BossHealthOverlayAccessor;
import org.wynnvets.mwe.anni.mode.AnniMode;
import org.wynnvets.mwe.anni.mode.AnniModeManager;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;
import org.wynnvets.mwe.anni.zone.AnniZone;
import org.wynnvets.subsystem.Subsystem;

/**
 * Singleton driver for the synthetic vets-anni boss bar. Each tick it decides whether the bar
 * should be up and, if so, refreshes its name, progress and colour.
 *
 * <p>The gate, in {@code updateBar} order:</p>
 * <ol>
 *   <li>the mode is not {@link AnniMode#SILENT}, and the client is on Wynncraft</li>
 *   <li>{@link VetsConfigKeys#VETS_ANNI_BOSSBAR_ENABLED} is on</li>
 *   <li>the snapshot has a stamp</li>
 *   <li>more than {@link #DROP_DEAD_SECONDS_BEFORE_ANNI} to go</li>
 *   <li>the bar has been up for less than {@link #FAILSAFE_DEACTIVATE_MS}</li>
 *   <li>at most {@link AnniWindows#BAR_WINDOW_SECONDS} to go, <b>or</b> the player is inside
 *       {@link AnniZone}, however early</li>
 *   <li>{@link VetsBossBarContentBuilder#build} returned a name</li>
 * </ol>
 *
 * <p>The bar must be gone at T-20s, when Wynntils' own anni bar needs the space, so two gates
 * check it independently: item 4 here and {@code T_MINUS_20_GATE_SECONDS} in the content
 * builder.</p>
 *
 * <p>The synthetic {@link LerpingBossEvent} sits in vanilla's {@code BossHealthOverlay#events} next
 * to the server's bars. While {@link #isActive()},
 * {@link org.wynnvets.mixin.client.BossHealthOverlayMixin BossHealthOverlayMixin} draws only ours.
 * Never cancel the update packets or remove the server's entries instead: vanilla applies an
 * update with {@code events.get(uuid).setName(...)}, which throws on a missing bar and crashes the
 * client, and Wynntils tracks the same bars.</p>
 */
public final class VetsBossBarManager {

    /** Progress is 100% at T-100m and drains linearly to 0% at T-20s. Wider than the activation
     *  window ({@link AnniWindows#BAR_WINDOW_SECONDS}) so that the ten segments of
     *  {@link BossEvent.BossBarOverlay#NOTCHED_10} are ten minutes each: at T-90m the bar shows
     *  nine, and the notches can be read as a clock. */
    private static final long PROGRESS_FULL_AT_SECONDS = 100L * 60L; // 100 min

    /** T-20s gate, checked before the content builder's own
     *  ({@code VetsBossBarContentBuilder.T_MINUS_20_GATE_SECONDS}, also 20). Change both together:
     *  if they differ, the larger decides when the bar goes, and the progress ramp and the scroll
     *  countdown no longer end at the same moment. */
    private static final long DROP_DEAD_SECONDS_BEFORE_ANNI = 20L;

    /** Failsafe: deactivate after this many ms, so a stuck snapshot can't keep the bar up. The
     *  next tick may activate it again if the gate still holds. */
    private static final long FAILSAFE_DEACTIVATE_MS = (long) (2.5 * 60L * 60L * 1000L);

    /** Deterministic, so re-adding the bar replaces it rather than adding a second one. */
    private static final UUID BAR_UUID =
            UUID.nameUUIDFromBytes(
                    "vetsmod-anni-bossbar".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    private static volatile boolean registered = false;
    private static volatile boolean active = false;
    private static volatile long activatedAtMs = 0L;

    private static final LerpingBossEvent bossEvent =
            new LerpingBossEvent(
                    BAR_UUID,
                    Component.literal(""),
                    1.0f,
                    BossEvent.BossBarColor.PURPLE,
                    // One segment per ten minutes; see PROGRESS_FULL_AT_SECONDS.
                    BossEvent.BossBarOverlay.NOTCHED_10,
                    false,
                    false,
                    false);

    private VetsBossBarManager() {}

    /** Registers the tick handler, and {@link FlashTracker}, whose tick runs from this one.
     *  Idempotent. */
    public static void register() {
        if (registered) return;
        registered = true;
        FlashTracker.register();
        ClientTickEvents.END_CLIENT_TICK.register(
                client -> {
                    Subsystem.ANNI_BOSS_BAR.run(() -> tick());
                    // Switched off with the bar up: take it down, or it stays there, frozen.
                    if (active && !Subsystem.ANNI_BOSS_BAR.isOn()) {
                        Subsystem.ANNI_BOSS_BAR.cleanUp(() -> deactivate());
                    }
                });
        VetsLogger.debug("VetsBossBarManager registered");
    }

    /** Whether the synthetic bar is up, as of the last tick. While true,
     *  {@link org.wynnvets.mixin.client.BossHealthOverlayMixin BossHealthOverlayMixin} hides every
     *  other bar, and {@link FlashTracker} plays a ping for a snapshot change. */
    public static boolean isActive() {
        return active;
    }

    /** The synthetic bar's key in {@code BossHealthOverlay#events}. */
    public static UUID barUuid() {
        return BAR_UUID;
    }

    // ── Per-tick driver ────────────────────────────────────────────────

    private static void tick() {
        updateBar();
        FlashTracker.tick();
    }

    private static void updateBar() {
        // Deactivating also stops the snapshot pings: FlashTracker queues one only while the bar
        // is up.
        AnniMode mode = AnniModeManager.current();
        if (mode == AnniMode.SILENT || !ServerConnectionListener.enabledOnWynncraft()) {
            if (active) deactivate();
            return;
        }

        // Config toggle, for passive and aggressive alike.
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_BOSSBAR_ENABLED)) {
            if (active) deactivate();
            return;
        }

        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) {
            if (active) deactivate();
            return;
        }
        AnniSnapshot.Event event = snapshot.event();
        Long stampEpoch = event != null ? event.stampEpoch() : null;
        if (stampEpoch == null) {
            if (active) deactivate();
            return;
        }
        long secondsUntilAnni = stampEpoch - Instant.now().getEpochSecond();

        // T-20s gate, independent of the content builder's.
        if (secondsUntilAnni <= DROP_DEAD_SECONDS_BEFORE_ANNI) {
            if (active) deactivate();
            return;
        }

        // Failsafe against a stuck snapshot.
        if (active && System.currentTimeMillis() - activatedAtMs > FAILSAFE_DEACTIVATE_MS) {
            VetsLogger.debug("VetsBossBarManager: 2.5h failsafe → deactivate");
            deactivate();
            return;
        }

        double playerX = 0.0, playerZ = 0.0;
        Minecraft mc = McUtils.mc();
        LocalPlayer player = mc != null ? mc.player : null;
        if (player != null) {
            playerX = player.getX();
            playerZ = player.getZ();
        }

        // Outside both the window and the zone the bar stays hidden in every mode, so players
        // going about their day hours before an anni don't get a permanent boss bar.
        boolean inWindow = secondsUntilAnni <= AnniWindows.BAR_WINDOW_SECONDS;
        boolean inZone = player != null && AnniZone.isInZone(playerX, playerZ);
        if (!inWindow && !inZone) {
            if (active) deactivate();
            return;
        }
        MutableComponent name =
                VetsBossBarContentBuilder.build(snapshot, secondsUntilAnni, playerX, playerZ);

        // The content builder's T-20s gate.
        if (name == null) {
            if (active) deactivate();
            return;
        }

        // Re-put on every tick: vanilla clears BossHealthOverlay#events on a world transfer or
        // disconnect while `active` survives. Without the re-put our bar is gone, the render
        // filter still hides the rest, and the player sees no bars at all.
        activate();
        bossEvent.setName(name);
        bossEvent.setProgress(progressFor(secondsUntilAnni));
        bossEvent.setColor(VetsBossBarContentBuilder.colorFor(snapshot));
    }

    // ── Activate / deactivate ──────────────────────────────────────────

    private static void activate() {
        Map<UUID, LerpingBossEvent> events = events();
        if (events == null) return;
        // Leave the server's entries in place; see the class Javadoc.
        events.put(BAR_UUID, bossEvent);
        // Only on the first put: bumping activatedAtMs on every re-put would stop the failsafe
        // from ever firing.
        if (!active) {
            active = true;
            activatedAtMs = System.currentTimeMillis();
            VetsLogger.debug("VetsBossBarManager: activated");
        }
    }

    private static void deactivate() {
        // First, so that a failure below is not tried again every tick.
        active = false;
        activatedAtMs = 0L;
        Map<UUID, LerpingBossEvent> events = events();
        if (events != null) {
            events.remove(BAR_UUID);
        }
        FlashTracker.reset();
        VetsLogger.debug("VetsBossBarManager: deactivated");
    }

    private static Map<UUID, LerpingBossEvent> events() {
        Minecraft mc = McUtils.mc();
        if (mc == null || mc.gui == null) return null;
        BossHealthOverlay overlay = mc.gui.hud.getBossOverlay();
        if (overlay == null) return null;
        try {
            return ((BossHealthOverlayAccessor) (Object) overlay).getEvents();
        } catch (ClassCastException e) {
            VetsLogger.warn("BossHealthOverlayAccessor mixin not applied? {}", e.getMessage());
            return null;
        }
    }

    /** Linear from 100% at {@link #PROGRESS_FULL_AT_SECONDS} to 0% at
     *  {@link #DROP_DEAD_SECONDS_BEFORE_ANNI}. A bar that comes up with the T-90m window starts at
     *  {@code (5400 - 20) / (6000 - 20)}, about 90%; only a player standing in the zone before
     *  T-100m sees it full. */
    private static float progressFor(long secondsUntilAnni) {
        long window = PROGRESS_FULL_AT_SECONDS - DROP_DEAD_SECONDS_BEFORE_ANNI;
        long usable = Math.max(0L, secondsUntilAnni - DROP_DEAD_SECONDS_BEFORE_ANNI);
        if (window <= 0) return 0f;
        float p = (float) usable / (float) window;
        if (p > 1f) return 1f;
        return p;
    }
}
