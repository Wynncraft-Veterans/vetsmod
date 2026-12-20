---
name: Project Overview
description: The six-repo Wynncraft Veterans ecosystem (vetsmod, temporary-server, dazebot, auth-stack, vets-anni, vets-deploy) — what each does, where it runs, and the two account flows that cross them
type: project
---

This workspace is a Wynncraft (Minecraft MMO) guild ecosystem for the "Returners" veterans community. Six repos work together, so don't change auth or identity in one without checking the others.

| Repo | Role | Stack |
|------|------|-------|
| **vetsmod** | Fabric client mod players install | Java, Fabric, Wynntils |
| **temporary-server** | Backend at `api.wynnvets.org`: the chat WebSockets, the Discord bridge bot (nazbot), dedup, and what each client may send and receive. The only one of the six vetsmod talks to ([project_server.md](project_server.md)) | Python 3.12, FastAPI, discord.py, httpx |
| **dazebot** | Discord bot that owns identity: account links, roles, guild waitlist, staff actions, and vetsmod's keys (the `/vetsmod` command, and the introspection temporary-server calls) | Python 3.13, discord.py, tortoise-orm, FastAPI |
| **auth-stack** | Fork of [PicoLimbo](https://github.com/Quozul/PicoLimbo), the small Minecraft server a player joins to *link* their Discord and Minecraft accounts. Unrelated to vetsmod's keys | Rust, Pterodactyl egg + Docker |
| **vets-anni** | Annihilation-event app: web board plus **fishbot** (Discord). Owns RSVPs, parties and roles, which reach vetsmod through temporary-server ([vetsmod_mwe_anni.md](vetsmod_mwe_anni.md)) | Python, FastAPI, discord.py, tortoise-orm |
| **vets-deploy** | The Docker stacks and ops docs for the VPS the others run on | Bash + docker compose + Traefik |

They are sibling directories under one workspace root, beside **Wynntils**, a read-only clone for reference.

## Production layout

- **`https://api.wynnvets.org/`** — temporary-server. Public.
- **`https://anni.wynnvets.org/`** — vets-anni's web board. Public.
- **`verify.wynnvets.org:25565`** — auth-stack. Public TCP.
- **`http://dazebot:${DAZEBOT_PORT}/`** on the internal `verify` Docker network — dazebot's FastAPI. Reachable by temporary-server and auth-stack, not by players.
- **`https://wynnvets.org/discord`** — Discord invite, used by mod warning copy.

## Key flows

**Linking accounts (once per player):**
1. The player clicks "Link my Minecraft account" in Discord.
2. dazebot DMs them a 6-character code and the verify server's address.
3. They join `verify.wynnvets.org` and type the code in chat.
4. auth-stack passes the line to dazebot's `/api/auth/{uuid}/{msg}`.
5. dazebot links the Discord account to the Minecraft UUID and assigns roles.

**Unlocking vetsmod (once per player, or after a key is rotated):**
1. The player runs `/vetsmod` in Discord (`#bot-commands`).
2. dazebot DMs them the Modrinth link and a `/unlock <key>` line.
3. They paste it in Minecraft. The mod stores the key and sends it in an `auth` frame, now and on every later connection.
4. temporary-server checks it with dazebot's `POST /api/auth/introspect` and answers with the player's tier and staff status, which decide what the session may send and receive ([server_api_reference.md](server_api_reference.md), [vetsmod_guild_system.md](vetsmod_guild_system.md) §4).

## How to apply

An auth or identity change usually touches four of the six. The introspection call breaks most often: check both ends of it, dazebot's `POST /api/auth/introspect` and temporary-server's caller, before changing either.
