package org.wynnvets.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.queue.QueueStateManager;
import org.wynnvets.subsystem.Subsystem;

/**
 * Suppresses Brigadier's command-error visuals while the player is in the
 * Wynncraft world queue.  The queue server registers almost no commands, so
 * most typed commands (e.g. {@code /g}) trigger an "Unknown or incomplete
 * command" error line and red input highlighting.  Neither is useful — vetsmod
 * intercepts the relevant commands client-side anyway.
 */
@Mixin(CommandSuggestions.class)
public class CommandSuggestionsMixin {

    /**
     * Prevents the error text from rendering above the chat input, along
     * with the grey argument-usage hints {@code extractUsage} draws from the
     * same {@code commandUsage} list.
     */
    @Inject(
            method = "extractUsage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void vetsmod$suppressQueueUsageErrors(
            GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (ServerConnectionListener.enabledOnWynncraft()
                && Subsystem.QUEUE.call(() -> QueueStateManager.isInQueue(), false)) {
            ci.cancel();
        }
    }

    /**
     * Prevents Brigadier from applying red {@code UNPARSED_STYLE} formatting
     * to the command text in the input box.  Returning {@code null} makes
     * {@link net.minecraft.client.gui.components.EditBox}'s {@code applyFormat}
     * skip this formatter and try the next one; this is the last in the chain,
     * so the text falls back to unstyled (white).
     */
    @Inject(
            method = "formatChat(Ljava/lang/String;I)Lnet/minecraft/util/FormattedCharSequence;",
            at = @At("HEAD"),
            cancellable = true)
    private void vetsmod$suppressQueueInputFormatting(
            String string, int i, CallbackInfoReturnable<FormattedCharSequence> cir) {
        if (ServerConnectionListener.enabledOnWynncraft()
                && Subsystem.QUEUE.call(() -> QueueStateManager.isInQueue(), false)) {
            cir.setReturnValue(null);
        }
    }
}
