package org.wynnvets.queue;

import com.wynntils.core.WynntilsMod;
import com.wynntils.mc.event.TitleSetTextEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.subsystem.Subsystem;

/**
 * Detects world-queue state from a handful of client-side signals and feeds
 * {@link QueueStateManager}.
 *
 * <p>Signals:</p>
 * <ul>
 *   <li><b>Entry</b> — a title matching the Wynncraft queue title (e.g.
 *       {@code Queueing for NA30.}), from Wynntils' {@link TitleSetTextEvent}
 *       or {@link org.wynnvets.mixin.client.QueueTitleMixin QueueTitleMixin}.  The queue
 *       server re-sends this title every few ticks, so only the first match
 *       produces a state change thanks to the idempotent
 *       {@link QueueStateManager#enter(String)}.</li>
 *   <li><b>Exit — world reached</b> — Wynntils {@link WorldStateEvent}
 *       transitioning to {@link WorldState#WORLD}.</li>
 *   <li><b>Exit — disconnected</b> — Fabric
 *       {@link ClientPlayConnectionEvents#DISCONNECT}.</li>
 *   <li><b>Exit — safety timeout</b> — if the state somehow gets stuck
 *       (detection regex drift, signal loss), a title packet that arrives
 *       after {@link #MAX_QUEUE_DURATION_MS} without matching the queue
 *       regex exits the state.</li>
 * </ul>
 *
 * <p>Code that depends on the queue reads {@link QueueStateManager} or registers a
 * {@link QueueStateListener}.</p>
 */
public final class QueueDetector {

    /** Wynncraft's queue title, in plain text. {@code .*} absorbs the dots it animates. */
    private static final Pattern QUEUE_TITLE_PATTERN =
            Pattern.compile("Queueing for ([A-Z]{2}\\d{1,2}).*");

    /** How long a queue may last before the timeout exit. Real ones take a few minutes at most. */
    private static final long MAX_QUEUE_DURATION_MS = TimeUnit.MINUTES.toMillis(10);

    private static final QueueDetector INSTANCE = new QueueDetector();
    private static boolean registered;

    private QueueDetector() {}

    /** Subscribes to the events above. Only the first call takes effect. */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        WynntilsMod.registerEventListener(INSTANCE);
        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) ->
                        Subsystem.QUEUE.cleanUp(() -> QueueStateManager.exit("disconnect")));
        VetsLogger.debug("QueueDetector registered");
    }

    /**
     * Updates the queue state from a title's plain text. Runs on the render thread and, through
     * {@link org.wynnvets.mixin.client.QueueTitleMixin QueueTitleMixin}, on the network thread.
     * The mixin sees titles that another mod hides from Wynntils' event.
     */
    public static void handleTitleText(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        Matcher m = QUEUE_TITLE_PATTERN.matcher(text);
        if (m.find()) {
            QueueStateManager.enter(m.group(1));
            return;
        }
        if (QueueStateManager.isInQueue()) {
            long age = System.currentTimeMillis() - QueueStateManager.getEnteredAtMs();
            if (age > MAX_QUEUE_DURATION_MS) {
                QueueStateManager.exit("timeout");
            }
        }
    }

    @SubscribeEvent
    public void onTitleSet(TitleSetTextEvent event) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.QUEUE.run(() -> handleTitleText(event.getComponent().getString()));
    }

    @SubscribeEvent
    public void onWorldStateChanged(WorldStateEvent event) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        // Even with QUEUE off, or the server would go on listing the player as queued.
        Subsystem.QUEUE.cleanUp(
                () -> {
                    if (event.getNewState() == WorldState.WORLD) QueueStateManager.exit("world");
                });
    }
}
