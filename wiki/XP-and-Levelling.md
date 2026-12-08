# XP and Levelling

## RetroMode

**RetroMode is on by default.**

| | Standard | RetroMode *(default)* |
|---|---|---|
| Level range | 1–100 | **1–1000** |
| Unlock levels in `skillranks.yml` | as written | **×10** |

Turn it off in `config.yml`:

```yaml
General:
    RetroMode:
        Enabled: true
```

Every config file ships **both ladders** — a `Standard:` and a `RetroMode:` block under each sub-skill — so switching modes doesn't require re-tuning anything.

> ⚠️ **This is the single most common source of "my ability won't unlock".** With RetroMode on, rank 1 of most super abilities is skill level **50**, not 5. If you granted yourself 10 levels to test something and nothing happened, that's why.

---

## The XP curve

`experience.yml` → `Experience_Formula`:

```yaml
Experience_Formula:
    Curve: LINEAR
    Linear_Values:
        base: 1020
        multiplier: 20
    Exponential_Values:
        multiplier: 0.1
        exponent: 1.80
        base: 2000
    Cumulative_Curve: false
    Multiplier:
        Global: 1.0
        PVP: 1.0
```

| Curve | Formula |
|---|---|
| `LINEAR` *(default)* | `base + (level × multiplier)` |
| `EXPONENTIAL` | `multiplier × level ^ exponent + base` |

An invalid value resets to `LINEAR`.

At the shipped linear defaults, levelling from *N* to *N+1* costs `1020 + 20N`, and reaching **level 1000 costs 11,010,000 XP** in total.

**`Multiplier.Global`** is the blunt instrument for pacing the whole mod — set it to `2.0` to level twice as fast, `0.5` for half.

**`Cumulative_Curve: true`** makes every curve use your **power level** instead of the individual skill level, so a high-power-level player needs much more XP for the next level *in every skill*. Off by default.

### XP that is deliberately worth nothing

```yaml
Eggs:
    Multiplier: 0        # mobs from spawn eggs
Mobspawners:
    Multiplier: 0        # mobs from spawners
Player_Tamed:
    Multiplier: 0        # creatures a player tamed
```

All three are **0 by default** — mobs that weren't naturally spawned, and animals a player tamed, pay no combat XP at all. Raise the first two if you want spawner farms to count. Hitting **your own** pet pays nothing whatever `Player_Tamed` says. (`Player_Tamed` is on 2.0 jars; **v1.5.2 and older** pay full combat XP for hitting a tamed animal.)

---

## Combat XP is per hit

**Combat XP is paid per hit, not per kill.** This is a deliberate change from upstream mcMMO and it shifts the whole combat XP rate — a tanky mob you hit fifteen times pays fifteen times.

Per-mob multipliers live in `experience.yml` → `Experience_Values.Combat.Multiplier`, e.g. Creeper 4.0, Skeleton 3.0, Spider 2.0, Zombie 2.0, animals 1.0.

**A row is keyed by the mob's registry id, capitalised word by word** — `zombified_piglin` is `Zombified_Piglin`. The spelling has to match exactly, case included, and a key that matches nothing is not reported to you: it simply never applies. Watch the fallback if you remove or misspell a row, because it is **not** the same for every creature:

| the mob is | an unlisted one gets |
|---|---|
| a monster | **nothing — 0 XP per hit** |
| an animal | the `Animals` multiplier |
| anything else | 1.0 |

So a missing or misspelled row on a **monster** silently turns that mob's combat XP off entirely. Setting a row to `0.0` is a legitimate way to say "this shouldn't be farmable" — snow golems, armour stands and mannequins ship that way — but you only get the zero you asked for if the key is spelled the way the game spells it.

### Hunter is the one exception

**[Hunter](Hunter) pays per kill**, priced by the victim's danger tier — 100 / 300 / 800 / 1,500 for T1–T4.

It can't work the other way: Hunter's subject is *which creature died*, which no single hit can answer, and per-hit would make a 500-health warden worth twenty-five zombies for reasons that have nothing to do with the tier being paid for. The tier already prices the danger. [How a tier is decided](Hunter#how-a-creatures-tier-is-decided).

---

## Movement and sneak XP are speed-normalised

Parkour, Swimming, Flying and Stealth are paid **per second of travel**, not per block, with each tick's distance clamped at a reference speed. Travelling faster than the reference pays nothing extra.

This is the most unusual XP model in the mod, and it exists so speed buffs aren't XP multipliers and so the movement skills can't accelerate their own levelling. Full explanation on **[Movement Skills](Movement-Skills#how-movement-xp-works)**.

---

## Anti-exploit gates

`experience.yml` → `ExploitFix`. These are all **on by default** and each closes a specific farm:

| Gate | What it stops |
|---|---|
| **Placed-block tracking** | Placing a block and re-breaking it for XP. Tracked **across restarts** — `placed_blocks.dat` in your world folder. |
| `Fishing` | Repeatedly fishing the same small patch of water. |
| `TreeFellerReducedXP` | Tree Feller paying full XP for a whole tree. |
| `LavaStoneAndCobbleFarming` | Cobble/stone generator farms. |
| `PistonCheating` | Moving tracked blocks with pistons to launder them. |
| `SnowGolemExcavation` | Snow golem snow farms. |
| `EndermanEndermiteFarms` | Endermite-based enderman farms. |
| `LimitTallPlantFarming` | Bone-mealed unnaturally tall plants. |
| `Movement` | Self-inflicted damage feeding fall and dodge XP. |
| `Stealth.Require_Movement_Input` | Earning sneak XP while being *carried*. [Details](Stealth#the-anti-afk-gate). |
| `Unarmored.Require_Living_Attacker` | Cactus/fire/drowning damage farms. [Details](Unarmored#the-two-exploit-gates). |
| `Unarmored.Max_Awards_Per_Attacker` | One zombie hitting you through a slab forever. |
| `Husbandry.Harvest_Cooldown_Seconds` | Milking the same cow, or brushing the same armadillo, on a loop. [Details](Husbandry#the-anti-exploit-gates). |
| `Cooking.Max_Cooks_Per_Hour` | An unattended hopper-fed smoker array. **Cooking's only gate** — default 1,200 *items* per hour. [Details](Cooking#the-hourly-cook-cap). |

Two more gates are structural rather than config keys:

- **[Hunter's spawn-origin gate](Hunter#the-spawn-origin-gate)** — spawner, bred, spawn-egg, `/summon` and structure-spawned creatures pay Hunter nothing, and never advance Mob Mastery or Trophy Hunter. The marker is persisted, so it survives a world reload and survives a mob converting into another mob.
- **[Husbandry requires a real player](Husbandry#what-deliberately-pays-nothing)** mid-interaction with the animal for every harvest verb, which is what keeps an AFK dispenser-and-hopper wool farm worth zero. There is no toggle for it on purpose.

There is also a **diminishing-returns** system, and **Herbalism: Prevent AFK Leveling** (Settings → General, shipped on), which stops crops harvested **from horseback** paying XP.

> **Two entries in the `Diminished_Returns.Threshold` table aren't decorative.** Most skills sit far out of the throttle's reach, but a T4 boss at ~1,500 XP means fourteen [Hunter](Hunter) kills in ten minutes trips the 20,000 threshold — unreachable by hand, trivial for a farm. [Cooking](Cooking) reaches it the same way, off a smoker array. Both are at the same 20,000 as their neighbours; don't tidy them on the assumption they're inert.

---

## XP bars

A fading, per-skill XP boss bar appears at the top of the screen as you train, where Minecraft draws
boss bars.

> **You can hide any skill's bar from the config screen** (on 2.0 jars, `<skill>_xp_bar` in
> `settings.toml` → `[skills]`). Mod Menu → mcMMO → **Skills** lists every
> skill with its master switch and, under it, an **XP Bar** show/hide. Hiding a bar does not stop the
> skill earning XP. Child skills (Salvage, Smelting) have no row because they never show a bar at
> all — their level is the average of their parents'.

`experience.yml` → `Experience_Bars`:

```yaml
Experience_Bars:
    Enable: true
    Hide_Delay_Seconds: 10
    Max_Visible: 3
    Update:
        Passive: true     # smelting, brewing, etc.
```

| Knob | Effect |
|---|---|
| `Enable` | Turn all XP bars off. |
| `Hide_Delay_Seconds` | How long a bar stays after you stop gaining XP in that skill. |
| `Max_Visible` | **How many bars may show at once. Default 3, 0 = unlimited.** |

Boss bars stack downward from the top of the screen, so an unbounded number eventually covers it — sprinting through a forest while mining can easily have five skills live at once. When a new bar appears and `Max_Visible` are already showing, the **least recently trained** one is hidden to make room.

Per-skill colour and style are configurable too:

```yaml
    Parkour:
        Enable: true
        Color: PINK
        BarStyle: SEGMENTED_6
```

> **Child skills show no bar.** Salvage and Smelting earn no XP of their own — their level is the average of their parents' — so a bar for them would be a bar that never moves on its own. Train Repair and you see Repair's bar.

> **Neither child skill's own act pays any XP.** Salvaging recovers materials and pays nothing, to Salvage or to Repair and Fishing. **A smelt pays nothing either** — neither Mining nor Repair — so the numbers in the `Smelting:` table in `experience.yml` pay nothing. The table is still read for one thing: an input listed there at 1 or more is an ore, and its furnace owner gets [Fuel Efficiency](Skills#smelting-child) while it smelts; set a row to 0 and that ore burns fuel at vanilla speed. Each child's level still tracks the mean of its parents; it simply has no way to push them. Train the parents.

> ⚠️ **Changing a default in a new release won't reach your existing config.** `Enable`, `Max_Visible` and friends are only written when *absent*. Delete the key to pick up a new default.

---

## Milestone advancements

Hidden vanilla advancements are granted at each milestone. With **[Advancement Plaques](Optional-Integrations#advancement-plaques--milestone-plaques)** installed they render as large animated plaques; without it you get an ordinary advancement toast. Either way the advancement is granted identically — **zero dependency in either direction**.

| Milestone | Trigger |
|---|---|
| **Round level** | A skill crosses a multiple of `Level_Interval` (default 100). |
| **Rank unlock** | Any sub-skill reaches a new rank. |
| **Skill maxed** | A skill hits its level cap. |
| **Power tier** | Total power level crosses 500 / 1 000 / 2 000 / 3 500 / 5 000 / 10 000. |

```yaml
General:
    Milestone_Advancements:
        Enabled: true
        Level_Interval: 100
```

Because the advancements are hidden, they never clutter the vanilla advancement tree.

---

## Level caps

Every skill has a `Level_Cap` in `config.yml`, **0 meaning no limit**:

```yaml
Skills:
    Mining:
        Level_Cap: 0
```

Capping a **child** skill (Salvage, Smelting) caps what its sub-skills can reach, since they gate on the derived level.
