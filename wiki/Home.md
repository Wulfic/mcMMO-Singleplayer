# mcMMO-SP

**A port of [mcMMO](https://github.com/mcMMO-Dev/mcMMO) from a Bukkit/Spigot server plugin to a standalone mod for Fabric, Quilt, NeoForge and Forge, rebuilt around single-player.**

RPG skills, levelling, sub-skills and active super abilities for vanilla Minecraft — no server, no database, no plugin platform.

| | |
|---|---|
| **Minecraft** | 26.1 – 26.3 on **2.0**, the current line; 1.21.11 frozen at v1.5.2; 1.21 – 1.21.10 on the archived v1.4.0 jars — see [Installation](Installation#supported-versions) |
| **Mod loader** | **Fabric**, **Quilt**, **NeoForge** or **Forge** on 26.1 – 26.3, one jar for all four; Fabric only on 1.21.x |
| **Required mods** | Fabric and Quilt: Fabric API + Forge Config API Port · Forge: Forge Config API Port · NeoForge: none |
| **Java** | 25+ on 26.x; 21+ on 1.21.x |
| **License** | GPL-3.0-only (inherited from upstream mcMMO) |

> ⚠️ **This wiki covers every supported Minecraft version at once.** The mod is the same on all of them — same skills, same sub-skills, same numbers — but two features depend on what your Minecraft version actually contains: **Spears needs 1.21.11+**, and **copper gear** (Repair, Salvage, Fishing treasure, Hylian Luck, Smelting) needs **1.21.9+**. Those are called out where they come up, and listed together under [Installation → Supported versions](Installation#supported-versions).

---

## Start here

| Page | What's on it |
|---|---|
| **[Installation](Installation)** | Getting the mod running, and where files land. |
| **[Commands](Commands)** | Every command the port actually has (it is a short list). |
| **[Skills](Skills)** | All 26 skills and every sub-skill, with what is and isn't implemented. |
| **[Super Abilities](Super-Abilities)** | The two-step gesture, and the item-triggered actives. |
| **[XP and Levelling](XP-and-Levelling)** | RetroMode, the XP curve, XP bars, and the speed-normalised movement model. |
| **[Configuration](Configuration)** | Every config file and the knobs that matter. |
| **[Translations](Translations)** | The 21 languages, how each player gets theirs, and how to fix a string. |
| **[Optional Integrations](Optional-Integrations)** | The in-game settings screen (Mod Menu; plus Cloth Config on v1.5.2 and older), Advancement Plaques. |
| **[Differences from mcMMO](Differences-from-mcMMO)** | What was cut, what was added, what behaves differently. |
| **[Troubleshooting](Troubleshooting)** | When something doesn't fire. |
| **[Building from Source](Building-from-Source)** | Gradle targets and the test suite. |
| **[Mod Compatibility](Mod-Compatibility)** | For mod authors: the file a mod ships to give its blocks, items and mobs mcMMO values. |

---

## What's different in one paragraph

Everything multiplayer was **removed**, not disabled — parties, party chat, teleport, XP sharing, scoreboards, admin broadcasts, MySQL and the database conversion tooling are all gone, along with most of the command tree. What's left is the skill system itself, plus **eight primary skills upstream mcMMO does not have**: Acrobatics was replaced by three new movement skills (**Parkour**, **Swimming**, **Flying**), one per medium you travel through, and five brand-new skills were added — **Stealth**, **Unarmored**, **[Husbandry](Husbandry)** (the livestock lifecycle), **[Hunter](Hunter)** (a weapon-agnostic skill that cares only what died) and **[Cooking](Cooking)** (Smelting's other half — the food side of the furnace).

The mod runs on both sides, client and server, on every loader, and is built and tested for **single-player**; with the multiplayer layer gone, a server install is just "everyone has their own skills." ⚠️ **Multiplayer is best-effort and not a tested configuration** — this line used to claim it "works on LAN and on a dedicated Fabric server", and until the fix for [#14](https://github.com/Wulfic/mcMMO-Singleplayer/issues/14) a *joining* player crashed on every right-click. See [Installation](Installation#single-player-lan-and-servers).

---

## Status, honestly

The port is **feature-complete** against upstream mcMMO's single-player-relevant surface, boots clean, and carries a JUnit suite of over 2,400 cases that runs as part of every build. Before a release, every skill is also driven in a real game client by the in-game feature tests, on every loader and Minecraft version the release claims.

It is also **young**:

- The new skills are **code-complete but lightly play-tested by people**. Live play has already produced a dozen fixed bug reports, and the in-game feature tests cover every new skill, [Cooking](Cooking) included, but XP rates and drop chances are starting estimates, not measured numbers. The movement reference speeds were measured in game on every loader (2026-11); `experience.yml` records the figures.
- The eight **Limit Break** sub-skills are implemented but ship **off**, and off is completely invisible: no damage, no `/mcstats` entry, no rank plaques. Against mobs the bonus is not nerfed the way upstream nerfs it against an armoured player, and +10 is more than a diamond sword's base damage. Turn it on in **Settings → Abilities → Limit Break**. See [Differences from mcMMO](Differences-from-mcMMO#features).
- Balance feedback and bug reports are genuinely useful right now. Please [file issues on this repo](https://github.com/Wulfic/mcMMO-Singleplayer/issues) — **not on upstream mcMMO**, which maintains the Bukkit/Spigot plugin and cannot act on a bug in this mod.

---

## License

This is a fork of mcMMO, which is GPL-3.0. All original mcMMO code remains under GPL-3.0 and this fork's modifications are released under **GPL-3.0** as well. mcMMO was created by **nossr50** and maintained by the mcMMO team; the full contributor list is preserved in git history and on the [upstream contributors page](https://github.com/mcMMO-Dev/mcMMO/graphs/contributors).
