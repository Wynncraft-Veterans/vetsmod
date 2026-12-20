---
name: temporary-server Discord Bot
description: nazbot, temporary-server's Discord bot — message routing, role→rank mapping, the ! commands and who may use them, the game→Discord relay, sanitisation, and the Magbot probe
type: project
originSessionId: dc63f47a-2d15-4f8d-9b6a-41d3049f0cc2
---
# temporary-server Discord Bot

nazbot lives in [app/discord/](../../temporary-server/app/discord/) and runs as a background task of the server.

## 1. Client setup

`create_discord_client` in [app/discord/bot.py](../../temporary-server/app/discord/bot.py) enables the `message_content`, `members`, `guilds` and `presences` intents; the last also needs the Presence Intent switch in Discord's developer portal.

The bot registers no slash commands: everything is `!` text. `on_ready` clears any an older version left behind, once per process.

## 2. Channel IDs

Hardcoded in [app/constants.py](../../temporary-server/app/constants.py), so changing one needs a redeploy.

- `DISCORD_CHANNEL_ID` — the bridge channel.
- `RETURN_CHANNEL_ID` — its latest non-bot post is served by `/v1/outbound/return`.
- `STAMP_CHANNEL_ID` and `WEBHOOK_USER_ID` — the anni stamp is read from posts by that user in that channel.
- `MAGBOT_USER_ID` — a user, for the health probe in §14.

## 3. Role → rank mapping

`ROLE_MAPPING` gives a Discord author the raw Wynncraft rank their bridge line carries. For an author with several mapped roles, the first match in this order wins; with none, the rank is `Recruiter`.

| Discord role ID | Rank | Note |
|-----------------|------|------|
| 1313778812361904188 | Chief | Chief Steward — active Owner-role holders |
| 1453417318443913226 | Strategist | inactive owner |
| 1412980079373320192 | Strategist | inactive founders |
| 1337993168502788216 | Strategist | Staff (Steward) |
| 1407078065137254563 | Recruiter | |
| 1450046372853055498 | Honourary | |
| 1474854046685855795 | Waitlist | |

`1337993168502788216` (`STAFF_ROLE_ID`) is also the role that may use the staff commands (§6), and the one pinged when a staff member hides their online status.

**`RANK_DISPLAY`** maps a raw rank to the label players see: `recruit` → Recruit, `recruiter` and `captain` → Returner, `strategist`, `chief` and `owner` → Steward. Any other rank is shown as it is. The wire keeps the raw rank, because vetsmod 0.14.x and older only accept those names, and adds the label in a second field that newer clients prefer: `pill_display` on a bridge line, `staff_rank_display` on the auth ack.

**A captain is a valid rank but not staff.** The server accepts a chat line from one, and shows them as a Returner. The Discord Captain role no longer exists.

## 4. Message routing

`_handle_message` in [app/discord/bot.py](../../temporary-server/app/discord/bot.py), in this order:

1. A stamp-channel post by the webhook user updates the anni stamp. This comes before the bot filter, because the poster is a bot.
2. Any other bot's message is ignored, which prevents echo loops.
3. A return-channel post is cached for `/v1/outbound/return`.
4. Anything outside the bridge channel stops here.
5. A command is run (§6). Anything the dispatcher does not handle continues as chat.
6. Unless `bridge` is disabled, the message is relayed to the game.

The relayed text is prepared in this order: mentions become names (§9); custom emoji, `<:name:id>` and `<a:name:id>`, become `:name:`, while Unicode emoji stay; a non-admin's text loses the soft set (§10); `||spoilers||` are encoded (§11); everyone's text loses the hard set.

The `bridge` frame carries `uuid` (random, one per message), `type`, `timestamp`, `rank`, `pill_display`, `username` (the Discord display name), `message`, `is_admin` and `source` (`"discord"`).

## 5. On-ready initial state loading

`_load_initial_state` reads the latest return-channel post, and looks through six days of the stamp channel for the newest stamp. A `<t:…>` timestamp is looked for in the message text, then its embeds, then its Components V2 text.

## 6. Commands

[app/discord/commands.py](../../temporary-server/app/discord/commands.py). Commands work in the bridge channel only.

| Command | Who | What it does |
|---|---|---|
| `!list` | everyone | Online guild members, honourary and waitlist (§7) |
| `!list staff` | everyone | Online staff by rank |
| `!help` | staff | Lists the commands |
| `!status` | staff | Which components are enabled |
| `!enable <component>`, `!disable <component>` | staff for `unauth`, else admin | Switches `inbound`, `outbound`, `staff`, `bridge` or `unauth`. [server_api_reference.md](server_api_reference.md) §3 has what each does. A restart enables them all |
| `!guild_motd [text\|clear]` | staff | Shows, sets or clears the guild MOTD |
| `!motd [text\|clear]` | admin | Shows, sets or resets the MOTD |
| `!record` | admin | Records 120 s of traffic and DMs it ([server_services.md](server_services.md) §5) |
| `!config` | admin | Both MOTDs, how many glinted slots are filled, and the components |
| `!noaspects [add\|remove\|list] <name>` | admin | The opt-out list `/wv distribute` reads. The list marks players who have left the guild |
| `!laurels [return <1\|2\|3> <name or uuid>\|return clear]` | admin | Shows the laurels standings, or sets the weekly-return podium, which staff can also do in game with `/wv laurels` |

"Staff" is the Staff role or Administrator; "admin" is Discord's Administrator permission. Both MOTDs are saved to `config.yml`.

**A command its author may not use gets no reply: it is relayed into guild chat as an ordinary line.** So is an unknown one. Only staff who try to toggle an admin-only component are told so.

## 7. `!list`

It joins three sources, because each misses someone: the Wynncraft API's online members, the players connected through vetsmod (kept for 30 s after a disconnect), and the last tab list a client sent. Staff names are underlined.

## 8. Game → Discord relay

`relay_to_bridge_channel` in [app/discord/relay.py](../../temporary-server/app/discord/relay.py) formats a line and hands it to `BridgeSender` (§8a). It never blocks.

1. **Prefix:** the rank's display label, so a Chief shows as `[Steward]`, or the message type when there is no rank. `queue` shows as Guild.
2. **Spoilers** are decoded to `||text||`.
3. **Staff alert:** a `guild` or `queue` line starting with `‼` from a name on the staff roster is posted as a red *Alert* embed instead of a plain line.
4. **`/encourage`:** a staff line that is exactly vetsmod's template, in its current or its older wording, is posted as a *Vetsmod* info embed. `GuildChatDispatcher` writes that template, so change both together.
5. **Emoji:** `:name:` tokens become what Discord shows (below). This comes after the two checks above, so a `:bangbang:` cannot make an alert.
6. **Shared items:** when the item-renderer sidecar is configured, a background task posts each item as a picture. An item it cannot draw is described in a text block from Wynnpool, and failing that the raw text is posted, with the item's name when it is known.
7. Anything else is posted as `**[Prefix]** username: message`.

**Emoji.** Each `:name:` is tried as the Discord server's custom emoji (exact name, then ignoring case), then as a Discord shortcode (`app/parsers/discord_emoji.tsv`, generated from vetsmod's `emoji.tsv`), then as a skin tone, `:skin-tone-1:` to `:skin-tone-5:`, applied to the emoji before it. Unknown names, times such as `12:30:45`, text emoticons and shared items are left alone. The scan follows the same rules as vetsmod's `EmoteScanner`, which follow wynnmod's. A failure relays the line unconverted. Only Discord's copy changes: game clients receive the raw message.

### 8a. BridgeSender

Relayed lines and alerts go through one `BridgeSender` ([app/discord/bridge_sender.py](../../temporary-server/app/discord/bridge_sender.py)): a bounded queue and one worker, so a burst of chat never turns into parallel sends that Discord rate-limits. Command replies and the ping about a staff member hiding their online status are sent directly.

- Waiting text lines are joined into one message; embeds and files are sent alone.
- When the queue is full the **oldest text** goes first: a lost chat line costs less than a lost alert.
- Nothing it sends can ping anyone.
- It starts before the bot has logged in, and holds what it is given until then.

The queue's size and pacing are constants at the top of that file.

## 9. Mention resolution

`resolve_mentions` in [app/discord/utils.py](../../temporary-server/app/discord/utils.py) turns user, role and channel mentions into `@name` and `#channel`, with `@unknown-user`, `@unknown-role` and `#unknown-channel` for one it cannot resolve, and defuses `@everyone` and `@here`.

## 10. Sanitisation

Two sets, in `app/parsers/banned_chars.py`:

- **Soft set** (`strip_soft`): `§`, the rank icons U+E014–E025, the banner pieces U+E00E–E011, E070, E07A and E085, the negative-width spaces and the pill letters U+E040–E06F. With these a sender could imitate a rank or a server line. Discord administrators may use them; everyone else's posts, and every line from the game, lose them.
- **Hard set** (`strip_banned`): U+00C1, U+E07E, U+E080 and U+E086, literal or inside an encoded spoiler. They break a client that draws them, so nobody may send them.

vetsmod applies its own copy of both ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §4).

## 11. Spoiler codec interop

[app/parsers/spoiler_codec.py](../../temporary-server/app/parsers/spoiler_codec.py) and vetsmod's [SpoilerCodec](../src/client/java/org/wynnvets/chat/spoiler/SpoilerCodec.java) must agree on the encoding: U+F600 starts and U+F601 ends a block, U+F602–U+F6FF are direct characters, and U+F700 plus three base-254 digits escapes the rest.

vetsmod is the stricter of the two. It drops the banned characters before encoding, and when decoding drops them and any out-of-range escape. The server writes such an escape for a character above U+FFFF, which is most emoji, so vetsmod usually shows nothing in its place.

## 12. Changing Discord config

- **Token:** the `DISCORD_BOT_TOKEN` environment variable, or `discord_bot_token` in `config.yml`. The environment wins.
- **Role and channel IDs:** `constants.py`, then redeploy.
- **MOTDs:** `!motd` and `!guild_motd`.

## 13. Debugging

`!record` captures traffic. The server logs at INFO to stdout. When checking a fact in that repo, leave out `server.log`, `debug/`, `venv/` and `__pycache__/`: they hold stale copies of old values.

## 14. Magbot health probe

Magbot is a third-party Discord bot the team does not control. An external uptime monitor checks it through `GET /magbot-health` (`app/routes/magbot_health.py`), which answers 503 while its Discord status is `offline`, `invisible` or not yet known.

The status comes from `on_presence_update`, which only reports changes, so `_seed_magbot_status` reads the current one on `on_ready`. The path is not `/health`, which is kept for a probe of nazbot itself.
