package org.wynnvets.util;

import com.wynntils.core.components.Managers;
import org.wynnvets.logging.VetsLogger;

/**
 * Delayed work on the client thread, through Wynntils' tick scheduler
 * ({@code Managers.TickScheduler}).
 *
 * <p>The delay is counted in 50 ms client ticks, which is not quite time: Minecraft runs up to 10
 * overdue ticks back to back in one frame, so a body can run up to about half a second early just
 * after a stall, and it runs late when the client falls far enough behind to drop ticks.</p>
 *
 * <p>Each body is wrapped before it is scheduled ({@link Guarded}), for two reasons:</p>
 *
 * <ul>
 *   <li>The scheduler keys its tasks by their {@link Runnable}, so scheduling an equal one again
 *       would replace the pending task. Each wrapper equals only itself, so repeat calls never
 *       merge, even for one lambda instance.</li>
 *   <li>A task that throws is never removed, so it would run again on every tick. A wrapper logs
 *       anything its body throws, an {@link Error} included, and ends.</li>
 * </ul>
 *
 * <p>Use {@code Managers} only inside method bodies here: a static reference would start
 * Wynntils' static initialisers as this class loads, which can be before Wynntils has
 * initialised.</p>
 */
public final class TickDelays {

    /** A client tick lasts 50 ms, at 20 ticks a second. */
    private static final long MILLIS_PER_TICK = 50;

    private TickDelays() {}

    /**
     * Runs {@code body} on the client thread, at the head of a client tick, about {@code delayMs}
     * from now (see the class Javadoc). Safe to call from any thread.
     *
     * @param delayMs the delay in milliseconds; zero or less runs the body on the next tick pass
     *     (from inside a task, possibly the current one)
     * @param label names the work in the warning logged if the body throws
     * @param body the work
     */
    public static void runAfter(long delayMs, String label, Runnable body) {
        Managers.TickScheduler.scheduleLater(guarded(label, body), ticksFor(delayMs));
    }

    /** {@code delayMs} in ticks, rounded up so that a body never runs a tick too soon. */
    // Package-private for unit tests. See TickDelaysTest.
    static int ticksFor(long delayMs) {
        long ticks = Math.max(0, Math.ceilDiv(delayMs, MILLIS_PER_TICK));
        return (int) Math.min(Integer.MAX_VALUE, ticks);
    }

    /** A new {@link Guarded} around {@code body}. */
    // Package-private for unit tests. See TickDelaysTest.
    static Runnable guarded(String label, Runnable body) {
        return new Guarded(label, body);
    }

    /**
     * Runs a body and logs anything it throws. Not a record, and without {@code equals} or
     * {@code hashCode}, so that each instance equals only itself (see the class Javadoc).
     */
    private static final class Guarded implements Runnable {
        private final String label;
        private final Runnable body;

        Guarded(String label, Runnable body) {
            this.label = label;
            this.body = body;
        }

        @Override
        public void run() {
            try {
                body.run();
            } catch (Throwable t) {
                VetsLogger.warn("{} failed", label, t);
            }
        }
    }
}
