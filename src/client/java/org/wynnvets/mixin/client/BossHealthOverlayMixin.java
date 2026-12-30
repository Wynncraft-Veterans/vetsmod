package org.wynnvets.mixin.client;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.mwe.anni.bossbar.VetsBossBarManager;
import org.wynnvets.subsystem.Subsystem;

/**
 * Hides every boss bar but vetsmod's own while {@link VetsBossBarManager#isActive()}.
 *
 * <p>It filters what vanilla draws and leaves the packets alone. Cancelling
 * {@code BossHealthOverlay#update} instead would leave {@code events} without bars the server
 * goes on updating, and the next progress, name or style packet for one of those dereferences
 * {@code null} and crashes the client. With the packets let through, Wynntils'
 * {@code Models.StreamerMode.isInStream()}, which is read from a bar, keeps working too.
 * Wynntils' own overlays draw separately and are not affected.</p>
 *
 * <p>The priority of 500 does nothing here: it orders {@code HEAD} injects, and this is a
 * {@code @Redirect}.</p>
 */
@Mixin(value = BossHealthOverlay.class, priority = 500)
public abstract class BossHealthOverlayMixin {

    /**
     * The bars vanilla draws: all of them, or only ours while it is active (none, if it is not
     * in the map at that moment).
     */
    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> vetsmod$filterRenderToOurs(
            Map<UUID, LerpingBossEvent> events) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return events.values();
        return Subsystem.ANNI_BOSS_BAR.call(
                () -> {
                    if (!VetsBossBarManager.isActive()) return events.values();
                    LerpingBossEvent ours = events.get(VetsBossBarManager.barUuid());
                    if (ours == null) return Collections.emptyList();
                    return Collections.singletonList(ours);
                },
                events.values());
    }
}
