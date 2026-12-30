---
name: vetsmod Guild / Unlock / Staff-Rank System
description: GuildStateManager facade and GuildLifecycle (world join, disconnect reset) — GuildChecker (/gu stats, 3-day TTL), StaffRankChecker (/gu rank, 24h TTL), UnlockManager (vetsmod /unlock <key> bearer auth), SessionAuthWarning
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Guild State System

How vetsmod knows the player's guild, tier and staff status, and what it does when one of them changes.

| Class | Owns |
|-------|------|
| [GuildStateManager](../src/client/java/org/wynnvets/guild/GuildStateManager.java) | The facade other packages call |
| [GuildLifecycle](../src/client/java/org/wynnvets/guild/GuildLifecycle.java) | What happens on a world join, a guild join or leave, and a disconnect |
| [GuildChecker](../src/client/java/org/wynnvets/guild/GuildChecker.java) | Guild membership from `/gu stats` (§2) |
| [StaffRankChecker](../src/client/java/org/wynnvets/guild/StaffRankChecker.java) | Captain or above, from `/gu rank` (§3) |
| [LastKnownRank](../src/client/java/org/wynnvets/guild/LastKnownRank.java) | The rank Wynntils last knew (§1) |
| [UnlockManager](../src/client/java/org/wynnvets/guild/UnlockManager.java) | The `/unlock` key and the tier it authenticated with (§4) |
| [ReturnersReauth](../src/client/java/org/wynnvets/guild/ReturnersReauth.java) | Re-sending the key after joining Returners mid-session (§4) |
| [SessionAuthWarning](../src/client/java/org/wynnvets/guild/SessionAuthWarning.java) | The once-per-session warning about a missing or rejected key (§5) |
| [WorldJoinAnnouncer](../src/client/java/org/wynnvets/guild/WorldJoinAnnouncer.java) | The MOTD and anni countdown printed on a world join |

## 1. GuildStateManager facade

Three questions decide most feature gates:

- **Which guild?** `isReturners()` and `isGuildless()` believe a valid `/gu stats` result first, then Wynntils' live guild data. While neither has an answer, `isReturners()` is false and `isGuildless()` is true.
- **Which tier?** `isWaitlistUnlocked()` and `isHonouraryUnlocked()` are true only after the key authenticated with that tier on this connection.
- **Staff?** `isConfirmedStaff()` is the server's word, true for a strategist, chief or owner but not a captain, and gates anything that acts on another member. `isStaff()` is the cached `/gu rank` answer, captain or above, and gates convenience only.

[vetsmod_commands.md](vetsmod_commands.md) §1 has the gate each command uses.

### The rank on a queued Returner's line

The server refuses a queued player's `/g` line without a guild rank, and Wynntils may have none. It reads the rank from the character menu on a world join, so a player who queues straight from the hub has no rank yet. The scan also fails when another menu is still open (`Another container screen is already open` in the log), and Wynntils does not repeat it for the same character.

`relayRank()` therefore takes the first of: Wynntils' rank, the staff rank the server confirmed, and `LastKnownRank`, which is stored when the scan lands after the first world join of a launch, and on joining the guild. It only picks the label on the line, so an old rank does no harm there. With none of the three, the line is not sent and a red one says why.

### Presence registration and its retraction

A `register` frame puts the player in the server's presence list (`!list`, `/v1/outbound/list`). The tier is `guild` for a Returner, else `honourary` for an honourary unlock, else `waitlist` for a guildless player with a waitlist unlock, else none.

`sendRegistrationIfReady()` registers a player who qualifies and never retracts, because at world join "does not qualify" and "guild not known yet" look the same. `reconcileRegistration(definitive, reason)` retracts, and only these events call it:

| Event | `definitive` | What it retracts |
|-------|--------------|------------------|
| Guild left | yes | Any registration the player no longer qualifies for |
| Guild joined | yes | A waitlister's, when they joined another guild |
| `/gu stats` check finished | if it found another guild or none | A member's who was kicked while offline, which fires no leave event |
| Wynntils named another guild than the stored result | yes | The `guild` one that result caused |
| Auth ack or failure | no | A waitlist or honourary one whose tier is gone |

Without `definitive` a `guild` registration stays, since an unknown guild is not a lost one.

### Guild membership flow on world join

1. A stored `/gu stats` result that cannot be this player's is forgotten first, or an alt in another guild would register as Returners. The result is kept per install, so it names the account that made it. A `RETURNERS` result also goes when Wynntils names another guild.
2. MOTD, anni countdown, staff check if due, registration, session warning.
3. About 5 s later, a fresh `/gu stats` check, while `moreReliableGuildCheck` is on (the default).
4. If Wynntils reports no guild yet, a poll every 2 s from 3 s on, three times, for its scan to land. A `/gu stats` result that agrees with the scan is kept.

A quick world hop runs only the latest join's check and poll.

## 2. GuildChecker

Sends `/gu stats` through Wynntils' command queue and hides its output. The guild's name is on a line of its own, so the last unrecognised short line counts as the name once a line starting with `Guild Since:` follows it. `You must be in a guild` means guildless.

| Result | Stored as |
|-------|----------------|
| `UNKNOWN` (unreadable answer) | 0 |
| `RETURNERS` | 1 |
| `OTHER_GUILD` | 2 |
| `GUILDLESS` | 3 |

A result is valid for 3 days. A check with no answer within 10 s stores nothing. Wynntils' guild join and leave events clear the stored result.

## 3. StaffRankChecker

Sends `/gu rank` with no arguments once a day. Wynncraft's reply gives the rank away:

| Reply | Meaning |
|-------|---------|
| `Invalid arguments, try: … rank [name] [rank]` | Captain or above |
| `You must be a … captain … to use this command` | Below captain |
| `You must be in a guild to use this.` | No guild |

- A check with no answer within 10 s keeps the stored flag and still counts as the day's check.
- Leaving the guild, or a `GUILDLESS` result, clears the flag and makes the next check due at once. A steward cleared by mistake gets it back when their next `/v` forces a check.
- The flag does not say which guild it was for. A player now in another guild keeps it until the next check, which is why `/wv list world` also requires `isReturners()`.

## 4. UnlockManager

`/unlock <key>` stores the key and sends it at once if the socket is up; otherwise it goes out on the next connect. The key is checked locally only for its length (32 to 200) and characters, to catch a bad paste.

**What the player sees.**

- **Success**: `Authentication verified - tier: <tier>`, in green. The answer to `/unlock` goes to chat, because Wynncraft redraws the action bar at once. Otherwise the line shows only while `printSuccessfulAuth` is on, in the action bar, or in chat while a screen is open; [vetsmod_config.md](vetsmod_config.md)'s `printSuccessfulAuth` row says how that setting turns itself off and on. The answer to a key typed off Wynncraft comes at the next Wynncraft join.
- **Failure**: a red `Authentication failed: <reason>.` line in chat that suggests `~vetsmod` in #bot-commands.

**Re-auth on joining Returners.** temporary-server fixes a session's tier when it handles the auth frame, so a waitlister who joins Returners would keep the waitlist tier until the next connection, and the server would refuse their world-queue `/g`. `ReturnersReauth` sends the key again at the join, and once more 330 s later, because dazebot grants the member role within 2 to 5 minutes. Only the first attempt hides a transient failure. Until 30 s after the retry, `/gu invite` tells such a player to try again in a moment instead of that they are not authenticated.

**A leaked key** is replaced by staff with dazebot's `/change rotate key <target>`; users cannot rotate their own. The old key fails at the next connect, up to 60 s late because of temporary-server's cache, and the player is told to `/unlock` again.

## 5. SessionAuthWarning

Once per session, about 5 s after the first world join:

| Case | Player | Warning |
|------|--------|---------|
| 1 | Authenticated | None |
| 2 | Stored key, rejected by the server | Red: the key was rejected, get a new one |
| 2 | Stored key, socket down | Yellow: couldn't reach the vets API to verify it |
| 2 | Stored key, no verdict yet | None: the auth reply prints its own line |
| 3 | In Returners, no key, server allows unauthenticated chat | Yellow: chat works for now, `/unlock` soon |
| 3 | In Returners, no key, server does not allow it | Red: no vets chat until `/unlock` |
| 4 | Not in Returners, no key | None |

Whether the server allows unauthenticated chat comes from `server_info`'s `unauth_enabled`, and counts as yes until that frame arrives.

## 6. Tier-to-protocol mapping

| Auth tier | Register `tier` / `ws_tier` | What grants it |
|-------------------------------|-------------------------------|----------------|
| `member` | `guild` | dazebot's Member role, which a linked player in Returners gets |
| `waitlist` | `waitlist` | WAITLISTED Discord role, or a row in dazebot's waitlist |
| `honourary` | `honourary` | HONOURARY Discord role |
| `other` | none: no chat channel | Anything else (linked but no matching role, or blocklisted) |

dazebot works the tier out from the member's live roles each time temporary-server asks about the key (`resolve_tier()` in `lib/staff/verify_keys.py`), or repeats the tier stored with the key when it cannot find the member. A changed role therefore reaches a session at its next `auth` frame, and only after temporary-server's 60 s cache has let go of the old answer. An authenticated session keeps its tier until then.

## 7. Persistence summary

Everything that outlives a session is in `config.json`: the `/gu stats` result with its time and account, the staff flag with its time, the last known rank with its account, the key, and the last tier and time it verified. [vetsmod_config.md](vetsmod_config.md) §1 lists the keys.

## 8. Edge cases

- **A Returner with no key** can chat while the server's `unauth` toggle is on. With it off, their chat frames are rejected.
- **`/wv debug trigger forceChecks`** prints diagnostics and runs both checks again. It clears neither stored result and does not re-authenticate.
