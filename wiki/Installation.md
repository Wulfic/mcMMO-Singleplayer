# Installation

## Requirements

| | |
|---|---|
| **Minecraft** | 26.1 – 26.3 on **2.0**, the current line; 1.21.11 **frozen** at v1.5.2; 1.21 – 1.21.10 on the **archived** v1.4.0 jars — see [Supported versions](#supported-versions) |
| **Mod loader** | **Fabric**, **Quilt**, **NeoForge** or **Forge** on 26.1 – 26.3 (one jar carries all four); Fabric only on 1.21.x |
| **Required mods** | Fabric and Quilt: **Fabric API** and **Forge Config API Port**. Forge: **Forge Config API Port**. NeoForge: nothing |
| **Java** | 25 or newer on 26.x; 21 or newer on 1.21.x |

## Supported versions

From **2.0**, mcMMO-SP ships **one jar per Minecraft line**, and each jar carries **every loader**: the same file goes into a Fabric, Quilt, NeoForge or Forge `mods/` folder. The jar's name lists the Minecraft versions it serves and the loaders inside it.

| Minecraft | Jar file |
|---|---|
| **26.3** | `mcmmo-<version>+26.3-Fabric-Quilt-Forge-NeoForge.jar` |
| **26.2** | `mcmmo-<version>+26.2-Fabric-Quilt-Forge-NeoForge.jar` |
| **26.1 – 26.1.2** | `mcmmo-<version>+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar` |

The `≥` entries are minimums: an older build refuses the jar at startup, with a message naming what it needs. Fabric API's column is the version each jar was built and tested with; the jar asks only that some Fabric API is installed.

| Minecraft | Fabric Loader | Fabric API | Forge Config API Port | NeoForge | Forge |
|---|---|---|---|---|---|
| **26.3** | ≥ 0.19.4 | `0.161.0+26.3` | ≥ 26.3.1 | ≥ 26.3.0.99 | ≥ 66.1.9 |
| **26.2** | ≥ 0.19.3 | `0.158.0+26.2` | ≥ 26.2.1 | ≥ 26.2.0.93 | ≥ 65.1.5 |
| **26.1 – 26.1.2** | ≥ 0.19.3 | `0.155.2+26.1.2` | ≥ 26.1.5 | 26.1: ≥ 26.1.0.19-beta · 26.1.1: ≥ 26.1.1.15-beta · 26.1.2: ≥ 26.1.2.124 | 26.1: ≥ 62.0.9 · 26.1.1: ≥ 63.0.2 · 26.1.2: ≥ 64.1.5 |

- **Quilt** runs the Fabric half of the jar, with Fabric API and Forge Config API Port, exactly as Fabric does. It is tested on Quilt Loader 0.30.2.
- **NeoForge on 26.1 and 26.1.1** has only beta builds; NeoForge never published a full release for those two versions.
- **Mod Menu** (optional, Fabric and Quilt) was tested at `21.0.0` on 26.3, `20.0.1` on 26.2 and `18.0.0` on 26.1 – 26.1.2.

### Frozen and archived jars

These jars are **no longer updated**, and they are **still published and still work**. Download them from the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases) and install them as described under [Steps](#steps), Fabric only. What stopped is new development: fixes and features land on 2.0's line only. **2.0 does not read what these jars wrote** (see [the clean break](#from-mcmmo-1x-to-20--a-clean-break)).

| Minecraft | Jar file | Fabric API | Mod Menu | Cloth Config |
|---|---|---|---|---|
| **1.21.11** (frozen, v1.5.2) | `mcmmo-1.5.2+mc1.21.11.jar` | `0.141.4+1.21.11` | `17.0.0` | `21.11.153` |
| **1.21.9 – 1.21.10** | `mcmmo-1.4.0+mc1.21.9-1.21.10.jar` | `0.138.4+1.21.10` | `16.0.1` | `20.0.149` |
| **1.21.6 – 1.21.8** | `mcmmo-1.4.0+mc1.21.6-1.21.8.jar` | `0.136.1+1.21.8` | `15.0.2` | `19.0.147` |
| **1.21.5** | `mcmmo-1.4.0+mc1.21.5.jar` | `0.128.2+1.21.5` | `14.0.2` | `18.0.145` |
| **1.21.4** | `mcmmo-1.4.0+mc1.21.4.jar` | `0.119.4+1.21.4` | `13.0.4` | `17.0.144` |
| **1.21.2 – 1.21.3** | `mcmmo-1.4.0+mc1.21.2-1.21.3.jar` | `0.114.1+1.21.3` | `12.0.1` | `16.0.143` |
| **1.21 – 1.21.1** | `mcmmo-1.4.0+mc1.21-1.21.1.jar` | `0.116.15+1.21.1` | `11.0.4` | `15.0.140` |

They need Fabric Loader ≥ 0.19.3 and Java 21+. Their `+mc…` suffix is the band the jar serves: a single version (`+mc1.21.5`) or a range written out at both ends (`+mc1.21.6-1.21.8`, which covers `1.21.7` too). Before 2.0, 26.x was also shipped this way, Fabric only, one v1.5.2 jar per line (`mcmmo-1.5.2+mc26.3.jar` and so on). 2.0 replaces those, and their releases have been removed; use the 2.0 jar for your version.

### Picking the jar

Pick the jar whose name contains your Minecraft version; the name is the whole answer. That label is only the half you read. The jar also declares the same versions in each loader's own metadata (`fabric.mod.json` for Fabric and Quilt, `neoforge.mods.toml`, `mods.toml` for Forge), which is the half the loader **enforces**: a mismatched install is stopped at startup with a clear message rather than misbehaving quietly. Every loader's list is built from the one list the filename comes from, and a test holds the Fabric half to exactly that list, full releases only.

**Minecraft 1.21.10 and older are not supported** by current development — `1.21` through `1.21.10` are served by the **archived** jars above, whose final release is v1.4.0 and whose jars stay downloadable. Below `1.21` there has never been a build. The whole `26.x` line **is** current: the three 2.0 jars cover `26.1`, `26.1.1`, `26.1.2`, `26.2` and `26.3`.

### What differs between bands

Only two features depend on what your Minecraft version actually contains. Every version 2.0 supports has both, so this table matters only for the frozen and archived jars:

| Feature | Needs | On older bands |
|---|---|---|
| **The [Spears](Skills#spears) skill** | **1.21.11+** | Spear items don't exist below 1.21.11, so the skill is **switched off** — no XP, no procs, no XP bar and no `/mcstats` line. `/mcstats spears` tells you it's the Minecraft version rather than a config setting, so you aren't sent to edit a `coreskills.yml` key that cannot help. |
| **Copper gear** — [Repair](Skills#repair) and [Salvage](Skills#salvage-child) of copper equipment, copper gear as [Fishing](Skills#fishing) treasure, `copper_nugget` from Hylian Luck, [Smelting](Skills#smelting-child)'s copper nugget XP row, and copper swords and axes in [Serrated Strikes / Skull Splitter](Super-Abilities#serrated-strikes-and-skull-splitter-who-else-gets-hit) | **1.21.9+** | Those config rows find nothing to match and sit inert. Everything else in Repair, Salvage, Fishing and Smelting works normally. |

Nothing else is version-gated. mcMMO asks the game's own registries what exists rather than carrying a table of version numbers, so no band has to be told what it can furnish — which is also why a skill that *is* available never needs a per-version config tweak.

## Steps

**Fabric or Quilt**

1. Install [Fabric Loader](https://fabricmc.net/use/) or [Quilt Loader](https://quiltmc.org/install/) for your Minecraft version (minimums in the table above).
2. Drop [Fabric API](https://modrinth.com/mod/fabric-api) and [Forge Config API Port](https://modrinth.com/mod/forge-config-api-port) into `.minecraft/mods/`.
3. Drop the mcMMO jar whose name contains your Minecraft version, from the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases), into `.minecraft/mods/`. See [Supported versions](#supported-versions).
4. Launch the game. Configs are generated on first world load.

**NeoForge**

1. Install [NeoForge](https://neoforged.net/) for your Minecraft version.
2. Drop the mcMMO jar whose name contains your Minecraft version into `.minecraft/mods/`. Nothing else is needed: NeoForge has Forge Config API Port's part built in.
3. Launch the game.

**Forge**

1. Install [Forge](https://files.minecraftforge.net/) for your Minecraft version.
2. Drop [Forge Config API Port](https://modrinth.com/mod/forge-config-api-port) and the mcMMO jar whose name contains your Minecraft version into `.minecraft/mods/`.
3. Launch the game.

**The frozen and archived jars** (1.21.x, Fabric only): Fabric Loader, then Fabric API, then the mcMMO jar whose `+mc…` label contains your Minecraft version. They do not use Forge Config API Port.

That's it. A required mod that is missing stops the game at startup with a message naming it, and nothing needs configuring before you play. Forge Config API Port reads mcMMO's [`settings.toml`](Configuration#settingstoml-20-jars).

Optionally add, on Fabric and Quilt, **Mod Menu** (plus **Cloth Config** on v1.5.2 and older) for an in-game settings screen (NeoForge and Forge have one built in: **Mods** → mcMMO → **Config**), and **Advancement Plaques** for fancier milestone popups — see [Optional Integrations](Optional-Integrations). None of them are bundled and none are required.

---

## Where things go

### Configuration — global, one copy

```
.minecraft/config/mcmmo/
```

Written on first load. See [Configuration](Configuration) for what each file controls.

### Save data — per world

```
<world save>/mcmmo/players/
```

Skill data is stored **per world, not globally**. Each player gets their own flat file.

This has consequences worth knowing:

- **Copying a world copies its skills.** Backing up a world backs up your progression.
- **Deleting the `mcmmo` folder resets progression for that world only.** Other worlds are untouched.
- **A new world starts you at zero.** There is no global profile.

The same folder also holds `placed_blocks.dat`, the anti-exploit record of blocks you placed yourself (so you can't farm XP by placing and re-breaking the same block, across restarts).

---

## Single-player, LAN and servers

The mod runs on both sides, client and server, on every loader. It is built and tested for **single-player**. Before a release, each jar is also booted on a real dedicated server for every loader and Minecraft version it claims, but no test plays on one.

> ⚠️ **Multiplayer is best-effort and is not a tested configuration.** This section used to state
> plainly that the mod "works in single-player, on an opened-to-LAN world, and on a dedicated Fabric
> server." That was wrong. Until the fix for
> [#14](https://github.com/Wulfic/mcMMO-Singleplayer/issues/14), any player who **joined** another
> person's world crashed the moment they interacted with anything — placing a block, opening a
> crafting table, a furnace or a chest. The host never saw it, because hosting keeps the server in
> the same game the client is running in. The crash is fixed, but nothing in the test suite or the
> smoke harnesses drives a second client, so please report anything that breaks on a server.

But the **multiplayer feature set was removed during the port**, not merely disabled — no parties, no party chat or teleport, no XP sharing, no scoreboards, no admin broadcast tree, no MySQL. On a server, mcMMO-SP is simply "everyone has their own skills, independently."

If you want the full multiplayer experience, use [upstream mcMMO](https://github.com/mcMMO-Dev/mcMMO) on a Paper/Spigot server instead. That is what it is for.

---

## Upgrading

Replace the jar. Config files are **not** overwritten.

> ⚠️ **Editing defaults in the jar does not update an existing config.** On load, mcMMO back-fills keys that are *absent* from your config file, but keys already present on disk are left exactly as they are — including ones you never touched. So if a new release changes a *default*, your existing config keeps the old value silently.
>
> To pick up a changed default, delete the key (or the whole file) and let it regenerate.

### From mcMMO 1.x to 2.0 — a clean break

**mcMMO 2.0 does not read anything mcMMO 1.x wrote**, neither configs nor skill progress. Nothing is deleted. On its first start, 2.0 moves the 1.x data aside whole and starts fresh:

- `config/mcmmo/` (every config) is moved to `config/mcmmo-1.x-backup/`, when the game starts.
- `<world save>/mcmmo/` (that world's skill progress and placed-block record) is moved to `<world save>/mcmmo-1.x-backup/`, the first time you open that world. Blocks you placed under 1.x count as natural under 2.0.
- If that backup name is taken, the next free one is used (`-2`, `-3` …); an existing backup is never overwritten.
- The log names each move, the number of files, and how to go back.

**To go back:** stop the game, delete the new `mcmmo` folder, rename `mcmmo-1.x-backup` to `mcmmo`, and use a 1.x jar.

2.0 marks every folder it owns with a `mcmmo-format.txt` file. If it cannot move a 1.x folder (a file is locked), or finds a folder marked by a newer mcMMO, it moves and writes nothing and does not start: for a config folder the game stops at load, and in a world, mcMMO stays off and tells you why in chat.
