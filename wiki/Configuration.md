# Configuration

This page is about mcMMO's **config files**, for when you want to change more than the in-game settings screen offers: how much XP each block or mob is worth, what each perk does at each rank, loot tables, and so on.

> **Just want to change a setting?** Most things people change are on the in-game settings screen. See **[Settings](Settings)**, which lists every one of them and how to open the screen.

All the files are in:

```
.minecraft/config/mcmmo/
```

(With a launcher like CurseForge, Prism or Modrinth, it's the `config/mcmmo/` folder of your instance.) They're created the first time you load a world. Edit them in any text editor, with the game **closed**. Changes apply the next time you load a world.

---

## settings.toml (2.0 jars)

**`settings.toml`** holds everything on the in-game [settings screen](Settings). For those settings, **it is the only file mcMMO reads.** The same settings still appear in the `.yml` files below, but mcMMO ignores those copies (the game log lists them, and warns when one differs).

So, before you edit a `.yml` file, check whether the setting is on [Settings](Settings#every-setting). If it is, change it on the screen or in `settings.toml`. Editing the `.yml` copy does nothing.

The recipes on this page say which file each setting is in. On **v1.5.2 and older** there is no `settings.toml`: use the `.yml` key, as described on [Older Versions](Older-Versions#the-settings-screen-on-v152-and-older).

More about how `settings.toml` behaves (fixing out-of-range numbers, a broken file, resetting): [Settings → Or edit the file](Settings#or-edit-the-file).

---

## ⚠️ The one thing to know first

**A setting missing from your file is added for you. A setting already in your file is never changed.**

When mcMMO loads, it adds any settings your files don't have yet, so a new setting in a new version reaches you automatically. But it never touches a value that's already there. So when an update changes a **default**, your file keeps the old value. To get the new default, delete that line (or the whole file) and mcMMO writes it again, comments included.

If something in game doesn't match what this wiki says the default is, check your file first.

Saving is crash-safe: mcMMO writes a new copy and then swaps it in, so a crash mid-save leaves your old file intact. Your own comments in a `.yml` file are kept.

---

## The files

| File | What's in it |
|---|---|
| `settings.toml` | **2.0 only.** Everything on the in-game [settings screen](Settings). Wins over the same settings in the files below. |
| `config.yml` | General options: the language (`General.Locale`), bonus-drop lists, the items that trigger Second Wind, Smoke Bomb, Herdsman's Call and the pet stance, the Repair and Salvage anvil blocks, pet teleporting, Cooking's food effects. (Its screen settings are in `settings.toml` on 2.0.) |
| `advanced.yml` | **The numbers behind every perk**: chances, damage bonuses, durations, caps. |
| `experience.yml` | **How much XP everything pays**: every block, mob, item and action, per skill, plus the XP curve and modded content's defaults. (Its screen settings, including all the anti-cheat checks, are in `settings.toml` on 2.0.) |
| `skillranks.yml` | The level at which each perk's ranks unlock, for both level scales (Retro Mode on and off). |
| `coreskills.yml` | Turning whole skills off. **On 2.0 this file isn't read**: use Settings → **Skills** instead. |
| `treasures.yml` | Excavation loot and Hylian Luck treasure. |
| `fishing_treasures.yml` | Fishing treasure, enchantments and Shake drops. |
| `repair.vanilla.yml` | What can be repaired, and with what. |
| `salvage.vanilla.yml` | What can be salvaged, and what you get back. |
| `potions.yml` | Alchemy's brewing recipes. |
| `sounds.yml` | Each mcMMO sound: on/off, volume and pitch. |
| `hidden.yml` | Internal values. ⚠️ **The only config that is never written to disk**: mcMMO reads it from inside the mod file, so you won't find it in `config/mcmmo/` and can't change it. |

---

## How do I…

### Turn a whole skill off

Settings → **Skills** → switch the skill off (in `settings.toml`: `[skills]`, for example `mining_enabled = false`). On v1.5.2 and older it's `coreskills.yml`:

```yaml
Mining:
    Enabled: false
```

Off means **completely** off: no XP from anything, no perks, no super ability, no XP bar, no line in `/mcstats`, no milestone popups.

**Your level and XP are kept.** Switch the skill back on and you're exactly where you left off, so this can't be used to reset a skill.

There's **no switch for a single perk.** To remove one perk but keep the skill, set its chance or bonus to `0` in `advanced.yml`, or push its unlock level out of reach in `skillranks.yml`.

#### Salvage and Smelting

These two are **child skills**: their level is the average of two other skills (Salvage: Repair and Fishing; Smelting: Mining and Repair), so it keeps rising even while they're switched off. Switching one off stops its perks and its `/mcstats` line.

### Make levelling faster or slower

Settings → **Experience** → **Global XP Multiplier** (`experience_formula_multiplier_global`): `2` is twice as fast, `0.5` half. Settings → **XP Multipliers** does the same for one skill.

To change what one particular block, mob or action pays, edit its value under `Experience_Values` in `experience.yml`. See [XP and Levelling](XP-and-Levelling).

### Switch from 1–1000 back to 1–100

Settings → **General** → switch off **Retro Mode** (`general_retro_mode_enabled`). Both level scales are already in every file, so nothing else needs changing. Best done before you start a world.

### Stop super abilities going off while you build

Type **`/mcability`** in game: it toggles abilities off and on, instantly. Or Settings → **Abilities** → **Only Activate When Sneaking** (`abilities_activation_only_activate_when_sneaking`).

### Restore the original mcMMO's off-hand rule

The original mcMMO won't ready a tool while you hold anything in your off hand (unless you sneak or ride something). Since readying is how every super ability starts, that switches them **all** off while you carry, say, a torch. This mod ships with the rule off. To turn it on: Settings → **Abilities** → **Off-Hand Item Blocks Readying** (`abilities_activation_offhand_blocks_readying`).

With it on, you get an occasional reminder when your off hand blocks a ready, so it never fails silently. mcMMO only looks at your **main hand** for the tool, so a pickaxe in your off hand readies nothing either way.

### Change the items that trigger abilities

In `config.yml` (these name an item, so they're not on the settings screen):

```yaml
Skills:
    Movement:
        Second_Wind_Item: FEATHER
    Stealth:
        Smoke_Bomb_Item: GUNPOWDER
    Husbandry:
        Herdsmans_Call_Item: GOAT_HORN
    Taming:
        Pet_Combat_Mode:
            Toggle_Item: BONE
```

The items aren't used up. **Give each a different item.** Second Wind, Smoke Bomb and Herdsman's Call all react to the same "use item" action, so two on one item means one fires and the other complains. Sharing the pet-stance item with one of them is worse: a single click fires that ability **and** switches your pets' stance.

A name that isn't a real item makes that gesture do nothing, silently, so check the spelling against the item's in-game id.

### Change the Repair and Salvage anvils

In `config.yml`:

```yaml
Skills:
    Repair:
        Anvil_Material: IRON_BLOCK
    Salvage:
        Anvil_Material: GOLD_BLOCK
        Confirm_Required: true
```

### Stop pets following you through a teleport

In `config.yml`:

```yaml
Skills:
    Taming:
        Pets_Follow_Teleport: true
        Pets_Follow_Teleport_Radius: 128
```

On by default: your pets within 128 blocks of where you **left** come with you when you teleport. `false` is vanilla behaviour: pets left far behind stop moving and never catch up. A sitting, leashed or ridden pet is never moved, and moving between dimensions isn't covered.

### Change how your pets pick their fights

Your pets have a **combat stance**: *passive* (they only fight what you fight) or *aggressive* (idle pets attack the nearest hostile mob near you). It applies to all your pets at once. To switch it, sneak and right-click any of your pets while holding a bone (the item is `Toggle_Item` in `config.yml`). More on [Skills → Taming](Skills#taming).

The rest is on Settings → **Abilities**:

- **Pet Combat Mode**: off turns off the stance gesture, the aggressive mode and the chase-range fix, restoring vanilla pet behaviour exactly.
- **Pets: Aggressive Search Radius** (default 32): how far **from you** an aggressive pet looks for a fight. It's measured from you, not from each pet, so the pack fights near you.
- **Pets: Chase Range** (default 32): how far a pet will chase a target. This is the fix for "my pets ignore what I shoot": a wolf normally gives up past 16 blocks. Applies in both stances. ⚠️ Raise it with care: the game's pathfinding cost grows with the **cube** of this number. The maximum is 64.
- **Pets: Aggressive Check Interval** (default 20 ticks = 1 second): how often aggressive pets look for a new fight. Lowering it gains nothing.

🔑 The search radius and chase range share the default 32 on purpose: a pet should only pick a fight it can actually walk to. If you change one, check the other.

### Change what cooked food does when you eat it

In `config.yml`:

```yaml
Skills:
    Cooking:
        Power_Cook_Effects:
            Cooked_Beef: STRENGTH
            Bread: SPEED
```

Delete a line to turn that one off. An unknown effect name turns that line off and logs a warning once. The effect is always level 1.

⚠️ **Never use an effect that fires every tick:** Saturation, Instant Health, Instant Damage, Hunger, Absorption, Bad Omen and Raid Omen apply once *per tick* for their whole duration (three seconds of Saturation is +60 food). Fire Resistance and Water Breathing are banned for balance. [Why](Cooking#power-cook--5-ranks).

### Cap a skill

Settings → **Skill Level Caps** → the skill (`[level_caps]`, for example `level_cap_mining`). `0` means no cap. To cap the total of all your skills, use **General** → **Power Level Cap**.

### Other mods' items, blocks and mobs

When a world starts, mcMMO reads the tags other mods give their items and blocks. A modded sword in `#minecraft:swords` counts for Swords and Serrated Strikes (its tier, which sets how many mobs the ability hits, comes from its durability compared with the vanilla swords). A modded ore in `#c:ores` pays Mining XP by the tool it needs. A modded log pays Woodcutting XP and works with Tree Feller; a modded crop pays Herbalism XP, and Green Thumb replants it from its own seed. A modded hostile mob pays combat XP. Vanilla blocks, items and mobs are never changed by this.

The XP those defaults pay, and their switches:

```yaml
# experience.yml
Mod_Defaults:
    Mining:
        Ore_Needs_Diamond_Tool: 2400
        Ore_Needs_Iron_Tool: 1300
        Ore_Needs_Stone_Tool: 900
        Ore: 400
    Woodcutting:
        Log: 70
    Herbalism:
        Crop: 50
    Combat:
        Monster: 1.0
# config.yml
Mod_Defaults:
    Enabled: true          # false = other mods' content gets nothing unless a row or the mod's own file names it
    Bonus_Drops:
        Mining: true
        Woodcutting: true
        Herbalism: true
    Repair: true           # modded gear is repaired with the material its own anvil repair takes
    Salvage: true          # modded gear salvages for at most what its cheapest recipe used
```

**To set one modded block or mob yourself,** add a line with its **full id, in quotes**, next to its vanilla cousins: `"othermod:ruby_ore": 1500` under `Experience_Values.Mining`, `"othermod:ruby_ore": false` under `Bonus_Drops.Mining`, `"othermod:goblin": 2.5` under `Experience_Values.Combat.Multiplier`. Your line always wins, and a `0` or `false` line switches that one id off. A key without quotes and a namespace, such as `Ruby_Ore`, means `minecraft:ruby_ore` only.

For example, to make another mod's giant mushrooms work with **Tree Feller**, give the stem **and** the cap blocks Woodcutting XP (vanilla's mushroom stem pays 80 and its caps 70):

```yaml
Experience_Values:
    Woodcutting:
        "othermod:giant_shroom_stem": 80
        "othermod:giant_shroom_cap": 70
```

Tree Feller cuts every connected block that pays Woodcutting XP, so both parts come down together.

A mod (or a modpack's data pack) can also ship its own mcMMO values, in `data/<namespace>/mcmmo/compat/*.json` (format on [Mod Compatibility](Mod-Compatibility)). mcMMO uses **your line** first, then **the mod's file**, then **the tag defaults** above. A mod's file can never change a vanilla block, item or mob. The game log lists every file read and every entry skipped, under `mcMMO/ModCompat`. In game, [`/mcmmo inspect`](Commands#mcmmo-inspect) shows the value mcMMO uses for a block, item or mob, and where it came from.

Modded tools, weapons and armour work at the Repair and Salvage anvils too. Repair uses the material the item's own vanilla anvil repair takes (if there are several, the one its recipe uses). Salvage gives back at most what the item's cheapest crafting or smithing recipe used, and needs the Salvage level vanilla gear of the same material needs (a modded diamond sword needs the diamond level). An item no recipe makes from its repair material can't be salvaged. A line in `repair.vanilla.yml` or `salvage.vanilla.yml` with the item's full id, in quotes, wins over the mod's file and these defaults. The game log sums it up under `mcMMO/ModGear`.

### Quieten it down

Settings → **General** → **Master Sound Volume**, and Settings → **Effects** for the particles, fireworks and anvil messages. `sounds.yml` turns single sounds on and off and sets their volume and pitch. Settings → **Abilities** → **Ability Messages** stops the "you ready your tool" messages.

### Choose the language

In `config.yml`:

```yaml
General:
    Locale: auto    # each player reads mcMMO in their own game language
```

`auto` is the default and right for almost everyone. A language code sends that language to every player instead: `de`, `de_de` and `pt_br` all work, and `en` forces English. `en_US`, found in configs from before mcMMO had translations, means `auto`. A code mcMMO doesn't have logs a warning and uses English. This covers mcMMO's chat messages; the settings screen and advancement popups always use each player's own game language. The 21 languages, and how to fix a translation, are on [Translations](Translations).

---

## Anti-cheat: the exploit gates

mcMMO refuses to pay XP for things that would otherwise be endless, unattended XP farms. Every check has a switch on Settings → **[Anti-Cheat](Settings#anti-cheat)** (in `settings.toml`: `[anti_cheat]`). On 2.0, changing them in `experience.yml` does nothing.

They're all on by default. Turning one off isn't "cheating" in your own singleplayer world; each one exists because what it blocks would otherwise pay forever.

| Check (in `experience.yml`'s `ExploitFix` on older jars) | What it stops |
|---|---|
| `PlacedBlocks` | Rewards for blocks you placed yourself. **The big one**: without it, one stack of ore is endless Mining XP. Also the master switch for the next three, which share its records. |
| `LavaStoneAndCobbleFarming` | Mining XP for stone, cobblestone and basalt made by a lava generator. Obsidian is exempt: making it uses up the lava. |
| `SnowGolemExcavation` | Excavation XP for snow a snow golem left behind. |
| `PistonCheating` | Pushing a placed block with a piston to make it pay again: the "placed" mark moves with the block. |
| `EndermanEndermiteFarms` | Combat XP for an enderman lured by an endermite. |
| `COTWBreeding` | Husbandry XP for breeding your own Call of the Wild summons. |
| `PreventArmorStandInteraction` / `PreventMannequinInteraction` | Combat XP for hitting a decoration. |
| `Fishing` (+ `Fishing_ExploitFix_Options`) | Fishing the same spot forever (from the 10th catch in one spot, the catch is taken away until you move 3 blocks), and Fishing XP and treasure for a catch landed within 1 second of the last (you keep the fish and its XP orb). |
| `Movement` | Hurting yourself on purpose to earn Parkour, Swimming and Flying XP from falls and dodges. |
| `TreeFellerReducedXP` | Full XP per log when a whole tree comes down at once. |
| `LimitTallPlantFarming` | XP from bone-mealed plants grown taller than they naturally grow. |
| `Combat.XPCeiling` | One enormous hit paying out a modded mob's whole health bar. |
| `Stealth.Require_Movement_Input` | Sneak XP while you're being *carried*, like a taped-down shift key on a boat. |
| `Unarmored.*` | Damage from cactus, fire and so on, and one mob paying you forever. |
| `Husbandry.*` | Milking the same cow over and over, and one handful of food paying for a whole pen. |
| `Cooking.Max_Cooks_Per_Hour` | An unattended smoker array. **Cooking's only check**: see [Cooking](Cooking#the-hourly-cook-cap) before raising it. |

Combat XP also depends on **where a mob came from**. All but the last are on Settings → **Anti-Cheat** (the **XP From … Mobs** settings); `Player_Tamed` is in `experience.yml`:

```yaml
Experience_Formula:
    Mobspawners:
        Multiplier: 0     # a spawner grinder pays nothing
    Eggs:
        Multiplier: 0     # spawn-egg and /summon mobs
    Nether_Portal:
        Multiplier: 0     # portal and structure-placed mobs
    Breeding:
        Multiplier: 1.0   # bred animals pay in full
    Player_Tamed:
        Multiplier: 0     # a creature someone tamed, when none of the above applies
```

Hitting **your own** pet never pays XP or gets mcMMO bonus damage, whatever `Player_Tamed` says (as in the original mcMMO). `Player_Tamed` covers every other hit on a tamed creature: an arrow into your own pet, or a friend's pet on LAN. Killing a tamed creature never counts for Hunter.

---

## When does a change take effect?

Most values are read **once, when a world loads**:

- **Settings screen or `settings.toml`**: the next time you load a world.
- **A `.yml` file edited by hand**: the next time you load a world.
- **`/mcability` and `/mcrefresh`** apply instantly.

---

## Configs from mcMMO 1.x

mcMMO 2.0 doesn't read a 1.x config. It moves the whole old `config/mcmmo/` folder to `config/mcmmo-1.x-backup/` and writes fresh files. Copy any values you want to keep from the backup by hand, into `settings.toml` for anything on [Settings](Settings#every-setting) and into the `.yml` files for the rest. Details and the way back: [Installation](Installation#from-mcmmo-1x-to-20--a-clean-break).

---

## Mistakes in a file

mcMMO handles most bad values instead of crashing: an unknown `Experience_Formula.Curve`, for example, goes back to `LINEAR`. But **bad values in `Linear_Values` or `Exponential_Values` stop mcMMO from starting**, with an error in the log. If mcMMO seems to do nothing at all, check `logs/latest.log` first.
