---
name: vetsmod Retro Textures
description: /wv retro — Wynncraft in 2013 Minecraft art, through a resource pack generated at each reload from the rules in retro.yml, and what retro draws over the screens and the HUD. Invariants, mechanisms, recipes, trade-offs and the test plan.
type: project
---
# vetsmod Retro Textures

`/wv retro on` draws Wynncraft in 2013 Minecraft art: blocks, items, mobs, worn armour, containers, tooltips, the HUD and the main menu. Each texture takes the oldest art that fits today's game: Minecraft 1.7.10's (late 2013), else 1.8.9's or 1.9.4's, else Vanilla Tweaks' old textures, else Programmer Art's (1.13's). A block Wynncraft adds with no vanilla equivalent takes 2013 art tinted to match, and each weapon class, armour piece, tool, meal, material and so on shows as one vanilla item.

Each client builds the pack in memory from rules in one YAML file, its own game files, the old clients' textures (fetched from Mojang once) and the art the jar bundles (§1). While the pack is drawn, code draws over the screens what no pack can say: plain container titles, glass slots, a gear box's type, vanilla's HUD from Wynncraft's values (§7). While retro is on, five Wynntils settings are switched and later put back. A player can turn any part of this off, or keep only one: `/wv retro only weapons` (§13).

**Division of labour.** `retro.yml` owns the rows and the reason for each, and each class's Javadoc what that class does. This document owns the mechanisms that cross classes, the invariants, the package map, a recipe for each known pattern (§11) and the burdens that outlast a change (§12). [vetsmod_commands.md](vetsmod_commands.md) owns the commands' answers, [vetsmod_mixins.md](vetsmod_mixins.md) the hooks.

## Where things are

| Package | Holds |
|---|---|
| [`retro/`](../src/client/java/org/wynnvets/retro/) | State and wiring: `RetroModeManager` (setting, live flag, session latch, parsed rules, latest report), `RetroCommands`, `RetroReport`, `LivePack` (what the live pack holds), `WynntilsConfigOverrides` over the `WynntilsSettings` seam |
| [`retro/manifest/`](../src/client/java/org/wynnvets/retro/manifest/) | The rule file parsed into immutable rows: `RetroManifest` and one record per family of sections, `RetroPart`, `ItemTables` and `Recipe`, `ManifestYaml` (the shared readers) |
| [`retro/rules/`](../src/client/java/org/wynnvets/retro/rules/) | Pure decisions over the sections: `TextureRules`, `ModelRules`, `OldClientRules`, `RuleUsage`, `PartFilter`, and `RetroAssetIds`, the one place that spells a generated id |
| [`retro/pack/`](../src/client/java/org/wynnvets/retro/pack/) | The pack as Minecraft sees it: `RetroPackInjector`, `RetroPackResources`, `PackFiles` (id to file converters); and the old clients' textures: `OldClients` (pins and folders), `OldClientFetch`, `ZipDirectory` over `HttpRanges` |
| [`retro/pack/generate/`](../src/client/java/org/wynnvets/retro/pack/generate/) | The files: `RetroPackGenerator` runs its `STEPS`, each a `GenerationStep`; `RetroSources` holds the packs art is copied from, `BundledArt` the jar's; `DrawnArt` is what `TextureStep` asks with a part off |
| [`retro/render/`](../src/client/java/org/wynnvets/retro/render/) | The drawing over the screens (§7) |
| [`rendering/panorama/`](../src/client/java/org/wynnvets/rendering/panorama/) | The downloaded panoramas: `HostedPanorama` (the pins) and `PanoramaDownloads`, which retro uses for Old Detlas; [vetsmod_extras.md](vetsmod_extras.md) owns Vetlas |
| [`rendering/image/`](../src/client/java/org/wynnvets/rendering/image/), [`rendering/colors/`](../src/client/java/org/wynnvets/rendering/colors/) | Pixel work on plain ARGB arrays and colour operations; see [vetsmod_rendering.md](vetsmod_rendering.md) |
| [`debug/retro/`](../src/client/java/org/wynnvets/debug/retro/), [`debug/dump/`](../src/client/java/org/wynnvets/debug/dump/) | `RetroDebugCommands`, `RetroAudit`, `AuditModels`, `TextureDivergence`; `LiveItemModels` for the item dump (§9). Nothing under `retro/` imports `debug.*` |
| Hooks | [`mixin/client/retro/`](../src/client/java/org/wynnvets/mixin/client/retro/) and the accessor `HudAccessor`; the Wynntils listeners `RetroContainerTitleListener`, `RetroSlotListener`, `RetroSlotIconListener`, `RetroActionBarListener` |
| Rule file | [`retro.yml`](../src/client/resources/retro.yml) |
| Credits | [`credits.txt`](../src/client/resources/retro/credits.txt), `retro/credits.txt` in the jar: who owns all the third-party art vetsmod ships or draws, and on what terms. Mostly retro's, but the Wynntils wreaths in `laurels.png` are credited there too |
| vetsmod's own assets | `src/main/resources/assets/vetsmod/`: `models/item/retro/` (the stubs' parents and models), `models/block/retro/` (the wall candle), `textures/{item,block}/retro/blank.png` |

Accepted package cycles, every pair of retro's packages that import each other:

- `retro.manifest` imports `retro.rules.RetroAssetIds` (a pure id class) while `rules` imports `manifest`.
- `retro.pack` and `retro.pack.generate`: the injector builds the generator, the steps use `PackFiles`.
- `retro` and `retro.pack`: `RetroModeManager` and `RetroCommands` use `RetroPackInjector` (and `RetroModeManager` `OldClientFetch`), and the injector and `RetroPackResources` report to `RetroModeManager`. `pack.generate` also imports `retro` (`RetroPackGenerator` records its `RetroReport`), which closes `retro`, `pack`, `pack.generate`.
- `retro` and `listeners`: `RetroModeManager` asks `ServerConnectionListener`, and `WynntilsEventListener` latches `RetroModeManager`.
- `retro.render` and `listeners`: `RetroHud` asks `ServerConnectionListener`, and the `Retro*Listener` classes call `retro.render`.

## 1. Invariants

A change to retro keeps these.

1. **Nothing throws into a reload.** Every entry point of the pack and of the drawing code catches and answers as if retro were absent (§2).
2. **Generation is lazy and runs on the reload's workers**, never the render thread; the injector does no work (§2).
3. **Folder gate.** A request outside `textures/`, `models/`, `items/` and `equipment/` generates nothing (§2).
4. **The jar ships only vetsmod originals (models, blank textures) and the Vanilla Tweaks art, credited.** Never bundle Mojang's or Wynncraft's files: every other generated byte is computed from the player's own game files, from the old clients' textures the player's game fetched from Mojang, or from vetsmod's own panorama, downloaded from i.wynnvets.org (§3). The Vanilla Tweaks art's terms require `credits.txt` to carry `Vanilla Tweaks: https://vanillatweaks.net/`, the same text on every main publishing platform, and the project to stay free; `ShippedVanillaTweaksTest` pins the wording in `credits.txt` and the README.
5. **Rules key on texture ids and model paths**, never on custom model data, which churns.
6. **One atlas per item model.** A stub's art and its parent come from one atlas, and a stub is written only when everything it names resolves (§5).
7. **Everything drawn over Wynncraft's art gates on `RetroModeManager.isPartLive(<its part>)`**, and what a mixin does on every server on `isPartLiveOnWynncraft(<its part>)`; the `retro/render` classes draw through a `RetroGuard` (§7, §13).
8. **A failure latches for the session** (Latch, below).
9. **Ids belong in `RetroAssetIds`.** A generated id is spelled once there, and the parser, rules, generator and drawing code share it.
10. **No static initialiser touches Wynntils or needs a running Minecraft**, so pure logic stays unit-testable (§10). The seams are `PackFacts`, `WynntilsSettings` and the `Pixels` image type.
11. **A row key a section does not have fails the parse**, and so does a repeated section or key. A section name nobody knows is ignored with a debug line and the real-file tests reject it, so a typo fails the build.

### Placement and lifecycle

`RetroPackInjector.inject` puts `RetroPackResources` (id `vetsmod/retro`) directly above the highest Wynncraft pack: one whose id starts with `server/` (the first session after a pack update) or `wynntils_preloaded/` (every other), and that holds a file only Wynncraft's has (`minecraft:font/banner/box.json`). Any pack can hold that file, so off Wynncraft a reload that holds a `server/` pack gets no retro pack at all. Nor does one when retro is off or latched, when it has no Wynncraft pack, or when it is Minecraft's recovery reload after a failed one.

Mod resources sit below Wynncraft's, so only `vetsmod:` assets in the jar can help the generated files; that is why the stub parents and blanks live there.

**Live flag.** `RetroModeManager.isPackLive()` is true only once a reload with a non-empty retro pack has finished, and every reload clears it as it starts. The pack stays live in singleplayer, with Wynntils' preloaded copy of Wynncraft's pack still loaded, so `isLiveOnWynncraft()` adds that the game is on Wynncraft. Code reached through a Wynntils event, which fires only on Wynncraft, asks the first; a mixin, which runs on every server, asks the second.

**Latch.** Minecraft answers a failed reload by deselecting every resource pack and saving `options.txt`, so a retro failure must not happen twice. A failed generation, a failed reload with a non-empty retro pack in it, or retro's Wynntils listeners failing to register (which would leave the pack and HUD but not hide Wynncraft's bars or draw the glass) calls `RetroModeManager.latch`: one warning, one red chat line, no retro pack in any later reload until the game restarts, and the Wynntils settings retro changed go back. The setting is left alone, so the next launch tries again.

## 2. Threads and the no-throw rule

`createReload` runs on the render thread and starts every reload listener there, so the injector inserts an empty pack with fixed namespaces and folders, and `RetroPackResources` generates on the first request a worker makes inside them. Its Javadoc has the locking. What a change must keep:

- **Folder gate.** Vanilla's `FontManager.prepare` lists `font/` on the render thread before the loading screen exists, and the resource manager asks every pack, so without the gate the whole generation would run there. A new generated folder joins `RetroPackResources.FOLDERS` only after checking that nothing reads it on the render thread before the reload's preparations finish.
- **Static files.** `lang/` is read on the render thread, so `RetroPackGenerator.staticFiles` answers it from the rule file alone and never waits for a generation.
- **No throw.** `RetroPackResources` catches everything around the generator, which catches nothing of its own: what a step throws outside `PackOutput.attempt` empties the pack and latches. A step therefore wraps each row in `attempt`, so a file it cannot read, or a rule it cannot apply, is skipped and listed in the report.
- **Downloads** run on Minecraft's download threads, never in a reload. A generation only opens the folders a finished download renamed into place (`util/AtomicFolders`).

## 3. The rule file

The file follows `definitions.yml`'s conventions: whole-id Java regexes, quoted entries, SnakeYAML safe load. Its header gives the conventions and each section's comment its row shape. This table says which class acts on each section.

| Section | Decides | Acts in |
|---|---|---|
| `parts` | which part of retro owns an id, so the player can turn it off (§13) | `PartFilter`, then every step and drawing class it gates |
| `sources`, `keep_wynncraft`, `tints`, `aliases`, `same_name`, `layer_groups` | which texture is written and from what (§4) | `TextureRules`, `TextureStep` |
| `old_clients`, `old_client_clears` | what each old client holds, at today's ids | `OldClientRules`, `OldClientFetch` |
| `image_edits` | rectangles painted over a copy or tint (§6) | `TextureStep`, `PixelDrawing` |
| `item_models`, `ingredients` | the stub that replaces an item model (§5) | `ModelRules`, `ModelStubStep` |
| `recipes`, `materials`, `content_book_activities`, `potions` | many `item_models`, `potions` and `source_copies` rows from a few lines (§5) | `ItemTables`; `ModelStubStep` and `SourceCopyStep` write them |
| `equipment` | worn armour (§5) | `EquipmentStep` |
| `block_models` | generated block models (§5) | `BlockModelStep` |
| `wynncraft_copies`, `source_copies`, `wynntils_textures`, `blank_textures`, `lang` | extra files (§6) | `WynncraftCopyStep`, `SourceCopyStep`, `WynntilsTextureStep`, `BlankTextureStep`; `lang` through `RetroPackGenerator.staticFiles` |
| `outlined_icons`, `accessory_tiers` | generated items (§5) | `OutlinedIconStep`, `AccessoryTierStep` |
| `gear_box_icons` | the item drawn over a gear box or tome (§7); also has the pack copy vanilla's item definition of each item | `RetroSlotIcons`, `ItemDefinitionStep` |
| `stack_models`, `container_titles`, `glyph_titles`, `slot_values`, `slot_fills`, `hidden_inventory_effects` | what is drawn over the screens (§7); no files | the `retro/render` classes |
| `wynntils_config` | the Wynntils settings switched while retro is on (§7) | `WynntilsConfigOverrides` |

**Sources.** The first pack in a texture's `sources` row that has it supplies it, and a missing source (a download not here yet) simply has no textures, so the next one does. A copied PNG carries the `.mcmeta` beside its source, because Minecraft takes a texture's `.mcmeta` only from the pack that provides the PNG or a higher one; this keeps nine-slice sprites and animated strips right. A `same_name` copy from vanilla of a texture Wynncraft does not ship is left out (`UNCHANGED`): it would change nothing, or override a pack the player chose.

**Old clients.** Much 2013 art is still in the game (in Programmer Art, or unchanged in vanilla), but some only Mojang's old jars hold: wool, cauldrons, grasses, fish, the 1.8 doors, banners, shields, water, villagers. A row maps today's ids to a file of the oldest client whose art has today's size and layout and differs from what the other sources give.

`OldClientFetch` starts at start-up while retro is on, and on `/wv retro on`, for each client whose folder is missing. It range-reads the pinned jar's directory and the entries the rows name from Mojang's server into `vetsmod/retro/<minecraft version>/<client version>/<hash>` (about 1.1 MB of directories and 170 small files, once); the hash covers the rows, so changed rows fetch again. The generator reads each current folder as a pack. When a fetch wrote anything, one reload follows (`RetroModeManager.reloadAfterFetch`), and `/wv retro on` leaves its own reload to a fetch it starts. A client that fails is not fetched again until the next start-up, its textures come from the next source, and nothing latches.

**Old Detlas, the main menu's panorama** (`HostedPanorama.OLD_DETLAS`). Six screenshots taken in game with retro on, about 5.2 MB, downloaded from i.wynnvets.org only while retro is on. `RetroModeManager.startDownloads` starts the download alongside the old clients' fetch, and nothing waits for it: it has no reload and no chat line of its own, and the retro pack takes it in at its next generation. `RetroPackInjector.downloaded` opens the folder as the `vetsmod` source, only after `PanoramaDownloads` has checked every face against its pinned size and SHA-256 again: if the six are not squares of one size, Minecraft fails the whole reload. The panorama's `sources` row names `vetsmod` alone, so until the download is here the main menu shows Wynncraft's Detlas, not vanilla's. A download that fails is not tried again until the next start-up.

## 4. Texture precedence

The first of `keep_wynncraft`, `tints`, `aliases` and `same_name` that applies decides a texture, whether or not Wynncraft ships it; otherwise Wynncraft's stays, deliberate blanks among them. `layer_groups` then undoes a group that cannot be drawn whole from one source. `TextureRules`' Javadoc has the exact order and what a missing source means at each step.

**Tints.** A tint is a source's texture with each channel multiplied by a factor, then its contrast changed around the result's mean, written with the `.mcmeta` beside its source, so an animated source stays animated. `retro.yml` gives the row's shape and `TintFactor` each kind's factor. "Wynncraft's" colour in them is what the reload shows without retro: Wynncraft's texture, or vanilla's where it ships none. Means count the visible pixels only.

- One factor per channel cannot tint a two-tone texture apart.
- Use `like` where two textures share art (a furnace's front and side): a pixel they share comes out the same in both, which a `match` or a contrast of the row's own cannot do, since those are measured on the front's own mean.
- A tint whose images are missing or fully transparent, or whose divisor has a channel of 0, is skipped and reported.

**Aliases** send many textures to one. Wynncraft's pistons are crates, drawn through vanilla's `piston` blockstate and its own `sticky_piston` blockstate; the rows name every texture those models use, so no model is edited.

## 5. Item models, ingredients, worn armour, generated items

Wynncraft's `items/*.json` never merge and are never copied; the generator overrides the **models they point at** with small stubs. `ModelRules.modelStub` picks the rule: an ingredient's model by its stem's `ingredients` row if it has one (`keep` leaves Wynncraft's), and any other by the first `potions` row that matches, failing that the first `item_models` row. Table rows (`ItemTables`) come before `item_models`' own.

- **One atlas per model.** An item model that mixes atlases fails to bake ("Multiple atlases used in model"), and one failure sends Wynncraft's whole `items/potion.json` to the missing model. So a stub's art and its parent's blank share an atlas (`item/` or `block/`), and a row whose texture is in neither is refused.
- **Tint-proof parents.** Weapon and tool stacks carry a non-white potion colour on tint index 0, and armour stacks their dye, so a texture stub parents `vetsmod:item/retro/tint_proof_<kind>_<atlas>`: `layer0` a transparent blank, `layer1` the art, which no tint reaches.
- **Model stubs.** A row with a `model` writes `{"parent": "<model>"}` and nothing else, so the stack's colour tints that model as it tints the vanilla item. It is for a Wynncraft model whose one tint is the one vanilla's model takes, or for one of vetsmod's own under `vetsmod:item/retro/`.
- **Potions.** Wynncraft's `item/wynn/potion/<family>_<empty|half|full>` and Avomod's own models all become the full vanilla potion, because Wynncraft draws all three fills full of liquid. The liquid is a `source_copies` copy in the family's colour, on `vetsmod:item/retro/tinted_potion`, whose blank first layer takes the stack's colour.
- **Ingredients** carry a white tint, so their stubs only name a parent. Almost every stem already parents a vanilla model whose textures `same_name` replaces, so `ingredients` is only for the others.
- **Tables** (`recipes`, `materials`, `content_book_activities`). A `Recipe` is a way one piece of art takes a colour: multiply, scale from a `scale_from` colour (can lighten), or `hue_of` (only the pixels of one hue, for art with grey to keep). Multiply and scale leave near-grey dark pixels, the outline, undyed. `scale_from` is read against the art's first source. The tracked state's `scale_from` (`#808080`) is a brightness factor, absent from the art on purpose.
- **Gear box chest.** Every unidentified gear box is `vetsmod:item/retro/chest`: vanilla's `ChestModel` as three block-model elements (`template_retro_chest`, each face's `uv` solved against Minecraft's `FaceInfo` vertex order), drawing a copy of `entity/chest/normal` in the blocks atlas. The type is drawn over it in the GUI (§7).
- **Worn armour** (`equipment`). Armour on a stand or another mob is drawn from its `equippable` asset. Wynncraft's assets make every layer dyeable and give its own materials textures of their own names, so a texture rule alone cannot draw them as vanilla's. For each mapped asset the generator writes vanilla's `equipment/<target>.json` byte for byte under Wynncraft's id, and `same_name`'s `entity/` row gives the textures their 2013 art. A player's own armour uses `minecraft:hidden`, a blank, which a row keeps.
- **Armour icons.** Every Wynncraft armour stack is a leather item whose dye tints the leaf model. Gold, chainmail, iron, diamond and netherite show the vanilla piece on the tint-proof parent; leather and `pale_leather` are model stubs, so the piece takes the dye and its overlay stays undyed.
- **Accessory tiers.** Rings, bracelets and necklaces show their level as armour does. `AccessoryTierStep` redraws each type's one texture in each tier's colour ramp, as a generated item, plus an outline for an empty accessory slot, which `item_models` points Wynncraft's placeholder at. `RetroAccessories` picks the tier per stack from what Wynntils knows of it; a stack Wynntils has not annotated stays Wynncraft's. The step runs before the stubs, because ingredient rows parent these models.
- **Outlined icons.** `OutlinedIconStep` redraws a type's flat art with a dark outline, as a generated item. `gear_box_icons` supplies the type with no flat art (the Allegiance tome's shield). A generated item is drawn only when the live report names it, so art that has gone draws no missing model.
- **Stack models** (`stack_models`). Stacks a model stub cannot reach: a vanilla splash potion Wynncraft leaves alone, an item sharing its model with others. `RetroStackModels` answers per stack, and the stack keeps its component.
- **Avomod's other consumables.** Avomod sets `avomod2:<texture>` as the `item_model` of the crafted scrolls, food and potions it recognises (stacks whose model was `potion` or `diamond_axe`, and splash potions). The `potions` rows stub its potion models. Any other Avomod model that got no stub although its part was on gives way to the stack's plain item, so Wynncraft's own definition picks the model, which retro draws. `ModelStubStep` records those models and `LivePack.isUnstubbedAvomodModel` answers from the live report, so a change of parts takes effect with its reload, not before.
- **Models that parent a stubbed model** inherit the stub. The report lists them (§9).

## 6. The UI

- **Containers.** `same_name` copies vanilla's `gui/container/*` over the ones Wynncraft repaints. The titles, glass and hover rules that make those screens read as vanilla's are drawn over them (§7).
- **Inventory edits** (`image_edits`). Rectangles painted a sampled colour over a copied texture: the inventory's crafting grid and offhand slot. Each fill has a palette guard: the rectangle may hold only the listed opaque colours, or it is left alone and the report says the layout changed. `LivePack.imageEdits` answers the rectangles painted, so the hover rule makes inert only the slots a fill really covered.
- **Tooltips.** Every Wynncraft tooltip style is aliased to vanilla's `tooltip/background` and `frame`.
- **Copies of Wynncraft's textures** (`wynncraft_copies`). A texture as the reload shows it without retro, copied to a `vetsmod` id before a rule replaces it. They are the backgrounds of containers that keep Wynncraft's label (§7), Wynntils' tag for Wynncraft's tier layer, and the **LEGACY border**: the copied `unique` sprites are the tooltip style `vetsmod:legacy`, which `LegacyItemHandler.legacyBorder()` answers while `LivePack.isLegacyTooltipStyle()`, so legacy items keep the gold border whether retro is on or off ([project_legacy_items.md](project_legacy_items.md) §8).
- **Copies of the sources' textures** (`source_copies`), for art a stub needs at an id of its own, because a rule keeps the original or it lives in a folder no item atlas takes, and for the overhealth hearts `RetroHud` draws by id. A copy no source has is reported and skipped, and so is a stub that needs it; a heart with no copy would draw as the missing sprite, which is why `ShippedAssetsTest` pins each one's source in the jar.
- **Wynntils' textures** (`wynntils_textures`). Wynntils loads these as plain textures, so each is drawn again at the live texture's size: fully transparent, or a vanilla panel nine-sliced from a region.
- **Blank textures** (`blank_textures`). Wynncraft's art written fully transparent, where vanilla's goes and no row of its own takes it out. No row ships today.
- **Language** (`lang`). Vanilla's `container.inventory`, `menu.returnToGame` and `menu.game` in the five English locales Wynncraft overrides. Where a container keeps Wynncraft's label, "Inventory" is blanked again (§7).
- **Empty armour slots.** Wynncraft fills an empty armour slot with a placeholder item drawn as its orange silhouette, and blanks the slot's own silhouette sprite. An alias draws the placeholder as vanilla's grey silhouette and `same_name` restores the sprites.
- **The HUD's sprites.** Wynncraft blanks vanilla's hearts, food, armour, air and experience bar and repaints the hotbar under its ornate frame; `same_name` restores what retro's HUD draws.
- **The main menu's panorama** (§3). With `screens` on, one `same_name` pattern replaces all six faces, which Minecraft's `CubemapTextureProvider` reads at every reload. Vanilla draws the panorama behind every screen while no world is open, on `GenericMessageScreen`, and while a world loads (not through a portal); Realms' empty world slots also draw faces 0, 2 and 3. While retro is on, whatever its parts or state, `/wv extras panorama`'s Vetlas gives way to the packs' panorama ([vetsmod_extras.md](vetsmod_extras.md)).
- **Kept on purpose.** Wynncraft's other GUI sprites stay: the other slot silhouettes, boss bars, and the HUD blanks retro draws nothing new with.

## 7. Drawing over the screens

A pack can change what a texture looks like, not what a screen does with it: Wynncraft's containers draw their ornate art through their title glyphs, and some of their slots are buttons. Everything below runs only while the retro pack is live and its part of retro is on (§13). Each class's Javadoc has its details; these rules hold for all of them:

- Wynntils posts the slot render events in screen coordinates, so a slot draw uses the event's `itemX()`/`itemY()`, never `slot.x`/`slot.y`.
- Each `retro/render` class draws through a `RetroGuard`. After a failure the screen draws as if retro were off, but for the HUD, whose replaced elements then draw nothing. A stopping guard holds until the game restarts; `/wv retro off` then `on` does not clear it. It is not the reload's latch, which stops retro as a whole. When something of Wynntils' is missing, both also tell the player to update vetsmod, through `Subsystem.RETRO`: the latch switches it off, a guard only reports.

What is drawn:

- **Titles** (`container_titles`, `glyph_titles`; `RetroContainerTitles`). Dropping Wynncraft's glyph label drops the ornate background it drew, which leaves the vanilla chest. A screen is decided once: by the row of its Wynntils container class, else by the readable part of its title, else by a `glyph_titles` row, else it keeps Wynncraft's label. Only the drawn label changes; `screen.getTitle()`, which Wynntils and the rest of the mod match against, is untouched. Each fallback decision is logged at debug once per title (`Retro title: ...`), so a screen whose art matters can be given a `keep` row. "Inventory" is blanked where the screen keeps Wynncraft's label, and on a Wynntils full-screen view, whose lower part holds Wynncraft's buttons.
- **Backgrounds** (`RetroContainerBackgroundMixin`). A screen that keeps Wynncraft's label is drawn on the pack's copy of Wynncraft's texture (`LivePack.wynncraftCopy`), so its glyph art sits on the texture it was made for. Wynntils' full-screen views have glyph-only titles, so they keep Wynncraft's label and background unless a row draws one.
- **Slot fills** (`slot_fills`; `RetroSlots`). On the inventory and on a screen whose label retro drew, a picked slot shows vanilla's glass pane, clear or stained, under its item; its frame stays in sight, since the item cannot be moved. Wynncraft redefines none of those panes. With nothing in it, or Wynncraft's filler (a hidden tooltip, or a name with no letter or digit), it answers neither the mouse nor the keyboard, unless its row is `open`. So a slot the player sets but that always holds a named item, such as the Trade Market's price, can be glass. An accessory slot always answers, and shows a white edge instead of glass. `RetroSlotListener` draws at `HIGHEST`, so the item, Wynntils' highlights and vetsmod's legacy highlight lie over the glass.
- **Hover and keyboard focus** (`RetroSlots.hovered`, only on Wynncraft). An inert slot is one of those empty glass slots, or an inventory slot that lies wholly inside a rectangle the live pack's `image_edits` painted: no highlight, no tooltip, a click lands on the glass, and keys take nothing from it, though keyboard navigation can still move onto it.
- **The legacy highlight.** While the pack is live, `LegacyHighlightPainter` (outside `retro/render`, so guarded by `Subsystem` and not a `RetroGuard`) draws legacy slots as an outlined circle in the configured foreground colour, with no gradient; the saved settings are untouched.
- **Slot values** (`slot_values`; `RetroSlotValues`). Wynncraft prints some values in a container's title over a button it draws as nothing, and retro's title drops them. The value is read from the button's lore, by exact item name, and drawn centred in its slot.
- **Gear box and tome icons** (`gear_box_icons`, `outlined_icons`; `RetroSlotIcons`). Every gear box is one chest (§5), so its type is drawn over it where Wynntils' own `UnidentifiedItemIconFeature` draws its icon: the generated outlined item if `outlined_icons` has the type, else the vanilla item from `gear_box_icons`, through the pack's copy of vanilla's item definition. A mastery tome is the glinting enchanted book with its type over it, and the Ability Tree button the glinting book alone.
- **The attack-speed effect** (`hidden_inventory_effects`; `RetroInventoryEffects`). Wynncraft shows a weapon's attack speed as an endless haste or mining fatigue. A listed effect is left out of the inventory's list only while it lasts forever, so a haste that runs out still shows.
- **The HUD** (`RetroHud`, whose Javadoc has each element). Wynncraft never moves vanilla's health or food with its own, so vanilla's elements are replaced with ones drawn from Wynntils' values and the action bar. `RetroHud.register()` runs from `onInitializeClient`, since Fabric takes HUD elements before the client has started.
  - **Taken out of the action bar** (`RetroActionBar.hideWynncraftsBars`): the health and mana bars, the hotbar's frame, the experience bars, and the level badge with its animations and the ultimate's charge. The spell inputs and the ultimate's "F" prompt stay.
  - **Moved:** the health and mana numbers go outside the hotbar on each side, by the experience bar. Over the new rows they would hide them, and beside the hearts they would meet Wynntils' powder and class bars. They are Wynncraft's own glyphs, so they look as they did, whatever Wynntils can parse.
  - **Where Wynntils' action bar falls short** ([project_wynntils.md](project_wynntils.md) lists the gaps). A level or a number its matchers miss is found by the HUD's font (`RetroLevelSegmentMatcher`, `RetroNumberSegmentMatcher`); these are registered with Wynntils' matchers whether or not retro is on, and guarded, since Wynntils' handler has no catch round them. Where one bar holds several meter segments, `RetroActionBar.hideAll` takes them all out through the event's private `segments` map, falling back to the first. `RetroActionBar.charge` reads the ultimate's charge from its segment's private field; if the field goes, only the bubbles go.
  - **Readings** (`RetroHudReadings`). What retro draws from the bar itself (Wynntils keeps neither breath nor the ultimate's charge) is read from every `ActionBarUpdatedEvent` whatever the mode, because that event does not repeat for an unchanged bar, and is not drawn once no bar has arrived for 3 seconds, as long as vanilla keeps one up.
- **Wynntils settings** (`wynntils_config`; `WynntilsConfigOverrides`). They follow the setting, not the live flag. On `/wv retro on`, at start-up while on, and when the parts change, each setting whose part is on is switched, after the player's value is saved in `retroWynntilsSnapshot`. On `/wv retro off`, when the game closes, on the latch, and at start-up with a snapshot left over, each setting that still has retro's value goes back; one the player changed since stays theirs. Turning vetsmod off (`VetsmodSwitch`) counts as `/wv retro off` and on again as `/wv retro on`, through `RetroModeManager.sync()`, but leaves `retroTextures` as it was. A setting this Wynntils lacks, or a value it cannot read, is skipped with a warning.

## 8. Accepted trade-offs

- **Player packs.** In preloaded sessions the retro pack sits directly above Wynncraft's, so a pack the player put above Wynncraft's still wins, but one below it loses to retro's copies. In the first session after a Wynncraft update, Wynncraft's pack is a server pack at the top, so retro sits above every player pack too.
- **Some 2013 art does not fit today's layout**, and no old client's does: chests (laid out anew in 1.15), beds, horses, cows, pigs, Steve, bats, magma cubes, ghasts, zombie villagers and arrows. These take the next source: Programmer Art's 1.13 art (beds, cows, pigs, Steve, magma cubes, ghasts), and otherwise today's. The gear boxes' chest is today's vanilla chest for the same reason.
- **Boats are Vanilla Tweaks' oarless ones**, the one exception to the oldest-first order: 1.7.10's boat has another layout, and 1.9.4's has oars. The oak boat's icon is 1.7.10's.
- **Offline, or before the first fetch**, the old clients' textures come from the next source: Vanilla Tweaks' wool, Programmer Art's doors and water overlay, today's water, fish and villagers (whole). The `cod` and `cooked_cod` recipes are measured on 1.7.10's cod, so until the fetch the fishing meats they draw come out in the wrong hue.
- **Models that parent a stubbed model** inherit the stub: climbing gloves draw as shears, a hobby horse as an iron shovel, chainshots as a bow, `archaic_writing` as paper. Keeping their art would need an edited copy of Wynncraft's model, which retro never writes.
- **Particles are out of scope.** Wynncraft's spells and combat draw sprite effects from its particle textures, so `keep_wynncraft` keeps every `particle/` texture. A redstone torch keeps emitting its own dust, since a candle's flame is a particle of the candle block.
- **Glass and hover.** The pane is drawn at the head of the slot's draw, before its hover highlight, so the whole highlight lies over the pane on a glazed slot that holds an item.
- **Wynntils settings follow the setting, not the pack.** A setting the player changes by hand while retro is on is kept at the next close but switched again at the next start-up.
- **The bubble's pop.** Vanilla's sound of a bubble bursting lives in the air element retro replaces, so it does not play on Wynncraft. Sprint and breath share the armour icons, told apart only by whether the player is under water.
- **The experience bar is combat's**, throughout, though Wynncraft's shows the profession's while gathering.
- **Wynntils' unidentified-item marks.** Turning `UnidentifiedItemIcon` off also hides the "?" it draws on revealed but unidentified gear.
- **Wynntils' content book only with shift.** While retro is on, a plain click or the content book key opens Wynncraft's content book, drawn as a vanilla chest of its entries above Wynncraft's buttons. Switching Wynntils' feature off instead would take its key binds with it.
- **One icon for related items**, such as the bowls of soup and stew.
- **Iron ingot's dark edge.** Of its two dark shades only the darker (`#353535`) stays undyed; the other recolours.
- **Art an on part draws is replaced everywhere it is drawn.** With only `weapons` on, a Wynncraft ingredient that draws `item/stick` shows the 2013 stick. Isolating them would need vetsmod-namespace copies of vanilla's models.
- **Icons of blocks follow `blocks`.** Many of Wynncraft's item models parent vanilla block models, and replacing a block texture for an icon would repaint the world. So with `blocks` off those icons, a ward's stained glass and the `glass` part's pane draw the world's art, and with `blocks` on and `crafting` off an ingredient drawn as stone shows the 2013 stone.
- **Old Detlas needs Wynntils' preloaded pack.** The main menu has no server pack, so a reload there gets a retro pack only from Wynntils' preloaded copy of Wynncraft's pack. With Wynntils' preloading off, the main menu shows vanilla's panorama, retro on or off.
- **A kept screen's background stays registered.** The texture manager keeps a plain texture once drawn and loads it at every reload, so after a screen has been drawn on a copied background each later reload without the retro pack logs `Missing resource vetsmod:textures/gui/container/wynncraft/<name>.png` once. Nothing draws it, and the reload does not fail.

## 9. The report and the item dump

Two debug tools show what the rules did, for whoever edits them. Nothing that draws reads either.

**The report** (`/wv debug tree retro report [ingredients]`; [vetsmod_commands.md](vetsmod_commands.md) has the command). Run it after each Wynncraft update. `RetroAudit`'s Javadoc has its sections, and the chat line counts those to act on:

| Count | What to do |
|---|---|
| `unused_rows` | a row decided no id: Wynncraft dropped or renamed what it names. The screen sections are not checked |
| `ingredient_gaps` | an ingredient with no row whose model parents no vanilla model: give it a row (§11). With the argument this is `stems_without_row`, every stem without one |
| `derived_models`, `drawn_through_parent` | models that parent a stubbed model, and those among them that draw the stub (§8) |
| `equipment_without_row` | an equipment asset to send to a vanilla one, or `keep` |
| `divergent_textures` | a block texture `same_name` replaced whose Wynncraft art no longer pictures vanilla's: a `keep_wynncraft` row if Wynncraft repurposed the name |

With a part off the line ends `parts_off=<names>`: the rows still count ids, but what that part writes is left out, so look there before suspecting Wynncraft.

**The item dump** (numpad `+` with `itemDump` on) adds `vetsmodAnalysis.retro` (`HoverDumps.buildRetroDump`): `packLive`; the stack's `itemModel` and `customModelDataFloat0`; `wynntilsItemType`; and the `models` its live item definition draws for it in an inventory, each with the `pack` that provides it now (`vetsmod/retro` once a stub replaced it), the `rule` that stubs it and the `art` that stub draws. The `rule` is what the rule file says whichever parts are on, so with a part off a model's `pack` can be Wynncraft's beside a `rule`. `LiveItemModels` finds the models by reading the definition again, which takes long for Wynncraft's, so the dump parses on a background worker and the file appears a moment after the key.

## 10. Testing

[vetsmod_tests.md](vetsmod_tests.md) has the suites, under `org.wynnvets.retro`. The pure logic is split from the drawing so that it runs without the game, and the `Shipped*Test`s check the shipped rule file and art against the game's own assets, which are on the test classpath.

Not unit-tested: the mixins and the accessor, the listeners, the drawing calls themselves, the generator against real packs, the debug report and item dump, the Wynntils settings against a real Wynntils, and the in-game look.

**In-game plan** (Cleanroom, Wynncraft pack on). Check the families a change touches; after a Wynncraft update, those the report names. Each looks as its row in `retro.yml` says. Besides that:

- **Pack:** it sits above "World Specific Resources"; no freeze or deadlock on `/wv retro on`, at start-up or on a Wynncraft pack load (the log line `Retro pack: ... ms over ...` gives the time and `skipped=`).
- **Old clients' fetch:** with `vetsmod/retro` deleted, `/wv retro on` logs one `took N files from Minecraft <v>` line per client and reloads once; a later start-up fetches nothing. Offline (block `piston-data.mojang.com`): one warning per client, today's villagers whole, Vanilla Tweaks' wool, no error.
- **Old Detlas's download:** with `vetsmod/panoramas` deleted, `/wv retro on` logs `Downloaded the OLD_DETLAS panorama in N ms` with no chat line or reload of its own, and the main menu shows it after the next reload; with the old textures already here, the first reload comes at once. Nothing is downloaded with retro off. Offline (block `i.wynnvets.org`): one warning, the main menu keeps Wynncraft's Detlas, and the next start-up tries again. Change one byte of a face in `vetsmod/panoramas/old_detlas/<hash>`: the folder is deleted with a warning and the next request downloads it again.
- **Blocks:** tints against their neighbours: dark stone about as dark as Wynncraft's, pale diorite with enough speckle, a furnace front's stone blending into the faces beside it with the mouth still dark. Sponges, molten rock, water and lava still animated. Every piston plank-faced on all six sides, icons too.
- **Mobs and worn armour:** villagers in the five 1.7 robes with no hood, hem or badge, nitwits and babies green; leather on a stand, dyed and undyed; tan, shaman and Wynncraft's own sets unchanged; the old glint on enchanted armour; the player's own armour still invisible.
- **Items:** weapons and tools in first and third person; a potion of each family in every fill, and Avomod's; each powder from the inventory and from a dye stack; runes with their corner tag and no bar from the slot's bottom; accessories by tier. A gear box is a 3D chest in hand and on the ground, with its type's icon in the inventory, a chest and the hotbar, and no Wynntils icon; a mastery tome's book and the Ability Tree button glint, the tome's icon clear of it.
- **UI:** the inventory without crafting grid, arrow, result and offhand slots (`image_edits=1`, no `image_edits for` line); legacy items in the gold frame; the bank's panel and quick-jump buttons in vanilla grey, with the emerald counts boxless; "Back to Game", "Game Menu" and "Inventory" in each English locale; no "Attack Speed ∞" beside the inventory while a real potion effect still shows.
- **Titles and backgrounds:** the retitled screens on plain vanilla chests; the `keep` screens on Wynncraft's art with no vanilla chest showing through and no "Inventory"; Trade Market views whose title carries text (the fixed `Trade Market: Buy` and `Sell` titles must not hide it); the debug log's `Retro title:` lines for the rest.
- **Glass:** open each screen that has `slot_fills` rows. The colours sit under what their comments say, every button still clicks, and every slot the player fills takes an item while empty: the Trade Market's item for sale, an augment at the identifier, a crafting station's ingredients and materials, and the item slots of the Powder Master, the tinker and the item upgrader's views. An empty glass slot neither highlights nor takes a click, while an accessory is still put on by click and drag. Wynntils' Valuables ring shows around an item in a glass slot.
- **A player trade,** between short names and between long ones (a long pair may leave fewer than four spaces, and would then be all glass): both names over their own sides, both sides' slots taking items, the two checkmarks still accepting, the centre's tooltip with no brown bar.
- **HUD, the rows:** any loss takes half a heart; overhealth orange over the red from the left, then yellow and green; hearts poisoned while the inventory lists Poison, withered while the corrupted bar shows, and red again after disconnecting with that bar up and reconnecting; flashing when health drops the row, not on healing; shaking at 2 hearts or below; shanks that drop on a spell cast.
- **HUD, sprint and the ultimate:** no armour or bubbles at rest (an empty armour row there means Wynncraft's empty rim is a resting state); armour draining from the right while sprinting and under water; bubbles filling from the right as the ultimate charges, all ten only with the "F" prompt, gone after it is used (if the level returns with charge kept, the bubbles should hold rather than go), never for a character with no ultimate; nothing stale on a world switch or in a cutscene.
- **HUD, the action bar:** no Wynncraft badge or bar left, not even as the badge changes to or from the ultimate's on casting a spell; the spell inputs and Wynntils' `[xp (pct%)]` overlay still there, and still while the digit count changes; the numbers clear of a charged powder bar and an active class bar, and back at once after `/wv retro off` and `on` while standing still at full health and mana.
- **HUD, riding and elsewhere:** on a mount the shanks, vanilla's jump bar with no Wynntils bar over it, and one level number and one of each number at any mount energy. Off Wynncraft with retro on, vanilla's armour and air. None in a lobby; F1 hides it; retro or the `hud` part off restores Wynncraft's HUD exactly.
- **Main menu:** Old Detlas by day behind the main menu, the screens opened from it and while joining Wynncraft, its six faces meeting without seams. Wynncraft's Detlas by night with `screens` off, and after `/wv retro off` (Vetlas with `/wv extras panorama` on).
- **Report and dump:** `/wv debug tree retro report` runs without a stall and writes its file; `report ingredients` names Wynntils ingredients for most stems; it is refused with retro off. An item dump of a weapon, armour piece, potion and ingredient shows `pack` `vetsmod/retro` and the right `rule`, with no pause on the key press.
- **Settings:** `/wv retro on` switches the five Wynntils settings and `/wv debug trigger retroDump` lists them; the content book opens as Wynncraft's, Wynntils' own only with shift; `/wv retro off` puts all five back (a hand-changed one stays); on then quit leaves Wynntils' `config/*.conf.json` as before `on`; on, then kill the game, then start with retro off puts them back.
- **Parts:** each `/wv retro only <part>` reloads once, draws that part and leaves the rest Wynncraft's. Look closest at `crafting` (an ingredient drawn as a block shows the world's art, §8), `screens` (no glass, the crafting grid's slots taking no click, the content book opening as Wynncraft's), `glass` (glass on the inventory, none on a container), `gear_boxes` (a bracelet box with the 2013 clock over its chest, the Allegiance tome with the 2013 shield) and `blocks` (signs, beds, banners and chests with the stone, mobs Wynncraft's). `parts all off` leaves everything Wynncraft's, though the pack stays live. After each, the report ends on `parts_off=` and Wynntils' config holds the settings of the on parts only.

## 11. How to add

Each recipe runs: find it, add the row, pin it, check it. Find: numpad `+` item dump, `vetsmodAnalysis.retro.models`, or `/wv debug tree retro report`. Check: the report's unused-row and skipped lines. Each section's comment in `retro.yml` has the shape of its rows.

- **A material** (an ingot, gem, grain, fish, plank): `name: '#RRGGBB'` under the recipe of its family in `materials`, or `name: 'minecraft:item/x'` under `vanilla`. A new family is a `models` prefix plus rows. An oil is a name under `bucket:` in the `oil` family. Pin: `ShippedItemModelsTest` (a pinned model per family).
- **A new recipe**: a `recipes` row, named after its art. `potion_overlay` is the one name code reads, for every potion's liquid.
- **A content book activity**: a row of `activities` in `content_book_activities`. `ShippedItemModelsTest` works its count out from the table, so nothing else changes.
- **An item**: an `item_models` row: a texture (flat), `{texture, parent}` (held like that vanilla item) or `{model: id}` (a vanilla model whose tint must survive). Pin: `PINNED_MODELS` in `ShippedItemModelsTest`.
- **An ingredient**: an `ingredients` row, or no row and an `item_models` row; `keep` to leave Wynncraft's. A shield is drawn by `stack_models` with `keep`.
- **A potion family**: a `potions` row with the liquid's colour (and Avomod's model name). Pin: `ShippedPotionsTest`.
- **A tint**: a `tints` row; the texture must be a block texture in the jar. Pin: `PINNED_TINTS` in `ShippedTexturesTest`.
- **A replaced texture**: a `same_name` pattern, or an `aliases` row to another id; a `keep_wynncraft` row if Wynncraft repurposed the name. Pin: `PINNED_VARIANTS` in `ShippedTexturesTest`, or a decision test.
- **A recoloured copy for a stub**: a `source_copies` row, then an `item_models` row at that id.
- **A GUI sprite**: a `source_copies` row at `vetsmod:gui/sprites/<path>`, drawn from code as `vetsmod:<path>`, with the id in `RetroAssetIds`. Pin: `ShippedAssetsTest`, as `everyOverhealthHeartIsACopyOfVanillasHeartOfItsFill` does.
- **Worn armour**: an `equipment` row to a vanilla asset or `keep`. Pin: `ShippedEquipmentTest`.
- **An icon over a box or tome**: for flat art with an outline, a type under a group of `outlined_icons`; for the vanilla item itself, a type under a group of `gear_box_icons`. An accessory type or tier: `accessory_tiers`.
- **A screen's title**: a `container_titles` row by Wynntils container class (`keep` for an art-bearing screen); for a glyph-only screen with no class, a `glyph_titles` row by its font glyph.
- **A screen's glass**: `slot_fills` rows in the colours that section's comment gives. The first row's glass shows, so the row that covers the rest goes last. Add the screen to the fallback row's `unless` when its empty slots take items. Pin: a per-screen test in `RetroSlotsTest`. A row for a container whose title row is `keep` would never paint, and `ShippedScreensTest` fails for one.
- **The small ones**: a value on a blank button is a `slot_values` row; a single stack by name, `stack_models`; a block model, `block_models` (vetsmod's own under `block/retro/`); a Wynntils setting, `wynntils_config`; a Wynntils texture, `wynntils_textures`; a texture a rule replaces but something still needs, `wynncraft_copies`, read through `LivePack`; a panel edit, `image_edits` with its palette.
- **A section**: add its constant to its family in `retro/manifest/`, and put it in the family's `NAMES`, `parse`, `addCounts` and component list; give its section a short comment with its row shape.
- **A generation rule**: one `GenerationStep` class plus one entry in `RetroPackGenerator.STEPS`, whose order is behaviour. Add a `RetroReport.Count` value for what it writes, and its section's row in the §3 table. A new top-level folder also goes in `RetroPackResources.FOLDERS` (§2). A step that writes into `minecraft:` or `wynntils:` needs `PartFilter` (§13). Test it in `GenerationStepsTest`.
- **An old client's texture**: a row under its version in `old_clients`, naming the oldest client whose art has today's size and layout and differs from Programmer Art's and vanilla's; an `old_client_clears` row for what today's model draws that the old one did not. Pin: `ShippedOldClientsTest` fails on a row that takes no file of its client. A new version, worth adding only if its art differs meaningfully from Programmer Art: a `RetroSource` constant, its pin in `OldClients.JARS` (the jar's SHA-1, its central directory's offset, size and SHA-1) and its texture names under `src/test/resources/retro/old_clients/`.
- **A texture of vetsmod's own that the jar does not carry** (today only the panorama): a `HostedPanorama` face at its vanilla id's place in the set's folder, a `sources` row naming `vetsmod` alone, a `same_name` row and a `parts` pattern. Pin: `ShippedPanoramaTest`.
- **To retake the panorama**: in a singleplayer world with retro on, launched with the JVM arguments `-DMC_DEBUG_ENABLED -DMC_DEBUG_PANORAMA_SCREENSHOT`, press Ctrl and the screenshot key (F2), which writes `screenshots/panorama_0.png` to `_5` over the last set. Copy them out at once and save each losslessly as RGB without alpha (every pixel is opaque). Then upload them and change the pins in `HostedPanorama.OLD_DETLAS` as [vetsmod_extras.md](vetsmod_extras.md) says for Vetlas, and keep the originals, `SHA256SUMS` and `URLS.md` in the gitignored `.claude/ephemeral/panoramas/` in step.
- **A part**: a constant in `RetroPart` and a row of `parts` in the same place in its order, with its `about`. It owns ids by patterns above the catch-alls of `items`, and what it draws from code by `RetroModeManager.isPartLive`. Pin: `ShippedPartsTest`, whose first test fails until the row is there.
- **A row of a new kind goes to a part**: an item model, texture or Wynntils feature with a new prefix falls to `items` or to no part, so give it a pattern under the part a player would expect, and a stack row its `part`. Pin: a sample in `ShippedPartsTest`.

## 12. Maintenance burdens

- After each Wynncraft update run the report (§9), then the in-game plan (§10) for what it names.
- **Facts read from art or code, not a dump:** the blacksmith, identifier and crafting-station checkmarks, the Mount Feeder's rows, the Trade Market's slots (the item, price and quantity from Wynntils' `TradeMarketModel` and `TradeMarketBulkSellFeature`, the buy view's from its art), Character Info's (from Wynntils' models), the merchant's and Powder Master's glyphs (from font files), the Party Finder's Create, Queue and Search layouts (assumed to match Join), Housing's islands screen only, and the Powder Master's Infuse (assumed to match Upgrade and Remove). A slot the player fills that a row closes while empty takes no click: add it to `except` or its screen to `unless`.
- **Name-keyed rows break on rename:** `stack_models` and `slot_values` match by item name, `container_titles` by Wynntils class name.
- **Wynntils internals retro reads**, to check when Wynntils moves: the action bar's segment classes and matchers; the level's and the numbers' code points and spacers, and their font `hud/gameplay/default/bottom_middle` (`RetroHudGlyphs`; its loss would draw the numbers as missing glyphs); the ascent of the numbers' provider in it, -19, which `RetroHud.NUMBER_GLYPH_DROP` allows for; the private fields `UltimateSegment.ultimateInfo` and `ActionBarRenderEvent.segments`; `ContainerLabelRenderEvent` and the slot render events, all renamed after beta.7 ([project_wynntils.md](project_wynntils.md#names-that-changed-after-beta7))<!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, use the new names and drop the link. -->; `TradeMarketModel`; and the feature and setting names in `wynntils_config`. A rename fails closed: the guards stop the part, and a missing setting is skipped with a warning.
- **Grey-plant rows name each model**, so a new Wynncraft item on those textures stays grey until it is added.
- **A player trade is known by its title**, two names at least four spaces apart (`RetroContainerTitles.TWO_SIDES` and its `slot_fills` row), since Wynntils does not model the screen. A new screen titled that way would take its slots.
- **The Vanilla Tweaks art is a hand-made copy** of the textures of `VanillaTweaks_r290606_MC1.21.x.zip` that retro draws. Left out: ids the game lacks, what no rule takes, what Programmer Art, vanilla or an old client already has as 1.7.10's, and all 13 of its models (its torches would fight `block_models`, which draws Wynncraft's torches as candles, and repeaters and comparators would need a model-copying step). To add a texture, copy it under `retro/vanilla_tweaks` at its id in the game with any `.mcmeta`; `ShippedBundledArtTest` fails if the game lacks the id or no rule copies it. Once Vanilla Tweaks has a build for the game's version, take the art from it and update `credits.txt`'s list of packs.
- **Old Detlas lives on i.wynnvets.org, outside the repo.** The jar holds only the pins, so the six uploaded files must stay up: if they go, retro's main menu stays Wynncraft's Detlas.
- **Ingredients where the 2013 icon differs from the parent Wynncraft uses today** are not all seeded; only stems with no vanilla parent are, and not all of those (`fox_coat` stays Wynncraft's sorghum art).
- **What the report cannot show:** a deliberate blank, which it counts as `no_rule` since telling it apart would mean decoding every texture, and the titles the readable fallback changed, which go only to the debug log.
- **Tint means are measured at every generation** (decoding the images of each tint); there is no cache per Wynncraft pack.
- **The old clients' rows were measured against Programmer Art and vanilla 1.21.11**, not yet against 26.4. Compare again: a row whose art a source now has is waste, and a texture of today's whose old art differs needs one (26.4's beds, now block textures, are one to check).
- **Facts about Wynncraft's pack** in the YAML comments are as of pack `a43ae4e6`.

## 13. Parts

Retro is split into named parts, each on by default; `/wv retro on|off` stays the master switch, and `/wv retro parts <part|all> <on|off>` and `/wv retro only <part>` choose among them. The `parts` section of `retro.yml` says what each covers and owns ids by patterns. A part off looks as if retro were not installed, as far as shared art allows. With every part on, no model is walked and every generated file is what the rule file decides.

**State.** `retroPartsOff` holds the names of the parts turned off ([vetsmod_config.md](vetsmod_config.md)). `RetroModeManager.partsOn()` reads it once into an immutable set, which only `setPartsOff` changes, because a slot asks every frame. `setPartsOff` stores the choice, applies the Wynntils settings again while retro is active, and reloads when a retro pack is loaded; with none, the next reload reads the setting.

**Decisions** (`PartFilter`, pure). The first row in file order with a pattern matching an id owns it, and an id no row owns cannot be turned off. `TextureRules` and `ModelRules` do not know of parts, so the report and the item dump still read what the rule file says. `blocks` comes first, so it takes the block entities' `entity/` textures (banners, chests, shulker boxes, whose folder the shulker shares) from `mobs`. `accessories` owns no id: it is what `RetroAccessories` draws, and an empty accessory slot's placeholder is `screens`', as an empty armour slot's is.

**Shared art** (`DrawnArt`). More than one part draws from `minecraft:item/*`: a spear's stub draws `item/iron_shovel`, owned by `items`, and most of Wynncraft's ingredient models parent a vanilla item model, whose `item/gold_nugget` would be redrawn if `items` being on replaced it. So with any part off, `TextureStep` first walks every model `ModelStubStep` lists and collects what the on parts draw and what the off parts leave showing:

- an on part's model draws its stub's art, or its own textures with no stub;
- an off part's model draws its own textures;
- what an on part draws by code (the gear box icons and the glinting book, and `stack_models`' targets) counts too, read from vanilla's item definition, so every model it can pick counts: all the clock's frames, and a shield's art (`RetroAssetIds.SHIELD_ART`), which its special renderer draws and no model names.

`PartFilter.textureOn` then writes a texture `blocks` owns only with `blocks` on. Any other is written when an on part draws it, or when its owner is on or it has none, unless that owner is `items` and an off part's model shows it. What fails this becomes `Keep(PART_OFF)`, counted as `parts_off` with no skipped line, and its `image_edits` go with it, so the hover rule drops by itself.

**Generation.** A step that writes into `minecraft:` or `wynntils:` skips what an off part owns, and `staticFiles` answers no language files with `screens` off. `source_copies`, `wynncraft_copies`, `outlined_icons`, `accessory_tiers` and `gear_box_icons`' item definitions write only into vetsmod's namespace, which hides nothing, so they are always written and what draws them gates instead.

**Drawing.** Each class gates on its part, and some parts lean on another:

- `screens` off: no screen is relabelled, so everything answers as for one that keeps Wynncraft's label, and it loses its copied background.
- `glass` therefore works on the inventory alone, and on a container needs `screens`. With it off, the slots `image_edits` painted stay inert.
- `hud` off: the action bar stays whole.
- `gear_boxes` has the boxes and tomes; the Ability Tree button's glint needs only a relabelled screen.
- A saved Wynntils setting whose part has gone off is put back.
