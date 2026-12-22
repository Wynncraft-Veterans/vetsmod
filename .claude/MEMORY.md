# Memory Index

## Start here
- [CLAUDE.md](CLAUDE.md) — Rules and gotchas that apply everywhere: versions, test harness, API boundary, building, gates
- [vetsmod Architecture](project_vetsmod.md) — Entry points, the package map with each package's doc, and the queue subsystem
- [Project Overview](project_overview.md) — The six-repo ecosystem, where each runs, and the link and unlock flows

## vetsmod (Fabric client mod — Java)
- [Chat Pipeline](vetsmod_chat_pipeline.md) — Incoming line rewriters, outgoing dispatch, the WebSocket display path, spoilers, fonts and PUA ranges
- [Commands Reference](vetsmod_commands.md) — Every command with its gate and handler: the `/wv` tree, `/motd`, `/unlock` and the intercepted chat prefixes
- [Config Reference](vetsmod_config.md) — Every config key, user-facing and internal: defaults, validation, storage
- [Emotes](vetsmod_emotes.md) — Noto Emoji in vets chat (`/wv extras emotes`): scope, precedence, fonts, the tables, custom emotes and rebuilding the sheets
- [Extras](vetsmod_extras.md) — `/wv extras`: the daily sudoku, the Vetlas panorama and emotes (Emotes has their doc)
- [Guild / Unlock / Staff-Rank System](vetsmod_guild_system.md) — How guild, tier and staff status are worked out, the key flow, and the session warning
- [Guild Resource Distribution](vetsmod_distribute.md) — `/wv distribute`: the menu automation and the server behaviour its timings answer
- [Legacy Items System](project_legacy_items.md) — Legacy-item detection, tooltip rewriting, highlights, and `definitions.yml`
- [Mixins Reference](vetsmod_mixins.md) — Every mixin and accessor: target, inject point, purpose, priorities
- [MWE / Annihilation](vetsmod_mwe_anni.md) — The anni subsystem: snapshots, modes, boss bar, highlights, RSVP, debug harness
- [Networking](vetsmod_networking.md) — The two WebSockets, HTTP fetchers, pollers and event listeners
- [PUA Rank Pills](vetsmod_pua_pills.md) — How rank pills are encoded in private-use characters, and `PillCodec`
- [Rendering System](vetsmod_rendering.md) — Territory lines, nametag animation, gradients, images, and render-pipeline lessons
- [Retro Textures](vetsmod_retro.md) — `/wv retro`: the generated pack, its rule file, the redrawn screens and HUD, and how to add to each
- [Unit Tests](vetsmod_tests.md) — One entry per test class: its subject, what the suite pins, and what it can't cover
- [Vets Laurels](vetsmod_laurels.md) — The top-3 laurels on Wynntils' nametag badges, the bump-time check, and `/wv laurels`

## temporary-server (FastAPI Python backend)
- [temporary-server](project_server.md) — What it does, who it trusts, and which doc covers what
- [API Reference](server_api_reference.md) — Every frame and REST endpoint, ack shapes, admin toggles, errors, TTLs
- [Deduplication Engine](server_dedup_engine.md) — How copies of one guild line are recognised
- [Discord Bot](server_discord_bot.md) — nazbot: message routing, rank mapping, commands, the relay to Discord
- [Services Layer](server_services.md) — Shared state, pollers and intervals, the inbound processing steps, config

## Wynntils (read-only dependency)
- [Wynntils API Reference](project_wynntils.md) — The events, models and helpers vetsmod depends on, and where they fall short

## Notes
- [Ephemeral notes](ephemeral/README.md) — What belongs in `.claude/ephemeral/` and its age-out policy
