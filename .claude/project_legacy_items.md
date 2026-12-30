---
name: Legacy Items System
description: How vetsmod finds legacy (old or no longer obtainable) Wynncraft items, rewrites their tooltips and highlights their slots, with the user's rulings and the observed Wynncraft quirks behind each check.
type: project
originSessionId: bb1ae987-4154-41e5-8e85-a49554d2accc
---
# Legacy Items — In-Depth Reference

A legacy item is one Wynncraft no longer makes: an old-format item, or a copy that could not be obtained today. vetsmod highlights its slot (a gradient with a sprite over it) and rewrites its tooltip: a gold name, a "Legacy Item (Rarity)" label or a LEGACY box, and a gold border.

## 1. Key files

| Part | Where |
|---|---|
| The item lists | [definitions.yml](../src/client/resources/definitions.yml), loaded by [ItemDefinitions](../src/client/java/org/wynnvets/items/ItemDefinitions.java) (§3) |
| Detection, and the state the hooks share | [LegacyItemHandler](../src/client/java/org/wynnvets/items/LegacyItemHandler.java) (§2) |
| Tooltip rewrite | [LegacyTooltipRenderer](../src/client/java/org/wynnvets/items/LegacyTooltipRenderer.java), with [NewFormatRenderer](../src/client/java/org/wynnvets/items/NewFormatRenderer.java) for new-format tooltips (§4) |
| The enchantment's name | [LegacyEnchantmentRenderer](../src/client/java/org/wynnvets/items/LegacyEnchantmentRenderer.java) (§4) |
| Lines moved to fit the new width | [TooltipRealigner](../src/client/java/org/wynnvets/items/TooltipRealigner.java) (§4) |
| Too few rerolls | [UnderrollDetector](../src/client/java/org/wynnvets/items/UnderrollDetector.java) (§4) |
| Lore text rules, unit-testable | [LegacyLoreText](../src/client/java/org/wynnvets/items/LegacyLoreText.java) |
| Slot highlight | [LegacyHighlightPainter](../src/client/java/org/wynnvets/items/LegacyHighlightPainter.java), styled by [LegacyItemStyle](../src/client/java/org/wynnvets/config/LegacyItemStyle.java) (§5). [LegacyHighlightSprite](../src/client/java/org/wynnvets/items/LegacyHighlightSprite.java) holds all it takes from Wynntils' drawing, so that a break there costs the sprite and not the gradient |
| Mixins | `LegacyHighlightMixin`, `LegacyHotbarMixin`, `LegacyItemTooltipMixin`, `LegacySlotTooltipMixin`, `LegacyScreenshotMixin`: [vetsmod_mixins.md](vetsmod_mixins.md), "Legacy item" |
| Wynntils events | [LegacyHighlightEventListener](../src/client/java/org/wynnvets/listeners/LegacyHighlightEventListener.java), [LegacyTooltipEventListener](../src/client/java/org/wynnvets/listeners/LegacyTooltipEventListener.java) |

## 2. Detection cascade — `LegacyItemHandler.isLegacyItem(ItemStack)`

Some stacks are decided before any check. `processTooltip` (§4) decides them the same way:
- Nothing is legacy while `legacyItemHighlighting` is off, or while detection is suppressed (`isDetectionSuppressed()`): in housing edit mode, on a blocked screen, or with a Block Bank in the inventory (§8).
- A new-format player-crafted item is never legacy (§8).
- A store item is legacy only with a VETERAN box (§8).

The name is then normalised: colour codes, Wynncraft's private-use glyphs and the trade market's trailing `À` are removed. Any one of ten checks makes the item legacy. The numbers are the comments in the method body.

| # | Check | Source | Not when |
|---|-------|--------|----------|
| 1 | Name | `definitions` | new-format and in `new_format_override` |
| 2 | Name, with a "Misc. Item" lore line | `misc_definitions` | as 1 |
| 3 | Name, with no lore | `no_lore_legacy` | |
| 4 | Pedestal-wiped shell: a vanilla armour piece or weapon-class item with no lore and a name in `§a`, `§b`, `§d` or `§e` | item id and name | name in `not_pedestal` |
| 5 | Gold "Lv. min: N" line (alpha and beta items) | lore | |
| 6 | Enchantment glint | `hasFoil()` | id in `enchant_excluded_items`, or name in `unenchanted` |
| 7 | "Junk Item" line | lore | name in `notjunk` |
| 8 | "Crafting Item" line, a rarity Wynncraft no longer uses | lore | |
| 9 | Wynncraft's VINTAGE ribbon (§8) | lore | |
| 10 | Underrolled (§4) | `min_rerolls` and the reroll count | `legacyItemUnderrolling` off |

A new-format item is one whose custom name holds a code point at U+10000 or above. `new_format_override` is for names that belong to both an old item and a current one (Skeleton Key).

## 3. definitions.yml — the item lists

The file's header describes the format and a comment above each section says what it does, so it can be edited without reading the code. It is read once, at startup: an edit needs a restart.

**Deliberately not listed** (checked and kept out; re-check before adding one): The Juggernaut, Sacred and Quicksand Crossers; the Replica Hallowynn Mask, a current item (so the Hallowynn Mask's entry has no optional `Replica ` prefix); Ghostly armour (Boots, Cap, Pants, Tunic), until dye colours can be told apart; Foehn Wind (sold by a Nesaak merchant); Short Cutter and Silver Short Spear (found in the Regular Island cave). Unconfirmed: Raw Cod is left out of `misc_definitions` as possibly still obtainable, and Firefly Wing is in it although it may be too.

## 4. Tooltip rewriting — `LegacyTooltipRenderer.processTooltip()`

`LegacySlotTooltipMixin` (container slots), `LegacyItemTooltipMixin` (the other item tooltips) and `LegacyScreenshotMixin` (Wynntils' item screenshot) call it, through `LegacyItemHandler.rewriteTooltip`, with the lines about to be drawn. It tries §2's checks in the same order, and the first match rewrites the tooltip. One branch comes before them: Wynntils' `ItemStatInfoFeature` can leave line 0 blank, and the name is then taken from the stack. The class Javadoc lists the branches and how the old-format and new-format rewrites differ.

The percentage suffix Wynntils or wynnmod adds to a name (`[61.7%]`) is taken off before matching and put back after. Both mods' forms have to be recognised (`PERCENT_SUFFIX_PATTERN`): left in the name, it stops the gold name and the prefixes from finding their text while the LEGACY box still goes in.

### Fitting the new width — `TooltipRealigner`

Wynncraft and Wynntils place a tooltip's centred lines and right-hand values for its widest line, with offset glyphs. The name prefix and the LEGACY box often make it wider, so each new-format rewrite ends by moving those lines to match. Nothing in a line says how it is aligned, so `TooltipRealigner` goes by its offsets; the class Javadoc has the rules. If a new kind of line ends up in the wrong place, an item dump shows its glyphs.

### `LegacyEnchantmentRenderer`

Names the one enchantment an enchanted legacy item carries, while `legacyItemShowEnchantments` is on: a LEGACY ENCHANTMENTS block on the powder page, the missing level on Minecraft's own enchantment line, or a plain text entry on an unidentified item. Its class Javadoc says which goes where. Only an item that counts as enchanted (check 6) gets one, whichever branch took it, so `unenchanted` and `enchant_excluded_items` govern this too.

### Underrolled items — `UnderrollDetector`

**The rule.** Some items can no longer be obtained with fewer than a given number of rerolls: every current Solidified Chestplate has at least 2 (user, 2026-10-27). `min_rerolls` lists them, and a copy below its threshold predates the change, so it is legacy. An unidentified copy counts as 0 rerolls, since identifying it would give 0 (user's call).

**How.** The reroll counter is a lore line on page 1 only, and is absent at 0 rerolls. The count is read while page 1 shows and remembered for pages 2 and 3. The class Javadoc has the glyph encoding, the page test and the caching.

**Display.** Every page gets the highlight, the gold border, the name "Underrolled X" and the LEGACY box. Page 1 also draws the reroll box and the tinted half of its badge in gold. On an identified item with no rerolls it adds a gold box reading 0, laid out like Wynncraft's one-digit line.

**Known miss.** An item not yet shown on page 1 is UNKNOWN, which is never flagged. The item dump's `vetsmodAnalysis.underroll` line shows the verdict, its source, the count and the threshold (`UNDERROLLED (stats page, rerolls 1, min 2)`).

### Item screenshots

`LegacyScreenshotMixin` gives Wynntils' item screenshot the rewritten lines and border; its Javadoc has why it hooks there and what a changed Wynntils costs. Like Wynntils' screenshot of any item, the image lacks the 2-unit gap a live tooltip has under the name.

## 5. Visual rendering — gradient + sprite

`LegacyHighlightPainter.paintIfLegacy` checks the stack and draws. `LegacyHotbarMixin` calls it for the HUD's hotbar, and `LegacyHighlightEventListener` for container slots, at `LOWEST` so that it covers the rarity highlight Wynntils draws at `HIGH`.

1. A gradient over the 16×16 slot, in the two configured colours with their opacities.
2. The configured sprite, one of Wynntils' highlight textures, drawn 36×36 from 10 px above and left of the slot.

With the retro pack's `highlights` part live, only an outlined circle is drawn, in the configured colour ([vetsmod_retro.md](vetsmod_retro.md) §7).

## 6. User-facing config keys (all via `/wv config`)

The nine `legacyItem*` keys, their defaults, and the colour and sprite names are in [vetsmod_config.md](vetsmod_config.md). `legacyItemHighlighting` turns everything here off.

## 7. Data flow summary

- **Hotbar:** `Hud.extractSlot()` → `LegacyHotbarMixin` → `LegacyHighlightPainter`.
- **Container slot:** Wynntils' `SlotRenderEvent.Pre` (`SlotWidgetExtractEvent.Pre` after beta.7) → `LegacyHighlightEventListener` → `LegacyHighlightPainter`. <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, keep the new name alone. -->
- **Hovered item:** recorded in `LegacyItemHandler` before its tooltip is built, by `LegacyHighlightMixin` (the slot under the mouse), `LegacyTooltipEventListener` (also the slot the keyboard selected) or `LegacyItemTooltipMixin` (item tooltips outside containers).
- **Container tooltip:** Wynntils sets the slot widget's tooltip → `LegacySlotTooltipMixin` reads it back → `LegacyItemHandler.rewriteTooltip` → a new tooltip in its place, with the gold border.
- **Other tooltips:** `GuiGraphicsExtractor.setTooltipForNextFrame()` → `LegacyItemTooltipMixin` → `LegacyItemHandler.rewriteTooltip` → drawn with the new lines and border.
- **Item screenshot:** Wynntils' `ItemScreenshotFeature.takeScreenshot()` → `LegacyScreenshotMixin` → `LegacyItemHandler.rewriteTooltip` → drawn by Wynntils with the new lines and border.

Detection runs for every slot on every frame. Only the underroll verdict and the inventory scan for a Block Bank are cached.

## 8. Edge cases & quirks

- **Seaskipper ticket UI element**: the V.S.S. Seaskipper menu draws each destination's ticket as a `name_tag` named e.g. "Galleon's Graveyard Pass for 16<coin>", with lore "Click to fast-travel to ...". The `definitions` entry for the Galleon pass therefore has a `(?! for \d)` lookahead that rejects the cost suffix, while a real pass ("Galleon's Graveyard Pass") stays legacy.
- **Alpha and beta items**: both have the gold "Lv. min: N" line. An item without a rarity line is labelled alpha, one with it beta (§9). `min` is matched in either case (Dental Floss reads "Lv. Min: 26"). The pattern is anchored at `Lv`, so the modern "Combat Lv. Min: N" never matches.
- **VINTAGE ribbon**: Wynncraft opens some legacy items' lore with a ribbon spelling VINTAGE. Two items are named Llevigar Pinot: the legacy one, with the ribbon and "Heal: 1000", and a modern one with "Right-Click to drink", "Heal: 500" and "Emergency Heal: 2000", which is not legacy (user, 2026-10-25). So the Pinot has no `definitions` entry, and the ribbon alone marks the legacy one. `LegacyLoreText` has the encoding; the same word is drawn over the ribbon in black, in the default font. Only text in the `banner/ribbon` font is read, since `banner/box` uses the same glyphs and the word may appear in ordinary lore.
- **Crafted items**: a new-format crafted item is never legacy, because its crafter names it and a name list can match by accident (a crafted potion named "Treat" matched `^Treat.*$`). `isCraftedItem` tells one by its `minecraft:crafted` `tooltip_style`. An old-format crafted item would by definition be legacy, so nothing exempts one; none is known to exist (user, 2026-10-27).
- **Store items**: a store item is legacy only with a VETERAN box, and never by name, since it can share a legacy item's (the Santa Hat cosmetic and the real, legacy Santa Hat).
  - `isStoreItem` asks Wynntils, whose `StoreTierAnnotator` tags an item when its first lore line opens with a tier chip (COMMON, RARE, EPIC, GODLY or BLACK MARKET). The check is per item, not per menu, because a store menu also shows the player's inventory, where a real legacy item must stay highlighted.
  - VETERAN is the store collection Wynncraft files an item under once it can no longer be obtained, such as the old pets (user, 2026-12-12). `hasVeteranBox` looks for that box beside any tier or none, so it does not depend on Wynntils' tag. No VETERAN item has been dumped yet; the box was read from a screenshot.
- **Block Bank (housing edit mode)**: the Block Bank, an `ender_chest` with the lore "A portable version of the block bank", is carried in the inventory while in housing edit mode, where nothing can be legacy. It is the dependable signal for that mode: Wynntils' `isInEditMode()` is set from a chat line ("You are now in housing edit mode") and stays false when edit mode was entered without it.
- **Blocked screens** (`blocked_screen_titles`): the housing and island menus use the enchantment glint to mark buttons. The Party Finder names a button after each activity, and its "Wynnter Fair" snowball matched that `definitions` entry. Its title has no text, only a spacer and one interface-font glyph per view (U+E03D Create, U+E03E Join, U+E03F Queue, U+E040 Search). Only Queue's title has been dumped (U+CFFE4 U+E03F), so the pattern accepts any spacer. Nothing on these screens is legacy, the player's inventory below the menu included.
- **Old-server compat**: a server without the new resource pack would draw the gold border in garish fallback colours. The border waits for `newTooltipStylesAvailable`, which turns on when an item with a `tooltip_style` or a new-format font is seen, and resets on disconnect. The code to remove once no such server is left is marked `PATCH(old-server-compat)`.
- **Retro textures**: while the retro pack is live it turns every Wynncraft tooltip style, `unique` included, into vanilla's frame, and keeps Wynncraft's unique sprites as the style `vetsmod:legacy` ([vetsmod_retro.md](vetsmod_retro.md) §6). `LegacyItemHandler.rewriteTooltip` picks between that and `minecraft:unique`, and returns the border to draw with.
- **Two slot painters**: with retro live, `RetroSlotListener` draws retro's glass first (`HIGHEST`) and the legacy highlight goes over it (`LOWEST`), so a legacy item in a glazed slot still shows its highlight. Neither knows of the other.

A `/wv debug` item dump shows what these checks found, under `vetsmodAnalysis`.

## 9. Wynncraft item era history (background)

Each era left its own tooltip, which is why the checks look the way they do:

- **Alpha era** — no rarity line at all. Items had hex-UUIDs as `&f` (white) names, `&5` (dark purple) damage (weapons) or defense (armour), and `&6` (gold) `Lv. min:` lines.
- **Beta era** — introduced rarity tiers: `&e` Unique, `&5` Rare, `&b` Legendary, and possibly `&a` Set. Reused the `&5` damage/defense and `&6` level format, sometimes with `&7` (gray) statistics.
- **Release era** — added elemental damages, more complex tooltips, and the `&c` Fabled and `&5` Mythic rarities. Most `definitions` entries are for this format.
- **Fruma / 2.2 era (the current "new format")** — drawn with resource-pack fonts and private-use glyphs (`tooltip/emblem/frame`, `banner/box`), with the rarity in the `tooltip_style` component. Removed the Set rarity.
