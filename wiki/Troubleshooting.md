# Troubleshooting

Something not working the way you expect? Find it below. Also try the [FAQ](FAQ).

**If nothing below helps, look at the game log:** `logs/latest.log` in your game folder. mcMMO writes a line there for anything that goes wrong, so a problem that looks silent in game usually says exactly what happened in the log.

---

## "I changed a setting and nothing happened"

Check these, in order:

1. **Did you load the world again?** Settings are read when a world loads. Leave the world and open it again.
2. **Did you edit the right file?** In 2.0, everything on the in-game settings screen is read **only** from `config/mcmmo/settings.toml`. The same setting in `config.yml`, `experience.yml`, `advanced.yml` or `coreskills.yml` is ignored. Find the setting on [Settings](Settings#every-setting) and change it there.
3. **Was the game running while you edited the file?** Close the game first, or your edit may be overwritten.
4. **Was it a changed default after an update?** mcMMO adds new settings to your files but never changes a value that's already there. To get a new default, delete that line (or the whole file) and mcMMO writes it again.
5. **Is it the right folder?** With a launcher like CurseForge, Prism or Modrinth, each instance has its own `config/mcmmo/` folder, next to its `mods` folder.

## "Move to another spot to fish again"

That's the fishing anti-exploit check: from the 10th catch in one spot, the catch is taken away until you fish at least 3 blocks away. To turn it off, switch off Settings → **Anti-Cheat** → **Fishing Anti-Exploit**, or set `exploit_fix_fishing = false` under `[anti_cheat]` in `settings.toml`. Editing `experience.yml` does nothing for this in 2.0. See [FAQ](FAQ#how-do-i-turn-off-move-to-another-spot-to-fish-again).

## "My skill levels vanished"

- **A different world?** Skills are saved **per world**, in `saves/<world>/mcmmo/players/`. Each world has its own; there's no shared profile.
- **Same world, just updated to 2.0?** 2.0 starts fresh and moved your old levels to `saves/<world>/mcmmo-1.x-backup/`. They're not lost, and you can bring them back: [FAQ → My skill levels reset after I updated to 2.0](FAQ#my-skill-levels-reset-after-i-updated-to-20).

## "My super ability won't unlock"

**Almost always Retro Mode.** It's on by default and uses the classic 1 – 1000 level scale, so every unlock level is 10 times what you might expect: most super abilities unlock at skill level **50**, not 5.

`/mcstats <skill>` shows each perk's rank and the level the next one unlocks at.

## "I gave myself levels and nothing happened"

Same cause as above. Also, `/addlevels` just sets the number. If you want the level-up messages, milestone popups and XP bar to appear as they do in normal play, use **`/addxp`** instead.

Both commands need cheats: a world created with **Allow Cheats: ON** (or op level 2 on a server).

## "Super Breaker (or Tree Feller) keeps going off while I'm building"

Type **`/mcability`** to switch super abilities off; type it again to switch them back on. Or Settings → **Abilities** → **Only Activate When Sneaking**.

## "Acrobatics is gone / Agility is gone"

That's on purpose. Movement is now **three skills**, one for each way you move: [Parkour, Swimming and Flying](Movement-Skills).

It happened in two steps. The original mcMMO's Acrobatics was first renamed Agility in this mod. On 2026-08-17 Agility was retired, and its last two perks, **Fleet Footed** and **Second Wind**, were given to each of the three new skills. Typing `/agility`, `/acrobatics`, `/mcstats agility` or `/mcstats acrobatics` tells you this in game.

**Old Acrobatics or Agility levels don't carry over**: there's no skill left to put them in. Train the three new skills instead. They level quickly at first, and Fleet Footed unlocks at level 1 in each.

Why it was changed: [Movement Skills](Movement-Skills#why-every-perk-sits-on-the-skill-that-earns-it). In short, tying a perk to the average of three skills made some of it impossible to reach for someone who only does one.

## "Stealth earns no XP at all"

1. **Are you sneaking on the ground, and moving?** Sneaking while swimming pays nothing, and neither does sneaking on the spot: you have to cover ground.
2. **Settings → Anti-Cheat → Stealth: Require Real Movement Input.** This check makes sure you're really pressing a movement key, so being carried (on a boat, by a piston) pays nothing. If it's wrongly stopping all your Stealth XP, switching it off will show it. If that fixes it, please **[file an issue](https://github.com/Wulfic/mcMMO-Singleplayer/issues)**: that's a bug, and you shouldn't have to leave it off.

## "Unarmored earns no XP"

- **All four armour slots must be empty**, including the helmet you forgot about.
- Only damage from a **mob or another player** pays. Cactus, fire, falling, lava, drowning and your own TNT pay nothing (Settings → Anti-Cheat → **Unarmored: Require A Living Attacker**).
- One mob only pays **20 times** before it stops counting (**Unarmored: Max Awards Per Attacker**). A mob you've been standing in front of for an hour stopped paying long ago.

## "Iron Skin isn't showing up"

It only works while **all four armour slots are empty**, and it disappears the moment you put anything on.

When it's working, it shows on the **normal armour bar**, because it gives real armour points. If your armour bar is empty while you wear nothing, check your Unarmored level: rank 1 is level **100** with Retro Mode on.

## "My enchanted tool lost its enchantments when I repaired it"

That's how mcMMO's Repair works (the original does the same). Until you have a rank of **Arcane Forging**, repairing an enchanted item on mcMMO's Repair anvil removes **all** its enchantments. With Retro Mode on, that's until Repair level 100.

With a rank, each enchantment has a chance to survive: 10% at rank 1 (Repair 100), up to 60% at rank 8 (Repair 1000). The full table is in [Skills → Repair](Skills#repair). To repair a valuable item safely, use a normal vanilla anvil instead.

## "Call of the Wild doesn't work"

Sneak and **left-click a block** while holding the summoning item. Sneak-left-clicking **the air** doesn't work, on any loader.

## "Second Wind and Smoke Bomb get in each other's way"

They're set to the same item. Give them different ones in `config.yml`:

```yaml
Skills:
    Movement:
        Second_Wind_Item: FEATHER
    Stealth:
        Smoke_Bomb_Item: GUNPOWDER
```

See [Configuration → Change the items that trigger abilities](Configuration#change-the-items-that-trigger-abilities).

## "I'm invisible, but mobs still see me / my armour still shows"

Vanilla's Invisibility doesn't hide armour or held items. That's Minecraft, not a Smoke Bomb bug.

## "Breaking a block I placed gives no XP"

On purpose: otherwise you could place and break the same block forever for XP. mcMMO remembers which blocks you placed, even after a restart (in `placed_blocks.dat` in your world folder). To turn this off: Settings → **Anti-Cheat** → **Track Hand-Placed Blocks**.

## "I can't find Limit Break anywhere"

It's **off by default**, and while it's off it's completely hidden: no bonus damage, nothing in `/mcstats`, no popups.

Turn it on in Settings → **Abilities** → **Limit Break** (`skills_general_limit_break_allow_pve` in `settings.toml`). It then adds **+1 damage per rank** in all 8 combat skills, from +1 at level 100 up to +10 at level 1000. ⚠️ That bonus applies to **every** creature you hit that isn't a player, so humanoid NPCs from other mods take it too. [Why it's off by default](Differences-from-mcMMO#limit-break-ships-off-and-off-is-invisible).

## "Harvesting crops while riding a horse gives no XP"

On purpose, to stop AFK farms: Settings → **General** → **Herbalism: Prevent AFK Leveling**. The original mcMMO has this setting but never actually used it; this mod does.

## "Swimming or Flying levels absurdly fast or slow"

The XP for moving is based on a reference speed for each way you move: sprinting on land, sprint-swimming in water, gliding in the air. These were measured in game on every loader (November 2026), so they should be right for normal travel. Faster travel than the reference (rockets, for example) is capped, and slower travel (walking along a pool floor) earns less.

To level all three faster or slower, change Settings → **Experience** → **Movement XP per Second**. The reference speeds themselves are in `experience.yml` → `Experience_Values.Movement.Travel.Reference_Speed`. If you still see something that looks wrong, please [open an issue](https://github.com/Wulfic/mcMMO-Singleplayer/issues) with what you measured.

## "Shearing a mooshroom gave me shears instead of mushrooms"

Not mcMMO: it's a bug in Forge itself on **Minecraft 26.1, 26.1.1 and 26.1.2** (Forge 62.0.9, 63.0.2, 64.1.5, 64.1.6 and 64.1.8, every version mcMMO was tested with there, up to December 2026). Forge hands you five copies of your shears instead of the five red mushrooms. mcMMO doesn't touch that code, and it still pays the right Husbandry XP.

Forge on 26.2 and later (26.2, 26.3, 26.4 and 26.4.1), Fabric and NeoForge on every version, and Quilt on every version it runs, give the mushrooms normally. Until Forge fixes it, shear mooshrooms on one of those.

---

## Filing a good issue

Please report bugs on [this mod's issue tracker](https://github.com/Wulfic/mcMMO-Singleplayer/issues), not the original mcMMO's. It helps a lot to include:

- **What happened**, exactly: the message on screen, what `/mcstats` showed, the block that did or didn't break
- Your Minecraft version, loader (Fabric, Quilt, NeoForge or Forge) and mcMMO version
- Whether **Retro Mode** is on
- The part of `logs/latest.log` from when it happened
- Any other mods you have installed
