---
name: temporary-server Deduplication Engine
description: How temporary-server recognises copies of one guild line — fingerprint, the four matching strategies, nickname aliases, the 35 s window, and the cases it does not handle
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# temporary-server Dedup Engine

Every client running vetsmod sees the same guild chat and relays it, so the server receives one copy per client. `MessageDeduplicator`, in [`app/services/dedup.py`](../../temporary-server/app/services/dedup.py), lets the first copy through and drops the rest.

There is one instance, the module-level `guild_deduplicator`, so its memory and its nickname aliases are shared by every connection.

## Where it applies

`chat/inbound.py` asks `is_duplicate` after validation, sanitising and the Returners gate, and only for `type: "guild"`. A duplicate is acked `{"status": "ok"}` like any accepted line, so a client cannot tell that its copy was dropped.

`queue`, `waitlist` and `honourary` lines skip the check, since only their author sends them. They still register nickname aliases (below). `bridge` lines come from Discord and never pass through here.

## Configuration (`app/constants.py`)

| Constant | Value | Purpose |
|----------|-------|---------|
| `DEDUP_WINDOW_SECONDS` | 35.0 | How long a line is remembered |
| `DEDUP_CLEANUP_INTERVAL_SECONDS` | 60.0 | How often expired entries are pruned |
| `DEDUP_ALIAS_TTL_SECONDS` | 30.0 | Lifetime of a nickname alias; short, because a class switch can change the nickname |
| `DEDUP_MIN_PREFIX_LENGTH` | 20 | Shortest body the **truncation** match (strategy 3) considers |
| `DEDUP_MIN_CROSS_USER_LENGTH` | 20 | Shortest body the cross-user match (strategy 4) considers |

The window is Minecraft's keep-alive timeout (about 30 s) plus a margin: a client lagging further behind than that has been disconnected, so no later copy can arrive. The cost is that a player who really repeats a line within 35 s is heard once.

`app/services/rank_alerts.py` has its own `DEDUP_WINDOW_SECONDS` (60 s) for `rank_change` frames, which is unrelated.

## Fingerprint

`_fingerprint` returns the full fingerprint and, for a line that shares an item, a prefix fingerprint. Both are `{username}\x00{text}`, with the username lowercased and resolved through the alias table.

- **Full:** the message without item glyphs (codepoints from U+F0000 up) and without any whitespace. Dropping whitespace makes copies of one line match however their spaces fell: a client that sends exact text (`exact_text` on `register`) keeps `…/me Then more` where the URL repair for older clients gives `…/meThen more`.
- **A message that is only item glyphs** falls back to its raw text. Otherwise every item a player shared would have the same, empty, fingerprint.
- **Prefix:** the text before the first item glyph, without whitespace, and only when there is some: an empty prefix would match everything that player says.

The two length limits count the message as typed (item glyphs removed, spaces kept), not the fingerprint.

## Matching strategies

`is_duplicate` tries these in order against the lines still inside the window.

1. **Exact:** the same full fingerprint.
2. **Item prefix:** the fingerprint starts with a remembered prefix fingerprint. Older mod clients sent an item line twice, once with the glyphs and once decoded. No minimum length.
3. **Truncation:** same user, and either body is a prefix of the other, both at least 20 characters. Clients don't all rebuild a line Wynncraft wrapped in full.
4. **Cross-user:** another user sent exactly the same body, at least 20 characters. Some clients (a Wynntils from before its nickname pattern was fixed for Wynncraft 2.1) report a player's nickname as the username. A hit registers the alias, so that player's next lines match exactly.

When none matches, the line is remembered and relayed.

## Nickname aliases

An alias maps a nickname to the real username for 30 s. `register_alias` is called by strategy 4 and by `transform_inbound` (`chat/processing.py`), which splits a `real/nick` username on the first `/` and keeps the real name.

## Cleanup

There is no background task. `is_duplicate` prunes expired entries when 60 s have passed since the last prune, so an idle bridge can hold old entries in memory. They never cause a false match, because every match re-checks the age.

## Not handled

- Short lines (under 20 characters) from two usernames are never merged: "ok" from two players is two messages.
- A copy more than 35 s late is a new message.
- Copies that censor a word differently don't match; that would need fuzzy matching.

## When changing it

`tests/test_processing_urls.py` covers the whitespace rule; nothing in `tests/` covers the four strategies on their own. Check at least:

- an exact replay, and the same line from `USER` and `user` (duplicate);
- a decoded copy after an item-glyph one (duplicate), and two different item-only shares (both new);
- one line under a real name and a nickname (duplicate, alias registered), and a short line from two users (both new);
- a repeat more than 35 s later (new).
