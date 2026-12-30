package org.wynnvets.mixin.client.chat;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.chat.ChatChannels;
import org.wynnvets.chat.ChatHookGate;
import org.wynnvets.chat.ChatLogger;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.dispatcher.DispatchCoordinator;
import org.wynnvets.chat.rewriter.EncourageUpdateRewriter;
import org.wynnvets.chat.rewriter.GuildEmoteRewriter;
import org.wynnvets.chat.rewriter.ServerGuildChatRewriter;
import org.wynnvets.chat.rewriter.SpoilerRewriter;
import org.wynnvets.chat.rewriter.StaffChannelMessageRewriter;
import org.wynnvets.chat.rewriter.StaffGuildAlertRewriter;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.mode.StreamerModeChatDetector;
import org.wynnvets.subsystem.Subsystem;

/**
 * The chat pipeline's hook on incoming lines, on the two entry points for system messages:
 * {@link ChatComponent#addServerSystemMessage(Component)} and
 * {@link ChatComponent#addClientSystemMessage(Component)}. Wynncraft sends its chat as system
 * messages. Player-chat packets and disguised chat go to {@code addPlayerMessage}, which is not
 * hooked.
 *
 * <p>Every {@link ChatComponent} carries the hook, and Wynntils' Chat Tabs add each line again to
 * the tabs' own components; {@link ChatHookGate} lets only the HUD component's pass run. A line
 * Wynntils cancels in its {@code handleSystemMessage} wrapper never gets here.</p>
 *
 * <p>{@code vetsmod_chat_pipeline.md} §2 lists the steps, whose order matters. A line the mod
 * displays itself ({@link LocalChatDispatch#isInternalDispatch()}) is never rewritten.</p>
 */
@Mixin(ChatComponent.class)
public class ChatLogMixin {
    @Inject(
            method = {
                "addServerSystemMessage(Lnet/minecraft/network/chat/Component;)V",
                "addClientSystemMessage(Lnet/minecraft/network/chat/Component;)V"
            },
            at = @At("HEAD"),
            cancellable = true,
            require = 2)
    private void onChatMessage(Component message, CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        // Even with CHAT off: vetsmod still sends /gu stats, /gu rank, /find and the rest of a /v,
        // and waits for the replies. A failure leaves the line as the server sent it.
        Subsystem.CHAT.cleanUp(() -> vetsmod$handleLine(message, ci));
    }

    @Unique
    private void vetsmod$handleLine(Component message, CallbackInfo ci) {
        if (!ChatHookGate.shouldRun(this, message)) return;

        String messageString = message.getString();

        // Skip logging for mod-injected messages (bridge display, rewritten chat, etc.).
        // ChatLogger writes only the local debug file; the guards that keep displayed
        // bridge messages from being re-sent to the API are in WynntilsEventListener.
        boolean isInternalDispatch = LocalChatDispatch.isInternalDispatch();

        // What the server said, or null for a line a player could have written. The streamer,
        // /gu stats, /gu rank and /msg offline checks read only this, so no player can answer them.
        // Null too if that cannot be told: a check that waits for a reply then runs out of time.
        String serverText =
                isInternalDispatch
                        ? null
                        : Subsystem.CHAT.attempt(() -> ChatChannels.serverText(message), null);

        StreamerModeChatDetector.observe(serverText);

        if (!isInternalDispatch) {
            // Only log externally-sourced chat messages to the debug file
            ChatLogger.logMessage(messageString);
        }

        // Process guild check messages first — may suppress /gu stats output
        if (GuildStateManager.processGuildCheckMessage(serverText)) {
            VetsLogger.debug("Suppressing mod-initiated guild check message");
            ci.cancel();
            return;
        }

        // Check if this is a staff rank-check response BEFORE processing
        boolean isStaffRankCheck =
                GuildStateManager.isProcessingModStaffRankCheck()
                        && vetsmod$isStaffRankCheckMessage(serverText);

        // Process the message for staff rank detection
        GuildStateManager.processMessage(serverText);

        // Hide staff rank check output if it was initiated by the mod (not the user)
        if (isStaffRankCheck) {
            VetsLogger.debug("Suppressing mod-initiated staff rank check message");
            ci.cancel();
            return;
        }

        // Suppress server feedback for /msg fanout generated by /v.
        if (DispatchCoordinator.shouldSuppressFeedback(messageString, serverText)) {
            VetsLogger.debug("Suppressed /v outbound feedback line");
            ci.cancel();
            return;
        }

        // Suppress server responses to /find commands generated by /wv list world.
        if (DispatchCoordinator.shouldSuppressFindResponse(messageString)) {
            VetsLogger.debug("Suppressed /find response line");
            ci.cancel();
            return;
        }

        // Avoid recursively rewriting mod-injected chat messages.
        if (isInternalDispatch) {
            return;
        }

        Subsystem.CHAT.run(() -> vetsmod$rewrite(message, messageString, ci));
    }

    /** Replaces a line with vetsmod's own form of it, if it has one. */
    @Unique
    private static void vetsmod$rewrite(Component message, String messageString, CallbackInfo ci) {
        // Rewrite encourage-update messages (⚠⚠⚠ ... ⚠⚠⚠) into version status output.
        if (EncourageUpdateRewriter.tryRewrite(message, messageString)) {
            ci.cancel();
            return;
        }

        // Rewrite/suppress staff guild alerts (‼ prefixed) into shout-style local output.
        if (StaffGuildAlertRewriter.tryRewrite(message, messageString)) {
            ci.cancel();
            return;
        }

        // Rewrite lock-prefixed direct messages into /v-style staff chat output.
        if (StaffChannelMessageRewriter.tryRewrite(message, messageString)) {
            ci.cancel();
            return;
        }

        // Rewrite VETS guild chat lines whose sender's rank pill needs a display remap,
        // or whose sender is a supporter and this client shows glints (gradient pill).
        // Re-entry is blocked by LocalChatDispatch's internal dispatch guard above.
        if (ServerGuildChatRewriter.tryRewrite(message, messageString)) {
            ci.cancel();
            return;
        }

        // Draw the emotes of the remaining VETS guild chat lines, while EmoteGate.applies();
        // their spoilers are decoded with the body, as ServerGuildChatRewriter does.
        if (GuildEmoteRewriter.tryRewrite(message, messageString)) {
            ci.cancel();
            return;
        }

        // Rewrite remaining messages carrying PUA-encoded spoiler blocks (the encoded
        // form of ||spoiler|| markers). Lines ServerGuildChatRewriter consumed above
        // (rank remaps, and supporters while glints are shown) and lines
        // GuildEmoteRewriter drew emotes in never reach this point.
        if (SpoilerRewriter.tryRewrite(message, messageString)) {
            ci.cancel();
            return;
        }

        // The line stays on screen: count it toward the Prepend badge dedup.
        LocalChatDispatch.countServerLine(message);
    }

    /**
     * Checks if a message is part of the /gu rank staff-check output.
     */
    @Unique
    private boolean vetsmod$isStaffRankCheckMessage(String message) {
        return GuildStateManager.isStaffRankReply(message);
    }
}
