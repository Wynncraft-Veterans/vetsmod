package org.wynnvets.subsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Subsystem}: which failures switch a part off, what still runs once it is off,
 * and that the player is told of each part once. What it logs is not checked.
 */
class SubsystemTest {

    private static final Subsystem PART = Subsystem.SUDOKU;
    private static final Subsystem OTHER = Subsystem.LAURELS;

    /** What the JVM throws where a Wynntils update has removed a method. */
    private static final Runnable MISSING =
            () -> {
                throw new NoSuchMethodError("removed");
            };

    private static final Runnable FAULT =
            () -> {
                throw new IllegalStateException("fault");
            };

    @BeforeEach
    @AfterEach
    void allPartsOn() {
        // Other test classes in this JVM may have left some off.
        for (Subsystem part : Subsystem.values()) part.clearForTesting();
    }

    @Test
    void aMissingMethodSwitchesOnlyItsOwnPartOff() {
        AtomicInteger runs = new AtomicInteger();

        PART.run(MISSING);
        assertFalse(PART.isOn());
        assertTrue(OTHER.isOn());

        PART.run(runs::incrementAndGet);
        assertEquals("fallback", PART.call(() -> "hook", "fallback"));
        assertEquals(0, runs.get(), "off");

        OTHER.run(runs::incrementAndGet);
        assertEquals(1, runs.get());
    }

    @Test
    void aHookGoesOnAfterAnException() {
        AtomicInteger runs = new AtomicInteger();

        PART.run(FAULT);
        assertEquals(
                "fallback",
                PART.call(
                        () -> {
                            throw new IllegalStateException("fault");
                        },
                        "fallback"));
        assertTrue(PART.isOn());
        assertEquals(List.of(), Subsystem.takeUntold());

        PART.run(runs::incrementAndGet);
        assertEquals(1, runs.get());
        assertEquals("hook", PART.call(() -> "hook", "fallback"));
    }

    @Test
    void whatAskedForAMissingMethodGetsTheFallback() {
        assertEquals(
                "fallback",
                PART.call(
                        () -> {
                            throw new NoClassDefFoundError("removed");
                        },
                        "fallback"));
        assertFalse(PART.isOn());
    }

    @Test
    void anyFailureAtStartupSwitchesThePartOff() {
        OTHER.start(MISSING);
        assertFalse(OTHER.isOn());
        assertEquals(1, Subsystem.takeUntold().size());

        PART.start(FAULT);
        assertFalse(PART.isOn());
        assertEquals(List.of(new Subsystem.Failure(PART, false, true)), Subsystem.takeUntold());
    }

    @Test
    void startupStepsAndCleaningUpRunEvenWhenOff() {
        AtomicInteger runs = new AtomicInteger();
        PART.run(MISSING);

        PART.start(runs::incrementAndGet);
        PART.cleanUp(runs::incrementAndGet);
        assertTrue(PART.attempt(runs::incrementAndGet));

        assertEquals(3, runs.get());
    }

    @Test
    void aFailedTaskIsToldOfButLeavesThePartOn() {
        assertFalse(PART.attempt(MISSING));
        assertTrue(PART.isOn());
        assertEquals(List.of(new Subsystem.Failure(PART, true, false)), Subsystem.takeUntold());

        // Another part, since a second failure of PART would not be told of anyway.
        assertFalse(OTHER.attempt(FAULT));
        assertTrue(OTHER.isOn());
        assertEquals(List.of(), Subsystem.takeUntold());
    }

    @Test
    void aTaskGivesItsAnswerEvenWhenOffAndTheFallbackWhenItFails() {
        PART.run(MISSING);

        assertEquals("task", PART.attempt(() -> "task", "fallback"));
        assertEquals(
                "fallback",
                PART.attempt(
                        () -> {
                            throw new NoSuchMethodError("removed");
                        },
                        "fallback"));
    }

    @Test
    void thePlayerIsToldOfAPartOnce() {
        PART.run(MISSING);
        PART.cleanUp(MISSING);
        OTHER.run(MISSING);

        assertEquals(
                List.of(
                        new Subsystem.Failure(PART, true, true),
                        new Subsystem.Failure(OTHER, true, true)),
                Subsystem.takeUntold());

        PART.cleanUp(MISSING);
        assertEquals(List.of(), Subsystem.takeUntold());
    }

    @Test
    void thePlayerIsToldAgainWhenAPartThatOnlyPartlyFailedGoesOff() {
        PART.attempt(MISSING);
        assertEquals(1, Subsystem.takeUntold().size());

        PART.run(MISSING);
        assertEquals(List.of(new Subsystem.Failure(PART, true, true)), Subsystem.takeUntold());

        // Both before the player hears of it: only the later one is left.
        OTHER.attempt(MISSING);
        OTHER.run(MISSING);
        assertEquals(List.of(new Subsystem.Failure(OTHER, true, true)), Subsystem.takeUntold());
    }

    @Test
    void thePlayerIsNotToldOfTheDebugTools() {
        Subsystem.DEBUG.run(MISSING);

        assertFalse(Subsystem.DEBUG.isOn());
        assertEquals(List.of(), Subsystem.takeUntold());
    }

    @Test
    void otherErrorsAreLeftToTheGame() {
        assertThrows(
                OutOfMemoryError.class,
                () ->
                        PART.run(
                                () -> {
                                    throw new OutOfMemoryError("made up");
                                }));

        assertTrue(PART.isOn());
    }
}
