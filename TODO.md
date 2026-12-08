# Multi-Version Support — Development TODO

**Scope (§85, owner 2026-10-27):** **one development branch, `mc/26.x`**, a Stonecutter build with nodes `26.1.2`
(ships `26.1` – `26.1.2`), `26.2` and `26.3`, on **Fabric, Quilt, NeoForge and Forge**. Every other branch is
**frozen**: kept, its release still downloadable, no fixes or back-ports unless the owner names one (R-ad, R-al).
`1.21.x` stays Fabric only. The `1.20` line is out of scope on **scope grounds, never measured** (R-x).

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
| `mc/26.x` | `26.1` – `26.3` | `v2.0.0+26.1-26.3` (Latest) |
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

---

## Status: 2.0.0 shipped; maintenance (§100 and §101, session 152; §100 is in the section-101 archive)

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
  - `quilt_dev_loader_version=0.31.0-beta.4`, the Quilt **dev** run only (2026-10-29, 85.F ruling 7): Quilt
    0.30.1 / 0.30.2's dev mode never runs mcMMO's entrypoint. Move to a release that does, then drop its
    `ReleaseOnlyPinsTest.ALLOWED` entry.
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
- **The whole `1.20` line, and anything older** (R-x, 2026-08-20). ⚠️ Withdrawn on **scope**, not on measured cost:
  no `1.20` cost figure exists in this repo, and none may be written from memory.
- **Snapshot targets.** AGENTS.md *Build matrix*: full releases only, and no declared range that admits a snapshot.
- **Test-suite split by cost** (old Phase 4.4). Trigger: any node's build exceeding ~30 min.
