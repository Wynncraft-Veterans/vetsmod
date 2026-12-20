---
name: vetsmod Extras
description: /wv extras, the unlisted easter eggs — the daily sudoku in a Wynntils book, the Vetlas main-menu panorama and the Noto Emoji emotes in vets chat, with the recipes for new panorama faces, a custom emote and the emoji sheets
type: project
---
# vetsmod Extras

`/wv extras` holds the easter eggs, each a subsystem of its own in a sub-package of [`org.wynnvets.extras`](../src/client/java/org/wynnvets/extras/): the daily sudoku (`extras.sudoku`), the Vetlas panorama behind the main menu (`extras.panorama`) and the emotes in vets chat (`extras.emotes`, whose table and drawing are in `chat.emote`). Nothing gates the commands, every node runs when typed bare, so none goes to the server, and `/wv help` never lists them. [vetsmod_commands.md](vetsmod_commands.md) has each command and its reply.

## The daily sudoku

`/wv extras sudoku` opens one puzzle a day, the same for everyone, on the pages of a Wynntils book. Anyone can play, locked vetsmod included. Only a player whose `/unlock` key the server has accepted sends a result, which the server ranks and posts. The client reports its own time and the stakes are low, so there is no minimum-time check.

| Piece | Where |
|---|---|
| Puzzle | temporary-server, `GET /v1/outbound/sudoku`, 503 until its first poll. The response is owned by its `v1_protocol.md` |
| Result | the `sudoku_submit` frame on `/v1/inbound`, through `V1ApiManager.sendStaffActionFrame` ([server_api_reference.md](server_api_reference.md)) |
| Command and open | [`SudokuCommand`](../src/client/java/org/wynnvets/extras/sudoku/SudokuCommand.java) |
| Fetch, send, reply, stored copy | [`SudokuClient`](../src/client/java/org/wynnvets/extras/sudoku/SudokuClient.java) |
| One player's board: cells and times, marks, hints, stored form, reopen choice | [`SudokuBoard`](../src/client/java/org/wynnvets/extras/sudoku/SudokuBoard.java) |
| Sudoku's rules over a grid, and its solver | [`SudokuGrid`](../src/client/java/org/wynnvets/extras/sudoku/SudokuGrid.java) |
| Drawing, geometry, input, timer | [`SudokuScreen`](../src/client/java/org/wynnvets/extras/sudoku/SudokuScreen.java) |

### Opening

1. If the session is authenticated, any result still unsent goes out, the board kept aside first ([Stored board](#stored-board)), and the open waits for the replies.
2. The puzzle is fetched. A failure of any kind prints one red line and stops.
3. Two ticks later, on the client thread, the board opens, unless a screen other than chat is up by then: "Close this menu and run it again." `SudokuCommand` says why it waits and why it checks.

### Board and drawing

The board is on the right page. The left page has the difficulty, the time, the rules, the controls (or a hint or the board's status in their place) and the wait until the next puzzle. The glass behind a digit shows what the cell is, not which digit it holds (`SudokuBoard.CellRole`).

The client works two things out from the day alone, so a change to either rule on the server needs one in `SudokuBoard`: the next puzzle comes at 04:00 in `America/Halifax` on the day after the board's, and a puzzle's number is the days since `FIRST_DAY` (2026-11-02) plus one.

The bottom ribbon holds the puzzle's number and the player's streak, or "Unlinked" when no result of theirs can go out. The streak is the one in the last reply, carried to the next day's board (`SudokuBoard.forOpening` and `settleAside`), so it can read one lower than the server's until today's result goes out.

Clicking selects a cell, a given included, so its matching digits light up. A drag from a cell selects every cell it crosses, and several selected cells light up alone. The book takes these keys, and every other falls through to Wynntils and vanilla, so Esc closes it:

- **Numbers** (the digit row and the number pad) set the selected cell, and Backspace and Delete clear what is selected; givens ignore both. A digit replaces its cell's pencil marks and takes itself out of the marks in its row, column and box, and clearing a blank clears its marks.
- **A number as a pencil mark**, with Control held, in pencil mode, or with more than one cell selected: it is added to every blank among them unless they all have it, when it comes off them all. Marks stamp no time.
- **N** switches pencil mode, which is off whenever the book opens. While it is on the selection is orange rather than yellow and "Pencil mode on" shows above the board.
- **A** pencils every blank with the digits its row, column and box leave open, replacing its marks.
- **The arrow keys** move the selection one cell, stopping at the edge, and start from the centre.
- **H** is a hint, and adds 30 s to the time so a hinted solve can't outrank a clean one. It selects the first wrong entry, else the first blank only one digit can fill, else the first blank with fewest digits open, and its line says which of the three.

### Timer

Active time is real time while the screen is open, and a solve freezes it. Setting a cell stamps it with the active seconds so far, at least 1, because 0 marks a given. A board's time is its largest stamp. The server works it out from the stamps the same way, so the client never sends it.

### Stored board

`sudokuProgress` holds `{day, cells, fills, activeMs, solved, submitted, rank, streak, notes, aside}` as a JSON string in the config, saved on every change to a cell and when the screen closes.

- `fills` is each cell's stamp. A cell with a digit and no stamp is a given, so a stored board carries its own puzzle. If staff replace the day's puzzle, the same day comes with other givens: a fresh board starts, and an open board of the old puzzle gets the server's refusal when it is solved.
- `notes` is each blank's pencil marks as bits 1 to 9. A board stored without it has none.
- `aside` is an earlier day's unsent solve in the same form, or absent.

Text that is not a board `SudokuBoard` could have written is logged and treated as none.

| Event | What happens |
|---|---|
| Esc, restart, world change, or a server menu opens | The time is banked, and the same command resumes. Nothing reopens by itself |
| Rollover with the screen open | The board keeps its `day` and submits it; the server says if that day has closed |
| Reopen with today's board | It carries on, or shows finished with its time |
| Reopen with an older unsent board that can still go out (`SendState` `READY` or `LATER`) | It is kept aside in the new day's board, which opens. Once its day has closed the server refuses it with `retry: false`, which finishes it too. Whatever it had kept aside itself is dropped, its day long closed |
| Reopen with any other older board | It is dropped and a new one starts |

Only the open's first step sends a stored board, so a key holder with no session keeps a result aside until they next run `/wv extras sudoku` with their session authenticated.

### Solving

A full board that breaks the rules shows "Not solved yet" and stays editable. A valid one is solved, checked on the client, and what follows depends on `SudokuClient.sendState()`:

| `SendState` | When | What happens |
|---|---|---|
| `READY` | The session is authenticated | The frame goes out and the reply prints |
| `LATER` | A stored key the server has not rejected, with no session yet: the inbound socket is down, or its auth has not gone through | Time, then "Results send next time." The board stays unsent |
| `NEVER` | No key, or an auth reply rejected it on a live socket | Time, then a line pointing at `~vetsmod`. The board stays unsent, so a key gained the same day still sends it |

The frame carries `day`, `grid` and `fills`; the server stamps the identity from the session. The reply is an untyped ack, routed by its `req`:

| Reply | Board | Chat |
|---|---|---|
| `status: ok`, `duplicate` or not | Finished | Green time, rank and streak |
| Error with `retry: false` | Finished, so it does not resend forever | Time, then the server's own `detail` in red, a fixed player-safe line |
| Error with `retry: true`, or a client-built error ack for a dead socket, a lost socket or no reply, which has no `retry` | Stays unsent | Time, then "Results send next time." |

## The panorama

`/wv extras panorama on` swaps the panorama behind the main menu for Vetlas, six faces hosted on i.wynnvets.org, while retro is off. Anyone can turn it on, from Wynncraft, where `/wv` is. Until the faces are downloaded, and if anything fails, the panorama is the one the packs give: Wynncraft's Detlas with Wynntils' preloaded copy of its pack, else vanilla's.

Retro draws its own panorama through its pack ([vetsmod_retro.md](vetsmod_retro.md) §6), so while retro is on the egg gives way. The gate is retro's setting, not its pack: with retro on and its `screens` part off, retro stopped for the session, or no Wynntils preload at the main menu, the packs' panorama shows, neither Old Detlas nor Vetlas.

| Piece | Where |
|---|---|
| Command | [`PanoramaCommand`](../src/client/java/org/wynnvets/extras/panorama/PanoramaCommand.java) |
| Setting, gate, loading, releasing, failure | [`ExtrasPanorama`](../src/client/java/org/wynnvets/extras/panorama/ExtrasPanorama.java) |
| The draw | [`PanoramaRendererMixin`](../src/client/java/org/wynnvets/mixin/client/extras/PanoramaRendererMixin.java) ([vetsmod_mixins.md](vetsmod_mixins.md)) |
| Faces: pins and download | [`HostedPanorama.VETLAS`](../src/client/java/org/wynnvets/rendering/panorama/HostedPanorama.java), [`PanoramaDownloads`](../src/client/java/org/wynnvets/rendering/panorama/PanoramaDownloads.java) |
| The texture | [`HostedCubeMapTexture`](../src/client/java/org/wynnvets/rendering/panorama/HostedCubeMapTexture.java) |

### Command and setting

`extrasPanorama` ([vetsmod_config.md](vetsmod_config.md) §1) is read at every draw, so a change shows from the next frame with no reload. Turning it on starts the download if the faces are missing, whatever retro is. The reply reports the first of these that applies: Vetlas failed to draw, its download failed, retro is on, the faces are not here yet. An `on` that starts the download answers while it runs, so it says "once it is downloaded".

### The draw

`PanoramaRendererMixin` hands the one cube map draw in `GuiRenderer.render()` to `ExtrasPanorama.draw`, which draws Vetlas's cube map or the renderer's own, so the turn and the overlay stay vanilla's. Being a swap at draw time, it works without Wynntils' preload and over whichever panorama the packs give. Vetlas shows wherever vanilla draws the panorama: behind the main menu, behind every screen opened with no world, on `GenericMessageScreen` and on the level-loading screen (not through a portal). Realms' empty world slots are the exception: they draw faces of the packs' panorama themselves.

### Loading, releasing and failure

`ExtrasPanorama` owns the life cycle. What matters across the classes:

- **The render thread neither reads the disk nor decodes.** `PanoramaDownloads.read` checks each face against its pins and `HostedCubeMapTexture.decode` decodes them, both on Minecraft's I/O threads, and the render thread only uploads the result.
- **The egg costs nothing while it is off.** Loaded, the texture holds about 24 MB of GPU memory (six 1024×1024 RGBA faces) and reloads with every resource reload. The first panorama draw that does not show Vetlas, with no reload running, releases it.
- **A resource reload never reads the disk for Vetlas.** `HostedCubeMapTexture` rebuilds from the bytes it was given, because a cube map that fails to load fails the whole reload, and Minecraft answers by deselecting every resource pack.
- **Two failures are kept apart,** each logged once and lasting until the game restarts. One in loading or drawing Vetlas sets `ExtrasPanorama`'s `failed`. A failed download, or a kept folder that cannot be read or deleted, latches `PanoramaDownloads.State.FAILED`. A folder that lacks a face or no longer matches its pins is neither: it is deleted and downloaded again.

### The faces and their download

The faces are 1024×1024 RGB PNGs, lossless, about 5.1 MB in all: screenshots of Vetlas in Wynncraft's own (modern) textures, taken in game. `HostedPanorama.VETLAS` pins each face's URL, size and SHA-256. They are kept in `vetsmod/panoramas/vetlas/<hash>` in the game folder, where the hash is of the pins, so new pins make a new folder. Retro's Old Detlas is the other set ([vetsmod_retro.md](vetsmod_retro.md) §3). Both panoramas are credited in retro's [`credits.txt`](../src/client/resources/retro/credits.txt) and the README.

**To change Vetlas**: upload six new files to i.wynnvets.org through Chibisafe, never reusing an object (they are served immutable for a year), under top-level names only (nginx sends only `/<name>.<ext>` to the bucket); then update the six URLs, sizes and SHA-256s in `HostedPanorama.VETLAS`. The originals and a `SHA256SUMS`/`URLS.md` are in the gitignored `.claude/ephemeral/panoramas/`.

### Tests

[vetsmod_tests.md](vetsmod_tests.md) has the suites. They need no running client, so the download over the network, the draw, the load and release, and the command's run are only checked in game.

## The emotes

`/wv extras emotes on` makes vets chat draw emoji, and the `:shortcodes:` Discord knows, in Noto Emoji Bold, where it would otherwise draw them in Minecraft's Unifont fallback or leave a shortcode as text. vetscord's own custom emotes come the same way, by name. It is off by default, anyone can turn it on, from Wynncraft, where `/wv` is, and it changes only the lines [below](#scope-and-gate), only while the mod is unlocked. Nothing about the wire changes: the chat input stays plain text, and what vetsmod sends and receives is what it was.

| Piece | Where |
|---|---|
| Command | [`EmotesCommand`](../src/client/java/org/wynnvets/extras/emotes/EmotesCommand.java) |
| Setting and gate | [`ExtrasEmotes`](../src/client/java/org/wynnvets/extras/emotes/ExtrasEmotes.java) |
| The two tables, one parser and lookup | [`EmojiTable`](../src/client/java/org/wynnvets/chat/emote/EmojiTable.java), over `src/client/resources/emoji.tsv` and `emotes.tsv` |
| The only matcher | [`EmoteScanner`](../src/client/java/org/wynnvets/chat/emote/EmoteScanner.java) |
| Spans and pending segments | [`EmoteFormatter`](../src/client/java/org/wynnvets/chat/emote/EmoteFormatter.java) |
| The late resolve | [`EmoteResolver`](../src/client/java/org/wynnvets/chat/emote/EmoteResolver.java), hooked by [`EmoteResolveMixin`](../src/client/java/org/wynnvets/mixin/client/chat/EmoteResolveMixin.java) ([vetsmod_mixins.md](vetsmod_mixins.md)) |
| Lines the other rewriters leave alone | [`GuildEmoteRewriter`](../src/client/java/org/wynnvets/chat/rewriter/GuildEmoteRewriter.java) and [`GuildLineBody`](../src/client/java/org/wynnvets/chat/GuildLineBody.java) ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §3) |
| Fonts and art | `src/main/resources/assets/vetsmod/font/` (`emoji.json`, `emote_pending.json`, `OFL.txt`) and `textures/font/emoji/0.png` to `7.png` |
| Debug | `/wv debug trigger emotesDump`, [`EmoteDebugCommands`](../src/client/java/org/wynnvets/debug/emotes/EmoteDebugCommands.java) |
| The Discord side | temporary-server, `app/parsers/emoji.py` and `discord_emoji.tsv` ([server_discord_bot.md](server_discord_bot.md) §4, §8) |

### Command and setting

`extrasEmotes` ([vetsmod_config.md](vetsmod_config.md) §1) is read as each line is built, so a change needs no reload and lines already in chat stay as they were drawn.

### Scope and gate

Every call site asks one gate, `ExtrasEmotes.applies()`: the egg is on and the mod is unlocked (the Returners in-game guild, or waitlist or honourary auth). A player who is not a member sees no change. The lines it covers are the vets-scoped ones:

- native Returners guild chat, rebuilt by `ServerGuildChatRewriter` (a remapped rank, a supporter's glint) or by `GuildEmoteRewriter` (every other guild line with an emote: a Recruit's, an unknown rank's, glints off, the player's own `/g` echo, a line with a spoiler);
- the WS guild, queue, waitlist, honourary and bridge lines, and the `/wg` and queue echoes, which also draw a Unicode emoji in the sender's name, but never a `:name:`;
- staff alerts, and the body of `/v`.

Never covered: local, shout, party, private and pet chat, another guild's chat (an honourary member's own guild), the MOTD, and spoilers outside guild chat. [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §14 owns the call sites.

### What is drawn

`EmoteScanner`'s Javadoc has the matching rules and `EmoteFormatter`'s the span. The decisions behind them:

- **Text stays text.** A character whose default presentation is text (© ® ™ ‼ ↔, digits, `#` and `*`) is drawn as an emoji only when U+FE0F follows, so the staff-alert marker `‼` is not touched. An unknown `:name:` stays text too.
- **Emoticons are never converted, in either direction.** `:)`, `:(`, `:D`, `:P`, `;)`, `:'(`, `<3`, `xD` and the like stay text. Only Unicode that Discord's client has already produced is drawn; that is Discord's doing, not ours. `EmoteFormatterTest` and the server's `test_emoji_bridge.py` each pin a list.
- **`:name:` tokens** follow wynnmod's `EmojiFeature.injectEmojis`, so both mods agree on what a token is ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §12). vetscord's names come first, then Discord's, its aliases, `_toneN` names and `:x::skin-tone-N:` included.
- **Skin tones draw as the base emoji,** since the font is monochrome; a tone standing alone draws Noto's swatch.
- **Every span takes the line's own colour,** custom emotes too: their art is white with alpha, tinted like text.
- **Never touched:** private use already in the line, URLs, interactive fragments, and a spoiler's hover text.

### Precedence

wynnmod's emoji win over vetsmod's, which win over Wynncraft's pack, which wins over vanilla.

- **wynnmod's** win by the order of the code. A known `:name:` token is built as a *pending* segment, plain text in the font `vetsmod:emote_pending`, and `EmoteResolveMixin` turns it into its glyph only as the line is stored, after any `@ModifyArg` on the `GuiMessage` constructor, wynnmod's included. A token wynnmod has replaced has lost the pending font, so its emoji stays. `EmoteFormatter` and `EmoteResolver` own the details, such as the U+2060 that ends each pending segment.
- **Wynncraft's pack** draws some symbols itself in `minecraft:default` (❤ U+2764, ☠, ⚔, ☀, ✔, ✖, ⌛ U+231B, ⌚ U+231A). With emotes on, the emoji-presentation form of one of these in a vets line draws Noto instead. That is the approved order, not a leak.
- **wynnmod's chat autocomplete** (`:emoji` suggestions, its `emojiChatSuggestions` option) is left to it. A known limit follows: wynnmod replaces only `:tokens:`, so a typed `:smile:` may show its colour twemoji while a 😄 from Discord shows Noto.

### Fonts and metrics

`vetsmod:emoji` (`assets/vetsmod/font/emoji.json`) has these providers, in order:

1. A `space` provider giving zero advance to U+FE0F and the skin tones U+1F3FB to U+1F3FF.
2. Eight `bitmap` providers, one per sheet `vetsmod:font/emoji/<n>.png` (`textures/font/emoji/0.png` to `7.png`, 256×256, a 16×16 grid of cells, `height` 8, `ascent` 8). Unused cells are `\u0000`.
3. `{"type":"reference","id":"minecraft:include/unifont"}`, the only reference and the last provider.

`vetsmod:emote` (`emote.json`) draws the vetscord emotes. The file does not exist until the first custom emote is added. It has no fallback, because everything it draws is private use, which Unifont would not draw anyway. `vetsmod:emote_pending` gives U+2060 zero advance and takes the rest from `minecraft:default`.

**The cell.** A cell is 16 px, 8 units at GUI scale 2, and covers y−1 to y+7, so the art, in the lower-left 7×7 units (px columns 0 to 13, rows 2 to 15), sits on the cap-height band: the same box as vanilla capitals and wynnmod's 7×7 glyphs, so a line mixing both mods' emoji reads as one size. Minecraft's `BitmapProvider` advances a glyph `(int)(0.5 + trimmedWidthPx * (height / cellHeightPx)) + 1`, where the trimmed width is the rightmost column holding any pixel with alpha above 0, plus one. Every cell has one white, alpha-1 pixel at column 13, row 15, so it trims to 14 px and advances 8 units, the same as text with its gap; the pixel and its shadow are invisible. Sheets are white with real alpha (`NativeImage` forces RGBA, so a sheet without alpha draws solid squares). Fonts sample `NEAREST`, which drops strokes when a cell is larger than the scale players use.

**The fallback is `minecraft:include/unifont`, not `minecraft:default`.** It is vanilla's Unifont with no glyph in U+E000 to U+F8FF, so a Unicode codepoint the sheets lack draws as it does today, and a private-use one draws the missing-glyph box. `minecraft:default` is the font resource packs extend with their own art, Wynncraft's included, so a gap there would draw someone else's glyph. Wynncraft's pack (as of 2026-12-12) has no `font/include/unifont.json`, so vanilla's stays in place under it.

**Private use is `U+F000–F5FF`:** a sequence no single codepoint spells is drawn as one stand-in, `U+F000–F3FF` for the generator's and `U+F400–F5FF` for vetscord emotes, written by hand. [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §11 owns the rules that keep the range clear of the mod's codecs and its readers.

### The tables

`emoji.tsv` and `emotes.tsv` share one format, `sequence<TAB>render<TAB>names`, which `EmojiTable`'s Javadoc and `emoji.tsv`'s own header describe. Names are unique in a file, case-folded, and a vetscord name may shadow a Discord one. A malformed row fails the whole parse, so a bad edit fails the build; at runtime a table that will not load logs one warning and every emote stays text.

Beyond the format, the generator guarantees that:

- a bare text-presentation codepoint is never a row, only its U+FE0F form, and Discord's names point at that form;
- every qualification variant a user could send has its own row with the same render, the names on the fully-qualified one;
- no emoticon appears;
- every render codepoint other than U+FE0F and the tones has a cell;
- rows are sorted by sequence.

The 26 `regional_indicator_a` to `z` names are rows with a stand-in each, and a flag pair still wins by longest match. The standalone tones and unqualified keycaps (`0031 20E3`) have no name, so they hover with their codepoints.

### Adding a custom emote by hand

No generator is involved. For an emote `vetsheart`, with the alias `vh`:

1. **Art:** a white PNG with real alpha, one glyph, at `src/main/resources/assets/vetsmod/textures/font/emote/vetsheart.png`. Use the cell geometry above: 16×16 px (any square multiple of 8), art in the lower-left 7×7 units, the top unit and the right-hand columns clear, and one alpha-1 pixel at the right edge of the art so the width is pinned at seven units. `EmojiTableTest` checks each cell.
2. **A row in `emotes.tsv`:** an empty sequence, the codepoint, the names: `<TAB>F400<TAB>vetsheart vh`. The codepoint is the next free one in `U+F400–F5FF`; names are unique in the file, whatever their case, with no colon or space inside one. A name that is also a Discord name wins over it. The row's name should be the emote's name on vetscord, because temporary-server sends a vetscord custom emoji as `:name:` ([server_discord_bot.md](server_discord_bot.md) §4).
3. **`assets/vetsmod/font/emote.json`,** the first time only:
   `{"providers":[{"type":"bitmap","file":"vetsmod:font/emote/vetsheart.png","height":8,"ascent":8,"chars":["\uF400"]}]}`
   Further emotes add a provider each (or a cell in a shared sheet). The file is art only, no `reference`. Write the `\u` escape with a script (Python `json.dumps(..., ensure_ascii=True)`): typing it into an editor tool or a shell heredoc can turn it into the raw character.
4. Run `./gradlew test` (`EmojiTableTest` checks that the row has a cell, the geometry and the range) and `/wv debug trigger emotesDump`, which lists the emote with its glyph, name, aliases and codepoint.

Custom emotes are bundled rather than fetched at runtime: downloaded art would need a runtime resource pack like retro's, or a glyph provider pushed into Minecraft's private font manager, and with its pins in code a new emote would still need a release.

### Rebuilding the Unicode sheets

`emoji.tsv`, `emoji.json`, the eight sheets, `OFL.txt`, temporary-server's `discord_emoji.tsv` and three blocks of `credits.txt` are written by a generator that is **not tracked**. It lives only in the gitignored `.claude/ephemeral/emoji/` (`build_emoji_assets.py`, `verify_outputs.py`, `preview_cells.py`, `requirements.txt`, `SHA256SUMS`, `.venv`, `inputs/`). This section has what is needed to write it again if that folder is lost.

**Inputs** (each saved under `inputs/<source>/`, and every one verified against `SHA256SUMS` at the start of a build):

| Input | Version | URL and SHA-256 |
|---|---|---|
| Noto Emoji, the monochrome variable font | 3.006 (name table "Version 3.006", copyright "Copyright 2013-2026 Google LLC", axis `wght` 300 to 700), saved as `noto-emoji-gf-v65/NotoEmoji-VariableFont_wght.ttf`, 1,998,988 bytes | `https://fonts.gstatic.com/s/notoemoji/v65/bMrymSyK7YY-MEu6aWjPFMS4X3MKy2M.ttf`, `fc37b1726ed9e8f4c35c96e858367b18dc4b012f202c59cca7b945a1a7ff5409` |
| Noto's licence | OFL 1.1, from the same manifest, 4,423 bytes, CRLF, first line "Copyright 2013 Google LLC" | `ab2dcc4de7edccb08a7e453bb88dd21bd3035fd5e8c9a2e977368b0ba3992281` (its `README.txt`, unused, is `0fac482334dfda707beea07258e9c6ca8c8e8666fcbc3e417e947967eb896380`) |
| discord_emoji `mod.ts`, 260,347 bytes | commit `ec2a3a08357018cb335197d65b6b098014750f64` (2025-03-06) | `https://raw.githubusercontent.com/xCykrix/discord_emoji/ec2a3a08357018cb335197d65b6b098014750f64/mod.ts`, `6f2fe8e748e1ea1baf56ba1711201755461ebf466c45c89226bb117c5f0b727a` |
| discord_emoji `LICENSE` | same commit | `.../LICENSE`, `544ae73c104de7226f8227df7f38cd8058bca977db0a9961bebb77afa5a2b551` |
| `emoji-sequences.txt` | Unicode 17.0.0 | `https://www.unicode.org/Public/17.0.0/emoji/emoji-sequences.txt`, `12cc8267dc33cbd11ed32bcf6fc5dc2ad9c7a77bae1bdfba2f41b1b9b3ead8dd` |
| `emoji-zwj-sequences.txt` | 17.0.0 | `.../17.0.0/emoji/emoji-zwj-sequences.txt`, `5b25441daed2322b068c5e70cda522946a4f0274df864445a1965a92e5fc5cad` |
| `emoji-test.txt` | 17.0.0, dated 2025-08-04 20:55:31 GMT | `.../17.0.0/emoji/emoji-test.txt`, `1d8a944f88d7952f7ef7c5167fef3c67995bcae24543949710231b03a201acda` |
| `emoji-data.txt` | 17.0.0 | `.../17.0.0/ucd/emoji/emoji-data.txt`, `2cb2bb9455cda83e8481541ecf5b6dfda66a3bb89efa3fa7c5297eccf607b72b` |
| Unicode License v3 | "Copyright (c) 1991-2026 Unicode, Inc." | `https://www.unicode.org/license.txt`, `e7a93b009565cfce55919a381437ac4db883e9da2126fa28b91d12732bc53d96` |

- **Where Noto comes from.** The manifest `https://fonts.google.com/download/list?family=Noto%20Emoji` (drop its first line `)]}'`, then it is JSON) lists `OFL.txt` and `README.txt` as inline contents and the font files as gstatic `fileRefs`, all `v65`. GitHub has no current copy: google/fonts' `ofl/notoemoji` (2024-06-05) holds only 3.002, which lacks 20 newer emoji, `googlefonts/noto-emoji` has only the colour and 3D fonts, and the font's source repo is private. The gstatic path is versioned but the manifest URL is not immutable, so the SHA-256 is the real pin.
- **The committed `OFL.txt`** is the manifest's with CRLF turned to LF and its first line replaced by the font's own copyright line, "Copyright 2013-2026 Google LLC" (the upstream line lags at 2013). The font declares no Reserved Font Name.
- **discord_emoji's `mod.ts`** is eight TypeScript objects (people, nature, food, activity, travel, objects, symbols, flags) of `"name": "emoji",` lines: 5,940 names, all unique, 2,076 emoji strings shared by several names, no emoticon fields. A string's primary name is the first in file order. `piñata` is the only non-ASCII name.
- **Unicode 17.0** is what the table covers. Unicode 18 data and a Noto for it exist (`googlefonts/noto-emoji` tag `v2026-09-24-unicode18_0`); emoji new in 18 are not in the table.

**Python:** 3.13 (`py -3.13`), `requirements.txt` pinning `fonttools==4.69.1`, `uharfbuzz==0.57.0`, `freetype-py==2.5.1` and `pillow==13.0.0`. Always run Python over downloaded data with `-I`.

**Commands,** from the work folder:

1. Create `inputs/noto-emoji-gf-v65`, `inputs/discord_emoji` and `inputs/unicode` and download the files above into them (`OFL.txt` and `README.txt` come out of the manifest's `files[].contents`, written as UTF-8 as they are).
2. `py -3.13 -m venv .venv` then `.venv/Scripts/python -m pip install -r requirements.txt`.
3. `.venv/Scripts/python -I build_emoji_assets.py --write-sums`, only to pin a changed input set.
4. `.venv/Scripts/python -I build_emoji_assets.py` writes everything; `--no-write` only validates, and `--server-out PATH` overrides where `discord_emoji.tsv` goes (by default temporary-server's `app/parsers/discord_emoji.tsv`).
5. `.venv/Scripts/python -I verify_outputs.py`, an independent check of the written files.
6. `.venv/Scripts/python -I preview_cells.py OUT_DIR 1F600 2764 F116 F13B` for an 8× look at the cells of those codepoints.

**Algorithm.**

- Instance the variable font at `wght=700` with `fontTools.varLib.instancer`, into memory; load it into HarfBuzz (`uharfbuzz`, ltr, `Zyyy`, `en`, no features) and FreeType (`set_char_size(upem*64)`, so one font unit is one pixel at ppem = upem, 2048).
- **Candidates:** every sequence of `emoji-sequences.txt` (Basic_Emoji ranges expanded), `emoji-zwj-sequences.txt` and every `emoji-test.txt` row (all statuses, components included), the five standalone tones, and every Discord string normalised to its `emoji-test` fully-qualified or component form through a map keyed on the U+FE0F-stripped sequence. A one-codepoint sequence whose `Emoji_Presentation` is No (`emoji-data.txt`) is dropped, so only its U+FE0F form is a row.
- **Single:** a base (not ASCII, `Emoji` in `emoji-data.txt`, not a tone, not a regional indicator) with an optional U+FE0F and an optional one tone.
- **Shaping:** a sequence shapes if HarfBuzz gives no `.notdef` and exactly one glyph with a non-empty outline (`BoundsPen`; zero-outline U+FE0F and ZWJ glyphs are ignored). A single takes the glyph of its tone-stripped base. Any other sequence is shaped as it is; if that fails and it has tones, the tone-stripped form is tried, then the untoned fully-qualified `emoji-test` row of the same name. An unshaped row is `none`.
- **Render:** a single renders as its own codepoints. Anything else gets one stand-in from `U+F000` upward, allocated in sorted-sequence order per distinct glyph id, so sequences that draw the same glyph share it (a toned ZWJ sequence shares its untoned glyph).
- **Cells:** one per render codepoint other than U+FE0F and the tones, sorted by codepoint, row-major, 16×16 per 256×256 sheet.
- **Rasterising:** FreeType renders each distinct glyph once with `FT_LOAD_NO_HINTING | NO_BITMAP | RENDER`, in a 14×14 px box (px columns 0 to 13, rows 2 to 15). One scale for the whole font, 14 / 2120 = 0.006604 px per font unit, set so U+1F600 (ink bounds 240, −350, 2360, 1750) fills the box. A glyph is centred on its ink bounding box (a 16.16 matrix and a 26.6 delta) and shrunk, to `min(scale, 14/inkW, 14/inkH)`, only if it would overflow. Alpha is quantised to 0, 64, 128, 192 or 255 (`round(a/63.75)`), pixels are white, and if the pixel at column 13, row 15 is transparent it is set white with alpha 1.
- **PNG:** mode P, a 6-entry white palette with `tRNS` alphas 0, 1, 64, 128, 192, 255, 4-bit, optimised, no text or time chunks (`IHDR`, `PLTE`, `tRNS`, `IDAT`, `IEND`), so a rerun is byte-identical.
- **`emoji.json`:** `json.dumps(indent=2, ensure_ascii=True)`, LF, supplementary codepoints as surrogate-pair escapes. **TSV headers** say what the file is, that it is generated and never hand-edited, the format, and the inputs. `discord_emoji.tsv` keeps the rows with a name and a sequence (3,799), and adds the full MIT notice and a "generated from vetsmod emoji.tsv" line. A row with no name ends in a trailing tab, so a reader splits with limit −1.
- **Checks, all before anything is written:** the stand-in range, no planes 15 or 16, the 250 KB PNG cap, alpha on every sheet, a cell for every render codepoint, name collisions, no ASCII or emoticon rows. The three credits blocks are rewritten idempotently, before the Wynntils block of `credits.txt`.

**Outputs.** A rerun of this input set gives the same bytes for all of them (`.gitattributes` pins their line endings for that):

| File | SHA-256 |
|---|---|
| `emoji.tsv` | `a5bbcf6a084317d7d16a4268b1f2be16865fc61bb029a4bb3075bfc2c75a0e2c` |
| `discord_emoji.tsv` | `2fffd6a5249f217a95e21c3282bc846179552eda3b4dd37e5e8951b1d3c84791` |
| `emoji.json` | `99bd8fef76238ecfa348588cbed85306a7910c64fbc7abfdb2f1c7c1f32e976b` |
| `OFL.txt` | `fd3fa3d228f223dfd0a8e78949032b70a098430035d55a16a86d88ab910a14ce` |
| `0.png` | `933abfe953841bb3608a93f19239f434ff207049a21769547992244d8727af66` |
| `1.png` | `a08e9b2695127be01a172756cae6815a48dbe8a4553e1704f89db54f51b529ae` |
| `2.png` | `ba20684597927d282645be30bc8d34f4fd43efb2ae33ee3c16b5a3757bbb4854` |
| `3.png` | `d8ff96891172e5f62cfbf44b38f565fc153eb8bea63a904c0fb2453fe38a46fc` |
| `4.png` | `cfbfcd830d71af4206333989b74d7db2fbf2a1c8fb9946549368d78df78159ef` |
| `5.png` | `f4892b0f1121eac8be7065bcf9d899a18cdce89c505969a1590716e8fd54d940` |
| `6.png` | `51edf40c5aa2ba61a7f1d43c699c8b9c328471728a2a915bb4620cebbc14a338` |
| `7.png` | `47588f0fa2d9813580d080325072144c644c2aa8252e7887f1d1c86dcd8d6854` |

**Credits.** `retro/credits.txt` carries three blocks, headed exactly `Noto Emoji: https://github.com/googlefonts/noto-emoji`, `discord_emoji: https://github.com/xCykrix/discord_emoji` and `Unicode emoji data: https://www.unicode.org/`: Noto's version, copyright and trademark lines, its licence (OFL 1.1) and that the sheets are a rasterised Modified Version; discord_emoji's MIT notice in full; and the Unicode License v3 notice in full. `credits.txt` is ASCII, so the copyright sign is written "(c)". The README's Credits section repeats the three headings, and `EmojiTableTest.creditsCarryTheWordingTheTermsRequire` checks both files.

### Known limits

- Copied and logged text shows the private-use stand-in for a sequence or a custom emote; a single emoji keeps its real text. The hover always names it.
- Emoji inside a Discord spoiler are already lost on the way (a character above U+FFFF decodes to nothing, [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §4), and a spoiler's hover text is not restyled.
- `/emoji.tsv` and `/emotes.tsv` are at the jar's root, so another mod shipping a file of the same name could shadow them.
- wynnmod and WynnExtras are 1.21.11-only today. When wynnmod ports, re-verify its hook point (a `@ModifyArg` on the `GuiMessage` constructor), its scanner and the 7×7 box, and consider emitting Unicode as pending `:name:` segments while wynnmod is loaded, so its twemoji draw them too.
- `EmoteResolveMixin`'s `STORE` target is the one `GuiMessage` local of `addMessage`: check with javap that it still is at each Minecraft bump. The 16 px cell is untuned at GUI scales 2 to 4.

### Tests

[vetsmod_tests.md](vetsmod_tests.md) has the suites. Not tested: the mixin's wiring, the call sites' gating, and `formatMessageBody(…, true)`, which `SpoilerFormatter`'s read of `VetsConfig` keeps out of JUnit; `EmoteFormatterTest` and an in-game pass cover that path.
