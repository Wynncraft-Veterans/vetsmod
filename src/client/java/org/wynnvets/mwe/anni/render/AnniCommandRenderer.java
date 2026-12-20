package org.wynnvets.mwe.anni.render;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.mwe.anni.state.AnniSnapshot;

/**
 * Renders {@code /wv anni} (no arguments) from an {@link AnniSnapshot}.
 *
 * <ul>
 *   <li><b>Not announced</b>: the prediction line and, for a vets user, the registration block
 *       ({@link AnniOnboardingBlocks}). An external user gets a red headline and the prediction
 *       line.</li>
 *   <li><b>Announced, over 2 hours away</b>: the countdown and the status lines of
 *       {@link AnniStatusSections}.</li>
 *   <li><b>Announced, within 2 hours</b>: the same without the RSVP upgrade prompt, plus the mode
 *       buttons as a second block.</li>
 * </ul>
 *
 * <p>Besides the snapshot, the result depends on the clock, on config keys and on
 * {@link #isExternal}. Runs on the client thread, or after an on-demand pull on the thread that
 * completes it, normally the WebSocket reader.</p>
 */
public final class AnniCommandRenderer {

    /** Compact stamp used in the announced header — "14:00, Fri 19". */
    private static final DateTimeFormatter STAMP_FMT =
            DateTimeFormatter.ofPattern("HH:mm, EEE d").withZone(ZoneId.systemDefault());

    /** Day portion of the prediction date — "Jun 19". */
    private static final DateTimeFormatter MEDIAN_DATE_FMT =
            DateTimeFormatter.ofPattern("MMM d").withZone(ZoneId.systemDefault());

    /** Time portion of the prediction date — "05:51", separate because it has its own colour. */
    private static final DateTimeFormatter MEDIAN_TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    // Package-private for AnniStatusSections, which gates the RSVP upgrade prompt on it.
    static final long TWO_HOURS_SECONDS = 2L * 60L * 60L;

    /** Debug override for {@link #isExternal(AnniSnapshot)}: {@code true} renders as an external
     *  user, {@code false} as a vets user, {@code null} (the default) asks the real check. Set by
     *  {@code /wv debug tree anni external …} and by each preset injection; not persisted. */
    private static volatile Boolean externalOverride = null;

    /** Sets {@link #externalOverride}. */
    public static void setExternalOverride(Boolean override) {
        externalOverride = override;
    }

    private AnniCommandRenderer() {}

    /** Builds the payload as one or more chat blocks, each of which the caller prints with its own
     *  {@code [VETSMOD]} prefix.
     *
     *  <p>Returns {@code null}, never an empty list, for an external user with an announced anni:
     *  the caller then prints the legacy stamp text. Once the stamp has passed, the anni counts as
     *  not announced again, for external users too.</p> */
    public static List<MutableComponent> render(AnniSnapshot snapshot) {
        long now = Instant.now().getEpochSecond();
        AnniSnapshot.Event event = snapshot.event();
        Long stamp = event == null ? null : event.stampEpoch();
        boolean announced = event != null && event.announced() && stamp != null && stamp > now;
        long secondsUntil = announced ? stamp - now : -1L;

        if (!announced) {
            return List.of(renderNotAnnounced(snapshot, event));
        }
        if (isExternal(snapshot)) {
            return null;
        }
        if (secondsUntil > TWO_HOURS_SECONDS) {
            return List.of(renderFarOut(snapshot, secondsUntil, stamp));
        }
        return renderImminent(snapshot, secondsUntil, stamp);
    }

    // ────────────────────────────────────────────────── not announced

    /** The headline, the prediction line and, for a vets user, the dashboard link with their roles
     *  and the registration block. External users get no anni.wynnvets.org link: the dashboard has
     *  nothing for them. */
    private static MutableComponent renderNotAnnounced(
            AnniSnapshot snapshot, AnniSnapshot.Event event) {
        boolean external = isExternal(snapshot);
        MutableComponent out = Component.literal("");

        if (external) {
            // The headline only.
            out.append(
                    Component.literal("The next annihilation has not yet been announced!")
                            .withStyle(ChatFormatting.RED));
        } else {
            // The headline alone, so it fits one chat line, then the dashboard link with the
            // player's roles beside it. The unregistered nudge further down brings its own
            // anni.wynnvets.org/me link, so there the dashboard link is left out.
            out.append(line(ChatFormatting.WHITE, "Next annihilation not yet announced."));
            if (!AnniOnboardingBlocks.showsUnregisteredNudge(snapshot)) {
                out.append(Component.literal("\n"));
                out.append(
                        AnniHoverBuilder.linkBadge(
                                "anni.wynnvets.org",
                                "https://anni.wynnvets.org",
                                "Open anni.wynnvets.org",
                                ChatFormatting.DARK_AQUA));
                MutableComponent roles = AnniOnboardingBlocks.vetsNotAnnouncedRoles(snapshot);
                if (roles != null) {
                    out.append(Component.literal(" "));
                    out.append(
                            Component.literal("|")
                                    .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
                    out.append(Component.literal(" "));
                    out.append(roles);
                }
            }
        }

        // Prediction line (gated by vetsAnniShowPrediction).
        if (VetsConfig.get(VetsConfigKeys.VETS_ANNI_SHOW_PREDICTION)) {
            AnniSnapshot.Prediction prediction = event == null ? null : event.prediction();
            if (prediction != null
                    && prediction.earliestEpoch() != null
                    && prediction.medianEpoch() != null
                    && prediction.latestEpoch() != null) {
                out.append(Component.literal("\n"));
                out.append(predictionLine(prediction));
            } else {
                out.append(Component.literal("\n"));
                out.append(
                        line(
                                ChatFormatting.GRAY,
                                "Prediction window unavailable (probably a vetsmod API error)."));
            }
        }

        if (!external) {
            // For a vets user without roles: the nudge to register, or the fill-only explainer.
            // The board state stays out, since there is no placement before an announcement.
            MutableComponent block =
                    AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock(snapshot);
            if (block != null) {
                out.append(Component.literal("\n"));
                out.append(block);
            }
        }
        return out;
    }

    /** "Prediction: 72h from now | Jun 19 @13:52±~3h".
     *
     *  <p>The ± is the standard deviation of the uniform prediction window,
     *  {@code windowHours() / √12}, since a reader takes ± to mean "probably within". Half the
     *  window, the distance to its ends, would overstate it. A 10.6 h window gives ±~3h.</p> */
    // Package-private for unit tests. See AnniCommandRendererTest.
    static MutableComponent predictionLine(AnniSnapshot.Prediction prediction) {
        long median = prediction.medianEpoch();
        long now = Instant.now().getEpochSecond();
        long secondsUntil = median - now;
        double sigmaHours = prediction.windowHours() / Math.sqrt(12.0);

        String hoursStr = formatCoarseHours(Math.abs(secondsUntil));
        String qualifierStr = secondsUntil <= 0 ? " overdue " : " from now ";

        Instant medianInstant = Instant.ofEpochSecond(median);
        String dateStr = MEDIAN_DATE_FMT.format(medianInstant);
        String timeStr = MEDIAN_TIME_FMT.format(medianInstant);

        return AnniHoverBuilder.label("Prediction", ChatFormatting.GOLD)
                .append(Component.literal(hoursStr).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(qualifierStr).withStyle(ChatFormatting.GOLD))
                .append(Component.literal("|").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(" " + dateStr + " ").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal("@" + timeStr).withStyle(ChatFormatting.GOLD))
                .append(
                        Component.literal("±~" + formatUncertainty(sigmaHours))
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    // ────────────────────────────────────────────────── 2+ hours out

    /** The announced body: "anni.wynnvets.org returns in 71h 59m (14:00, Fri 19)", then the status
     *  lines. Vets users only.
     *
     *  <p>Dark gray is hard to read in chat, so it is kept for separators and for the stamp in
     *  parentheses, which only repeats the countdown.</p> */
    private static MutableComponent renderFarOut(
            AnniSnapshot snapshot, long secondsUntil, long stamp) {
        String stampStr = STAMP_FMT.format(Instant.ofEpochSecond(stamp));

        // An empty root, so that the link's underline doesn't spread to what follows it.
        MutableComponent out = Component.literal("");
        out.append(
                AnniHoverBuilder.linkBadge(
                        "anni.wynnvets.org",
                        "https://anni.wynnvets.org",
                        "Open the anni dashboard",
                        ChatFormatting.AQUA));
        out.append(Component.literal(" returns in ").withStyle(ChatFormatting.DARK_AQUA));
        appendCountdown(out, secondsUntil);
        out.append(Component.literal(" (" + stampStr + ")").withStyle(ChatFormatting.DARK_GRAY));

        out.append(Component.literal("\n"));
        // In a party, the role the player fills replaces the roles they could fill.
        AnniSnapshot.Board boardForRoleLine = snapshot.board();
        boolean inParty =
                boardForRoleLine != null && "party".equalsIgnoreCase(boardForRoleLine.state());
        if (inParty) {
            out.append(AnniStatusSections.assignedRoleSection(snapshot))
                    .append(Component.literal("\n"));
        } else {
            out.append(AnniStatusSections.registrationSection(snapshot))
                    .append(Component.literal("\n"));
        }
        out.append(AnniStatusSections.rsvpSection(snapshot, secondsUntil))
                .append(Component.literal("\n"));
        MutableComponent attendance = AnniStatusSections.attendanceSection(snapshot);
        if (attendance != null) {
            out.append(attendance).append(Component.literal("\n"));
        }
        out.append(AnniStatusSections.boardSection(snapshot));
        return out;
    }

    /** Appends the countdown, at a resolution that follows its size:
     *
     *  <ul>
     *    <li>≥ 1h → {@code Xh Ym}</li>
     *    <li>≥ 1m → {@code Xm Ys} with zero-padded seconds</li>
     *    <li>&lt; 1m → {@code Ys}</li>
     *  </ul> */
    // Package-private for unit tests. See AnniCommandRendererTest.
    static void appendCountdown(MutableComponent out, long secondsUntil) {
        long s = Math.max(0L, secondsUntil);
        long hours = s / 3600L;
        long minutes = (s % 3600L) / 60L;
        long seconds = s % 60L;

        if (hours > 0L) {
            out.append(Component.literal(Long.toString(hours)).withStyle(ChatFormatting.AQUA));
            out.append(Component.literal("h ").withStyle(ChatFormatting.DARK_AQUA));
            out.append(Component.literal(Long.toString(minutes)).withStyle(ChatFormatting.AQUA));
            out.append(Component.literal("m").withStyle(ChatFormatting.DARK_AQUA));
            return;
        }
        if (minutes > 0L) {
            out.append(Component.literal(Long.toString(minutes)).withStyle(ChatFormatting.AQUA));
            out.append(Component.literal("m ").withStyle(ChatFormatting.DARK_AQUA));
            out.append(
                    Component.literal(String.format(Locale.ROOT, "%02d", seconds))
                            .withStyle(ChatFormatting.AQUA));
            out.append(Component.literal("s").withStyle(ChatFormatting.DARK_AQUA));
            return;
        }
        out.append(Component.literal(Long.toString(seconds)).withStyle(ChatFormatting.AQUA));
        out.append(Component.literal("s").withStyle(ChatFormatting.DARK_AQUA));
    }

    // ────────────────────────────────────────────────── within 2h

    /** {@link #renderFarOut}'s body, then the mode buttons as a block of their own: their separate
     *  {@code [VETSMOD]} prefix is the player's cue that the in-game features are available now. */
    private static List<MutableComponent> renderImminent(
            AnniSnapshot snapshot, long secondsUntil, long stamp) {
        return List.of(renderFarOut(snapshot, secondsUntil, stamp), renderModeSwitchBlock());
    }

    /** "Change Anni Mode?" and three buttons. The hovers say who each mode is for, not what it
     *  does: the player should choose by audience. */
    // Package-private for unit tests. See AnniCommandRendererTest.
    static MutableComponent renderModeSwitchBlock() {
        MutableComponent line1 =
                Component.literal("Change Anni Mode?")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                        .append(
                                Component.literal(" (Click:)")
                                        .withStyle(
                                                Style.EMPTY
                                                        .withColor(ChatFormatting.GRAY)
                                                        .withBold(false)));

        MutableComponent line2 = Component.literal("");
        line2.append(
                modeButton(
                        "Silent",
                        ChatFormatting.WHITE,
                        ChatFormatting.GRAY,
                        "/wv anni silent",
                        "Anni features off"));
        line2.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));
        line2.append(
                modeButton(
                        "Passive",
                        ChatFormatting.GREEN,
                        ChatFormatting.DARK_GREEN,
                        "/wv anni passive",
                        "Anni features recommended for most folks experienced at attending vets-annis"));
        line2.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));
        line2.append(
                modeButton(
                        "Aggressive",
                        ChatFormatting.RED,
                        ChatFormatting.DARK_RED,
                        "/wv anni aggressive",
                        "Anni features recommended for folks attending their first vets-anni"));

        return line1.append(Component.literal("\n")).append(line2);
    }

    /** One bracketed mode button; clicking it runs {@code command}. */
    private static MutableComponent modeButton(
            String label,
            ChatFormatting labelColor,
            ChatFormatting bracketColor,
            String command,
            String hover) {
        Style labelStyle =
                Style.EMPTY
                        .withColor(labelColor)
                        .withBold(false)
                        .withClickEvent(new ClickEvent.RunCommand(command))
                        .withHoverEvent(
                                new HoverEvent.ShowText(
                                        Component.literal(hover).withStyle(ChatFormatting.GRAY)));
        Style bracketStyle = Style.EMPTY.withColor(bracketColor).withBold(false);
        return Component.literal("[")
                .withStyle(bracketStyle)
                .append(Component.literal(label).withStyle(labelStyle))
                .append(Component.literal("]").withStyle(bracketStyle));
    }

    /** Whether to render for an external user, meaning anyone
     *  {@link GuildStateManager#isEligibleForEnrichment()} says no to. The {@code /unlock} key
     *  plays no part: the registration prompts are there for exactly the members who haven't
     *  linked yet. A debug override wins. */
    static boolean isExternal(AnniSnapshot snapshot) {
        Boolean override = externalOverride;
        if (override != null) return override;
        return !GuildStateManager.isEligibleForEnrichment();
    }

    // ────────────────────────────────────────────────── small helpers

    /** "<prefix> - <subtitle>". The empty root keeps the link's underline from spreading to
     *  everything the caller appends, since children inherit their parent's style. */
    private static MutableComponent header(
            String prefix, ChatFormatting prefixColor, String subtitle) {
        MutableComponent root = Component.literal("");
        root.append(
                AnniHoverBuilder.linkBadge(
                        prefix, "https://" + prefix, "Open " + prefix, prefixColor));
        root.append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY));
        root.append(Component.literal(subtitle).withStyle(ChatFormatting.WHITE));
        return root;
    }

    private static MutableComponent line(ChatFormatting color, String text) {
        return Component.literal(text).withStyle(color);
    }

    /** Countdown for the prediction line: whole hours, whatever the size ("60664h", never days; a
     *  user decision), and minutes below one hour. */
    // Package-private for unit tests. See AnniCommandRendererTest.
    static String formatCoarseHours(long seconds) {
        if (seconds <= 0) return "<1m";
        if (seconds < 3600) {
            long minutes = Math.max(1, seconds / 60);
            return minutes + "m";
        }
        long hours = Math.round(seconds / 3600.0);
        return hours + "h";
    }

    /** The ± of the prediction line: whole hours, or whole minutes (at least {@code 1min}) below
     *  half an hour; {@code 0h} for zero or less. */
    // Package-private for unit tests. See AnniCommandRendererTest.
    static String formatUncertainty(double hours) {
        if (hours <= 0) return "0h";
        long rounded = Math.round(hours);
        if (rounded >= 1) {
            return rounded + "h";
        }
        long minutes = Math.max(1, Math.round(hours * 60.0));
        return minutes + "min";
    }
}
