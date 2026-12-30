package org.wynnvets.chat.rewriter;

import com.wynntils.utils.mc.ComponentUtils;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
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
 * Replaces a staff member's {@code /encourage} broadcast, a guild line telling players without
 * vetsmod to get it, with how this client's version compares to the one it announces: rainbow text
 * when up to date, red obfuscated text when outdated.
 *
 * <p>Only a sender {@code StaffRanksPoller} knows as staff counts.</p>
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
     * Rewrites a line from the game's guild channel.
     *
     * @param message       the original chat component, whose hover holds a nicked sender's name
     * @param messageString its plain text
     * @return {@code true} if it was rewritten, so the original must be cancelled
     */
    public static boolean tryRewrite(Component message, String messageString) {
        GuildChatLine.Parsed parsed = ChatChannels.guildLine(message, messageString);
        return parsed != null && rewrite(parsed.username(), parsed.message(), false);
    }

    /**
     * Rewrites a relayed {@code guild} or {@code queue} line, for a viewer who has no copy of it in
     * the game's own guild channel. An honourary-unlocked viewer gets the honourary styling.
     *
     * @param username the sender's name from the frame: a nickname when the client that relayed the
     *                 line could read no more
     * @param message  the message body
     * @return {@code true} if the result was shown in the line's place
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
            String text = "Your vetsmod is outdated";
            body =
                    styled(
                            () -> ComponentUtils.makeObfuscated(text, 0.08f, 0.04f),
                            text,
                            ChatFormatting.RED);
        } else {
            String text = "You have up to date vetsmod";
            body =
                    styled(
                            () -> ComponentUtils.makeRainbowStyle(text, true),
                            text,
                            ChatFormatting.GREEN);
        }

        String pillLabel = RankDisplayMap.displayFor(senderRank.get());
        if (honourary) {
            ChatUtils.sendHonouraryChatMessageWithBody(pillLabel, username, body);
        } else {
            ChatUtils.sendGuildChatMessageWithBody(pillLabel, username, body);
        }
        return true;
    }

    /** Wynntils' styling of {@code text}, or, if this Wynntils no longer has it, {@code colour}. */
    private static MutableComponent styled(
            Supplier<MutableComponent> wynntils, String text, ChatFormatting colour) {
        try {
            return wynntils.get();
        } catch (LinkageError e) {
            VetsLogger.debug("Wynntils' styling is gone; plain colours instead", e);
            return Component.literal(text).withStyle(colour);
        }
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

    /** Whether version {@code local} is below {@code announced}, comparing part by part. */
    private static boolean isVersionLessThan(String local, String announced) {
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
     * Undoes Wynncraft's line wrapping (newlines and continuation markers), so a long message
     * matches its pattern.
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
