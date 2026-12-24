# Differences from upstream mcMMO

This is a **port**, not a fork that tracks upstream. It targets single-player, and a large amount of mcMMO exists only to serve a multiplayer server. That part was removed rather than disabled.

---

## Added

**Eight primary skills upstream doesn't have**, plus a restructure.

### The movement group

**Acrobatics is replaced by three brand-new primary skills**, one per medium you travel through:

| New skill | Trained by |
|---|---|
| **Parkour** | Sprinting on land (also fall/roll/dodge) |
| **Swimming** | Swimming |
| **Flying** | Elytra gliding |

Seven sub-skills are new: **Fleet Footed, Athlete, Smash, Lead Lungs, Glide, Lake Raider, Solar Wings**, plus the **Second Wind** super ability.

**Every perk is gated on the skill that pays for it.** Two of them — Fleet Footed and Second Wind — work in all three mediums, so each of the three skills gets its own copy rather than all three sharing one gated on the average. That average was the problem: it made some perks literally unreachable for a player who committed to one medium. Full details: [Movement Skills](Movement-Skills#why-every-perk-sits-on-the-skill-that-earns-it).

### Stealth

Trained by sneaking. **Padfoot**, **Assassin** (backstab), **Smoke Bomb** super ability. Full details: [Stealth](Stealth).

### Unarmored

Trained by taking damage with every armour slot empty. **Iron Skin** (real armour points at four tiers) and **Thorny Skin**. Full details: [Unarmored](Unarmored).

### Husbandry

The livestock lifecycle — six XP verbs (breed, raise, feed a baby, shear, harvest a hive, milk or brush), eight passives and the **Herdsman's Call** super ability. Its boundary against Taming is **the verb, never the species**: Taming pays once for making an animal yours, Husbandry pays repeatedly for what you do with it afterwards. Full details: [Husbandry](Husbandry).

### Hunter

A combat skill that is **not a weapon skill** — it cares only what died, never what you swung. It is the only skill in the mod that progresses on two independent axes: an ordinary XP level, and a per-creature kill counter that grants permanent bonus damage against *that* creature. It is also the only combat skill paid **per kill** rather than per hit. Full details: [Hunter](Hunter).

### Cooking

**Smelting's other half.** The two skills share the furnace and split it by input — ore pays Smelting, food pays Cooking, never both. Three passives (**Master Chef**, **Power Cook**, **Kitchen Efficiency**), no super ability, and a single anti-farm gate (`Max_Cooks_Per_Hour`) because an item carries no record of where it came from. Full details: [Cooking](Cooking).

### Other mods' content

**From 2.0:** another mod's ores, logs, crops, weapons, tools, armor and hostile mobs get mcMMO values from their tags, modded gear works at the Repair and Salvage anvils, and a mod can ship its own values in a small JSON file. `/mcmmo inspect` shows what any block, item or mob pays and why. Players: [Configuration](Configuration#other-mods-items-blocks-and-mobs). Mod authors: [Mod Compatibility](Mod-Compatibility).

### The speed-normalised XP model

Movement and sneak XP are paid **per second** of travel with distance clamped at a reference speed, rather than per block. This is a genuinely new XP model, and it exists so that speed buffs aren't XP multipliers and so a movement skill can't accelerate its own levelling. [Explanation](Movement-Skills#how-movement-xp-works).

---

## Changed

### Combat XP is per hit, not per kill

A deliberate ruling that shifts the whole combat XP rate. A tanky mob you hit fifteen times pays fifteen times.

### Limit Break ships off, and off is invisible

All eight Limit Break sub-skills **are** implemented here. They ship **disabled**.

Upstream gates the mechanic behind `Skills.General.LimitBreak.AllowPVE`, which effectively means "PVP only". Single-player has no PVP, so leaving that gate shut would make it unreachable and opening it by default would be a large unannounced buff: against mobs the bonus is *not* nerfed the way it is against a lightly-armoured player. Rank N grants a flat **+N damage**, from +1 at level 100 up to **+10 at level 1000** — more than a diamond sword's base damage.

So it is a deliberate opt-in. **While it is off it is completely invisible**: no damage, no `/mcstats` entry, no rank plaques, nothing nagging you about a mechanic you aren't using. Turn it on in **Settings → Abilities → Limit Break**, or set `AllowPVE: true` in `advanced.yml`.

> ⚠️ Once on, the bonus applies to **every non-player entity**. If you run mods that add humanoid NPCs, those NPCs take the full bonus damage from your hits too.

### The per-skill screen shows more

`/mining`, `/swords`, `/archery`, … work as they do upstream, and `/mcstats <skill>` is the same screen. It shows strictly more than upstream's: not just your ranks, but the **live computed value of every sub-skill effect at your current level**. `/acrobatics` says where that skill's perks went. Upstream's `/mmoinfo <sub-skill>` is `/<skill> <sub-skill>` here (`/mining blast-mining`): the description, your rank, the whole rank ladder, what unlocks next and the current values. See [Commands](Commands#per-skill-commands-mining-swords-).

### Skill data is per world

Stored in `<world save>/mcmmo/players/`, not in a global profile or a database. Copying a world copies its skills.

### Behaviour differences worth knowing

| Change | Detail |
|---|---|
| **Horseback harvesting pays nothing** | `Prevent_AFK_Leveling` is shipped **on** (upstream ships the key but never consults it). |
| **A chorus tree or a cactus pays for every block that falls** | The multi-block traversal now actually runs. On 2.0 jars a cactus broken in the middle pays for itself and what is above it; the blocks below stay standing and pay when you break them. **v1.5.2 and older** also pay for the cactus below the break. |
| **Sub-100 Repair destroys all enchantments** | Faithful to upstream, but a harsh surprise. Get an Arcane Forging rank first, and know that even then each enchantment survives only 10 % of the time at rank 1 (60 % at rank 8). |
| **Placed blocks are tracked across restarts** | Place → quit → reopen → mine still pays nothing. |
| **Old Acrobatics progress zeroes out** | Child skills have no save key, so there's nothing to migrate to. See [Movement Skills](Movement-Skills). |
| **Tamed pets follow you through a teleport** | An override of *vanilla*, not of upstream mcMMO — a pet outside your simulation distance stops being ticked and never runs its follow goal. Same world only; sitting pets stay. `Skills.Taming.Pets_Follow_Teleport: false` restores vanilla. |
| **Splash and lingering Saturation brew from fern** | Upstream's `potions.yml` names *tall grass* for turning a splash or lingering Awkward potion into Saturation, but tall grass is in no Concoctions tier, so that brew never happens there. On 2.0 jars it is **fern** (tier 6), as the normal Saturation potion already was, and an existing `potions.yml` is moved over on its next load, keeping whatever potion you had pointed it at. **v1.5.2 and older** carry upstream's line. |
| **Lingering Wind Charging brews and pays** | Upstream's `potions.yml` spells the lingering Wind Charging section `LINGERING_POTION_WIND_CHARGING` (no `OF_`), while the splash potion's dragon's-breath brew names `LINGERING_POTION_OF_WIND_CHARGING`, so mcMMO never recognises that brew: vanilla makes the potion and no Alchemy XP is paid. On 2.0 jars the section is spelt to match, and an existing `potions.yml` has the section renamed on its next load, keeping any edits you made to it. **v1.5.2 and older** carry upstream's spelling. |
| **Copper weapons cleave like stone** | Serrated Strikes and Skull Splitter strike more creatures the better the weapon, and upstream's ladder predates copper tools, so a copper sword or axe struck nobody else. On 2.0 jars copper strikes 2, as stone does (vanilla gives the two the same damage bonus). **v1.5.2 and older** carry upstream's gap. See [Super Abilities](Super-Abilities#serrated-strikes-and-skull-splitter-who-else-gets-hit). |
| **Gore is a chance** | Upstream's Gore doubles every bite your wolves land once it unlocks, while `/mcstats` shows a chance that does nothing. On 2.0 jars Gore rolls that chance: up to 100 % at Taming 1000, so 15 % at its unlock (150). **v1.5.2 and older** double every bite. |
| **Holy Hound unlocks at its own rank** | Upstream's code unlocks Holy Hound with Environmentally Aware (Taming 100), while its `skillranks.yml` entry, `/mcstats` and its advancement all say 350. On 2.0 jars it unlocks at 350. **v1.5.2 and older** heal from Taming 100. |
| **A turtle shell is armour** | Upstream's armour list names `turtle_shell`, an item id no Minecraft version has (the turtle shell is `turtle_helmet`), so a creature wearing one counts as unarmoured: Greater Impact knocks it back and Armor Impact never wears it. On 2.0 jars a turtle shell is armour. **v1.5.2 and older** carry upstream's id. |
| **Super Breaker readies on storage blocks, concrete and terracotta** | Upstream's list of blocks a pickaxe is meant for names many of them by their wiki titles (`block_of_iron`), by 1.17 snapshot names (`semi_weathered_cut_copper_slab`) or by a category (`concrete`), none of which is a block id, so a readied pickaxe never fired Super Breaker on an iron, gold, diamond, emerald, netherite, redstone, coal, quartz, amethyst or lapis block, on concrete, glazed or dyed terracotta, on a chain, an enchanting table, a weighted pressure plate, copper blocks or most cut copper slabs and stairs. On 2.0 jars every one of them is listed by its real id. **v1.5.2 and older** carry upstream's names. |
| **Super Breaker readies on every block a pickaxe mines** | Even with the ids fixed, upstream's hand-written list misses many blocks a pickaxe is meant for: the copper bulbs, grates, doors, trapdoors, chains, bars and lanterns, deepslate tiles and bricks, the tuff, calcite, resin, sulfur and cinnabar families, most stone slabs, stairs and walls, shulker boxes, raw ore blocks and more (301 blocks on Minecraft 26.4.1). On **2.1.1** jars and newer, every block in vanilla's `#minecraft:mineable/pickaxe` tag readies Super Breaker too. **XP and bonus drops are unchanged:** they still come only from `experience.yml` and `config.yml`, so these blocks pay no Mining XP. |
| **Trick Shot waits for its unlock** | On 2.0 jars a crossbow bolt that hits a block at a glancing angle ricochets, as upstream's does. Upstream checks the bounce cap from the second bounce on, so a player below Trick Shot's unlock (Crossbows 50) still got one ricochet while `/mcstats` said it was locked. Here nothing ricochets before Crossbows 50. **v1.5.2 and older** have no ricochet at all. |
| **Green Thumb waits for its unlock** | Upstream replants a crop you break with a hoe at a chance that grows with Herbalism from level 1, and always under Green Terra, while `/mcstats` hides Green Thumb until Herbalism 250. On 2.0 jars nothing replants below 250, Green Terra included. **v1.5.2 and older** replant from level 1. |
| **Every Hylian Luck treasure can drop** | Upstream ships all ten Hylian Luck treasures at a 100 % chance and tries them top to bottom, so a won roll always gave melon seeds, a carrot or an emerald; the diamond, the nuggets, the apple, the potato, the pumpkin seeds and the cocoa beans could never drop. The 2.0 jars ship graded chances, rarest first ([the shares](Skills#herbalism)). A `treasures.yml` written by an older jar keeps its old values until you delete it. |
| **Rupture explodes** | Upstream describes Rupture as ending explosively and its `advanced.yml` ships `Explosion_Damage`, but no code ever explodes it. On 2.0 jars a bleed that runs its full 5 seconds explodes once on the bleeding creature for 10 / 20 / 30 / 40 damage by rank, as your attack: armour reduces it and it can kill. **v1.5.2 and older** never explode. |
| **A bonus drop repeats the whole drop** | Upstream adds one more of each dropped item that is itself listed under `Bonus_Drops` (two under a triple), and adds nothing when more than one block item drops. Here a bonus round rolls the block's loot again, so everything it drops comes twice: a mature wheat's seeds as well as its wheat, and a Fortune ore's bonus copy gets its own Fortune roll. |
| **A catch inside a second of the last keeps the fish** | Both refuse the Fishing XP for a catch landed within 1 second of the previous one (`ExploitFix.Fishing`), and the catch rolls no treasure. Upstream also deletes the caught item and its experience orb; here you keep both. |
| **Hoppers can be kept out of a brewing stand by slot** | `Prevent_Hopper_Transfer_Ingredients` shuts the ingredient slot to hoppers, droppers and hopper minecarts, and `Prevent_Hopper_Transfer_Bottles` shuts the three bottle slots. Upstream refuses by item instead, so its ingredients switch also blocks blaze-powder fuel and glass bottles; here fuel always goes in. Both ship off. **v1.5.2 and older** ignore both switches. |
| **Tamed pets have a combat stance** | New in this port, not upstream mcMMO. Sneak + right-click a pet you own while holding a bone to switch **all** your pets between *passive* (fight only what you fight) and *aggressive* (idle pets pick the nearest hostile to you). The cost is that the same gesture no longer sits the pet while a bone is in your main hand. Also fixes "my pets ignore what I shoot" — a wolf could not path past its natural 16-block follow range. Switching off Settings → Abilities → **Pet Combat Mode** restores vanilla. |
| **Each player reads their own language** | Upstream sends every message in one language, set by `General.Locale`. On 2.0 jars `General.Locale` is `auto` by default, so each player reads mcMMO in their own client's language, including the settings screens and plaques. Upstream's community translations are used wherever this port kept upstream's English; every other string is machine-translated. See [Translations](Translations). **v1.5.2 and older** are English only. |

---

## Not ported

### Everything multiplayer

- Parties, party chat, party teleport (`/ptp`), party XP sharing
- Admin chat, scoreboards, MOTD and broadcast systems
- MySQL, and all database conversion tooling
- Permission-node integrations (single-player collapses these to op level / config)
- **Daze** (Archery): upstream dazes only another player. It never fires here, so `/mcstats archery` does not list it (2.0 jars; **v1.5.2 and older** still show a Daze chance that does nothing)

### Commands

`/party`, `/ptp`, `/mcchat`, `/mcscoreboard`, `/mmoedit`, `/mcgod`, `/inspect` (another player's stats; `/mcmmo inspect` is a different, new command), `/mctop`, `/mcconvert`, `/skillreset` and the rest of the multiplayer/admin tree. See [Commands](Commands) for what does exist.

### Features

- **Chimaera Wing**
- **Flux Mining** — never ported. Its config knobs were culled rather than left as switches over nothing.

---

## Five super abilities upstream never built

Upstream declares super abilities for Maces, Archery, Crossbows, Tridents and Spears and gives none of them any behaviour. **Maces' Shockwave, Archery's Explosive Shot, Crossbows' Super Shotgun, Tridents' Tempest and Spears' Skewer are new in this port**, designed for it. See [Shockwave](Super-Abilities#shockwave-who-else-gets-hit), [Explosive Shot](Super-Abilities#explosive-shot-what-the-blast-hits), [Super Shotgun](Super-Abilities#super-shotgun-the-fan), [Tempest](Super-Abilities#tempest-the-strike) and [Skewer](Super-Abilities#skewer-the-line).

---

## Blocked, not dropped

Nothing at the moment.

**Alchemy Concoctions** was here up to **v1.5.2**: those jars cannot put mcMMO's own ingredients in a brewing stand at all (vanilla's slot refuses them), so most of the `potions.yml` tree cannot be brewed, and the tiers are not applied. **From 2.0** both work as upstream, with one addition upstream never had: a hopper can feed mcMMO's ingredients too, up to the tier of whoever last used the stand. See [Skills → Alchemy](Skills#alchemy).

---

## Deliberately kept

Some upstream behaviour is surprising but was kept on purpose for faithfulness:

- **Sub-100 Repair strips every enchantment.** Harsh, faithful, flagged rather than fixed.
- **A flower pot is consumed on a failed Hylian Luck roll.** A legacy quirk, preserved.

---

## Relationship to upstream

mcMMO is GPL-3.0 and so is this. Original authors retain copyright; the contributor list is preserved in git history and on the [upstream contributors page](https://github.com/mcMMO-Dev/mcMMO/graphs/contributors).

**If you want the full multiplayer mcMMO experience, use [upstream mcMMO](https://github.com/mcMMO-Dev/mcMMO) on a Paper/Spigot server.** That is what it is for, and it is actively maintained. This port exists for people who want the skill system in single-player, on Fabric, Quilt, NeoForge or Forge.
