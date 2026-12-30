package org.wynnvets.mixin.client.chat;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.emote.EmoteFormatter;
import org.wynnvets.chat.emote.EmoteResolver;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.util.BetaCompat;

/**
 * Resolves the pending {@code :name:} segments of vets chat's emotes as each line is added
 * to a chat component ({@link EmoteResolver}).
 *
 * <p>The hook is the {@code GuiMessage} the private
 * {@code addMessage(Component, MessageSignature, GuiMessageSource, GuiMessageTag)} builds, as it
 * is stored: the record is built again around the resolved line. That is after any
 * {@code @ModifyArg} on its constructor, wynnmod's emoji included, so wynnmod's emoji win by the
 * order of the code. Every later read of the stored line uses the resolved one: the message list,
 * a refresh or rescale, and the log. The narrator is handed the line itself, so it reads a token's
 * text. The mixin targets the class, so it runs on vanilla's component and on each of Wynntils'
 * Chat Tabs components.</p>
 *
 * <p>Until a pending segment has been built ({@link EmoteFormatter#emittedAny()}) no line can hold
 * one, so while {@code showEmotes} is off, and until vets chat first holds a {@code :name:}
 * emote, each line costs one read.</p>
 */
@Mixin(ChatComponent.class)
public class EmoteResolveMixin {

    @ModifyVariable(
            method =
                    "addMessage(Lnet/minecraft/network/chat/Component;"
                            + "Lnet/minecraft/network/chat/MessageSignature;"
                            + "Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;"
                            + "Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("STORE"))
    private GuiMessage vetsmod$resolveEmotes(GuiMessage message) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return message;
        return Subsystem.CHAT.call(() -> vetsmod$resolved(message), message);
    }

    @Unique
    private static GuiMessage vetsmod$resolved(GuiMessage message) {
        // BEGIN PATCH(wynntils-beta-watch-4327): TODO: remove once Wynntils' #4327 has landed
        // and been handled, or was closed.
        if (LocalChatDispatch.isInternalDispatch()) {
            BetaCompat.checkOwnLine(message.content().getString());
        }
        // END PATCH(wynntils-beta-watch-4327)
        if (!EmoteFormatter.emittedAny()) return message;
        Component resolved = EmoteResolver.resolve(message.content());
        if (resolved == message.content()) return message;
        return new GuiMessage(
                message.addedTime(),
                resolved,
                message.signature(),
                message.source(),
                message.tag());
    }
}
