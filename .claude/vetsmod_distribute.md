---
name: vetsmod Guild Resource Distribution
description: /wv distribute — how it drives the Guild Management menus, the observed Wynncraft behaviour behind its tick constants and menu routes (§6), and what each failure does to a run (§7)
type: project
---
# vetsmod `/wv distribute` — Guild GUI automation

`distribute/` drives the Wynncraft Guild Management GUI from a client command: it sends
`/guild manage`, clicks through to Manage Members or the Guild Log, pages to a player's tile, and
sends the hotbar presses that hand them Aspects, Tomes or Emeralds. It is one state machine with a
shared tail (§4) and five heads (§5).

The tick constants and the menu routes are **not derivable from the code**. Each was chosen against
observed server behaviour, and §6 records which behaviour forced which shape. Changing one fails
silently: a press the server drops, a page scanned half-updated, a member skipped.

## 1. Entry point and gating

```
/wv distribute <name|@selector> <aspects|tomes|emeralds> <count>
```

`DistributeCommands.buildCommandTree` builds it; [vetsmod_commands.md](vetsmod_commands.md) owns the
arguments and what `<count>` means for each target. Two gates read different signals:

| Gate | Predicate | Confirmed source | Wynntils fallback |
|---|---|---|---|
| Visibility (`.requires`) | `GuildStateManager.isStaffOfAnyGuild()` | `isConfirmedStaff()`, a boolean | `GuildStateManager.selfStaffRank()`, the rank Wynntils has, from captain up |
| Execution (`DistributeCommands.ensureChief`) | `GuildStateManager.isChiefOfAnyGuild()` | `confirmedStaffRank()`, a string matched against `"chief"`/`"owner"` | rank is `CHIEF` or `OWNER` |

So a strategist sees the command and gets a red line on running it. A Returners captain sees it only
through the Wynntils fallback, because the server never confirms a captain as staff.

## 2. Package layout

All of it lives under `org.wynnvets.distribute` —
[distribute/](../src/client/java/org/wynnvets/distribute/):

```
distribute/
├── DistributeCommands.java           — brigadier tree, both gates, the literal-name head
├── DistributeRuns.java               — one run at a time: start, queue, finish, stop, refuse (§7)
├── MembersGui.java                   — the Members menu's layout: title, page buttons, tiles
├── command/
│   ├── NameOrSelectorArgument.java   — one-token argument type so `@x` parses
│   └── OutboundCommand.java          — front-of-queue send, via reflection (§8)
├── opener/
│   └── GuildManageOpener.java        — /guild manage → Manage Members | Guild Log tile
├── walker/
│   ├── MembersListSearcher.java      — pages both ways until it finds one name
│   ├── MembersListWalker.java        — pages forward, collecting every tile's name and lore
│   └── GuildLogWalker.java           — collects the log while Wynntils pages it
├── distributor/
│   ├── MemberSlotPresser.java        — refresh-gated hotbar presses on one slot
│   ├── DistributionQueue.java        — the send loop the three pool heads share
│   ├── RandomDistributor.java        — @random
│   ├── ObjectivesDistributor.java    — @objectives
│   ├── GraidsDistributor.java        — @graids
│   └── SplitDistributor.java         — @split
└── recipients/
    ├── NameResolver.java             — wapi guild roster → tile names
    └── NoAspectsFilter.java          — opt-out UUIDs → tile names, fail-open
```

`/wv laurels update` ([vetsmod_laurels.md](vetsmod_laurels.md) §9) drives the same Members menu, so
it goes through `DistributeRuns` and `MembersListWalker` too.

## 3. Bootstrap

Five classes listen on Wynntils' event bus: `GuildManageOpener`, `MembersListSearcher`,
`MembersListWalker`, `GuildLogWalker` and `MemberSlotPresser`. `VetsmodClient.onClientStarted()`
calls each one's `register()`; its Javadoc says why nothing may touch that bus earlier.
`ServerConnectionListener` calls `DistributeRuns.reset()` on a disconnect.

## 4. The shared tail

Every head ends up with a recipient's **tile name**, the name their Members tile shows
(`NameResolver`'s class Javadoc defines it), and then:

1. `GuildManageOpener.openManageMembers` sends `/guild manage` ahead of Wynntils' queue (§8). When
   the Manage menu opens it cancels it, so it never flashes up, and clicks the Members tile.
2. `MembersListSearcher` binds the Members menu's container id as it opens. It does not cancel this
   one: the menu has to render for its items to be readable. When a menu is already open, as between
   the recipients of one run, arming the search binds it and scans at once.
3. Each page is scanned once its slot updates have settled (§6 point 3). On a match the search ends
   and hands the slot to `MemberSlotPresser`; otherwise it clicks on, forward and then backward.
4. `MemberSlotPresser` presses the resource's hotbar key once per unit, each press waiting for the
   menu refresh the one before it causes (§6 point 2).
5. The literal-name head then closes the menu and ends the run. The three pool heads share
   `DistributionQueue.processNext`, which arms the search for the next recipient with the menu left
   open, and closes it once the queue is empty.

A slot index is all that passes between these steps. Whoever acts on it reads the container from the
live screen, since a refresh can change its id.

## 5. The five heads

| Head | Recipients | Each gets | First search armed |
|---|---|---|---|
| literal name | the player, typed by current or tile name | all `<count>` presses | before the menu opens |
| `@random` | `min(count, roster)` distinct tile names, picked at random | 1 | before the menu opens |
| `@objectives` | members whose tile shows a completed objective | `count / completers`, +1 at random for the remainder | in the menu its walk left open |
| `@graids` | members named in the log's graid entries | `floor(frequency × count / participations)`, +1 at random for what flooring leaves | before the menu opens |
| `@split` | the three pools above, `count / 3` each, the remainder to random pools | as that head | as that head |

On an aspects run every head leaves out the members on the opt-out list (§9). Nobody is searched for
who is owed nothing.

### Literal name

The guild and the opt-out list are read in parallel, and the menu opens only once both are in:
refusing an opted-out target with the menu already up would confuse. Both the typed name and the
resolved one are checked against the list, and both are accepted by the search.

### `@random` — `RandomDistributor`

Picks come from `NameResolver.extractAllLegacyNames`, not `Models.Guild.getGuildMembers()`: it holds
tile names, so a renamed member needs no lookup per pick. **Tile names are not unique**: one member's
legacy name can be another's current one. Two members whose tile names coincide are one entry here
(`distinctIgnoringCase`), since a search can only find the first.

### `@objectives` — `ObjectivesDistributor`

`MembersListWalker` collects every tile's lore, then `hasCompletedObjective` reads the first
non-blank line after the `Guild Objective:` header as `- <name>: <current>/<total>`. No header,
nothing after it, or a line of another shape all count as not completed. The `- Streak: N` line has
no slash, so it never matches.

### `@graids` — `GraidsDistributor`

A log entry counts as a graid when it contains `and claimed`. Every username-shaped word in it is
looked up in an index of both current and tile names, so an entry written before a rename still
counts, and a member counts once per entry. The run is refused when Wynntils would not page the log
(§6 point 4).

### `@split` — `SplitDistributor`

The order is fixed: **graids → objectives → random** (§6 point 5). Each objectives or random phase
starts `PHASE_DELAY_TICKS` after the phase before it, even when an empty graids pool makes it the
first to run. An empty pool is skipped without opening a menu, and a phase that finds nobody still
starts the next. A phase that stops or is refused ends the whole chain (§7).

## 6. Why the numbers and routes are what they are

This section answers "can I change this?". Each point is observed Wynncraft or Wynntils behaviour
first, then the code shape it forces.

1. **`/guild log` sent shortly after a menu close is dropped server-side**, even when the player
   types it in chat. `/guild manage` is not. So `GuildManageOpener.openGuildLog()` sends
   `guild manage` and clicks the Guild Log tile. It finds the tile by hover name (Wynntils'
   `GUILD_LOG_ITEM_PATTERN`, `§7§lGuild Log`) once the menu's content has arrived, because its slot
   is hard-coded nowhere in Wynntils and Wynncraft has moved the Manage tiles before. That is why
   this route cannot cancel the menu and click a fixed slot as the Members route does.
2. **Wynncraft refreshes the Members menu after every send, and silently drops a press made before
   that refresh lands.** The symptom is asking for `count=N` and seeing one reward line. The observed
   refresh is the menu reopening under a **new container id**; the code also accepts the contents
   re-sent under the same id. Either way the next press waits for an observed refresh, not a fixed
   delay.

   This is also why "is the Members menu open?" has two predicates, by title and by container id,
   which are not interchangeable. `MembersGui`'s class Javadoc says which job uses which.
3. **A page's `SetSlot` packets can cross a tick boundary.** Wynncraft updates a paged view in place
   and can send the page buttons before the player tiles, so a scan one tick after the first update
   read a half-updated page and missed a player who was there. Hence `SCAN_DELAY_TICKS = 2`, counted
   from the *last* update, with any tile triggering a scan as well as the buttons. A stream that
   pauses for longer can still be scanned half-updated. `MembersListWalker` also waits, after a Next
   click, until no tile slot still holds the name it held before (`MembersGui.pageTurned`), so a
   re-scan of the old page cannot click twice.
4. **Wynntils' `GuildLogHolder` gives no completion signal.** It pages the log by itself, but its
   stop decision is private and no API exposes it, so `GuildLogWalker` infers the end from a settle
   timer. It counts its own ticks, because the player entity's `tickCount` restarts on a respawn or
   world change.

   **The paging itself is conditional.** Wynntils pages the log only while its
   `CustomGuildLogScreenFeature` has wrapped the screen. That feature is on by default only in the
   `DEFAULT` and `LITE` config profiles, and its shift setting can refuse: it compares against a
   shift flag that only a click through the game's own container path updates, which
   `GuildManageOpener`'s raw packet does not. An unwrapped log would be counted from its first page
   alone. So `@graids` refuses up front when the feature is off, and the walker checks
   `WRAP_CHECK_TICKS` after binding that the log on top is Wynntils' wrap of it.
5. **The guild log keeps roughly the 100 newest entries, and aspect sends write entries of their
   own.** Distributing anything before reading the log pushes graid records out of the window, so
   `@split` runs `@graids` first.
6. **`Handlers.Command.queueCommand` is FIFO with no priority API.** It sends at once when its 7-tick
   spacing (`TICKS_PER_EXECUTE`) has elapsed and appends otherwise, so a `/guild manage` would wait
   behind every command already queued, vetsmod's and Wynntils' alike. Wynntils'
   `sendCommandImmediately` jumps the queue but skips the spacing too. Hence `OutboundCommand` (§8),
   which jumps only the order.

### Constants

| Constant | Class | Value | Why |
|---|---|---|---|
| `COUNT_MAX` | `DistributeCommands` | 255 | Unsigned-byte cap, so a mistyped "500 aspects" can't spam the server |
| `PRESS_DELAY_TICKS` | `MemberSlotPresser` | 4 | Settle buffer after every confirmed refresh, the last one included; keeps the cadence humane |
| `REFRESH_TIMEOUT_TICKS` | `MemberSlotPresser` | 40 | ~2 s wait for a refresh, which covers a generous network round trip |
| `SCAN_DELAY_TICKS` | `MembersListSearcher` | 2 | Point 3 |
| `MAX_PAGES` | `MembersListSearcher` | 60 | Runaway bound per sweep: a full forward and a full backward run on a max-size guild |
| `MAX_REBIND_ATTEMPTS` | `MembersListSearcher` | 3 | A menu that keeps reopening under new ids can't hold the searcher |
| `RETRY_DELAY_TICKS` | `MembersListSearcher` | 10 | Pause before the retry sweep, whose page clicks make the server send the later pages again |
| `MAX_RETRY_ATTEMPTS` | `MembersListSearcher` | 1 | One retry catches a miss from stale data; more would only delay the verdict |
| `WATCHDOG_TICKS` | `MembersListSearcher` | 300 | ~15 s per search; a 4-page guild swept both ways with a retry should finish in under 10 s |
| `MAX_PAGES` | `MembersListWalker` | 30 | Runaway bound. No sizing is recorded, so don't infer one from the searcher's 60 |
| `SCAN_DELAY_TICKS` | `MembersListWalker` | 2 | Point 3, copied from the searcher's |
| `STALL_TICKS` | `MembersListWalker` | 200 | ~10 s without arming, binding or a page click. Chosen, not observed: well above a page turn's round trip |
| `ARM_TTL_MS` | `GuildManageOpener` | 10 s | An unanswered `/guild manage` must not catch a much later menu. Chosen, not observed; below the searcher's 15 s watchdog |
| `SETTLE_TICKS` | `GuildLogWalker` | 40 | No new entry for this long ends the walk. Covers the gap between Wynntils' page requests (`REQUEST_TIMEOUT = 5` plus `FORCED_LOAD_DELAY = 20`) |
| `OVERALL_TIMEOUT_TICKS` | `GuildLogWalker` | 200 | ~10 s cap on the whole log walk |
| `WRAP_CHECK_TICKS` | `GuildLogWalker` | 2 | Wynntils wraps the log on the same event the walk binds on, in no defined order, so the check waits until that event has finished |
| `PHASE_DELAY_TICKS` | `SplitDistributor` | 10 | Settle gap between `@split`'s phases, on top of the 7-tick command spacing: the last phase's close packet gets time to land |
| `QUEUE_GAP_TICKS` | `DistributeRuns` | 10 | The same gap, for the same reason, between one run and the next queued one |

A `scheduleLater(…, 0)` in this package is a hop to the client thread from a future that may have
completed on an HTTP one, not a delay.

## 7. Failure and stall matrix

All of this machine's state is static, so `DistributeRuns` lets one run hold it at a time and queues
the rest. Its class Javadoc owns the three ways a run ends. What a failure does is one of:

- **goes on**: the head's callback runs, so the next recipient, `@split` phase or queued run follows;
- **stops**: yellow "Distribution stopped: \<reason>.", no callback, and every queued run is
  cancelled. The reason is what the table quotes;
- **refused**: a red line and nothing sent, and the next queued run still starts.

A laurels update's lines say "Laurels update" where these say "Distribution".

| Trigger | Detected by | Chat line | Result |
|---|---|---|---|
| **Before a run starts** | | | |
| Run by a non-chief | `DistributeCommands.ensureChief` | red "You must be a guild Chief or Owner…" | no run |
| `@` token matching no selector | `DistributeCommands.distribute` | red "Unknown selector @x. Choose from …" | no run |
| **Picking recipients** | | | |
| Literal target opted out (aspects) | `DistributeCommands.dispatchSingleTarget` | red "… has opted out of receiving aspects…" | refused |
| Wynntils' Custom Guild Log Screen off (`@graids`, `@split`) | `GraidsDistributor.dispatch` | red "… requires a Wynntils feature that is currently disabled…" | refused; `@split` sends nothing at all |
| Wynntils not ready (`@random`) | `RandomDistributor.dispatch` | red "Wynntils isn't ready yet…" | goes on |
| Empty wapi roster or index | `RandomDistributor.beginPicks`, `GraidsDistributor.beginWalk` | yellow "Could not read guild roster from wapi…" | goes on |
| Everybody eligible opted out (aspects) | the pool heads | yellow "All eligible recipients have opted out…" | goes on |
| No objective completers | `ObjectivesDistributor.onWalkComplete` | yellow "No members have completed…" | goes on |
| No graid entries in the window | `GraidsDistributor.onLogReady` | yellow "No graid completions found…" | goes on |
| **Reading the guild log** | | | |
| Log never opened: no Guild Log tile, `/guild manage` unanswered, the tile click lost | `GuildLogWalker.onTick`, at the 200-tick cap | "the guild log did not open" | stops |
| Log opened but not wrapped by Wynntils | `GuildLogWalker.checkWrapped` | red "… requires a Wynntils feature that did not open the guild log…" | refused; the log is closed |
| Log closed by the server, or gone (Esc, a respawn) at the wrap check or the end of the walk | `GuildLogWalker.onMenuClose`, `.checkWrapped`, `.finishWalk` | "the guild log closed" | stops; nothing is sent from a partial log |
| Bound walk reaches the 200-tick cap | `GuildLogWalker.onTick` | none | goes on with what was collected |
| **Walking the Members menu** | | | |
| Menu closed by the server | `MembersListWalker.onMenuClose` | "the Members menu closed" | stops |
| Menu gone when a scan runs (Esc, a new container id) | `MembersListWalker.scanAndPaginate` | "the Members menu is not open" | stops |
| No progress for 200 ticks: the menu never opened, or a click went unanswered | the walker's stall watchdog | "the objectives walk timed out", or the reason its caller passed to `armWalk` | stops |
| **Searching for one recipient** | | | |
| Absent after both directions and the retry | `MembersListSearcher.stopNotFound` | yellow "Could not find X in members list." | not found † |
| `MAX_PAGES` reached | `MembersListSearcher.scanAndPaginate` | yellow "Could not find X (reached page limit)." | not found † |
| Menu gone, and no rebind possible | `MembersListSearcher.scanAndPaginate` | none of its own | not found † |
| No end after 300 ticks | the searcher's watchdog | yellow "Search for X timed out." | not found † |
| Menu closed by the server | `MembersListSearcher.onMenuClose` | "the Members menu closed" | stops |
| Menu gone when the next recipient is due | `DistributionQueue.processNext` | "the Members menu is not open" | stops |
| **Sending** | | | |
| Refresh never seen after a press | `MemberSlotPresser.armRefreshTimeout`, 40 ticks | yellow "Send timed out after N/M…" | goes on |
| Another member under the slot: a refresh reordered or turned the page | `MemberSlotPresser.sendPressAndArm` | yellow "Send stopped after N/M: the menu now has X there." | goes on |
| Menu gone when a press is due | `MemberSlotPresser.sendPressAndArm` | yellow "Send stopped after N/M: the Members menu is not open." | goes on, and the next step then stops the run |

† Runs the search's not-found handler. With the Members menu still up, a pool head moves on to the
next recipient, and the literal-name head closes the menu and ends the run. With the menu gone, both
stop the run.

**"Closed by the server" is literal.** Wynntils posts `MenuClosedEvent` only for a close the server
sends, and does so before vanilla tears the screen down, so a handler that looks then still sees the
menu. The player's Esc posts `ScreenClosedEvent` (and `ContainerCloseEvent`) instead. The searcher
and the Members walker listen for that and schedule a scan, which finds the menu gone. The log walker
and the presser do not: they notice at their next check or press, or, if the presser was waiting for a
refresh, when that wait times out.

**The watchdogs do not cover a scheduled task that throws.** Wynntils' `TickSchedulerManager` does
not catch, so the task runs again every tick until it returns normally, and each throw cuts that
tick's pass over the other tasks short.

**A new step must be fenced.** Anything a head hands to an HTTP callback or a later tick goes through
`DistributeRuns.fenced`, or a disconnect's `reset()` cannot stop it from driving the next session's
menus.

## 8. `OutboundCommand` — the front of Wynntils' queue

`OutboundCommand.queueFront` puts a command at the head of Wynntils' outbound queue, a private field
of its `CommandHandler` with no API for that (§6 point 6), so it reaches the queue by reflection.
Keep its contract if you touch it, or add another reflective read: **cache the failure, warn once,
degrade**. When the field is missing or no longer a `Deque`, commands go through the public
`queueCommand` and lose only their priority. The class Javadoc has the details.

## 9. HTTP surface

Two endpoints, read fresh whenever a run needs them, with no cache:

| Endpoint | Builder | Reader |
|---|---|---|
| `https://api.wynncraft.com/v3/guild/{name}` | `WynnCraftApi.guildInfo` | `NameResolver` |
| `/v1/outbound/no-aspects` | `VetsApi.NO_ASPECTS` | `NoAspectsFilter` |

The opt-out list is keyed by UUID, which survives a rename, so `NoAspectsFilter` needs the guild too,
to turn the UUIDs into tile names. **A run reads the guild once**: a head that needs it passes its
`NameResolver.fetchGuild` on to the filter. Requests per run, at most:

| Run | Aspects | Tomes or emeralds |
|---|---|---|
| literal name, `@random`, `@graids` | 2 (one each) | 1 (wapi) |
| `@objectives` | 2 (one each) | none |
| `@split` | the sum of the phases it runs | the same |

**Everything fails open.** A failed opt-out read filters nobody. A failed roster read (Wynntils not
ready, no guild, a non-200, an unexpected payload) gives each of `NameResolver`'s views its own fallback:

| View | Caller | Returns | On failure |
|---|---|---|---|
| `findLegacyName(body, input)` | the literal-name head | the tile name of the member whose current or legacy name is the input | the input unchanged |
| `extractAllLegacyNames(body)` | `RandomDistributor` | every member's tile name, not deduplicated | an empty list |
| `extractNameIndex(body)` | `GraidsDistributor` | current and tile names, lower-cased, to the tile name | an empty map |
| `extractUuidToLegacyName(body)` | `NoAspectsFilter` | undashed lower-case UUID to the tile name | an empty map |

## 10. Adding a new selector

1. Write a distributor with `dispatch(int, Resource)`, which must end the run
   (`DistributeRuns.finished`, `stop` or `refuse`) on every path.
2. Add its row to `DistributeCommands.SELECTORS`. Dispatch, tab-completion and the unknown-selector
   line all read that table. `NameOrSelectorArgument` knows no selectors and needs no change.
3. To make it chainable from `@split`, add the `dispatch(int, Resource, Runnable)` overload and a
   phase in `SplitDistributor`. The callback must run on every exit that does not stop or refuse the
   run, or the chain stalls.

A head that visits several recipients builds a `Deque<DistributionQueue.Distribution>` and hands it
to `DistributionQueue.processNext` instead of writing its own loop. `DistributionQueue` is
package-private, so such a head lives in `distributor/`. It still decides whether to make the first
pop before or after opening the menu, and whether finding nobody closes the menu (the
`DistributionQueue` class Javadoc).

## Related

- [vetsmod_commands.md](vetsmod_commands.md) — the command's arguments and the rest of `/wv`
- [vetsmod_networking.md](vetsmod_networking.md) — `VetsApi`, and where the confirmed-staff signals
  (`is_staff`, `staff_rank`) come from
- [vetsmod_guild_system.md](vetsmod_guild_system.md) — `GuildStateManager`
