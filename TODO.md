# Multi-Version Support — Development TODO

**Scope (§85, owner 2026-10-27):** **one development branch, `mc/26.x`**, a Stonecutter build with nodes `26.1.2`
(ships `26.1` – `26.1.2`), `26.2` and `26.3`, on **Fabric, Quilt, NeoForge and Forge**. Every other branch is
**frozen**: kept, its release still downloadable, no fixes or back-ports unless the owner names one (R-ad, R-al).
The frozen `1.21.x` branches stay Fabric only. **Planned (session 157):** a band per Minecraft line with a jar per loader
(R-at, §105), then back-ports to `1.21.1`, `1.20.1`, `1.19.2`, `1.16.5` and `1.7.10` (R-av, §106).

**Strategy:** the CTCL layout (R-ae). `master` is **docs only**, no code and no tooling (85.K, §99; owner s147). A new
Minecraft version joins `mc/26.x` as a Stonecutter node once its full suite passes and it boots. A new band branch
only for a major code change. Jars: **one per Minecraft line, each carrying every loader** (R-af revised, 85.I).
AGENTS.md *Multi-version discipline* is the binding text; this file tracks the work.

> **Archives — THIRTEEN files.** They hold the evidence this file summarises. **Do not re-derive a number that lives in
> an archive, and do not re-open a call recorded there.** Nothing in them is edited after the move: a stale claim
> there is corrected here.
> - Phases 0–7: [TODO-multiversion-phases-0-7.md](plans/completed/TODO-multiversion-phases-0-7.md)
> - through Phase 21: [TODO-multiversion-through-phase-21.md](plans/completed/TODO-multiversion-through-phase-21.md)
> - §8.3, §22 – §33: [TODO-multiversion-through-section-33.md](plans/completed/TODO-multiversion-through-section-33.md)
> - §37 – §47: [TODO-multiversion-through-section-47.md](plans/completed/TODO-multiversion-through-section-47.md)
> - §48 – §61: [TODO-multiversion-through-section-61.md](plans/completed/TODO-multiversion-through-section-61.md)
> - §62 – §64: [TODO-multiversion-through-section-64.md](plans/completed/TODO-multiversion-through-section-64.md)
> - §65 – §81: [TODO-multiversion-through-section-81.md](plans/completed/TODO-multiversion-through-section-81.md)
> - **§9, §82 – §84, §85's milestones 85.A – M27, and the pre-§86 header, gate list, risk register and carried
>   debt:** [TODO-multiversion-through-section-85-M27.md](plans/completed/TODO-multiversion-through-section-85-M27.md)
>   (moved by §86)
> - **85.I (M28 – M29), §86, and §87's stops 87.A – 87.D3 and 87.E1 – 87.E7a-2:**
>   [TODO-multiversion-through-section-87-E7a-2.md](plans/completed/TODO-multiversion-through-section-87-E7a-2.md)
>   (moved by §89)
> - **§85's 2026-10-27 rulings and plan block, the rest of §87 (87.E0 – 87.F, the scenario table), §88's request
>   table and finished stops (88.A, 88.B, 88.D, 88.E, 88.C's C.1 – C.5), §89 and §90:**
>   [TODO-multiversion-through-section-90.md](plans/completed/TODO-multiversion-through-section-90.md) (moved by §91)
> - **The rest of §88 (88.C's design C-D1 – C-D8, C.6, C.7), §91, §92, §93 (multi-language, L1 – L8b), §94, and the
>   closed open rows:** [TODO-multiversion-through-section-94.md](plans/completed/TODO-multiversion-through-section-94.md)
>   (moved by §95)
> - **§85 (plan block 85.J – 85.M, NOT-doing list), §95 – §99, and the three open rows they closed:**
>   [TODO-multiversion-through-section-99.md](plans/completed/TODO-multiversion-through-section-99.md) (moved by §100)
> - **The closed-sections block (every section's one-line outcome, the `§n` map), §100, rulings 39 / 41 /
>   R-d, risk R2:** [TODO-multiversion-through-section-101.md](plans/completed/TODO-multiversion-through-section-101.md) (moved by §101)

---

## 🔴 WHERE THIS STANDS RIGHT NOW — read before touching anything

🔑 **This block carries COMMANDS, not values.** Its earlier editions went stale five times, each time because the
commit that changed a status never updated the sentence stating it (§82). The newest dated status is the top
*RESULT* line in the newest open section (*Status* names it), and `.agent/memory/state.md` in this
working copy.

| question | run this — never quote the previous answer |
|---|---|
| where development happens | `mc/26.x`. All code lands there (AGENTS.md). Pushes held unless the owner says so. Every push runs `ci.yml` (§97): a `-SNAPSHOT` builds, a bare `mod_version` **releases** |
| which node is active | `grep -n 'stonecutter.active' stonecutter.gradle`. The tree is committed with that node active; `./gradlew "Reset active project"` before every commit |
| what each node pins | `grep -nE '^(loader_version\|loader_floor\|fabric_version\|quilt_loader_version\|neoforge_version\|neoforge_range\|forge_version\|forge_range\|supported_minecraft_versions)' gradle.properties`, per node key |
| branches vs `origin` | `git rev-list --left-right --count origin/<b>...<b>` |
| what actually **shipped** | `gh release list`. ⚠️ A tag is not a release; `git ls-remote --tags origin` is the tag instrument, never `git tag --list` |
| suite | one Gradle invocation per branch × node (`./gradlew :<branch>:<node>:build --no-parallel`). Read the JUnit totals; compare a node only against **its own** last figure |
| gates | *The ship gate* below. Gates 3, 14 and 15 take `--loader` and run per loader × Minecraft version |

⚠️ **A clean compile and a green gate are STRUCTURAL.** §32 found a mixin bound to the wrong live method under every
green gate, and 85.G found two whole MixinExtras crashes that compiled perfectly. Application is not coverage, and
"boots clean" proves nothing about a target class that never loaded.

---

## What ships today

`mc/26.x`'s band release (one jar per Minecraft line, every loader in each), and the frozen `1.21.x` bands' last
releases, Fabric only:

| branch | Minecraft | release |
|---|---|---|
| `mc/26.x` | `26.1` – `26.4.1` | `v2.1.0+26.1-26.4.1` (Latest; 2.0.0's release and tag were deleted by CI's cleanup after a verified backup, `C:/Users/tyler/Repos/mcMMO-release-backup-v2.0.0`, tag target `50181f862`) |
| `mc/1.21.11` | `1.21.11` | `mc1.21.11-v1.5.2` |
| `mc/1.21.1`, `mc/1.21.3`, `mc/1.21.4`, `mc/1.21.5`, `mc/1.21.8`, `mc/1.21.10` | `1.21` – `1.21.10` | `mc<VER>-v1.4.0` |

Band tag shape `v<mod_version>+<first>-<last>`; frozen tag shape `mc<VER>-v<mod_version>`. ⚠️ The table states the
**shape** of what shipped. `gh release list` is the answer; re-measure before repeating a version. The three `26.x`
`v1.5.2` releases were deleted by 85.L (session 150), backed up first; their tags stay (`master`'s 26.3 code is at
`mc26.3-v1.5.2`).

---

## RULINGS

The full rulings table, and the R-m′ lesson, are in the section-85-M27 archive. **Binding today:**
- **R-ad / R-ae / R-al** (§85): `1.21.x` frozen and Fabric only; the CTCL layout; propagation guards retired, every
  branch but `mc/26.x` frozen. These **supersede R-a** (branch per band), **R-f** (`master` = newest band) and *"fixes
  land on `master` first"*.
- **R-af revised / R-aj / R-ag / R-am** (§85): one jar per Minecraft line with every loader; Stonecutter; Quilt rides
  the Fabric jar; the menu settings live in a `ModConfigSpec` (Forge Config API Port) on all four loaders.
- **R-n** `.agent/` is not committed · **R-x** no `1.20` line · **R-c / P2-a…e** the platform seal
  · **P16-1** a `--check` is read-only.
- **Push hold (owner, session 26):** no push unless the owner says so, or a live test needs it.
- 🔴 **Ruling 40 (owner, session 103): 2.0 is a CLEAN BREAK** (asked with "data carries over" recommended; owner chose
  the clean break). 2.0 does not read 1.5.2 player profiles or configs. The 1.x migration code (MovedPath, Retunes,
  the YAML → `settings.toml` seed, legacy profile keys) is deleted, and players start fresh. How the 1.x files are
  handled (set aside, never deleted) is §90.A.
- 🔴 **R-an (owner, session 154, 2026-12-22): the 26.4 node ships WITHOUT Quilt.** Asked with "port now, hold the
  release until Quilt catches up" recommended; owner chose to ship without it. An exception to AGENTS.md *Every node
  ships all four* for the `26.4.1` node **only**: every 26.4 Fabric API and FCAP needs `fabricloader >=0.20.0`, and
  every Quilt Loader (0.30.2 and `0.31.0-beta.9`, 2026-12-19) provides 0.19.5. Quilt stays a proven loader on every
  other node. The exception is a **guarded per-node fact**, never an absence: a test fails the day a Quilt Loader can
  run the node, so Quilt comes back rather than staying dropped by inertia (§103 M2).
- **R-ao (owner, session 154):** the 26.4.1 node pins NeoForge's newest **betas** (no release on 26.4 / 26.4.1) and
  Forge's newest **`-latest`** (no `-recommended`), dated, with an *Open rows* entry each, as rulings 2 / 3 did for 26.1.
  **R-ap:** the release that adds 26.4 is **2.1.0** (tag `v2.1.0+26.1-26.4.1`: the band label ends at the top node's last version).
- 🔴 **R-aq (owner, session 155, 2026-12-23): 2.1.1's launch proof runs on the 26.4 node ONLY.** Asked twice: first
  "hold for later" recommended (owner: *"full releases but only test on 26.4"*), then with "26.4 full + boot and
  world-join on 26.1 – 26.3" recommended against the AGENTS.md rule; owner chose **"26.4 only, as I said"**, a
  **one-off for 2.1.1**, not a standing rule. Gates 3 / 14 / 15 (+ controls, newest builds) run on the `26.4.1` node's
  cells (Fabric, NeoForge, Forge × 26.4, 26.4.1). The `26.1.2` / `26.2` / `26.3` jars ship on CI gate 1 (unit suites)
  and gate 16 (offline jar linkage) only: **no game is launched for them.** Risk, stated: #20 was one data-file line
  on one version, and 2.1.1's changes (a lang string, `experience.yml` rows) are that kind of change on every node.
  Every later release returns to the full rule.
  ⚠️ **Lapsed the same session by R-ar:** 2.1.1 now carries a code change on every node, so its proof is the full rule.
- 🔴 **R-ar (owner, session 155, 2026-12-23): Super Breaker reads vanilla's `#minecraft:mineable/pickaxe`, folded into
  2.1.1.** Asked with "release 2.1.1 now, fix in 2.1.2" recommended; owner chose **"Fold into 2.1.1"**, the option
  that said the release then needs the **full** launch proof on 26.1 – 26.4.1 and R-aq no longer applies. Scope (my
  call, owner: *"you make the major technical decisions"*): the tag widens which blocks count as **pickaxe blocks**
  (Super Breaker activation, and the Mining branch a pickaxe break belongs to). **XP and bonus drops do not move**:
  they stay keyed to `experience.yml` rows and `config.yml` `Bonus_Drops.Mining` (C-D3's reason, a data pack must not
  pay XP behind the player's back, still holds for those).
- 🔴 **R-as (owner, session 156, 2026-12-24): 2.1.1 is pushed once every cell's latest gate run exits 0, without
  stopping first.** Asked with "push when all green" recommended (the other option: stop with the proof done). A red cell
  that cannot be cleared stops the push. Applies to 2.1.1 only.
- 🔴 **R-at (owner, session 157, 2026-12-24): a band per Minecraft line, a jar per loader.** *"lets build a band for each
  version ... jar files compiled separately moving forward, so a jar for forge, neoforge, fabric, and quilt for each mc
  version."* Asked how fine: **one per Minecraft line** (recommended): `26.1.x`, `26.2`, `26.3`, `26.4.x`, then each
  back-port. **Starts with the first release after 2.1.1**, which ships in the old merged form (asked; owner chose
  *"Finish 2.1.1 as it is"* over the recommended split-first). Supersedes R-af revised (one jar with every loader) and
  R-ag's *"no separate Quilt jar"*. The design is §105.
- 🔴 **R-au (owner, session 157): how much of the game each band's release launches.** Asked with the option chosen
  recommended, its risk stated in the question.
  - **A new Minecraft version:** the full rule (the whole registry on every loader × version), **on its own band only**.
  - **A bug fix:** every band whose jars change. On **every loader × version** of it: gate 3, gate 14, and gate 15 with
    `--only` the skills the fix touches. The **whole** registry on **one loader** per band. Accepted risk: a break in an
    unrelated skill on one of the other loaders can slip through.
  - Not covered by the ruling, so the full rule stays: a feature release, a toolchain or library bump, and 2.1.1.
- **R-av (owner, session 157): back-ports to 1.21.1, 1.20.1, 1.19.2, 1.16.5 and 1.7.10**, *"since these are the most popular
  versions"*. Named by the owner, so R-ad's freeze and R-x (no `1.20` line) give way **for these five versions only**.
  This session writes the plan (§106); no back-port code yet.
- **R-aw (owner, session 157): the release process does not change.** *"the download tracking happens on curseforge for
  me, so change nothing about the releases."* One GitHub release per version, marked Latest, and CI's cleanup keeps deleting
  the one before it.

---

## Status: **2.1.0 shipped** (`v2.1.0+26.1-26.4.1`, Minecraft 26.1 – 26.4.1; §103, session 154); maintenance

**Open: §104 (session 155), 2.1.1**: the Over-Fish tooltip, XP for the 26.4 blocks, Super Breaker on every vanilla
pickaxe block (R-ar), a release under the full launch rule (R-aq lapsed). **Next, planned:** §105, then §106. §103 is closed; the open rows track Quilt on 26.4 and the 26.4 beta / `-latest` pins.

### Before §103: maintenance (§100 and §101, session 152; §100 is in the section-101 archive)

Ruling 39's road is done: §88, §90, §92 – §99 closed, §85 closed by §100, `v2.0.0+26.1-26.3` is the Latest release.
**No work is open** until one of these happens, each its own Tier:
- **Minecraft 26.4 is a full release** (`version_manifest_v2.json` type `release`; 2026-12-02: `26.4-pre-3`): a new
  Stonecutter node, Tier 2 (the `mc-port` skill). Nothing is built against a pre-release.
- **A newer in-range loader build ships**: boot the published jar on it (gate 3; AGENTS.md *the newest build, not only
  the pin*). NeoForge 26.3.0.118 broke 2.0.0 before it shipped (§98).
- **A pre-release pin gets a full release** (*Open rows*).
- **An issue is filed.** Fixes land on `mc/26.x` and ship as 2.0.1 (`mod_version=2.0.1-SNAPSHOT` now); the launch-the-
  game rule applies in full to that push.

---

## §101 — the thirteenth archive: old items out of `TODO.md` (session 152) — ✅ DONE

**Owner, 2026-12-02 (session 152):** *"yes then cleanup the todo of old items"* (after the M6 stop; the push of
`b660e0a3c` + `f813180fd` is the "yes"). Docs only, Tier 1. **What counts as old (mine):** anything closed, superseded
or measured false today. Moved **verbatim** to `plans/completed/TODO-multiversion-through-section-101.md`, never
deleted:
```
- the closed-sections block (§8.3 – §99 one-line outcomes + the §n resolution notes, ~145 lines)
  -> TODO keeps a 5-line pointer: where §n resolves, and "never renumber" (source comments cite the numbers)
- §100 (M5 + M6, done)
- RULINGS: 39 (done: 2.0.0 shipped), 41 (superseded by 40), R-d (the playtest happened, §92 M2)
- Risk register R2 (closed); Open rows' ✅ Forge 26.3 sub-row (moved by §94)
```
**Corrected in place (stale today):** *Standing rules* line endings (every text file is LF in every checkout since §99
M4; only `*.bat` CRLF — measured: README, AGENTS, wiki, TODO LF, `gradlew.bat` CRLF); gate 8 (*"meaningful again once
85.J's workflow exists"*: it exists); *Deferred* (*"On 26.x they are §85's work"*: done); header *Strategy*
(*"`master` ends as docs only"*: it is); R15 (*"which 85.I and 85.J do"* → every release proof does).
**Proof:** the archive holds every moved line (a script asserts each moved block appears in it byte for byte); no
`§n` anchor a source comment uses is lost (they resolve through archives, unchanged); `git diff --stat`.
**NOT doing:** editing any earlier archive, renumbering anything, touching README / wiki / AGENTS.md.

- **RESULT (session 152, 2026-12-02):** `TODO.md` 474 → ~255 lines; 7 blocks (236 lines) moved to the section-101
  archive, each asserted present in it byte for byte and absent from `TODO.md` by the move script, which refused its
  first run (a wrong end anchor) with nothing written. The five stale lines above corrected in place.

---

## §102 — the wiki for players: plain language, every setting, the settings screen, a FAQ (session 153)

**Owner, 2026-12-08 (session 153):** CurseForge questions on 2.0 that the wiki does not answer; *"update the wiki to A: be
easier for a regular non technical person to read and B: more comprehensively cover settings, and C: include
information for toggle for in-game menus. then please push the updates to the wiki"*. All recommendations approved
up front (*"yes to all"*): scope below, three pushes after review, stop after each milestone. Docs + one test, Tier 1.

**The three questions (CurseForge, 2026-12), and what the code says:**
1. *Reynyxt (26.3 Forge, Lunar Client):* set `ExploitFix.Fishing: false`, `MoveRange: 0`, `OverFishLimit: 99999` in
   `experience.yml`; still told to move after 10 fish. **Cause:** on 2.0 all three are `settings.toml` settings
   (`McMMOSettings`, `[anti_cheat]`: `exploit_fix_fishing`, `fishing_exploit_fix_options_move_range` 0–64,
   `fishing_exploit_fix_options_over_fish_limit` 0–1000), so the YAML copies are ignored (logged). The wiki says so
   once, inside a dense paragraph.
2. *MelodyMana:* Tree Feller on giant mushrooms, modded too? **Vanilla already works:** `Mushroom_Stem` 80 and both cap
   blocks 70 are Woodcutting XP rows (so Tree Feller logs) and the caps are tree parts (`MaterialMapStore`). **Modded:**
   a quoted full-id row under `Experience_Values.Woodcutting` (player) or `block_xp.woodcutting` in a
   `data/<ns>/mcmmo/compat/*.json` data pack, for the stem **and** the caps. No code.
3. *boogski:* levels reset after updating to 2.0. **The clean break** (ruling 40): the world's 1.x data is in
   `<save>/mcmmo-1.x-backup/players/<uuid>.yml`. v1.5.2 and 2.0 write the same per-player YAML with the same 25 skill
   constants (diffed at `mc26.3-v1.5.2`), so copying the file into `<save>/mcmmo/players/` with the game closed
   restores it; `/addlevels` (cheats on) is the fallback. ⚠️ The copy is a claim the wiki will make: M2 adds a test
   that a v1.5.2-shaped file loads every level, or the wiki does not make it.

**Scope (my rec, approved):** rewrite Home, Installation, Commands, Configuration, Troubleshooting in plain language;
**new Settings page** (every setting on the screen, section by section, what it does + default + range, how to open the
screen per loader; held to `McMMOSettings` by a test so it cannot drift); **new FAQ** (the three above + the common
ones); **new Older-versions page** taking v1.5.2 / 1.21.x / Cloth Config detail out of player pages; light tidy of
skill pages; Building-from-Source and Mod-Compatibility untouched. Sidebar + Home links updated.
**Guards:** 14 wiki tests assert text (`common/src/test/.../guards/*Wiki*`, `BandDocsMatchRealityTest`,
`ConfigDocsMatchLoaderTest`, `InstallationMinimumsMatchPinsTest`, `ModCompatDocsTest`, `ModContactLinksTest`,
`test_master_docs.py`); a moved fact moves with its test, never a weakened assertion.

**Milestones:** M1 answers + this plan → **stop**. M2 wiki rewrite + tests, committed locally, gate 1 green → **stop**.
M3 push `mc/26.x` (`2.0.1-SNAPSHOT`: CI, no release), back up the live wiki (HEAD `c9f5b2716` 2026-12-08, unchanged
since session 148) then fast-forward push `wiki/`, `master-docs.py --force` + push master; read the live pages back.
**Undo:** wiki = a `git revert` commit on the wiki repo, never a force push; mc/26.x / master = revert commits.
**NOT doing:** code changes, a release, any change to the clean break, editing archives.

- **M1 + M2 RESULT (session 153, 2026-12-08; owner: "proceed with the rest" = M2 then M3):** new `Settings`, `FAQ`,
  `Older-Versions`; Home, Installation, Commands, Configuration, Troubleshooting, Optional-Integrations rewritten; 25
  skill-page lines that sent 2.0 players to an ignored YAML key now name the screen + TOML key first (found by matching
  every catalogue YAML path against the pages). Stale claim fixed: Troubleshooting called the water/air reference speeds
  unmeasured (measured 2026-11-10, `experience.yml`). New tests: `SettingsPageMatchesCatalogueTest` (6: the check + 5
  self-tests feeding a wrong default, a dropped key, an unknown key, a wrong shared per-skill default, an empty page) and
  `FlatFileProfileStoreTest#aProfileWrittenByV152LoadsEveryLevelAndXp` (its first run failed on MY list missing
  WOODCUTTING: the assertion bites). Links: a scratch checker (every `Page#anchor` resolves) passed on the old wiki as a
  control, caught a planted break, found one real break (fixed). Suites, JUnit XML read: common 26.1.2 2,479 · 26.2
  2,479 · 26.3 2,483 (2,476 + 7) · fabric 26.3 54, all 0 failures / 0 errors. ⚠️ Open, reported not fixed: the
  "Fishing: Over-Fish Limit" tooltip says catch quality drops; the code confiscates the catch.
- **M3 backup (before any push):** live wiki `c9f5b2716` mirrored to `C:/Users/tyler/Repos/mcMMO-wiki-backup-2026-12-08.git`
  + `.bundle` ("complete history", head `c9f5b2716`, fsck clean).
- **M3 RESULT (2026-12-08): ✅ DONE.** `054d4ff00` pushed to `mc/26.x`; CI 48015624956 green (gate 1 on 26.1.2 / 26.2 /
  26.3, jars), release **skipped**, `v2.0.0+26.1-26.3` still Latest. Live wiki `c9f5b27 → fab01a2`, a fast-forward; its
  staged tree equalled `054d4ff00:wiki/` blob for blob (20 files: 17 changed, 3 added, 0 removed). `master`
  `946f15b1e → ed5dd94ca` by `master-docs.py --force` (dry run first: add 3, change 17, remove 0), pushed fast-forward.
  Read back: wiki Home, Settings, FAQ, Older-Versions, Installation, Troubleshooting serve 200 with the new text.
  **Undo:** wiki = `git revert fab01a2` in a wiki clone + push (backup above); `mc/26.x` = revert `054d4ff00`; `master`
  = re-run `master-docs.py` from the reverted band. Never a force push.

---

## §103 — Minecraft 26.4 joins the band as the `26.4.1` node (session 154) — Tier 2, ✅ DONE (2.1.0 shipped)

**Owner, 2026-12-22 (session 154):** *"lets start working on upgrading to support mc version 26.4, ask any questions you
have early. you make the major technical decisions."* Asked up front, answered: **R-an** (ship 26.4 without Quilt),
**R-ao** (NeoForge betas / Forge `-latest`), **R-ap** (2.1.0). Rulings block above.

**The matrix, measured 2026-12-22** (Mojang `version_manifest_v2.json`, `meta.fabricmc.net`, `meta.quiltmc.org` + Quilt
Maven, `maven.neoforged.net` metadata, Forge `promotions_slim.json` + Maven, Modrinth `version_type`; each Fabric jar's
own `fabric.mod.json` read):

| | 26.4 (2026-12-08) | 26.4.1 (2026-12-17) | |
|---|---|---|---|
| Minecraft / Java | `release` / 25 | `release` / 25 | ✅ |
| Fabric Loader | 0.20.1 (`stable`) | same | ✅ new minor; 0.20.0 is what FAPI / FCAP require |
| Fabric API | `0.170.0+26.4.1` release, declares both | same | ✅ `fabricloader >=0.20.0` |
| FCAP | `26.4.4` release, fabric / neoforge / forge, both | same | ✅ fabric jar `fabricloader >=0.20.0` |
| Quilt | ❌ | ❌ | **R-an.** every Quilt Loader provides `fabricloader` 0.19.5; Quilt meta's game list stops at `26.4-pre-1` |
| NeoForge | `26.4.0.34-beta` | `26.4.1.5-beta` | ⚠️ R-ao: 0 releases on either line |
| Forge | `67.0.8` `-latest` | `68.0.1` `-latest` | ⚠️ R-ao: no `-recommended` |
| ModMenu (dev only) | `22.0.0-rc.3` | same | ⚠️ only RCs; dated `ReleaseOnlyPinsTest.ALLOWED` entry + open row |

**Technical decisions (mine, per the owner's delegation; `decisions.md` 2026-12-22):**
- **One node, `26.4.1`, shipping `26.4` and `26.4.1`** (R-af revised: one jar per line; the `26.1.2` precedent). Its
  NeoForge and Forge ranges are a union of one interval per Minecraft version, each floored at the build proven on it
  and closed before the next hotfix: `[26.4.0.34-beta,26.4.1),[26.4.1.5-beta,26.4.2)`, `[67.0.8,68),[68.0.1,69)`.
  `loader_floor.26.4.1=0.20.0`. Every gate runs on both versions (*A node's declared range is a claim*).
- **The other three nodes' pins do not move** in this section. The newest-build rule (§98) is satisfied by booting
  the jars on newer in-range builds (M5), never by re-pinning.
- **Quilt, per node (R-an):** a `quilt_unsupported.<node>=<dated reason>` key in `gradle.properties`. `QuiltFloorTest`
  turns **converse** on such a node: it asserts Quilt Loader **refuses** the jar (the floor is above what the Quilt pin
  provides) and **fails the day that stops being true**, which is the signal to bring Quilt back. A node with the key
  but a Quilt that could run it, and a node without the key whose floor Quilt cannot meet, both fail.
  `boot-check.sh` / `client-world-check.sh` / `dev-server-smoke.sh` with `--loader quilt` on such a node refuse with
  the dated reason (exit 2, nothing proven), never a silent skip. README, wiki Installation and the release notes
  say *Quilt: 26.1 – 26.3 only*, held by the existing docs guards.

**Milestones — I stop after each for review (AGENTS.md *Working with the owner*):**
- **M0** this plan + the rulings + the decision record. → **stop.**
- **M1 recon, no product code.** What 26.4 breaks, measured before anything is edited: gate 16 (`jar-linkage-check.py`)
  of the shipped 26.3 jars against 26.4 and 26.4.1; `mixin-allow-audit.py` targets against 26.4.1's jar; the
  vanilla data formats mcMMO ships (loot modifiers, advancements, recipes, tags, `pack.mcmeta` format) read from the
  26.4.1 jar; Fabric's client GameTest API version; `extract-mc-ids.py` (dry run) for the id diff 26.3 → 26.4.1 and
  `config-id-audit.py`. Output: the breakage list in this section. New 26.4 blocks / items / mobs are **listed for
  the owner**, not given XP (that is a gameplay decision). → **stop.**
- **M2 Quilt-per-node mechanism**, on the three existing nodes only, so it lands green on its own: the key, the
  converse `QuiltFloorTest` + its self-tests (bad input in: key on a Quilt-runnable node; missing key on a refused
  node), the three scripts' refusal + self-test cases. Gate 1 on all nodes. One commit. → **stop.**
- **M3 the node.** `settings.gradle` (all four branches), `gradle.properties` pins, `//? if` conditions and every fix
  M1 found; `mc-ids.txt` regenerated for 26.4 / 26.4.1 (`--write`, reviewed diff); hard-coded fixture lists
  (`scripts/lib/fcap.sh` table, CI/test fixtures) grown. Gate 2 (Fabric, NeoForge, Forge against 26.4.1), gate 1
  on every branch × node (each node against its own last figure), gate 16 on both versions + `--control`, gate 4.
  One commit for the node (it cannot be split green: `node-props.sh` refuses branches with different nodes), a
  separate one per unrelated fix. ⚠️ `./gradlew "Reset active project"` before each commit. → **stop.**
- **M4 the node in a running game.** `dev-server-smoke.sh` on 26.4.1 × fabric / neoforge / forge; gate 3 (probe, two
  boots) and gate 14 on 3 loaders × {26.4, 26.4.1}; gate 15 whole registry on the same 6 cells, `--control` on one
  per loader; gate 5 on Fabric 26.4.1. Fixes as they surface, each with a test. → **stop.**
- **M5 the 2.1.0 release proof** (AGENTS.md *Launch the game*, all of it): 2.1.0 re-ships 26.1 – 26.3 too, so gates
  3 / 14 / 15 on **every** loader × Minecraft version the band claims (Quilt on 26.1 – 26.3), plus the newest
  in-range build of each loader per node where it is above the pin (§98). Results recorded here. → **stop.**
- **M6 docs + release.** README / wiki (support table, Installation minimums, Older-Versions, the Quilt line),
  `CHANGELOG`/release notes, caveat-expiry pass; `mod_version=2.1.0`. **Only on the owner's go:** back up the
  `v2.0.0+26.1-26.3` release (CI's publish step **deletes** it, `release.py cleanup --keep <new tag> --force`, owner
  session 143) and verify the backup, push `mc/26.x` (that push **is** the release), watch CI, read the release back,
  `master-docs.py` dry run then `--force` + push `master`, wiki push. Then `mod_version=2.1.1-SNAPSHOT`. → **stop.**

- **Owner, after M0 (2026-12-22):** *"proceed and continue with m0-m6 in this run"*: every milestone, the M6 release
  push included, approved in one go; no stop between milestones this run.
- **M0 RESULT:** `d5846a758`.
- **M1 RESULT (recon, 2026-12-22, no product code):**
  - Gate 16, the `2.0.1-SNAPSHOT` 26.3 release jar on **26.4**: FAIL, 5,165 refs, **9 unresolved**:
    `CycleButton$Builder.create(Component, OnValueChange)` + class `CycleButton$OnValueChange` (settings screen);
    `IdentifierArgument.id()` + class `SharedSuggestionProvider` (InspectCommand; 26.4 removed the class);
    `Commands.LEVEL_GAMEMASTERS` (McMMOCommands); `Mth.clamp(FFF)F` / `(III)I` (FoodListener);
    `SoundEvents.GENERIC_EXPLODE` (ParticleEffectUtils); `Block.getDrops(BlockState, ServerLevel, BlockPos,
    BlockEntity)` (PlatformBlock). 26.4.1: not cached yet (exit 2), runs once the node builds (M3).
  - Mojang server jars (SHA-1 checked): data pack format **129** on 26.4 and 26.4.1 (26.3: 121), resource 104.
    Advancement JSON **key shape identical** 26.3 → 26.4.1 over every vanilla advancement (1,866 → 1,919 files): the
    only data kind mcMMO ships. New data registries `dispense_behavior` (dispensers are data-driven) and
    `block_sound_set`; no mcMMO mixin targets a dispenser behaviour (grep), so the dispenser gates are a gate-15
    question. Removed entity tags `freeze_immune_entity_types`, `ignores_poison_and_regen`: mcMMO uses neither.
  - **New 26.4 content, listed for the owner, NOT given XP (NOT-doing list):** entity `frostbite`; blocks
    `brittle_ice`, `ice_crystal`, `icicle`, `chiseled_packed_ice`, `packed_ice_bricks` (+ slab / stairs / wall),
    `snow_bricks` (+ 3), `chiseled_soulshale`, `calcite_pillar`, `calcite_slab` / `stairs` / `wall`,
    `polished_calcite` (+ 3), `polished_calcite_bricks` (+ 3). An unlisted block pays no XP. *(Corrected in M3: an
    unlisted **monster** pays ZERO combat XP, so `frostbite` got a row.)*

- **M2 RESULT:** `e1a7cec3d` (fabric 56 × 3 nodes, `scripts/test_*.py` 105, `releaseJars` self-test, three script
  self-tests, all exit 0).
- **M3: what 26.4 changed, and what the node does about each** (every fact javap / bytecode of the 26.4.1 jar, the
  loaders' own jars or sources; each fix behind `//? if >=26.4`, the older nodes' code unchanged unless stated):
  - **Toolchain:** Loom 1.17.13 cannot set 26.4.1 up (`NumberFormatException "3-mojang"`: LWJGL's id gained a
    `-mojang` suffix); fixed upstream in Loom 1.19 (source read per tag). **Loom 1.19.7 + Gradle 9.8.2, every node**
    (decisions.md). Fabric Loader 0.20 only on the new node.
  - **Commands, the big one:** 26.4 serialises the command tree. `RequiredArgumentBuilder#suggests` must get a
    `CustomSuggestion` and `Commands#argument` a `SerializableArgument` (Fabric API refuses a bare lambda /
    `StringArgumentType` with `UnsupportedOperationException`; vanilla's packet `unwrapOrThrow`s on every loader).
    Without the fix mcMMO's command registration throws on 26.4. New `SuggestionProviders` (a
    `ServerOnlyCustomSuggestion` on 26.4) and `CommandArgs` (`StringArgument` / `IntegerArgument` on 26.4) hold the
    only branch; `McMMOCommandsTest` (11) is the proof on 26.4.1. Also: `SharedSuggestionProvider` →
    `SuggestionContext`, `Commands.LEVEL_GAMEMASTERS` → `new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)`
    (26.3's own definition of it), `Commands#getDispatcher` removed (the probe parses through `parseBox()`).
  - **Gameplay-visible:** `LiquidBlock#shouldSpreadLiquid` gained a 4th exit (water + blue ice → **brittle ice**):
    `FluidBlockFormationMixin` allow 3 → 4 on 26.4 (it pays no Mining XP, so it is not marked today);
    `Player#interactOn` one more exit (`allow` 4 → 5; NeoForge / Forge copies 5 → 6). **`frostbite`**, a new zombie
    variant, had no combat-multiplier row and would pay **zero** combat XP (`CombatMultiplierCoverageTest`): row
    `Frostbite: 2.0`, Zombie's, a starting value for the owner. (M1's "an unlisted mob pays the default" was wrong.)
  - **API moves, no behaviour change:** `Mth.clamp` removed → `Math.clamp` (every node; same result at both call
    sites); 4-arg `Block#getDrops` removed → the 6-arg one with no entity and an empty tool (26.3's own body);
    `SoundType` → `BlockSoundSets` keys (probe content); entity renderers are a client registry
    (`BuiltInClientRegistries.ENTITY_RENDERER`; NeoForge / Forge post `RegisterEvent` for it, `RegisterRenderers`
    gone) — probe only.
  - **FCAP 26.4:** API `v5` → `v6`; on Fabric `ModConfig` moved into FCAP and its types took FML 12's names
    (`LOCAL` = what `COMMON` was, as NeoForge 26.3+); the screen factory gets a `ModContainer`.
  - **Data:** `scripts/mc-ids.txt` + 26.4 / 26.4.1 (3,160 ids each, cross-checked exact); gate 4: the same 3 absent
    ids as 26.3, nothing new. `scripts/lib/fcap.sh` + the two 26.4.4 rows (Modrinth SHA-1).
  - **Docs the guards demanded now:** README + `wiki/Installation.md` (the 26.4 line, its minimums row, the Quilt
    section); `ReleaseOnlyPinsTest.ALLOWED` + NeoForge 26.4.1 beta and ModMenu RC.

- **M3 RESULT (2026-12-22):** gate 1, one invocation per branch × node, JUnit XML read: common 2,479 / 2,479 /
  2,483 / **2,483** (26.1.2 / 26.2 / 26.3 / 26.4.1), fabric 56 each, neoforge 18 each, forge 29 each; 0 failures, 0
  errors. The three old nodes equal their own last figures (fabric 54 + M2's 2). Gate 2: Fabric 26.4.1 + 26.3 PASS;
  NeoForge `26.4.1.5-beta` patched jar PASS; Forge `68.0.1` `recompiled.jar` PASS. Gate 16: 4 release jars × 7
  versions PASS (26.4 / 26.4.1: 5,194 refs, 0 unresolved), `--control` PASS (7 member + 5 class). `check-jars`: 4
  jars, the 26.4 one `…+26.4-26.4.1-Fabric-Forge-NeoForge.jar`. Gate 4 `--self-test` + `--check` exit 0.
  `scripts/test_*.py` 105 OK. No CRLF in any changed file.

- **M4 finding (2026-12-22): a 2.0 → 2.1 upgrade writes `experience.yml` once, by design.** `ConfigLoader
  #copyMissingDefaults` back-fills every default key a player's file lacks, so the new `Frostbite` row lands in every
  existing file on first start (the player's own values kept; measured: `exponent: 1.8` survived). Gates 3 / 14's YAML
  guard (`scripts/lib/yaml-guard.sh`, "never rewritten") failed on install dirs holding November YAML: quilt 26.3,
  fabric 0.20.1 26.3. **Not a defect; the release notes say it.** The proof runs each cell from a fresh mcMMO config
  (the stale dir moved aside to `mcmmo.stale-<time>`, never deleted), so boot 2 still proves boot 1's files are never
  rewritten; a gate 15 that followed the back-fill in the same dir is valid (its snapshot already holds the row).

- **M4 + M5 RESULT, the 2.1.0 release proof (2026-12-22 – 23), on `mod_version=2.1.0` (`8c3e3697f`; later commits touch
  only tests, the harness and docs). Release jars' SHA-256, re-checked before every cell, unchanged throughout:**
  `…+26.1-26.1.2-…` `7c2515d1`, `…+26.2-…` `769326b7`, `…+26.3-…` `a18dea76`, `…+26.4-26.4.1-Fabric-Forge-NeoForge.jar`
  `84901ccf`. Every gate run, every row (no later pass hides an earlier failure), is in
  [plans/proofs/2.1.0-release-proof.md](plans/proofs/2.1.0-release-proof.md).

  | gate | scope | result |
  |---|---|---|
  | dev server (rung 3) | 26.4.1 × Fabric / NeoForge / Forge, `checks/boot.txt` | 3 / 3 PROVEN (`/mcmmo`, `/mcstats` on a real 26.4.1 server) |
  | Quilt refusal | 26.4.1: dev server, gate 3, gate 14 with `--loader quilt` | 3 / 3 refused, exit 2, the dated reason printed |
  | 3 boot + 14 client world | 37 cells: Fabric 26.1 – 26.4.1 (pins, floors 0.19.4 / 0.20.0, newest 0.20.1 + newest FAPI), Quilt 0.30.2 on 26.1 – 26.3, NeoForge 7 pins + 3 newest releases, Forge 7 pins + 3 newest `-recommended` | 37 / 37 exit 0 (latest run of each) |
  | 15 whole registry | the same 37 cells | **37 / 37 at 240 / 240, exit 0** (the latest run of every cell) |
  | 15 `--control` | one cell per loader (Fabric / NeoForge / Forge 26.4.1, Quilt 26.3) | 4 / 4: every scenario FAILED, as it must |
  | catalysis fix | `--only alchemy.catalysis`, every cell, new probe; `--control` per loader | 36 / 37 PASS + Forge 64.1.8 by its whole registry on the new probe; 4 / 4 FAIL |

  - **Load, not mcMMO:** 8 lanes at once (69 % CPU) failed about one timing-bound scenario per cell (effect ticks read
    late, cooldown-weakened hits, fishing waits, pet reach, 1-tick server draws), a different one each run; 4 lanes about
    one per 4 cells. Every cell short of 240 re-ran; each re-run failed a different scenario or passed; none repeated.
    NeoForge 26.2.0.93, Forge 62.0.9 and Fabric 26.1.1 re-ran ALONE: 240 / 240 each. **Forge 64.1.8** (26.1.2's newest
    `-recommended`) took five whole-registry runs: 239, (one discarded: a collision), 237 and 239 while another
    session's servers and Gradle ran on this machine, each failing a different timing scenario that re-passed with
    `--only`; then **240 / 240 exit 0** on a quiet machine (grid8). No scenario failed twice on any cell.
  - **A real check bug, fixed (`0c872e1e6`):** `alchemy.catalysis` divided the shared start-of-brew lag by the speed;
    see the commit and decisions.md. Harness only; the jars carry no clientsmoke class.
  - **Runner mistakes, mine, recorded:** Fabric's gate 3 got `--loader-version` (re-run correctly); editing `cell.sh`
    while it ran re-ran three cells' gates (extra rows, reported); one sweep cell collided with a lane on the same
    install dir (that run discarded, re-run). gotchas.md has each.

- **M6 RESULT (2026-12-23): ✅ 2.1.0 RELEASED.** `mc/26.x` `4ccab9cae..8035eac5b` pushed; CI 51436384129 green (plan,
  jars, gate 1 × 4 nodes, release). `v2.1.0+26.1-26.4.1` is Latest, target `8035eac5b`, 4 assets whose GitHub
  digests equal the proven jars' SHA-256 (all 4 MATCH); the notes table says **not Quilt** on the 26.4 jar. CI's
  cleanup deleted `v2.0.0+26.1-26.3` (release + tag), as designed; backup verified beforehand (jars == GitHub
  digests, notes, metadata); local tag kept. `master` `ed5dd94ca → 2f07665b3` (`master-docs.py`, dry run first: change
  8, add / remove 0), pushed fast-forward. Live wiki `fab01a2 → f0b3933` (backup
  `C:/Users/tyler/Repos/mcMMO-wiki-backup-2026-12-23.bundle`, complete history; staged tree == `8035eac5b:wiki` by
  hash, 6 pages), fast-forward. Read back: wiki Home / Installation / FAQ and master BANDS.md serve the 26.4 text.
  Then `mod_version=2.1.1-SNAPSHOT`.
  **Undo:** 2.1.0 = `gh release delete` + tag delete, then restore 2.0.0 from the backup (`git push origin
  v2.0.0+26.1-26.3` from the local tag, `gh release create` with the 3 jars and `body.md`); wiki = `git revert f0b3933`
  in a wiki clone; `master` = re-run `master-docs.py` from a reverted band. Never a force push.

**Blast radius / rollback:**
- M2 – M5 are local commits on `mc/26.x` (push hold): undo = `git revert`. Nothing outward-facing.
- `mc-ids.txt` `--write` rewrites a committed file: it is in git, reviewed as a diff before commit.
- M6 release: deletes the `v2.0.0+26.1-26.3` GitHub release (jars) — backed up first to
  `C:/Users/tyler/Repos/mcMMO-proof-jars-2.0.0-release-backup/` with SHA-256 checked against the release's own assets;
  the tag stays (`cleanup` deletes tags too: its log prints each restore command, `git tag <t> <sha> && git push`).
  A bad 2.1.0 = re-publish 2.0.0 from the backup, revert the band, push `2.1.1-SNAPSHOT`.

**NOT doing:** moving any 26.1.2 / 26.2 / 26.3 pin; a Quilt shim, an older Fabric API on 26.4, or bundling
anything for Quilt; XP / gameplay for new 26.4 content without the owner's call; Fabric Loader 0.20 on the other
nodes; editing archives; a push or release before M6's go.

---

## §104 — 2.1.1: the Over-Fish tooltip, XP for the 26.4 blocks (session 155) — Tier 2 (a release)

**Owner, 2026-12-23 (session 155):** *"continue with the project, ask any questions you have early. you make the
major technical decisions."* Re-checked at start: 0 open issues, CI green, Minecraft latest `26.4.1`, Quilt newest
release 0.30.2, NeoForge 26.4 / 26.4.1 still betas (`26.4.0.34-beta` / `26.4.1.5-beta`), Forge 26.4 / 26.4.1 still
`-latest` only (`67.0.8` / `68.0.1`): no reopen trigger fired. The three open owner calls were asked; answers:
1. **Over-Fish tooltip:** fix it, push a snapshot (recommended). The tooltip says *"Casts in one spot before the catch
   quality starts dropping"* in all 34 locales; the code (`FishingManager#isExploitingFishing`, `FishingListener`)
   counts **catches** and, at the limit, **confiscates** the catch with no XP (upstream mcMMO's behaviour).
2. **26.4 blocks:** follow the existing convention (recommended): a full block that **generates naturally or in a
   structure** pays its base block's XP; crafted-only blocks, slabs, stairs and walls pay none (as today).
   Brittle ice formed by water + blue ice is marked placed if it pays XP.
3. **Frostbite:** keeps `2.0` (recommended). The call is closed.
4. **2.1.1 release now, proof on 26.4 only:** ruling **R-aq** (RULINGS).

**Milestones (stop for the owner after each):**
- **M1:** the tooltip, all 34 locales, + a regression test that fails on the old text; common + fabric suites green;
  push `2.1.1-SNAPSHOT` (CI: no release).
- **M2:** which new 26.4 blocks generate (the 26.4.1 data-generator dump + worldgen / structure data, read, not
  recalled); rows in `experience.yml`; `config-id-audit.py` (26.4-only ids are absent on older nodes by design);
  `FluidBlockFormationMixin` marks brittle ice if it pays; tests; push snapshot.
- ~~**M3:** `mod_version=2.1.1`; R-aq's proof on the `26.4.1` node~~ → replaced by M3 / M4 below (R-ar).
- **M3 (R-ar): Super Breaker on every vanilla pickaxe block.** Design (file by file):
  - `util/PickaxeMineableTag` (new, Minecraft-free): the session's **vanilla** members of `#minecraft:mineable/pickaxe`
    as `RegistryKeys.key` strings; `install(ids)` keeps vanilla ids only (modded ones stay `TagDefaults`', behind
    `Mod_Defaults.Enabled`), `reset()`, `contains`. Empty until installed and after a session: the hand list is the
    floor, so a failed scan is upstream's behaviour, never less.
  - `mc/compat/PickaxeMineableTagScan` (new): at server start, beside `TagDefaultsScan`, reads the bound tag from
    `BuiltInRegistries.BLOCK`, installs it, logs `INFO` with the count; a count of 0 logs `WARN`; a throw logs `ERROR`
    and installs nothing (fail closed). `McMMOMod` calls it at start and resets it at stop.
  - `MaterialMapStore#isIntendedToolPickaxe`: hand list ∪ vanilla tag ∪ modded tag.
  - Tests: unit (vanilla-only filter, reset, `BlockRules#affectedBySuperBreaker` and `BlockBreakXp` branch / reward on
    `deepslate_tiles`: Mining branch, **no XP**), mutation-checked; gate-15 scenario `mining.super_breaker.tagged_blocks`
    (readied pickaxe on deepslate tiles → Super Breaker on, no Mining XP; `EXPECTED_COUNT` + 1); `--only mining` on
    the 26.4.1 Fabric cell as the stop's grid, plus its `--control`.
  - Docs: the wiki's Super Breaker text + the release notes; caveat-expiry grep for the symptom.
  - Push `2.1.1-SNAPSHOT` (CI: no release). **Stop for the owner.**
- **M4: 2.1.1 released, the FULL rule** (R-aq lapsed): `mod_version=2.1.1`; gates 3 / 14 / 15 (whole registry) on every
  loader × Minecraft version 26.1 – 26.4.1, newest builds, `--control` per loader; back up the `v2.1.0` assets (CI
  cleanup deletes the release); push = release; record; `2.1.2-SNAPSHOT`; master docs / wiki.
  - **M4 plan (session 156, 2026-12-24).** Newest builds looked up at start (Mojang manifest, meta.fabricmc.net,
    meta.quiltmc.org, maven.neoforged.net, Forge `promotions_slim.json`, Modrinth): Minecraft latest still `26.4.1`;
    Fabric Loader newest stable 0.20.1; Quilt newest release 0.30.2; NeoForge unchanged since 2.1.0 (26.1.2.130,
    26.2.0.95, 26.3.0.119 releases; 26.4 / 26.4.1 betas = pins); Forge `-recommended` unchanged (64.1.8, 65.1.10,
    66.1.13), **26.4.1 `-latest` now `68.0.2`** (in `[68.0.1,69)`); **Fabric API 26.4.1 now `0.170.1+26.4.1`**.
    Grid = 2.1.0's 37 cells, plus **Forge 68.0.2 × 26.4.1**; the Fabric 0.20.1 × 26.4 / 26.4.1 cells take the newest
    Fabric API 0.170.1 (the pin 0.170.0 stays proven by the 0.20.0 floor cell). **38 cells** × gates 3 / 14 / 15
    (241 scenarios) + `--control` on Fabric / NeoForge / Forge 26.4.1 and Quilt 26.3. Runners: 2.1.0's `cell.sh` /
    `lane.sh` (scratchpad), **4 lanes** (2.1.0 measured 8 at once as load-bound flakes); the release jars' SHA-256
    re-checked before every cell. Before the grid: gates 3 / 14 `--self-test`, exits recorded. A cell short of 241
    re-runs; a scenario that fails twice on one cell is a finding, not a flake.
  - **M4 progress (session 158, 2026-12-25):** the PC was switched off at 23:27 on 12-24, cutting the second grid; 27 of 42 runs were
    green. The other 15 run from 01:26 on 2 lanes (owner: PC stays on). Newest builds re-checked 01:36: unchanged. First-run reds, each one
    scenario on one cell: `spears.momentum` (Fabric 0.20.0 and Forge 68.0.2 on 26.4.1: a Speed duration read 11 and 19 ticks after the hit,
    the test allows 10), `tridents.tempest` (Forge 66.1.13 on 26.3), and four INCONCLUSIVE.
  - **M4 PROOF RESULT (2026-12-25 12:43): 42/42 green.** 38 cells × gates 3 / 14 / 15, each cell's last gate-15 run **241/241**; `--control` on
    Fabric, NeoForge, Forge (26.4.1) and Quilt (26.3): 0/241 passed, exit 0. Every run, the misses included, with the jars' SHA-256:
    [plans/proofs/2.1.1-release-proof.md](plans/proofs/2.1.1-release-proof.md). No scenario missed twice on one cell. Newest loader builds looked
    up again just before the push: unchanged. `v2.1.0` backup checked against GitHub's own digests: 4/4.
  - **M4 RELEASED (2026-12-25):** pushed `bba23f753`, CI run `51824040244` success (all 4 nodes, jars, release). **`v2.1.1+26.1-26.4.1` is
    Latest**; its 4 assets downloaded and SHA-256 identical to the proven jars. CI's cleanup deleted `v2.1.0+26.1-26.4.1` only (backup:
    `C:/Users/tyler/Repos/mcMMO-release-backup-v2.1.0`). `master` `2f07665b3 → 5581c8ab7` (`master-docs.py`, dry run first: change 3).
    Live wiki `f0b3933 → c8e5fe0b9`, tree == `bba23f753:wiki` (backup `C:/Users/tyler/Repos/mcMMO-wiki-backup-2026-12-25.bundle`).
    🔴 The first wiki push (`20c188002`) rewrote 22 more pages with CRLF: the clone had `autocrlf` on, and the tree check before it
    failed without stopping the script (`set -e` is ignored in this shell). Undone by the next commit; no text was ever wrong. **Sync the
    wiki with `git commit-tree <band>:wiki`, never by copying files, and guard with `if … exit`, never `set -e`.**
  - **M4 FOLLOW-UP: tests that misread a slow PC.** Fix the reading, never widen a slack:
    - [x] The three *"still in hand"* salvage checks, `swords.rupture`, `spears.momentum`, `tridents.tempest` (cause found), and the
      *"polled too slowly"* ability timers: M5 below.
    - [ ] `fishing.magic_hunter`: **cause still not proven** (it passed 5 of 5 catches with a 300 ms slower client). A repeat now names every item
      and orb with its position.
    - [ ] Never run a release grid beside another heavy job: on 12-25, 4 of 7 runs in a row missed one while a Godot job shared the PC.

- **M5 PLAN (session 159, 2026-12-29): the tests that misread a slow PC.** Owner's OK: "continue" after the 2.1.1 report. Tier 1: probe jar only,
  no mod code changes, so no player-visible change and no release. **One cause behind 8 of the 12 misses:** the harness reads the server through
  steps the *client* posts one per client tick, so a slow client reads several server ticks late.
  - **Reproduce first.** `-Dmcmmo.scenarios.lagMs=<n>` (off by default, passed with `JAVA_TOOL_OPTIONS`) sleeps the client thread each scenario tick. The
    seven scenarios below run with it **before** any fix; the ones that go red are the baseline the fix is judged against.
  - `ServerTicks` (new) + one probe mixin at `MinecraftServer.tickServer` TAIL (as `TravelRecordProbeMixin`): samples on every server tick. `Watch` records
    the tick a condition turned on and off; `Step.everyServerTick` polls there instead of from the client.
  - `abilities.duration`, `abilities.tool_lowers`, `stealth.smoke_bomb` (`Abilities.within`): length = off − on from a `Watch`, ±1 tick. The
    bracket and its *"polled too slowly"* INCONCLUSIVE go away.
  - `swords.rupture`: the hit's tick stamped in `HitHealthProbeMixin`, the end read by `everyServerTick`; the length must be 100 ±1 (was −5 / +10).
  - `spears.momentum`, `maces.cripple`: ticks left = length − (read tick − hit tick), ±1 (was: up to 10 ticks short passes).
  - `tridents.tempest`: **cause found.** The bolt lives 20 server ticks (`Tempest.BOLT_LIFE_TICKS`) and the test looks several client steps after
    the strike. Bolts are recorded as the level accepts them (`ServerLevel.addFreshEntity`), with tick and position.
  - `compat.salvage`, `salvage.*`, `RepairAlchemyBonusScenarios`: the hand must not hold the salvaged item, and may hold only what the salvage popped.
  - `fishing.*` (`Fishing.bonusCatch`): cause still not proven. The timeout names every item and orb with its position, and the hook's.
  - **Proof:** unit tests for the pure parts, mutation-checked; the seven scenarios with and without lag on Fabric 26.3; without lag on one cell per
    loader across the four nodes, plus `--control`. Not the whole registry: that is the next release's proof.
  - **NOT doing:** widening any slack; `archery.*` / `crossbows.*` draws (the client's own hold length *is* the lag there; honest INCONCLUSIVE).

- **M5 RESULT (2026-12-29): done, as planned, plus two finds.** Under lag Rupture's second hit was timed on the client and came after the first
  bleed's end: now 40 server ticks into it. Tempest's "went on" is watched too: the ability can be over before the strike is read.
  - **Reproduced, then fixed** (Fabric 26.3, 2.1.1's jar, old probe against new):

    | scenario | slow client | old test | new test |
    |---|---|---|---|
    | `abilities.duration`, `abilities.tool_lowers` | 300 ms (new: 800 ms) | INCONCLUSIVE, *polled too slowly* | PASS: 59 / 99 / 79 ticks for 60 / 100 / 80 |
    | `stealth.smoke_bomb` | 800 ms | INCONCLUSIVE, *polled too slowly* | PASS: 439 for 440 |
    | `compat.salvage` | 800 ms | FAIL, *still in hand (2 iron_ingot)* | PASS |
    | `swords.rupture` | 300 ms | FAIL, *ended 91 ticks after the hit* | PASS: 100 |
    | `spears.momentum`, `maces.cripple` | 300 ms | FAIL | PASS |
    | `tridents.tempest` | 150 ms | FAIL, *0 lightning bolt(s)* | PASS |
    | `fishing.magic_hunter` | 300 ms | PASS (not reproduced) | not run under lag |

  - Unit tests: `ServerTicksTest` 8, `AnvilsTakenTest` 2, `ProbeRecorderDamageHealthTest` extended; **12 mutations, 12 killed.** `./gradlew build` on
    every branch × node exit 0: common 2,498 / 2,498 / 2,502 / 2,502, fabric 56, neoforge 18, forge 29 on each node, 0 failures.
  - In game without lag, through `proof_grid.py`, on 2.1.1's jars with the new probes: gates 3 / 14 exit 0 and gate 15 **19/19** on Fabric
    0.20.1 × 26.4.1, Quilt 0.30.2 × 26.2, NeoForge 26.1.0.19-beta × 26.1, Forge 66.1.13 × 26.3; `--control` on NeoForge 26.4.1: 0/19 passed, exit 0.
  - Not run, stated: the whole registry (the next release's proof), and the other loader × version cells.

- **M1 RESULT (2026-12-23):** English → *"From this many catches in one spot on, each catch is taken away and pays no
  XP until you move."* through the Translations.md route: `clientLang --write` (en_us), `--retire` (dry run: 20
  lines, 1 key, then `--write`), 20 fragments `--apply` (dry run each, 0 refusals, then `--write`), `--stale` 0,
  `clientLang --write` (33). `wiki/Settings.md` row corrected (it said "past this": off by one). New
  `FishingManagerTest#overFishTooltipDescribesWhatTheLimitDoes` (the gate first stops catch number = the setting's
  default; the tooltip names catches / taken away / no XP); **mutation: the old tooltip back → 1 failed**, restored.
  Declared common tests 2,415 → 2,416. Suites (JUnit XML, every `test-results/*`): common 26.1.2 2,485 · 26.2 2,485 ·
  26.3 2,489 · 26.4.1 2,489; fabric 26.3 56 · 26.4.1 56; 0 failures / 0 errors / 0 skipped; build exit 0.

- **M2 RESULT (2026-12-23): the convention, applied to the data, gives NO new XP rows; no code change.** Read from
  the 26.4.1 server jar (Loom's cache): every `data/minecraft` JSON (8,768) and gzip NBT structure (1,511) searched
  for each of the 25 new block ids, plus the deobf jar's bytecode for `Blocks.<FIELD>` uses. Controls: `stone_bricks`
  found in NBT only (strongholds' code too: `StrongholdPieces`), `prismarine_bricks` in `OceanMonumentPieces`,
  `packed_ice` / `snow_block` / `calcite` in worldgen JSON. Result:
  - Generated: **`brittle_ice`** (`ice_crevasse`; and water + blue ice, `LiquidBlock`), **`ice_crystal`**
    (`ice_crystals` cave feature), **`icicle`** (`icicle_cluster`). Nothing else is placed by worldgen or a structure.
  - `brittle_ice`: tag `#ice`, drops only with Silk Touch, forms from water: it is **Ice**, which pays 0 (only
    Packed / Blue Ice pay 15). `icicle`: tag `#speleothems` with **Pointed Dripstone**, which pays 0. `ice_crystal`:
    not a full block. → all three stay unlisted. Every other new block is crafted only (`BlockFamilies`, recipes), and
    `chiseled_soulshale` is chest loot only (`VanillaChestLoot`).
  - The generator guard is already dynamic: `BlockRules#markLavaFormed` marks a formed block when it pays Mining XP
    at that moment (`BlockRulesTest#lavaGeneratedBlocksThatPayMiningXpAreFlagged`), so brittle ice is marked the day
    anyone gives it a row, as the 2.1.0 notes say. **Frostbite stays 2.0.** Both owner calls closed.
- **M2 FINDING, not fixed (owner's call, open row below):** Super Breaker activation and the Mining branch of
  `BlockBreakXp` key on `MaterialMapStore`'s hand list `intendedToolPickAxe` (187 ids, upstream's: `legacy/` has 186)
  or a Mining XP row; `TagDefaults` reads `#mineable/pickaxe` for **modded** namespaces only. Measured on 26.4.1:
  **333 of 563** pickaxe-mineable vanilla blocks are in neither (concrete, terracotta, copper, deepslate / tuff /
  resin / sulfur / cinnabar variants; ores are not in it, they pay XP), 20 of them new in 26.4.
  A readied pickaxe striking one does not start Super Breaker. Inherited from upstream on every node.
  ⚠️ **Corrected in M3 (measured, not counted from source):** the compiled hand list holds **246** ids (the 187 counted
  `add("…")` lines and missed the `DYE_COLORS` loops: every `*_concrete` and dyed / glazed terracotta **is** listed),
  so the gap is **301 of 563**, not 333: the copper families, deepslate / tuff / calcite / resin / sulfur / cinnabar
  bricks and tiles, most stone slabs / stairs / walls, shulker boxes, raw ore blocks, infested stone, cauldrons. Method:
  the hand list dumped by reflection from the built `MaterialMapStore`, the tag resolved (nested tags followed) from
  the 26.4.1 server jar's `data/minecraft/tags/block/mineable/pickaxe.json`, minus `experience.yml` Mining rows > 0.

- **M3 RESULT (2026-12-23):** `PickaxeMineableTag` + `PickaxeMineableTagScan` as designed; `isIntendedToolPickaxe` =
  hand list ∪ vanilla tag ∪ modded tag. `PickaxeMineableTagTest` (3: vanilla-only filter; `deepslate_tiles` → Super
  Breaker + Mining branch + **no XP** reward, reset drops it; hand list / XP rows are the floor). **Mutation: the union
  without the tag → 1 failed**, restored. New gate-15 scenario `mining.super_breaker.tagged_blocks`
  (`EXPECTED_COUNT` 240 → 241). Wiki: a *Differences* row + *Super Abilities → Super Breaker: which blocks*;
  `release-notes/2.1.1.md` (Super Breaker + the Over-Fish tooltip). Caveat-expiry grep: nothing stale.
  - `./gradlew build` exit 0. Suites (JUnit XML, every `test-results/*`): common 26.1.2 2,488 · 26.2 2,488 · 26.3
    2,492 · 26.4.1 2,492 (each +3); fabric 56 ×4; forge 29 ×4; neoforge 18 ×4; 0 failures / 0 errors / 0 skipped.
  - Gate 15, the stop's grid, **built jar** on Fabric Loader 0.20.1 × 26.4.1: `--only mining` **exit 0, 15/15
    pass**; `--control --only mining` **exit 0, 15/15 FAILED** as required. The game log: *"Pickaxe blocks: 563
    vanilla blocks in #minecraft:mineable/pickaxe (565 members in all)"*: 563 = the offline count from the jar.
  - 🔴 **Found and fixed: both launch gates' `--self-test` were RED since §103** added the 26.4.1 node (their
    "a Minecraft no node ships" input was `26.4`). `client-world-check.sh` 4 FAIL (one real; its leftover directory
    failed the next three), `boot-check.sh` 2 FAIL, and Quilt's case passing for the wrong reason (R-an). Input now
    `25.9`, plus `node_for_minecraft 26.4 → 26.4.1`. **Self-tests: 107/107 and 145/145, exit 0.** The 2.1.0 proof
    records no self-test run; M4's proof records each one.
  - Not run in M3, stated: dev-server smoke (the real-client gate 15 above covers the same path, stronger); an
    in-game mutation of the scan (the unit test's precondition holds `deepslate_tiles` out of the hand list, so the
    scenario cannot pass on the hand list alone).
  - Pushed `9eb810b3e` + `fa85003d2`: CI run `51482737524` **success** on `fa85003d2`, release skipped (snapshot);
    `v2.1.0+26.1-26.4.1` still Latest.

**Rollback:** M1 / M2 / M3 are snapshot pushes (revert commit + push). M4's cleanup deletes `v2.1.0+26.1-26.4.1`: its
assets are backed up first with SHA-256 checked against the release; a bad 2.1.1 = re-publish 2.1.0 from the backup
(`gh release create` with the tag, which cleanup's log prints the restore for), revert the band, push `2.1.2-SNAPSHOT`.

**NOT doing:** XP for slabs / stairs / walls or crafted-only blocks; changing any other XP value; moving any pin;
Quilt on 26.4 (R-an stands); editing archives. (~~launching the game on 26.1 – 26.3 (R-aq)~~: lapsed, R-ar.)

---

## §105 — a band per Minecraft line, a jar per loader (session 157) — Tier 2, PLANNED, starts after 2.1.1 ships

**Goal (R-at, R-au, R-aw).** Today one version bump re-ships and re-proves every Minecraft line: 2.1.1's grid is 42 runs at
about 65 minutes each, for a tooltip and one block tag. After this, a release proves only the bands it changes, and
each file is one loader on one Minecraft line, so CurseForge's counts say which ones people use.

**Technical decisions (mine, per the owner's delegation; `decisions.md` 2026-12-24):**
- **D1. A band is a Stonecutter node with its own version, not a git branch.** One source tree, so a fix is written once.
  Branch-per-version is what R-a had: 10 branches, five propagation guards, and hand-translated back-ports. Everything stays
  on `mc/26.x`; the name is historical once older nodes join, and renaming it is not part of this.
- **D2. `band_version.<node>` in `gradle.properties`**, beside `mod_version`. `mod_version` names the release; a band's
  version is the release that last changed it. In release 2.2.0, a band last changed in 2.1.2 still ships its 2.1.2 files.
- **D3. An unchanged band ships the same bytes again.** The release needs every band's jars (R-aw: one release, the old one
  deleted), so CI copies an unchanged band's jars from the previous release, SHA-256 checked, **before** cleanup runs.
  Those bytes are already proven, and there is nothing new to upload to CurseForge for them.
- **D4. "Unchanged" is measured, never declared.** CI rebuilds every band at its own `band_version` and compares it with
  the shipped jar: resources byte for byte, classes with debug info stripped (a Stonecutter block added for another node
  moves line numbers and nothing else). A difference on a band that was not bumped **fails the plan** and names the
  band and the entries. This is the guard for *"a shared change quietly reached a band nobody tested"*. A toolchain
  bump that changes output trips it too, which is correct: those bytes were never launched.
- **D5. File names:** `mcmmo-<band version>+<range>-<Loader>.jar`, e.g. `mcmmo-2.2.0+26.1-26.1.2-NeoForge.jar`. The same shape
  as today with one loader at the end, so sorting and `release.py`'s parsing survive.
- **D6. The Quilt jar is the Fabric jar with `quilt.mod.json` in place of `fabric.mod.json`**, generated from the same values.
  Same classes, but Fabric refuses it and says so, so a Quilt download is a Quilt player. Quilt's gates run on **this** jar.
  If Quilt's own metadata breaks an entrypoint or a dependency, the fallback is the Fabric jar under a Quilt name; record it.
- **D7. The merge is deleted, its checks are kept.** `release.gradle`'s "no loader jar carries another loader's paths", the
  array-shape scan and the LF rule run per jar. `MixinAnnotationShapeTest` stays.
- **D8. The proof grid becomes a committed tool.** `lane.sh` / `cell.sh` / `summary.py` have been rebuilt in a scratchpad each
  release. `scripts/proof_grid.py` takes the changed bands and the R-au class, computes the cells, runs them on N lanes,
  resumes after a crash, and prints the table the proof doc records. Default **2 lanes**: 4 lanes ran out of memory
  (Forge 68.0.1 control) and 3 lanes were running when the PC went down on 2026-12-24.

**Files:** `gradle/release.gradle`, `gradle/node-keys.gradle`, `gradle.properties`, `fabric/build.gradle` + a `quilt.mod.json`
template; `scripts/release.py`, `test_release.py`, `test_ci_workflow.py`, `ci.yml`; `jar-linkage-check.py`, `boot-check.sh`,
`client-world-check.sh` (Quilt takes the Quilt jar); `scripts/proof_grid.py` + tests; README, `wiki/Installation.md`,
`wiki/Building-from-Source.md`, `master-docs/BANDS.md`; AGENTS.md *Build matrix*.

**Milestones (stop for the owner after each):**
- **B1. Per-loader jars.** D5 – D7. Each jar's classes must equal the merged jar's for that loader (compared once, before
  the merge code goes). Suites, gate 16, `test_release.py` with its refusals. Quilt jar: gates 3 + 14 on one cell.
- **B2. Bands.** D2 – D4. Tests feed the bad input: shared change without a bump → refused, naming the band; line numbers only
  → unchanged; a previous release missing a jar or with a wrong SHA-256 → refused and **nothing deleted**.
- **B3. The grid tool.** D8. Tests: an empty band list refuses; exit 2 is never green; a cell cut off mid-run is not green;
  a changed jar SHA-256 stops the lane.
- **B3 plan (session 158, 2026-12-25; owner OK'd it out of order, while 2.1.1's proof runs).** New files only:
  `scripts/proof_grid.py` + `scripts/test_proof_grid.py`. Nothing the running proof reads is touched, and neither file is
  committed until 2.1.1 is out (the release push must not carry it). A band is a node (D1); B2 later feeds `--bands` from D4.
  - `plan --bands <node,…> --class full|bugfix [--touched mining.,fishing.] [--whole <band>=<loader>,…]`: looks up each loader's
    newest build (a failed lookup refuses; it never falls back to the pins), writes `run/proof/<version>/plan.json`: the
    cells, the gates of each, and the SHA-256 of every release and probe jar. An empty band list, an unknown band, a missing
    jar or an existing plan refuses. **Fabric:** floor, pin and newest loader on the node's own version, the pin on its others.
    **NeoForge / Forge:** each range segment's lower bound, the pin, the newest. **Quilt:** the pin and a newer full release,
    never on a `quilt_unsupported` node. One `--control` per loader. `bugfix` (R-au): gate 15 is `--only <touched>`, and whole
    on one named loader per band, on every Minecraft version of that band.
  - `run [--lanes 2] [--retry-red]`: both launch gates' `--self-test` first, recorded; then the cells. Every result is
    one appended, fsynced line. Resume = run it again: a gate with a recorded exit 0 is skipped, one that started and never
    ended runs again, a red one only with `--retry-red`. The jars' SHA-256 is checked before every gate; a change stops every lane.
  - `status`: the proof doc's table and the verdict. Exit 0 = every gate of every cell green; 1 = a red gate, or a scenario that
    failed twice on one cell (a finding, not a flake); 2 = unfinished, or a gate that proved nothing. An exit 0 from gate 15
    without its `SUMMARY` line, or with a count that does not add up, is recorded as 2.
  - Golden test: from the builds published on 2026-12-24, `--class full` on all four bands gives 2.1.1's hand-written grid: 38 cells + 4 controls.
  - **Destructive:** none. mcMMO configs from earlier runs are renamed aside, as `cell.sh` did; nothing is deleted.
  - **B3 RESULT (2026-12-25, session 158):** `scripts/proof_grid.py` + 33 tests, all green;
    21 mutations, 20 killed, 1 equivalent (a failed lookup returning an empty list still refuses). Live `plan --class full` on
    the four bands gives 2.1.1's grid: 38 cells + 4 controls. Real `boot-check.sh` driven through it in stage-only mode on
    one cell per loader: exit 0 ×4, after it first caught every gate refusing its work directory (an inherited `PWD=C:/…`).
    Two things the scratchpad runner lacked: cells sharing a game directory (a control and its cell) never run at once, and
    a scenario that failed twice on a cell stays red after a later pass. **Launched for real** after 2.1.1
    shipped, on its proven jars: Fabric 0.20.1 × 26.4.1, NeoForge 26.3.0.119, Quilt × 26.2, Forge 62.0.9 × 26.1, plus Quilt's `--control` on 26.3; gate 15
    on 4 scenarios. **15/15 gate runs exit 0** in 22 minutes on 2 lanes, self-tests included; `run` again launched nothing. Not covered: a whole
    241-scenario registry through it (the first release after 2.1.1 is that run). **Left:** owner review.
- **B4. Docs, then ship.** Every 26.x band's files are new, so each is proven once. Rides with the next release that
  carries something for players, the 1.21.1 band at the latest, so one grid pays for both.

**Rollback:** B1 – B3 are snapshot pushes: revert and push. Until B4 nothing players see changes.

**Destructive step:** CI's cleanup of the previous release, unchanged (R-aw). D3 adds a dependency on it: the carried jars must
be uploaded to the new release and read back before the delete. `cmd_publish` already reads back; B2 orders it and tests it.

**NOT doing:** changing cleanup or the Latest badge; one file per exact version (`26.1.1` alone); renaming the branch; reviving
the propagation guards (one source tree has nothing to keep in step).

---

## §106 — back-ports: 1.21.1, 1.20.1, 1.19.2, 1.16.5, 1.7.10 (session 157) — Tier 2 each, PLANNED, starts after §105

**What exists upstream, measured 2026-12-24** (Mojang manifest, `meta.fabricmc.net`, `meta.quiltmc.org`, Forge
`promotions_slim.json`, NeoForged Maven, Modrinth `version_type=release`):

| band | Java | Fabric + API | Quilt | Forge | NeoForge | config library | files |
|---|---|---|---|---|---|---|---|
| `1.21.1` | 21 | ✅ `0.116.19` | ✅ | `52.1.22` recommended | `21.1.268` | FCAP: Fabric, Forge, NeoForge | 4 |
| `1.20.1` | 17 | ✅ `0.92.13` | ✅ | `47.4.32` recommended | `47.1.106` | FCAP on Fabric; Forge's own spec elsewhere | 4 |
| `1.19.2` | 17 | ✅ `0.77.0` | ✅ | `43.5.0` recommended | ❌ never existed | same | 3 |
| `1.16.5` | 8 | ✅ `0.42.0` | ✅ | `36.2.34` recommended | ❌ never existed | same | 3 |
| `1.7.10` | 8 | ❌ | ❌ | `10.13.4.1614` recommended | ❌ never existed | none: Forge's `Configuration` | 1 |

15 new files, 30 with the 26.x bands. ⚠️ **"Forge, NeoForge, Fabric and Quilt for each version" cannot be met on the last
three:** the first NeoForge was for 1.20.1, and official Fabric and Quilt start at 1.14. AGENTS.md's *no loader is dropped*
means loaders that exist. Legacy Fabric, an unofficial project, does list 1.7.10; it is left out unless the owner wants it.

**What has to be ported.** `common`'s main source is 341 files / 60,058 lines. **221 files / 37,231 lines (62 %) import no
Minecraft class** and should carry over; 120 files / 22,827 lines do, 52 of them mixins and accessors. Then 1,998 lines of
loader code, and the in-game test harness (115 files / 31,094 lines), without which gates 14 and 15 prove nothing.

**Technical decisions (mine):**
- **E1. Order: 1.21.1 → 1.20.1 → 1.19.2 → 1.16.5 → 1.7.10.** Newest first, so each step fixes only what changed since the last
  one and the API gap is never crossed in one jump.
- **E2. The first four are Stonecutter nodes in this tree, on Mojang's official names.** Mojang publishes mappings for all four
  (measured), so source names mostly match `26.x`. The frozen yarn-mapped `mc/1.21.1` branch is a **reference for behaviour**, not
  a base: it is 1.4.0, Fabric only, and across the mapping boundary. It stays frozen as it is.
- **E3. `1.7.10` is its own build in this repo** (`legacy-1.7.10/`): no Mojang mappings, no data packs, tags, components, commands
  API or block states. It compiles `common`'s Minecraft-free source plus a platform layer of its own.
- **E4. Java.** `common` is held to the oldest language level its nodes allow. `1.16.5` and `1.7.10` need Java 8 bytecode from
  source that uses records (37 files), sealed types (8) and pattern matching (41): JvmDowngrader 2.0.1 does this on the finished
  jar, with its helper classes shaded in. Rewriting 200+ files in Java 8 style would make every other band worse.
- **E5. Build tools, each to be proven by its band's first step:** Fabric: `fabric-loom-remap`. Forge / NeoForge 1.21.1:
  ForgeGradle 7 / ModDevGradle, as now. Forge 1.20.1 and 1.19.2: ModDevGradle's `legacyforge` plugin (documented for 1.17 –
  1.20.1). Forge 1.16.5: Architectury Loom (tested by its authors from 1.14.4; ForgeGradle 7 has had 1.16.5 bugs filed).
  1.7.10: RetroFuturaGradle 2.0.10 + UniMixins 0.3.2.
- **E6. A skill or sub-skill whose item does not exist on a version is hidden**, through `SkillAvailability.GATED` as Spears and Maces
  already are: no command, no menu entry, no advancement. Never a dead entry. Each band's wiki row lists what is absent.
- **E7. Exact versions only:** the `1.21.1` jar declares `1.21.1`, not `1.21`. Every declared version costs a proof, and the owner
  named these five.
- **E8. 2.x's clean break applies (ruling 40):** a 1.4.0 player on 1.21.1 starts fresh, the old files set aside and never
  deleted. Say so at the top of the release notes; `1.4.0` stays downloadable.

**Every back-port runs the same steps, with a stop for the owner after each:**
1. **Recon, no product code.** The band's toolchain builds a one-class mod on each loader. The mixin targets, the config ids and gate 16's
   unresolved references are measured against that version's jar. Output: the breakage list, and the skills it lacks.
2. **Compiles, suites green** on the new node, and every existing band still measures *unchanged* (§105 D4).
3. **In a running game:** dev server, gates 3 and 14 on every loader, then gate 15, with scenarios for absent features skipped **by
   name** and counted.
4. **Release proof (R-au: full, this band only), docs, release.**

**What each step is expected to hit** (to be confirmed in its recon, not relied on):

| band | main differences from the band before it |
|---|---|
| `1.21.1` | obfuscated again, so jars are remapped; no Spears; items, blocks and mobs added after 1.21.1 leave the configs |
| `1.20.1` | item data is NBT, not components; Java 17 (no switch patterns); no Maces; loot and enchantments are code, not data; Forge runs on SRG names; NeoForge here is still Forge's code under `net.minecraftforge` |
| `1.19.2` | damage types and registries are the older code form; creative tabs and screens differ |
| `1.16.5` | Java 8; no deepslate or copper; no `#mineable/*` tags, so Super Breaker falls back to its hand list; the lower world height |
| `1.7.10` | everything in E3; metadata ids, no off-hand, no advancements (341 of ours), so no Tridents, Crossbows or Maces. **Closer to a rewrite of the platform layer than a port.** |

**Stop rule.** If 1.7.10's recon shows that less than half the skills can work as they do elsewhere, or that it needs its own copy of
the skill code, stop with the numbers and ask before building it.

**NOT doing:** the versions between these (1.18, 1.19.4, 1.20.4 …); fixes to the frozen `1.21.x` branches; reading 1.x data;
Legacy Fabric; any new feature on an old band that `26.x` does not have.

---

## Closed sections — where `§n` resolves

Every closed section's one-line outcome, the `§n` → archive map and the notes on numbers cited in source comments
are in the [section-101 archive](plans/completed/TODO-multiversion-through-section-101.md) (*The closed-sections
block*). The archive list at the top says which file holds each section's full text. 🔑 **Never renumber a section:** Java sources, scripts and the
archives cite these numbers, and nothing that reads docs reads them. **§34 – §36 never had a heading anywhere.**

---

## Open rows — everything not done, in one place

*Collected by §86 from the closed sections they were raised in. Closed rows move to an archive at each cleanup (the
last eleven to the section-94 archive, §95; the last three to the section-99 archive, §100; one sub-row to the
section-101 archive, §101); only open ones stay here.*

Ruling 39's rows are all closed (2.0.0 shipped, §97). What stays here is open **by nature**: it moves only when
something outside this repo does.

- [ ] **Pre-release pins, each dated at its pin (AGENTS.md *Build matrix*).** Re-check each at every band change.
      **Re-checked 2026-12-02 (§100 M5): nothing to move.** NeoForge's newest for 26.1 / 26.1.1 are still
      `26.1.0.19-beta` / `26.1.1.15-beta`; Forge promotes no `-recommended` for 26.1 / 26.1.1 (`-latest` = the pins);
      Quilt's newest release is still 0.30.2 (newest beta `0.31.0-beta.6`). `InstallationMinimumsMatchPinsTest` now
      fails if a moved pin leaves `wiki/Installation.md`'s minimums table behind.
  - NeoForge `26.1.0.19-beta` / `26.1.1.15-beta`, the 26.1.2 node's floors for 26.1 / 26.1.1 (2026-10-28): NeoForge
    has no release on those lines. Move each to a release if one ships (`maven.neoforged.net` metadata).
  - Forge `62.0.9` / `63.0.2`, the 26.1.2 node's floors: `-latest`, not `-recommended`. Move if Forge promotes a build.
  - NeoForge `26.4.0.34-beta` / `26.4.1.5-beta`, the 26.4.1 node's pins + floors (2026-12-22, R-ao): no release on
    either line. Move each to a release if one ships.
  - Forge `67.0.8` / `68.0.1`, the 26.4.1 node's floors: `-latest`, not `-recommended` (2026-12-22, R-ao).
  - ModMenu `22.0.0-rc.3`, the 26.4.1 node's dev classpath only (2026-12-22): no release for 26.4.
  - **Quilt on the 26.4.1 node (R-an):** not shipped. Comes back when a Quilt Loader **release** provides
    `fabricloader >=0.20.0`; the converse `QuiltFloorTest` fails that day (§103 M2).
  - `quilt_dev_loader_version=0.31.0-beta.4`, the Quilt **dev** run only (2026-10-29, 85.F ruling 7): Quilt
    0.30.1 / 0.30.2's dev mode never runs mcMMO's entrypoint. Move to a release that does, then drop its
    `ReleaseOnlyPinsTest.ALLOWED` entry.
- [ ] **Super Breaker misses 301 of 563 pickaxe-mineable vanilla blocks** (§104 M2 finding, corrected in M3): owner
      chose to fix it in 2.1.1 (R-ar); §104 M3 reads the vanilla tag. Closes when 2.1.1 ships (M4).
- The owner's uncommitted `.gitignore` line (`scratchpad/`) is not ours: never stage it.

---

## The ship gate — on `mc/26.x`, before any push that can release

**A person runs these.** Gate numbers are kept because source comments, scripts and the archives cite them. Every
gate's `--self-test` runs first; **exit 2 is never a pass** (the environment failed and nothing was proven).

🔴 **Gates 3, 14 and 15 are MANDATORY before any push that can release** (AGENTS.md hard rule, §83; gate 15 since
§87.F): on **every loader × every Minecraft version** the jar being released claims, from that band's own checkout,
results recorded here.

| # | gate | on `mc/26.x` |
|---|---|---|
| 1 | build + suites | `./gradlew :<branch>:<node>:build --no-parallel`, one invocation per branch (`common fabric neoforge forge`) × node. ⚠️ `BUILD SUCCESSFUL` is not "the tests ran": read the JUnit XML totals. Compare against the same node's last figure, never across nodes or dates |
| 2 | `mixin-allow-audit.py --check` | Fabric per node (`MCMMO_NODE=<node>`); NeoForge / Forge against the patched jar (`--jar … --root … --drop …`, AGENTS.md; Forge's is the mavenizer's `official/<mc>/recompiled.jar`). Run **before** gate 1. `--check` fails on `MISSING` and `MANUAL` |
| 3 | `boot-check.sh` | the **built jar** on a real server, per loader × version: `MCMMO_NODE=<node> scripts/boot-check.sh [--loader neoforge\|forge\|quilt --loader-version <build>] --probe <probe jar> <jar> <mc>`. With `--probe` it boots twice (persistence). Build Forge with `assemble` (`:jar` writes only `-slim`). `BOOT_CHECK_PORT=<n>` if 25565 is busy |
| 4 | `config-id-audit.py` | the manifest half (`extract-mc-surface.py`) is retired (§94 M3a, gate 16 replaces it; restore from `027a50bdb`). `config-id-audit.py --self-test` then `--check` (the committed `scripts/mc-ids.txt`): both exit 0 on `mc/26.x`, measured 2026-11-04 (§86) |
| 5 | `brew-smoke.sh` | Fabric only; passes **with** its vanilla control failing. `BREW_SMOKE_PORT=<n>` |
| 6 | 🪦 retired (§87.F, ruling 38) | `gameplay-smoke.sh`, Fabric only (carpet). Its 13 phases are gate 15's scenarios. Restore from `d9ba29fa2` |
| 7, 9, 10, 11, 13 | 🪦 retired (R-al) | they kept several live branches in step. Restore from `dee3c01d8` if a second live development branch returns |
| 8 | `ci-watch.sh` | after a push: `ci.yml`'s run for the pushed commit |
| 12 | 🪦 retired (§94 M3a) | `probe-bands.py`. Gate 16 answers its question per jar. Restore from `027a50bdb` |
| 14 | `client-world-check.sh` | the **real game client** creates and joins a **new** world, per loader × version: `--loader fabric\|quilt\|neoforge\|forge --loader-version <build> --probe <probe jar> <jar> [<mc>]`. A game window opens; that is the point. ⚠️ Gradle's exit code is not the verdict: no PASS marker = FAIL |
| 15 | `client-world-check.sh --scenarios` | the in-game feature tests (§87), same flags as 14. **Release:** the **whole** registry (no `--only`) exit 0 on every loader × version the jar claims, and `--control` exit 0 (every scenario failed, as it must) on one cell per loader. `--only` is a stop's own grid, never a release |
| 16 | `jar-linkage-check.py` | every `net/minecraft` / `com/mojang` ref in each node's **release jar** (`build/release/`, `./gradlew releaseJars`) links on **every** Minecraft version that node declares, offline, against Mojang's own client jar + libraries (SHA-1 checked). Self-test runs first and a failure refuses the run; then the plain run (exit 0) and `--control` (the 26.3 jar on 26.1 must not link, exit 0). **Release:** both exit 0 on the jars being released (6 s, offline). Loader packages' patched-in calls are listed as `LOADER-PATCHED`, out of scope (gate 3's persistence step drives them) |
| — | `dev-server-smoke.sh` | rung 3 for any gameplay, data, mixin, config or command change: the **source tree** on the dev server, `--loader <l> --node <node> <checks file>`. Never proves the artifact |

The gate-by-gate history (every way each one was once vacuous, and the reasoning for each caveat) is in the
section-85-M27 archive under *The ship gate*. ⚠️ **Nothing checks that these remedies compose** (Phase 20): a test
run in the shell that hides the bug proves nothing.

---

## Risk register

The pre-§86 register (R1 – R14) is in the section-85-M27 archive; R1, R3 – R7, R13 and R14 closed there, and R8 – R10
retired with the propagation guards (R-al). Open:

| # | Risk | State |
|---|---|---|
| R11 | A release fails and nobody finds out | 🟡 `ci-watch.sh` reports four states, but it is still a person running a command. A real close needs a notification |
| R12 | A skill is inert on a version and nothing says so | 🟡 `SkillAvailability`'s registry-probed `GATED` map + `SkillGatePartitionTest`. The map is hand-maintained; forgetting it is loud. Only `SPEARS` fires on a real version |
| R15 | A wrong per-node pick fails at **runtime**, past every compile and unit test | 🔴 the only guard is booting every version in each jar's range on every loader (gates 3 + 14), which every release proof does |
| R16 | Every tool that picks "the jar" now sees several (per loader, per node, merged) | ⚠️ `mixin-allow-audit.py` already picked the wrong one once, by alphabet. Pass the jar path explicitly |

---

## Standing rules that keep biting

- **All code lands on `mc/26.x`** (AGENTS.md). A frozen band gets a change only when the owner names it, as a
  translation with a `Backport-of: <sha>` trailer, never a bare cherry-pick, and to a `1.21.x` band across the
  yarn mapping boundary.
- **Never pin a comment to the build's Minecraft version.** A dated observation (*"removed in 1.21.11"*) stays true;
  a claim about what this build targets goes false silently on the next node. GitHub #7 was this shape.
- **A guard that has never failed is not known to work.** Every script here carries a `--self-test` or a control, and
  a mutation is seen red before a guard is called done. *"Found nothing"* and *"there is nothing to find"* render
  identically. The vacuity census (`scripts/vacuity-census.py`) reports candidates, never findings.
- **A green gate is not evidence the code RUNS.** §9's five blind spots: a member present but wrong, a mixin bound to
  the wrong live method, a seam turned pass-through (`allow` is an upper bound), a `@Shadow`/`@Accessor` javac never
  checks, a Minecraft name surviving as a string literal. M28 added a sixth: the same source compiled against two
  Mixin APIs writes two annotation shapes, and only one loader's MixinExtras survives the other.
- **Caveat-expiry pass** on every docs change: grep the **symptom**, not the file you edited. One wiki serves every
  band: state the Minecraft version a feature needs, never the version the build targets. Audit the skill roster
  against `PrimarySkillType.values()`, never against the diff.
- **Two agents in ONE working copy:** `git add <path>` stages another session's edits to the same file with no
  warning. Run `git status --short` and `git diff --numstat <your paths>` **immediately before** staging; a modified
  file you did not modify is a **stop, not a merge**. Never `git commit -a`. To tell live editing from residue, read
  the **mtime**, not a diff-size delta. A peer's *"tree is clean"* is a timestamp, not a lock.
- **Line endings:** every text file is LF in every checkout (`.gitattributes` `* text=auto eol=lf`, §99 M4), except
  `*.bat` (CRLF). `scripts/test_gitattributes.py` holds it. MSYS `grep`/`sed` strip the CR they emit; measure bytes
  in Python.
- **One Gradle task per invocation on Windows** for suites (DOS error 1455 when several nodes' test JVMs start at
  once), and `--no-parallel` for node builds.

---

## Deferred (explicitly out of scope)

- **NeoForge / Forge / Quilt on `1.21.x`.** That line is frozen and Fabric only (R-ad). On `26.x` all four ship (§85, done).
- **The `1.20` line and anything older, except `1.20.1`, `1.19.2`, `1.16.5` and `1.7.10`** (R-x, 2026-08-20; the four named by
  R-av, 2026-12-24, §106). ⚠️ Withdrawn on **scope**, not on measured cost:
  no `1.20` cost figure exists in this repo, and none may be written from memory.
- **Snapshot targets.** AGENTS.md *Build matrix*: full releases only, and no declared range that admits a snapshot.
- **Test-suite split by cost** (old Phase 4.4). Trigger: any node's build exceeding ~30 min.
