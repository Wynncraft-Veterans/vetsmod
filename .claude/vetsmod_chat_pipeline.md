---
name: vetsmod Chat Pipeline
description: How a chat line moves through vetsmod - the ChatLogMixin steps, the rewriters, spoilers and banned characters, relayed lines, the /v and /find dispatchers, vetsmod's private-use ranges, threads and feature gates
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Chat Pipeline — In-Depth Reference

vetsmod reads each system message as it reaches the chat HUD, hides the answers to commands it sent itself, restyles some lines, and shows the chat temporary-server relays over the outbound WebSocket.

## 1. High-level flow

**Incoming (server → client):** `ChatComponent.addServerSystemMessage` or `addClientSystemMessage` → `ChatLogMixin` (§2) → vanilla, unless a suppression or a rewriter cancelled the line. As vanilla stores it (`ChatComponent.addMessage`), `EmoteResolveMixin` turns any pending `:name:` segment of an emote into its glyph (§11). Player chat and disguised chat go to `addPlayerMessage`, which is not hooked: Wynncraft sends its chat as system messages.

**Outbound (user → server):** `ClientPacketListener.sendCommand()` → `GuildChatCommandMixin` HEAD → `GuildChatDispatcher.intercept()` for the prefixes in [vetsmod_commands.md](vetsmod_commands.md) §2's table, `/g`, `/wg` and `/v` among them. `/msg` is not among them.

**Remote push (WebSocket → client):** `V1ApiManager`'s outbound listener → `OutboundDisplayHandler` (§5) → `ChatUtils`, or a rewriter's `tryRewriteOutbound`.

## 2. ChatLogMixin — the system-message hooks

[ChatLogMixin](../src/client/java/org/wynnvets/mixin/client/chat/ChatLogMixin.java)

One `HEAD` handler on both entry points, in this order:

0. Return off Wynncraft or while vetsmod is turned off, and unless this is the HUD's own chat component: `ChatHookGate.shouldRun` skips the copies Wynntils' Chat Tabs add to their own components.
1. `StreamerModeChatDetector.observe(serverText)`, before any logging. `serverText` is `ChatChannels.serverText(message)` (§3), or `null` for a line vetsmod itself is displaying (`LocalChatDispatch.isInternalDispatch()`) and if a Wynntils update breaks the call.
2. `ChatLogger.logMessage`, not for an internal dispatch.
3. `GuildStateManager.processGuildCheckMessage(serverText)`: takes in `/gu stats` output, and hides it when vetsmod asked for it. Given `null`, it only ends a check that has run out of time, as step 4 does.
4. `GuildStateManager.processMessage(serverText)`: takes in a `/gu rank` answer. It runs before the next step, so a hidden answer is still read.
5. Hide that answer when vetsmod asked for it. Whether it did is read before step 4, which may end the check.
6. Hide the feedback on a `/v` fan-out (`DispatchCoordinator.shouldSuppressFeedback`, §9).
7. Hide a `/find` reply (`DispatchCoordinator.shouldSuppressFindResponse`, §9).
8. Stop for an internal dispatch. Otherwise run the rewriters until one returns `true`, which cancels the line:
   1. `EncourageUpdateRewriter`
   2. `StaffGuildAlertRewriter`
   3. `StaffChannelMessageRewriter`
   4. `ServerGuildChatRewriter`
   5. `GuildEmoteRewriter`
   6. `SpoilerRewriter`
9. Count a line left on screen toward the badge dedup (`LocalChatDispatch.countServerLine`, §8).

`SpoilerRewriter` is last because rewriters 4 and 5 decode the spoilers of the lines they rebuild (`GuildLineBody`), and its own path for a spoiler split across fragments loses an item's hover.

## 3. Rewriters and their shared helpers

| Rewriter | Acts on | Shows |
|---|---|---|
| [`EncourageUpdateRewriter`](../src/client/java/org/wynnvets/chat/rewriter/EncourageUpdateRewriter.java) | a staff `/encourage` line, in today's wording or an older build's (§12) | how this client's version compares: rainbow, or obfuscated red when outdated |
| [`StaffGuildAlertRewriter`](../src/client/java/org/wynnvets/chat/rewriter/StaffGuildAlertRewriter.java) | a staff guild line that starts with `‼` (U+203C), as `/a` sends | a purple ALERT line, bold with a further `!` |
| [`StaffChannelMessageRewriter`](../src/client/java/org/wynnvets/chat/rewriter/StaffChannelMessageRewriter.java) | a private message that starts with `🔐`, the `/v` marker | a red staff-channel line |
| [`ServerGuildChatRewriter`](../src/client/java/org/wynnvets/chat/rewriter/ServerGuildChatRewriter.java) | a VETS guild line whose rank has another label, or whose sender is a supporter while `showSupporterGlints` is on | the Steward or Returner pill, or the animated one |
| [`GuildEmoteRewriter`](../src/client/java/org/wynnvets/chat/rewriter/GuildEmoteRewriter.java) | a VETS guild line with an emote that the others left alone | the line with its emotes drawn |
| [`SpoilerRewriter`](../src/client/java/org/wynnvets/chat/rewriter/SpoilerRewriter.java) | any other line with an encoded spoiler | the line with hoverable `[Spoiler]` labels |

What they have in common:

- **Only a known staff member's marker counts.** The first three look the sender up with `StaffRanksPoller.confirmedRankFor`, so the line of a staff member who has just come online stays as it was sent until this client hears of them: at once on an authenticated outbound socket (`staff_online`), else at the next staff poll, every 2 minutes.
- **The channel comes from Wynntils, never from the text.** `GuildChatLine` parses a private message to a staff member as a line from that staff member. `ChatChannels.guildLine` accepts only the guild channel, so nobody can fake a staff alert by private message.
- **The sender's name comes from the hover.** A nicked player's line shows the nickname, so use `NickResolver`, and `NickResolver.flattenComponent` to walk the tree: its style inheritance is pinned by `NickResolverTest`.
- **A rebuilt line goes round again.** It passes Wynntils a second time, so a mention in it chimes twice, and it waits behind the running packet task (§13), so it can land after a later line of the same batch. Bridge forwarding is not affected, because it reads the raw Wynntils event earlier.

Shared helpers:

- [`ChatChannels`](../src/client/java/org/wynnvets/chat/ChatChannels.java): who a line is from. The `/stream`, `/gu stats`, `/gu rank` and `/msg` offline checks read only `serverText`, the text of a line the server itself wrote, so no player can answer them. The `/find` check reads the whole line, from its start.
- [`GuildChatLine`](../src/client/java/org/wynnvets/chat/GuildChatLine.java): splits a guild line into name and body.
- [`GuildLineBody`](../src/client/java/org/wynnvets/chat/GuildLineBody.java): cuts the component tree where the body starts, for the two rewriters that rebuild a guild line.
- [`NickResolver`](../src/client/java/org/wynnvets/chat/NickResolver.java): the real name, and the flattened tree.

## 4. Spoiler PUA codec

[SpoilerCodec](../src/client/java/org/wynnvets/chat/spoiler/SpoilerCodec.java) — uses the same scheme as [temporary-server/app/parsers/spoiler_codec.py](../../temporary-server/app/parsers/spoiler_codec.py), but encodes UTF-16 code units where the Python side encodes code points, strips the banned characters before encoding, and has a stricter decoder (see "Banned characters" below).

- `\uF600` block start, `\uF601` block end
- `\uF602–\uF6FF` = direct 1:1 encoding for chars 0-253 (base = 0xF602)
- `\uF700` = escape for chars ≥ 254, followed by 3 base-254 digits
- Wrapper format for vanilla clients: `[Spoiler: ]` + PUA block

Pipe regex: `\|\|(.+?)\|\|` (non-greedy). Predicates: `containsPipeSpoiler()`, `containsEncodedSpoiler()`.

`SpoilerFormatter.appendWithSpoilers()` renders PUA blocks as green `[Spoiler]` labels with hover text showing decoded content, banned characters dropped. Its `emotes` argument also draws the emotes of the plain text between blocks (§6); a spoiler's hover text never gets them. Gated by `VetsConfigKeys.HANDLE_SPOILERS` (tri-state: null=default=on).

### Banned characters

[BannedChars](../src/client/java/org/wynnvets/chat/BannedChars.java) owns two sets, and this section owns where each is stripped.

- **Hard:** U+00C1, U+E07E, U+E080 and U+E086. Rendering any of them through Wynncraft's resource-pack fonts breaks the client. One constant, with no config or server override; an exemption is a hard-coded, commented change at the call site that needs it.
- **Soft:** `§`, the rank icons U+E014–E025, the banner pieces U+E00E–E011, E070, E07A and E085, the negative-width spaces U+E000, E012, E071, E07F, E087, E088 and U+2064, and the pill letters U+E040–E06F. In player text they spoof Wynncraft's badges, banners and pills. Built components and Wynncraft's own lines use them, so only player-typed text loses them.

| Site | Sets | Why |
|---|---|---|
| `GuildChatDispatcher`'s three relays (`/g` from a waitlister or a queued Returner, `/wg`), on the text after any spoiler encoding (raw when `handleSpoilers` is off), never the rank | both | the line skips Wynncraft's filter, and its local echo skips the server's; a line left blank is dropped silently |
| `GuildChatDispatcher.dispatchStaffChat` (`/v`) | hard | its echo renders locally |
| `SpoilerCodec`'s encoder, before encoding | both | encoded content passes Wynncraft's filter unseen |
| `SpoilerCodec.decodeContent`'s output | both | blocks vetsmod didn't write |
| `OutboundDisplayHandler`, the received `username` and `message` | both; a `bridge` line's `message` loses the hard set only | another player's or a Discord author's text, which an older client or server may not have stripped. A bridge body keeps the soft set because temporary-server lets Discord admins send it on purpose. A name left empty drops the line |
| `MessageBodyFormatter.formatMessageBody` | hard | chat bodies only; names, pills, the MOTD and other server text don't pass through it |

**Decoding** (`SpoilerCodec.decodeContent`) drops more than temporary-server's Python mirror does, so the text vetsmod shows is always a subsequence of what the mirror reads, and the mirror stays a conservative check:

- An escape decodes only when its three digits are in U+F602–U+F6FF and its value is at most U+FFFF. Any other is dropped whole, all four code units, so a hand-written block can produce only what the encoder writes.
- vetsmod's encoder writes a character above U+FFFF as two surrogate escapes, which do decode. So `SpoilerCodec` drops a custom glyph up there (`PillCodec.isCustomGlyph`) and any unpaired surrogate, both before it encodes and after it decodes. Emoji survive.

temporary-server's encoder writes one escape per code point. So a character above U+FFFF in a Discord spoiler, as most emoji are, decodes to nothing, and the rest of the spoiler still decodes. In a block that also held a hard-set character, temporary-server's `strip_banned` cuts that escape to its low 16 bits, and it decodes to some other character.

A spoiler of banned characters alone encodes as an empty block, which Discord shows as `[Spoiler: ]`.

## 5. OutboundDisplayHandler

[OutboundDisplayHandler](../src/client/java/org/wynnvets/chat/OutboundDisplayHandler.java)

`V1ApiManager` hands it every outbound frame except `server_info` and `staff_online`/`staff_offline`. A `warning` frame goes straight to [`WarningFrameRenderer`](../src/client/java/org/wynnvets/chat/WarningFrameRenderer.java), past every gate, since temporary-server sends it only to the warned player's authenticated sockets. Any other frame goes through these steps, and a step that fails drops it:

1. `PRINT_BRIDGE_MESSAGES` is on, and the player is in the audience (`shouldDisplayMessages`).
2. Its UUID is not among the last 200 seen in 10 s.
3. `username` and `message` lose the banned characters (§4). An empty name or a blank message drops the line.
4. It is not a line this player just sent and has already seen echoed (the last 50, for 30 s).
5. It is not a `guild` line for a Returner who is in a world, and so reads it in the game's own channel.
6. A `guild` or `queue` line that is a staff `/encourage` or `‼` alert is shown by that rewriter's `tryRewriteOutbound`.
7. Any other is shown by `ChatUtils.sendHonouraryChatMessage` to an honourary-unlocked viewer, else by `sendGuildChatMessage`.

## 6. The formatting engine

- [`ChatUtils`](../src/client/java/org/wynnvets/chat/ChatUtils.java) builds the lines: vetsmod's own (`sendLocalMessage`, and `sendLocalMessageNewBlock` for the first line of a response), the guild-style ones, and the red `/v` ones. With emotes on, `sendGuildChatMessage` and `sendHonouraryChatMessage` draw them in the body, and in the name draw Unicode emoji only, so a `:name:` in a name stays text. A `/v` line draws them in the body only. The `…WithBody` forms take a finished body and draw none.
- [`MessageBodyFormatter`](../src/client/java/org/wynnvets/chat/MessageBodyFormatter.java) formats a body: banned hard set, the server's wrap markers, spoilers, links and, when its caller asks, emotes. The form without the `emotes` argument never draws them, so the MOTD has none.
- [`LegacyTextParser`](../src/client/java/org/wynnvets/chat/LegacyTextParser.java) builds the MOTD, whose text carries `§` codes.
- [`LocalChatDispatch`](../src/client/java/org/wynnvets/chat/LocalChatDispatch.java) wraps and displays every line vetsmod builds: `dispatchBadged` for a line that needs a badge, `dispatchToChat` for one that has its own or none. Both are safe from any thread, and mark the line as internal so §2 neither logs nor rewrites it.

## 7. PillFormatter

[`PillFormatter`](../src/client/java/org/wynnvets/chat/PillFormatter.java) colours a pill that `PillCodec.encodeRemote` built. A supporter's takes one marker colour for the whole pill, since it is a composite of glyphs that a gradient per character would break, and §10 animates it. It renders in the default font, not `chat/prefix`.

## 8. Prepend (badge dedup)

[Prepend](../src/client/java/org/wynnvets/chat/Prepend.java)

The badge a line opens with. One used again within 18 chat lines shrinks to a compact block marker, as in native guild chat. The server's lines count too, so the full badge returns once 18 lines of any kind have scrolled the last one away. `STAFF_CHANNEL` is deduplicated apart from `GUILD`. A rewriter whose line already carries the server's badge uses `blockIndicatorStyle()` for its wrap markers, which leaves the dedup state alone.

## 9. Dispatcher system (staff chat + /find)

`GuildChatDispatcher` routes the typed commands `GuildChatCommandMixin` hands it ([vetsmod_commands.md](vetsmod_commands.md) §2), on the caller's thread. Only its staff commands come here: `/v` through `dispatchStaffChatWithEligibilityGate`, `/a` and `/encourage` through `executeWithStaffEligibilityGate`.

### DispatchCoordinator
[DispatchCoordinator](../src/client/java/org/wynnvets/chat/dispatcher/DispatchCoordinator.java)

Owns the staff gate and the one thread that sends the `/v` fan-out and the `/find` batches, one command at a time. Its Javadoc has the order, and why a `/v` waits for a running `/find` batch. Once vetsmod stops (`stopped()`: turned off or off Wynncraft), nothing more is sent: the queues are dropped, a `/find` batch's future is cancelled, and no warning shows.

The player who typed the command always hears why it reached nobody, in yellow:

| Notice | When |
|---|---|
| "Message not deliverable (permission verification in progress)" | another staff check is running, or the staff feed doesn't list the player yet |
| "Message not deliverable (permission verification unsuccessful)" | the check failed |
| "Nobody saw your message (nobody here)" | no other staff member is listed, every one was offline, or no `/msg` got a reply |
| "Nobody saw your message (API unreachable)" | the staff feed could not be read for the fan-out |

A reply from the staff feed that is not a 200 with a JSON array throws, so a transport failure never reads as an empty or unlisted feed. Only an entry whose name is a username gets a `/msg` (`PlayerNames.isUsername`), since a space in it would put words in the message, and at most `MAX_RECIPIENTS` (60) do.

### MessageFanoutDispatcher
[MessageFanoutDispatcher](../src/client/java/org/wynnvets/chat/dispatcher/MessageFanoutDispatcher.java)

Sends `/msg <recipient> 🔐<message>` (no space after the lock, `DispatchCoordinator.LOCK_PREFIX`) to every online staff member but the player, and hides the server's feedback on each. `shouldSuppressFeedback`'s Javadoc has the matching rules, which allow for Wynncraft's profanity filter and for Wynntils rewriting coordinates.

| Constant | Value | Meaning |
|---|---|---|
| `SUPPRESSION_WAIT_MS` | 5 s | how long one send waits for its feedback |
| `MAX_DISPATCH_ATTEMPTS` | 3 | sends per recipient, the first included |
| `INTER_SEND_DELAY_MS` | 600 ms | the pause before a retry |
| `SUPPRESSION_TTL_MS` | 15 s | how long after a send its feedback is still hidden |
| `OFFLINE_GUIDANCE_SUPPRESSION_WINDOW_MS` | 4 s | how long the server's follow-up lines to an offline error are hidden |

### FindDispatcher
[FindDispatcher](../src/client/java/org/wynnvets/chat/dispatcher/FindDispatcher.java)

Looks up a batch of names with `/find`, for `WorldListFetcher`, and waits `FIND_RESPONSE_WAIT_MS` (6 s) for each reply. A reply counts only if it opens with the awaited name, since a longer name that ends with it is another player's. The three replies it reads are "currently on server XX##", "currently on a private server" and "not currently online".

## 10. AnimatedChatMixin

[AnimatedChatMixin](../src/client/java/org/wynnvets/mixin/client/chat/AnimatedChatMixin.java)

Wraps each new chat line so its marker colours draw as a moving gradient. [vetsmod_rendering.md](vetsmod_rendering.md) §4 has the handoff, and [vetsmod_mixins.md](vetsmod_mixins.md) the hook.

## 11. Custom fonts / PUA glyphs

| Font | Used for | Glyphs |
|------|----------|--------|
| `chat/prefix` | Guild badge, alerts, block markers | `\uDAFF\uDFFC` (guild badge) |
| `banner/pill` | Server-rendered rank pills | background (aqua) + foreground (dark) composite |
| Spoiler PUA | Encoded spoilers | `\uF600`/`\uF601` delimiters, `\uF602–\uF700` content |
| `vetsmod:emoji` | Unicode emoji in vets lines, with `showEmotes` on | Noto Emoji Bold bitmaps: a single emoji draws as its own codepoints, any other sequence as one stand-in in `U+F000–F3FF`. Falls back to `minecraft:include/unifont` ([vetsmod_emotes.md](vetsmod_emotes.md)) |
| `vetsmod:emote` | vetscord emotes | One codepoint each in `U+F400–F5FF`, no fallback. The font file does not exist until the first custom emote is added |
| `vetsmod:emote_pending` | A known `:name:` token until `EmoteResolver` runs | The token's text plus `U+2060`, drawn as plain `minecraft:default` text with the joiner at zero width |

**The emote range, `U+F000–F5FF`.** A sequence no single codepoint spells (a ZWJ, flag, keycap or tag-flag sequence, or a skin tone standing alone) is drawn as one private-use stand-in, so it advances one glyph like any other. The generator assigns `U+F000–F3FF` in sorted order, and vetscord emotes take `U+F400–F5FF`, written by hand in `emotes.tsv`. They may change between releases, since they are only ever displayed. The rules, the first three pinned by `EmojiTableTest`:

- **Only in displayed lines, inside spans of the two emote fonts.** Never on the wire: bridge forwarding reads the raw Wynntils event before any rewrite, WS lines are display-only, and outbound text is what the player typed. A table row's own sequence never contains private use, and `EmoteScanner` matches only table sequences, so private-use text already in a line is left alone.
- **Planes 15 and 16 are never used.** Arethusa and Wynncraft's spacing glyphs live there.
- **Clear of every codepoint a vetsmod codec reads by value,** since those readers ignore fonts: pills, frames and badges (`U+E000–E088`) and spoilers (`U+F600–F7xx`).
- **wynnmod's codepoints don't matter.** Glyphs are looked up per font, and wynnmod hands its own out at run time from a counter that starts at `U+E000`, so there is nothing fixed to stay clear of.
- **No caller of `PillCodec.isCustomGlyph` or `stripCustomGlyphs` may read a line that holds a stand-in.** The predicate is true for one, so the strip would drop it. Each caller today reads a raw server or socket line, reads only pill or spoiler text, or skips internal dispatch (`ChatChannels.serverText`, `WynntilsEventListener`, `UrlWrapJoiner`).
- **Those skips hold only while no Wynntils build replays a displayed line on a later tick.** `ChatPageDetector` did, for multi-line lines while NPC-dialogue extraction was on (4.0.2), until 4.1.0 (2026-04-04) removed it. If replays return, `WynntilsEventListener.onGuildChat` would take any vets line for guild chat, and relay Discord's own lines back to Discord.

Rank-letter glyphs aren't `chat/prefix`: vetsmod's own pills render in the default font (uppercase `\uE040–\uE059`), and the server's rank pill uses `banner/pill`. See [vetsmod_pua_pills.md](vetsmod_pua_pills.md).

`PillCodec` owns the pill sequences and `isCustomGlyph(int)`, the test for glyph art ([vetsmod_pua_pills.md](vetsmod_pua_pills.md)).

## 12. Regex quick reference

| Pattern | Constant | Purpose |
|---------|-----------|---------|
| `(?<!§)(https?://\S+\|[A-Za-z0-9][A-Za-z0-9-]*(?:\.[A-Za-z0-9][A-Za-z0-9-]*)+/\S*)` | `MessageBodyFormatter.URL_PATTERN` | URL detection (scheme or schemeless) |
| `\|\|(.+?)\|\|` | `SpoilerCodec.PIPE_SPOILER` | Pipe spoilers |
| `.*real\s+(?:user)?name\s+is\s+([A-Za-z0-9_]{1,16})` | `NickResolver.REAL_NAME_PATTERN` | Hover→real name, through the line's last `real name is`: the nickname before it may say it too. Wynntils' Reveal Nicknames rewords the line to `<real>'s nickname is <nick>` (`REVEALED_PATTERN`). A line that reads as both gives no name |
| `/msg\s+([A-Za-z0-9_]{1,16})` | `StaffChannelMessageRewriter.MSG_COMMAND_PATTERN` | Click→recipient |
| `([A-Za-z0-9_]{1,16})\s*$` | `StaffChannelMessageRewriter.USERNAME_AT_END` | Username-at-end |
| `⚠⚠⚠ If you had vetsmod.*` (and the older `⚠⚠⚠ If you are using vetsmod.*`) | `EncourageUpdateRewriter.ENCOURAGE_PATTERN` | Version nag |
| `:name:`, a scan rule rather than a regex | `EmoteScanner.scan` | wynnmod's `EmojiFeature.injectEmojis` rules, so both mods agree on what a token is: a run is scanned only if it has at least two colons, no word boundary is needed, the closing colon of an unknown name opens the next candidate, a found token restarts the search, and `:x::skin-tone-N:` folds into one token. Lookup is case-folded with `Locale.ROOT`, vetscord names before Discord's |
| `.*:\s?` | Wynntils `END_OF_HEADER_PATTERN`, copied in `EmoteFormatterTest` | Where Wynntils' mention and coordinate highlighting stop scanning a line. A pending segment ends in `U+2060`, so it never matches; nor does the text before an emote, whose trailing colon and one space, if it has them, go in a pending segment of their own |
| `^([A-Za-z0-9_]{3,16})(?:\n\|$)` | WynnExtras `HOVER_PLAYER_PATTERN`, copied in `EmoteFormatterTest` (origin/builder 839aeee) | A hover that reads as a player's name opens that player's profile on a click. An emote's hover starts with `:` or `U+`, so it never matches |

## 13. Thread safety

- **Incoming lines** are hooked and rewritten on the render thread.
- **Relayed lines** are built on the outbound socket's delivery thread, the emotes in them included: `WarningFrameRenderer.render`, `tryRewriteOutbound` and `ChatUtils`' senders all run there, and reach chat through `LocalChatDispatch`.
- **`Minecraft.execute`**, which `LocalChatDispatch` uses, runs a task inline only when it is called on the render thread outside any running task. Packet handling is a running task, so a call from it queues, in order.
- **`Prepend`'s state** has no lock. It belongs to the render thread, and `LocalChatDispatch.dispatchBadged` is the way to it.
- **The dispatch thread** sends nothing itself: it queues each command on the render thread and waits on a lock for the chat hook to see the reply.
- **`OutboundDisplayHandler`'s two caches** are each guarded by their own lock.
- **`EmojiTable`** may first load on any thread, and is immutable once loaded.

## 14. Feature gates

- `PRINT_BRIDGE_MESSAGES` — display of all WebSocket-relayed chat, not only bridge; server-pushed `warning` frames bypass it (default true)
- `SHOW_SUPPORTER_GLINTS` — enable animated gradient pill (default true)
- `HANDLE_SPOILERS` — tri-state: null=default(on)/true/false
- `SHOW_EMOTES` — emoji and `:shortcodes:` drawn in Noto Emoji in vets lines (default true). Every call site asks `EmoteGate.applies()`, which also needs `GuildStateManager.isUnlocked()`, as it builds the line, so a toggle needs no reload and lines already in chat keep how they were drawn. The call sites:
  - `ChatUtils`' `sendGuildChatMessage`, `sendHonouraryChatMessage` and `sendGuildChatMessageRed`;
  - `StaffGuildAlertRewriter`, for a native line only in VETS' own guild chat (`isVetsGuildChat()`);
  - `ServerGuildChatRewriter` and `GuildEmoteRewriter`, for a line `ChatChannels.isGuild` says is guild chat.

  Every other line never gets emotes: local, shout, party, private and pet chat, another guild's chat, the MOTD, and `SpoilerRewriter`'s lines. `EmoteResolveMixin` asks `enabledOnWynncraft()` and `EmoteFormatter.emittedAny()` instead.
