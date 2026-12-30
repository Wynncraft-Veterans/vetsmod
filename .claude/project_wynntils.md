---
name: Wynntils API Reference
description: The Wynntils events, models, helpers and settings vetsmod depends on, how they behave where the signature doesn't say, and the init-order rule
type: reference
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
**Repo:** sibling clone at `../Wynntils/`, read-only. Read the tag vetsmod compiles against, `v5.0.0-beta.6` (`git show v5.0.0-beta.6:<path>`), whatever is checked out; file paths below are in it. Upstream: <https://github.com/Wynntils/Wynntils>, LGPL v3.0.
**Versions:** this branch runs with Wynntils 5.0.0-beta.6 and up ([CLAUDE.md](CLAUDE.md), "Versions on 26.4"). The `1.21.11` branch compiles against 4.1.17 and supports 4.1.4 and up, which is what those two versions mean below.

<!-- BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete this section and change the old names in the rest of this file to the new ones. -->
## Names that changed after beta.7

Wynntils' [#4495](https://github.com/Wynntils/Wynntils/pull/4495) and [#4498](https://github.com/Wynntils/Wynntils/pull/4498) renamed these. Only the names changed: the parameters, what they do and when they run are the same. The rest of this file uses the compiled tag's names, the old ones.

| Up to beta.7 | After it | Used by |
|---|---|---|
| `ItemTooltipRenderEvent` | `ItemTooltipExtractEvent` | `LegacyTooltipEventListener` |
| `SlotRenderEvent` | `SlotWidgetExtractEvent` | `LegacyHighlightEventListener`, `RetroSlotListener`, `RetroSlotIconListener` |
| `HotbarSlotRenderEvent` | `HotbarSlotExtractEvent` | `RetroSlotIconListener` |
| `ContainerLabelRenderEvent` | `ContainerLabelExtractEvent` | `RetroContainerTitleListener` |
| `EntityExtension.getGlowColor`, `setGlowColor` | `wynntils$getGlowColor`, `wynntils$setGlowColor` | `EntityGlowingMixin`, `AnniOutlineTicker` |
| `EntityRenderStateExtension.getEntity` | `wynntils$getEntity` | `NametagMixin` |
| `WynntilsMenuScreenBase.renderBackgroundTexture`, `renderTitle` | `extractBackgroundTexture`, `extractTitle` | `SudokuScreen` |
| `CustomNametagRendererFeature.drawBadges`, `RenderUtils.renderLeaderboardBadge` | `submitBadges`, `submitLeaderboardBadge` | `LaurelBarMixin` |

One jar runs on both sides of the change, in blocks marked `PATCH(wynntils-beta7-compat)` ([CLAUDE.md](CLAUDE.md), "Versions on 26.4", has how to remove them):

- **Events.** Each listener is written for the new name and holds a nested `OldNames` for the old one. `register()` registers whichever [`BetaCompat`](../src/client/java/org/wynnvets/util/BetaCompat.java) finds in Wynntils. They are separate classes because registering a listener loads every type its methods name, private ones and lambdas included, and fails the whole listener on a missing one. The compiled tag lacks the new classes, so `src/wynntilsStubs` holds stand-ins to compile against.
- **Extension methods.** `BetaCompat` looks each up on first use, new name first.
- **The sudoku screen** draws the book's background and title itself, with the same calls Wynntils' two methods make.
- **The laurels' mixin** lists both names.

Where Wynntils has neither name, the caller gets the `LinkageError` a direct call would have given, and its part of vetsmod switches off ([project_vetsmod.md](project_vetsmod.md#when-a-part-breaks)).
<!-- END PATCH(wynntils-beta7-compat) -->

<!-- BEGIN PATCH(wynntils-beta-watch): TODO: delete this section once nothing is left in it. -->
## Open pull requests to watch

Checked on 2026-12-29. None of these would switch a part of vetsmod off. Where nobody would notice the effect, a check in [`BetaCompat`](../src/client/java/org/wynnvets/util/BetaCompat.java) looks for it and logs one warning per game start. Everything about one of them is marked `PATCH(wynntils-beta-watch-<number>)`, here too, so `grep -rn` finds all there is to remove once it has landed and been handled, or was closed.

| Pull request | What it changes | What it does to vetsmod |
|---|---|---|
| [#4044](https://github.com/Wynntils/Wynntils/pull/4044) | `Models.Guild.getGuildMembers()` holds only the members in the tab list, so those online | `/wv distribute` suggests only them <!-- PATCH(wynntils-beta-watch-4044): TODO: once #4044 has landed and been handled, or was closed, delete this row. --> |
| [#4327](https://github.com/Wynntils/Wynntils/pull/4327) | A chat line's badge is redrawn from its colour and glyphs alone, and gold with the compact badge means Pets | A line with vetsmod's compact gold badge gets the Pets badge <!-- PATCH(wynntils-beta-watch-4327): TODO: once #4327 has landed and been handled, or was closed, delete this row. --> |
| [#4064](https://github.com/Wynntils/Wynntils/pull/4064) | `ChatMessageEvent.Match` carries the line with its breaks already removed | `UrlWrapJoiner` has no breaks to read, so a link broken across lines reaches the bridge with a space in it <!-- PATCH(wynntils-beta-watch-4064): TODO: once #4064 has landed and been handled, or was closed, delete this row. --> |

<!-- BEGIN PATCH(wynntils-beta-watch-renderutils): TODO: delete once those names have changed and vetsmod uses the new ones, or the idea was dropped. -->
[#4495](https://github.com/Wynntils/Wynntils/pull/4495) renamed only some methods of `RenderUtils`, the badge's in the table above among them, and none of `FontRenderer`. It asks whether to rename the rest. No names are settled. vetsmod calls both directly, so that would switch off the legacy highlight's sprite and the sudoku until a release.
<!-- END PATCH(wynntils-beta-watch-renderutils) -->
<!-- END PATCH(wynntils-beta-watch) -->

## Component types (4)

- `Managers` — framework services (Feature, Config, Overlay, Download, Net, Command, etc.)
- `Models` — Wynncraft state (60+ models: Character, Guild, Player, Item, WorldState, etc.)
- `Handlers` — Minecraft↔Wynncraft bridges (Chat, Item, Container, Tooltip, ActionBar, Scoreboard, Label)
- `Services` — auxiliary (MapData, ItemFilter, Statistics, Leaderboard, Cosmetics, WynntilsAccount)

All accessed as singletons: `Models.Guild`, `Handlers.Command`, etc.

## WynntilsMod public API

```java
WynntilsMod.postEvent(Event)
WynntilsMod.postEventOnMainThread(Event)
WynntilsMod.registerEventListener(Object listener)   // scans @SubscribeEvent methods
WynntilsMod.unregisterEventListener(Object listener)
```

`@SubscribeEvent` (NeoForge `net.neoforged.bus.api.SubscribeEvent`): `public void foo(SomeEvent e)`. Optional: `priority = EventPriority.LOWEST, receiveCanceled = true`.

## Events — field layouts

### ChatMessageEvent
File: `common/src/main/java/com/wynntils/handlers/chat/event/ChatMessageEvent.java`

Base fields: `StyledText message`, `RecipientType recipientType`

**ChatMessageEvent.Match** (pre-display, cancellable):
- `getMessage(): StyledText`
- `getRecipientType(): RecipientType`
- `isChatCanceled(): boolean` / `cancelChat(): void`

**ChatMessageEvent.Edit** (rewrite opportunity, `setMessage(StyledText)`) is not used: vetsmod's rewriters run from `ChatLogMixin` ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §2).

**RecipientType enum** (`handlers/chat/type/RecipientType.java`):
`INFO, CLIENTSIDE, GLOBAL, LOCAL, GUILD, PARTY, PRIVATE, SHOUT, PETS, GAME_MESSAGE`
- `matchPattern(StyledText): boolean`
- `getName(): String`
- `fromName(String): RecipientType`

### WorldStateEvent
File: `common/src/main/java/com/wynntils/models/worlds/event/WorldStateEvent.java`

Fields: `WorldState newState`, `WorldState oldState`, `String worldName`, `boolean isFirstJoinWorld`

**WorldState enum** (`models/worlds/type/WorldState.java`):
`NOT_CONNECTED, CONNECTING, INTERIM, HUB, CHARACTER_SELECTION, WORLD`

`WORLD` is a game world, not a lobby or the character selection.

### GuildEvent
File: `common/src/main/java/com/wynntils/models/guild/event/GuildEvent.java`

**GuildEvent.Joined** — `getGuildName(): String`
**GuildEvent.Left** — `getGuildName(): String`

### SlotRenderEvent
File: `common/src/main/java/com/wynntils/mc/event/SlotRenderEvent.java`

Base: `GuiGraphicsExtractor guiGraphics`, `Slot slot`, and `itemX()`/`itemY()`. There is no `getScreen()`; listeners use `McUtils.screen()`.

**SlotRenderEvent.Pre** (cancellable `ICancellableEvent`), **SlotRenderEvent.CountPre**, **SlotRenderEvent.Post**

vetsmod registers `LegacyHighlightEventListener` at `EventPriority.LOWEST` on `.Pre` — runs AFTER Wynntils' `ItemHighlightFeature` (at HIGH), overriding its rarity highlight. `RetroSlotListener` registers on `.Pre` too, at `HIGHEST` with `receiveCanceled = true`: retro's glass goes under both highlights, and onto a slot another `HIGHEST` listener cancels (Wynntils' `EnhancedStreamerModeFeature` cancels some). `.Pre` is posted at the head of `SlotWidget.extractWidgetRenderState` (Wynntils' `SlotWidgetMixin`), in screen coordinates, so `slot.x`/`slot.y` are the slot's coordinates inside the container, not where it is drawn; draw at the event's `itemX()`/`itemY()`, as Wynntils' features and vetsmod's slot draws do. `.Post` is posted at that method's return, after the item and its count; `RetroSlotIconListener` draws a gear box's or a tome's type there (at `NORMAL`), as does Wynntils' `UnidentifiedItemIconFeature` for gear boxes, and on `HotbarSlotRenderEvent.Post` (`HudMixin`, at the return of `Hud.extractSlot`; `getItemStack()`, `getX()`, `getY()`) for the hotbar.

### ContainerLabelRenderEvent
File: `common/src/main/java/com/wynntils/mc/event/ContainerLabelRenderEvent.java`

Base (cancellable): `AbstractContainerScreen<?> screen`, `GuiGraphicsExtractor guiGraphics`, `float x`, `float y`, `int color` (with `setColor`). Wynntils' `AbstractContainerScreenMixin` posts it from a `@WrapOperation` on each of `extractLabels`' two `text` calls, before the slots are extracted in the same frame.

**ContainerLabel** — `getContainerLabel()` / `setContainerLabel(Component)`: the container's title. **InventoryLabel** — `getInventoryLabel()` / `setInventoryLabel(Component)`: the player-inventory label. `InventoryScreen` overrides `extractLabels`, so neither is posted for the inventory.

vetsmod's `RetroContainerTitleListener` (default priority; no Wynntils feature listens to either) sets the `ContainerLabel` to retro's title and leaves the colour, which Wynntils passes on from vanilla (`-12566464`, `0xFF404040`). The label the event carries is the screen's own title (`this.title`, the first `text` call), so retro decides a screen from `screen.getTitle()`; on the chest, hopper and mount screens that decision is already made in `extractBackground`, which runs before `extractLabels` (`RetroContainerBackgroundMixin`, [vetsmod_mixins.md](vetsmod_mixins.md)). On the `InventoryLabel`, posted right after from the same `extractLabels`, it sets an empty label on a screen that keeps Wynncraft's, and on a Wynntils full-screen view: the retro pack's `lang` restores "Inventory", which would otherwise be drawn over Wynncraft's art. Both events have the same methods as at 4.1.4 and 4.1.17, and are posted from the same two label calls, now `extractLabels`' `text` calls.

### ActionBarRenderEvent
File: `common/src/main/java/com/wynntils/handlers/actionbar/event/ActionBarRenderEvent.java`

`ActionBarHandler` splits each action bar Wynncraft sends (`SystemMessageEvent.GameInfoReceivedEvent`, on the main thread) into segments, one per registered `ActionBarSegmentMatcher` that finds its glyphs, plus fallback segments for the text none matched. It posts `ActionBarUpdatedEvent` when the text changed, where the models read their values (`runIfPresent(SegmentClass, ...)`), then `ActionBarRenderEvent` for every packet, and finally cuts the disabled segments out of the text that is drawn. Not cancellable.

- `getSegments()`, `getDisabledSegments()`: the segments, and the ones disabled so far.
- `setSegmentEnabled(Class<? extends ActionBarSegment>, boolean)`: sets the **first** segment that is an instance of the class (`findFirst`), so a class matched twice in one bar keeps its second. Disabling changes only what is drawn; the models have already read the segment.
- `setRenderCoordinates(boolean)`: whether the coordinates part is drawn (Wynntils' `CoordinatesOverlay` turns it off).

What the segments draw, in Wynncraft's action-bar font `minecraft:hud/gameplay/default/bottom_middle` (pack `a43ae4e6`), under `models/characterstats/actionbar/segments/` unless noted: `HealthBarSegment` and `ManaBarSegment` the two bars with their backgrounds; `HealthTextSegment` and `ManaTextSegment` their numbers above them; `HotbarSegment` the ornate wooden frame round the hotbar (one glyph); `CombatExperienceSegment` the thin green experience bar on vanilla's experience bar's place, and `ProfessionExperienceSegment` the same bar while gathering (both `ExperienceSegment`s, 53 steps); `LevelSegment` the level's digits, inside the hexagon `MeterBarSegment` draws above the hotbar's middle, whose rim shows sprint (green) and breath (blue), also the bigger ultimate meter; `MeterEdgeAnimationSegment`, `MeterTransitionSegment` and `UltimateReadyTransitionSegment` the hexagon's animations; `UltimateReadyActivateSegment` the "F" key prompt above it; `PowderSpecialSegment` the powder special bar; `models/spells/actionbar/segments/`' `UltimateSegment` an ultimate's charge in the hexagon, and `SpellInputsSegment` and `SpellCastSegment` the spell text. These classes, the event and `ActionBarRenderEvent`'s methods are the same at 4.1.4 and 4.1.17 (only `ActionBarHandler`'s handling of an empty bar changed).

vetsmod's `RetroActionBarListener` (default priority) takes much of this out while retro draws the HUD, and works round the four gaps below; [vetsmod_retro.md](vetsmod_retro.md) §7 owns what it does about each.

- `LevelSegmentMatcher` reads no fonts, tries only its first match and returns null when that lacks the level's spacers, so a glyph of another font on the digits' code points ahead of the level leaves no `LevelSegment`: the mount energy's from 38 of 48 energy, while riding.
- `AbstractTextSegmentMatcher`, under `HealthTextSegmentMatcher` and `ManaTextSegmentMatcher`, returns null on the first run in a number's spacers whose value it cannot parse: a mount energy glyph (from 16 to 31 of 48 energy, ahead of the mana number) or a decimal.
- `MeterBarSegment` comes from `MeterBarSegmentMatcher` and `UltimateMeterBarSegmentMatcher`, and `MeterTransitionSegment` from `MeterTransitionSegmentMatcher`, `UltimateMeterTransitionFromNormalSegmentMatcher` and `UltimateMeterTransitionToBarSegmentMatcher`, so one bar can hold more than one of each, of which `setSegmentEnabled` takes out only the first.
- `UltimateSegment` holds its `UltimateInfo` in a private field with no getter.

Wynntils' own `CharacterStatsModel` and `SpellModel` disable segments from the same event for their hide settings.

### ItemTooltipRenderEvent
File: `common/src/main/java/com/wynntils/mc/event/ItemTooltipRenderEvent.java`

A single cancellable event (there is no `.Pre` or `.Post`), fired while the stack and its editable lines are available, before the tooltip is queued: `GuiGraphicsExtractor guiGraphics`, `ItemStack itemStack`, `List<Component> tooltips`, with no mouse position.
- `getGuiGraphics()`, `getItemStack()`, `getTooltips(): List<Component>`
- `setTooltips(List<Component>): void` — stores an unmodifiable view of the list (`Collections.unmodifiableList`), not a copy

Fired for container slots only, from Wynntils' `SlotWidgetMixin` at the `AbstractWidget.extractTooltipForNextRenderPass` call in `SlotWidget.extractTooltipForNextRenderPass`, which then sets a `Tooltip` built from the lines the event left (`LegacySlotTooltipMixin` rewrites it after that). `LegacyTooltipEventListener` (at `NORMAL`) only records the hovered stack. An item-stack tooltip elsewhere, such as a chat item hover, posts none (on 1.21.11 it did), so `LegacyItemTooltipMixin` records that stack itself.

## Handlers

### Handlers.Command
File: `common/src/main/java/com/wynntils/handlers/command/CommandHandler.java`

- `queueCommand(String command)` — sends at once when the last one was at least `TICKS_PER_EXECUTE` = 7 ticks (~350 ms) ago, otherwise appends to the queue. This is how vetsmod stays inside the server's rate limit. The ticks are counted only on a world, so a queued command waits through a lobby or a world change. No leading `/`.
- `sendCommandImmediately(String command)` — bypasses queue; for urgent / user-initiated commands.

Used by vetsmod: `/gu stats`, `/gu rank`, `/find`, `/msg` — all via `queueCommand` — and `guild manage` from `/wv distribute`, which `OutboundCommand.queueFront` puts at the **front** of the same queue by reflection (`addFirst`), with `queueCommand` only as its fallback.

## Models

### Models.Guild
File: `common/src/main/java/com/wynntils/models/guild/GuildModel.java`

- `getGuildName(): String` — empty string if not in guild
- `getGuildRank(): GuildRank` — null if not in guild
- `isInGuild(): boolean`
- `getGuildMembers(): Set<String>` — unmodifiable set of usernames
- `getGuildLevel(): int` (-1 if not in guild)
- `getGuild(String inputName): CompletableFuture<GuildInfo>` — async fetch by name/prefix/alias
- `isGuildMember(String username): boolean`
- `requestGuildMembers(): void`
- `getGuildProfile(String name): Optional<GuildProfile>`

**GuildRank enum**, lowest first: `RECRUIT, RECRUITER, CAPTAIN, STRATEGIST, CHIEF, OWNER`.

### Models.Container
File: `common/src/main/java/com/wynntils/models/containers/ContainerModel.java`

- `getCurrentContainer(): Container` — the open screen's model, or `null`. Set at `MenuEvent.MenuOpenedEvent.Pre` by title (`Container.matchesTitle`), else at `ScreenInitEvent.Pre` by screen predicate; cleared at screen close. Compare `getContainerId()` with the screen's `menu.containerId` before trusting it for a given screen.
- A container's class is its kind: `AccountBankContainer`, `TradeMarketContainer`, `GuildMemberListContainer`, ... under `models/containers/containers/`. Retro's `container_titles` and `slot_fills` key on the simple class name (`getContainerName()` drops the `Container` suffix; vetsmod uses `getClass().getSimpleName()`).
- Properties: `BoundedContainerProperty.getBounds()` → `ContainerBounds(startRow, startCol, endRow, endCol)` with `getSlots()`, the container slots that hold items (banks `(0, 0, 4, 8)`; the Trade Market's `(0, 0, 5, 6)` is out of date); `FullscreenContainerProperty`, a marker for screens Wynncraft draws full-screen (content book, ability tree and its reset and aspects, character selection, ...). Wynncraft fills such a view's player-inventory part with its own buttons, so menu slots past the chest are not the player's there: the content book's scroll buttons are 65 and 69 (`getPreviousItemSlot`/`getNextItemSlot`), the ability tree's reset and aspects buttons 85 and 86 (`AbilityTreeContainerQueries`, `AspectContainerQueries`). `CharacterInfoContainer` is a plain `Container` (no bounds, not full-screen), a three-row chest: skill-point tomes 4, character 7, mastery tomes 8, ability tree 9, skill points 11-15 (`SkillPointModel`, `CharacterModel`).
- Fixed player slots, by index in the player's `Inventory` (not the menu index): `InventoryUtils.COMPASS_SLOT_NUM` 7, `CONTENT_BOOK_SLOT_NUM` 8, `INGREDIENT_POUCH_SLOT_NUM` 13 (compile-time constants), and `InventoryAccessory.getSlots()` 9-12.

### Models.CharacterStats and Models.CombatXp
Files: `common/src/main/java/com/wynntils/models/characterstats/CharacterStatsModel.java`, `CombatXpModel.java`

Read from the action bar's segments (`ActionBarUpdatedEvent`), so they move with Wynncraft's own HUD:

- `Models.CharacterStats.getHealth()` / `getMana()`: `Optional<CappedValue>` from the health and mana numbers; empty until the first bar is read, and kept, not cleared, on a world change. `getLevel()`: the combat level from `LevelSegment`, left alone while the bar shows a profession's. `getSprint()`: the hexagon's sprint, when the rim shows sprint.
- `Models.CombatXp.getCombatLevel()`: `CappedValue(level, 121)`. `getXp()`: `CappedValue.fromProgress(progress, xp the level needs)`, the progress from `CombatExperienceSegment`; `CappedValue.EMPTY` while the level is 0.
- `CappedValue` (`utils/type/CappedValue.java`): a record `(int current, int max)`; `getProgress()` is `current / max`, but 1.0 when `max` is 0.
- `Models.WorldState.onWorld()`: whether the state is `WORLD`, not a lobby or the character selection.

vetsmod's `RetroHud` draws vanilla's hearts from `getHealth()`, its food from `getMana()`, and its experience bar and level number from `Models.CombatXp`, only on a world ([vetsmod_retro.md](vetsmod_retro.md) §7). All of it is the same at 4.1.4 and 4.1.17.

### Models.Player — ghost detection

`Models.Player.isPlayerGhost(player)` is the canonical "is this player phased to another world" check. It is backed by `PlayerModel.ghosts`, a `Map<UUID, Integer>` Wynntils populates from `_<TIER><N>` team-assignment events and clears on a `WORLD` state change.

It doubles as a one-way presence detector for the local user's `/toggle ghosts` setting: if any visible player is ghost-flagged, ghosts cannot be off, because the server filters them out otherwise. The converse does not hold — no visible ghost means "ambiguous", not "off". `GhostsPromptHandler` uses it exactly that way.

## Services

### Services.MapData
File: `common/src/main/java/com/wynntils/services/mapdata/MapDataService.java`

Everything on Wynntils' maps, and every marker in the world, is a feature from a provider registered here.

- `registerBuiltInProvider(BuiltInProvider provider, Object owner, boolean toggleable): void` — `owner` can be a plain name. A toggleable provider can be switched off in Wynntils' own list of map providers, whatever vetsmod's config says.
- `BuiltInProvider` (`providers/builtin/`) is the base class. `getFeatures()` is asked every frame. `getName()` and `getDescription()` look up Wynntils' translations, so override both.
- A feature's attributes come from any override provider (as when the player marks it on the map), then the feature, then its category and the category's parents, then `DefaultMapAttributes`. Build them with `MapAttributesBuilder` and `MapMarkerOptionsBuilder`.

`ScrollSpotMarkerProvider` is vetsmod's only provider. [vetsmod_rendering.md](vetsmod_rendering.md) §6 has the pitfalls.

## Init order between vetsmod and Wynntils

In production vetsmod's client entrypoint runs before Wynntils', while Wynntils' event bus is still null. Registering a listener then throws at once, and a first touch of `Models` or `Services` can leave Wynntils itself unable to start. `VetsmodClient.onClientStarted()`'s Javadoc has the mechanism.

**Defer any init-time Wynntils bus registration or `Models.X.something(...)` call into `VetsmodClient.onClientStarted()`**, which runs at `ClientLifecycleEvents.CLIENT_STARTED`, after every mod's `onInitializeClient`.

- Per-tick calls are safe: ticks start after `CLIENT_STARTED`.
- Snapshot listeners subscribed in `onInitializeClient` are safe, but only because snapshots arrive over the sockets, which open at a Wynncraft join. Don't move `V1ApiManager.connect()` back into the initializer: a snapshot could then reach a listener before Wynntils' entrypoint has run.
- A dev launch shuffles the mod order, which would hide a mistake here, so `build.gradle` sets `-Dfabric.debug.disableModShuffle=true` for Loom's dev runs.

## Utility classes

### StyledText
File: `common/src/main/java/com/wynntils/core/text/StyledText.java`

Wynntils rich text type (use instead of `Component`).

Creation: `fromComponent(Component)`, `fromString(String)` (with `§` codes), `fromUnformattedString(String)`, `fromParts(List<StyledTextPart>)`.

Text extraction:
- `getString(): String` — with default formatting codes
- `getStringWithoutFormatting(): String` — plain text
- `getComponent(): MutableComponent`

String operations: `length()`, `contains/startsWith/endsWith(String)`, `matches/find(Pattern)`, `split(String)`, `substring(int, int)`, `replaceAll(Pattern, String)`, `append/prepend(StyledText)`, `trim()`, `isEmpty()`, `isBlank()`, `getMatcher(Pattern)`.

Styling: `withoutFormatting()`, `stripAlignment()`.

### ComponentUtils
File: `common/src/main/java/com/wynntils/utils/mc/ComponentUtils.java`

- `stripDuplicateBlank(List<Component>): List<Component>`
- `getLastPartCodes(StyledText): Style`
- `formattedTextToComponent(FormattedText): Component`

### McUtils
File: `common/src/main/java/com/wynntils/utils/mc/McUtils.java`. A `final` class with no fields and no static
initializer. Each helper vetsmod calls is a one-line pass-through, with no caching and no null check;
`getUserProfileUUID` and `getGameDirectory` alone null-check `mc()`, for Wynntils' tests.

**vetsmod reaches the client through `McUtils`, not `Minecraft.getInstance()`,** except where a Fabric callback
hands it the instance (`DebugKeyHandler`'s `END_CLIENT_TICK` `client`), and in code that must work when `McUtils`
is missing: `SubsystemNotice`, and what a mixin does in front of its guard (`PanoramaRendererMixin`,
`RetroSlotWidgetMixin`). Use the exact helper where one exists at Wynntils 4.1.4, and `McUtils.mc()` for everything
else (`execute`, `font`, `gui`, `level`, and so on). A site that guards the instance against null, passes it on, or
also reads a member with no helper keeps a `McUtils.mc()` local and reads every field from it. Never call `McUtils`
from a static initializer or a static field.

The helpers vetsmod calls, with the same signatures from 4.1.4 through 5.0.0-beta.6: `mc()`, `player()`,
`playerName()` (throws when there is no player), `screen()`, `options()`, `inventory()` and `window()`.

**Absent at 4.1.4, so never call them:** `displayToast`, `getChatWidth`, `sendWynntilsPrefixMessage`,
`sendWynntilsPillMessage`, `getChat` and `toastManager`. The compiler accepts them all here, and the first four
on `1.21.11`. `sendWynntilsMessage` is the reverse: gone after 4.1.9.

## Event priority system

`EventPriority` (NeoForge): `HIGHEST → HIGH → NORMAL → LOW → LOWEST`, in running order; listeners of equal priority run in the order they registered. A listener that has to run before or after one of Wynntils' own says so where its event is described above.

## Feature/Overlay system and settings

A `Feature` or `Overlay` keeps its settings in `Config` fields (`@Persisted`), saved as JSON.

vetsmod reads one feature's state (`GuildLogWalker`: `Managers.Feature.getFeatureInstance(CustomGuildLogScreenFeature.class).isEnabled()`) and, through retro's `WynntilsConfigOverrides`, writes settings. It finds a setting as `/wynntils config set <feature> <setting> <value>` (`ConfigCommand`) does, with the public API:

- `Managers.Feature.getFeatureFromString(shortName)` — the feature whose `getShortName()` (class simple name minus `Feature`, e.g. `ItemHighlight`, `CustomPlayerListOverlay`) equals it; then `feature.getConfigOptionFromString(fieldName)` (e.g. `highlightTexture`, or `userEnabled`, every feature's on/off switch).
- `Config<T>`: `get()`, `tryParseStringValue(String)` (an enum by its JSON name such as `tag`, otherwise the wrapper's `String` constructor; `null` when it cannot), `setValue(T)` (runs the owner's `updateConfigOption`, so `userEnabled` turns the feature on or off; marks it user-edited; **a `null` resets it to the default**), `reset()` (default, and clears `userEdited`, so the setting leaves the file), `userEdited()`.
- An enum setting's text is its JSON name: `EnumUtils.toJsonFormat` (Guava `UPPER_UNDERSCORE` to `LOWER_CAMEL`) writes it and `fromJsonFormat`, behind `tryParseStringValue`, reads it back, so `ShiftBehavior.ENABLED_IF_SHIFT_HELD` is `enabledIfShiftHeld`; an upper-case spelling does not parse.
- `WynntilsContentBookFeature` (short name `WynntilsContentBook`) holds the content book key bind and the Wynntils menu and guide key binds, and `shiftBehaviorConfig` (`ShiftBehavior`: `none`, `enabledIfShiftHeld`, `disabledIfShiftHeld`, the default), which decides when its own content book screen replaces Wynncraft's container (`WrappedScreenOpenEvent`), from whether shift was held at the last arm swing or item use. The same in 4.1.17 and 4.2.16. Retro sets `enabledIfShiftHeld` rather than turning the feature off, which would take the key binds with it.
- `Managers.Config.saveConfig()` — synchronous; writes only user-edited settings.
- Wynntils loads features and settings at the end of the game's first resource reload (`WynntilsMod.onResourcesFinishedLoading`, from `ResourceLoadStateTrackerMixin`), after `CLIENT_STARTED`; until then `Managers.Feature.getFeatures()` is empty.
