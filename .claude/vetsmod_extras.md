---
name: vetsmod Extras
description: /wv extras, the unlisted easter eggs — the daily sudoku in a Wynntils book, the Vetlas main-menu panorama and the Noto Emoji emotes in vets chat (vetsmod_emotes.md), with the recipe for new panorama faces
type: project
---
# vetsmod Extras

`/wv extras` holds the easter eggs, each a subsystem of its own in a sub-package of [`org.wynnvets.extras`](../src/client/java/org/wynnvets/extras/): the daily sudoku (`extras.sudoku`), the Vetlas panorama behind the main menu (`extras.panorama`) and the emotes in vets chat (`extras.emotes`, whose table and drawing are in `chat.emote`; [vetsmod_emotes.md](vetsmod_emotes.md) has them). Nothing gates the commands, every node runs when typed bare, so none goes to the server, and `/wv help` never lists them. [vetsmod_commands.md](vetsmod_commands.md) has each command and its reply.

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
