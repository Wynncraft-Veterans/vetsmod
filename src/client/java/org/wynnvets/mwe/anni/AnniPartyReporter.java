package org.wynnvets.mwe.anni;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.wynnvets.listeners.PartyRosterListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Asks {@link PartyRosterListener} for a fresh party report when a snapshot changes whether there
 * is something to report. The listener's own triggers are party and world events, so without this a
 * player who has been sitting in the same party since before the anni window opened would never be
 * reported.
 *
 * <p>Two triggers ({@link #shouldRecapture}): the case-folded organiser set changed, or the anni
 * window opened ({@link PartyRosterListener#inActiveWindow} turned true since the previous
 * snapshot). Both fire once; the listener's own 30 s heartbeat keeps a static party fresh after
 * that. The window is only looked at when a snapshot arrives, and {@code AnniSnapshotPoller} polls
 * from T-90m, so the second trigger usually fires at about T-90m rather than at T-2h.</p>
 *
 * <p>Registered at {@code CLIENT_STARTED}, beside the other classes that reach Wynntils (see
 * {@code .claude/project_wynntils.md}, "Init order between vetsmod and Wynntils").</p>
 */
public final class AnniPartyReporter {

    private static volatile boolean registered = false;
    private static volatile Set<String> lastOrgs = Set.of();
    private static volatile boolean lastInWindow = false;

    private AnniPartyReporter() {}

    /** Wires the snapshot listener. Idempotent. */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        AnniSnapshotCache.addListener(AnniPartyReporter::onSnapshotUpdate);
        VetsLogger.debug("AnniPartyReporter registered");
    }

    /**
     * Pure decision: does a snapshot update call for a recapture? The window closing does not.
     *
     * @param prev        the organiser set the previous update left
     * @param next        the organiser set of this update, case-folded
     * @param wasInWindow whether the previous update's stamp was inside the window
     * @param nowInWindow whether this update's stamp is inside the window
     */
    // Package-private for unit tests. See AnniPartyReporterTest.
    static boolean shouldRecapture(
            Set<String> prev, Set<String> next, boolean wasInWindow, boolean nowInWindow) {
        return !prev.equals(next) || (!wasInWindow && nowInWindow);
    }

    private static void onSnapshotUpdate(AnniSnapshot snapshot) {
        List<String> orgs = snapshot != null ? snapshot.organiserUsernames() : List.of();
        Set<String> norm = new HashSet<>(orgs.size());
        for (String name : orgs) {
            if (name != null && !name.isEmpty()) {
                norm.add(name.toLowerCase(Locale.ROOT));
            }
        }
        long now = System.currentTimeMillis() / 1000L;
        boolean nowInWindow =
                PartyRosterListener.inActiveWindow(
                        PartyRosterListener.snapshotStamp(snapshot), now);
        Set<String> prev = lastOrgs;
        boolean wasInWindow = lastInWindow;
        lastOrgs = Set.copyOf(norm);
        lastInWindow = nowInWindow;
        if (!shouldRecapture(prev, norm, wasInWindow, nowInWindow)) {
            return;
        }
        // Whether to send is the listener's decision: its gate checks the party it captures.
        PartyRosterListener.requestRecapture();
    }
}
