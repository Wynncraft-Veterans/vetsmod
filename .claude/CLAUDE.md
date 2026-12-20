# vetsmod

Fabric client mod for the Wynncraft "Returners" veterans guild community. Requires Wynntils (hard dependency, not bundled — users install separately).

## Key facts

- **Mod ID:** `vetsmod` | **Version:** see `gradle.properties` (`mod_version`) | **MC:** 26.4.x on this branch (`26.4`), compiled against 26.4.1; `1.21.11` is the release branch | **Java:** 25
- **Wynntils dependency:** compiled against `v5.0.0-beta.4-fabric` from Modrinth (`compileOnly`, plus `localRuntime` for dev runs), but not tied to it: any Wynntils for 26.4 should work. See [Versions on 26.4](#versions-on-264).
- Most client code lives under `src/client/`. `src/main/` holds a tiny server stub plus `org.wynnvets.logging.VetsLogger` (shared by both sides), and the client assets, which sit there so they resolve from the main source set: the mod icon, the laurel sheet, the retro pack's own models and textures under `models/{item,block}/retro` and `textures/{item,block}/retro`, and the emotes' Noto Emoji sheets and fonts (`textures/font/emoji/0.png` to `7.png`, `font/emoji.json`, `emote_pending.json` and the font's licence `OFL.txt`; their tables, `emoji.tsv` and `emotes.tsv`, sit under `src/client/resources/`). Art that only retro's rules draw (the Vanilla Tweaks art) sits outside `assets/`, under `src/client/resources/retro/`, so Fabric never loads it as a pack. The jar holds no panoramas: vetsmod's two main-menu panoramas (Old Detlas for retro, Vetlas for `/wv extras panorama`, 12 PNGs, about 10.3 MB) are hosted on i.wynnvets.org and downloaded only when wanted, into `vetsmod/panoramas/<set>/<hash>/` in the game folder, each face checked against a pinned size and SHA-256; the jar is about 2.0 MB (1.97 MB for 1.3.0), about 150 KB of it the emote assets: the eight sheets (99 KB) and `emoji.tsv` (45 KB compressed).
- JUnit 5 harness under `src/test/java/`. Run via `./gradlew test` (also runs with `./gradlew build`). This bullet is the single owner of how the harness works — no other doc restates it, and none of them carries a file count. The rules:
  - **Not gated on imports.** `build.gradle` deliberately puts the client compile classpath on the test source set, so tests build real `Component`/`Style`/`HoverEvent` objects. There is no rule against a subject importing `net.minecraft`.
  - **Cannot boot Minecraft**, and Wynntils is `compileOnly` so it is absent at test runtime. A class is testable exactly as far as its *exercised path* stays out of both.
  - **Imports are free, static initializers are not.** Java resolves `invokestatic` lazily, so an unexecuted method body referencing Wynntils costs nothing — but touching a class runs its `<clinit>`, and a static field that constructs an MC or Wynntils object fails there. `config/LegacyItemStyle` (a Wynntils `Texture[]`) is untouchable for this reason, as is `mwe/anni/outline/AnniOutlineRegistry` (a `CustomColor`, both in `<clinit>` and in `ownPartyEntry`). Walk a target's static fields before assuming it loads. The converse is worth knowing too: `mwe/anni/outline/AnniOutlinePalette` is perfectly testable because it declares no fields at all — an earlier refactor moved its one constant, a `CustomColor`, into the registry to get that.
  - **Seams are visibility-only.** Widening `private` to package-private for a test is fine; `public` is not, and neither is a structural change. Mark every one with a comment on the line directly above the declaration, below any Javadoc: `// Package-private for unit tests. See FooTest.`
  - **Spotless and `-Xdoclint:reference/private` cover `src/test/java` too.** Run `./gradlew spotlessApply` before staging, and fully qualify cross-package `{@link}`s with a label.

## Versions on 26.4

Anything made for 26.4 will probably work, so `fabric.mod.json` leaves the gating to Minecraft. `~26.4` takes every 26.4.x, and Wynntils and Fabric API are `*`, since a build of either that runs on 26.4 is already from the right series. Fabric Loader and Java are the lowest that work: Loader 0.20.0 is what Fabric API's 26.4 builds ask for, and Java 25 is what Minecraft asks for.

**vetsmod targets what Wynntils targets.** The Minecraft and Fabric API versions in `gradle.properties` are the ones in the compiled Wynntils tag's `gradle.properties` (`minecraft_version`, `fabric_version`), and vetsmod should run on every Minecraft that tag accepts (`fabric_minecraft_version_range`), unless that is non-trivial. At `v5.0.0-beta.4` that is Minecraft 26.4.1 and Fabric API 0.169.5+26.4.1, accepting 26.4 and 26.4.1; `~26.4` covers both. When the accepted range has more than one version, build against each before calling it supported: `./gradlew build -x deployToPrism -Pminecraft_version=26.4 -Pfabric_api_version=0.169.4+26.4` checks the older one (Fabric API's own build for that Minecraft).

The Wynntils version in `build.gradle` is only what vetsmod compiles against. A new Wynntils build needs no change there; raise it only for something vetsmod needs, since players may still run an older build. When raising it, or when a new build misbehaves, diff its tag against the compiled one for the APIs listed in [project_wynntils.md](project_wynntils.md), and run the laurels' [bump-time check](vetsmod_laurels.md#6-bump-time-check). Look for events Wynntils no longer posts as well as changed signatures: those still compile. When Minecraft moves, re-check the mixin targets ([vetsmod_mixins.md](vetsmod_mixins.md)).

Everything builds on JDK 25 (`JAVA_HOME`). A `local.gradle` copied from before this branch depends on `remapJar`, which no-remap Loom does not have: depend on `jar`, as `local.gradle.example` now does, and point it at a 26.4 instance, never at a 1.21.11 one.

**Wynntils' own commands do not work beside vetsmod on 5.0.0-beta.1.** Fabric API refuses the argument types Wynntils registers them with, so `/wynntils`, `/compass` and the rest are missing, and the log shows `Invalid argument type: string()` at each login and each tab-completion rebuild (`CommandCompletionSync` is in the trace because it asks for the rebuild). `/wv` is unaffected. It is Wynntils' bug, met by everyone who has Fabric API, which vetsmod requires; Wynntils fixed it in 5.0.0-beta.2 ([#4450](https://github.com/Wynntils/Wynntils/pull/4450)).

**Before vetsmod releases for 26.4:**

- 26.x moved beds and signs to new block textures (`block/<colour>_bed_*`, `block/<wood>_sign` in a new layout), so the 25 Vanilla Tweaks `entity/bed/*` and `entity/signs/*` files were dropped. [`credits.txt`](../src/client/resources/retro/credits.txt) promises unmodified art, so take beds and signs from Vanilla Tweaks' own 26.4 packs where it has them, rather than re-laying out the old files.

## Related repos (same workspace)

The six repos in this workspace make up one auth/chat ecosystem (the seventh sibling, `../Wynntils`, is a read-only reference clone rather than a member). Read each repo's own `.claude/CLAUDE.md` for details; this section is just the wiring map.

- `../temporary-server` — FastAPI Python backend at `wss://api.wynnvets.org/`. Owns the v1 inbound/outbound WebSockets that vetsmod connects to. Validates `/unlock` keys via HTTP introspection against dazebot.
- `../dazebot` — In-house Discord bot. Issues vetsmod auth keys via the `/vetsmod` slash command (DM with `/unlock <key>` body), exposes `POST /api/auth/introspect` for temporary-server to validate keys, owns the `VerifyKey` ORM table.
- `../auth-stack` — Fork of [PicoLimbo](https://github.com/Quozul/PicoLimbo) at `verify.wynnvets.org:25565`. Forwards every chat line on its mini-server to dazebot's `/api/auth/{uuid}/{msg}` for the link-code consumption flow (separate from vetsmod auth — handles the Discord↔Minecraft account *link*, not the vetsmod *unlock*).
- `../vets-anni` — Annihilation-event app at `anni.wynnvets.org` (FastAPI web board + **fishbot**). Owns RSVP, party/role assignment and the MWE snapshots temporary-server polls and pushes to vetsmod over the `anni_*` frames; vetsmod pulls them (`anni_query`) and also receives the `anni_state` push once its outbound socket is authenticated, which it is only for a confirmed member tier ([vetsmod_networking.md](vetsmod_networking.md) §1). See [vetsmod_mwe_anni.md](vetsmod_mwe_anni.md).
- `../vets-deploy` — Docker stack definitions + ops docs for the VPS at `timasca.wynnvets.org`. Where the five above actually run.
- `../Wynntils` — Read-only reference copy of the Wynntils mod source, on `main`. This branch compiles against its tag `v5.0.0-beta.4`, so read that tag. Do not edit.

## Discord bots in this workspace — command prefixes

vetsmod doesn't own a Discord bot, but its in-game chat strings reference Discord commands run on **dazebot** (e.g. the `~vetsmod` link mentioned in `SessionAuthWarning`, `UnlockCommandMixin`, `UnlockManager`). The vets ecosystem runs four Discord bots; the table is duplicated across each bot's repo so the mapping is discoverable from any vantage point:

| Bot | Repo | Prefix |
|-----|------|--------|
| **dazebot** | `../dazebot` | `~` |
| nazbot | `../temporary-server` | `!` |
| fishbot | `../vets-anni` | `\` |
| dynobot | (third-party, no repo) | `?` |

### In-game chat string convention

In any user-facing chat string emitted from vetsmod (i.e. anything sent via `ChatUtils.sendLocalMessage` / `Component.literal` that the player sees in Minecraft chat), refer to the dazebot Discord command as **`~vetsmod`**, not `/vetsmod`. Minecraft treats `/` as the client-command prefix, so showing `/vetsmod` invites the player to type it as a Minecraft client command, which fails locally and is confusing.

- Applies only to **user-facing chat strings** inside Java source (callers of `ChatUtils.sendLocalMessage*` — `UnlockCommandMixin`, `UnlockManager`, `SessionAuthWarning`, etc.).
- Does **not** apply to Javadoc, code comments, this CLAUDE.md, or any documentation describing the Discord command itself — those keep `/vetsmod` (the real Discord slash command).
- Does **not** apply to `/unlock` — that is a real *client-side* command intercepted by `UnlockCommandMixin`, so the slash is correct there.

## Architecture overview

```
VetsmodClient (entry point)
  ├── VetsConfig              JSON config at vetsmod/storage/config.json
  ├── ItemDefinitions         YAML regex patterns (src/client/resources/definitions.yml)
  ├── GuildStateManager       Guild/staff/unlock status; facade over GuildChecker, StaffRankChecker, UnlockManager
  ├── GuildLifecycle          World join, guild updates, disconnect reset; drives SessionAuthWarning, WorldJoinAnnouncer,
  │                           and ReturnersReauth (re-sends the auth frame on a mid-session Returners join)
  ├── V1ApiManager            Dual WebSocket (inbound + outbound) to api.wynnvets.org
  │                           Sends `auth` frame after inbound connect using the stored /unlock key
  ├── OutboundDisplayHandler  Receives WS messages, deduplicates, displays in chat
  ├── QueueStateManager       In-queue state + listeners; fed by QueueDetector (title/world/disconnect/timeout)
  │                           also cleared directly by WynntilsEventListener on native guild chat
  ├── fetcher/polling/ (8)    Seven schedules over six classes, one PollingService lifecycle:
  │                           SupportersPoller 5m, StaffRanksPoller 2m, AnniStampPoller 5m,
  │                           AnniSnapshotPoller 30s (only inside the anni window),
  │                           PolledJsonMap's GUILD_ROSTER + WYNN_ALIASES 5m, and
  │                           LaurelPoller 5m; PolledJson is the HTTP + JSON snapshot poller
  │                           under SupportersPoller, PolledJsonMap and LaurelPoller. AnniZone
  │                           (60s) is a further scheduled fetcher, but lives under mwe/anni/zone/
  ├── CommandRegistry         /wv command tree; CommandCompletionSync keeps its tab completion in
  │                           step with the .requires gates, CommandUsage prints usage lines
  ├── items/                  ItemDefinitions plus LegacyItemHandler, LegacyTooltipRenderer,
  │                           NewFormatRenderer, LegacyEnchantmentRenderer, LegacyScreenshotHandler,
  │                           ScreenshotLatch (its pure press latch), UnderrollDetector (the
  │                           min_rerolls check), LegacyHighlightPainter (the slot highlight
  │                           both draw sites call)
  ├── mwe/anni/               MWE/annihilation subsystem — snapshot cache, boss bar, outlines,
  │                           zone lines, waypoint, RSVP
  ├── distribute/             /wv distribute — Guild Management GUI automation: sends
  │                           `/guild manage`, walks Manage Members / Guild Log, presses
  │                           the send slot. Visible to staff, executable by chief+
  │                           (17 files, 5 sub-packages)
  ├── rendering/              Territory lines, nametag animator, gradient/colour helpers
                              (colors/, with Recolours), plain-ARGB pixel images (image/),
                              the two main-menu panoramas downloaded from i.wynnvets.org
                              (panorama/: HostedPanorama pins them, PanoramaDownloads fetches
                              and checks them, HostedCubeMapTexture draws Vetlas's)
  ├── util/                   Small shared helpers; AtomicFolders writes a folder whole or not
                              at all (the old clients' files and the downloaded panoramas),
                              Digests gives the hex digests their pins are written in
  ├── laurels/                Vets laurels on Wynntils' nametag badge bar: the standings model,
  │                           LaurelBadges (the only class touching Wynntils' badge types),
  │                           LaurelCommands (/wv laurels) and the temporary StreakCrawl;
  │                           see vetsmod_laurels.md
  ├── datamodels/             Guild, User, UserUUID, MembershipSnapshot DTOs
  ├── debug/                  /wv debug tree, DebugConfigManager, diagnostics, dumps;
  │                           debug/anni/, the anni harness (/wv debug tree anni);
  │                           debug/retro/, the retro report (/wv debug tree retro)
  ├── retro/                  /wv retro: Wynncraft in 2013 Minecraft art. RetroModeManager,
  │                           LivePack, WynntilsConfigOverrides (the Wynntils settings it
  │                           switches); retro/manifest/ parses the rule file, retro/rules/
  │                           decides over them (RetroAssetIds spells every generated id);
  │                           retro/pack/ (RetroPackInjector, RetroPackResources, PackFiles)
  │                           inserts a pack above Wynncraft's at each reload, and fetches the
  │                           few 1.7.10/1.8.9/1.9.4 textures it draws from Mojang once
  │                           (OldClients, OldClientFetch); retro/pack/generate/ builds its
  │                           files from those, the player's own game files and the art in
  │                           the jar (BundledArt: the Vanilla Tweaks art) and the downloaded
  │                           Old Detlas panorama (RetroPackInjector.downloaded), one
  │                           GenerationStep each; retro/render/
  │                           draws over the screens while it is live
  │                           (container titles and backgrounds, glass slots, slot values, the
  │                           attack-speed effect, gear box and tome icons, single stacks and
  │                           accessories, the HUD); see vetsmod_retro.md
  ├── extras/                 Easter eggs, one sub-package each, under /wv extras
  │                           (ExtrasCommands, unlisted in /wv help). sudoku/ is the daily
  │                           puzzle in a Wynntils book; panorama/ draws the Vetlas panorama
  │                           (downloaded when the extra is turned on) behind the main menu
  │                           while retro is off; emotes/ is the toggle and command for Noto Emoji
  │                           in vets chat (ExtrasEmotes is the gate every call site asks; the
  │                           table, scanner and drawing are chat/emote/); see vetsmod_extras.md
  ├── WynntilsEventListener   WorldStateEvent, GuildEvent, ChatMessageEvent
  └── Mixins (28)             Chat (4), Legacy items (4), Command (1 — UnlockCommandMixin),
                               Extras (1 — PanoramaRendererMixin),
                               Retro (6 — RetroResourceReloadMixin, RetroHoveredSlotMixin,
                               RetroSlotWidgetMixin, RetroEffectsInInventoryMixin,
                               RetroContainerBackgroundMixin,
                               RetroItemModelResolverMixin),
                               top-level (7 — NametagMixin, CommandSuggestionsMixin,
                               QueueTitleMixin, BossHealthOverlayMixin, EntityGlowingMixin,
                               EntityOutlineColorMixin, and LaurelBarMixin in its own
                               non-required config), accessors (5)
```

## WebSocket protocol

Both connections open only on a Wynncraft join ([vetsmod_networking.md](vetsmod_networking.md) §6), and auto-reconnect (3s) with 30s pings. Registration frame *and* `auth` frame re-sent on each inbound reconnect. The outbound socket sends no `register` frame, and sends its own `auth` frame only once the inbound ack has confirmed a member tier and the outbound `server_info` carried `chat_tiers: "all"`; `staff_online`/`staff_offline`, `anni_state` and the targeted `warning` frame reach only such an authenticated socket, so a player with no key, or tier `other`, receives none of them and gets relayed chat only while the server's `unauth` toggle is on ([vetsmod_networking.md](vetsmod_networking.md) §1).

- **Inbound** `wss://api.wynnvets.org/v1/inbound` — client sends messages; the server's replies come back on it
- **Outbound** `wss://api.wynnvets.org/v1/outbound` — server pushes: relayed chat to every client (to an unauthenticated one only while `unauth` is on), the `server_info` hello to every socket on connect, and the rest only to authenticated sockets

**Control frames** (sent by client) — the four below are the presence/identity set; `/v1/inbound` accepts sixteen in all, adding `rank_change`, the six staff-action frames, the four MWE anni frames and `sudoku_submit`. Full inventory in [server_api_reference.md](server_api_reference.md).
- `register` — presence (uuid, username, tier, and `exact_text: true` from clients that send exact chat text)
- `tablist` — guild tab snapshot for `!list`
- `queue_status` — `{queued, world}`: the sender entering (`true`) or leaving (`false`) a Wynncraft world queue (presence side-channel; orthogonal to the `queue` chat type)
- `auth` — `{type:"auth", key:"<43-char base64url>"}` proves identity. Server replies `{status:"ok", tier, ws_tier, ...}` or `{status:"error", detail:"auth rejected: ..."}`.

**Server → client unsolicited frames:**
- `server_info` — pushed on outbound connect, carries `unauth_enabled` so the mod can choose the right session-warning copy.

**Chat message fields:** `uuid`, `type` (`guild`|`queue`|`waitlist`|`honourary`|`bridge`), `timestamp`, `rank`, `username`, `message`. `queue` carries guild chat originated by a sender stuck in a world queue (the game server drops `/g` while queued); semantically a guild message but routed via the WS so it still reaches the rest of the guild. Inbound dedup is skipped for `queue` since only the queued sender originates it.

**Tier gating:** when authenticated, the mod can only *send* the chat types its tier permits — `guild`-tier sends `guild`+`queue`, `waitlist`/`honourary` only their own type. On the receive side every authenticated member tier receives `guild`, `queue`, `waitlist`, `honourary` and `bridge`, and an authenticated tier `other` receives nothing (bridge included). Unauthenticated sessions get unrestricted access *only* while the server's `unauth` toggle is enabled (see `../../temporary-server/v1_protocol.md` §3). temporary-server filters what a socket receives by that socket's own `auth`: vetsmod authenticates its outbound socket for a confirmed member tier against a server advertising `chat_tiers: "all"` (which gives every member tier every chat type, temporary-server `eacb4da`), so such a viewer receives every chat type, while a player with no key, or tier `other`, stays unauthenticated and receives chat only while `unauth` is on.

### API boundary — vetsmod talks to temporary-server, NOT to dazebot

vetsmod MUST NOT call dazebot directly. All vets-backend interactions go through **temporary-server** at `https://api.wynnvets.org` or the WebSockets `wss://api.wynnvets.org/v1/{inbound,outbound}`. dazebot's `/api/internal/*` endpoints are network-gated to the private `verify` Docker network and would reject a vetsmod client anyway; on top of that, vetsmod `/unlock` keys are per-user bearer tokens, not credentials for hitting dazebot's internal control plane.

When designing a new vetsmod feature that needs data from dazebot, route it through a temporary-server WS frame (`V1ApiManager.sendStaffActionFrame`, `sendInbound`, etc.) — the existing `check_membership` staff-action frame (the full snapshot for confirmed staff, an invite verdict for a non-staff Returners member) is the canonical pattern (vetsmod → `wss://api.wynnvets.org/v1/inbound` → temporary-server forwards to dazebot's `/api/internal/check-snapshot` → ack flows back through the same WebSocket).

In vetsmod-side docs, name the **immediate counterparty** (temporary-server / `api.wynnvets.org`), not the eventual upstream (dazebot). Calling the upstream by name in vetsmod-side docs invites the wrong mental model and the wrong implementation.

Allowed-from-vetsmod surface: anything fronted by `api.wynnvets.org` or `wss://api.wynnvets.org`. NOT allowed: any dazebot host, any `/api/internal/*` path, or any URL that requires being on the vets server network.

## User tiers (brief)

`member` / `waitlist` / `honourary` / `other`. Tier is **resolved server-side** from Discord roles + linked MC account; the mod gets it back in the `auth` frame ack and uses it for the client-side unlock predicates (`GuildStateManager.isUnlocked` and the waitlist/honourary checks that route chat and gate commands) as well as display and warning copy; the server's own tier gate decides what the session may send. Staff status is orthogonal to tier and comes from two signals: `GuildStateManager.isStaff()` — Captain+ by an in-game `/gu rank` probe, in whatever guild last answered it, cached 24 h (a cached `true` is cleared on a guild-left event or a guildless guild check but is not tracked per guild, so `/wv list world` also requires `isReturners()`), a client-side UX gate — and `isConfirmedStaff()`, the server's `is_staff` on the auth ack, which the server does not grant to captains since the 2026-07 restructure and which is the signal that gates `/caution`, `/warn` and `/eject`.

Auth detail (the `/unlock <key>` flow, key persistence, ack routing, `SessionAuthWarning`) is in [vetsmod_guild_system.md](vetsmod_guild_system.md). Wire-level tier gating is in [vetsmod_networking.md §8](vetsmod_networking.md).

## Key Wynntils integration points

```java
WynntilsMod.registerEventListener(this);   // register @SubscribeEvent methods
Models.Guild.getGuildName()
Models.Guild.isInGuild()
Handlers.Command                           // rate-limited queue for /gu stats, /gu rank, /find, /msg; guild manage goes to its front (OutboundCommand)
ChatMessageEvent.Match                     // chat interception (.Edit is unused)
WorldStateEvent                            // world join trigger
StyledText, ComponentUtils, McUtils
McUtils.mc() / .player() / .screen()       // client access; see project_wynntils.md, McUtils
Managers.Connection.getConnectionState()   // on Wynncraft? reached only through ServerConnectionListener.onWynncraft(), which every hook asks (see Off Wynncraft)
```

## Config keys

**User-facing (via `/wv config`):** 30 keys. `VetsConfigSchema.USER_CONFIG_KEYS` order — which is also the order `/wv config` prints them in; tab-completion is alphabetical — is: the nine `legacyItem*` keys (highlighting, enchantment naming, underrolling, gradient colours/opacity, sprite), `printMOTD`, `printANNI`, the 13 `vetsAnni*` keys, `printBridgeMessages`, `printSuccessfulAuth`, `showSupporterGlints`, `colorBlindMode`, `handleSpoilers`, `moreReliableGuildCheck`. Full table in [vetsmod_config.md](vetsmod_config.md). The first-run defaults live in `VetsConfigDefaults`; the build also writes them to the jar's `config.yml` (SnakeYAML, bundled), whose one reader is `/wv config <key> default`.

**Internal — vetsmod auth state:** `vetsAuthKey` (string), `vetsAuthTier` (string), `vetsAuthVerifiedAt` (long). The old system's `vetsWaitlistUnlockTime` / `vetsHonouraryUnlockTime` markers are gone; an old `config.json`'s copies are ignored and dropped at the next save.

**Manager-owned, outside `/wv config`:** `vetsAnniMode` (`AnniModeManager`, behind `/wv anni <mode>`) and `retroTextures` (`RetroModeManager`, behind `/wv retro on|off`, which reloads resources). Each is written only through its manager, because a stored value alone would not take effect. [vetsmod_config.md](vetsmod_config.md) §2 has both. Beside `retroTextures`, `retroWynntilsSnapshot` (internal string) holds the Wynntils settings retro switched and the player's values before, written only by `WynntilsConfigOverrides`, and `retroPartsOff` (internal string) the parts of retro turned off, written only by `RetroModeManager.setPartsOff`. `sudokuProgress` (internal string) holds the `/wv extras sudoku` board, and `extrasPanorama` and `extrasEmotes` (internal booleans) whether `/wv extras panorama` and `/wv extras emotes` are on, each written only by its own command ([vetsmod_extras.md](vetsmod_extras.md)).

## Chat pipeline

`ChatLogMixin` (HEAD of vanilla `ChatComponent.addServerSystemMessage` and `addClientSystemMessage`) runs the rewriter chain in this order: `EncourageUpdateRewriter` → `StaffGuildAlertRewriter` → `StaffChannelMessageRewriter` → `ServerGuildChatRewriter` → `GuildEmoteRewriter` → `SpoilerRewriter`. First match wins and cancels the vanilla call. Spoiler runs **last** on purpose — lines `ServerGuildChatRewriter` and `GuildEmoteRewriter` consume above it (rank remaps, supporters while glints are shown, and, with `/wv extras emotes` on, any vets guild line holding an emote) are already spoiler-processed there, through `MessageBodyFormatter.formatMessageBody`. `EmoteResolveMixin` is not part of this chain: it turns the pending `:name:` segments those rewriters leave into glyphs as vanilla stores the line. `WarningFrameRenderer` (in `chat/`) is not part of this chain: `OutboundDisplayHandler` calls it for server-pushed `warning` frames.

Rank pills are invisible PUA sequences, not images. A codepoint's meaning is **frame-scoped** — `U+E003` is the private-message separator despite sitting in the same `U+E000` block that spells lowercase letters inside a pill — so decode from the frame inward and never map a bare codepoint to a character. Encode and decode through [`PillCodec`](../src/client/java/org/wynnvets/chat/PillCodec.java); the blocks, the four sequences, and the captured-log evidence are in [vetsmod_pua_pills.md](vetsmod_pua_pills.md).

## Off Wynncraft

vetsmod does nothing on any other server or in singleplayer, so nothing another server sends can reach its code. `ServerConnectionListener.onWynncraft()` is the one test. Wynntils' events already fire only on Wynncraft; what runs everywhere asks it: each mixin injector, each Fabric callback, the `/wv` and `/motd` registration (Fabric asks at each login), every poller run (`PollingService.pollOnlyWhile`; a Wynncraft join catches up) and the sockets. `WynncraftGateTripwireTest` fails the build on a mixin injector or Fabric callback that does not, and lists the exempt classes with their reasons. It answers `false` before `CLIENT_STARTED`, so it is safe from anywhere.

Four things still happen elsewhere, none fed by a server: the main-menu panoramas, retro's downloads and reloads (a reload holding another server's pack gets no retro pack), Wynntils' settings being put back, and `UnlockCommandMixin` stopping a key-shaped `/unlock` so the key reaches no other server.

## Guild rank-change alerts

[`RankChangeListener`](../src/client/java/org/wynnvets/listeners/RankChangeListener.java) subscribes to `ChatMessageEvent.Match`, detects Wynncraft's `"X has set Y guild rank from A to B"` broadcast (regex widens Wynntils' `GuildModel.MSG_RANK_CHANGED` to also capture actor + old rank), classifies it as `ban` / `kick` / `mote`, and emits a `rank_change` control frame on `/v1/inbound`. Server-side dispatch and the trust model are documented in [server_api_reference.md](server_api_reference.md) and authoritatively in [`temporary-server/v1_protocol.md` §1.9](../../temporary-server/v1_protocol.md).

## Guild resource distribution

`/wv distribute <name|@selector> <aspects|tomes|emeralds> <count>` automates the Wynncraft Guild Management GUI: from its entry point [`DistributeCommands`](../src/client/java/org/wynnvets/distribute/DistributeCommands.java), the package sends `/guild manage`, navigates to Manage Members or Guild Log, paginates to a player's tile and synthesises the hotbar presses that hand over the resource. Visible to staff (`isStaffOfAnyGuild`), executable by chief+ (`isChiefOfAnyGuild`). Four `@`-selectors — `@random`, `@objectives`, `@graids`, `@split` — pick the recipient set; on an aspects run a `NoAspects` opt-out list filters all of them and refuses a literal-name send to an opted-out member; tomes and emeralds runs never read it.

**Don't retune the tick constants or reroute the menu navigation from the code alone.** Each was chosen against observed server behaviour — `/guild log` being dropped after a menu close, the Members menu refreshing after every send (the presser accepts either a new-container-id reopen or a same-id in-place refresh as proof it landed), a page's `SetSlot` packets crossing a tick boundary, the guild log capping at ~100 entries — and the failure mode when one is wrong is silent. The behaviour-to-code-shape record is [vetsmod_distribute.md §6](vetsmod_distribute.md).

## Item definitions

`src/client/resources/definitions.yml` — 10 sections: `definitions`, `misc_definitions`, `no_lore_legacy`, `new_format_override`, `unenchanted`, `notjunk`, `not_pedestal`, `blocked_screen_titles`, `inventory_suppressors` (all compiled to regex) plus `enchant_excluded_items`, which is a literal-string set of Minecraft item IDs matched by exact equality. Edit this file to add/change item patterns without touching Java; its header comment describes the format and each section. It is standard YAML, read with SnakeYAML: put a pattern that holds a regex backslash in single quotes, because inside double quotes only YAML's own escapes are legal (the build's tests load the real file, so a bad escape fails them). Retro's rule file, `retro.yml`, sits beside it and follows the same conventions; [vetsmod_retro.md](vetsmod_retro.md) owns it.

## Building

```bash
./gradlew build          # produces jar in build/libs/
./gradlew runClient      # launches Minecraft with the mod loaded
./gradlew spotlessApply  # reformat — run before committing any Java change
```

If a gitignored `local.gradle` is present (see `local.gradle.example`), `./gradlew build` is wired via `build.finalizedBy 'deployToPrism'` to also drop `vetsmod-dev.jar` into the developer's PrismLauncher mods folder, scrubbing prior `vetsmod-*.jar` to avoid duplicate-mod-ID load failures. Restart Minecraft to pick up changes — Fabric mods can't hot-reload mixins or registries.

**Sanity-check builds must NOT touch the live mods folder.** If the goal is verifying a change compiles, type-checks, or passes tests — anything short of "the user is actively iterating on the mod in MC right now" — use one of these instead, since the user's Wynntils instance may be in active use and they don't want their session interrupted by a swapped jar:

- `./gradlew build -x deployToPrism` — full build, skips the deploy hook
- `./gradlew compileJava compileClientJava` — compile-only, fastest
- `./gradlew test` — tests are unaffected by the deploy hook

Only use the deploying form (`./gradlew build`) when the user has explicitly asked for an end-to-end build-and-deploy, or is mid-iteration on the mod.

### Mechanical gates

Two gates run on the Java side, both enforced in CI before the build step.

**Format — google-java-format AOSP** (4-space block indent, 8-space continuation, 100 columns) via Spotless, configured in `build.gradle`'s `spotless { }` block and pinned in `gradle.properties`. `./gradlew spotlessApply` rewrites; `spotlessCheck` is wired into `check` and so into `build`, so an unformatted file fails the build. Javadoc *prose* is deliberately exempt (`formatJavadoc(false)`) — blocks re-indent with their declaration but wording, `<p>` placement and hand-built `<pre>`/`<table>` diagrams are left alone. Imports are re-sorted into one ASCII-sorted block with statics first, and unused imports are removed unconditionally.

**Javadoc references — `-Xdoclint:reference/private`.** An unresolvable `{@link}`, `@see`, `{@value}` or `@throws` target, or an `@param` naming a parameter that isn't there, is a compile **error**. Deliberately only the `reference` group: `html` would reject `PillCodec`'s hand-built `<table border="1">` and `missing` would light up most of the repo.

A third gate covers every file, not just Java:

**Leaks — `leakCheck`.** The repo is public, so the build fails if a file git would commit holds a Windows home-folder path or the developer's own account name. Tests and docs use `Steve` and random UUIDs; where a real account is useful, use `Metrafish`, `Holidaze`, `Nazzae`, `Wenweia`, `Salted`, `Jumla` or `Grian`, which the gate always allows. The gate reads the account name from the machine, so it never appears in the repo; on CI only the path rule runs. It is wired into `check`, so `./gradlew build` runs it and `./gradlew test` alone does not, and it does not read commit messages. `build.gradle` says how to give it other words.

Consequences worth knowing before you edit:

- **No import exists only for a Javadoc `{@link}`.** The next rule is why: a cross-package reference is written fully qualified, so an IDE "optimize imports" strips nothing a Javadoc needs. An import that only a `{@link}` uses is a defect to convert: an optimizer that does not read Javadoc strips it, and the reference gate then fails the build.
- **Cross-package Javadoc references are fully qualified with a label** — `{@link org.wynnvets.p.Foo Foo}` — rather than resolved by adding an import. A doc-only import would assert a dependency edge that no code has. Renders identically.
- **Moving or renaming a class breaks every Javadoc reference to it, loudly.** Fix the references as part of the move; there is no sweep afterwards.
- **Every case fold passes `Locale.ROOT`.** A unit test, `LocaleFoldTripwireTest`, fails the build on a bare `toLowerCase()` or `toUpperCase()` anywhere under `src/main/java` or `src/client/java`, comments included. Under a Turkish or Azeri default locale the bare fold turns `I` into a dotless `ı` and `i` into a dotted `İ`.
- **Changing `org.gradle.jvmargs` needs `./gradlew --stop`** or you are testing the old daemon's flags.
- **`git blame` over the reformat.** `.git-blame-ignore-revs` holds the reformat commit, but git only honours it once per clone: `git config blame.ignoreRevsFile .git-blame-ignore-revs`.

## External name-resolution providers

Reliability ladder: `ashcon < wynncraft < playerdb < mojang`.

| Provider | Accuracy | Rate limit |
|---|---|---|
| ashcon | low (frequently stale; answered 429 to every name, real or not, on 2026-10-25) | very permissive |
| PlayerDB | medium | medium-permissive (not unlimited) |
| Wynncraft `/v3/player` | only authoritative for Wynncraft-internal state | shared with the user's other traffic |
| Mojang | source of truth | very restrictive |

**This repo is client-side.** The Mojang rate-limit bucket is shared with whatever else the user has installed (Wynntils, other mods), so the remaining budget is unpredictable. Be conservative — try permissive sources first.

Implementation: [`org.wynnvets.fetcher.lookup.PlayerLookup`](../src/client/java/org/wynnvets/fetcher/lookup/PlayerLookup.java) already does this. Its cascade is `WynncraftProvider → VetsSnapshotProvider → PlayerDbProvider → AshconProvider → MojangServicesProvider → MojangLegacyProvider`, with Mojang as the last resort. Preserve that ordering; do **not** promote Mojang earlier without a strong reason.

The cascade's support types live beside it: `LookupProvider` (one source in the cascade, and whether its definite miss is `authoritative()`: true only for Mojang's two providers), `ProviderOutcome` (a provider's hit, definite miss, abstain or transient miss; an abstention, such as `VetsSnapshotProvider` when it cannot be asked or has no snapshot, says nothing about the name), `LookupResult` (the cascade's outcome: the UUID plus any profile or snapshot the winning provider already fetched, or a `FailureReason`), `FailureReason` (`PLAYER_NOT_FOUND` when a Mojang provider said no such player, which ends the cascade whatever the earlier providers answered, or when at least one provider said so and none could not answer; `ALL_PROVIDERS_TRANSIENT` otherwise: at least one could not answer, or every provider abstained) and `MojangCooldown` (the client-wide back-off for the legacy Mojang host after a 429, which `MojangLegacyProvider` honours by skipping itself).

When a permissive provider returns a player record, treat its `username` field as potentially stale (we've observed PlayerDB and ashcon both returning old names long after Mojang has the rename live). If you need to write a name to a long-lived cache, confirm against Mojang first; if that fails, skip the cache write rather than persisting a known-stale value.
