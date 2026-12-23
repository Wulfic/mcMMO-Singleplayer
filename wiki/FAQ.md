# FAQ

Quick answers to the questions people ask most. Each one links to the page with the full story.

**Jump to:** [Settings](#settings) · [Updating to 2.0](#updating-to-20) · [Skills and abilities](#skills-and-abilities) · [Other mods](#other-mods) · [Installing and multiplayer](#installing-and-multiplayer)

---

## Settings

### I changed a setting in a `.yml` file and nothing happened

In **2.0**, everything on the in-game settings screen moved into one new file, **`config/mcmmo/settings.toml`**, and mcMMO now reads those settings **only** from there. The old copy in `config.yml`, `experience.yml`, `advanced.yml` or `coreskills.yml` is ignored.

So: change it on the [settings screen](Settings#open-the-settings-screen), or in `settings.toml`. [Settings](Settings#every-setting) lists every one of these settings with its name in the file. Anything **not** listed there is still changed in the `.yml` files.

Two more things to check:

- **Did you reload the world?** Changes apply the next time you load a world, not while you're playing.
- **Did the game have the file open?** Close the game before you edit a file by hand, or your edit can be overwritten.

### How do I turn off "move to another spot to fish again"?

That's the fishing anti-exploit check. From the 10th catch in the same spot, mcMMO takes each catch away (no fish, no XP) until you fish at least 3 blocks away. To turn it off:

- **In game:** open the [settings screen](Settings#open-the-settings-screen) → **Anti-Cheat** → switch off **Fishing Anti-Exploit**. Then leave the world and load it again.
- **Or in the file:** close the game, open `config/mcmmo/settings.toml`, and under `[anti_cheat]` set:

  ```toml
  exploit_fix_fishing = false
  ```

To keep the check but loosen it, change **Fishing: Over-Fish Limit** (`fishing_exploit_fix_options_over_fish_limit`, up to 1000 catches) or **Fishing: Move Range** (`fishing_exploit_fix_options_move_range`, 0 – 64 blocks) instead.

> Editing `ExploitFix.Fishing` or `Fishing_ExploitFix_Options` in `experience.yml` does nothing in 2.0: see [the question above](#i-changed-a-setting-in-a-yml-file-and-nothing-happened).

### How do I open the settings menu?

- **Fabric / Quilt:** install [Mod Menu](https://modrinth.com/mod/modmenu), then **Mods** → **mcMMO** → the configure button.
- **NeoForge / Forge:** **Mods** (on the title screen) → **mcMMO** → **Config**. Nothing extra to install.

Details, and every setting explained: [Settings](Settings).

### Can I turn off a skill, its XP bar, or the messages?

Yes, all on the settings screen:

- **A whole skill:** **Skills** → that skill. Your level is kept and comes back when you switch it on again.
- **One XP bar:** **Skills** → that skill's **XP Bar**. The skill still earns XP.
- **The "you ready your pickaxe" messages:** **Abilities** → **Ability Messages**.
- **Milestone popups, fireworks, sounds:** **General** and **Effects**.

More: [Settings → Turning things off in game](Settings#turning-things-off-in-game-without-the-settings-screen).

### How do I level faster (or slower)?

Settings → **Experience** → **Global XP Multiplier**: `2` is double speed, `0.5` is half. For one skill only, use **XP Multipliers** instead.

To go back to the classic 1 – 100 level scale instead of 1 – 1000, switch off **General** → **Retro Mode**. Best done before you start a world.

### How do I reset all settings?

Close the game and delete `config/mcmmo/settings.toml` (and any `.yml` files you want reset too). mcMMO writes fresh ones with the defaults the next time it starts. Your skill levels are **not** stored there, so they're safe.

---

## Updating to 2.0

### My skill levels reset after I updated to 2.0

**Your levels aren't lost.** mcMMO 2.0 starts fresh: it doesn't read anything the older versions saved. When you first open a world in 2.0, it moves that world's old mcMMO data into a backup folder instead of deleting it:

```
saves/<your world>/mcmmo-1.x-backup/players/<your player ID>.yml
```

Open that file in a text editor and the `skills:` section lists your old levels.

**To get them back** (2.0 can read a file saved by mcMMO 1.5.2, the last 1.x version):

1. Close the game.
2. Copy that `.yml` file from `mcmmo-1.x-backup/players/` into `saves/<your world>/mcmmo/players/`, replacing the file with the same name there.
3. Start the game and load the world. `/mcstats` should show your old levels.

Only do this before you've earned much in 2.0: it replaces your 2.0 progress in that world with the old file. Ability cooldowns aren't carried over, which doesn't matter.

**Or, without copying files:** in a world with cheats on, `/addlevels <skill> <amount>` adds levels to a skill. Use the numbers from the backup file.

Your old **settings** were moved too, to `config/mcmmo-1.x-backup/`. 2.0 doesn't read them; copy any values you want by hand, into [the right place](#i-changed-a-setting-in-a-yml-file-and-nothing-happened).

Full details, and how to go back to the old version: [Installation → From mcMMO 1.x to 2.0](Installation#from-mcmmo-1x-to-20--a-clean-break).

### Where did Acrobatics (or Agility) go?

It was split into three skills, one for each way you move: **Parkour**, **Swimming** and **Flying**. See [Movement Skills](Movement-Skills) and [Troubleshooting](Troubleshooting#acrobatics-is-gone--agility-is-gone).

---

## Skills and abilities

### How do I use a super ability?

Hold the skill's tool and **right-click** to ready it ("You ready your pickaxe"), then **left-click** a block (or hit a mob, for the combat ones) to start it. Bows, crossbows, tridents and spears are readied with a **sneaking** right-click instead. Full list: [Super Abilities](Super-Abilities).

### My super ability won't unlock

**Retro Mode** is on by default, which uses the classic 1 – 1000 level scale. Most super abilities unlock at **level 50**, not 5. `/mcstats <skill>` shows what you have and when the next thing unlocks.

### My super ability keeps going off while I'm building

Type **`/mcability`** to turn super abilities off, and again to turn them back on. Or switch on **Abilities** → **Only Activate When Sneaking** in the settings.

### Does Tree Feller work on giant mushrooms?

**Yes.** The mushroom stem and both kinds of cap count as Woodcutting blocks, so Tree Feller cuts a giant mushroom like a tree.

For **another mod's** mushrooms or trees, see [the next question](#does-it-work-with-other-mods-trees-ores-and-weapons).

### Are my skills shared between worlds?

No. Each world has its own skill levels, saved inside the world folder (`saves/<world>/mcmmo/`). Copying or backing up a world copies its skills too. A new world starts at zero.

---

## Other mods

### Does it work with other mods' trees, ores and weapons?

Mostly by itself. When a world starts, mcMMO checks the tags other mods give their items: a modded log pays Woodcutting XP and works with Tree Feller, a modded ore pays Mining XP, a modded sword counts for Swords, and so on. To check what mcMMO thinks of something, look at it (or hold it) and type **`/mcmmo inspect`**.

**Something modded isn't recognised?** Add it yourself in `config/mcmmo/experience.yml`, using its full id **in quotes**. For example, to make another mod's giant mushroom work with Tree Feller, add the stem **and** the cap blocks under `Experience_Values` → `Woodcutting`:

```yaml
Experience_Values:
    Woodcutting:
        "othermod:giant_shroom_stem": 80
        "othermod:giant_shroom_cap": 70
```

(Replace the ids with the real ones: `/mcmmo inspect` shows the id of the block you're looking at.) Leave and rejoin the world, then check with `/mcmmo inspect`.

If you make data packs or mods, you can ship the same values in a data pack file instead: see [Mod Compatibility](Mod-Compatibility). More on modded content: [Configuration → Other mods](Configuration#other-mods-items-blocks-and-mobs).

---

## Installing and multiplayer

### Which file do I download?

The one whose name contains **your Minecraft version**. One file works on Fabric, NeoForge and Forge, and on Quilt up to Minecraft 26.3 (Quilt can't run 26.4 yet: [why](Installation#quilt-on-minecraft-264)). See [Installation](Installation).

### Does it work in multiplayer?

It's made and tested for **singleplayer**. It runs on a server or a LAN world and everyone gets their own skills, but the multiplayer features of the original mcMMO (parties, party chat, leaderboards) were removed, and multiplayer isn't tested. See [Installation → Singleplayer, LAN and servers](Installation#singleplayer-lan-and-servers).

### I found a bug

Please [file an issue on this mod's GitHub](https://github.com/Wulfic/mcMMO-Singleplayer/issues), not on the original mcMMO's. [Troubleshooting](Troubleshooting#filing-a-good-issue) says what to include.
