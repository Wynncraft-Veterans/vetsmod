package org.wynnvets.laurels;

import com.wynntils.features.players.CustomNametagRendererFeature;
import com.wynntils.services.leaderboard.type.LeaderboardBadge;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import org.wynnvets.fetcher.polling.LaurelPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.subsystem.Subsystem;

/**
 * Turns the vets laurels into Wynntils {@link LeaderboardBadge}s and tells the draw hook how to
 * read them back. The only class that touches Wynntils' badge types, and the one place the
 * encoding below is written; {@link org.wynnvets.mixin.client.LaurelBarMixin LaurelBarMixin} is
 * its only caller, but for the startup check ({@link #checkHooked()}).
 *
 * <p><b>The encoding.</b> A {@code LeaderboardBadge} is a bare {@code (uOffset, vOffset)} into
 * Wynntils' own sheet and carries no texture. Ours are marked by a negative {@code uOffset},
 * {@code -(1 + column)}, which no Wynntils badge can have, and the row goes in {@code vOffset}
 * as Wynntils does. {@link #isLaurel(float)} and {@link #sheetU(float)} decode it at draw time.
 * See {@code vetsmod_laurels.md}.</p>
 *
 * <p><b>Vets only.</b> Laurels are drawn only for a local player who is a vet
 * ({@link #viewerMaySee()}); anyone else sees Wynntils' badges alone.</p>
 *
 * <p><b>Render thread only.</b> The lookup is rebuilt lazily when
 * {@link LaurelPoller#standings()} returns a new reference, so no field here is shared with the
 * poller thread, and none is volatile.</p>
 *
 * <p><b>The half-applied guard.</b> The mixin has two hooks, and if only the list hook applies,
 * our badges reach Wynntils' own draw call with negative offsets and render as garbage. Every
 * list that carries one of ours sets {@code awaitingDraw}; the draw hook clears it through
 * {@link #onBadgeDrawn(float)}. Finding it still set on the next list means the draw hook never
 * ran, so {@link Subsystem#LAURELS} goes off and the list hook hands Wynntils' list back untouched.
 * A {@link LinkageError} while building the lookup, which is a Wynntils change to
 * {@code LeaderboardBadge}, switches it off the same way.</p>
 */
public final class LaurelBadges {
    /** Our sheet, 4 columns by 3 rows of {@code LeaderboardBadge.WIDTH} by {@code HEIGHT}. */
    public static final Identifier TEXTURE =
            Identifier.parse("vetsmod:textures/nametag/laurels.png");

    /** The sheet's width in pixels, which the draw hook passes in place of Wynntils' own. */
    public static final int TEXTURE_WIDTH = 76;

    /** The sheet's height in pixels. */
    public static final int TEXTURE_HEIGHT = 54;

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils,
    // keep submitBadges alone.
    /** The methods the mixin hooks, of which a Wynntils has one. */
    private static final Set<String> HOOKED = Set.of("submitBadges", "drawBadges");

    // END PATCH(wynntils-beta7-compat)

    private static LaurelStandings builtFrom;
    private static Map<UUID, List<LeaderboardBadge>> badges = Map.of();
    private static boolean awaitingDraw;

    private LaurelBadges() {}

    /**
     * Adds a player's laurels after the badges Wynntils lays out for them. Ours rotate with
     * theirs once the player holds more than Wynntils' {@code badgeCount}.
     *
     * @param wynntils the list Wynntils got for the player, which is never modified
     * @param uuid the player, which may be {@code null}
     * @return {@code wynntils} itself when there is nothing to add or the local player may not
     *     see laurels ({@link #viewerMaySee()}), our own list when it was empty, and a new list of
     *     theirs then ours otherwise
     */
    public static List<LeaderboardBadge> withLaurels(List<LeaderboardBadge> wynntils, UUID uuid) {
        if (!Subsystem.LAURELS.isOn() || uuid == null || !viewerMaySee()) {
            return wynntils;
        }
        if (awaitingDraw) {
            Subsystem.LAURELS.fail(
                    new IncompatibleClassChangeError(
                            "The draw hook never ran after the badge list hook"));
            return wynntils;
        }
        LaurelStandings standings = LaurelPoller.standings();
        if (standings != builtFrom && !rebuild(standings)) {
            return wynntils;
        }
        List<LeaderboardBadge> ours = badges.get(uuid);
        if (ours == null) {
            return wynntils;
        }
        awaitingDraw = true;
        if (wynntils.isEmpty()) {
            return ours;
        }
        List<LeaderboardBadge> merged = new ArrayList<>(wynntils);
        merged.addAll(ours);
        return merged;
    }

    /**
     * Whether the local player may see laurels: in the Returners guild in game, or holding a
     * waitlist, honourary or member key this session. The member tier also covers a member on an
     * alt, or before the guild check has landed. A hiatus-only player is left out, because their
     * key resolves to the same tier as an outsider's. Only the drawing is gated; the standings
     * stay public at {@code /v1/outbound/laurels}.
     */
    private static boolean viewerMaySee() {
        return GuildStateManager.isUnlocked() || GuildStateManager.isAuthTierMember();
    }

    /**
     * Called by the draw hook before every badge Wynntils draws, ours or theirs.
     *
     * @param uOffset the offset Wynntils passes to its draw call
     * @return whether the badge is one of ours, as {@link #isLaurel(float)} tells
     */
    public static boolean onBadgeDrawn(float uOffset) {
        awaitingDraw = false;
        return isLaurel(uOffset);
    }

    /**
     * Fails if Wynntils has none of the methods the mixin hooks. The mixin passes over a missing
     * one in silence, so nothing else would notice that there are no laurels.
     *
     * @throws NoSuchMethodError if it has none
     */
    public static void checkHooked() {
        for (Method method : CustomNametagRendererFeature.class.getDeclaredMethods()) {
            if (HOOKED.contains(method.getName())) return;
        }
        throw new NoSuchMethodError("CustomNametagRendererFeature has none of " + HOOKED);
    }

    /**
     * Tells whether a badge's {@code uOffset} marks it as one of ours.
     *
     * @param uOffset the offset Wynntils passes to its draw call
     * @return {@code true} for a negative offset, which Wynntils never produces
     */
    private static boolean isLaurel(float uOffset) {
        return uOffset < 0;
    }

    /**
     * Decodes our badge's {@code uOffset} into a pixel offset in {@link #TEXTURE}.
     *
     * @param uOffset an offset for which {@link #isLaurel(float)} is {@code true}
     * @return the left edge of the badge's column
     */
    public static float sheetU(float uOffset) {
        return (-uOffset - 1) * LeaderboardBadge.WIDTH;
    }

    private static boolean rebuild(LaurelStandings standings) {
        try {
            Map<UUID, List<LeaderboardBadge>> built = new HashMap<>();
            if (standings != null) {
                standings
                        .byPlayer()
                        .forEach(
                                (uuid, laurels) ->
                                        built.put(
                                                uuid,
                                                laurels.stream()
                                                        .map(LaurelBadges::toBadge)
                                                        .toList()));
            }
            badges = Map.copyOf(built);
            builtFrom = standings;
            return true;
        } catch (LinkageError e) {
            Subsystem.LAURELS.fail(e);
            return false;
        }
    }

    private static LeaderboardBadge toBadge(Laurel laurel) {
        return new LeaderboardBadge(
                -(1 + laurel.metric().column()), laurel.row() * LeaderboardBadge.HEIGHT);
    }
}
