package org.wynnvets.mixin.client.accessors;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Opens the private {@code BossHealthOverlay#events} map, so that
 * {@link org.wynnvets.mwe.anni.bossbar.VetsBossBarManager VetsBossBarManager} can add and remove
 * vetsmod's own {@link LerpingBossEvent} without a packet. Use it on the render thread, where
 * vanilla handles boss-bar packets and draws the bars.
 */
@Mixin(BossHealthOverlay.class)
public interface BossHealthOverlayAccessor {

    @Accessor("events")
    Map<UUID, LerpingBossEvent> getEvents();
}
