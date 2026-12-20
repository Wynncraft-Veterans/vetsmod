package org.wynnvets.mwe.anni.render;

import java.time.Instant;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.mwe.anni.state.AnniSnapshot;

/**
 * The anni lines printed at world join, for vets-anni users with an announced anni:
 *
 * <pre>
 * Annihilation returns in 7.2h!
 * You have been assigned to TANK with Party 2 on EU5
 * </pre>
 *
 * <p>The second line describes the player's placement and RSVP, and is left out when
 * {@link VetsConfigKeys#VETS_ANNI_PROMPT_RSVP} is off. RSVPs are spelled out here; the short codes
 * are the boss bar's.</p>
 */
public final class AnniMotdRenderer {

    private AnniMotdRenderer() {}

    /**
     * Builds the lines, or returns {@code null} for an external user or without an announced anni
     * still ahead. The caller then falls back to the legacy stamp text, which is itself empty once
     * the stamp has passed.
     */
    public static MutableComponent render(AnniSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        // External users keep the legacy stamp message (spec).
        if (AnniCommandRenderer.isExternal(snapshot)) {
            return null;
        }
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) {
            return null;
        }
        Long stamp = event.stampEpoch();
        long now = Instant.now().getEpochSecond();
        if (stamp == null || stamp <= now || !event.announced()) {
            return null;
        }
        long secondsUntil = stamp - now;

        // An empty root, so that the first line's bold doesn't spread to the second.
        MutableComponent root = Component.literal("");
        root.append(
                Component.literal("Annihilation returns in " + formatHours(secondsUntil) + "!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

        // Off means the countdown line alone.
        if (!VetsConfig.get(VetsConfigKeys.VETS_ANNI_PROMPT_RSVP)) {
            return root;
        }
        MutableComponent line2 = buildStatusLine(snapshot);
        if (line2 == null) {
            return root;
        }
        return root.append(Component.literal("\n")).append(line2);
    }

    /** Line 2 — describes the player's current placement / RSVP state. */
    private static MutableComponent buildStatusLine(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        String state =
                board == null || board.state() == null
                        ? null
                        : board.state().toLowerCase(Locale.ROOT);
        if (state == null) {
            return null;
        }
        switch (state) {
            case "party":
                return assignedToPartyLine(snapshot);
            case "unassigned":
                return unassignedLine(snapshot);
            case "wont_assign":
                return wontAssignLine(snapshot);
            case "unplaced":
                return unplacedLine(snapshot);
            default:
                return null;
        }
    }

    /** "You have been assigned to TANK with Party 2 on EU5". */
    private static MutableComponent assignedToPartyLine(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        AnniSnapshot.Party party = board != null ? board.party() : null;
        if (party == null) {
            return Component.literal("You have been assigned to a party (details pending).")
                    .withStyle(ChatFormatting.GRAY);
        }
        String roleCode = board.role();
        MutableComponent line =
                Component.literal("You have been assigned to ").withStyle(ChatFormatting.GRAY);
        if (roleCode != null) {
            line.append(
                    Component.literal(AnniHoverBuilder.displayRole(roleCode))
                            .withStyle(AnniHoverBuilder.roleColor(roleCode), ChatFormatting.BOLD));
        } else {
            line.append(
                    Component.literal("a role")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
        }
        line.append(Component.literal(" with ").withStyle(ChatFormatting.GRAY));
        line.append(
                Component.literal("Party " + party.ordinal())
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        if (party.world() != null && !party.world().isEmpty()) {
            line.append(Component.literal(" on ").withStyle(ChatFormatting.GRAY));
            line.append(
                    Component.literal(party.world())
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
        return line;
    }

    /** "You aren't yet assigned and are hard RSVP'd!" */
    private static MutableComponent unassignedLine(AnniSnapshot snapshot) {
        return Component.literal("You aren't yet assigned and " + rsvpClause(snapshot) + "!")
                .withStyle(ChatFormatting.GRAY);
    }

    /** "You won't be assigned - &lt;reason&gt;.", or "You won't be assigned to this anni." without
     *  a reason. */
    private static MutableComponent wontAssignLine(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        String reason = board != null ? board.wontReason() : null;
        if (reason != null && !reason.isEmpty()) {
            return Component.literal("You won't be assigned - " + reason + ".")
                    .withStyle(ChatFormatting.GRAY);
        }
        return Component.literal("You won't be assigned to this anni.")
                .withStyle(ChatFormatting.GRAY);
    }

    /** "You're not yet on the placement queue and " + RSVP clause. */
    private static MutableComponent unplacedLine(AnniSnapshot snapshot) {
        return Component.literal(
                        "You're not yet on the placement queue and " + rsvpClause(snapshot) + "!")
                .withStyle(ChatFormatting.GRAY);
    }

    /** The player's RSVP or attendance notice as a clause: "are hard RSVP'd", "are walking in
     *  late", "have not RSVP'd". A notice value this version doesn't know gives "have an
     *  unrecognised RSVP". */
    private static String rsvpClause(AnniSnapshot snapshot) {
        AnniSnapshot.Rsvp rsvp = snapshot.rsvp();
        AnniSnapshot.Attendance attendance = snapshot.attendance();
        String noticeKey = null;
        if (rsvp != null && rsvp.notice() != null && !rsvp.revoked()) {
            noticeKey = rsvp.notice();
        } else if (attendance != null && attendance.noticeEffective() != null) {
            noticeKey = attendance.noticeEffective();
        }
        if (noticeKey == null) return "have not RSVP'd";
        switch (noticeKey.toLowerCase(Locale.ROOT)) {
            case "hard":
            case "rsvp_hard":
                return "are hard RSVP'd";
            case "soft":
            case "rsvp_soft":
                return "are soft RSVP'd";
            case "attend_early":
            case "walkin":
            case "walk_in":
                return "are walking in early";
            case "attend_late":
            case "late":
                return "are walking in late";
            default:
                return "have an unrecognised RSVP";
        }
    }

    /** "7.2h" down to 0.1h, then "5m 30s", then "42s". Not the ladder of
     *  {@link AnniCommandRenderer#appendCountdown}, which shows hours and minutes. */
    private static String formatHours(long seconds) {
        if (seconds <= 0) return "now";
        double hours = seconds / 3600.0;
        if (hours >= 0.1) {
            return String.format(Locale.ROOT, "%.1fh", hours);
        }
        long minutes = seconds / 60L;
        if (minutes >= 1L) {
            return String.format(Locale.ROOT, "%dm %02ds", minutes, seconds % 60L);
        }
        return seconds + "s";
    }
}
