---
name: vetsmod Laurels
description: The top-3 laurels drawn on Wynntils' nametag badge bar — the encoding, the hook and how it fails, the check to run when Wynntils moves, /wv laurels, and the temporary in-game streak fallback
type: project
---
# vetsmod Laurels

The top 3 Returners in each of four metrics get a laurel above their nametag, seen by every vetsmod user who is a vet (§4, "Who sees them"). Wynntils calls the same thing a **leaderboard badge** (the word "laurel" appears nowhere in its code): vetsmod appends its own badges to Wynntils' badge bar and swaps in its own sheet when one is drawn, so the laurels get Wynntils' layout, rotation and gates for free.

| Piece | Where |
|---|---|
| Standings, computed and served | temporary-server, `GET /v1/outbound/laurels`. The response, `updated_at` and `collect` are owned by [`v1_protocol.md` §5.2](../../temporary-server/v1_protocol.md) |
| Model | [`org.wynnvets.laurels`](../src/client/java/org/wynnvets/laurels/): `LaurelMetric`, `Laurel`, `LaurelStandings` |
| Fetch | [`LaurelPoller`](../src/client/java/org/wynnvets/fetcher/polling/LaurelPoller.java), 5 min, through `PolledJson` ([vetsmod_networking.md](vetsmod_networking.md) §5) |
| Badges and the encoding | [`LaurelBadges`](../src/client/java/org/wynnvets/laurels/LaurelBadges.java), the only class that touches Wynntils' badge types |
| Hook | [`LaurelBarMixin`](../src/client/java/org/wynnvets/mixin/client/LaurelBarMixin.java), in `vetsmod.wynntils.mixins.json` ([vetsmod_mixins.md](vetsmod_mixins.md)) |
| Staff command | [`LaurelCommands`](../src/client/java/org/wynnvets/laurels/LaurelCommands.java): `/wv laurels update` and `return` (§8) |
| Streak fallback | [`StreakCrawl`](../src/client/java/org/wynnvets/laurels/StreakCrawl.java), temporary (§9) |
| Sheet | `src/main/resources/assets/vetsmod/textures/nametag/laurels.png`, with its notice beside it (§7) |
| Full rankings | temporary-server, `GET /v1/outbound/leaderboard/{metric}` ([`v1_protocol.md` §5.3](../../temporary-server/v1_protocol.md)): the `xp` and `graids` lists the podiums are cut from, printed by `/wv list xp` and `/wv list graids` through [`LeaderboardFetcher`](../src/client/java/org/wynnvets/fetcher/ondemand/LeaderboardFetcher.java) |

## 1. Model

`LaurelStandings` is each player's laurels by UUID plus the metrics the server wants a game client to `collect` (read by `/wv laurels update`, §8). It is deeply immutable, because the poller thread publishes it and the render thread reads it.

`LaurelPoller.standings()` is `null` until the first successful fetch. That differs from an empty `collect`, which means the server needs nothing. A bad entry in the response costs that entry and not the rest; `LaurelPoller.parse`'s Javadoc lists what is skipped.

## 2. The sheet

`laurels.png` is 76×54: **4 columns × 3 rows of 19×18 cells**, the size of Wynntils' own cells (`LeaderboardBadge.WIDTH` and `HEIGHT`).

| | col 0 | col 1 | col 2 | col 3 |
|---|---|---|---|---|
| Metric | `xp` (guild XP) | `graids` (guild raids) | `streak` (objective streak) | `return` (weekly return) |

Row 0 is gold (place 1), row 1 silver (place 2), row 2 bronze (place 3). Wynntils' sheet changes width between its versions, which is why the draw hook passes our own width and height.

## 3. The encoding

A Wynntils `LeaderboardBadge` is `(uOffset, vOffset)` into its own sheet and nothing else: it names no texture. Wynntils' offsets are never negative, so ours are marked by a negative `uOffset`:

- `uOffset = -(1 + column)`, `vOffset = row * LeaderboardBadge.HEIGHT`, built in `LaurelBadges`.
- The draw hook asks `onBadgeDrawn(uOffset)` whether a badge is ours (`< 0`), turns its offset back with `sheetU(uOffset) = (-uOffset - 1) * LeaderboardBadge.WIDTH`, and substitutes `LaurelBadges.TEXTURE`, `TEXTURE_WIDTH` and `TEXTURE_HEIGHT` for Wynntils' texture and size.

## 4. The hook

`LaurelBarMixin` targets Wynntils' `CustomNametagRendererFeature.drawBadges` with two `@WrapOperation`s, which act only on Wynncraft. After beta.7 Wynntils calls that method `submitBadges`, and the `renderLeaderboardBadge` below `submitLeaderboardBadge`; the mixin lists both names of each. <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, keep the new names alone. -->

1. Around `LeaderboardService.getPlayerBadges(UUID)`: `LaurelBadges.withLaurels(original, uuid)` returns Wynntils' list with ours after it. Ours therefore rotate with theirs once a player holds more than `badgeCount`.
2. Around `RenderUtils.renderLeaderboardBadge`: calls `LaurelBadges.onBadgeDrawn(uOffset)`, then rewrites the texture, `uOffset` and size for one of ours before the original call.

**Inherited gates.** Our laurels draw only where Wynntils' badges would: its "Nametag Rendering" feature on, `showLeaderboardBadges` on, `badgeCount` above 0, the player not an NPC, and the nametag not hidden. They dim while the player sneaks and sit above any gear lines. A user who turns Wynntils' badges off loses ours. There is deliberately no vetsmod config key.

**Who sees them.** Only a vet: `LaurelBadges.viewerMaySee()` is `GuildStateManager.isUnlocked()` (in the Returners guild in game, or a waitlist or honourary key this session) or `isAuthTierMember()` (a member key, which also covers a member on an alt, or before the guild check lands). A hiatus-only player is left out, because dazebot resolves their key to `other`, the same tier as an outsider's; including them would need a hiatus signal from dazebot on the auth ack. Only the drawing is gated: the poller runs for everyone, and `/v1/outbound/laurels` stays a public URL like every other `/v1/outbound` route.

**Per-frame cost.** `withLaurels` runs once per visible player per frame, so keep it at what it is: a few field reads and a map lookup, with an allocation only for a player who holds both kinds of badge.

## 5. Failure modes

The mixin config is `required: false` with `defaultRequire: 0` and both wraps carry `require = 0`, because users update Wynntils on their own and a refactor of `drawBadges` must cost the laurels and not the game. Three distinct failures follow:

| | What happens | Outcome |
|---|---|---|
| **Handler-signature mismatch**, e.g. Wynntils changes `renderLeaderboardBadge`'s parameters | A WARN in the log; the class loads **untransformed** | No laurels. Any other mod's mixins into that class are dropped too. No crash |
| **Wrap 2 alone does not match**, e.g. the call is renamed or moved | Wrap 1 stays applied: our badges reach Wynntils' draw call with negative offsets | Garbage drawn, until the guard in `LaurelBadges` (its class Javadoc) notices on the next call and switches the laurels off |
| **The hooked method is not there**, e.g. Wynntils renames it | Nothing throws, since the hook is simply not there. `LaurelBadges.checkHooked()` looks for the method at startup | No laurels: it switches them off |

A changed `LeaderboardBadge` switches them off too. That is `Subsystem.LAURELS` going off, so it lasts until the game restarts and the player is told to update vetsmod ([project_vetsmod.md](project_vetsmod.md#when-a-part-breaks)).

**Check the log after a change here or a Wynntils bump.** The non-required config turns a mistake into a log line. `latest.log` should have no "orphaned mixins", no "FAILED during" and no `LaurelBarMixin` warning.

## 6. Bump-time check

Run this in the Wynntils clone whenever the Wynntils compile version moves (see `../Wynntils` in [CLAUDE.md](CLAUDE.md); `git pull --ff-only` first, the clone is usually stale). The two hashes are the bodies of `drawBadges` and `renderLeaderboardBadge`, under either name (the script leaves out the line that names the method). At v5.0.0-beta.6, the compiled tag, they are `0783ddab` and `f1c25274`. On `development` after beta.7 the first is `995097a6`, from renames inside it alone. <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, keep the new names alone, here and in the script. -->

```bash
F=common/src/main/java/com/wynntils/features/players/CustomNametagRendererFeature.java
R=common/src/main/java/com/wynntils/utils/render/RenderUtils.java
h(){ git show "$1:$2" | awk "/$3/{f=1} f{print} f&&/^    }\$/{exit}" | sed '1s/.*//' | md5sum | cut -c1-8; }
for t in v5.0.0-beta.6 <new-tag>; do echo "$t $(h $t $F 'private void (draw|submit)Badges') $(h $t $R 'public static void (render|submit)LeaderboardBadge')"; done
```

Also compare the two lines the hash does not cover, at both tags:

- `public record LeaderboardBadge(int uOffset, int vOffset) {`, in `services/leaderboard/type/LeaderboardBadge.java`;
- `public List<LeaderboardBadge> getPlayerBadges(UUID id) {`, in `services/leaderboard/LeaderboardService.java`.

A mismatch is not automatically a break (the mixin is written to fail safe), but it is the cue to re-read the call sites and the handler signature.

## 7. The asset notice

`laurels_notice.txt` sits beside the PNG (lower case: a resource path may not hold capitals) and the README carries the same credit line. It says only what is factual: the wreath frames in `laurels.png` are adapted from Wynntils' leaderboard badge sheet, © Wynntils, and the icons inside the wreaths are the Wynncraft Veterans' own.

**The licence basis is not confirmed, and nothing here claims one.** Wynntils' README puts its code under LGPL-3.0 but says that, unless specified otherwise, all its assets are © Wynntils, and `leaderboard_badges.png` carries no separate grant. So the wreaths are **not** described as LGPL anywhere. Before the sheet ships, the basis (for example Wynntils' permission) must be confirmed and the notice reworded to say it.

## 8. The `/wv laurels` command

It supplies what only a person can. [vetsmod_commands.md](vetsmod_commands.md) §1 has each subcommand's gates and refusal lines. All of it needs **confirmed staff** (`isConfirmedStaff()`: strategist, chief or owner), here and on the server.

**`update` is a [`DistributeRuns`](vetsmod_distribute.md) run**, noun `"laurels update"`, because it drives the same Members menu as `/wv distribute` and must not overlap one: started during a distribution it queues behind it, and the other way round. It runs each of `STEPS` whose metric the server's `collect` names, or every step before the first fetch. A step that loses its menu or stalls ends the run, and the steps after it never start. Today the one step is the objective streak (§9).

**`return` is a single frame and takes no part in a run.** Both subcommands upload through `LaurelCommands.upload`, a `laurels_set` staff-action frame whose request and ack shapes are owned by [`v1_protocol.md` §1.16](../../temporary-server/v1_protocol.md). Both writes replace what they set, so when the outcome is unknown (the socket was lost, or no reply came in time) the chat line says it is safe to run again. A `return` for a name the server cannot resolve is acked with `accepted: 0` and changes nothing.

## 9. The streak fallback (temporary)

The Wynncraft API's member `weekly.streak` is empty today (a verified, low-priority Wynncraft bug), so until it is fixed the objective streak comes from the Members menu. The server switches source by itself: it serves `sources.streak` `"in_game"` and `collect: ["streak"]` while fewer than half the members have an API streak, and `"api"` with an empty `collect` once they do. Nothing schedules a crawl: the streaks are as fresh as the last `/wv laurels update`.

`StreakCrawl` reads each tile's `- Streak: N` lore line and uploads one `{name, streak}` entry per tile. **The server replaces its stored streaks wholesale**, which shapes three rules:

- A read with no usable entry uploads nothing, since an empty list would wipe the stored ones.
- The server refuses a whole frame over one name that is not a Minecraft username, so such a tile is left out and named in a yellow line.
- The server keeps the previous upload when fewer than half the members matched (`replaced: false`). One made after the API has taken over is stored but not shown (`active: false`). Both give a gray line.

**Known limitation: tile-name collisions.** The upload names members by tile name (`legacyName`). `MembersListWalker` keeps only the first of two tiles whose names collide, so one of the two members' streaks can be lost, and that member then has no streak laurel until a crawl reads them.

**Pending check: a UUID on the tile.** Nobody has yet dumped a Members tile to see whether its head carries a profile UUID. Do it in game: `/wv debug set itemDump true`, hover a tile, press numpad `+`. If it does, add the UUID to `MemberEntry` (a walker improvement in its own right), upload `{uuid, streak}` (the server takes both forms), and the collision limitation goes away.

## 10. Retiring the in-game fallback

1. **Automatic, no release.** Once the API serves streaks the server flips to `"api"`, `collect` empties, and `/wv laurels update` reports that there is nothing to collect.
2. **Cleanup, once the API has held for a few weeks.**
   - **vetsmod.** Delete `StreakCrawl`, its test and the `STEPS` entry. With `STEPS` empty, also delete from `LaurelCommands` the `update` subcommand, `StepBody`, `Step`, `selectSteps`, `runSteps` and `streakFields`, with their `LaurelCommandsTest` cases, and `collect` from `LaurelStandings` and `LaurelPoller.parse`. Make `upload` and `line` private again.
   - **Help.** The `/wv help laurels` page loses its `update` row and the index row becomes `/wv laurels return …`. Re-pin `HelpCommandsTest` and fix the node's `CommandUsage` text.
   - **Revert to the one-caller forms.** `MembersListWalker.armWalk(Completion)` with its fixed reason, and `DistributeRuns.submit(Runnable)` with the fixed "distribution" lines. `DistributeRunsTest` loses the mixed-queue case.
   - **Docs.** Drop the second caller from `MembersListWalker`'s class Javadoc (its `StreakCrawl` link would no longer compile) and `DistributeRuns`', from this file, [vetsmod_distribute.md](vetsmod_distribute.md), [vetsmod_commands.md](vetsmod_commands.md) and [server_api_reference.md](server_api_reference.md), and update the test classes' entries in [vetsmod_tests.md](vetsmod_tests.md).
   - **temporary-server.** Delete the `streak` branch of `laurels_set`, `replace_streaks` and the `"in_game"` side of `streak_source`. The stored `streak` key is dropped on the next write (the loader ignores unknown keys). Keep `collect` always empty until no released vetsmod reads it. Drop the fallback's entries from the protocol docs.

## 11. Tests

`LaurelPollerTest` covers `parse`, `LaurelMetricTest` the wire names and columns, `LaurelCommandsTest` the steps, frame fields and ack lines, `StreakCrawlTest` the lore parse and the upload's entries, and `DistributeRunsTest` the run lines. `LaurelBadges` and the mixin have none: they matter only against a running Wynntils, so a change there needs a look in game and the log check in §5.
