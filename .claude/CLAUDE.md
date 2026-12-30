# vetsmod

Fabric client mod for the Wynncraft "Returners" veterans guild community. Requires Wynntils (hard dependency, not bundled — users install separately).

[MEMORY.md](MEMORY.md) indexes the docs, one per subsystem; [project_vetsmod.md](project_vetsmod.md) maps the packages. This file holds the rules and gotchas that apply everywhere.

## Key facts

- **Mod ID:** `vetsmod` | **Version:** see `gradle.properties` (`mod_version`) | **MC:** 26.4.x on this branch (`26.4.1`), compiled against 26.4.1; `1.21.11` is the release branch | **Java:** 25
- **Wynntils dependency:** compiled against `v5.0.0-beta.6-fabric` from Modrinth, which is also the oldest it runs with; newer ones should work. See [Versions on 26.4](#versions-on-264).
- **Source sets:** nearly all code is under `src/client/`. `src/main/` holds a small server stub, `org.wynnvets.logging.VetsLogger` (shared by both sides) and the assets Minecraft loads (`assets/vetsmod/`). The data files the code reads itself (`definitions.yml`, `retro.yml`, the emote tables) are under `src/client/resources/`, as is the art only retro's rules draw (`retro/`), which stays outside `assets/` so Fabric never loads it as a pack. `src/wynntilsStubs/` is temporary and compile-only: it is never in the jar ([Versions on 26.4](#versions-on-264)). <!-- PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete the sentence about src/wynntilsStubs. -->
- JUnit 5 harness under `src/test/java/`. Run via `./gradlew test` (also runs with `./gradlew build`). This bullet owns how the harness works; [vetsmod_tests.md](vetsmod_tests.md) describes the suites. The rules:
  - **Not gated on imports.** `build.gradle` puts the client classpath, Minecraft and Wynntils included, on the test source set, so tests build real `Component`/`Style`/`HoverEvent` objects, and a subject may import either.
  - **Nothing is started.** Many Minecraft and Wynntils classes work in a test (`CustomColor`, `Texture`, `StyledText`), but anything that needs a bootstrap fails: Minecraft's registries and client, and Wynntils' `Models`. A class is testable exactly as far as its *exercised path* stays out of those.
  - **Static initializers count.** Java resolves `invokestatic` lazily, so a method body that never runs costs nothing, but touching a class runs its `<clinit>`. Walk a target's static fields before assuming it loads.
  - **Seams are visibility-only.** Widening `private` to package-private for a test is fine; `public` is not, and neither is a structural change. Mark every one with a comment on the line directly above the declaration, below any Javadoc: `// Package-private for unit tests. See FooTest.`
  - **Spotless and `-Xdoclint:reference/private` cover `src/test/java` too.**

## Versions on 26.4

Anything made for 26.4 will probably work, so `fabric.mod.json` leaves most of the gating to Minecraft. `~26.4` takes every 26.4.x, and Fabric API is `*`, since a build of it that runs on 26.4 is already from the right series. Wynntils is `>=5.0.0-beta.6`: that beta replaced the marker API with the map data one the scroll waypoint is built on, and with an older one the player should get Fabric Loader's message, not a vetsmod with parts switched off. There is no maximum: a newer one that breaks something costs the player only that part ([When Wynntils breaks something](#when-wynntils-breaks-something)). Fabric Loader and Java are the lowest that work: Loader 0.20.1 is what Wynntils asks for, and Java 25 is what Minecraft asks for.

**vetsmod targets what Wynntils targets.** The Minecraft and Fabric API versions in `gradle.properties` are the ones in the compiled Wynntils tag's `gradle.properties` (`minecraft_version`, `fabric_version`), and vetsmod should run on every Minecraft that tag accepts (`fabric_minecraft_version_range`), unless that is non-trivial. At `v5.0.0-beta.6` that is Minecraft 26.4.1 and Fabric API 0.169.5+26.4.1, accepting 26.4 and 26.4.1. When the accepted range has more than one version, build against each before calling it supported: `./gradlew build -x deployToPrism -Pminecraft_version=26.4 -Pfabric_api_version=0.169.4+26.4` checks the older one (Fabric API's own build for that Minecraft).

The Wynntils version in `build.gradle` is only what vetsmod compiles against. Raise it only for something vetsmod needs, since players may still run an older build, and raise the minimum in `fabric.mod.json` with it when vetsmod starts using something older builds lack. When raising it, or when a new build misbehaves, diff its tag against the compiled one for the APIs listed in [project_wynntils.md](project_wynntils.md), and run the laurels' [bump-time check](vetsmod_laurels.md#6-bump-time-check). Look for events Wynntils no longer posts as well as changed signatures: those still compile. When Minecraft moves, re-check the mixin targets ([vetsmod_mixins.md](vetsmod_mixins.md)).

<!-- BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete this paragraph. -->
**Wynntils renamed some of what vetsmod uses after beta.7, and vetsmod takes both names.** It still compiles against beta.6. Whatever is there only for that is in a block marked `PATCH(wynntils-beta7-compat)` with a TODO, and [project_wynntils.md](project_wynntils.md#names-that-changed-after-beta7) lists the names and how each is handled. Once 5.0.0-beta.8 is the minimum, raise the version in `build.gradle` and `fabric.mod.json`, `grep -rn wynntils-beta7-compat .`, which finds the docs' parts too, and do what each TODO says. `spotlessApply` then drops the imports left over.
<!-- END PATCH(wynntils-beta7-compat) -->

<!-- BEGIN PATCH(wynntils-beta-watch): TODO: delete this paragraph with the last wynntils-beta-watch-* block. -->
What Wynntils is likely to change next is in [project_wynntils.md](project_wynntils.md#open-pull-requests-to-watch). Some of it has a check that logs a warning when it lands, in a block marked `PATCH(wynntils-beta-watch-<number>)`.
<!-- END PATCH(wynntils-beta-watch) -->

Everything builds on JDK 25 (`JAVA_HOME`). A `local.gradle` made for the `1.21.11` branch depends on `remapJar`, which no-remap Loom does not have: depend on `jar`, as `local.gradle.example` does, and point it at a 26.4 instance, never at a 1.21.11 one.

**Before vetsmod releases for 26.4:**

- 26.x moved beds and signs to new block textures (`block/<colour>_bed_*`, `block/<wood>_sign` in a new layout), so the 25 Vanilla Tweaks `entity/bed/*` and `entity/signs/*` files were dropped. [`credits.txt`](../src/client/resources/retro/credits.txt) promises unmodified art, so take beds and signs from Vanilla Tweaks' own 26.4 packs where it has them, rather than re-laying out the old files.

## Related repos (same workspace)

vetsmod is one of six repos in an auth/chat ecosystem, all siblings of this one. [project_overview.md](project_overview.md) has what each does, where it runs and the flows that cross them; each repo's own `.claude/CLAUDE.md` has its details.

- `../temporary-server` — the backend at `api.wynnvets.org`, and the only one vetsmod talks to (below).
- `../dazebot` — Discord bot; issues vetsmod's keys through `/vetsmod`.
- `../auth-stack` — the account-linking server at `verify.wynnvets.org:25565`.
- `../vets-anni` — annihilation web board and fishbot; its data reaches vetsmod through temporary-server.
- `../vets-deploy` — the Docker stacks the others run in.
- `../Wynntils` — read-only clone of Wynntils, not one of the six. Do not edit. This branch compiles against its tag `v5.0.0-beta.6`, so read that tag, whatever is checked out.

### API boundary — vetsmod talks to temporary-server, NOT to dazebot

vetsmod MUST NOT call dazebot directly. All vets-backend interactions go through **temporary-server**, at `https://api.wynnvets.org` or the WebSockets `wss://api.wynnvets.org/v1/{inbound,outbound}`. Not allowed: any dazebot host, any `/api/internal/*` path, or any URL that requires being on the vets server network. dazebot's internal endpoints are on a private Docker network and would reject a client, and a `/unlock` key is a per-user bearer token, not a credential for them.

A feature that needs data from dazebot goes through a temporary-server WebSocket frame. The `check_membership` staff-action frame (`V1ApiManager.sendStaffActionFrame`) is the pattern to copy: temporary-server forwards it, and the ack comes back on the same socket.

In vetsmod-side docs, name the **immediate counterparty** (temporary-server / `api.wynnvets.org`), not the eventual upstream (dazebot), which invites the wrong implementation.

## Discord bots in this workspace — command prefixes

vetsmod doesn't own a Discord bot, but its chat strings name Discord commands. The vets ecosystem runs four bots; the table is duplicated across each bot's repo so the mapping is discoverable from any vantage point:

| Bot | Repo | Prefix |
|-----|------|--------|
| **dazebot** | `../dazebot` | `~` |
| nazbot | `../temporary-server` | `!` |
| fishbot | `../vets-anni` | `\` |
| dynobot | (third-party, no repo) | `?` |

### In-game chat string convention

In any chat string the player sees in Minecraft, refer to the dazebot command as **`~vetsmod`**, not `/vetsmod`: Minecraft treats `/` as the command prefix, so showing `/vetsmod` invites the player to type it in game, where it fails.

Javadoc, comments and docs keep `/vetsmod`, the real Discord slash command. `/unlock` keeps its slash everywhere, since it is typed in game.

Call a part of vetsmod what [`Subsystem`](../src/client/java/org/wynnvets/subsystem/Subsystem.java) calls it: vets chat is "the bridge". Where a message is about the part itself, use its `displayName()`.

## Cross-cutting gotchas

- **Staff has two signals.** `GuildStateManager.isStaff()` is a cached `/gu rank` answer for whatever guild the player was in, and gates convenience only. `isConfirmedStaff()` is the server's own answer on the auth ack, and gates the high-trust actions (`/caution`, `/warn`, `/eject`). Tiers and gates are in [vetsmod_guild_system.md](vetsmod_guild_system.md), and what each command checks in [vetsmod_commands.md](vetsmod_commands.md).
- **`vetsAnniMode`, `retroTextures` and `enabled` are written only through their managers** (`AnniModeManager`, `RetroModeManager`, `VetsmodSwitch`), because a stored value alone does not take effect. The other `retro*` keys, `sudokuProgress` and `extrasPanorama` each have one writer too ([vetsmod_config.md](vetsmod_config.md)).
- **The chat rewriter order is load-bearing**, and `SpoilerRewriter` runs last ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md)).
- **A private-use codepoint's meaning depends on its frame.** Rank pills are invisible PUA sequences: decode from the frame inward, never map a bare codepoint to a character, and go through [`PillCodec`](../src/client/java/org/wynnvets/chat/PillCodec.java) ([vetsmod_pua_pills.md](vetsmod_pua_pills.md)). vetsmod's own ranges are U+F000–U+F5FF (emote glyphs, display only; rules in [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §11) and U+F600–U+F850 (spoilers, which travel in chat text). Don't use private-use codepoints outside them without checking that nothing reads them by value, since code that reads chat text ignores fonts, and never use planes 15 and 16, which Arethusa and Wynncraft's spacing glyphs fill.
- **Don't retune `/wv distribute`'s tick constants or reroute its menu navigation from the code alone.** Each was chosen against observed server behaviour, and a wrong one fails silently. [vetsmod_distribute.md §6](vetsmod_distribute.md) records which behaviour each answers.

## Off Wynncraft

vetsmod does nothing on any other server or in singleplayer, so nothing another server sends can reach its code. Nor does it do anything anywhere while its `enabled` setting is off ([`VetsmodSwitch`](../src/client/java/org/wynnvets/VetsmodSwitch.java)), whatever the player's tier, except take the `/wv config enabled true` that turns it back on. `ServerConnectionListener.enabledOnWynncraft()`, turned on and on Wynncraft, is the one test. What could act asks it: each mixin injector, each Fabric callback, each subscriber to Wynntils' events (they fire only on Wynncraft, but reach vetsmod while it is off), every poller run (`PollingService.pollOnlyWhile`; a Wynncraft join catches up) and the sockets. `WynncraftGateTripwireTest` fails the build on a mixin injector, Fabric callback or Wynntils subscriber that does not, and lists the exempt classes with their reasons. It answers `false` before `CLIENT_STARTED`, so it is safe from anywhere.

`onWynncraft()` is the connection alone, whatever the switch says. Only what must tell the two apart asks it: the switch itself, retro's check for another server's pack, and the `/wv` and `/motd` registration. Fabric asks for those at each login, and a Wynncraft login gets them while vetsmod is off too, with every command refused but `/wv config` (`CommandRegistry`). So does any login once `Subsystem.CORE` has broken.

Four things still happen elsewhere, none fed by a server: the main-menu panoramas, retro's downloads and reloads (a reload holding another server's pack gets no retro pack), Wynntils' settings being put back, and `UnlockCommandMixin` stopping a key-shaped `/unlock` so the key reaches no other server. While vetsmod is off only the putting back is left: the others ask `VetsmodSwitch.isEnabled()`, retro through `RetroModeManager.isActive()`.

Turning vetsmod off or on at run time does what leaving or joining Wynncraft does (`ServerConnectionListener.stop()` and `start()`), so a hook that asks the test needs nothing more for it. Work already under way asks again before it acts: the `/v` and `/find` dispatch thread before each send (`DispatchCoordinator.stopped()`), the party report's heartbeat at each capture. A request already in flight, such as a `/wv` lookup, can still print its answer.

## When Wynntils breaks something

Players update Wynntils on their own, and a class or method it removes throws a `LinkageError`, which `catch (Exception)` misses and which would end the game. So **every mixin injector, Fabric callback, Wynntils subscriber, startup step and queued game-thread task that uses Wynntils runs its body through its part of [`Subsystem`](../src/client/java/org/wynnvets/subsystem/Subsystem.java)**, whose Javadoc says which method is for what. The part that breaks switches off, the player is told to update, and the rest goes on ([project_vetsmod.md](project_vetsmod.md#when-a-part-breaks)).

- **Pass a lambda, `() -> Foo.register()`, never `Foo::register`.** The Javadoc says why, and which Wynntils types the lambda may not return or capture. `SubsystemTripwireTest` fails the build on a breach, and on a hook with no guard.
- **Keep the game's own code outside the guard,** such as a mixin's `original.call(...)`, or its exceptions are swallowed too.
- **A flag that others read must also ask that its part is on,** or it stays as the last tick left it.

## Building

```bash
./gradlew build          # produces jar in build/libs/
./gradlew runClient      # launches Minecraft with the mod loaded
./gradlew spotlessApply  # reformat — run before committing any Java change
```

If a gitignored `local.gradle` is present (see `local.gradle.example`), `./gradlew build` also drops `vetsmod-dev.jar` into the developer's PrismLauncher mods folder (`deployToPrism`). Restart Minecraft to pick up changes — Fabric mods can't hot-reload mixins or registries.

**Sanity-check builds must NOT touch the live mods folder.** If the goal is verifying a change compiles, type-checks, or passes tests — anything short of "the user is actively iterating on the mod in MC right now" — use one of these instead, since the user's Wynntils instance may be in active use and they don't want their session interrupted by a swapped jar:

- `./gradlew build -x deployToPrism` — full build, skips the deploy hook
- `./gradlew compileJava compileClientJava` — compile-only, fastest
- `./gradlew test` — tests are unaffected by the deploy hook

Only use the deploying form (`./gradlew build`) when the user has explicitly asked for an end-to-end build-and-deploy, or is mid-iteration on the mod.

### Mechanical gates

Three gates run in `./gradlew build` and in CI.

**Format — google-java-format AOSP** (4-space block indent, 8-space continuation, 100 columns) via Spotless, pinned in `gradle.properties`. `./gradlew spotlessApply` rewrites; an unformatted file fails `check`, and so `build`. Javadoc *prose* is exempt (`formatJavadoc(false)`): blocks re-indent with their declaration, but wording, wrapping and hand-built `<pre>`/`<table>` diagrams are left alone, so wrap it yourself. Imports are sorted into one ASCII block with statics first, and unused ones removed.

**Javadoc references — `-Xdoclint:reference/private`.** An unresolvable `{@link}`, `@see`, `{@value}` or `@throws` target, or an `@param` naming a parameter that isn't there, is a compile **error**.

**Leaks — `leakCheck`.** The repo is public, so the build fails if a file git would commit holds a Windows home-folder path or the developer's own account name. The gate always allows the real players listed under [Example names](#example-names). It reads the account name from the machine, so it never appears in the repo; on CI only the path rule runs. `./gradlew test` alone does not run it, and it does not read commit messages. `build.gradle` says how to give it other words.

Consequences worth knowing before you edit:

- **Cross-package Javadoc references are fully qualified with a label** — `{@link org.wynnvets.p.Foo Foo}` — never resolved by adding an import. An import that only a Javadoc uses asserts a dependency no code has, and an import optimizer strips it, which then fails the reference gate.
- **Moving or renaming a class breaks every Javadoc reference to it, loudly.** Fix the references as part of the move.
- **Every case fold passes `Locale.ROOT`.** `LocaleFoldTripwireTest` fails the build on a bare `toLowerCase()` or `toUpperCase()` anywhere under `src/main/java` or `src/client/java`, comments included. Under a Turkish or Azeri default locale the bare fold turns `I` into a dotless `ı` and `i` into a dotted `İ`.
- **Changing `org.gradle.jvmargs` needs `./gradlew --stop`** or you are testing the old daemon's flags.
- **`git blame` over the reformat.** `.git-blame-ignore-revs` holds the reformat commit, but each clone has to be told once: `git config blame.ignoreRevsFile .git-blame-ignore-revs`.

## Example names

Tests, docs and code examples take their names from this list:

| For | Use |
|---|---|
| A made-up player (the default) | `Steve`, `Alex`, `Zuri`, `Sunny`, `Noor`, `Makena`, `Kai`, `Efe`, `Ari`, with random UUIDs |
| A real player in VETS, where a real account is useful | `Wenweia`, `Nazzae`, `Metrafish`, `Holidaze` |
| A real player outside VETS | `Grian`, `Salted`, `Jumla` |
| Our guild | Returners [VETS] |
| Another guild | Wynncraft [WYNN], WynnContentTeam [WCT] or Team CM [TCM] |

- A player's former name is `Old` and the name: `OldSteve`.
- Another name is fine where its spelling is the point (`Ironclad` for its capital I, a 16-character name), or where it says which case an entry stands for (`Offline`, `Broken`).
- `Nobody` [NONE] is a real system guild, the owner of a territory that has none at the start of a season. Use it only for that, never for an unknown player.

## External name-resolution providers

Reliability ladder: `ashcon < wynncraft < playerdb < mojang`.

| Provider | Accuracy | Rate limit |
|---|---|---|
| ashcon | low (frequently stale; answered 429 to every name, real or not, on 2026-10-25) | very permissive |
| PlayerDB | medium | medium-permissive (not unlimited) |
| Wynncraft `/v3/player` | only authoritative for Wynncraft-internal state | shared with the user's other traffic |
| Mojang | source of truth | very restrictive |

**This repo is client-side.** The Mojang rate-limit bucket is shared with whatever else the user has installed (Wynntils, other mods), so the remaining budget is unpredictable. Be conservative — try permissive sources first.

[`PlayerLookup`](../src/client/java/org/wynnvets/fetcher/lookup/PlayerLookup.java) already does this: Wynncraft → the vets snapshot → PlayerDB → Ashcon → Mojang Services → Mojang legacy. Preserve that ordering; do **not** promote Mojang earlier without a strong reason. Its Javadoc says how hits, misses and abstentions combine into the result. **With a UUID in hand, don't run the cascade on the name**: `WynncraftProvider.requestProfile` gives the profile, with the name Wynncraft has now, in one request.

When a permissive provider returns a player record, treat its `username` field as potentially stale (PlayerDB and ashcon have both returned old names long after Mojang had the rename live). If you need to write a name to a long-lived cache, confirm against Mojang first; if that fails, skip the cache write rather than persisting a known-stale value.
