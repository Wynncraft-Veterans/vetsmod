package org.wynnvets.guild;

import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.player.LocalPlayer;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.fetcher.ondemand.MotdFetcher;
import org.wynnvets.fetcher.ondemand.StampFetcher;
import org.wynnvets.logging.VetsLogger;

/**
 * The world-join MOTD and anni-stamp prints, and the state that limits their repeats.
 *
 * <p>The two are fetched independently and print in whichever order the answers arrive. A player
 * who qualifies gets the guild MOTD, or the standard one when that is empty.</p>
 *
 * <p>Every world entry prints them, a world hop's included, the stamp only for a Returner. A guild
 * confirmed later prints only what this connection has not printed yet, so turning a setting on
 * mid-session waits for the next world entry.</p>
 */
public final class WorldJoinAnnouncer {

    // Package-private for GuildLifecycle, which sets it on world join and clears it on reset.
    static volatile long lastMotdFetchTime = 0;

    // Package-private for GuildLifecycle, whose world-join cooldown check reads it.
    static final long MOTD_FETCH_COOLDOWN_MS = 1_000L;

    // Set once either MOTD, guild or standard, was fetched or its settings said not to.
    // Package-private for GuildLifecycle, which reads it on guild updates and resets it.
    static volatile boolean guildMotdDisplayedThisSession = false;

    // Set once the stamp was fetched, whatever the answer, or its settings said not to.
    // Package-private for GuildLifecycle, which gates later stamp prints on it and resets it.
    static volatile boolean stampDisplayedThisSession = false;

    private WorldJoinAnnouncer() {}

    // Package-private for GuildLifecycle, which calls it on world join and on a guild update.
    static void fetchAndDisplayMotd() {
        if (!VetsConfig.get(VetsConfigKeys.VETS_AUTOMESSAGE)) {
            VetsLogger.debug("Auto-messages disabled, skipping MOTD");
            guildMotdDisplayedThisSession = true;
            return;
        }

        if (!VetsConfig.get(VetsConfigKeys.PRINT_MOTD)) {
            VetsLogger.debug("printMOTD disabled, skipping MOTD");
            guildMotdDisplayedThisSession = true;
            return;
        }

        VetsLogger.debug("Fetching MOTD");
        LocalPlayer player = McUtils.player();

        if (player != null) {
            guildMotdDisplayedThisSession = true;

            boolean useGuildMotd =
                    GuildStateManager.isReturners()
                            || (GuildStateManager.isGuildless()
                                    && GuildStateManager.isWaitlistUnlocked())
                            || GuildStateManager.isHonouraryUnlocked();

            // NewBlock gives the MOTD a full [VETSMOD] badge of its own, apart from the anni stamp.
            if (useGuildMotd) {
                MotdFetcher.fetchGuildMotd()
                        .thenAccept(
                                guildMotdComponent -> {
                                    String text = guildMotdComponent.getString();
                                    if (text != null && !text.isEmpty()) {
                                        ChatUtils.sendLocalMessageNewBlock(guildMotdComponent);
                                    } else {
                                        MotdFetcher.fetchMotd()
                                                .thenAccept(
                                                        motdComponent -> {
                                                            ChatUtils.sendLocalMessageNewBlock(
                                                                    motdComponent);
                                                        });
                                    }
                                });
            } else {
                MotdFetcher.fetchMotd()
                        .thenAccept(
                                motdComponent -> {
                                    ChatUtils.sendLocalMessageNewBlock(motdComponent);
                                });
            }
        }
    }

    /** Fetches the next annihilation's countdown and prints it, or nothing when there is none. */
    // Public for GuildDiagnostics, whose forced recheck reprints it. GuildLifecycle calls it too.
    public static void fetchAndDisplayStampMessage() {
        if (!VetsConfig.get(VetsConfigKeys.VETS_AUTOMESSAGE)) {
            VetsLogger.debug("Auto-messages disabled, skipping stamp");
            stampDisplayedThisSession = true;
            return;
        }

        if (!VetsConfig.get(VetsConfigKeys.PRINT_ANNI)) {
            VetsLogger.debug("printANNI disabled, skipping stamp");
            stampDisplayedThisSession = true;
            return;
        }

        VetsLogger.debug("Fetching annihilation stamp");
        LocalPlayer player = McUtils.player();

        if (player != null) {
            stampDisplayedThisSession = true;
            StampFetcher.fetchStampAndCreateMessage()
                    .thenAccept(
                            stampMessage -> {
                                if (stampMessage != null) {
                                    VetsLogger.debug("Displaying annihilation countdown");
                                    ChatUtils.sendLocalMessageNewBlock(stampMessage);
                                }
                            });
        }
    }
}
