package org.wynnvets.chat.rewriter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.wynnvets.chat.ChatChannels;
import org.wynnvets.chat.ChatLogger;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.GuildChatLine;
import org.wynnvets.chat.GuildLineBody;
import org.wynnvets.chat.LocalChatDispatch;
import org.wynnvets.chat.NickResolver;
import org.wynnvets.chat.PillCodec;
import org.wynnvets.chat.Prepend;
import org.wynnvets.chat.RankDisplayMap;
import org.wynnvets.extras.emotes.ExtrasEmotes;
import org.wynnvets.fetcher.polling.SupportersPoller;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.rendering.colors.AnimatedGradientSequence;

/**
 * Restyles a line of VETS' guild chat from the game server: the rank pill shows the mod's own label
 * ({@link RankDisplayMap}, Steward or Returner) where that differs from the rank, and a
 * supporter's pill is animated while this client has {@code showSupporterGlints} on.
 *
 * <p>The server's pill is two layers in the {@code banner/pill} font: aqua background glyphs and
 * dark letters. A relabelled pill is built anew in {@link PillCodec}'s local style, which looks the
 * same. A supporter's pill that keeps its label is the server's own, with the background layer
 * animated.</p>
 *
 * <p>Everything is gated on {@link GuildStateManager#isVetsGuildChat()}, because the pill doesn't
 * say whose guild it is. An honourary member's in-game guild is another one, whose staff are not
 * our Stewards.</p>
 */
public final class ServerGuildChatRewriter {

    /** The {@code banner/pill} font used for rank badge rendering. */
    private static final Style PILL_FONT =
            Style.EMPTY
                    .withFont(new FontDescription.Resource(Identifier.parse("banner/pill")))
                    .withoutShadow();

    /** Aqua color value used by the server for pill background glyphs (§b). */
    private static final int SERVER_AQUA = TextColor.AQUA.getValue();

    /** Dark foreground style for pill letter glyphs (preserves legibility). */
    private static final Style DARK_FG_STYLE = PILL_FONT.withColor(TextColor.fromRgb(0x000000));

    private ServerGuildChatRewriter() {}

    /**
     * Restyles the line if the pill's label changes or the sender is a supporter.
     *
     * @param component     the original chat component
     * @param messageString its plain text
     * @return {@code true} if it was re-displayed, so the original must be cancelled
     */
    public static boolean tryRewrite(Component component, String messageString) {
        if (!GuildStateManager.isVetsGuildChat()) {
            return false;
        }

        GuildChatLine.ServerParsed parsed = GuildChatLine.parseServerLine(messageString);
        if (parsed == null) {
            return false;
        }

        String rawRank = decodeRawRank(parsed.rankIndicator());
        if (rawRank == null) {
            return false;
        }

        // A nicked player's line shows only the nickname, which no supporter list has.
        String lookupUsername = NickResolver.realUsernameOrFallback(component, parsed.username());
        boolean isSupporter =
                SupportersPoller.isSupporter(lookupUsername)
                        && org.wynnvets.config.VetsConfig.get(
                                org.wynnvets.config.VetsConfigKeys.SHOW_SUPPORTER_GLINTS);

        String displayLabel = RankDisplayMap.displayFor(rawRank);
        boolean needsRemap = !displayLabel.equalsIgnoreCase(rawRank);

        if (!needsRemap && !isSupporter) {
            return false;
        }

        MutableComponent pill;
        if (needsRemap) {
            Style frameStyle =
                    isSupporter
                            ? ChatUtils.RANK_STYLE
                                    .withColor(
                                            TextColor.fromRgb(
                                                    AnimatedGradientSequence.MARKER_COLOR))
                                    .withoutShadow()
                            : ChatUtils.RANK_STYLE.withoutShadow();
            pill = ChatUtils.buildFramedPill(displayLabel, frameStyle);
        } else {
            // Keep the server's own fragments, for their two layers.
            List<NickResolver.FlatPart> pillFragments = extractPillFragments(component);
            if (pillFragments.isEmpty()
                    || pillFragments.stream().noneMatch(f -> isBackground(f.style()))) {
                return false;
            }
            pill = buildGradientPill(pillFragments);
        }

        // The line is VETS' own (checked above); its body gets emotes only if it is guild chat.
        boolean emotes = ExtrasEmotes.applies() && ChatChannels.isGuild(component);
        MutableComponent messageBody =
                GuildLineBody.extract(
                        component, parsed.bodyCharStart(), ChatUtils.RANK_STYLE, emotes);

        // Preserve the original name span's italic + hover for nicked players;
        // fall back to the flat NAME_STYLE for non-nicked supporters.
        Style nameStyle = NickResolver.realNameSpanStyleOrFallback(component, ChatUtils.NAME_STYLE);

        MutableComponent body =
                Component.empty()
                        .append(pill)
                        .append(" ")
                        .append(Component.literal(parsed.username()).setStyle(nameStyle))
                        .append(Component.literal(": ").setStyle(ChatUtils.RANK_STYLE))
                        .append(messageBody);

        LocalChatDispatch.dispatchBadged(Prepend.GUILD, body, isSupporter, false);
        return true;
    }

    /**
     * The raw rank the line's pill spells, or {@code null} if there is no pill we can read: the
     * table of known pills ({@link ChatLogger#rankMap()}) first, then
     * {@link PillCodec#decodeServerPill(String)}, so a rank Wynncraft adds later still decodes.
     */
    private static String decodeRawRank(String rankIndicator) {
        for (Map.Entry<String, String> entry : ChatLogger.rankMap().entrySet()) {
            if (rankIndicator.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return PillCodec.decodeServerPill(rankIndicator);
    }

    // ── Pill fragment extraction ──────────────────────────────────────

    /**
     * The leaves in the {@code banner/pill} font, which are the pill's two layers: the badge is in
     * {@code chat/prefix}, and the name and message are in the default font.
     */
    private static List<NickResolver.FlatPart> extractPillFragments(Component root) {
        List<NickResolver.FlatPart> all = new ArrayList<>();
        NickResolver.flattenComponent(root, root.getStyle(), all);

        FontDescription pillFontId = PILL_FONT.getFont();
        List<NickResolver.FlatPart> pill = new ArrayList<>();
        for (NickResolver.FlatPart frag : all) {
            if (pillFontId.equals(frag.style().getFont())) {
                pill.add(frag);
            }
        }
        return pill;
    }

    // ── Gradient pill builder ─────────────────────────────────────────

    /**
     * Whether a resolved style is one of the pill's background glyphs — the
     * server paints those aqua and the letters dark, and only the background
     * layer takes the animation sentinel.
     */
    private static boolean isBackground(Style style) {
        TextColor color = style.getColor();
        return color != null && color.getValue() == SERVER_AQUA;
    }

    /**
     * Rebuilds the server's pill with its background layer in the animation marker colour, which
     * {@link org.wynnvets.mixin.client.chat.AnimatedChatMixin AnimatedChatMixin} animates. The
     * letters stay dark.
     */
    private static MutableComponent buildGradientPill(List<NickResolver.FlatPart> fragments) {
        if (fragments.isEmpty()) {
            return Component.empty();
        }

        MutableComponent result = Component.empty();

        for (NickResolver.FlatPart frag : fragments) {
            if (isBackground(frag.style())) {
                result.append(
                        Component.literal(frag.text())
                                .setStyle(
                                        PILL_FONT.withColor(
                                                TextColor.fromRgb(
                                                        AnimatedGradientSequence.MARKER_COLOR))));
            } else {
                result.append(Component.literal(frag.text()).setStyle(DARK_FG_STYLE));
            }
        }

        return result;
    }
}
