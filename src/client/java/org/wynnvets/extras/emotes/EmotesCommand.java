package org.wynnvets.extras.emotes;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;

/**
 * Builds {@code /wv extras emotes}: typed bare it says whether emotes are on, and {@code on} and
 * {@code off} turn them on and off ({@link ExtrasEmotes}). See {@code vetsmod_emotes.md}.
 */
public final class EmotesCommand {

    private EmotesCommand() {}

    /**
     * Builds the {@code emotes} literal, with {@code on} and {@code off}. Every node runs when
     * typed bare, so none of them goes to the server.
     */
    public static LiteralArgumentBuilder<FabricClientCommandSource> buildCommandTree() {
        return ClientCommands.literal("emotes")
                .executes(ctx -> answer(ExtrasEmotes.isOn()))
                .then(ClientCommands.literal("on").executes(ctx -> set(true)))
                .then(ClientCommands.literal("off").executes(ctx -> set(false)));
    }

    private static int set(boolean on) {
        ExtrasEmotes.setOn(on);
        return answer(on);
    }

    private static int answer(boolean on) {
        ChatUtils.sendLocalMessageNewBlock(line(on));
        return 1;
    }

    /**
     * The line the command answers with, green either way. It names no emoji by its shortcode,
     * since the answer is not vets chat and would show the name as typed.
     *
     * @param on whether emotes are on
     * @return the line
     */
    // Package-private for unit tests. See EmotesCommandTest.
    static Component line(boolean on) {
        return Component.literal(
                        on
                                ? "Emotes are on: emoji, and emoji names between colons, draw as"
                                        + " Noto Emoji in vets chat."
                                : "Emotes are off: vets chat shows emoji as the server sends"
                                        + " them.")
                .withStyle(ChatFormatting.GREEN);
    }
}
