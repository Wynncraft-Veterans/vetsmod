---
name: vetsmod Extras
description: /wv extras, the unlisted easter eggs — the daily sudoku in a Wynntils book (its board and drawing, timer, stored board, reopen rules, and how a result is sent and answered), the Vetlas main-menu panorama (its gate, download, loading and failure rules) and the Noto Emoji emotes in vets chat (scope and gate, precedence, tables, fonts, adding a custom emote, rebuilding the Unicode sheets)
type: project
---
# vetsmod Extras

`/wv extras` holds the easter eggs, each a subsystem of its own in a sub-package of [`org.wynnvets.extras`](../src/client/java/org/wynnvets/extras/). The tree is built by `ExtrasCommands`, nothing gates it, and like `/wv invite-force` it is never listed in `/wv help` ([vetsmod_commands.md](vetsmod_commands.md)). There are three: the daily sudoku (`extras.sudoku`), the Vetlas panorama behind the main menu (`extras.panorama`) and the emotes in vets chat (`extras.emotes`, whose table and drawing are in `chat.emote`).

## The daily sudoku

`/wv extras sudoku` opens one puzzle a day, the same for everyone, on the pages of a Wynntils book. Anyone can play, locked vetsmod included. Like every `/wv` command, it is only there on Wynncraft. Only a player whose `/unlock` key the server has accepted sends a result, which the server ranks and posts. The client reports its own time and the stakes are low, so there is no minimum-time check.

| Piece | Where |
|---|---|
| Puzzle | temporary-server, `GET /v1/outbound/sudoku`, 503 until its first poll. The response is owned by its `v1_protocol.md` |
| Result | the `sudoku_submit` frame on `/v1/inbound`, through `V1ApiManager.sendStaffActionFrame` ([server_api_reference.md](server_api_reference.md)) |
| Command and open | [`SudokuCommand`](../src/client/java/org/wynnvets/extras/sudoku/SudokuCommand.java) |
| Fetch, send, reply, stored copy | [`SudokuClient`](../src/client/java/org/wynnvets/extras/sudoku/SudokuClient.java) |
| One player's board: cells and times, marks, hints, stored form, reopen choice | [`SudokuBoard`](../src/client/java/org/wynnvets/extras/sudoku/SudokuBoard.java) |
| Sudoku's rules over a grid, and its solver, which gives up after a million steps on a puzzle without a solution in reach | [`SudokuGrid`](../src/client/java/org/wynnvets/extras/sudoku/SudokuGrid.java) |
| Drawing, geometry, input, timer | [`SudokuScreen`](../src/client/java/org/wynnvets/extras/sudoku/SudokuScreen.java) |

### Opening

The open runs in this order, and only the first step is skipped when there is nothing to do:

1. If the session is authenticated, any result still unsent goes out, the board kept aside first (Stored board), and the open waits for the replies.
2. The puzzle is fetched. A failure of any kind prints one red line and stops.
3. `TickDelays.runAfter` waits two ticks, as Wynntils' own command screens do, so the chat screen closing behind the command cannot overwrite the book. It is used rather than `Managers.TickScheduler` because the fetch's reply arrives off the client thread (see `TickDelays`).
4. On the client thread, the board opens only if `McUtils.screen()` is `null` or a `ChatScreen`; otherwise "Close this menu and run it again." `setScreen` over a server's container sends no close packet, which would leave the server and client out of step, and the check has to be here, after the wait.

### Board and drawing

The book is `Texture.CONTENT_BOOK_BACKGROUND`, 339×220, whose right page is plain from x=174 to x=328, with page-edge stripes from x=329. The board sits at (174, 32) and is 156 px square: 16 px items at a 17 px pitch, a 1 px line between cells, a 2 px line between boxes, a 1 px outer edge, the far one on the first stripe. A blank draws one glass pane with `renderFakeItem`. A digit's cell draws a dark backing, the pane twice, then the digit centred with `FontRenderer.renderText`. Wynncraft's glass is about half see-through: the backing keeps the white digits readable on the pale page, and the second pane keeps the colour from going muddy over it.

The glass follows the usual way sudoku apps colour cells, by what a cell is showing rather than by its digit. No nine-colour digit palette reads well for everyone, and white digits would be lost on some of those colours. `SudokuBoard.role` picks one, the first that applies:

| `CellRole` | Cell | Glass |
|---|---|---|
| `SELECTED` | The selected cell | Yellow |
| `CONFLICT` | A digit repeated in its row, column or box, on every copy | Red |
| `SAME_DIGIT` | A digit matching the selected cell's | Cyan |
| `GIVEN` | A digit that came with the puzzle | Gray |
| `ENTRY` | A digit the player set | Blue |
| `PEER` | A blank in the selected cell's row, column or box | White |
| `EMPTY` | Any other blank | Light gray |

The left page has `renderTitle`, then the difficulty and time, the rules, the controls or a status, and the wait until the next puzzle, each wrapped by `FontRenderer.renderAlignedTextInBox` and stacked by `calculateRenderHeight`. The wait is worked out on the client: the next puzzle comes at 04:00 in `America/Halifax` on the day after the board's. The server dates its very first puzzle a day ahead so that it stays up through the next rollover, which this reads correctly.

The bottom ribbon holds the puzzle's number, the days since the first puzzle's day (`SudokuBoard.FIRST_DAY`, 2026-11-02) plus one, then the player's streak, or "Unlinked" when `SendState` is `NEVER`. The streak comes from the last reply: a new board carries on the streak of the day before its own if the server ranked that day's result, since a day with none breaks it, or of the puzzle it replaced less that puzzle's result, and starts at 0 otherwise, so it can read one lower than the server's until today's result goes out. A board that keeps yesterday's solve aside takes that solve's streak once the server ranks it (`SudokuBoard.settleAside`).

Clicking selects a cell, a given included, so its matching digits light up; a grid line and a solved board do not. A drag that starts with a click on a cell selects every cell the pointer crosses, and several selected cells light up alone, without the row, column, box and digit that one lights up. The book takes these keys, and every other falls through to Wynntils and vanilla, so Esc closes it:

- **Numbers** (both rows) set the selected cell, and Backspace and Delete clear it; a given ignores both. A digit replaces its cell's pencil marks and takes itself out of the marks in its row, column and box, and Backspace on a blank clears its marks.
- **A number as a pencil mark**, with Control held, in pencil mode, or with more than one cell selected: it is added to every blank among them unless they all have it, when it comes off them all. Control rather than Shift, which Windows hides from the number pad while Num Lock is on. Marks stamp no time.
- **N** switches pencil mode, which is off whenever the book opens. While it is on the selection is orange rather than yellow and "Pencil mode on" shows above the board, so it is plain with nothing selected.
- **A** pencils every blank with the digits its row, column and box leave open, replacing its marks.
- **The arrow keys** move the selection one cell, stopping at the edge, and start from the centre.
- **H** is a hint, and adds 30 s to the time so a hinted solve can't outrank a clean one. It selects the first wrong entry, else the first blank only one digit can fill (its one open digit, or the only place for a digit in its row, column or box), else the first blank with fewest digits open, and its line says which of the three. The client works the solution out from the givens to spot a wrong entry, and never stores it.

The left page lists the controls one a line, each short enough not to wrap. A hint's line, until the next key or click, or the board's status takes their place below the rules, so the lines above stay put and the page doesn't run into the ribbon.

### Timer

Active time is real time while the screen is current, by `System.nanoTime`. It starts in `added()` and stops in `removed()`: `init()` runs again on a resize, and `ScreenClosedEvent` does not fire when a server menu replaces the screen. A solve freezes it. Setting a cell banks the time and stamps the cell with `max(1, ceil(activeMs / 1000))`, so a fast first entry never reads as 0, which is what marks a given. A board's time is its largest stamp, which is how the server works it out, and the client never sends it.

### Stored board

`sudokuProgress` holds `{day, cells, fills, activeMs, solved, submitted, rank, streak, notes, aside}`, `aside` being an earlier day's unsent solve in the same form, or absent, like `retroWynntilsSnapshot` a JSON string in the config rather than a file of its own. It is saved on every cell change and in `removed()`. A cell with a digit and no time is a given, so a stored board needs no copy of its puzzle, which also shows when staff have replaced the day's puzzle: the same day with other digits starts a fresh board. An open board of the replaced puzzle gets the server's refusal when it is solved. `notes` holds each blank's pencil marks as bits 1 to 9, and a board stored without it has none. Text that is not a board this class could have written is logged and treated as none.

| Event | What happens |
|---|---|
| Esc, restart, world change, or a server menu opens | The time is banked, and the same command resumes. Nothing reopens by itself |
| Rollover with the screen open | The board keeps its `day` and submits it; the server says if that day has closed |
| Reopen with a solved, unsent board, or one kept aside, and an authenticated session | It is sent first (Opening, step 1) |
| Reopen with today's board | It carries on, or shows finished with its time. |
| Reopen with an older unsent board that can still go out | It is kept aside in the new day's board, which opens, so it never holds up a puzzle. Once its day has closed the server refuses it with `retry: false`, which finishes it too. Whatever it had kept aside itself is dropped, its day long closed |
| Reopen with any other older board | It is dropped and a new one starts |

"Can still go out" is `SendState` `READY` or `LATER` below. Nothing sends a board by itself: only the open's first step does, so a key holder with no session keeps a result aside until they next run `/wv extras sudoku` with their session authenticated.

### Solving

A full board that breaks the rules shows "Not solved yet" and stays editable. A valid one is solved, checked on the client, and what follows depends on `SudokuClient.sendState()`:

| `SendState` | When | What happens |
|---|---|---|
| `READY` | `isAuthenticatedThisSession()` | The frame goes out and the reply prints |
| `LATER` | A stored key the server has not rejected, with no session yet: the inbound socket is down, or up with its auth ack awaited or failed for some other reason | Time, then "Results send next time." The board stays unsent |
| `NEVER` | No key, or an auth reply rejected it on a live socket (`isStoredKeyRejected()`) | Time, then a line pointing at `~vetsmod`. The board stays unsent, so a key gained the same day still sends it |

Only a verdict on the key makes it `NEVER`, because an older unsent board is not kept aside at `NEVER` (Stored board): a key still waiting on its ack must not lose a result.

The frame carries `day`, `grid` and `fills`; the server stamps the identity from the session. The reply is an untyped ack routed by its `req` and arrives off the client thread, so `SudokuClient.submit` hands it over with `McUtils.mc().execute`:

| Reply | Board | Chat |
|---|---|---|
| `status: ok`, `duplicate` or not | Finished | Green time, rank and streak |
| Error with `retry: false` | Finished, so it does not resend forever | Time, then the server's own `detail` in red, a fixed player-safe line |
| Error with `retry: true`, or a client-built error ack for a dead socket, a lost socket or no reply (`lostAck`, `timeoutAck`, none of which has `retry`) | Stays unsent | Time, then "Results send next time." |

The reply rewrites the stored copy only while it is still that puzzle's, the same day with the same givens, so a slow reply cannot put back a board the player has moved on from. A reply to the board kept aside rewrites the board keeping it, which lets it go once it is finished.

## The panorama

`/wv extras panorama on` swaps the panorama drawn behind the main menu for Vetlas, six faces vetsmod hosts on i.wynnvets.org and downloads when the egg is turned on (or the first time it would be drawn), while retro is off. Anyone can turn it on, from Wynncraft, where `/wv` is; it draws at the main menu. Until the faces are downloaded, and if the download fails, the panorama is the one the packs give, which it is otherwise too: Wynncraft's Detlas with Wynntils' preloaded copy of its pack, else vanilla's. Retro draws its own panorama through its pack ([vetsmod_retro.md](vetsmod_retro.md) §6), so while retro is on the egg gives way. The gate is retro's setting, not its pack: with retro on and its `screens` part off, retro stopped for the session, or no Wynntils preload at the main menu, Old Detlas does not show either, and the packs' panorama does.

| Piece | Where |
|---|---|
| Command | [`PanoramaCommand`](../src/client/java/org/wynnvets/extras/panorama/PanoramaCommand.java) |
| Setting, gate, loading, releasing, failure | [`ExtrasPanorama`](../src/client/java/org/wynnvets/extras/panorama/ExtrasPanorama.java) |
| The draw | [`PanoramaRendererMixin`](../src/client/java/org/wynnvets/mixin/client/extras/PanoramaRendererMixin.java) ([vetsmod_mixins.md](vetsmod_mixins.md)) |
| Faces: pins and download | [`HostedPanorama.VETLAS`](../src/client/java/org/wynnvets/rendering/panorama/HostedPanorama.java), [`PanoramaDownloads`](../src/client/java/org/wynnvets/rendering/panorama/PanoramaDownloads.java) |
| The texture | [`HostedCubeMapTexture`](../src/client/java/org/wynnvets/rendering/panorama/HostedCubeMapTexture.java) |

### Command and setting

`/wv extras panorama` is a literal with `on` and `off` under it. Every node runs when typed bare, so none goes to the server, and nothing gates them. Typed bare it only says the current state; `on` and `off` store it and say the same thing. The reply is one line, `PanoramaCommand.line(on, retro, failed, download)`, the first row that applies (`download` is `PanoramaDownloads.state(HostedPanorama.VETLAS)`: `HERE`, `DOWNLOADING`, `FAILED` or `MISSING`), red when Vetlas failed to draw, yellow when its download, or reading its kept faces, failed, and green otherwise, as `/wv retro` colours its own:

| State | Reply |
|---|---|
| Off | "The Vetlas panorama is off." |
| On, Vetlas failed to draw this session | "The Vetlas panorama is on, but could not be drawn: it returns after a restart." |
| On, the download failed, or the kept faces could not be read | "The Vetlas panorama is on, but could not be downloaded or read: the next start-up tries again." |
| On, retro on | "The Vetlas panorama is on, and shows once retro is off." |
| On, retro off, faces not here yet (downloading or missing) | "The Vetlas panorama is on: it shows behind the main menu once it is downloaded." |
| On, retro off, faces here | "The Vetlas panorama is on: it shows behind the main menu." |

So a failure to draw outranks a failed download, which outranks retro, which outranks a download still running. An `on` that starts the download answers while it runs, so it says "once it is downloaded".

The setting is the internal boolean `extrasPanorama` (`VetsConfigKeys.EXTRAS_PANORAMA`), default `false` in `VetsConfigDefaults.seed`, written only by `ExtrasPanorama.setOn`, which only the command calls. Turning it on also starts the download when the faces are `MISSING`, whatever retro is. It is not in `VetsConfigSchema.USER_CONFIG_KEYS`, so `/wv config` never lists it ([vetsmod_config.md](vetsmod_config.md) §1). It is read at every draw, so turning it on or off needs no reload, and a change shows from the next frame.

### The draw

`Panorama.extractRenderState` turns the panorama and lays vanilla's overlay over it; `GuiRenderer.render()` then draws the panorama's `CubeMap` at the turn it was given. `PanoramaRendererMixin` (it keeps its name; it targets `GuiRenderer`) wraps that one `CubeMap.render(float, float)` call and hands it to `ExtrasPanorama.draw(minecraft, stock, render)`, where `stock` is the renderer's own cube map and `render` makes the original call on the cube map it is given, so the turn and the overlay stay vanilla's. Vanilla draws the panorama behind the main menu, behind every screen opened with no world, on `GenericMessageScreen` and on the level-loading screen (not through a portal), so Vetlas shows on all of them. Realms' empty world slots are not among them: they draw faces of the packs' panorama themselves, not through `Panorama`. It is a draw-time swap, so it works without Wynntils' preload and over whichever panorama the packs give.

Vetlas is drawn only while the setting is on, `RetroModeManager.isEnabled()` is false, and Vetlas has not failed this session. Otherwise `stock` is drawn, and so it is while the faces are not downloaded: `load` gives no cube map and `stock` shows until they are here.

### Loading, releasing and failure

The state is a `CubeMap`, whether the texture is registered (`registered`), the faces being read, checked and decoded (`decoding`, a `CompletableFuture`) and a `failed` flag, all touched on the render thread only.

- **Loading.** The first draw that shows Vetlas asks `PanoramaDownloads.state(VETLAS)`. With the faces `HERE` it has them read back, each checked against its pinned size and SHA-256 (`PanoramaDownloads.read`), and decoded into the cube map's layers (`HostedCubeMapTexture.decode`), all on Minecraft's I/O threads (`Util.ioPool()`), and draws `stock` until that is done; the first draw after it registers a `HostedCubeMapTexture` at `LOCATION` (`vetsmod:textures/gui/title/background/vetlas`; no file of that name exists, the six faces' bytes are held in memory) with `TextureManager.registerProvider`, loads it at once (`getTexture`, so its first load uploads the layers decoded off the render thread instead of decoding the faces again) and makes a `CubeMap` of it, so the render thread neither waits on the disk nor decodes. Without the faces it starts the download (unless one is running or failed) and draws `stock` meanwhile, trying again at the next draw. While registered the texture holds about 24 MB of GPU memory (six 1024×1024 RGBA faces) and reloads with every resource reload, on the reload's workers, as Minecraft's own panorama does.
- **Releasing.** The first panorama draw that does not show Vetlas, because the setting went off, retro came on or Vetlas failed, closes the `CubeMap`, releases the texture and drops a decode still running (its layers are closed when it ends), so the egg costs nothing while it is off. The next draw that shows it loads again. Nothing is released while a resource reload runs (while the loading overlay is up, whose fade-in still draws the screen beneath). That wait is only cautious: `TextureManager.release` drops the entry's pending reload, so a released texture is not uploaded again when the reload ends. The release waits for the first draw after the overlay has gone.
- **Failure.** `draw` throws only what drawing `stock` throws. Any failure while choosing, loading, decoding or drawing Vetlas sets `failed`, logs one warning ("Panorama: could not draw Vetlas; the main menu keeps its own panorama until the game restarts") and leaves `stock` drawn until the game restarts; the next draw outside a reload releases whatever is held (a release that itself fails is logged at debug), and the command's reply says so. A draw that fails draws `stock` in the same frame. A face that does not decode fails the decode, before anything is registered, so no later reload tries it. A resource reload never reads the disk for Vetlas: `HostedCubeMapTexture` builds its layers from the bytes it was given, which were checked against their pins before it was made, so a face deleted or changed later on disk cannot fail a reload, where a cube map that fails to load fails the whole reload and Minecraft answers by deselecting every resource pack. A folder that has changed (or lost a face) is found at the next `read`, deleted, and downloaded again; one that cannot be read, or deleted, latches `FAILED`, so it is not read again until the next start-up. A download that fails (offline, a wrong size or hash) is logged once, latches `FAILED` until the next start-up, and leaves `stock` drawn; this is not `failed`, which is about drawing.

### The faces and their download

The faces are 1024×1024 RGB PNGs, lossless, about 5.1 MB (4.9 MiB) in all: screenshots of Vetlas in Wynncraft's own (modern) textures, taken in game. They are not in the jar (it went from about 12.1 MB to 1.8 MB when both panoramas left it): they are hosted on i.wynnvets.org, and `HostedPanorama.VETLAS` pins each face's URL, size and SHA-256. They are downloaded into `vetsmod/panoramas/vetlas/<hash>` in the game folder (the hash is of the pins, so new pins make a new folder), each face checked and the folder written whole or not at all (`util/AtomicFolders`). `PanoramaDownloads` fetches one set on Minecraft's download threads (`Util.nonCriticalIoPool()`) when the egg is turned on or first drawn, with `state()` telling `HERE`, `DOWNLOADING`, `FAILED` or `MISSING`; a failed download is not retried until the next start-up. A player who never turns the egg on downloads nothing. Retro's Old Detlas is the other set ([vetsmod_retro.md](vetsmod_retro.md) §3). Both panoramas are credited in retro's [`credits.txt`](../src/client/resources/retro/credits.txt) and the README.

**To change Vetlas**: upload six new files to i.wynnvets.org through Chibisafe, never reusing an object (they are served immutable for a year), under top-level names only (nginx sends only `/<name>.<ext>` to the bucket); then update the six URLs, sizes and SHA-256s in `HostedPanorama.VETLAS`. The originals and a `SHA256SUMS`/`URLS.md` are in the gitignored `.claude/ephemeral/panoramas/`.

### Tests

`ExtrasCommandsTest` pins the tree, `PanoramaCommandTest` the reply's text and colour with each download state, `HostedPanoramaTest` the pins (top-level names on i.wynnvets.org, SHA-256s and folder names), `PanoramaDownloadsTest` that a face which is not the pinned file fails the download, that a changed or incomplete folder is deleted and an unreadable one is not read again, and that a face is read only from a `200` declaring its pinned length, and `HostedCubeMapTextureTest` the order of the cube map's layers. The download over the network, the draw, the load and the release need a running client and are not tested, nor are the setting's read and write, the command's run or the mixin's wiring.

## The emotes

`/wv extras emotes on` makes vets chat draw emoji, and the `:shortcodes:` Discord knows, in Noto Emoji Bold, where it would otherwise draw them in Minecraft's Unifont fallback or leave a shortcode as text. vetscord's own custom emotes come the same way, by name. It is off by default, anyone can turn it on, from Wynncraft, where `/wv` is, and it changes only the lines [below](#scope-and-gate), and only while the mod is unlocked. Nothing about the wire changes: the chat input stays plain text, and what vetsmod sends and receives is what it was.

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

`/wv extras emotes` is a literal with `on` and `off` under it. Every node runs when typed bare, so none goes to the server, and nothing gates them. Typed bare it only says the current state; `on` and `off` store it and say the same. The reply is one line, `EmotesCommand.line(on)`, green either way: "Emotes are on: emoji, and emoji names between colons, draw as Noto Emoji in vets chat." or "Emotes are off: vets chat shows emoji as the server sends them." It holds no word between colons, since the reply is not vets chat and would show it as typed (`EmotesCommandTest`).

The setting is the internal boolean `extrasEmotes` (`VetsConfigKeys.EXTRAS_EMOTES`), default `false`, written only by `ExtrasEmotes.setOn`, which only the command calls. The seed in `VetsConfigDefaults` is mandatory: `VetsConfig.set` ignores a key it does not know. It is not in `VetsConfigSchema.USER_CONFIG_KEYS`, so `/wv config` never lists it ([vetsmod_config.md](vetsmod_config.md)). It is read as each line is built, so a change needs no reload and lines already in chat stay as they were drawn.

### Scope and gate

The gate is `ExtrasEmotes.applies()`, `isOn() && GuildStateManager.isUnlocked()` (the Returners in-game guild, or waitlist or honourary auth), which every call site asks. A player who is not a member sees no change. The lines it covers are the vets-scoped ones:

- native Returners guild chat, rebuilt by `ServerGuildChatRewriter` (a remapped rank, a supporter's glint) or by `GuildEmoteRewriter` (every other guild line with an emote: a Recruit's, an unknown rank's, glints off, the player's own `/g` echo, a line with a spoiler);
- the WS guild, queue, waitlist, honourary and bridge lines, and the `/wg` and queue echoes, through `ChatUtils.sendGuildChatMessage` and `sendHonouraryChatMessage`, which also draw a Unicode emoji in the sender's name, but never a `:name:`;
- staff alerts (`StaffGuildAlertRewriter`, outbound, and native with `isVetsGuildChat()`) and `/v` (`sendGuildChatMessageRed`, body only).

Never covered, because the flag is never passed: local, shout, party, private and pet chat, another guild's chat (an honourary member's own guild), the MOTD, and `SpoilerRewriter`'s non-guild lines. [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §14 owns the call sites.

### What is drawn

Matching is pure and table-driven, and never uses `Character.getType` or `PillCodec.isCustomGlyph`.

- **Unicode emoji** match longest-first against `emoji.tsv`'s sequences, in the gaps between tokens; a single emoji also takes a trailing U+FE0F. A character whose default presentation is text (© ® ™ ‼ ↔, digits, `#` and `*`) stays text unless U+FE0F follows, so the staff-alert marker `‼` is not touched.
- **Emoticons are never converted, in either direction.** `:)`, `:(`, `:D`, `:P`, `;)`, `:'(`, `<3`, `xD` and the like stay text. Only Unicode that Discord's client has already produced is drawn; that is Discord's doing, not ours. The generator drops any emoticon field from its source data, and `EmoteFormatterTest` and the server's `test_emoji_bridge.py` each pin a list.
- **`:name:` tokens** follow wynnmod's `EmojiFeature.injectEmojis`, so both mods agree on what a token is ([vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §12). Lookup is exact after a `Locale.ROOT` fold, vetscord's names first, then Discord's (aliases, `_toneN` names, and `:x::skin-tone-N:`). An unknown name, and text such as `12:30:45`, stay text.
- **Skin tones draw as the base emoji**, since the font is monochrome and the tones have zero advance; a tone standing alone draws Noto's swatch.
- **Every span** takes the line's own colour (custom emotes too: their art is white with alpha, tinted like text), is never bold (a bold glyph advances one unit more), and has a two-line hover: `:name:`, or the codepoints, `U+1F468 U+200D U+1F4BB`, for a sequence Discord has no name for, then in dark grey "Noto Emoji" or "vetscord emote". The first line never reads as a bare word of 3 to 16 characters, which WynnExtras' `HOVER_PLAYER_PATTERN` would take for a player's name and open that player's profile on a click.
- **Never touched:** private use already in the line, URLs, interactive fragments, and a spoiler's hover text.

### Precedence

wynnmod's emoji win over vetsmod's, which win over Wynncraft's pack, which wins over vanilla. Order of the code, not of the codepoints, gives the first:

- **At build time** a Unicode emoji becomes a span in `vetsmod:emoji` at once. A known `:name:` token becomes a **pending** segment instead: the token's text plus U+2060 (word joiner), in the font `vetsmod:emote_pending`, which draws the joiner as nothing and the rest as plain text. The joiner is there because a bare `:eyes:` part would match Wynntils' `END_OF_HEADER_PATTERN` (`.*:\s?`), where its mention and coordinate highlighting stop scanning, and a mention earlier in the line would lose its highlight and ding. For the same reason, when the text just before an emote ends in a colon and at most one space, that colon and space go in a pending segment of their own: cut off there, the text would read as a header's end though the whole line would not, and the resolver makes it plain text again. The narrowest token, such as `:a:`, is 10 units wide and the glyph that replaces it 8, so a line vetsmod wrapped around it never grows.
- **Late,** `EmoteResolveMixin` stores each line it is handed after `EmoteResolver` has turned its pending segments into glyphs. That is after any `@ModifyArg` on the `GuiMessage` constructor, wynnmod's `EmojiFeature` included: a token wynnmod replaced has lost the pending font, so the resolver skips it and wynnmod's emoji stay. The resolver walks the tree, scanning each pending segment's text again with `EmoteScanner`, so a segment a rebuild merged with its neighbour still gives each token. Pending text split only by wrap structure that holds a line break (vetsmod's wrap of a word wider than the chat) is scanned as one, and an emote it finds is drawn where it starts. Text that is no emote loses the pending font and its joiner. Unchanged subtrees, an `ObjectContents` player head included, are the same objects, and a line with no pending segment comes back as the same instance, so resolving twice changes nothing; Wynntils' Chat Tabs adds a line to several components and replays a tab's history, so a line can arrive more than once. It runs only on Wynncraft and once a pending segment has been built (`EmoteFormatter.emittedAny()`), so a player who never turns emotes on pays one read per line.
- **Over Wynncraft's pack,** by the same stacking: Wynncraft's pack draws some symbols itself in `minecraft:default` (❤ U+2764, ☠, ⚔, ☀, ✔, ✖, ⌛ U+231B, ⌚ U+231A). With emotes on, the emoji-presentation form of one of these in a vets line draws Noto instead. That is the approved order, not a leak.
- **wynnmod's chat autocomplete** (`:emoji` suggestions, its `emojiChatSuggestions` option) is left to it. A known limit follows: wynnmod replaces only `:tokens:`, so a typed `:smile:` may show its colour twemoji while a 😄 from Discord shows Noto.

### Fonts and metrics

`vetsmod:emoji` (`assets/vetsmod/font/emoji.json`) has these providers, in order:

1. A `space` provider giving zero advance to U+FE0F and the skin tones U+1F3FB to U+1F3FF.
2. Eight `bitmap` providers, one per sheet `vetsmod:font/emoji/<n>.png` (`textures/font/emoji/0.png` to `7.png`, 256×256, a 16×16 grid of cells, `height` 8, `ascent` 8). Unused cells are `\u0000`.
3. `{"type":"reference","id":"minecraft:include/unifont"}`, the only reference and the last provider.

Metrics, checked in Minecraft's `BitmapProvider`: a cell is 16 px, 8 units at GUI scale 2, and covers y−1 to y+7, so the art, in the lower-left 7×7 units (px columns 0 to 13, rows 2 to 15), sits on the cap-height band: the same box as vanilla capitals and wynnmod's 7×7 glyphs, so a line mixing both mods' emoji reads as one size. A glyph advances `(int)(0.5 + trimmedWidthPx * (height / cellHeightPx)) + 1`, where the trimmed width is the rightmost column holding any pixel with alpha above 0, plus one. Every cell has one white, alpha-1 pixel at column 13, row 15, so it trims to 14 px and advances 8 units, the same as text with its gap; the pixel and its shadow are invisible. Sheets are white with real alpha (`NativeImage` forces RGBA, so a sheet without alpha draws solid squares), 4-bit palette PNGs with a `tRNS` chunk. Fonts sample `NEAREST`, so a cell is never larger than the scale players use, which drops strokes.

`vetsmod:emote` (`emote.json`) draws the vetscord emotes. It has no fallback, because everything it draws is private use, which Unifont would not draw anyway. The file does not exist until the first custom emote is added. `vetsmod:emote_pending` (`emote_pending.json`) is `{"providers":[{"type":"space","advances":{"\u2060":0}},{"type":"reference","id":"minecraft:default"}]}`, ASCII, written by a script so the escape survives.

**Why `minecraft:include/unifont` and not `minecraft:default`.** `include/unifont` is vanilla's GNU Unifont 17.0.01, built as `unifont_all_no_pua`: it has no glyph anywhere in U+E000 to U+F8FF, and it is the font that draws emoji today. Vanilla's own private-use glyphs sit in `include/unifont_pua`, which no vanilla font references and neither do we. `minecraft:default` is the font resource packs extend with their own art, Wynncraft's included, so a missing glyph there would draw someone else's art on the same codepoint. Wynncraft's server pack (as of 2026-12-12) has no `font/include/unifont.json`, and its `default.json` drops the unifont reference, but fonts stack across packs, so vanilla's Unifont stays under `minecraft:default` and the fallback is safe. So a real Unicode codepoint the sheets lack draws in Unifont as it does today, and a private-use codepoint we lack draws the missing-glyph box, never another font's glyph. In practice the fallback does not fire: `EmojiTableTest` holds every codepoint the table emits to a cell.

**Private use, and why it is `U+F000–F5FF`.** A sequence no single codepoint spells is drawn as one stand-in, as wynnmod does: `U+F000–F3FF` for the ones the generator assigns, `U+F400–F5FF` for vetscord emotes, written by hand. The range stays clear of planes 15 and 16 (Arethusa) and of every codepoint a vetsmod codec reads by value (pills, frames and badges, the separator, spoilers). [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §11 owns the hygiene rules and the check of every `isCustomGlyph` caller; [vetsmod_pua_pills.md](vetsmod_pua_pills.md) points back to them.

### The tables

`emoji.tsv` and `emotes.tsv` share one format and one parser, `EmojiTable.parse`: UTF-8, LF, no BOM; `#` lines are comments and blank lines are ignored; every other line has three tab-separated columns, `sequence<TAB>render<TAB>names`.

- **sequence:** the codepoints to match, uppercase hex, at least four digits, single-space separated (`1F642`, `2764 FE0F`, `1F468 200D 1F4BB`). Empty for a vetscord emote, which is only ever typed by name.
- **render:** what the span draws, as hex codepoints. For a single emoji (one base, optionally U+FE0F and/or one skin tone) it is the sequence. For anything else (ZWJ, flag, keycap, tag flag, a lone tone) it is one codepoint in `U+F000–F3FF`; for a vetscord emote, one in `U+F400–F5FF`. `none` means Noto cannot draw it: the client leaves it as text, and the row stays so the server can still convert the name.
- **names:** Discord's shortcode names without colons, space-separated, primary first, possibly empty. Names are unique across the file, case-folded, and a vetscord name may shadow a Discord one: custom wins.

A malformed row fails the whole parse, so the real-file test turns a bad edit into a failed build; at runtime a table that will not load logs one warning, "Emotes: could not load the emoji tables; emotes stay text", and every emote stays text. The generator guarantees that a bare text-presentation codepoint is never a row (only its U+FE0F form is, and Discord's names point at that form), that every qualification variant a user could send has its own row with the same render (names sit on the fully-qualified one), that no emoticon appears, that every render codepoint other than U+FE0F and the tones has a cell, and that rows are sorted by sequence with the empty ones last. The current table is 5,044 rows: 2,060 single, 2,984 stand-in (442 distinct codepoints, `U+F000–F1B9`, shared by sequences that draw the same glyph) and no `none`, over 1,784 distinct glyphs in 1,837 cells. The 26 `regional_indicator_a` to `z` names are rows with a stand-in each, and a flag pair still wins by longest match. The standalone tones U+1F3FB to U+1F3FF render as `U+F13B–F13F` and have no name, as do unqualified keycaps (`0031 20E3`); these hover with their codepoints.

`.gitattributes` pins LF for `assets/vetsmod/font/*.json`, `OFL.txt`, `emoji.tsv` and `emotes.tsv` and marks `*.png` binary, because `core.autocrlf` would otherwise break the byte-identity of a regenerated file. The classpath names `/emoji.tsv` and `/emotes.tsv` are at the jar's root, so another mod shipping a file of the same name could shadow them (a known limit).

### Adding a custom emote by hand

No generator is involved. For an emote `vetsheart`, with the alias `vh`:

1. **Art:** a white PNG with real alpha, one glyph, at `src/main/resources/assets/vetsmod/textures/font/emote/vetsheart.png`. Use the cell geometry above: 16×16 px (any square multiple of 8), art in the lower-left 7×7 units, the top unit and the right-hand columns clear, and one alpha-1 pixel at the right edge of the art so the width is pinned at seven units. `EmojiTableTest` checks each cell.
2. **A row in `emotes.tsv`:** an empty sequence, the codepoint, the names: `<TAB>F400<TAB>vetsheart vh`. The codepoint is the next free one in `U+F400–F5FF`; names are unique, with no colon or space inside one. A name that is also a Discord name wins over it. The row's name should be the emote's name on vetscord, because temporary-server sends a vetscord custom emoji as `:name:` ([server_discord_bot.md](server_discord_bot.md) §4).
3. **`assets/vetsmod/font/emote.json`,** the first time only:
   `{"providers":[{"type":"bitmap","file":"vetsmod:font/emote/vetsheart.png","height":8,"ascent":8,"chars":["\uF400"]}]}`
   Further emotes add a provider each (or a cell in a shared sheet). The file is art only, no `reference`. Write the `\u` escape with a script (Python `json.dumps(..., ensure_ascii=True)`): typing it into an editor tool or a shell heredoc can turn it into the raw character.
4. Run `./gradlew test` (`EmojiTableTest` checks that the row has a cell, the geometry and the range) and `/wv debug trigger emotesDump`, which lists the emote with its glyph, name, aliases and codepoint.

**Why custom emotes are bundled, not fetched at runtime.** A font reads its textures from resource packs, so downloaded art would need either retro's injected runtime pack, with `RetroPackInjector`'s placement, reload and recovery rules, or wynnmod's way, a code-built `GlyphProvider` swapped in with `FontSet.reload`, which needs an accessor for the private `FontManager.getFontSetRaw`, a hook after `FontManager.apply` and a 26.4 `UnbakedGlyph` class. The panorama pattern also pins each URL, size and SHA-256 in code, so a new emote would still need a release unless the server served a changeable manifest.

### Rebuilding the Unicode sheets

`emoji.tsv`, `emoji.json`, the eight sheets, `OFL.txt`, temporary-server's `discord_emoji.tsv` and the three credits blocks are written by a generator that is **not tracked**. It lives only in the gitignored `.claude/ephemeral/emoji/` (`build_emoji_assets.py`, `verify_outputs.py`, `preview_cells.py`, `requirements.txt`, `SHA256SUMS`, `.venv`, `inputs/`). This section records what is needed to write it again if that folder is lost.

**Inputs** (each saved under `inputs/<source>/`, and every one verified against `SHA256SUMS` at the start of a build):

| Input | Version | URL and SHA-256 |
|---|---|---|
| Noto Emoji, the monochrome variable font | 3.006 (name table "Version 3.006", copyright "Copyright 2013-2026 Google LLC", axis `wght` 300 to 700), saved as `noto-emoji-gf-v65/NotoEmoji-VariableFont_wght.ttf`, 1,998,988 bytes | `https://fonts.gstatic.com/s/notoemoji/v65/bMrymSyK7YY-MEu6aWjPFMS4X3MKy2M.ttf`, `fc37b1726ed9e8f4c35c96e858367b18dc4b012f202c59cca7b945a1a7ff5409` |
| Noto's licence | OFL 1.1, from the same manifest, 4,423 bytes, CRLF, first line "Copyright 2013 Google LLC" | `ab2dcc4de7edccb08a7e453bb88dd21bd3035fd5e8c9a2e977368b0ba3992281` (its `README.txt`, unused, is `0fac482334dfda707beea07258e9c6ca8c8e8666fcbc3e417e947967eb896380`) |
| discord_emoji `mod.ts`, 260,347 bytes | commit `ec2a3a08357018cb335197d65b6b098014750f64` (2025-03-06, latest on `main`) | `https://raw.githubusercontent.com/xCykrix/discord_emoji/ec2a3a08357018cb335197d65b6b098014750f64/mod.ts`, `6f2fe8e748e1ea1baf56ba1711201755461ebf466c45c89226bb117c5f0b727a` |
| discord_emoji `LICENSE` | same commit | `.../LICENSE`, `544ae73c104de7226f8227df7f38cd8058bca977db0a9961bebb77afa5a2b551` |
| `emoji-sequences.txt` | Unicode 17.0.0 | `https://www.unicode.org/Public/17.0.0/emoji/emoji-sequences.txt`, `12cc8267dc33cbd11ed32bcf6fc5dc2ad9c7a77bae1bdfba2f41b1b9b3ead8dd` |
| `emoji-zwj-sequences.txt` | 17.0.0 | `.../17.0.0/emoji/emoji-zwj-sequences.txt`, `5b25441daed2322b068c5e70cda522946a4f0274df864445a1965a92e5fc5cad` |
| `emoji-test.txt` | 17.0.0, dated 2025-08-04 20:55:31 GMT | `.../17.0.0/emoji/emoji-test.txt`, `1d8a944f88d7952f7ef7c5167fef3c67995bcae24543949710231b03a201acda` |
| `emoji-data.txt` | 17.0.0 | `.../17.0.0/ucd/emoji/emoji-data.txt`, `2cb2bb9455cda83e8481541ecf5b6dfda66a3bb89efa3fa7c5297eccf607b72b` |
| Unicode License v3 | "Copyright (c) 1991-2026 Unicode, Inc." | `https://www.unicode.org/license.txt`, `e7a93b009565cfce55919a381437ac4db883e9da2126fa28b91d12732bc53d96` |

- **Where Noto came from, and why not GitHub.** The manifest `https://fonts.google.com/download/list?family=Noto%20Emoji` (drop its first line `)]}'`, then it is JSON) lists `OFL.txt` and `README.txt` as inline contents and the static Light, Regular, Medium, SemiBold and Bold files and the variable font as gstatic `fileRefs`, all `v65`. The google/fonts repo's `ofl/notoemoji` (commit `b979dba422e445492b0eb9951ac52ee0b4d648c3`, 2024-06-05) holds only 3.002, which lacks 20 newer emoji; `googlefonts/noto-emoji` has only the colour and 3D fonts; `googlefonts/emoji-bw`, the font's source repo, is private. The gstatic path is versioned but the manifest URL is not immutable, so the SHA-256 is the real pin. The instance's glyph bounds for U+1F600, U+2764 and U+1F44D equal the official static `NotoEmoji-Bold.ttf`'s.
- **The committed `OFL.txt`** is the manifest's with CRLF turned to LF and its first line replaced by the font's own copyright line, "Copyright 2013-2026 Google LLC" (the upstream line lags at 2013); 4,335 bytes. The font declares no Reserved Font Name.
- **discord_emoji's `mod.ts`** is eight TypeScript objects (people, nature, food, activity, travel, objects, symbols, flags) of `"name": "emoji",` lines: 5,940 names, all unique, 2,076 emoji strings shared by several names, no emoticon fields. A string's primary name is the first in file order. MIT, "Copyright (c) 2020 Samuel Voeller" and "Copyright (c) 2016-2020 Marek Kulik". `piñata` is the only non-ASCII name.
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
- **PNG:** mode P, a 6-entry white palette with `tRNS` alphas 0, 1, 64, 128, 192, 255, 4-bit, optimised, no text or time chunks (`IHDR`, `PLTE`, `tRNS`, `IDAT`, `IEND`), so a rerun is byte-identical. An RGBA build is made too and the smaller kept; the palette always won.
- **`emoji.json`:** `json.dumps(indent=2, ensure_ascii=True)`, LF, supplementary codepoints as surrogate-pair escapes. **TSV headers** say what the file is, that it is generated and never hand-edited, the format, and the inputs. `discord_emoji.tsv` keeps the rows with a name and a sequence (3,799), and adds the full MIT notice and a "generated from vetsmod emoji.tsv" line. A row with no name ends in a trailing tab, so a reader splits with limit −1.
- **Checks, all before anything is written:** the stand-in range, no planes 15 or 16, the 250 KB PNG cap, alpha on every sheet, a cell for every render codepoint, name collisions, no ASCII or emoticon rows. The three credits blocks are rewritten idempotently, before the Wynntils block of `credits.txt`.

**Outputs** (a rerun of this input set gives the same SHA-256 for all thirteen written files): sheets 11,490, 7,680, 14,547, 16,420, 13,983, 14,761, 16,586 and 3,155 bytes (98,622 in all; 7 full sheets and one holding 45 cells); `emoji.json` 22,625 bytes; `emoji.tsv` 267,585 bytes (about 45 KB in the jar); `discord_emoji.tsv` 228,936 bytes.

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

**Credits.** `retro/credits.txt` carries three blocks, headed exactly `Noto Emoji: https://github.com/googlefonts/noto-emoji`, `discord_emoji: https://github.com/xCykrix/discord_emoji` and `Unicode emoji data: https://www.unicode.org/`: Noto's version, copyright line, "Noto is a trademark of Google Inc.", "SIL Open Font License, Version 1.1", that the sheets are a rasterised Modified Version shipped as `assets/vetsmod/textures/font/emoji/` with the licence at `assets/vetsmod/font/OFL.txt`, and that no Reserved Font Name is declared; discord_emoji's MIT notice in full; and the Unicode License v3 notice in full, with "(c)" for the copyright sign because `credits.txt` is ASCII. The README's Credits section repeats the three headings, and `EmojiTableTest.creditsCarryTheWordingTheTermsRequire` checks both files.

### Known limits

- Copied and logged text shows the private-use stand-in for a sequence or a custom emote; a single emoji keeps its real text. The hover always names it.
- Emoji inside a Discord spoiler are already lost on the way (a character above U+FFFF decodes to nothing, [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §4), and a spoiler's hover text is not restyled.
- wynnmod and WynnExtras are 1.21.11-only today. When wynnmod ports, re-verify its hook point (a `@ModifyArg` on the `GuiMessage` constructor), its scanner and the 7×7 box, and consider emitting Unicode as pending `:name:` segments while wynnmod is loaded, so its twemoji draw them too.
- The `STORE` target of `EmoteResolveMixin` (the one `GuiMessage` local, slot 5) is checked against the 26.4 jar with javap, and the 16 px cell is untuned in game at GUI scales 2 to 4; neither has been seen in game.

### Tests

`ExtrasCommandsTest` pins the tree, `EmotesCommandTest` the reply's text and colour. `EmojiTableTest` reads the shipped files as the game does: the tables parse and equal what the game loads, the names the other tests rely on are Discord's, text-presentation characters are no bare row, a vetscord emote wins a name, a malformed row fails the parse, the private-use tripwire (every codepoint is inside `U+F000–F5FF`, planes 15 and 16 are unused, the range is disjoint from `PillCodec`'s and `SpoilerCodec`'s), every drawn glyph has a cell of the right geometry (alpha, white, the top unit clear, the width pinned at seven units, an advance of eight), the space provider and the Unifont fallback, a cell for every vetscord emote, and the credits in `credits.txt` and `README.md`. `EmoteFormatterTest` pins which text becomes a span, a stand-in or a pending segment and which stays text, the token rules, the hover, bold and the pending font's file, over the real table, with Wynntils' and WynnExtras' patterns copied in. `EmoteResolverTest` pins the late resolve. `GuildLineBodyTest` pins the style a rebuilt native body is drawn in. `VetsConfigDefaultsTest` and `VetsConfigKeysTest` pin the key and its default. `MessageBodyFormatterTest` is unchanged: its goldens still hold. Not tested: the mixin's wiring, the call sites' gating, and `formatMessageBody(…, true)`, which `SpoilerFormatter`'s read of `VetsConfig` keeps out of JUnit; `EmoteFormatterTest` and an in-game pass cover that path.
