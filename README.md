# Vetsmod

Vetsmod is a client-side Fabric mod for [Wynncraft](https://wynncraft.com), made by and for the [Wynncraft Veterans' Community](https://wynnvets.org). Some of it is for anyone who plays Wynncraft, and the rest is for the community and its guild, Returners (VETS). On other servers and in singleplayer its features are off.

## What it does

### For everyone

- **Legacy items**: items from older versions of Wynncraft are highlighted in your inventory, and their tooltips say what they are.
- **Retro textures**: `/wv retro on` draws Wynncraft in 2013 Minecraft art, from blocks, items and mobs to the HUD. `/wv retro off` goes back.
- **Annihilation timer**: `/wv anni` shows how long until the next annihilation, if one has been announced.
- **Message of the day**: printed when you join a world, and again with `/motd`.
- **Supporter names**: the names of the community's supporters shimmer.

### For staff of any guild

- **Guild rewards**: `/wv distribute <name|@selector> <aspects|tomes|emeralds> <count>` works the guild menu for you. It sends to one member, or picks them: `@random`, `@objectives` (members with a completed guild objective), `@graids` (members in the log of guild raids) or `@split` (a third each way). You need to be a Chief or Owner to run it.

### For the Veterans' Community

Returners members, waitlisted players and honourary members. Get a key first ([Unlocking](#unlocking)).

- **Chat bridge**: guild chat and the community's Discord in one place. Waitlisted players without a guild talk in it with `/g`, and honourary members with `/wg`.
- **Emoji**: emoji in community chat, and the Discord names for them between colons, draw as Noto Emoji. `/wv config showEmotes false` turns them off.
- **Who is on**: `/wv list` shows who in the community is online, `/wv list xp` and `/wv list graids` rank the guild, and `/wv staff` shows the stewards online.
- **Annihilation planning**: `/wv anni` adds your role, party and RSVP, and `/wv anni <silent|passive|aggressive>` sets how much help you get during one.
- **Laurels**: above the nametags of the top three in each guild ranking.

### For Returners members

- `/wv return` shows this week's event, and `/wv line` draws the guild XP boundary of a territory.
- Guild chat keeps working while you wait in a world queue.
- Stewards also get a staff chat (`/v`), announcements (`/a`), recruit lookups (`/wv check`) and moderation commands.

`/wv help` lists the commands you can use, and `/wv config` the settings. `/wv config enabled false` turns the whole mod off, and `/wv config enabled true` turns it back on.

## Installing

1. Install [Fabric](https://fabricmc.net/use/installer/) for the Minecraft version your vetsmod release is for.
2. Put [vetsmod](https://modrinth.com/mod/vetsmod/versions), [Fabric API](https://modrinth.com/mod/fabric-api) and [Wynntils](https://modrinth.com/mod/wynntils/) in your `mods` folder. Vetsmod needs both of the others.

## Unlocking

Your key links the mod to your Discord account. Join the [Discord](https://wynnvets.org/discord) and run `/vetsmod` in #bot-commands. The bot sends you an `/unlock` command to paste into the game. The key in it is yours alone, so don't share it.

## Building from source

This branch is for Minecraft 26.4 and needs JDK 25. `./gradlew build` puts the jar in `build/libs/`. [.claude/MEMORY.md](.claude/MEMORY.md) is the index of the developer docs. The code is under the [MPL-2.0](LICENSE).

## Credits

The wreath frames in the laurels sheet (`laurels.png`) are adapted from [Wynntils](https://github.com/Wynntils/Wynntils)' leaderboard badge sheet, (c) Wynntils. The icons inside the wreaths are the Wynncraft Veterans' own.

Vanilla Tweaks: https://vanillatweaks.net/

vetsmod downloads screenshots of Old Detlas and Vetlas for the main menu from i.wynnvets.org, Old Detlas when `/wv retro` is turned on and Vetlas when the easter egg that shows it is; they are not in the jar. `/wv retro` bundles textures from Vanilla Tweaks, reads others from the player's own Minecraft, Wynncraft and Wynntils files while the game runs, and downloads the few textures of Minecraft 1.7.10, 1.8.9 and 1.9.4 it draws from Mojang's own servers. See [credits.txt](src/client/resources/retro/credits.txt) for who owns what and the terms of each: the MPL-2.0 covers vetsmod's code, not this art. Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

Noto Emoji: https://github.com/googlefonts/noto-emoji

Vets chat draws emoji from sheets rasterised from Google's Noto Emoji, which is licensed under the SIL Open Font License 1.1. The sheets are a modified version of the font, and the licence ships with them in the jar. See [credits.txt](src/client/resources/retro/credits.txt) for the notice.

discord_emoji: https://github.com/xCykrix/discord_emoji

The emoji names vetsmod's table knows come from discord_emoji, which is licensed under the MIT License. See [credits.txt](src/client/resources/retro/credits.txt) for the notice.

Unicode emoji data: https://www.unicode.org/

The table's emoji sequences are derived from Unicode's emoji data files, under the Unicode License v3. See [credits.txt](src/client/resources/retro/credits.txt) for the notice.
