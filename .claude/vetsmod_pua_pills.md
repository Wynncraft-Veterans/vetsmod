---
name: vetsmod PUA Rank Pills
description: The Private Use Area encodings behind rank pills — Wynncraft's server pill (decode), vetsmod's two output styles (encode), the custom-glyph predicate, and the PillCodec library
type: project
originSessionId: 5b71a342-5c81-487a-99a2-c1687c7d995d
---
# PUA Rank Pills — Encoding Reference

A "pill" is the rounded rank badge that sits before a username in guild chat.
It is neither an image nor a colour on the wire: the badge is spelled in
invisible Private Use Area codepoints that Wynncraft's resource pack draws as
glyph art, and its colour is whatever `Style` the component's builder put on
those codepoints.

[`PillCodec`](../src/client/java/org/wynnvets/chat/PillCodec.java) implements
everything below. Use it rather than building a sequence by hand.

## Codepoint meaning is frame-scoped

A codepoint in Wynncraft's resource pack **means nothing on its own**: its font
and its position inside a framed sequence give it a meaning. `U+E003` is the
private-message separator, `U+E006` and `U+E002` are guild badge glyphs,
`U+E010`/`U+E011` are frame pieces, and all of them sit inside the `U+E000`
block that spells lowercase letters inside a rank pill. Decode from the frame
inward, and never map a bare codepoint to a character.

Within a frame, three letter blocks are in use:

| Block | Range | Meaning |
|---|---|---|
| lowercase | `U+E000`–`U+E019` | `a`–`z` |
| digits | `U+E030`–`U+E039` | `0`–`9` |
| uppercase | `U+E040`–`U+E059` | `A`–`Z` |

All three are Wynncraft's. vetsmod borrows the uppercase block for its own
pills and the server uses it too, in the id run below, so case does not say who
built a sequence.

## Four sequences

### 1. Server rank pill — decode only

Wynncraft puts one before the sender's name on every guild chat message. The mod
never builds these.

```
U+E062                  opener
U+CFFxx                 width marker; 0xD0000 - marker = label width in px
U+E000 + (c - 'a') ...  the label, lowercase, one glyph per letter
U+D0002                 terminator
```

The width marker sizes the background art to the label's *rendered width*, not
its letter count, so two ranks can share one:

| Rank | Marker | Width |
|---|---|---|
| owner | `U+CFFE0` | 32 |
| chief | `U+CFFE2` | 30 |
| strategist | `U+CFFC4` | 60 |
| captain | `U+CFFD6` | 42 |
| recruiter | `U+CFFCA` | 54 |
| recruit | `U+CFFD6` | 42 |

`PillCodec.decodeServerPill()` searches for the opener instead of starting at
position 0, because the text it is given can still hold the guild badge and the
id run, whose glyphs come from the same letter blocks.

### 2. Server id run — not a pill

Sits immediately *before* the rank pill in guild chat, and is the only place the
server has been seen to use the uppercase block.

```
U+E060                              opener
(U+CFFFF, one hex digit glyph) ...  9–10 digits, from the digit and uppercase
                                    blocks: '0'-'9' and 'A'-'F' only
```

`U+CFFFF` is a 1px negative advance (`0xD0000 - 0xCFFFF = 1`) that kerns the run
tight. Decoded samples: `B42BE8D4B`, `CDB0D468CD`. The run is stable per sender,
so it looks like a player id and has nothing to do with rank.

### 3. Remote pill — light on dark

`PillCodec.encodeRemote(label) -> String`

A light label on a dark rounded field, for chat that travels over vetsmod's
WebSocket rather than Wynncraft's guild channel: the lines
`OutboundDisplayHandler` shows as ordinary chat, and the local echo of a line a
queued Returner sends. `EncourageUpdateRewriter` uses it too, although its line
came through the guild channel.

```
U+E06B                  frame open
U+E040 + (c - 'A') ...  the label, uppercase
U+E06C                  frame close
```

The whole sequence is one colour, so it is a plain `String`, and
[`PillFormatter`](../src/client/java/org/wynnvets/chat/PillFormatter.java)
picks the colour per message (flat, or the supporter-gradient marker).

### 4. Local pill — dark on light

`PillCodec.encodeLocal(label, frameStyle) -> MutableComponent`

A dark label on a light rounded field, matching Wynncraft's own guild pill and
the `[Vetsmod]` pill in `/wv help`. It is for rewriting chat that arrived
through the guild channel, so the rewrite doesn't read as mod output, and for the
`/v` staff-channel pill (`ChatUtils.buildStaffPillComponent`).

```
U+E010 U+2064                        frame open
(U+E00F U+E012, U+E040 + (c-'A'))... one frame segment per letter
U+E011                               frame close
```

Each frame segment widens the field by one character, and the letter is drawn
over it. The frame takes the caller's colour and the letters are black, so it has
to be a `Component`.

## Is this codepoint glyph art? — `PillCodec.isCustomGlyph`

```java
type == PRIVATE_USE || (type == UNASSIGNED && 4 <= plane <= 13)
```

Private use holds the pill and badge glyphs. The unassigned codepoints of planes
4 to 13 hold the width markers, kern markers and the pill terminator, which
Wynncraft's space font keys in planes 12 and 13. The method's Javadoc says why
the plane bound has to stay. vetsmod's own emote stand-ins are private use too,
so a caller must never read a line that holds one: the rule is in
[vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) §11.

Use this predicate for any new "is this glyph art" test. Four sites ask a
different question and test `Character.getType` themselves:

| Site | How it differs | Why |
|---|---|---|
| `PillCodec.isEncoded` | `PRIVATE_USE` only | It decides whether `encodeRemote` passes a label through. A label carrying the server pill's width marker or terminator, which are unassigned, must still be encoded |
| `FindDispatcher.stripFormattingAndPua` | adds `SURROGATE`, `FORMAT` and all `UNASSIGNED` | It reduces a `/find` reply to prose before matching, so stripping more is the point |
| `MessageFanoutDispatcher.normalizeForEchoComparison` | adds `CONTROL`, `FORMAT`, `SURROGATE`, all `UNASSIGNED` and whitespace | The server's echo comes back re-wrapped, re-spaced and re-badged; everything invisible goes before the two sides compare |
| `RetroContainerTitles.readable` | adds `CONTROL`, `FORMAT`, `SURROGATE` and all `UNASSIGNED` | It reduces a container title to the text a player reads |

## Evidence

The sequences were read from 74,821 captured lines of live chat, not inferred
from the source:

| Claim | What the logs show |
|---|---|
| Rank pill labels are lowercase | 10 of 10 pills; inside a pill, only lowercase glyphs and the width marker |
| The server sends uppercase | 62 occurrences, all inside the `U+E060` id run, all `A`–`F` |
| The digit block is `U+E030`–`U+E039` | `0`, `2`, `4`, `6`, `8` observed in id runs |
| The `U+E000` block isn't only letters | `U+E003` (separator) 25,432 times |
| The id run precedes the pill | opener at column 104, pill at column 124 in the sampled line |

Survey again if Wynncraft changes its chat format: take raw chat lines from the
game's `logs/latest.log` (`vetsmod/debug.log` holds parsed lines, without the
glyphs), extract the maximal PUA runs, split them on the frame openers and
classify each glyph by block.

## Fonts

Both vetsmod styles render in the **default font**, where Wynncraft's resource
pack supplies the PUA glyphs. Never put a font override on them.

The server's own pill uses `banner/pill`, which `ServerGuildChatRewriter` looks
for when it extracts the pill from an incoming component tree. `chat/prefix`
draws the badges (`Prepend`'s, and the staff alert's in
`StaffGuildAlertRewriter`) and the inline separator and continuation markers
(`MessageBodyFormatter.CHAT_PREFIX_STYLE`), never a pill.

## Where decoding happens

[`ServerGuildChatRewriter.decodeRawRank`](../src/client/java/org/wynnvets/chat/rewriter/ServerGuildChatRewriter.java)
tries two things in order:

1. **`ChatLogger.rankMap()`**: an exact match on the whole sequence of each of
   the six known pills.
2. **`PillCodec.decodeServerPill()`**: a structural decode, so a rank Wynncraft
   adds later still gets a name.

The result goes through
[`RankDisplayMap`](../src/client/java/org/wynnvets/chat/RankDisplayMap.java),
which maps a rank it doesn't know to itself, so an unknown pill's label is left as the
server sent it.

## Related

- [vetsmod_chat_pipeline.md](vetsmod_chat_pipeline.md) — where pills sit in the
  rewriter chain
- [vetsmod_rendering.md](vetsmod_rendering.md) — supporter gradients and the
  animation marker colour
