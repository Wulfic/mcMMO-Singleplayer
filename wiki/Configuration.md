# Configuration

Configs are plain YAML, written on first world load to:

```
.minecraft/config/mcmmo/
```

You can edit them by hand, or use the [in-game settings screen](Optional-Integrations#the-in-game-settings-screen).

> **From the 26.x release**, the settings that screen shows are kept in `settings.toml` in the same folder, and that file decides them — see [settings.toml](#settingstoml-26x-jars). Each recipe below that changes one of them says where it lives on those jars.

---

## ⚠️ The one thing to know first

**A key that's absent from your file is back-filled. A key that's present is yours.**

On load, mcMMO copies in any keys your file doesn't have — that's how new options reach an existing config. Keys already on disk are left exactly as they are. So a **new** setting arrives automatically; a **changed default** for a setting you already have does not. To pick one up, delete the key (or the whole file) and let it regenerate.

From mcMMO 2.0, a regenerated file is the shipped one, comments and all. When a back-fill saves your file, your own comments stay and each new key arrives with its shipped comment. A save writes a new copy and then swaps it in, so a crash mid-save leaves your old file intact.

If a documented default doesn't match what you're seeing in game, check your on-disk file first.

---

## settings.toml (26.x jars)

From the 26.x release, every setting on the [in-game settings screen](Optional-Integrations#the-in-game-settings-screen) lives in **`.minecraft/config/mcmmo/settings.toml`**, in eight sections named after the screen's: `[general]`, `[skills]`, `[experience]`, `[xp_multipliers]`, `[abilities]`, `[level_caps]`, `[anti_cheat]` and `[effects]`. Each entry carries a comment saying what it does. The v1.5.2 and older jars have no such file, and the rest of this page applies to them as written.

- **The TOML decides.** For a setting in `settings.toml`, mcMMO uses the TOML value. The same key in its YAML file stays on disk, untouched, and is ignored: the log lists those keys, and warns about each one whose YAML value differs. Every other YAML key works exactly as before.
- **Your YAML values carry over, once.** The first time a 26.x jar finds no `settings.toml`, it writes one holding your current YAML values, so upgrading changes nothing you had set. A YAML value outside the setting's range, or of the wrong type, gets the default instead, with a warning in the log. After that the file is never seeded again: change these settings in `settings.toml` or on the screen, not in the YAML.
- **Out-of-range values are corrected.** A number outside a setting's range is set to the nearest end of the range; a value of the wrong type goes back to the default.
- **A broken file is set aside, not lost.** If `settings.toml` is not valid TOML, it is renamed to `settings-1.toml.bak` (or the next free number) and a new file is written with the **defaults**, not your YAML values. The log names the backup; copy what you need from it.
- Changes take effect on the **next world load**, like the YAML files.

## The files

| File | Controls |
|---|---|
| `settings.toml` | **26.x jars only.** Every setting on the in-game screen — see [above](#settingstoml-26x-jars). It decides them over the same keys in the YAML files below. |
| `config.yml` | Master switches: the message language (`General.Locale`), RetroMode, milestone advancements, ability cooldowns and durations, bonus-drop lists, anti-exploit toggles, per-command enables, per-skill level caps. **26.x jars:** its screen settings are in `settings.toml`. |
| `advanced.yml` | **The numbers behind every sub-skill** — activation chances, damage bonuses, max levels, caps. **26.x jars:** its one screen setting is in `settings.toml`. |
| `experience.yml` | XP curve, per-skill XP tables, XP bars, diminishing returns, exploit fixes. **26.x jars:** its screen settings are in `settings.toml`. |
| `skillranks.yml` | The level at which each sub-skill rank unlocks (**Standard and RetroMode ladders**). |
| `coreskills.yml` | The per-skill master switch — turn a whole skill off. **26.x jars:** every switch is in `settings.toml` → `[skills]`, so this file is not read for them. |
| `treasures.yml` | Excavation loot tables, Hylian Luck treasure. |
| `fishing_treasures.yml` | Fishing loot, enchantment tables, shake drops. |
| `repair.vanilla.yml` | Repairable items and their materials. |
| `salvage.vanilla.yml` | Salvageable items and their yields. |
| `potions.yml` | Alchemy brewing tree and custom concoctions. |
| `sounds.yml` | Per-event sound enable + volume/pitch tuning. |
| `hidden.yml` | Rarely-touched internals. ⚠️ **The only config that is never written to disk** — mcMMO reads it from inside the jar, so it will not appear in `.minecraft/config/mcmmo/` and cannot be changed without rebuilding the mod. |

---

## Common tasks

### Turn a whole skill off

The in-game settings screen's **Skills** section lists every skill with a switch. By hand: on **26.x jars**, `settings.toml` → `[skills]`, for example `mining_enabled = false`. On **v1.5.2 and older**, `coreskills.yml` — one switch per skill (the screen edits this same file):

```yaml
Mining:
    Enabled: false
```

Disabling is total. The skill earns no XP from any source, none of its sub-skills proc, its super
ability cannot be readied or activated, it shows no XP bar, it is omitted from `/mcstats`, and it
grants no milestone plaques. A half-disabled skill is worse than none, so all six move together.

**Your level and XP are not touched.** Disabling is a pause, not a reset — turn the skill back on
and you are exactly where you left off. That is also why it cannot be used to respec.

There is **no per-sub-skill switch.** (Earlier versions of this page said there was; that was never
true in this port.) To remove one mechanic without removing its skill, set its chance or bonus to
`0` in `advanced.yml`, or push its unlock level out of reach in `skillranks.yml`.

#### Salvage and Smelting

Both are **child skills**: they earn no XP of their own, so their level keeps rising from their
parents (Repair and Fishing; Mining and Repair) even while switched off. What the switch stops is
their mechanics and their `/mcstats` line — which is what "disabled" means for every other skill too.

### Make levelling faster or slower

`experience.yml`:

```yaml
Experience_Formula:
    Multiplier:
        Global: 1.0     # 2.0 = twice as fast
```

> **26.x jars:** `settings.toml` → `[experience]` `experience_formula_multiplier_global`.

Per-skill XP tables live under `Experience_Values`. See [XP and Levelling](XP-and-Levelling).

### Switch from 1–1000 back to 1–100

```yaml
General:
    RetroMode:
        Enabled: false
```

> **26.x jars:** `settings.toml` → `[general]` `general_retro_mode_enabled`.

Both ladders ship in every config, so nothing else needs changing.

### Stop super abilities firing while you build

Use `/mcability` in game — instant, per-player, no restart. Or require sneaking to arm them:

```yaml
Abilities:
    Activation:
        Only_Activate_When_Sneaking: true
```

> **26.x jars:** `settings.toml` → `[abilities]` `abilities_activation_only_activate_when_sneaking`.

### Restore upstream's off-hand rule

Upstream mcMMO won't ready a tool while your off hand is occupied (unless you're sneaking or riding
something). Readying is the first half of every super ability, so that rule turns **all** of them off
whenever you carry, say, a torch in your off hand. This port ships it disabled:

```yaml
Abilities:
    Activation:
        Offhand_Blocks_Readying: true   # false by default
```

> **26.x jars:** `settings.toml` → `[abilities]` `abilities_activation_offhand_blocks_readying`.

With it on you get a throttled reminder whenever your off hand swallows a ready, so it never fails
silently. Note this is only about which *right-click* arms a tool — mcMMO reads your **main hand**
only, so an off-hand pickaxe readies nothing either way.

### Change the ability trigger items

```yaml
Skills:
    Movement:
        Second_Wind_Item: FEATHER
    Stealth:
        Smoke_Bomb_Item: GUNPOWDER
```

Neither item is consumed. **They must differ from each other** — both listen on the same use-item event.

### Change the repair/salvage anvils

```yaml
Skills:
    Repair:
        Anvil_Material: IRON_BLOCK
    Salvage:
        Anvil_Material: GOLD_BLOCK
        Confirm_Required: true
```

### Stop pets following you through a teleport

```yaml
Skills:
    Taming:
        Pets_Follow_Teleport: true
        Pets_Follow_Teleport_Radius: 128
```

On by default. `false` restores vanilla behaviour exactly — pets left outside your simulation distance stop being ticked and never catch up. The radius is measured from where you *left*, not where you arrived. A sitting, leashed or ridden pet is never moved either way, and cross-world moves are not covered.

The radius was **32** before, and was raised to 128 because a pet pathing after a sprinting or flying owner is routinely further back than 32 blocks at the moment the teleport lands — so it simply wasn't collected. A `config.yml` that already holds the key keeps its value: mcMMO never changes a key already on disk.

### Change how your pets pick their fights

```yaml
Skills:
    Taming:
        Pet_Combat_Mode:
            Enabled: true
            Toggle_Item: BONE
            Aggressive_Radius: 32
            Engage_Range: 32
            Sweep_Interval_Ticks: 20
```

> **26.x jars:** all but `Toggle_Item` are in `settings.toml` → `[abilities]`, as `skills_taming_pet_combat_mode_enabled`, `skills_taming_pet_combat_mode_aggressive_radius`, `skills_taming_pet_combat_mode_engage_range` and `skills_taming_pet_combat_mode_sweep_interval_ticks`. `Toggle_Item` stays in `config.yml`.

Your pets have a **combat stance** — *passive* (they fight only what you fight) or *aggressive* (idle pets pick the nearest hostile to you). It's player-wide, not per-pet, and you switch it by sneaking and right-clicking any pet you own while holding `Toggle_Item`. The full player-facing description is on the [Taming section of Skills](Skills#taming).

`Enabled: false` turns off the gesture, the aggressive sweep **and** the chase-range fix below, restoring vanilla pet pathing exactly.

**`Toggle_Item`** is what you must hold to switch stance. While it's in your main hand, sneak + right-click changes the stance *instead of* sitting the pet. It must differ from `Second_Wind_Item`, `Smoke_Bomb_Item` and `Herdsmans_Call_Item`. A name that doesn't resolve to a real item makes the gesture inert — your pet just sits, as vanilla intends — rather than breaking every entity interaction in the game.

**`Aggressive_Radius`** is how far **from you** — not from each pet — an aggressive-mode pet looks for a fight. Measuring from the player means the whole pack shares one search, and a pet that lagged behind can't drag something home from somewhere you've never been.

**`Engage_Range`** is how far a pet will chase a target. This is the fix for "my pets ignore what I shoot": a wolf's natural follow range is 16, and past that vanilla drops the target the moment the wolf takes it, so the wolf stays at your side. mcMMO raises the range the instant a pet takes a target, and takes it back off once the fight is over. It applies in **both** stances, and only while a pet actually has a target.

> ⚠️ **1.5.2 and older jars:** the range was raised too late (on the next check, by which time vanilla had already dropped the target), so pets still ignored what you shot past 16 blocks. Found and fixed by the 2.0 play-test.

> ⚠️ **Raise `Engage_Range` with care.** Path-search cost grows with the **cube** of this number, and it applies per pet and per repath. Values above **64** are clamped to 64 with a warning in the log.

> 🔑 **`Aggressive_Radius` and `Engage_Range` share the default `32` on purpose, not by coincidence.** A mob found at 32 blocks is only worth targeting if a pet can actually *path* 32 blocks to it. If you move one, re-check the other — a search radius larger than the chase range just produces pets that acquire targets they then refuse to walk to, which is the exact bug the chase range was added to fix.

**`Sweep_Interval_Ticks`** is how often aggressive pets look for a new fight. 20 ticks is one second, which is well inside what you'd notice; lowering it buys nothing and costs a box query every tick.

### Change what cooked food does when you eat it

```yaml
Skills:
    Cooking:
        Power_Cook_Effects:
            Cooked_Beef: STRENGTH
            Bread: SPEED
```

Delete a row to disable it; an unknown effect name disables that row and logs once. The amplifier is
always 0 and is not configurable.

⚠️ **Never map an effect that fires every tick** — Saturation, Instant Health, Instant Damage,
Hunger, Absorption, Bad Omen and Raid Omen all apply once *per tick* for their whole duration, so
three seconds of Saturation is +60 food onto a 20-point bar. Fire Resistance and Water Breathing are
banned for balance rather than cadence. [The reasoning](Cooking#power-cook--5-ranks).

### Cap a skill

```yaml
Skills:
    Mining:
        Level_Cap: 0     # 0 = no limit
```

> **26.x jars:** `settings.toml` → `[level_caps]`, one per skill, for example `level_cap_mining`.

### Other mods' items, blocks and mobs

When a world starts, mcMMO reads the tags of every item and block another mod adds. A modded sword in `#minecraft:swords` is a sword for Swords and Serrated Strikes (its tier, which sets how many mobs the ability hits, comes from its durability against the vanilla swords'). A modded ore in `#c:ores` pays Mining XP by the tool it needs. A modded log or crop pays Woodcutting or Herbalism XP, and Green Thumb replants a modded crop from its own seed. A modded hostile mob pays combat XP. Vanilla blocks, items and mobs are never changed by this.

```yaml
# experience.yml: the XP those defaults pay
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
# config.yml: the switches
Mod_Defaults:
    Enabled: true          # false = another mod's content gets nothing unless a row or the mod's own file names it
    Bonus_Drops:
        Mining: true
        Woodcutting: true
        Herbalism: true
    Repair: true           # modded gear is repaired with the material its own anvil repair takes
    Salvage: true          # modded gear salvages for at most what its cheapest recipe used
```

To set one modded block or mob yourself, add a row keyed by its **full id, in quotes**, where its vanilla cousins are listed: `"othermod:ruby_ore": 1500` under `Experience_Values.Mining`, `"othermod:ruby_ore": false` under `Bonus_Drops.Mining`, `"othermod:goblin": 2.5` under `Experience_Values.Combat.Multiplier`. A row always wins over the defaults, and a `0` or `false` row switches that one id off. A bare key such as `Ruby_Ore` means `minecraft:ruby_ore` only.

A mod (or a modpack's data pack) can also ship its own mcMMO values for its content, in `data/<namespace>/mcmmo/compat/*.json`. The order is: **your row**, then **the mod's file**, then **the tag defaults** above. Your row still wins, and a mod's file can never change a vanilla block, item or mob. The server log names every file read and every entry it skipped, under `mcMMO/ModCompat`. In game, [`/mcmmo inspect`](Commands#mcmmo-inspect) shows the value mcMMO uses for a block, item or mob and which of these it came from. Mod authors: the file's format is on [Mod Compatibility](Mod-Compatibility).

Modded tools, weapons and armor work at the Repair and Salvage anvils too. Repair takes the material the item's own vanilla anvil repair takes (when that is several, the one its recipe uses). Salvage gives back at most what the cheapest crafting or smithing recipe for the item used, and needs the Salvage level that vanilla gear of the same material needs (a modded diamond sword needs the diamond level). An item no recipe makes from its repair material cannot be salvaged. A row in `repair.vanilla.yml` or `salvage.vanilla.yml` keyed by the item's full id, in quotes, wins over both the mod's file and these defaults. The server log sums it up under `mcMMO/ModGear`.

### Quieten it down

`sounds.yml` has a per-event enable plus volume and pitch. `config.yml` has `Abilities.Messages` and per-skill `Anvil_Messages` / `Anvil_*_Sounds`. On **26.x jars**, the ones on the settings screen (the master volume, `Abilities.Messages`, the anvil messages) are in `settings.toml` instead.

### Choose the language

```yaml
General:
    Locale: auto    # each player reads mcMMO in their own client's language
```

`auto` is the default and the right value for almost everyone. A language code sends that language to every player instead: `de`, `de_de` and `pt_br` all work, and `en` forces English. A config written before mcMMO had translations holds `en_US`, which was never read back then, so `en_US` means `auto`; the log says so once when it loads. A code mcMMO does not ship logs a warning and reads English. This setting covers the messages the server sends; the settings screens and advancement plaques always follow each player's own client. The 21 languages and how to fix a string are on [Translations](Translations).

---

## Anti-cheat: the exploit gates

Every automated XP farm mcMMO knows how to refuse has a switch, all of them under `ExploitFix` in
`experience.yml`. They are also the **Anti-Cheat** section of the [in-game settings screen](Optional-Integrations#the-in-game-settings-screen), which on **26.x jars** means they live in `settings.toml` → `[anti_cheat]`, not in `experience.yml`.

They are on by default. Turning one off is not "cheating" in a singleplayer world — it is your
world — but each one exists because the thing it blocks is otherwise unbounded and usually
unattended.

| Key | What it refuses |
|---|---|
| `PlacedBlocks` | Gathering rewards for blocks you placed by hand. **The big one**: without it, one stack of ore is infinite Mining XP. Also the master switch for the three below, which share its bookkeeping. |
| `LavaStoneAndCobbleFarming` | Mining XP for stone, cobblestone and basalt made by a lava generator. Obsidian is exempt — making it costs the lava source, so it cannot loop. |
| `SnowGolemExcavation` | Excavation XP for snow a snow golem laid down. |
| `PistonCheating` | Laundering a placed block by pushing it — the flag travels with the block. |
| `EndermanEndermiteFarms` | Combat XP for an enderman that an endermite lured in. |
| `COTWBreeding` | Husbandry XP for breeding your own Call of the Wild summons. |
| `PreventArmorStandInteraction` / `PreventMannequinInteraction` | Combat XP for hitting a decoration. |
| `Fishing` (+ `Fishing_ExploitFix_Options`) | Re-casting into the same spot forever, and Fishing XP and treasure for a catch landed within 1 second of the last (the fish and its orb are kept). |
| `Movement` | Self-inflicted damage feeding fall and dodge XP in Parkour, Swimming and Flying. |
| `TreeFellerReducedXP` | Full per-log XP when a whole tree comes down at once. |
| `LimitTallPlantFarming` | XP from bone-mealed plants grown past natural height. |
| `Combat.XPCeiling` | One enormous hit paying out a modded mob's whole health bar. |
| `Stealth.Require_Movement_Input` | Sneak XP while you are being *carried* — a taped-down shift key on a boat. |
| `Unarmored.*` | Environmental damage, and one mob paying you forever. |
| `Husbandry.*` | Milking the same cow on a loop, and one handful of feed paying for a whole pen. |
| `Cooking.Max_Cooks_Per_Hour` | An unattended smoker array. **Cooking's only gate**, because an item has no spawn origin — see [Cooking](Cooking#the-hourly-cook-cap) before raising it. |

Separately, `Experience_Formula` scales combat XP by **where a mob came from**:

```yaml
Experience_Formula:
    Mobspawners:
        Multiplier: 0     # a spawner grinder pays nothing
    Eggs:
        Multiplier: 0     # spawn-egg / /summon mobs
    Nether_Portal:
        Multiplier: 0     # portal and structure-placed mobs
    Breeding:
        Multiplier: 1.0   # bred animals pay in full
    Player_Tamed:
        Multiplier: 0     # a creature a player tamed, when none of the above applies
```

On 26.x jars, a swing at **your own** pet pays no XP and gets no mcMMO bonus damage whatever `Player_Tamed` says, as
in upstream mcMMO. `Player_Tamed` covers every other hit on a tamed creature: an arrow into your own pet, or a
friend's pet on LAN. Killing a tamed creature never counts for Hunter. **v1.5.2 and older** have no `Player_Tamed` key
and pay full combat XP for hitting a tamed creature, your own pets included.

> **Note for existing worlds:** `ExploitFix.PlacedBlocks` is a new key, so it is added to your
> existing `experience.yml` automatically the next time you load a world. `PreventPluginNPCInteraction`
> was removed — it guarded against Bukkit NPC plugins, which cannot exist here. If your config still
> has that line it is simply ignored, and deleting it is safe.

---

## When to expect a change to take effect

Most values are read **once at load time**, so:

- **Hand-edited YAML** — takes effect on the **next world load**.
- **`settings.toml`** (26.x jars), edited by hand or from the in-game screen — **next world load**.
- **Mod Menu + Cloth Config edits** (v1.5.2 and older) — written straight back to the YAML on disk, and likewise take effect on the **next world load**, not instantly.

A few things (`/mcability`, `/mcrefresh`) are runtime toggles and apply immediately.

---

## Configs from mcMMO 1.x

mcMMO 2.0 does not read a 1.x config. It moves the whole 1.x `config/mcmmo/` folder aside to `config/mcmmo-1.x-backup/` and writes fresh files, so there are no renamed or moved keys to carry over. [Installation](Installation#from-mcmmo-1x-to-20--a-clean-break) has the details and the way back. Copy any tuning you want to keep from the backup by hand.

---

## Validation

Invalid values are handled rather than crashing where possible — an invalid `Experience_Formula.Curve` resets to `LINEAR`, for instance. But **invalid values in `Linear_Values` / `Exponential_Values` will stop mcMMO from starting** and print an error in the console. Check the log first if the mod seems to have done nothing at all.
