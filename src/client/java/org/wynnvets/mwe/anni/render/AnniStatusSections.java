package org.wynnvets.mwe.anni.render;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.mwe.anni.state.AnniSnapshot;

/**
 * The status lines of the announced {@code /wv anni} body: the eligible or assigned role, the RSVP
 * type and its upgrade prompt, the attendance chance and the party assignment.
 *
 * <p>The {@code [Hard]}/{@code [Soft]} upgrade prompt shows only while the player has no RSVP and
 * the anni is more than {@link AnniCommandRenderer#TWO_HOURS_SECONDS} away, so inside two hours
 * the same lines render without it.</p>
 */
final class AnniStatusSections {

    private AnniStatusSections() {}

    /** "Assigned Role: TANK", which replaces the registration line for a player in a party. */
    static MutableComponent assignedRoleSection(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        String roleCode = board != null ? board.role() : null;
        if (roleCode == null && board != null && board.party() != null) {
            roleCode = findOwnRole(board.party(), snapshot.mcUuid());
        }
        MutableComponent line = AnniHoverBuilder.label("Assigned Role", ChatFormatting.GRAY);
        if (roleCode != null) {
            line.append(roleChipFor(snapshot, roleCode));
        } else {
            line.append(Component.literal("TBD").withStyle(ChatFormatting.GRAY));
        }
        return line;
    }

    /** The "Eligible Roles" line: the role chips, a fill-only note (a shape vets-anni does not
     *  send today), or a register-now nudge. */
    static MutableComponent registrationSection(AnniSnapshot snapshot) {
        AnniSnapshot.Registration reg = snapshot.registration();
        if (reg == null || !reg.registered()) {
            return AnniHoverBuilder.label("Eligible Roles", ChatFormatting.GRAY)
                    .append(Component.literal("no roles chosen  ").withStyle(ChatFormatting.YELLOW))
                    .append(
                            AnniHoverBuilder.linkBadge(
                                    "[register]",
                                    AnniHoverBuilder.DOCS_PREPARING,
                                    "Open anni.wynnvets.org/me preparation guide",
                                    ChatFormatting.AQUA));
        }
        if (reg.roles().isEmpty()) {
            return AnniHoverBuilder.label("Eligible Roles", ChatFormatting.GRAY)
                    .append(
                            Component.literal(AnniHoverBuilder.displayRole("FILL") + " only")
                                    .withStyle(ChatFormatting.WHITE))
                    .append(
                            Component.literal(" - fill role assumed; specialise on ")
                                    .withStyle(ChatFormatting.GRAY))
                    .append(
                            AnniHoverBuilder.linkBadge(
                                    "anni.wynnvets.org/me",
                                    "https://anni.wynnvets.org/me",
                                    "Open your roles dashboard",
                                    ChatFormatting.AQUA));
        }
        return AnniHoverBuilder.eligibleRolesLine(reg.roles());
    }

    /** The RSVP badge and, for a player without an RSVP more than 2 hours before the anni, the
     *  {@code [Hard]} {@code [Soft]} prompt. vets-anni accepts an RSVP until T-90m, so between
     *  T-2h and T-90m one is still possible but no longer suggested. */
    static MutableComponent rsvpSection(AnniSnapshot snapshot, long secondsUntil) {
        MutableComponent line =
                AnniHoverBuilder.label("RSVP Type", ChatFormatting.GRAY)
                        .append(AnniHoverBuilder.rsvpBadge(snapshot.rsvp(), snapshot.attendance()));

        boolean rsvped =
                snapshot.rsvp() != null
                        && snapshot.rsvp().notice() != null
                        && !snapshot.rsvp().revoked();
        boolean farOut = secondsUntil > AnniCommandRenderer.TWO_HOURS_SECONDS;
        if (!rsvped && farOut) {
            line.append(Component.literal(" "));
            line.append(rsvpUpgradePrompt());
        }
        return line;
    }

    /** The upgrade prompt, {@code &7(Change? &3[&bHard&3] &2[&aSoft&2]&7)}. Each button, brackets
     *  included, suggests its command. */
    // Package-private for unit tests. See AnniStatusSectionsTest.
    static MutableComponent rsvpUpgradePrompt() {
        Style gray = Style.EMPTY.withColor(ChatFormatting.GRAY);

        MutableComponent out = Component.literal("").withStyle(gray);
        out.append(Component.literal("(Change? ").withStyle(gray));
        out.append(
                rsvpUpgradeButton(
                        "Hard",
                        ChatFormatting.DARK_AQUA,
                        ChatFormatting.AQUA,
                        "/wv anni rsvp hard",
                        "HRSVP - confirms you WILL be there.\n"
                                + "Requirement: arrive at least 20 mins before anni"
                                + " starts, or your slot may be reassigned to a walk-in.\n"
                                + "Click to suggest /wv anni rsvp hard."));
        out.append(Component.literal(" ").withStyle(gray));
        out.append(
                rsvpUpgradeButton(
                        "Soft",
                        ChatFormatting.DARK_GREEN,
                        ChatFormatting.GREEN,
                        "/wv anni rsvp soft",
                        "SRSVP - confirms you'll PROBABLY be there.\n"
                                + "Requirement: arrive at least 40 mins before anni"
                                + " starts, or your slot may be reassigned.\n"
                                + "Click to suggest /wv anni rsvp soft."));
        out.append(Component.literal(")").withStyle(gray));
        return out;
    }

    /** One {@code [Label]} button. Click and hover sit on the parent, so they work on the brackets
     *  as well as on the label. */
    private static MutableComponent rsvpUpgradeButton(
            String label,
            ChatFormatting bracketColor,
            ChatFormatting labelColor,
            String command,
            String hoverText) {
        Style parentStyle =
                Style.EMPTY
                        .withClickEvent(new ClickEvent.SuggestCommand(command))
                        .withHoverEvent(
                                new HoverEvent.ShowText(
                                        Component.literal(hoverText)
                                                .withStyle(ChatFormatting.GRAY)));
        MutableComponent btn = Component.literal("").withStyle(parentStyle);
        btn.append(Component.literal("[").withStyle(bracketColor));
        btn.append(Component.literal(label).withStyle(labelColor));
        btn.append(Component.literal("]").withStyle(bracketColor));
        return btn;
    }

    /** The attendance chance. Only an unassigned player has a real one; {@code party} shows
     *  "ASSIGNED" and {@code wont_assign} "COULD NOT ASSIGN". {@code null} for any other state, so
     *  the caller drops the line. */
    static MutableComponent attendanceSection(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        String state =
                board == null || board.state() == null
                        ? null
                        : board.state().toLowerCase(Locale.ROOT);
        if (state == null) return null;
        switch (state) {
            case "party":
                return AnniHoverBuilder.label("Attendance Chance", ChatFormatting.GRAY)
                        .append(
                                Component.literal("ASSIGNED")
                                        .withStyle(
                                                ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            case "wont_assign":
                return AnniHoverBuilder.label("Attendance Chance", ChatFormatting.GRAY)
                        .append(
                                Component.literal("COULD NOT ASSIGN")
                                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            case "unassigned":
                return AnniHoverBuilder.label("Attendance Chance", ChatFormatting.GRAY)
                        .append(AnniHoverBuilder.attendanceBar(snapshot.attendance()));
            default:
                return null;
        }
    }

    /** Board state — different forms for "unplaced", "unassigned",
     *  "wont_assign", "party". */
    static MutableComponent boardSection(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        if (board == null || board.state() == null) {
            return Component.literal("");
        }
        String state = board.state().toLowerCase(Locale.ROOT);
        switch (state) {
            case "unplaced":
                return AnniHoverBuilder.label("Party Assignment", ChatFormatting.GRAY)
                        .append(Component.literal("unplaced").withStyle(ChatFormatting.YELLOW))
                        .append(
                                Component.literal(" - register & RSVP to join the placement queue")
                                        .withStyle(ChatFormatting.GRAY));
            case "wont_assign":
                MutableComponent wont =
                        AnniHoverBuilder.label("Party Assignment", ChatFormatting.GRAY)
                                .append(
                                        Component.literal("won't assign")
                                                .withStyle(
                                                        ChatFormatting.RED, ChatFormatting.BOLD));
                if (board.wontReason() != null && !board.wontReason().isEmpty()) {
                    wont.append(
                            Component.literal(" - " + board.wontReason())
                                    .withStyle(ChatFormatting.GRAY));
                }
                return wont;
            case "unassigned":
                // The RSVP has its own line above.
                return AnniHoverBuilder.label("Party Assignment", ChatFormatting.GRAY)
                        .append(Component.literal("unassigned").withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(
                                Component.literal("Awaiting placement")
                                        .withStyle(ChatFormatting.GRAY));
            case "party":
                return partyAssignedBlock(snapshot);
            default:
                return AnniHoverBuilder.label("Party Assignment", ChatFormatting.GRAY)
                        .append(Component.literal(state).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Multi-line party assignment block. */
    private static MutableComponent partyAssignedBlock(AnniSnapshot snapshot) {
        AnniSnapshot.Board board = snapshot.board();
        AnniSnapshot.Party party = board == null ? null : board.party();
        if (party == null) {
            return AnniHoverBuilder.label("Party Assignment", ChatFormatting.GRAY)
                    .append(
                            Component.literal("party (details pending)")
                                    .withStyle(ChatFormatting.GRAY));
        }
        // The role is on the "Assigned Role" line above this block.
        MutableComponent line =
                AnniHoverBuilder.label("Party", ChatFormatting.GRAY)
                        .append(AnniHoverBuilder.partyOrdinalChip(party))
                        .append(Component.literal("  "));

        line.append(AnniHoverBuilder.label("World", ChatFormatting.GRAY))
                .append(AnniHoverBuilder.partyWorldChip(party.world()));

        if (party.host() != null && party.host().username() != null) {
            line.append(Component.literal("\n"));
            line.append(AnniHoverBuilder.label("Host", ChatFormatting.GRAY))
                    .append(
                            Component.literal(party.host().username())
                                    .withStyle(ChatFormatting.AQUA));
        }
        return line;
    }

    /** The local player's role from the party's member list, for when {@code board.role} is
     *  missing. {@code null} if they aren't listed. */
    // Package-private for unit tests. See AnniStatusSectionsTest.
    static String findOwnRole(AnniSnapshot.Party party, String mcUuid) {
        if (mcUuid == null || party.members() == null) return null;
        for (AnniSnapshot.MemberRef m : party.members()) {
            if (mcUuid.equalsIgnoreCase(m.uuid())) {
                return m.role();
            }
        }
        return null;
    }

    /** The chip for a role code, with the registration entry's docs link and tooltip when the
     *  snapshot has one for that role. */
    private static MutableComponent roleChipFor(AnniSnapshot snapshot, String roleCode) {
        AnniSnapshot.Registration reg = snapshot.registration();
        if (reg != null) {
            for (AnniSnapshot.RoleEntry r : reg.roles()) {
                if (r.role() != null && r.role().equalsIgnoreCase(roleCode)) {
                    return AnniHoverBuilder.roleChip(r);
                }
            }
        }
        return AnniHoverBuilder.roleChip(roleCode, null, null);
    }
}
