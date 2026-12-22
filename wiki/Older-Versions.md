# Older Versions

This page is for players on an **older mcMMO-SP jar**: **v1.5.2** (Minecraft 1.21.11) or the **v1.4.0** jars (Minecraft 1.21 – 1.21.10). Everything else in this wiki describes **2.0 and later**, for Minecraft 26.1 – 26.3.

These older jars are **no longer updated**, but they're **still published and still work**. New fixes and features only go into 2.0.

> **Moving to 2.0?** 2.0 starts fresh: it doesn't read the old versions' settings or skill levels. Nothing is deleted, and you can bring your levels back by hand. See [FAQ → My skill levels reset after updating](FAQ#my-skill-levels-reset-after-i-updated-to-20).

---

## Download and install

Download from the [Releases page](https://github.com/Wulfic/mcMMO-Singleplayer/releases). These jars are **Fabric only**.

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.19.3 or newer.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
3. Put the mcMMO jar for your Minecraft version (table below) in your `mods` folder.

They need Java 21 or newer. They do **not** use Forge Config API Port.

| Minecraft | Jar file | Fabric API | Mod Menu | Cloth Config |
|---|---|---|---|---|
| **1.21.11** (v1.5.2) | `mcmmo-1.5.2+mc1.21.11.jar` | `0.141.4+1.21.11` | `17.0.0` | `21.11.153` |
| **1.21.9 – 1.21.10** | `mcmmo-1.4.0+mc1.21.9-1.21.10.jar` | `0.138.4+1.21.10` | `16.0.1` | `20.0.149` |
| **1.21.6 – 1.21.8** | `mcmmo-1.4.0+mc1.21.6-1.21.8.jar` | `0.136.1+1.21.8` | `15.0.2` | `19.0.147` |
| **1.21.5** | `mcmmo-1.4.0+mc1.21.5.jar` | `0.128.2+1.21.5` | `14.0.2` | `18.0.145` |
| **1.21.4** | `mcmmo-1.4.0+mc1.21.4.jar` | `0.119.4+1.21.4` | `13.0.4` | `17.0.144` |
| **1.21.2 – 1.21.3** | `mcmmo-1.4.0+mc1.21.2-1.21.3.jar` | `0.114.1+1.21.3` | `12.0.1` | `16.0.143` |
| **1.21 – 1.21.1** | `mcmmo-1.4.0+mc1.21-1.21.1.jar` | `0.116.15+1.21.1` | `11.0.4` | `15.0.140` |

The `+mc…` part of the file name is the Minecraft versions the jar runs on: one version (`+mc1.21.5`) or a range (`+mc1.21.6-1.21.8`, which includes 1.21.7). The Fabric API, Mod Menu and Cloth Config columns are the versions each jar was tested with.

Before 2.0, Minecraft 26.x also had Fabric-only v1.5.2 jars (`mcmmo-1.5.2+mc26.3.jar` and so on). 2.0 replaced them and they've been taken down: use the 2.0 jar for your version.

Below Minecraft 1.21 there has never been a build.

---

## The settings screen on v1.5.2 and older

You need **both** [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config), in the versions from the table above. Then click **Mods**, pick **mcMMO**, and click its configure button.

| You installed | What you get |
|---|---|
| **Both** | The full settings screen. |
| **Mod Menu only** | The button opens a small screen with an **Open Config Folder** shortcut instead. |
| **Neither** | No screen. Edit the files in `.minecraft/config/mcmmo/` by hand; the mod works the same. |

The screen has the same eight tabs as 2.0's (see [Settings](Settings)), but it saves your changes straight into the `.yml` files (`config.yml`, `experience.yml`, `advanced.yml`, `coreskills.yml`). There is **no `settings.toml`** on these jars, so every recipe on [Configuration](Configuration) applies as written, using the `.yml` key. Changes apply the next time you load a world.

---

## What depends on your Minecraft version

Every Minecraft version 2.0 supports has everything. On the older jars, two things depend on your Minecraft version:

| Feature | Needs | On older versions |
|---|---|---|
| **The [Spears](Skills#spears) skill** | **1.21.11+** | Spears don't exist below 1.21.11, so the skill is **switched off**: no XP, no perks, no XP bar, no `/mcstats` line. `/mcstats spears` says it's your Minecraft version, not a setting. On the settings screen its **Skills** switch is greyed out rather than hidden, and its tooltip says why. Your level in it is kept. |
| **Copper gear**: [Repair](Skills#repair) and [Salvage](Skills#salvage-child) of copper equipment, copper gear as [Fishing](Skills#fishing) treasure, `copper_nugget` from Hylian Luck, [Smelting](Skills#smelting-child)'s copper nugget, and copper swords and axes in [Serrated Strikes / Skull Splitter](Super-Abilities#serrated-strikes-and-skull-splitter-who-else-gets-hit) | **1.21.9+** | Those parts simply do nothing. Everything else in Repair, Salvage, Fishing and Smelting works normally. |

Nothing else depends on the version. mcMMO asks the game what exists instead of keeping its own list.

---

## Other differences on the older jars

- **Pets and bow range.** On v1.5.2 and older, your pets still ignore what you shoot more than 16 blocks away; 2.0 fixed this.
- **Hitting tamed creatures.** v1.5.2 and older pay full combat XP for hitting a tamed creature, your own pets included. 2.0 pays nothing for hitting your own pet.
- **No mod-compat files.** The `data/<namespace>/mcmmo/compat/*.json` files on [Mod Compatibility](Mod-Compatibility) are read by 2.0 only.
