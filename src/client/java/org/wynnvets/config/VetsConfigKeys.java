package org.wynnvets.config;

/**
 * The names of vetsmod's configuration keys. A constant's value is the name the setting is stored
 * under in {@code vetsmod/storage/config.json}, so changing one loses what players have saved.
 * vetsmod_config.md lists each key's default and valid values.
 *
 * <p>User-facing keys are those in {@link VetsConfigSchema#USER_CONFIG_KEYS}, which
 * {@code /wv config} sets. The others are internal. The debug keys are declared in
 * {@link org.wynnvets.debug.DebugConfigManager DebugConfigManager} instead.</p>
 */
public final class VetsConfigKeys {
    // ── Internal configuration keys (not user-facing) ────

    /**
     * Whether the MOTD and the anni-motd may print by themselves on a world join. No command
     * changes it.
     */
    public static final String VETS_AUTOMESSAGE = "vetsAutomessage";

    /** Whether the last {@code /gu rank} check found the player to be captain or above. */
    public static final String VETS_IS_STAFF = "vetsIsStaff";

    /** Epoch millis of the last {@code /gu rank} check, or 0 to make the next one due. */
    public static final String VETS_LAST_STAFF_CHECK = "vetsLastStaffCheck";

    /**
     * The last {@code /gu stats} result, as the {@code persistedValue} of
     * {@link org.wynnvets.guild.GuildChecker.GuildCheckResult GuildCheckResult}.
     */
    public static final String VETS_GUILD_CHECK_RESULT = "vetsGuildCheckResult";

    /** Epoch millis of the {@code /gu stats} check that made the stored result, or 0. */
    public static final String VETS_LAST_GUILD_CHECK = "vetsLastGuildCheck";

    /**
     * Username of the Minecraft account whose check made the stored guild result, written with it.
     * The result is kept per install, so a world join by another account discards it. Empty when
     * there is none, or for a result stored without one, which the joining account then adopts.
     */
    public static final String VETS_GUILD_CHECK_OWNER = "vetsGuildCheckOwner";

    /** The player's rank in Returners when Wynntils last knew it, such as {@code Captain}, or
     *  empty. It can be out of date, so gate nothing on it. */
    public static final String VETS_LAST_KNOWN_RANK = "vetsLastKnownRank";

    /** Username of the Minecraft account that rank belongs to, written with it. */
    public static final String VETS_LAST_KNOWN_RANK_OWNER = "vetsLastKnownRankOwner";

    /** Epoch millis when {@code /wv debug true} ran, or 0 while debug logging is off. */
    public static final String VETS_DEBUG_ENABLED_AT = "vetsDebugEnabledAt";

    // ── Vetsmod /unlock <key> auth state ─────────────────────────────────
    /**
     * The bearer key {@code /unlock} stored, or empty. It signs the player in to temporary-server,
     * so never log it whole or send it to a game server.
     */
    public static final String VETS_AUTH_KEY = "vetsAuthKey";

    /**
     * The tier in the last successful auth ack. Never cleared, so it can belong to an earlier key:
     * print it in diagnostics, but gate nothing on it.
     */
    public static final String VETS_AUTH_TIER = "vetsAuthTier";

    /** Epoch millis of the last successful auth ack, or 0. Only the diagnostics print it. */
    public static final String VETS_AUTH_VERIFIED_AT = "vetsAuthVerifiedAt";

    // ── Retro textures ───────────────────────────────────────────────────

    /**
     * Whether the retro pack is on. Write it only through
     * {@link org.wynnvets.retro.RetroModeManager#setEnabled(boolean) RetroModeManager#setEnabled},
     * which starts the resource reload a change needs.
     */
    public static final String RETRO_TEXTURES = "retroTextures";

    /**
     * The Wynntils settings retro has changed, with the player's own values, as a JSON array.
     * Written by {@link org.wynnvets.retro.WynntilsConfigOverrides WynntilsConfigOverrides} before
     * it changes a setting and emptied once the values are back, so a crash with retro on cannot
     * lose them.
     */
    public static final String RETRO_WYNNTILS_SNAPSHOT = "retroWynntilsSnapshot";

    /**
     * The parts of retro turned off: the names of {@link org.wynnvets.retro.manifest.RetroPart
     * RetroPart}, separated by commas. Names this client does not know are ignored. Write it only
     * through {@link org.wynnvets.retro.RetroModeManager#setPartsOff RetroModeManager#setPartsOff},
     * which starts the resource reload a change needs.
     */
    public static final String RETRO_PARTS_OFF = "retroPartsOff";

    // ── Daily sudoku ─────────────────────────────────────────────────────

    /**
     * The {@code /wv extras sudoku} board and its time, as a JSON object
     * {@link org.wynnvets.extras.sudoku.SudokuClient SudokuClient} writes. Empty until the first
     * board.
     */
    public static final String SUDOKU_PROGRESS = "sudokuProgress";

    // ── The panorama easter egg ──────────────────────────────────────────

    /**
     * Whether {@code /wv extras panorama} is on. Left out of {@code /wv config} so that the easter
     * egg stays unlisted.
     */
    public static final String EXTRAS_PANORAMA = "extrasPanorama";

    // ── User-facing configuration keys (toggled via /wv config) ─────────────
    // The internal anni keys sit among these, beside the settings they belong to.

    /**
     * Whether vetsmod does anything at all. Write it only through
     * {@link org.wynnvets.VetsmodSwitch#setEnabled(boolean) VetsmodSwitch#setEnabled}, which stops
     * or starts what a change needs.
     */
    public static final String ENABLED = "enabled";

    /**
     * Whether legacy, enchanted and junk items are highlighted and their tooltips rewritten. The
     * other {@code legacyItem*} keys do nothing while this is off.
     */
    public static final String LEGACY_ITEM_HIGHLIGHTING = "legacyItemHighlighting";

    /**
     * Whether an enchanted legacy item's tooltip names its enchantment
     * ({@link org.wynnvets.items.LegacyEnchantmentRenderer#showEnchantment
     * LegacyEnchantmentRenderer#showEnchantment}).
     */
    public static final String LEGACY_ITEM_SHOW_ENCHANTMENTS = "legacyItemShowEnchantments";

    /**
     * Whether an item rerolled fewer times than its threshold in definitions.yml's
     * {@code min_rerolls} counts as legacy
     * ({@link org.wynnvets.items.LegacyItemHandler#getUnderrollSummary
     * LegacyItemHandler#getUnderrollSummary}).
     */
    public static final String LEGACY_ITEM_UNDERROLLING = "legacyItemUnderrolling";

    /** Whether the MOTD prints on a world join. */
    public static final String PRINT_MOTD = "printMOTD";

    /** Whether the anni-motd prints on a world join, for Returners only. */
    public static final String PRINT_ANNI = "printANNI";

    /**
     * Whether the chips of {@code /wv anni} and the anni-motd have hover text. Their click actions
     * stay either way.
     */
    public static final String VETS_ANNI_SHOW_HOVER_DETAILS = "vetsAnniShowHoverDetails";

    /**
     * Whether the anni-motd has its second line, the player's party or RSVP. The RSVP prompt of
     * {@code /wv anni} does not read this key.
     */
    public static final String VETS_ANNI_PROMPT_RSVP = "vetsAnniPromptRsvp";

    /**
     * Whether {@code /wv anni} shows the predicted time when no anni is announced. The anni-motd
     * never shows a prediction.
     */
    public static final String VETS_ANNI_SHOW_PREDICTION = "vetsAnniShowPrediction";

    /**
     * The anni mode in force: {@code silent}, {@code passive} or {@code aggressive}. Write it only
     * through {@link org.wynnvets.mwe.anni.mode.AnniModeManager#transitionTo
     * AnniModeManager#transitionTo}, which holds the {@code /stream} mutex.
     */
    public static final String VETS_ANNI_MODE = "vetsAnniMode";

    /**
     * Whether the player ever picked an anni mode. While {@code false}, the stored mode is only a
     * default, and {@link org.wynnvets.mwe.anni.mode.AnniModeManager AnniModeManager} may replace
     * it.
     */
    public static final String VETS_ANNI_MODE_USER_SET = "vetsAnniModeUserSet";

    /**
     * The anni mode the player last picked. Kept apart from {@link #VETS_ANNI_MODE}, so that an
     * automatic change, such as the silence {@code /stream} forces, does not lose it.
     */
    public static final String VETS_ANNI_USER_MODE = "vetsAnniUserMode";

    /**
     * Which names anni roles are printed with: one of {@link VetsConfigSchema#VALID_ROLE_STYLES}.
     * {@link org.wynnvets.mwe.anni.render.AnniHoverBuilder#displayRole(String)
     * AnniHoverBuilder#displayRole} holds the names.
     */
    public static final String VETS_ANNI_ROLE_STYLE = "vetsAnniRoleStyle";

    /**
     * Whether the anni boss bar shows, in {@code passive} and {@code aggressive} mode. The flash
     * sound ({@link #VETS_ANNI_FLASH_SOUND}) plays only with the bar.
     */
    public static final String VETS_ANNI_BOSSBAR_ENABLED = "vetsAnniBossbarEnabled";

    /**
     * How long a changed boss-bar chip flashes: {@code subtle} 5 s, {@code normal} 10 s,
     * {@code strong} 20 s. The flash rate is fixed.
     */
    public static final String VETS_ANNI_FLASH_INTENSITY = "vetsAnniFlashIntensity";

    /** Whether a role, party, RSVP or world change plays two pings while the boss bar is up. */
    public static final String VETS_ANNI_FLASH_SOUND = "vetsAnniFlashSound";

    /**
     * Whether the anni highlights outline party members and hide Wynncraft's outlines on everyone
     * else ({@link org.wynnvets.mwe.anni.outline.AnniOutlineTicker AnniOutlineTicker}).
     */
    public static final String VETS_ANNI_OUTLINES_ENABLED = "vetsAnniOutlinesEnabled";

    /**
     * Whether the anni highlights colour nametags. Applies at the same times as
     * {@link #VETS_ANNI_OUTLINES_ENABLED}, and replaces the supporter glint while it does.
     */
    public static final String VETS_ANNI_NAMETAGS_ENABLED = "vetsAnniNametagsEnabled";

    /** Whether the anni zone's border is drawn in the world, in {@code aggressive} mode. */
    public static final String VETS_ANNI_ZONE_LINES = "vetsAnniZoneLines";

    /** Whether the party's scroll spot has a waypoint, in {@code aggressive} mode. */
    public static final String VETS_ANNI_SCROLL_WAYPOINT = "vetsAnniScrollWaypoint";

    /**
     * Whether assignment changes and readiness problems are announced in chat, in
     * {@code aggressive} mode ({@link org.wynnvets.mwe.anni.aggressive.AggressiveAlertDispatcher
     * AggressiveAlertDispatcher}).
     */
    public static final String VETS_ANNI_CHAT_ALERTS = "vetsAnniChatAlerts";

    /**
     * Whether entering the anni zone in {@code aggressive} mode suggests {@code /toggle ghosts
     * none} ({@link org.wynnvets.mwe.anni.aggressive.GhostsPromptHandler GhostsPromptHandler}).
     */
    public static final String VETS_ANNI_GHOSTS_PROMPT = "vetsAnniGhostsPrompt";

    /**
     * Whether a party with an anni organiser in it is reported to vets-anni around an anni
     * ({@link org.wynnvets.listeners.PartyRosterListener PartyRosterListener}). It helps the
     * organisers rather than this player, so it works in every anni mode.
     */
    public static final String VETS_ANNI_PARTY_REPORT_ENABLED = "vetsAnniPartyReportEnabled";

    /**
     * The stamp epoch for which the ghosts prompt last fired without seeing a ghost, so that a
     * restart does not repeat it. Empty until then.
     */
    public static final String VETS_ANNI_GHOSTS_PROMPT_SHOWN_FOR_STAMP =
            "vetsAnniGhostsPromptShownForStamp";

    /**
     * Whether chat relayed over the WebSocket is displayed. Server {@code warning} frames ignore
     * it.
     */
    public static final String PRINT_BRIDGE_MESSAGES = "printBridgeMessages";

    /**
     * Whether supporters' names have the animated glint: nametags, chat pills and {@code /wv list}.
     */
    public static final String SHOW_SUPPORTER_GLINTS = "showSupporterGlints";

    /**
     * Whether the supporter glint swings between wider brightness steps, so that colour-blind
     * players can see it.
     */
    public static final String COLOR_BLIND_MODE = "colorBlindMode";

    /**
     * Whether {@code ||spoiler||} markers are encoded in the {@code /g} and {@code /wg} messages
     * vetsmod sends or relays, and received spoilers shown as hoverable labels. Tri-state;
     * {@code null} means on.
     */
    public static final String HANDLE_SPOILERS = "handleSpoilers";

    /**
     * Whether emoji and Discord {@code :shortcodes:} in vets chat draw in Noto Emoji, for an
     * unlocked player ({@link org.wynnvets.chat.emote.EmoteGate EmoteGate}). On by default.
     */
    public static final String SHOW_EMOTES = "showEmotes";

    /**
     * Whether a {@code /gu stats} check runs after each world join
     * ({@link org.wynnvets.guild.GuildChecker GuildChecker}).
     */
    public static final String MORE_RELIABLE_GUILD_CHECK = "moreReliableGuildCheck";

    /**
     * Whether the next successful auth ack prints {@code Authentication verified}. The auth frame
     * goes out on every reconnect, so {@link org.wynnvets.guild.UnlockManager UnlockManager} clears
     * this once the line has shown and sets it again when it reports a failed authentication. The
     * ack of an {@code /unlock} prints even while this is off.
     */
    public static final String PRINT_SUCCESSFUL_AUTH = "printSuccessfulAuth";

    /** {@link NamedColor} name for the top of the gradient behind a legacy item's icon. */
    public static final String LEGACY_ITEM_BACKGROUND_GRADIENT_TOP =
            "legacyItemBackgroundGradientTop";

    /** {@link NamedColor} name for the bottom of the gradient behind a legacy item's icon. */
    public static final String LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM =
            "legacyItemBackgroundGradientBottom";

    /** Opacity of the gradient's top, 0 to 100 percent. */
    public static final String LEGACY_ITEM_BACKGROUND_GRADIENT_TOP_OPACITY =
            "legacyItemBackgroundGradientTopOpacity";

    /** Opacity of the gradient's bottom, 0 to 100 percent. */
    public static final String LEGACY_ITEM_BACKGROUND_GRADIENT_BOTTOM_OPACITY =
            "legacyItemBackgroundGradientBottomOpacity";

    /**
     * The Wynntils highlight sprite drawn over the gradient: one of
     * {@link VetsConfigSchema#VALID_SPRITES}.
     */
    public static final String LEGACY_ITEM_FOREGROUND_SPRITE = "legacyItemForegroundSprite";

    /** {@link NamedColor} name that tints the foreground sprite. */
    public static final String LEGACY_ITEM_FOREGROUND_COLOR = "legacyItemForegroundColor";

    private VetsConfigKeys() {}
}
