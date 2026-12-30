package org.wynnvets.subsystem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.wynnvets.logging.VetsLogger;

/**
 * The parts of vetsmod that can break without the others, each with its own switch. Players update
 * Wynntils on their own, and an update can remove a class or method vetsmod uses. The part that
 * needs it then switches off until the game restarts, the log gets one error with the cause, and
 * {@link SubsystemNotice} tells the player to update vetsmod. The game and every other part go on.
 *
 * <p>Whatever the game, Fabric or Wynntils calls goes through its part's constant, so a part that
 * fails at startup also stops drawing and ticking. A command that would then do nothing asks
 * {@link #isOn()} and says so. Give anything that works on its own a constant of its own: one
 * missing method should take down no more than it has to.</p>
 *
 * <p><b>Pass a lambda, never a method reference:</b> {@code () -> Foo.register()}, not
 * {@code Foo::register}. The JVM loads {@code Foo} where a method reference is written, before the
 * guard runs, so a {@code Foo} whose superclass is gone would still crash the game. It loads the
 * types in the lambda's own signature there too, so the lambda must not return a Wynntils type, nor
 * capture one that its method was not given. {@code SubsystemTripwireTest} fails the build on
 * either.</p>
 *
 * <p>Only an {@link Exception} or a {@link LinkageError}, which is what a missing class or method
 * throws, is caught. Any other error, such as running out of memory, is left to the game. This
 * class uses nothing from Minecraft or Wynntils, so it cannot break the same way.</p>
 */
public enum Subsystem {
    /** Guild and login state, and knowing whether this is Wynncraft. Off, all of vetsmod idles:
     *  {@link org.wynnvets.listeners.ServerConnectionListener#enabledOnWynncraft()
     *  enabledOnWynncraft()} answers {@code false}. */
    CORE("everything"),
    /** The bridge in both directions, and the chat rewriters. */
    CHAT("the bridge"),
    /** Noticing that the player sits in a world queue. Off, they never do. */
    QUEUE("queuechat"),
    /** Telling staff of a demotion in guild chat. */
    RANK_ALERTS("stratkick alerts"),
    UNLOCK("/unlock"),
    /** Noticing at once that the player joined or left a guild. */
    GUILD_CHANGES("membership responsiveness"),
    /** The player's rank as Wynntils knows it. The server confirms vets staff without it. */
    GUILD_RANK("role responsiveness"),
    /** Aggressive mode's chat alerts, and fetching the annihilation data the other parts read. */
    ANNI_ALERTS("anni alerts"),
    /** Aggressive mode as a whole: the zone lines, the scroll marker and the ghosts prompt go off
     *  together, and the chat alerts fall silent with them. */
    ANNI_AGGRESSIVE("anni aggressive mode"),
    ANNI_BOSS_BAR("anni status bar"),
    /** Telling the annihilation board who is in the player's party. */
    ANNI_PARTY("anni updates"),
    NAMETAGS("anni role name colours"),
    SUPPORTER_GLINTS("supporter glints"),
    OUTLINES("anni role outline colours"),
    LEGACY_TOOLTIPS("legacy item tooltips"),
    LEGACY_HIGHLIGHT("legacy item highlights"),
    /** The sprite of the highlight. The gradient under it needs nothing of Wynntils' drawing. */
    LEGACY_SPRITE("legacy slot highlights"),
    RETRO("retro textures"),
    LAURELS("laurels"),
    DISTRIBUTE("wv distribute"),
    SUDOKU("the daily sudoku"),
    /** {@code /wv extras panorama}. */
    PANORAMA("the panorama"),
    /** {@code /wv line}. */
    TERRITORY_LINES("xpterr bounds"),
    /** The {@code /wv} commands that belong to no other part, and their tab completion. */
    COMMANDS("some obscure wv command"),
    /** Only the log hears of these, as a warning: no player would miss them. */
    DEBUG("debug tools", false);

    /**
     * A failure the player has not been told about.
     *
     * @param subsystem    the part that failed
     * @param versionClash whether something vetsmod uses is missing, rather than a fault of its own
     * @param off          whether the part is off, rather than having lost only what failed
     */
    public record Failure(Subsystem subsystem, boolean versionClash, boolean off) {}

    /** Guarded by itself. */
    private static final List<Failure> UNTOLD = new ArrayList<>();

    private final String displayName;
    private final boolean toldToPlayer;
    private volatile boolean off;
    private volatile boolean reported;
    private volatile boolean exceptionLogged;

    Subsystem(String displayName) {
        this(displayName, true);
    }

    Subsystem(String displayName, boolean toldToPlayer) {
        this.displayName = displayName;
        this.toldToPlayer = toldToPlayer;
    }

    /** What to call it in anything the player reads, so that a thing has one name everywhere. It
     *  also fits after a colon, or in a list. */
    public String displayName() {
        return displayName;
    }

    /** Whether it still works. Once off, it stays off until the game restarts. */
    public boolean isOn() {
        return !off;
    }

    /**
     * Runs a startup step. Any failure switches this part off, since what the step had left to do
     * is missing. It runs even if an earlier step switched the part off, so that a step others
     * rely on is never skipped.
     */
    public void start(Runnable step) {
        try {
            step.run();
        } catch (Exception | LinkageError e) {
            fail(e);
        }
    }

    /**
     * Runs a hook, such as a tick or something drawn, unless this part is off. A
     * {@link LinkageError} switches it off. An exception is only logged, as the next run may well
     * succeed.
     */
    public void run(Runnable hook) {
        if (!off) cleanUp(hook);
    }

    /**
     * {@link #run} whether or not this part is off, for a hook that puts something back: leaving a
     * server, closing the game.
     */
    public void cleanUp(Runnable hook) {
        try {
            hook.run();
        } catch (Exception | LinkageError e) {
            caught(e);
        }
    }

    /**
     * Runs one task of this part's, such as a command or an answer to one, whether or not the part
     * is off. A failure is only this task's: a {@link LinkageError} is reported, and the part stays
     * on, so that whatever else it does goes on.
     *
     * @return whether the task ran to its end
     */
    public boolean attempt(Runnable task) {
        return attempt(
                () -> {
                    task.run();
                    return true;
                },
                false);
    }

    /** What {@code task} gives, or {@code fallback} when it fails, as {@link #attempt(Runnable)}
     *  treats a failure. */
    public <T> T attempt(Supplier<T> task, T fallback) {
        try {
            return task.get();
        } catch (LinkageError e) {
            report(e);
        } catch (Exception e) {
            caught(e);
        }
        return fallback;
    }

    /**
     * What {@code hook} gives, or {@code fallback} when this part is off or {@code hook} fails, as
     * {@link #run} treats a failure. Keep a mixin's call to the original method outside
     * {@code hook}, or the game's own exceptions are swallowed too.
     */
    public <T> T call(Supplier<T> hook, T fallback) {
        if (off) return fallback;
        try {
            return hook.get();
        } catch (Exception | LinkageError e) {
            caught(e);
            return fallback;
        }
    }

    /**
     * Switches this part off, for code that caught the failure itself. The first call logs the
     * cause; a later one only does so at debug.
     */
    public void fail(Throwable cause) {
        synchronized (UNTOLD) {
            // The player may have heard only that something in it failed.
            if (!off) reported = false;
            off = true;
        }
        report(cause);
    }

    /**
     * Logs the failure and queues it for the player without switching this part off, for a part
     * that has stopped only what failed. Counts once, as {@link #fail} does, though a part that
     * goes off later is told of again.
     */
    public void report(Throwable cause) {
        synchronized (UNTOLD) {
            if (reported) {
                VetsLogger.debug("{} failed again", displayName, cause);
                return;
            }
            reported = true;
            if (toldToPlayer) {
                UNTOLD.removeIf(failure -> failure.subsystem() == this);
                UNTOLD.add(new Failure(this, cause instanceof LinkageError, off));
            }
        }
        String message = "{} ({}) {}. Update vetsmod as soon as a newer version is out.";
        String what = off ? "stopped working and is off until the game restarts" : "partly failed";
        if (toldToPlayer) {
            VetsLogger.error(message, name(), displayName, what, cause);
        } else {
            VetsLogger.warn(message, name(), displayName, what, cause);
        }
    }

    /** The failures the player has not been told about, oldest first. Each is given out once. */
    static List<Failure> takeUntold() {
        synchronized (UNTOLD) {
            if (UNTOLD.isEmpty()) return List.of();
            List<Failure> untold = List.copyOf(UNTOLD);
            UNTOLD.clear();
            return untold;
        }
    }

    // Test-only: switches this part back on and forgets its failures.
    void clearForTesting() {
        synchronized (UNTOLD) {
            UNTOLD.removeIf(failure -> failure.subsystem() == this);
            off = false;
            reported = false;
            exceptionLogged = false;
        }
    }

    private void caught(Throwable cause) {
        if (cause instanceof LinkageError) {
            fail(cause);
        } else if (exceptionLogged) {
            VetsLogger.debug("{} hit an error again", displayName, cause);
        } else {
            exceptionLogged = true;
            VetsLogger.warn("{} hit an error and goes on", displayName, cause);
        }
    }
}
