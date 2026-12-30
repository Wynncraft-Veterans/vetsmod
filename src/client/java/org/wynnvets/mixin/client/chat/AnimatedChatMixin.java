package org.wynnvets.mixin.client.chat;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.rendering.colors.AnimatedGradientSequence;
import org.wynnvets.subsystem.Subsystem;

/**
 * Wraps each chat line in an {@link AnimatedGradientSequence} as it enters the display queue.
 * The wrapper animates the characters that carry one of its marker colours and passes the rest
 * through unchanged, so every line gets one.
 *
 * <p>New {@code GuiMessage.Line} entries go in at the front of {@code trimmedMessages}, so the
 * line that was first before the insertion marks where the new ones end.</p>
 */
@Mixin(ChatComponent.class)
public class AnimatedChatMixin {

    @Shadow private List<GuiMessage.Line> trimmedMessages;

    /** First pre-existing line before current insertion, used as insertion boundary. */
    @Unique private GuiMessage.Line vetsmod$prevFirstLine = null;

    @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"))
    private void vetsmod$beforeAddLines(GuiMessage message, CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.CHAT.run(
                () ->
                        vetsmod$prevFirstLine =
                                trimmedMessages.isEmpty() ? null : trimmedMessages.get(0));
    }

    @Inject(method = "addMessageToDisplayQueue", at = @At("RETURN"))
    private void vetsmod$afterAddLines(GuiMessage message, CallbackInfo ci) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.CHAT.run(() -> vetsmod$animateAddedLines());
    }

    @Unique
    private void vetsmod$animateAddedLines() {
        int added = 0;
        if (vetsmod$prevFirstLine == null) {
            added = trimmedMessages.size();
        } else {
            while (added < trimmedMessages.size()
                    && trimmedMessages.get(added) != vetsmod$prevFirstLine) {
                added++;
            }
        }

        for (int i = 0; i < added; i++) {
            GuiMessage.Line old = trimmedMessages.get(i);
            FormattedCharSequence animated =
                    new AnimatedGradientSequence(
                            old.content(),
                            AnimatedGradientSequence.effectiveDefaultStart(),
                            AnimatedGradientSequence.effectiveDefaultEnd(),
                            AnimatedGradientSequence.DEFAULT_CYCLE_TIME_MS);
            trimmedMessages.set(i, new GuiMessage.Line(old.parent(), animated, old.endOfEntry()));
        }

        vetsmod$prevFirstLine = null;
    }
}
