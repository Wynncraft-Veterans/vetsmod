---
name: vetsmod Chat Pipeline
description: Complete chat pipeline — ChatLogMixin hook, rewriter chain (GuildEmoteRewriter included), dispatcher system, OutboundDisplayHandler, PillFormatter, SpoilerCodec, the emote fonts and PUA range, state/caches
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Chat Pipeline — In-Depth Reference

The vetsmod chat system is a multi-stage pipeline that intercepts each chat message that reaches `ChatComponent.addServerSystemMessage(Component)` or `addClientSystemMessage(Component)` (the two system-message entry points; player chat and disguised chat go to `addPlayerMessage` instead, which is not hooked; the hook runs once, on the HUD component (`minecraft.gui.hud.chat`), and Wynntils' Chat Tabs' per-tab re-adds are skipped by `ChatHookGate`), classifies it, suppresses mod-initiated echoes, rewrites through a chain, and dispatches formatted output. It is coupled to an outbound WebSocket handler for server-pushed messages, a dispatcher system for staff fanout, and a PUA-based spoiler codec.

## 1. High-level flow

**Incoming (server → client):** vanilla `ChatComponent.addServerSystemMessage(Component)` or `addClientSystemMessage(Component)` (a `ClientboundPlayerChatPacket` and disguised chat reach `addPlayerMessage` instead, never these; the hook runs once, on the HUD component (`minecraft.gui.hud.chat`), and Wynntils' Chat Tabs' per-tab re-adds are skipped by `ChatHookGate`) → `ChatLogMixin` HEAD → `ChatHookGate` → streamer-mode observation → log → guild state detection → suppression checks (/gu stats, /gu rank, /v, /find) → rewriter chain → fall through to vanilla (or cancelled if a rewriter consumed it). Then, as vanilla stores the line (`ChatComponent.addMessage`), `EmoteResolveMixin` turns any pending `:name:` segment of `/wv extras emotes` into its glyph (§11).

**Outbound (user → server):** `ClientPacketListener.sendCommand()` → `GuildChatCommandMixin` HEAD → `GuildChatDispatcher.intercept()` for the prefixes in [vetsmod_commands.md](vetsmod_commands.md) §2's table, `/g`, `/wg` and `/v` among them. `/msg` is not among them.

**Remote push (WebSocket → client):** `V1ApiManager` outbound listener → `OutboundDisplayHandler.onOutboundMessage()` → display gates, UUID dedup, self suppression, Returners' own `guild` frames dropped outside a queue → `ChatUtils.sendHonouraryChatMessage()` when this client is honourary-unlocked, else `ChatUtils.sendGuildChatMessage()`. A `warning` frame branches off to `WarningFrameRenderer` before the gates (it arrives only on an authenticated outbound socket, a confirmed member tier), and a staff `/encourage` broadcast to `EncourageUpdateRewriter` or a staff `‼` alert to `StaffGuildAlertRewriter` after them; `bridge` frames are only recorded here, for `WynntilsEventListener`'s echo check. Full order in §5. With `/wv extras emotes` on, those senders draw each line's emoji and `:name:` tokens through the formatter's `emotes` flag (§6).

## 2. ChatLogMixin — the system-message hooks

[ChatLogMixin](../src/client/java/org/wynnvets/mixin/client/chat/ChatLogMixin.java)

`@Mixin(ChatComponent.class) @Inject(method={"addServerSystemMessage(Component)", "addClientSystemMessage(Component)"}, at=@At("HEAD"), cancellable=true, require=2)` — one handler on both entry points; runs in order:

0. `ServerConnectionListener.onWynncraft()`, then `ChatHookGate.shouldRun(this, message)` — returns early off Wynncraft, and unless `this` is the HUD component (`Minecraft.gui.hud.getChat()`; fails open when that is null). The mixin targets the class, so every `ChatComponent` carries the hook; with Wynntils' Chat Tabs on (its default), `minecraft.gui.hud.chat` is Wynntils' `WrappingChatComponent`, which forwards each message to the hidden vanilla component and then calls `addClientSystemMessage` on each matching tab's own `ChatComponent`. Without the gate the hook ran once on the HUD component and once per matching tab. A rewriter's cancel plus its `LocalChatDispatch` re-display (through `player.sendSystemMessage`) re-enters through the HUD component with the internal-dispatch flag set, so the primary pass still sees every line. Known cost: player chat and disguised chat (`addPlayerMessage`) are not hooked, and with Chat Tabs on they reach the hook only through the tab components' `addClientSystemMessage`, where the gate skips them; Wynncraft sends its chat as system messages. Diagnostic: under `/wv debug true` each call logs one `chat hook: primary pass (self=<class>@<hash>, line@<hash>, primary=<n> skipped=<m>): <first 40 chars>` or `chat hook: skipped re-add (...)` line; the shared `line@` hash and the running counters show one primary pass per line and one skipped re-add per receiving tab
1. `serverText` = `ChatChannels.serverText(message)`, or `null` for an internal dispatch, then `StreamerModeChatDetector.observe(serverText)` — runs first, before any logging
2. `ChatLogger.logMessage(...)` unless `LocalChatDispatch.isInternalDispatch()` is true (the `INTERNAL_CHAT_DISPATCH` ThreadLocal is private to `LocalChatDispatch`; the mixin reads it through that accessor)
3. `GuildStateManager.processGuildCheckMessage(serverText)`, unless it is `null` (pulls `/gu stats` responses out of chat)
4. Compute `isStaffRankCheck` = `GuildStateManager.isProcessingModStaffRankCheck()` AND `serverText` looks like a staff-rank-check response
5. `GuildStateManager.processMessage(serverText)` — unconditional, and it runs *before* the suppression below, so a suppressed rank-check line is still processed
6. Suppress if `isStaffRankCheck`
7. Suppress via `DispatchCoordinator.shouldSuppressFeedback(messageString, serverText)` (`/v` echo, and an offline error, which only `serverText` can be)
8. Suppress via `DispatchCoordinator.shouldSuppressFindResponse()` (`/find` result)
9. Rewriter chain (only when NOT internally dispatched):
   1. `EncourageUpdateRewriter.tryRewrite()`
   2. `StaffGuildAlertRewriter.tryRewrite()`
   3. `StaffChannelMessageRewriter.tryRewrite()`
   4. `ServerGuildChatRewriter.tryRewrite()`
   5. `GuildEmoteRewriter.tryRewrite()`
   6. `SpoilerRewriter.tryRewrite()`
10. A line no step cancelled reaches the end of the pass and is counted toward the `Prepend` badge dedup: `LocalChatDispatch.countServerLine(message)` (§8). It skips a line seen while `isInternalDispatch()` is set (that one was counted by its dispatch), and a line that was cancelled and re-displayed is counted once, by the re-display

Each rewriter returns `true` to cancel the vanilla event (consumed). `SpoilerRewriter` runs last on purpose: the two rewriters before it that rebuild a guild line (4 and 5) already decode its spoilers, through `GuildLineBody` and `MessageBodyFormatter.formatMessageBody`.

`WarningFrameRenderer` is not part of this chain: `OutboundDisplayHandler` calls it for server-pushed `warning` frames (§5).

## 3. Rewriters and their shared helpers

### EncourageUpdateRewriter
[EncourageUpdateRewriter](../src/client/java/org/wynnvets/chat/rewriter/EncourageUpdateRewriter.java)

Pattern: `⚠⚠⚠ If you had vetsmod, you would see a rainbow! For more info, use ~vetsmod in #bot-commands on vetscord. (v([0-9]+(?:\.[0-9]+)*)) ⚠⚠⚠`.
The earlier wording, `⚠⚠⚠ If you are using vetsmod, it's outdated (current version ([0-9]+(?:\.[0-9]+)*)) ⚠⚠⚠`, is still matched (`LEGACY_ENCOURAGE_PATTERN`), because staff on older builds still send it.
`tryRewrite()` considers only a guild line (`ChatChannels.guildLine`); `tryRewriteOutbound()` takes a relayed `guild` or `queue` frame (§5), which is how honourary and waitlist viewers and a queued Returner get the result, in the honourary styling when this client is honourary-unlocked. Parses staff-broadcast version, compares to local; outdated → obfuscated red; up-to-date → rainbow. It rewrites only a sender `StaffRanksPoller.confirmedRankFor` knows (the whole name, then each `/`-separated part), and the same lookup labels the remote pill, through `RankDisplayMap.displayFor`.

### StaffGuildAlertRewriter
[StaffGuildAlertRewriter](../src/client/java/org/wynnvets/chat/rewriter/StaffGuildAlertRewriter.java)

`tryRewrite()` considers only a guild line (`ChatChannels.guildLine`): a private message parses as its receiver's, so without that check any player could PM a staff member an alert that passed as the staff member's own. Triggers on a `‼` (U+203C) prefix from a sender `StaffRanksPoller.confirmedRankFor` knows as staff. Builds purple shout prefix + "ALERT" pill + body; the body is bold when a further `!` follows the prefix. Has `tryRewrite()` for in-game Component and `tryRewriteOutbound()` for WebSocket JSON. Resolves real usernames from hover text "X's real name is Y".

### StaffChannelMessageRewriter
[StaffChannelMessageRewriter](../src/client/java/org/wynnvets/chat/rewriter/StaffChannelMessageRewriter.java)

Triggers on `🔐` lock prefix in private messages (the `/v` fan-out marker).
Extracts sender from: click event (`/msg <name>`), hover text (via `NickResolver.flattenComponent` + `realUsernameFromHover`), or username regex at end. Displays via `ChatUtils.sendStaffChannelMessage()` only when `StaffRanksPoller.confirmedRankFor` knows the sender as staff (the sender's own echo is cancelled instead); a lock-prefixed message from anyone else returns `false` and shows as the plain private message it is (except under `/stream`, which drops every lock-prefixed message before the sender check), so a staff member who has just come online reads that way until the next staff poll.

### ServerGuildChatRewriter
[ServerGuildChatRewriter](../src/client/java/org/wynnvets/chat/rewriter/ServerGuildChatRewriter.java)

Rewrites VETS guild chat lines (gated on `GuildStateManager.isVetsGuildChat()`) whose sender's raw rank pill maps to a different display label (`RankDisplayMap.displayFor`), or whose sender is a supporter (via `SupportersPoller.isSupporter()`) while `showSupporterGlints` is on. The supporter path without a remap re-renders with animated gradient pill: flattens the component tree through `NickResolver.flattenComponent`, keeps the leaves whose resolved style uses the `banner/pill` font, marks background glyphs with animation sentinel color (replaced at render time by `AnimatedChatMixin`), preserves dark letters. Which span carries the font is what that selection turns on, so the inheritance direction is pinned in `NickResolverTest`, not assumed. The body comes from `GuildLineBody.extract` (below), with emotes when `ExtrasEmotes.applies()` and `ChatChannels.isGuild(component)`.

### GuildEmoteRewriter
[GuildEmoteRewriter](../src/client/java/org/wynnvets/chat/rewriter/GuildEmoteRewriter.java)

Draws the emotes of `/wv extras emotes` ([vetsmod_extras.md](vetsmod_extras.md) "The emotes") in a VETS guild line the rewriters before it left as the server sent it: a Recruit's, an unknown rank's, a supporter's while glints are off, the player's own `/g` echo, and a line with a spoiler. `tryRewrite(component, messageString)` returns `false` at the first check that fails, in this order: `ExtrasEmotes.applies()` and `GuildStateManager.isVetsGuildChat()`; `GuildChatLine.parseServerLine` is not null; `EmoteFormatter.containsEmote(body)`; `ChatChannels.isGuild(component)`. The cheap string checks come first, so a line with no emote never reaches the channel lookup.

It cuts the line at `parseServerLine`'s `bodyCharStart`. The header is kept fragment by fragment (`GuildLineBody.header`), so the name keeps its nick hover and Wynntils still reads the line as guild chat. The body is `GuildLineBody.extract(…, GuildLineBody.baseStyle(…, ChatUtils.RANK_STYLE), true)`: the server's body colour: the one style the body's plain fragments share, or `RANK_STYLE` when they differ (by then Wynntils' mention highlighting has split the player's name out in its own colour, and it highlights the name anew when the rebuilt line passes it again), interactive fragments such as an item share kept, server continuations stripped, spoilers decoded. A line with a spoiler and an emote therefore never reaches `SpoilerRewriter`, whose path across fragments drops an item's hover. The result goes out through `LocalChatDispatch.dispatchToChat(line, Prepend.GUILD.blockIndicatorStyle())`, which gives the wrap markers the guild badge's style and adds no badge of its own, since the line already has the server's.

Two trade-offs, both shared by `ServerGuildChatRewriter`'s lines: the re-dispatch passes Wynntils again, so a mention in the line chimes twice, and `LocalChatDispatch`'s `execute` from inside a packet's task queues (§13), so the line can land after a later line of the same batch. Bridge forwarding is unaffected, because it reads the raw Wynntils event earlier.

### GuildLineBody
[GuildLineBody](../src/client/java/org/wynnvets/chat/GuildLineBody.java)

A native guild line cut where its body starts, for the two rewriters that rebuild one, `ServerGuildChatRewriter` and `GuildEmoteRewriter`. Each method flattens the line through `NickResolver.flattenComponent` and splits the fragment the offset falls inside. `header(root, bodyCharStart)` is the fragments before the body, each in its own resolved style; `baseStyle(root, bodyCharStart, fallback)` is the one style the body's fragments that are neither interactive nor wrap structure share, else the fallback; `extract(root, bodyCharStart, defaultStyle, emotes)` is the body, with click and hover fragments kept and the rest through `MessageBodyFormatter.formatMessageBody(…, emotes)` (§6). `extract` is the old private `ServerGuildChatRewriter.extractBodyComponent`, moved here with the `emotes` parameter; it keeps a hover fragment that holds a newline and a marker verbatim, as it always did.

### SpoilerRewriter
[SpoilerRewriter](../src/client/java/org/wynnvets/chat/rewriter/SpoilerRewriter.java)

Flattens through `NickResolver.flattenComponent`, then takes one of two paths: fast (single fragment contains complete PUA spoiler block) or cross-fragment (spans fragments / server-wrapped). Cross-fragment path preserves pill+name+colon prefix, accumulates body, processes through `MessageBodyFormatter.formatMessageBody()` which strips continuation markers.

### GuildChatLine
[GuildChatLine](../src/client/java/org/wynnvets/chat/GuildChatLine.java)

Splits `<rank pill glyphs> <display name>: <body>`. One shared header scan —
find the last custom-font glyph before the first colon, the trimmed run up to
the colon is the name — and two public entry points over it:

| | `parse` | `parseServerLine` |
|---|---|---|
| callers | `EncourageUpdateRewriter`, `StaffGuildAlertRewriter` | `ServerGuildChatRewriter` |
| `null` input | returns `null` | not accepted: its one caller never passes `null` |
| the body | trimmed substring | char offset the caller slices |
| rank indicator | discarded | returned, carries the pill |
| after the colon | `trim()`, so `<= U+0020` at both ends — not `strip()` | past literal `' '` only, leading only |

The last three differences are deliberate, not drift, and the class Javadoc carries
the same table. `ServerGuildChatRewriter` rebuilds its line from the original
`Component` tree, so it needs an offset that still lines up with the tree's own
character positions — which a trimmed substring cannot give it. Pinned by
`GuildChatLineTest`; the body-offset row only shows up when the character after
the colon is a tab or a newline.

Neither parser tells the channels apart: both accept any line with a glyph before
its first colon, and every channel's badge is one. A caller that trusts the parsed
name as the sender's reads the line through `ChatChannels.guildLine`.

### ChatChannels
[ChatChannels](../src/client/java/org/wynnvets/chat/ChatChannels.java)

Who a line is from, by the channel Wynntils says it came through
(`Handlers.Chat.getRecipientType`). `guildLine(line, text)` is `GuildChatLine.parse` for a
line from the guild channel, with the sender's real name (`NickResolver`), and `null` for
any other; the two rewriters above read their lines with it. `isGuild(line)` is the channel test alone, public, and what `guildLine` asks: a line `GuildChatLine` can parse is not proof of guild chat, so the emote call sites in `ServerGuildChatRewriter` and `GuildEmoteRewriter` ask it too. `serverText(line)` is the
text of a line the server itself wrote, without badge, glyph art and formatting, or `null`
for a line of glyph art alone and for a line in a channel whose text players choose that
has a name and a colon (`GLOBAL`, `LOCAL`, `GUILD`, `PARTY`, `PRIVATE`, `SHOUT`, `PETS`).
The streamer,
`/gu stats`, `/gu rank` and `/msg` offline checks read only that, so no player can answer
them. (The `/find` check reads the whole line, from its start.)

### NickResolver
[NickResolver](../src/client/java/org/wynnvets/chat/NickResolver.java)

The repo's real-name and component-flattening authority. **Six** rewriters call
it and none keeps a copy: all of §3's six. Three reach `flattenComponent`
directly (`ServerGuildChatRewriter`, `SpoilerRewriter`,
`StaffChannelMessageRewriter`) and `GuildEmoteRewriter` does through
`GuildLineBody`; the other two arrive through `realUsernameOrFallback`.

- `realUsernameOrFallback(root, fallback)` — the first hover that gives a real
  name wins, else the fallback. `EncourageUpdateRewriter`,
  `StaffGuildAlertRewriter`, `ServerGuildChatRewriter`.
- `realUsernameFromHover(hover)` — the same match against one hover.
  `StaffChannelMessageRewriter`, which walks the tree itself because it wants
  the click event too.
- `realNameSpanStyleOrFallback(root, fallback)` — the *style* of that span, so a
  rebuilt name span keeps the nick's italic, colour and hover.
- `flattenComponent(component, inherited, out)` — the tree walk, into
  `FlatPart(text, style)`. Resolution is `child.applyTo(inherited)`: child fields
  win, the ancestor fills gaps.

That orientation is load bearing in two directions and both are pinned in
`NickResolverTest`. A hover on an ancestor must not mask a `"real name is …"`
hover on a descendant. And a span with no font of its own must inherit one, or
`ServerGuildChatRewriter` selects no pill fragments at all.

This walk itself was never wrong. What was wrong was
`EncourageUpdateRewriter`'s **private copy** of it, which had receiver and
argument swapped — that is what made a nicked staff sender fail the staff gate,
and it affected only that one rewriter. The copy is gone.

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
| `OutboundDisplayHandler`, the received `username` and `message` | both; a `bridge` line's `message` loses the hard set only | another player's or a Discord author's text, from a client or server that may not strip it. A temporary-server from `d17643f` on strips the soft set from game-originated lines and from non-admin Discord text, and lets Discord admins send it on purpose, so a bridge body keeps it; an older server leaves it in game-originated lines, which is why this site still strips both sets itself. No Minecraft name can hold either set, and a Discord name loses only characters that would break or spoof the render; a name left empty drops the line |
| `MessageBodyFormatter.formatMessageBody` | hard | chat bodies only; names, pills, the MOTD and other server text don't pass through it |

`decodeContent` decodes an escape only when its three digits are in U+F602–U+F6FF and its value is at most U+FFFF; any other escape is dropped whole, all four code units, so a hand-written block can produce only what the encoder writes. The range and value checks make it stricter than temporary-server's Python mirror, which still decodes as clients before this change did. A newer client's decoded text is always a subsequence of what the old decoder gives, so the mirror stays a conservative check. temporary-server's encoder writes one escape per code point, so a character above U+FFFF in a Discord spoiler (most emoji) arrives as one escape above U+FFFF and decodes to nothing, while the rest of the spoiler still decodes. The exception is a block temporary-server's `strip_banned` re-encoded because it also held a hard-set character: that cuts the escape to its low 16 bits, so it decodes to a BMP character. vetsmod's own encoder writes a supplementary character as two surrogate escapes, which do decode, so both sides also drop a supplementary custom glyph (`PillCodec.isCustomGlyph`: private use, or unassigned in planes 4 to 13, where Wynncraft's markers live) and any unpaired surrogate; emoji survive, one newer than the JDK's Unicode included. Dropping more keeps the decoded text a subsequence of the mirror's. A spoiler whose content is all banned characters encodes as an empty block, which Discord shows as `[Spoiler: ]`.

## 5. OutboundDisplayHandler

[OutboundDisplayHandler](../src/client/java/org/wynnvets/chat/OutboundDisplayHandler.java)

Receives the outbound frames `V1ApiManager` fans out to its outbound listeners. It is one of them, and `V1ApiManager` routes `server_info` and `staff_online`/`staff_offline` away before the fan-out.

State:
- `pendingSelfMessages` Deque (max 50, 30s TTL) — echo-suppress messages user just sent
- `recentBridgeMessages` Deque (max 200, 10s TTL) — bridge-echo dedup via normalized-text compare (strips whitespace and every `PillCodec.isCustomGlyph` codepoint)
- `recentUuids` LinkedHashMap (max 200, 10s TTL) — UUID-based dedup

Flow: a `warning` frame → `WarningFrameRenderer.render`, skipping every step after it (it arrives only on an authenticated outbound socket; a player with no key, or tier `other`, never gets one). Any other frame → `PRINT_BRIDGE_MESSAGES` gate → audience gate (`shouldDisplayMessages`) → UUID dedup → `username` and `message` lose the banned sets (§4; a `bridge` line's `message` only the hard set) → dropped if `username` is empty or `message` is blank → self suppression → Returners' `guild` frames dropped unless queued → `bridge` frames recorded for `WynntilsEventListener.onGuildChat`'s echo check (`wasBridgeEcho`) → for a `guild` or `queue` frame, a staff `/encourage` broadcast via `EncourageUpdateRewriter.tryRewriteOutbound`, then a staff `‼` alert via `StaffGuildAlertRewriter.tryRewriteOutbound` → otherwise display via `ChatUtils.sendHonouraryChatMessage()` (honourary-unlocked viewer) or `ChatUtils.sendGuildChatMessage()`.

## 6. The formatting engine

### ChatUtils

[ChatUtils](../src/client/java/org/wynnvets/chat/ChatUtils.java)

Key methods:
- `sendLocalMessage(Component)` / `sendLocalMessage(Component, Prepend)` / `sendLocalMessageNewBlock(Component)` — a badged line; this and every guild-style sender below pass their `Prepend` to `LocalChatDispatch.dispatchBadged()`, which chooses the badge on the render thread
- `beginNewBlock()` — queues `Prepend.resetDedup()` on the render thread (`McUtils.mc().execute`), so the next badge is the full one and the reset stays in order with the dispatches queued after it; `CheckReportRenderer` and `CautionCommands` call it at the start of a response
- `clickSuggest(text, suggestion, hover, color)` — a button that fills the chat box, for the player to send with Enter
- `sendGuildChatMessage()` — `<badge> <pill> <username>: <body>`; with `ExtrasEmotes.applies()` the body draws its emotes, and the name its Unicode emoji only (a `:name:` in a name stays text), and `sendHonouraryChatMessage()` does the same
- `sendGuildChatMessageWithBody()` / `sendHonouraryChatMessageWithBody()` — the same two lines around a pre-built body component, for `EncourageUpdateRewriter`; no emotes. All four build their line in the private `sendGuildStyleLine()`
- `sendGuildChatMessageRed()` — red guild-chat styling with the `Prepend.STAFF_CHANNEL` badge; reached only through `sendStaffChannelMessage()` (the `/v` staff-channel look); its body draws emotes under the same gate, its name never does
- `sendStaffChannelMessage()` — staff-style with special pill

Styles: `RANK_STYLE` = aqua, `NAME_STYLE` = dark aqua, `ADMIN_RANK_STYLE` = red.

### MessageBodyFormatter

[MessageBodyFormatter](../src/client/java/org/wynnvets/chat/MessageBodyFormatter.java) formats a message body for the senders above and for the rewriters that rebuild a server line.

Key methods (`stripServerContinuations` is a helper, package-private only for its test, not an entry point):
- `formatMessageBody()` — drops the banned hard set (§4), strips server continuation markers, makes URLs clickable, formats spoilers. The three-argument overload takes `emotes`: the plain text between URLs and spoilers then goes through `EmoteFormatter.append` as well (via `SpoilerFormatter.appendWithSpoilers(…, emotes)` and its private `appendPlain`), which draws Unicode emoji as spans and known `:name:` tokens as pending segments. The caller decides, `ExtrasEmotes.applies()` on a vets line. The two-argument form passes `false`, so `LegacyTextParser`, the MOTD and the goldens are unchanged
- `stripServerContinuations()` — removes `\n + marker` sequences
- `isWrapStructure()` — whether a fragment is only wrap structure (a lone newline or a prefix marker)

URL regex (`URL_PATTERN`, case-insensitive): `(?<!§)(https?://\S+|[A-Za-z0-9][A-Za-z0-9-]*(?:\.[A-Za-z0-9][A-Za-z0-9-]*)+/\S*)` — it also matches schemeless `domain.tld/path`, and the lookbehind keeps it off section-sign colour codes.

`CHAT_PREFIX_STYLE` references custom `chat/prefix` font for the inline separator and the continuation markers.

`MessageBodyFormatterTest` pins `formatMessageBody` on bodies made only of markers, URLs and banned hard-set characters, because any other text reaches `VetsConfig` through the spoiler formatter (`formatMessageBody(…, true)` is out of reach for the same reason, and `EmoteFormatterTest` and an in-game pass cover that path), and pins `stripServerContinuations` directly, including a check over every short string of marker pieces that no newline is left before a marker.

### LegacyTextParser

[LegacyTextParser](../src/client/java/org/wynnvets/chat/LegacyTextParser.java)`.literalWithUrls()` builds a component from text carrying legacy `§` codes (the MOTD bodies `MotdFetcher` fetches): each code styles the text after it, and URLs and encoded spoilers go through `MessageBodyFormatter`'s URL and spoiler handling. A colour code resets to the base style plus the colour, where vanilla clears the format flags; the two agree when the base style carries none. `LegacyTextParserTest` pins every code on a body that is codes and a URL only.

### LocalChatDispatch

[LocalChatDispatch](../src/client/java/org/wynnvets/chat/LocalChatDispatch.java) puts a built line on the chat HUD: `ChatUtils`' senders hand their lines to it, and the rewriters that rebuild a whole line call it directly.

Key methods (`wrapBlockMessage`, `countRenderedLines` and `displayInternal` are private helpers, not entry points):
- `wrapBlockMessage()` — word-wrap with continuation block markers
- `dispatchBadged(Prepend, Component body, boolean animated, boolean newBlock)` — the entry point for every badged line (`ChatUtils`' senders, `ServerGuildChatRewriter`). One `minecraft.execute` task, in order: `Prepend.resetDedup()` if `newBlock`, `prepend.get()`, `badge + body`, `wrapBlockMessage`, `countRenderedLines`, then the display (animated or not). With no player the line is dropped before the task, leaving the dedup state alone
- `countServerLine()` — counts a server line's rendered lines toward the `Prepend` dedup; called once by `ChatLogMixin` at the end of the primary pass for a line the chain did not cancel, on the render thread (a call from another thread is queued there), and not while `isInternalDispatch()` is set
- `dispatchToChat()` — thread-safe dispatch of a line the caller has already badged, or that carries no badge
- `dispatchAnimatedChat()` — dispatch with gradient animation context

`INTERNAL_CHAT_DISPATCH` ThreadLocal marks mod-generated messages (skip re-logging + rewriter chain).

## 7. PillFormatter

[PillFormatter](../src/client/java/org/wynnvets/chat/PillFormatter.java)

Formats rank "pill" (badge) component from the caller's supporter determination. When the sender is a supporter and `SHOW_SUPPORTER_GLINTS` is on, the pill takes the animation sentinel color; otherwise it takes the flat base style.

- PUA pills (vetsmod's own encoded pill, from `PillCodec.encodeRemote` — every pill `formatPill` currently receives): whole component gets the single marker color, because a per-character gradient would break the composite glyphs. Renders in the default font, not `chat/prefix`.
- A plain-text label would get the marker color per character instead, but no current caller passes one.

## 8. Prepend (badge dedup)

[Prepend](../src/client/java/org/wynnvets/chat/Prepend.java)

Enum, five constants: `DEFAULT` (gold vetsmod badge), `GUILD` (aqua guild badge, compact block marker for consecutive messages within 18 lines), `GUILD_HONOURARY`, `STAFF_CHANNEL` (`GUILD`'s glyphs in red for `/v` lines, deduplicated apart from `GUILD`), `EMPTY`. Mirrors native Wynncraft behaviour. The dedup state (`lastPrepend`, `linesSinceBadge`) is plain static state confined to the render thread: callers pass the `Prepend` to `LocalChatDispatch.dispatchBadged`, which chooses the badge inside its `minecraft.execute` task, so the decision, the reset and the line count run in task order. Server lines count too: `ChatLogMixin` calls `LocalChatDispatch.countServerLine` for each line it leaves on screen, so the full badge returns once 18 lines of any kind have scrolled the last one away, as in native guild chat. `get()` advances the dedup state, so it is called only for a badge that is drawn; `blockIndicatorStyle()` reads a badge's style without touching it, which is how `SpoilerRewriter` picks its dispatch style.

## 9. Dispatcher system (staff chat + /find)

Solves, for the three executor-backed classes below: serialize command dispatch on a single-threaded executor and wait for server feedback before next send.

`GuildChatDispatcher`, also in `chat/dispatcher/`, has no executor. It is the synchronous prefix router that `GuildChatCommandMixin` calls at the head of `ClientPacketListener.sendCommand`, for each command that reaches that hook (§1, outbound; a command another `HEAD` hook cancels first never does, and [vetsmod_mixins.md](vetsmod_mixins.md) owns the hooks), and it reaches this section only through `DispatchCoordinator`'s staff gate: `/v` via `dispatchStaffChatWithEligibilityGate`, `/a` and `/encourage` via `executeWithStaffEligibilityGate`.

### DispatchCoordinator
[DispatchCoordinator](../src/client/java/org/wynnvets/chat/dispatcher/DispatchCoordinator.java)

Gates `/v`, `/a` and `/encourage` on staff eligibility, and owns the single-threaded `DISPATCH_EXECUTOR` that serializes the `/v` fan-out (sent as `/msg`) and the `/find` batches (those are enqueued on `FindDispatcher` directly, not here). `/msg` takes priority: each pass handles queued `/msg` first, then every queued `/find` batch, including ones queued during that phase. A `/msg` arriving mid-`/find` waits for the next pass, by design: `/wv list world` queues one `/find` batch for every name, so a yield between batches would not shorten the wait. Provides `shouldSuppressFeedback()` and `shouldSuppressFindResponse()` used by ChatLogMixin.

A call that cannot be confirmed as staff is dropped with a yellow notice from the package-private `StaffWaitCause` enum, in both gates alike: `IN_PROGRESS` ("Message not deliverable (permission verification in progress)") when another check is already running or the feed does not list the player yet, `UNSUCCESSFUL` ("Message not deliverable (permission verification unsuccessful)") when the check threw. A `/v` that reached nobody prints a yellow notice from `NoRecipientsCause`: `NOBODY_HERE` ("Nobody saw your message (nobody here)") or `API_UNREACHABLE` ("Nobody saw your message (API unreachable)"). Both staff-feed readers (`fetchOnlineStaffUsernames` and `isSelfListedInOnlineStaffFeed`, through `fetchStaffFeed`) throw `IOException` on a non-200 reply or a body that is not a JSON array, so a transport failure reaches the callers' exception arms instead of reading as an empty or unlisted feed. A `/v` goes only to entries whose name is a username (`PlayerNames.isUsername`), since a space in one would put words in the `/msg`, and to at most `MAX_RECIPIENTS` (60).

### MessageFanoutDispatcher
[MessageFanoutDispatcher](../src/client/java/org/wynnvets/chat/dispatcher/MessageFanoutDispatcher.java)

Fans `/v` out as `/msg <recipient> 🔐<message>` (no space after the lock) to every online staff member in the feed except yourself. Constants:
- `DispatchCoordinator.LOCK_PREFIX = "🔐"` (the `/v` fan-out marker, and one of the echo-matching signals; declared there, not here)
- `SUPPRESSION_TTL_MS = 15_000`
- `OFFLINE_GUIDANCE_SUPPRESSION_WINDOW_MS = 4_000`
- `INTER_SEND_DELAY_MS = 600`
- `MAX_DISPATCH_ATTEMPTS = 3` (one send and up to two retries)

Multi-strategy feedback matching in `MessageFanoutDispatcher.shouldSuppressFeedback` (reached from ChatLogMixin; the direct caller is `DispatchCoordinator.shouldSuppressFeedback`):
1. Offline-guidance blanket-suppression (4s window after offline error)
2. Payload echo (plain match, then censored variant, then token subsequence; needs the recipient or the lock prefix too)
3. Lock-prefix + recipient fallback, when the payload test fails (e.g. Wynntils rewrote coordinates)
4. Offline-recipient error for the pending recipient (reports offline, opens the guidance window)

Steps 2–4 are tried against each pending send in turn, oldest first; the first match wins.

When a batch reaches nobody it prints a `NoRecipientsCause` notice: `NOBODY_HERE` when the feed lists no one besides yourself, every recipient was offline, or no `/msg` got a reply; `API_UNREACHABLE` from the batch's exception arm, which the feed readers' throws on a non-200 or malformed body now reach.

### FindDispatcher
[FindDispatcher](../src/client/java/org/wynnvets/chat/dispatcher/FindDispatcher.java)

Batch `/find <username>` dispatcher. `enqueueFindBatch(usernames, resultFuture)` completes the caller-supplied `CompletableFuture<Map<username, server>>`; `WorldListFetcher` calls it. Parses responses (`parseFindReply`), each of which must open with the awaited name, so a longer name ending with it is another player's reply: "currently on server XX##" (server stored lower-cased), "currently on a private server" (sentinel `"PRIVATE"`), "not currently online" (null); a lookup with no matching reply within `FIND_RESPONSE_WAIT_MS = 6_000` is null too.

## 10. AnimatedChatMixin

[AnimatedChatMixin](../src/client/java/org/wynnvets/mixin/client/chat/AnimatedChatMixin.java)

`@Mixin(ChatComponent.class)` on `addMessageToDisplayQueue` HEAD + RETURN. Snapshots the *identity* of the current first line at HEAD, then at RETURN walks forward to that same reference to count what was prepended and wraps those lines with `AnimatedGradientSequence`. The wrapper is built from `AnimatedGradientSequence`'s effective defaults, not from the `beginAnimation()` ThreadLocal — colours passed to `beginAnimation` do not reach it.

## 11. Custom fonts / PUA glyphs

| Font | Used for | Glyphs |
|------|----------|--------|
| `chat/prefix` | Guild badge, alerts, block markers | `\uDAFF\uDFFC` (guild badge) |
| `banner/pill` | Server-rendered rank pills | background (aqua) + foreground (dark) composite |
| Spoiler PUA | Encoded spoilers | `\uF600`/`\uF601` delimiters, `\uF602–\uF700` content |
| `vetsmod:emoji` | Unicode emoji in vets lines, with `/wv extras emotes` on | Noto Emoji Bold bitmaps: a single emoji draws as its own codepoints, any other sequence as one stand-in in `U+F000–F3FF`. Falls back to `minecraft:include/unifont` ([vetsmod_extras.md](vetsmod_extras.md)) |
| `vetsmod:emote` | vetscord emotes | One codepoint each in `U+F400–F5FF`, no fallback. The font file does not exist until the first custom emote is added |
| `vetsmod:emote_pending` | A known `:name:` token until `EmoteResolver` runs | The token's text plus `U+2060`, drawn as plain `minecraft:default` text with the joiner at zero width |

**The emote range, `U+F000–F5FF`.** A sequence no single codepoint spells (a ZWJ, flag, keycap or tag-flag sequence, or a skin tone standing alone) is drawn as one private-use stand-in, so it advances one glyph like any other. `U+F000–F3FF` is the generator's, assigned in sorted order, and `U+F400–F5FF` is for vetscord emotes, written by hand in `emotes.tsv`. They are display-only and may change between releases. The hygiene rules, pinned by `EmojiTableTest`:

- **Only in displayed lines, inside spans of the two emote fonts.** Never on the wire: bridge forwarding reads the raw Wynntils event before any rewrite, WS lines are display-only, and outbound text is what the player typed. A table row's own sequence never contains private use, and `EmoteScanner` matches only table sequences, so private-use text already in a line is left alone.
- **Planes 15 and 16 are never used.** Arethusa and Wynncraft's spacing glyphs live there.
- **Clear of every codepoint a vetsmod codec reads by value,** since those readers ignore fonts: pills, frames and badges (`U+E000–E088`, through `PillCodec`, `Prepend`, `BannedChars` and `StaffGuildAlertRewriter`), the separator `U+E003`, and spoilers (`U+F600–F7xx`, `SpoilerCodec`). The test compares the range against those constants directly.
- **wynnmod is not a constraint.** Glyphs are looked up per font, so its `U+F000` in `wynnmod:texture` and ours in `vetsmod:emoji` are unrelated. Its codepoints are handed out at runtime from one counter that starts at `U+E000`, so they are not a contract we could share, and precedence comes from `EmoteResolveMixin` running after wynnmod's replacement, not from the codepoints.
- **No `PillCodec.isCustomGlyph` / `stripCustomGlyphs` caller reads a line that holds a stand-in.** `isCustomGlyph` is true for them (private use), so each caller was checked: `ChatChannels.serverText` is skipped for internal dispatch; `GuildChatLine` reads raw server lines, and `EncourageUpdateRewriter` those and raw socket text; `OutboundDisplayHandler` normalises raw socket text; `WynntilsEventListener` and `UrlWrapJoiner` skip internal dispatch; `PillFormatter` and `GradientTextBuilder` see only rank-pill text; `SpoilerCodec` reads encoded payloads. The internal-dispatch skips hold because no Wynntils build for this branch replays a dispatched line on a later tick: `ChatPageDetector`, which did (Wynntils 4.0.2, for multi-line lines while NPC-dialogue extraction was on), was removed in 4.1.0 (2026-04-04). A build that brought replays back would hand `WynntilsEventListener.onGuildChat` any vets line as shown, stand-ins and pending `:name:` + `U+2060` segments included, and the bridge-echo record, which holds the frame's raw text, would not match it. A future caller that strips custom glyphs from a built vets line would drop the stand-ins.

Rank-letter glyphs aren't `chat/prefix`: vetsmod's own pills render in the default font (uppercase `\uE040–\uE059`), and the server's rank pill uses `banner/pill`. See [vetsmod_pua_pills.md](vetsmod_pua_pills.md).

`PillCodec` owns both halves of this: the pill sequences, and the predicate for whether a codepoint is glyph art at all — `isCustomGlyph(int)`, seven call sites across six classes, four deliberate non-callers. Both are documented in [vetsmod_pua_pills.md](vetsmod_pua_pills.md).

**Top-level `chat/` classes described elsewhere.** `ClickSafety`, which takes the clicks that act at once out of a server's component, and `DiscordTimestamps`, which expands Discord's `<t:EPOCH:STYLE>` markup client-side, are described with its one caller, `/wv return`, in [vetsmod_commands.md](vetsmod_commands.md) §1. `RankDisplayMap` maps a raw Wynncraft guild rank to what vetsmod shows for it: `displayFor` gives the display label from the 2026-07 permission restructure (Returner, Steward) and returns a rank it does not know unchanged, and `vTagFor` gives the tag on a `/v` staff-channel pill (`ChatUtils.buildStaffPillComponent`). [vetsmod_pua_pills.md](vetsmod_pua_pills.md) §"Where decoding happens" shows where `ServerGuildChatRewriter` applies it, after the pill decode that tries `ChatLogger`'s rank map first. `ChatLogger`'s logging is step 2 of §2's list, and `WarningFrameRenderer` is the `warning`-frame path in §5.

## 12. Regex quick reference

| Pattern | Constant | Purpose |
|---------|-----------|---------|
| `(?<!§)(https?://\S+\|[A-Za-z0-9][A-Za-z0-9-]*(?:\.[A-Za-z0-9][A-Za-z0-9-]*)+/\S*)` | `MessageBodyFormatter.URL_PATTERN` | URL detection (scheme or schemeless) |
| `\|\|(.+?)\|\|` | `SpoilerCodec.PIPE_SPOILER` | Pipe spoilers |
| `.*real\s+(?:user)?name\s+is\s+([A-Za-z0-9_]{1,16})` | `NickResolver.REAL_NAME_PATTERN` | Hover→real-name, from a line's start through its last `real name is`: the nickname before it may say it too. Wynntils' Reveal Nicknames rewords the line to `<real>'s nickname is <nick>` (`REVEALED_PATTERN`); a line that reads as both gives no name (one copy; `EncourageUpdateRewriter`'s private duplicate was deleted) |
| `/msg\s+([A-Za-z0-9_]{1,16})` | `StaffChannelMessageRewriter.MSG_COMMAND_PATTERN` | Click→recipient |
| `([A-Za-z0-9_]{1,16})\s*$` | `StaffChannelMessageRewriter.USERNAME_AT_END` | Username-at-end |
| `⚠⚠⚠ If you had vetsmod.*` (and the older `⚠⚠⚠ If you are using vetsmod.*`) | `EncourageUpdateRewriter.ENCOURAGE_PATTERN` | Version nag |
| `:name:`, a scan rule rather than a regex | `EmoteScanner.scan` | wynnmod's `EmojiFeature.injectEmojis` rules, so both mods agree on what a token is: a run is scanned only if it has at least two colons, no word boundary is needed, the closing colon of an unknown name opens the next candidate, a found token restarts the search, and `:x::skin-tone-N:` folds into one token. Lookup is case-folded with `Locale.ROOT`, vetscord names before Discord's |
| `.*:\s?` | Wynntils `END_OF_HEADER_PATTERN`, copied in `EmoteFormatterTest` | Where Wynntils' mention and coordinate highlighting stop scanning a line. A pending segment ends in `U+2060`, so it never matches; nor does the text before an emote, whose trailing colon and one space, if it has them, go in a pending segment of their own |
| `^([A-Za-z0-9_]{3,16})(?:\n\|$)` | WynnExtras `HOVER_PLAYER_PATTERN`, copied in `EmoteFormatterTest` (origin/builder 839aeee) | A hover that reads as a player's name opens that player's profile on a click. An emote's hover starts with `:` or `U+`, so it never matches |

## 13. Thread safety

`ChatLogMixin` and its rewriter chain run on the render thread. `WarningFrameRenderer.render` and the `tryRewriteOutbound` of `EncourageUpdateRewriter` and `StaffGuildAlertRewriter` do not: `OutboundDisplayHandler` calls them on the thread that delivers the outbound socket's frames, and their output reaches chat only through `LocalChatDispatch`'s own `Minecraft.execute` bounce to the render thread. `DispatchCoordinator` serializes the `/v` fan-out and the `/find` lookups on a single-threaded executor; each command itself is queued from the render thread. Suppression state protected by `Object` locks (`SUPPRESSION_ACK_LOCK`, `FIND_RESPONSE_LOCK`). Dedup caches are plain collections read and written inside `synchronized` blocks (`OutboundDisplayHandler`'s three each have their own lock object). `Prepend`'s badge dedup state is not locked: it is confined to the render thread, because senders pass the `Prepend` and `LocalChatDispatch.dispatchBadged` chooses the badge, resets and counts inside its `minecraft.execute` task. `Minecraft.execute` runs a task inline only when called on the render thread outside any running task (packet handling is a running task, so a call from it queues), and queues it otherwise, in FIFO order. `ChatUtils`' senders build their line, `EmoteFormatter` calls included, on the thread that called them, which for a WS frame is the socket's delivery thread, so `EmojiTable` can be loaded for the first time there. It is loaded once, behind a holder class whose initialisation publishes it, and is immutable after; `EmoteFormatter`'s `emitted` flag is volatile. `EmoteResolveMixin` runs wherever `ChatComponent.addMessage` does.

## 14. Feature gates

- `PRINT_BRIDGE_MESSAGES` — display of all WebSocket-relayed chat, not only bridge; server-pushed `warning` frames bypass it (default true)
- `SHOW_SUPPORTER_GLINTS` — enable animated gradient pill (default true)
- `HANDLE_SPOILERS` — tri-state: null=default(on)/true/false
- `EXTRAS_EMOTES` — `/wv extras emotes`, default false, internal and command-owned, not in `/wv config`. Every call site asks `ExtrasEmotes.applies()`, which is `isOn() && GuildStateManager.isUnlocked()`, as it builds the line, so a toggle needs no reload and lines already in chat keep how they were drawn. The call sites: `ChatUtils`' `sendGuildChatMessage`, `sendHonouraryChatMessage` and `sendGuildChatMessageRed`; `StaffGuildAlertRewriter`, outbound, and native too with `isVetsGuildChat()`; `ServerGuildChatRewriter` and `GuildEmoteRewriter`, both with `ChatChannels.isGuild`. WS lines are also behind `shouldDisplayMessages`. Never given emotes: local, shout, party, private, pets, another guild's chat, the MOTD, and `SpoilerRewriter`'s non-guild lines. `EmoteResolveMixin` is gated on `onWynncraft()` and `EmoteFormatter.emittedAny()` instead
