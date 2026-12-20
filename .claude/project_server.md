---
name: temporary-server Architecture
description: What temporary-server (the backend at api.wynnvets.org) does, who it trusts, and which doc covers which part of it
type: project
---
# temporary-server

The Python backend at `api.wynnvets.org`, and the only vets backend vetsmod talks to. It is a sibling repo with its own docs: its [`.claude/CLAUDE.md`](../../temporary-server/.claude/CLAUDE.md) has the file map and environment variables, its [`auth.md`](../../temporary-server/.claude/auth.md) the key introspection, and [`v1_protocol.md`](../../temporary-server/v1_protocol.md) is the authoritative wire spec. The four `server_*` docs here hold what those leave out:

| Doc | Covers |
|---|---|
| [server_api_reference.md](server_api_reference.md) | The client contract: frames, acks, REST endpoints, toggles, errors, TTLs |
| [server_dedup_engine.md](server_dedup_engine.md) | How copies of one guild line are recognised |
| [server_discord_bot.md](server_discord_bot.md) | nazbot: the chat bridge, rank mapping, commands |
| [server_services.md](server_services.md) | Shared state, pollers, the inbound processing steps, start-up and config |

**Stack:** Python 3.12 (the Dockerfile's base image), FastAPI 0.115.0, Uvicorn, httpx, and `discord.py>=2.7.1,<3`. The discord.py floor is load-bearing: `bot.py` reads Components V2 types that older 2.x lacks.

## What it does

1. **`/v1/inbound`** (WebSocket) takes what clients send: chat lines, which it validates, deduplicates and relays, and the control frames.
2. **`/v1/outbound`** (WebSocket) pushes relayed chat to every client allowed to see it, from one FIFO queue, plus the frames meant for one player.
3. **nazbot** bridges guild chat and the Discord bridge channel, and takes the `!` commands.
4. **REST**, under `/v1/outbound/`: what vetsmod polls or fetches.

It also stands between vetsmod and the private services: it checks `/unlock` keys with dazebot, forwards staff actions, rank alerts and sudoku results to dazebot, and forwards the `anni_*` frames to vets-anni.

## Trust

- **A key proves who a client is.** The `auth` frame's key is checked against dazebot (cached for 60 s, and served stale for up to 12 h while dazebot is unreachable), and the session gets a tier and a staff flag. An authenticated session is always held to its tier.
- **Unauthenticated chat is allowed while the `unauth` toggle is on**, which is the default. Staff can switch it off with `!disable unauth` as the emergency stop against forged chat. A restart switches it back on.
- **Guild chat must come from Returners.** A `guild` or `queue` line is relayed only when its sender or its forwarder is tied to the Returners roster (`app/services/guild_gate.py`; `v1_protocol.md` §1.8).
- **REST is open**, apart from one secret-gated internal route. Don't put anything private in a REST body.
- **Unless both `DAZEBOT_INTROSPECT_URL` and `DAZEBOT_INTROSPECT_SECRET` are set**, the server accepts any key, as tier `other`, and logs a warning at start-up. That is for local development only.

## Before changing it

- Relayed chat is ordered by the single outbound queue, so a slow step belongs in a background task, not in front of it.
- The dedup engine has non-obvious edge cases (nicknames, item glyphs, wrapped lines): read its doc first.
- The NoAspects list, the laurels data and the last anni stamp survive a redeploy only because production points `NO_ASPECTS_FILE`, `LAURELS_FILE` and `WEBHOOK_TIMESTAMP_FILE` into the `/app/data` volume.
- Released vetsmod versions keep connecting. Add fields rather than change them, and advertise a new feature in `server_info`.
