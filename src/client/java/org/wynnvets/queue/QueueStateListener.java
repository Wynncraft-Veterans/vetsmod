package org.wynnvets.queue;

/**
 * Told by {@link QueueStateManager} when the client enters or leaves a world queue. Callbacks run
 * on the thread that saw the change, the render or the network thread, while the manager's lock
 * is held, so they must be quick.
 */
public interface QueueStateListener {

    /**
     * The client entered a world queue.
     *
     * @param worldName the target world name as reported by the queue title
     *                  (e.g. {@code "NA30"}), or empty if it could not be parsed
     */
    default void onQueueEntered(String worldName) {}

    /**
     * The client left the world queue.
     *
     * @param reason {@code "world"} (a world was reached), {@code "disconnect"},
     *               {@code "timeout"}, {@code "guild_message"} (Wynncraft's own guild chat
     *               arrived, so the client is in a world), or {@code "turned_off"} (vetsmod was
     *               turned off)
     */
    default void onQueueExited(String reason) {}
}
