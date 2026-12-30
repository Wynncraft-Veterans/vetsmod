package org.wynnvets.mixin.client;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.queue.QueueDetector;
import org.wynnvets.subsystem.Subsystem;

/**
 * Detects Wynncraft's world-queue title ("Queueing for XX##...") from the title packet.
 *
 * <p>The main detection path is Wynntils' {@code TitleSetTextEvent}, which another mod can cancel
 * before vetsmod sees it. Wynntils then cancels {@code setTitleText} in its own {@code HEAD}
 * inject, so this one has to run first: {@code priority = 500} puts it ahead of the default 1000
 * that Wynntils and most mods use ({@code vetsmod_mixins.md} &sect;"Injection priorities"). It
 * never cancels, so running first costs the others nothing.</p>
 *
 * <p>Vanilla enters {@code setTitleText} twice per packet, on the network thread and then on the
 * render thread, so {@link QueueDetector#handleTitleText(String)} is called off the render thread
 * as well.</p>
 */
@Mixin(value = ClientPacketListener.class, priority = 500)
public class QueueTitleMixin {

    @Inject(
            method =
                    "setTitleText(Lnet/minecraft/network/protocol/game/ClientboundSetTitleTextPacket;)V",
            at = @At("HEAD"))
    private void vetsmod$onSetTitleText(ClientboundSetTitleTextPacket packet, CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.QUEUE.run(() -> QueueDetector.handleTitleText(packet.text().getString()));
    }
}
