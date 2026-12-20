package org.wynnvets.queue;

import org.wynnvets.api.V1ApiManager;
import org.wynnvets.guild.GuildStateManager;

/**
 * Tells the server when the player enters or leaves a Wynncraft world queue, by sending a
 * {@code queue_status} frame through
 * {@link org.wynnvets.api.V1ApiManager#sendQueueStatus(boolean, String) V1ApiManager}, while
 * {@link org.wynnvets.guild.GuildStateManager#isUnlocked() GuildStateManager.isUnlocked()} holds.
 * An exit caused by a disconnect is not sent: the sockets are already closed by then.
 */
public final class QueueStatusReporter implements QueueStateListener {

    private QueueStatusReporter() {}

    /** Call once: a second call would send every change twice. */
    public static void register() {
        QueueStateManager.addListener(new QueueStatusReporter());
    }

    @Override
    public void onQueueEntered(String worldName) {
        // temporary-server also ignores the frame from a socket that has not sent `register`.
        if (!GuildStateManager.isUnlocked()) return;
        V1ApiManager.sendQueueStatus(true, worldName);
    }

    @Override
    public void onQueueExited(String reason) {
        if (!GuildStateManager.isUnlocked()) return;
        V1ApiManager.sendQueueStatus(false, "");
    }
}
