package org.wynnvets.mixin.client.accessors;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads the protected {@code CommandBox#dispatcher}: the client's copy of the server's command
 * tree, which the chat box completes and highlights from. In 26.4 that copy lives in the packet
 * listener's {@code SuggestionBox} ({@code ClientCommonPacketListenerImpl#commandSuggestions()}),
 * and nothing public returns its dispatcher any more ({@code ClientPacketListener#getCommands()},
 * which {@link org.wynnvets.commands.CommandCompletionSync CommandCompletionSync} read on 1.21.11,
 * is gone). Fabric has an accessor for the same field, but in its internal mixin package, which is
 * not API.
 */
@Mixin(CommandBox.class)
public interface CommandBoxAccessor {

    @Accessor("dispatcher")
    CommandDispatcher<?> vetsmod$getDispatcher();
}
