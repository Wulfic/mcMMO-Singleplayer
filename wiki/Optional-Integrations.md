# Optional Integrations

mcMMO works **fully on its own**. The mods below are optional extras: none is bundled or required, and mcMMO notices each one if it's there and carries on normally if it isn't.

> **Required, not optional:** [Forge Config API Port](https://modrinth.com/mod/forge-config-api-port) on Fabric, Quilt and Forge (NeoForge has it built in). It reads mcMMO's [`settings.toml`](Settings#or-edit-the-file), and on Fabric and Quilt it also draws the settings screen. See [Installation](Installation).

| Mod | Loaders | Without it | With it |
|---|---|---|---|
| **[Mod Menu](https://modrinth.com/mod/modmenu)** | Fabric, Quilt | No settings screen: edit `settings.toml` by hand. | A **Mods** button, and from there mcMMO's in-game [settings screen](Settings). |
| **[Advancement Plaques](https://modrinth.com/mod/advancement-plaques)** | any | Milestones show as normal advancement popups. | Milestones show as big animated **plaques**. |

NeoForge and Forge don't need Mod Menu: their own **Mods** screen has a **Config** button for mcMMO. The v1.5.2 and older jars also need **Cloth Config** for the screen: see [Older Versions](Older-Versions#the-settings-screen-on-v152-and-older).

---

## The in-game settings screen

How to open it on each loader, what it does, and every setting on it: **[Settings](Settings)**.

---

## Advancement Plaques — milestone plaques

mcMMO gives you a **hidden vanilla advancement** at each milestone, and Advancement Plaques shows it as a plaque all by itself. So:

- With the mod: you get plaques.
- Without it: you get the normal advancement popup.
- The advancements are given exactly the same way either way, and because they're hidden, they don't clutter your advancements screen.

### What triggers a plaque

| Milestone | When |
|---|---|
| **Round level** | A skill reaches a multiple of 100 (changeable, below). |
| **Rank unlock** | Any perk of a skill reaches a new rank. |
| **Skill maxed** | A skill reaches its level cap. |
| **Power level** | Your total of all skill levels reaches 500, 1 000, 2 000, 3 500, 5 000 or 10 000. |

### Changing or turning them off

Settings → **General**:

- **Milestone Plaque Advancements** (`general_milestone_advancements_enabled`): off = no milestone advancements at all.
- **Milestone Level Interval** (`general_milestone_advancements_level_interval`, default 100): how often the round-level plaque fires.

Rank unlocks, power levels and maxing a skill always fire their own plaques, whatever the interval; the interval only changes the round-level ones.

---

## Servers

Both mods are **client-side**: installing them on a server does nothing. The settings screen changes the settings of the game it runs in, which is what a singleplayer world uses. A dedicated server reads its own `config/mcmmo/settings.toml`, so change server settings there. Plaques work normally when you're connected to a server.
