package org.wynnvets.mwe.anni.aggressive;

import com.wynntils.core.components.Models;
import com.wynntils.utils.mc.McUtils;
import java.time.Instant;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.zone.AnniZone;

/**
 * Suggests {@code /toggle ghosts none} when the player enters the anni zone with aggressive mode
 * on. Ghosts, players phased in from other worlds, clutter the view during an anni.
 *
 * <p>The client can't read the ghosts setting, so the prompt goes by what it sees. If any player
 * in the level is a ghost ({@code Models.Player.isPlayerGhost}), ghosts are on, and the prompt
 * fires on every entry. If none is, ghosts may be off or the area may just be empty, so it fires
 * at most once per anni, remembered across restarts in
 * {@link VetsConfigKeys#VETS_ANNI_GHOSTS_PROMPT_SHOWN_FOR_STAMP}.</p>
 *
 * <p>Clicking the prompt only puts the command in the chat box, so a stray click toggles
 * nothing.</p>
 */
public final class GhostsPromptHandler {

    private static volatile boolean registered = false;

    /** Last-observed zone state for rising-edge detection. */
    private static volatile boolean lastInZone = false;

    private GhostsPromptHandler() {}

    public static void register() {
        if (registered) return;
        registered = true;
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
        VetsLogger.debug("GhostsPromptHandler registered");
    }

    private static void tick() {
        try {
            tickInner();
        } catch (Exception e) {
            VetsLogger.debug("GhostsPromptHandler.tick failed: {}", e.getMessage());
        }
    }

    private static void tickInner() {
        if (!AnniAggressiveTicker.isAggressiveActive()) {
            // Forget the zone, so switching aggressive mode on inside it counts as an entry.
            lastInZone = false;
            return;
        }
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_GHOSTS_PROMPT)) {
            return;
        }

        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) return;

        boolean inZone = AnniZone.isInZone(player.getX(), player.getZ());
        boolean rising = inZone && !lastInZone;
        lastInZone = inZone;

        if (!rising) return;

        long stamp = currentStampEpoch();
        String lead = promptLead(stamp, Instant.now().getEpochSecond());
        boolean anyGhost = anyVisibleGhost(level, player);
        if (anyGhost) {
            // Ghosts are on.
            firePrompt(lead);
            return;
        }

        // Ghosts off or an empty area: once per stamp.
        if (stamp <= 0L) return;
        String shownFor =
                VetsConfig.getString(VetsConfigKeys.VETS_ANNI_GHOSTS_PROMPT_SHOWN_FOR_STAMP);
        if (shownFor == null) shownFor = "";
        String stampStr = Long.toString(stamp);
        if (stampStr.equals(shownFor)) return;
        firePrompt(lead);
        VetsConfig.setString(VetsConfigKeys.VETS_ANNI_GHOSTS_PROMPT_SHOWN_FOR_STAMP, stampStr);
    }

    private static boolean anyVisibleGhost(ClientLevel level, LocalPlayer self) {
        for (AbstractClientPlayer other : level.players()) {
            if (other == self) continue;
            try {
                if (Models.Player.isPlayerGhost(other)) return true;
            } catch (Exception e) {
                // A failure for one player must not end the scan.
                continue;
            }
        }
        return false;
    }

    private static long currentStampEpoch() {
        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) return 0L;
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) return 0L;
        Long stamp = event.stampEpoch();
        return stamp != null ? stamp : 0L;
    }

    /**
     * The prompt's opening words: "Anni underway - " once {@code now} (epoch seconds) has reached
     * a known {@code stamp}, else "Anni starting soon - " (also when the stamp is unknown, 0).
     */
    // Package-private for unit tests. See GhostsPromptHandlerTest.
    static String promptLead(long stamp, long now) {
        return stamp > 0L && now >= stamp ? "Anni underway - " : "Anni starting soon - ";
    }

    private static void firePrompt(String lead) {
        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        mc.execute(
                () -> {
                    MutableComponent suggestion =
                            ChatUtils.clickSuggest(
                                            "[We suggest: /toggle ghosts none]",
                                            "/toggle ghosts none",
                                            "Hides players from other worlds, easier to see.",
                                            ChatFormatting.GRAY)
                                    .withStyle(ChatFormatting.UNDERLINE);
                    MutableComponent msg =
                            Component.literal(lead)
                                    .withStyle(ChatFormatting.AQUA)
                                    .append(suggestion);
                    ChatUtils.sendLocalMessage(msg);
                });
    }

    /** {@code /wv debug trigger ghostsPromptDump}: logs the gate, the ghost flag of every visible
     *  player, and whether a zone entry would prompt right now. */
    public static void debugDump() {
        Minecraft mc = McUtils.mc();
        if (mc == null) {
            VetsLogger.info("ghostsPromptDump: no Minecraft");
            return;
        }
        LocalPlayer self = mc.player;
        ClientLevel level = mc.level;
        if (self == null || level == null) {
            VetsLogger.info("ghostsPromptDump: not in-world");
            return;
        }
        boolean inZone = AnniZone.isInZone(self.getX(), self.getZ());
        boolean aggro = AnniAggressiveTicker.isAggressiveActive();
        boolean toggleOn = VetsConfig.get(VetsConfigKeys.VETS_ANNI_GHOSTS_PROMPT);
        long stamp = currentStampEpoch();
        String shownFor =
                VetsConfig.getString(VetsConfigKeys.VETS_ANNI_GHOSTS_PROMPT_SHOWN_FOR_STAMP);

        VetsLogger.info("--- ghostsPromptDump ---");
        VetsLogger.info(
                "aggressive_active={} toggle_on={} in_zone={} stamp={} shown_for={}",
                aggro,
                toggleOn,
                inZone,
                stamp,
                shownFor);

        int total = 0;
        int ghosts = 0;
        for (AbstractClientPlayer other : level.players()) {
            if (other == self) continue;
            total++;
            boolean isGhost;
            try {
                isGhost = Models.Player.isPlayerGhost(other);
            } catch (Exception e) {
                isGhost = false;
            }
            if (isGhost) ghosts++;
            String name = other.getGameProfile() != null ? other.getGameProfile().name() : "?";
            VetsLogger.info("  player={} ghost={}", name, isGhost);
        }
        boolean wouldFire =
                aggro
                        && toggleOn
                        && inZone
                        && (ghosts > 0 || (stamp > 0 && !Long.toString(stamp).equals(shownFor)));
        VetsLogger.info(
                "visible_players={} ghosts={} would_fire_on_rising_edge={}",
                total,
                ghosts,
                wouldFire);
    }
}
