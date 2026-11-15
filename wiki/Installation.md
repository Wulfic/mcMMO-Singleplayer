# Installation

## Requirements

| | |
|---|---|
| **Minecraft** | 26.1 – 26.3 under current development; 1.21.11 **frozen** at v1.5.2; 1.21 – 1.21.10 on the **archived** v1.4.0 jars — see [Supported versions](#supported-versions) |
| **Fabric Loader** | ≥ 0.19.3 |
| **Fabric API** | required |
| **Java** | 25 or newer on the `26.x` bands; 21 or newer on `1.21.x` |

## Supported versions

mcMMO-SP ships **one build per version band**. A band is a run of Minecraft versions across which the mod's Minecraft-facing surface is identical, so a single jar covers all of them.

> These are the **v1.5.2** jars. The 26.x release changes this table — four loaders (Fabric, Quilt, NeoForge, Forge), and Forge Config API Port in place of Cloth Config — and it is rebuilt with that release.

| Minecraft | Jar file | Fabric API | Mod Menu | Cloth Config |
|---|---|---|---|---|
| **26.3** | `mcmmo-<version>+mc26.3.jar` | `0.161.0+26.3` | `21.0.0` | `26.3.158` |
| **26.2** | `mcmmo-<version>+mc26.2.jar` | `0.158.0+26.2` | `20.0.1` | `26.2.155` |
| **26.1 – 26.1.2** | `mcmmo-<version>+mc26.1-26.1.2.jar` | `0.155.2+26.1.2` | `18.0.0` | `26.1.154` |
| **1.21.11** | `mcmmo-<version>+mc1.21.11.jar` | `0.141.4+1.21.11` | `17.0.0` | `21.11.153` |

### Archived bands — final release **v1.4.0**

These six bands are **no longer updated**, and their **jars are still published and still work**. v1.4.0 is their final release: download it from the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases) exactly as before, and install it exactly as described below. What stopped is new development — later fixes and features land on the `26.x` bands in the table above. `1.21.11` is **frozen**: its v1.5.2 jar stays downloadable, and it gets no further updates.

| Minecraft | Jar file | Fabric API | Mod Menu | Cloth Config |
|---|---|---|---|---|
| **1.21.9 – 1.21.10** | `mcmmo-1.4.0+mc1.21.9-1.21.10.jar` | `0.138.4+1.21.10` | `16.0.1` | `20.0.149` |
| **1.21.6 – 1.21.8** | `mcmmo-1.4.0+mc1.21.6-1.21.8.jar` | `0.136.1+1.21.8` | `15.0.2` | `19.0.147` |
| **1.21.5** | `mcmmo-1.4.0+mc1.21.5.jar` | `0.128.2+1.21.5` | `14.0.2` | `18.0.145` |
| **1.21.4** | `mcmmo-1.4.0+mc1.21.4.jar` | `0.119.4+1.21.4` | `13.0.4` | `17.0.144` |
| **1.21.2 – 1.21.3** | `mcmmo-1.4.0+mc1.21.2-1.21.3.jar` | `0.114.1+1.21.3` | `12.0.1` | `16.0.143` |
| **1.21 – 1.21.1** | `mcmmo-1.4.0+mc1.21-1.21.1.jar` | `0.116.15+1.21.1` | `11.0.4` | `15.0.140` |

Every band needs Fabric Loader ≥ 0.19.3. The `1.21.x` bands need Java 21+; the `26.x` line needs Java 25+, because that is Minecraft's own requirement there. The `+mc…` suffix on the filename is the band that jar serves — a single version (`+mc1.21.5`) or a range written out at both ends (`+mc1.21.6-1.21.8`, which covers `1.21.7` too). On the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases), pick the jar whose label contains your Minecraft version; the filename is the whole answer, so there is nothing to cross-reference.

That label is only the half you read. Each jar also declares the same band as a dependency range in `fabric.mod.json`, which is the half Fabric Loader **enforces** — a mismatched install is stopped at startup with a clear message rather than misbehaving quietly. A test keeps the two in agreement, so a filename promising a version the loader would refuse fails the build instead of reaching this page.

**Minecraft 1.21.10 and older are not supported** by current development — `1.21` through `1.21.10` are served by the **archived** bands above, whose final release is v1.4.0 and whose jars stay downloadable. Below `1.21` there has never been a build. The whole `26.x` line **is** current: three bands in the first table above cover `26.1`, `26.1.1`, `26.1.2`, `26.2` and `26.3`.

### What differs between bands

The mod is the same on every band. Only two features depend on what your Minecraft version actually contains:

| Feature | Needs | On older bands |
|---|---|---|
| **The [Spears](Skills#spears) skill** | **1.21.11+** | Spear items don't exist below 1.21.11, so the skill is **switched off** — no XP, no procs, no XP bar and no `/mcstats` line. `/mcstats spears` tells you it's the Minecraft version rather than a config setting, so you aren't sent to edit a `coreskills.yml` key that cannot help. |
| **Copper gear** — [Repair](Skills#repair) and [Salvage](Skills#salvage-child) of copper equipment, copper gear as [Fishing](Skills#fishing) treasure, `copper_nugget` from Hylian Luck, [Smelting](Skills#smelting-child)'s copper nugget XP row, and copper swords and axes in [Serrated Strikes / Skull Splitter](Super-Abilities#serrated-strikes-and-skull-splitter-who-else-gets-hit) | **1.21.9+** | Those config rows find nothing to match and sit inert. Everything else in Repair, Salvage, Fishing and Smelting works normally. |

Nothing else is version-gated. mcMMO asks the game's own registries what exists rather than carrying a table of version numbers, so no band has to be told what it can furnish — which is also why a skill that *is* available never needs a per-version config tweak.

## Steps

1. Install [Fabric Loader](https://fabricmc.net/use/) (≥ 0.19.3) for your Minecraft version.
2. Drop [Fabric API](https://modrinth.com/mod/fabric-api) into `.minecraft/mods/`.
3. Drop the mcMMO jar for your band from the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases) into `.minecraft/mods/` — the one whose `+mc…` label contains your Minecraft version. See [Supported versions](#supported-versions).
4. Launch the game. Configs are generated on first world load.

That's it. mcMMO has no other hard dependencies, and nothing needs configuring before you play.

> **From the 26.x release**, mcMMO also needs **[Forge Config API Port](https://modrinth.com/mod/forge-config-api-port)** in `mods/` on Fabric, Quilt and Forge (NeoForge has it built in). Without it the game stops at startup with a message naming it. It reads mcMMO's [`settings.toml`](Configuration#settingstoml-26x-jars).

Optionally add **Mod Menu** (plus **Cloth Config** on v1.5.2 and older) for an in-game settings screen, and **Advancement Plaques** for fancier milestone popups — see [Optional Integrations](Optional-Integrations). None of them are bundled and none are required.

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

The mod declares `"environment": "*"` and runs on both sides. It is built, tested and smoke-tested for **single-player**.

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
