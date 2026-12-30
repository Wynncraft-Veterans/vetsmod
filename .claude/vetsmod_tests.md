---
name: vetsmod Unit Tests
description: One entry per JUnit class under src/test/java, by package - its subject, what the suite pins, and what it can't cover or why
type: project
---
# vetsmod unit tests

One entry per test class under [`src/test/java/org/wynnvets/`](../src/test/java/org/wynnvets/), grouped by package: its subject, what the suite pins, and what it can't cover or why. The test names and code say the rest. The harness bullet in [CLAUDE.md](CLAUDE.md) owns how the harness works.

Update a class's entry in the same commit when what the suite pins changes, not for every test added or renamed.

## `org.wynnvets`

### `LocaleFoldTripwireTest`

Subject: the mod's own source tree (`src/main/java` and `src/client/java`), scanned as text

A build tripwire, not a unit test of one class. Under a Turkish or Azeri default locale a no-argument `toLowerCase()` or `toUpperCase()` turns `I` into dotless `ı` and `i` into dotted `İ`, so every case fold in the mod must pass `Locale.ROOT`. The suite fails naming each `file:line` that does not. Comments are scanned too, and test sources are not.

### `SubsystemTripwireTest`

Subject: the mod's own client source tree, scanned as text, and its compiled classes

A build tripwire. Every mixin injector, Fabric callback and Wynntils subscriber must run its body through its part of `Subsystem`, or its class be on the exempt list with the reason. An exemption covers the whole class, and one that is no longer needed fails. `whatAGuardIsHandedLoadsNothingOfWynntils` reads the bytecode: it fails on a guard handed a method reference, and on a lambda that returns, or newly captures, a Wynntils type. Not checked: startup steps, queued game-thread tasks, and what a hook does in front of its guard.

### `WynncraftGateTripwireTest`

Subject: the mod's own client source tree (`src/client/java/org/wynnvets`), scanned as text

A build tripwire, not a unit test of one class. vetsmod does nothing off Wynncraft, nor while it is turned off, so every mixin injector, Fabric callback and Wynntils subscriber must ask `ServerConnectionListener.enabledOnWynncraft()`. The suite fails for a class with too few mentions of it (one in each injector's body, otherwise one in the file) unless the test's exempt list names the class with its reason, and it fails for an exemption that is no longer used. A new hook class that does not gate needs an entry there. The source-reading tripwires share `SourceTree`.

## `org.wynnvets.api`

### `InboundAckRouterTest`

Subject: [`InboundAckRouter`](../src/client/java/org/wynnvets/api/InboundAckRouter.java)

Pins which acks on the v1 inbound socket answer a pending staff-action callback, which one, and which leave it alone, both for servers that echo request ids (an ack that echoes one goes to that id's callback only) and for those that don't (eldest first). Not covered: the auth-ok and auth-failure branches, which reach `VetsConfig`, which cannot initialise outside a game launch.

### `MojangApiTest`

Subject: [`MojangApi`](../src/client/java/org/wynnvets/api/MojangApi.java)

Pins that `MojangApi.getUserUUID` URL-encodes the name into the path of the legacy Mojang lookup URL, as the other lookup providers do. Raw, a space or `|` makes `URI.create` throw and a `#` or `?` cuts the name short.

### `PendingAcksTest`

Subject: [`PendingAcks`](../src/client/java/org/wynnvets/api/PendingAcks.java)

Pins that `PendingAcks` holds staff-action callbacks keyed by request id in send order, each with the socket generation and kind it was sent with, and that each callback is handed out by exactly one removal, since the path that removes an entry is the only one that answers it.

### `SerializedSenderTest`

Subject: [`SerializedSender`](../src/client/java/org/wynnvets/api/SerializedSender.java)

Pins that one WebSocket's text writes go out one at a time in submit order (the JDK socket allows one outstanding `sendText`), that a failed write does not block the next, and the in-flight bound, 64 by default.

### `V1ApiManagerFramesTest`

Subject: [`V1ApiManager`](../src/client/java/org/wynnvets/api/V1ApiManager.java), `AnniWsSender`, `AnniQueryClient`, `AnniRsvpClient`, `AnniScrollspotClient`

Pins the exact serialised text of each JSON frame that `V1ApiManager` and the anni senders write on the v1 inbound socket (key order included, and the `unregister` retraction with its server-capability gate), and that a socket-checking send writes nothing when the socket is missing or disconnected, the staff-action and anni clients reporting a not-connected outcome instead of waiting. The package-private `RecordingWsClient` in this suite's tree replaces the real socket and is shared with `V1ApiManagerOutboundAuthTest`.

### `V1ApiManagerOutboundAuthTest`

Subject: [`V1ApiManager`](../src/client/java/org/wynnvets/api/V1ApiManager.java), [`OutboundAckRouter`](../src/client/java/org/wynnvets/api/OutboundAckRouter.java)

Pins that the outbound socket authenticates only after a `server_info` offering the all-tiers receive map (`chat_tiers: "all"`) and an inbound ack confirming a member tier, never with `expectingAuthAck` set, and that its untyped ack goes to `OutboundAckRouter` without reaching the outbound listeners or `SessionAuthState`. It uses the `RecordingWsClient` from `V1ApiManagerFramesTest`. Not covered: a transient error ack, whose retry needs the Wynntils tick scheduler.

### `WsClientLossTest`

Subject: [`WsClient`](../src/client/java/org/wynnvets/api/WsClient.java)

Pins that `WsClient` reports a lost socket, with that socket's generation, to the loss hook `V1ApiManager` uses to fail the acks still waiting on it.

## `org.wynnvets.chat`

### `BannedCharsTest`

Subject: [`BannedChars`](../src/client/java/org/wynnvets/chat/BannedChars.java)

Pins which characters `BannedChars` strips from player-typed text: a hard set that breaks the client, and a soft set (section sign, rank icons, banner pieces, negative-width spaces, pill letters) that spoofs Wynncraft badges. Also that neighbouring characters survive. Fixtures are written as numeric escapes because a rendered private-use character can be lost silently.

### `ChatHookGateTest`

Subject: [`ChatHookGate`](../src/client/java/org/wynnvets/chat/ChatHookGate.java)

`ChatHookGate` lets `ChatLogMixin` run once per chat line instead of once per `ChatComponent` (Wynntils' Chat Tabs re-add each line to every matching tab's own component). The suite pins `isPrimary`: the HUD component passes, any other does not, and a missing HUD component fails open. Not covered: `shouldRun` and the mixin wiring, since `shouldRun` reads `McUtils.mc().gui` and there is no client under JUnit; they are verified in game through the `chat hook:` debug lines.

### `ClickSafetyTest`

Subject: [`ClickSafety`](../src/client/java/org/wynnvets/chat/ClickSafety.java)

Pins what `ClickSafety.withoutActions` does with each kind of click when it copies a component a server sent (only the clicks that offer something are kept), that one is found wherever it sits in the tree, and that the rest of a style survives.

### `GuildChatLineTest`

Subject: [`GuildChatLine`](../src/client/java/org/wynnvets/chat/GuildChatLine.java)

Pins how `GuildChatLine` splits `<rank glyphs> <display name>: <body>` through its two entry points, `parse` and `parseServerLine`: the header scan they share, the rejection of an empty or blank name, and the three places where they deliberately differ (return shape, rank-indicator retention, whitespace skipping before the body). Not pinned: what either does with null or empty input. The glyph bound is tied to `PillCodecTest`'s predicate test.

### `GuildLineBodyTest`

Subject: [`GuildLineBody`](../src/client/java/org/wynnvets/chat/GuildLineBody.java)

Pins `GuildLineBody.baseStyle`, the style `GuildEmoteRewriter` draws a rebuilt native body in: the body keeps the server's colour only when its plain fragments agree on one, because by the time a rewriter sees a native line Wynntils' mention highlighting has split the player's name out in its own colour, and taking that colour would paint the whole body.

### `LegacyTextParserTest`

Subject: [`LegacyTextParser`](../src/client/java/org/wynnvets/chat/LegacyTextParser.java)

Pins how each legacy section-sign colour or format code changes the running style in `LegacyTextParser.literalWithUrls`, how an unknown, upper-case or trailing code behaves, and how `§r` resets to the base style, with URLs becoming clickable links that carry the accumulated style. The expected values are golden `Component.toString()` strings, so a Minecraft update that changes that format needs them regenerated. Not covered: plain text, which goes through the spoiler formatter, which needs `VetsConfig` and cannot initialise in a test.

### `MessageBodyFormatterTest`

Subject: [`MessageBodyFormatter`](../src/client/java/org/wynnvets/chat/MessageBodyFormatter.java)

Pins how `MessageBodyFormatter` drops the banned hard set, strips the server's wrap-continuation markers, draws an inline prefix marker as the separator glyph and links URLs, with golden `Component.toString()` strings (a Minecraft update may need them regenerated). Not covered: bodies with other text, which go to the spoiler formatter, which needs `VetsConfig` and cannot initialise in a test; that also keeps the emotes overload's true path out of this suite, which `EmoteFormatterTest` and an in-game pass cover.

### `NickResolverTest`

Subject: [`NickResolver`](../src/client/java/org/wynnvets/chat/NickResolver.java)

Pins how `NickResolver` flattens a chat `Component` tree into leaf parts with resolved styles (a child's fields win and an ancestor fills gaps, for colour, hover and font), reads a player's real username from the hover text `"<nick>'s real name is <username>"`, and walks parent before child, siblings left to right. The font cases matter because the pill-fragment selection compares each resolved style's font against `banner/pill`.

### `OutboundDisplayHandlerTest`

Subject: [`OutboundDisplayHandler`](../src/client/java/org/wynnvets/chat/OutboundDisplayHandler.java)

Pins `seenNatively`, the one display gate that tests a relayed line's `type`. Under temporary-server's all-tiers receive map every member gets every chat type, and the only line a viewer already sees in the game's own channel is a `guild` line while that viewer is a Returner in a world.

### `PillCodecTest`

Subject: [`PillCodec`](../src/client/java/org/wynnvets/chat/PillCodec.java)

Pins the wire format of the private-use-area "pill" sequences that draw rank badges in Wynncraft guild chat and in vetsmod's own output: `isCustomGlyph` accepts unassigned code points in planes 4 to 13, Wynncraft's markers, but not in the planes Unicode allocates in, `isEncoded` deliberately accepts only private-use ones, and decoding fails closed on any unrecognised glyph. All code points are restated numerically in the test, not read from the subject's fields, so a renumbering fails it.

### `PrependTest`

Subject: [`Prepend`](../src/client/java/org/wynnvets/chat/Prepend.java)

`Prepend` is the enum of chat badges. Pins that `get()` returns the full badge, or a compact block indicator when the same badge was drawn within the last 18 rendered lines, that `blockIndicatorStyle()` is read-only and returns the indicator's style (not the full badge's), and that `STAFF_CHANNEL` dedups separately from `GUILD`.

### `RankDisplayMapTest`

Subject: [`RankDisplayMap`](../src/client/java/org/wynnvets/chat/RankDisplayMap.java)

Pins the table `RankDisplayMap.displayFor` uses to map a raw Wynncraft guild rank to the label a pill shows, its case- and space-insensitivity, and that an unknown rank or null passes through. The queued Returner's local echo, `EncourageUpdateRewriter`'s sender pill and `OutboundDisplayHandler`'s fallback for a relayed line with no `pill_display` go through it, while the wire keeps the raw names.

## `org.wynnvets.chat.dispatcher`

### `DispatchCoordinatorTest`

Subject: [`DispatchCoordinator`](../src/client/java/org/wynnvets/chat/dispatcher/DispatchCoordinator.java)

Pins which names `onlineStaffUsernames` picks out of the staff feed as the recipients of a `/v`. Each name goes into a `/msg`, so one with a space would put words in the message.

### `FindDispatcherTest`

Subject: [`FindDispatcher`](../src/client/java/org/wynnvets/chat/dispatcher/FindDispatcher.java)

Covers only two package-private pure leaves of `FindDispatcher`: the reply parser `parseFindReply` and the response sanitiser `stripFormattingAndPua`, which removes section-sign colour codes and invisible or private-use characters before the reply is compared as prose. Pins that the strip is deliberately wider than `PillCodec.isCustomGlyph`: it also removes surrogates, format characters and unassigned code points inside the BMP.

### `GuildChatDispatcherTest`

Subject: [`GuildChatDispatcher`](../src/client/java/org/wynnvets/chat/dispatcher/GuildChatDispatcher.java)

Pins two pure helpers: `relayRefusalLine`, the red line a waitlist, queue or honourary relay gets when the server refuses it after its echo, and `argsAfter`, the word match the staff intercepts use, so that a bare command, which typed chat delivers trimmed, still reaches its handler's usage line while a longer word or a different command does not match. Not covered: `intercept` itself, which reaches Wynntils' connection state.

### `InterceptGuardTest`

Subject: [`InterceptGuard`](../src/client/java/org/wynnvets/chat/dispatcher/InterceptGuard.java)

Pins the word a command is known by, and, by reading `GuildChatDispatcher`'s source, that every command the dispatcher takes is either in `InterceptGuard`'s list or one the test knows Wynncraft has too. One that is missing would send what was meant for staff to the server once the bridge has broken. Not covered: `intercept` itself, which reaches Wynntils' connection state.

### `MessageFanoutDispatcherTest`

Subject: [`MessageFanoutDispatcher`](../src/client/java/org/wynnvets/chat/dispatcher/MessageFanoutDispatcher.java)

`MessageFanoutDispatcher` sends the staff `/v` broadcast as one `/msg` per recipient and suppresses the server feedback for each. Pins the normalising, tokenising and matching rules of its echo matcher, which decide whether an incoming chat line is the echo of an outbound `/msg` payload. Three known defects are deliberately not pinned, so fixing one fails nothing: the recipient check is a substring test (a message to `holidazed` counts as one to `holidaze`), an all-`*` region matches any payload that fits in it, and the token-subsequence fallback cannot match words separated only by spaces. Not covered: `shouldSuppressFeedback`.

## `org.wynnvets.chat.emote`

### `EmojiTableTest`

Subject: [`EmojiTable`](../src/client/java/org/wynnvets/chat/emote/EmojiTable.java), the shipped `emoji.tsv` and `emotes.tsv`, the `vetsmod:emoji` font and its sheets

Reads the shipped emote tables, font and sheets as the game does, so a bad regeneration or hand edit fails here rather than in game: a row the parser rejects, a glyph with no cell, a cell that would advance more than eight units, a stand-in codepoint outside vetsmod's range, a vetscord emote with no art, or credits missing.

### `EmoteFormatterTest`

Subject: [`EmoteFormatter`](../src/client/java/org/wynnvets/chat/emote/EmoteFormatter.java) and the [`EmoteScanner`](../src/client/java/org/wynnvets/chat/emote/EmoteScanner.java) rules it applies

Pins, over the real `emoji.tsv`, which text becomes a span, a stand-in or a pending segment, which stays text, and how a span is styled. Two patterns are copies of other mods', to be compared by hand when either mod updates: Wynntils' `END_OF_HEADER_PATTERN`, which a pending segment must not match, and WynnExtras' `HOVER_PLAYER_PATTERN`, which no hover may match.

### `EmoteResolverTest`

Subject: [`EmoteResolver`](../src/client/java/org/wynnvets/chat/emote/EmoteResolver.java)

Pins, over the real `emoji.tsv`, that the pending segments `EmoteFormatter` builds become emotes or plain text again, and that every other node is kept as it came.

## `org.wynnvets.chat.rewriter`

### `EncourageUpdateRewriterTest`

Subject: [`EncourageUpdateRewriter`](../src/client/java/org/wynnvets/chat/rewriter/EncourageUpdateRewriter.java)

Pins how `announcedVersion` decides, for both the guild channel's and the relay's entry points, whether a line is a staff `/encourage` broadcast and which version it announces: both wordings (the text as a relayed frame carries it and as Wynncraft wraps it), and that the whole line must match.

## `org.wynnvets.chat.spoiler`

### `SpoilerCodecTest`

Subject: [`SpoilerCodec`](../src/client/java/org/wynnvets/chat/spoiler/SpoilerCodec.java)

Pins how `SpoilerCodec` detects Discord-style `||spoiler||` text and converts it to and from a private-use encoding wrapped in a visible `[Spoiler: ...]` label: the wire form of an encoded block, the round trip for ASCII, high-codepoint and CJK content, and the hardening rules (banned characters are stripped on both encode and decode, and the decoder drops any escape that could not have come from the encoder). Expectations are given on the encoded form where a round trip alone would pass without the encode-side strip.

## `org.wynnvets.commands`

### `CautionCommandsTest`

Subject: [`CautionCommands`](../src/client/java/org/wynnvets/commands/CautionCommands.java)

A staff commit whose socket was lost, or that got no reply in time, may still have landed, so its line says to check before retrying rather than "failed". Pins the text of that line (`unknownOutcomeLine`), the guild command an eject sends (`ejectCommand`), and `NameMismatch.differs`, which decides whether the name the server gives is another one, to be put to the player.

### `CommandCompletionSyncTest`

Subject: [`CommandCompletionSync`](../src/client/java/org/wynnvets/commands/CommandCompletionSync.java)

Tab completion reads a copy of the client tree that Fabric took at the last command-tree packet, leaving out each node whose gate failed then. Pins `isStale`, the walk that decides the copy needs rebuilding: it reports a node whose gate opened or closed since the copy, at any depth, and passes a copy that matches.

### `CommandRegistryTest`

Subject: [`CommandRegistry`](../src/client/java/org/wynnvets/commands/CommandRegistry.java)

The "does not crash for every user on join" bar: `CommandRegistry.register` builds the whole client command tree, `/motd` and `/wv` with every subtree, and Fabric runs it on every login whatever the user's tier or debug setting. The suite builds the tree into a fresh `CommandDispatcher` and checks that `/wv` holds every subtree. It runs none of them; building the tree reads only the suggestion providers it attaches, since a method reference or lambda does not initialise the class it names until it runs. That build is the only test of the debug subtrees, which get no other JUnit. A made-up command below a root pins `CommandRegistry.guarded`: a command, a gate and suggestions that throw a `LinkageError` answer with an error, refuse and come back empty, and their part stays on, while a tree that works keeps its arguments, suggestions and results.

### `HelpCommandsTest`

Subject: [`HelpCommands`](../src/client/java/org/wynnvets/commands/HelpCommands.java)

Pins which rows of the `/wv help` index each gate combination shows and in what order, the rows that depend on a gate (the anni row, the anni page's rsvp lines), and the colour of the `Requires:` footer for each `Access` state. Two pages, the index with no gate and `/wv help list`, are compared whole as component trees (each sibling's exact text, colour and bold flag), since between them they hold every kind of row. The other pages are static text and their wording is not pinned.

### `InviteGateTest`

Subject: [`InviteGate`](../src/client/java/org/wynnvets/commands/InviteGate.java), [`MembershipSnapshot`](../src/client/java/org/wynnvets/datamodels/MembershipSnapshot.java)

Pins how the `/gu invite` gate decides from temporary-server's `check_membership` reply: a non-staff member's invite verdict (no Discord blob) is usable and a `may_invite: false` verdict blocks, a staff snapshot still needs its Discord blob and blocks on `blocklisted`, and which entry verdict (`entryVerdict`) a staff, member, pending-key, keyless, rejected-key or other-tier session gets.

## `org.wynnvets.config`

### `NamedColorTest`

Subject: [`NamedColor`](../src/client/java/org/wynnvets/config/NamedColor.java)

Pins the registry of named colours the legacy item highlighting config uses: case-insensitive and locale-independent lookup, the null-on-miss and default-on-miss contracts, and the rounding, clamping and alpha-replacing behaviour of `withAlpha`.

### `ShippedConfigTest`

Subject: [`ShippedConfig`](../src/client/java/org/wynnvets/config/ShippedConfig.java), and the `config.yml` resource the build generates from [`VetsConfigDefaults`](../src/client/java/org/wynnvets/config/VetsConfigDefaults.java)

`ShippedConfig` reads the `config.yml` bundled in the mod jar, whose values are the defaults that `/wv config <key> default` restores. The suite pins the typed reads that return `null` for a missing key or a wrong type, and that the real `config.yml` on the test classpath holds exactly `VetsConfigDefaults.firstRunValues()`, which fails if the build's `generateConfigYml` wiring breaks. Not covered: the Fabric-dependent `load()`, which the tests bypass.

### `VetsConfigDefaultsTest`

Subject: [`VetsConfigDefaults`](../src/client/java/org/wynnvets/config/VetsConfigDefaults.java)

`VetsConfigDefaults` holds the values `config.json` starts from; they also feed the shipped `config.yml` and `/wv config <key> default`. Pins that every stored key has a default (except the tri-state `handleSpoilers`, left unset), without which a setting could never change, that each user key's default is of the kind `/wv config` reads it as, that vetsmod starts turned on, and that the looks a player opts in to start off. The other default values are not repeated in the test. It needs no running client because `VetsConfigDefaults` has no static state and does not load `VetsConfig`.

### `VetsConfigKeysTest`

Subject: [`VetsConfigKeys`](../src/client/java/org/wynnvets/config/VetsConfigKeys.java)

The names in `VetsConfigKeys` are the `config.json` file format: renaming one makes existing values unreadable, and they are dropped at the next save. The suite compares the constants against a frozen constant-to-name table, so an added, removed or renamed key fails, and checks the on-disk names are distinct. Adding a key means adding it to that table, `EXPECTED`, which `VetsConfigSchemaTest` takes its key names from.

### `VetsConfigSchemaTest`

Subject: [`VetsConfigSchema`](../src/client/java/org/wynnvets/config/VetsConfigSchema.java)

Pins how `/wv config` types and checks a key: that each `is*Key` predicate agrees with the array it scans, across every known key name plus a debug key and an unknown name, and which keys have a list of fixed values, what it holds and what `isFixedValue` accepts. One guard requires every string key to be a colour key, the sprite key, or to have a fixed value list. Its key names come from `VetsConfigKeysTest.EXPECTED`, so a key is checked here as soon as it is pinned there.

## `org.wynnvets.datamodels`

### `UserTest`

Subject: [`User`](../src/client/java/org/wynnvets/datamodels/User.java)

`User` is the data model for a Wynncraft `/v3/player` payload. Pins that `isInVets()` is true only for a guild object whose `uuid` equals `VetsApi.GUILD_UUID`, and that a missing guild, a null guild or a guild without a uuid return `false` rather than throwing. Also pins that `getFirstJoinInstant()` and `getLastJoinInstant()` read `firstJoin` and `lastJoin` as instants, `null` when absent or unparseable, while the string getters keep cutting at the `T`.

## `org.wynnvets.distribute`

### `DistributeRunsTest`

Subject: [`DistributeRuns`](../src/client/java/org/wynnvets/distribute/DistributeRuns.java)

`DistributeRuns` names a run in its chat lines by the noun it was submitted with. Pins the three line builders (queued, stop and cancelled) byte for byte for a `/wv distribute` run, a laurels update run and a queue of mixed runs. Not covered: the run state, which is static, and starting a queued run, which goes through the tick scheduler a test cannot boot.

### `MembersGuiTest`

Subject: [`MembersGui`](../src/client/java/org/wynnvets/distribute/MembersGui.java)

`MembersGui` describes the layout of Wynncraft's `<guild>: Members` menu. Pins the page-button slots and patterns and the tile slots against Wynntils' own description of the menu, `GuildMemberListContainer`, so a Wynntils update that follows a change to the menu fails here, and `pageTurned`, the check the walker waits on after a Next or Previous click: true only when the new scan is non-empty and no tile slot still holds the name it held on the old page, so a name recurring in another slot still counts as turned. Not pinned: the title pattern, which Wynntils gives no getter for.

## `org.wynnvets.distribute.command`

### `NameOrSelectorArgumentTest`

Subject: [`NameOrSelectorArgument`](../src/client/java/org/wynnvets/distribute/command/NameOrSelectorArgument.java)

`NameOrSelectorArgument` is the Brigadier argument type for the `<name>` slot of `/wv distribute`, reading one token so `@random` and plain usernames both parse. Pins its lexical rule: any non-empty run of non-space characters, with no selector whitelist and no quote handling, non-greedy so later arguments still parse.

## `org.wynnvets.distribute.distributor`

### `GraidsDistributorTest`

Subject: [`GraidsDistributor`](../src/client/java/org/wynnvets/distribute/distributor/GraidsDistributor.java)

`GraidsDistributor` implements `@graids` distribution: it counts each member's guild-raid participation and splits the reward count in proportion, with the remainder handed out as random +1 bonuses. Pins `buildDistribution` (floor shares, queue order by frequency descending then name case-insensitively, total conserved, zero-share entries dropped) and `filterIndex` (the NoAspects opt-out applied to the name index by value). Not covered: `countGraidFrequencies` and `joinLore`, which need Wynntils types. Because of the random bonus, the tests assert invariants rather than exact counts where it matters.

### `MemberSlotPresserTest`

Subject: [`MemberSlotPresser`](../src/client/java/org/wynnvets/distribute/distributor/MemberSlotPresser.java)

Pins which resource the NoAspects opt-out list gates in `MemberSlotPresser`'s nested `Resource` enum (what can be sent: aspects, tomes, emeralds): aspects only, so tomes and emeralds are never withheld from opted-out members. It also fixes the number of enum values, so a new resource must be given an answer here. Only the nested enum is touched, which loads without running the outer class's initialiser.

### `ObjectivesDistributorTest`

Subject: [`ObjectivesDistributor`](../src/client/java/org/wynnvets/distribute/distributor/ObjectivesDistributor.java)

`ObjectivesDistributor` implements `@objectives` distribution: it reads each member tile's lore to decide who completed the guild objective, then splits the reward count evenly among the completers. Pins `hasCompletedObjective` (header-anchored, the first non-blank line after it decides, `current >= total`) and `buildDistribution` (even split, random +1 remainder, zero-share recipients dropped, total conserved).

### `RandomDistributorTest`

Subject: [`RandomDistributor`](../src/client/java/org/wynnvets/distribute/distributor/RandomDistributor.java)

`RandomDistributor` implements `@random` distribution, picking recipients from the wapi roster of legacy names. Only its two pure helpers are covered. `filterNames` applies the NoAspects opt-out to the roster before any picking (an empty exclude set keeps every name, and order is preserved). `distinctIgnoringCase` keeps each tile name once, first spelling wins, and must fold case independently of the JVM default locale.

### `SplitDistributorTest`

Subject: [`SplitDistributor`](../src/client/java/org/wynnvets/distribute/distributor/SplitDistributor.java)

`SplitDistributor` runs the three distribution phases (`@graids`, `@objectives`, `@random`) back to back. Pins that `splitCount` divides the total across the three pools conserving it, keeps the pools within one of each other, and hands the remainder to random distinct pools, over the whole range Brigadier can reach.

## `org.wynnvets.distribute.recipients`

### `NameResolverTest`

Subject: [`NameResolver`](../src/client/java/org/wynnvets/distribute/recipients/NameResolver.java)

`NameResolver` turns a wapi v3 guild payload into the names the Members GUI shows on its tiles (the legacy name where a member renamed, otherwise the current name). Pins its four string-in extractors, `extractAllLegacyNames`, `extractUuidToLegacyName`, `extractNameIndex` and `findLegacyName`: their deliberate asymmetries over malformed or uuid-less members, and that every parse failure is fail-open.

### `NoAspectsFilterTest`

Subject: [`NoAspectsFilter`](../src/client/java/org/wynnvets/distribute/recipients/NoAspectsFilter.java)

`NoAspectsFilter` builds the set of tile names excluded from aspect distribution: it parses an opt-out list of UUIDs, then translates them to legacy names using the guild roster. Pins `parseUuids`, `buildExcludedNames` and the ungated arm of `fetchExcludedLegacyNames`, which makes no request. Both halves fail open, so an empty exclude set means nobody is filtered. Not covered: the gated network arm.

## `org.wynnvets.extras`

### `ExtrasCommandsTest`

Subject: [`ExtrasCommands`](../src/client/java/org/wynnvets/extras/ExtrasCommands.java)

Pins that every node of `/wv extras` (`extras`, `sudoku`, `panorama`, and the `on` and `off` under the last) runs when typed bare, and that no `requires` gates any of them. A node with no command of its own makes Brigadier report an unknown command, and Fabric forwards such a client command to the server, so a bare `/wv extras` would leave the client instead of printing its usage line. Several `/wv` subtrees are gated on the player's guild standing; this one is open to everyone. Not covered: running the commands, since an answer goes through Wynntils' chat.

## `org.wynnvets.extras.panorama`

### `PanoramaCommandTest`

Subject: [`PanoramaCommand`](../src/client/java/org/wynnvets/extras/panorama/PanoramaCommand.java)

Pins the text and colour of the reply to `/wv extras panorama on` and `off`, `PanoramaCommand.line(on, retro, failed, download)`. The tree is `ExtrasCommandsTest`'s. Not covered: running the command, which reads the stored setting and answers through Wynntils' chat.

## `org.wynnvets.extras.sudoku`

### `SudokuBoardTest`

Subject: [`SudokuBoard`](../src/client/java/org/wynnvets/extras/sudoku/SudokuBoard.java), [`SudokuGrid`](../src/client/java/org/wynnvets/extras/sudoku/SudokuGrid.java)

`SudokuBoard` is one player's board for one day, and `SudokuGrid` the rules and solver over its digits, reached through the board. Pins the cells and fills, the rule check, pencil marks and hints, the status line, the stored form, and the board a reopen picks along with the board it keeps aside. Not covered: `SudokuScreen`, which draws the board and owns the geometry and keys, and cannot load under the harness.

### `SudokuClientTest`

Subject: [`SudokuClient`](../src/client/java/org/wynnvets/extras/sudoku/SudokuClient.java)

`SudokuClient` is the sudoku's traffic with the server. Pins the puzzle parse, the frame's fields, who can send what, and the chat lines and board state a reply turns into. Not covered: the network send and the stored copy, which go through the socket and `VetsConfig`.

### `SudokuGridTest`

Subject: [`SudokuGrid`](../src/client/java/org/wynnvets/extras/sudoku/SudokuGrid.java)

`SudokuGrid.solve` backtracks, and a hint asks it on the render thread about a puzzle a server sent. Pins that it still solves hard puzzles and gives up on one that would take far too long. Every call runs under a 10 s timeout.

## `org.wynnvets.fetcher.lookup`

### `MojangCooldownTest`

Subject: [`MojangCooldown`](../src/client/java/org/wynnvets/fetcher/lookup/MojangCooldown.java)

`MojangCooldown` is a static cooldown gate: after a 429 from the legacy Mojang endpoint, the lookup provider skips that host until the recorded cutoff passes. Pins the default state, the 60 second default duration, explicit durations, and the rule that the longest cutoff wins. It reads the real wall clock, so it checks bounded ranges rather than exact values.

### `PlayerLookupTest`

Subject: [`PlayerLookup`](../src/client/java/org/wynnvets/fetcher/lookup/PlayerLookup.java)

`PlayerLookup` runs a name through a provider cascade and, when nothing hits, reports why. Pins `runCascade` with fake providers: the failure reason for each mix of definite misses, transient misses and abstentions, from ordinary providers and from `authoritative()` ones (Mojang's two in production), and that a hit stops the cascade. Not covered: the real providers' HTTP calls and `resolve`'s single-flight map.

## `org.wynnvets.fetcher.lookup.providers`

### `PlayerDbProviderTest`

Subject: [`PlayerDbProvider`](../src/client/java/org/wynnvets/fetcher/lookup/providers/PlayerDbProvider.java)

Pins how `PlayerDbProvider.translate` turns a PlayerDB reply (status and body) into a cascade outcome. PlayerDB answers an unknown name with HTTP 400 and `code: "minecraft.invalid_username"`, which must read as a definite miss, not an outage. Not covered: `lookup`'s HTTP call.

### `VetsSnapshotProviderTest`

Subject: [`VetsSnapshotProvider`](../src/client/java/org/wynnvets/fetcher/lookup/providers/VetsSnapshotProvider.java)

Pins how `VetsSnapshotProvider.translate` turns a `check_membership` snapshot (or none) into a cascade outcome: no snapshot abstains, an unusable `target_uuid` is a transient miss, a good one is a hit carrying the snapshot. Not covered: `lookup`, which reads the connection state from `V1ApiManager`, and `requestSnapshot`, which sends the frame.

## `org.wynnvets.fetcher.ondemand`

### `CheckReportRendererTest`

Subject: [`CheckReportRenderer`](../src/client/java/org/wynnvets/fetcher/ondemand/CheckReportRenderer.java)

Pins three pure line builders of the `/wv check` block, as `Component.getString()`: the Guild line's decision table (`guildLine`), the Discord link line's `(hiatus)` annotation (`discordLinkLine`), and the "Last seen" fallback line (`lastSeenFallbackLine`). Not covered: the send wrappers and the tab-list, clock and chat reads in `renderCheck`.

### `LeaderboardFetcherTest`

Subject: [`LeaderboardFetcher`](../src/client/java/org/wynnvets/fetcher/ondemand/LeaderboardFetcher.java)

`LeaderboardFetcher` fetches the server's all-time ranking for `/wv list xp` or `/wv list graids` and prints it the way `/gu list` prints guild XP. Pins `parse` (a row's rank comes from its position in `entries`, and `value` is read as a `long`) and `format` (the heading, the row text and colours, the `SHOWN` cut-off and the empty list). Not covered: the request.

### `OnlineMemberServiceTest`

Subject: [`OnlineMemberService`](../src/client/java/org/wynnvets/fetcher/ondemand/OnlineMemberService.java)

`OnlineMemberService.merge` combines the tab list, the connected-user list and the Wynntils guild data. Pins four of its steps: `overlayRoster` (the server's polled roster laid over the Wynntils-derived maps), `trustedTabEntries` (the tab list's guild column is read only for a Returners member), `supplementConnected` (the server's connected vetsmod users added to the name maps: every tier gets a display name, only guild tier can be resolved from a tab name) and `graceCandidates` (the names the grace cache may remember, guild tier only). Not covered: the rest of `merge`, which reads Wynntils models and the tab list.

### `ReturnersRosterProbeTest`

Subject: [`ReturnersRosterProbe`](../src/client/java/org/wynnvets/fetcher/ondemand/ReturnersRosterProbe.java)

`ReturnersRosterProbe` checks whether a UUID is in a guild's wapi roster, and returns membership plus a best-effort rank and legacy name. Pins `analyzeRoster` (membership comes from a shape-agnostic walk of the whole payload, while rank and legacy name come only from the `members.<rank>.<name>` shape) and `membershipFromResponse`, the pure step both HTTP methods share: a status other than 200, or a body that is not a JSON object, is `UNKNOWN`, never absence. Not covered: the HTTP calls.

### `TimeLabelsTest`

Subject: [`TimeLabels`](../src/client/java/org/wynnvets/fetcher/ondemand/TimeLabels.java)

`TimeLabels` formats relative dates and ages: a day-level date label, a coarse years/months/days label, and a seconds-based age. Pins `humanizeAge` at each unit boundary and the two date labels in both their forms, through the overloads that take an explicit `today` and zone and so read no clock, including the evening on which the UTC date is a day ahead of the local one. The String overloads read the clock, so each has one assertion on an input that cannot straddle a unit boundary on any day, skipped if midnight passes during the test.

## `org.wynnvets.fetcher.polling`

### `LaurelPollerTest`

Subject: [`LaurelPoller`](../src/client/java/org/wynnvets/fetcher/polling/LaurelPoller.java)

`LaurelPoller.parse` turns the server's `/v1/outbound/laurels` body into an immutable `LaurelStandings`, and the body is untrusted input to a render-thread lookup. Pins that a bad entry costs only itself (each skip rule), the first-wins rule for a repeated player and metric, the column order of a player's laurels, the reading of `collect`, and that a body of the wrong shape gives `null` so `PolledJson` keeps its snapshot. Only `parse(String)` is exercised, so there is no network.

### `PolledJsonMapTest`

Subject: [`PolledJsonMap`](../src/client/java/org/wynnvets/fetcher/polling/PolledJsonMap.java)

`PolledJsonMap` is a flat string-to-string JSON map fetched from the VetsMod server on a schedule and published as an immutable snapshot, with two production instances: `WYNN_ALIASES` (keys case-folded) and `GUILD_ROSTER` (keys left as-is). Pins that the key normaliser applies at both ingest and lookup, the cold-cache contract (empty snapshot, null get), snapshot stability across polls, and parse-failure and value-filtering behaviour. Only `parse(String)` is exercised, so there is no network.

### `PolledJsonTest`

Subject: [`PolledJson`](../src/client/java/org/wynnvets/fetcher/polling/PolledJson.java)

`PolledJson` is the package-private poller under `PolledJsonMap`, `SupportersPoller` and `LaurelPoller`: it fetches one endpoint on a schedule, parses the body with a caller-supplied function and publishes the immutable result as a snapshot. Pins the rule all three rely on, that a snapshot is replaced only by a parse that returns a value, and that a `null` result or a thrown exception leaves it alone. Only `publish(String)` and `snapshot()` are exercised, so there is no network and no thread.

### `PollingServiceTest`

Subject: [`PollingService`](../src/client/java/org/wynnvets/fetcher/polling/PollingService.java)

`PollingService` owns a poller's lifecycle: a named daemon scheduled executor that runs a caller-supplied task at a fixed rate, with idempotent `start` and a `stop` that can be followed by a fresh `start`. Pins start and stop behaviour, the initial delay, the thread identity, the guard that keeps an escaping `Error` from cancelling the schedule, and how `pollOnlyWhile` skips a run and `pollStaleNow` makes up for it. Not pinned: a start after a stop and an interrupt during `stop`, since nothing in the mod calls `stop`. The tests run real threads and the Gradle `test` task has no timeout, so every wait must be bounded, and assertions rely on latches and tick counts rather than elapsed time.

### `StaffRanksPollerTest`

Subject: [`StaffRanksPoller`](../src/client/java/org/wynnvets/fetcher/polling/StaffRanksPoller.java)

`StaffRanksPoller` caches the staff the server reports online, keyed by lower-cased username, from a periodic `/v1/outbound/staff` fetch, with a push overlay from `staff_online` / `staff_offline` frames on top. Pins what one parsed response leaves in the poll cache (a name the next response lacks is dropped, an unparseable body changes nothing, a retired captain is not kept) and the overlay: a pushed rank wins over the poll, a poll that started after a push drops it only when the response lacks the name, a nameless offline resolves by uuid, and clearing the overlay leaves the poll map. Not pinned: the swap's atomicity.

## `org.wynnvets.guild`

### `GuildCheckResultTest`

Subject: [`GuildChecker.GuildCheckResult`](../src/client/java/org/wynnvets/guild/GuildChecker.java)

`GuildCheckResult` is the nested enum that records the outcome of the guild check (unknown, Returners, other guild, guildless) and is stored in the player's config as a raw long. Pins that storage mapping against literals, never against `ordinal()`, with `fromPersistedValue` inverting it and degrading to `UNKNOWN` for anything unrecognised. Also pins `contradicts`, the test the recheck poll clears the cached result on, and `isDefinitive`, the flag a finished guild check passes to `reconcileRegistration`. Only the nested enum is exercised, so `GuildChecker` itself, which reaches `VetsConfig` and Wynntils, is never initialised.

### `GuildCheckerOwnerTest`

Subject: [`GuildChecker`](../src/client/java/org/wynnvets/guild/GuildChecker.java)

The stored `/gu stats` result and the username of the account that made it (`vetsGuildCheckOwner`) are kept per install, so a world join by a different account must not inherit the result. Pins `ownedByOtherAccount(owner, current)`, the pure rule that decides it: an empty owner (a legacy result) is adopted, names compare ignoring case, any other difference is another account. Not covered: the rest of `GuildChecker`, which reaches `VetsConfig` and the player.

### `RegistrationTierTest`

Subject: [`GuildStateManager`](../src/client/java/org/wynnvets/guild/GuildStateManager.java)

Pins the pure parts of the presence registration: which tier a player registers under (`registrationTier`) and when a cached registration is retracted (`shouldRetract`, the rule that an unknown guild state is not ineligibility). Not covered: `sendRegistrationIfReady` and `reconcileRegistration`, which read the player, Wynntils and `UnlockManager`.

### `RelayRankTest`

Subject: [`GuildStateManager`](../src/client/java/org/wynnvets/guild/GuildStateManager.java)

Pins `firstKnownRank`, which picks the rank a queued Returner's `/g` line is relayed with: Wynntils' own, then the server-confirmed staff rank with a capital, then the stored one. Not covered: `LastKnownRank`, which reaches `VetsConfig` and the player's account.

### `ReturnersReauthTest`

Subject: [`ReturnersReauth`](../src/client/java/org/wynnvets/guild/ReturnersReauth.java)

`ReturnersReauth` re-sends the auth frame when the player joins Returners mid-session. Pins its pure parts: `shouldReauth`, the condition each attempt sends on; `isTransient`, which failure details count as temporary-server failing to reach dazebot's introspection rather than a verdict on the key; the in-progress window a join opens, which the invite gate reads; and the disconnect fence. Not covered: `onJoinedReturners` and its attempts, which read `UnlockManager`, `V1ApiManager` and Wynntils' tick scheduler.

### `StaffRankCheckerTest`

Subject: [`StaffRankChecker`](../src/client/java/org/wynnvets/guild/StaffRankChecker.java)

`StaffRankChecker` decides whether the player is guild staff by running `/gu rank` and classifying Wynncraft's reply. Pins its three response predicates (unauthorised, authorised and not-in-guild) and the combined `isStaffRankReply` that `ChatLogMixin` hides replies with. The predicates need every fragment with the first at the start of the line (so a reply quoted after a name does not match), never fire on each other's real server lines, and fold case with `Locale.ROOT` so a Turkish default locale does not break recognition.

## `org.wynnvets.items`

### `ItemDefinitionsTest`

Subject: [`ItemDefinitions`](../src/client/java/org/wynnvets/items/ItemDefinitions.java), [`definitions.yml`](../src/client/resources/definitions.yml)

`ItemDefinitions` loads per-category lists of item-name regexes, plus the `min_rerolls` filter/threshold pairs, from `definitions.yml` and answers name-matching queries against them. Pins per-pattern case sensitivity, full-match semantics, every section dropping an empty entry, the `isLegacy` veto in `isUnenchanted`, a repeated section failing the parse, and what the real file says of particular items. The suite reloads the real `definitions.yml` after every test, since `load()` clears all collections.

### `LegacyLoreTextTest`

Subject: [`LegacyLoreText`](../src/client/java/org/wynnvets/items/LegacyLoreText.java)

Pins the string-level rules the legacy-item code applies to tooltip and lore text. They live in `LegacyLoreText` rather than in `LegacyItemHandler` because that class initialises `ItemStack` in its static initialiser, which the unit-test runtime (no Minecraft bootstrap) cannot do.

### `LegacyTooltipRendererTest`

Subject: [`LegacyTooltipRenderer`](../src/client/java/org/wynnvets/items/LegacyTooltipRenderer.java)

`LegacyTooltipRenderer` strips the percentage suffix Wynntils or wynnmod appends to an item's name before matching the name against `definitions.yml`. Pins `stripPercentSuffix` on each form the two mods write. Not covered: rewriting a tooltip, which needs the hovered stack and the config.

### `TooltipRealignerTest`

Subject: [`TooltipRealigner`](../src/client/java/org/wynnvets/items/TooltipRealigner.java)

`TooltipRealigner` moves a rewritten tooltip's centred lines and right-aligned values to fit its new width. Pins which lines count as which, on the line shapes seen in item dumps, how the original layout's width is read, and that the text keeps its styles. Widths come from a made-up font. Not covered: the real glyph widths, which come from Wynncraft's resource pack.

## `org.wynnvets.laurels`

### `LaurelCommandsTest`

Subject: [`LaurelCommands`](../src/client/java/org/wynnvets/laurels/LaurelCommands.java)

`LaurelCommands` is `/wv laurels`. Pins its pure parts: which steps `update` runs for the server's `collect` list, how `runSteps` chains them, the fields of the frames it sends, and the chat lines an ack becomes. Not covered: the command tree and the network send.

### `LaurelMetricTest`

Subject: [`LaurelMetric`](../src/client/java/org/wynnvets/laurels/LaurelMetric.java)

`LaurelMetric` pairs each vets metric with the name the server calls it and the column of `laurels.png` that draws it. A change to either side breaks the other without failing the laurels fetch (a renamed metric is refused in a `laurels_set` frame, and a renamed `xp` or `graids` makes `/wv list` 404; a moved column fails nothing), so the suite pins both as literals rather than deriving them from the enum.

### `StreakCrawlTest`

Subject: [`StreakCrawl`](../src/client/java/org/wynnvets/laurels/StreakCrawl.java)

`StreakCrawl` reads each Members tile's `- Streak: N` lore line and uploads the numbers. Pins its pure parts: `parseStreak` (what counts as the line), `streakEntries` (the frame's entries, and the names left out because the server refuses a frame over a name that is not a username), `invalidNamesLine` (the yellow line naming those) and `okLines` (the chat lines for the server's ack). Not covered: the walk itself (`run`), which drives the Members menu.

## `org.wynnvets.listeners`

### `PartyRosterListenerTest`

Subject: [`PartyRosterListener`](../src/client/java/org/wynnvets/listeners/PartyRosterListener.java)

`PartyRosterListener` captures the player's Wynncraft party and reports it to the anni backend as an `anni_party_observation` frame. Pins its pure gate `shouldSend`: a frame is sent only if the player has the report on, the anni stamp is within plus or minus two hours of now (inclusive; the public `inActiveWindow` that `AnniPartyReporter` also reads), and the snapshot's `organiser_usernames` share a name, ignoring case, with the party's leader or members. Not covered: the scheduling, which has no seam and is verified in game.

### `RankChangeListenerTest`

Subject: [`RankChangeListener`](../src/client/java/org/wynnvets/listeners/RankChangeListener.java)

`RankChangeListener` watches guild rank-change chat messages and forwards alerts for them. Pins `classify`, which labels a change as `kick`, `ban`, `mote` or nothing, and the duplicate-suppression helpers `wasRecent`, `recordRecent` and `prune`, which keep a bounded, expiring set of recent fingerprints.

### `UrlWrapJoinerTest`

Subject: [`UrlWrapJoiner`](../src/client/java/org/wynnvets/listeners/UrlWrapJoiner.java)

`UrlWrapJoiner.join` joins a URL that Wynncraft hard-broke across chat lines, reading the raw line (before Wynntils' unwrap folds each newline and its prefix into one space) and gluing the fragments in the unwrapped message. Pins three captures from an in-game session (a URL broken in place; a word wrap that kept its trailing space; one that dropped it) and the rules on synthetic lines: a break is hard only with no space before the newline and a non-space start on the next line, a chain continues only while a fragment fills its line, only the first occurrence is joined, and a chain the unwrapped text does not hold changes nothing.

### `WynntilsEventListenerTest`

Subject: [`WynntilsEventListener`](../src/client/java/org/wynnvets/listeners/WynntilsEventListener.java)

`onGuildChat` relays each native guild line once: `recordSentFingerprint` remembers what a sender said and `wasSentRecently` asks whether the next line is a second copy of it. A line it wrongly matches is not relayed to Discord. The suite pins those two; their state is static, so each test uses a sender of its own.

## `org.wynnvets.mwe.anni`

### `AnniPartyReporterTest`

Subject: [`AnniPartyReporter`](../src/client/java/org/wynnvets/mwe/anni/AnniPartyReporter.java)

`AnniPartyReporter` listens to anni snapshot updates and asks `PartyRosterListener` to recapture the party. Pins its pure decision `shouldRecapture`: true when the case-folded organiser set changed in any direction, or when the anni window opened, and false otherwise, so the window closing and updates that change neither recapture nothing.

## `org.wynnvets.mwe.anni.aggressive`

### `GhostsPromptHandlerTest`

Subject: [`GhostsPromptHandler`](../src/client/java/org/wynnvets/mwe/anni/aggressive/GhostsPromptHandler.java)

`GhostsPromptHandler` prints a clickable "/toggle ghosts none" suggestion when the player enters the anni zone while aggressive mode is active. Only its pure leaf `promptLead` is covered: the prompt's opening words say the anni is starting soon before the stamp, and underway from it on, since the aggressive gate's hot window runs past the start. An unknown stamp (0) says starting soon.

## `org.wynnvets.mwe.anni.bossbar`

### `VetsBossBarContentBuilderTest`

Subject: [`VetsBossBarContentBuilder`](../src/client/java/org/wynnvets/mwe/anni/bossbar/VetsBossBarContentBuilder.java)

`VetsBossBarContentBuilder` builds the synthetic anni boss bar's text. Pins the seeking variant's RSVP chip for each notice the server can send, in both of its spellings (`rsvp.notice`'s bare `hard` / `soft` and `attendance.notice_effective`'s raw enum value), with its colour; the won't-be-assigned line that replaces the chip; and the assigned variant's all-TBD bar for a player registered for a specific role but not yet placed. Every test builds 80 minutes before the anni, so the countdown gate short-circuits before `AnniZone.isInZone` and that class never loads.

## `org.wynnvets.mwe.anni.command`

### `AnniRsvpCommandTest`

Subject: [`AnniRsvpCommand`](../src/client/java/org/wynnvets/mwe/anni/command/AnniRsvpCommand.java)

Pins the line `/wv anni rsvp` prints on an ok ack (`successComponent`) as text and, for the revoke lines, colour: a revoke whose ack says `nothing_to_withdraw`, a revoke that withdrew one or whose server sent no `result`, and the hard and soft lines. Not covered: the dispatch, the authentication guard and the follow-up snapshot pull.

## `org.wynnvets.mwe.anni.mode`

### `AnniModeTest`

Subject: [`AnniMode`](../src/client/java/org/wynnvets/mwe/anni/mode/AnniMode.java)

`AnniMode` is the three-value enum (silent, passive, aggressive) for how much anni functionality a user runs, persisted in config as a lowercase string. Pins its two string conversions, `toConfigValue` and `fromString`: both fold case with `Locale.ROOT`, so a Turkish default locale neither writes a dotless "passıve" nor fails to read the modes back, and unknown or null input reads as `SILENT`. Not covered: `fromConfig`, which reaches `VetsConfig`.

## `org.wynnvets.mwe.anni.network`

### `AnniRsvpClientTest`

Subject: [`AnniRsvpClient`](../src/client/java/org/wynnvets/mwe/anni/network/AnniRsvpClient.java)

Pins how `AnniRsvpClient.parseAck` reads an `anni_rsvp_response` frame into an `Ack(ok, detail, result)`, including that each optional field reads as null when absent, JSON null or not a string. Not covered: the FIFO queue, the 8 s deadline and the frame send.

## `org.wynnvets.mwe.anni.outline`

### `AnniOutlinePaletteTest`

Subject: [`AnniOutlinePalette`](../src/client/java/org/wynnvets/mwe/anni/outline/AnniOutlinePalette.java)

`AnniOutlinePalette.chatFormattingForRole` maps an anni role code to the `ChatFormatting` colour the highlight overlay uses, falling back to gray; the chat surfaces read the same table through `AnniHoverBuilder.roleColor`, which delegates here. Pins the table, the gray fallback for null, empty, unknown and untrimmed input, and that the case fold is independent of the JVM default locale. The palette declares no static state and no Wynntils types, so a test can load it without running any of Wynntils' initializers.

## `org.wynnvets.mwe.anni.render`

### `AnniCommandRendererTest`

Subject: [`AnniCommandRenderer`](../src/client/java/org/wynnvets/mwe/anni/render/AnniCommandRenderer.java)

`AnniCommandRenderer` builds the chat output of `/wv anni`. Pins `render`'s null contract (an external user with an announced anni gets `null`, so the caller falls back to the legacy stamp text), string-form goldens for the mode-switch block, the prediction line and the countdown, and the boundaries of the two hour formatters. The goldens are `Component.toString()` strings, tied to Minecraft's string form. The suite forces the external branch to avoid reaching `VetsConfig`. The prediction tests read the real clock and skip if it moved 30 minutes or more during the call.

### `AnniHoverBuilderTest`

Subject: [`AnniHoverBuilder`](../src/client/java/org/wynnvets/mwe/anni/render/AnniHoverBuilder.java)

A role's link comes with the snapshot, and Minecraft does not check the scheme of a link a mod builds. Pins that `safeOpenUrl` makes a click only of web links.

### `AnniOnboardingBlocksTest`

Subject: [`AnniOnboardingBlocks`](../src/client/java/org/wynnvets/mwe/anni/render/AnniOnboardingBlocks.java)

`AnniOnboardingBlocks.vetsNotAnnouncedRegistrationBlock` builds the registration block `/wv anni` shows when no anni is announced. Pins, as `Component.toString()` goldens (tied to Minecraft's string form), the two shapes a test can build: the nudge to choose roles for a user without a registration or roles, and the fill-only explainer for a registered user with no roles. Also pins that the block is `null` for a player with roles (their roles go beside the dashboard link) and that `vetsNotAnnouncedRoles` is `null` for everyone else. Not covered: the roles line itself, because its role chips reach `VetsConfig`.

### `AnniStatusSectionsTest`

Subject: [`AnniStatusSections`](../src/client/java/org/wynnvets/mwe/anni/render/AnniStatusSections.java)

`AnniStatusSections` builds the individual lines of the `/wv anni` status output: assigned role, attendance chance, party assignment, the RSVP upgrade prompt, and the own-role lookup. Pins `Component.toString()` goldens (tied to Minecraft's string form) for the arms that do not reach `VetsConfig`, and `findOwnRole`. Not covered: the arms that need `VetsConfig`, such as the registration section, role chips, the RSVP section and party blocks with a party.

## `org.wynnvets.mwe.anni.state`

### `AnniSnapshotsTest`

Subject: [`AnniSnapshots`](../src/client/java/org/wynnvets/mwe/anni/state/AnniSnapshots.java)

`AnniSnapshots` holds the four shared accessors the anni diffing code uses to read the assigned role, the party ordinal, the party world and the RSVP notice from an `AnniSnapshot`. Pins that each returns the field when present and `null` when any nested object is missing or the snapshot itself is `null`, which is a legal cache state, and two arms that look redundant: party ordinal 0 reads as unassigned, and a revoked RSVP reads as absent. The null cases are one test per accessor so a single deleted guard shows up as a single failure.

### `AnniWindowsTest`

Subject: [`AnniWindows`](../src/client/java/org/wynnvets/mwe/anni/state/AnniWindows.java)

`AnniWindows` holds the shared anni timing constants and two predicates: `inHotWindow(secondsUntil)`, true from two hours before the anni stamp until 30 minutes after it, and `hotWindowClosed(anchorStamp, now)`, the watcher's inverted form of the close edge. Pins both predicates at their boundaries, with both edges inclusive and the two predicates breaking at the same second.

## `org.wynnvets.rendering.colors`

### `ColorMathTest`

Subject: [`ColorMath`](../src/client/java/org/wynnvets/rendering/colors/ColorMath.java)

`ColorMath` is arithmetic on one colour: its channels, luma, strongest channel and the mod's single RGB interpolation. Pins the interpolation (and its `double` overload) for `t` in `[0, 1]`, the only range its callers feed. Not pinned: what it does outside that range, which `ColorMath`'s Javadoc describes. The class has no supertypes, no static fields and no Minecraft imports, so the suite loads no Minecraft.

### `RecoloursTest`

Subject: [`Recolours`](../src/client/java/org/wynnvets/rendering/colors/Recolours.java)

`Recolours` is the mod's whole-image recolouring: factories returning an `IntUnaryOperator` on one `0xAARRGGBB` pixel, each keeping alpha and clamping. Pins `scale`, `hueOnly`, `ramp`, the outline rules (`Outline.greyBelow`, `Outline.keepNeutralBelow`) and `outlineCutoff`, pixel by pixel. The multiply, tint and contrast factories are pinned through `TintFactorsTest`.

### `VanillaGuiColorsTest`

Subject: [`VanillaGuiColors`](../src/client/java/org/wynnvets/rendering/colors/VanillaGuiColors.java)

`VanillaGuiColors` holds the vanilla container colours the mod draws in, as ARGB for `GuiGraphicsExtractor`. Pins that every one is opaque, since `text` skips a colour whose alpha is 0 and `fill` blends one in at alpha 0, so an RGB value draws nothing. It finds the constants by reflection, so a colour added later is checked without touching the test. The class holds constants only, so the suite loads no Minecraft.

## `org.wynnvets.rendering.image`

### `PixelDrawingTest`

Subject: [`PixelDrawing`](../src/client/java/org/wynnvets/rendering/image/PixelDrawing.java)

Pins `PixelDrawing`'s guarded fill, edge, outline, nine-slice and stack on `Pixels`.

### `PixelsTest`

Subject: [`Pixels`](../src/client/java/org/wynnvets/rendering/image/Pixels.java)

`Pixels` is a plain ARGB image. Pins its size guard, rectangles, per-pixel apply, copies and mean.

### `PngCodecTest`

Subject: [`PngCodec`](../src/client/java/org/wynnvets/rendering/image/PngCodec.java)

`PngCodec` writes PNGs in plain Java and decodes through Minecraft's `NativeImage`. Pins that the written PNG reads back pixel for pixel and that `pngSize` reads the header alone. Loom puts the natives on the test classpath, so the decoder works under JUnit.

## `org.wynnvets.rendering.panorama`

### `HostedCubeMapTextureTest`

Subject: [`HostedCubeMapTexture`](../src/client/java/org/wynnvets/rendering/panorama/HostedCubeMapTexture.java)

`HostedCubeMapTexture` is Vetlas's cube map texture (a `CubemapTextureProvider`), built from six PNGs held in memory instead of files of the resource packs, so a resource reload never reads the disk. Pins the one part that needs no running client: which face each layer takes. Not covered: building the texture, which needs a client.

### `HostedPanoramaTest`

Subject: [`HostedPanorama`](../src/client/java/org/wynnvets/rendering/panorama/HostedPanorama.java)

`HostedPanorama` pins the two panoramas vetsmod hosts on i.wynnvets.org, Old Detlas and Vetlas: each face's address, size and SHA-256, the path it is kept at, and the folder's name. The suite pins the pins' shape and that every pin feeds the folder's name, since a wrong one only shows as a failed download in game. Not covered: whether the hosted files match the pins, which needs the network; the download checks it at run time.

### `PanoramaDownloadsTest`

Subject: [`PanoramaDownloads`](../src/client/java/org/wynnvets/rendering/panorama/PanoramaDownloads.java)

`PanoramaDownloads` downloads a hosted panorama when something first wants it, and keeps it whole or not at all. Pins its checks over six faces made in the test, each pinned to its own bytes, so no test reaches i.wynnvets.org: a download keeps a face only when it is the pinned file, and reading a kept set checks every face again, deleting a set that changed or lacks a face and latching one that cannot be read. `get` is tested against a local HTTP server. Not covered: the threads, which need a running client.

## `org.wynnvets.rendering.territory`

### `TerritoryLineManagerTest`

Subject: [`TerritoryLineManager`](../src/client/java/org/wynnvets/rendering/territory/TerritoryLineManager.java)

`TerritoryLineManager.boundsIn` reads the bounds `/wv line` draws out of the territory API's answer, once, when it arrives. Pins the order of the corners and that an answer of another shape costs only the territory it is wrong about.

## `org.wynnvets.retro`

### `LivePackTest`

Subject: [`LivePack`](../src/client/java/org/wynnvets/retro/LivePack.java)

`LivePack` answers what the retro pack drawn right now holds: the pack's copy of Wynncraft's unique tooltip border, its other copies of Wynncraft's textures, the vanilla item definitions it copied, the items it generated, the `image_edits` it painted and the Avomod item models it left as Avomod's. Pins that every answer is true or present only while the pack is drawn and only if its generation wrote it.

### `RetroCommandsTest`

Subject: [`RetroCommands`](../src/client/java/org/wynnvets/retro/RetroCommands.java)

`RetroCommands` builds the Brigadier `/wv retro` tree. Pins that the tree has the shape its Javadoc documents, and what the parts commands work out. Not covered: running a command, since an answer goes through Wynntils' chat and a stored setting through `VetsConfig`.

### `RetroModeManagerTest`

Subject: [`RetroModeManager`](../src/client/java/org/wynnvets/retro/RetroModeManager.java)

`RetroModeManager` holds the retro mode's state. Pins the live flag (which finished reload may say the retro pack is drawn), which report counts as the live one, `isLiveOnWynncraft`, the rule file it keeps for the session, the parts that are on (read outside the game as every part), what turning retro on says about the resources (`enableOutcome`), and when a finished fetch of the old clients' files queues a reload (`reloadAfterFetch`). Not covered: the setting, which goes through `VetsConfig`, and the latch, which posts a chat line through Wynntils; `RetroPackResourcesTest` reaches the latch through the pack, which swallows that line's failure.

### `WynntilsConfigOverridesTest`

Subject: [`WynntilsConfigOverrides`](../src/client/java/org/wynnvets/retro/WynntilsConfigOverrides.java), [`WynntilsSettings`](../src/client/java/org/wynnvets/retro/WynntilsSettings.java)

`WynntilsConfigOverrides` switches Wynntils settings while retro is on and puts them back. Pins its snapshot as stored in `retroWynntilsSnapshot` (the text form) and what applying and restoring do to a setting, over fakes standing in for `WynntilsSettings` and its `Setting`. Not covered: `LiveWynntilsSettings`, which needs Wynntils running.

## `org.wynnvets.retro.manifest`

### `AssetSectionsTest`

Subject: [`AssetSections`](../src/client/java/org/wynnvets/retro/manifest/AssetSections.java), [`Recipe`](../src/client/java/org/wynnvets/retro/manifest/Recipe.java)

Pins the parser's reading of `AssetSections`: the image edits, copies, recipes, blank textures, Wynntils textures and language.

### `ManifestParserTest`

Subject: [`RetroManifest`](../src/client/java/org/wynnvets/retro/manifest/RetroManifest.java), [`ManifestYaml`](../src/client/java/org/wynnvets/retro/manifest/ManifestYaml.java)

Pins `RetroManifest`'s parser on what every section's mapping must satisfy (no repeated keys, rows in file order, patterns that compile and are not empty, entries of the right shape), the empty manifest and its immutability, and the Wynntils settings. Each family's own rows are `TextureSectionsTest`'s, `ModelSectionsTest`'s, `AssetSectionsTest`'s, `StackSectionsTest`'s and `ScreenSectionsTest`'s.

### `ModelSectionsTest`

Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java), [`ItemTables`](../src/client/java/org/wynnvets/retro/manifest/ItemTables.java)

Pins the parser's reading of `ModelSections` and `ItemTables`: the item models, equipment and potion rows, the tables and the order of a table's rows against the item models'. An `item_models` row with a key it does not use is `ManifestParserTest`'s.

### `PartSectionsTest`

Subject: [`PartSections`](../src/client/java/org/wynnvets/retro/manifest/PartSections.java)

Pins the parser's reading of `PartSections`. An empty file's lack of rows is `ManifestParserTest`'s.

### `RetroPartTest`

Subject: [`RetroPart`](../src/client/java/org/wynnvets/retro/manifest/RetroPart.java)

`RetroPart` names the parts of retro, and holds the stored form of those turned off, `retroPartsOff`. Pins the names' lookup and the stored form's round trip.

### `ScreenSectionsTest`

Subject: [`ScreenSections`](../src/client/java/org/wynnvets/retro/manifest/ScreenSections.java)

Pins the parser's reading of `ScreenSections`: the container and glyph titles, the slot fills (their slots, `glass` and `open`) and values, and the hidden inventory effects.

### `ShippedAssetsTest`

Subject: [`AssetSections`](../src/client/java/org/wynnvets/retro/manifest/AssetSections.java)

Pins the shipped asset rows against the client jar: the source copies and recipes, the image edits, the Wynntils frames and the language.

### `ShippedBundledArtTest`

Subject: the art under [`retro/vanilla_tweaks`](../src/client/resources/retro/vanilla_tweaks), against [`retro.yml`](../src/client/resources/retro.yml)

The jar bundles Vanilla Tweaks' art, and this suite pins, against the shipped rules, that each texture is one this game has and one the retro pack draws from its bundle, so nothing ships unused. vetsmod's own art, the main menu's panorama, is downloaded and not bundled, so it is `ShippedPanoramaTest`'s.

### `ShippedEquipmentTest`

Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java)

Pins the shipped equipment rows: that every Wynncraft equipment asset (taken from the pack) has a row, and that the vanilla armour the rows name exists.

### `ShippedItemModelsTest`

Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java), [`ItemTables`](../src/client/java/org/wynnvets/retro/manifest/ItemTables.java), the `ingredients` rows of [`retro.yml`](../src/client/resources/retro.yml)

Pins the shipped item model rows and tables against the client jar and vetsmod's own assets: that the rows cover the pinned models (Wynncraft item models, taken from the pack, mapped to what their stub shows) and send them to the art each row names, that every stub is held like the item it shows and its parent ships with a blank, and the ingredients.

### `ShippedManifestTest`

Subject: [`retro.yml`](../src/client/resources/retro.yml)

Pins the shipped rule file as a file: it loads, holds exactly the known sections, and the client jar's assets are on the test classpath. Its `ShippedFiles` holds what the `Shipped*Test` suites share: the shipped files read as production reads them, and the client jar (Loom's `minecraft-clientOnly`), so the suites check that every vanilla texture, model and equipment asset the files name exists in the game. The Wynncraft pack is not on the test classpath, so the suites pin ids taken from Wynncraft pack `a43ae4e6` and check that the rows cover them and send them where each row says. A new shipped family or section goes in a `Shipped<Family>Test`, and a parser test in `<Family>SectionsTest`.

### `ShippedOldClientsTest`

Subject: the `old_clients` and `old_client_clears` rows of [`retro.yml`](../src/client/resources/retro.yml), read by [`TextureSections`](../src/client/java/org/wynnvets/retro/manifest/TextureSections.java)

Pins the shipped old-client rows against the files each old client has. The old jars are not on the classpath, but their texture names are: [`src/test/resources/retro/old_clients/`](../src/test/resources/retro/old_clients) holds one `<version>.txt` per client, listed from Mojang's jars, names only and no art. Listing a new client follows the recipe in the class Javadoc. The suite tries the real `sources` rows both online, where every old client holds what its rows take, and offline or before the old clients are fetched, where they hold nothing.

### `ShippedPanoramaTest`

Subject: the main menu's panorama rows of [`retro.yml`](../src/client/resources/retro.yml), against [`HostedPanorama`](../src/client/java/org/wynnvets/rendering/panorama/HostedPanorama.java)

Retro's main menu shows Old Detlas, which is downloaded and not bundled, so the jar holds no faces to walk. Pins what the rules and the download must agree on: the rules read the panorama from `VETSMOD` alone, and the download keeps each face where the rules look.

### `ShippedPartsTest`

Subject: [`PartSections`](../src/client/java/org/wynnvets/retro/manifest/PartSections.java), [`PartFilter`](../src/client/java/org/wynnvets/retro/rules/PartFilter.java)

Pins the shipped `parts` rows: that every part has a row, and that the ids the rule file acts on land in the part they should, as `PartFilter` says which part's going off turns an id off.

### `ShippedPotionsTest`

Subject: [`ModelSections`](../src/client/java/org/wynnvets/retro/manifest/ModelSections.java)

Pins the shipped potion rows: that every potion model gets its family's liquid, and that the potion parent draws it under the vanilla bottle.

### `ShippedScreensTest`

Subject: [`ScreenSections`](../src/client/java/org/wynnvets/retro/manifest/ScreenSections.java)

Pins the shipped screen rows: the slot fills' first and last rows, that no slot fill names a container whose title keeps Wynncraft's label, and that each Wynntils setting the rows change is still a field of its feature or overlay. What the rows between pick on each screen, and in which glass, is `RetroSlotsTest`'s.

### `ShippedStacksTest`

Subject: [`StackSections`](../src/client/java/org/wynnvets/retro/manifest/StackSections.java)

Pins the shipped stack rows: that every outlined icon has art, and every gear box type its icon.

### `ShippedTexturesTest`

Subject: [`TextureSections`](../src/client/java/org/wynnvets/retro/manifest/TextureSections.java), [`retro.yml`](../src/client/resources/retro.yml)

Pins the shipped texture rows against the client jar: the sources, the aliases, the variants, the tints and the decisions the rows give the textures Wynncraft repaints. The pinned tint and variant ids are taken from the Wynncraft pack.

### `ShippedVanillaTweaksTest`

Subject: the art under [`retro/vanilla_tweaks`](../src/client/resources/retro/vanilla_tweaks), against [`retro.yml`](../src/client/resources/retro.yml)

The jar bundles Vanilla Tweaks art, so it must be credited, and it must hold none of the art the 2013 packs already give. That nothing of it ships unused is `ShippedBundledArtTest`'s.

### `StackSectionsTest`

Subject: [`StackSections`](../src/client/java/org/wynnvets/retro/manifest/StackSections.java)

Pins the parser's reading of `StackSections`: the stack models, the gear box icons, the outlined icons and the accessory tiers.

### `TextureSectionsTest`

Subject: [`TextureSections`](../src/client/java/org/wynnvets/retro/manifest/TextureSections.java)

Pins the parser's reading of `TextureSections`: the sources, the tints and their likes, the aliases, and the old clients' `old_clients` rows and `old_client_clears` rectangles.

## `org.wynnvets.retro.pack`

### `HttpRangesTest`

Subject: [`HttpRanges`](../src/client/java/org/wynnvets/retro/pack/HttpRanges.java)

`HttpRanges.of(uri)` reads byte ranges of a remote file, which `ZipDirectory` reads an old client's jar through. Pins the checks on what a server answers: only a `206` for exactly the range asked, of exactly its length, is read. Not covered: the download itself, which needs the network.

### `OldClientFetchTest`

Subject: [`OldClientFetch`](../src/client/java/org/wynnvets/retro/pack/OldClientFetch.java)

`OldClientFetch` works out the files one old client's folder holds: it reads the rows' files out of the client's jar and writes each at today's texture id, cleared or blank as the rows say. Pins `fetch` over a jar built in memory by `TestZip`, which `ZipDirectoryTest` shares. Not covered: the background thread that runs `fetch` and the download of the jar, which need the network.

### `OldClientsTest`

Subject: [`OldClients`](../src/client/java/org/wynnvets/retro/pack/OldClients.java)

`OldClients` pins each old client's jar on Mojang's server and keeps the files fetched from it in `vetsmod/retro/<minecraft version>/<client version>/<hash>` folders, one folder per client and set of rows. Pins which sources have a pinned jar and how those folders are worked. How a folder is written is `AtomicFoldersTest`'s. Not covered: the download.

### `PackFilesTest`

Subject: [`PackFiles`](../src/client/java/org/wynnvets/retro/pack/PackFiles.java)

`PackFiles` holds where a resource pack keeps what retro reads and writes: the file of each kind of id and back, the `.mcmeta` of a file, and reading a file's bytes. Pins that a text that is no id has no file, and `jsonFiles`; the rest of the converters are pinned through `GenerationStepsTest`.

### `RetroPackInjectorTest`

Subject: [`RetroPackInjector`](../src/client/java/org/wynnvets/retro/pack/RetroPackInjector.java)

`RetroPackInjector` adds the retro pack to a reload above the highest Wynncraft pack. Pins how it tells Wynncraft's pack (by its id's prefix and a file only it has), which pack is highest, and `isRetroPack`. Not covered: adding the pack to a reload, which needs a running client.

### `RetroPackResourcesTest`

Subject: [`RetroPackResources`](../src/client/java/org/wynnvets/retro/pack/RetroPackResources.java)

`RetroPackResources` is the retro pack as Minecraft's resource manager sees it: an in-memory pack whose files a generator makes on the first request inside its folders (`textures`, `models`, `items`, `equipment`), plus static files (`lang`) read without generating. Pins when generation runs (never while the reload is being created, never for a request outside those folders or in the static one, then once), what is served and listed, and that a failed generation, failed static files and a close each leave an empty pack rather than an exception. The failure test reaches `RetroModeManager.latch`, whose chat line fails at test runtime because it needs Wynntils running; the pack swallows that failure too, and the suite clears the latch afterwards (see `RetroModeManagerTest`).

### `ZipDirectoryTest`

Subject: [`ZipDirectory`](../src/client/java/org/wynnvets/retro/pack/ZipDirectory.java)

`ZipDirectory` reads a zip a piece at a time: it parses the central directory, then reads one entry per range and checks it against the directory (local header, size and CRC-32). Pins that over zips `TestZip` builds in memory, served as `HttpRanges` would serve them.

## `org.wynnvets.retro.pack.generate`

### `BundledArtTest`

Subject: [`BundledArt`](../src/client/java/org/wynnvets/retro/pack/generate/BundledArt.java)

`BundledArt` opens the art the jar bundles, as the pack of one source: Vanilla Tweaks', alone, since vetsmod's own panorama is downloaded. Pins that by reading a real texture of it through `RetroSources`.

### `DrawnArtTest`

Subject: [`DrawnArt`](../src/client/java/org/wynnvets/retro/pack/generate/DrawnArt.java), [`TextureStep`](../src/client/java/org/wynnvets/retro/pack/generate/TextureStep.java)

With a part off, `TextureStep` asks `DrawnArt` which textures the on parts draw and which the off parts leave as Wynncraft's, so that shared art follows what is on the screen. Pins that over rule-file fixtures and in-memory packs for vanilla, the only source, and for Wynncraft above it.

### `GenerationStepsTest`

Subject: [`RetroPackGenerator`](../src/client/java/org/wynnvets/retro/pack/generate/RetroPackGenerator.java), [`GeneratedItemWriter`](../src/client/java/org/wynnvets/retro/pack/generate/GeneratedItemWriter.java), [`StubWriter`](../src/client/java/org/wynnvets/retro/pack/generate/StubWriter.java)

Pins each generation step run alone, or in `RetroPackGenerator.STEPS`' order, over rule-file fixtures and two in-memory packs (`vanilla`, the only source, and `wynncraft`, above it): the order, `TextureStep`, the copies, textures at their live size, generated items, and the stubs. Images go through Minecraft's own PNG decoder, as in play.

### `ModelJsonTest`

Subject: [`ModelJson`](../src/client/java/org/wynnvets/retro/pack/generate/ModelJson.java)

`ModelJson` writes the small JSON files the generator emits, and reads what a model's file names. Pins what `read` and `drawn` answer. The files it writes are pinned through `GenerationStepsTest`.

### `PackOutputTest`

Subject: [`PackOutput`](../src/client/java/org/wynnvets/retro/pack/generate/PackOutput.java)

`PackOutput` holds what one generation has made so far (its files, counts and skipped lines) and the shape every row of a step shares: check the row's ids, try the row, and turn anything that goes wrong into one skipped line. Pins that shape and the writing of a texture.

### `RetroPackGeneratorTest`

Subject: [`RetroPackGenerator`](../src/client/java/org/wynnvets/retro/pack/generate/RetroPackGenerator.java)

Pins the language files `RetroPackGenerator.staticFiles` answers from the rule file alone. `GenerationStepsTest` covers the generation.

### `RetroSourcesTest`

Subject: [`RetroSources`](../src/client/java/org/wynnvets/retro/pack/generate/RetroSources.java)

`RetroSources` is the packs the generator copies art from, one per `RetroSource`. Pins it over in-memory packs and a stand-in for the client's pack list.

### `TintFactorsTest`

Subject: [`TintFactors`](../src/client/java/org/wynnvets/retro/pack/generate/TintFactors.java)

`TintFactors` is the edit a `tints` row makes: the factors it multiplies its source's channels by, and the contrast it changes after them. Pins the factors for each kind of tint and a strength, the contrast, a like's contrast around the named texture's tinted mean, and the tint as a whole.

## `org.wynnvets.retro.render`

### `IdentityMemoTest`

Subject: [`IdentityMemo`](../src/client/java/org/wynnvets/retro/render/IdentityMemo.java), [`WeakIdentityMemo`](../src/client/java/org/wynnvets/retro/render/WeakIdentityMemo.java)

`IdentityMemo` and `WeakIdentityMemo` are the drawing code's caches: one value worked out from one key, kept until a different key by identity asks. The suite uses two distinct but equal strings as keys so a memo that compared by `equals` would show.

### `RetroAccessoriesTest`

Subject: [`RetroAccessories`](../src/client/java/org/wynnvets/retro/render/RetroAccessories.java)

`RetroAccessories` draws an accessory by its level. Pins the pure `itemFor` against the shipped rows. Not covered: reading a stack's level, which needs Wynntils running and a running client.

### `RetroContainerTitlesTest`

Subject: [`RetroContainerTitles`](../src/client/java/org/wynnvets/retro/render/RetroContainerTitles.java)

`RetroContainerTitles` decides the title retro draws on a container (the first matching `container_titles` row, else the readable title, else a `glyph_titles` row, else Wynncraft's label), blanks the player inventory's label on a container that keeps Wynncraft's and on a Wynntils full-screen view, and draws such a container on the live pack's copy of Wynncraft's own texture. Pins `readableTitle`, `title`, `inventoryLabel` and `background` on real `Component` titles built like Wynncraft's. Not covered: drawing the labels and backgrounds, which needs Wynntils' events and the mixin.

### `RetroGuardTest`

Subject: [`RetroGuard`](../src/client/java/org/wynnvets/retro/render/RetroGuard.java)

`RetroGuard` is the failure latch of the drawing code: what it guards throws nothing into the render. Pins that a stopping guard runs nothing after its first failure, a retrying one goes on, neither lets a failure out, an error included, and each answers its fallback for a failure. Not checked: what it logs.

### `RetroHeartFlashTest`

Subject: [`RetroHeartFlash`](../src/client/java/org/wynnvets/retro/render/RetroHeartFlash.java)

`RetroHeartFlash` decides when `RetroHud`'s hearts flash, by vanilla's rules on a row's halves. Pins the timing on plain numbers.

### `RetroHudGlyphsTest`

Subject: [`RetroHudGlyphs`](../src/client/java/org/wynnvets/retro/render/RetroHudGlyphs.java)

`RetroHudGlyphs` finds Wynncraft's HUD in the action bar's text, for the segment matchers. Pins `findLevel`, `findNumber` and `numberGlyphs` on plain strings. Not covered: `indicesIn`, which reads a Wynntils `StyledText`.

### `RetroHudReadingsTest`

Subject: [`RetroHudReadings`](../src/client/java/org/wynnvets/retro/render/RetroHudReadings.java)

`RetroHudReadings` keeps what `RetroActionBar` last read from the action bar for its armour and bubble rows and the numbers. Pins what each bar means for them, on plain values.

### `RetroHudTest`

Subject: [`RetroHud`](../src/client/java/org/wynnvets/retro/render/RetroHud.java)

`RetroHud` draws vanilla's hearts, food, armour, air, experience bar and level number from Wynntils' health, mana and combat experience and from the action bar while the retro pack is live on Wynncraft. Pins its maths on plain numbers: `halves` (the halves of a row of ten hearts or shanks a value fills), `fill` (whether one icon is empty, half or full) and `progressWidth` (the experience bar's fill in pixels). Not covered: drawing, `RetroActionBar`, the segment matchers and the mode, which need a running client and Wynntils' models.

### `RetroInventoryEffectsTest`

Subject: [`RetroInventoryEffects`](../src/client/java/org/wynnvets/retro/render/RetroInventoryEffects.java)

Pins `RetroInventoryEffects.isHidden` against the shipped `hidden_inventory_effects`: Wynncraft's endless attack-speed effects are left out of the inventory's effect list, and nothing else is. Not covered: filtering a live effect list, which needs a running client.

### `RetroSlotIconsTest`

Subject: [`RetroSlotIcons`](../src/client/java/org/wynnvets/retro/render/RetroSlotIcons.java)

`RetroSlotIcons` draws a gear box's or a tome's type, and the Ability Tree's glint, over a slot's item. Pins its pure parts: where the icon sits on a slot, how big it is drawn, which item the shipped `gear_box_icons` rows draw for a gear type, and on which screen the Ability Tree button glints. Not covered: drawing, which needs Wynntils' item model and a running client.

### `RetroSlotValuesTest`

Subject: [`RetroSlotValues`](../src/client/java/org/wynnvets/retro/render/RetroSlotValues.java)

`RetroSlotValues` reads a value from a button's lore and draws it in the button's slot. Pins the row logic: which `slot_values` row an item on a container has (`valueRow`) and what it reads from the lore (`value`). Not covered: drawing the value, which needs a running client.

### `RetroSlotsTest`

Subject: [`RetroSlots`](../src/client/java/org/wynnvets/retro/render/RetroSlots.java)

`RetroSlots` marks the slots `slot_fills` picks, glazes them with glass of the colour of the row that picked them and makes some inert; a row marked `open` leaves its slots answering the mouse while they are empty. Pins its row logic on plain numbers: which container rows apply to a container and which slots of a chest they pick, which they leave out and in which glass; how a Wynntils full-screen view takes only the rows naming its class; what the shipped rows pick on each shipped screen; which inventory slots the shipped `image_edits` paint over; and how a screen's picked slots divide into glass, accessories and inert slots. Not covered: reading the screen, the player's slots (which come from Wynntils), whether a slot holds an item, and the painting, which need a running client.

### `RetroStackModelsTest`

Subject: [`RetroStackModels`](../src/client/java/org/wynnvets/retro/render/RetroStackModels.java)

`RetroStackModels` draws single stacks as another item. Pins the pure `modelFor` against the shipped rows. Not covered: swapping a stack's model, which needs a running client.

### `RetroStacksTest`

Subject: [`RetroStacks`](../src/client/java/org/wynnvets/retro/render/RetroStacks.java)

`RetroStacks` makes the stacks retro draws for itself, the glass panes of the slot fills among them. Pins `paneId`, a `glass` colour's item id. Not covered: making a stack, which needs Minecraft's item registry.

## `org.wynnvets.retro.rules`

### `ModelRulesTest`

Subject: [`ModelRules`](../src/client/java/org/wynnvets/retro/rules/ModelRules.java), [`ModelStub`](../src/client/java/org/wynnvets/retro/rules/ModelStub.java)

`ModelRules` decides which stub replaces an item or potion model, which model an ingredient's stub parents and which vanilla equipment asset replaces one of Wynncraft's. Pins, on small parsed fixtures, item-model stubs of both kinds and their atlas, potion stubs, the equipment lookup, the ingredient lookup, the model stub that picks among those rules, and the ingredient stem. What the shipped files decide is `ShippedItemModelsTest`'s, `ShippedEquipmentTest`'s and `ShippedPotionsTest`'s.

### `OldClientRulesTest`

Subject: [`OldClientRules`](../src/client/java/org/wynnvets/retro/rules/OldClientRules.java)

Pins which of today's textures an old client's rows take, and which rectangles of a texture are cleared.

### `PartFilterTest`

Subject: [`PartFilter`](../src/client/java/org/wynnvets/retro/rules/PartFilter.java)

`PartFilter` decides, from the `parts` rows and the parts that are on, what a generation leaves out. Pins the first-row rule, what no row owns, and the `items` exception for shared art.

### `RetroAssetIdsTest`

Subject: [`RetroAssetIds`](../src/client/java/org/wynnvets/retro/rules/RetroAssetIds.java)

`RetroAssetIds` is the one place that spells the ids the retro pack generates. The expected ids are literals, so a change to a template fails here even though every caller shares it. That the ingredients file's `vetsmod:` rows name accessories `accessory_tiers` generates is `ShippedItemModelsTest`'s.

### `TextureRulesTest`

Subject: [`TextureRules`](../src/client/java/org/wynnvets/retro/rules/TextureRules.java), [`PackFacts`](../src/client/java/org/wynnvets/retro/rules/PackFacts.java)

`TextureRules` decides whether a texture is replaced, how and from which source. Pins, on small parsed fixtures, the texture precedence (`keep_wynncraft`, then tints, then aliases, then `same_name`, then the automatic keep of a transparent texture), a tint's source, `$n` substitution and gap, an alias's `$n` substitution and its missing-target gap, the source order, the transparency question staying lazy, and layer groups replaced whole or not at all. What the shipped files decide is `ShippedTexturesTest`'s.

## `org.wynnvets.subsystem`

### `SubsystemNoticeTest`

Subject: [`SubsystemNotice`](../src/client/java/org/wynnvets/subsystem/SubsystemNotice.java)

Pins what the red line says: it blames Wynntils only for what is missing from Wynntils, keeps the parts that are off apart from those that only partly failed, and with `CORE` off says that all of vetsmod has stopped. Also pins the address test that stands in for Wynntils' once `CORE` is off. Not covered: when the line shows, and the stopping, which need the game.

### `SubsystemTest`

Subject: [`Subsystem`](../src/client/java/org/wynnvets/subsystem/Subsystem.java)

Pins which failures switch a part off, by the method that ran the code, what still runs once it is off, that the player is told of each part once (twice if it only partly failed first) and never of the debug tools, and that an error other than a `LinkageError` is not caught. It throws the errors itself, as no Wynntils without the methods is on the classpath.

## `org.wynnvets.util`

### `AtomicFoldersTest`

Subject: [`AtomicFolders`](../src/client/java/org/wynnvets/util/AtomicFolders.java)

Pins that `AtomicFolders.install(target, files)` writes a folder whole or not at all: under a temporary name beside `target`, then renamed, then it deletes the other folders beside it, older ones and temporary ones a day old.

<!-- BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete what this block says of the renamed classes and methods. -->
### `BetaCompatTest`

Subject: [`BetaCompat`](../src/client/java/org/wynnvets/util/BetaCompat.java)

`BetaCompat` lets one jar run beside every supported Wynntils beta by looking renamed classes and methods up under their new names, then their old ones. Pins, on stand-in interfaces, that either name is found, and a `LinkageError` naming both when neither is there. Two tests ask the Wynntils on the test classpath for every name vetsmod looks up, so they fail when the compiled Wynntils moves to one that has neither.
<!-- END PATCH(wynntils-beta7-compat) -->

<!-- BEGIN PATCH(wynntils-beta-watch): TODO: delete with the last wynntils-beta-watch-* check. -->
Also pins when each warning about an open Wynntils pull request fires, and that it fires once.
<!-- END PATCH(wynntils-beta-watch) -->

### `ConfigValueTextTest`

Subject: [`ConfigValueText`](../src/client/java/org/wynnvets/util/ConfigValueText.java)

`ConfigValueText` renders a "this config key is currently that value" chat line for boolean, int, tri-state and string values, with a `Form` (list or single, controlling indent) and a `Verb` (equals, set to, reset to). Pins that every line is a gray label run with exactly one flat value sibling, the value colour for each kind, and that form and verb vary independently. Not pinned: which form and verb any real call site passes.

### `DurationsTest`

Subject: [`Durations`](../src/client/java/org/wynnvets/util/Durations.java)

`Durations` spells a stopwatch reading and a wait. Pins the padding, that the minutes run on past an hour, and the floor at zero.

### `HttpClientsTest`

Subject: [`HttpClients`](../src/client/java/org/wynnvets/util/HttpClients.java)

`HttpClients.text()` is the body handler of every answer the mod reads as text. Pins, against a local HTTP server, that an answer comes as text and that one over the limit fails.

### `JsonTest`

Subject: [`Json`](../src/client/java/org/wynnvets/util/Json.java)

`Json` holds the mod's shared Gson instance, four tolerant field accessors over an already-parsed `JsonObject` (`optString`, `stringOrNull`, `stringOrEmpty` and `optInt`) and two strict boolean tests (`isTrue` and `isFalse`). Pins one policy for the accessors: a missing key, JSON null, wrong-typed value or null receiver gives the caller's fallback, while another primitive is coerced (a number read as text, numeric text as a number). Not covered: the warn logged on wrong-typed values and null receivers, since there is no log-capture seam.

### `PlayerNamesTest`

Subject: [`PlayerNames`](../src/client/java/org/wynnvets/util/PlayerNames.java)

Pins that `PlayerNames.isUsername` says whether a text has the shape of a Minecraft username, so that a name from a server can go into a command.

### `TickDelaysTest`

Subject: [`TickDelays`](../src/client/java/org/wynnvets/util/TickDelays.java)

`TickDelays` schedules delayed work on the client thread through Wynntils' tick scheduler. Pins its two package-private seams that need no scheduler: `ticksFor`, which converts milliseconds to 50 ms ticks rounding up, and `guarded`, which wraps a body in a new task that runs it and swallows anything it throws. Not covered: `runAfter`, which needs Wynntils running.

### `UuidsTest`

Subject: [`Uuids`](../src/client/java/org/wynnvets/util/Uuids.java)

`Uuids` is the mod's UUID helper: it parses dashed text, undashed text and the two spellings Minecraft prints for a UUID's int array, and normalises to undashed lowercase. Pins null-returning parsing (never throwing), with an int array accepted only fully compact or fully spaced, the null-to-empty-string rule for `normalizeUndashed`, and a `Locale.ROOT` fold.
