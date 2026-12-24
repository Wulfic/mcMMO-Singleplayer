# Super Abilities

Super abilities are the timed, on-demand bursts each skill builds toward. There are two ways to trigger one.

---

## The classic two-step gesture

Most abilities use mcMMO's traditional **ready → activate** gesture:

1. **Ready** — hold the skill's tool and **right-click** (on an activatable block, or in the air). You get the "you ready your tool" message and a short arming window.
2. **Activate** — **left-click** a block the ability affects while the tool is readied.

| Ability | Skill | Tool | Effect |
|---|---|---|---|
| **Super Breaker** | Mining | Pickaxe | Speed boost, **double** bonus-drop chance, and every bonus drop is a triple. |
| **Giga Drill Breaker** | Excavation | Shovel | 3× drop rate, 3× XP, speed boost. |
| **Tree Feller** | Woodcutting | Axe | Fells a whole tree at once. An axe too worn for the whole tree **splinters**: the fell stops, the durability is still spent, and you take random damage that never leaves you below 1 heart. |
| **Green Terra** | Herbalism | Hoe | Triple drops, boosts Green Thumb. |
| **Berserk** | Unarmed | Empty hand | +50 % damage, breaks weak materials. |
| **Serrated Strikes** | Swords | Sword | AoE damage with a chance to apply Rupture. |
| **Skull Splitter** | Axes | Axe | AoE damage. |
| **Shockwave** | Maces | Mace | Each hit also strikes the hostile mobs around your target. **New in this port.** |
| **Explosive Shot** | Archery | Bow | Every arrow you fire explodes where it lands, hurting hostile mobs only. **New in this port.** |
| **Super Shotgun** | Crossbows | Crossbow | Every crossbow shot also fires a fan of extra bolts. **New in this port.** |
| **Tempest** | Tridents | Trident | A thrown trident calls down lightning on the mob it hits, for extra damage, and comes back to you. **New in this port.** |
| **Skewer** | Spears | Spear | Every spear hit runs on past the last mob it struck and skewers up to 3 more hostile mobs in a line. **New in this port.** |

The four **combat** abilities (Serrated Strikes, Skull Splitter, Berserk, Shockwave) also arm on a right-click, then fire on your **next hit** rather than on a block.

**Explosive Shot** arms on a **sneaking draw**: hold sneak as you start to draw the bow. A bow's right-click is its draw, so a plain draw arms nothing. The shot it fires (within the arming window) turns the ability on.

**Super Shotgun** arms the same way: a **sneaking right-click** with the crossbow, whether it starts loading it or fires it loaded. A crossbow's right-click is its load or its shot, so a plain one arms nothing. Your next crossbow shot within the arming window (four seconds; a plain load takes 1.25) turns the ability on. Sneaking as you fire a loaded crossbow arms it and turns it on in one click.

**Tempest** arms the same way: a **sneaking right-click** with the trident, which also starts the throw's charge. A trident's right-click is its throw, so a plain one arms nothing. Your next throw within the arming window (four seconds; a throw needs half a second of charge) turns the ability on. Hitting a mob with the trident in your hand does not use the arming: only a throw does.

**Skewer** arms the same way: a **sneaking right-click** with the spear, which also starts its charge. A spear's right-click is its charge, so a plain one arms nothing. Your next spear hit within the arming window (four seconds), a jab or a charge, turns the ability on.

### Serrated Strikes and Skull Splitter: who else gets hit

While one is running, each hit on a creature also strikes others within **2.5 blocks** of it. The hit that turns the ability on counts too.

- **Damage to each:** the hit's own damage before mcMMO's bonuses, divided by `DamageModifier` in `advanced.yml`: **÷ 4** for Serrated Strikes, **÷ 2** for Skull Splitter (also scaled by how charged the swing was). Never less than 1. Serrated Strikes also rolls Rupture on each one.
- **How many**, by the weapon's material:

  | Wood | Gold | Stone | Copper | Iron | Diamond | Netherite |
  |---|---|---|---|---|---|---|
  | 1 | 1 | 2 | 2 | 3 | 4 | 5 |

- **Never** you, and never your own pets.
- Only the creature you struck pays XP; the others pay nothing.

### Shockwave: who else gets hit

Maces' super ability, **new in this port** (upstream mcMMO never designed one). It unlocks at **Maces 50** (RetroMode, the default; **5** in Standard), lasts as long as the other supers, and has a **240-second** cooldown. Ready the mace with a right-click (on a block or in the air), then hit a creature.

While it is running, each mace hit also strikes the **hostile mobs** within **3 blocks** of the creature you hit, and knocks them away from it. The hit that turns it on counts too.

- **Damage to each:** **half** the damage your hit dealt (after mcMMO's own bonuses such as Crush).
- **A falling smash attack** (the mace's own fall-damage blow) reaches **twice as far**: 6 blocks.
- **How many:** every hostile mob in range. There is no cap by weapon, unlike the table above.
- **Never** you, your own pets, passive animals, or villagers: only hostile mobs.
- **Each one struck pays Maces XP**, like a hit of its own. (Serrated Strikes and Skull Splitter pay only for the creature you struck.)
- Tune it in `advanced.yml` under `Skills.Maces.Shockwave`: `Radius`, `Smash_Radius_Multiplier`, `Damage_Fraction` (0 to 1) and `Knockback_Strength`. A value outside its range is refused, with a warning in the log, and the default is used.

### Explosive Shot: what the blast hits

Archery's super ability, **new in this port** (upstream mcMMO never designed one). It unlocks at **Archery 50** (RetroMode, the default; **5** in Standard), lasts as long as the other supers, and has a **240-second** cooldown. Sneak as you draw the bow, then shoot.

While it is running, **every arrow you fire from a bow** (plain, tipped or spectral) explodes where it lands: in a creature or in a block. The shot that turns it on counts too.

- **Strength:** a vanilla explosion of power **2** (TNT is 4, a creeper 3). It reaches about **4 blocks** and hurts most up close, through vanilla's own rules (cover and Blast Protection count).
- **Who it hurts and knocks back:** **hostile mobs only.** Never you, your own pets, other players, passive animals or villagers, and never a dropped item, an item frame or a painting.
- **The creature the arrow hits** takes the arrow first. If it is hostile, the blast then adds whatever it deals beyond the arrow (vanilla's hurt cooldown).
- **Each mob the blast hurts pays Archery XP**, like an arrow hit of its own: on the damage that lands, times the shot's draw and distance bonuses.
- **No fire, and no blocks broken** as shipped. The arrow is used up by its blast.
- Tune it in `advanced.yml` under `Skills.Archery.ExplosiveShot`: `Power` (above 0, at most 8; a value outside that is refused, with a warning in the log, and 2 is used) and `Breaks_Blocks` (`true` lets the blast break blocks as TNT would, under the TNT game rule).

### Super Shotgun: the fan

Crossbows' super ability, **new in this port** (upstream mcMMO named it and never built it). It unlocks at **Crossbows 50** (RetroMode, the default; **5** in Standard), lasts as long as the other supers, and has a **240-second** cooldown.

While it is running, **every crossbow shot** also fires **4 extra bolts** in a fan, **10°** apart, beside the crossbow's own. The shot that turns it on counts too.

- **The fan:** at ±10° and ±20° of your aim. With **Multishot** the extras go outside its own three bolts, to ±20° and ±30°: seven bolts, evenly spread.
- **What they are:** copies of what you loaded, so a tipped arrow's potion and a spectral arrow's glow come with them, and a loaded **firework rocket** fires four more rockets (each with vanilla's own blast, which can hurt anything near it, you and your pets included).
- **What they cost:** nothing. No ammo, **no durability**, and an extra arrow **cannot be picked up**, as Multishot's own copies cannot.
- **Each extra is an ordinary crossbow bolt** once it flies: Powered Shot, Trick Shot and Crossbows XP (times the shot's distance bonus) apply to each hit.
- Tune it in `advanced.yml` under `Skills.Crossbows.SuperShotgun`: `Extra_Bolts` (1 to 16) and `Spread_Degrees` (above 0, at most 45). A value outside its range is refused, with a warning in the log, and the default is used.

### Tempest: the strike

Tridents' super ability, **new in this port** (upstream mcMMO had an empty slot for it). It unlocks at **Tridents 50** (RetroMode, the default; **5** in Standard), lasts as long as the other supers, and has a **240-second** cooldown.

While it is running, **every trident you throw** comes back to you, and one that hits a mob strikes it with lightning. The throw that turns it on counts too.

- **The strike:** a lightning bolt at the mob's feet, and the hit deals **+5** damage (vanilla lightning's own), added after Impale. One strike per throw. Tridents XP is paid on the whole hit, bonus included.
- **The bolt is only for show.** No fire, no damage of its own, nothing nearby is hurt, no charged creeper or witch, no scraped copper or powered lightning rod, no storm needed. Only the mob the trident hit takes the bonus.
- **The return:** the trident flies back as if it had **Loyalty III** (a trident with its own Loyalty keeps the higher level), whether it hit or missed.
- **Riptide** tridents launch you instead of being thrown, so they never use Tempest.
- Tune it in `advanced.yml` under `Skills.Tridents.Tempest`: `Bonus_Damage` (above 0, at most 20). A value outside that is refused, with a warning in the log, and 5 is used.

### Skewer: the line

Spears' super ability, **new in this port** (upstream mcMMO had an empty slot for it). It unlocks at **Spears 50** (RetroMode, the default; **5** in Standard), lasts as long as the other supers, and has a **240-second** cooldown.

A spear's jab already hits every mob along your aim inside its reach (2 to 4.5 blocks): that is vanilla. While Skewer is running, **every spear hit, a jab or a charge,** runs on past the farthest mob it struck. The hit that turns it on counts too.

- **The line:** from the far side of the farthest mob your hit struck, **3 blocks** further along your aim. A mob is in it when the line passes through it (with the spear's own small margin, as vanilla's reach has).
- **How many:** up to **3** hostile mobs in that line, nearest first.
- **Damage to each:** the damage your hit dealt the farthest mob it struck, after mcMMO's own bonuses such as Spear Mastery; each mob's own armour then applies.
- **Never** you, your own pets, passive animals or villagers, and never a mob the hit already struck. One of those in the line is passed over and does not use up a place.
- **Each one skewered pays Spears XP**, like a hit of its own.
- **A charge** (holding right-click while you move; on a mount it hits hard) skewers behind whatever it runs into, once per game tick.
- Tune it in `advanced.yml` under `Skills.Spears.Skewer`: `Range` (above 0, at most 8) and `Max_Targets` (1 to 10). A value outside that is refused, with a warning in the log, and the default (3) is used.

> **Copper** weapons exist from Minecraft 1.21.9. Upstream mcMMO, and this mod's jars up to v1.5.2, gave copper no place on this ladder, so a copper sword's or axe's ability struck nobody else. From 2.0, copper counts as stone (vanilla gives the two the same damage bonus).

> **Your off hand does not stop you (a deliberate difference from upstream).**
> Upstream mcMMO refuses to ready a tool while you're holding *anything* in your off hand, unless
> you're sneaking or riding something. Because readying is step 1 of 2, that one rule switches off
> **every** super ability at once — and a torch in the off hand is simply how people mine, so the
> feature silently vanishes for the players most likely to want it. This port ships that rule
> **disabled**. Switch on Settings → **Abilities** → **Off-Hand Item Blocks Readying**
> (`abilities_activation_offhand_blocks_readying` in `settings.toml`; `Abilities.Activation.Offhand_Blocks_Readying`
> in `config.yml` on v1.5.2 and older) if you want upstream's behaviour; with it on, mcMMO tells you
> once every five minutes when your off hand eats a ready, so it can't be silent.
>
> Either way the off-hand slot is **never** a tool slot: a pickaxe there readies nothing. mcMMO only
> ever looks at your main hand.

### Super Breaker: which blocks

A readied pickaxe fires Super Breaker on any block a pickaxe is meant for: every block in vanilla's
`#minecraft:mineable/pickaxe` tag (on **2.1.1** and newer), every block with Mining XP in `experience.yml`, and
another mod's blocks from the same tag ([Mod Compatibility](Mod-Compatibility)). Striking a block that pays no
Mining XP (deepslate tiles, a copper bulb) still starts the ability; it just pays nothing itself.

### Super Breaker and bonus drops

Super Breaker does **two** things to your loot, and until recently only the second one existed:

- it **multiplies your Double Drops chance** by `Skills.Mining.SuperBreaker.BonusDropChanceMultiplier`
  (`advanced.yml`, ships at **2.0**), and
- every bonus drop that lands while it's running is a **triple** instead of a double
  (`Skills.Mining.SuperBreaker.AllowTripleDrops`).

Upstream Bukkit mcMMO only ever did the second, which made the ability feel like a pure speed boost — at Mining 267 the roll landed 26.7 % of the time whether or not you'd fired it. Set the multiplier to `1.0` for that original behaviour. `/mcstats mining` shows both the base chance and the boosted one.

### Blast Mining

The odd one out. **Right-click TNT with the detonator** — flint & steel by default (`Skills.Mining.Detonator_Name`).

Blast Mining shares Mining with Super Breaker, so it has its own cooldown (**60 s**, versus 240 s for everything else) and does not count as Mining's headline ability on the `/mcstats` screen.

### Call of the Wild

Taming's ability, and a different gesture again: **sneak + left-click a block** while holding the summon item.

> Sneak-left-clicking **air** is the one gesture in the mod that isn't wired, on any loader — Fabric has no left-click-air callback, and the gesture is kept the same everywhere. Aim at a block.

---

## Item-triggered abilities

The three Pass-2 abilities are **not gated on holding a tool**. They fire immediately on right-click while holding a configured item, which is **never consumed** — there's no readying step and no arming window.

| Ability | Skill | Trigger item | Config key |
|---|---|---|---|
| **Second Wind** | [Parkour / Swimming / Flying](Movement-Skills#second-wind--the-super-ability) | `FEATHER` | `Skills.Movement.Second_Wind_Item` |
| **Smoke Bomb** | [Stealth](Stealth#smoke-bomb--unlocks-at-1000) | `GUNPOWDER` | `Skills.Stealth.Smoke_Bomb_Item` |
| **Herdsman's Call** | [Husbandry](Husbandry#herdsmans-call--the-super-ability) | `GOAT_HORN` | `Skills.Husbandry.Herdsmans_Call_Item` |

> ⚠️ **All three items must differ from each other.** The actives listen on the same use-item event, so sharing an item fires one and prints another's refusal message — which looks like a broken ability rather than a config collision.

### Second Wind

**One ability, three bodies, dispatched on how you're moving** — so from the player's seat it is one button with one cooldown slot and one locale block, whichever medium you are in.

| While… | You get | Unlocks at (RetroMode) |
|---|---|---|
| sprinting | a forward **lunge** — 6 blocks, 6 damage, 1.5 knockback | **Parkour** 50 |
| in water | **Strength II, Regeneration II, Night Vision and Dolphin's Grace** for the ability's whole length | **Swimming** 50 |
| gliding | an instant **burst**: 1.2 blocks/tick along your look, plus a lift | **Flying** 50 |

> **Fixed (TODO.md §87.D3).** The water body's effects used to last as many *ticks* as the ability lasts *seconds*: 3 ticks of a 3-second ability at Swimming 50, which looked like nothing happened. They now last the whole ability. This table also said Second Wind unlocks at 250; it has been 50 since GitHub #17.4.

Each body is gated on its own skill and nothing else, so they arrive in whatever order you actually travel in. The strength and duration you get follow the medium's own skill. There is no shared ladder and no ordering: this used to be ranks 1/2/3 of one sub-skill read against the average of all three skills, which made the air body unreachable for a player who only flew. [Why it changed](Movement-Skills#why-every-perk-sits-on-the-skill-that-earns-it).

### Smoke Bomb

Vanilla **Invisibility** for the ability's length: **22 s** at the shipped settings (2 s plus 1 s per 50 Stealth levels, counted up to level 1000), never less than `SmokeBomb.DurationTicks` (100 ticks), no firework, no particle burst. The ability and the invisibility end together. Unlocks at Stealth 1000 — Stealth's capstone.

Remember that vanilla invisibility does **not** hide armour or held items.

### Herdsman's Call

Unlocks at Husbandry **100**. Three effects at once, for the duration:

| Effect | Detail |
|---|---|
| **The herd follows you** | Breedable animals within 16 blocks path toward you under vanilla's own navigation — not teleported, so fences and water still stop them. |
| **Harvest cooldowns are ignored** | The five-minute per-animal milk/brush gate is skipped, and the animal's clock is **not** stamped. |
| **Every harvest double-yields** | All four harvest verbs, without needing a Bountiful Harvest rank. |

mcMMO only *observes* the click, so **the horn still sounds** as vanilla intends.

---

## Cooldowns and durations

`config.yml` → `Abilities`:

```yaml
Abilities:
    Enabled: true
    Messages: true
    Activation:
        Only_Activate_When_Sneaking: false
    Cooldowns:
        Berserk: 240
        Blast_Mining: 60
        Giga_Drill_Breaker: 240
        Green_Terra: 240
        Herdsmans_Call: 240
        Second_Wind: 240
        Serrated_Strikes: 240
        Skull_Splitter: 240
        Smoke_Bomb: 240
        Super_Breaker: 240
        Tree_Feller: 240
    Max_Seconds:
        # 0 = no cap; duration scales with skill level
        Berserk: 0
        # ... one per ability
    Limits:
        Tree_Feller_Threshold: 1000
    Tools:
        # Extra durability used while an ability is active. 0 to disable.
        Durability_Loss: 1
```

| Knob | What it does |
|---|---|
| `Cooldowns.<Ability>` | Seconds before you can use it again. |
| `Max_Seconds.<Ability>` | Caps how long it can run. **0 = uncapped**, duration scales with skill level. |
| `Only_Activate_When_Sneaking` | Require sneaking to ready an ability. Handy if you keep firing Super Breaker while building. |
| `Offhand_Blocks_Readying` | Upstream's rule: an occupied off hand blocks readying (so it blocks **every** super ability). **Ships `false`** — see the note above. |
| `Tree_Feller_Threshold` | Cap on the blocks one Tree Feller walks, **logs and leaves together**; a bigger tree is felled only that far. |
| `Tools.Durability_Loss` | Extra durability consumed while an ability is active. |

**Unlock levels** live in `skillranks.yml`. With RetroMode on (the default) they're all ×10, so **rank 1 of most super abilities is skill level 50**, not 5.

---

## Turning them off

- **`/mcability`** — toggles readying and activation for you, right now. The build-mode switch.
- **`/mcrefresh`** — clears all your cooldowns and cancels any active ability. **Op level 2**: it removes the entire cost model of the super abilities, so it sits with `/addxp` rather than with `/mcability`.
- Settings → **Abilities** → **Super Abilities Enabled** (`abilities_enabled` in `settings.toml`) — off globally.
- Settings → **Skills** — switch a skill off and its super ability can no longer be readied or activated, along with the rest of the skill. There is **no per-sub-skill switch**, so this cannot remove one super ability while leaving its skill intact; to do that, push its unlock level out of reach in `skillranks.yml`. See [Configuration](Configuration#turn-a-whole-skill-off).

---

## Not implemented

**No** `SuperAbilityType` constant is a placeholder any more. Upstream mcMMO declared five weapon super abilities it never gave any behaviour (Maces, Archery, Crossbows, Tridents and Spears); this port designed and built all five: [Shockwave](#shockwave-who-else-gets-hit), [Explosive Shot](#explosive-shot-what-the-blast-hits), [Super Shotgun](#super-shotgun-the-fan), [Tempest](#tempest-the-strike) and [Skewer](#skewer-the-line).

Separately, **any skill not named in the tables above has no super ability at all**, by design rather than by omission — the processing skills (Repair, Alchemy, [Cooking](Cooking), Salvage, Smelting), Fishing, Taming, [Hunter](Hunter), [Unarmored](Unarmored), and the child skills. The three movement skills do have one — the shared [Second Wind](#second-wind) — and it is counted above. None of the rest is planned.

> **Correction (GitHub #7).** This page used to say Spears' super ability "is not coming" because it depended on a custom item and a `spear` damage type that Minecraft didn't have. That was wrong, and the same belief had been written into the combat code, where it kept the entire Spears skill from paying anything. All seven spears (`minecraft:wooden_spear` … `minecraft:netherite_spear`), the `minecraft:spears` item tag and the `minecraft:spear` damage type are vanilla **from Minecraft 1.21.11**. Spears is a working skill there — see [Skills](Skills#spears).
>
> ⚠️ Below Minecraft 1.21.11 spear items do not exist, so **the Spears skill is switched off entirely** rather than merely lacking a super ability. See [Installation → Supported versions](Installation#supported-versions).
>
> 🔑 The lesson that outlived the bug: the original claim was a fact about *one* Minecraft version, written down as the *reason* for absent code and then never re-checked. It is now decided by asking the item registry at startup, which cannot go stale.
