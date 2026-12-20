package org.wynnvets.mwe.anni.render;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Util;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.mwe.anni.outline.AnniOutlinePalette;
import org.wynnvets.mwe.anni.state.AnniSnapshot;

/**
 * Widgets and colours shared by {@code /wv anni} and the world-join anni-motd. Each method returns
 * one segment, which the renderers put together into lines.
 *
 * <p>With {@link VetsConfigKeys#VETS_ANNI_SHOW_HOVER_DETAILS} off the widgets lose their tooltips
 * but keep their click actions.</p>
 */
public final class AnniHoverBuilder {

    /** Anchor URL for the anni gameplay docs, used when a role entry
     *  lacks an explicit {@code url}. The role-specific anchors (e.g.
     *  {@code #tank}) come from the snapshot. */
    public static final String DOCS_ANNI_BASE = "https://www.wynnvets.org/docs/guild/anni/";

    public static final String DOCS_PREPARING = DOCS_ANNI_BASE + "#preparing";
    public static final String DOCS_ATTENDING = DOCS_ANNI_BASE + "#attending";
    public static final String DOCS_EVENT_GAMEPLAY = DOCS_ANNI_BASE + "#event-gameplay";

    private AnniHoverBuilder() {}

    // ── Colour tokens ───────────────────────────────────────────────────

    /** The role's colour in chat, from {@link
     *  org.wynnvets.mwe.anni.outline.AnniOutlinePalette#chatFormattingForRole AnniOutlinePalette},
     *  so chat and the player outlines agree. The boss bar has its own table. */
    public static ChatFormatting roleColor(String role) {
        return AnniOutlinePalette.chatFormattingForRole(role);
    }

    /** The colour of an RSVP or attendance notice in chat: hard RSVP aqua, soft RSVP green, walk-in
     *  early yellow, walk-in late red, and no notice or an unknown one gray. The boss bar's
     *  {@code rsvpChip} uses the same colours.
     *
     *  <p>The server sends a notice in two spellings, and both arrive here:
     *  {@code attendance.notice_effective} as {@code rsvp_hard}, {@code rsvp_soft},
     *  {@code attend_early} or {@code attend_late}, and {@code rsvp.notice} as a bare {@code hard}
     *  or {@code soft}. It never sends {@code walkin}, {@code walk_in} or {@code late}; those arms
     *  are defensive.</p> */
    public static ChatFormatting noticeColor(String noticeEffective) {
        if (noticeEffective == null) return ChatFormatting.GRAY;
        switch (noticeEffective.toLowerCase(Locale.ROOT)) {
            case "rsvp_hard":
            case "hard":
                return ChatFormatting.AQUA;
            case "rsvp_soft":
            case "soft":
                return ChatFormatting.GREEN;
            case "attend_early":
            case "walkin":
            case "walk_in":
                return ChatFormatting.YELLOW;
            case "attend_late":
            case "late":
                return ChatFormatting.RED;
            default:
                return ChatFormatting.GRAY;
        }
    }

    /** Attendance band → colour ramp:
     *  band 1 (worst) → DARK_RED, ..., band 6 (best) → GREEN.
     *  Mirrors the dashboard's general-module bottom bar. */
    public static ChatFormatting bandColor(int band) {
        switch (band) {
            case 6:
                return ChatFormatting.GREEN;
            case 5:
                return ChatFormatting.DARK_GREEN;
            case 4:
                return ChatFormatting.YELLOW;
            case 3:
                return ChatFormatting.GOLD;
            case 2:
                return ChatFormatting.RED;
            case 1:
                return ChatFormatting.DARK_RED;
            default:
                return ChatFormatting.GRAY;
        }
    }

    // ── Component widgets ───────────────────────────────────────────────

    /** The {@code Eligible Roles} label, then one {@link #roleChip(AnniSnapshot.RoleEntry) role
     *  chip} per entry. Used by the not-announced and the announced render alike. */
    static MutableComponent eligibleRolesLine(List<AnniSnapshot.RoleEntry> roles) {
        MutableComponent line = label("Eligible Roles", ChatFormatting.GRAY);
        boolean first = true;
        for (AnniSnapshot.RoleEntry role : roles) {
            if (!first) {
                line.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));
            }
            line.append(roleChip(role));
            first = false;
        }
        return line;
    }

    /** Role chip — coloured role label, clickable to its docs anchor,
     *  hover-describing the role title. */
    public static MutableComponent roleChip(AnniSnapshot.RoleEntry role) {
        return roleChip(role.role(), role.title(), role.url());
    }

    /** Role chip from a bare role code, for callers without an {@link AnniSnapshot.RoleEntry}. A
     *  null {@code title} means no tooltip, and a null {@code url} the general gameplay docs. */
    public static MutableComponent roleChip(String roleCode, String title, String url) {
        String display = displayRole(roleCode);
        String href = (url != null && !url.isEmpty()) ? url : DOCS_EVENT_GAMEPLAY;
        Style style =
                Style.EMPTY
                        .withColor(roleColor(roleCode))
                        .withBold(true)
                        .withClickEvent(safeOpenUrl(href));
        if (showHovers() && title != null && !title.isEmpty()) {
            style =
                    style.withHoverEvent(
                            new HoverEvent.ShowText(
                                    Component.literal(title + "\n")
                                            .withStyle(ChatFormatting.WHITE)
                                            .append(
                                                    Component.literal(
                                                                    "Click to open the role guide.")
                                                            .withStyle(ChatFormatting.GRAY))));
        }
        return Component.literal(display).withStyle(style);
    }

    /** The role's display name in the player's {@link VetsConfigKeys#VETS_ANNI_ROLE_STYLE}. A code
     *  the style doesn't know comes back upper-cased, so a new server role still shows. */
    public static String displayRole(String roleCode) {
        if (roleCode == null || roleCode.isEmpty()) return "?";
        String upper = roleCode.toUpperCase(Locale.ROOT);
        String style = VetsConfig.getString(VetsConfigKeys.VETS_ANNI_ROLE_STYLE);
        if (style == null) style = "descriptive";
        switch (style) {
            case "short":
                switch (upper) {
                    case "TANK":
                        return "TANK";
                    case "HEAL":
                    case "HEALER":
                        return "HEAL";
                    case "PRIMARY":
                        return "PRIM";
                    case "SECONDARY":
                        return "SUNK";
                    case "TERTIARY":
                        return "MOBK";
                    case "FILL":
                        return "FILL";
                    default:
                        return upper;
                }
            case "formal":
                switch (upper) {
                    case "TANK":
                        return "TANK";
                    case "HEAL":
                    case "HEALER":
                        return "HEALER";
                    case "PRIMARY":
                        return "PRIMARY";
                    case "SECONDARY":
                        return "SECONDARY";
                    case "TERTIARY":
                        return "TERTIARY";
                    case "FILL":
                        return "FILL";
                    default:
                        return upper;
                }
            case "descriptive":
            default:
                switch (upper) {
                    case "TANK":
                        return "TANK";
                    case "HEAL":
                    case "HEALER":
                        return "HEALER";
                    case "PRIMARY":
                        return "BOSSKILL";
                    case "SECONDARY":
                        return "SUNKILL";
                    case "TERTIARY":
                        return "MOBKILL";
                    case "FILL":
                        return "FILL";
                    default:
                        return upper;
                }
        }
    }

    /** RSVP badge — short coloured pill describing the user's current
     *  RSVP / attendance notice. */
    public static MutableComponent rsvpBadge(
            AnniSnapshot.Rsvp rsvp, AnniSnapshot.Attendance attendance) {
        String noticeKey = null;
        if (rsvp != null && rsvp.notice() != null && !rsvp.revoked()) {
            noticeKey = rsvp.notice();
        } else if (attendance != null && attendance.noticeEffective() != null) {
            noticeKey = attendance.noticeEffective();
        }
        // Spelled out; the boss bar has its own short forms (VetsBossBarContentBuilder.rsvpChip).
        String label;
        // A walk-in has no RSVP either, so both walk-ins share RSVP-NONE with the
        // no-notice case; noticeColor tells the three apart.
        if (noticeKey == null) {
            label = "RSVP-NONE";
        } else {
            switch (noticeKey.toLowerCase(Locale.ROOT)) {
                case "hard":
                case "rsvp_hard":
                    label = "RSVP-HARD";
                    break;
                case "soft":
                case "rsvp_soft":
                    label = "RSVP-SOFT";
                    break;
                case "attend_early":
                case "walkin":
                case "walk_in":
                case "attend_late":
                case "late":
                    label = "RSVP-NONE";
                    break;
                default:
                    label = noticeKey.toUpperCase(Locale.ROOT);
            }
        }
        ChatFormatting color = noticeKey == null ? ChatFormatting.GRAY : noticeColor(noticeKey);
        Style style = Style.EMPTY.withColor(color).withBold(true);
        if (showHovers()) {
            String hoverBody =
                    noticeKey == null
                            ? "You haven't RSVP'd to this anni.\nClick to open the RSVP guide."
                            : "Effective notice: " + noticeKey + "\nClick to open the RSVP guide.";
            style =
                    style.withHoverEvent(
                                    new HoverEvent.ShowText(
                                            Component.literal(hoverBody)
                                                    .withStyle(ChatFormatting.GRAY)))
                            .withClickEvent(safeOpenUrl(DOCS_ATTENDING));
        } else {
            style = style.withClickEvent(safeOpenUrl(DOCS_ATTENDING));
        }
        return Component.literal(label).withStyle(style);
    }

    /** Attendance bar — visual representation of band 1-6 plus the label. */
    public static MutableComponent attendanceBar(AnniSnapshot.Attendance attendance) {
        if (attendance == null) {
            return Component.literal("attendance: unknown").withStyle(ChatFormatting.GRAY);
        }
        int band = attendance.band();
        if (band < 1) band = 1;
        if (band > 6) band = 6;
        ChatFormatting fill = bandColor(band);
        StringBuilder bar = new StringBuilder();
        for (int i = 1; i <= 6; i++) {
            bar.append(i <= band ? "█" : "░");
        }
        Style barStyle = Style.EMPTY.withColor(fill);
        if (showHovers()) {
            String hover =
                    "Band "
                            + band
                            + "/6"
                            + (attendance.label() != null ? " - " + attendance.label() : "")
                            + "\nMirrors the anni.wynnvets.org/me attendance bar.";
            barStyle =
                    barStyle.withHoverEvent(
                            new HoverEvent.ShowText(
                                    Component.literal(hover).withStyle(ChatFormatting.GRAY)));
        }
        MutableComponent label =
                Component.literal(
                                attendance.label() != null ? attendance.label() : ("band " + band))
                        .withStyle(fill);
        return Component.literal("[")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(bar.toString()).withStyle(barStyle))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY))
                .append(label);
    }

    /** Coloured world chip — defaults to "TBD" when null. */
    public static MutableComponent partyWorldChip(String world) {
        if (world == null || world.isEmpty()) {
            return Component.literal("TBD").withStyle(ChatFormatting.GRAY);
        }
        Style style = Style.EMPTY.withColor(ChatFormatting.AQUA).withBold(true);
        if (showHovers()) {
            style =
                    style.withHoverEvent(
                            new HoverEvent.ShowText(
                                    Component.literal(
                                                    "Party world assignment.\nFlashes until you join it.")
                                            .withStyle(ChatFormatting.GRAY)));
        }
        return Component.literal(world).withStyle(style);
    }

    /** Party chip, "Party 3", with the host and member count in its tooltip. */
    public static MutableComponent partyOrdinalChip(AnniSnapshot.Party party) {
        if (party == null) {
            return Component.literal("TBD").withStyle(ChatFormatting.GRAY);
        }
        String label = "Party " + party.ordinal();
        Style style = Style.EMPTY.withColor(ChatFormatting.YELLOW).withBold(true);
        if (showHovers()) {
            MutableComponent hover =
                    Component.literal(label + "\n").withStyle(ChatFormatting.WHITE);
            if (party.host() != null && party.host().username() != null) {
                hover.append(
                        Component.literal("Host: " + party.host().username() + "\n")
                                .withStyle(ChatFormatting.GRAY));
            }
            if (party.members() != null && !party.members().isEmpty()) {
                hover.append(
                        Component.literal(party.members().size() + " members assigned")
                                .withStyle(ChatFormatting.GRAY));
            }
            style = style.withHoverEvent(new HoverEvent.ShowText(hover));
        }
        return Component.literal(label).withStyle(style);
    }

    /** Clickable link decorated with hover text. */
    public static MutableComponent linkBadge(
            String text, String url, String hover, ChatFormatting color) {
        Style style =
                Style.EMPTY.withColor(color).withUnderlined(true).withClickEvent(safeOpenUrl(url));
        if (showHovers() && hover != null) {
            style =
                    style.withHoverEvent(
                            new HoverEvent.ShowText(
                                    Component.literal(hover).withStyle(ChatFormatting.GRAY)));
        }
        return Component.literal(text).withStyle(style);
    }

    // ── Internals ───────────────────────────────────────────────────────

    private static boolean showHovers() {
        return VetsConfig.get(VetsConfigKeys.VETS_ANNI_SHOW_HOVER_DETAILS);
    }

    /** A click on a URL from the snapshot: only a web link, by the test Minecraft puts to the
     *  links it decodes itself, as it puts none to one a mod builds. Anything else falls back to
     *  the anni docs root. */
    // Package-private for unit tests. See AnniHoverBuilderTest.
    static ClickEvent.OpenUrl safeOpenUrl(String raw) {
        try {
            return new ClickEvent.OpenUrl(Util.parseAndValidateUntrustedUri(raw));
        } catch (Exception e) {
            return new ClickEvent.OpenUrl(URI.create(DOCS_ANNI_BASE));
        }
    }

    // ── Line labels ─────────────────────────────────────────────────────

    static MutableComponent label(String text, ChatFormatting color) {
        return Component.literal(text + ": ").withStyle(color);
    }
}
