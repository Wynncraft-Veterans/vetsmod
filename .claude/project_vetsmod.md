---
name: vetsmod Architecture
description: The mod's entry points and package map, each package with the doc that owns it, plus what happens when a part breaks and the queue subsystem
type: project
originSessionId: 879c1502-cda3-4f6b-836d-36b1515ba02c
---
# vetsmod architecture

Where things live, and which doc to read before changing them. Behaviour is in the doc each row names, or in the class's Javadoc where a row names none.

## Entry points

- [`Vetsmod`](../src/main/java/org/wynnvets/Vetsmod.java) — the common initializer. It only logs: everything the mod does is client-side.
- [`VetsmodSwitch`](../src/client/java/org/wynnvets/VetsmodSwitch.java) — the `enabled` setting, which turns everything off and on again at run time ([CLAUDE.md](CLAUDE.md) §Off Wynncraft).
- [`VetsmodClient`](../src/client/java/org/wynnvets/VetsmodClient.java) — starts everything else, in two phases: `onInitializeClient()`, then `onClientStarted()` for whatever needs Wynntils' event bus or core components. Its Javadoc says why they are apart and which steps depend on their order; read it before adding one.

## Package map

Client packages, under `org.wynnvets`:

| Package | What it holds | Doc |
|---|---|---|
| `api` | The two WebSockets: `V1ApiManager` over `WsClient`, `V1Frames` (builds the frames), the ack routers, and `SessionAuthState` (what the auth ack said). `VetsApi`, `WynnCraftApi` and `MojangApi` hold the HTTP endpoints | [networking](vetsmod_networking.md) §1–§3 |
| `chat` | Lines in and out: `OutboundDisplayHandler` shows what the server relays, `WarningFrameRenderer` its warnings, `PillCodec` and `PillFormatter` the rank pills, and the line parsers and formatters the rest share | [chat pipeline](vetsmod_chat_pipeline.md), [PUA pills](vetsmod_pua_pills.md) |
| `chat.dispatcher` | `GuildChatDispatcher`, which routes the typed commands vetsmod intercepts, the `/v` fan-out and the `/find` batches | [chat pipeline](vetsmod_chat_pipeline.md) §9, [commands](vetsmod_commands.md) §2 |
| `chat.emote` | The emotes in vets chat: their gate (`EmoteGate`, on `showEmotes`), table, scanner and drawing | [emotes](vetsmod_emotes.md) |
| `chat.rewriter` | The rewriters `ChatLogMixin` runs over each incoming line | [chat pipeline](vetsmod_chat_pipeline.md) §2–§3 |
| `chat.spoiler` | The private-use encoding of `\|\|spoilers\|\|` | [chat pipeline](vetsmod_chat_pipeline.md) §4 |
| `commands` | The `/wv` tree (`CommandRegistry`), its help and config commands, the caution family, the invite gate, and `CommandCompletionSync`, which keeps tab completion in step with the gates | [commands](vetsmod_commands.md) |
| `config` | `VetsConfig` (the JSON store), the keys, schema and defaults, the jar's `config.yml` (`ShippedConfig`), and the named colours | [config](vetsmod_config.md) |
| `datamodels` | Gson DTOs for Wynncraft, Mojang and `check_membership` responses | — |
| `debug` | The `/wv debug` tree and its keys. `.anni` is the anni harness, `.retro` the retro report, `.diagnostics` the readout, `.dump` the item, container and tab-list dumps, `.emotes` the emote dump | [commands](vetsmod_commands.md) §1, [MWE](vetsmod_mwe_anni.md), [retro](vetsmod_retro.md) §9 |
| `distribute` | `/wv distribute`, which drives Wynncraft's Guild Management menus | [distribute](vetsmod_distribute.md) |
| `extras` | `/wv extras`, the unlisted easter eggs: `.sudoku` and `.panorama` | [extras](vetsmod_extras.md) |
| `fetcher.lookup` | `PlayerLookup`, the cascading name-to-UUID resolver, and its `.providers` | [CLAUDE.md](CLAUDE.md) §External name-resolution providers |
| `fetcher.ondemand` | HTTP fetches a command or a world join asks for, and the online roster the lists are built from | [networking](vetsmod_networking.md) §4 |
| `fetcher.polling` | The scheduled fetchers, on the shared `PollingService` lifecycle | [networking](vetsmod_networking.md) §5 |
| `guild` | Guild, unlock and staff state behind the `GuildStateManager` facade, and what happens on a world join or disconnect (`GuildLifecycle`) | [guild system](vetsmod_guild_system.md) |
| `items` | Legacy-item detection (`ItemDefinitions` over `definitions.yml`) and its tooltips, highlights and screenshots; underrolled items | [legacy items](project_legacy_items.md) |
| `laurels` | The top-3 laurels on Wynntils' nametag badge bar, and `/wv laurels` | [laurels](vetsmod_laurels.md) |
| `listeners` | Subscribers to Wynntils' events, and `ServerConnectionListener`, the Fabric connection hooks and the `enabledOnWynncraft()` test | [networking](vetsmod_networking.md) §6, [retro](vetsmod_retro.md) |
| `mixin.client` | Every mixin and accessor | [mixins](vetsmod_mixins.md) |
| `mwe.anni` | The annihilation subsystem: snapshots, modes, boss bar, highlights, zone lines, RSVP | [MWE](vetsmod_mwe_anni.md) |
| `queue` | World-queue state | [below](#queue-subsystem) |
| `rendering` | Territory lines, the nametag animator, gradients and colours, plain-ARGB images, and the downloaded main-menu panoramas | [rendering](vetsmod_rendering.md) |
| `retro` | `/wv retro`: a resource pack generated at each reload, and what is drawn over the screens while it is live | [retro](vetsmod_retro.md) |
| `subsystem` | The switch each part of vetsmod runs behind, thrown when a Wynntils update breaks it, and the chat line that says so | [below](#when-a-part-breaks) |
| `util` | Helpers with no package of their own: the one shared `HttpClient` and `Gson` (`HttpClients`, `Json`), which container screen is open (`ContainerScreens`), delayed client-thread work (`TickDelays`), whether a mod vetsmod works around is loaded (`ModCompat`), what differs between the Wynntils betas (`BetaCompat`<!-- PATCH(wynntils-beta7-compat): TODO: remove this mention when BetaCompat is deleted. -->), all-or-nothing folder writes (`AtomicFolders`), UUID spellings (`Uuids`) and small text helpers | — |

`src/main/` adds `org.wynnvets.logging.VetsLogger`, the logger both sides use.

## When a part breaks

Every hook runs through a constant of [`Subsystem`](../src/client/java/org/wynnvets/subsystem/Subsystem.java), one for each part that works without the others. Its Javadoc says what happens when one breaks, [`SubsystemNotice`](../src/client/java/org/wynnvets/subsystem/SubsystemNotice.java)'s what the player is told, and [CLAUDE.md](CLAUDE.md#when-wynntils-breaks-something) why, with the rules for new code.

- **`CORE` takes all of vetsmod with it.** `enabledOnWynncraft()` then answers `false`, so every hook idles, and the notice closes the sockets and takes the retro pack off.
- **A command that fails switches nothing off.** The notice then says that its part works only in part. [vetsmod_commands.md](vetsmod_commands.md) has how the command answers (§1), and how what was typed for staff stays off the server (§2).
- **To see it,** run `/wv debug trigger breakSubsystem <name>`. Only a restart undoes it.

Four breaks are out of its reach: a crash in native code, a method Wynntils starts to require of a type vetsmod implements (that error is thrown in Wynntils' own code), a mixin that no longer applies, and a failure in one of the event handlers of `/wv distribute` or retro, which Wynntils logs without the player hearing of it.

## Queue subsystem

Wynncraft has been observed to drop `/g` while the player waits in a world queue, so vetsmod carries a queued Returners member's guild chat itself.

- `QueueDetector` raises the flag on the queue title and lowers it on reaching a world, on a disconnect or after a safety timeout. `WynntilsEventListener` also lowers it when a native guild line arrives.
- `QueueStateManager` holds the flag and calls its listeners on a change. The flag reads as down while `Subsystem.QUEUE` is off, or `/g` could stay on the WebSocket for good.
- While it is up, `GuildChatDispatcher` sends the player's `/g` over the WebSocket as `type: "queue"`, and `OutboundDisplayHandler` shows the relayed `guild` frames it otherwise drops for a Returners member. `CommandSuggestionsMixin` hides Brigadier's unknown-command error, since the queue server registers almost no commands.
- `QueueStatusReporter` tells the server when an unlocked player enters or leaves, with a `queue_status` frame ([server_api_reference.md](server_api_reference.md)), so `/wv list` can show the player as queued.
