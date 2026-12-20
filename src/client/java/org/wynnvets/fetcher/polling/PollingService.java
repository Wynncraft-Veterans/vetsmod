package org.wynnvets.fetcher.polling;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.wynnvets.logging.VetsLogger;

/**
 * One poller's schedule: a named single-thread daemon executor that runs a task at a fixed rate.
 * Each poller keeps the {@link Runnable} and its own error messages.
 *
 * <p><b>Nothing polls off Wynncraft.</b> Every run asks {@link #pollOnlyWhile}'s test first, and
 * a Wynncraft join calls {@link #pollStaleNow()}, so data is as fresh as a schedule that never
 * paused would have it.</p>
 *
 * <p><b>An escaping exception does not end the schedule.</b>
 * {@link ScheduledExecutorService#scheduleAtFixedRate} cancels a task that throws, with nothing
 * logged. {@link #guard} logs whatever the task did not catch, such as a
 * {@code NoClassDefFoundError}, and the schedule goes on. Only a {@link VirtualMachineError} ends
 * it, logged, and {@link #isRunning()} then reports so.</p>
 *
 * <p>The thread name is used verbatim, and some names are not the poller's class name
 * ({@code VetsMod-StaffRanksFetcher}). Keep them: they are what thread dumps are searched for.</p>
 *
 * <p>This class touches neither Minecraft nor Wynntils, and its constructor starts nothing, so a
 * poller can hold it in a {@code static final} field.</p>
 */
public final class PollingService {

    /** How long {@link #stop()} lets in-flight work drain before it stops waiting. */
    private static final long DRAIN_TIMEOUT_SECONDS = 5L;

    /** Every running service, for {@link #pollStaleNow()}. */
    private static final List<PollingService> STARTED = new CopyOnWriteArrayList<>();

    private static volatile BooleanSupplier mayPoll = () -> true;

    private final String threadName;
    private final Runnable task;
    private final long initialDelay;
    private final long period;
    private final TimeUnit unit;

    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> future;
    private boolean running;

    /** {@link System#nanoTime()} at the last run that was allowed, and whether there was one. */
    private volatile long lastRunNanos;

    private volatile boolean hasRun;

    /**
     * Sets the test every run asks before it does anything. A refused run is skipped, and the
     * schedule goes on.
     */
    public static void pollOnlyWhile(BooleanSupplier allowed) {
        mayPoll = allowed;
    }

    /**
     * Runs at once each service that fetches at its start and whose last allowed run is at least
     * a period ago, as after a wait off Wynncraft.
     */
    public static void pollStaleNow() {
        STARTED.forEach(PollingService::pollIfStale);
    }

    /**
     * Records what to run and how often. Starts nothing.
     *
     * @param threadName the name given to the single daemon thread this service creates,
     *     used verbatim
     * @param task run on every tick, inside {@link #guard}
     * @param initialDelay delay before the first run, in {@code unit}
     * @param period delay between runs, in {@code unit}
     * @param unit the time unit of {@code initialDelay} and {@code period}
     */
    public PollingService(
            String threadName, Runnable task, long initialDelay, long period, TimeUnit unit) {
        this.threadName = threadName;
        this.task = task;
        this.initialDelay = initialDelay;
        this.period = period;
        this.unit = unit;
    }

    /**
     * Starts the schedule. Idempotent.
     *
     * @return {@code true} if this call started it, {@code false} if it was already running
     */
    public synchronized boolean start() {
        if (running) {
            return false;
        }

        running = true;
        scheduler =
                Executors.newSingleThreadScheduledExecutor(
                        r -> {
                            Thread thread = new Thread(r, threadName);
                            thread.setDaemon(true);
                            return thread;
                        });
        future = scheduler.scheduleAtFixedRate(guardedRun(), initialDelay, period, unit);
        STARTED.add(this);
        return true;
    }

    private Runnable guardedRun() {
        return guard(
                threadName,
                () -> {
                    lastRunNanos = System.nanoTime();
                    hasRun = true;
                    task.run();
                });
    }

    private synchronized void pollIfStale() {
        if (!isRunning() || initialDelay > 0) return;
        if (hasRun && System.nanoTime() - lastRunNanos < unit.toNanos(period)) return;
        scheduler.execute(guardedRun());
    }

    /**
     * Wraps {@code task} so that it is skipped while {@link #pollOnlyWhile}'s test refuses, and a
     * {@link Throwable} escaping it is logged as an error and the schedule goes on. A
     * {@link VirtualMachineError} is logged and rethrown, which ends a fixed rate schedule.
     * {@code WsClient}'s keepalive ping is a fixed-rate schedule too, and is not guarded.
     *
     * @param name what the log line calls the task, normally its thread name
     */
    private static Runnable guard(String name, Runnable task) {
        return () -> {
            try {
                if (!mayPoll.getAsBoolean()) return;
                task.run();
            } catch (VirtualMachineError e) {
                VetsLogger.error("{} poll failed; its schedule ends", name, e);
                throw e;
            } catch (Throwable t) {
                VetsLogger.error("{} poll failed; the schedule goes on", name, t);
            }
        };
    }

    /**
     * Stops the schedule, draining for up to {@value #DRAIN_TIMEOUT_SECONDS} seconds before
     * cancelling what is still running. An interrupt while draining cancels at once and is
     * re-asserted on the caller. {@link #start()} can start the service again.
     *
     * <p>Only tests call it: the threads are daemons, so the game closing needs no teardown.</p>
     */
    public synchronized void stop() {
        STARTED.remove(this);
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(DRAIN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        running = false;
    }

    /**
     * @return {@code true} between a {@link #start()} that returned {@code true} and the
     *     {@link #stop()} that follows it, while the schedule is still alive: a
     *     {@link VirtualMachineError} that ended it makes this {@code false}
     */
    public synchronized boolean isRunning() {
        return running && future != null && !future.isDone();
    }
}
