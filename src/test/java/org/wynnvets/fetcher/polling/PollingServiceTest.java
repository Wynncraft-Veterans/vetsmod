package org.wynnvets.fetcher.polling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Lifecycle contract for {@link PollingService}.
 *
 * <p>The tests run real threads and the {@code test} Gradle task carries no timeout, so an
 * unbounded {@code await()} would hang the build rather than fail it. Every wait here is
 * therefore bounded and asserted on, and every service is stopped in {@link #stopService()}.</p>
 *
 * <p>Two tests depend on time passing, each so that a slow machine cannot turn it red: one
 * sleeps {@code QUIET_MILLIS} after a stop, when a terminated executor can run nothing more, and
 * one checks that a task did not run before its initial delay, which a scheduler never fires
 * early.</p>
 */
class PollingServiceTest {

    /** Long enough for a leaked or un-stopped 20 ms schedule to tick many times over. */
    private static final long QUIET_MILLIS = 300L;

    private static final long TICK_MILLIS = 20L;

    private PollingService service;

    @AfterEach
    void stopService() {
        PollingService.pollOnlyWhile(() -> true);
        if (service != null) {
            service.stop();
            service = null;
        }
    }

    @Test
    void secondStartIsANoOpAndLeavesNoSecondExecutorRunning() throws InterruptedException {
        AtomicInteger ticks = new AtomicInteger();
        CountDownLatch firstTick = new CountDownLatch(1);
        service =
                new PollingService(
                        "VetsMod-Test-Idempotent",
                        () -> {
                            ticks.incrementAndGet();
                            firstTick.countDown();
                        },
                        0,
                        TICK_MILLIS,
                        TimeUnit.MILLISECONDS);

        assertTrue(service.start(), "the first start() should report that it started");
        assertFalse(service.start(), "the second start() should report that it did nothing");
        assertTrue(service.isRunning(), "isRunning() should be true between start and stop");
        assertTrue(firstTick.await(2, TimeUnit.SECONDS), "the scheduled task never ran");

        // stop() only ever shuts down the executor the field currently holds. If the second
        // start() had built one, the first would still be ticking after this returns -- which
        // is the leak this case discriminates, and the reason it counts rather than just
        // checking the return value.
        service.stop();
        assertFalse(service.isRunning(), "isRunning() should be false after stop()");
        int afterStop = ticks.get();
        Thread.sleep(QUIET_MILLIS);
        assertEquals(
                afterStop,
                ticks.get(),
                "a second executor was left running after stop() shut the first one down");
    }

    @Test
    void aNonZeroInitialDelayIsHonoured() throws InterruptedException {
        AtomicLong ranAt = new AtomicLong();
        CountDownLatch ran = new CountDownLatch(1);
        service =
                new PollingService(
                        "VetsMod-Test-DelayedStart",
                        () -> {
                            ranAt.set(System.nanoTime());
                            ran.countDown();
                        },
                        100,
                        60_000,
                        TimeUnit.MILLISECONDS);

        long before = System.nanoTime();
        service.start();
        assertTrue(ran.await(2, TimeUnit.SECONDS), "the task never ran after its initial delay");
        // A scheduler fires late, never early, so a slow machine cannot turn this red.
        assertTrue(
                ranAt.get() - before >= TimeUnit.MILLISECONDS.toNanos(100),
                "the task ran before its initial delay");
    }

    @Test
    void theTaskRunsOnTheNamedDaemonThread() throws InterruptedException {
        AtomicReference<String> observedName = new AtomicReference<>();
        AtomicBoolean observedDaemon = new AtomicBoolean();
        CountDownLatch ran = new CountDownLatch(1);
        service =
                new PollingService(
                        "VetsMod-Test-ThreadIdentity",
                        () -> {
                            Thread self = Thread.currentThread();
                            observedName.set(self.getName());
                            observedDaemon.set(self.isDaemon());
                            ran.countDown();
                        },
                        0,
                        TICK_MILLIS,
                        TimeUnit.MILLISECONDS);

        service.start();
        assertTrue(ran.await(2, TimeUnit.SECONDS), "the scheduled task never ran");
        assertEquals(
                "VetsMod-Test-ThreadIdentity",
                observedName.get(),
                "the thread name passed in should be used verbatim");
        assertTrue(observedDaemon.get(), "the poller thread should be a daemon");
    }

    @Test
    void anErrorFromTheTaskDoesNotCancelTheSchedule() throws InterruptedException {
        AtomicInteger runs = new AtomicInteger();
        CountDownLatch ranAgain = new CountDownLatch(1);
        service =
                new PollingService(
                        "VetsMod-Test-ErrorGuard",
                        () -> {
                            if (runs.incrementAndGet() == 1) {
                                throw new NoClassDefFoundError("first tick");
                            }
                            ranAgain.countDown();
                        },
                        0,
                        TICK_MILLIS,
                        TimeUnit.MILLISECONDS);

        service.start();
        assertTrue(
                ranAgain.await(2, TimeUnit.SECONDS),
                "an Error on the first tick cancelled the schedule");
        assertTrue(service.isRunning(), "the schedule is still alive");
    }

    @Test
    void aVirtualMachineErrorEndsTheScheduleAndIsRunningSaysSo() throws InterruptedException {
        CountDownLatch thrown = new CountDownLatch(1);
        service =
                new PollingService(
                        "VetsMod-Test-VmError",
                        () -> {
                            thrown.countDown();
                            throw new StackOverflowError("tick");
                        },
                        0,
                        TICK_MILLIS,
                        TimeUnit.MILLISECONDS);

        service.start();
        assertTrue(thrown.await(2, TimeUnit.SECONDS), "the scheduled task never ran");
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (service.isRunning() && System.nanoTime() < deadline) {
            Thread.sleep(TICK_MILLIS);
        }
        assertFalse(service.isRunning(), "a schedule ended by a VirtualMachineError still ran");
    }

    // ----- pollOnlyWhile and pollStaleNow -----

    @Test
    void aRefusedRunIsSkippedAndTheScheduleGoesOn() throws InterruptedException {
        AtomicBoolean allowed = new AtomicBoolean();
        AtomicInteger runs = new AtomicInteger();
        CountDownLatch ran = new CountDownLatch(1);
        CountDownLatch asked = new CountDownLatch(3);
        PollingService.pollOnlyWhile(
                () -> {
                    asked.countDown();
                    return allowed.get();
                });
        service =
                new PollingService(
                        "VetsMod-Test-Refused",
                        () -> {
                            runs.incrementAndGet();
                            ran.countDown();
                        },
                        0,
                        TICK_MILLIS,
                        TimeUnit.MILLISECONDS);
        service.start();
        assertTrue(asked.await(5, TimeUnit.SECONDS), "the schedule goes on asking");
        assertEquals(0, runs.get(), "refused");

        allowed.set(true);
        assertTrue(ran.await(5, TimeUnit.SECONDS), "a later tick runs");
    }

    @Test
    void pollStaleNowRunsAServiceWhoseOnlyRunWasRefusedAndNotAgain() throws InterruptedException {
        AtomicBoolean allowed = new AtomicBoolean();
        AtomicInteger runs = new AtomicInteger();
        CountDownLatch asked = new CountDownLatch(1);
        CountDownLatch ran = new CountDownLatch(1);
        PollingService.pollOnlyWhile(
                () -> {
                    boolean answer = allowed.get();
                    asked.countDown();
                    return answer;
                });
        service =
                new PollingService(
                        "VetsMod-Test-Stale",
                        () -> {
                            runs.incrementAndGet();
                            ran.countDown();
                        },
                        0,
                        1,
                        TimeUnit.HOURS);
        service.start();
        assertTrue(asked.await(5, TimeUnit.SECONDS), "the first run was refused");

        allowed.set(true);
        PollingService.pollStaleNow();
        assertTrue(ran.await(5, TimeUnit.SECONDS));

        PollingService.pollStaleNow();
        service.stop(); // Runs what was queued, then ends, so the count below is final.
        assertEquals(1, runs.get(), "a run less than a period ago is fresh");
    }
}
