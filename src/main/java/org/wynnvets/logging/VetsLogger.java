package org.wynnvets.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * vetsmod's one logger. Every class logs through it, not through an SLF4J logger of its own.
 *
 * <p>Keep the log of a normal session short: {@code info} for a rare lifecycle milestone,
 * {@code warn} for a potential problem, {@code error} for a hard failure. Everything else is
 * {@code debug}, which is silent until the player runs {@code /wv debug true}. Debug lines are
 * written at SLF4J's {@code info} level, because a standard log file leaves {@code debug} out.</p>
 */
public final class VetsLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger("vetsmod");
    private static volatile boolean debugEnabled = false;

    private VetsLogger() {}

    public static boolean isDebugEnabled() {
        return debugEnabled;
    }

    public static void setDebugEnabled(boolean enabled) {
        debugEnabled = enabled;
        LOGGER.info("[VetsMod] Debug logging {}", enabled ? "enabled" : "disabled");
    }

    // ── Standard levels (always active) ─────────────────────────────

    public static void info(String msg) {
        LOGGER.info("[VetsMod] {}", msg);
    }

    public static void info(String format, Object arg) {
        LOGGER.info("[VetsMod] " + format, arg);
    }

    public static void info(String format, Object arg1, Object arg2) {
        LOGGER.info("[VetsMod] " + format, arg1, arg2);
    }

    public static void info(String format, Object... args) {
        LOGGER.info("[VetsMod] " + format, args);
    }

    public static void warn(String msg) {
        LOGGER.warn("[VetsMod] {}", msg);
    }

    public static void warn(String format, Object arg) {
        LOGGER.warn("[VetsMod] " + format, arg);
    }

    public static void warn(String format, Object arg1, Object arg2) {
        LOGGER.warn("[VetsMod] " + format, arg1, arg2);
    }

    public static void warn(String format, Object... args) {
        LOGGER.warn("[VetsMod] " + format, args);
    }

    public static void error(String msg) {
        LOGGER.error("[VetsMod] {}", msg);
    }

    public static void error(String format, Object arg) {
        LOGGER.error("[VetsMod] " + format, arg);
    }

    public static void error(String format, Object... args) {
        LOGGER.error("[VetsMod] " + format, args);
    }

    // ── Debug level (only active when toggled on) ───────────────────

    public static void debug(String msg) {
        if (debugEnabled) {
            LOGGER.info("[VetsMod DEBUG] {}", msg);
        }
    }

    public static void debug(String format, Object arg) {
        if (debugEnabled) {
            LOGGER.info("[VetsMod DEBUG] " + format, arg);
        }
    }

    public static void debug(String format, Object arg1, Object arg2) {
        if (debugEnabled) {
            LOGGER.info("[VetsMod DEBUG] " + format, arg1, arg2);
        }
    }

    public static void debug(String format, Object arg1, Object arg2, Object arg3) {
        if (debugEnabled) {
            LOGGER.info("[VetsMod DEBUG] " + format, arg1, arg2, arg3);
        }
    }

    public static void debug(String format, Object... args) {
        if (debugEnabled) {
            LOGGER.info("[VetsMod DEBUG] " + format, args);
        }
    }
}
