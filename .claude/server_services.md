---
name: temporary-server Services Layer
description: temporary-server's shared state, staff and roster pollers, username cache, recorder, inbound processing steps, background tasks with their intervals, and config loader
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# temporary-server Services Layer

Mostly the package `app/services/`. Its modules share one `AppState`.

## 1. AppState dataclass

`AppState` in [app/services/state.py](../../temporary-server/app/services/state.py) is the one container for runtime state. Each field is documented where it is declared. Route handlers reach it as `request.app.state.app_state`; background tasks are given it when they are built. It has no lock. The WebSocket handlers run on the event loop, but the two roster pollers write to it from a worker thread, and the REST handlers read it from one.

What its comments leave out:

- `disabled_components` takes a fifth name, `unauth`, beside the four its comment lists. It starts empty and is not persisted.
- An `authenticated_sessions` entry also holds `is_staff` and `staff_rank`, which the staff-action gate and the online-staff list read. No entry means the connection is unauthenticated.
- The fields typed `object | None` (`bridge_sender`, the dispatchers, `anni_snapshot_poller`, `pua_renderer`) are typed so only to avoid circular imports.

## 2. StaffPoller

[app/services/staff_poller.py](../../temporary-server/app/services/staff_poller.py). Ticks every 10 s, unless `staff` is disabled. Its requests run in a thread pool.

- **Every 5 minutes** it rebuilds the staff roster from the Wynncraft guild payload: owner, chief and strategist (`STAFF_TARGET_ROLES`), with current usernames from `username_cache`. It also keeps the stale names Wynncraft's tab list shows, mapped to UUIDs, so a tab-list entry can be matched to a renamed member.
- **Every tick** it probes one member's online state (`/v3/player/{uuid}`), taking names a client's tab list hinted at first, then going round the roster by rank.

An `auth` frame waits up to 10 s for the first roster after a start, so that staff reconnecting at once are not told they aren't staff.

## 3. GuildRosterPoller

[app/services/guild_roster_poller.py](../../temporary-server/app/services/guild_roster_poller.py). Every 5 minutes, from the same guild payload, for every member rather than only staff:

- the UUID → current username map behind `/v1/outbound/roster`;
- the stale-name map behind `/v1/outbound/aliases`;
- the Returners member index that decides whose guild chat and tab list are accepted (`guild_gate.py`);
- the laurels' inputs, built before the slow name lookups.

Each is replaced only from a non-empty result, except the roster map. The index being empty means "not fetched yet": chat is then let through, and tab lists are not.

## 4. username_cache

[app/services/username_cache.py](../../temporary-server/app/services/username_cache.py). UUID → username through the Minecraft Services API. Wynncraft's own names can be long out of date.

- **The caller chooses the TTL:** 1 hour for supporters (the default), 12 hours for the two rosters.
- **A failed lookup** returns the last known name and leaves the entry alone, so an outage does not extend its life. With no earlier name, the miss itself is cached, so a bad UUID is not retried on every call.
- **Renames:** when the guild payload's name disagrees with the cached one, `GuildRosterPoller` forces a fresh read (`ttl_seconds=0, authoritative_only=True`); otherwise a rename would stay hidden for up to 12 hours. `authoritative_only` has no effect while Minecraft Services is the only source. It marks the callers that must not accept a less reliable one.

## 5. Recorder

[app/services/recorder.py](../../temporary-server/app/services/recorder.py). `!record` captures 120 s of traffic into memory: every frame clients send on `/v1/inbound`, relayed chat, staff presence frames and log records. It then sends them to whoever asked, as a JSON file by Discord DM. An `auth` frame is captured with its key, so treat the file as secret. One recording runs at a time.

## 6. Processing pipeline (chat/processing.py)

`process_inbound` in [app/chat/processing.py](../../temporary-server/app/chat/processing.py) runs three steps on a chat frame.

**`validate_inbound`** needs `uuid`, `type`, `timestamp`, `rank`, `username` and `message` to be present, and reports every missing one at once. The type must be `guild`, `queue`, `waitlist` or `honourary`. For `guild` and `queue` the rank must be one of `owner`, `chief`, `strategist`, `captain`, `recruiter`, `recruit`, in any case; for the others it may be empty.

**`sanitize_inbound`** keeps only those six fields, then cleans the message, in this order:

1. Remove the soft banned set (`strip_soft` in `app/parsers/banned_chars.py`): `§`, rank icons, banner pieces, negative-width spaces and pill letters, the same set a non-admin Discord post loses ([server_discord_bot.md](server_discord_bot.md) §10). It runs before the next step, so a glyph between two spaces leaves no double space.
2. Put the text on one line: no control characters, and each run of whitespace a single space.
3. Repair a URL Wynncraft's line wrap split with spaces, by guessing from the words around it. Skipped for a client that registered with `exact_text: true`, which joins URLs from the real line breaks itself (`UrlWrapJoiner`, [vetsmod_networking.md](vetsmod_networking.md) §6).
4. Cut to 256 characters.
5. Remove the hard banned set (U+00C1, U+E07E, U+E080, U+E086), including a spoiler block that would decode to one. It runs last, on the final text.

The username loses private-use glyphs and both sets. `rank` keeps its glyphs, since a rank pill is made of soft-set ones. Every text field ends up on one line, so none can pass for a second chat line, and a `timestamp` that is not a number becomes the time now.

**`transform_inbound`** splits a `real/nick` username, keeps the real name and registers the nickname with the deduplicator ([server_dedup_engine.md](server_dedup_engine.md)).

Before relaying, `inbound.py` also drops a line Wynntils writes into guild chat itself, "&lt;territory&gt; defense is &lt;level&gt;", and acks it ok.

## 7. App lifespan

`_lifespan` in [app/__init__.py](../../temporary-server/app/__init__.py) starts these background tasks:

| Task | Interval | Needs |
|---|---|---|
| Discord client | — | — |
| `BridgeSender` ([server_discord_bot.md](server_discord_bot.md) §8a) | — | — |
| `outbound_broadcaster`, which drains the outbound queue | — | — |
| `StaffPoller` | 5 min roster, 10 s probe | — |
| `GuildRosterPoller` | 5 min | — |
| `WorldEventsPoller` | 2 min | — |
| `TerritoryPoller` | 1 hour; 60 s until the first success | — |
| `GlintedPoller`, `DonorPoolPoller` | 5 min | `DAZEBOT_BASE_URL` and `DAZEBOT_INTROSPECT_SECRET` |
| `SudokuPoller` | 60 s | the same two |
| `AnniSnapshotPoller` | 10 s from 2 h before the anni to 30 min after, else 5 min | `ANNI_INTROSPECT_SECRET` |

Without the dazebot pair, `/v1/outbound/supporters` and `/donor_pool` serve empty lists and `/sudoku` answers 503.

Shutdown cancels the tasks, the Discord client last, and then `BridgeSender`, so lines still waiting for Discord are lost in a restart.

## 8. Config loader

[app/config/loader.py](../../temporary-server/app/config/loader.py) reads `config.yml`, at the repo root unless `CONFIG_FILE` points elsewhere:

```yaml
discord_bot_token: "<token>"
motd: "<minecraft-formatted string>"
guild_motd: "<optional>"
donatorList: ["uuid", ...]
```

- `DISCORD_BOT_TOKEN` and `MOTD` in the environment win over the file (`MOTD` with `\n` for a newline), and are never written to it.
- Each load fills missing or wrongly typed keys with their defaults and writes the file back if that changed anything.
- `update_config` writes a temporary file and renames it over the old one. Where the rename fails because the file is itself a bind mount, it writes in place; production mounts the directory instead, so the rename works.
- When `config.yml` does not exist it is created, taking the token from a legacy `config.json` and the MOTD from a legacy `motd.yml` if there are any.
- `donatorList` is loaded but feeds nothing. `/v1/outbound/supporters` comes from `GlintedPoller`.

## 9. The other modules

Server-internal; read the source when you need one.

| Module | What it is |
|---|---|
| `anni_stamp.py` | Decides which source `/v1/outbound/stamp` serves. The Wynncraft world-events API always wins; the Discord webhook often announces first but can be minutes off, so it is served only until the API publishes. A webhook stamp within 12 h of the API's is the same anni |
| `world_events_poller.py` | The API half of `anni_stamp` |
| `webhook_timestamp_store.py` | Keeps the last stamp across restarts |
| `guild_gate.py` | Whose chat, tab list and registration count as Returners', from the member index |
| `staff_visibility.py` | Joins the staff the API shows online with those authenticated through vetsmod, for `/v1/outbound/staff` and the presence push |
| `staff_actions.py` | Forwards the caution, warn, eject and membership frames, and sudoku results, to dazebot |
| `rank_alerts.py` | Sends `rank_change` events on, once each: bans and kicks to dazebot, motes to the bridge channel |
| `glinted_poller.py`, `donor_pool_poller.py`, `sudoku_poller.py` | What dazebot owns and vetsmod reads over REST |
| `anni_snapshot_poller.py` | The vets-anni snapshots, and the `anni_*` frames |
| `territory_poller.py` | Territory names, for dropping Wynntils' war line (§6) |
| `no_aspects_store.py`, `laurels_store.py` | The `!noaspects` list and the laurels' data, on disk |
| `laurels.py` | Works out the laurels and leaderboard bodies (`v1_protocol.md` §5.2, §5.3) |
| `name_resolver.py` | Name or UUID → `(uuid, username)`, for `!noaspects`, `!laurels` and the `laurels_set` frame |
| `pua_decoder.py`, `pua_renderer.py`, `wynnpool_fallback.py` | Shared items on their way to Discord: split, drawn by the item-renderer sidecar, or described by Wynnpool ([server_discord_bot.md](server_discord_bot.md) §8) |
| `dedup.py` | [server_dedup_engine.md](server_dedup_engine.md) |

## 10. Poller shape

There is no shared base class. Each poller is a plain class with its own `run()` loop: tick, log any exception but a cancellation, sleep. `StaffPoller` and `GuildRosterPoller` make blocking `urllib` calls in a thread; the later ones hold an `httpx.AsyncClient` and close it when they stop. Copy `GlintedPoller`, which other pollers name as their model. A poller that needs a secret is not built when the secret is unset.
