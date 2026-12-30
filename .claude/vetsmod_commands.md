---
name: vetsmod /wv Command Reference
description: vetsmod's command surface - the /wv tree and root /motd, the intercepted chat commands, the dump key and the chat buttons - with each entry's gates, handler and effects
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Commands Reference

§1 is the Brigadier tree: `/wv` and a standalone `/motd`. §2 is everything else a player can type, press or
click that vetsmod acts on: the commands its mixins intercept, the dump key, and its own chat buttons. Where
another doc owns a command's behaviour, its entry links there.

## 1. The `/wv` tree

### Registration

[`CommandRegistry.register`](../src/client/java/org/wynnvets/commands/CommandRegistry.java) adds `/motd` and
`/wv`, and mounts one `buildCommandTree()` per subtree that has a class of its own, each under its
[`Subsystem`](../src/client/java/org/wynnvets/subsystem/Subsystem.java), so one that fails to build costs only
itself:

| Subtree | Builder |
|---|---|
| `/wv debug` | [`DebugCommands`](../src/client/java/org/wynnvets/debug/DebugCommands.java), whose `tree` literal mounts [`AnniDebugCommands`](../src/client/java/org/wynnvets/debug/anni/AnniDebugCommands.java) and [`RetroDebugCommands`](../src/client/java/org/wynnvets/debug/retro/RetroDebugCommands.java) |
| `/wv distribute` | [`DistributeCommands`](../src/client/java/org/wynnvets/distribute/DistributeCommands.java) |
| `/wv laurels` | [`LaurelCommands`](../src/client/java/org/wynnvets/laurels/LaurelCommands.java) |
| `/wv retro` | [`RetroCommands`](../src/client/java/org/wynnvets/retro/RetroCommands.java) |
| `/wv extras` | [`ExtrasCommands`](../src/client/java/org/wynnvets/extras/ExtrasCommands.java), which mounts [`SudokuCommand`](../src/client/java/org/wynnvets/extras/sudoku/SudokuCommand.java) and [`PanoramaCommand`](../src/client/java/org/wynnvets/extras/panorama/PanoramaCommand.java) |

Fabric asks for the tree at every login, with a new dispatcher, and `VetsmodClient` adds it only on
Wynncraft, where it is added while vetsmod is turned off too. The one exception is below. `CommandRegistryTest`
builds the whole of it, so a throw anywhere in it, debug subtrees included, fails the tests.

Every node goes in as a guarded copy. When a Wynntils update has removed something a command uses, the command
answers with a red line, its parse gate refuses and its suggestions come back empty. Nothing is switched off by
that, so the rest of the subtree still works. Three are refused outright once their own part is off:
`/wv distribute`, whose steps would wait for events it no longer hears, `/wv line` and `/wv extras sudoku`.
`/wv config` is mounted first, and works whatever else is off. Once `Subsystem.CORE` is off it is the only one
left, and every server's login gets it, since vetsmod can no longer ask Wynntils whether this is Wynncraft.

A node with children but no command of its own goes to the server when typed bare, which answers
"Invalid command". A node given
[`CommandUsage.usage`](../src/client/java/org/wynnvets/commands/CommandUsage.java) prints a red "Usage: …"
line instead. A bare `/wv line`, `/wv anni rsvp` or `/wv debug tree anni registry` has none and still goes to
the server.

### Gates

The tables name these kinds of gate:

- **Parse gate:** a node's `.requires(…)`, tested live when a typed command is parsed. A refused node gets
  Fabric's red "Incorrect argument for command", and nothing reaches the handler or the server. A handler
  that tests its own parse gate again refuses only if the gate changes between the two.
  Tab completion reads a copy of the tree that Fabric makes when the server sends its commands, so
  [`CommandCompletionSync`](../src/client/java/org/wynnvets/commands/CommandCompletionSync.java) has the copy
  rebuilt within a tick of a gate's change.
- **Runtime gate:** the handler's own test, which prints a refusal and returns.

What each gate checks:

| Gate | Checks | Home |
|---|---|---|
| `isStaff()` | `StaffRankChecker`'s cached `/gu rank` answer: Captain+ in whatever guild the player was in when it last answered. Persisted, refreshed at most daily unless a caller forces it, as `/wv list world` does; cleared on leaving the guild or a guildless guild check | `GuildStateManager` |
| `isConfirmedStaff()` | `is_staff` from the last ok auth ack, which temporary-server resolves against the staff roster. An auth failure or leaving the server clears it | `GuildStateManager`, reading `V1ApiManager` |
| `isStaffOfAnyGuild()` | `isConfirmedStaff()`, or Captain+ in the current guild by Wynntils' live rank | `GuildStateManager` |
| `isChiefOfAnyGuild()` | the auth ack's confirmed rank is chief or owner, or Wynntils' live rank is Chief or Owner | `GuildStateManager` |
| `isUnlocked()` | `isReturners()`, or waitlist- or honourary-unlocked: an authenticated tier this session | `GuildStateManager` |
| `isReturners()` | `GuildChecker`'s unexpired `/gu stats` result, else Wynntils' guild name is "Returners" | `GuildStateManager` |
| `areFeaturesEnabled()` | the same as `isReturners()` | `GuildStateManager` |
| `isAuthenticatedThisSession()` | an ok auth ack has arrived, and no auth failure, newly stored `/unlock` key or leaving the game server has cleared it since. It does not follow the inbound socket, so it stays true across a socket drop | `GuildStateManager`, reading `UnlockManager` |
| `requireDebug` | `VetsLogger.isDebugEnabled()`, which `/wv debug true` turns on, and which startup restores when it was turned on less than three days earlier | `AnniDebugCommands` |
| `requireStaffOrOrganiser` | `isStaff()`, or the local player's UUID is among the cached anni snapshot's `organisers` (an injected snapshot counts) | `AnniDebugCommands` |
| the `/stream` mutex | refuses a change to passive or aggressive while Wynntils' streamer mode or `StreamerModeChatDetector` says `/stream` is on | `AnniModeManager.transitionTo` |

[vetsmod_guild_system.md](vetsmod_guild_system.md) §1 describes the guild and unlock state behind these.

**The off switch.** Every node but `/wv config` also has the parse gate `VetsmodSwitch.isEnabled()`, which the
tables leave out: `CommandRegistry.register` adds it to each `/wv` subtree, and the root `/motd` has it too, so
a turned-off vetsmod sends a typed `/motd` to the server. `/wv config` refuses every key but `enabled` instead
(below).

### Root `/motd`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/motd` | none | none | `CommandRegistry.motd` | Prints the guild MOTD for a Returners, guildless-and-waitlist-unlocked or honourary-unlocked player, else the plain MOTD, which also stands in for an empty guild MOTD | GETs `VetsApi.GUILD_MOTD` or `VetsApi.MOTD` |

`/wv motd` runs the same handler.

### `/wv help`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv help` | none | none | `HelpCommands.help` | The index. A gated command has a row only for a player who passes its gate. `/wv invite-force` and `/wv extras` are left off it for everyone | chat only |
| `/wv help config`, `check`, `laurels`, `return`, `staff`, `list`, `motd`, `anni`, `line`, `retro`, `debug`, `debug set`, `debug trigger` | none | none | `HelpCommands.helpX` | One page per command | chat only |

A page's `Requires:` footer is coloured for the player reading it: RED for a requirement they don't meet, GREEN
for one met by a local signal, AQUA for one the server has confirmed, WHITE for none.
[`HelpCommands`](../src/client/java/org/wynnvets/commands/HelpCommands.java) has the other colour rules, and
`HelpCommandsTest` compares every page whole, so a change of wording changes the test too.

### `/wv check` and `/wv invite-force`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv check <playerName>` | `isConfirmedStaff()` | the same | `CommandRegistry.check` | `UserInfoFetcher.checkUser` looks the name up and prints the Wynncraft profile, dazebot's membership snapshot and the guild-roster cross-checks. `CautionCommands.runCheckCautions` adds the caution history | HTTP: the name lookup cascade, the Wynncraft profile and guild rosters. WebSocket: `check_membership` and `caution_check` frames |
| `/wv invite-force <playerName>` | `isConfirmedStaff()` | the same | `CommandRegistry.inviteForce` → `InviteGate.forceDispatch` | Sends `/gu invite <playerName>` with no `InviteGate` check. The gate's `[Invite anyway]` button runs it | in-game `/gu invite` |

Both read the name with `StringArgumentType.string()`, so it is one unquoted token or a quoted string.

### `/wv return`, `/wv list`, `/wv staff` and `/wv motd`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv return` | none | `areFeaturesEnabled()` | `CommandRegistry.returnInfo` → `ReturnFetcher` | Prints the latest return-channel post and a link to the channel (below) | GETs `VetsApi.RETURN` |
| `/wv list` | ungated | `isUnlocked()` | `CommandRegistry.list` → `ListFetcher` | The online members, grouped by tier and by whether they have vetsmod. Staff are underlined and supporters glint | GETs `VetsApi.LIST`; Wynntils' lookup of the Returners guild; a `tablist` frame for a Returners caller (below) |
| `/wv list world` | ungated | `isStaff()` and `isReturners()` (below) | `CommandRegistry.listWorld` → `WorldListFetcher` | Finds each online member with `/find`, and groups them by region and server | in-game `/find` per member, and `/gu rank` for the gate; GETs `VetsApi.LIST`; Wynntils' guild lookup; the current name of each member `/find` missed, from Wynncraft by UUID or, without one, `PlayerLookup`; a `tablist` frame as above |
| `/wv list xp`, `/wv list graids` | ungated | `isUnlocked()` | `CommandRegistry.listLeaderboard` → `LeaderboardFetcher` | The all-time top 25, printed as `/gu list` prints guild XP. The server ranks them, so the top three are the laurel holders, and its XP sums every stint in the guild ([vetsmod_laurels.md](vetsmod_laurels.md)) | GETs `VetsApi.leaderboard(<metric>)` |
| `/wv staff` | ungated | `isUnlocked()` | `CommandRegistry.staff` → `StaffFetcher` | The online staff, by rank and then name | GETs `VetsApi.STAFF` |
| `/wv motd` | none | none | `CommandRegistry.motd` | As the root `/motd` | as `/motd` |

**The tab list.** For a Returners caller, `/wv list` and `/wv list world` also take in the tab list's guild
entries and send them to the server. Any other caller's tab list shows another guild, so it is never read.

**`/wv list world`'s gate.** The cached staff flag isn't tracked per guild, so `isReturners()` is checked as
well. A player the flag doesn't call staff gets a forced `/gu rank` check first, so that a fresh promotion counts,
with a yellow "We are still checking your permissions, please retry in a moment."; only within a minute of a
finished check is the answer the red refusal, "/wv list world is restricted to stewards."

**`/wv return`'s post** is a component from the server, which may hold any click Minecraft has.
[`ClickSafety`](../src/client/java/org/wynnvets/chat/ClickSafety.java) keeps those that only offer something, such
as a link, and turns a command into one that fills the chat box.
[`DiscordTimestamps`](../src/client/java/org/wynnvets/chat/DiscordTimestamps.java) expands Discord's
`<t:EPOCH:STYLE>` markup here, because only the client knows the reader's time zone. The link goes to the return
channel rather than the post, since the API sends no message id.

### `/wv anni`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv anni` | none | none | `CommandRegistry.anni` → `StampFetcher` | The anni status: the snapshot render (`AnniCommandRenderer`), else the stamp countdown | an `anni_query` frame on a cold cache, for a vet (`isEligibleForEnrichment()`) only; GETs `VetsApi.STAMP` for the countdown |
| `/wv anni silent`, `passive`, `aggressive` | none | the `/stream` mutex, for passive and aggressive | `CommandRegistry.anniMode` → `AnniModeManager.transitionTo` | Sets the anni mode and prints it; a refusal changes nothing | writes `vetsAnniMode`, `vetsAnniModeUserSet` and `vetsAnniUserMode` |
| `/wv anni rsvp hard`, `soft`, `revoke` | none | `isAuthenticatedThisSession()` | `AnniRsvpCommand` | Sends the RSVP, prints the result and, after any ok ack (a revoke of nothing included), pulls a fresh snapshot | an `anni_rsvp` frame, then an `anni_query` |

[vetsmod_mwe_anni.md](vetsmod_mwe_anni.md) owns all three: §"`/wv anni` render dispatch" the status, §Mode state
the modes, and §"`/wv anni rsvp`" the client, the auth chain and the decisions.

**RSVP closes 90 minutes before an anni**, in vets-anni and not here: it then refuses `hard` and `soft` with
"RSVP is closed (within 90 min of anni)", and never refuses a `revoke`.

### `/wv config`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv config` | none | vetsmod turned on | `ConfigCommands.configList` | Prints every key in `VetsConfigSchema.USER_CONFIG_KEYS` with its value | chat only |
| `/wv config <key>` | none | vetsmod turned on, unless the key is `enabled` | `ConfigCommands.configGet` | Prints one key's value | chat only |
| `/wv config <key> <value>` | none | as `/wv config <key>` | `ConfigCommands.configSet` | Sets the key, refusing a value of the wrong type or outside the key's list. `default` writes the value from the shipped `config.yml`, or clears a tri-state. String and int keys also take `reset`, its older alias | persists the config; `enabled` turns vetsmod off or on (`VetsmodSwitch.setEnabled`) |

[vetsmod_config.md](vetsmod_config.md) owns the keys. While vetsmod is turned off the refusal is a red "Vetsmod is off. /wv config
enabled true turns it back on.", which also follows, in gray, the line that turns it off; key completion then
offers only `enabled`.

### `/wv line`

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv line church`, `scrap`, `bat`, `hegea`, `lighthouse` | none | `areFeaturesEnabled()` | `CommandRegistry.lineToggle` → `TerritoryLineManager.toggle` | Toggles one territory's guild-XP boundary line and prints Enabled or Disabled | the first enable GETs `api.wynncraft.com/v3/guild/list/territory` |

The aliases map to territories in `TerritoryLineManager.LINE_ALIASES`:

- `church` → Forest of Eyes
- `scrap` → Corkus Sea Cove
- `bat` → Royal Barracks
- `hegea` → Fort Hegea
- `lighthouse` → Contested District

### `/wv debug`

No node has a parse gate, and only the `tree anni` subtree has a runtime gate.

| Command | Handler | What it does | Side effects |
|---|---|---|---|
| `/wv debug` | `DiagnosticsHandler.execute` | A diagnostics block in chat and a fuller report in the log | none |
| `/wv debug <true\|false>` | `DiagnosticsHandler.execute` | Turns `VetsLogger`'s debug flag on or off | writes `vetsDebugEnabledAt` |
| `/wv debug set` | `DebugCommands.debugConfigList` | Lists the debug config keys (`itemDump` is the only one) | chat only |
| `/wv debug set <key> [<value>]` | `DebugCommands.debugConfigGet`, `debugConfigSet` | Prints or sets a debug key | the set form persists the config |
| `/wv debug trigger <name>` | `DebugCommands` | One of the dumps below | chat or log; `forceChecks` also sends commands, and `breakSubsystem` lasts until a restart (below) |
| `/wv debug tree anni …` | `AnniDebugCommands`, `AnniSnapshotDebugCommands`, `AnniHighlightDebugCommands` | The anni debug harness (below) | see below |
| `/wv debug tree retro report [ingredients]` | `RetroDebugCommands.report` → `RetroAudit.run` | Writes the retro report and says where it went. It needs the retro pack drawn now ([vetsmod_retro.md](vetsmod_retro.md) §9) | writes a file under `vetsmod/dumps/retro/` |

The debug flag is more than logging: `requireDebug` tests it too. It survives a restart for three days after it
was turned on (`vetsDebugEnabledAt`), which `VetsmodClient` checks only at startup.

The trigger leaves:

- `charDump` — the glyphs U+E001–U+E040 in the `chat/prefix` font, 8 per line.
- `forceChecks` — reports what Wynntils and vetsmod each hold about the player's guild and staff rank, then
  forces a `/gu rank` and a `/gu stats` check, each skipped if one is already in flight. When Wynntils reports a
  guild, it also sends the registration again and, for a Returners player, prints the stamp again.
- `tabDump` — the tab list.
- `bossBarsDump`, `nametagsDump`, `zoneLinesDump`, `ghostsPromptDump` and `rsvpDump` — what each anni surface is
  working from ([vetsmod_mwe_anni.md](vetsmod_mwe_anni.md), Debug harness).
- `retroDump` — retro's setting, whether its pack is drawn now, why it stopped if it did, the parts that are off
  and the Wynntils settings it switched.
- `emotesDump` — whether emotes are on and drawn now, the row counts of their tables and every vetscord emote.
- `breakSubsystem <name>` — not a dump: it switches a `Subsystem` off until the game restarts, as a Wynntils
  update that breaks it would, to try the chat line and what is left without it.

**The anni debug harness** has the literals `snapshot`, `guess`, `external`, `time`, `zone`, `flash`, `mode`,
`scrollspot`, `alert`, `rsvp` and `registry`, which [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md) §Debug harness
describes. Every leaf needs debug logging (`requireDebug`). The `scrollspot` leaves also need
`requireStaffOrOrganiser`, and those that write to the server an authenticated session. These leaves act
outside the client's memory:

| Leaf | Effect |
|---|---|
| `snapshot dump` | writes a file under `vetsmod/dumps/anni/` |
| `snapshot refresh`, `guess` | an `anni_query` frame |
| `scrollspot set`, `here`, `clear` | an `anni_scrollspot_set` frame |
| `rsvp hard`, `soft`, `revoke` | the same as `/wv anni rsvp` |
| `mode set` | writes `vetsAnniMode`, past the `/stream` mutex |

### `/wv laurels`

It feeds the vets laurels what the server cannot compute. [vetsmod_laurels.md](vetsmod_laurels.md) §8 owns the
behaviour.

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv laurels update` | `isConfirmedStaff()` | the same, then `isReturners()` | `LaurelCommands.update` | Collects in game what the server's `collect` list asks for, as a `DistributeRuns` run | in-game `/guild manage` and Members-menu clicks; a `laurels_set` frame |
| `/wv laurels return <1\|2\|3> <playerName>` | `isConfirmedStaff()` | the same | `LaurelCommands.setPlace` | Puts the player on that place of the weekly-return podium | a `laurels_set` frame |
| `/wv laurels return clear` | `isConfirmedStaff()` | the same | `LaurelCommands.clear` | Empties the podium | a `laurels_set` frame |

The refusals are red: "/wv laurels update is restricted to the Returners guild.", and "/wv laurels is restricted to
authenticated stewards." from any of the three if the staff gate changes between parse and run. `update` prints a
gray "Nothing for this client to collect in-game." when the server's `collect` list asks for nothing this client
has a step for.

### `/wv extras`

Nothing gates these, and `/wv help` does not list them. [vetsmod_extras.md](vetsmod_extras.md) owns the behaviour.

| Command | Handler | What it does | Side effects |
|---|---|---|---|
| `/wv extras sudoku` | `SudokuCommand.run` | Opens the day's puzzle | a `sudoku_submit` frame for a result still unsent; `sudokuProgress` |
| `/wv extras panorama [on\|off]` | `PanoramaCommand` → `ExtrasPanorama.setOn` | Turns the Vetlas panorama behind the main menu on or off, and says whether it shows | `extrasPanorama`; `on` downloads the faces from i.wynnvets.org when they are missing |

### `/wv retro`

It switches the retro (2013) textures. [vetsmod_retro.md](vetsmod_retro.md) owns the behaviour, and §13 the parts.
Nothing gates it.

| Command | Handler | What it does | Side effects |
|---|---|---|---|
| `/wv retro on`, `/wv retro off` | `RetroCommands.toggle` → `RetroModeManager.setEnabled` | Stores the choice and prints one line saying what happens next: a resource reload, a wait for Wynncraft's pack, the one-time download of the old textures, or nothing until a restart after a failure. An answer that retro is on ends in "(Hover for credits)", which opens the README's Credits section | writes `retroTextures`; switches Wynntils settings or puts them back; reloads resources when the packs must change |
| `/wv retro` | `RetroCommands.state` | Whether retro is on, or why it stopped, and the parts that are off | chat only |
| `/wv retro parts` | `RetroCommands.parts` | Lists every part: its name, on or off, and what it covers | chat only |
| `/wv retro parts <part\|all> <on\|off>` | `RetroCommands.setPart` → `RetroModeManager.setPartsOff` | Turns the part, or every part, on or off | writes `retroPartsOff`; switches the parts' Wynntils settings while retro is active; reloads resources when a retro pack is loaded |
| `/wv retro only <part>` | `RetroCommands.only` → `RetroModeManager.setPartsOff` | Turns that part on and every other off | as above |

### `/wv distribute <name|@selector> <aspects|tomes|emeralds> <count>`

It hands a guild resource to members by driving the Guild Management menus.

| Command | Parse gate | Runtime gate | Handler | What it does | Side effects |
|---|---|---|---|---|---|
| `/wv distribute <name\|@selector> <aspects\|tomes\|emeralds> <count>` | `isStaffOfAnyGuild()` | `isChiefOfAnyGuild()`: "You must be a guild Chief or Owner to use /wv distribute." | `DistributeCommands.distribute` | Hands the resource to one player or to a selector's recipients | in-game `/guild manage` and GUI clicks; HTTP to the Wynncraft guild API and, for aspects, the opt-out list (`VetsApi.NO_ASPECTS`) |

The two gates differ, so staff below chief see the command and get the red line on running it
([vetsmod_distribute.md](vetsmod_distribute.md) §1).

- `<name>` — one space-delimited token (`NameOrSelectorArgument`), because Brigadier's own string argument
  can't read an unquoted `@`.
- `<resource>` — one press sends 1 Aspect, 1 Tome or 1024 Emeralds.
- `<count>` — 1 to 255, a cap against a typo'd bulk send.

The target decides who receives and what `<count>` means. An `@` token that is no selector is refused before
any lookup.

| Selector | Recipients | `<count>` means |
|---|---|---|
| *(literal name)* | that one player, resolved current→legacy via wapi | presses sent to them |
| `@random` | `min(count, roster)` random members | number of picks, one each (see `vetsmod_distribute.md` §5 on tile-name collisions) |
| `@objectives` | members whose tile shows a completed guild objective | total rewards, split evenly, random +1 for the remainder |
| `@graids` | members appearing in the guild log's graid entries | total rewards, proportional to participation frequency |
| `@split` | all three pools in sequence | total rewards, thirds, remainder randomised |

[vetsmod_distribute.md](vetsmod_distribute.md) owns the rest: the menu routes, the tick constants, the opt-out
and the failure matrix.

## 2. Intercepted commands and other inputs

Except for the chat buttons that use a §1 command, none of this goes through Brigadier. Two mixins hook the
`HEAD` of `ClientPacketListener.sendCommand`, where Fabric runs §1's commands too:
[`UnlockCommandMixin`](../src/client/java/org/wynnvets/mixin/client/command/UnlockCommandMixin.java) for
`/unlock`, and
[`GuildChatCommandMixin`](../src/client/java/org/wynnvets/mixin/client/chat/GuildChatCommandMixin.java), which
hands every other command to
[`GuildChatDispatcher.intercept`](../src/client/java/org/wynnvets/chat/dispatcher/GuildChatDispatcher.java)
through [`InterceptGuard`](../src/client/java/org/wynnvets/chat/dispatcher/InterceptGuard.java).
[vetsmod_mixins.md](vetsmod_mixins.md) owns the hooks.

- **Typed input arrives normalised.** The chat screen trims a line and collapses its runs of spaces, so a typed
  `/v ` arrives as `v`.
- **vetsmod's own sends pass through.** `GuildChatDispatcher.sendCommandBypassed` sends a command the intercept
  would otherwise catch again, such as an allowed `/gu invite`. Commands queued through Wynntils (`/msg`,
  `/find`, `/gu rank`) do meet the hooks, and match no prefix.
- **A click takes another path.** A button that runs a command calls `sendUnattendedCommand`, which no vetsmod
  mixin hooks. It works for a §1 command, but one that named an intercepted command would miss
  `GuildChatDispatcher`, so such a button fills the chat box instead and the player presses Enter.
- **A failure never turns a private line into a public one.** `InterceptGuard` stops the commands only vetsmod
  knows, `/v` and the staff commands among them, when they fail and once `Subsystem.CHAT` or `CORE` is off, and
  says so in red. It lets every other through as typed, `/g` and `/gu invite` included. `InterceptGuardTest` fails
  when `GuildChatDispatcher` takes a command that neither it nor the test lists.

### `/unlock`

`/unlock <key>` stores the player's vetsmod key, the bearer token dazebot's `/vetsmod` Discord command issues.

1. `UnlockCommandMixin` catches the word `unlock` in any letter case, and a bare `/unlock` prints its usage.
   Off Wynncraft it passes through, unless its argument looks like a vetsmod key: that is stopped with a red
   "Not sent: …" line, so the key reaches no other server. The same goes for Wynncraft once `Subsystem.CORE` is
   off. While vetsmod is turned off it always passes through.
2. `UnlockManager.tryUnlock` checks the key's shape (32 to 200 URL-safe base64 characters). One that fails
   prints a red line and stores nothing.
3. It stores the key, forgets the session's old verdict and sends an `auth` frame. With the socket down the
   frame goes out at the next connection. Either way the player sees "Saved your key. Verifying with the
   server…".
4. The server's ack prints "Authentication verified - tier: <tier>" or "Authentication failed: <reason>.".

[vetsmod_guild_system.md](vetsmod_guild_system.md) §4 owns the key, the tiers and where those lines show, and §5
the warning a Returners player without a key gets.

### The intercepted prefixes

`GuildChatDispatcher.intercept` matches these in any letter case. Off Wynncraft, or while vetsmod is turned off, none of them is, and every
command goes to that server. On Wynncraft, a command whose gate fails passes through too, sent as typed, unless
its row says otherwise. The staff commands match their bare word as well, and print their usage line for it.

| Typed | Gate | Handler | What happens |
|---|---|---|---|
| `/g <message>` | none | `handleGuildChat` | Relayed to the bridge for a guildless waitlist-unlocked player (`waitlist`) and for a Returners player in a world queue (`queue`), where the game would drop it. A Returners line with a `\|\|` spoiler is re-sent encoded, or refused if that passes Wynncraft's 253 characters. Anything else passes through |
| `/wg <message>` | `isUnlocked()` | `handleHonouraryChat` | Relayed as `honourary` for an honourary-unlocked player; anyone else gets a red refusal |
| `/v <message>` | `isUnlocked()`, then `isStaff()`, whose failure also starts a rank refresh | `handleStaffChat` | Echoed, and sent to every other online staff member as `/msg <name> 🔐<message>`. Refused during `/stream` and above 232 characters, which keeps the `/msg` within 256 for a 16-character name |
| `/a <message>` | as `/v` | `handleAnnounce` | Re-sent as `g ‼<message>`. Refused above 252 characters: the `‼` takes one of Wynncraft's 253, and a longer line is dropped without a reply |
| `/encourage <version>` | as `/v` | `handleEncourage` | Re-sent as the `/g` line that tells players without vetsmod to get it ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §12) |
| `/wv check <playerName>` | `isUnlocked()`, then `isConfirmedStaff()`, which refuses in red | `handleWvCheck` | As §1's, with the rest of the line as the name |
| `/gu invite <name>`, `/guild invite <name>` | `isUnlocked()`, then `isReturners()` | `InviteGate.checkInvite` | The invite gate, below |
| `/caution <name> [message]` | `isUnlocked()`, then `isConfirmedStaff()` | `CautionCommands.runCaution` | Asks for a preflight (`caution_add`), and commits at once if the caution crosses no threshold |
| `/caution-go <name> [message]` | as `/caution` | `CautionCommands.runCautionGo` | Commits a caution with no preflight (`caution_add` with `confirm`) |
| `/warn <name> [message]` | as `/caution` | `CautionCommands.runWarn` | Commits a formal warning (`warn_add`) |
| `/eject <name> <message>` | as `/caution` | `CautionCommands.runEject` | Commits an eject (`eject_add`) |

**The relays** (`/g`'s two and `/wg`) encode spoilers while `handleSpoilers` is on, remove the banned characters
([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §4) and echo the line locally. With the inbound socket down
they send nothing and print a red "Not sent" line, since the frame would be dropped in silence. The queue relay
does the same for a player whose guild rank nothing knows, since the server requires one
([vetsmod_guild_system.md](vetsmod_guild_system.md) §1). A line over 256 characters once its spoilers are encoded
is refused in red too, since the server would cut it there. A line the server refuses after the echo gets a
red "Not delivered (<reason>)". A lost socket, or no reply within 15 s, prints nothing, because the line may
well have been delivered.

**The staff check.** `/v`, `/a` and `/encourage` also need the server's staff list to have the player
(`DispatchCoordinator`). A player it can't confirm gets a yellow notice, and nothing is sent
([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §9).

**A typed `/wv check` meets Fabric's hook first** ([vetsmod_mixins.md](vetsmod_mixins.md) §"Injection
priorities"), so it goes to §1's node, and a player who is not confirmed staff gets Fabric's "Incorrect argument
for command". The intercept sees only a spelling Fabric rejects at the root, such as `/WV check X`.

**The caution family.** Each command sends a staff-action frame and prints the server's answer. temporary-server
checks that the session is staff's, and dazebot records the action.

- A `/caution` that would cross a threshold commits nothing and comes back as `would_trigger`. The player gets
  the buttons listed below, each of which fills the chat box with a `/caution-go`.
- Any of the four can reach the eject threshold. The ack then says `triggered="eject"`, and vetsmod sends the
  `/gu kick` or `/gu rank … recruit` that it suggests.
- A commit whose reply never comes (45 s, or a lost socket) prints "Outcome unknown … run /wv check <name>", not a
  failure: the server may have recorded it, and a retry would add the points again. Nothing is sent in game.

**The invite gate.** [`InviteGate`](../src/client/java/org/wynnvets/commands/InviteGate.java) cancels a Returners
player's invite, checks the target and then sends `/gu invite` itself. Its Javadoc has the rules: who is refused,
what staff and other members are told, and when it fails open.

- A player who is not confirmed staff needs an authenticated session of tier `member`, since temporary-server
  answers nobody else. While that can still come (a key being checked, or the re-auth after joining Returners)
  the line is a yellow "please retry in a moment", else a red one saying to get a key.
- They are never told which check failed, nor anything from the blocklist.

**A guild command goes only to the name that was typed.** When the server or a lookup answers with another name, as
it does for an old name or a UUID, `NameMismatch` says what was not sent and prints a button that fills the chat
box with the command for the name it found.

`/msg` is not intercepted.

### Other inputs

| Input | Gate | Handler | What happens |
|---|---|---|---|
| Numpad `+` | `itemDump` on (`/wv debug set itemDump true`) | `DebugKeyHandler` → `ItemDumpHandler.dump` | Writes the hovered item to a JSON file under `vetsmod/dumps/items/`. [vetsmod_retro.md](vetsmod_retro.md) §9 has its retro block |
| Shift + numpad `+` | as numpad `+` | `DebugKeyHandler` → `ContainerDumpHandler.dump` | Writes every item of the open container to one JSON file under `vetsmod/dumps/containers/`, the player's own slots included |
| Typing in the chat box while in a world queue | none | `CommandSuggestionsMixin` | Hides the chat box's usage hint and its red parse error ([vetsmod_mixins.md](vetsmod_mixins.md)) |

vetsmod's own chat buttons:

| Button | Where | Click | Result |
|---|---|---|---|
| `[Invite anyway]` | the invite gate's staff warning | runs `/wv invite-force <name>`, or fills the chat box with it when the name is not the one typed | works: a §1 client command |
| `[Silent]` / `[Passive]` / `[Aggressive]` | `/wv anni`'s imminent form | runs `/wv anni <mode>` | works: a §1 client command |
| `[Confirm and send]` / `[Send generic warning]` | the `/caution` preflight | fills the chat box with `/caution-go …` | works after Enter |
| `[Type a custom warning]` | the `/caution` preflight, when no reason was typed | fills the chat box with `/caution-go <name> ` | works after Enter |
| `[Hard]` / `[Soft]` | `/wv anni`'s far-out RSVP line | fills the chat box with `/wv anni rsvp hard` or `soft` | works after Enter |
| `[/gu kick <name>]` / `[/gu rank <name> recruit]` / `[/gu invite <name>]` | `NameMismatch`, when a commit or the invite gate found another name than the one typed | fills the chat box with it | `/gu invite` runs the gate again; the rest are Wynncraft commands |
| player names | `/wv list`, `/wv list world` | fill the chat box with `/msg <name> ` | a Wynncraft command |
| `[We suggest: /toggle ghosts none]` | the anni ghosts prompt | fills the chat box with it | a Wynncraft command |

Links in chat (Discord, the anni site, URLs in messages) open a browser and run no command.

## 3. Suggestion providers

Every suggestion provider in the tree, by builder. A node with no provider and only literal children gets its
suggestion list from Brigadier (§4).

| Provider | On | Offers |
|---|---|---|
| `ConfigCommands.SUGGEST_CONFIG_KEYS` | `/wv config <key>` | the keys in `VetsConfigSchema.USER_CONFIG_KEYS` |
| `ConfigCommands.SUGGEST_CONFIG_VALUES` | `/wv config <key> <value>` | values by key type (below) |
| `DebugCommands.SUGGEST_DEBUG_CONFIG_KEYS` | `/wv debug set <key>` | the keys in `DebugConfigManager.DEBUG_CONFIG_KEYS` |
| `DebugCommands.SUGGEST_BOOLEAN_VALUES` | `/wv debug set <key> <value>` | `true`, `false` |
| `AnniDebugSuggestions.SUGGEST_DUMP_FILES` | `snapshot inject file <name>` | the `.json` files in `vetsmod/dumps/anni/`, without the extension |
| `AnniDebugSuggestions.SUGGEST_PRESETS` | `snapshot inject preset <name>` | the bundled preset names |
| `AnniDebugSuggestions.SUGGEST_EXTERNAL_MODES` | `external <mode>` | `auto`, `true`, `false` |
| `AnniDebugSuggestions.SUGGEST_TIME_OFFSETS` | `time <seconds>` | offsets from one minute to twelve hours, and `-60` for the not-announced form |
| `AnniDebugSuggestions.SUGGEST_ZONE_ACTIONS` | `zone <action>` | `enter`, `exit` |
| `AnniDebugSuggestions.SUGGEST_FLASH_FIELDS` | `flash <field>` | `role`, `world`, `party`, `rsvp` |
| `AnniDebugSuggestions.SUGGEST_MODES` | `mode set <mode>` | `silent`, `passive`, `aggressive` |
| `AnniDebugSuggestions.SUGGEST_ALERT_FIELDS` | `alert <field>` | `role`, `world`, `party`, `rsvp`, `zone`, `world_ready` |
| `AnniDebugSuggestions.SUGGEST_REGISTRY_ROLES` | `registry set <username> <role>` | the role codes and `other` |
| `DistributeCommands.suggestGuildMembers` | `/wv distribute <name>` | the `@`-selectors and, once Wynntils' member cache is filled, the guild members from `Models.Guild.getGuildMembers()` |
| `DistributeCommands.suggestCounts` | `/wv distribute … <count>` | `DistributeCommands.COMMON_COUNTS` |

The anni rows are under `/wv debug tree anni`.

**`SUGGEST_CONFIG_VALUES` by key.** Boolean and tri-state keys suggest `default`, `true` and `false`. The others
suggest `default` and `reset`, then opacities for an int key, and for a string key the colour names, the sprite
names or the key's own list (`VetsConfigSchema.fixedValuesOf`).

## 4. Things to know when adding commands

- Register a subcommand in `CommandRegistry.register()`, or give a whole subtree its own `buildCommandTree()` and
  `mount` it there under its `Subsystem`. The guards come with that. Pass a lambda, as `Subsystem` says.
- A command you add to `GuildChatDispatcher.intercept` that Wynncraft lacks also goes in `InterceptGuard`'s `OWN`.
- Gate with a predicate from §1's table. Put a refusal that should explain itself in the handler, since a
  `.requires` refuses with Fabric's own line.
- Keep a `.requires` under `/wv` cheap and free of side effects, because `CommandCompletionSync` tests every one
  of them each client tick.
- Give a node that needs an argument after it `.executes(CommandUsage.usage("/wv …"))`, so typing it bare prints a
  usage line instead of going to the server.
- Don't block the render thread: the fetchers return a `CompletableFuture`.
- Answer with `ChatUtils.sendLocalMessage`, or `sendLocalMessageNewBlock` for the first line of a response, which
  brings back the full badge. Both are safe from any thread.
- **Spell a fixed set of choices as literal children,** as `hard`, `soft` and `revoke` are under `rsvp`. Brigadier
  then completes and checks them by itself. Keep `StringArgumentType.word()` with a `SuggestionProvider` for a set
  that is open or computed at run time. Some debug commands take a fixed set through `word()` all the same; each
  checks the word except `alert`'s, which reports "triggered" for a field it doesn't know.
