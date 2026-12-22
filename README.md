![Vetsmod](https://i.wynnvets.org/wuEDMaRy.png)

​	**[WynnVets](https://wynnvets.org)' Mod is a client-side fabric mod for [Wynncraft](https://wynncraft.com) providing quality of life and nostalgia features for users returning to Wynn after first playing in the early 2010s.** When those returning players are part of the in-game [VETS](https://www.wynnpool.com/stats/guild/Returners) guild, some subtle additional features are enabled to enhance their social experience.

​	Vetsmod depends on [Fabric](https://fabricmc.net/), [Fabric-API](https://modrinth.com/mod/fabric-api), and [Wynntils](https://modrinth.com/mod/wynntils) to function and targets Wynn's [community modding version](https://wynnvets.org/ver).

# A Mod for Veterans

These systems are available for everyone, in any guild, without any need to link anything!

## Legacy Subsystem

​	With help from Wynncraft's *Collectors' Insanity* community, **Vetsmod detects and highlights all legacy items it encounters**! Any items Wynncraft has removed over the years show up as a new `Legacy` item tier, highlighted by a highly configurable box that defaults to orange.

​	These items usually have collectors value these days (see the [#legacy-trade-market](wynnvets.org/market) if you have any questions!), and are extremely fragile; the mod will also help you avoid breaking them, providing warnings before any actions that would corrupt a legacy item.

![Blue Mask](https://i.wynnvets.org/4oDcC20R.png) ![Leggings](https://i.wynnvets.org/fGky36tB.png)

![Animal Key](https://i.wynnvets.org/Ktqcdpqz.png) ![Beta Item](https://i.wynnvets.org/oXs9DRQ1.png)

![Ingredient](https://i.wynnvets.org/qG5Kb7gz.png) ![Bank Page](https://i.wynnvets.org/HfgZMrQ5.png)



## Retro Subsystem

> [!NOTE]
> This module is quite jarring, and is disabled by default.
> To enable it, use `/wv retro on`.

​	Thanks to an extensive mapping effort from the Wynnvets community, vetsmod has an optional retro texturing system that **applies 2013 textures with creative liberties to realize a playable version of modern wynn with near-vanilla textures.**

​	All blocks and items, as well as most interfaces, have been mapped to 2013 vanilla textures! It even supports all modern health effects (poison, overhealth, etc) and other gameplay elements (ultimates, mana bank, etc).

![Detlas Remap](https://i.wynnvets.org/MUS7qa8O.png)

![Bank Retexture](https://i.wynnvets.org/v00Gy6eB.png)

![Pano Retexture](https://i.wynnvets.org/K2nfHUBG.png)

![TM Retexture](https://i.wynnvets.org/ArtiEfrC.png)



# A Mod for Returners

​	These systems are available for those who have joined the VETS guild preferably after they have linked their accounts with ``~vetsmod` in [Vetscord #bot-commands](https://wynnvets.org/discord).

<details><summary><b>Expand this to see systems specific to the Returners guild community.</b><br>
Every feature in this block is disabled by default for users outside of the VETS guild.</summary>

## Chat Subsystem

​	This system merges VETS guild chat to discord, allowing those who are not at their computers to participate in ongoing discussions! It also allows for some honourary and waitlisted players to be part of conversations, and for vets members to talk in queues.

​	Other features of this module include the ability to correctly render discord/chat emotes in a subtle vanilla-esque style, significantly reducing the number of broken glyphs that reach chat. 

![Bridge Chat](https://i.wynnvets.org/1TYrGZ9t.png)

![Spoiler Chat](https://i.wynnvets.org/icTI9f9P.png)

![Emotes Chat](https://i.wynnvets.org/Fzs1zGl4.png)

![Bridge Item](https://i.wynnvets.org/3VfEzIjj.png)

## List Subsystem

​	Want to know who is online? With `/wv list`, now you can! Not only is it more accurate than any other lists, it also shows folks in queues! But more than that, it also allows for various fancy leaderboards! Such as all-time guild xp, regardless of whether or not you got inactivity pruned at some point!

![Player List](https://i.wynnvets.org/Z6qGfY01.png)

![Extended Lists](https://i.wynnvets.org/QaE5PP0G.png)

## Recognition Subsystem

​	When a member of vets has an accomplishment in the community, for example helping us update our [documentation for returning players](https://wynnvets.org/docs) or placing high in our weekly events, vetsmod gives us several subtle cosmetics we can award them with. These include a subtle temporary username glint and additions to Wynntils' laurels system. As with everything else in this section, these are invisible to users not in vets.

![Recognition](https://i.wynnvets.org/9xsti5wu.png)

## Anni Subsystem

​	Interfacing with our [anni system](https://wynnvets.org/anni), vetsmod has an assortment of features aimed at making it easier for returners to attend major world events! These include assignment statuses, indicators, and other information in the lead-up to MWEs; as well as utilities (such as role hiughlights) during the events themselves.

![Anni Status](https://i.wynnvets.org/jEIf7S5r.png)
![Boss Bar](https://i.wynnvets.org/MaETbkBH.png)
[!Role Colours](https://i.wynnvets.org/5cmCqSg4.png)

## Extras Subsystem

​	Vetsmod adds an assortment of small eastereggs for our community, including games and references. These are disabled by default, or accessible via `/wv extras`.

![Sudoku](https://i.wynnvets.org/uj548znP.png)
![Sudoku Results](https://i.wynnvets.org/V2VMezgE.png)
![Menu Pano](https://i.wynnvets.org/Z5RwSvPJ.png)

</details>

# Appendix

## Installing

1. Install [Fabric](https://fabricmc.net) as you would for any other mod. (see [this guide](https://wynnvets.org/modding))
2. Put the  [vetsmod](https://modrinth.com/mod/vetsmod/versions), [Fabric API](https://modrinth.com/mod/fabric-api) and [Wynntils](https://modrinth.com/mod/wynntils/) in your `mods` folder.
3. If you are using vetsmod for its legacy/retro features, you are done! If you are a member of the Vets guild, as an aditional step, please type `~vetsmod` in `#bot-commands` in [vetscord](https://wynnvets.org/discord) to get a link code.

## Building

This branch is for Minecraft 26.4 and needs JDK 25. `./gradlew build` puts the jar in `build/libs/`.

<a name="credits"></a>
## Credits & Licenses

​	Some retro textures come from the Vanilla Tweaks: https://vanillatweaks.net/ project, others use mojang's Minecraft 1.7.10-1.9.4 textures. See [credits.txt](src/client/resources/retro/credits.txt) for who owns what and the terms of each. Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

​	Laurel frames include some art from [Wynntils](https://github.com/Wynntils/Wynntils), used with permission. Panoramas are screenshots from older versions of the [Wynncraft Server](https://wynnvets.org), or screenshots from the Vets staging server of builds that later ended up on Wynncraft housing.

​	Vets chat draws emoji from sheets rasterised and modified from Google's Noto Emoji: https://github.com/googlefonts/noto-emoji, which is licensed under the SIL Open Font License 1.1. See [credits.txt](src/client/resources/retro/credits.txt) for the notice. For vets-specific emojis, xCykrix' discord_emoji: https://github.com/xCykrix/discord_emoji is used, which is licensed under MIT License. See [credits.txt](src/client/resources/retro/credits.txt) for the notice.

​	The table's emoji sequences are derived from Unicode emoji data: https://www.unicode.org/ files, under the Unicode License v3. See [credits.txt](src/client/resources/retro/credits.txt) for the notice.

​	Outside of the exceptions listed above, all other works contained within this project are the results from, and creations of, efforts of Vets' community and are licensed under the MPL-2.0.