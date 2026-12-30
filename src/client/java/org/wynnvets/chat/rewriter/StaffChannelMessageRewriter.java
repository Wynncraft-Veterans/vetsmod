package org.wynnvets.chat.rewriter;

import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.NickResolver;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.mwe.anni.mode.StreamerModeChatDetector;

/**
 * Shows an incoming {@code /v} line, a private message that starts with the 🔐 marker
 * {@link org.wynnvets.chat.dispatcher.MessageFanoutDispatcher MessageFanoutDispatcher} sends, in
 * the red staff-channel styling.
 *
 * <p>Only a sender {@link StaffRanksPoller#confirmedRankFor} knows as staff gets it. Anyone else's
 * line stays the private message it is, which includes a staff member who has just come online,
 * until a push or the next poll tells {@link StaffRanksPoller}. The player's own line is hidden,
 * since {@code /v} has already echoed it. In {@code /stream} mode every marked line is dropped,
 * whoever sent it.</p>
 *
 * <p>The sender's real name comes from what Wynncraft attaches to the name: the click that
 * suggests {@code /msg <name>}, then the real-name hover. The visible name is the last
 * resort.</p>
 */
public final class StaffChannelMessageRewriter {

    private static final String LOCK_PREFIX = "🔐";
    private static final String PRIVATE_SEPARATOR_GLYPH = "\uE003";
    private static final Pattern USERNAME_AT_END = Pattern.compile("([A-Za-z0-9_]{1,16})\\s*$");
    private static final Pattern MSG_COMMAND_PATTERN =
            Pattern.compile("/msg\\s+([A-Za-z0-9_]{1,16})", Pattern.CASE_INSENSITIVE);

    private StaffChannelMessageRewriter() {}

    /**
     * Shows or hides a marked private message.
     *
     * @param component     the original chat component
     * @param messageString its plain text
     * @return {@code true} if the original must be cancelled
     */
    public static boolean tryRewrite(Component component, String messageString) {
        if (messageString == null || messageString.isEmpty()) {
            return false;
        }

        if (messageString.indexOf(PRIVATE_SEPARATOR_GLYPH) < 0) {
            return false;
        }

        int colonIndex = messageString.indexOf(':');
        if (colonIndex <= 0) {
            return false;
        }

        String content = messageString.substring(colonIndex + 1).trim();
        if (!content.startsWith(LOCK_PREFIX)) {
            return false;
        }

        if (StreamerModeChatDetector.isInStream()) {
            return true;
        }

        String message = content.substring(LOCK_PREFIX.length()).stripLeading();
        String sender = extractSenderFromComponent(component);
        if (sender == null || sender.isEmpty()) {
            sender = extractSender(messageString, colonIndex);
        }
        if (sender == null || sender.isEmpty()) {
            return false;
        }

        if (isSelfSender(sender)) {
            return true;
        }

        Optional<String> knownRank = StaffRanksPoller.confirmedRankFor(sender);
        if (knownRank.isEmpty()) {
            return false;
        }

        ChatUtils.sendStaffChannelMessage(sender, message, knownRank.get());
        return true;
    }

    private static String extractSender(String messageString, int colonIndex) {
        int separatorIndex = messageString.lastIndexOf(PRIVATE_SEPARATOR_GLYPH, colonIndex);
        if (separatorIndex <= 0) {
            return null;
        }

        String left = messageString.substring(0, separatorIndex).trim();

        Matcher matcher = USERNAME_AT_END.matcher(left);
        if (!matcher.find()) {
            return null;
        }

        return matcher.group(1);
    }

    /** The sender's real name from the parts before the separator, or {@code null}. */
    private static String extractSenderFromComponent(Component component) {
        if (component == null) {
            return null;
        }

        List<NickResolver.FlatPart> parts = new ArrayList<>();
        NickResolver.flattenComponent(component, component.getStyle(), parts);

        for (NickResolver.FlatPart part : parts) {
            if (part.text().contains(PRIVATE_SEPARATOR_GLYPH)) {
                break;
            }

            Style style = part.style();

            String fromClick = extractUsernameFromClick(style.getClickEvent());
            if (fromClick != null) {
                return fromClick;
            }

            String fromHover = NickResolver.realUsernameFromHover(style.getHoverEvent());
            if (fromHover != null) {
                return fromHover;
            }
        }

        return null;
    }

    private static String extractUsernameFromClick(ClickEvent click) {
        if (click instanceof ClickEvent.SuggestCommand sc) {
            Matcher matcher = MSG_COMMAND_PATTERN.matcher(sc.command());
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    private static boolean isSelfSender(String sender) {
        if (sender == null || sender.isEmpty()) {
            return false;
        }

        String normalizedSender = sender.trim();
        if (normalizedSender.isEmpty()) {
            return false;
        }

        LocalPlayer player = McUtils.player();

        if (matchesIdentityVariant(normalizedSender, GuildStateManager.playerName())) {
            return true;
        }

        if (player == null) {
            return false;
        }

        if (matchesIdentityVariant(normalizedSender, player.getGameProfile().name())) {
            return true;
        }

        return matchesIdentityVariant(normalizedSender, player.getName().getString());
    }

    private static boolean matchesIdentityVariant(String sender, String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return false;
        }

        String[] variants = candidate.split("/");
        for (String variant : variants) {
            String normalizedVariant = variant.trim();
            if (!normalizedVariant.isEmpty() && sender.equalsIgnoreCase(normalizedVariant)) {
                return true;
            }
        }

        return false;
    }
}
