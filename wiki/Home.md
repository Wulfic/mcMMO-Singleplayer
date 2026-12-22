# mcMMO-SP

**mcMMO's RPG skills, as a mod for singleplayer Minecraft.** Level up skills like Mining, Woodcutting, Fishing and Swords just by playing, unlock perks as you go, and use super abilities like Tree Feller and Super Breaker. No server or plugins needed.

This is an unofficial port of [mcMMO](https://github.com/mcMMO-Dev/mcMMO), which is a plugin for Spigot/Paper servers, rebuilt as a mod for **Fabric, Quilt, NeoForge and Forge**.

| | |
|---|---|
| **Minecraft** | 26.1 – 26.4.1 (mcMMO 2.1). Older versions: see [Older Versions](Older-Versions) |
| **Mod loader** | **Fabric**, **NeoForge** or **Forge**, and **Quilt** up to Minecraft 26.3 ([not yet on 26.4](Installation#quilt-on-minecraft-264)): one file per Minecraft version works on all of them |
| **Also needs** | Fabric and Quilt: **Fabric API** + **Forge Config API Port** · Forge: **Forge Config API Port** · NeoForge: nothing |
| **Java** | 25 or newer |

---

## New here? Start with these

| | |
|---|---|
| **[Installation](Installation)** | Download and install it. |
| **[FAQ](FAQ)** | Quick answers to the most common questions. |
| **[Settings](Settings)** | How to open the in-game settings screen, and every setting explained. |
| **[Commands](Commands)** | `/mcstats` and the few other commands. |
| **[Troubleshooting](Troubleshooting)** | When something doesn't work the way you expect. |

## Playing

| | |
|---|---|
| **[Skills](Skills)** | All 26 skills and every perk they unlock. |
| **[Super Abilities](Super-Abilities)** | How to use them. |
| **[XP and Levelling](XP-and-Levelling)** | How XP and levels work. |
| [Movement Skills](Movement-Skills) · [Stealth](Stealth) · [Unarmored](Unarmored) · [Husbandry](Husbandry) · [Hunter](Hunter) · [Cooking](Cooking) | The skills this mod adds, in detail. |

## For tinkerers

| | |
|---|---|
| **[Configuration](Configuration)** | The config files: XP values, perk numbers, loot tables. |
| **[Translations](Translations)** | The 21 languages, and how to fix a translation. |
| **[Optional Integrations](Optional-Integrations)** | Mods that add to mcMMO: Mod Menu, Advancement Plaques. |
| **[Differences from mcMMO](Differences-from-mcMMO)** | What's different from the original plugin. |
| **[Mod Compatibility](Mod-Compatibility)** | For mod and data pack makers: giving your blocks, items and mobs mcMMO values. |
| **[Building from Source](Building-from-Source)** | For developers. |

---

## How it differs from the original mcMMO

Everything multiplayer was **removed**: parties, party chat, leaderboards, scoreboards and the database. What's left is the skill system itself, plus **eight skills the original doesn't have**:

- **Parkour**, **Swimming** and **Flying** replace Acrobatics, one skill for each way you move. See [Movement Skills](Movement-Skills).
- **[Stealth](Stealth)**: sneaking.
- **[Unarmored](Unarmored)**: fighting without armour.
- **[Husbandry](Husbandry)**: breeding, milking and shearing animals.
- **[Hunter](Hunter)**: killing mobs, whatever the weapon.
- **[Cooking](Cooking)**: cooking food.

It's made and tested for **singleplayer**. It also runs on a server (everyone gets their own skills), but multiplayer isn't tested. See [Installation](Installation#singleplayer-lan-and-servers).

---

## How finished is it?

Every skill works, and before each release every skill is tested in a real game on every loader and Minecraft version the release supports.

- The new skills haven't been played much by people yet, so their XP rates and drop chances are best guesses. Feedback helps.
- **Limit Break** (bonus damage in the combat skills) is **off by default**, and hidden while off, because it's a big power boost. Turn it on in **Settings → Abilities → Limit Break**. See [Differences from mcMMO](Differences-from-mcMMO#features).
- Found a bug, or something feels badly balanced? Please [file an issue on this mod's GitHub](https://github.com/Wulfic/mcMMO-Singleplayer/issues), **not** on the original mcMMO's: they can't fix bugs in this mod.

---

## License

This is a fork of mcMMO, which is GPL-3.0. All original mcMMO code stays under GPL-3.0, and this fork's changes are released under **GPL-3.0** too. mcMMO was created by **nossr50** and is maintained by the mcMMO team; the full list of contributors is kept in the git history and on the [upstream contributors page](https://github.com/mcMMO-Dev/mcMMO/graphs/contributors).
