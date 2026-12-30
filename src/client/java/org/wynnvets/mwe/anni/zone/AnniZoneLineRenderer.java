package org.wynnvets.mwe.anni.zone;

import com.wynntils.utils.mc.McUtils;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.aggressive.AnniAggressiveTicker;
import org.wynnvets.subsystem.Subsystem;

/**
 * Draws the edge of the anni zone in the world, for players with aggressive mode on.
 *
 * <p>Each {@link AnniZone} disc is a stack of rings, one every {@link #Y_STEP} blocks up to
 * {@link #LEVELS_EITHER_SIDE} steps above and below the player. Their heights are snapped to
 * multiples of the step so that the rings don't slide as the player climbs. Same render hook as
 * {@link org.wynnvets.rendering.territory.TerritoryLineRenderer TerritoryLineRenderer}.</p>
 *
 * <p>Gated on {@link AnniAggressiveTicker#isAggressiveActive()} and
 * {@link VetsConfigKeys#VETS_ANNI_ZONE_LINES}, and not on the player's position. A ring still only
 * shows on final approach: a disc is skipped while its centre is over 200 blocks away
 * horizontally, which puts the nearest edge at about 152, and a short render distance hides it for
 * longer.</p>
 */
public final class AnniZoneLineRenderer {

    /** Squared horizontal distance from the player to a disc's centre beyond which it is
     *  skipped. */
    private static final double CULL_DISTANCE_SQ = 200.0 * 200.0;

    /** ARGB: translucent magenta, distinct from the green and red territory lines and the dark-red
     *  scroll-spot beacon. */
    private static final int LINE_COLOR_ARGB = 0xAAFF55FF;

    /** Stroke thickness in world units. */
    private static final float LINE_THICKNESS = 2.0f;

    /** Vertical spacing between stacked rings, in blocks. */
    private static final int Y_STEP = 10;

    /** Rings drawn above, and below, the player's snapped height: 100 blocks either way, enough
     *  for any flight height used at anni. */
    private static final int LEVELS_EITHER_SIDE = 10;

    private static volatile boolean registered = false;

    private AnniZoneLineRenderer() {}

    public static void register() {
        if (registered) return;
        registered = true;
        // BEFORE_GIZMOS fires after the entity submits and before the frame's gizmos are
        // collected, so Gizmos.circle lands in this frame.
        LevelRenderEvents.BEFORE_GIZMOS.register(
                ctx -> Subsystem.ANNI_AGGRESSIVE.run(() -> render()));
        VetsLogger.debug("AnniZoneLineRenderer registered");
    }

    private static void render() {
        if (!AnniAggressiveTicker.isAggressiveActive()) return;
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_ZONE_LINES)) return;

        Minecraft mc = McUtils.mc();
        if (mc == null) return;
        LocalPlayer player = mc.player;
        if (player == null) return;

        List<AnniZone.Disc> discs = AnniZone.getDiscs();
        if (discs.isEmpty()) return;

        Vec3 ppos = player.position();
        GizmoStyle style = GizmoStyle.stroke(LINE_COLOR_ARGB, LINE_THICKNESS);

        // Snapped, so the rings hold still while the player moves vertically.
        long baseY = Math.floorDiv((long) Math.floor(ppos.y), (long) Y_STEP) * (long) Y_STEP;

        for (AnniZone.Disc disc : discs) {
            double dx = ppos.x - disc.x();
            double dz = ppos.z - disc.z();
            if (dx * dx + dz * dz > CULL_DISTANCE_SQ) continue;
            for (int level = -LEVELS_EITHER_SIDE; level <= LEVELS_EITHER_SIDE; level++) {
                double y = baseY + (long) level * (long) Y_STEP;
                Gizmos.circle(new Vec3(disc.x(), y, disc.z()), (float) disc.radius(), style);
            }
        }
    }
}
