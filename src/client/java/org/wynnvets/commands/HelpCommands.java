package org.wynnvets.commands;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.guild.GuildStateManager;

/**
 * The {@code /wv help} pages. Each is a {@code buildX} method that returns the page, and a
 * {@code helpX} handler that reads the player's gates and sends it. The gates are parameters of
 * the builders, so that a page depends on nothing else and {@code HelpCommandsTest} can build it.
 */
final class HelpCommands {

    private HelpCommands() {}

    // ----- page primitives -----
    //
    // A page is a title or an opening row, then rows, then usually the Requires: footer. A row is
    // a head, YELLOW with its arguments GOLD, and its description in any number of styled runs.
    // Every trailing newline is in the literal it belongs to, the head's included, which is what
    // puts a description on its own line.

    /** One styled run of a row's description. */
    private record Frag(ChatFormatting style, String text) {}

    private static Frag gray(String text) {
        return new Frag(ChatFormatting.GRAY, text);
    }

    /**
     * A clarification, dimmer than the description it follows: GRAY says what the command does,
     * DARK_GRAY qualifies it (how to invoke it, what it runs, what the output looks like). Start a
     * new colour at a new sentence, never at a line wrap: a long description goes on in a second
     * {@link #gray} run.
     */
    private static Frag dim(String text) {
        return new Frag(ChatFormatting.DARK_GRAY, text);
    }

    /** The GOLD, BOLD banner an index page opens with. */
    private static void title(MutableComponent msg, String text) {
        msg.append(Component.literal(text).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    /** A GOLD section heading inside a page. */
    private static void heading(MutableComponent msg, String text) {
        msg.append(Component.literal(text).withStyle(ChatFormatting.GOLD));
    }

    /** A styled run that belongs to no row. */
    private static void line(MutableComponent msg, ChatFormatting style, String text) {
        msg.append(Component.literal(text).withStyle(style));
    }

    /**
     * A head followed by its description. The command is YELLOW and its arguments, from the first
     * one on, are GOLD. A literal subcommand is not an argument: {@code /wv debug trigger charDump}
     * is all YELLOW.
     */
    private static void row(MutableComponent msg, String head, Frag... description) {
        int arguments = argumentStart(head);
        if (arguments < 0) {
            msg.append(Component.literal(head).withStyle(ChatFormatting.YELLOW));
        } else {
            msg.append(
                    Component.literal(head.substring(0, arguments))
                            .withStyle(ChatFormatting.YELLOW));
            msg.append(Component.literal(head.substring(arguments)).withStyle(ChatFormatting.GOLD));
        }
        for (Frag fragment : description) {
            msg.append(Component.literal(fragment.text()).withStyle(fragment.style()));
        }
    }

    /**
     * Where a head's arguments begin: the first bracket, {@code <} or {@code [}, that follows a
     * space. {@code -1} if it takes none.
     */
    private static int argumentStart(String head) {
        int angle = head.indexOf(" <");
        int square = head.indexOf(" [");
        if (angle < 0 && square < 0) return -1;
        if (angle < 0) return square + 1;
        if (square < 0) return angle + 1;
        return Math.min(angle, square) + 1;
    }

    /**
     * Whether the viewer meets a page's requirement, which colours its {@code Requires:} footer.
     *
     * <p>{@link #GRANTED} rests on a local signal, such as a cached {@code /gu rank} or a stored
     * key, so the command should work. {@link #CONFIRMED} means the server agreed when the session
     * authenticated.</p>
     */
    enum Access {
        /** The viewer does not meet the requirement. */
        DENIED(ChatFormatting.RED),
        /** Met on the local signal alone — no server-confirmed session behind it. */
        GRANTED(ChatFormatting.GREEN),
        /** Met, and confirmed by the server on this session's auth ack. */
        CONFIRMED(ChatFormatting.AQUA),
        /** There is no requirement to meet. */
        PUBLIC(ChatFormatting.WHITE);

        private final ChatFormatting colour;

        Access(ChatFormatting colour) {
            this.colour = colour;
        }
    }

    /**
     * Resolves a page's two signals. {@code confirmed} wins even without {@code met}, because the
     * local signal can be stale or not yet set where the server's is not.
     */
    static Access access(boolean met, boolean confirmed) {
        if (confirmed) return Access.CONFIRMED;
        return met ? Access.GRANTED : Access.DENIED;
    }

    /**
     * The {@link Access} for a gate the client decides from its own cache (unlocked, Returners).
     * The server vouches only that the session is authenticated.
     */
    private static Access sessionBacked(boolean met) {
        return access(met, met && GuildStateManager.isAuthenticatedThisSession());
    }

    /** The Returners gate. */
    private static boolean returners() {
        return GuildStateManager.areFeaturesEnabled();
    }

    /** The {@code Requires:} footer. */
    private static void requires(MutableComponent msg, Access access, String requirementLabel) {
        msg.append(Component.literal("Requires: ").withStyle(ChatFormatting.GRAY));
        msg.append(Component.literal(requirementLabel).withStyle(access.colour));
    }

    static int help(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(
                buildHelp(
                        GuildStateManager.isEligibleForEnrichment()
                                || GuildStateManager.isAuthenticatedThisSession(),
                        GuildStateManager.isUnlocked(),
                        GuildStateManager.isStaff(),
                        GuildStateManager.isStaffOfAnyGuild(),
                        GuildStateManager.areFeaturesEnabled(),
                        GuildStateManager.isConfirmedStaff()));
        return 1;
    }

    /**
     * Builds the {@code /wv help} index. Each gated row takes the gate its command checks, so the
     * page lists what the viewer can run.
     *
     * <p>{@code /wv invite-force} and {@code /wv extras} are never listed.</p>
     *
     * @param anniTools whether the {@code /wv anni} row points at the modes and RSVP: a veteran, or
     *     anyone authenticated
     */
    static MutableComponent buildHelp(
            boolean anniTools,
            boolean unlocked,
            boolean staff,
            boolean staffOfAnyGuild,
            boolean featuresEnabled,
            boolean confirmedStaff) {
        MutableComponent msg = Component.empty();
        title(msg, "Commands\n");
        line(
                msg,
                ChatFormatting.GRAY,
                "Use /wv help <command> for details on a specific command.\n\n");
        row(msg, "/wv help", gray(" - Show this help message\n"));
        row(
                msg,
                "/wv anni",
                gray(
                        anniTools
                                ? " - Show anni timer; /wv help anni for modes & RSVP\n"
                                : " - Show anni timer\n"));
        row(msg, "/wv config [<key> [<value>]]", gray(" - View or change mod settings\n"));
        row(msg, "/wv motd", gray(" - Show the message of the day\n"));
        row(
                msg,
                "/wv retro [on|off|parts|only]",
                gray(" - Show Wynncraft in 2013 Minecraft art\n"));
        if (unlocked) {
            row(msg, "/wv list", gray(" - Show online guild members\n"));
            row(
                    msg,
                    "/wv list <xp|graids>",
                    gray(" - Rank members by all-time guild XP or raids\n"));
        }
        if (staff) {
            row(msg, "/wv list world", gray(" - Show online members by world\n"));
        }
        if (unlocked) {
            row(msg, "/wv staff", gray(" - Show online stewards\n"));
        }
        if (staffOfAnyGuild) {
            row(
                    msg,
                    "/wv distribute <name|@selector> <type> <count>",
                    gray(" - Send guild rewards (Chief/Owner)\n"));
        }
        if (featuresEnabled) {
            row(msg, "/wv return", gray(" - Show info about this week's event\n"));
            row(
                    msg,
                    "/wv line <church|scrap|bat|hegea|lighthouse>",
                    gray(" - Toggle gxp boundary lines\n"));
        }
        if (confirmedStaff) {
            row(msg, "/wv check <player>", gray(" - Look up a potential recruit's info\n"));
            row(msg, "/wv laurels <update|return>", gray(" - Manage the vets laurels\n"));
        }
        row(msg, "/wv debug", gray(" - Diagnostics & debug tools"));
        return msg;
    }

    static int helpConfig(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpConfig());
        return 1;
    }

    private static MutableComponent buildHelpConfig() {
        MutableComponent msg = Component.empty();
        title(msg, "Config Options\n");
        line(
                msg,
                ChatFormatting.GRAY,
                "Toggle with /wv config <key> <default|true|false>.\n"
                        + "These are the common toggles; /wv config lists every key.\n\n");
        row(
                msg,
                "enabled\n",
                gray(
                        "  Turn the whole mod off with false; /wv config enabled true"
                                + " turns it back on\n"));
        row(
                msg,
                "legacyItemHighlighting\n",
                gray("  Highlights old items when in your inventory\n"));
        row(msg, "printMOTD\n", gray("  Auto-print the message of the day on world join\n"));
        row(
                msg,
                "printANNI\n",
                gray(
                        "  Auto-print the annihilation timer on world join"
                                + " (Returners members only)\n"));
        row(
                msg,
                "printBridgeMessages\n",
                gray(
                        "  Show messages delivered through the bridge, including discord,"
                                + " queue, waitlist, and honourary chats.\n"));
        row(
                msg,
                "showSupporterGlints\n",
                gray(
                        "  Show supporter animated gradient glints on nametags,"
                                + " chat pills and /wv list\n"));
        row(
                msg,
                "colorBlindMode\n",
                gray(
                        "  Use a higher-contrast colour pair for supporter glints "
                                + "so the shimmer is visible to red/green colour-blind users\n"));
        row(
                msg,
                "handleSpoilers\n",
                gray(
                        "  Encode ||spoiler|| markers in your /g and /wg,"
                                + " and render them as hoverable labels\n"));
        row(
                msg,
                "showEmotes\n",
                gray(
                        "  Draw emoji, and emoji names between colons, in the bridge"
                                + " as Noto Emoji\n"));
        row(
                msg,
                "moreReliableGuildCheck\n",
                gray("  Run /gu stats on world join to detect your membership,"),
                gray(" instead of relying solely on Wynntils (it can lag on join)"));
        return msg;
    }

    /**
     * A usage line, a line of prose and the {@code Requires:} footer. {@code usage} and
     * {@code prose} bring their own trailing newlines.
     */
    private static MutableComponent detailPage(
            String usage, String prose, Access access, String requirementLabel) {
        MutableComponent msg = Component.empty();
        row(msg, usage, gray(prose));
        requires(msg, access, requirementLabel);
        return msg;
    }

    static int helpCheck(CommandContext<FabricClientCommandSource> ctx) {
        boolean confirmed = GuildStateManager.isConfirmedStaff();
        ChatUtils.sendLocalMessageNewBlock(buildHelpCheck(access(confirmed, confirmed)));
        return 1;
    }

    /**
     * The gate is {@link GuildStateManager#isConfirmedStaff()}, the server's own answer, which
     * {@link #helpCheck} passes as both signals: the footer is AQUA or RED, never GREEN. The local
     * rank cache can say staff while the command still refuses.
     */
    static MutableComponent buildHelpCheck(Access access) {
        return detailPage(
                "/wv check <player>\n",
                "Look up someone's vets membership and client status.\n",
                access,
                "Staff");
    }

    static int helpLaurels(CommandContext<FabricClientCommandSource> ctx) {
        boolean confirmed = GuildStateManager.isConfirmedStaff();
        ChatUtils.sendLocalMessageNewBlock(buildHelpLaurels(access(confirmed, confirmed)));
        return 1;
    }

    /** Gated as {@link #buildHelpCheck} is. */
    static MutableComponent buildHelpLaurels(Access access) {
        MutableComponent msg = Component.empty();
        row(
                msg,
                "/wv laurels update\n",
                gray(
                        "Read what only a game client can see, for the laurels the server cannot"
                                + " work out itself, and upload it. Returners guild only.\n"));
        row(
                msg,
                "/wv laurels return <1|2|3> <player>\n",
                gray("Put a player on a place of the weekly return podium.\n"));
        row(msg, "/wv laurels return clear\n", gray("Empty the weekly return podium.\n"));
        requires(msg, access, "Staff");
        return msg;
    }

    static int helpReturn(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpReturn(sessionBacked(returners())));
        return 1;
    }

    static MutableComponent buildHelpReturn(Access access) {
        return detailPage(
                "/wv return\n",
                "Display information about this week's event.\n",
                access,
                "Returners guild member");
    }

    static int helpStaff(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(
                buildHelpStaff(sessionBacked(GuildStateManager.isUnlocked())));
        return 1;
    }

    static MutableComponent buildHelpStaff(Access access) {
        return detailPage(
                "/wv staff\n", "Show a list of currently online stewards.\n", access, "Unlocked");
    }

    static int helpList(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(
                buildHelpList(sessionBacked(GuildStateManager.isUnlocked())));
        return 1;
    }

    static MutableComponent buildHelpList(Access access) {
        MutableComponent msg = Component.empty();
        row(
                msg,
                "/wv list\n",
                gray("Show online Returners members and some basic info about them.\n"));
        row(
                msg,
                "/wv list <xp|graids>\n",
                gray(
                        "Rank the guild's members by all-time guild XP or guild raids, like /gu"
                                + " list.\n"),
                dim("XP counts every stint in the guild, so it can be higher than /gu list's.\n"));
        requires(msg, access, "Veteran (Returners, waitlist, or honourary)");
        return msg;
    }

    static int helpMotd(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpMotd());
        return 1;
    }

    static MutableComponent buildHelpMotd() {
        return detailPage(
                "/wv motd\n",
                "Show the message of the day. Also available as a standalone /motd command.\n",
                Access.PUBLIC,
                "None (public)");
    }

    static int helpAnni(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(
                buildHelpAnni(GuildStateManager.isAuthenticatedThisSession()));
        return 1;
    }

    /**
     * The {@code rsvp} row needs an authenticated session, as its command does. The modes have no
     * gate, so the footer is public.
     */
    static MutableComponent buildHelpAnni(boolean authenticated) {
        MutableComponent msg = Component.empty();
        row(
                msg,
                "/wv anni\n",
                gray(
                        "Show how long until the next annihilation event, "
                                + "if one has been announced.\n"));
        row(
                msg,
                "/wv anni <silent|passive|aggressive>\n",
                gray(
                        "Set your anni mode: silent turns anni features off, passive suits folks"
                                + " experienced at attending vets-annis, and aggressive suits"
                                + " folks attending their first.\n"));
        if (authenticated) {
            row(
                    msg,
                    "/wv anni rsvp <hard|soft|revoke>\n",
                    gray("Send a hard or soft RSVP for the next anni, or revoke yours.\n"));
        }
        requires(msg, Access.PUBLIC, "None (public)");
        return msg;
    }

    static int helpLine(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpLine(sessionBacked(returners())));
        return 1;
    }

    static MutableComponent buildHelpLine(Access access) {
        return detailPage(
                "/wv line <church|scrap|bat|hegea|lighthouse>\n",
                "Toggle the rendering of territory boundary lines for the "
                        + "specified territory. Use \"church\" (Witness Church - Forest of Eyes), \"scrap\" (Scrapyard - Corkus Sea Cove), "
                        + "\"bat\" (Batcave - Royal Barracks), \"hegea\" (Training Grounds - Fort Hegea), or \"lighthouse\" (Lighthouse - Contested District) "
                        + "to pick which boundaries to show.\n",
                access,
                "Returners guild member");
    }

    static int helpRetro(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpRetro());
        return 1;
    }

    private static MutableComponent buildHelpRetro() {
        MutableComponent msg = Component.empty();
        row(
                msg,
                "/wv retro on\n",
                gray(
                        "Draw Wynncraft in 2013 Minecraft art: blocks, items and mobs get their"
                                + " old look, and each weapon class, armour piece and tool shows"
                                + " as a vanilla item.\n"),
                dim(
                        "Built from your own game files and bundled art whenever resources reload."
                                + " Also switches some Wynntils settings.\n"));
        row(
                msg,
                "/wv retro off\n",
                gray("Go back to Wynncraft's own textures and your Wynntils settings.\n"));
        row(
                msg,
                "/wv retro\n",
                gray("Show whether retro textures are on, and the parts that are off.\n"));
        row(msg, "/wv retro parts\n", gray("List the parts of retro, each on or off.\n"));
        row(
                msg,
                "/wv retro parts <part|all> <on|off>\n",
                gray("Turn one part, or all of them, on or off. A part off stays Wynncraft's.\n"));
        row(msg, "/wv retro only <part>\n", gray("Turn one part on and every other off.\n"));
        requires(msg, Access.PUBLIC, "None (public)");
        return msg;
    }

    static int helpDebug(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpDebug());
        return 1;
    }

    private static MutableComponent buildHelpDebug() {
        MutableComponent msg = Component.empty();
        row(msg, "/wv debug\n", gray("Run diagnostics and dump mod state to chat and log.\n\n"));
        heading(msg, "Subcommands:\n");
        row(msg, "/wv debug <boolean>", gray(" - Toggle debug logging\n"));
        row(msg, "/wv debug set <key> <value>", gray(" - Manage debug config keys\n"));
        row(msg, "/wv debug trigger <action>", gray(" - Run a one-shot debug action\n"));
        row(
                msg,
                "/wv debug tree <subsystem>",
                gray(" - Open a subsystem-specific debug tree (anni or retro)\n\n"));
        line(msg, ChatFormatting.DARK_GRAY, "Use /wv help debug <set|trigger> for details.\n");
        requires(msg, Access.PUBLIC, "None (public)");
        return msg;
    }

    static int helpDebugSet(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpDebugSet());
        return 1;
    }

    private static MutableComponent buildHelpDebugSet() {
        MutableComponent msg = Component.empty();
        row(
                msg,
                "/wv debug set [<key> [<value>]]\n",
                gray("Manage debug-only configuration keys.\n\n"));
        heading(msg, "Usage:\n");
        row(msg, "/wv debug set", gray(" - List all debug config keys and their values\n"));
        row(msg, "/wv debug set <key>", gray(" - Show the current value of a key\n"));
        row(
                msg,
                "/wv debug set <key> <true|false>",
                gray(" - Set a debug key to true or false\n\n"));
        heading(msg, "Available keys:\n");
        row(
                msg,
                "itemDump",
                gray(" - Dump an item's full component tree\n"),
                dim(
                        "  When on, press numpad + while hovering it,\n  or shift + numpad + for the whole container\n"));
        requires(msg, Access.PUBLIC, "None (public)");
        return msg;
    }

    static int helpDebugTrigger(CommandContext<FabricClientCommandSource> ctx) {
        ChatUtils.sendLocalMessageNewBlock(buildHelpDebugTrigger());
        return 1;
    }

    private static MutableComponent buildHelpDebugTrigger() {
        MutableComponent msg = Component.empty();
        row(msg, "/wv debug trigger <action>\n", gray("Run a one-shot debug action.\n\n"));
        heading(msg, "Actions:\n");
        row(
                msg,
                "/wv debug trigger charDump\n",
                gray("  Render PUA characters U+E001–U+E040 in chat.\n"),
                dim("  Drawn as badge-style sequences in the resource\n"),
                dim("  pack's chat/prefix font.\n"));
        row(
                msg,
                "/wv debug trigger forceChecks\n",
                gray("  Force a re-check of guild membership, rank,\n"),
                gray("  and staff status.\n"),
                dim("  Reports guild and staff state to chat, then\n"),
                dim("  re-runs /gu rank and /gu stats, skipping\n"),
                dim("  either if one is already in flight.\n"));
        row(
                msg,
                "/wv debug trigger tabDump\n",
                gray("  Dump the raw tab list to chat.\n"),
                dim("  Split into labelled columns, then shows the\n"),
                dim("  parsed guild members.\n"));
        row(
                msg,
                "/wv debug trigger bossBarsDump\n",
                gray("  Dump the boss bars on screen to chat.\n"),
                dim("  Order, id, name, colour, overlay and progress\n"),
                dim("  of each, with vetsmod's own bar marked.\n"));
        row(
                msg,
                "/wv debug trigger nametagsDump\n",
                gray("  Dump each player's nametag diagnostics.\n"),
                dim("  Anni gate, registry hit, tier and role, the\n"),
                dim("  display name, and the colour it would get.\n"));
        row(
                msg,
                "/wv debug trigger ghostsPromptDump\n",
                gray("  Log the ghosts-prompt inputs.\n"),
                dim("  To the log, not chat: the gate, each player's\n"),
                dim("  ghost flag, and whether the prompt would fire.\n"));
        row(
                msg,
                "/wv debug trigger zoneLinesDump\n",
                gray("  Dump the zone-line renderer's inputs.\n"),
                dim("  Gate, toggle and cache state, then each zone\n"),
                dim("  disc and its distance from you.\n"));
        row(
                msg,
                "/wv debug trigger rsvpDump\n",
                gray("  Log the RSVP client's state.\n"),
                dim("  To the log, not chat: auth, queue depth, the\n"),
                dim("  last attempt and ack, and the rsvp block.\n"));
        row(
                msg,
                "/wv debug trigger retroDump\n",
                gray("  Dump retro textures' state to chat.\n"),
                dim("  Whether drawn, why stopped, the last build's\n"),
                dim("  counts, parts off, Wynntils settings switched.\n"));
        row(
                msg,
                "/wv debug trigger emotesDump\n",
                gray("  Dump the emotes' state to chat.\n"),
                dim("  Whether drawn, the emoji table's row counts,\n"),
                dim("  every vetscord emote.\n"));
        row(
                msg,
                "/wv debug trigger breakSubsystem <name>\n",
                gray("  Switch a part of vetsmod off until restart.\n"),
                dim("  As a Wynntils update that breaks it would,\n"),
                dim("  chat notice included.\n"));
        requires(msg, Access.PUBLIC, "None (public)");
        return msg;
    }
}
