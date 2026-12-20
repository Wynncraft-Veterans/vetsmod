package org.wynnvets.mwe.anni.state;

/**
 * Null-safe readers for the four {@link AnniSnapshot} fields that the diffing surfaces ({@link
 * org.wynnvets.mwe.anni.bossbar.FlashTracker FlashTracker} and {@link
 * org.wynnvets.mwe.anni.aggressive.AggressiveAlertDispatcher AggressiveAlertDispatcher}) compare
 * between snapshots.
 *
 * <p>Each accepts a {@code null} snapshot, which {@link AnniSnapshotCache#latest()} can return at
 * any point in a session. {@code FlashTracker} passes it straight in from the boss bar's per-tick
 * path, where an NPE would be swallowed into the debug log and the flash would just stop.</p>
 *
 * <p>Pure: callers fetch the snapshot and pass it in.</p>
 */
public final class AnniSnapshots {

    private AnniSnapshots() {}

    /**
     * The local player's assigned role code ({@code TANK} / {@code HEALER} /
     * {@code FILL} / …), or {@code null} if the board carries none.
     *
     * @param snapshot the current snapshot; {@code null} is accepted
     */
    public static String role(AnniSnapshot snapshot) {
        if (snapshot == null) return null;
        AnniSnapshot.Board board = snapshot.board();
        if (board != null && board.role() != null) return board.role();
        return null;
    }

    /**
     * The local player's party number, or {@code null} when unassigned.
     *
     * <p>{@link AnniSnapshot.Party#ordinal()} turns an absent {@code ordinal} into {@code 0}, so
     * the {@code > 0} check is what keeps an unassigned player out of "party 0".</p>
     *
     * @param snapshot the current snapshot; {@code null} is accepted
     */
    public static Integer partyOrdinal(AnniSnapshot snapshot) {
        if (snapshot == null) return null;
        AnniSnapshot.Board board = snapshot.board();
        if (board == null || board.party() == null) return null;
        int o = board.party().ordinal();
        return o > 0 ? o : null;
    }

    /**
     * The world the local player's party is assigned to ({@code EU5}, …), or
     * {@code null} when there is no party or no assignment yet.
     *
     * @param snapshot the current snapshot; {@code null} is accepted
     */
    public static String partyWorld(AnniSnapshot snapshot) {
        if (snapshot == null) return null;
        AnniSnapshot.Board board = snapshot.board();
        if (board == null || board.party() == null) return null;
        return board.party().world();
    }

    /**
     * The local player's live RSVP notice code, or {@code null} when there is no
     * RSVP or it has been revoked, so a revoke diffs as a change to {@code null}.
     *
     * @param snapshot the current snapshot; {@code null} is accepted
     */
    public static String rsvpNotice(AnniSnapshot snapshot) {
        if (snapshot == null) return null;
        AnniSnapshot.Rsvp rsvp = snapshot.rsvp();
        if (rsvp == null || rsvp.revoked()) return null;
        return rsvp.notice();
    }
}
