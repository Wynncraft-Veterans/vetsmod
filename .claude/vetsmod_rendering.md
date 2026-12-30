---
name: vetsmod Rendering System
description: The rendering package — territory lines, the nametag glint, colours and gradients, pixel images, hosted panoramas — with how a chat line is marked to animate and the render-pipeline lessons for any new render mixin or ticker
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# vetsmod Rendering System

Package: [org.wynnvets.rendering](../src/client/java/org/wynnvets/rendering/). It holds drawing code with no subsystem of its own; each class's Javadoc owns its behaviour. Render code that belongs to a subsystem is documented with it: the anni zone lines, outlines, boss bar and scroll marker in [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md), the vets laurels in [vetsmod_laurels.md](vetsmod_laurels.md), retro's screens and HUD in [vetsmod_retro.md](vetsmod_retro.md).

## 1. Territory subpackage

`/wv line <alias>` toggles the boundary of one guild territory. [TerritoryLineManager](../src/client/java/org/wynnvets/rendering/territory/TerritoryLineManager.java) holds the aliases, which lines are on (never saved) and the territories' bounds, read from Wynncraft's API the first time a line is turned on. [TerritoryLineRenderer](../src/client/java/org/wynnvets/rendering/territory/TerritoryLineRenderer.java) draws the cage with Minecraft's `Gizmos`, green from inside and red from outside. Both are adapted from Avicia's avomod2 and credit it.

## 2. Nametag subpackage

[NametagAnimator](../src/client/java/org/wynnvets/rendering/nametag/NametagAnimator.java) recolours the username in a supporter's nametag with a moving gradient. It is called each frame from `NametagMixin`, which decides whether the player gets it, and at which of its two hooks so that wynnmod's badge survives ([vetsmod_mixins.md](vetsmod_mixins.md)).

## 3. Colors subpackage

| Class | What it holds |
|---|---|
| [AnimatedGradientSequence](../src/client/java/org/wynnvets/rendering/colors/AnimatedGradientSequence.java) | The moving gradient over a chat line's marked characters (§4) |
| [GradientTextBuilder](../src/client/java/org/wynnvets/rendering/colors/GradientTextBuilder.java) | Still gradient text, one colour per character |
| [ColorMath](../src/client/java/org/wynnvets/rendering/colors/ColorMath.java) | Arithmetic on one colour, the mod's RGB interpolation included. It does not clamp |
| [Recolours](../src/client/java/org/wynnvets/rendering/colors/Recolours.java) | Recolours of a whole image, as operators for `Pixels.apply`. They clamp and keep alpha |
| [ShaderColorPalette](../src/client/java/org/wynnvets/rendering/colors/ShaderColorPalette.java) | RGB text colours, with the sentinels Wynncraft's pack shader animates |
| [VanillaGuiColors](../src/client/java/org/wynnvets/rendering/colors/VanillaGuiColors.java) | Vanilla's container colours, as opaque ARGB |

## 4. Marker-colour handoff pattern

A chat line animates without its builder knowing about the render loop:

1. **Mark.** The builder gives the characters to animate the colour `AnimatedGradientSequence.MARKER_COLOR`, or `GREY_MARKER_COLOR` for the grey pair. Both are sentinels no real text uses.
2. **Replace.** `AnimatedChatMixin` wraps every line added to chat in an `AnimatedGradientSequence`, which swaps each marker for the current colour as the line is drawn, every frame.

The colours are always `AnimatedGradientSequence`'s `effective*` defaults.

## 5. Image and panorama subpackages

[`rendering/image`](../src/client/java/org/wynnvets/rendering/image/) is plain `int` ARGB images, so what draws on them is tested without a client: `Pixels` and `Rect`, `PixelDrawing` (fill, edge, outline, nine-slice, stack) and `PngCodec`, the only one that touches Minecraft's `NativeImage`. Retro's generator is the main user, but nothing here imports `retro`.

[`rendering/panorama`](../src/client/java/org/wynnvets/rendering/panorama/) is the two main-menu panoramas hosted on i.wynnvets.org: `HostedPanorama` pins the faces, `PanoramaDownloads` fetches and checks them, `HostedCubeMapTexture` is a cube map made from them. [vetsmod_extras.md](vetsmod_extras.md) covers Vetlas and [vetsmod_retro.md](vetsmod_retro.md) §3 Old Detlas.

## 6. Render-pipeline lessons

They apply to any new render mixin or per-tick render component. Mixin-authoring constraints and per-mixin injection points live in [vetsmod_mixins.md](vetsmod_mixins.md); Wynntils-side API behaviour lives in [project_wynntils.md](project_wynntils.md).

1. **Wynncraft's resource pack overrides specific vanilla sprites.** If a vanilla render component is unexpectedly invisible, blame the pack first. `boss_bar/pink_background.png` is fully transparent, so a PINK/PROGRESS bar renders as a text-only HUD strip: never use PINK for a boss bar. PURPLE, RED, YELLOW and GREEN are in use and draw; BLUE and WHITE are untested against the pack. Wynncraft blanks most of the HUD's sprites too (hearts, food, armour, air, the experience and jump bars); retro's pack restores the ones its HUD draws, but only while it is live ([vetsmod_retro.md](vetsmod_retro.md) §6).

2. **Ask a ticker's flag, not its gate.** `AnniOutlineTicker.isOutlineSuppressionActive()` and `AnniAggressiveTicker.isAggressiveActive()` are `volatile` booleans a render mixin can read cheaply. Give a new ticker a flag of its own, and choose how it fails, because these two differ. `AnniAggressiveTicker.tick` fails *closed*: its catch clears the flag. `AnniOutlineTicker.tick` fails *stale*: only `Subsystem` catches what it throws, which leaves the flag as it was, so a tick that throws while the gate is open leaves the mixins believing anni rendering is still on. `AnniOutlineTicker` goes on ticking when its `Subsystem` is off, since nametag colours read its flag too and its glows have to come off. `AnniAggressiveTicker` does not, so its flag also asks that the part is on; give a new ticker the same.

3. **`Gizmos.circle` exists,** and the anni zone lines use it. Their discs have no height of their own, so each ring's Y is snapped to multiples of `Y_STEP`, which keeps the stack still as the player moves. `Gizmos` also has `cuboid`, `line`, `arrow`, `rect`, `point` and `billboardText`, with variants over a block or a mob.

4. **Register a Wynntils map data provider once.** `Services.MapData.registerBuiltInProvider` adds another change callback at every call, so call it from `VetsmodClient.onClientStarted()`, never from a snapshot listener or a reconnect handler, and let `getFeatures()` return nothing while the marker is hidden. `ScrollSpotMarkerProvider.register()` guards the call with a static flag, which also keeps its snapshot listener from being added twice. It then primes itself from the latest snapshot, because the next push may be long in coming. Return features through the base class's `reuseFeatures`: Wynntils caches a feature's attributes by object identity, so a new object every frame is worked out anew every frame. Run what the provider's own methods do through a `Subsystem`: an error thrown in them makes Wynntils switch off its world markers and the player's minimap overlay, not just yours.

5. **A marker brings a beacon beam unless told not to.** Wynntils' `WorldMarkersFeature` draws one for every location whose attributes set `hasMarker`, in the marker options' beacon colour. Leaving the colour out means red, not no beam; `CustomColor.NONE` means no beam. The colour's own alpha counts, scaled down as the marker fades with distance.
