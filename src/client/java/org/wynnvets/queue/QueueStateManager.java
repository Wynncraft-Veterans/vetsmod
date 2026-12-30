package org.wynnvets.queue;

import java.util.concurrent.CopyOnWriteArrayList;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.subsystem.Subsystem;

/**
 * Tracks whether the client is currently sitting in a Wynncraft world queue.
 *
 * <p>While queued, the Wynncraft game server silently drops outbound
 * {@code /g} commands and does not relay inbound guild chat to the client.
 * Guild chat then goes over vetsmod's WebSocket instead
 * ({@link org.wynnvets.chat.dispatcher.GuildChatDispatcher GuildChatDispatcher}).</p>
 *
 * <p>{@link QueueDetector} drives the state, except for one exit:
 * {@link org.wynnvets.listeners.WynntilsEventListener WynntilsEventListener} clears it when
 * Wynncraft's own guild chat arrives, which a queued client never receives.</p>
 *
 * <p>The mutators are {@code static synchronized} (they lock the class) and invoke listeners
 * while still holding that lock; the listener list is a {@link CopyOnWriteArrayList} so
 * {@link #addListener} never races an in-progress dispatch.</p>
 */
public final class QueueStateManager {

    private static volatile boolean inQueue;
    private static volatile String queuedWorld = "";
    private static volatile long enteredAtMs;

    private static final CopyOnWriteArrayList<QueueStateListener> listeners =
            new CopyOnWriteArrayList<>();

    private QueueStateManager() {}

    // ── Query ──────────────────────────────────────────────────────────

    /** Whether the client is queued. Never while {@link Subsystem#QUEUE} is off, since the way
     *  out of the queue may go unnoticed then, and {@code /g} would stay on the WebSocket. */
    public static boolean isInQueue() {
        return inQueue && Subsystem.QUEUE.isOn();
    }

    /** Epoch millis when the client entered the queue, or 0 if not queued. */
    public static long getEnteredAtMs() {
        return enteredAtMs;
    }

    // ── State transitions ──────────────────────────────────────────────

    /**
     * Enters the queue for a world. Repeating the same world does nothing, since Wynncraft
     * re-sends the queue title every few ticks; another world is a new entry.
     */
    public static synchronized void enter(String worldName) {
        String normalized = worldName == null ? "" : worldName;
        if (inQueue && normalized.equals(queuedWorld)) {
            return;
        }
        inQueue = true;
        queuedWorld = normalized;
        enteredAtMs = System.currentTimeMillis();
        VetsLogger.debug("QueueStateManager: entered queue (world={})", normalized);
        for (QueueStateListener listener : listeners) {
            try {
                listener.onQueueEntered(normalized);
            } catch (Throwable t) {
                VetsLogger.debug("QueueStateListener threw in onQueueEntered: {}", t);
            }
        }
    }

    /**
     * Leaves the queue, if in one.
     *
     * @param reason one of the tags {@link QueueStateListener#onQueueExited} lists
     */
    public static synchronized void exit(String reason) {
        if (!inQueue) {
            return;
        }
        inQueue = false;
        queuedWorld = "";
        enteredAtMs = 0L;
        VetsLogger.debug("QueueStateManager: exited queue (reason={})", reason);
        for (QueueStateListener listener : listeners) {
            try {
                listener.onQueueExited(reason);
            } catch (Throwable t) {
                VetsLogger.debug("QueueStateListener threw in onQueueExited: {}", t);
            }
        }
    }

    // ── Listener registration ──────────────────────────────────────────

    public static void addListener(QueueStateListener listener) {
        if (listener != null) {
            listeners.addIfAbsent(listener);
        }
    }
}
