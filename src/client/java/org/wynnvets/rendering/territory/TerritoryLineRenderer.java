package org.wynnvets.rendering.territory;

import com.wynntils.utils.mc.McUtils;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;

/**
 * Draws each {@code /wv line} that is on ({@link TerritoryLineManager}) as a cage at the
 * territory's edges: a horizontal rectangle every 4 blocks, for about 80 blocks above and below
 * the player, green when the player is inside the territory and red when outside. From outside it
 * shows within 15 blocks per chunk of render distance, up to 16 chunks.
 *
 * <p><b>Credit:</b> The cage, the distance culling, the colours and the use of {@code Gizmos} are
 * adapted from avomod2's {@code TerritoryOutlineRenderer} by Avicia
 * ({@code cf.avicia.avomod2}).</p>
 */
public final class TerritoryLineRenderer {

    private TerritoryLineRenderer() {}

    /** Register the world render callback. Call once during client init. */
    public static void register() {
        // BEFORE_GIZMOS runs while this frame's gizmos are still being collected, so the cage
        // draws in the same frame.
        LevelRenderEvents.BEFORE_GIZMOS.register(
                context -> Subsystem.TERRITORY_LINES.run(() -> render()));
    }

    private static void render() {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        if (!TerritoryLineManager.hasAnyActive()) return;

        if (McUtils.player() == null) return;

        BlockPos playerPos = McUtils.player().blockPosition();
        int playerX = playerPos.getX();
        int playerY = playerPos.getY();
        int playerZ = playerPos.getZ();
        Vec3 playerVec = McUtils.player().position();

        for (var entry : TerritoryLineManager.getAliases().entrySet()) {
            String alias = entry.getKey();
            if (!TerritoryLineManager.isActive(alias)) continue;

            int[] bounds = TerritoryLineManager.getBounds(alias);
            if (bounds == null) continue;

            int startX = bounds[0];
            int startZ = bounds[1];
            int endX = bounds[2];
            int endZ = bounds[3];

            boolean inTerritory =
                    playerX > startX && playerX < endX && playerZ > startZ && playerZ < endZ;

            double dist =
                    Math.min(Math.abs(playerVec.x - startX), Math.abs(playerVec.x - endX))
                            + Math.min(
                                    Math.abs(playerVec.z - startZ), Math.abs(playerVec.z - endZ));
            int maxDistance = Math.min(McUtils.options().renderDistance().get(), 16) * 15;
            if (!inTerritory && dist > maxDistance) continue;

            int color = inTerritory ? 0xFF00FF00 : 0xFFFF0000;
            GizmoStyle strokeStyle = GizmoStyle.stroke(color, 2.0f);

            for (int level = playerY / 4 - 20; level < playerY / 4 + 20; level++) {
                Gizmos.cuboid(
                        new AABB(startX, 4.0 * level, startZ, endX, 4.0 * level, endZ),
                        strokeStyle);
            }
        }
    }
}
