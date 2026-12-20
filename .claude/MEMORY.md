# Memory Index

## Project overviews
- [Project Overview](project_overview.md) — 6-repo Wynncraft Veterans ecosystem: vetsmod, temporary-server, dazebot, auth-stack, vets-deploy, vets-anni
- [User Profile](user_profile.md) — Developer maintaining the full ecosystem

## vetsmod (Fabric client mod — Java)
- [vetsmod Architecture](project_vetsmod.md) — Entry points, package map, WebSocket protocol, user tiers, Wynntils integration summary
- [Chat Pipeline](vetsmod_chat_pipeline.md) — ChatLogMixin hook, rewriter chain (6 rewriters), dispatcher (staff fanout + /find), OutboundDisplayHandler, PillFormatter, SpoilerCodec, state/caches
- [Commands Reference](vetsmod_commands.md) — Index of the command surface: the /wv tree and root /motd, the intercepted chat commands (/unlock and GuildChatDispatcher's prefixes: /g, /wg, /v, /a, /encourage, /wv check, the caution family, /gu and /guild invite), the dump key and click buttons; gates, handlers, bugs
- [Guild / Unlock / Staff-Rank System](vetsmod_guild_system.md) — GuildStateManager facade, GuildLifecycle (world join, disconnect reset), GuildChecker (3-day cache), StaffRankChecker (24h cache), UnlockManager (bearer-key auth, replaces SHA-256), SessionAuthWarning
- [Config Reference](vetsmod_config.md) — All config keys (internal + user-facing) including new vetsAuth* fields, defaults, validation, persistence format
- [Networking (WebSocket + Fetchers + Polling)](vetsmod_networking.md) — V1ApiManager (incl. sendAuth; frame builders in V1Frames; auth-ack routing in InboundAckRouter), WsClient reconnection/ping, on-demand HTTP fetchers, polling services
- [Legacy Items System](project_legacy_items.md) — 10-branch detection cascade, 12-branch tooltip rewriter, YAML definitions, mixins, config, edge cases
- [Mixins Reference](vetsmod_mixins.md) — All 28 registered entries (23 mixins + 5 accessors) across two configs: target class, inject point, purpose, rationale (UnlockCommandMixin intercepts `/unlock <key>`; QueueTitleMixin/CommandSuggestionsMixin handle queue UX)
- [Queue subsystem](project_vetsmod.md) — `org.wynnvets.queue` package + how the `queue` chat type routes guild messages while the game server drops `/g`. Covered by that doc's `org.wynnvets.queue` bullet; it carries no headings, so there is no anchor to link.
- [Vets Laurels](vetsmod_laurels.md) — The top-3 laurels drawn on Wynntils' nametag badge bar: LaurelPoller model, the negative-uOffset encoding, LaurelBarMixin, the Wynntils gates it inherits and the vets-only viewer gate, the failure modes and guard, the bump-time check, the sheet's asset notice, the /wv laurels staff command and the temporary streak fallback
- [Rendering System](vetsmod_rendering.md) — Territory lines, NametagAnimator, AnimatedGradientSequence, GradientTextBuilder, ShaderColorPalette, and the render-pipeline lessons (sprite overrides, gate flags, Gizmos, MarkerProvider/beacon lifecycle)
- [MWE / Annihilation](vetsmod_mwe_anni.md) — The whole `mwe/anni/` subsystem: snapshot cache, mode gates, boss bar, outlines and nametags, zone lines, scroll-spot waypoint, RSVP, party back-report, one complete config-key table and one complete `/wv debug tree anni` harness listing
- [PUA Rank Pills](vetsmod_pua_pills.md) — How invisible PUA rank pills are framed and decoded, why a codepoint's meaning is frame-scoped, and `PillCodec` as the single encode/decode authority
- [Guild Resource Distribution](vetsmod_distribute.md) — /wv distribute, the Manage-Members GUI automation state machine, the five modes, the NoAspects opt-out, front-of-queue command reflection
- [Retro Textures](vetsmod_retro.md) — /wv retro: Wynncraft in 2013 art through a pack generated at each reload from the player's own files, bundled Vanilla Tweaks art and the Old Detlas panorama it downloads while retro is on; invariants, package map, placement and threading, the rule file and its mechanisms, stubs and generated items, the semantic layer (titles, glass slots, hover, icons, the HUD, the Wynntils settings), the debug report and item dump, how to add each known pattern, maintenance burdens, accepted trade-offs, test plan, the parts a player can turn off
- [Extras](vetsmod_extras.md) — /wv extras, the unlisted easter eggs: the daily sudoku in a Wynntils book, its timer, stored board, reopen rules and result frame, the Vetlas main-menu panorama, its gate, download, loading and failure rules, and the Noto Emoji emotes in vets chat, their scope, precedence, tables and fonts, how to add a custom emote and how to rebuild the Unicode sheets
- [Unit Tests](vetsmod_tests.md) — Every JUnit class under src/test/java, by package: its subject, what the suite pins down, and per @Test a summary plus one bullet per assertion statement (expression, relation, exact expected value)

## temporary-server (FastAPI Python backend)
- [temporary-server Architecture](project_server.md) — Stack, three pillars plus the auxiliary dazebot HTTP introspection client, file structure (every service module), REST endpoints, dedup summary, Discord command surface
- [API Reference](server_api_reference.md) — /v1/inbound WS (incl. auth frame + tier gate), /v1/outbound WS (incl. server_info hello + tier filter), all REST endpoints, admin toggles, protocol details, TTLs
- [Deduplication Engine](server_dedup_engine.md) — Fingerprinting, 4 matching strategies (exact/prefix/truncation/cross-user) plus the no-match fallthrough that records and accepts, the 35s window, alias TTL, cleanup, edge cases
- [Discord Bot](server_discord_bot.md) — Bridge routing, role→rank mapping, all admin commands incl. `unauth` toggle, !list, staff alert relay, mention resolution, sanitization
- [Services Layer](server_services.md) — AppState fields (incl. `authenticated_sessions`), StaffPoller (5min + 10s probe), GuildRosterPoller, username_cache (caller-supplied TTL), recorder (120s → DM), config loader, the nine lifespan tasks, and the poller shape (no shared base class)

## Wynntils (read-only dependency)
- [Wynntils API Reference](project_wynntils.md) — Events (with field layouts), Handlers.Command, Models.Guild, StyledText, McUtils, event priority system, import paths

## Cross-repo / ops
- [Ephemeral notes](ephemeral/README.md) — What belongs in `.claude/ephemeral/` and its age-out policy
