---
name: temporary-server API Reference
description: The client contract for temporary-server — every frame and REST endpoint, the ack shapes vetsmod parses, admin toggles, error strings and TTLs. v1_protocol.md in the sibling repo is the authoritative wire spec.
type: reference
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# temporary-server API Reference

Base URL: `https://api.wynnvets.org` (REST + WSS).

The authoritative spec is [`v1_protocol.md`](../../temporary-server/v1_protocol.md) in the sibling repo; the §1.x, §2.x and §5.x numbers in the tables below are its sections. This doc is the index to it from vetsmod's side, plus the details vetsmod depends on. vetsmod's own senders and listeners are in [vetsmod_networking.md](vetsmod_networking.md).

## 1. WebSocket endpoints

`/v1/inbound` carries client → server frames and their replies; `/v1/outbound` carries what the server pushes. Frames are JSON text of at most 65,536 characters. The generic ack is `{"status": "ok"}` or `{"status": "error", "detail": "..."}`; a family with its own reply is noted below. An optional `?version=` query parameter is logged and never enforced.

**Request ids.** Any inbound frame may carry `req`, a string of 1 to 64 characters, which the reply echoes as its last key (§1.2, §1.3). A server advertises this with `req_echo: true` in `server_info`. One that doesn't would broadcast the key with a chat line, so vetsmod sends `req` on chat only once the server advertises it, and always on the staff-action frames, which read named keys only.

### Frame inventory

Everything `/v1/inbound` accepts:

| Frame | Reply | Spec |
|---|---|---|
| chat (`guild`/`queue`/`waitlist`/`honourary`) | generic ack | §1.2 (shape), §1.4 (pipeline) |
| `register` / `unregister` | `{"status":"ok"}`, even when the frame is ignored | §1.7 |
| `tablist` | `{"status":"ok"}`, even when the frame is ignored | §1.7 |
| `queue_status` | `{"status":"ok"}` | below |
| `auth` | auth ack (below) | §1.8 |
| `rank_change` | `{"status":"ok"}`, even when validation drops the frame | §1.9 |
| `caution_check` | history ack | §1.10 |
| `caution_add` / `warn_add` / `eject_add` | commit ack, or a `would_trigger` preflight | §1.10 |
| `check_membership` | membership ack, or a member's invite verdict (below) | §1.10 |
| `anni_query` | `anni_query_response` | §1.11 |
| `anni_scrollspot_set` | `anni_scrollspot_response` | §1.12 |
| `anni_rsvp` | `anni_rsvp_response` | §1.13 |
| `anni_party_observation` | `anni_party_observation_response` | §1.14 |
| `laurels_set` | `laurels_set` ack (below) | §1.16 |
| `sudoku_submit` | untyped: `{"status":"ok","seconds","rank","streak","duplicate"}`, or an error with `retry` and a `detail` safe to show the player | §1.17 |

What the server pushes on `/v1/outbound`:

| Frame | Reaches | Spec |
|---|---|---|
| `server_info` | every socket, once, on connect | §2.1 |
| chat, and `bridge` (from Discord) | authenticated sockets of a member tier; unauthenticated ones while `unauth` is on | §2.2–§2.4 |
| `warning` | one authenticated player | §2.5 |
| `staff_online` / `staff_offline` | authenticated sockets | §2.6 |
| `anni_state` | one authenticated player | §1.15 |

vetsmod authenticates its outbound socket only for a confirmed member tier, and only when `server_info` says `chat_tiers: "all"` ([vetsmod_networking.md](vetsmod_networking.md) §1). A player with no key, or of tier `other`, therefore gets only `server_info` and, while `unauth` is on, chat.

### `queue_status`

The spec names this frame but has no section for it. `{"type":"queue_status","queued":true,"world":"NA30"}` reports the sender entering or leaving a Wynncraft world queue. `/list` (§2) then marks them `queued`, and `/wv list` shows them so. `queued` is a boolean and `world` a string, `""` when leaving. The server ignores it from a socket that has not sent `register`. vetsmod sends it only while `GuildStateManager.isUnlocked()`.

### `tablist`

`{"type":"tablist","entries":[{"server":"NA58","username":"Steve"}, …]}` carries the tab list's guild column. The column shows the viewer's own guild, whichever that is, so both ends check: vetsmod reads and sends it only for a Returners member, and the server ignores it unless the socket registered as `guild` and keeps only Returners members' names.

### `rank_change` — the client-side half

vetsmod sends this when it sees `"X has set Y guild rank from A to B"` in guild chat, already classified:

- `ban` — a demotion to Recruit from any higher rank
- `kick` — the `Recruit → Recruit` self-loop, a failed-onboarding signal
- `mote` — `from == to` on a rank that is not Recruit

Every other change is dropped client-side. Any tier may report one, though the frame needs an authenticated session while `unauth` is off. The server collapses the copies from several clients into one alert, and drops a frame when neither the actor nor the target is a Returners member.

### The staff-action family

`caution_check`, `caution_add`, `warn_add`, `eject_add`, `check_membership` and `laurels_set` all require an authenticated session that is confirmed staff, whatever the `unauth` toggle says, and work while `inbound` is disabled. The one exception is `check_membership` from a non-staff session of tier `member`, which gets the invite verdict below. A `target_username` must be a username or a dashed uuid.

What vetsmod has to handle:

- `caution_add` **preflights**. Unconfirmed, when the target is at a threshold, the reply is `status: "would_trigger"` with a `trigger` field naming what would fire. The client resends with `confirm: true` to commit. `warn_add` and `eject_add` never preflight.
- On the commit ack, `kind` is the server's internal kind, not the frame name: `warn_add` returns `"warning"` and `eject_add` returns `"eject"`.

**`laurels_set`** feeds the vets laurels (`/wv laurels`, [vetsmod_laurels.md](vetsmod_laurels.md) §8). It has two payloads, told apart by `metric`:

- `{"type":"laurels_set","metric":"return","entries":[{"place":1,"name":"<mc username or uuid>"}]}`
  (1 to 3 entries) or `{"type":"laurels_set","metric":"return","clear":true}` sets or empties the
  weekly-return podium. A name the server cannot resolve is not an error: the ack is ok with
  `accepted: 0` and the name in `unresolved`.
- `{"type":"laurels_set","metric":"streak","entries":[{"name":"<mc username>","streak":7}]}` (or
  `uuid` in place of `name`) replaces the stored in-game objective streaks. Temporary, for as long
  as the Wynncraft API's `weekly.streak` is empty.

The ack is `{"status":"ok","kind":"laurels_set","metric":…,"accepted":<int>,"unresolved":[…]}`, plus `replaced` and `active` on a `streak` ack (`active` only when `replaced` is true). One malformed entry makes the whole frame an error. §1.16 has the validation, limits and error strings.

**`check_membership`** is `{"type": "check_membership", "target_username": "<name or uuid>"}`. Confirmed staff get the snapshot at the top level of the ack, so vetsmod's ack router can match it on `target_uuid` as it does a `caution_check` ack:

```json
{
  "status":             "ok",
  "target_uuid":        "<uuid>",
  "target_username":    "<canonical mc username>",
  "discord":            { },
  "stage_2_active":     false,
  "blocklisted":        false,
  "blocklist_reason":   null,
  "in_returners_guild": false,
  "waitlist_count":     0,
  "cult":               null,
  "last_seen_observed": null
}
```

`cult` is always `null`: cults closed in December 2026, and vetsmod does not read the key. `last_seen_observed` is `null` or `{"ts": <unix seconds>, "server_at_observation": <str|null>, "observed_at": <int|null>}`, the last activity dazebot recorded for the player, which is not necessarily a server change.

A non-staff session of tier `member` gets only what the `/gu invite` gate needs, so a member can invite without seeing the blocklist:

```json
{
  "status":          "ok",
  "target_uuid":     "<uuid>",
  "target_username": "<canonical mc username>",
  "may_invite":      true,
  "waitlist_count":  0
}
```

`may_invite` is false exactly when the target is blocklisted. vetsmod reads it through `MembershipSnapshot.blocksInvite`.

### The MWE anni frames

Each of the four inbound frames gets its **own typed response**, which is what lets vetsmod match each reply to its request. `anni_query` is open to unauthenticated sessions. The other three need a session with an `mc_uuid`, and act for that player, never for one named in the frame. Clearing the scroll spot sends `"scroll_spot": null`. The vetsmod half is in [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md).

### Auth frame and ack

`{"type": "auth", "key": "<43-char URL-safe base64 token>"}`. Success:

```json
{
  "status":             "ok",
  "tier":               "member" | "waitlist" | "honourary" | "other",
  "ws_tier":            "guild"  | "waitlist" | "honourary" | null,
  "mc_uuid":            "<uuid>",
  "mc_username":        "<name>",
  "is_staff":           false,
  "staff_rank":         "strategist" | "chief" | "owner" | null,
  "staff_rank_display": "Steward" | null
}
```

Failure is `{"status":"error","detail":"auth rejected: <reason>"}`. A failed `auth` clears the connection's session, so it also works as a logout; a successful one replaces it.

- `tier` is the player's community tier and `ws_tier` the one that gates chat: `guild` may send `guild` and `queue`, `waitlist` and `honourary` only their own type. On the receiving side every member tier gets every chat type, and a null `ws_tier` none.
- `is_staff` comes from the staff roster: strategist, chief or owner. A captain is not staff ([server_discord_bot.md](server_discord_bot.md) §3).
- The same frame is accepted on `/v1/outbound`, with the same ack, and there it decides what that socket receives.

### `server_info` hello

Pushed once when a client connects to `/v1/outbound` (§2.1):

```json
{"type": "server_info", "unauth_enabled": true, "chat_tiers": "all", "req_echo": true, "unregister": true}
```

`unauth_enabled` says whether unauthenticated chat is allowed, which vetsmod uses to word its session-start warning. The rest advertise features: `chat_tiers: "all"` that every member tier receives every chat type, `req_echo` the request ids above, and `unregister` the frame of that name, which an older server answers with an error.

### Emoji in chat `message` fields

A `bridge` line carries a custom Discord emoji as `:name:`, and Unicode emoji as themselves. A client that does not draw emotes shows the text; vetsmod draws it while `showEmotes` is on, as it is by default ([vetsmod_emotes.md](vetsmod_emotes.md)). In the other direction a client's `message` reaches every other client unchanged, and only the copy posted to Discord has its `:name:` tokens turned into emoji ([server_discord_bot.md](server_discord_bot.md) §8).

## 2. REST endpoints

Every route is open except the last one below. That is a decision, not an oversight, so nothing private may go into a body: `/roster` already gives the guild's UUID → username map, and `/list` every connected user with their tier and world.

**GETs under `/v1/outbound/`** (`app/routes/static.py`):

| Route | Returns |
|---|---|
| `/motd` | Plain-text MOTD from config |
| `/guild_motd` | Plain-text staff-editable MOTD |
| `/staff` | Online staff as `{uuid, username, rank, online, server}`, sorted by rank, then name. It joins the staff the Wynncraft API shows online with those authenticated through vetsmod |
| `/supporters` | The members whose names shimmer, as `[{uuid, username}]` |
| `/donor_pool` | Ranked donation recipients as `[{uuid, username}]`; `[]` before the first poll |
| `/anni-snapshot` | `[{uuid, snapshot}]` for eligible players; for debugging only |
| `/return` | The latest return-channel message as a Minecraft component, or `{"text": ""}` |
| `/stamp` | The latest known anni time as plain text, in epoch seconds, empty when unset. [server_services.md](server_services.md) §9 has which source wins |
| `/list` | `{"connected": [{uuid, username, tier, queued, server}]}`, one row per player, kept for 30 s after a disconnect (§5.1) |
| `/roster` | Guild `{uuid: username}` map |
| `/aliases` | Stale username (lowercase) → UUID map, from the guild payload's `legacyName` |
| `/no-aspects` | `[{uuid, username}]` opted out of aspect distribution |
| `/laurels` | The top 3 in each of four metrics. 503 until the server has read its first guild payload (§5.2) |
| `/leaderboard/{metric}` | Every member with a positive `xp` or `graids`, ranked. `value` passes 2^31 for `xp`. 404 for any other metric, and the same 503 (§5.3) |
| `/sudoku` | The day's puzzle for `/wv extras sudoku`. 503 until the server's first poll (§5.4) |

`no-aspects` and `anni-snapshot` are hyphenated, `donor_pool` and `guild_motd` underscored.

**`/v0/outbound/`** has `/staff`, `/supporters` and `/stamp`, which serve the same data as v1, and `/motd`, which always answers with a "your vetsmod is too old" banner.

**`GET /magbot-health`** answers 503 while Magbot is offline ([server_discord_bot.md](server_discord_bot.md) §14).

**`POST /api/internal/anni-snapshot-delta`** is how vets-anni announces a changed snapshot, and the only route that needs a secret. It fails closed: 503 while `ANNI_INTROSPECT_SECRET` is unset, 401 for a wrong one. The body is `{"uuids": [...]}` or `{"all": true}`, and the reply `{"status": "ok", "pushed": N}`, or `"noop"` with a 200 when the server's anni poller is off.

## 3. Admin toggles

`!disable <component>` and `!enable <component>` in Discord ([server_discord_bot.md](server_discord_bot.md) §6). A restart enables everything again.

| Component | While disabled |
|---|---|
| `inbound` | Chat frames get an error; control frames still work |
| `outbound` | Relayed lines are consumed but not sent to clients |
| `staff` | The staff poller stops |
| `bridge` | Nothing is relayed between the game and Discord |
| `unauth` | Unauthenticated sessions can neither send nor receive chat |

## 4. Error responses

The connection stays open after an error. Detail strings, verbatim:

- `"Payload too large"`, `"Invalid JSON"` (also for a body that parses but is not a JSON object)
- `"Missing required fields: <names>"`
- `"Invalid message type '<x>'. Expected one of: guild, queue, waitlist, honourary"`
- `"<Type> message rejected: invalid rank '<r>'. Expected one of: <sorted set>"`
- `"Inbound processing is disabled"`, `"Server busy"` (1,000 lines already wait to be broadcast)
- ``"Authentication required: send an `auth` frame first."``
- `"Your tier (<tier>) is not permitted to send '<type>' messages."`
- `"Only Returners guild chat is relayed."`
- `"auth rejected: <reason>"`, `"auth frame missing 'key' string"`
- Staff-action: `"This frame is staff-only and your session is not confirmed-staff."`, `"missing 'target_username'"`, `"'target_username' must be a username or a uuid"`, `"ejects require a 'message'"`, `"staff-action dispatcher not configured"`, `"session missing actor identity"`
- Anni: `"mc_uuid required"`, `"poller disabled"`, `"unreachable"`, `"auth required"`, `"anni snapshot integration disabled"`, `'notice must be "hard", "soft", or "revoke"'`, `"scroll_spot must be null or {x:int, y:int, z:int}"`, `"party_member_usernames must be a list of strings"`

## 5. Timing / TTLs

What a client can notice. Poll intervals are in [server_services.md](server_services.md) §7.

| What | Time |
|-------|-----|
| A checked key | 60 s, or up to 12 h while dazebot is unreachable |
| Username, for `/supporters` | 1 hour |
| Username, for `/roster` and `/staff` | 12 hours |
| A disconnected user stays listed | 30 s |
| A tab-list snapshot counts | 60 s |
| Dedup window | 35 s |
| An `anni_query` answer is reused | 15 s |
