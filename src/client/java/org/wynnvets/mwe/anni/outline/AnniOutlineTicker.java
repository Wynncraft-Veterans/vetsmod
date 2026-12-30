package org.wynnvets.mwe.anni.outline;

import com.wynntils.mc.extension.EntityExtension;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.mode.AnniMode;
import org.wynnvets.mwe.anni.mode.AnniModeManager;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;
import org.wynnvets.mwe.anni.zone.AnniZone;
import org.wynnvets.util.BetaCompat;

/**
 * Per-tick driver for the player highlight overlay.
 *
 * <p>The gate, in the order {@code gateHolds} checks it, so that a client with the feature off
 * never reads the snapshot cache or the clock:</p>
 * <ol>
 *   <li>On Wynncraft.</li>
 *   <li>{@link AnniModeManager#current()} is not {@link AnniMode#SILENT}.</li>
 *   <li>{@link VetsConfigKeys#VETS_ANNI_OUTLINES_ENABLED} or
 *       {@link VetsConfigKeys#VETS_ANNI_NAMETAGS_ENABLED} is on.</li>
 *   <li>The snapshot has a stamp, and it is between T-2h and T+30m
 *       ({@link AnniWindows#inHotWindow}).</li>
 *   <li>The player is in the anni zone ({@link AnniZone#isInZone(double, double)}), or
 *       {@link #forceInZone} is set.</li>
 * </ol>
 *
 * <p>The zone is an {@code AND} here but an {@code OR} for the boss bar: recolouring every nearby
 * player is the most intrusive part of the anni UI, so it needs both the window and the zone.</p>
 *
 * <p>While the gate holds and outlines are on, every player in the registry gets their tier's glow
 * colour. {@link #isOutlineSuppressionActive()} turns true on the same tick, which lets
 * {@link org.wynnvets.mixin.client.NametagMixin NametagMixin}'s anni branch and
 * {@link org.wynnvets.mixin.client.EntityOutlineColorMixin EntityOutlineColorMixin} act; each still
 * checks its own config key.</p>
 *
 * <p>Only glows set here are cleared, whether the gate closes, outlines are turned off or a player
 * leaves the registry, so a glow from Wynntils or another mod is left alone.</p>
 */
public final class AnniOutlineTicker {

    private static volatile boolean registered = false;
    private static volatile boolean suppressionActive = false;

    /** Debug override — {@code true} forces the in-zone gate to pass
     *  regardless of player position. Flipped by
     *  {@code /wv debug tree anni zone enter|exit}. */
    private static volatile boolean forceInZone = false;

    /** Lower-cased usernames that carry a glow colour set here. A {@link CopyOnWriteArraySet}
     *  because the tick removes names while iterating. */
    private static final Set<String> appliedUsernames = new CopyOnWriteArraySet<>();

    private AnniOutlineTicker() {}

    /** Idempotent registration. */
    public static void register() {
        if (registered) return;
        registered = true;
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
        VetsLogger.debug("AnniOutlineTicker registered");
    }

    /** {@code true} while the gate holds, with outlines, nametags or both turned on.
     *  {@link org.wynnvets.mixin.client.EntityOutlineColorMixin EntityOutlineColorMixin} reads it
     *  to drop outsiders' outlines, and {@link org.wynnvets.mixin.client.NametagMixin
     *  NametagMixin} to recolour nametags. */
    public static boolean isOutlineSuppressionActive() {
        return suppressionActive;
    }

    /** Sets the in-zone override, for {@code /wv debug tree anni zone enter|exit}. */
    public static void setForceInZone(boolean value) {
        forceInZone = value;
        VetsLogger.debug("AnniOutlineTicker.forceInZone = {}", value);
    }

    // ── Per-tick driver ────────────────────────────────────────────────

    private static void tick() {
        try {
            tickInner();
        } catch (Exception e) {
            VetsLogger.debug("AnniOutlineTicker.tick failed: {}", e.getMessage());
        }
    }

    private static void tickInner() {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            if (suppressionActive) {
                clearAllApplied(level);
                suppressionActive = false;
            }
            return;
        }

        boolean shouldBeActive = gateHolds(player);
        if (!shouldBeActive) {
            if (suppressionActive) {
                clearAllApplied(level);
                suppressionActive = false;
            }
            return;
        }
        suppressionActive = true;
        // The gate also holds for nametags alone; the glow itself is the outlines toggle's.
        boolean outlinesOn = VetsConfig.get(VetsConfigKeys.VETS_ANNI_OUTLINES_ENABLED);

        // Apply the registry entry, or clear a glow we applied earlier. Entities we never
        // coloured are left alone.
        Set<String> stillApplied = new HashSet<>();
        for (AbstractClientPlayer other : level.players()) {
            if (other == player) continue;
            String name = other.getGameProfile().name();
            if (name == null) continue;
            String key = name.toLowerCase(Locale.ROOT);
            AnniOutlineRegistry.Entry entry = AnniOutlineRegistry.getEntry(name);
            if (entry != null && outlinesOn) {
                setGlow(other, entry.outlineColor());
                stillApplied.add(key);
            } else if (appliedUsernames.contains(key)) {
                // Coloured by us last tick, but off the registry now, or outlines were turned off.
                setGlow(other, CustomColor.NONE);
            }
        }
        // Forget names that got no glow this tick, such as a player who left render range. If
        // they come back, the walk above colours them again.
        for (String prev : appliedUsernames) {
            if (!stillApplied.contains(prev)) {
                appliedUsernames.remove(prev);
            }
        }
        appliedUsernames.addAll(stillApplied);
    }

    private static boolean gateHolds(LocalPlayer player) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return false;
        AnniMode mode = AnniModeManager.current();
        if (mode == AnniMode.SILENT) return false;

        boolean outlines = VetsConfig.get(VetsConfigKeys.VETS_ANNI_OUTLINES_ENABLED);
        boolean nametags = VetsConfig.get(VetsConfigKeys.VETS_ANNI_NAMETAGS_ENABLED);
        if (!outlines && !nametags) return false;

        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) return false;
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) return false;
        Long stamp = event.stampEpoch();
        if (stamp == null) return false;

        long now = Instant.now().getEpochSecond();
        long delta = stamp - now;
        // delta positive = anni in future; negative = anni in past.
        boolean inWindow = AnniWindows.inHotWindow(delta);
        if (!inWindow) return false;

        boolean inZone = forceInZone || AnniZone.isInZone(player.getX(), player.getZ());
        if (!inZone) return false;

        return true;
    }

    private static void clearAllApplied(ClientLevel level) {
        if (level == null) {
            appliedUsernames.clear();
            return;
        }
        // Walk the level's current players rather than keeping entity references, which go stale.
        for (AbstractClientPlayer other : level.players()) {
            String name = other.getGameProfile().name();
            if (name == null) continue;
            String key = name.toLowerCase(Locale.ROOT);
            if (appliedUsernames.contains(key)) {
                setGlow(other, CustomColor.NONE);
            }
        }
        appliedUsernames.clear();
    }

    private static void setGlow(AbstractClientPlayer player, CustomColor colour) {
        // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
        // call wynntils$setGlowColor(colour) on it.
        BetaCompat.setGlowColor((EntityExtension) player, colour);
        // END PATCH(wynntils-beta7-compat)
    }
}
