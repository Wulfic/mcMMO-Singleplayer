# Commands

Type a command in chat. Press **Tab** while typing to see the choices (skill names, sub-skill names and so on).

The most useful one is **`/mcstats`**: your levels in every skill. **`/mining`**, **`/swords`** and so on show one skill in detail.

This mod has **far fewer commands than the original mcMMO**, because most of the originals were for multiplayer servers (parties, leaderboards, databases) and were removed along with those features. There's no `/mctop`, `/party`, `/skillreset` or `/mcconvert`. Settings are changed on the [settings screen](Settings), not by command.

---

## Player commands

| Command | What it does |
|---|---|
| `/mcmmo` | Mod + version banner. |
| `/mcstats` | Level, current XP and XP-to-next for **every** skill, plus your **power level**. The child skills (Salvage, Smelting) are listed too, with their level and the two parents it comes from; they have no XP of their own, and the power level does not count them. |
| `/mcstats <skill>` | The full per-skill screen — see below. |
| `/mcstats <skill> keep` | Toggle a running chat readout of that skill's XP gains, **totalled and printed once every 5 seconds** rather than one line per gain. Run it again to stop. Not remembered across a restart. |
| `/<skill>` | The same per-skill screen: `/mining` is `/mcstats mining`. One for every skill, Salvage and Smelting included. |
| `/<skill> keep` | The same as `/mcstats <skill> keep`. |
| `/mcstats <skill> <sub-skill>` | One sub-skill in detail: `/mcstats mining blast-mining`. See [below](#one-sub-skill-mining-blast-mining). |
| `/<skill> <sub-skill>` | The same page: `/mining blast-mining`. |
| `/mcability` | Toggle whether super abilities may be readied/activated **at all**. |
| `/mcmmo inspect` | What mcMMO pays for the item you hold, the block and the mob you look at, and **where each value comes from**. See [below](#mcmmo-inspect). |
| `/mcmmo inspect block\|item\|entity <id>` | The same for any id in the game, without having it in hand: `/mcmmo inspect block create:zinc_ore`. Works from the server console too. |

### `/mcstats <skill>`

This is the screen legacy mcMMO's per-skill commands showed, and it does more than they did. `/<skill>` shows the same one. It shows:

- your level and XP in that skill
- **how you earn XP** in it
- every sub-skill, its **rank**, and whether it's unlocked yet
- the **live computed value of every sub-skill effect at your current level** — chance to activate, damage bonus, duration, drop rate, and so on

That last point is the useful one: it's not the config's max value, it's what you actually have *right now*.

`<skill>` accepts any skill name, lowercased — `mining`, `woodcutting`, `tridents`, `parkour`, `stealth`, `unarmored`, … Tab-completion will offer them all.

### One sub-skill (`/mining blast-mining`)

Add a sub-skill after the skill, in either spelling, for a page about that one sub-skill:

- its **description**
- where you are: your **rank** (`Rank 2/8`), *Unlocked*, *Locked* with the level it unlocks at, or *Available at every level* for the few that have no ranks
- the **whole rank ladder**, each rank with the level it unlocks at and the ones you have reached marked
- **what unlocks next** and at what level, or that you are at the top rank
- its **current values**, the same numbers the skill's own screen shows
- **why it does nothing**, when that is the case: Limit Break while it is switched off (the page names the `settings.toml` key that turns it on), and Archery's Daze, which only works against other players

The sub-skill is written the way tab-completion offers it: lowercase, words joined by `-` (`blast-mining`, `tree-feller`, `roll`). Capitals and `_` work too. Each skill's Limit Break keeps the skill's name in front: `/archery archery-limit-break`.

If the skill is switched off, or your Minecraft version cannot run it, a sub-skill page gives the same answer as the skill's own screen. Upstream's `/mmoinfo <sub-skill>` is this page.

### `/mcability`

Switches super abilities off for you, and on again the next time you type it. Handy when you're **building** and don't want Super Breaker going off every time you right-click and then left-click stone, or Tree Feller eating a tree you're trying to trim.

It only stops super abilities from being readied and started; your passive perks keep working. It isn't saved, so super abilities are back on the next time you join the world. To switch super abilities off for good, use Settings → **Abilities** → **Super Abilities Enabled** (see [Settings](Settings#abilities)).

### `/mcmmo inspect`

Shows the values mcMMO uses for one block, item or mob, and which file or rule each came from. It is for checking another mod's content, or your own config edits.

- **Block:** Mining, Woodcutting, Excavation and Herbalism XP; Mining, Woodcutting and Herbalism bonus drops; and what mcMMO treats it as (ore, pickaxe block for Super Breaker, leaves for Tree Feller, a modded log or crop).
- **Item:** what it counts as (sword, axe, pickaxe, bow, armor and so on), its weapon tier, and its Repair and Salvage entries.
- **Mob:** its category (monster, animal or other) and its combat XP multiplier.

Each value names its source: a row in `experience.yml`, `config.yml`, `repair.vanilla.yml` or `salvage.vanilla.yml`; another mod's compat file and the data pack it is in; a default from the item's or block's tags, with the config key that sets it; an automatic Repair or Salvage entry; or a rule built into mcMMO. Tables with no value are listed together on one gray `none` line, with the reason.

Looking at something reaches 5 blocks. It is read-only and needs no permission.

---

## Admin commands

These need cheats: a singleplayer world created with **Allow Cheats: ON** (or opened to LAN with cheats on), or op level 2 on a server.

| Command | What it does |
|---|---|
| `/mcrefresh` | Clear all of your super-ability cooldowns and cancel any active ability. |
| `/addlevels <skill\|all> <amount>` | Grant skill levels directly. |
| `/addxp <skill\|all> <amount>` | Grant raw XP through the **real gain pipeline**. |

`all` targets every **non-child** skill — you cannot grant levels to Salvage or Smelting directly, because their level is computed from their parents. Grant to the parents instead.

**The difference between the two matters when you're testing.** `/addlevels` sets the number. `/addxp` pushes XP through the genuine gain path, so level-ups, milestone advancements and the XP bar all fire exactly as they would in play. If you're checking that a feature works, `/addxp` exercises more of the code.

> **RetroMode is on by default**, so every unlock level in `skillranks.yml` is ×10. Rank 1 of most super abilities is skill level **50**, not 5. Bear that in mind when granting levels to test something — see [XP and Levelling](XP-and-Levelling#retromode).

---

## Per-skill commands (`/mining`, `/swords`, …)

Upstream mcMMO has one command per skill (`/mining`, `/archery`, `/herbalism`, …), so they are here too: every skill has one, named after the skill, and each answers exactly what `/mcstats <skill>` does — the same screen, and the same reply for a skill that is switched off or that your Minecraft version cannot run. `/mining blast-mining` is `/mcstats mining blast-mining` the same way.

- **`/acrobatics`** (upstream's name) and **`/agility`** (this port's old name) are not skills here any more. Typing either tells you where the perks went — Parkour, Swimming and Flying — instead of "Unknown command". See [Troubleshooting](Troubleshooting#acrobatics-is-gone--agility-is-gone).
- **Another mod already has the name?** mcMMO never takes over a command that Minecraft or another mod registered first: it leaves that one alone, writes a warning to the log naming it, and `/mcstats <skill>` still works. ⚠️ If the other mod registers the same name **after** mcMMO, Minecraft merges the two and the other mod's handler wins; mcMMO cannot see that happen. Use `/mcstats <skill>` there.

## Not ported

`/party`, `/ptp`, `/mcchat`, `/mcscoreboard`, `/mmoedit`, `/mcgod`, `/inspect` (upstream's: another player's stats; `/mcmmo inspect` above is something else), `/mctop`, `/mcconvert`, `/skillreset` and the rest of the multiplayer/admin tree. They were cut along with the multiplayer layer and are **not coming back** — see [Differences from mcMMO](Differences-from-mcMMO).
