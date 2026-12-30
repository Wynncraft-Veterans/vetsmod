---
name: vetsmod Mixins Reference
description: Every vetsmod mixin and accessor — target class, injection point and why it hooks there — plus which way Mixin priorities run and the rules for adding a mixin.
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Mixins Reference

What each mixin under `src/client/java/org/wynnvets/mixin/client/` targets, where it hooks, and why there. What a hook then does is in its Javadoc and in the subsystem doc linked from its entry. When Minecraft moves, re-check every target and method below.

`LaurelBarMixin` and `LegacyScreenshotMixin`, the two into Wynntils' own classes, are in the non-required [vetsmod.wynntils.mixins.json](../src/client/resources/vetsmod.wynntils.mixins.json); everything else is in [vetsmod.client.mixins.json](../src/client/resources/vetsmod.client.mixins.json).

Every injector asks `ServerConnectionListener.enabledOnWynncraft()` before it does anything, or is listed with its reason in `WynncraftGateTripwireTest`, which fails the build otherwise ([CLAUDE.md](CLAUDE.md), Off Wynncraft). It then does its work through its part of `Subsystem`, or is listed in `SubsystemTripwireTest` ([CLAUDE.md](CLAUDE.md), When Wynntils breaks something).

## Chat

### ChatLogMixin
[ChatLogMixin](../src/client/java/org/wynnvets/mixin/client/chat/ChatLogMixin.java), on `ChatComponent`: one cancellable `@Inject` at `HEAD` of both `addServerSystemMessage(Component)` and `addClientSystemMessage(Component)`, `require = 2`.

The chat pipeline's entry point, before vanilla stores or draws the line, so that a line can be suppressed or redrawn. [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §2 owns the steps. Player chat and disguised chat go to `addPlayerMessage`, which is not hooked. The steps that read and hide the replies to vetsmod's own commands go on when a rewriter has broken and `Subsystem.CHAT` is off, since vetsmod still sends those commands.

### AnimatedChatMixin
[AnimatedChatMixin](../src/client/java/org/wynnvets/mixin/client/chat/AnimatedChatMixin.java), on `ChatComponent`: `@Inject` at `HEAD` and at `RETURN` of `addMessageToDisplayQueue(GuiMessage)`.

Wraps each new display line in an `AnimatedGradientSequence` ([vetsmod_rendering.md](vetsmod_rendering.md) §4). The two hooks bracket the insertion, which is how it finds the new lines.

### EmoteResolveMixin
[EmoteResolveMixin](../src/client/java/org/wynnvets/mixin/client/chat/EmoteResolveMixin.java), on `ChatComponent`: `@ModifyVariable` at the `STORE` of the one `GuiMessage` local in the private `addMessage(Component, MessageSignature, GuiMessageSource, GuiMessageTag)`. Checked against the 26.4 client jar, not yet in game.

Turns the pending `:name:` segments of the emotes in vets chat into glyphs ([vetsmod_emotes.md](vetsmod_emotes.md)). It has to come after wynnmod's `@ModifyArg` on the `GuiMessage` constructor (its `EmojiFeature`, priority 12000), so that wynnmod's emoji win. Because the resolved line is what is stored, every later read uses it: the message list, a rescale and the log. It runs on vanilla's component and on each of Wynntils' Chat Tabs components, and resolving a line twice changes nothing, so a Chat Tabs history replay is safe. A failure leaves the line as it was (`Subsystem.CHAT`).

### GuildChatCommandMixin
[GuildChatCommandMixin](../src/client/java/org/wynnvets/mixin/client/chat/GuildChatCommandMixin.java), on `ClientPacketListener`: cancellable `@Inject` at `HEAD` of `sendCommand(String)`.

Hands each command to `GuildChatDispatcher.intercept`, through `InterceptGuard` ([vetsmod_commands.md](vetsmod_commands.md) §2). Fabric's command API hooks the same point and runs first (see [Injection priorities](#injection-priorities)), so a correctly spelled client command such as `/wv check` is Fabric's to answer. Any `HEAD` hook that cancels before this one hides the command from it.

**A click takes another path.** A chat button that runs a command (`ClickEvent.RunCommand`) calls `ClientPacketListener.sendUnattendedCommand`, which no vetsmod mixin hooks. Fabric's command API does: a click that names a registered client command runs it (`/wv invite-force`, `/wv anni <mode>`). Anything else goes to vanilla's `verifyCommand`, which sends it at once only when the client's copy of the server's command tree parses it with no issue. Otherwise a confirmation screen opens, and for a command the tree cannot parse its Run button sends the raw packet. A click on `/caution-go …` would therefore never reach `GuildChatDispatcher`, which is why the caution buttons fill the chat box (`ClickEvent.SuggestCommand`) and staff press Enter.

## Command

### UnlockCommandMixin
[UnlockCommandMixin](../src/client/java/org/wynnvets/mixin/client/command/UnlockCommandMixin.java), on `ClientPacketListener`: cancellable `@Inject` at `HEAD` of `sendCommand(String)`.

Takes `/unlock` before it is sent, because the key is a bearer token that must never reach a game server. That is also why it matches any letter case, and why off Wynncraft, and once `Subsystem.CORE` is off, it still stops an `/unlock` whose argument is shaped like a key. While vetsmod is turned off it stops nothing. The key's handling is in [vetsmod_guild_system.md](vetsmod_guild_system.md) §4, and the `auth` frame in [vetsmod_networking.md](vetsmod_networking.md) §8.

## Extras

### PanoramaRendererMixin
[PanoramaRendererMixin](../src/client/java/org/wynnvets/mixin/client/extras/PanoramaRendererMixin.java), on `GuiRenderer` (it is named after 1.21.11's `PanoramaRenderer`): `@WrapOperation` on the `CubeMap.render(float, float)` call in `render()`.

Lets `ExtrasPanorama.draw` pick which cube map that call draws, Vetlas's or the renderer's own ([vetsmod_extras.md](vetsmod_extras.md), "The panorama"). `Panorama.extractRenderState` sets the turn and lays the overlay, so wrapping only the draw leaves both vanilla's. The one call serves the main menu, every screen opened with no world and the loading screens, with whichever panorama the resource packs give.

## Legacy item

[project_legacy_items.md](project_legacy_items.md) owns what these do.

### LegacyHighlightMixin
[LegacyHighlightMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyHighlightMixin.java), on `AbstractContainerScreen`: `@Inject` at `HEAD` of `extractContents(GuiGraphicsExtractor)` and of `updateQuickCrafting(SlotWidget)`, and a `@Shadow` of `getHoveredSlot()`.

Despite its name it draws nothing. `extractContents` runs before any slot widget extracts its tooltip, so the hovered item is recorded in time for the rewrite. It records the slot under the mouse; `LegacyTooltipEventListener` covers the one the keyboard selected. `extractSlots` calls `updateQuickCrafting` once per active slot each frame, which is where an item's `tooltip_style` component shows that the server has the new tooltip styles.

### LegacyHotbarMixin
[LegacyHotbarMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyHotbarMixin.java), on `Hud`: `@Inject` at `HEAD` of `extractSlot(GuiGraphicsExtractor, int, int, Player, ItemStack, int)`.

Draws the highlight under a hotbar item. Containers get theirs through Wynntils' `SlotRenderEvent.Pre` (`SlotWidgetExtractEvent.Pre` after beta.7), which is not posted for the HUD's hotbar. <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, keep the new name alone. -->

### LegacyItemTooltipMixin
[LegacyItemTooltipMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyItemTooltipMixin.java), on `GuiGraphicsExtractor`:
- a cancellable `@Inject` at `HEAD` of `setTooltipForNextFrame(Font, List, Optional, int, int, Identifier)`;
- in the two item-stack overloads, `setTooltipForNextFrame(Font, ItemStack, int, int)` and the one that also takes a `ClientTooltipPositioner`, a `@WrapOperation` on the `createTooltipComponents(List, Optional)` call and a `@ModifyArg(index = 5)` on the `setTooltipForNextFrameInternal(...)` call, both `require = 2`, which share the chosen border through `@Share`.

These are the last points where a tooltip is still lines of text. The item-stack overloads do not call the first one, so they need hooks of their own. The class Javadoc lists the tooltips that never come this way.

### LegacySlotTooltipMixin
[LegacySlotTooltipMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacySlotTooltipMixin.java), on `SlotWidget` at priority 1100: `@Inject` in `extractTooltipForNextRenderPass(GuiGraphicsExtractor)`, at its call to `AbstractWidget.extractTooltipForNextRenderPass(GuiGraphicsExtractor)`.

Each slot widget builds and draws its own tooltip, which never reaches `LegacyItemTooltipMixin`. Wynntils' `SlotWidgetMixin` injects at the same call to set the tooltip its event chain left, and this one must run after it: it reads that tooltip back and replaces it. When Wynntils cancels the draw, it does not run at all.

### LegacyScreenshotMixin
[LegacyScreenshotMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyScreenshotMixin.java), on Wynntils' `ItemScreenshotFeature`: `@WrapMethod` on `takeScreenshot(Screen, SlotWidget, List, Identifier)`, `require = 1`.

Wynntils draws its item screenshot during its own tooltip event, before the slot's tooltip exists for `LegacySlotTooltipMixin` to rewrite. This is the one place its lines and border can still be changed.

## Retro

[vetsmod_retro.md](vetsmod_retro.md) owns what these do. Retro's HUD is not a mixin: `RetroHud` replaces vanilla's HUD elements through Fabric's `HudElementRegistry`, with `HudAccessor` below.

These hooks run on every server, unlike Wynntils' events, so what they call asks `RetroModeManager.isLiveOnWynncraft()` rather than `isPackLive()` alone. The exception is the reload mixin: the injector decides there, and off Wynncraft it leaves a reload that holds a server pack alone.

### RetroItemModelResolverMixin
[RetroItemModelResolverMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroItemModelResolverMixin.java), on `ItemModelResolver`: `@ModifyExpressionValue` on the `ItemStack.get(DataComponentType)` call in `appendItemLayers`.

Draws single stacks as another item (`stack_models`). A model stub would change every stack that uses the model. The stack keeps its component, so Wynntils and the rest of the game see it unchanged.

### RetroResourceReloadMixin
[RetroResourceReloadMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroResourceReloadMixin.java), on `ReloadableResourceManager.createReload`: `@ModifyVariable` at `HEAD` on its pack list, and `@Inject` at `RETURN`.

`createReload` is the only place a pack can go above a server pack, which Minecraft fixes at the top of the list the player sees. Both of Minecraft's reloads pass through it, and Fabric's resource loader does not hook it. The `RETURN` hook follows the reload to its end. Both run on the render thread, so they do no work there (retro §2).

### RetroHoveredSlotMixin
[RetroHoveredSlotMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroHoveredSlotMixin.java), on `AbstractContainerScreen`: `@ModifyReturnValue` at `RETURN` of `getHoveredSlot()` and of `getFocusedSlotWidget()`.

The first is the lookup behind clicks, drags and number keys, the second behind the keyboard's selection, so a slot neither returns is inert. Vanilla's own bookkeeping is untouched.

### RetroSlotWidgetMixin
[RetroSlotWidgetMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroSlotWidgetMixin.java), on `SlotWidget`: `@ModifyExpressionValue` on the `isHovered()` calls, and another on the `isFocused()` calls, in `extractSlotHighlight(GuiGraphicsExtractor, Identifier)` and `extractTooltipForNextRenderPass(GuiGraphicsExtractor)`, each `require = 2`.

A slot widget draws its highlight and tooltip from its own state, not from `getHoveredSlot`, so `RetroHoveredSlotMixin` alone would leave an inert slot lit.

### RetroEffectsInInventoryMixin
[RetroEffectsInInventoryMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroEffectsInInventoryMixin.java), on `EffectsInInventory`: `@ModifyExpressionValue` on the `LocalPlayer.getActiveEffects()` call in `extractRenderState(GuiGraphicsExtractor)`.

The method reads the effects once and sizes the list from them, so filtering that read covers the drawing and the spacing, and the player keeps the effects the server sent.

### RetroContainerBackgroundMixin
[RetroContainerBackgroundMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroContainerBackgroundMixin.java), on `ContainerScreen`, `HopperScreen` and `AbstractMountInventoryScreen`: `@ModifyArg(index = 1)` on the texture of the `GuiGraphicsExtractor.blit(GuiPipeline, Identifier, …)` calls in `extractBackground(GuiGraphicsExtractor)`.

The three screens take their texture from a static field or a getter; the argument is the one point they share. `extractBackground` runs before `extractLabels`, so the decision about the screen's title is made here first, and the label reuses it (retro §7).

## Top-level

These are directly under `mixin/client/`, not in a subpackage.

### NametagMixin
[NametagMixin](../src/client/java/org/wynnvets/mixin/client/NametagMixin.java), on `AvatarRenderer` at priority 900: `@Inject` at `TAIL` of `extractRenderState(Avatar, AvatarRenderState, float)`, and `@WrapOperation` on the `submitNameDisplay(AvatarRenderState, …)` call inside the bridge method `submitNameDisplay(EntityRenderState, …)`.

Recolours nametags: anni role colours ([vetsmod_mwe_anni.md](vetsmod_mwe_anni.md), "Player highlights"), else a supporter's gradient ([vetsmod_rendering.md](vetsmod_rendering.md) §2). The `TAIL` puts our colour in `state.nameTag` before Wynntils' hook on `submitNameDisplay` reads it, and the wrap restores the gradient after wynnmod has rebuilt the nametag. The class Javadoc explains both.

Wynncraft puts the team colour in the nametag's text, as a leading `§` code, and vanilla's text renderer lets that win over a `Style`. Strip the codes before colouring, or the new colour never shows.

**Testing it.** Wynntils draws a nametag itself, and cancels vanilla's, only in some cases, so a fault can show on those players alone. `CustomNametagRendererFeature.onPlayerNameTagRender` decides:
- Wynntils draws it for every Wynntils user, whatever `showWynntilsMarker` says, and for the player under the crosshair while `showGearOnHover` is on and Hades has their gear.
- Vanilla draws it for everyone else, for an NPC, and for the player whose `PlayerViewerScreen` is open.
- Nobody draws it with `hidePlayerNametags` on (NPCs aside), or with `hideAllNametags`, which cancels `EntityNameTagRenderEvent` instead.

`/wv debug trigger nametagsDump` prints what the anni branch goes by: the gate, each player's registry hit, their display name with `§` as `&`, and the colour it would pick. It works that colour out for itself, so it does not show that the mixin ran.

**Other mods.** wynnmod and WynnExtras have no 26.x build yet. When wynnmod ports, re-check what it wraps and that 900 still makes ours the inner wrap. On 1.21.11 WynnExtras adds a badge to the label of each `SubmitNodeCollector.submitNameTag` call in `AvatarRenderer.submitNameTag`; in 26.4 those calls are in `EntityRenderer`'s final `submitNameDisplay(…, int)`, so read its hooks again too. Nothing here reacts to it; `ModCompat.WYNNEXTRAS_PRESENT` is the flag for when something must.

### CommandSuggestionsMixin
[CommandSuggestionsMixin](../src/client/java/org/wynnvets/mixin/client/CommandSuggestionsMixin.java), on `CommandSuggestions`: cancellable `@Inject` at `HEAD` of `extractUsage(GuiGraphicsExtractor)` and of `formatChat(String, int)`.

While the player is in the world queue, hides the error text, usage hints and red highlight on typed commands. The queue server registers almost no commands, so without it `/g` and the rest look wrong although vetsmod handles them.

**wynnmod** (2.4.5, 1.21.11 only) hooks the same class for its `:emoji` autocomplete, but neither of these methods, and draws its preview through `EditBox.applyFormat`, so the two do not conflict. Re-check that when it ships a 26.x build. If its preview has moved into `formatChat`, the `null` returned there would hide it while queued; the fix belongs on our side, gated on `ModCompat.WYNNMOD_PRESENT`.

### QueueTitleMixin
[QueueTitleMixin](../src/client/java/org/wynnvets/mixin/client/QueueTitleMixin.java), on `ClientPacketListener` at priority 500: `@Inject` at `HEAD` of `setTitleText(ClientboundSetTitleTextPacket)`.

Reads the queue title from the packet, so that a mod that cancels Wynntils' `TitleSetTextEvent` (WynnLimbo, for one) cannot hide it. At 500 it runs before Wynntils' own `HEAD` inject and those of other default-priority mods; only a cancel from a mod below 500 can still skip it.

### BossHealthOverlayMixin
[BossHealthOverlayMixin](../src/client/java/org/wynnvets/mixin/client/BossHealthOverlayMixin.java), on `BossHealthOverlay` at priority 500 (which does nothing here): `@Redirect` on the `Map.values()` call in `extractRenderState(GuiGraphicsExtractor)`.

Draws only vetsmod's anni bar while it is active ([vetsmod_mwe_anni.md](vetsmod_mwe_anni.md), "Boss bar"). It filters the draw because cancelling the bar packets crashes the client; the class Javadoc says how.

### EntityGlowingMixin
[EntityGlowingMixin](../src/client/java/org/wynnvets/mixin/client/EntityGlowingMixin.java), on `Entity`: cancellable `@Inject` at `HEAD` of `isCurrentlyGlowing()`.

Reports a glow for an entity with a Wynntils glow colour, so that a player Wynncraft gives no glow can be outlined. **It may be redundant.** `isCurrentlyGlowing()` reaches the drawing only through `Minecraft.shouldEntityAppearGlowing`, whose one caller sets `outlineColor` in `EntityRenderer.extractRenderState`, and Wynntils then writes the glow colour into that field itself. Outlines have not been tried in game without this mixin.

### EntityOutlineColorMixin
[EntityOutlineColorMixin](../src/client/java/org/wynnvets/mixin/client/EntityOutlineColorMixin.java), on `EntityRenderer`: `@Inject` at `TAIL` of `extractRenderState(Entity, EntityRenderState, float)`.

Clears the outline of players outside the anni registry while the highlight gate holds. Only the render state changes, so the scoreboard teams behind the colours stay as Wynncraft sent them and nothing is left over when the gate closes.

### LaurelBarMixin
[LaurelBarMixin](../src/client/java/org/wynnvets/mixin/client/LaurelBarMixin.java), on Wynntils' `CustomNametagRendererFeature`: two `@WrapOperation`s in `drawBadges`, on the `LeaderboardService.getPlayerBadges` and `RenderUtils.renderLeaderboardBadge` calls, both `require = 0`. Both also list the names Wynntils uses after beta.7, `submitBadges` and `submitLeaderboardBadge`. <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, name only those two above and delete this sentence. -->

Adds the vets laurels to Wynntils' badge bar, where they inherit its layout, rotation, sneak dimming and settings. [vetsmod_laurels.md](vetsmod_laurels.md) has the encoding, the failure modes and the bump-time check.

## Accessors

Each accessor's Javadoc says why the value cannot be had another way.

| Accessor | Opens | For |
|---|---|---|
| [BossHealthOverlayAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/BossHealthOverlayAccessor.java) | `BossHealthOverlay.events` | `VetsBossBarManager` adds and removes vetsmod's own bar without a packet |
| [HudAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/HudAccessor.java) | `Hud.contextualInfoBar` | `RetroHud` asks whether vanilla draws the experience bar this frame |
| [AbstractWidgetAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/AbstractWidgetAccessor.java) | `AbstractWidget.tooltip` | `LegacySlotTooltipMixin` reads the tooltip Wynntils set on a slot widget |
| [TooltipAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/TooltipAccessor.java) | `Tooltip.title`, `messages` and `splitLines`; sets `splitLines` and `style` | `LegacySlotTooltipMixin` turns that tooltip back into lines, and gives its replacement the same layout and the border it chose |
| [CommandBoxAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/CommandBoxAccessor.java) | `CommandBox.dispatcher` | `CommandCompletionSync` reads the client's copy of the server's command tree ([vetsmod_commands.md](vetsmod_commands.md) §1) |

## Injection priorities

Mixin applies mixins in ascending `priority` order (the default is 1000), so a **lower number is applied first**. At `HEAD` it also **runs first**, and its `ci.cancel()` skips every inject after it, because each callback goes in just before the method's original first instruction. This was confirmed in game on 2026-10-23: Fabric's command API and `GuildChatCommandMixin` both inject at `HEAD` of `sendCommand` at 1000, Fabric's config is applied first, and a typed `/wv check Foo Bar` got Fabric's error. Where two mixins wrap the same call, the lower number is the inner wrap.

⚠️ **NeoForge's `EventPriority`, which Wynntils' event bus uses, runs the other way**: `HIGHEST` runs first and `LOWEST` last. Check which system a claim is about before trusting its direction.

| Mixin | Priority | Why |
|-------|----------|-----|
| `QueueTitleMixin` | 500 | Runs before the default-priority `HEAD` injects, so a cancel in one cannot skip it |
| `NametagMixin` | 900 | Puts its wrap inside wynnmod's |
| `LegacySlotTooltipMixin` | 1100 | Runs after Wynntils has set the slot's tooltip |
| `BossHealthOverlayMixin` | 500 | Nothing depends on it: two redirects of one call clash whatever their order |

The rest are at the default, and nothing depends on it.

## Adding new mixins

Declare it in the config by its path under `mixin/client/` (`chat.ChatLogMixin`), ask `ServerConnectionListener.enabledOnWynncraft()` first in every injector, and run the rest through its part of `Subsystem`, with any call to the original outside it.

- **A mixin into another mod's class goes in the non-required config with `require = 0`.** `vetsmod.client.mixins.json` is `required: true` with `defaultRequire: 1`, so a Wynntils refactor of a target there would crash the game at load, where `Subsystem` cannot help, and players update Wynntils on their own. In `vetsmod.wynntils.mixins.json` (`required: false`, `defaultRequire: 0`) a handler that does not match is a WARN. If it is a `@WrapOperation`, the class then loads untransformed, which also drops any other mod's mixins into it; a `@WrapMethod` costs only its own mixin. A target method that is not there is not even a WARN, unless the handler has `require = 1`. Give it that only when it takes the whole method, as `LegacyScreenshotMixin`'s does: on a call inside a method, a missing call would then crash the game. The price is that a mistake is only a log line, in a dev run as in the released jar, so check `latest.log` ([vetsmod_laurels.md](vetsmod_laurels.md)).
- **No non-private statics in a mixin class**, methods or fields (a `@Shadow` aside): Mixin throws `InvalidMixinException` at load. Put a public static helper in an ordinary class.
- **Filter what is read or drawn; don't cancel what is written.** Cancelling vanilla's `BossHealthOverlay#update` left vanilla's bookkeeping wrong and crashed the client. `BossHealthOverlayMixin`, `EntityOutlineColorMixin` and `RetroEffectsInInventoryMixin` show the alternative.
- **Check the assignment, not only the getter.** Vanilla often converts a value on its way into a field: `EntityRenderer` passes `getTeamColor()` through `ARGB.opaque`, so a getter that returns 0 gives opaque black, not "no outline".
- **A hook on the chat path must let vetsmod's own lines through** (`LocalChatDispatch.isInternalDispatch()`), or it rewrites its own output.
- **Minecraft is unobfuscated** from 26.1, so the names in the sources are the names at runtime. `./gradlew genSources` writes the decompiled sources under `.gradle/loom-cache/minecraftMaven/net/minecraft/`. Many 1.21.11 `render*` methods are `extract*` in 26.4, and `GuiGraphics` is `GuiGraphicsExtractor`.
- **MixinExtras is available** (`@WrapOperation`, `@ModifyExpressionValue`, `@ModifyReturnValue`); MixinSquared is not.
