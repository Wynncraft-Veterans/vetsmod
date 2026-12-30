package org.wynnvets.mixin.client.chat;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.chat.dispatcher.GuildChatDispatcher;
import org.wynnvets.chat.dispatcher.InterceptGuard;

/**
 * Hands every command the player sends to {@link GuildChatDispatcher#intercept}, and stops the
 * ones it takes: guild chat ({@code /g}), honourary guild chat ({@code /wg}), staff chat
 * ({@code /v}), related staff commands, and a {@code /gu invite} or {@code /guild invite} it
 * gates. The dispatcher holds the full prefix list, and {@link InterceptGuard} stands in front of
 * it in case it fails.
 */
@Mixin(ClientPacketListener.class)
public class GuildChatCommandMixin {

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void onSendCommand(String command, CallbackInfo ci) {
        if (InterceptGuard.intercept(command)) {
            ci.cancel();
        }
    }
}
