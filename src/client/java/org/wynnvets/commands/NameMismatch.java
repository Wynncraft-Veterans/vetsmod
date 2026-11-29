package org.wynnvets.commands;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.util.PlayerNames;

/**
 * A guild command about to go to another name than the one the player typed. The server or a
 * lookup may answer with a newer name for the same player, as it does for an old name or a UUID,
 * or with somebody else's, and nobody here can tell which. So the player is asked.
 */
final class NameMismatch {

    private NameMismatch() {}

    /** Whether {@code found} is another name than {@code typed}, ignoring case. */
    static boolean differs(String typed, String found) {
        return !found.equalsIgnoreCase(typed);
    }

    /**
     * Says that {@code command} was not sent, with a button that fills the chat box with it. A
     * {@code found} that is no username gets no button.
     *
     * @param typed the name the player typed
     * @param found the name that came back
     * @param command the command for {@code found}, without its slash
     * @param outcome what did and did not happen, as a sentence
     */
    static void ask(String typed, String found, String command, String outcome) {
        MutableComponent line =
                Component.literal(
                                "You typed '"
                                        + typed
                                        + "', but the player found is '"
                                        + found
                                        + "'. "
                                        + outcome
                                        + " ")
                        .withStyle(ChatFormatting.YELLOW);
        if (PlayerNames.isUsername(found)) {
            line.append(
                    ChatUtils.clickSuggest(
                            "[/" + command + "]",
                            "/" + command,
                            "Click to fill the command, then press Enter to send it.",
                            ChatFormatting.GREEN));
        }
        ChatUtils.sendLocalMessage(line);
    }
}
