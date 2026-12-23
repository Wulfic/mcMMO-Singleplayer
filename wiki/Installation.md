# Installation

## What you need

| | |
|---|---|
| **Minecraft** | 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 or 26.4.1. Older Minecraft: see [Older Versions](Older-Versions) |
| **Mod loader** | **Fabric**, **NeoForge** or **Forge**, and **Quilt** up to Minecraft 26.3 ([not yet on 26.4](#quilt-on-minecraft-264)). One mcMMO file works on all of them |
| **Other mods** | Fabric and Quilt: **Fabric API** and **Forge Config API Port**. Forge: **Forge Config API Port**. NeoForge: nothing |
| **Java** | 25 or newer (Minecraft 26.x needs it anyway) |

---

## Install it

Download mcMMO from the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases) or CurseForge. Pick the file with **your Minecraft version** in its name (see [Supported versions](#supported-versions) below).

**Fabric or Quilt**

1. Install [Fabric Loader](https://fabricmc.net/use/) or [Quilt Loader](https://quiltmc.org/install/) for your Minecraft version. On Minecraft 26.4, use Fabric Loader: [Quilt can't run it yet](#quilt-on-minecraft-264).
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and [Forge Config API Port](https://modrinth.com/mod/forge-config-api-port) in your `mods` folder.
3. Put the mcMMO file in your `mods` folder.
4. Optional: add [Mod Menu](https://modrinth.com/mod/modmenu) to get the in-game [settings screen](Settings).

**NeoForge**

1. Install [NeoForge](https://neoforged.net/) for your Minecraft version.
2. Put the mcMMO file in your `mods` folder. That's all: NeoForge has everything else built in.

**Forge**

1. Install [Forge](https://files.minecraftforge.net/) for your Minecraft version.
2. Put [Forge Config API Port](https://modrinth.com/mod/forge-config-api-port) and the mcMMO file in your `mods` folder.

Then start the game. If a required mod is missing, the game tells you which one when it starts. There's nothing to set up before you play: create or open a world and start levelling. `/mcstats` shows your skills.

The `mods` folder is in `.minecraft` with the official launcher. Launchers like CurseForge, Prism or Modrinth give each modpack or instance its own folder: use that one's `mods` folder.

To change settings, see [Settings](Settings). NeoForge and Forge have a settings screen built in (**Mods** → mcMMO → **Config**); on Fabric and Quilt you need Mod Menu for it. Optional extras such as **Advancement Plaques** are on [Optional Integrations](Optional-Integrations).

---

## Supported versions

Each mcMMO file works on **every loader**. Its name tells you which Minecraft versions it's for:

| Minecraft | File |
|---|---|
| **26.4 – 26.4.1** | `mcmmo-<version>+26.4-26.4.1-Fabric-Forge-NeoForge.jar` |
| **26.3** | `mcmmo-<version>+26.3-Fabric-Quilt-Forge-NeoForge.jar` |
| **26.2** | `mcmmo-<version>+26.2-Fabric-Quilt-Forge-NeoForge.jar` |
| **26.1 – 26.1.2** | `mcmmo-<version>+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar` |

If you pick the wrong one, the game refuses to start and says why.

### Quilt on Minecraft 26.4

Not yet, which is why the 26.4 file's name has no "Quilt" in it. Fabric API and Forge Config API Port for 26.4 both need
Fabric Loader 0.20 or newer, and no Quilt Loader can stand in for that yet, so Quilt stops at startup and names what's
missing. Quilt on 26.1 – 26.3 works as before. Use Fabric Loader on 26.4 for now; Quilt support comes back once Quilt
catches up.

Minecraft **1.21.10 and older are not supported** by current development. Minecraft 1.21 – 1.21.11 have older, Fabric-only mcMMO files that still work but are no longer updated: see [Older Versions](Older-Versions). There has never been a build for Minecraft below 1.21.

### Loader versions

Most players can skip this. It's the oldest loader version each file accepts (`≥`); an older loader refuses mcMMO at startup with a message saying what it needs. Fabric API's column is the version each file was tested with; any Fabric API for your Minecraft version works.

| Minecraft | Fabric Loader | Fabric API | Forge Config API Port | NeoForge | Forge |
|---|---|---|---|---|---|
| **26.4 – 26.4.1** | ≥ 0.20.0 | `0.170.0+26.4.1` | ≥ 26.4.4 | 26.4: ≥ 26.4.0.34-beta · 26.4.1: ≥ 26.4.1.5-beta | 26.4: ≥ 67.0.8 · 26.4.1: ≥ 68.0.1 |
| **26.3** | ≥ 0.19.4 | `0.161.0+26.3` | ≥ 26.3.1 | ≥ 26.3.0.99 | ≥ 66.1.9 |
| **26.2** | ≥ 0.19.3 | `0.158.0+26.2` | ≥ 26.2.1 | ≥ 26.2.0.93 | ≥ 65.1.5 |
| **26.1 – 26.1.2** | ≥ 0.19.3 | `0.155.2+26.1.2` | ≥ 26.1.5 | 26.1: ≥ 26.1.0.19-beta · 26.1.1: ≥ 26.1.1.15-beta · 26.1.2: ≥ 26.1.2.124 | 26.1: ≥ 62.0.9 · 26.1.1: ≥ 63.0.2 · 26.1.2: ≥ 64.1.5 |

- **Quilt** uses the Fabric part of the file, with Fabric API and Forge Config API Port, just like Fabric, on 26.1 – 26.3 (not 26.4, [see above](#quilt-on-minecraft-264)). It is tested on Quilt Loader 0.30.2.
- **NeoForge on 26.1, 26.1.1, 26.4 and 26.4.1** only has beta versions; NeoForge has no full version for those yet.
- **Forge on 26.1, 26.1.1, 26.4 and 26.4.1** has no "recommended" build; those minimums are Forge's newest ("latest") builds.
- **Mod Menu** (optional, Fabric and Quilt) was tested at `22.0.0-rc.3` on 26.4 – 26.4.1 (its newest; no full release yet), `21.0.0` on 26.3, `20.0.1` on 26.2 and `18.0.0` on 26.1 – 26.1.2.

---

## Where mcMMO keeps things

**Settings: one copy for all your worlds**

```
.minecraft/config/mcmmo/
```

Created the first time you load a world. `settings.toml` there holds everything on the settings screen; the `.yml` files hold the rest. See [Settings](Settings) and [Configuration](Configuration).

**Skill levels: separate for each world**

```
saves/<world>/mcmmo/players/
```

Each world has its own skill levels. That means:

- **Copying or backing up a world copies its skills.**
- **Deleting a world's `mcmmo` folder resets skills in that world only.** Other worlds aren't touched.
- **A new world starts you at zero.** There's no shared profile.

The same folder holds `placed_blocks.dat`, mcMMO's record of blocks you placed yourself, so mining them again pays no XP (even after a restart).

---

## Singleplayer, LAN and servers

mcMMO-SP is made and tested for **singleplayer**. It also runs on an opened-to-LAN world and on a dedicated server. Before each release, every file is started on a real server for every loader and Minecraft version, but nobody plays on one as a test.

> ⚠️ **Multiplayer works on a best-effort basis and isn't tested.** One serious bug has already been found and fixed there ([#14](https://github.com/Wulfic/mcMMO-Singleplayer/issues/14): a player who joined someone else's world crashed when they used a block). Please report anything that breaks.

The **multiplayer features were removed**: no parties, party chat or teleport, no XP sharing, no scoreboards or leaderboards, no MySQL. On a server, everyone simply has their own skills. A dedicated server reads its own `config/mcmmo/` folder, so change server settings there.

If you want the full multiplayer mcMMO, use the [original mcMMO](https://github.com/mcMMO-Dev/mcMMO) on a Paper or Spigot server. That's what it's made for.

---

## Updating

Replace the old mcMMO file in your `mods` folder with the new one. Your settings and skill levels are kept.

> ⚠️ **An updated default doesn't reach a setting you already have.** When a new version adds a setting, it's added to your files automatically. But when a new version changes a setting's **default**, your file keeps its old value. To get the new default, delete that line (or the whole file) and mcMMO writes it again.

### From mcMMO 1.x to 2.0 — a clean break

**mcMMO 2.0 doesn't read anything older versions saved**, neither settings nor skill levels. Nothing is deleted: the first time 2.0 runs, it moves the old data aside and starts fresh.

- `config/mcmmo/` (all your old settings) is moved to `config/mcmmo-1.x-backup/` when the game starts.
- `saves/<world>/mcmmo/` (that world's skill levels and placed-block record) is moved to `saves/<world>/mcmmo-1.x-backup/` the first time you open that world in 2.0. Blocks you placed before count as natural in 2.0.
- If a backup folder with that name already exists, the next free name is used (`-2`, `-3` …). A backup is never overwritten.
- The game log lists each move, how many files moved, and how to undo it.

**To get your old skill levels back in 2.0:** close the game, then copy your file from `saves/<world>/mcmmo-1.x-backup/players/` into `saves/<world>/mcmmo/players/`. 2.0 reads the v1.5.2 skill file as it is. Step by step: [FAQ](FAQ#my-skill-levels-reset-after-i-updated-to-20).

**To go back to the old version entirely:** close the game, delete the new `mcmmo` folder, rename `mcmmo-1.x-backup` to `mcmmo`, and use the old mcMMO file.

2.0 puts a `mcmmo-format.txt` file in every folder it owns; don't delete it. If 2.0 can't move an old folder (a file is locked by another program), or finds a folder from a **newer** mcMMO, it moves and writes nothing and doesn't start: for the settings folder the game stops while loading; in a world, mcMMO stays off and tells you why in chat.
