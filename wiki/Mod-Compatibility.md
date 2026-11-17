# Mod Compatibility (for mod authors)

This page is for **mod authors and modpack makers** who want mcMMO-SP to pay the right XP for their blocks, items and mobs. If you are a player and want to change a value yourself, see [Configuration → Other mods' items, blocks and mobs](Configuration#other-mods-items-blocks-and-mobs).

Short version: **most mods need nothing.** mcMMO reads your tags when a world starts. When the tags don't say enough, ship one JSON file in your mod's resources. mcMMO is never a dependency: no code, no API, no compile-time link, and your mod runs the same with or without it.

---

## What you get from tags alone

When a world starts, mcMMO reads the tags of every item, block and mob that is not in the `minecraft` namespace:

| Your content | Tag mcMMO reads | What it gets |
|---|---|---|
| A sword, axe, pickaxe, shovel, hoe or spear | `#minecraft:swords`, `#minecraft:axes`, `#minecraft:pickaxes`, `#minecraft:shovels`, `#minecraft:hoes`, `#minecraft:spears` (or `#c:tools/spear`) | It counts as that tool for every skill, super ability and sub-skill. A weapon's tier, which sets how many mobs Serrated Strikes or Skull Splitter hits, comes from its durability measured against the vanilla swords and axes. |
| A bow, crossbow, trident or mace | `#minecraft:enchantable/bow`, `/crossbow`, `/trident`, `/mace` (or `#c:tools/bow`, `/crossbow`, `/trident`, `/mace`) | It counts as that weapon. |
| Armor | `#minecraft:head_armor`, `chest_armor`, `leg_armor`, `foot_armor` | It counts as armor for Unarmored and Repair. |
| An ore | `#c:ores` (and `#minecraft:ores` where your Minecraft version has it) | Mining XP by the tool it needs: `#minecraft:needs_diamond_tool` 2400, `needs_iron_tool` 1300, `needs_stone_tool` 900, none 400. Mining bonus drops on. |
| A block a pickaxe mines | `#minecraft:mineable/pickaxe` | Super Breaker breaks it. |
| Leaves | `#minecraft:leaves` | Tree Feller clears it. |
| A log | `#minecraft:logs` | 70 Woodcutting XP, bonus drops on. |
| A crop | `#minecraft:crops` | 50 Herbalism XP when mature, bonus drops on, and Green Thumb replants it from its own seed. |
| A hostile mob | (no tag: its class extends Minecraft's `Monster`) | Combat XP at a multiplier of 1.0. |
| Gear with durability | the `minecraft:repairable` item component | **Repair:** repaired with the material its vanilla anvil repair takes. **Salvage:** gives back at most what its cheapest crafting or smithing recipe used. Gear no recipe makes from its repair material cannot be salvaged. |

The numbers are the player's to change, in `experience.yml` and `config.yml` under `Mod_Defaults`. A player can also switch the tag defaults off; your file below still applies then.

---

## Shipping a file

Put a JSON file in your mod's resources at:

```text
src/main/resources/data/<your mod id>/mcmmo/compat/<any name>.json
```

Every loader (Fabric, Quilt, NeoForge, Forge) loads a mod's `data/` folder as a data pack, so the same file works on all four with no loader code. A modpack can ship the same file in a normal data pack. The file name is yours; several files are fine.

A complete example (every table is optional; leave out what you don't need):

```json
{
  "$schema": "https://raw.githubusercontent.com/Wulfic/mcMMO-Singleplayer/master/wiki/mcmmo-compat.schema.json",
  "format": 1,
  "block_xp": {
    "mining": { "examplemod:ruby_ore": 1300, "#examplemod:gem_ores": 900 },
    "woodcutting": { "examplemod:palm_log": 90 },
    "excavation": { "examplemod:ash_soil": 40 },
    "herbalism": { "examplemod:chili": 60 }
  },
  "bonus_drops": {
    "mining": ["examplemod:ruby_ore", "#examplemod:gem_ores"],
    "woodcutting": ["examplemod:palm_log"],
    "herbalism": ["examplemod:chili"]
  },
  "combat_xp": { "examplemod:goblin": 2.5 },
  "repair": {
    "examplemod:ruby_sword": { "material": "examplemod:ruby", "minimum_level": 0, "xp_multiplier": 1.0, "minimum_quantity": 2 }
  },
  "salvage": {
    "examplemod:ruby_sword": { "material": "examplemod:ruby", "maximum_quantity": 2, "minimum_level": 0, "xp_multiplier": 1.0 }
  }
}
```

The `$schema` line is optional. It points your editor at [the JSON Schema](https://raw.githubusercontent.com/Wulfic/mcMMO-Singleplayer/master/wiki/mcmmo-compat.schema.json) for completion and checking. mcMMO itself ignores it.

---

## The tables

Every key is a **full id** (`examplemod:ruby_ore`) or a **tag** (`#examplemod:gem_ores`). Ids are lower case.

| Table | Keys | Value | What it does |
|---|---|---|---|
| `block_xp.mining`, `.woodcutting`, `.excavation`, `.herbalism` | blocks | whole XP, 1 or more | XP the block pays that skill when broken, by the same rules as a vanilla block's row in `experience.yml`. |
| `bonus_drops.mining`, `.woodcutting`, `.herbalism` | a list of blocks | — | The skill's bonus drops can double the block's drops. |
| `combat_xp` | mobs (entity types) | a number above 0 | The mob's combat XP multiplier, as in `experience.yml` `Experience_Values.Combat.Multiplier`. |
| `repair` | items | an object, below | How the Repair anvil repairs the item. |
| `salvage` | items | an object, below | What the Salvage anvil gives back for the item. |

**`repair` and `salvage` entries.** Only `material` is required. Anything you leave out is filled in automatically:

| Field | Meaning | Left out |
|---|---|---|
| `material` | The item Repair consumes, or Salvage gives back. A full id; `minecraft:` items are fine here (`"minecraft:iron_ingot"`). | required |
| `minimum_level` | The Repair or Salvage level needed. Whole, 0 or more. | Repair: 0. Salvage: the level vanilla gear of the same material needs. |
| `xp_multiplier` | Scales the XP. Above 0. | 1.0 |
| `minimum_quantity` (`repair`) | How much material a full repair takes. Whole, 1 or more. | Counted from the item's crafting or smithing recipe, else from its name (a `_sword` is 2), else 1. |
| `maximum_quantity` (`salvage`) | The most material an undamaged item gives back. Whole, 1 or more. | Counted from the item's recipe, else from its name. If neither gives a number, the entry is skipped with a warning: add `maximum_quantity`. |

The item must take damage (`max_damage` above 0, and at most 32767, the most Repair and Salvage can hold).

**Tags.** A `#tag` key sets every member of the tag. A tag can be in any namespace (`#c:ores` is fine), but its `minecraft:` members are always skipped. When a file names an id directly and a tag also covers it, the direct entry wins, wherever each sits.

---

## What a file cannot do

- **Change vanilla.** An entry keyed by a `minecraft:` id is rejected. Vanilla values belong to the player's config files alone.
- **Turn something off.** `0` XP is rejected. A player turns a value off with a `0` or `false` row in their own config.
- **Override the player.** The player's rows always win (see below).
- **Change mid-session.** mcMMO reads the files when a world starts. `/reload` and `/datapack enable` while the world is open do not re-read them; leave and rejoin the world.

Smelting, Alchemy, Fishing loot and treasure tables are not in format 1. They would be added as new tables without a format change.

---

## Who wins

For each table and id, mcMMO takes the first of:

1. **The player's row** in `experience.yml`, `config.yml`, `repair.vanilla.yml` or `salvage.vanilla.yml`, keyed by the full id in quotes (`"examplemod:ruby_ore": 1500`). A `0` or `false` row counts and switches that id off.
2. **Mod files.** An entry naming the id directly beats one that reached it through a tag. Between two of the same kind, the file later in data pack order wins, and the server log names both files.
3. **The tag defaults** above, unless the player switched them off.
4. Nothing: the block, item or mob pays no XP.

Two packs that ship a file at the **same path** follow the usual data pack rule: the higher pack's copy is the only one read, and the log says so.

---

## Checking your file

mcMMO never ignores a problem silently. Everything it finds is in the server log (`logs/latest.log`, or the game log in singleplayer) under **`mcMMO/ModCompat`**; repair and salvage results are summed up under **`mcMMO/ModGear`**.

- **The whole file is refused**, with one `ERROR` naming the file, when it is not valid JSON, is not a JSON object, has no `format`, or has a `format` newer than this mcMMO reads. A refused file contributes nothing; it is never half-read.
- **One entry is skipped**, with a `WARN` naming the file and the entry, when its id is not in the game (is the mod installed?), names a `minecraft:` id, has the wrong type, a negative or zero number, or a tag that does not exist. The rest of the file still loads. A key that appears twice is a `WARN` too, and the later value is used.
- **An unknown table, skill or field** is a `WARN` and is skipped, so a newer file still loads what an older mcMMO understands.
- After 25 warnings in one file, the rest are only counted (all of them are at `DEBUG`).
- Each file ends with one `INFO` line of accepted and rejected entries, and the session with one summary:

```text
[mcMMO/ModCompat]: Mod compat files: 1 read, 0 refused; values: block_xp 5, bonus_drops 4, combat_xp 1, repair 1, salvage 1.
```

**In game,** [`/mcmmo inspect`](Commands#mcmmo-inspect) shows what mcMMO pays for the item you hold and the block and mob you look at, and where each value came from: your file and its data pack, a tag default, a player's row, or an automatic Repair or Salvage entry. `/mcmmo inspect block examplemod:ruby_ore` does the same for any id, also from the server console.

---

## Versions

`format` is the schema version. It goes up only for a change an older mcMMO could misread. New tables, skills and fields are added without changing it, which is why an older mcMMO skips what it doesn't know with a warning. A newer mcMMO keeps reading every format it ever shipped. An older mcMMO refuses a file with a newer `format` as a whole.

**Format 1** is read by mcMMO-SP **2.0.0 and later**, on Minecraft 26.1 and later, on Fabric, Quilt, NeoForge and Forge.
