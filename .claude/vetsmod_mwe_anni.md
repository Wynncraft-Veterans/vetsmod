---
name: vetsmod MWE/anni subsystem
description: The annihilation subsystem — snapshot pipeline, time windows, modes, `/wv anni` and the anni-motd, boss bar, highlights, aggressive mode, RSVP, party report, config keys, debug harness.
type: project
---

# vetsmod MWE/anni subsystem

vets-anni decides who plays what, where and with whom. vetsmod shows that in the game: in chat, on a boss bar, on the players around you and in the world. This doc covers what spans classes: the data flow, the time windows, the settled decisions, the config keys and the debug harness. One class's behaviour is in its Javadoc.

## Package layout

| Package | Holds |
|--|--|
| `mwe.anni` | `AnniPartyReporter` (§Party back-report) and `ScrollSpotMarkerProvider` (§Aggressive mode) |
| `mwe.anni.state` | `AnniSnapshot`, its cache and field readers, and `AnniWindows` |
| `mwe.anni.network` | The anni frames: sender, router and one client per awaited reply |
| `mwe.anni.mode` | `AnniMode`, `AnniModeManager` and the two classes that change the mode by themselves |
| `mwe.anni.render` | `/wv anni` and the anni-motd |
| `mwe.anni.bossbar` | The synthetic boss bar and its flashes and pings |
| `mwe.anni.outline` | Player outlines and nametags |
| `mwe.anni.zone` | The anni zone and its lines in the world |
| `mwe.anni.aggressive` | The aggressive-mode gate, the chat alerts and the ghosts prompt |
| `mwe.anni.command` | `/wv anni rsvp` and the scroll-spot commands |
| `debug.anni` | `/wv debug tree anni` (§Debug harness) |

Outside those packages: `fetcher.polling.AnniSnapshotPoller` and `AnniStampPoller`, `fetcher.ondemand.StampFetcher`, `listeners.PartyRosterListener`, and the mixins `BossHealthOverlayMixin`, `EntityGlowingMixin`, `EntityOutlineColorMixin` and `NametagMixin` ([vetsmod_mixins.md](vetsmod_mixins.md)).

## Snapshot pipeline

Every surface reads one object: the `AnniSnapshot` in `AnniSnapshotCache`. vets-anni builds it per player, and its `event` block is null only when vets-anni has never had an anni. It arrives two ways:

- **Push.** vets-anni tells temporary-server about each write at once ([server_api_reference.md](server_api_reference.md) §2), and temporary-server sends the player's new snapshot as an `anni_state` frame on the outbound socket. It also polls vets-anni, every 10 s from T-2h to T+30m and every 5 min otherwise, which catches a missed write and what no write announces, such as the stamp going null. Only an authenticated outbound socket gets them ([vetsmod_networking.md](vetsmod_networking.md) §1), so a player with no key, or of tier `other`, never does.
- **Pull.** `AnniQueryClient.query()` sends `anni_query` on the inbound socket. The frame names no player, so the server answers an unauthenticated session with an error and the pull resolves to null. The server answers from its cache when that is under 15 s old, else from vets-anni with a 3 s limit, else from the old cached copy.

What pulls:

- every inbound connect, for everyone (`AnniWsHandler.register`)
- on an empty cache, the world-join message (Returners) and `/wv anni` (any vet), through `StampFetcher`
- `AnniSnapshotPoller`, every 30 s from T-90m to the start. Its gate reads the stamp already cached, so it never fills an empty cache
- a successful `/wv anni rsvp`, and the debug harness's `snapshot refresh` and `guess`

So a cold start never waits for the push, which comes only when something changes, and never without an authenticated outbound socket. A new component that needs a warm cache after a join gets one for free, but only for a player with a key.

Cache listeners run on whichever thread stored the snapshot: normally the WebSocket reader, or the client thread for a debug inject. Hop to the client thread with `McUtils.mc().execute(...)` before touching game state. The cache can go back to null in a running session (`snapshot clear`), so always null-check `latest()`.

`schemaVersion()` is never checked. A field an older server doesn't send reads as null or empty, and its surface shows less.

## Anni time windows

Each is measured against the announced stamp, `event.stamp_epoch`:

| Window | Span | Where | Used by |
|--|--|--|--|
| Hot window | T-2h to T+30m, both edges in | `AnniWindows.inHotWindow` | highlights, aggressive mode |
| Hot window's end | T+30m | `AnniWindows.hotWindowClosed` | the mode reset (`AnniWindowWatcher`) |
| Bar and poll window | from T-90m | `AnniWindows.BAR_WINDOW_SECONDS` | the boss bar, to T-20s; `AnniSnapshotPoller`, to T |
| Drop-dead | T-20s | one constant each in `VetsBossBarManager` and `VetsBossBarContentBuilder`; change both together | the boss bar |
| Party report | 2 h either side | `PartyRosterListener.ACTIVE_WINDOW_SEC` | the party report |
| Far-out or imminent | T-2h | `AnniCommandRenderer.TWO_HOURS_SECONDS` | the form of `/wv anni`, and its RSVP prompt |

- **They are separate on purpose**, even where the numbers match. Widening the bar to 2 h would show it half an hour earlier and poll a third more; narrowing the highlights to 90 m would take away their first half hour.
- **1800 s is T+30m, after the start.** Nothing happens at T-30m.
- **Two things are 90 minutes.** vets-anni also closes RSVPs at T-90m. That cutoff is the server's, has no constant here and is unrelated to `BAR_WINDOW_SECONDS`.
- **`HOT_WINDOW_AFTER_SECONDS` must equal vets-anni's `SNAPSHOT_STAMP_GRACE_SECONDS`.** vets-anni clears `announced` at the start but sends the stamp for that long after it, then null, and a null stamp closes the window early. Nothing checks the two against each other.

The bar's own gate is the window or the zone: walking into the anni zone shows it however early.

## Snapshot field accessors

The boss bar's flashes and the chat alerts both diff `role`, `partyOrdinal`, `partyWorld` and `rsvpNotice`. Read those through `AnniSnapshots`, so that both agree on what counts as unassigned and as no RSVP: an absent party ordinal parses as 0, and a revoked RSVP still carries its old notice.

## Mode state

| Mode | Shows |
|--|--|
| `silent` | Nothing on screen. `/wv anni`, the anni-motd and the party report still work |
| `passive` | The boss bar and the player highlights |
| `aggressive` | Passive's, plus §Aggressive mode |

Three config keys hold it:

| Key | Written by | Holds |
|--|--|--|
| `vetsAnniMode` | every `AnniModeManager.transitionTo` | The mode in force |
| `vetsAnniModeUserSet` | `Source.USER_COMMAND` only | Whether the player ever picked a mode |
| `vetsAnniUserMode` | `Source.USER_COMMAND` only | The mode they picked |

The last two let an explicit pick survive the automatic changes. `preferredMode()` is the pick, or without one `passive` for a vet and `silent` for anyone else; every automatic restore goes back to it. None of the three can be set with `/wv config`.

**All writes go through `AnniModeManager.transitionTo`**, which holds the `/stream` mutex: it refuses `passive` and `aggressive` while either Wynntils or `StreamerModeChatDetector` says the player is streaming, and leaves the mode as it was. `silent` is never refused. Only `/wv anni <mode>` explains a refusal in chat.

What changes the mode without a command:

| When | To | Who |
|--|--|--|
| Entering a world, a guild update or check, an ok auth ack | The default for the player's standing, if they never picked a mode | `applyStartupDefaultIfNeeded`, from `GuildLifecycle` and `UnlockManager` |
| Wynncraft prints that streamer mode was enabled | `silent` | `StreamerModeChatDetector` |
| Wynncraft prints that it was disabled | `preferredMode()` | `StreamerModeChatDetector` |
| The first snapshot after T+30m | `preferredMode()` | `AnniWindowWatcher` |

So a vet who never touched the setting is in `passive` soon after joining, although the default on disk is `silent`. If Wynntils still reports streaming when the disabled line arrives, the restore is refused and nothing retries it: the mode stays `silent` until the next row of this table, or a command.

## `/wv anni` render dispatch

`CommandRegistry.anni()` → `StampFetcher.fetchStampAndCreateAnniCommandMessage()` → `AnniCommandRenderer.render(snapshot)`.

1. With a cached snapshot, render it. With an empty cache, a vet pulls one first, for up to 8 s.
2. Without a snapshot, or when the renderer declines, fall back to the plain countdown from `GET /v1/outbound/stamp`, then to `AnniStampPoller`'s last stamp, then to a red "not yet been announced" line. That last line therefore also covers a failed fetch.

Each list element is a chat block with its own `[VETSMOD]` badge.

An anni counts as announced while `event.announced` is set and its stamp is ahead. The renderer tests that before it asks whether the player is external, so once an anni has started everyone gets the not-announced form.

| Form | When | Shows |
|--|--|--|
| Not announced | No stamp ahead | For a vet: the headline, the dashboard link with their eligible roles, the prediction, and a block for a player without roles. For an external user: a red headline and the prediction |
| Far out | Over 2 h to go | Countdown and stamp, role, RSVP with a `[Hard]`/`[Soft]` prompt, attendance chance, party, world and host |
| Imminent | 2 h or less | The same without the RSVP prompt, then a second block with the mode buttons |
| Declined | Announced, external user | The plain countdown of step 2 |

### Not-announced registration block

vets-anni marks a player registered only when they hold a role, so a player without one gets the red nudge to choose roles on `anni.wynnvets.org/me`. The nudge brings its own link, which replaces the dashboard link line. The four-line fill-only explainer is for a registered player without roles, which vets-anni doesn't send today; the `member_no_anni_fill` preset shows it.

### `isExternal()` — vets-tier detection

The negation of `GuildStateManager.isEligibleForEnrichment()`: a Returner, a guildless player with the waitlist unlocked, or an honourary is a vet. This is deliberately not the auth tier: the registration nudge exists for the very players who have not linked through `~vetsmod` yet.

`OutboundDisplayHandler.shouldDisplayMessages` has its own copy of the three checks, so change both. `/wv debug tree anni external` overrides the result.

### Prediction line

`Prediction: 72h from now | Jun 19 @13:52±~3h`. Past the median it says "overdue". The ± is the standard deviation of the uniform window the snapshot carries (its width / √12), because a reader takes ± to mean "probably within". `vetsAnniShowPrediction` turns the line off.

### Role styles

`AnniHoverBuilder.displayRole`, by `vetsAnniRoleStyle`:

| Code | `descriptive` (default) | `short` | `formal` |
|--|--|--|--|
| `TANK` | TANK | TANK | TANK |
| `HEAL`, `HEALER` | HEALER | HEAL | HEALER |
| `PRIMARY` | BOSSKILL | PRIM | PRIMARY |
| `SECONDARY` | SUNKILL | SUNK | SECONDARY |
| `TERTIARY` | MOBKILL | MOBK | TERTIARY |
| `FILL` | FILL | FILL | FILL |

Chat spells roles and RSVPs out by default. The boss bar ignores this key: it always uses its own four-letter codes and `HrdRSVP`, `SftRSVP` and `NotRSVP`, because it has no room for more. Don't hard-code those short forms in chat.

### RSVP / attendance / board labels

A player's notice comes from `rsvp.notice` while they have an RSVP that isn't revoked, else from `attendance.notice_effective`. The two spell the same state differently:

| State | `rsvp.notice` | `attendance.notice_effective` | Colour | In chat | On the bar |
|--|--|--|--|--|--|
| Hard RSVP | `hard` | `rsvp_hard` | aqua | RSVP-HARD | HrdRSVP |
| Soft RSVP | `soft` | `rsvp_soft` | green | RSVP-SOFT | SftRSVP |
| Walk-in, on time | | `attend_early` | yellow | RSVP-NONE | NotRSVP |
| Walk-in, late | | `attend_late` | red | RSVP-NONE | NotRSVP |
| None known | | | gray | RSVP-NONE | NotRSVP |

In chat take the colour from `AnniHoverBuilder.noticeColor`. The bar's `rsvpChip` keeps a table of its own with the same colours: the bar's labels are its own, so the two stay apart.

The role, attendance and party lines follow `board.state` (`unplaced`, `unassigned`, `wont_assign` or `party`); `AnniStatusSections` has the wording. Only the party line shows the board's `wont_reason`, and the attendance line shows only for the last three states.

## anni-motd (world-join)

`WorldJoinAnnouncer` → `StampFetcher.fetchStampAndCreateMessage()` → `AnniMotdRenderer.render(snapshot)`. It prints for Returners, while `vetsAutomessage` and `printANNI` are on. Without a cached snapshot that has an anni ahead it is the plain countdown, or nothing. On an empty cache it also starts a pull, for the other surfaces, and doesn't wait for it.

```
Annihilation returns in 7.2h!
You have been assigned to TANK with Party 2 on EU5
```

The second line follows `board.state`, and `vetsAnniPromptRsvp` turns it off:

| `board.state` | Second line |
|--|--|
| `party` | You have been assigned to `<role>` with Party `<n>` on `<world>` |
| `unassigned` | You aren't yet assigned and `<RSVP clause>`! |
| `unplaced` | You're not yet on the placement queue and `<RSVP clause>`! |
| `wont_assign` | You won't be assigned - `<reason>`. |

The clause is "are hard RSVP'd", "are soft RSVP'd", "are walking in early", "are walking in late" or "have not RSVP'd". The hours are decimal here and hours and minutes in `/wv anni`.

## Boss bar

A synthetic bar in vanilla's `BossHealthOverlay#events`. While it is up, `BossHealthOverlayMixin` draws only ours. The gate, the two T-20s cut-offs, the notches and why the server's bars are filtered from drawing rather than from the map are in `VetsBossBarManager`'s Javadoc. The countdown, assigned and seeking texts are in `VetsBossBarContentBuilder`'s, and the flashes and pings in `FlashTracker`'s.

- **The pings follow the bar.** A changed assignment plays no sound while the bar is down, whatever the reason it is down.
- **Its role colours are its own**, from the spec: `TANK` is blue and `FILL` dark aqua. `AnniOutlinePalette` serves chat and the outlines. Don't merge the two.
- **Bar colour: never PINK.** Wynncraft's resource pack makes `boss_bar/pink_background.png` and its progress sprite transparent, so that its own pink bars show as bare text: every text-only Wynncraft bar that `/wv debug trigger bossBarsDump` lists is `color=PINK overlay=PROGRESS`. A pink bar of ours would lose its background and notches. Which colours are known to draw is in [vetsmod_rendering.md](vetsmod_rendering.md) §6.

## Player highlights

While the gate in `AnniOutlineTicker`'s Javadoc holds, nearby players fall into three tiers (`AnniOutlineRegistry`):

| Tier | From the snapshot | Outline and nametag |
|--|--|--|
| Own party | `board.party.members` | The role's colour: `FILL` white, `TANK` aqua, `HEAL` green, `TERTIARY` light purple, `SECONDARY` yellow, `PRIMARY` red (`AnniOutlinePalette`) |
| Another vets party | `event.all_parties` (schema v2) | Light grey |
| Outsider | Not in either | No outline, dark-grey nametag |

Outlines and nametags have a key each, and the gate needs at least one of them on. It also needs the hot window and the zone, where the boss bar takes its window or the zone: recolouring every player nearby is the most intrusive part of the UI. From T-20s to T+30m the bar is gone and the highlights stay.

How it reaches the screen:

- `AnniOutlineTicker` sets the Wynntils glow colour on registry members, and Wynntils writes it to the render state. `EntityGlowingMixin` makes those players count as glowing.
- `EntityOutlineColorMixin` clears the outline of outsiders, so Wynncraft's own team outlines disappear. The two never act on the same player, bar the tick in which somebody enters or leaves the registry.
- `NametagMixin`'s anni branch recolours the nametag. It runs before the supporter glint, so a supporter in a vets party shows their role colour until the gate closes.

[vetsmod_mixins.md](vetsmod_mixins.md) has the injection points and why each is where it is. When a nametag colour looks wrong, start with `/wv debug trigger nametagsDump`.

## Aggressive mode

Four surfaces share one flag, `AnniAggressiveTicker.isAggressiveActive()` (aggressive mode, inside the hot window), and have a config key each:

| Surface | Class | Key |
|--|--|--|
| Zone lines in the world | `AnniZoneLineRenderer` | `vetsAnniZoneLines` |
| A waypoint on the party's scroll spot | `ScrollSpotMarkerProvider` | `vetsAnniScrollWaypoint` |
| Chat alerts | `AggressiveAlertDispatcher` | `vetsAnniChatAlerts` |
| The ghosts prompt on entering the zone | `GhostsPromptHandler` | `vetsAnniGhostsPrompt` |

When a Wynntils update breaks one of them, all four go off together (`Subsystem.ANNI_AGGRESSIVE`, which the flag asks), and the mode does what passive does until the game restarts. Only the chat alerts can break by themselves (`ANNI_ALERTS`).

### Locked decisions

1. **The flag asks for mode and window, not for the zone.** Aggressive help is for getting to the anni as much as for being there. The zone lines still appear only on approach, since each disc is culled by distance.
2. **Two readiness alerts**: at T-10m when the player isn't on their party's world, and at T-5m when they aren't in the zone. Each fires at most once per anni and session.
3. **The ghosts prompt goes by visible ghosts** (`Models.Player.isPlayerGhost`), because the client can't read the setting.
4. **Chat alerts cover role, world, party and RSVP changes**, and not the attendance band or who else is in the party.
5. **The scroll waypoint has a dark-red beam,** which clashes with none of the other anni colours. Wynntils can also draw a marker without a beam ([vetsmod_rendering.md](vetsmod_rendering.md) §6).
6. **The scroll-spot commands live under `/wv debug tree anni scrollspot`**, away from everyone's `/wv anni` completions, because only a few hosts use them, and rarely.

### Wire shape

`board.party.scroll_spot` (schema v3) is `{x, y, z}` or null, and only the player's own party carries it. While it is null, the waypoint and the T-5m alert both use `345 45 -1315`. The waypoint needs a party; the alert prints those coordinates to a player without one too.

A host writes it with `anni_scrollspot_set`, and vets-anni refuses anyone who isn't the host of their own party. The server side is in [`vets-anni/.claude/snapshot_integration.md`](../../vets-anni/.claude/snapshot_integration.md).

## `/wv anni rsvp`

### Auth chain

```
/wv anni rsvp hard
  → AnniRsvpCommand     isAuthenticatedThisSession(), for a clear message only
  → AnniRsvpClient      {"type": "anni_rsvp", "notice": "hard" | "soft" | "revoke"}
  → temporary-server    adds the session's mc_uuid
  → vets-anni           POST /api/internal/anni-rsvp-by-uuid
  ← {"type": "anni_rsvp_response", "status": "ok" | "error", "detail": …, "result": …}
  → AnniRsvpCommand     prints the result and pulls a fresh snapshot
```

`result` is `recorded`, `withdrawn` or `nothing_to_withdraw`, and null from an older server.

### Locked decisions

1. **It is a public command**, unlike the scroll-spot ones: the `[Hard]` and `[Soft]` buttons of `/wv anni` suggest it. The debug tree's `rsvp` runs the same code.
2. **The refusal for an unauthenticated player names both ways out**, Discord's `\rsvp` and linking with `~vetsmod`.
3. **The frame carries no username.** The server knows the session's `mc_uuid`, and a name from the client would need checking.
4. **Every ok reply pulls a snapshot**, a revoke that found nothing included: that usually means the cache shows an RSVP withdrawn on Discord. Without the pull, `/wv anni` would show the old RSVP until the push, and a player without an authenticated outbound socket gets none.

What the server does with it (the T-90m cutoff, the placeholder name for a first-time player, moving a player out of "won't assign", the public message) is in [`vets-anni/.claude/snapshot_integration.md`](../../vets-anni/.claude/snapshot_integration.md).

## Party back-report

`PartyRosterListener` tells vets-anni who is in the player's Wynncraft party, so that the board can show who has joined their host. It reports while an anni is within 2 h either way, someone in the party is an organiser (the lead, or a party host) and `vetsAnniPartyReportEnabled` is on. The organiser check is a cheap pre-filter; vets-anni does the matching. The heartbeat and the server's expiry are in [vetsmod_networking.md](vetsmod_networking.md) §7.1.

- **The anni mode doesn't matter**, by decision: `silent` spares the player vetsmod's own UI, while the report is for the organisers.
- **`AnniPartyReporter` covers the party that doesn't change.** A player who sits in the same party from before the window opens causes no party event, so it asks for a fresh report when the window opens or the organisers change.
- **Names go over the wire, not UUIDs**: `{"type": "anni_party_observation", "party_member_usernames": […], "leader_username": …, "world": …}`. Wynncraft exposes party members by name only, and its tab list is fake, so the client can't resolve them reliably. vets-anni does. temporary-server adds the reporter's UUID from the session.
- **The stamp comes from the snapshot, not from `AnniStampPoller`**, so that a debug inject opens the gate. New anni code should do the same.
- **The reply is only logged.** The send needs no client class unless something has to react to the answer.

To add a frame like these: a send method in `AnniWsSender`, a route in `AnniWsHandler.onInbound`, and, if somebody waits for the reply, a client modelled on `AnniRsvpClient`. At its deadline such a client must remove its own future from the queue, not the head, which belongs to another call.

## Anni zone

`AnniZone` polls Wynncraft's world events every 60 s for event `a63b2c02` and keeps a 48-block disc around each of its locations. Its Javadoc has the response shape and what happens on a failed refresh. The boss bar, the highlights, the zone lines, the T-5m alert and the ghosts prompt all read it. The scroll waypoint doesn't.

## Config keys

All default to `true` unless a value is given. [vetsmod_config.md](vetsmod_config.md) §2 has the accepted values and the listing order.

| Key | Controls |
|--|--|
| `vetsAnniRoleStyle` (`descriptive`) | Role names in chat (§Role styles) |
| `vetsAnniShowHoverDetails` | Tooltips on the chat chips |
| `vetsAnniPromptRsvp` | The second line of the anni-motd. Not the `[Hard]`/`[Soft]` prompt of `/wv anni`, which has no key |
| `vetsAnniShowPrediction` | The prediction line of a not-announced `/wv anni` |
| `vetsAnniBossbarEnabled` | The boss bar, and with it the pings |
| `vetsAnniFlashIntensity` (`normal`) | How long a changed chip flashes: `subtle` 5 s, `normal` 10 s, `strong` 20 s |
| `vetsAnniFlashSound` | The two pings on a change while the bar is up |
| `vetsAnniOutlinesEnabled` | The outlines: role and party glows, and hiding the outsiders' |
| `vetsAnniNametagsEnabled` | The nametag colours |
| `vetsAnniZoneLines`, `vetsAnniScrollWaypoint`, `vetsAnniChatAlerts`, `vetsAnniGhostsPrompt` | One aggressive-mode surface each (§Aggressive mode) |
| `vetsAnniPartyReportEnabled` | The party report, in every mode |

Not settable with `/wv config`:

| Key | Holds |
|--|--|
| `vetsAnniMode` (`silent`), `vetsAnniModeUserSet` (`false`), `vetsAnniUserMode` (empty) | §Mode state |
| `vetsAnniGhostsPromptShownForStamp` (empty) | The anni for which the ghosts prompt last fired without seeing a ghost, so that a restart doesn't repeat it |

## Debug harness

`/wv debug tree anni …` reproduces every surface without a real anni. Each leaf needs `/wv debug true`. The `scrollspot` leaves also need vetsmod staff or an organiser of the cached snapshot's anni.

| Leaf | Does |
|--|--|
| `snapshot inject preset <name>` | Loads a bundled preset (below), and sets the `external` override from its name: `external…` forces the external form, `member…` the vets form, anything else goes back to `auto` |
| `snapshot inject file <name>` | Loads `vetsmod/dumps/anni/<name>.json` |
| `snapshot inject <json>` | Loads JSON typed in chat |
| `snapshot dump` | Writes the cache to `vetsmod/dumps/anni/snapshot-<time>.json` |
| `snapshot clear` | Empties the cache |
| `snapshot refresh` | Pulls the real snapshot, which undoes an inject |
| `guess` | Pulls, like `snapshot refresh`, and prints the stamp or the prediction in one line, to compare with fishbot's `\guess` |
| `time <seconds>` | Moves the cached snapshot's stamp. Positive: announced, that far ahead, with no prediction. 0 to -1800: started that long ago, inside the hot window. Below that: no stamp, as vets-anni sends after T+30m |
| `external <auto\|true\|false>` | Overrides whether the player counts as external |
| `zone <enter\|exit>` | Makes the highlights treat the player as in the zone. Nothing else reads it: the bar, the ghosts prompt and the T-5m alert still check the real zone |
| `mode set <silent\|passive\|aggressive>` | Sets the mode past the `/stream` mutex, for testing while recording. Not remembered as the player's pick |
| `flash <role\|party\|world\|rsvp>` | Flashes a chip on the bar and pings. Only visible while the bar is up; `world` lasts one tick |
| `alert <role\|world\|party\|rsvp\|zone\|world_ready>` | Prints that chat alert, whatever the mode, key and cooldown |
| `scrollspot set <x> <y> <z>`, `here`, `clear` | A real write to the server, as the party's host |
| `scrollspot localinject <x> <y> <z>`, `localclear` | Sets or removes only the local marker, until the next snapshot |
| `rsvp hard`, `soft`, `revoke` | The same as `/wv anni rsvp`, for real |
| `registry set <username> <role>` | Puts a player in the highlight registry, until the next snapshot. The role `other` gives the other-party tier |
| `registry clear <username>`, `clearall` | Takes one or all out again |

**An injected snapshot stays** while nothing else pulls. Every inject, and `time`, stops `AnniSnapshotPoller`; `snapshot clear`, `snapshot refresh`, `guess` and `/wv debug false` let it run again. A push, a reconnect or an RSVP still replaces it.

### `/wv debug trigger …` dumps

`bossBarsDump`, `nametagsDump`, `zoneLinesDump`, `ghostsPromptDump` and `rsvpDump` print the state behind each surface. They need no debug mode, and the last two write to `latest.log`, not to chat.

- `bossBarsDump`, for a bar that doesn't draw: each bar's colour, overlay, progress and name. Ours is marked `← OURS`; without that mark it isn't in vanilla's map at all.
- `nametagsDump`, for a wrong nametag colour. `outlineSuppressionActive` is the highlights gate, and `registry=miss` means the player is in no party of the snapshot. `original=` is their display name with `§` shown as `&`. The name after the arrow has the colour `NametagMixin` should give it: the dump works that out again and never reads what was drawn.
- `zoneLinesDump`, for missing lines: the aggressive flag, the config key, whether the zone has loaded (`zone_cold`), and each disc with its squared distance from you.
- `ghostsPromptDump`: every condition of the prompt, which nearby players are ghosts, and `would_fire_on_rising_edge`, whether entering would print it. Run it inside the zone: outside, that reads `false`.
- `rsvpDump`: whether you are authenticated, the RSVPs in flight, the last attempt and its ack, and the snapshot's `rsvp` block.

### Template substitution in fixtures

Every inject first replaces `"{NOW}"`, `"{NOW+72h}"`, `"{NOW-30m}"` or `"{NOW+1.5s}"`, quotes included, with that time in epoch seconds. Use the tokens in a new preset, so that it doesn't go stale.

### Bundled presets

In `src/client/resources/assets/vetsmod/anni_test_snapshots/`. Add a new one to `AnniDebugSuggestions.PRESETS` too.

| Preset | Shows |
|--|--|
| `empty` | vets-anni has never had an anni |
| `external_no_anni` | Not announced, external |
| `member_no_anni` | Not announced, with roles |
| `member_no_anni_fill` | Not announced, registered without roles: the fill-only explainer |
| `member_no_anni_unregistered` | Not announced, unregistered: the red nudge |
| `member_announced` | Announced in 8 h, unassigned |
| `member_in_party` | Announced in 8 h, in a party of six, one per role |

To see the highlights in the world: inject `member_in_party`, then run `time 600`, `zone enter` and `mode set passive`. `time` is needed because no preset is inside the hot window. Everyone nearby is then an outsider, since the preset's party members don't exist, so finish with `registry set <username> <role>` for a player next to you, or the role `other` for the other-party tier. Do that last: `time` rebuilds the registry.

## Open follow-ups

- **A prediction without a snapshot.** An external user who falls back to the plain countdown sees "not announced" and no prediction. The client could compute one from `AnniStampPoller` and the known respawn window (71.4 to 82 h, uniform). Waiting on the user's call.
- **The mode buttons don't show which mode is on.**
- **The T-5m countdown runs on the stamp.** The spec suggests Wynntils' world-event countdown instead. Revisit if a real anni shows drift.

## Source-of-truth pointers

- The snapshot's wire contract: [`vets-anni/.claude/snapshot_integration.md`](../../vets-anni/.claude/snapshot_integration.md)
- The anni frames: [vetsmod_networking.md](vetsmod_networking.md) §7.1
- "The spec", here and in the code, is a document that no longer exists. What it settled is in this doc and the code.
