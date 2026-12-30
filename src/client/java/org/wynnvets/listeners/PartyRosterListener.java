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
import org.wynnvets.subsystem.Subsystem;

/**
 * Reports the player's Wynncraft party to the v1 inbound WebSocket as an
 * {@code anni_party_observation} frame, so that vets-anni can show {@code ONLINE_PARTY} for a
 * board member whose party leader is their assigned host.
 *
 * <p>Wynntils' {@code PartyEvent}s (all but invites and priority reorders) and every world change
 * capture a snapshot of {@code Models.Party} and schedule a send {@link #DEBOUNCE_MS} later. The
 * debounce turns a burst, such as the several events of one {@code /party list} reply, into one
 * frame.</p>
 *
 * <p>{@link #shouldSend} is the gate: the report is turned on, the anni is within
 * {@link #ACTIVE_WINDOW_SEC} of now, before or after, and someone in the party is an organiser (the
 * lead organiser or a party host). The last is only a cheap pre-filter: vets-anni does the
 * matching. The gate can open on a party that is not changing, with no event to notice it, so
 * {@link org.wynnvets.mwe.anni.AnniPartyReporter AnniPartyReporter} then calls
 * {@link #requestRecapture()}.</p>
 *
 * <p>While the gate holds, a heartbeat captures and sends again every {@link #HEARTBEAT_MS}, so
 * that vets-anni does not age out a party that stays the same. An event's capture replaces the
 * pending heartbeat, and a flush the gate stopped does not arm one.</p>
 *
 * <p>Nothing reports a leave. Leaving, a kick and a disband have no event of their own: Wynntils'
 * {@code PartyModel} resets itself, as it does on leaving {@code WorldState#WORLD}, and posts
 * {@code PartyEvent.Listed}. The capture is then empty, and an empty party has no organiser.
 * vets-anni drops the member at the next observation of that party, from any client, whose names
 * all resolve, or when the member's entry expires.</p>
 *
 * <p><b>Threading.</b> A capture runs on the render thread, where Wynntils' events arrive and
 * {@code PartyModel} changes; {@link #requestRecapture()} hops there from whichever thread calls
 * it. The send runs on a daemon scheduler thread and uses only the captured copy.</p>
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
     * Recaptures on every world change. {@code PartyModel} asks for {@code /party list} on entering
     * {@code WorldState#WORLD}, so after a reconnect or a world hop the roster comes back through
     * that reply's {@code PartyEvent.Listed} ({@link #onListed}).
     */
    @SubscribeEvent
    public void onWorldState(WorldStateEvent event) {
        captureAndSchedule();
    }

    /**
     * Captures the party again without a Wynntils event, for a change only vetsmod's side can see
     * (see the class Javadoc). Safe to call from any thread.
     */
    public static void requestRecapture() {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(PartyRosterListener::captureAndSchedule);
    }

    // --- snapshot + send ---------------------------------------------------

    private static void captureAndSchedule() {
        // On the render thread (see Threading in the class Javadoc). The heartbeat recaptures
        // through here too, so the gate stops it.
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.ANNI_PARTY.run(() -> captureNow());
    }

    private static void captureNow() {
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
                    SCHEDULER.schedule(
                            () -> Subsystem.ANNI_PARTY.run(() -> flush(generation)),
                            DEBOUNCE_MS,
                            TimeUnit.MILLISECONDS);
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
    private static long heartbeatDelayMs(boolean gatePassed) {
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
    // Package-private for unit tests. See PartyRosterListenerTest.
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

    // Package-private for unit tests. See PartyRosterListenerTest.
    record Snapshot(String leader, List<String> members) {
        static final Snapshot EMPTY = new Snapshot("", List.of());
    }
}
