package org.wynnvets;

import com.wynntils.core.components.Models;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.guild.GuildLifecycle;
import org.wynnvets.listeners.PartyRosterListener;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.queue.QueueStateManager;
import org.wynnvets.retro.RetroModeManager;

/**
 * vetsmod's off switch, the {@link VetsConfigKeys#ENABLED} setting. Off, vetsmod does nothing,
 * whatever the player's tier, except take the {@code /wv config enabled} that turns it on again.
 *
 * <p>Off counts every server as off Wynncraft:
 * {@link ServerConnectionListener#enabledOnWynncraft()}, which every hook, poller and socket asks,
 * answers {@code false}. What runs off Wynncraft as well asks this class: retro
 * ({@link RetroModeManager#isActive()}), the extras panorama and the {@code /unlock} guard.
 * {@link org.wynnvets.commands.CommandRegistry CommandRegistry} keeps only {@code /wv config}
 * usable.</p>
 *
 * <p>{@link #setEnabled} is the only writer, because a stored value alone does not take effect.
 * Wynntils reports a connection to Wynncraft whatever the switch says, so each half of the toggle
 * does what a connection change does there.</p>
 */
public final class VetsmodSwitch {

    private VetsmodSwitch() {}

    /** Whether vetsmod is on. Safe on any thread, once {@link VetsConfig} can load. */
    public static boolean isEnabled() {
        return VetsConfig.get(VetsConfigKeys.ENABLED);
    }

    /**
     * Turns vetsmod on or off and stores the choice. The setting is stored first, so that no hook
     * acts while the rest runs.
     *
     * <ul>
     *   <li>Off: leaves the world queue, then does what leaving Wynncraft does
     *       ({@link ServerConnectionListener#stop()}). State that only a connection changes, such
     *       as whether Wynncraft sends the new tooltip styles, is kept.</li>
     *   <li>On, on Wynncraft: does what joining does ({@link ServerConnectionListener#start()}),
     *       then, in a world, what entering it does ({@link GuildLifecycle#onEnteredWorld()}),
     *       which prints the MOTD again, and reports the party again
     *       ({@link PartyRosterListener#requestRecapture()}).</li>
     * </ul>
     *
     * <p>Either way retro's pack and Wynntils settings follow ({@link RetroModeManager#sync()}),
     * even if one of those throws. Setting the value it already has changes nothing. Render thread
     * only.</p>
     *
     * @param enabled whether vetsmod should be on
     */
    public static void setEnabled(boolean enabled) {
        if (enabled == isEnabled()) return;
        VetsConfig.set(VetsConfigKeys.ENABLED, enabled);
        try {
            if (!enabled) {
                QueueStateManager.exit("turned_off");
                ServerConnectionListener.stop();
            } else if (ServerConnectionListener.onWynncraft()) {
                ServerConnectionListener.start();
                if (Models.WorldState.onWorld()) {
                    GuildLifecycle.onEnteredWorld();
                    PartyRosterListener.requestRecapture();
                }
            }
        } finally {
            RetroModeManager.sync();
        }
        VetsLogger.info("vetsmod turned {}", enabled ? "on" : "off");
    }
}
