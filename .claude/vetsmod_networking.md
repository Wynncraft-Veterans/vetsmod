---
name: vetsmod Networking (WebSocket + Fetchers + Polling)
description: V1ApiManager dual-WebSocket, WsClient reconnection/ping, on-demand HTTP fetchers, the polling services and their shared lifecycle
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Networking Layer

## 1. V1ApiManager — dual-WebSocket orchestrator

[V1ApiManager](../src/client/java/org/wynnvets/api/V1ApiManager.java) owns two `WsClient`s, open only while the player is on Wynncraft (§6):

- **Inbound**, `wss://api.wynnvets.org/v1/inbound`: the client sends, and the server's replies (acks and the typed anni responses) come back on it.
- **Outbound**, `wss://api.wynnvets.org/v1/outbound`: the server pushes `server_info`, its hello, to every socket on connect, and relayed chat to those §8 lists. `staff_online` / `staff_offline`, `anni_state` and the targeted `warning` frame reach only a socket that has sent its own `auth` frame.

[server_api_reference.md](server_api_reference.md) lists every frame from vetsmod's side, and temporary-server's `v1_protocol.md` specifies them. On every inbound (re)connect the client sends `auth` with the stored key, then the cached `register` frame, then runs the post-connect listeners.

### Outbound auth gate

temporary-server keeps its session per socket, so the outbound socket authenticates separately. `sendOutboundAuthIfReady()` sends the stored key once both conditions hold:

- **The server offers every tier every chat type**: the outbound `server_info` carried `chat_tiers: "all"`. An older server accepts outbound auth but filters chat per tier, so authenticating against it would hide lines an unauthenticated socket receives.
- **The latest inbound auth ack confirmed a member tier** (`member`, `waitlist` or `honourary`). `other` is a keyholder with no member role, and an authenticated `other` socket receives no chat at all. Such a player stays unauthenticated, exactly like one with no key.

It is tried on each hello, on each ok inbound auth ack, and when the outbound socket is installed, since the hello usually arrives before that. Each inbound (re)connect forgets the confirmed tier until the fresh ack.

A tier lost mid-session (an ok ack with a non-member tier, or an inbound auth failure that is not transient) sends `auth` with an empty key on the outbound socket. The server refuses it and treats it as a logout (§1.8 of the protocol), so the socket falls back to the unauthenticated feed. A transient failure (the server could not reach its introspection) says nothing about the key and changes nothing.

[OutboundAckRouter](../src/client/java/org/wynnvets/api/OutboundAckRouter.java) reads that socket's acks, and tries once more 30 s after a transient failure. It never touches the unlock tier, `SessionAuthState` or the staff-chat eligibility cache: those follow the inbound ack only.

### Request ids and pending acks

Every staff-action frame carries `req`, a random id the server echoes in its reply, and its callback waits in [PendingAcks](../src/client/java/org/wynnvets/api/PendingAcks.java) under that id. `server_info` advertises the echo as `req_echo: true`; an echoed ack on the current socket proves it too.

- **An older server echoes nothing.** Its staff-action acks are paired with callbacks eldest first, which holds because registering a callback and handing its frame to the socket happen under one lock.
- **Chat relays** (`queue`, `waitlist`, `honourary`) carry `req` only once the server is known to echo it: an older one forwards a chat frame's unknown keys to every client. Guild forwards, `register`, `auth`, `tablist`, `queue_status`, `rank_change` and the anni frames never carry it.
- **A waiting callback is answered once**: by its ack, or by one of these client-made error acks.

| Cause | `detail` | `outcome_unknown` |
|---|---|---|
| Socket down when sending | `Inbound WebSocket not connected.` | none |
| Frame never written, or `disconnect()` | `Connection closed before reply.` | none |
| Socket lost after sending (also a relay cut off by `disconnect()`) | `Connection lost before reply.` | `connection lost` |
| Deadline passed | `No reply from the vets server.` | `no reply` |

`outcome_unknown` means the server may have acted: a commit must not be reported as failed ([vetsmod_commands.md](vetsmod_commands.md) §2), and a relay stays quiet. The deadline is 15 s for a read or a relay and 45 s for a commit, which can be two dazebot calls behind whatever else the server is answering on that socket. It is enforced only against a server that echoes ids; without them, the late ack would be paired with the next caller's callback.

### V1Frames — the frame builders

[V1Frames](../src/client/java/org/wynnvets/api/V1Frames.java) builds the frames `V1ApiManager` sends, and [AnniWsSender](../src/client/java/org/wynnvets/mwe/anni/network/AnniWsSender.java) the anni ones (§7.1).

| Frame | Fields |
|---|---|
| `register` | `uuid`, `username`, `tier`, `exact_text: true` (this client joins wrapped URLs itself, so the server skips its own repair) |
| `unregister` | none; sent only to a server whose `server_info` has `unregister: true` |
| `auth` | `key` |
| chat: `guild`, `queue`, `waitlist`, `honourary` | `uuid`, `timestamp`, `rank`, `username`, `message`, and `req` as above |
| `tablist` | `entries`, a list of `{server, username}` |
| `queue_status` | `queued`, and `world`, empty when leaving the queue |
| `rank_change` | `uuid`, `timestamp`, `actor`, `target`, `from_rank`, `to_rank`, `classification` (`ban`, `kick` or `mote`) |
| `caution_check`, `caution_add`, `warn_add`, `eject_add`, `check_membership`, `laurels_set`, `sudoku_submit` | the caller's own fields, and `req`. All go through `sendStaffActionFrame`, though a sudoku result needs no staff |

- **Auth reply**: `{status:"ok", tier, ws_tier, mc_uuid, mc_username, is_staff, staff_rank, staff_rank_display}` or `{status:"error", detail:"auth rejected: <reason>"}`. `tier` is what tells an auth success from a chat ack. The client ignores `staff_rank_display`; labels come from `RankDisplayMap.displayFor`.
- **`server_info`** is pushed once per outbound connect: `unauth_enabled` picks the session-warning copy, and `chat_tiers`, `req_echo` and `unregister` are the capabilities above. An older server leaves out the ones it lacks.
- **An unknown frame type** gets a `Missing required fields` error with no request id, which could be taken for another frame's reply. That is why `unregister` waits for its capability.

### InboundAckRouter — the status-ack routing

[InboundAckRouter](../src/client/java/org/wynnvets/api/InboundAckRouter.java) routes every inbound frame that has no `type`; typed frames go to the inbound listeners instead. It matches acks with their callbacks as above and handles the auth acks: an ok one stores the tier, updates `SessionAuthState`, refreshes `StaffRanksPoller` and calls `GuildStateManager.onAuthSuccess`.

## 2. WsClient — low-level WebSocket wrapper

[WsClient](../src/client/java/org/wynnvets/api/WsClient.java) wraps one JDK `WebSocket` with a reconnect 3 s after a loss, a ping every 30 s and reassembly of fragmented text. A text frame over `MAX_TEXT_CHARS` (4 Mi characters), one that is not JSON, or one its handler throws a `RuntimeException` or a `LinkageError` on is logged and dropped; the connection goes on.

- **Socket numbers.** Each socket has a generation. When the current one is lost or replaced, the loss hook runs with its generation, so `V1ApiManager` can answer the callbacks sent on it. A stale socket's late close or error changes nothing, and `close()` never runs the hook.
- **A close can arrive before the handshake's future completes.** Such a socket is never installed: `installSocket` aborts it and schedules the reconnect.
- **Sends are serialised per socket** by [SerializedSender](../src/client/java/org/wynnvets/api/SerializedSender.java), because the JDK allows one outstanding `sendText` and vetsmod sends from several threads. Frames go out in submit order. A send is dropped when there is no socket or 64 writes are already waiting, and a frame queued for a dead socket is never replayed on the next one.

## 3. HTTP endpoint constants

[VetsApi](../src/client/java/org/wynnvets/api/VetsApi.java), all under `https://api.wynnvets.org`:

| Constant | Path |
|----------|------|
| `MOTD` | `/v1/outbound/motd` |
| `GUILD_MOTD` | `/v1/outbound/guild_motd` |
| `RETURN` | `/v1/outbound/return` |
| `STAMP` | `/v1/outbound/stamp` |
| `STAFF` | `/v1/outbound/staff` |
| `SUPPORTERS` | `/v1/outbound/supporters` |
| `LAURELS` | `/v1/outbound/laurels` |
| `SUDOKU` | `/v1/outbound/sudoku` |
| `leaderboard(metric)` | `/v1/outbound/leaderboard/<metric>`, where the metric is `xp` or `graids` |
| `LIST` | `/v1/outbound/list` |
| `ROSTER` | `/v1/outbound/roster` |
| `ALIASES` | `/v1/outbound/aliases` |
| `NO_ASPECTS` | `/v1/outbound/no-aspects` |

It also holds `GUILD_UUID` (the Returners guild) and `ANNI`, the schedule page `https://wynnvets.org/anni`.

[WynnCraftApi](../src/client/java/org/wynnvets/api/WynnCraftApi.java) builds `https://api.wynncraft.com/v3/player/<uuid or name>` and `/v3/guild/<name>`; [MojangApi](../src/client/java/org/wynnvets/api/MojangApi.java) builds `https://api.mojang.com/users/profiles/minecraft/<name>`.

### The shared client

[HttpClients](../src/client/java/org/wynnvets/util/HttpClients.java) holds one `HttpClient` for the whole mod (HTTP/1.1, 5 s connect timeout). A class that makes requests keeps it in a `private static final HttpClient HTTP_CLIENT = HttpClients.standard()` field.

- **Never call `close()`, `shutdown()` or `shutdownNow()` on it, and never put it in a try-with-resources.** It stays shut for the rest of the session, and every subsystem's HTTP goes with it.
- **Read text answers through `HttpClients.text()`**, which fails an answer over 16 MiB. Downloads go through `HttpClients.bytesWithin`, which bounds the whole answer's time, body included.
- **Continuations must not block.** A `.join()` inside a `sendAsync` continuation holds a thread of `CompletableFuture`'s default pool, or the thread that delivers the inbound socket's frames when the input came from there.
- **`AnniZone` and `WsClient` keep clients of their own**, with a 10 s connect timeout and no pinned HTTP version: one is a poller's GET ([vetsmod_mwe_anni.md](vetsmod_mwe_anni.md)), the other a WebSocket handshake.

### JSON

[Json](../src/client/java/org/wynnvets/util/Json.java) holds the shared `Gson` and the accessors for reading a field of a parsed `JsonObject` (`optString`, `stringOrNull`, `stringOrEmpty`, `optInt`). A missing key or a JSON null falls back silently; a wrong type falls back and logs a warning naming the key. Use them for any field a server sends: a read that throws costs the rest of the payload. Its Javadoc lists what Gson coerces without a warning.

## 4. On-demand fetchers

Package: [org.wynnvets.fetcher.ondemand](../src/client/java/org/wynnvets/fetcher/ondemand/)

| Class | Command | Source | Output |
|-------|---------|-----------|--------|
| `MotdFetcher` | `/wv motd` | `MOTD` or `GUILD_MOTD` | Component |
| `StaffFetcher` | `/wv staff` | `STAFF` | Online staff by rank (owner, chief, strategist, captain), then name |
| `ListFetcher` | `/wv list` | `OnlineMemberService` | Members grouped as below |
| `WorldListFetcher` | `/wv list world` | `OnlineMemberService`, `StaffRanksPoller`, a batch of `/find`, Wynncraft `/v3/player` for those it missed | Members grouped by region and world |
| `LeaderboardFetcher` | `/wv list xp`, `/wv list graids` | `leaderboard(metric)` | The top 25, as `/gu list` prints them |
| `ReturnFetcher` | `/wv return` | `RETURN` | Component |
| `StampFetcher` | `/wv anni`, and on joining a world | The anni snapshot, else `STAMP` | Anni board, countdown or "not announced" |
| `UserInfoFetcher` | `/wv check <name>` | `PlayerLookup`, Wynncraft `/v3/player`, `check_membership` over the WebSocket | Chat lines, through `CheckReportRenderer` |

The rest of the package is helpers of these. `SudokuClient` fetches the same way but lives with its subsystem ([vetsmod_extras.md](vetsmod_extras.md)).

### ListFetcher partitions

1. Guild with VetsMod, not queued
2. Guild in queue (with VetsMod)
3. Guild without VetsMod
4. Honourary
5. Waitlist

Staff are underlined (`StaffRanksPoller.confirmedRankFor`) and supporters get the gradient glint (`SupportersPoller.isSupporter`). Clicking a name fills the chat box with `/msg <name> ` and sends nothing.

### OnlineMemberService merge strategy

[OnlineMemberService](../src/client/java/org/wynnvets/fetcher/ondemand/OnlineMemberService.java)`.merge()` builds one roster from sources that disagree:

1. Usernames by uuid come from Wynntils' guild data, then `PolledJsonMap.GUILD_ROSTER`, which wins because the server resolves it against Mojang and Wynncraft's names go stale, then the connected VetsMod users for uuids neither knows.
2. A guild member is online if Wynncraft's API, VetsMod's `/list` or the tab list says so. The tab list counts only for a Returners viewer, since its guild column shows the viewer's own guild.
3. A tab name is matched to a uuid by current name, then by `PolledJsonMap.WYNN_ALIASES`. One that matches neither is listed as a guild member with no uuid.
4. Honourary and waitlist players come from `/list` alone.
5. `OnlineGuildCache` keeps a guild member listed for 30 s after they were last seen, again only for a Returners viewer.

## 5. Polling services

Package: [org.wynnvets.fetcher.polling](../src/client/java/org/wynnvets/fetcher/polling/)

| Schedule | Period | First run | Source |
|---|---|---|---|
| `SupportersPoller` | 5 min | at once | `SUPPORTERS` |
| `StaffRanksPoller` | 2 min | at once | `STAFF`, plus the presence push |
| `AnniStampPoller` | 5 min | at once | `STAMP` |
| `PolledJsonMap.GUILD_ROSTER` | 5 min | at once | `ROSTER` |
| `PolledJsonMap.WYNN_ALIASES` | 5 min | at once | `ALIASES` |
| `LaurelPoller` | 5 min | at once | `LAURELS` |
| `AnniSnapshotPoller` | 30 s | after 30 s | `anni_query` over the WebSocket |
| `AnniZone` (in `mwe.anni.zone`) | 60 s | at once | Wynncraft's world events |

All are started from `VetsmodClient.onInitializeClient` and run until the game closes. `AnniSnapshotPoller` queries only while the cached snapshot's stamp is in the future and at most 90 minutes away.

### PollingService — the shared lifecycle

[PollingService](../src/client/java/org/wynnvets/fetcher/polling/PollingService.java) gives each schedule one named daemon thread. Every poll schedule goes through it.

**Nothing polls off Wynncraft, or while vetsmod is turned off.** Every run first asks `pollOnlyWhile`'s test, `ServerConnectionListener::enabledOnWynncraft`, and is skipped while it refuses. On a Wynncraft join, and on turning vetsmod back on, `pollStaleNow` runs at once every service with no initial delay whose last run is at least a period old.

### PolledJson — the shared JSON poller

[PolledJson](../src/client/java/org/wynnvets/fetcher/polling/PolledJson.java) polls one GET, hands a 200 body to the caller's parser and publishes the immutable result. Any failure keeps the last good value. Use it for a new poller unless one of the exceptions in its class Javadoc applies.

### PolledJsonMap (2 instances, 5 min each)

[PolledJsonMap](../src/client/java/org/wynnvets/fetcher/polling/PolledJsonMap.java) is a `PolledJson` of a flat string map, read by `OnlineMemberService.merge()`:

- `GUILD_ROSTER`: uuid to current username, resolved by the server.
- `WYNN_ALIASES`: stale tab-list username to uuid.

Its key normaliser is applied both when a body is read and when a key is looked up. Applied on one side only, alias resolution breaks with no failed fetch and no log line.

### LaurelPoller (5 min)

[LaurelPoller](../src/client/java/org/wynnvets/fetcher/polling/LaurelPoller.java) publishes a `LaurelStandings`: each player's laurels by uuid, and the metrics the server wants a game client to collect. It is `null` until the first successful fetch; the server answers 503 until it has guild data. The model is in [vetsmod_laurels.md](vetsmod_laurels.md).

### StaffRanksPoller (2 min)

[StaffRanksPoller](../src/client/java/org/wynnvets/fetcher/polling/StaffRanksPoller.java) knows which online players are staff, from a poll and from the `staff_online` / `staff_offline` push. The push is quicker but carries only changes, and only an authenticated outbound socket gets it, so the poll supplies the starting set, resyncs it, and is all a client without a key has. `confirmedRankFor` reads both; the class Javadoc says which wins. Only strategist, chief and owner count as staff.

### SupportersPoller (5 min)

[SupportersPoller](../src/client/java/org/wynnvets/fetcher/polling/SupportersPoller.java) holds the supporters' usernames. `isSupporter` takes a name as chat shows it: it strips level tags and checks both halves of a `nickname/username` pair.

## 6. Listeners

[ServerConnectionListener](../src/client/java/org/wynnvets/listeners/ServerConnectionListener.java)

- **Join**: when `enabledOnWynncraft()` holds, `start()` connects the WebSockets, runs the pollers whose data is stale and registers the outbound handler. On any other server, and in singleplayer, it does nothing. No socket opens at launch, so the first join waits one connect and auth round trip for the anni snapshot and the staff state.
- **Disconnect**: `stop()` resets guild state, closes the WebSockets, unregisters the outbound handler and clears its caches.
- **The off switch**: turning vetsmod off (`VetsmodSwitch`) leaves the world queue and runs `stop()`; turning it on again on Wynncraft runs `start()` and, in a world, `GuildLifecycle.onEnteredWorld()` and a party recapture. A queue entered before the socket unlocks again is not reported.

Every hook uses the same `enabledOnWynncraft()` test ([CLAUDE.md](CLAUDE.md), Off Wynncraft).

[WynntilsEventListener](../src/client/java/org/wynnvets/listeners/WynntilsEventListener.java) is three listeners, so that an event class Wynntils removes costs only one of them: `Worlds` and `GuildChanges` pass world and guild events to `GuildLifecycle` ([vetsmod_guild_system.md](vetsmod_guild_system.md) §1), and the class itself relays the guild chat a Returner sees (`ChatMessageEvent.Match`, GUILD type), skipping lines vetsmod displayed itself:

1. Split the line into sender and message, and strip the badge glyphs from the sender.
2. Take the real username from the hover text ("X's real name is Y"), since a nickname may be shown.
3. Resolve the rank from the hover, then the rank pill's glyphs, then Wynntils' guild model.
4. Drop a line already relayed in the last 5 s. The fingerprint leaves out whitespace and decorative glyphs, but keeps an encoded spoiler's block and the glyphs of a message that is nothing else (an item share): without them different lines would match, and the later one would be lost.
5. Rejoin a URL that Wynncraft broke across lines. [UrlWrapJoiner](../src/client/java/org/wynnvets/listeners/UrlWrapJoiner.java) reads the line as it arrived, before Wynntils unwraps it, because afterwards a hard break and a typed space look the same.
6. `V1ApiManager.sendInbound("guild", rank, username, message)`.

[LegacyHighlightEventListener](../src/client/java/org/wynnvets/listeners/LegacyHighlightEventListener.java) handles `SlotRenderEvent.Pre` (`SlotWidgetExtractEvent.Pre` after beta.7) at `LOWEST`, after Wynntils' `ItemHighlightFeature` at `HIGH`, so that its highlight wins. <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, keep the new name alone. --> [LegacyTooltipEventListener](../src/client/java/org/wynnvets/listeners/LegacyTooltipEventListener.java) notes which item's tooltip is being drawn, for `LegacyItemHandler`.

## 7. Message flow summaries

**Inbound (the user's `/g` reaches the server):**

1. Wynncraft shows the guild line, and every Returner's client that sees it relays it as in §6. The server removes the duplicates.
2. A waitlist, queue or honourary line never reaches Wynncraft's guild chat, so `GuildChatDispatcher` echoes it locally and sends it itself. It refuses in red while the socket is down, and reports a refusal by the server after the echo.

**Outbound (a frame reaches the user):**

1. `WsClient` → `V1ApiManager` → `OutboundDisplayHandler.onOutboundMessage()`. `V1ApiManager` consumes the auth ack, `server_info` and the staff presence frames before the listeners.
2. A `warning` frame goes to `WarningFrameRenderer` and skips the rest.
3. Any other frame passes the display gates, uuid dedup (10 s) and self-suppression (30 s). For a Returner, `guild` frames are dropped unless the player is queued, since Wynncraft shows them itself.
4. A staff `/encourage` broadcast goes to `EncourageUpdateRewriter` and a staff `‼` alert to `StaffGuildAlertRewriter`; anything else is formatted by `ChatUtils`.

## 7.1 MWE/anni frames

| Socket | Type | Direction | Client end | Purpose |
|---|---|---|---|---|
| Inbound | `anni_query` | sent | `AnniWsSender` | Asks for the player's own snapshot |
| Inbound | `anni_query_response` | received | `AnniQueryClient` | The snapshot, or null |
| Inbound | `anni_scrollspot_set` | sent | `AnniWsSender` | The host sets or clears the party's scroll spot |
| Inbound | `anni_scrollspot_response` | received | `AnniScrollspotClient` | `{status, detail}` |
| Inbound | `anni_rsvp` | sent | `AnniWsSender` | `/wv anni rsvp <hard\|soft\|revoke>` |
| Inbound | `anni_rsvp_response` | received | `AnniRsvpClient` | `{status, detail, result}`; `result` is `recorded`, `withdrawn` or `nothing_to_withdraw`, and absent from an older server |
| Inbound | `anni_party_observation` | sent | `AnniWsSender` | The local party's roster, by username |
| Inbound | `anni_party_observation_response` | received | `AnniWsHandler` | Debug log only |
| Outbound | `anni_state` | received | `AnniSnapshotCache` | Snapshot push, only to an authenticated socket (§1) |

- **Identity**: every sent frame needs an authenticated socket. vetsmod puts no uuid in it; the server uses the one its session holds.
- **Pairing**: `AnniWsHandler` routes every type. The frames carry no request id, so the three clients pair replies with calls in send order and give up after 8 s. A lost or late reply can therefore hand the next caller the wrong one.

### Party back-report

[PartyRosterListener](../src/client/java/org/wynnvets/listeners/PartyRosterListener.java) reports the party roster while an anni is within 2 hours either way, an organiser is in the party and `vetsAnniPartyReportEnabled` is on. vets-anni uses it to show that a player has joined their host's party.

- vets-anni forgets a member 90 s after the last observation that listed them, so the client re-sends every 30 s while the conditions hold. That outlasts one lost beat.
- An observation whose names vets-anni can all resolve replaces that leader's roster; one with an unresolved name only adds to it.
- Leaving a party sends nothing. The pairing ends with the next full observation of that party, the 90 s expiry, or the player's own report of another leader.

## 8. Auth

The key is an application-level bearer token: 43 URL-safe base64 characters, issued by dazebot's `/vetsmod` command, stored as `vetsAuthKey` and sent as an `auth` frame. Nothing is attached to the WebSocket upgrade. It is sent on every inbound connect, and at once by `/unlock <key>` when the socket is up.

temporary-server validates it by asking dazebot (`POST /api/auth/introspect`, cached for 60 s, the last answer served during a dazebot outage). The resulting tier decides what chat the socket may send and receive (protocol §1.8 and §2.4):

| Socket | May send | Receives |
|---|---|---|
| `member` | `guild`, `queue` | Every type: those two, `waitlist`, `honourary` and `bridge` (from Discord) |
| `waitlist` | `waitlist` | Every type |
| `honourary` | `honourary` | Every type |
| `other` | Nothing | Nothing |
| Unauthenticated | Any type while the server's `unauth` toggle is on, else nothing | The same |

The server also refuses a `guild` or `queue` line that does not look like Returners guild chat, whoever sends it.

## 9. Error handling

- **WebSocket**: an error is logged and the socket reconnects (§2).
- **On-demand fetchers** end their future in `.exceptionally(...)` with a fallback of their own, such as a red component, `null` or an empty list.
- **Pollers** catch inside their task, keep the last good value and try again at the next tick. There is no other HTTP retry. `PollingService` logs anything that escapes and goes on; only a `VirtualMachineError` ends a schedule.
