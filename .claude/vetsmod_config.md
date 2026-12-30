---
name: vetsmod Config Reference
description: Every config key (user-facing and internal) with its default and effect, how keys are validated, stored and shipped; JSON at vetsmod/storage/config.json
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Config Reference

Settings and cached state live in one flat JSON object, `vetsmod/storage/config.json` under the game directory. The file belongs to the install, so every Minecraft account that uses it shares the settings, the `/unlock` key and the cached checks.

| Class | Holds |
|-------|-------|
| [VetsConfig](../src/client/java/org/wynnvets/config/VetsConfig.java) | The values, in four maps by type (boolean, long, string, tri-state), and the file |
| [VetsConfigKeys](../src/client/java/org/wynnvets/config/VetsConfigKeys.java) | The key names |
| [VetsConfigSchema](../src/client/java/org/wynnvets/config/VetsConfigSchema.java) | Which keys `/wv config` can set, their types and their fixed value lists |
| [VetsConfigDefaults](../src/client/java/org/wynnvets/config/VetsConfigDefaults.java) | The defaults (§5) |
| [ShippedConfig](../src/client/java/org/wynnvets/config/ShippedConfig.java) | The jar's copy of the defaults, for `/wv config <key> default` (§5) |

## 1. Internal state keys (not user-facing, cache state only)

Longs default to 0, strings to empty, and booleans to `false` except `vetsAutomessage`. Times are epoch milliseconds.

| Key | Type | Holds |
|-----|------|---------|
| `vetsAutomessage` | bool | Whether anything prints by itself on a world join (MOTD, anni countdown). Default `true`, with no command to change it |
| `vetsIsStaff` | bool | Captain or above, from the last `/gu rank` check |
| `vetsLastStaffCheck` | long | Time of that check |
| `vetsGuildCheckResult` | long | The last `/gu stats` result: 0 `UNKNOWN`, 1 `RETURNERS`, 2 `OTHER_GUILD`, 3 `GUILDLESS` |
| `vetsLastGuildCheck` | long | Time of that check; the result is valid for 3 days |
| `vetsGuildCheckOwner` | string | The account that made the result. A world join by another account discards it. Empty with a result counts as the joining account's |
| `vetsLastKnownRank` | string | The player's rank in Returners when Wynntils last knew it, such as `Captain`. For a label only ([vetsmod_guild_system.md](vetsmod_guild_system.md) §1) |
| `vetsLastKnownRankOwner` | string | The account that rank belongs to |
| `vetsAuthKey` | string | The `/unlock` key, a bearer token. [vetsmod_guild_system.md](vetsmod_guild_system.md) §4 has when it is sent |
| `vetsAuthTier` | string | The tier in the last successful auth reply. Never cleared, so it can belong to an earlier key. Only the diagnostics print it |
| `vetsAuthVerifiedAt` | long | Time of that reply. Only the diagnostics print it |
| `vetsDebugEnabledAt` | long | When `/wv debug true` ran, or 0. A start-up within 3 days turns debug logging back on; a later one resets the key |
| `vetsAnniMode` | string | The anni mode in force (§2). Default `silent` |
| `vetsAnniModeUserSet` | bool | Whether the player ever picked an anni mode |
| `vetsAnniUserMode` | string | The mode they picked, which survives automatic changes. [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md) §Mode state |
| `vetsAnniGhostsPromptShownForStamp` | string | The anni for which the ghosts prompt last fired without seeing a ghost, so a restart doesn't repeat it |
| `retroTextures` | bool | Whether the retro pack is on (§2) |
| `retroPartsOff` | string | The retro parts turned off, by their `retro.yml` names, separated by commas. Unknown names are ignored. [vetsmod_retro.md](vetsmod_retro.md) §13 |
| `retroWynntilsSnapshot` | string | The player's own values of the Wynntils settings retro has switched, as a JSON array, so a crash with retro on can't lose them. [vetsmod_retro.md](vetsmod_retro.md) §7 |
| `sudokuProgress` | string | The `/wv extras sudoku` board, as a JSON object. [vetsmod_extras.md](vetsmod_extras.md) has its shape |
| `extrasPanorama` | bool | Whether `/wv extras panorama` is on |

`extrasPanorama` is an easter egg's, left out of `/wv config` so that it doesn't reveal it ([vetsmod_extras.md](vetsmod_extras.md)).

## 2. User-facing keys (USER_CONFIG_KEYS array, settable via /wv config)

### Booleans

| Key | Default | Effect |
|-----|---------|---------|
| `enabled` | true | Whether vetsmod does anything. Off, it does nothing anywhere, whatever the player's tier, until `/wv config enabled true` (below) |
| `legacyItemHighlighting` | true | Highlights legacy, enchanted and junk items and rewrites their tooltips. The other `legacyItem*` keys do nothing while it is off |
| `legacyItemShowEnchantments` | true | Names the enchantment on an enchanted legacy item, on the powder page or in the tooltip text |
| `legacyItemUnderrolling` | true | Counts an item rerolled fewer times than `definitions.yml`'s `min_rerolls` as legacy, "Underrolled" |
| `printMOTD` | true | Prints the MOTD on a world join |
| `printANNI` | true | Prints the anni-motd on a world join, for Returners only |
| `vetsAnniShowHoverDetails` | true | Hover text on the chips of `/wv anni` and the anni-motd. Off, the links still work |
| `vetsAnniPromptRsvp` | true | The anni-motd's second line, the player's party or RSVP. `/wv anni`'s own RSVP prompt has no key |
| `vetsAnniShowPrediction` | true | The predicted time in `/wv anni` while no anni is announced. The anni-motd never shows it |
| `vetsAnniBossbarEnabled` | true | The anni boss bar, in `passive` and `aggressive` mode. Off, the flash sound stops too |
| `vetsAnniFlashSound` | true | Two pings when the player's role, party, RSVP or party world changes while the bar is up |
| `vetsAnniOutlinesEnabled` | true | Outlines around anni party members, and hiding Wynncraft's on everyone else |
| `vetsAnniNametagsEnabled` | true | Nametag colours by anni party. While they show, they replace the supporter glint |
| `vetsAnniZoneLines` | true | The anni zone's border drawn in the world, in `aggressive` mode |
| `vetsAnniScrollWaypoint` | true | The waypoint to the party's scroll spot, in `aggressive` mode |
| `vetsAnniChatAlerts` | true | Chat lines about assignment changes, the wrong world and not being in the zone, in `aggressive` mode |
| `vetsAnniGhostsPrompt` | true | The `[We suggest: /toggle ghosts none]` prompt on entering the zone, in `aggressive` mode |
| `vetsAnniPartyReportEnabled` | true | Reports a party with an anni organiser in it to vets-anni around an anni, in every mode, because it helps the organisers |
| `printBridgeMessages` | true | Shows chat relayed over the WebSocket. Server `warning` frames show either way |
| `printSuccessfulAuth` | true | Shows `Authentication verified` once. Showing it sets the key to `false`, and an authentication failure the player is told about sets it back to `true`, so reconnects stay quiet until something has gone wrong. The reply to `/unlock` shows even while the key is `false` |
| `showSupporterGlints` | true | The animated supporter glint on nametags, chat pills and `/wv list` names |
| `colorBlindMode` | false | Wider brightness steps in the glint, for colour-blind players |
| `showEmotes` | true | Draws emoji and Discord `:shortcodes:` in vets chat in Noto Emoji, while the mod is unlocked ([vetsmod_emotes.md](vetsmod_emotes.md)) |
| `moreReliableGuildCheck` | true | Runs `/gu stats` about 5 s after a world join, instead of relying on Wynntils' guild scan alone |

[vetsmod_mwe_anni.md](vetsmod_mwe_anni.md) has when each `vetsAnni*` feature is active, and [project_legacy_items.md](project_legacy_items.md) has the legacy item rules.

### Strings (colour names, sprite names, or the values listed per key)

| Key | Default | Valid values |
|-----|---------|--------------|
| `legacyItemBackgroundGradientTop` | `orange` | Colour names (§7) |
| `legacyItemBackgroundGradientBottom` | `crimson` | Colour names |
| `legacyItemForegroundColor` | `orange` | Colour names |
| `legacyItemForegroundSprite` | `box_gradient_2` | `wynn`, `tag`, `circle_transparent`, `circle_opaque`, `circle_outline_large`, `circle_outline_small`, `box_transparent`, `box_opaque`, `box_gradient_1`, `box_gradient_2` |
| `vetsAnniRoleStyle` | `descriptive` | `descriptive` (TANK, HEALER, SUNKILL, MOBKILL, BOSSKILL, FILL), `short` (TANK, HEAL, SUNK, MOBK, PRIM, FILL), `formal` (TANK, HEALER, SECONDARY, TERTIARY, PRIMARY, FILL) |
| `vetsAnniFlashIntensity` | `normal` | How long a changed boss-bar chip flashes: `subtle` 5 s, `normal` 10 s, `strong` 20 s |

### Integers (0–100 opacity)

| Key | Default |
|-----|---------|
| `legacyItemBackgroundGradientTopOpacity` | 69 |
| `legacyItemBackgroundGradientBottomOpacity` | 100 |

### Tri-state (null = default, true, false)

| Key | Default | Effect |
|-----|---------|--------|
| `handleSpoilers` | null, which means on | Encodes `\|\|spoiler\|\|` in the guild and `/wg` messages vetsmod sends or relays, and shows received spoilers as hoverable labels |

### Set by their own commands

`/wv config` can't set these, because storing the value alone would not make it take effect:

- **`vetsAnniMode`** (`silent`, `passive` or `aggressive`) is written only by `AnniModeManager.transitionTo`: for `/wv anni <mode>` and for the automatic changes. [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md) §Mode state lists them.
- **`retroTextures`** and **`retroPartsOff`** are written only by `RetroModeManager`, for `/wv retro on|off`, `parts` and `only`, because a change shows only after the resource reload it starts. [vetsmod_retro.md](vetsmod_retro.md) owns the rest.

### `enabled`, the off switch

`/wv config` sets it, but hands the value to `VetsmodSwitch.setEnabled`, its only writer, since a stored value alone would not take effect either. Turning it off on Wynncraft does what leaving does, and on again what joining does; retro's pack and Wynntils settings follow, while `retroTextures` keeps the player's choice. While it is off, `/wv config` refuses every other key and is the only command left. [CLAUDE.md](CLAUDE.md) §Off Wynncraft has what it turns off.

## 3. API

`VetsConfig` has a getter and a setter per type (`get`, `getLong`, `getString`, `getTriState`). A setter saves the file at once, and does nothing for a key that has no default. It doesn't check the value: `/wv config` does that first, with `VetsConfigSchema.isFixedValue` and `LegacyItemStyle.isValidColor` and `isValidSprite`.

To add a key:

1. Add its name to `VetsConfigKeys` and its default to `VetsConfigDefaults.seed`. An old `config.json` gains it at the next save.
2. For a user-facing key, add it to `VetsConfigSchema.USER_CONFIG_KEYS`, and to `STRING_CONFIG_KEYS`, `INT_CONFIG_KEYS` or `TRISTATE_KEYS` unless it is a boolean. A string key that is neither a colour nor a sprite also needs its value list in `fixedValuesOf`.
3. Add it to the tables above.

## 4. USER_CONFIG_KEYS order (for /wv config listing)

`/wv config` prints the keys in the order of [VetsConfigSchema.USER_CONFIG_KEYS](../src/client/java/org/wynnvets/config/VetsConfigSchema.java), which groups related keys: the off switch, legacy items, world-join messages, anni, then the rest. Tab completion sorts them alphabetically.

## 5. Static defaults

`VetsConfigDefaults.seed` holds the default of every key in `VetsConfigKeys`.

The build's `generateConfigYml` task runs `VetsConfigDefaults.main`, which writes the same values, and the debug keys' (§8), to `config.yml` in the jar. `/wv config <key> default` restores from that file through `ShippedConfig`, so never edit it by hand. A tri-state's `default` clears the value instead. SnakeYAML, bundled in the jar, writes and reads the file.

## 6. Persistence

- **Loading** takes only values of the right type. Anything else, and any missing key, keeps its default. A key the mod doesn't know is dropped at the next save.
- **A file that can't be parsed** is moved aside as `config.json.bad-<epoch>`, and the defaults are used. The player has lost their settings and `/unlock` key until that file is repaired and moved back.
- **Saving** writes `config.json.tmp` and moves it over the old file, so a crash leaves the old file whole.
- **A tri-state** is left out of the file while it is null.

## 7. Colour resolution

[NamedColor](../src/client/java/org/wynnvets/config/NamedColor.java) holds the colour names: Minecraft's formatting colours, Wynntils' rarity colours (`unique` to `crafted`), common CSS colours, `legacy_orange` and `transparent`. [LegacyItemStyle](../src/client/java/org/wynnvets/config/LegacyItemStyle.java) turns the configured names and opacities into ARGB. `transparent` draws nothing, whatever the opacity.

## 8. Related config-adjacent state

[DebugConfigManager](../src/client/java/org/wynnvets/debug/DebugConfigManager.java) declares the debug keys, which are stored in the same file and set with `/wv debug set`. There is one, `itemDump` (default `false`): numpad `+` then dumps the hovered item to `vetsmod/dumps/items/`, and Shift + numpad `+` every item in the open container to `vetsmod/dumps/containers/`.

`DebugConfigManager.init()` must run before `VetsConfig.load()`, which reads only the keys already registered.

## 9. Quirks / gotchas

Keys are case-sensitive. Colour, sprite and fixed values are not: `/wv config` lower-cases what is typed.
