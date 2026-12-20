---
name: vetsmod Mixins Reference
description: All 28 registered entries (23 mixins + 5 accessors) across two configs — target, inject point, purpose, rationale. Organized by subpackage (chat, command, extras, legacy, retro, accessors) and the top-level mixins.
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Mixins Reference

28 registered entries — 23 mixins plus five accessor interfaces — all client-side (under `src/client/java/org/wynnvets/mixin/client/`), in two configs: 27 in [vetsmod.client.mixins.json](../src/client/resources/vetsmod.client.mixins.json) and `LaurelBarMixin` alone in the non-required [vetsmod.laurels.mixins.json](../src/client/resources/vetsmod.laurels.mixins.json). Grouped by subpackage below.

Every injector asks `ServerConnectionListener.onWynncraft()` before it does anything, or is listed with its reason in `WynncraftGateTripwireTest`, which fails the build otherwise ([CLAUDE.md](CLAUDE.md), Off Wynncraft).

## Chat (4)

### ChatLogMixin
[ChatLogMixin](../src/client/java/org/wynnvets/mixin/client/chat/ChatLogMixin.java)
- **Target:** `@Mixin(ChatComponent.class)`
- **Method:** one `@Inject` on `addServerSystemMessage(Component)` and `addClientSystemMessage(Component)` at `@At("HEAD")`, `cancellable=true`, `require=2`
- **Purpose:** Main chat pipeline hook. Runs once per line, on the HUD component only (after the Wynncraft gate, `ChatHookGate.shouldRun` skips Wynntils Chat Tabs' per-tab re-adds), then streamer-mode observe → log → guild state detect → mod-initiated response suppression → six-rewriter chain → a line left on screen is counted toward the `Prepend` badge dedup (`LocalChatDispatch.countServerLine`). The observe call is **first**, before logging and before the internal-dispatch check; [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §"ChatLogMixin — the system-message hooks" owns the full step list; player chat and disguised chat go to `addPlayerMessage`, which is not hooked
- **Why:** Centralizes chat interception; blocks mod-internal dispatch loops (ThreadLocal `INTERNAL_CHAT_DISPATCH`); suppresses `/gu stats`, `/gu rank`, `/v`, `/find` echo feedback (the `/gu rank` test, `isStaffRankCheckMessage`, delegates to `GuildStateManager.isStaffRankReply`, so it hides the same three replies `StaffRankChecker` recognises, the guildless one included); delegates to rewriters

### AnimatedChatMixin
[AnimatedChatMixin](../src/client/java/org/wynnvets/mixin/client/chat/AnimatedChatMixin.java)
- **Target:** `@Mixin(ChatComponent.class)`
- **Method:** `addMessageToDisplayQueue(GuiMessage)` — HEAD + RETURN injections
- **Purpose:** On HEAD, snapshot the *identity* of the current first line; on RETURN, walk forward to that same reference to count what was prepended and wrap those lines with `AnimatedGradientSequence`. It does **not** read the `ThreadLocal<AnimConfig>` that `beginAnimation()` sets — every wrapper is built from `AnimatedGradientSequence.effectiveDefaultStart()`/`effectiveDefaultEnd()`/`DEFAULT_CYCLE_TIME_MS`. Custom colours passed to `beginAnimation` are therefore ignored; the only caller happens to pass exactly those defaults.
- **Why:** Enables smooth time-based gradient animation on newly-inserted chat lines without running a separate tick loop

### EmoteResolveMixin
[EmoteResolveMixin](../src/client/java/org/wynnvets/mixin/client/chat/EmoteResolveMixin.java)
- **Target:** `@Mixin(ChatComponent.class)`
- **Method:** `@ModifyVariable(at = @At("STORE"))` on the one `GuiMessage` local of the private `addMessage(Component, MessageSignature, GuiMessageSource, GuiMessageTag)`; the handler is `vetsmod$resolveEmotes`. Checked against the 26.4 client jar with javap, not yet run in game
- **Purpose:** Rebuilds the stored `GuiMessage` around `EmoteResolver.resolve(content)`, which turns the pending `:name:` segments of `/wv extras emotes` into glyphs ([vetsmod_extras.md](vetsmod_extras.md) "The emotes" owns the feature). It does nothing off Wynncraft (`onWynncraft()`) and until `EmoteFormatter.emittedAny()` is true, which a pending segment's first build sets, so a player who has never turned emotes on pays one read per line. It has no `try`/`catch`, by design: a throw reaches `addMessage`
- **Why:** The resolve has to come after wynnmod's `@ModifyArg` on the `GuiMessage` constructor (its `EmojiFeature`, priority 12000), so that a token wynnmod replaced has lost its pending font and is skipped, and wynnmod's emoji win. Storing the resolved line means every later read of it uses it: the message list, a refresh or rescale, and the log. `ChatListener` hands the narrator the line itself, so it reads a token's text. The mixin targets the class, so it runs on vanilla's component and on each of Wynntils' Chat Tabs components, and the resolve is idempotent, so a Chat Tabs history replay is safe

### GuildChatCommandMixin
[GuildChatCommandMixin](../src/client/java/org/wynnvets/mixin/client/chat/GuildChatCommandMixin.java)
- **Target:** `@Mixin(ClientPacketListener.class)`
- **Method:** `sendCommand(String command)` at `@At("HEAD")`, `cancellable=true`
- **Purpose:** Hands each command that reaches it to `GuildChatDispatcher.intercept(command)`, which acts on the prefixes in [vetsmod_commands.md](vetsmod_commands.md) §2's table (`/g`, `/wg`, `/v` and the rest; `/msg` is not one of them). A command that another `sendCommand` `HEAD` hook cancels before this one runs never reaches it. fabric-command-api-v2's hook runs first (both at the default priority, Fabric's config applied first; confirmed in game on 2026-10-23), so a correctly spelled client command such as `/wv check` is Fabric's to answer.
- **Why:** Staff `/v` gets fanned out to every other staff member in the WV online staff feed via `MessageFanoutDispatcher`; Wynncraft natively has no multi-staff chat
- **Not hooked — the click path:** a chat button that runs a command (`ClickEvent.RunCommand`) reaches `ClientPacketListener.sendUnattendedCommand`, not `sendCommand`, and no vetsmod mixin hooks it. Fabric's command API does: a click that names a registered client command runs it there (`/wv invite-force`, `/wv anni <mode>`). Anything else goes to vanilla's `verifyCommand`, which sends it at once only when the client's copy of the server's command tree parses it with no issue; otherwise a confirmation screen opens, and for a command the tree cannot parse, its Run button sends the raw packet. So a click on `/caution-go …` would never reach `GuildChatDispatcher`, which is why the caution buttons fill the chat box (`ClickEvent.SuggestCommand`) and staff press Enter

## Command (1)

### UnlockCommandMixin
[UnlockCommandMixin](../src/client/java/org/wynnvets/mixin/client/command/UnlockCommandMixin.java)
- **Target:** `@Mixin(ClientPacketListener.class)`
- **Method:** `sendCommand(String command)` at `@At("HEAD")`, `cancellable=true`
- **Purpose:** Intercepts `/unlock` and `/unlock <key>` before the server. It matches a command that starts with `unlock` in any letter case (so `/Unlock <key>` too), followed by a space or the end. Off Wynncraft it leaves the command to that server, except that it cancels one whose argument is key-shaped (`GuildStateManager.isUnlockKeyShaped`) and prints a red line. On Wynncraft it cancels the send and hands the key to `GuildStateManager.tryUnlock`; checking the key's shape, storing it in `vetsAuthKey` and sending the `auth` frame are `UnlockManager`'s.
- **Why:** The key is a bearer token issued by dazebot's `/vetsmod` Discord command, and is meant never to reach a game server. Server-side validation happens asynchronously via dazebot HTTP introspection — see [vetsmod_guild_system.md §4](vetsmod_guild_system.md) and [vetsmod_networking.md §8](vetsmod_networking.md).

## Extras (1)

### PanoramaRendererMixin
[PanoramaRendererMixin](../src/client/java/org/wynnvets/mixin/client/extras/PanoramaRendererMixin.java)
- **Target:** `@Mixin(GuiRenderer.class)` (`net.minecraft.client.gui.render.GuiRenderer`; the class keeps the name it had when it targeted the 1.21.11 `PanoramaRenderer`, which the extras docs and tests use)
- **Method:** `render()`, with MixinExtras' `@WrapOperation` on its `CubeMap.render(float, float)` call (`Lnet/minecraft/client/renderer/CubeMap;render(FF)V`): one call to `ExtrasPanorama.draw`, which gets the client, the renderer's own cube map, and a lambda that makes the original call on whichever cube map it picks.
- **Purpose:** While `/wv extras panorama` is on, retro is off and Vetlas has not failed this session, draws the Vetlas cube map, made from the faces vetsmod downloads from i.wynnvets.org, in place of the one the renderer holds; otherwise the renderer's own, which is also what shows until the faces are downloaded. The body is one call into code that throws only what the renderer's own draw throws.
- **Why:** `Panorama.extractRenderState` turns the panorama and lays vanilla's overlay over it, and `GuiRenderer.render()` draws the cube map at that turn, so wrapping only the cube map's draw leaves the turn and the overlay vanilla's. Vanilla extracts the panorama behind the main menu, every screen opened with no world, `GenericMessageScreen` and the level-loading screen, so one hook covers them all, and it works with whichever panorama the packs give, Wynntils' preloaded copy of Wynncraft's included. The choice is made at each draw, so the setting needs no reload. [vetsmod_extras.md](vetsmod_extras.md) owns the rest.

## Legacy item (4)

### LegacyHighlightMixin
[LegacyHighlightMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyHighlightMixin.java)
- **Target:** `@Mixin(AbstractContainerScreen.class)`
- **Method:** Two injections — `updateQuickCrafting(SlotWidget)` HEAD + `extractContents(GuiGraphicsExtractor)` HEAD, and a `@Shadow` of `getHoveredSlot()`, which returns the slot's `SlotWidget`
- **Purpose:** `extractContents` hook captures hover context (`LegacyItemHandler.currentItemHasFoil`, `currentItemStack`, plus `currentHoveredSlot` for the item-dump tool) before the slot widgets extract their tooltips, clearing all three when no item is hovered; it reads `getHoveredSlot()` (the mouse), not `getFocusedSlotWidget()` (the keyboard). `updateQuickCrafting` hook (`extractSlots` calls it once per active slot each frame) sets `newTooltipStylesAvailable = true` when it sees a `tooltip_style` component
- **Why:** Tooltip rewriter needs hover state; new-server detection enables gold tooltip border without garish fallback on pre-update servers
- **Note:** Does NOT draw — drawing happens in `LegacyHighlightEventListener` (Wynntils `SlotRenderEvent.Pre`, LOWEST)

### LegacyHotbarMixin
[LegacyHotbarMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyHotbarMixin.java)
- **Target:** `@Mixin(Hud.class)`
- **Method:** `extractSlot(GuiGraphicsExtractor, int x, int y, Player, ItemStack, int seed)` at `@At("HEAD")`
- **Purpose:** Draws legacy-item highlight directly on hotbar slots (Wynntils' container-screen `SlotRenderEvent.Pre` doesn't fire for the vanilla hotbar; Wynntils posts a separate `HotbarSlotRenderEvent.Pre` from its `HudMixin` at the same `Hud.extractSlot` HEAD, and vetsmod does not subscribe to it)
- **Why:** Mirrors container-screen highlight behaviour on hotbar; gated by `LEGACY_ITEM_HIGHLIGHTING`

### LegacyItemTooltipMixin
[LegacyItemTooltipMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacyItemTooltipMixin.java)
- **Target:** `@Mixin(GuiGraphicsExtractor.class)`
- **Methods:** three handlers. The inner overload `setTooltipForNextFrame(Font, List<Component>, Optional<TooltipComponent>, int, int, Identifier)` at `@At("HEAD")`, `cancellable=true`. In each of the two item-stack overloads (`setTooltipForNextFrame(Font, ItemStack, int, int)` and the one that takes a `ClientTooltipPositioner`), MixinExtras' `@WrapOperation` on the `createTooltipComponents(List, Optional)` call and `@ModifyArg(index = 5)` on the `setTooltipForNextFrameInternal(...)` call, both `require = 2`, sharing the chosen border through a `@Share` ref.
- **Purpose:** The inject and the wrap each call `LegacyItemHandler.processTooltip()`, a one-line delegate to `LegacyTooltipRenderer.processTooltip()` (12-branch cascade; `LegacyTooltipRenderer` is package-private, so the mixin cannot call it directly). The inner overload, if modified, cancels vanilla and re-invokes with mutable copy + optional gold border. The item-stack overloads (chat item hovers among them) do not call the inner one, so the wrap records the stack as the hovered item (`LegacyItemHandler.setHoveredItem`; Wynntils posts no event there), then hands the rewritten lines on and the `@ModifyArg` the border, with no second call. Container slots reach neither: [LegacySlotTooltipMixin](#legacyslottooltipmixin) rewrites theirs. A tooltip drawn through `GuiGraphicsExtractor#tooltip` directly (Wynntils' hold-to-compare view) bypasses all three, and so do vanilla's recipe-book tooltips, which `RecipeButton` and `GhostSlots` set as widget tooltips
- **Why:** Tooltip is the last render stage; reentry guard prevents loops

### LegacySlotTooltipMixin
[LegacySlotTooltipMixin](../src/client/java/org/wynnvets/mixin/client/legacy/LegacySlotTooltipMixin.java)
- **Target:** `@Mixin(value = SlotWidget.class, priority = 1100)`
- **Method:** `extractTooltipForNextRenderPass(GuiGraphicsExtractor)`, with `@Inject` at the `INVOKE` of `AbstractWidget.extractTooltipForNextRenderPass(GuiGraphicsExtractor)`, the same call Wynntils' `SlotWidgetMixin` injects at
- **Purpose:** Reads the `Tooltip` Wynntils has just set on the widget back as lines (`AbstractWidgetAccessor`, `TooltipAccessor`), hands them to `LegacyItemHandler.processTooltip()` and, when it rewrites them, sets a `Tooltip.createForItem` built from the rewritten copy in its place, with the gold border once the server's new tooltip styles have been seen and `splitLines` copied from the one it replaces. Every pass is recorded for the item-dump tool (`TooltipCapture`)
- **Why:** Each slot widget builds and draws its own tooltip, which never reaches `LegacyItemTooltipMixin`. Priority 1100 applies this after Wynntils' hook, so it runs after Wynntils has set its tooltip, and not at all when Wynntils cancels the draw

## Retro (6)

Retro's HUD is not a mixin: `RetroHud` replaces vanilla's HUD elements through Fabric's `HudElementRegistry`, and reads which bar vanilla draws above the hotbar through `accessors.HudAccessor` below.

The hovered-slot, slot-widget, container-background, effects and item-model mixins run on every server, where Wynntils' events do not reach, so each gates on `RetroModeManager.isLiveOnWynncraft()` (the pack is live and the game is on Wynncraft), not on `isPackLive()` alone. The reload mixin gates on nothing: the injector decides, and off Wynncraft it leaves a reload that holds a server pack alone.

### RetroItemModelResolverMixin
[RetroItemModelResolverMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroItemModelResolverMixin.java)
- **Target:** `@Mixin(ItemModelResolver.class)`
- **Methods:** `appendItemLayers`: MixinExtras `@ModifyExpressionValue` on its `ItemStack.get(DataComponentType)` call, with the stack by `@Local(argsOnly = true)`.
- **Purpose:** Hands the item model about to be drawn to `RetroStackModels.model`, which answers with a `stack_models` row's item while the retro pack is live.
- **Why:** A model stub changes every stack of a model; these are single stacks of a vanilla potion and of a model the keys share. The stack keeps its component, so Wynntils and the rest of the game see it unchanged, and nothing does more than a map lookup while no row's item is drawn.

### RetroResourceReloadMixin
[RetroResourceReloadMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroResourceReloadMixin.java)
- **Target:** `@Mixin(ReloadableResourceManager.class)`
- **Methods:** `createReload` twice: `@ModifyVariable(at = @At("HEAD"), argsOnly = true)` on its one `List<PackResources>` argument, and `@Inject(at = @At("RETURN"))` taking only the `CallbackInfoReturnable<ReloadInstance>`.
- **Purpose:** The first hands each reload's pack list to `RetroPackInjector.inject`, which may insert the retro pack directly above the highest Wynncraft pack; the second hands the new reload to `RetroPackInjector.watch`, which marks the pack live when the reload finishes, or stops retro for the session when a reload with a non-empty retro pack fails. Both are one call into code that never throws.
- **Why:** `createReload` is where a pack list becomes the resource manager, the only place a pack can go above a server pack, which Minecraft fixes at the top of the list the player sees. Both of Minecraft's reloads (start-up and `reloadResourcePacks`) pass through it, and Fabric's resource loader does not hook it (it only re-sorts listeners in `SimpleReloadInstance.create`). It runs on the render thread, so the injector does no work there; [vetsmod_retro.md](vetsmod_retro.md) owns the threading and the no-throw rules.


### RetroHoveredSlotMixin
[RetroHoveredSlotMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroHoveredSlotMixin.java)
- **Target:** `@Mixin(AbstractContainerScreen.class)`
- **Methods:** two, each with MixinExtras' `@ModifyReturnValue` at `@At("RETURN")` and one call to `RetroSlots.hovered(screen, widget.slot())`, which gives `widget` back or `null`: `getHoveredSlot()`, the slot widget under the mouse, and `getFocusedSlotWidget()`, the one the keyboard has selected.
- **Purpose:** While the retro pack is live, returns `null` for an inventory slot that a rectangle the live pack's `image_edits` painted covers whole (the crafting grid, result and offhand, each only when its fill passed its palette guard: `LivePack.imageEdits`, `RetroSlots.paintedOver`), and for an empty `slot_fills` glass slot that never takes an item (button rows; the compass, content book and pouch slots). Accessory slots stay hoverable, so an accessory can still be put on by click or drag.
- **Why:** `getHoveredSlot` is the one lookup behind clicks, drags and the number keys, and `getFocusedSlotWidget` behind the keyboard's selection and the number keys on it, so a slot neither returns is inert to them, and a click on it lands on the glass (a null slot inside the screen does nothing). The highlight and the tooltip do not ask either: each slot widget draws its own, which [RetroSlotWidgetMixin](#retroslotwidgetmixin) answers the same way. Vanilla's bookkeeping is untouched; this filters what comes out.

### RetroSlotWidgetMixin
[RetroSlotWidgetMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroSlotWidgetMixin.java)
- **Target:** `@Mixin(SlotWidget.class)`
- **Methods:** two MixinExtras `@ModifyExpressionValue`s, each on both `extractSlotHighlight(GuiGraphicsExtractor, Identifier)` and `extractTooltipForNextRenderPass(GuiGraphicsExtractor)` with `require = 2`: one on their `SlotWidget.isHovered()` call, one on their `SlotWidget.isFocused()` call. Each returns the read value `&&` whether the widget's slot is live (`RetroSlots.hovered(screen, slot) != null` on `McUtils.screen()`, or true when that is not a container screen).
- **Purpose:** While the retro pack is live, an inert slot (what `RetroHoveredSlotMixin` hides from clicks and keys) shows neither the hover or focus highlight nor a tooltip. Only the slot under the mouse or the selected one is asked, and the call does nothing while the pack is not live on Wynncraft.
- **Why:** A slot widget draws its highlight and tooltip from its own `isHovered()` and `isFocused()`, not from `getHoveredSlot`, so `RetroHoveredSlotMixin` alone would leave an inert slot lit. Filtering the two reads covers the highlight and the tooltip together.

### RetroEffectsInInventoryMixin
[RetroEffectsInInventoryMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroEffectsInInventoryMixin.java)
- **Target:** `@Mixin(EffectsInInventory.class)`
- **Method:** `extractRenderState(GuiGraphicsExtractor)`, with MixinExtras' `@ModifyExpressionValue` on its `LocalPlayer.getActiveEffects()` call (`Lnet/minecraft/client/player/LocalPlayer;getActiveEffects()Ljava/util/Collection;`): one call to `RetroInventoryEffects.visibleEffects(effects)`.
- **Purpose:** While the retro pack is live, leaves the `hidden_inventory_effects` effects (Wynncraft's endless haste and mining fatigue, its "Attack Speed") out of the list beside the inventory, but only while they last forever.
- **Why:** The same render-side filtering as `BossHealthOverlayMixin`'s: the player's effects stay as the server sent them, and only what this list draws changes. `extractRenderState` reads the collection once and sizes the list from it, so filtering the read covers the drawing and the spacing.

### RetroContainerBackgroundMixin
[RetroContainerBackgroundMixin](../src/client/java/org/wynnvets/mixin/client/retro/RetroContainerBackgroundMixin.java)
- **Target:** `@Mixin({ContainerScreen.class, HopperScreen.class, AbstractMountInventoryScreen.class})`, the screens of the container textures Wynncraft repaints (the chest's `generic_54`, `hopper`, `horse`).
- **Method:** `extractBackground(GuiGraphicsExtractor)`, with Mixin's `@ModifyArg(index = 1)` on the texture `Identifier` of its `GuiGraphicsExtractor.blit(GuiPipeline, Identifier, int, int, float, float, int, int, int, int)` calls (the chest draws two, the others one): one call to `RetroContainerTitles.background(screen, texture)`.
- **Purpose:** While the retro pack is live, a screen that keeps Wynncraft's label (a `keep` row, or a title with nothing readable) is drawn on the pack's copy of Wynncraft's own container texture (`wynncraft_copies`, `LivePack.wynncraftCopy`) instead of the vanilla one `same_name` copied over it, so Wynncraft's glyph art sits on the texture it was made for; a screen retro relabels keeps the vanilla texture.
- **Why:** The argument is the narrowest point: the blit's other arguments, and every other draw, stay as they are, and one handler serves all three screens, whose textures come from a static field (chest, hopper) or a getter (`getBackgroundTextureLocation`, mounts). `extractBackground` runs before `extractLabels`, so the screen's title decision is made here first, from the screen's title, the same decision the label then reuses ([vetsmod_retro.md](vetsmod_retro.md) §7).

## Top-level (7)

These seven live directly under `mixin/client/` rather than a subpackage. They're declared in `vetsmod.client.mixins.json` (the first six) and `vetsmod.laurels.mixins.json` (`LaurelBarMixin`) without a subpackage prefix.

### NametagMixin
[NametagMixin](../src/client/java/org/wynnvets/mixin/client/NametagMixin.java)
- **Target:** `@Mixin(value = AvatarRenderer.class, priority = 900)` — load-bearing: it makes vetsmod the inner wrap under wynnmod's outer wrap. wynnmod has no 26.x build yet (2.4.1 is `~1.21.11`), so this is its 1.21.11 arrangement: re-check its wrap target and this priority when it ports.
- **Methods:** two injectors. `@Inject` on `extractRenderState(Avatar, AvatarRenderState, F)` at `@At("TAIL")` (`vetsmod$rewriteNameTag`), plus a `@WrapOperation` around the `submitNameDisplay` call (`vetsmod$reapplyAfterWrap`) that re-applies the override after wynnmod's PRE handler has rebuilt `state.nameTag`. The `ModCompat.WYNNMOD_PRESENT` flag additionally skips the supporter branch at TAIL when wynnmod is loaded, and at the wrap when it is not, so the glint is drawn once either way.
- **Purpose:** Two-branch nametag overlay. **Anni branch (S4)** runs first: while `AnniOutlineTicker.isOutlineSuppressionActive()` AND `vetsAnniNametagsEnabled`, registry hits get the tier `ChatFormatting` colour and outsiders get `DARK_GRAY`. **Crucially:** the inject calls `ChatFormatting.stripFormatting(state.nameTag.getString())` before building the literal — Wynncraft embeds the team colour as a legacy `§<code>` prefix INSIDE the string content (`§awonderkas`, etc.), and without the strip, vanilla's text renderer parses it at draw time and overrides our `.withStyle(...)` colour silently. `stripFormatting` returns `null` for a null input and `""` for a name that is nothing but § codes, so `applyOverride` falls back to the original string rather than emitting a blank nametag. **Supporter branch** runs only if the anni branch didn't fire: replaces static nametag with `NametagAnimator.tryAnimate()` result for supporters.
- **Why TAIL of extractRenderState, not HEAD of the nametag submit (the S4 design, on 1.21.11's `submitNameTag`):** the HEAD inject that dispatches `PlayerNametagRenderEvent` on `submitNameDisplay` is Wynntils' `AvatarRendererMixin` — the same `AvatarRenderer` target this mixin uses, at Wynntils' default priority 1000 against vetsmod's 900. Its subscriber, `CustomNametagRendererFeature.onPlayerNameTagRender`, is a Wynntils `Feature` with an `@SubscribeEvent` handler (not a mixin, and not itself positioned at an injection point); it **cancels** the event whenever it draws the nametag itself — when it adds gear-hover lines for the hovered player, or when the player is a Wynntils user (neither while Wynntils' own player-viewer screen is open on that player) — and also when its `hidePlayerNametags` option is on. The cancel propagates back through `AvatarRendererMixin` via the mixin processor's `if (ci.isCancelled()) return;` guard and skips every HEAD inject that runs after it on the same method — vetsmod's, at the lower priority number, being one. Moving to `extractRenderState` TAIL writes the override into `state.nameTag` *before* Wynntils' event handler reads it; Wynntils' prefixed-name component picks up our colour unchanged.
- **What to test the nametag path against.** `onPlayerNameTagRender` has several early exits before it reaches the gear/badge logic, and only the last of them is the cancel this mixin was fighting. In source order: `nameTagAttachment == null` (returns); the entity is not an `AbstractClientPlayer` (returns); `Models.Player.isNpc(player)` (returns, so vanilla runs); the local user's `hidePlayerNametags` config (**unconditional** `setCanceled(true)`); an open `PlayerViewerScreen` on that same player (returns). Only then come `addGearNametags` (raycast hit, and `showGearOnHover` on, and Wynntils has a Hades record) and `addAccountTypeNametag` (any Wynntils user record — with `showWynntilsMarker` on, the logo-prefixed name alone is enough), each of which can cancel. Separately, `hideAllNametags` cancels wholesale through the `EntityNameTagRenderEvent` path rather than the player path. The historical bug surfaced only on hovered Wynntils-tracked players; non-tracked players appeared to work, masking it. Use `/wv debug trigger nametagsDump` to check the anni branch's inputs even when in-world rendering looks normal: the gate flags, each player's `AnniOutlineRegistry` hit/miss, their display name as `original=` (with `§` shown as `&`, so the embedded team-colour prefix is visible), and the colour the anni branch *would* resolve. It recomputes that colour itself from the gate and the registry; it does not observe the mixin running and does not read `state.nameTag`. Anni-branch behaviour itself (registry tiers, the highlight gate) is in [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md) §"Player highlights".
- **Why anni branch first:** A supporter who is also in a vets-anni party shows their role colour for the duration of the highlight gate, and reverts to the animated glint after the gate closes.
- **Data access:** the TAIL injector receives the entity as its first parameter. The `@WrapOperation` path has only the render state and reads the entity back through Wynntils' `EntityRenderStateExtension.getEntity()`, which Wynntils' `EntityRendererMixin` populates. Both then go through `applyOverride`'s `instanceof AbstractClientPlayer` check (which also rejects a `null` entity) + `getGameProfile().name()` for the username key.
- **WynnExtras:** no 26.x build exists yet (every branch of its repo targets 1.21.11). There it appends its own badge to a player's nametag inside `AvatarRenderer.submitNameTag`, with a `@ModifyArg` on the label of each `SubmitNodeCollector.submitNameTag` call (in its Yarn names, `PlayerEntityRenderer.renderLabelIfPresent` and `OrderedRenderCommandQueue.submitLabel`). In 26.4 those calls sit in `EntityRenderer`'s final `submitNameDisplay(..., int)`, not in `AvatarRenderer`, so read its hooks again when it ports. Nothing here reacts to it yet; `ModCompat.WYNNEXTRAS_PRESENT` is the flag to read when something must.

### CommandSuggestionsMixin
[CommandSuggestionsMixin](../src/client/java/org/wynnvets/mixin/client/CommandSuggestionsMixin.java)
- **Target:** `@Mixin(CommandSuggestions.class)` (Brigadier client-side suggestion box)
- **Methods:** `extractUsage(GuiGraphicsExtractor)` HEAD cancellable, `formatChat(String, int)` HEAD cancellable returning null
- **Purpose:** Suppresses Brigadier's command-error text (e.g. "Unknown or incomplete command") and grey argument-usage hints (everything `extractUsage` draws from the `commandUsage` list) and the red `UNPARSED_STYLE` highlight on the input box while [`QueueStateManager.isInQueue()`](../src/client/java/org/wynnvets/queue/QueueStateManager.java) is true
- **Why:** The Wynncraft queue server registers almost no commands, so most typed commands (`/g`, etc.) light up red even though vetsmod is intercepting them client-side via `GuildChatCommandMixin`. Returning `null` from `formatChat` makes `EditBox.applyFormat` skip that formatter and try the next one; `ChatScreen` adds its own first and `CommandSuggestions`' last, so the text falls back to unstyled (white). The same holds on 1.21.11 and 26.4 (`applyFormat` keeps the null-skip and the `FormattedCharSequence.forward(text, Style.EMPTY)` fallback).
- **wynnmod:** 2.4.5 (1.21.11 only) hooks this class for its `:emoji` autocomplete: `updateCommandInfo` and `showSuggestions`, `SuggestionsList`'s render, and `EditBox.applyFormat` (HEAD, cancelling only to draw an emoji preview, which is unstyled, so the input still is not red). None of them is on `extractUsage`, `renderUsage` or `formatChat`, so the two do not conflict (checked against the 1.21.11 bytecode, 2026-12-17). When wynnmod ships a 26.x build, re-check that it still hooks neither `extractUsage` nor `formatChat` and still previews through `applyFormat`; if it moved into `formatChat`, our queue `null` would hide its preview, and the fix would go on vetsmod's side, gated on `org.wynnvets.util.ModCompat.WYNNMOD_PRESENT`.

### QueueTitleMixin
[QueueTitleMixin](../src/client/java/org/wynnvets/mixin/client/QueueTitleMixin.java)
- **Target:** `@Mixin(value = ClientPacketListener.class, priority = 500)` — below the default 1000, so this mixin is applied first and its `HEAD` callback runs **first**, ahead of Wynntils' and other default-priority injects. See §"Injection priorities".
- **Method:** `setTitleText(ClientboundSetTitleTextPacket)` at `@At("HEAD")`
- **Purpose:** Feeds the raw title text into [`QueueDetector.handleTitleText`](../src/client/java/org/wynnvets/queue/QueueDetector.java) so we can detect the `Queueing for XX##.` queue title.
- **Why:** Vanilla enters `setTitleText` twice per packet — network thread, then render thread. Wynntils' own `HEAD` inject returns early on the network-thread pass (before its event ever fires), and this one runs there regardless; that is what makes it robust against a mod (e.g. WynnLimbo) cancelling the *event*, which can only happen on the later render-thread pass. At 500 it also runs ahead of Wynntils' inject on the render-thread pass, so a cancel of the *method* at `HEAD` from a default-priority mod cannot skip it either; only a cancel from a mod below 500 could.

### BossHealthOverlayMixin
[BossHealthOverlayMixin](../src/client/java/org/wynnvets/mixin/client/BossHealthOverlayMixin.java)
- **Target:** `@Mixin(value = BossHealthOverlay.class, priority = 500)`
- **Method:** `extractRenderState(GuiGraphicsExtractor)`; `@Redirect` on `Ljava/util/Map;values()Ljava/util/Collection;`
- **Purpose:** While `VetsBossBarManager.isActive()`, replace the `events.values()` iteration with a single-element collection holding only our synthetic bar (or empty if it isn't present); otherwise pass through the full collection. Vanilla render still iterates and positions normally — it just sees one entry.
- **Why:** Earlier S3 design cancelled `update(ClientboundBossEventPacket)` and called `events.clear()` on activation (Option B per `boss-bar.md` §3). That left the server's view inconsistent with the local map — subsequent UpdateProgress / UpdateName packets dereferenced `null` in vanilla's `events.get(uuid).setProgress(...)` / `.setName(...)` and crashed the client (reproduced 2026-06-16). Filtering on the render side lets vanilla + Wynntils track bars normally; Wynntils' `Models.StreamerMode.isInStream()` works without the let-through hack.

### EntityGlowingMixin
[EntityGlowingMixin](../src/client/java/org/wynnvets/mixin/client/EntityGlowingMixin.java)
- **Target:** `@Mixin(Entity.class)` (default priority)
- **Method:** `isCurrentlyGlowing()` at `@At("HEAD")`, `cancellable=true`
- **Purpose:** Returns `true` whenever the entity's Wynntils glow colour is non-`NONE`. Written to force vanilla's outline-render path to fire for players the `AnniOutlineTicker` enrolled, even when Wynncraft never put them in a relationship team (no native glow flag). Whether it is needed at all is unconfirmed; see the ⚠️ under **Why**.
- **Why:** Per outlines.md §3 Option C "Cons" — Wynntils' `EntityRendererMixin` will happily override `state.outlineColor` from the glow-colour field, but vanilla won't TRIGGER outline rendering without `isCurrentlyGlowing()` returning true. Without this six-liner, "other vets party" players in light-grey would silently render no outline. ⚠️ That mechanism is not what vanilla's source shows. `isCurrentlyGlowing()` reaches the render path only through `Minecraft.shouldEntityAppearGlowing`, whose one caller is the `outlineColor` ternary in `EntityRenderer.extractRenderState`. Outline rendering keys on `EntityRenderState.appearsGlowing()` (`outlineColor != 0`), which Wynntils' TAIL write already satisfies. Whether this mixin is still needed has not been tested in-game; recorded, not resolved.

### EntityOutlineColorMixin
[EntityOutlineColorMixin](../src/client/java/org/wynnvets/mixin/client/EntityOutlineColorMixin.java)
- **Target:** `@Mixin(EntityRenderer.class)` (default priority)
- **Method:** `extractRenderState(Entity, EntityRenderState, F)` at `@At("TAIL")`
- **Purpose:** Sets `state.outlineColor = 0` for `AbstractClientPlayer` outsiders while `AnniOutlineTicker.isOutlineSuppressionActive()` AND `vetsAnniOutlinesEnabled`. Registry members fall through (Wynntils' own `EntityRendererMixin` TAIL inject overrides `state.outlineColor` from `EntityExtension.getGlowColor()` which the ticker has set).
- **Why this and not a getTeamColor mixin (first try):** Earlier draft was `EntityTeamColorMixin` — HEAD-cancellable on `Entity.getTeamColor()`, returning `0` for outsiders. It rendered every outsider with an **opaque black** outline because vanilla's `extractRenderState` body does `state.outlineColor = ARGB.opaque(getTeamColor())` and `ARGB.opaque(0)` = `0xFF000000`. The outline buffer happily renders that as a solid black glow. Skipping the wrap entirely by clobbering `state.outlineColor` at TAIL of extract sidesteps the issue. Bonus: tab-list colour for outsiders is **not** affected — only `state.outlineColor` is touched. (A `getTeamColor` filter would not have reached the tab list either: in vanilla that `extractRenderState` assignment is the only call site of `Entity.getTeamColor()` outside `Display`'s own override, and `PlayerTabOverlay` colours names through `PlayerTeam.formatNameForTeam`.)
- **Why packet-side never happened:** The original plan called for an `EntityTeamPacketMixin` mutating `ClientboundSetPlayerTeamPacket.color`, requiring an in-dev packet capture to discover Wynncraft's relationship-team patterns. Skipped entirely — the render-side approach needs zero packet inspection and behaves correctly when toggled on/off mid-window (no lingering scoreboard state, no pre-existing-membership leak-through).

### LaurelBarMixin
[LaurelBarMixin](../src/client/java/org/wynnvets/mixin/client/LaurelBarMixin.java)
- **Target:** `@Mixin(value = CustomNametagRendererFeature.class, remap = false)` — Wynntils' class; with Minecraft unobfuscated nothing is remapped either way. The only mixin in `vetsmod.laurels.mixins.json`, a non-required config.
- **Methods:** two `@WrapOperation`s on `drawBadges`, both `require = 0`: `vetsmod$appendLaurels` around the `LeaderboardService.getPlayerBadges` call, and `vetsmod$drawLaurel` around the `RenderUtils.renderLeaderboardBadge` call (name-only target, kept from when its descriptor's Minecraft types needed remapping).
- **Purpose:** The first wrap appends the player's vets laurels to the list Wynntils lays out (`LaurelBadges.withLaurels`). The second recognises one of ours by its negative `uOffset` and substitutes vetsmod's sheet, offset and size before the original draw call.
- **Why:** The laurels then inherit Wynntils' layout, rotation, sneak dimming and config gates unchanged. The encoding, the two failure modes and the bump-time check are in [vetsmod_laurels.md](vetsmod_laurels.md).

## Accessors (5)

### accessors.BossHealthOverlayAccessor
[BossHealthOverlayAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/BossHealthOverlayAccessor.java)
- **Target:** `@Mixin(BossHealthOverlay.class)` (interface)
- **Field:** `@Accessor("events") Map<UUID, LerpingBossEvent> getEvents()`
- **Purpose:** Lets `VetsBossBarManager` insert and remove its synthetic `LerpingBossEvent` directly in the overlay's tracked map without going through the vanilla packet pipeline. That pipeline is deliberately left intact — `BossHealthOverlayMixin` above records the 2026-06-16 crash that cancelling it caused, and filters on the render side instead.
- **Why:** Wynntils already replaces the `events` field with a `ConcurrentHashMap` in its own mixin's `<init>` injector, though none of the access is concurrent: our tick-driver writes, vanilla's render-path reads (including the `events.values()` iteration that `BossHealthOverlayMixin`'s `@Redirect` filters), and vanilla's packet-handler writes all run on the client game thread.

### accessors.HudAccessor
[HudAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/HudAccessor.java)
- **Target:** `@Mixin(Hud.class)` (interface)
- **Field:** `@Accessor("contextualInfoBar") Pair<?, ContextualBar> vetsmod$getContextualInfoBar()` (`com.mojang.datafixers.util.Pair`; its first is the private `Hud.ContextualInfo`, hence the wildcard; `RetroHud` reads `getSecond()`)
- **Purpose:** Tells retro's HUD (`RetroHud`'s `INFO_BAR` replacement) whether vanilla draws the experience bar this frame: it does exactly when the pair's bar is an `ExperienceBar`. Then retro draws Wynncraft's combat experience on it; the locator and a mount's jump bar stay vanilla's ([vetsmod_retro.md](vetsmod_retro.md) §7).
- **Why:** `extractHotbarAndDecorations` picks the bar (`nextContextualInfoState`) from conditions that are partly private (how recently the experience or the jump changed) and stores it in this field before it draws the bar, which is when Fabric calls the `INFO_BAR` element; reading vanilla's own choice beats re-deriving it. The `vetsmod$` prefix keeps the method clear of other mods' accessors on `Hud` (Fabric's own uses `fabric$`).

### accessors.AbstractWidgetAccessor
[AbstractWidgetAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/AbstractWidgetAccessor.java)
- **Target:** `@Mixin(AbstractWidget.class)` (interface)
- **Field:** `@Accessor("tooltip") WidgetTooltipHolder vetsmod$getTooltip()`
- **Purpose:** Lets `LegacySlotTooltipMixin` read the `Tooltip` Wynntils set on a slot widget (`vetsmod$getTooltip().get()`).
- **Why:** `AbstractWidget` keeps its tooltip holder private behind `setTooltip`, which only sets. The lines Wynntils' event chain left are in that tooltip and nowhere else, so rewriting them means reading it back, not rebuilding it from the item.

### accessors.TooltipAccessor
[TooltipAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/TooltipAccessor.java)
- **Target:** `@Mixin(Tooltip.class)` (interface)
- **Fields:** `@Accessor` getters for `title`, `messages` and `splitLines`, and `@Mutable @Accessor` setters for `splitLines` and `style`, all `vetsmod$`-prefixed.
- **Purpose:** Lets `LegacySlotTooltipMixin` read a slot widget's item tooltip back as lines (title, then messages), and give the `Tooltip` it builds in its place the old one's line layout and the border it chose.
- **Why:** `Tooltip.createForItem` splits the item's lines into a title (the first) and the messages (the rest) and takes the border from the item's `tooltip_style`; nothing on `Tooltip` gives the lines back or sets the border. Wynntils builds its tooltip the same way and turns `splitLines` off, so a rebuilt one copies that. The prefix keeps the methods clear of Wynntils' own accessor on `Tooltip`.

### accessors.CommandBoxAccessor
[CommandBoxAccessor](../src/client/java/org/wynnvets/mixin/client/accessors/CommandBoxAccessor.java)
- **Target:** `@Mixin(CommandBox.class)` (interface; `net.minecraft.commands.CommandBox`)
- **Field:** `@Accessor("dispatcher") CommandDispatcher<?> vetsmod$getDispatcher()`
- **Purpose:** Lets `CommandCompletionSync` read the client's copy of the server's command tree, the one the chat box completes and highlights from, through the packet listener's `SuggestionBox` (`connection.commandSuggestions()`, a `CommandBox`) ([vetsmod_commands.md](vetsmod_commands.md) §1, Gates).
- **Why:** The field is protected and nothing public returns it. Fabric has an accessor for the same field, but in its internal mixin package, which is not API.

## Items (beyond legacy)

No non-legacy item mixins. All item behaviour lives in:
- `LegacyHighlightMixin` (container)
- `LegacyHotbarMixin` (hotbar)
- `LegacyItemTooltipMixin` (tooltips that reach `GuiGraphicsExtractor`)
- `LegacySlotTooltipMixin` (container-slot tooltips)
- `LegacyHighlightEventListener` (via Wynntils SlotRenderEvent.Pre)
- `LegacyTooltipEventListener` (via Wynntils ItemTooltipRenderEvent)

## Injection priorities

**Which way `priority` runs, stated once.** Mixin applies mixins in ascending `priority` order, so a *numerically lower* value is applied *first*. For an `@Inject` at `HEAD`, each callback goes in before the method's original first instruction (Mixin 0.8.7's `MethodHead.find` records it before any mixin is applied), so the first-applied callback runs first — the **numerically lower priority runs FIRST at HEAD**, and its `ci.cancel()` skips every inject above it. Confirmed in game on 2026-10-23: fabric-command-api-v2's and vetsmod's `GuildChatCommandMixin` `HEAD` injects on `sendCommand`, both at 1000, with Fabric's config registered first, answered a typed `/wv check Foo Bar` with Fabric's "Incorrect argument for command", so the first-applied ran first. The S4 nametag failure this paragraph used to cite (`NametagMixin` at 900 against Wynntils' `AvatarRendererMixin` at 1000) does not show the order: Wynntils cancels the vanilla nametag draw and draws its own, so an override made in the vanilla path is lost whichever inject runs first. Default is 1000; the numbers below are read on that scale.

| Mixin | Priority |
|-------|----------|
| `QueueTitleMixin` | 500 — applied before the default-priority mixins, so at `HEAD` it runs *before* their injects and a default-priority cancel cannot skip it. Running first costs nothing: the inject is non-cancellable. Only a third-party `HEAD` cancel below 500 could still skip it |
| `BossHealthOverlayMixin` | 500 (not load-bearing — it is a `@Redirect`, so there is no HEAD cancellation order to win; matching `QueueTitleMixin`'s). Not headroom: two redirects on one instruction collide at apply time rather than one losing gracefully, so being early buys nothing (exact failure mode unverified — no second redirect exists to observe) |
| `NametagMixin` | 900 — load-bearing: it puts vetsmod's wrap inside wynnmod's |
| `LegacyItemTooltipMixin` | 900 — load-bearing for its item-stack wrap, which it puts inside Wynntils' wrap of the same `createTooltipComponents` call (default 1000), so it sees the lines after Wynntils' event chain |
| `LegacySlotTooltipMixin` | 1100 — applied after Wynntils' `SlotWidgetMixin` at the same call, so at that call it runs after Wynntils has set its tooltip, and not at all when Wynntils cancels the draw |
| All other mixins | Default 1000 (priority is not load-bearing there — S4 nametag work moved off priority-based HEAD ordering to TAIL-of-earlier-method to avoid Wynntils' cancel) |

✅ **Settled: `QueueTitleMixin` at 500 runs first.** This file used to state the `HEAD` order backwards and so read 500 as running *last*, which was filed as `queue-title-mixin-priority-inverts-its-own-goal`. The 2026-10-23 in-game check above showed the opposite, so that bug was closed as not a bug and 500 stands.

⚠️ **The two priority systems in this repo run in opposite senses, and nothing else says so.** Mixin: ascending application order, so a numerically *lower* number is applied first and runs first at `HEAD`. NeoForge `EventPriority`: `HIGHEST` runs *first*, `LOWEST` last. A sentence that is true of one is false of the other, and the two appear in adjacent paragraphs here — which may be how this file came to state the Mixin direction backwards before the check above. Check which system a claim is about before trusting its direction.

For event-based integrations, vetsmod uses `@SubscribeEvent(priority=EventPriority.LOWEST)` on `LegacyHighlightEventListener` so it runs AFTER Wynntils' `ItemHighlightFeature` (registered at HIGH). Drawing at LOWEST effectively overwrites Wynntils' rarity highlight. `RetroSlotListener` subscribes to the same `SlotRenderEvent.Pre` at `HIGHEST` with `receiveCanceled = true`, so its panel fill goes under both highlights and is painted even on a slot another `HIGHEST` listener cancels.

## Adding new mixins

Mixins are declared in [vetsmod.client.mixins.json](../src/client/resources/vetsmod.client.mixins.json) (client-side), or in [vetsmod.laurels.mixins.json](../src/client/resources/vetsmod.laurels.mixins.json) for a mixin into another mod whose failure must not stop the game. Use subpackage dotted path (e.g. `chat.ChatLogMixin`) or just the class name for top-level mixins.

Common gotchas:
- `cancellable=true` is required if the mixin may cancel the vanilla call
- `INTERNAL_CHAT_DISPATCH` ThreadLocal must be honoured in any new chat-path mixin to avoid feedback loops
- Minecraft is unobfuscated from 26.1, so the names in the 26.4 sources are the names at runtime: there are no mappings to check (`./gradlew genSources` writes the decompiled sources jars under `.gradle/loom-cache/minecraftMaven/net/minecraft/`). Many 1.21.11 `render*` methods are `extract*` in 26.4, and `GuiGraphics` is `GuiGraphicsExtractor`
- For hot paths keep logic tight — `Hud.extractSlot` runs per hotbar slot every frame, and `ChatLogMixin`'s hook once per chat message
- **A mixin into another mod's class goes in a non-required config with `require = 0`.** `vetsmod.client.mixins.json` is `required: true` with `defaultRequire: 1`, so a Wynntils refactor of a target there crashes the game at load, and users update Wynntils on their own. `vetsmod.laurels.mixins.json` is `required: false` with `defaultRequire: 0` instead: a handler that does not match is a WARN and the class loads untransformed, which also drops any other mod's mixins into that class. Its price is that mistakes become log lines, so check `latest.log` for `LaurelBarMixin` and "orphaned mixins" on the production jar (see [vetsmod_laurels.md](vetsmod_laurels.md)).
- **Mixin disallows non-private statics on a mixin class** — both methods and fields. `vetsmod$resetLoggedNametags` crashed mod load with `InvalidMixinException` ("contains non-private static method"); `MixinPreProcessorStandard.validateField` throws the same exception class for a non-private, non-`@Shadow`, non-synthetic static *field*. If you need a public static helper, put it in a sibling helper class. This is plain SpongePowered Mixin, not MixinSquared — vetsmod's only mixin-helper dependency is MixinExtras (`@WrapOperation` in `NametagMixin`, `LaurelBarMixin`, `PanoramaRendererMixin` and `LegacyItemTooltipMixin`, `@ModifyReturnValue` in `RetroHoveredSlotMixin`, `@ModifyExpressionValue` in `RetroEffectsInInventoryMixin`, `RetroItemModelResolverMixin` and `RetroSlotWidgetMixin`); MixinSquared appears only in archived runtime mod-list dumps, shipped by some other installed mod.
- **Prefer render-side / read-side filtering to packet-side / write-side mutation.** Five working precedents in this file: `BossHealthOverlayMixin` (`@Redirect` on `events.values()`), `RetroEffectsInInventoryMixin` (`@ModifyExpressionValue` on `getActiveEffects()`), `RetroHoveredSlotMixin` (`@ModifyReturnValue` on `getHoveredSlot`), `EntityOutlineColorMixin` and `NametagMixin` (both TAIL on `extractRenderState`). A sixth, `EntityGlowingMixin` (HEAD-cancellable on `isCurrentlyGlowing`), is read-side in shape, but whether it is still load-bearing is unconfirmed — see its entry above. Cancelling has burned us twice, in two directions — cancelling vanilla's `BossHealthOverlay#update` crashed the client, and *being* cancelled by Wynntils short-circuited the nametag override. Keep vanilla bookkeeping intact; intercept what comes out, not what goes in.
- **Don't trust `state.<field>` to mean what you think** — vanilla often wraps or coerces right before assignment. `state.outlineColor = ARGB.opaque(getTeamColor())` turns a `0` from the getter into opaque black, not transparent (see `EntityOutlineColorMixin` above). Check the assignment site, not just the source value.
