# Settings

Everything you can change from mcMMO's in-game settings screen, what each setting does, and its default.

> **Using mcMMO 1.5.2 or older?** This page is about **2.0**. See [Older Versions](Older-Versions).

---

## Open the settings screen

| Your loader | How to get there | Needs |
|---|---|---|
| **Fabric** or **Quilt** | Click **Mods** (on the title screen, or in the pause menu), pick **mcMMO**, then click the **configure** button on mcMMO's page (the small icon at its top right). | [Mod Menu](https://modrinth.com/mod/modmenu). Without it there is no **Mods** button: edit the file instead (below). |
| **NeoForge** | Click **Mods** on the title screen, pick **mcMMO**, then click **Config**. | Nothing extra. |
| **Forge** | Click **Mods** on the title screen, pick **mcMMO**, then click **Config**. | Nothing extra. |

The screen has eight sections: **General**, **Skills**, **Effects**, **Experience**, **XP Multipliers**, **Abilities**, **Anti-Cheat** and **Skill Level Caps**. Pick one, change what you like, then click **Done** to save or **Cancel** to throw your changes away. A number box turns red if the number is outside what's allowed; hover over it to see the range. Nothing is saved until every box is valid.

> ⚠️ **Changes apply the next time you load a world.** Changing a setting while you're playing does nothing until you leave the world and load it again. That includes switching a skill off: it keeps earning XP until you rejoin.

---

## Or edit the file

Every setting on the screen is stored in one file:

```
.minecraft/config/mcmmo/settings.toml
```

(If your launcher uses its own game folder, it's the `config/mcmmo/` folder next to your `mods` folder.)

Close the game, open the file in any text editor (Notepad is fine), change a value, save, and start the game again. Each setting has a comment above it saying what it does. For example, to turn off the "move to another spot" fishing limit:

```toml
[anti_cheat]
    exploit_fix_fishing = false
```

Things to know:

- **`settings.toml` wins.** These settings also appear in the older `.yml` files in the same folder (`config.yml`, `experience.yml`, `advanced.yml`, `coreskills.yml`), but mcMMO **ignores** the `.yml` copy of anything listed on this page. Changing it in the `.yml` file does nothing. The game log lists the ignored keys, and warns about each one whose value differs. Everything **not** on this page is still set in the `.yml` files: see [Configuration](Configuration).
- **Out-of-range numbers are fixed for you.** A number that's too big or too small is changed to the nearest allowed value (so `99999` for a setting that allows up to `1000` becomes `1000`). A value of the wrong kind (text where a number goes) goes back to the default.
- **A broken file isn't lost.** If the file can't be read (a typo that breaks the format), mcMMO renames it to `settings-1.toml.bak` and writes a new one with the defaults. Copy your values back from the backup.
- **Delete the file to reset everything.** mcMMO writes a fresh one, with every setting at its default, the next time it starts.

---

## Every setting

The tables use the name each setting has **on the screen**, and give its key in `settings.toml`, its default and the values it accepts.

### Skills, XP multipliers and level caps

These come in sets of one per skill, so they're listed together in one table. The screen spreads them over three sections: **Skills** (the on/off switch and the XP bar), **XP Multipliers** and **Skill Level Caps**. In the file they live in `[skills]`, `[xp_multipliers]` and `[level_caps]`.

- **On / off** (default: **on**): switch a whole skill off. Off means no XP from anything, no perks, no super ability, no XP bar, nothing in `/mcstats` and no milestone popups. **Your level is kept**: switch it back on and you're exactly where you were.
- **XP bar** (default: **on**): show or hide that skill's XP bar. Hiding the bar doesn't stop the skill earning XP.
- **XP multiplier** (default: **1**, allowed **0 – 100**): `2` = twice as fast for that skill, `0.5` = half. It multiplies with the **Global XP Multiplier** under [Experience](#experience).
- **Level cap** (default: **0**, allowed **0 – 100000**): the highest level the skill can reach. `0` means no cap.

Salvage and Smelting are **child skills**: their level is the average of two other skills (Salvage: Repair and Fishing; Smelting: Mining and Repair), so they have no XP of their own, no XP bar and no multiplier. Switching one off stops its perks, but its level still rises with its parents.

| Skill | On / off | XP bar | XP multiplier | Level cap |
|---|---|---|---|---|
| Alchemy | `alchemy_enabled` | `alchemy_xp_bar` | `xp_multiplier_alchemy` | `level_cap_alchemy` |
| Archery | `archery_enabled` | `archery_xp_bar` | `xp_multiplier_archery` | `level_cap_archery` |
| Axes | `axes_enabled` | `axes_xp_bar` | `xp_multiplier_axes` | `level_cap_axes` |
| Cooking | `cooking_enabled` | `cooking_xp_bar` | `xp_multiplier_cooking` | `level_cap_cooking` |
| Crossbows | `crossbows_enabled` | `crossbows_xp_bar` | `xp_multiplier_crossbows` | `level_cap_crossbows` |
| Excavation | `excavation_enabled` | `excavation_xp_bar` | `xp_multiplier_excavation` | `level_cap_excavation` |
| Fishing | `fishing_enabled` | `fishing_xp_bar` | `xp_multiplier_fishing` | `level_cap_fishing` |
| Flying | `flying_enabled` | `flying_xp_bar` | `xp_multiplier_flying` | `level_cap_flying` |
| Herbalism | `herbalism_enabled` | `herbalism_xp_bar` | `xp_multiplier_herbalism` | `level_cap_herbalism` |
| Hunter | `hunter_enabled` | `hunter_xp_bar` | `xp_multiplier_hunter` | `level_cap_hunter` |
| Husbandry | `husbandry_enabled` | `husbandry_xp_bar` | `xp_multiplier_husbandry` | `level_cap_husbandry` |
| Maces | `maces_enabled` | `maces_xp_bar` | `xp_multiplier_maces` | `level_cap_maces` |
| Mining | `mining_enabled` | `mining_xp_bar` | `xp_multiplier_mining` | `level_cap_mining` |
| Parkour | `parkour_enabled` | `parkour_xp_bar` | `xp_multiplier_parkour` | `level_cap_parkour` |
| Repair | `repair_enabled` | `repair_xp_bar` | `xp_multiplier_repair` | `level_cap_repair` |
| Salvage | `salvage_enabled` | — | — | `level_cap_salvage` |
| Smelting | `smelting_enabled` | — | — | `level_cap_smelting` |
| Spears | `spears_enabled` | `spears_xp_bar` | `xp_multiplier_spears` | `level_cap_spears` |
| Stealth | `stealth_enabled` | `stealth_xp_bar` | `xp_multiplier_stealth` | `level_cap_stealth` |
| Swimming | `swimming_enabled` | `swimming_xp_bar` | `xp_multiplier_swimming` | `level_cap_swimming` |
| Swords | `swords_enabled` | `swords_xp_bar` | `xp_multiplier_swords` | `level_cap_swords` |
| Taming | `taming_enabled` | `taming_xp_bar` | `xp_multiplier_taming` | `level_cap_taming` |
| Tridents | `tridents_enabled` | `tridents_xp_bar` | `xp_multiplier_tridents` | `level_cap_tridents` |
| Unarmed | `unarmed_enabled` | `unarmed_xp_bar` | `xp_multiplier_unarmed` | `level_cap_unarmed` |
| Unarmored | `unarmored_enabled` | `unarmored_xp_bar` | `xp_multiplier_unarmored` | `level_cap_unarmored` |
| Woodcutting | `woodcutting_enabled` | `woodcutting_xp_bar` | `xp_multiplier_woodcutting` | `level_cap_woodcutting` |

### General

| On the screen | What it does | Default | Allowed | `settings.toml` key |
|---|---|---|---|---|
| **Retro Mode (1–1000 scaling)** | Scales every level requirement/bonus ×10 for the classic mcMMO feel. Changing this on an existing world is disruptive — set it before starting a new world. | On | on / off | `general_retro_mode_enabled` |
| **Level-Up Sounds** | Play a sound when a skill levels up. | On | on / off | `general_level_up_sounds` |
| **Show "Profile Loaded" Message** | Show a chat message when your mcMMO profile loads as you join a world. | Off | on / off | `general_show_profile_loaded` |
| **Autosave Interval (minutes)** | How often your skill progress is saved while you play. | 10 | 1 – 60 | `general_save_interval` |
| **Power Level Cap** | The highest your total of all skill levels can go. 0 means no limit. | 0 | 0 – 100000 | `general_power_level_cap` |
| **Milestone Plaque Advancements** | Grant a hidden advancement at skill milestones so the Advancement Plaques mod shows a plaque (or, without it, a normal toast). mcMMO does not require the mod. | On | on / off | `general_milestone_advancements_enabled` |
| **Milestone Level Interval** | A round-level plaque fires each time a skill crosses a multiple of this value. | 100 | 1 – 1000 | `general_milestone_advancements_level_interval` |
| **Master Sound Volume** | mcMMO sound volume. 1.0 = full, 0.0 = muted. | 1 | 0 – 1 | `sounds_master_volume` |
| **Fishing: Treasure Drops** | Fishing can catch mcMMO treasure (Treasure Hunter). | On | on / off | `skills_fishing_drops_enabled` |
| **Fishing: Override Vanilla Loot** | Vanilla's own fishing treasure and junk (enchanted books, name tags, old boots, sticks) turn into salmon, so mcMMO's treasure is the only treasure. Off = vanilla's treasure and junk come back. | On | on / off | `skills_fishing_override_vanilla_treasures` |
| **Herbalism: Prevent AFK Leveling** | Blocks Herbalism XP from crops harvested while riding (anti-AFK-farm). | On | on / off | `skills_herbalism_prevent_afk_leveling` |

### Effects

| On the screen | What it does | Default | Allowed | `settings.toml` key |
|---|---|---|---|---|
| **Rupture Bleed Particles** | Blood puff on each tick of a Swords Rupture bleed. | On | on / off | `particles_bleed` |
| **Cripple Particles** | Anvil-shard burst when Maces' Cripple procs. | On | on / off | `particles_cripple` |
| **Dodge Particles** | Smoke puff when Parkour dodges a hit. | On | on / off | `particles_dodge` |
| **Greater Impact Particles** | Explosion puff when Axes' Greater Impact or a wolf's Pummel sends a mob flying. | On | on / off | `particles_greater_impact` |
| **Call of the Wild Particles** | Flame burst around a freshly summoned Taming pet. | On | on / off | `particles_call_of_the_wild` |
| **Super Ability Fireworks** | Launch a firework when a super ability starts and when it ends — green on, red off. Harmless — mcMMO's own fireworks deal no damage. | Off | on / off | `particles_ability_activation` |
| **Milestone Firework** | Launch a blue firework on milestone skill levels. | On | on / off | `particles_level_up_enabled` |
| **Milestone Firework Interval** | A firework fires each time a skill crosses a multiple of this many levels. | 100 | 1 – 1000 | `particles_level_up_tier` |
| **Large Firework Bursts** | Off = small bursts instead of large ones. | On | on / off | `particles_large_fireworks` |
| **Repair: Anvil Placed Message** | One-shot hint the first time you place a Repair anvil (an iron block). | On | on / off | `skills_repair_anvil_messages` |
| **Repair: Anvil Placed Sound** | Play a sound when you place a Repair anvil. | On | on / off | `skills_repair_anvil_placed_sounds` |
| **Salvage: Anvil Placed Message** | One-shot hint the first time you place a Salvage anvil (a gold block). | On | on / off | `skills_salvage_anvil_messages` |
| **Salvage: Anvil Placed Sound** | Play a sound when you place a Salvage anvil. | On | on / off | `skills_salvage_anvil_placed_sounds` |
| **Tree Feller Sound** | Hiss each time Tree Feller drops a tree. | On | on / off | `skills_woodcutting_tree_feller_sounds` |

### Experience

| On the screen | What it does | Default | Allowed | `settings.toml` key |
|---|---|---|---|---|
| **Global XP Multiplier** | Multiplies XP gained in every skill. 2.0 = double XP, 0.5 = half. | 1 | 0 – 100 | `experience_formula_multiplier_global` |
| **Early Game XP Boost** | While a skill is still at level 0, every gain in it also grants 5% of a level, so the first level of a brand-new skill arrives quickly. The XP bar turns yellow while it applies. | On | on / off | `early_game_boost_enabled` |
| **Cumulative XP Curve** | Level cost scales with total power level instead of per-skill level. | Off | on / off | `experience_formula_cumulative_curve` |
| **Movement XP per Second** | XP per second of sprinting, swimming or gliding. Each medium's payout is normalised against its own top speed, so a faster medium does not level faster — raise this to level Parkour, Swimming and Flying faster. | 15 | 0 – 1000 | `experience_values_movement_travel_baseline_xp_per_second` |
| **Stealth: Sneak XP per Second** | XP per second spent sneaking on the ground. Payout is normalised against sneaking speed, so Padfoot makes you cover ground faster without levelling you faster. | 50 | 0 – 1000 | `experience_values_stealth_sneak_baseline_xp_per_second` |

### Abilities

Super abilities, Limit Break, and how your tamed pets fight.

| On the screen | What it does | Default | Allowed | `settings.toml` key |
|---|---|---|---|---|
| **Super Abilities Enabled** | The master switch for every super ability. Off = none of them can be used. | On | on / off | `abilities_enabled` |
| **Limit Break (bonus damage vs mobs)** | Turns on Limit Break: +1 bonus damage per rank in all 8 combat skills, from level 100 (+1) to level 1000 (+10). That is a big power boost, so it ships off, and while off it is hidden. | Off | on / off | `skills_general_limit_break_allow_pve` |
| **Ability Messages** | The message and sound when you ready or lower a tool ("You ready your pickaxe"). The messages when an ability starts and ends are not affected. | On | on / off | `abilities_messages` |
| **Only Activate When Sneaking** | Super abilities can only be readied while you sneak. Handy if they keep going off while you build. | Off | on / off | `abilities_activation_only_activate_when_sneaking` |
| **Off-Hand Item Blocks Readying** | Holding anything in your off hand stops you readying a tool, as in the original mcMMO, unless you sneak or ride. Off by default, because it would switch every ability off while you carry a torch or shield. | Off | on / off | `abilities_activation_offhand_blocks_readying` |
| **Tree Feller Block Limit** | The most blocks Tree Feller will cut in one go. On a bigger tree it stops when it reaches the limit. | 1000 | 1 – 100000 | `abilities_limits_tree_feller_threshold` |
| **Extra Tool Durability Loss** | Extra durability used per block while an ability is active. 0 disables it. | 1 | 0 – 100 | `abilities_tools_durability_loss` |
| **Pet Combat Mode** | Sneak + right-click a pet holding a bone to switch your pets between passive (they fight what you fight) and aggressive (they pick their own fights). Off also restores vanilla pet pathing. | On | on / off | `skills_taming_pet_combat_mode_enabled` |
| **Pets: Aggressive Search Radius** | How far from YOU an aggressive pet looks for a fight, in blocks. Measured from you, not from each pet, so the pack fights near you. | 32 | 1 – 64 | `skills_taming_pet_combat_mode_aggressive_radius` |
| **Pets: Chase Range** | How far a pet will chase a target it already has. A wolf's natural limit is 16, which is why pets ignore what you shoot at bow range. Raise with care — path search cost grows with the cube of this number. | 32 | 16 – 64 | `skills_taming_pet_combat_mode_engage_range` |
| **Pets: Aggressive Check Interval (ticks)** | How often aggressive pets look for a new fight. 20 ticks is one second. | 20 | 1 – 200 | `skills_taming_pet_combat_mode_sweep_interval_ticks` |

**Cooldowns.** How long, in seconds, before each super ability can be used again. Allowed: 0 – 6000.

| On the screen | Default | `settings.toml` key |
|---|---|---|
| **Berserk Cooldown (sec)** | 240 | `cooldown_berserk` |
| **Blast Mining Cooldown (sec)** | 60 | `cooldown_blast_mining` |
| **Explosive Shot Cooldown (sec)** | 240 | `cooldown_explosive_shot` |
| **Giga Drill Breaker Cooldown (sec)** | 240 | `cooldown_giga_drill_breaker` |
| **Green Terra Cooldown (sec)** | 240 | `cooldown_green_terra` |
| **Herdsmans Call Cooldown (sec)** | 240 | `cooldown_herdsmans_call` |
| **Second Wind Cooldown (sec)** | 240 | `cooldown_second_wind` |
| **Serrated Strikes Cooldown (sec)** | 240 | `cooldown_serrated_strikes` |
| **Shockwave Cooldown (sec)** | 240 | `cooldown_shockwave` |
| **Skewer Cooldown (sec)** | 240 | `cooldown_skewer` |
| **Skull Splitter Cooldown (sec)** | 240 | `cooldown_skull_splitter` |
| **Smoke Bomb Cooldown (sec)** | 240 | `cooldown_smoke_bomb` |
| **Super Breaker Cooldown (sec)** | 240 | `cooldown_super_breaker` |
| **Super Shotgun Cooldown (sec)** | 240 | `cooldown_super_shotgun` |
| **Tempest Cooldown (sec)** | 240 | `cooldown_tempest` |
| **Tree Feller Cooldown (sec)** | 240 | `cooldown_tree_feller` |

### Anti-Cheat

mcMMO refuses to pay XP for things that would otherwise be endless, unattended XP farms. Each check can be switched off. Turning one off isn't cheating in your own singleplayer world; they're on by default because what each one blocks would otherwise pay forever.

| On the screen | What it does | Default | Allowed | `settings.toml` key |
|---|---|---|---|---|
| **Track Hand-Placed Blocks** | Blocks you place by hand give no gathering rewards when you mine them again. This is the biggest anti-farm gate in the mod — with it off, one stack of ore is infinite Mining XP. It is also the master switch for the lava, snow golem and piston gates below, which share its bookkeeping. Crops are unaffected: they pay on maturity instead. | On | on / off | `exploit_fix_placed_blocks` |
| **Lava Generator Blocks Give No XP** | Stone, cobblestone and basalt made by lava meeting water pay no Mining XP. A basalt generator is otherwise 40 XP a block, forever, unattended. Obsidian is exempt — making it costs the lava source. | On | on / off | `exploit_fix_lava_stone_and_cobble_farming` |
| **Snow Golem Trails Give No XP** | Snow laid down by a snow golem pays no Excavation XP. A penned golem over an auto-breaker is otherwise an income you can leave running. | On | on / off | `exploit_fix_snow_golem_excavation` |
| **Pistons Carry Placed-Block Flags** | A block a piston moves keeps its hand-placed flag. Without this, place → push → mine turns a block you placed back into one that rewards you. | On | on / off | `exploit_fix_piston_cheating` |
| **Endermite-Lured Endermen Give No XP** | An enderman that has been aggro'd by an endermite pays no combat XP — the signature of an enderman grinder. | On | on / off | `exploit_fix_enderman_endermite_farms` |
| **Summoned Animals Cannot Be Bred For XP** | Breeding your own Call of the Wild summons pays no Husbandry XP, so Taming cannot be turned into a Husbandry tap. | On | on / off | `exploit_fix_cotw_breeding` |
| **Armour Stands Are Not Opponents** | Hitting an armour stand trains no combat skill. | On | on / off | `exploit_fix_prevent_armor_stand_interaction` |
| **Mannequins Are Not Opponents** | Hitting a mannequin trains no combat skill. | On | on / off | `exploit_fix_prevent_mannequin_interaction` |
| **Fishing Anti-Exploit** | The "move to another spot" limit. Off = fish the same spot forever, and a catch within 1 second of the last still pays. | On | on / off | `exploit_fix_fishing` |
| **Fishing: Move Range (blocks)** | How far (in blocks) you must move your bobber before it counts as a new spot. | 3 | 0 – 64 | `fishing_exploit_fix_options_move_range` |
| **Fishing: Over-Fish Limit** | How many catches one spot gives before it is "overfished": past this, the catch is taken away and pays no XP until you move. | 10 | 0 – 1000 | `fishing_exploit_fix_options_over_fish_limit` |
| **Movement Anti-Exploit** | Blocks self-inflicted damage from feeding fall and dodge XP. | On | on / off | `exploit_fix_movement` |
| **Tree Feller Pays Reduced XP** | Felling a whole tree at once pays less per log than cutting it by hand. | On | on / off | `exploit_fix_tree_feller_reduced_xp` |
| **Limit Bone-Meal Plant Farming** | Caps XP from unnaturally tall plants, such as bone-mealed sugar cane. | On | on / off | `exploit_fix_limit_tall_plant_farming` |
| **Allow Unsafe Enchantments** | ⚠️ Reversed: ON permits above-vanilla enchantment levels through Repair and Salvage. Off is the safe setting. | Off | on / off | `exploit_fix_unsafe_enchantments` |
| **Cap XP From One Huge Hit** | Stops an enormous-health modded mob paying its whole health bar in one blow. | On | on / off | `exploit_fix_combat_xp_ceiling_enabled` |
| **Combat: Damage Counted Per Hit** | The most damage a single hit may be paid for. Nothing in vanilla reaches 100. | 100 | 1 – 10000 | `exploit_fix_combat_xp_ceiling_damage_limit` |
| **Stealth: Require Real Movement Input** | Sneak XP needs you actually holding a movement key, so a taped-down shift on a boat or a piston loop earns nothing. | On | on / off | `exploit_fix_stealth_require_movement_input` |
| **Unarmored: Require A Living Attacker** | Only damage from a mob or player pays. Off, a cactus or a drowning pool does. | On | on / off | `exploit_fix_unarmored_require_living_attacker` |
| **Unarmored: Max Awards Per Attacker** | How often one mob can pay you before it stops counting. 0 disables the cap. | 20 | 0 – 1000 | `exploit_fix_unarmored_max_awards_per_attacker` |
| **Cooking: Max Paid Cooks Per Hour** | How many cooked or crafted items pay XP each hour. Counts items, not crafts. 1200 is two non-stop smokers. 0 disables the cap. | 1200 | 0 – 20000 | `exploit_fix_cooking_max_cooks_per_hour` |
| **Husbandry: Harvest Cooldown (sec)** | How long one animal waits before milking or brushing it pays again. 0 disables. | 300 | 0 – 3600 | `exploit_fix_husbandry_harvest_cooldown_seconds` |
| **Husbandry: Paid Breedings Per Window** | How many breedings pay XP inside one window. 0 disables the cap. | 8 | 0 – 100 | `exploit_fix_husbandry_breed_xp_awards_per_window` |
| **Husbandry: Breeding Window (sec)** | The window the cap above counts in. 30s is vanilla's own love duration — shortening it silently doubles the effective cap. | 30 | 0 – 600 | `exploit_fix_husbandry_breed_xp_award_window_seconds` |
| **XP From Spawner Mobs (×)** | Combat XP multiplier for mobs from a monster or trial spawner. 0 = a grinder pays nothing. | 0 | 0 – 10 | `experience_formula_mobspawners_multiplier` |
| **XP From Spawn-Egg Mobs (×)** | Combat XP multiplier for mobs placed by a spawn egg or /summon. | 0 | 0 – 10 | `experience_formula_eggs_multiplier` |
| **XP From Portal / Structure Mobs (×)** | Combat XP multiplier for mobs spawned by a nether portal or placed by structure generation. | 0 | 0 – 10 | `experience_formula_nether_portal_multiplier` |
| **XP From Bred Mobs (×)** | Combat XP multiplier for animals born from breeding. | 1 | 0 – 10 | `experience_formula_breeding_multiplier` |
| **Diminishing XP Returns** | Grinding one skill hard pays less and less until you take a break. Ships off. | Off | on / off | `diminished_returns_enabled` |
| **Diminishing Returns: Window (min)** | How long a gain counts towards the threshold before it expires. A longer window means the throttle bites sooner and takes longer to recover from. Per-skill thresholds live in experience.yml. | 10 | 1 – 120 | `diminished_returns_time_interval` |
| **Diminishing Returns: Minimum Payout (×)** | The least a slowed-down gain still pays, as a fraction. 0.05 = you always keep 5%. 1.0 switches the slow-down off. | 0.05 | 0 – 1 | `diminished_returns_guaranteed_minimum_percentage` |

---

## Settings that are not on the screen

A few settings can't go on the screen because they name an **item** (the screen only has switches and numbers). Change them in `config/mcmmo/config.yml`:

| Setting in `config.yml` | Default | What you hold it for |
|---|---|---|
| `Skills.Movement.Second_Wind_Item` | `FEATHER` | Second Wind |
| `Skills.Stealth.Smoke_Bomb_Item` | `GUNPOWDER` | Smoke Bomb |
| `Skills.Husbandry.Herdsmans_Call_Item` | `GOAT_HORN` | Herdsman's Call |
| `Skills.Taming.Pet_Combat_Mode.Toggle_Item` | `BONE` | Switching your pets between passive and aggressive |

Give all four **different** items, or one gesture will set off another.

Everything else, such as how much XP each block or mob is worth, what each perk does at each rank, and fishing and digging treasure, is in the other files in `config/mcmmo/`. See [Configuration](Configuration).

---

## Turning things off in game, without the settings screen

| To… | Do this |
|---|---|
| Stop super abilities going off while you build | Type **`/mcability`**. Type it again to turn them back on. Works instantly, no restart. |
| Hide one skill's XP bar | Settings → **Skills** → that skill's **XP Bar** |
| Stop the chat messages when you ready a tool | Settings → **Abilities** → **Ability Messages** |
| Mute mcMMO's sounds | Settings → **General** → **Master Sound Volume** = 0 |
| Stop the milestone popups | Settings → **General** → **Milestone Plaque Advancements** |
| Stop the fireworks | Settings → **Effects** → **Milestone Firework** and **Super Ability Fireworks** |
| Switch a skill off completely | Settings → **Skills** → that skill |
