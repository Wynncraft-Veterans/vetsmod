package org.wynnvets.mwe.anni.aggressive;

import com.wynntils.core.components.Models;
import com.wynntils.utils.mc.McUtils;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.ScrollSpotMarkerProvider;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniSnapshots;
import org.wynnvets.mwe.anni.zone.AnniZone;

/**
 * Chat alerts of aggressive mode, in two families.
 *
 * <ul>
 *   <li><b>Snapshot changes</b>: one line when the player's role, party, party world or RSVP
 *       changes, at most one per field every 5 seconds. The first snapshot after start-up only sets
 *       the baseline.</li>
 *   <li><b>Readiness</b>, checked each tick and at most once per {@code stamp_epoch}: at T-10m if
 *       the player isn't on the party's world, and at T-5m if they aren't in the anni zone. Neither
 *       fires after the start.</li>
 * </ul>
 *
 * <p>The two readiness alerts latch differently. The world alert waits until the party has a world,
 * so it can come late. The zone alert uses up its one chance on the first tick inside T-5m, so a
 * player who is in the zone then and leaves hears nothing. Both latches live in memory, so a
 * restart inside the window fires them again.</p>
 *
 * <p>Gated on {@link AnniAggressiveTicker#isAggressiveActive()} and
 * {@link VetsConfigKeys#VETS_ANNI_CHAT_ALERTS}. While the gate is closed the snapshot listener
 * still records what it sees; otherwise switching aggressive mode on would announce changes the
 * player already knows about.</p>
 *
 * <p>Snapshots are diffed on the client thread, so two that arrive close together can't interleave
 * their read-compare-write of the {@code last*} fields.</p>
 */
public final class AggressiveAlertDispatcher {

    /** Minimum time between two alerts for the same field. */
    private static final long FIELD_COOLDOWN_MS = 5_000L;

    /** When the readiness alerts start, in seconds before the stamp. */
    private static final long T_MINUS_WORLD_READY_S = 10L * 60L;

    private static final long T_MINUS_ZONE_READY_S = 5L * 60L;

    private static volatile boolean registered = false;

    // Snapshot-diff state.
    private static volatile String lastRole = null;
    private static volatile String lastWorld = null;
    private static volatile Integer lastParty = null;
    private static volatile String lastRsvp = null;
    private static volatile boolean roleObserved = false;
    private static volatile boolean worldObserved = false;
    private static volatile boolean partyObserved = false;
    private static volatile boolean rsvpObserved = false;

    // Per-field "last fired at" ms for the 5s cooldown.
    private static volatile long lastRoleFiredMs = 0L;
    private static volatile long lastWorldFiredMs = 0L;
    private static volatile long lastPartyFiredMs = 0L;
    private static volatile long lastRsvpFiredMs = 0L;

    // Per-stamp_epoch sentinels for the readiness alerts. A new stamp
    // resets both; -1 means "never fired".
    private static volatile long readinessTrackedStamp = -1L;
    private static volatile boolean worldReadinessFired = false;
    private static volatile boolean zoneReadinessFired = false;

    private AggressiveAlertDispatcher() {}

    public static void register() {
        if (registered) return;
        registered = true;
        AnniSnapshotCache.addListener(AggressiveAlertDispatcher::onSnapshot);
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
        VetsLogger.debug("AggressiveAlertDispatcher registered");
    }

    // ── Snapshot diff ──────────────────────────────────────────────────

    private static void onSnapshot(AnniSnapshot snapshot) {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(() -> applyDiff(snapshot));
    }

    private static void applyDiff(AnniSnapshot snapshot) {
        if (snapshot == null) return;

        // A new or moved stamp is a new anni, so the readiness alerts may fire again.
        AnniSnapshot.Event event = snapshot.event();
        Long stamp = event != null ? event.stampEpoch() : null;
        long stampVal = stamp != null ? stamp : -1L;
        if (stampVal != readinessTrackedStamp) {
            readinessTrackedStamp = stampVal;
            worldReadinessFired = false;
            zoneReadinessFired = false;
        }

        if (!gateHolds()) {
            // Keep the baseline current while alerts are off; see the class Javadoc.
            updateLastSeen(snapshot);
            return;
        }

        long now = System.currentTimeMillis();

        String role = AnniSnapshots.role(snapshot);
        if (roleObserved
                && !Objects.equals(lastRole, role)
                && now - lastRoleFiredMs >= FIELD_COOLDOWN_MS) {
            fireRoleAlert(lastRole, role);
            lastRoleFiredMs = now;
        }
        roleObserved = true;
        lastRole = role;

        String world = AnniSnapshots.partyWorld(snapshot);
        if (worldObserved
                && !Objects.equals(lastWorld, world)
                && now - lastWorldFiredMs >= FIELD_COOLDOWN_MS) {
            fireWorldAlert(lastWorld, world);
            lastWorldFiredMs = now;
        }
        worldObserved = true;
        lastWorld = world;

        Integer party = AnniSnapshots.partyOrdinal(snapshot);
        if (partyObserved
                && !Objects.equals(lastParty, party)
                && now - lastPartyFiredMs >= FIELD_COOLDOWN_MS) {
            firePartyAlert(snapshot, lastParty, party);
            lastPartyFiredMs = now;
        }
        partyObserved = true;
        lastParty = party;

        String rsvp = AnniSnapshots.rsvpNotice(snapshot);
        if (rsvpObserved
                && !Objects.equals(lastRsvp, rsvp)
                && now - lastRsvpFiredMs >= FIELD_COOLDOWN_MS) {
            fireRsvpAlert(lastRsvp, rsvp);
            lastRsvpFiredMs = now;
        }
        rsvpObserved = true;
        lastRsvp = rsvp;
    }

    private static void updateLastSeen(AnniSnapshot snapshot) {
        lastRole = AnniSnapshots.role(snapshot);
        lastWorld = AnniSnapshots.partyWorld(snapshot);
        lastParty = AnniSnapshots.partyOrdinal(snapshot);
        lastRsvp = AnniSnapshots.rsvpNotice(snapshot);
        roleObserved = true;
        worldObserved = true;
        partyObserved = true;
        rsvpObserved = true;
    }

    // ── Readiness ticker ───────────────────────────────────────────────

    private static void tick() {
        try {
            tickInner();
        } catch (Exception e) {
            VetsLogger.debug("AggressiveAlertDispatcher.tick failed: {}", e.getMessage());
        }
    }

    private static void tickInner() {
        if (!gateHolds()) return;
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) return;
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) return;
        Long stamp = event.stampEpoch();
        if (stamp == null) return;

        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        LocalPlayer player = mc.player;
        if (player == null) return;

        long now = Instant.now().getEpochSecond();
        long secondsUntil = stamp - now;

        // T-10m world-mismatch.
        if (!worldReadinessFired && secondsUntil > 0 && secondsUntil <= T_MINUS_WORLD_READY_S) {
            String assigned = AnniSnapshots.partyWorld(snapshot);
            if (assigned != null) {
                String current = Models.WorldState.getCurrentWorldName();
                if (current == null || !current.equalsIgnoreCase(assigned)) {
                    fireWorldReadinessAlert(assigned, current);
                }
                // Latch even when the player is on the right world, so briefly leaving it later
                // doesn't fire the alert.
                worldReadinessFired = true;
            }
        }

        // T-5m zone-absence.
        if (!zoneReadinessFired && secondsUntil > 0 && secondsUntil <= T_MINUS_ZONE_READY_S) {
            if (!AnniZone.isInZone(player.getX(), player.getZ())) {
                fireZoneReadinessAlert(snapshot);
            }
            zoneReadinessFired = true;
        }
    }

    // ── Gating ─────────────────────────────────────────────────────────

    private static boolean gateHolds() {
        return AnniAggressiveTicker.isAggressiveActive()
                && VetsConfig.get(VetsConfigKeys.VETS_ANNI_CHAT_ALERTS);
    }

    // ── Alert emitters ─────────────────────────────────────────────────

    private static void fireRoleAlert(String prev, String next) {
        String prevTxt = prev != null ? prev : "TBD";
        String nextTxt = next != null ? next : "TBD";
        MutableComponent msg =
                Component.literal("Role: ")
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(prevTxt).withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" → ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(nextTxt).withStyle(ChatFormatting.WHITE));
        ChatUtils.sendLocalMessage(msg);
    }

    private static void fireWorldAlert(String prev, String next) {
        String prevTxt = prev != null ? prev : "-";
        String nextTxt = next != null ? next : "unassigned";
        MutableComponent msg =
                Component.literal("Party world: ")
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(prevTxt).withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" → ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(nextTxt).withStyle(ChatFormatting.WHITE));
        ChatUtils.sendLocalMessage(msg);
    }

    private static void firePartyAlert(AnniSnapshot snapshot, Integer prev, Integer next) {
        String prevTxt = prev != null ? "Party " + prev : "unassigned";
        String nextTxt;
        if (next != null) {
            nextTxt = "Party " + next;
        } else {
            AnniSnapshot.Board board = snapshot.board();
            String state = board != null ? board.state() : null;
            nextTxt = "wont_assign".equals(state) ? "won't assign" : "unassigned";
        }
        MutableComponent msg =
                Component.literal("Assignment: ")
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(prevTxt).withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" → ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(nextTxt).withStyle(ChatFormatting.WHITE));
        ChatUtils.sendLocalMessage(msg);
    }

    private static void fireRsvpAlert(String prev, String next) {
        String prevTxt = prev != null ? prev.toUpperCase(Locale.ROOT) : "none";
        String nextTxt = next != null ? next.toUpperCase(Locale.ROOT) : "none";
        MutableComponent msg =
                Component.literal("RSVP: ")
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(prevTxt).withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" → ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(nextTxt).withStyle(ChatFormatting.WHITE));
        ChatUtils.sendLocalMessage(msg);
    }

    private static void fireWorldReadinessAlert(String assigned, String current) {
        MutableComponent msg =
                Component.literal("T-10m: get to ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(assigned).withStyle(ChatFormatting.YELLOW))
                        .append(
                                Component.literal(
                                                current != null
                                                        ? " (you're on " + current + ")"
                                                        : "")
                                        .withStyle(ChatFormatting.GRAY));
        ChatUtils.sendLocalMessage(msg);
    }

    /**
     * T-5m alert: "get to the anni zone", with the party's scroll spot as coordinates. Without a
     * pinned spot, or without a party at all, it prints
     * {@link ScrollSpotMarkerProvider#DEFAULT_SPOT}.
     */
    private static void fireZoneReadinessAlert(AnniSnapshot snapshot) {
        AnniSnapshot.ScrollSpot spot = null;
        AnniSnapshot.Board board = snapshot.board();
        if (board != null && board.party() != null) {
            spot = board.party().scrollSpot();
        }
        String coord =
                spot != null
                        ? spot.x() + " " + spot.y() + " " + spot.z()
                        : ScrollSpotMarkerProvider.DEFAULT_SPOT.asChatCoordinates();
        MutableComponent msg =
                Component.literal("T-5m: get to the anni zone (")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(coord).withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal(")").withStyle(ChatFormatting.GOLD));
        ChatUtils.sendLocalMessage(msg);
    }

    // ── Debug entry ────────────────────────────────────────────────────

    /** Debug: prints one alert with made-up values, for
     *  {@code /wv debug tree anni alert <field>}. */
    public static void forceAlert(String field) {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(
                () -> {
                    switch (field) {
                        case "role":
                            fireRoleAlert("TBD", "TANK");
                            break;
                        case "world":
                            fireWorldAlert(null, "EU5");
                            break;
                        case "party":
                            firePartyAlert(latestOrEmpty(), null, 2);
                            break;
                        case "rsvp":
                            fireRsvpAlert(null, "hard");
                            break;
                        case "zone":
                            fireZoneReadinessAlert(latestOrEmpty());
                            break;
                        case "world_ready":
                            fireWorldReadinessAlert("EU5", "WC1");
                            break;
                        default:
                            VetsLogger.debug("forceAlert: unknown field {}", field);
                    }
                });
    }

    /** The cached snapshot for debug paths, or an empty placeholder when the cache
     *  is cold. Reads the cache once: a second read could see a concurrent
     *  {@code update(null)} and hand the caller the null the check ruled out. */
    private static AnniSnapshot latestOrEmpty() {
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        return snapshot != null
                ? snapshot
                : AnniSnapshot.fromJson(new com.google.gson.JsonObject());
    }
}
