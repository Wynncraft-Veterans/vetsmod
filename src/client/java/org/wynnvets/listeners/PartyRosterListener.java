package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.models.players.event.PartyEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.utils.mc.McUtils;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.network.AnniWsSender;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Reports the local player's current Wynncraft party roster to the v1
 * inbound WebSocket as an {@code anni_party_observation} frame (S7) so
 * vets-anni can light up the {@code ONLINE_PARTY} status border for board members whose reported
 * party leader is their assigned host.
 *
 * <p>Subscribes to most Wynntils {@code PartyEvent} variants (the handlers below; invites and
 * priority reorders are skipped) and, on each, captures a snapshot of {@code Models.Party} and
 * schedules a debounced {@link AnniWsSender#sendAnniPartyObservation} send. The debounce coalesces
 * the typical burst (a {@code /party list} response fires multiple events) into a single frame; the
 * send never re-reads {@code Models.Party}. See Threading below for which thread the capture runs
 * on.</p>
 *
 * <p>Wynntils has no dedicated event for "you left the party", a disband or a kick. Those chat
 * lines make {@code PartyModel} reset itself, as does any {@link WorldStateEvent} out of
 * {@code WorldState#WORLD} (server/world hop, disconnect, returning to hub); the reset posts
 * {@code PartyEvent.Listed}, which {@link #onListed} catches. The capture that follows is empty,
 * and {@link #shouldSend}'s organiser-overlap rule suppresses an empty capture, so no "not in a
 * party" frame is sent; per vets-anni, its receiver also returns early on an empty leader. Today
 * vetsmod therefore reports no leave. vets-anni keeps a departed member's pairing only until
 * the next observation of that party whose names all resolve (its receiver replaces the
 * leader's roster on such an observation, from any client) or until the member's own entry
 * expires: it stamps every member each observation lists and ages entries out per member after
 * its TTL (90 s), and clears the whole map at the grace-wipe.</p>
 *
 * <p>So that a quiet static party stays fresh, a flush that passed {@link #shouldSend} re-arms a
 * heartbeat: {@link #HEARTBEAT_MS} later it recaptures and, while the gate still holds, sends
 * again, so vetsmod re-sends every 30 s while in an organiser's party. A real event cancels the
 * pending heartbeat by capturing afresh, and a suppressed flush (left the party, window over, no
 * organiser) does not re-arm, so heartbeats stop by themselves.</p>
 *
 * <p>S7 gate: send iff {@link VetsConfigKeys#VETS_ANNI_PARTY_REPORT_ENABLED} is on AND the anni
 * stamp is within {@link
 * #ACTIVE_WINDOW_SEC} of {@code now} AND the snapshot's
 * {@code organiser_usernames} list contains at least one party member's
 * username (case-insensitive). Per vets-anni (8615b67), the snapshot's organisers are the lead
 * organiser and every party host, so "any party member is an organiser" is a cheap pre-filter;
 * vets-anni itself upgrades {@code ONLINE_WORLD → ONLINE_PARTY} only when the reported party
 * leader is that member's assigned host. Snapshot-driven recaptures
 * ({@link #requestRecapture()}) cover the "anni window opens while parked in a party" case,
 * where no {@link PartyEvent} would fire on its own: {@link
 * org.wynnvets.mwe.anni.AnniPartyReporter AnniPartyReporter} requests one when the organiser set
 * changes, and once when a snapshot update first finds the stamp inside the window
 * ({@link #inActiveWindow}). The window is read on snapshot updates, so that recapture comes with
 * the first update after T-2h, at about T-90m unless an earlier pull lands.</p>
 *
 * <p>Threading: every capture takes a defensively-copied snapshot on the render thread, where
 * Wynntils events arrive, so the send can't race a concurrent {@code PartyModel} mutation.
 * {@link #requestRecapture()} is called on whichever thread called
 * {@link AnniSnapshotCache#update} (the one delivering WebSocket frames, or the render thread for a
 * debug injection), so it hands the capture to the render thread with {@code Minecraft.execute},
 * which queues it for the next task drain, a command typed on the render thread included. The send
 * then runs on a daemon single-thread scheduler. The scheduler thread sends through
 * {@link AnniWsSender#sendAnniPartyObservation}; {@code WsClient} queues that write behind any
 * other frame on the same socket, so a concurrent send no longer drops it.</p>
 */
public final class PartyRosterListener {

    private static final long DEBOUNCE_MS = 300L;

    /** How long after a flush that passed {@link #shouldSend} the next observation is re-sent
     *  if no event comes first. vets-anni expires a member 90 s after the last observation that
     *  listed them, so this outlasts one lost beat; beats land a little over 30 s apart (the
     *  debounce and the render-thread hop), so a second lost one can let the pairing lapse. */
    private static final long HEARTBEAT_MS = 30_000L;

    /** Send {@code anni_party_observation} only when the announced anni
     *  is within this many seconds of {@code now} on either side. Outside
     *  this window no anni board is being actively used. */
    static final long ACTIVE_WINDOW_SEC = 2L * 60 * 60;

    private static final ScheduledExecutorService SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(
                    r -> {
                        Thread t = new Thread(r, "vetsmod-party-roster");
                        t.setDaemon(true);
                        return t;
                    });

    private static final Object scheduleLock = new Object();
    private static ScheduledFuture<?> pending;

    /** Bumped by each {@link #captureAndSchedule}, under {@link #scheduleLock}, so a flush can
     *  tell that a newer capture owns {@link #pending} before it re-arms the heartbeat. */
    private static long scheduleGeneration;

    private static volatile Snapshot latest = Snapshot.EMPTY;

    private static final PartyRosterListener INSTANCE = new PartyRosterListener();

    private PartyRosterListener() {}

    public static void register() {
        WynntilsMod.registerEventListener(INSTANCE);
        VetsLogger.debug("Registered party-roster listener");
    }

    // --- Wynntils events ---------------------------------------------------

    @SubscribeEvent
    public void onListed(PartyEvent.Listed event) {
        captureAndSchedule();
    }

    @SubscribeEvent
    public void onJoined(PartyEvent.OtherJoined event) {
        captureAndSchedule();
    }

    @SubscribeEvent
    public void onLeft(PartyEvent.OtherLeft event) {
        captureAndSchedule();
    }

    @SubscribeEvent
    public void onDisconnected(PartyEvent.OtherDisconnected event) {
        captureAndSchedule();
    }

    @SubscribeEvent
    public void onReconnected(PartyEvent.OtherReconnected event) {
        captureAndSchedule();
    }

    @SubscribeEvent
    public void onPromoted(PartyEvent.Promoted event) {
        captureAndSchedule();
    }

    /**
     * Recaptures on every world transition. In Wynntils v4.1.17 {@code PartyModel} resets itself on
     * leaving {@code WorldState#WORLD} and requests {@code /party list} on entering it, so the
     * capture a transition leaves behind is normally empty and {@link #shouldSend} suppresses it.
     * After a reconnect or world hop, the roster comes back through the {@code /party list} reply's
     * {@code PartyEvent.Listed}, which {@link #onListed} catches.
     */
    @SubscribeEvent
    public void onWorldState(WorldStateEvent event) {
        captureAndSchedule();
    }

    /**
     * Trigger a synthetic recapture from outside the Wynntils event bus.
     * Used by {@link org.wynnvets.mwe.anni.AnniPartyReporter AnniPartyReporter} when an
     * incoming snapshot's {@code organiser_usernames} list changes, and when the first snapshot
     * update finds the anni stamp inside the window. The second case is for the window
     * opening, when the local party may have been static for ages and no
     * {@link PartyEvent} would fire on its own. The capture runs on the
     * render thread; see Threading in the class doc.
     */
    public static void requestRecapture() {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(PartyRosterListener::captureAndSchedule);
    }

    // --- snapshot + send ---------------------------------------------------

    private static void captureAndSchedule() {
        // Capture on the render thread, where PartyModel reads are consistent: Wynntils events
        // arrive there, and requestRecapture hops there. The send runs from the scheduler
        // thread off this snapshot.
        Snapshot snap;
        if (Models.Party.isInParty()) {
            String leader = Models.Party.getPartyLeader().orElse("");
            List<String> members = List.copyOf(Models.Party.getPartyMembers());
            snap = new Snapshot(leader, members);
        } else {
            snap = Snapshot.EMPTY;
        }
        latest = snap;

        synchronized (scheduleLock) {
            if (pending != null && !pending.isDone()) {
                pending.cancel(false);
            }
            long generation = ++scheduleGeneration;
            pending =
                    SCHEDULER.schedule(() -> flush(generation), DEBOUNCE_MS, TimeUnit.MILLISECONDS);
        }
    }

    private static void flush(long generation) {
        Snapshot toSend = latest;
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        long stamp = snapshotStamp(snapshot);
        long now = System.currentTimeMillis() / 1000L;
        boolean enabled = VetsConfig.get(VetsConfigKeys.VETS_ANNI_PARTY_REPORT_ENABLED);
        boolean gatePassed = shouldSend(enabled, toSend, snapshot, stamp, now);
        if (!gatePassed) {
            VetsLogger.debug(
                    "anni_party_observation suppressed (off / no organiser in party / out of"
                            + " window)");
            return;
        }
        String world = Models.WorldState.getCurrentWorldName();
        try {
            AnniWsSender.sendAnniPartyObservation(toSend.members(), toSend.leader(), world);
        } catch (Exception e) {
            VetsLogger.debug("anni_party_observation send failed: {}", e.getMessage());
        }
        // Re-armed on the gate, not on the send's success, so heartbeats survive a socket
        // reconnect (a send while the socket is down is simply lost).
        armHeartbeat(generation, heartbeatDelayMs(gatePassed));
    }

    /**
     * Schedules the heartbeat into {@link #pending}, unless a real event's capture has taken the
     * slot since the flush that is re-arming it was scheduled ({@code generation} is stale). The
     * heartbeat is {@link #requestRecapture()}, which re-reads {@code Models.Party} on the render
     * thread and so goes through {@link #captureAndSchedule} like any event: that cancels
     * whatever is pending and flushes again, which re-arms if the gate still holds.
     */
    private static void armHeartbeat(long generation, long delayMs) {
        if (delayMs < 0) return;
        synchronized (scheduleLock) {
            if (generation != scheduleGeneration) return;
            pending =
                    SCHEDULER.schedule(
                            PartyRosterListener::requestRecapture, delayMs, TimeUnit.MILLISECONDS);
        }
    }

    /**
     * Pure: how long after a flush the heartbeat recapture runs. {@link #HEARTBEAT_MS} when the
     * flush passed {@link #shouldSend}, {@code -1} (no heartbeat) when it was suppressed.
     */
    // Package-private for unit tests. See PartyRosterListenerTest.
    static long heartbeatDelayMs(boolean gatePassed) {
        return gatePassed ? HEARTBEAT_MS : -1L;
    }

    /**
     * Stamp source for the in-window check. Reads the snapshot's {@code event.stamp_epoch} (the
     * same field {@code /wv anni} renders against) rather than the legacy
     * {@link org.wynnvets.fetcher.polling.AnniStampPoller AnniStampPoller} cache so snapshot
     * injects via {@code /wv debug tree anni snapshot inject} gate-pass without also needing a live
     * anni stamp from temp-server. Returns {@code 0} when no stamp is available, which suppresses
     * the send.
     */
    public static long snapshotStamp(AnniSnapshot snapshot) {
        if (snapshot == null || snapshot.event() == null) return 0L;
        Long stamp = snapshot.event().stampEpoch();
        return stamp != null ? stamp : 0L;
    }

    /**
     * Pure predicate (no statics, no I/O): is this snapshot eligible to be
     * sent as an {@code anni_party_observation} frame given the current
     * inputs?
     *
     * <p>Rules — all must hold:
     * <ol>
     *   <li>The player has the report on.</li>
     *   <li>Anni window: {@code stamp != 0} AND
     *       {@code |stamp - now| <= ACTIVE_WINDOW_SEC}.</li>
     *   <li>Snapshot present and has at least one organiser username.</li>
     *   <li>Organiser overlap: the captured party's leader or any member
     *       name (case-insensitive) is in
     *       {@code snapshot.organiserUsernames()}.</li>
     * </ol>
     *
     * @param enabled  {@link VetsConfigKeys#VETS_ANNI_PARTY_REPORT_ENABLED}
     * @param snap     the captured party snapshot from Wynntils
     * @param snapshot the latest anni snapshot, or {@code null}, not only when cold (see
     *                 {@link AnniSnapshotCache#latest()})
     * @param stamp    anni epoch-seconds (0 = none announced)
     * @param now      current wall-clock epoch-seconds
     */
    static boolean shouldSend(
            boolean enabled, Snapshot snap, AnniSnapshot snapshot, long stamp, long now) {
        // (1) The player's setting, and (2) the anni window — quietest possible default.
        if (!enabled || !inActiveWindow(stamp, now)) return false;

        // (3) Snapshot present and has organiser usernames.
        if (snapshot == null) return false;
        List<String> orgs = snapshot.organiserUsernames();
        if (orgs.isEmpty()) return false;

        // (4) Organiser overlap with the captured party.
        Set<String> orgLower = new HashSet<>(orgs.size());
        for (String name : orgs) {
            if (name != null && !name.isEmpty()) {
                orgLower.add(name.toLowerCase(Locale.ROOT));
            }
        }
        if (orgLower.isEmpty()) return false;
        if (snap.leader() != null
                && !snap.leader().isEmpty()
                && orgLower.contains(snap.leader().toLowerCase(Locale.ROOT))) {
            return true;
        }
        for (String m : snap.members()) {
            if (m != null && !m.isEmpty() && orgLower.contains(m.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Pure predicate (no statics, no I/O): is the anni stamp inside the active window? True when
     * {@code stamp != 0} and {@code |stamp - now| <= ACTIVE_WINDOW_SEC}, both edges inclusive.
     * {@link #shouldSend} applies it as rule 2, and {@link org.wynnvets.mwe.anni.AnniPartyReporter
     * AnniPartyReporter} reads it to spot the window opening.
     *
     * @param stamp anni epoch-seconds (0 = none announced)
     * @param now   current wall-clock epoch-seconds
     */
    public static boolean inActiveWindow(long stamp, long now) {
        if (stamp == 0) return false;
        long delta = stamp - now;
        return delta >= -ACTIVE_WINDOW_SEC && delta <= ACTIVE_WINDOW_SEC;
    }

    record Snapshot(String leader, List<String> members) {
        static final Snapshot EMPTY = new Snapshot("", List.of());
    }
}
