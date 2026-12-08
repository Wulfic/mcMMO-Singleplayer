# Skills

**26 skills** — **24 primary** skills that earn XP directly, and **2 child skills** whose level is the average of their parents and which earn no XP of their own.

| Category | Skills |
|---|---|
| **Gathering** | [Mining](#mining), [Woodcutting](#woodcutting), [Herbalism](#herbalism), [Excavation](#excavation), [Fishing](#fishing), [Husbandry](#husbandry) |
| **Combat** | [Swords](#swords), [Axes](#axes), [Unarmed](#unarmed), [Archery](#archery), [Crossbows](#crossbows), [Tridents](#tridents), [Maces](#maces), [Spears](#spears), [Taming](#taming), [Hunter](#hunter) |
| **Movement** | [Parkour](#parkour), [Swimming](#swimming), [Flying](#flying) |
| **Misc** | [Stealth](#stealth), [Unarmored](#unarmored), [Repair](#repair), [Alchemy](#alchemy), [Cooking](#cooking) |
| **Child** | [Salvage](#salvage-child), [Smelting](#smelting-child) |

Your **power level** is the sum of all skill levels except the two child skills: a child's level is the mean of its parents', so counting it would count them twice.

> ### ⚠️ Read this before the tables
>
> **The eight "Limit Break" sub-skills are off by default.** They are implemented — each grants a flat **+1 damage per rank**, from +1 at level 100 up to +10 at level 1000 — but they ship **disabled**, because against mobs that bonus is not nerfed the way it is against an armoured player in multiplayer, and +10 is more than a diamond sword's base damage.
>
> While they are off they are **completely invisible**: no damage, no `/mcstats` entry, no rank plaques. Nothing nags you about a mechanic you aren't using. Turn them on in **Settings → Abilities → Limit Break**, or set `skills_general_limit_break_allow_pve = true` in `settings.toml` (`Skills.General.LimitBreak.AllowPVE` in `advanced.yml` on v1.5.2 and older).
>
> ⚠️ Once enabled, the bonus applies to **every non-player entity** — so if you run mods that add humanoid NPCs, those NPCs take the full bonus damage from your hits too.

---

## Child skills

A child skill has **no save key and earns no XP**. Its level is recomputed from its parents every time your profile loads. You cannot `/addlevels` or `/addxp` one — grant to the parents.

| Child skill | Level is the average of |
|---|---|
| **Salvage** | Repair + Fishing |
| **Smelting** | Mining + Repair |

Because it's a **mean**, a child skill needs both parents raised: Repair 1000 on its own is Salvage **500**.

---

# Gathering

> **The tool matters on 2.0 jars**, as it did in the original mcMMO: Mining, Woodcutting and Excavation pay XP (and roll their bonus drops and treasures) only with their own tool, so a stone punched by hand or a log cut with a pickaxe pays nothing. **v1.5.2 and older** pay with any tool, and pay Woodcutting for Shroomlight and the two wart blocks.

## Mining

Earn XP by mining ore and stone with a pickaxe (a hoe counts too). Super ability: **Super Breaker**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Super Breaker | 1 | Speed boost, doubles your Double Drops chance, and turns each one into a triple. Super ability. |
| Double Drops | 1 | Skilfully mine double the loot. Unlocks at Mining 1. |
| Mother Lode | 1 | Masterfully mine triple the loot. **Unlocks at Mining 1000**, and then triples with or without Super Breaker — it is Mining's mastery, not part of the ability. |
| Blast Mining | 8 | Bonuses to mining with TNT. Detonate with flint & steel. |
| Bigger Bombs | 1 | Increases TNT explosion radius. |
| Demolitions Expertise | 1 | Decreases damage taken from TNT explosions. |

## Woodcutting

Earn XP by chopping logs with an axe. Super ability: **Tree Feller**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Tree Feller | 1 | Fells a whole tree at once. Super ability. |
| Harvest Lumber | 1 | Skilfully extract up to double the lumber. |
| Clean Cuts | 1 | Masterfully extract up to triple the lumber. |
| Leaf Blower | 1 | Blow away leaves. |
| Knock on Wood | 2 | Find additional goodies when using Tree Feller. |

## Herbalism

Earn XP by harvesting crops and plants, with any tool or none. Shroomlight and nether / warped wart blocks are Herbalism blocks, even cut with an axe. Super ability: **Green Terra**.

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Green Terra | 50 | Triple drops (see Verdant Bounty), and Green Thumb's replant needs no roll and counts as one Green Thumb rank higher (up to 4). Super ability. |
| Green Thumb | 250 | **Replant:** break a crop with a hoe (cocoa with an axe too), not sneaking, with its seed in your inventory: a chance, **0.1 %** per Herbalism level up to **100 %** at 1000, that it replants itself a second later for one seed. The rank (250 / 500 / 750 / 1000) sets how grown it comes back: wheat, carrots and potatoes at age 1 / 2 / 3 / 4, beetroots and nether wart at 0 / 1 / 2 / 2, cocoa and sweet berries at 0, then 1 from rank 2. An unripe crop comes back at age 0. **Block:** right-click cobblestone, a cobblestone wall or stone bricks with wheat seeds to make it mossy, or dirt or a dirt path to grow grass, at the same chance; the seed is spent even when it fails. Nothing below Herbalism 250, Green Terra included. |
| Double Drops | 1 | Skilfully harvest double the loot. |
| Verdant Bounty | 1000 | While **Green Terra** is active, a successful Double Drop roll yields *triple* instead of double. It is a rider on Green Terra, not a roll of its own — so its chance **is** the Double Drop chance, and you tune it with `DoubleDrops`. |
| Farmer's Diet | 200 | Improves hunger restored from farmed foods. |
| Hylian Luck | — | Break a small flower, short grass, a fern, a dead bush, a sapling or a flower pot with a sword: a chance, **0.01 %** per Herbalism level up to **10 %** at 1000, of a treasure **instead of** the normal drop (below). A flower pot struck on a lost roll breaks with no drop. |
| Shroom Thumb | — | Right-click dirt, a grass block or a dirt path holding a brown or red mushroom, with one of each in your inventory: a chance, **0.05 %** per Herbalism level up to **50 %** at 1000, of turning it to mycelium. One brown and one red mushroom are spent even when it fails. |

Unlock levels are RetroMode, the shipped default; in Standard mode divide by ten.

> **Note:** harvesting crops **from horseback pays no XP** (Settings → General → **Herbalism: Prevent AFK Leveling**, shipped on). This is an anti-AFK gate, not a bug.

**Hylian Luck and Shroom Thumb have no rank ladder** and deliberately no `skillranks.yml` entry — they are gated by a chance that scales with Herbalism rather than by an unlock level. The same call Mob Mastery and Roll made.

**What Hylian Luck turns up** (`treasures.yml`), as a share of each won roll:

| Broken with a sword | Treasure |
|---|---|
| A small flower (poppy, dandelion, blue orchid, allium, azure bluet, any of the four tulips) | apple 20 %, potato 40 %, carrot 40 % |
| Short grass, a fern, a dead bush or a sapling | cocoa beans 20 %, pumpkin seeds 40 %, melon seeds 40 % |
| A flower pot | diamond 5 %, emerald 14.25 %, gold nugget 32.3 %, copper nugget 48.45 % |

> ⚠️ **These shares are the 2.0 jars' `treasures.yml`.** A `treasures.yml` written by an older jar keeps its own values, where every row is certain and only the first of each group (melon seeds, a carrot, an emerald) can ever drop. Delete that file to have it written fresh with these. The treasures are tried top to bottom and the first that rolls wins, so if you edit them, put the rarest first.

## Excavation

Earn XP by digging dirt, sand, gravel and clay with a shovel. Super ability: **Giga Drill Breaker**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Giga Drill Breaker | 1 | 3× drop rate, 3× XP, speed boost. Super ability. |
| Archaeology | 8 | Unearth treasure while digging; higher levels also turn up experience orbs. |

## Fishing

Earn XP by fishing.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Treasure Hunter | 8 | Fish up treasure in place of the catch; each rank raises the chance and the rarity (`fishing_treasures.yml`) and multiplies the catch's vanilla XP orb. Enchanted books are among its treasures. |
| Magic Hunter | 1 | A fished tool, weapon or piece of armour can arrive **enchanted**. (Enchanted books come from Treasure Hunter, not from this.) |
| Shake | 8 | Reel in a hooked mob to shake an item off it, hurting it a little. |
| Master Angler | 8 | Fish bite more frequently; better from a boat. |
| Fisherman's Diet | 5 | Improves hunger restored from fished foods. |
| Ice Fishing | 1 | Reel in a hook resting on ice over water, with the ice in your crosshair, to melt a 3×3 fishing hole. |

> Fishing has an **overfishing punishment**: casting repeatedly into the same small patch of water eventually stops paying and warns you. Move the boat.
>
> A catch landed **within 1 second of the last** pays no Fishing XP and rolls no treasure (the chat says *"Chaotic movements will scare fish!"*); you still keep the fish and its experience orb.

## Husbandry

**New in this port.** The livestock lifecycle. **Six XP verbs** — breed, raise, feed a baby, shear, harvest a hive, and milk or brush. Super ability: **Herdsman's Call**. Full page: **[Husbandry](Husbandry)**.

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Multi-Breed | 1 | One handful of feed sets nearby animals of the same species courting too — up to 4 extra, out to 40 blocks. |
| Twins | 1 | Chance for a breeding to bear two young. Egg-laying breeders never twin. |
| Bountiful Harvest | 1 | Shear, hive, milk and brush all yield a second helping, and sometimes cost the tool no durability. |
| Beekeeper | 100 | Rob a hive and the bees never mind — no campfire needed, ever. Plus extra comb and honey. |
| Accelerated Growth | 150 | Animals you bred grow up sooner, and a feed sometimes counts twice. |
| Brood | 200 | Thrown eggs hatch far more often, sometimes in fours. |
| Selective Breeding | 250 | Foals are nudged toward the best their species allows. Horse family only. |
| Hidden Bounty | 300 | A rare find on any harvest — name tags, honey blocks, string, scutes, leather. |
| Herdsman's Call | 100 | The herd follows you, harvest cooldowns are ignored and every harvest doubles. Super ability, triggered by holding a **goat horn** and right-clicking. |

> **Husbandry vs Taming: the line is the verb, never the species.** Taming pays *once*, for making an animal yours. Husbandry pays *repeatedly*, for what you do with it afterwards. Breeding a tamed wolf is Husbandry; feeding a wolf to heal it in a fight is Taming.

> **Nothing a dispenser does pays anything**, and an unlisted species pays nothing for either breeding *or* raising. Both are deliberate — see the [full page](Husbandry#what-deliberately-pays-nothing).

---

# Combat

Combat XP is paid **per hit**, not per kill. See [XP and Levelling](XP-and-Levelling#combat-xp-is-per-hit). **[Hunter](#hunter) is the one exception** — it pays per kill.

## Swords

Super ability: **Serrated Strikes**.

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Serrated Strikes | 50 | AoE damage with a chance to apply Rupture. Super ability. |
| Rupture | 1 | A chance that a sword hit which leaves the creature alive starts a bleed: **15 %** at rank 1, **33 %** at rank 2 (Swords 150), **40 %** at rank 3 (750), **66 %** at rank 4 (900), less on a swing that is not fully charged. The bleed takes **0.5** / **0.75** / **0.9** / **1** health (by rank) twice a second for **5** seconds; it ignores armour and never kills. Then it explodes once for **10** / **20** / **30** / **40** damage as your attack: armour reduces it and it can kill. A new hit on a bleeding creature restarts the bleed, so it explodes 5 seconds after your last hit. Neither the bleed nor the explosion pays Swords XP. |
| Counter Attack | 200 | A chance, **6 %** at Swords 200 up to **30 %** at Swords 1000, that a creature hitting you in melee while you hold a sword takes back **1/2** of the damage you took. |
| Stab | 750 | **+2.5** damage on every sword hit, **+4** from Swords 1000 (rank 2), less on a swing that is not fully charged. |
| Swords Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

Unlock levels are RetroMode, the shipped default; in Standard mode divide by ten.

## Axes

Super ability: **Skull Splitter**.

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Skull Splitter | 50 | AoE damage. Super ability. |
| Critical Strikes | 1 | A chance, **0.0375 %** per Axes level up to **37.5 %** at Axes 1000, that an axe hit does **2x** damage. It doubles the hit after armour, with Axe Mastery and Greater Impact already in it. Less on a swing that is not fully charged. |
| Axe Mastery | 50 | **+1** damage on every axe hit, one more at Axes 100, 150 and 200, so **+4** from Axes 200. Less on a swing that is not fully charged. |
| Armor Impact | 1 | Against a creature that wears armour: every piece it wears has a **25 %** chance on each hit to lose **6.5** durability per rank, rounded down. 20 ranks: rank 2 at Axes 100, then one every 50 levels, so **130** at Axes 1000. Unbreaking lowers it (Unbreaking III: 70 %). It can wear a piece down to no durability left, but never breaks it on that hit. A turtle shell counts as armour. Less on a swing that is not fully charged. |
| Greater Impact | 250 | Against a creature that wears **no** armour: a **25 %** chance on each hit of **+2** damage and a knockback along the way you are looking. Less on a swing that is not fully charged. |
| Axes Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

Unlock levels are RetroMode, the shipped default; in Standard mode divide by ten.

## Unarmed

Fighting with an empty hand. Super ability: **Berserk**. (Not to be confused with **[Unarmored](#unarmored)**, which is about wearing no *armour*.)

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Berserk | 50 | +50 % damage, breaks weak materials. Super ability. |
| Steel Arm Style | 1 | Flat bonus damage on every punch, rising over 20 ranks: **+1** at Unarmed 1, **+13.5** at Unarmed 1000. Less on a swing that is not fully charged. |
| Arrow Deflect | 200 | A chance, **10 %** at Unarmed 200 up to **50 %** at Unarmed 1000, that an arrow hitting you while your main hand is empty is deflected: no damage. Spectral arrows and tridents are not deflected. |
| Block Cracker | 500 | Break rock with your fists: while Berserk is active, a bare-handed strike cracks stone bricks, deepslate bricks and tiles, polished blackstone bricks and nether bricks every time. |
| Unarmed Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

Unlock levels are RetroMode, the shipped default; in Standard mode divide by ten.

## Archery

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Skill Shot | 1 | **+10 %** bow damage per rank, 20 ranks: rank 2 at Archery 100, then every 50 levels to rank 20 at 1000 (**+200 %**). The bonus never adds more than **+9** damage to one arrow. |
| Daze | — | **No effect in singleplayer.** Upstream it dazes only another *player* (PvP), so no shot here ever dazes, and `/mcstats archery` does not list it. |
| Arrow Retrieval | 1 | A chance, **0.1 %** per Archery level, up to **100 %** at Archery 1000, that an arrow you loose is retrievable: if it strikes a creature, it drops when that creature dies. Decided when you loose it; an Infinity bow or a Piercing weapon never retrieves. |
| **Explosive Shot** | 50 | **Super ability, new in this port.** Ready the bow by **sneaking while you draw it**, then shoot: for the ability's length every arrow you fire from a bow explodes where it lands, with power **2** (TNT is 4), reaching about **4** blocks. Only hostile mobs are hurt or knocked back, and each one hurt pays Archery XP like a hit of its own. Never you, your pets, other players, passive animals or villagers; no fire, and no blocks broken (`Breaks_Blocks`). 240-second cooldown. See [Super Abilities](Super-Abilities#explosive-shot-what-the-blast-hits). |
| Archery Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

**Daze has no rank ladder** and no `skillranks.yml` entry. Its `advanced.yml` keys (`Skills.Archery.Daze`) are kept so an existing config still loads; they change nothing.

## Crossbows

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Powered Shot | 1 | **+10 %** crossbow damage per rank, 20 ranks: rank 2 at Crossbows 100, then every 50 levels to rank 20 at 1000 (**+200 %**). The bonus never adds more than **+9** damage to one bolt (Skill Shot's cap: Powered Shot reads Archery's `SkillShot.MaxDamage`, as upstream does). |
| Trick Shot | 50 | A bolt that hits a block at a **glancing** angle, at least **45°** off head-on, ricochets off it, keeping its crit, Piercing and potion; a steeper hit sticks, as any arrow does. **1** bounce at rank 1, **2** at Crossbows 200, **3** at 400; only the first bounce needs the glancing angle. A ricochet flies at **1** block a tick (a crossbow looses at about 3.15), so it hits for about a third of a direct shot, plus Powered Shot, and pays Crossbows XP. Spectral arrows, fireworks and a bow's arrows never ricochet. |
| **Super Shotgun** | 50 | **Super ability, new in this port.** Ready the crossbow by **sneaking while you right-click it** (loading it, or firing it loaded), then fire: for the ability's length every crossbow shot also fires **4** extra bolts in a fan, **10°** apart: at ±10° and ±20° of your aim, or at ±20° and ±30° with Multishot (outside its own three). The extras are copies of what you loaded, a firework rocket included; they use no ammo and no durability, cannot be picked up, and each hit pays Crossbows XP like any bolt. 240-second cooldown. See [Super Abilities](Super-Abilities#super-shotgun-the-fan). |
| Crossbows Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

## Tridents

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Impale | 50 | **+1** trident damage at rank 1, then **+(1 + 0.5 × rank)**: **+2** at rank 2 (Tridents 150), **+2.5** at rank 3 (250) … **+6** at rank 10 (1000). A thrown trident always gets the whole bonus; a melee swing that is not fully charged gets less. |
| **Tempest** | 50 | **Super ability, new in this port.** Ready the trident by **sneaking while you right-click it** (the throw's charge), then throw: for the ability's length a thrown trident that hits a mob calls down a lightning bolt and deals **+5** damage, and every trident you throw **comes back to you** as if it had Loyalty III, hit or miss. The bolt is only for show: no fire, no charged creepers, no scraped copper. Tridents XP is paid on the whole hit. 240-second cooldown. See [Super Abilities](Super-Abilities#tempest-the-strike). |
| Tridents Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

## Maces

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Crush | 100 | **+1.5** damage on every mace hit, one more per rank: **+2.5** at Maces 250, **+3.5** at 750, **+4.5** at 900. Less on a swing that is not fully charged. |
| Cripple | 50 | A chance that a mace hit which leaves the creature alive slows it: **10 %** at rank 1, **15 %** at rank 2 (Maces 200), **20 %** at rank 3 (400), **33 %** at rank 4 (800), less on a swing that is not fully charged. **Slowness III** for **1.5** seconds; a creature that is already slowed is not crippled again. |
| Maces Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |
| **Shockwave** | 50 | **Super ability, new in this port.** Ready the mace with a right-click, then hit: for the ability's length every mace hit also strikes the hostile mobs within **3** blocks of your target (**6** on a falling smash attack) for **50 %** of your hit's damage, knocks them back, and pays Maces XP for each. Never you, your pets, passive animals or villagers. 240-second cooldown. See [Super Abilities](Super-Abilities#shockwave-who-else-gets-hit). |

## Spears

> ⚠️ **Spears needs Minecraft 1.21.11 or newer.** Spear items don't exist below it, so on every older band the skill is **switched off entirely** — no XP, no procs, no XP bar, no milestone plaques and no `/mcstats` line. Nothing on this page applies there.
>
> This is decided by asking the game's item registry at startup, not by a version number written into the mod, and it is deliberately **not** something you can override in `coreskills.yml` — there would be nothing for the skill to act on. `/mcstats spears` names the Minecraft version as the reason, precisely so you aren't sent to edit a config key that cannot help. See [Installation → Supported versions](Installation#supported-versions).

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Spear Mastery | 50 | **+0.4** damage per rank on every spear hit: 8 ranks, at Spears 50, 150, 300, 450, 600, 750, 900 and 1000, so **+3.2** from Spears 1000. Less on a swing that is not fully charged. |
| Momentum | 1 | A chance on each spear hit that **you** get **Speed III** for **2** seconds per rank: **5 %** at rank 1 up to **50 %** at rank 10 (Spears 950), which lasts **20** seconds. 10 ranks, 5 % more each. Less on a swing that is not fully charged. A Speed you already have that is stronger is kept. |
| **Skewer** | 50 | **Super ability, new in this port.** Ready the spear by **sneaking while you right-click it** (the start of its charge), then hit with it, a jab or a charge: for the ability's length every spear hit runs on **3** blocks past the farthest mob it struck, along your aim, and hits up to **3** more hostile mobs in that line, nearest first, each for the damage your hit dealt; each pays Spears XP. A mob the hit already struck is not hit twice. Never you, your pets, passive animals or villagers. 240-second cooldown. See [Super Abilities](Super-Abilities#skewer-the-line). |
| Spears Limit Break | 100 | **Off by default.** Flat +1 damage per rank (rank 1 at level 100, rising to +10 at level 1000), added after every other bonus: less on a melee swing that is not fully charged, while an arrow, bolt or thrown trident always gets all of it. Enable in Settings -> Abilities. |

Trained with any of the seven vanilla spears (wooden, stone, copper, iron, golden, diamond, netherite). XP is paid per hit on the damage that lands, like every other melee skill.

> ⚠️ **Fixed in GitHub #7:** before that, spears paid **no XP and no bonus damage at all** — the combat dispatch had no arm for them, on a stale belief that spears weren't vanilla items. If you swung a spear on an older build, none of it counted.

## Taming

Earn XP by taming animals and fighting alongside your wolves.

Taming pays once per animal, when it becomes yours. An animal that came from a spawn egg, `/summon`, a dispenser or a mob spawner pays nothing when tamed, as in upstream mcMMO. (2.0 jars; **v1.5.2 and older** pay for it.)

| Sub-skill | Unlocks at | Effect |
|---|---|---|
| Call of the Wild | 1 | Summon an animal to your side. **Sneak + left-click a block** holding the summon item: **10** bones for a wolf (at most **2** at once), **10** cod for a cat (at most **1**) or **10** apples for a horse (at most **1**). Each stays **240** seconds and is gone when you leave the world. A summon pays no Taming XP. |
| Beast Lore | 1 | Hit a tameable animal, tamed or wild, with a bone to read its owner (when it has one) and health, and a horse's speed and jump, instead of hurting it. |
| Environmentally Aware | 100 | Your wolves take no fall damage. A wolf hurt by a cactus, a berry bush, a stalagmite, fire, a campfire, magma or lava is teleported to you, unless that hit would kill it; the hit itself still lands. |
| Gore | 150 | A chance, up to **100 %** at Taming 1000, that a bite does **2×** damage. |
| Fast Food Service | 200 | A **50 %** chance that a bite heals your wolf by the damage it dealt. |
| Pummel | 200 | A **10 %** chance that a bite knocks the target back. |
| Thick Fur | 250 | Your wolves take **1/2** the damage of melee hits and projectiles, and burning goes out at its first tick. Fire and lava themselves still hurt. |
| Holy Hound | 350 | Magic, poison and wither damage is healed back as it lands, so a hurt wolf loses nothing; a wolf at full health still takes the hit. |
| Shock Proof | 500 | Explosions and lightning do **1/6** of their damage to your wolves. |
| Sharpened Claws | 750 | Your wolves' bites do **+2** damage. |

Unlock levels are RetroMode, the shipped default; in Standard mode divide by ten. Everything from Environmentally Aware down is your **wolves'**: cats, parrots and horses get none of it, as upstream.

> **2.0 jars:** Gore rolls its chance, and Holy Hound unlocks at 350. **v1.5.2 and older** double every bite once Gore unlocks, and heal from Taming 100. See [Differences](Differences-from-mcMMO#behaviour-differences-worth-knowing).

> **Your pets have a combat stance.** *New in this port, and not a sub-skill* — no level gate, no rank, and it belongs to **you**, not to any one animal.
>
> | Stance | What your pets do |
> |---|---|
> | **Passive** *(the default)* | Your pets fight only what you fight. |
> | **Aggressive** | Idle pets pick the nearest hostile to **you** and go for it. |
>
> **To switch: sneak and right-click any pet you own while holding a bone in your main hand.** You'll get a chat message telling you which stance your pets are now in. The animal you click is only proving it's yours — **the stance changes for all of your pets**, including the ones back at base.
>
> ⚠️ **The cost of the gesture, stated plainly:** while a bone is in your main hand, sneak + right-click **changes the stance instead of sitting the pet**. A plain right-click, or any other item in hand, still sits it exactly as vanilla does. That trade exists because vanilla already owns the plain right-click on a wolf, so the gesture has to take the click rather than merely watch it.
>
> ⚠️ **Aggressive is a new way to lose a pet.** Your wolves will start fights you didn't, including ones they can't win. Creepers and ghasts are excluded (vanilla already refuses those), and so is the warden — a pack cannot kill one, and the noise brings it to you. Everything else hostile is fair game.
>
> **Toggling back to passive mid-fight lets the current fight finish.** Passive stops your pets *picking* new targets; it doesn't call them off something already chewing on them.
>
> 🔑 **"My pets ignore what I shoot" is fixed, and it was never about the stance.** A wolf's natural follow range is 16 blocks, and past that vanilla drops the target the moment the wolf takes it — so it stayed at your side. A melee kill happens at about 3 blocks and a bow kill at 20–40, which is the whole of what players saw. Pets you sic by shooting something now chase it properly **in both stances** (a wolf closes on a zombie shot at 25 blocks in about 7 seconds). ⚠️ In **1.5.2 and older** jars this fix did not work: it raised the range too late, after vanilla had already dropped the target.
>
> Tune or disable all of it under `Skills.Taming.Pet_Combat_Mode` — see [Configuration](Configuration#change-how-your-pets-pick-their-fights).

> **Pets follow you through a teleport.** *New in this port, and not a sub-skill* — it has no level gate and no rank. Make a long jump inside one world (an ender pearl, a `/tp`, a chorus fruit, a respawn) and your tamed wolves, cats and parrots come with you.
>
> This is a deliberate override of vanilla, not a port fix. Vanilla *means* to do this — a wolf's follow goal teleports it to you from any distance once you're 12+ blocks away — but a pet outside your simulation distance stops being ticked, so it never runs the goal and is simply left behind. Turn it off with `Skills.Taming.Pets_Follow_Teleport: false` in `config.yml` to get vanilla behaviour back exactly.
>
> Three deliberate limits: **a sitting pet never moves** (so is a leashed or ridden one — "sit" is an order to stay, so posting a guard still works, and that, not distance, is what keeps the pets at your base at your base); only pets within `Pets_Follow_Teleport_Radius` (default **128** blocks) of where you left come along, which is roughly the band in which a pet could still have been ticking at all; and **cross-world moves are not covered** — a nether portal leaves your wolves in the overworld, same as vanilla.

## Hunter

**New in this port,** and **not a weapon skill** — Hunter cares only about *what died*, never about what you swung. XP is paid **per kill**, priced by the victim's danger tier. Full page: **[Hunter](Hunter)**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Mob Mastery | — | Kill **500 / 2,500 / 10,000** of *one* creature for **+1.0 / +2.0 / +3.0** damage against that creature, forever. |
| Trophy Hunter | 4 | Chance for a kill to roll its **own loot table a second time**. One mob tier per rank: 100 / 300 / 600 / 900. |
| Quarry Sense | 1 | **Crouch** and hit any creature with a bone to read your hunt log against it. |

**Mob Mastery has no rank ladder** and deliberately no `skillranks.yml` entry — it unlocks on a per-creature kill counter, which no level-keyed rank can express, so a rank display would only lie. It is the one sub-skill in the mod that doesn't appear in `/mcstats`' ranks list.

> **Farmed creatures count for nothing** — spawner, trial spawner, bred, spawn-egg, `/summon` and structure spawns are all excluded, for XP, mastery *and* Trophy Hunter alike. The marker survives world reloads and survives a zombie drowning into a drowned.

---

# Movement

Three skills, one per medium you travel through. Each owns the perks specific to its own medium, plus its own copy of the two that work in every medium — **Fleet Footed** and the **Second Wind** super ability.

Those two appear once under each skill below and unlock separately, but Second Wind is still **one ability on one cooldown**: it picks its body from how you are actually moving. Reaching Swimming 50 gets you the water body whether or not you have ever flown.

Movement XP is **speed-normalised**: you're paid per *second* of travel with each tick's distance clamped at the medium's reference speed. Going faster than the reference pays nothing extra. Full explanation on **[Movement Skills](Movement-Skills)**.

## Parkour

Earn XP by **sprinting on land**. Falling, rolling and dodging pay into Parkour too.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Dodge | 1 | A chance — up to 20 % at Parkour 1000 — to halve an attack's damage. Available from level 1. |
| Roll | — | A chance to negate up to **14** fall damage. Hold **sneak** as you land for a **Graceful Roll**: twice the odds, the same 14 negated. |
| Athlete | 1 | Sprinting costs less hunger — while you sprint, *everything* that makes you hungry is discounted, a jump or a mined block included. Unlocks at Parkour 150 (RetroMode). |
| Smash | 1 | A **25 %** chance that a melee hit thrown while sprinting, with anything in hand or nothing, deals **+2** damage and **0.8** extra knockback. Unlocks at Parkour 1000 — Parkour's capstone. |
| Snow Walker | 1 | Cross **powder snow** without sinking into it. Unlocks at Parkour 450 (RetroMode). |
| Fleet Footed | 1 | Sprint faster — up to 20 % at Parkour 1000. Walking is unchanged. Available from level 1. |
| Second Wind | 1 | **Lunge** forward, striking whatever you land on. Super ability, triggered by holding a **feather** and right-clicking. Unlocks at Parkour 50 (RetroMode). |

Every one of them is gated on Parkour itself, so you earn them by running, jumping and landing rather than by a swimmer and a flier dragging an average up. Roll and Dodge matter most: falling and dodging pay their XP *into* Parkour, so the very hits that earn them now level their own unlock at full rate.

Roll has no rank ladder — and so deliberately no `skillranks.yml` entry — it is available from level 1 and its odds scale linearly with Parkour, reaching the configured maximum at Parkour 1000 (RetroMode). `/mcstats parkour` shows both the plain and the Graceful figure.

## Swimming

Earn XP by **swimming**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Lead Lungs | 1 | Hold your breath far longer underwater. Unlocks at Swimming 300 (RetroMode). |
| Lake Raider | 1 | Underwater digging turns up treasure. Unlocks at Swimming 1000 — Swimming's capstone. |
| Fleet Footed | 1 | Move faster through water. Available from level 1. |
| Second Wind | 1 | **Surge** through the water for a while. Super ability, same feather trigger. Unlocks at Swimming 50 (RetroMode). |

## Flying

Earn XP by **elytra gliding**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Glide | 1 | Descend more slowly while gliding: each tick drops you up to 50 % less. Unlocks at Flying 300 (RetroMode). |
| Solar Wings | 1 | A worn elytra slowly mends in daylight. Unlocks at Flying 1000 — Flying's capstone. |
| Fleet Footed | 1 | Move faster while gliding: each tick carries you up to 15 % farther. Available from level 1. |
| Second Wind | 1 | **Soar** with a burst of forward speed. Super ability, same feather trigger. Unlocks at Flying 50 (RetroMode). |

Both are gated on Flying itself, and for these two that is the difference between slow and impossible. Read against an average of Parkour, Swimming and Flying, their unlocks needed Flying **1050** and **2250** from a player who only flew — past the level cap, so a specialist could never reach them at all. [Why](Movement-Skills#why-every-perk-sits-on-the-skill-that-earns-it).

Fleet Footed and Glide never build on themselves: your elytra's momentum is vanilla's. **v1.5.2 and older** applied them to the momentum, so from about Flying 70 a glide kept speeding up with no limit.

---

# Misc

## Stealth

**New in this port.** Earn XP by sneaking under your own power. Super ability: **Smoke Bomb**. Full page: **[Stealth](Stealth)**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Padfoot | 1 | Sneak faster: at Stealth 1000, exactly as fast as you walk. |
| Assassin | 1 | Backstab: a melee hit thrown while sneaking, with anything in hand or nothing, if you have not taken damage for **5** seconds, deals **×1.4** its damage at Stealth 400, rising to **×2** at Stealth 1000. Unlocks at Stealth 400 (RetroMode). |
| Smoke Bomb | 1 | Vanish. Super ability, triggered by holding **gunpowder** and right-clicking. Unlocks at Stealth 1000 — Stealth's capstone. |

## Unarmored

**New in this port.** Earn XP by taking damage with **every armour slot empty**. Full page: **[Unarmored](Unarmored)**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Iron Skin | 4 | Real armour points while wearing nothing — leather (7) → gold (11) → iron (15) → diamond (20). |
| Thorny Skin | 1 | With every armour slot empty, a creature that hits you in melee is dealt **0.35** damage back at Unarmored 350, rising to **1** at Unarmored 1000; its armour reduces it. Arrows, fire and falls reflect nothing. Unlocks at Unarmored 350 (RetroMode). |

## Repair

Earn XP by repairing tools and armour on an anvil (an **iron block** by default).

| Sub-skill | Ranks | Effect |
|---|---|---|
| Repair Mastery | 1 | Increased repair amount. |
| Super Repair | 1 | Chance to repair twice the amount. Unlocks at 400 with a 40 % chance, rising to 100 % at Repair 1000. |
| Arcane Forging | 8 | A chance for each enchantment to survive a repair: kept 10 % of the time at rank 1, up to 60 % at rank 8, otherwise lost. A kept enchantment above level 1 may also drop one level (75 % at rank 1, down to 10 % at rank 8). Unlocks at 100. |

> ⚠️ **Without an Arcane Forging rank, repairing an enchanted item strips *every* enchantment.** In RetroMode that means below Repair 100. This is faithful to upstream mcMMO and is not a bug — but it will absolutely eat your good pickaxe if you don't know about it.

Every item in the shipped `repair.vanilla.yml` repairs from Repair level 0: its `MinimumLevel` field is 0 on all of them, and you can raise one to gate that item. **Copper equipment is repairable and salvageable from Minecraft 1.21.9**, the version that added it; on every older band those rows have nothing to match and every other tier behaves as described. See [Installation → Supported versions](Installation#supported-versions).

## Alchemy

Earn XP by brewing potions.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Catalysis | 1 | Increases brewing speed — up to **4× faster** at max level. |
| Concoctions | 8 | Brew potions with more ingredients. |

**Concoctions tiers (from 2.0).** Each Concoctions rank unlocks the next tier of ingredients in `potions.yml`, and every tier keeps the ones below it:

| Tier | Ingredients it adds |
|---|---|
| 1 | the vanilla brewing ingredients except phantom membrane and rabbit's foot; also lily pad, though no recipe uses it |
| 2 | carrot, slime ball, phantom membrane |
| 3 | quartz, rabbit's foot |
| 4 | apple, rotten flesh |
| 5 | brown mushroom, ink sac |
| 6 | fern (Saturation, including splash and lingering from 2.0) |
| 7 | poisonous potato |
| 8 | golden apple |

- **By hand**, a brewing stand's ingredient slot takes an mcMMO ingredient (click, right-click or shift-click) once **your** tier includes it.
- **By hopper**, it takes one up to the tier of **whoever last used that stand**, or tier 1 if nobody has. `Skills.Alchemy.Enabled_for_Hoppers: false` in `config.yml` keeps hoppers to vanilla ingredients. `Prevent_Hopper_Transfer_Ingredients: true` keeps hoppers, droppers and hopper minecarts out of the ingredient slot altogether, and `Prevent_Hopper_Transfer_Bottles: true` out of the three bottle slots; fuel always goes in (both ship `false`; 2.0 jars).
- **The brew** is judged at the tier of whoever last used the stand. An ingredient above that tier brews nothing of mcMMO's. Phantom membrane and rabbit's foot are also vanilla ingredients, so below their tier they still brew the vanilla way, for no Alchemy XP.

> **v1.5.2 and older:** mcMMO's own ingredients cannot be put in a brewing stand at all, so most of the tree cannot be brewed, and the tiers are not applied.

## Cooking

**New in this port.** Earn XP by cooking food in a furnace, smoker, blast furnace or campfire, and by crafting food at a bench. No super ability. Full page: **[Cooking](Cooking)**.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Master Chef | 5 | Chance to pull a second helping out of a finished cook — up to 33 % at Cooking 1000. Unlocks at 50. |
| Power Cook | 5 | Cooked and crafted food carries a lingering status effect when you eat it — 3 s at rank 1, 15 s at rank 5, always amplifier 0. Unlocks at 100. |
| Kitchen Efficiency | 3 | Fuel burns 2× / 3× / 4× longer when the furnace's input is a food. Unlocks at 250. |

> **Cooking is [Smelting](#smelting-child)'s other half.** The two share the furnace and split it by **input** — ore pays Smelting, food pays Cooking, and never both.

> ⚠️ **Cooking has one anti-farm gate and only one: the hourly cook cap (Settings → Anti-Cheat → **Cooking: Max Paid Cooks Per Hour**), default 1200 items.** An item has no spawn origin, so a hopper-fed smoker array pays exactly like a hand-fed one and none of the checks other skills use apply. 1200 is roughly two continuously-running smokers. Cooks past the cap still cook; they pay nothing, and you are told once per hour when that starts. [Details](Cooking#the-hourly-cook-cap).

---

# Child skills

## Salvage (child)

Level = mean of **Repair + Fishing**. Salvage items back into their materials at a **gold block**, once Scrap Collector reaches rank 1 (Salvage level 1 with the shipped `skillranks.yml`); before that the gold block does nothing and the item stays in your hand. Salvaging pays no XP.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Scrap Collector | 8 | Recover materials from an item; a perfect salvage depends on skill and luck. |
| Arcane Salvage | 8 | A chance for each enchantment on a salvaged item to land in an enchanted book: at full level 2.5 % of the time at rank 1, up to 32.5 % at rank 8; failing that, one level lower 2 % of the time at rank 1, up to 17.5 % at rank 8. The rest are lost, and if every one is lost there is no book. Unlocks at Salvage 100. |

## Smelting (child)

Level = mean of **Mining + Repair**. Applies while smelting in a furnace.

> **Smelting pays no XP to anything.** Running a furnace does not train Mining or Repair, and it
> does not train Smelting either — Smelting's level is the average of its parents, so it rises when
> you mine and when you repair, and at no other time. Before this change a smelt credited both
> parents, which levelled two skills the player was not using. The sub-skills below are unaffected:
> they gate on the derived level and work exactly as before.

| Sub-skill | Ranks | Effect |
|---|---|---|
| Second Smelt | — | Double the resources gained from smelting. |
| Fuel Efficiency | 3 | Increases the burn time of furnace fuel. |
| Understanding the Art | 8 | Boosts the vanilla XP a furnace drops. |

**Second Smelt has no rank ladder** and deliberately no `skillranks.yml` entry — it is available from the first smelt, gated by a chance that scales with Smelting rather than by an unlock level. The same call Mob Mastery and Roll made.
