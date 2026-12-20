package org.wynnvets.mwe.anni.bossbar;

import com.wynntils.core.components.Models;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniSnapshots;

/**
 * Change detection, flash state and pings for the vets-anni boss bar: when the player's role,
 * party, RSVP or party world changes in the snapshot, the bar's chip pulses an underline and the
 * Wynntils name-mention ding plays twice.
 *
 * <ul>
 *   <li><b>Role, party, RSVP</b>: a change opens a timed flash, sized by
 *       {@code vetsAnniFlashIntensity} ({@link #flashDurationMs()}).</li>
 *   <li><b>World</b>: flashes for as long as the party has a world and the player isn't on it, so
 *       walking on or off that world toggles it. Only a change of the assigned world pings.</li>
 * </ul>
 *
 * <p>Pings play only while the bar is up. The first snapshot after start-up or after
 * {@link #reset()} sets the baseline silently, so logging in with an assignment doesn't ping.</p>
 *
 * <p>Snapshot diffs are handed to the client thread before they touch state. {@link #tick()} runs
 * from {@link VetsBossBarManager}'s tick.</p>
 */
public final class FlashTracker {

    /** Pulse half-period: 250 ms, so 2 Hz. */
    private static final long PHASE_TOGGLE_MS = 250L;

    /** Number of "name-ping"-style sound plays to queue on a change. */
    private static final int SOUNDS_PER_CHANGE = 2;

    /** Cap on the queued pings, so that several changes at once still play one pair. */
    private static final int SOUNDS_CAP = 2;

    /** Minimum gap between the two plays. The queue drains on the 50 ms client tick, so the
     *  second ping starts 300 to 350 ms after the first; at 110 ms the two fused into one. */
    private static final long SOUND_INTER_DELAY_MS = 300L;

    /** Volume of each ping: the most a sound instance can ask for, since {@code SoundEngine}
     *  clamps it to 0 to 1 before the UI and Master sliders scale it. {@code forUI}'s
     *  two-argument form, which Wynntils' mention ding uses, plays at 0.25, which was too quiet
     *  in game. */
    private static final float PING_VOLUME = 1.0f;

    // End of each field's timed flash, in epoch ms.
    private static volatile long flashRoleUntil = 0L;
    private static volatile long flashPartyUntil = 0L;
    private static volatile long flashRsvpUntil = 0L;

    // Recomputed every tick: the party has a world and the player is not on it.
    private static volatile boolean worldMismatch = false;

    // Last-seen snapshot values. null means "the value is null"; the *Observed flags say whether
    // there is a baseline at all. Without one a field is recorded silently; after that every
    // change counts, to and from null included.
    private static volatile String lastRole = null;
    private static volatile Integer lastParty = null;
    private static volatile String lastRsvp = null;
    private static volatile String lastWorld = null;
    private static volatile boolean roleObserved = false;
    private static volatile boolean partyObserved = false;
    private static volatile boolean rsvpObserved = false;
    private static volatile boolean worldObserved = false;

    // Phase bit toggles every PHASE_TOGGLE_MS in tick().
    private static long phaseToggleAt = 0L;
    private static boolean phaseOn = false;

    // Pings still to play, one per SOUND_INTER_DELAY_MS.
    private static int pendingSounds = 0;
    private static long nextSoundAt = 0L;

    private static volatile boolean registered = false;

    private FlashTracker() {}

    /** Subscribes to {@link AnniSnapshotCache}. Idempotent. */
    public static void register() {
        if (registered) return;
        registered = true;
        AnniSnapshotCache.addListener(FlashTracker::onSnapshotChanged);
        VetsLogger.debug("FlashTracker registered");
    }

    /** Advances the pulse, refreshes the world mismatch and plays the next queued ping. */
    public static void tick() {
        long now = System.currentTimeMillis();
        if (now >= phaseToggleAt) {
            phaseOn = !phaseOn;
            phaseToggleAt = now + PHASE_TOGGLE_MS;
        }

        updateWorldMismatch();

        if (pendingSounds > 0 && now >= nextSoundAt) {
            playPingSound();
            pendingSounds--;
            nextSoundAt = now + SOUND_INTER_DELAY_MS;
        }
    }

    /** Whether {@code fieldKey} ({@code role}, {@code party}, {@code world} or {@code rsvp}) is
     *  flashing. */
    public static boolean isFlashing(String fieldKey) {
        long now = System.currentTimeMillis();
        switch (fieldKey) {
            case "role":
                return flashRoleUntil > now;
            case "party":
                return flashPartyUntil > now;
            case "world":
                return worldMismatch;
            case "rsvp":
                return flashRsvpUntil > now;
            default:
                return false;
        }
    }

    /** {@code base}, underlined while {@code fieldKey} is flashing and the pulse is in its "on"
     *  half. */
    public static Style styleFor(String fieldKey, Style base) {
        if (!isFlashing(fieldKey) || !phaseOn) return base;
        return base.withUnderlined(true);
    }

    /** Debug: flashes the named field and pings, whether or not the bar is up, provided
     *  {@code vetsAnniFlashSound} is on. The world flag lasts one tick unless the live state
     *  agrees with it. */
    public static void forceFlash(String fieldKey) {
        long until = System.currentTimeMillis() + flashDurationMs();
        switch (fieldKey) {
            case "role":
                flashRoleUntil = until;
                break;
            case "party":
                flashPartyUntil = until;
                break;
            case "world":
                // The next tick recomputes this.
                worldMismatch = true;
                break;
            case "rsvp":
                flashRsvpUntil = until;
                break;
            default:
                VetsLogger.debug("FlashTracker.forceFlash: unknown field {}", fieldKey);
                return;
        }
        queuePingSounds();
    }

    /** Forgets every flash, queued ping and baseline. Called when the bar goes down, so the next
     *  activation starts clean. */
    public static void reset() {
        flashRoleUntil = 0L;
        flashPartyUntil = 0L;
        flashRsvpUntil = 0L;
        worldMismatch = false;
        lastRole = null;
        lastParty = null;
        lastRsvp = null;
        lastWorld = null;
        roleObserved = false;
        partyObserved = false;
        rsvpObserved = false;
        worldObserved = false;
        pendingSounds = 0;
    }

    // ── Internals ───────────────────────────────────────────────────────

    /** Snapshot listener. Runs on whichever thread called {@link AnniSnapshotCache#update}, and
     *  hands the diff to the client thread. */
    private static void onSnapshotChanged(AnniSnapshot snapshot) {
        if (snapshot == null) return;
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(() -> applyDiff(snapshot));
    }

    /** Compares the new snapshot with the last-seen values, opens the timed flashes and queues the
     *  pings for all four fields. The world's flash comes from {@link #updateWorldMismatch()}. */
    private static void applyDiff(AnniSnapshot snapshot) {
        String roleCode = AnniSnapshots.role(snapshot);
        Integer partyOrd = AnniSnapshots.partyOrdinal(snapshot);
        String rsvpCode = AnniSnapshots.rsvpNotice(snapshot);
        String worldCode = AnniSnapshots.partyWorld(snapshot);

        long now = System.currentTimeMillis();
        long until = now + flashDurationMs();
        boolean anyChange = false;

        if (roleObserved && !equalsNullable(lastRole, roleCode)) {
            flashRoleUntil = until;
            anyChange = true;
        }
        roleObserved = true;
        lastRole = roleCode;

        if (partyObserved && !equalsNullable(lastParty, partyOrd)) {
            flashPartyUntil = until;
            anyChange = true;
        }
        partyObserved = true;
        lastParty = partyOrd;

        if (rsvpObserved && !equalsNullable(lastRsvp, rsvpCode)) {
            flashRsvpUntil = until;
            anyChange = true;
        }
        rsvpObserved = true;
        lastRsvp = rsvpCode;

        // World: the ping only; its flash is the live mismatch.
        if (worldObserved && !equalsNullable(lastWorld, worldCode)) {
            anyChange = true;
        }
        worldObserved = true;
        lastWorld = worldCode;

        // Pings go with the bar's flashes: none while it is down. The diff above still runs,
        // so the baseline stays fresh. isActive() is the last tick's state, so a change
        // that itself brings the bar up does not ping.
        if (anyChange && VetsBossBarManager.isActive()) queuePingSounds();
    }

    /** Recomputes the world flag from the snapshot's {@code party.world} and the player's current
     *  world. Never pings. */
    private static void updateWorldMismatch() {
        String partyWorld = AnniSnapshots.partyWorld(AnniSnapshotCache.latest());
        String currentWorld = Models.WorldState.getCurrentWorldName();
        worldMismatch =
                partyWorld != null
                        && (currentWorld == null || !currentWorld.equalsIgnoreCase(partyWorld));
    }

    private static <T> boolean equalsNullable(T a, T b) {
        if (a == null) return b == null;
        return a.equals(b);
    }

    private static long flashDurationMs() {
        String intensity = VetsConfig.getString(VetsConfigKeys.VETS_ANNI_FLASH_INTENSITY);
        if (intensity == null) intensity = "normal";
        switch (intensity) {
            case "subtle":
                return 5_000L;
            case "strong":
                return 20_000L;
            case "normal":
            default:
                return 10_000L;
        }
    }

    private static void queuePingSounds() {
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_FLASH_SOUND)) return;
        pendingSounds = Math.min(pendingSounds + SOUNDS_PER_CHANGE, SOUNDS_CAP);
        // Play the next sound immediately if nothing is currently in flight.
        if (nextSoundAt == 0L) nextSoundAt = System.currentTimeMillis();
    }

    private static void playPingSound() {
        Minecraft mc = McUtils.mc();
        if (mc == null || mc.getSoundManager() == null) return;
        try {
            mc.getSoundManager()
                    .play(
                            SimpleSoundInstance.forUI(
                                    SoundEvents.NOTE_BLOCK_PLING, 1.0f, PING_VOLUME));
        } catch (Exception e) {
            VetsLogger.debug("FlashTracker.playPingSound failed: {}", e.getMessage());
        }
    }
}
