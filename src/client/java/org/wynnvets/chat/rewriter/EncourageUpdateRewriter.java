package org.wynnvets.chat.rewriter;

import com.wynntils.utils.mc.ComponentUtils;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.Vetsmod;
import org.wynnvets.chat.ChatChannels;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.GuildChatLine;
import org.wynnvets.chat.PillCodec;
import org.wynnvets.chat.RankDisplayMap;
import org.wynnvets.fetcher.polling.StaffRanksPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;

/**
 * Rewrites incoming guild chat "encourage update" messages from staff.
 *
 * <p>When a staff member sends {@code /encourage <version>}, it appears in guild
 * chat as {@code ⚠⚠⚠ If you had vetsmod, you would see a rainbow! For more info, use ~vetsmod in
 * #bot-commands on vetscord. (v<version>) ⚠⚠⚠}. Staff on older builds still send the earlier
 * {@code ⚠⚠⚠ If you are using vetsmod, it's outdated (current version <version>) ⚠⚠⚠}, which is
 * matched too. This rewriter intercepts either message and, for vetsmod users, replaces it with
 * a version-comparison result:</p>
 *
 * <ul>
 *   <li><b>Outdated</b> (local &lt; announced): Wynntils defective-style obfuscated red text</li>
 *   <li><b>Up to date</b> (local &ge; announced): Wynntils perfect-style rainbow text</li>
 * </ul>
 */
public final class EncourageUpdateRewriter {

    private static final Pattern ENCOURAGE_PATTERN =
            Pattern.compile(
                    "⚠⚠⚠ If you had vetsmod, you would see a rainbow! For more info, use ~vetsmod in"
                            + " #bot-commands on vetscord\\. \\(v([0-9]+(?:\\.[0-9]+)*)\\) ⚠⚠⚠");

    /** The wording sent by staff on builds from before {@link #ENCOURAGE_PATTERN}'s. */
    private static final Pattern LEGACY_ENCOURAGE_PATTERN =
            Pattern.compile(
                    "⚠⚠⚠ If you are using vetsmod, it's outdated \\(current version ([0-9]+(?:\\.[0-9]+)*)\\) ⚠⚠⚠");

    private EncourageUpdateRewriter() {}

    /**
     * Attempts to rewrite an encourage-update guild chat message.
     *
     * @param message       the original chat component (used to resolve nicknames via hover text)
     * @param messageString the raw chat line
     * @return {@code true} if the message was rewritten (caller should cancel)
     */
    public static boolean tryRewrite(Component message, String messageString) {
        GuildChatLine.Parsed parsed = ChatChannels.guildLine(message, messageString);
        return parsed != null && rewrite(parsed.username(), parsed.message(), false);
    }

    /**
     * Attempts to display an outbound WebSocket guild or queue message as an encourage-update
     * result, for a viewer the line does not also reach through Wynncraft's own guild channel.
     * {@link org.wynnvets.chat.OutboundDisplayHandler OutboundDisplayHandler} calls it for the
     * frames {@link StaffGuildAlertRewriter#tryRewriteOutbound} gets, and the result takes the
     * honourary styling when this client is honourary-unlocked, as its relayed chat does.
     *
     * @param username the sender's username from the frame: the real name, unless the client that
     *                 relayed the line could read only a nickname
     * @param message  the message body
     * @return {@code true} if the result was displayed in the message's place
     */
    public static boolean tryRewriteOutbound(String username, String message) {
        return rewrite(username, message, GuildStateManager.isHonouraryUnlocked());
    }

    private static boolean rewrite(String username, String message, boolean honourary) {
        Optional<String> senderRank = confirmedRank(username);
        if (senderRank.isEmpty()) {
            return false;
        }

        String announcedVersion = announcedVersion(message);
        if (announcedVersion == null) {
            return false;
        }
        String localVersion = getLocalModVersion();

        VetsLogger.debug(
                "Encourage update: announced={}, local={}", announcedVersion, localVersion);

        MutableComponent body;
        if (isVersionLessThan(localVersion, announcedVersion)) {
            body = ComponentUtils.makeObfuscated("Your vetsmod is outdated", 0.08f, 0.04f);
        } else {
            body = ComponentUtils.makeRainbowStyle("You have up to date vetsmod", true);
        }

        String pillLabel = RankDisplayMap.displayFor(senderRank.get());
        if (honourary) {
            ChatUtils.sendHonouraryChatMessageWithBody(pillLabel, username, body);
        } else {
            ChatUtils.sendGuildChatMessageWithBody(pillLabel, username, body);
        }
        return true;
    }

    /**
     * The version an encourage-update message announces, in either wording, or {@code null} when
     * {@code message} is not exactly one of them.
     */
    // Package-private for unit tests. See EncourageUpdateRewriterTest.
    static String announcedVersion(String message) {
        String cleanedMessage = stripWrapArtifacts(message);
        Matcher matcher = ENCOURAGE_PATTERN.matcher(cleanedMessage);
        if (!matcher.matches()) {
            matcher = LEGACY_ENCOURAGE_PATTERN.matcher(cleanedMessage);
            if (!matcher.matches()) {
                return null;
            }
        }
        return matcher.group(1);
    }

    /**
     * Compares two semantic version strings (e.g. "0.8.15" vs "0.9.0").
     *
     * @return {@code true} if {@code local} is strictly less than {@code announced}
     */
    static boolean isVersionLessThan(String local, String announced) {
        int[] localParts = parseVersionParts(local);
        int[] announcedParts = parseVersionParts(announced);

        int length = Math.max(localParts.length, announcedParts.length);
        for (int i = 0; i < length; i++) {
            int l = i < localParts.length ? localParts[i] : 0;
            int a = i < announcedParts.length ? announcedParts[i] : 0;
            if (l < a) return true;
            if (l > a) return false;
        }
        return false;
    }

    private static int[] parseVersionParts(String version) {
        String[] segments = version.split("\\.");
        int[] parts = new int[segments.length];
        for (int i = 0; i < segments.length; i++) {
            try {
                parts[i] = Integer.parseInt(segments[i]);
            } catch (NumberFormatException e) {
                parts[i] = 0;
            }
        }
        return parts;
    }

    private static String getLocalModVersion() {
        return FabricLoader.getInstance()
                .getModContainer(Vetsmod.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("0.0.0");
    }

    /**
     * Strips server-injected wrap artifacts (newlines, continuation-prefix PUA
     * characters) from a message so that regex matching works on long messages
     * that Wynncraft splits across multiple visual lines.
     */
    private static String stripWrapArtifacts(String message) {
        return PillCodec.stripCustomGlyphs(message.replace("\n", ""))
                .replaceAll("\\s+", " ")
                .trim();
    }

    /**
     * The sender's raw rank from {@code StaffRanksPoller}'s confirmed roster: the whole name
     * first, then each {@code /}-separated part, or empty when none is staff. One lookup both
     * decides whether to rewrite and labels the pill, so a roster update between the two cannot
     * leave a confirmed sender without a rank.
     */
    private static Optional<String> confirmedRank(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String normalized = username.trim();
        Optional<String> rank = StaffRanksPoller.confirmedRankFor(normalized);
        if (rank.isPresent()) {
            return rank;
        }
        for (String variant : normalized.split("/")) {
            String candidate = variant.trim();
            if (!candidate.isEmpty()) {
                rank = StaffRanksPoller.confirmedRankFor(candidate);
                if (rank.isPresent()) {
                    return rank;
                }
            }
        }
        return Optional.empty();
    }
}
