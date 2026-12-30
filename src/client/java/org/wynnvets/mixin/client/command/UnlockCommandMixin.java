package org.wynnvets.mixin.client.command;

import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.VetsmodSwitch;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.subsystem.SubsystemNotice;

/**
 * Intercepts the {@code /unlock <key>} command, in any letter case, on the
 * client side so the key is consumed by vetsmod instead of being sent to the
 * Wynncraft server. Off Wynncraft, or anywhere once {@link Subsystem#CORE} is off, the command is
 * left to the server it was typed on, except that one carrying a vetsmod key is stopped, so the key
 * reaches no server either. While vetsmod is turned off ({@link VetsmodSwitch}) every server gets
 * it.
 *
 * <p>The key is a bearer token issued by dazebot's {@code /vetsmod} Discord command.
 * {@link org.wynnvets.guild.UnlockManager UnlockManager} stores it and sends it in an
 * {@code auth} frame, now and on every (re)connect of the inbound v1 WebSocket; the server's
 * verdict comes back later, through
 * {@link org.wynnvets.api.InboundAckRouter InboundAckRouter}.</p>
 */
@Mixin(ClientPacketListener.class)
public class UnlockCommandMixin {

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void onSendCommand(String command, CallbackInfo ci) {
        // Case-insensitive, like GuildChatDispatcher's prefixes: "/Unlock <key>"
        // must not send the key to the server either.
        if (!command.regionMatches(true, 0, "unlock", 0, 6)) {
            return;
        }
        // Match exactly "/unlock" or "/unlock <something>" — anything else is a
        // command that just happens to start with "unlock" (e.g. a hypothetical
        // "/unlocksomething") and we leave it for the server to handle.
        if (command.length() != "unlock".length() && command.charAt("unlock".length()) != ' ') {
            return;
        }

        String[] parts = command.split(" ", 2);
        if (!ServerConnectionListener.enabledOnWynncraft()) {
            // Turned on, failing the test means off Wynncraft, or that vetsmod has stopped. If the
            // shape cannot be read, anything counts as a key.
            if (VetsmodSwitch.isEnabled()
                    && parts.length == 2
                    && Subsystem.UNLOCK.call(
                            () -> GuildStateManager.isUnlockKeyShaped(parts[1].trim()), true)) {
                ci.cancel();
                SubsystemNotice.refuse(
                        Subsystem.CORE.isOn()
                                ? "Not sent: that looks like a vetsmod key. Join Wynncraft, then"
                                        + " run /unlock again."
                                : "Not sent: that looks like a vetsmod key, and vetsmod has"
                                        + " stopped. Run /unlock again once vetsmod is updated.");
            }
            return;
        }

        // In front of the guard, so that a failure below cannot let the key out.
        ci.cancel();
        if (!Subsystem.UNLOCK.attempt(() -> vetsmod$unlock(parts))) {
            SubsystemNotice.refuse(
                    "Not unlocked: something in vetsmod failed on that key. Update vetsmod.");
        }
    }

    @Unique
    private void vetsmod$unlock(String[] parts) {
        if (parts.length < 2 || parts[1].isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "Usage: /unlock <key>  (run ~vetsmod in #bot-commands "
                                            + "at wynnvets.org/discord to get a key)")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        vetsmod$handleUnlock(parts[1].trim());
    }

    /**
     * Process the unlock attempt. The local outcome (key shape, persistence)
     * is reported synchronously here; the server's verdict on the key arrives
     * asynchronously via {@link GuildStateManager#onAuthSuccess(String)} /
     * {@link GuildStateManager#onAuthFailure(String)} once the auth-frame ack
     * lands.
     */
    @Unique
    private void vetsmod$handleUnlock(String key) {
        GuildStateManager.UnlockAttemptResult result = GuildStateManager.tryUnlock(key);

        switch (result) {
            case STORED_VERIFYING ->
                    ChatUtils.sendLocalMessage(
                            Component.literal("Saved your key. Verifying with the server…")
                                    .withStyle(ChatFormatting.YELLOW));
            case MALFORMED ->
                    ChatUtils.sendLocalMessage(
                            Component.literal(
                                            "That doesn't look like a vetsmod key. "
                                                    + "Run ~vetsmod in #bot-commands at https://wynnvets.org/discord "
                                                    + "to get one.")
                                    .withStyle(ChatFormatting.RED));
            case MISSING_KEY ->
                    ChatUtils.sendLocalMessage(
                            Component.literal("Usage: /unlock <key>")
                                    .withStyle(ChatFormatting.RED));
        }
    }
}
