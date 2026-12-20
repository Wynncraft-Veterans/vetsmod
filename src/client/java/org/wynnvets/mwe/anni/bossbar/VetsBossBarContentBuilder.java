package org.wynnvets.mwe.anni.bossbar;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.BossEvent;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.zone.AnniZone;

/**
 * Text and colour of the synthetic vets-anni boss bar.
 *
 * <p>{@link #build} returns one of these, or {@code null} to take the bar down (no snapshot, or the
 * T-20s gate):</p>
 * <ul>
 *   <li><b>Countdown</b>, from T-5m while the player is inside the anni zone:
 *       {@code &3anni.wynnvets.org&8: &cANNI IN &f&lAAs&8 | &d&l&nSCROLLS IN BBs&d!}</li>
 *   <li><b>Assigned</b>, when {@link #isAssigned} holds:
 *       {@code &3anni.wynnvets.org&8: &7Role: <ROLE>&8 | &7Party <N>&8 | &7World: <W>}, with a grey
 *       {@code TBD} for each value the board hasn't filled. A player registered for a specific role
 *       but not yet placed sees three of them, as intended: they have committed to a slot.</li>
 *   <li><b>Seeking</b>, otherwise:
 *       {@code &3&nanni.wynnvets.org &8(&f&l<XX>&7mins&8) &7| <RSVP> &7for <FILL|CORE>}. A player
 *       the board will not assign gets
 *       {@code &3anni.wynnvets.org&8: &7You won't be assigned} instead.</li>
 * </ul>
 *
 * <p>The role, party, world and RSVP chips pulse an underline while {@link FlashTracker} says they
 * are flashing. No I/O, but not a pure function of its arguments either: the zone check reads
 * {@link AnniZone}'s cached discs, and the pulse reads the clock.</p>
 */
public final class VetsBossBarContentBuilder {

    /** From this many seconds before the anni {@link #build} returns {@code null}, which leaves the
     *  space to Wynntils' anni health bar. Also the offset from anni time to scroll time: scrolls
     *  happen this many seconds before the start. Change it together with
     *  {@link VetsBossBarManager}'s {@code DROP_DEAD_SECONDS_BEFORE_ANNI}, which explains why. */
    private static final long T_MINUS_20_GATE_SECONDS = 20L;

    /** Switch to the countdown variant this many seconds before anni. The spec says 2 minutes; the
     *  user chose 5. */
    private static final long COUNTDOWN_THRESHOLD_SECONDS = 5L * 60L;

    /** The countdown variant shows "SCROLLS IN XXXs" once scrolls are this many seconds away or
     *  less, and "Get ready for scrolls!" before that. */
    private static final long SCROLL_COUNTDOWN_START_SECONDS = 70L;

    private VetsBossBarContentBuilder() {}

    /**
     * The bar's colour, which mirrors the "Attendance Chance" pill on {@code /wv anni}:
     * <ul>
     *   <li>board state {@code party} → PURPLE</li>
     *   <li>board state {@code wont_assign} → RED</li>
     *   <li>otherwise by {@link AnniSnapshot.Attendance#band()}: 1-2 RED, 3-4 YELLOW, 5-6
     *       GREEN</li>
     *   <li>no snapshot or no band → PURPLE</li>
     * </ul>
     *
     * <p>Never PINK: Wynncraft's resource pack makes that bar's texture transparent. See
     * {@code .claude/vetsmod_mwe_anni.md}, "Bar colour: never PINK".</p>
     */
    public static BossEvent.BossBarColor colorFor(AnniSnapshot snapshot) {
        if (snapshot == null) return BossEvent.BossBarColor.PURPLE;
        AnniSnapshot.Board board = snapshot.board();
        String state =
                (board != null && board.state() != null)
                        ? board.state().toLowerCase(Locale.ROOT)
                        : null;
        // Not PINK, the nearer match to the pill; see the Javadoc.
        if ("party".equals(state)) return BossEvent.BossBarColor.PURPLE;
        if ("wont_assign".equals(state)) return BossEvent.BossBarColor.RED;
        AnniSnapshot.Attendance att = snapshot.attendance();
        if (att != null && att.band() > 0) {
            return bandToBarColor(att.band());
        }
        return BossEvent.BossBarColor.PURPLE;
    }

    private static BossEvent.BossBarColor bandToBarColor(int band) {
        if (band <= 2) return BossEvent.BossBarColor.RED; // dark_red / red
        if (band <= 4) return BossEvent.BossBarColor.YELLOW; // gold / yellow
        return BossEvent.BossBarColor.GREEN; // dark_green / green
    }

    /**
     * Build the boss-bar name component for the current tick.
     *
     * @param snapshot         the latest {@link AnniSnapshot}, or {@code null}.
     * @param secondsUntilAnni seconds until {@code event.stamp_epoch}
     *                         (may be negative if the stamp is past).
     * @param playerX          player block-X for zone test.
     * @param playerZ          player block-Z for zone test.
     * @return the styled name component, or {@code null} if the boss
     *         bar should not be shown this tick.
     */
    public static MutableComponent build(
            AnniSnapshot snapshot, long secondsUntilAnni, double playerX, double playerZ) {
        if (snapshot == null) return null;

        // T-20s gate; VetsBossBarManager has its own.
        if (secondsUntilAnni <= T_MINUS_20_GATE_SECONDS) {
            return null;
        }

        // T-5m + in-zone → countdown variant.
        if (secondsUntilAnni <= COUNTDOWN_THRESHOLD_SECONDS
                && AnniZone.isInZone(playerX, playerZ)) {
            return buildCountdown(secondsUntilAnni);
        }

        if (isAssigned(snapshot)) {
            return buildAssigned(snapshot);
        }
        return buildSeeking(snapshot, secondsUntilAnni);
    }

    // ── State predicates ────────────────────────────────────────────────

    /** Whether the player has a place: a party or a role on the board, or a registration for any
     *  specific (non-FILL) role. */
    private static boolean isAssigned(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        if (board != null) {
            if (board.party() != null) return true;
            if (board.role() != null) return true;
        }
        AnniSnapshot.Registration reg = snapshot.registration();
        if (reg != null && !reg.roles().isEmpty()) {
            for (AnniSnapshot.RoleEntry r : reg.roles()) {
                if (r.role() != null && !"FILL".equalsIgnoreCase(r.role())) {
                    return true; // specific role = committed CORE slot
                }
            }
        }
        return false;
    }

    // ── Variant: countdown (T-5m → T-20s) ───────────────────────────────

    /** {@code AA} is the seconds to the anni and {@code BB} the seconds to the scrolls,
     *  {@link #T_MINUS_20_GATE_SECONDS} earlier; both are zero-padded to 3 digits. Until
     *  {@link #SCROLL_COUNTDOWN_START_SECONDS} the right half is an italic
     *  {@code &d&oGet ready for scrolls!} instead. */
    private static MutableComponent buildCountdown(long secondsUntilAnni) {
        long anniSecs = Math.max(0, secondsUntilAnni);
        long scrollSecs = Math.max(0, anniSecs - T_MINUS_20_GATE_SECONDS);

        MutableComponent out =
                Component.literal("anni.wynnvets.org")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_AQUA));
        out.append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY));
        out.append(Component.literal("ANNI IN ").withStyle(ChatFormatting.RED));
        out.append(
                Component.literal(format3(anniSecs) + "s")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withBold(true)));
        out.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));

        if (scrollSecs <= SCROLL_COUNTDOWN_START_SECONDS) {
            Style scrollStyle =
                    Style.EMPTY
                            .withColor(ChatFormatting.LIGHT_PURPLE)
                            .withBold(true)
                            .withUnderlined(true);
            out.append(
                    Component.literal("SCROLLS IN " + format3(scrollSecs) + "s")
                            .withStyle(scrollStyle));
            out.append(
                    Component.literal("!")
                            .withStyle(Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE)));
        } else {
            Style readyStyle = Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE).withItalic(true);
            out.append(Component.literal("Get ready for scrolls!").withStyle(readyStyle));
        }
        return out;
    }

    // ── Variant: assigned (Role | Party | World) ────────────────────────

    /** Role | Party | World. The link leaves out the spec's {@code /me} path to save room. */
    private static MutableComponent buildAssigned(AnniSnapshot snapshot) {
        MutableComponent out =
                Component.literal("anni.wynnvets.org")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_AQUA));
        out.append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY));

        // Role
        out.append(Component.literal("Role: ").withStyle(ChatFormatting.GRAY));
        out.append(roleChip(snapshot));
        out.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));

        // Party
        out.append(Component.literal("Party ").withStyle(ChatFormatting.GRAY));
        out.append(partyChip(snapshot));
        out.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));

        // World
        out.append(Component.literal("World: ").withStyle(ChatFormatting.GRAY));
        out.append(worldChip(snapshot));
        return out;
    }

    private static MutableComponent roleChip(AnniSnapshot snapshot) {
        String roleCode = resolveRoleCode(snapshot);
        if (roleCode == null) {
            return Component.literal("TBD").withStyle(ChatFormatting.GRAY);
        }
        String shortLabel = toShortLabel(roleCode);
        Style style = Style.EMPTY.withColor(roleColor(roleCode)).withBold(true);
        style = FlashTracker.styleFor("role", style);
        return Component.literal(shortLabel).withStyle(style);
    }

    private static MutableComponent partyChip(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        Integer ordinal = (board != null && board.party() != null) ? board.party().ordinal() : null;
        if (ordinal == null || ordinal <= 0) {
            return Component.literal("TBD").withStyle(ChatFormatting.GRAY);
        }
        Style style = Style.EMPTY.withColor(ChatFormatting.YELLOW).withBold(true);
        style = FlashTracker.styleFor("party", style);
        return Component.literal(Integer.toString(ordinal)).withStyle(style);
    }

    private static MutableComponent worldChip(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        String world = (board != null && board.party() != null) ? board.party().world() : null;
        if (world == null || world.isEmpty()) {
            return Component.literal("TBD").withStyle(ChatFormatting.GRAY);
        }
        Style style = Style.EMPTY.withColor(ChatFormatting.AQUA).withBold(true);
        style = FlashTracker.styleFor("world", style);
        return Component.literal(world).withStyle(style);
    }

    // ── Variant: seeking ────────────────────────────────────────────────

    /** The seeking bar, or the won't-be-assigned line. Reached only when {@link #isAssigned} is
     *  false, so a registered player who is sitting out keeps the assigned variant's TBD bar. */
    private static MutableComponent buildSeeking(AnniSnapshot snapshot, long secondsUntilAnni) {
        AnniSnapshot.Board board = snapshot.board();
        if (board != null && "wont_assign".equalsIgnoreCase(board.state())) {
            return buildWontAssign();
        }
        MutableComponent out = Component.empty();

        // Link badge
        out.append(
                Component.literal("anni.wynnvets.org")
                        .withStyle(
                                Style.EMPTY
                                        .withColor(ChatFormatting.DARK_AQUA)
                                        .withUnderlined(true)));

        // Minutes remaining (ceil), in brackets
        long minutes = Math.max(1, (secondsUntilAnni + 59) / 60);
        out.append(Component.literal(" (").withStyle(ChatFormatting.DARK_GRAY));
        out.append(
                Component.literal(Long.toString(minutes))
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withBold(true)));
        out.append(Component.literal(minutesUnit(minutes)).withStyle(ChatFormatting.GRAY));
        out.append(Component.literal(")").withStyle(ChatFormatting.DARK_GRAY));
        out.append(Component.literal(" | ").withStyle(ChatFormatting.GRAY));

        // HrdRSVP / SftRSVP / NotRSVP chip
        out.append(rsvpChip(snapshot));
        out.append(Component.literal(" for ").withStyle(ChatFormatting.GRAY));

        // CORE / FILL slot chip
        out.append(slotChip(snapshot));
        return out;
    }

    /** {@code "min"} for one minute, {@code "mins"} otherwise. */
    // Package-private for unit tests. See VetsBossBarContentBuilderTest.
    static String minutesUnit(long minutes) {
        return minutes == 1 ? "min" : "mins";
    }

    /** Leaves out the board's {@code wont_reason}, which the bar has no room for; chat shows it. */
    private static MutableComponent buildWontAssign() {
        MutableComponent out =
                Component.literal("anni.wynnvets.org")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_AQUA));
        out.append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY));
        out.append(Component.literal("You won't be assigned").withStyle(ChatFormatting.GRAY));
        return out;
    }

    private static MutableComponent rsvpChip(AnniSnapshot snapshot) {
        // Prefer the RSVP itself, then the attendance block's effective notice. The server spells
        // the same states differently in each: a bare "hard"/"soft" in rsvp.notice, the raw enum
        // value in attendance.notice_effective. A walk-in has no RSVP either, so it shares the
        // NotRSVP label with "no notice from either block", and the colour tells them apart. The
        // colours are chat's (AnniHoverBuilder.noticeColor).
        AnniSnapshot.Rsvp rsvp = snapshot.rsvp();
        String notice = (rsvp != null && !rsvp.revoked()) ? rsvp.notice() : null;
        if (notice == null) {
            AnniSnapshot.Attendance att = snapshot.attendance();
            if (att != null) notice = att.noticeEffective();
        }

        String label;
        ChatFormatting color;
        if (notice == null) {
            label = "NotRSVP";
            color = ChatFormatting.GRAY;
        } else {
            switch (notice.toLowerCase(Locale.ROOT)) {
                case "hard", "rsvp_hard":
                    label = "HrdRSVP";
                    color = ChatFormatting.AQUA;
                    break;
                case "soft", "rsvp_soft":
                    label = "SftRSVP";
                    color = ChatFormatting.GREEN;
                    break;
                case "attend_early":
                    label = "NotRSVP";
                    color = ChatFormatting.YELLOW;
                    break;
                case "attend_late":
                    label = "NotRSVP";
                    color = ChatFormatting.RED;
                    break;
                default:
                    label = notice.toUpperCase(Locale.ROOT);
                    color = ChatFormatting.GRAY;
            }
        }
        Style style = Style.EMPTY.withColor(color).withBold(true);
        style = FlashTracker.styleFor("rsvp", style);
        return Component.literal(label).withStyle(style);
    }

    private static MutableComponent slotChip(AnniSnapshot snapshot) {
        // CORE for a specific (non-FILL) registered role. isAssigned already sends such a player
        // to the assigned variant, so in practice this says FILL.
        AnniSnapshot.Registration reg = snapshot.registration();
        boolean core = false;
        if (reg != null) {
            for (AnniSnapshot.RoleEntry r : reg.roles()) {
                if (r.role() != null && !"FILL".equalsIgnoreCase(r.role())) {
                    core = true;
                    break;
                }
            }
        }
        if (core) {
            return Component.literal("CORE").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN));
        }
        return Component.literal("FILL").withStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW));
    }

    // ── Role label / colour helpers ─────────────────────────────────────

    /** The role the board has assigned, or {@code null}. Never falls back to
     *  {@code registration.roles}: those are the roles a player could take, and showing one
     *  would say they have it. */
    private static String resolveRoleCode(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        if (board != null && board.role() != null && !board.role().isEmpty()) {
            return board.role();
        }
        return null;
    }

    /** The bar's four-letter codes, which also accept the snapshot's and the descriptive
     *  spellings. The bar always uses these; {@code vetsAnniRoleStyle} is for chat only. */
    private static String toShortLabel(String roleCode) {
        switch (roleCode.toUpperCase(Locale.ROOT)) {
            case "TANK":
                return "TANK";
            case "HEAL":
            case "HEALER":
                return "HEAL";
            case "PRIMARY":
            case "BOSSKILL":
            case "PRIM":
                return "PRIM";
            case "SECONDARY":
            case "SUNKILL":
            case "SUNK":
                return "SUNK";
            case "TERTIARY":
            case "MOBKILL":
            case "MOBK":
                return "MOBK";
            case "FILL":
                return "FILL";
            default:
                return roleCode.toUpperCase(Locale.ROOT);
        }
    }

    /** The bar's own role colours, from the spec. They differ from
     *  {@link org.wynnvets.mwe.anni.outline.AnniOutlinePalette AnniOutlinePalette}'s on purpose. */
    private static ChatFormatting roleColor(String roleCode) {
        switch (roleCode.toUpperCase(Locale.ROOT)) {
            case "TANK":
                return ChatFormatting.BLUE; // &9
            case "HEAL":
            case "HEALER":
                return ChatFormatting.GREEN; // &a
            case "PRIMARY":
            case "BOSSKILL":
            case "PRIM":
                return ChatFormatting.RED; // &c
            case "SECONDARY":
            case "SUNKILL":
            case "SUNK":
                return ChatFormatting.YELLOW; // &e
            case "TERTIARY":
            case "MOBKILL":
            case "MOBK":
                return ChatFormatting.LIGHT_PURPLE; // &d
            case "FILL":
                return ChatFormatting.DARK_AQUA; // &3
            default:
                return ChatFormatting.GRAY;
        }
    }

    private static String format3(long n) {
        if (n < 0) n = 0;
        if (n > 999) return Long.toString(n);
        return String.format("%03d", n);
    }
}
