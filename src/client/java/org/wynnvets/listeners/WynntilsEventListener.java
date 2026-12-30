package org.wynnvets.listeners;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.StyledTextPart;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.handlers.chat.type.RecipientType;
import com.wynntils.models.guild.event.GuildEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.StyledTextUtils;
import com.wynntils.utils.type.Pair;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.HoverEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.wynnvets.api.V1ApiManager;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.PillCodec;
import org.wynnvets.chat.spoiler.SpoilerCodec;
import org.wynnvets.guild.GuildLifecycle;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.queue.QueueStateManager;
import org.wynnvets.retro.RetroModeManager;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.util.BetaCompat;

/**
 * Relays guild chat to the v1 inbound WebSocket, and registers vetsmod's listeners for Wynntils'
 * events that belong to no feature of their own.
 *
 * <p>{@link Worlds} and {@link GuildChanges} are listeners apart: the bus resolves every type that
 * a listener's methods name, private ones included, so one that Wynntils has removed would cost
 * them all. Vetsmod cannot work without world joins, and can without the rest.</p>
 */
public final class WynntilsEventListener {

    /**
     * Pattern to split a guild chat line into its sender (glyphs included) and message.
     * The plain-text form (after stripping formatting) looks like:
     *     &lt;rank-glyph&gt; Username: message text
     * The rank and badge glyphs are still in the plain text here, because
     * {@code StyledText.stripAlignment} removes only Wynncraft's positive/negative-space
     * characters. Group 1 therefore carries them: {@code onGuildChat} strips them from the name
     * with {@code PillCodec.stripCustomGlyphs}, and {@code resolveRank} reads the pill from the plain
     * text.
     */
    private static final Pattern GUILD_CHAT_PATTERN = Pattern.compile("^\\s*(.+?):\\s+(.+)$");

    /** Client-side dedup: stops a second relay when the same guild line reaches this listener
     *  twice within the TTL. */
    private static final long SENT_DEDUP_TTL_MS = TimeUnit.SECONDS.toMillis(5);

    private static final int MAX_SENT_FINGERPRINTS = 100;

    /** Max characters of message text used for dedup fingerprints. Two copies
     *  of a long line that differ only past this length (for example after
     *  soft-wrap handling) still collide. */
    private static final int DEDUP_FINGERPRINT_MAX_CHARS = 200;

    private static final Deque<SentFingerprint> recentSentFingerprints = new ArrayDeque<>();
    private static final Object sentDedupLock = new Object();

    /** Singleton instance registered with the Wynntils event bus. */
    private static final WynntilsEventListener INSTANCE = new WynntilsEventListener();

    private WynntilsEventListener() {}

    /**
     * Registers this listener and the others that need the Wynntils event bus, and marks Wynntils
     * ready ({@link GuildStateManager#setWynntilsReady() GuildStateManager.setWynntilsReady()}).
     *
     * <p>Each listener is its {@link Subsystem}'s, so that one Wynntils no longer has the types for
     * leaves the others. The retro listeners come last, in their own {@code try}: a failure there
     * stops retro for the session ({@link RetroModeManager#latch}) and nothing else, since with
     * some of its listeners missing it would draw half its screens.</p>
     *
     * <p>Call it once, from {@link org.wynnvets.VetsmodClient#onClientStarted()
     * VetsmodClient.onClientStarted()}, not from {@code onInitializeClient}: the event bus is
     * created by Wynntils' own init.</p>
     */
    public static void register() {
        Subsystem.CORE.start(() -> WynntilsMod.registerEventListener(new Worlds()));
        Subsystem.GUILD_CHANGES.start(() -> WynntilsMod.registerEventListener(new GuildChanges()));
        Subsystem.CHAT.start(() -> WynntilsMod.registerEventListener(INSTANCE));
        Subsystem.LEGACY_TOOLTIPS.start(() -> LegacyTooltipEventListener.register());
        Subsystem.LEGACY_HIGHLIGHT.start(() -> LegacyHighlightEventListener.register());
        Subsystem.CORE.start(() -> GuildStateManager.setWynntilsReady());
        try {
            RetroContainerTitleListener.register();
            RetroSlotListener.register();
            RetroSlotIconListener.register();
            RetroActionBarListener.register();
        } catch (RuntimeException | LinkageError e) {
            RetroModeManager.latch("its Wynntils listeners failed to register", e);
        }
        VetsLogger.debug("Registered Wynntils event listeners");
    }

    /** Everything vetsmod knows about the player starts here, so it uses as little of the event as
     *  it can: what it needs and Wynntils removes stops all of vetsmod. */
    public static final class Worlds {

        /**
         * Starts guild and staff rank resolution when the player enters a world
         * ({@link GuildLifecycle#onEnteredWorld()}).
         */
        @SubscribeEvent
        public void onWorldStateChanged(WorldStateEvent event) {
            if (!ServerConnectionListener.enabledOnWynncraft()) return;
            Subsystem.CORE.run(
                    () -> {
                        if (event.getNewState() != WorldState.WORLD) return;
                        VetsLogger.debug("WorldStateEvent: entered WORLD");
                        GuildLifecycle.onEnteredWorld();
                    });
        }
    }

    /** The player joining and leaving a guild. */
    public static final class GuildChanges {

        /**
         * Re-evaluates guild membership and the feature gates and, for a Returners join, re-sends
         * the auth frame ({@link GuildLifecycle#onGuildJoined()}).
         */
        @SubscribeEvent
        public void onGuildJoined(GuildEvent.Joined event) {
            if (!ServerConnectionListener.enabledOnWynncraft()) return;
            Subsystem.GUILD_CHANGES.run(
                    () -> {
                        VetsLogger.debug("GuildEvent.Joined: {}", event.getGuildName());
                        GuildLifecycle.onGuildJoined();
                    });
        }

        /**
         * Re-evaluates guild membership and the feature gates, one tick later because Wynntils
         * clears its guild name after posting this event, and retracts the presence registration
         * ({@link GuildLifecycle#onGuildLeft()}).
         */
        @SubscribeEvent
        public void onGuildLeft(GuildEvent.Left event) {
            if (!ServerConnectionListener.enabledOnWynncraft()) return;
            Subsystem.GUILD_CHANGES.run(
                    () -> {
                        VetsLogger.debug("GuildEvent.Left: {}", event.getGuildName());
                        GuildLifecycle.onGuildLeft();
                    });
        }
    }

    /**
     * Handles guild chat messages detected by Wynntils and relays them to the
     * v1 inbound WebSocket for bridge distribution.
     *
     * <p>Only fires for Returners members' in-game guild chat. Waitlist and honourary relay, and
     * a Returners member's {@code /g} while queued, go out from {@link
     * org.wynnvets.chat.dispatcher.GuildChatDispatcher GuildChatDispatcher} when the command is
     * sent (reached through {@link org.wynnvets.mixin.client.chat.GuildChatCommandMixin
     * GuildChatCommandMixin}), not from here.</p>
     */
    @SubscribeEvent
    public void onGuildChat(ChatMessageEvent.Match event) {
        if (!ServerConnectionListener.enabledOnWynncraft()) return;
        Subsystem.CHAT.run(() -> relay(event));
    }

    private static void relay(ChatMessageEvent.Match event) {
        if (event.getRecipientType() != RecipientType.GUILD) {
            return;
        }
        if (!GuildStateManager.isReturners()) {
            return;
        }

        // Skip messages dispatched locally by the mod (bridge display, rewritten
        // chat, etc.).  sendSystemMessage → ChatListener.handleSystemMessage
        // → Wynntils event pipeline, so this guard prevents the feedback loop
        // where bridge messages are re-sent to the server as guild messages.
        if (LocalChatDispatch.isInternalDispatch()) {
            VetsLogger.debug("onGuildChat: skipping internal dispatch");
            return;
        }

        // Server-native guild chat only arrives on a real game world, never in
        // a Wynncraft queue. Clear queue state immediately if still set.
        if (QueueStateManager.isInQueue()) {
            QueueStateManager.exit("guild_message");
        }

        StyledText styledMessage = event.getMessage();

        // The line as it arrives. After unwrap a hard break inside a URL and a typed space look
        // the same, and UrlWrapJoiner, below, needs to tell them apart. It is logged so that an
        // in-game check can compare it with what was sent, and only for lines with a URL, to keep
        // the log quiet.
        String rawPlain = styledMessage.getStringWithoutFormatting();
        if (rawPlain.contains("://")) {
            VetsLogger.debug(
                    "onGuildChat raw [{}] codepoints [{}]",
                    rawPlain.replace("\n", "\\n"),
                    toCodepoints(rawPlain));
        }
        // BEGIN PATCH(wynntils-beta-watch-4064): TODO: remove once Wynntils' #4064 has landed
        // and been handled, or was closed.
        BetaCompat.checkGuildLine(rawPlain);
        // END PATCH(wynntils-beta-watch-4064)

        // Unwrap soft-wrapped lines from Wynncraft
        StyledText unwrapped = StyledTextUtils.unwrap(styledMessage).stripAlignment();
        String plain = unwrapped.getStringWithoutFormatting();
        VetsLogger.debug("onGuildChat plain [{}] codepoints [{}]", plain, toCodepoints(plain));

        // Extract "Username: message" from the plain text
        Matcher chatMatcher = GUILD_CHAT_PATTERN.matcher(plain);
        if (!chatMatcher.find()) {
            VetsLogger.debug("onGuildChat: GUILD_CHAT_PATTERN did not match");
            return;
        }

        String rawName = chatMatcher.group(1);
        VetsLogger.debug(
                "onGuildChat rawName [{}] codepoints [{}]", rawName, toCodepoints(rawName));

        // Strip PUA characters (badge/pill glyphs) from the raw display name.
        // Wynncraft encodes rank badges and guild prepends as Private Use Area
        // characters that appear in plain text but are not part of the username.
        String displayName = PillCodec.stripCustomGlyphs(rawName).trim();
        String messageContent = chatMatcher.group(2).trim();
        VetsLogger.debug("onGuildChat displayName [{}] message [{}]", displayName, messageContent);

        if (displayName.isEmpty() || messageContent.isEmpty()) {
            VetsLogger.debug("onGuildChat: empty displayName or message, dropping");
            return;
        }

        // Prefer the real username from Wynncraft's nickname hover. With no such hover this falls
        // back to the name shown in chat, which may itself be a nickname.
        String trueUsername = extractTrueUsername(unwrapped, displayName);
        VetsLogger.debug(
                "onGuildChat trueUsername [{}] (displayName was [{}])", trueUsername, displayName);

        // Resolve the sender's rank: try hover text first, then pill glyph
        // decoding, and finally the Wynntils guild model for the current player.
        String rank = resolveRank(unwrapped, plain, trueUsername);
        // Client-side dedup: only the first copy of a line within the TTL is sent.
        if (wasSentRecently(trueUsername, messageContent)) {
            VetsLogger.debug(
                    "onGuildChat: duplicate suppressed for [{}] [{}]",
                    trueUsername,
                    messageContent);
            return;
        }

        // Join a URL Wynncraft hard-broke across lines, from the raw line breaks. The
        // register frame carries exact_text, so temporary-server skips its own wrapped-URL
        // guess for this client and what is sent here is what reaches Discord.
        String repairedMessage = UrlWrapJoiner.join(rawPlain, messageContent);

        VetsLogger.debug(
                "onGuildChat SENDING rank=[{}] user=[{}] msg=[{}]",
                rank,
                trueUsername,
                repairedMessage);

        V1ApiManager.sendInbound("guild", rank, trueUsername, repairedMessage);
        recordSentFingerprint(trueUsername, messageContent);
    }

    /**
     * Returns the sender's real username from Wynncraft's nickname hover on the message parts
     * (parsed by Wynntils' {@code StyledTextUtils.extractNameAndNick}), or {@code displayName},
     * the name shown in chat, when no part has one.
     */
    private static String extractTrueUsername(StyledText message, String displayName) {
        Pair<String, String> nameAndNick = StyledTextUtils.extractNameAndNick(message);
        if (nameAndNick != null) {
            return nameAndNick.a();
        }
        return displayName;
    }

    /**
     * Resolves the sender's guild rank from the first of these that gives one:
     * <ol>
     *   <li>the hover text on the message parts, if Wynncraft provides it;</li>
     *   <li>the rank pill's glyphs in the plain text;</li>
     *   <li>for the current player, {@link GuildStateManager#liveRank()}.</li>
     * </ol>
     *
     * @return the rank name (e.g. "Chief", "Captain") or an empty string
     */
    private static String resolveRank(StyledText message, String plainText, String trueUsername) {
        // Strategy 1: hover text
        String hoverRank = extractRankFromHover(message);
        VetsLogger.debug("resolveRank strategy1:hover [{}]", hoverRank);
        if (!hoverRank.isEmpty()) {
            return hoverRank;
        }

        // Strategy 2: decode rank from pill PUA glyph letters
        String pillRank = decodePillRank(plainText);
        VetsLogger.debug("resolveRank strategy2:pill [{}]", pillRank);
        if (!pillRank.isEmpty()) {
            return pillRank;
        }

        // Strategy 3: for the current player, use Wynntils' guild model
        String localPlayer = McUtils.playerName();
        if (localPlayer != null && localPlayer.equalsIgnoreCase(trueUsername)) {
            String liveRank = GuildStateManager.liveRank();
            VetsLogger.debug("resolveRank strategy3:wynntils model [{}]", liveRank);
            if (!liveRank.isEmpty()) {
                return liveRank;
            }
        }

        VetsLogger.debug("resolveRank: all strategies failed for [{}]", trueUsername);
        return "";
    }

    /** The guild rank in the hover text of the message parts, or an empty string. */
    private static String extractRankFromHover(StyledText message) {
        for (StyledTextPart part : message) {
            HoverEvent hover = part.getPartStyle().getStyle().getHoverEvent();
            if (hover == null || hover.action() != HoverEvent.Action.SHOW_TEXT) {
                continue;
            }
            HoverEvent.ShowText showText = (HoverEvent.ShowText) hover;
            String hoverPlain = showText.value().getString();
            VetsLogger.debug("extractRankFromHover hoverText [{}]", hoverPlain);
            for (String rankName :
                    new String[] {
                        "Owner", "Chief", "Strategist", "Captain", "Recruiter", "Recruit"
                    }) {
                if (hoverPlain.contains(rankName)) {
                    return rankName;
                }
            }
        }
        return "";
    }

    /**
     * Decodes the guild rank from pill PUA glyph characters in the plain text.
     *
     * <p>In guild chat captured with vetsmod's debug logging in 2026-09, Wynncraft draws the rank
     * pill in the {@code banner/pill} font as two layers: an aqua background layer with one glyph
     * per letter of the rank, keyed {@code \uE030} (A) through {@code \uE049} (Z), and a dark
     * foreground layer keyed from {@code \uE000} (a). This method decodes the background layer,
     * falling back to the uppercase block vetsmod's own pills use, and matches the result against
     * known rank names.</p>
     *
     * @return the rank name or empty string if decoding fails
     */
    private static String decodePillRank(String plainText) {
        // Scan for pill background letter glyphs in the E030-E049 range
        // (Wynncraft's server pill) and, as a fallback, the E040-E059
        // range (vetsmod's own pill alphabet, though the isInternalDispatch
        // guard in onGuildChat normally stops vetsmod's own lines before
        // they get here). The ranges partially overlap (E040-E049), so a
        // non-empty decode from one range may be garbage. Try each range
        // and accept the first that matches a known rank.
        String decoded = tryDecodeRange(plainText, '\uE030', '\uE049');
        VetsLogger.debug("decodePillRank E030-E049 decoded [{}]", decoded);
        String matched = matchRankName(decoded);
        if (!matched.isEmpty()) {
            return matched;
        }

        decoded = tryDecodeRange(plainText, '\uE040', '\uE059');
        VetsLogger.debug("decodePillRank E040-E059 decoded [{}]", decoded);
        matched = matchRankName(decoded);
        if (!matched.isEmpty()) {
            return matched;
        }

        if (!decoded.isEmpty()) {
            VetsLogger.debug("decodePillRank decoded [{}] did not match any known rank", decoded);
        }
        return "";
    }

    private static String matchRankName(String decoded) {
        if (decoded == null || decoded.isEmpty()) {
            return "";
        }
        String upper = decoded.toUpperCase(Locale.ROOT);
        for (String rankName :
                new String[] {"OWNER", "CHIEF", "STRATEGIST", "CAPTAIN", "RECRUITER", "RECRUIT"}) {
            if (upper.equals(rankName)) {
                return rankName.charAt(0) + rankName.substring(1).toLowerCase(Locale.ROOT);
            }
        }
        return "";
    }

    /** The A-Z letters that {@code text} encodes as PUA characters in the given range. */
    private static String tryDecodeRange(String text, char rangeStart, char rangeEnd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= rangeStart && c <= rangeEnd) {
                sb.append((char) ('A' + (c - rangeStart)));
            }
        }
        return sb.toString();
    }

    /** {@code text} as a space-separated list of U+XXXX code points, for debug logging. */
    private static String toCodepoints(String text) {
        if (text == null || text.isEmpty()) return "(empty)";
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            if (sb.length() > 0) sb.append(' ');
            sb.append(String.format("U+%04X", cp));
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    // ── Client-side dedup helpers ──────────────────────────────────────

    /**
     * What two copies of one line have in common: the sender, and the message without whitespace
     * or the glyph art {@link PillCodec#isCustomGlyph(int)} accepts, since line wrapping adds both.
     *
     * <p>Two kinds of private use are what was said, not art, and stay, or different lines would
     * match and the later one would not be relayed: an encoded spoiler's block, without which
     * every spoiler is {@code [Spoiler:]}, and the glyphs of a message that is nothing else, such
     * as a shared item. Without those an item share would be a bare {@code "{user}\0"}, a prefix
     * of every line from that user, and the prefix check in {@code wasSentRecently} would swallow
     * the next one.</p>
     */
    private static String fingerprint(String username, String message) {
        StringBuilder all = new StringBuilder(message.length());
        StringBuilder said = new StringBuilder(message.length());
        message.codePoints()
                .filter(cp -> !Character.isWhitespace(cp))
                .forEach(
                        cp -> {
                            all.appendCodePoint(cp);
                            if (SpoilerCodec.isSpoilerCodePoint(cp)
                                    || !PillCodec.isCustomGlyph(cp)) {
                                said.appendCodePoint(cp);
                            }
                        });
        StringBuilder key = said.isEmpty() ? all : said;
        key.setLength(Math.min(key.length(), DEDUP_FINGERPRINT_MAX_CHARS));
        return username.toLowerCase(Locale.ROOT) + "\0" + key;
    }

    // Package-private for unit tests. See WynntilsEventListenerTest.
    static boolean wasSentRecently(String username, String message) {
        String fp = fingerprint(username, message);
        synchronized (sentDedupLock) {
            long now = System.currentTimeMillis();
            pruneSentFingerprints(now);
            for (SentFingerprint recent : recentSentFingerprints) {
                if (recent.fingerprint.equals(fp)) {
                    return true;
                }
                // Defensive: a copy of this line with a trailing item decoded would have a
                // fingerprint that starts with this one's.
                if (recent.hadItemPua && fp.startsWith(recent.fingerprint)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Package-private for unit tests. See WynntilsEventListenerTest.
    static void recordSentFingerprint(String username, String message) {
        String fp = fingerprint(username, message);
        boolean hadItemPua = containsSupplementaryPua(message);
        synchronized (sentDedupLock) {
            long now = System.currentTimeMillis();
            pruneSentFingerprints(now);
            if (recentSentFingerprints.size() >= MAX_SENT_FINGERPRINTS) {
                recentSentFingerprints.pollFirst();
            }
            recentSentFingerprints.addLast(new SentFingerprint(fp, hadItemPua, now));
        }
    }

    private static void pruneSentFingerprints(long nowMs) {
        while (!recentSentFingerprints.isEmpty()) {
            SentFingerprint head = recentSentFingerprints.peekFirst();
            if (head == null || nowMs - head.createdAtMs <= SENT_DEDUP_TTL_MS) {
                return;
            }
            recentSentFingerprints.pollFirst();
        }
    }

    private static final class SentFingerprint {
        final String fingerprint;
        final boolean hadItemPua;
        final long createdAtMs;

        SentFingerprint(String fingerprint, boolean hadItemPua, long createdAtMs) {
            this.fingerprint = fingerprint;
            this.hadItemPua = hadItemPua;
            this.createdAtMs = createdAtMs;
        }
    }

    /**
     * Returns {@code true} if the text contains any codepoint at U+F0000 or above: the
     * supplementary private-use planes that Wynntils' chat-item encoding uses (Wynntils'
     * {@code ItemEncodingModel}). Wynntils posts one {@code ChatMessageEvent.Match} per incoming
     * line and decodes chat items only afterwards, in {@code ChatMessageEvent.Edit}, so
     * {@link #onGuildChat} sees the encoded form.
     */
    private static boolean containsSupplementaryPua(String text) {
        if (text == null) return false;
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            if (cp >= 0xF0000) return true;
            i += Character.charCount(cp);
        }
        return false;
    }
}
