package org.wynnvets.mixin.client.chat;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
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

/**
 * Intercepts incoming chat messages via {@link ChatComponent#addServerSystemMessage(Component)}
 * and {@link ChatComponent#addClientSystemMessage(Component)}.
 *
 * <p>These are the two system-message entry points. Vanilla reaches them from
 * {@code ChatListener.handleSystemMessage} (the server's lines, and the client's own);
 * every player-chat packet, signed or not, and disguised chat go to
 * {@code addPlayerMessage} instead.
 * That is not a guarantee that player chat never arrives here —
 * {@code @Mixin} targets the
 * class, so every {@code ChatComponent} instance carries this hook, and
 * Wynntils' Chat Tabs feature (enabled in its default config profile)
 * replaces {@code minecraft.gui.hud.chat} with a {@code WrappingChatComponent}
 * that hands each message, player chat included, to its
 * chat-tab service, which re-adds it to the receiving tabs' own
 * {@code ChatComponent}s through {@code addClientSystemMessage}. The hook
 * therefore runs once, on the HUD component ({@code minecraft.gui.hud.chat}), and
 * {@link ChatHookGate} skips those per-tab re-adds. A system
 * message Wynntils cancels in its {@code handleSystemMessage} wrapper never
 * reaches it at all.</p>
 *
 * <p>This is the primary chat pipeline hook. It performs, in order:
 * <b>streamer-mode observation</b> ({@code StreamerModeChatDetector.observe},
 * which runs first, before any logging and before the internal-dispatch
 * check), logging to file, mod-initiated guild-check suppression, guild state
 * detection, staff-rank-check suppression, {@code /v} outbound feedback
 * suppression, {@code /find} response suppression, the internal-dispatch early
 * return, and then the six-rewriter chain: encourage-update, staff alerts,
 * staff channel, rank remaps and supporter gradients, emotes, spoilers. Messages
 * generated internally by the mod are passed through unmodified.</p>
 *
 * <p>{@code vetsmod_chat_pipeline.md} §"ChatLogMixin — the system-message
 * hooks" is the owning statement and enumerates the steps
 * individually.</p>
 */
@Mixin(ChatComponent.class)
public class ChatLogMixin {
    // 26.4: these two replace 1.21.11's single-argument addMessage(Component). Disguised chat,
    // which that overload also took, now goes to addPlayerMessage and is not hooked; Wynncraft
    // sends its chat as system messages.
    @Inject(
            method = {
                "addServerSystemMessage(Lnet/minecraft/network/chat/Component;)V",
                "addClientSystemMessage(Lnet/minecraft/network/chat/Component;)V"
            },
            at = @At("HEAD"),
            cancellable = true,
            require = 2)
    private void onChatMessage(Component message, CallbackInfo ci) {
        if (!ServerConnectionListener.onWynncraft() || !ChatHookGate.shouldRun(this, message)) {
            return;
        }

        String messageString = message.getString();

        // Skip logging for mod-injected messages (bridge display, rewritten chat, etc.).
        // ChatLogger writes only the local debug file; the guards that keep displayed
        // bridge messages from being re-sent to the API are in WynntilsEventListener.
        boolean isInternalDispatch = LocalChatDispatch.isInternalDispatch();

        // What the server said, or null for a line a player could have written. The streamer,
        // /gu stats, /gu rank and /msg offline checks read only this, so no player can answer them.
        String serverText = isInternalDispatch ? null : ChatChannels.serverText(message);

        // /stream-mode chat-line detector — belt-and-braces backup for
        // Wynntils' Models.StreamerMode signal (boss-bar.md §3 Option B
        // mitigation 1). Auto-flips an active anni mode to silent on
        // detected stream-on.
        StreamerModeChatDetector.observe(serverText);

        if (!isInternalDispatch) {
            // Only log externally-sourced chat messages to the debug file
            ChatLogger.logMessage(messageString);
        }

        // Process guild check messages first — may suppress /gu stats output
        if (serverText != null && GuildStateManager.processGuildCheckMessage(serverText)) {
            VetsLogger.debug("Suppressing mod-initiated guild check message");
            ci.cancel();
            return;
        }

        // Check if this is a staff rank-check response BEFORE processing
        boolean isStaffRankCheck =
                GuildStateManager.isProcessingModStaffRankCheck()
                        && isStaffRankCheckMessage(serverText);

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

        // Draw the emotes of the remaining VETS guild chat lines, while /wv extras emotes
        // applies; their spoilers are decoded with the body, as ServerGuildChatRewriter does.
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
    private boolean isStaffRankCheckMessage(String message) {
        return GuildStateManager.isStaffRankReply(message);
    }
}
