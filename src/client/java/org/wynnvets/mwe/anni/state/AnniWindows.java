package org.wynnvets.mwe.anni.state;

/**
 * The anni time windows that more than one class gates on, each edge named once. The windows are
 * separate on purpose; {@code .claude/vetsmod_mwe_anni.md}, "Anni time windows", has the table of
 * which surface uses which.
 *
 * <p>{@link #BAR_WINDOW_SECONDS} has no predicate because its two readers stop at different
 * points. {@link org.wynnvets.fetcher.polling.AnniSnapshotPoller AnniSnapshotPoller} runs until
 * the anni starts, while {@link org.wynnvets.mwe.anni.bossbar.VetsBossBarManager
 * VetsBossBarManager} has already stopped 20 s before it (and also opens on zone entry at any
 * time).</p>
 *
 * <p>Pure: callers pass their own clock reading. Every value is in epoch <b>seconds</b>.</p>
 */
public final class AnniWindows {

    /** Open edge of the hot window: 2 hours before the announced stamp.
     *  Inclusive — {@code secondsUntil == 7200} is in. */
    public static final long HOT_WINDOW_BEFORE_SECONDS = 2L * 60L * 60L;

    /** Close edge of the hot window: 30 minutes after the announced stamp.
     *  Inclusive — {@code secondsUntil == -1800} is in. Also the mode
     *  auto-reset deadline.
     *
     *  <p>vets-anni's {@code SNAPSHOT_STAMP_GRACE_SECONDS} must equal this: it is
     *  how long after the start the server keeps sending {@code stamp_epoch}, and a
     *  null stamp closes the window early. Nothing checks the two across the repos.</p> */
    public static final long HOT_WINDOW_AFTER_SECONDS = 30L * 60L;

    /** Open edge of the boss bar's window and of the snapshot poll: 90 minutes
     *  before the announced stamp. No predicate; see the class Javadoc. */
    public static final long BAR_WINDOW_SECONDS = 90L * 60L;

    private AnniWindows() {}

    /**
     * {@code true} while the announced stamp is inside the two-sided hot window.
     * Both edges inclusive.
     *
     * @param secondsUntil {@code stamp - now}, in epoch seconds. Positive means
     *     the anni is in the future, negative means it has already started.
     */
    public static boolean inHotWindow(long secondsUntil) {
        return secondsUntil >= -HOT_WINDOW_AFTER_SECONDS
                && secondsUntil <= HOT_WINDOW_BEFORE_SECONDS;
    }

    /**
     * The hot window's closing edge alone: {@code true} once {@code now} is past
     * {@code anchorStamp + }{@link #HOT_WINDOW_AFTER_SECONDS}.
     *
     * <p>Pass the most recent non-null stamp you have seen, not the live snapshot's:
     * vets-anni sends {@code stamp_epoch: null} once this edge has passed.</p>
     *
     * @param anchorStamp the announced stamp, epoch seconds
     * @param now current wall-clock epoch seconds
     */
    public static boolean hotWindowClosed(long anchorStamp, long now) {
        return now > anchorStamp + HOT_WINDOW_AFTER_SECONDS;
    }
}
