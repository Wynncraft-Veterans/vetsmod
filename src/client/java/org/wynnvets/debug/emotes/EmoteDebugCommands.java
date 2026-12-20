package org.wynnvets.debug.emotes;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.emote.EmojiTable;
import org.wynnvets.chat.emote.EmoteFormatter;
import org.wynnvets.extras.emotes.ExtrasEmotes;

/**
 * {@code /wv debug trigger emotesDump}: the emotes' state, for whoever edits {@code emotes.tsv}.
 * It prints whether {@code /wv extras emotes} is on and whether its gate passes now, how many
 * rows each table loaded, by how they draw, and every vetscord emote with its glyph, names and
 * codepoint. It reads only the loaded table ({@link EmojiTable#get()}, which never throws), so
 * it has nothing to fail on while the egg is off.
 */
public final class EmoteDebugCommands {

    private EmoteDebugCommands() {}

    /**
     * Prints the dump to chat.
     *
     * @return {@code 1}
     */
    public static int dump() {
        int singles = 0;
        int sequences = 0;
        int none = 0;
        int custom = 0;
        MutableComponent emotes = Component.empty();
        for (EmojiTable.Row row : EmojiTable.get().rows()) {
            if (row.custom()) {
                custom++;
                emotes.append(line(ChatFormatting.GRAY, "\n"));
                emotes.append(EmoteFormatter.glyph(row));
                emotes.append(line(ChatFormatting.GRAY, " :" + row.name() + ":"));
                if (row.names().size() > 1) {
                    emotes.append(
                            line(
                                    ChatFormatting.DARK_GRAY,
                                    " also "
                                            + String.join(
                                                    " ",
                                                    row.names().subList(1, row.names().size()))));
                }
                emotes.append(
                        line(
                                ChatFormatting.DARK_GRAY,
                                String.format(
                                        Locale.ROOT, " U+%04X", row.render().codePointAt(0))));
            } else if (!row.drawable()) {
                none++;
            } else if (row.single()) {
                singles++;
            } else {
                sequences++;
            }
        }

        MutableComponent msg = Component.empty();
        msg.append(line(ChatFormatting.GOLD, "Emotes: "));
        msg.append(
                ExtrasEmotes.isOn()
                        ? line(ChatFormatting.GREEN, "on")
                        : line(ChatFormatting.GRAY, "off"));
        msg.append(line(ChatFormatting.GRAY, "\nDrawn in vets chat now: "));
        msg.append(
                ExtrasEmotes.applies()
                        ? line(ChatFormatting.GREEN, "yes")
                        : line(ChatFormatting.GRAY, "no"));
        msg.append(
                line(
                        ChatFormatting.GRAY,
                        "\nemoji.tsv: "
                                + singles
                                + " single, "
                                + sequences
                                + " sequence, "
                                + none
                                + " none"));
        msg.append(line(ChatFormatting.GRAY, "\nemotes.tsv: " + custom + " vetscord emotes"));
        if (custom == 0) {
            msg.append(line(ChatFormatting.DARK_GRAY, "\nNo custom emotes."));
        } else {
            msg.append(emotes);
        }
        ChatUtils.sendLocalMessageNewBlock(msg);
        return 1;
    }

    private static MutableComponent line(ChatFormatting colour, String text) {
        return Component.literal(text).withStyle(colour);
    }
}
