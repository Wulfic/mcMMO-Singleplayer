# Multi-Version Support — Development TODO

**Scope (§85, owner 2026-10-27):** **one development branch, `mc/26.x`**, a Stonecutter build with nodes `26.1.2`
(ships `26.1` – `26.1.2`), `26.2` and `26.3`, on **Fabric, Quilt, NeoForge and Forge**. Every other branch is
**frozen**: kept, its release still downloadable, no fixes or back-ports unless the owner names one (R-ad, R-al).
`1.21.x` stays Fabric only. The `1.20` line is out of scope on **scope grounds, never measured** (R-x).

**Strategy:** the CTCL layout (R-ae). `master` ends as **docs only**, no code and no tooling (85.K, §99; owner s147). A new
Minecraft version joins `mc/26.x` as a Stonecutter node once its full suite passes and it boots. A new band branch
only for a major code change. Jars: **one per Minecraft line, each carrying every loader** (R-af revised, 85.I).
AGENTS.md *Multi-version discipline* is the binding text; this file tracks the work.

> **Archives — ELEVEN files.** They hold the evidence this file summarises. **Do not re-derive a number that lives in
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

---

## 🔴 WHERE THIS STANDS RIGHT NOW — read before touching anything

🔑 **This block carries COMMANDS, not values.** Its earlier editions went stale five times, each time because the
commit that changed a status never updated the sentence stating it (§82). The newest dated status is the top
*RESULT* line in the newest open section (*What's left before 2.0* names it), and `.agent/memory/state.md` in this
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
- **R-n** `.agent/` is not committed · **R-x** no `1.20` line · **R-c / P2-a…e** the platform seal · **R-d** the
  playtest's build (ruled before R-ae; which branch it uses now is asked when the playtest happens) · **P16-1** a `--check` is read-only.
- **Push hold (owner, session 26):** no push unless the owner says so, or a live test needs it.
- 🔴 **Ruling 39 (owner, session 103, 2026-11-15):** *"everything in the todo list needs to be completed, and when
  released it will move to version 2.0"*. **No release until every open row and every section here is done**, §88
  included. The first `mc/26.x` release is **`2.0.0`**, not 1.6.0. Order: *The road to 2.0* (§90).
- 🔴 **Ruling 40 (owner, session 103): 2.0 is a CLEAN BREAK** (asked with "data carries over" recommended; owner chose
  the clean break). 2.0 does not read 1.5.2 player profiles or configs. The 1.x migration code (MovedPath, Retunes,
  the YAML → `settings.toml` seed, legacy profile keys) is deleted, and players start fresh. How the 1.x files are
  handled (set aside, never deleted) is §90.A.
- **Ruling 41 (owner, session 103):** re-document comment-free config files once (my rec). **Superseded by ruling
  40**: 1.x files are set aside, and 2.0 writes every file fresh with its comments, so there is nothing to
  re-document. No code.

---

## What's left before 2.0 (ruling 39: everything here ships first; the first `mc/26.x` release is `2.0.0`)

*Rewritten by §91 from §90's* The road to 2.0 *(verbatim in the section-90 archive), and by §95. Each item's detail
is in the section or open row it names. Update this list in the commit that changes a status.*

1. ✅ **§90**, the clean break + the comment-keeping writer (session 105).
2. ✅ **§88, the owner's feature requests**: 88.A – 88.E (sessions 106 – 123; owner accepted C.7, session 124).
3. **Open rows I can close.** §92 and §94 closed every row they could (sessions 125 – 130). Still open (*Open rows*
   below): ✅ gate 15 `fishing.ice_fishing` INCONCLUSIVE, fixed by §96 (session 142); the pre-release pins
   (open by nature, re-checked at every band change); the 85.M jar names (§95 M2 writes them); the `Latest` badge
   (verified at 85.J).
4. ✅ **The live play-test and the Forge report** (§92 M2, session 126): the play-test done by me in the real client;
   the Forge report not filed (owner, session 126: *"skip reporting it to them"*).
5. ✅ **Multi-language support** (§93, sessions 127 – 140): 20 languages + English, in the player's own language.
6. **85.J release:** CTCL's `release.py` + `ci.yml`, `mod_version=2.0.0`, tag `v2.0.0+26.1-26.3`, release notes that
   lead with the clean break, the jar-name docs (moved up from 85.M). Then the full release proof (gates 3, 14, 15 on
   every loader × version, plus control), recorded here. **Push on the owner's go only.** ✅ Pipeline (§97 M1),
   dry push (M2a) and the full release proof (M2b + the `respawn.session` harness fix, M2c; session 145) are done:
   every gate exit 0, recorded in §97. ⬜ The release push (M3), on the owner's go. 🔴 **§98 (session 146):** the
   proven jars do not start on NeoForge 26.3.0.118 (inside their range); fixed (M1); owner s147 scoped the re-proof to a launch check per loader
   (§98 M2, all exit 0) and called the push.
7. ✅ **85.K** (`master` stripped to **docs only**, owner s147; plan = §99; pushed `e5ab51a6e`, session 149), ✅ **85.L**
   (the three superseded `26.x` per-line releases deleted after a verified backup, tags kept; session 150, §99),
   **85.M** (docs per loader), after the release is published and read back.

---

## §8.3, §9, §22 – §84, and §85's finished milestones — closed, and where the reasoning lives

**The rest of §88 (88.C's design, C.6, C.7), §91, §92, §93, §94 and the closed open rows are in the section-94 archive
(moved by §95).**
**§85's 2026-10-27 rulings and plan block, the rest of §87, §88's request table and finished stops, §89 and §90 are
in the section-90 archive (moved by §91).**
**85.I (M28 – M29), §86, and §87's finished stops are in the section-87-E7a-2 archive (moved by §89).**
**§9, §82 – §84 and §85's milestones 85.A – M27 are in the section-85-M27 archive (moved by §86).**
The rest, in **five** older archives:
[TODO-multiversion-through-section-33.md](plans/completed/TODO-multiversion-through-section-33.md)
holds §8.3 and §22 – §33 (verbatim at `d5fb36dbf`), and
[TODO-multiversion-through-section-47.md](plans/completed/TODO-multiversion-through-section-47.md)
holds §37 – §47 (verbatim at `ee57abdec`, moved by §48), and
[TODO-multiversion-through-section-61.md](plans/completed/TODO-multiversion-through-section-61.md)
holds §48 – §61 (verbatim at `11708ca06`, moved by §62), and
[TODO-multiversion-through-section-64.md](plans/completed/TODO-multiversion-through-section-64.md)
holds §62 – §64 (verbatim at `c1a07f64d`, moved by §65), and
[TODO-multiversion-through-section-81.md](plans/completed/TODO-multiversion-through-section-81.md)
holds §65 – §81 (verbatim at `0626fe8e0`, moved by §82 below).

🔑 **How to resolve a `§n` reference with no heading in this file:** §88's own header, 88.C's design (C-D1 – C-D8),
C.6a / C.6b and C.7, §91, §92's M1 / M2, §93's L1 – L8b and §94's M1 – M3 are in the section-94 archive; §87's 87.E0 – 87.F, §89, §90, 88.A / 88.B / 88.D / 88.E
and 88.C's C.1 – C.5 are in the section-90 archive; 85.I's M28 / M29, §86, and §87's 87.A – 87.D3
and 87.E1 – 87.E7a-2 headings (source comments cite these hundreds of times) are in the section-87-E7a-2 archive;
§9, §82 – §84 and §85's 85.A – M27 headings are in the section-85-M27 archive; §65 – §81 are in the
section-81 archive; §62 – §64 are in the
section-64 archive; §48 – §61 are in the
section-61 archive; §37 – §47 are in the
section-47 archive; §8.3 and §22 – §33 are in the section-33 archive; anything numbered lower
(§10.7, §21.6, the Pass-1 `item N` numbers cited in source comments) is in
`TODO-multiversion-through-phase-21.md`. Nothing has been deleted — only moved.
⚠️ **§34, §35 and §36 never had a heading in any file.** They were worked; their outcomes were
recorded in §9's table and 9.3's checklist above and nowhere else. A `§35` reference resolves to
those rows — and to `.agent/memory/`, which is not committed (R-n) and so does not exist in a fresh
clone.
🔑 **Source comments cite these numbers — 71 of them, across 11 files, counted 2026-09-10.**
The section-61 archive carries the bulk: §52 is named 18 times, §60 14, §61 12, §50 11, §51 5.
`config-id-audit.py`, `brew-smoke.sh`, `rename-to-official.py`, `extract-mc-ids.py`,
`version-sweep.sh`, `gameplay-smoke.sh`, `boot-check.sh`, `gameplay_smoke_scenario.py`,
`ConfigYamlBonusDropsTest`, `ConfigIdManifestTest` and `CombatMultiplierCoverageTest` are the
eleven. From the older archives: `CompilerErrorCapTest` names *TODO.md 44.2*;
`MockitoAgentPreinstalledTest` names *45.1* and *45.3*; `BandVersionLabelTest` names *Phase 13* and
*Phase 10*. Every one of them now resolves through an archive. **Do not renumber a section to tidy
this file** — the reference is in Java source that no doc pass reads.

| § | what it was | outcome |
|---|---|---|
| **8.3** | `mc/1.21.1`, the last `1.21.x` band | ✅ SHIPPED `mc1.21.1-v1.2.0`. Re-scoped by R-m′ — nothing ships disabled |
| **22** | the `1.20` line | 🚫 **WITHDRAWN (R-x)** before any of it was built. 22.1 (the `MACES` gate) had already shipped and stays |
| **23** | back-port §22.1, ship `v1.2.0` | ✅ seven releases at `v1.2.0`. Exposed **R-w′** — `mod_version` fell between two cross-branch guards |
| **24** | docs join the identity guard (R-y) | ✅ gate 10, 24 → 44 paths (**48 since §37**). Its **first run** found `master` + 5 bands serving a wiki claim false on `mc/1.21.1` — and the **band** was right |
| **25** | is the yarn→official table derivable? | ✅ yes — 100% of 1,389 symbols. 9.1's premise was measured **false**: yarn's `official` column is the *obfuscated* name |
| **26** | gate-10 sweep for the new script | ✅ all seven branches. 🔑 `drift-audit.py --master master` **prefers remote refs** — a pre-push run grades stale bands and prints `No drift` |
| **27** | the `26.x` toolchain, measured | ✅ builds on the **existing** Loom; `master` pinned to `26.2`. Java 25 collides with gate 10 → **R-aa** |
| **28** | drive the 33 ambiguous records to 0 | ✅ **33 → 4**, all truncated mixin selectors no tool will ever fix. 🔑 one record needs **two** mojmap names, so a name→name table is wrong — **drive the rename by CALL SITES** |
| **29** | the compiler-driven rename script | ✅ 2,643 → 126 errors. 🔑 the compiler loop is **necessary but not sufficient** — blind spot 1 above |
| **30** | apply the rename to `master`'s `src/` | ✅ 2,639 → **56**. The collision audit was under-reporting **52×** in its default mode (13th vacuous-guard sighting) |
| **31** | the genuine `26.x` API delta | ✅ main **and** test tree to 0. Then found **54 of 61 injectors dead** — *the mod compiled and did nothing* |
| **32** | re-derive every injector target | ✅ `--check` **passes**, `ZERO 54 → 0`, `OK 6 → 60`. Found blind spots 2, 3 and 4 |
| **33** | the first real suite on `26.2` | ✅ **186 red → 1**, 1,852 executed. Found blind spot 5; the last red is the deferred docs row |
| **34 – 36** | boot `26.2`; the manifest under official names | ✅ **No section was ever written for these three.** The outcomes are 9.3's and 9.5's rows above: `boot-check.sh` green on `26.2`, `mc-surface.txt` regenerated **1415 yarn → 1433 official**, nested-type spelling normalised at the import step (dotted rows **3 → 0**). 🔑 The `26.2` boot found that Loom registers **no `remapJar`** on `26.x` — a per-band build-graph difference no gate here looks at |
| **37** | the owed gate-10/11 sweep | ✅ gates 9, 10 and 11 exit 0 at `--local`. 🔑 Mockito had to move: `5.14.2` carries Byte Buddy `1.15.4`, which rejects **class file 69 (Java 25)** outright, so every mocking test threw on the `26.x` toolchain. Its `gradle.properties` half was split out as commit B and deferred to §41 |
| **38** | 9.3's tooling half — the scripts speak official names | ✅ `probe-bands.py` and `javap-mc.sh` resolve through the new shared `scripts/loomjar.py`, with a cross-naming refusal and a `--self-test` each. 🔑 `javap-mc.sh` had been serving a **wrong answer on `1.21.11` since §33** under a confident banner — `sort \| head -1` picked the mojmap jar over the yarn one |
| **39** | all four non-beta `26.x` releases, probed | ✅ the `26.1.x` line is **ONE band**: the three versions differ on **0 of 1424** records, so the declared 16-version scope needed exactly one more branch. 🔑 The jars were verified **before** the probe ran, not after |
| **40** | gate 7 was permanently red — how? (R-ab) | ✅ `scripts/drift-waivers.txt`, excusing the eleven un-propagatable `26.x` rename commits and **nothing else**, locked to a `cutoff:` sha so it can never cover anything newer. 🔑 Its own self-test was **vacuous in two ways** on the first pass |
| **41** | the R-aa bundle | ✅ one change per branch, all eight: the per-band `java_version` key (`release.yml` no longer pins `'21'`), the `mod_version` bump, §37's commit B (`mockito_version=5.23.0`) and the docs pass — bundled because each alone touches `gradle.properties` and fires a release run R-t refuses |
| **42** | cut `mc/26.1.2` | ✅ **the declared 16-version scope closed at nine branches.** 🔑 The cut tripped gate 9 immediately — the guard earning its keep — and an injector on the new band **compiled perfectly and bound to nothing** |
| **43** | the live harness on the new band, then THE PUSH | ✅ nine branches pushed, nine green runs, **nine releases at `v1.3.0`**. 🔑 Live evidence goes **before** a push, not after it. ⚠️ `BAND_COUNT` is **8, not 9** — `--require-bands` counts `mc/**` only and `master` lives outside that namespace |
| **44** | lift javac's 100-error cap | ✅ `-Xmaxerrs=10000` on all nine; the cap had reported **100 of 150 real errors under the same exit code**, which turned two sizings into guesses. Guarded by `CompilerErrorCapTest`, which reads the **resolved `compileJava` args**, not `build.gradle`'s text. ✅ **pushed and released at `v1.3.1`** (§49) |
| **45** | R14 — stop Mockito self-attaching | ✅ the agent is installed at VM start via `-javaagent` on all nine, and the self-attach warning is absent from all 166 result files. 🔑 The remedy recorded in the risk register was **wrong**: `-XX:+EnableDynamicAgentLoading` is compared against a warning string and never reaches the self-attaching call — it silences the tell and leaves the race running. ✅ **pushed and released at `v1.3.1`** (§49) |
| **46** | `SPAWN_ITEM_USE` gets harness coverage | ✅ `combat-spawn-egg-control` drives a real `mooshroom_spawn_egg` through carpet's `use once`, green on `26.2`, both mutations red. The recorded 08-19 verdict — *"carpet's `use once` will not place a spawn egg"* — was **false**, and its recorded fallback would have covered a **different** origin constant while reporting this gap closed |
| **47** | `DISPENSER` gets harness coverage | ✅ `combat-dispenser-control` fires a real `sniffer_spawn_egg` from a real dispenser on a redstone rising edge: **36 passed / 0 / 0** on `26.2`, three mutations red. **All three `PLAYER_PLACED` origins now have live coverage — `COMMAND`, `SPAWN_ITEM_USE`, `DISPENSER` — and there is no fourth** |
| **48** | the fourth archive — the last TODO cleanup | ✅ §37 – §47 moved out; the file went 2,619 → ~700 lines. Found **four** false claims, **all four in the first 135 lines**. 🔑 Its sentence for the shape is still the best one: *a status sentence is never updated by the commit that changes the status, because nothing reads it* |
| **49** | the `mod_version` bump that releases §44 – §48 | ✅ `1.3.1-SNAPSHOT` on all nine, nine green release runs, nine `v1.3.1` releases. 🔑 §44's **push had SUCCEEDED — only the release was refused**, and from a clean `git status` those two look identical |
| **50** | `config.yml` joins the config-id gate | ✅ **two live defects**: `Block_Of_Amethyst` (not a registry id on **any** version, while `experience.yml` paid it 500 XP) and a `Chain` with no `Iron_Chain` beside it (chains lost their bonus roll on the four newest bands). 🔑 `config.yml` was in **neither half** of the gate, and the carried row naming one defect was a **lower bound, never a count** |
| **51** | the collision review list, filtered on the RECEIVER TYPE | ✅ the audit had been under-reporting **52×** in its default mode — the 13th vacuous-guard sighting |
| **52** | entity ids join the config-id gate — the KIND that was never in it | ✅ **six defects, two of them severe**: `Vex` and `Creaking` paid **zero** combat XP (an ABSENT row, which no id audit can see) and `Snow_Golem`'s deliberate `0.0` was inert under the Bukkit spelling. 🔑 The carried row that raised this named `advanced.yml` — the **wrong file**; the real gap was a whole **KIND**, 138 entity-keyed rows never audited on any branch |
| **53** | the TYPE-AGNOSTIC call site | ✅ 18 sites read, **zero** defects, and the instrument lands on the historical line rather than on a hypothesis |
| **54** | R13, the general overload-rebind shape | ✅ **R13 CLOSED** — and the planned instrument **could not have worked**. The replacement answers R13 at **zero** cost |
| **55** | the roster gate for `coreskills.yml` and `sounds.yml` | ✅ 2 dead `hidden.yml` knobs deleted, 5 guards added. 🔑 The gate is **roster-keyed, not id-keyed** — the carried row had named the wrong gate — and the **14th** vacuous test caught here was the **mutation harness itself** |
| **56** | the four pieces the owner picked over the push | ✅ 56.1 – 56.4 shipped; **56.5 measured, then DECLINED** (and the recorded reason for declining was itself false — `sound_event` is in the same registry dump; three sessions mis-estimated it, each reading a different part). Ship gate **12** came out of 56.4. 🔴 **56.3's gate-5 row — *"the eight bands still have no recorded run"* — is FALSE as of §59/§60**; the archive preserves the stale wording, **this row is the correction** |
| **57** | the fork race that stopped `mc/26.1.2` releasing | ✅ `fabric.modsFolder`, not a repo-root `mkdir`. One band of nine had been **silently a release behind** while every gate read green. 🔑 The **17th** vacuous assertion found in this repo was **mine, in this section's own new guard** |
| **58** | every kind is MAPPED; none proven CROSS-CHECKED | ✅ and 58.1 found the same shape one layer along: a **missing kind section round-trips as a FALSE ZERO**, which reads exactly like a clean audit |
| **59** | gates 3/5/6 across the bands, against the SHIPPED artifact | ✅ nine bands × three gates, **zero defects**. 🔑 `gameplay-smoke.sh`'s CONTROL mode **INVERTS its exit code**, and **seven declared versions across five bands had never been booted by anything** — §56.4's defect turning up in three more instruments |
| **60** | the range gap — the seven never-booted versions | ✅ **all 16 declared versions** boot, brew and play. 🔑 Three harnesses, one blind spot, **one cause**: the fabric-api cache always hits for a band's **primary**, so no other path had ever been exercised. ⚠️ **Read WHY a control failed, never merely that it failed** — a vacuous control passes for the wrong reason |
| **61** | one command for the declared range | ✅ `scripts/version-sweep.sh`, propagated to all eight bands (61.7 — 48/48 trailers, **master-empty control returned 0**, gate 7 clean, gate 10 at 51 shared paths). 🔑 **A busy 25565 made all three gates say THE MOD IS BAD**, and gate 5's `both` mode printed a **false ✅ about a server that never started**. The sweep's one red was the **harness, twice over** |
| **62** | the fifth archive — the last TODO cleanup | ✅ §48 – §61 moved out; **3,654 → 1,106 lines**. Found **six** false claims, **five in the first 143 lines** — and the `v1.3.1` row had already been corrected once. 🔑 **Two guards it wrote were themselves wrong and BOTH FAILED CLOSED**, which is why they were cheap: `must_replace` refused at 2 occurrences, and a post-condition fired on §62's own *“what was false”* table. **Anchor a staleness check on the HEADING LINE, never on the substring** |
| **63** | the `v2.2.050` tags, and a floor that rotted | ✅ provenance settled and six tags deleted: `2.2.050` **was** this repo's `mod_version` until R-s, and they sat on ordinary commits because the tag **MOVED** — force-deleted and re-pushed every push for a month. 🔑 **`git tag --list` errs in BOTH directions at once** (six the remote lacked, one it had); `git ls-remote --tags` is the instrument. **A row naming N is a lower bound, never a count** — 6 measured as 62. Its stale drift floor was **un-numbered, not re-numbered** |
| **64** | three code items: the Loom id, the skill gate, the band floor | ✅ all three shipped and propagated. **64.1** measured `build.gradle:2` from Loom's own bytecode — bare vs qualified id is a **REQUIRED per-band difference** which, *when this row was written*, **NO gate watched**; unifying it ships seven bands unremapped with every gate green. ✅ **A gate watches it now — §78's `build-gradle-identity-audit.py` (gate 13), which declares that line as its first rule.** **64.2** closed R12 residual 1 (`UNGATED` + a partition guard over an **injected** universe) and **caught `WOODCUTTING` on its first run — 26 constants, not 25**: the last one, which every comma-anchored grep drops. **64.3** replaced four hand-kept `--require-bands` floors with `scripts/expected-bands.txt`, a **set** rather than a count. 🔑 A cross-session review found **three defects no gate caught**, the best a **tautological self-test case inside the guard written to close exactly that class** |
| **65** | the sixth archive — §62 – §64 out | ✅ moved out, and two claims falsified by measuring them. 🔑 **A stale count hid inside a TRUE sentence** — *"the eleven gates"* survived every caveat pass because the claim around it stayed true and only the number rotted. ⚠️ Its CRLF census had to be **binary**: MSYS `grep`/`sed`/`awk` strip the trailing CR they emit and report LF about a CRLF file |
| **66** | the CR-strip hazard — the guard that was never there | ✅ closes the `gameplay-smoke.sh:466` carried row. A **latent hazard, not a defect** — the code was correct; nothing would have noticed it stopping. 🔑 **A guard reading an UNDECLARED file gets a CACHED PASS**, and it takes a **two-step** experiment to see — one line in `build.gradle` was all that stood between this guard and decoration. ⚠️ **The mutation harness lied twice**: with no control and no exit-code check it cannot tell *"vacuous guard"* from *"I never ran it"* |
| **67** | the release — `v1.4.0` on all nine | ✅ the **44-commit** push hold lifted; all nine at `ahead=0 behind=0`, `v1.4.0` published, the declared 16-version scope downloadable. 🔑 **"push" and "release" are different questions.** A **null YAML key** had silently killed the weekly drift audit, and **gate 10 was GREEN on nine broken copies** — identity proves the copies match, never that the file works |
| **68** | the GitHub issue queue, pulled 2026-09-21 *(with **68.P** the plan + four rulings, **68.A** the code)* | ✅ all five (#14, #15, #16, #17, #19) fixed and propagated — read the closure honestly: **9 shipped, 1 won't-fix** (17.9 declined), not *"10 done"*. 🔑 **"Fixed" and "closed" are different states**: closes were held to push time, because a closed issue whose fix sits in an unpushed commit is a lie to the reporter. ⚠️ **§68.P is headed ⬜ OPEN in the archive while every phase inside it is DONE or CANCELLED** — corrected **four** times, each time by the section that superseded it and never by itself. Phase E (`master` docs-only) is 🚫 **CANCELLED, not deferred** (§71 ruling 3, incompatible with R-a) |
| **69** | the topology change — MC 26.3, then the six-band archive | ✅ Phases C and D. `mc/26.2` cut, `master` → `26.3`, and the six `1.21.x` bands below `1.21.11` **ARCHIVED, NOT DELETED**: branches and published `v1.4.0` releases stay, propagation stops. `scripts/expected-bands.txt` grew an `[archived]` section and every guard subtracts it **by exact name, never a glob** — an over-matching filter would leave all four guards comparing zero branches and printing green. 🔑 Three defects were found in the phase's **own verification**; **a RED result proves nothing until the HARNESS is checked**. 🔑 **A session-scoped hold must be RE-ASKED, not inherited** |
| **70** | the stale-checkbox pass | ✅ **six** rows this list got wrong about itself; no code shipped, and that is the point — a list that is wrong about its own state is what the next session reads to decide what to build. 🔑 A header and its **own checkbox** disagreed for a day, and the decisive correction came from **asking**. ⚠️ `cleanTest test` does **NOT** defeat the build cache |
| **71** | six rulings executed | ✅ the one-blob `TODO.md` invariant **retired explicitly**, 16.1 declined, Block Cracker gated. 🔑 **Asking beat auditing for the second session running** — #19's question contained a **false premise**, and the carried suspicion pointed *away* from the real defect |
| **72** | the five rank-less sub-skills | ✅ the dead `skillranks.yml` entries deleted (Mob Mastery precedent), and the vacuous guard re-pointed as a **biconditional** — it reddens when it runs out of things to check. 🔑 **`numRanks = 0` means a sub-skill can NEVER be level-gated**: its entry is parsed, validated and **never read**. **Vacuity #17, written by the pass that was closing a vacuity.** The mutation harness caught its **own** bug rather than scoring it a survival |
| **73** | GitHub #14 — the multiplayer client crash | ✅ fixed statically at `a790720a6`, **without the crash log that was asked for and never arrived**. 🔑 **The clue was what the report did NOT say** — a *joining* client had no configs. ⚠️ The mutation harness scored two catchable mutations **SURVIVED**, off a **stale XML** |
| **74** | the vacuous-guard census — stop finding them ONE AT A TIME | ✅ `scripts/vacuity-census.py`, four shapes, reporting candidates and never findings. **It found FIVE defects in ITSELF first**, and shape A3 shipped reporting ZERO where the zero was a broken detector. 🔑 **A detector reporting ZERO is indistinguishable from a clean codebase** — hence the two-sided `--self-test` that a real run REFUSES to proceed without. 🔑 **A guard can SURVIVE a mutation because a SECOND guard masks it.** Phase 5 explicitly **NOT reached** |
| **75** | §74's Phase 5 — are the SELF-TESTS themselves falsifiable? | ✅ **18 floored on what RAN.** 🔑 **A printed count is not a floor** — three self-tests printed the number **ZERO** in their own PASS line and exited 0. 🔑 **A floor over the DECLARED list is BLIND to a loop that never executed**: `len(CASES)` counts the list, never the iterations. ⚠️ **A mutation at the wrong SCOPE is a DIFFERENT mutation** — rebinding inside a function shadows the global, and reading that properly turned 20 raw survivors into **18 genuine** |
| **76** | the uncounted `check()` family | ✅ **8 scripts floored.** §75's defect one level up: roughly 400 straight-line `check()` lines, **immune to the collection shape — and immune is not safe.** Delete any one of them and nothing anywhere goes red; `0 checks, 0 failed` exits 0 and reads as a pass |
| **77** | §74's two carried items | ✅ both closed. 🔑 **One mixin was switched off and the ENTIRE suite could not tell** — `defaultRequire=1` only fires on an injection Mixin **TRIES** to apply, and an **undeclared** mixin is never tried. 🔑 A static **warmed by a sibling test class** hid a config read. 🔑 **A test can be UNFALSIFIABLE because the fork dies before it LOADS** — exit 1 with **zero** JUnit XML is not a catch |
| **78** | the mixed waiver — `build.gradle` sits in the seam | ✅ **ship gate 13**, `build-gradle-identity-audit.py`, failing closed by construction. 🔴 **`Backport-not-needed:` is COMMIT-SCOPED** and cannot say *"half of this commit should propagate"* — `d6761338c` bundled a version-agnostic `build.gradle` change into the 26.3 conversion and waived both halves. **The instrument is FILE STATE, not the commit.** ⚠️ The general hazard stays OPEN: no detector sees a mixed commit |
| **79** | gates 2 and 12 re-scoped | ✅ both `--self-test`s now exercise the **GATE**, not a borrowed helper. 🔑 **Mis-scoped is not vacuous** — both passed every bar §75 and §76 set and **neither invoked its own core**, because no guard here had thought to ask *"fail at WHAT?"* |
| **80** | THE PUSH — `v1.5.0` to every live band | ✅ the **thirteen-session** push hold LIFTED. ⚠️ It lifted **conditionally**, and the owner's two answers **conflicted**; the condition (*"if there is no more java code to produce for the actual mod"*) was **MEASURED**, not resolved by taking the later sentence |
| **81** | `/mcstats <skill> keep` floods chat | ✅ one line per **block** and per **HIT** became one summary line per 5s; **`v1.5.1` shipped to all four live bands**. 🔴🔴 **The mutation harness LIED FIRST** — its regex scored **five real catches as SURVIVORS**, because a **passing `<testcase/>` is SELF-CLOSING**; the control read correctly, which is exactly what made it invisible. 🔴 **The `Latest` badge race fired AGAIN — twice now — and gave the badge to the OLDEST band.** A symptom fixed twice is a cause that must be fixed. 🔑 **Two guards producing one outcome MASK each other**: both read as covered while either can be deleted silently, and one **was** deleted, not tested. ⚠️ A PVE gain of `0f` arrives as **+51.0** — the early-game boost is a **flat** top-up, so a zero-total guard tested that way never sees the guard |
| **9** | the `26.x` band: the yarn → official rename, the API delta, the first suite | ✅ shipped on `master` and `mc/26.1.2`. Its *five blind spots* table (every one read GREEN on every gate) and the 9.3 tooling checklist are in the section-85-M27 archive. **Read the blind spots before writing a guard** |
| **82** | the seventh archive + the memory compaction | ✅ §65 – §81 moved out, `.agent/memory/` 900 KB → 254 KB. 🔑 **A status row cannot count the commit it is written in** |
| **83** | GitHub #20: `26.3` could not create or join a world | ✅ fixed, and the **launch-the-game hard rule** (AGENTS.md) came out of it: gates 3 + 14 exit 0 on every band being released. `boot-check.sh`'s ERROR count had been vacuous until then |
| **84** | ship `v1.5.2` to the four live bands | ✅ 10 releases, 0 drafts, `Latest` on `mc26.3-v1.5.2` by push ORDER (bands first, `master` after they published), not by a cause fix |
| **85.A – C** | freeze `1.21.11`; `dev-server-smoke.sh`; measure the 26.x differences | ✅ 85.C's stop rule picked one jar with adapters, and the **owner chose one jar per Minecraft line** (R-af revised) |
| **85.D** (M1 – M3, M5) | `mc/26.x` on Stonecutter, nodes 26.1.2 / 26.2 / 26.3 | ✅ each node's suite and jar equal to its old branch's. R-al retired the propagation guards; `depends.minecraft` became an exact release array; `ReleaseOnlyPinsTest` |
| **85.E** (M6 – M10) | split into `common` + `fabric`, rename to `com.gmail.nossr50.mc` | ✅ the `LoaderEvents` seam, `LoaderFreeTest`, scripts made node-aware. Gates 4 and 12 suspended until 85.J |
| **85.G** (M11 – M14) | NeoForge | ✅ built jar boots + forward probe on all five versions (incl. two betas), real NeoForge client x5. 🔴 MixinExtras 0.5.3 crash, "fixed" by nesting 0.5.5; M28 found the real cause |
| **85.F** (M15 – M19) | Quilt | ✅ Quilt 0.30.x runs the Fabric jar: dev run, gate 3 x5, real clients x5 (+ Fabric x5). 🔴 0.30.x dev mode silently never runs mcMMO's entrypoint, hence the dated dev beta pin |
| **85.H** (M20 – M23) | Forge | ✅ gate 3 + forward probe x5 (62 – 66), persistence over two boots, real Forge client x5. 🔴 a jar with no `pack.mcmeta` parks Forge's client on its warnings screen |
| **R-am** (M24 – M27) | the menu settings as one `ModConfigSpec` on four loaders | ✅ FCAP's screen on Fabric/Quilt, our own on NeoForge and Forge, gate 14 flips Mining through each. Fabric/Quilt persistence probe; the mixin audit's `/*/` lexer bug fixed |
| **85.I** (M28 – M29) | one release jar per Minecraft line, every loader inside | ✅ `releaseJars` writes `mcmmo-<v>+<range>-Fabric-Quilt-Forge-NeoForge.jar` ×3, verified before the move; gates 3 `--probe` + 14 exit 0 on all 21 loader × version cells from the release jars. 🔑 the Forge-only class differences and both earlier MixinExtras crashes had ONE cause: sponge-mixin 0.17.4 writes `at` / `slice` as ARRAYS. Fixed by a 0.17.3 compile pin + `MixinAnnotationShapeTest`, and no nested MixinExtras on NeoForge / Forge |
| **86** | the eighth archive | ✅ `TODO.md` 5,847 → ~780 lines; the header rewritten for `mc/26.x` (commands, not values); one *Open rows* list |
| **87.A – B** (sessions 67 – 68) | gate 15: measure + plan, then the harness and Mining on all 21 cells | ✅ one loader-free scenario suite in `common`'s `clientSmoke`, driven by the real joined player; `RollDraw` is the one chance seam it pins. Mining: XP on all 100 config blocks, bonus drops against vanilla's range, control ×4 0, mutations red as predicted. 🔑 Fabric's `UseEntityCallback` fires only in the packet handler, so every action is a real client packet |
| **87.C1 – C7** (69 – 79) | every skill's main XP path | ✅ all 26 skills on 21 cells. Fixed on the way: the gathering tool rule (legacy), cactus pays what falls, water plants paid Swimming, NeoForge dropped every mcMMO damage change (`getDamageAfterMagicAbsorb`), placed / spawner creatures pay no Taming XP, a ghastling raise pays its placer, Salvage inert before Scrap Collector, 🔴 mcMMO's ingredients could never be placed in a brewing stand, `TALL_GRASS` → `FERN` and the lingering wind-charging potion (with config migrations). Not ours: Forge 26.1.x dupes shears (Open rows) |
| **87.D1 – D3** (80 – 82) | the 11 super abilities with behaviour | ✅ legacy splinter damage, copper weapons = AoE tier 2, Aquaman's buffs last the ability's length. The five placeholders went to §88.E (ruling 12) |
| **87.E1 – E7a-2** (83 – 93) | sub-skills, stop by stop from 87.E0's inventory | ✅ 85 of 111 proven in game (inventory in §87). Daze hidden as PvP-only, Master Chef gated at rank 1, Fishing's draws through `RollDraw`, milking rolls Bountiful Harvest, Flying's Fleet Footed + Glide no longer compound into unbounded speed, Holy Hound on its own rank, Gore rolls, 🔴 Call of the Wild summons were saved into the world as permanent pets, NeoForge's `neoforge:poison`, Rupture explodes at its end, a turtle shell is armour (`turtle_helmet`) |
| **87.E7a-3 – E9** (94 – 97) | the remaining sub-skills, code first (R1 – R4) | ✅ every `MaterialMapStore` id a real vanilla id (Super Breaker readies on the blocks upstream meant), Trick Shot ricochets, Hylian Luck's graded chances (ruling 37), Green Thumb replants nothing below its unlock (ruling 36), the hopper switches honoured by slot, five 87.E open rows closed |
| **87.T** (98 – 99) | the in-game proof of R1 – R4 | ✅ T1: the 23 new scenarios pass on fabric 26.3; T2: the chain on every node and loader. Harness defects fixed forward, none in mcMMO; the camel double-pay closed as a horse's heal tick (`79dfa28e0`) |
| **87.F** (100 – 102) | gate 15 becomes a ship gate | ✅ gate 6's four checks ported into gate 15 and passing on all 21 cells; D-87F-1 (Forge lost mcMMO's mob markers through `Entity.load`) fixed `92e2f9153`; gate 6 deleted (ruling 38); AGENTS.md makes gate 15 mandatory |
| **89** | the ninth archive | ✅ `TODO.md` 4,340 → ~890 lines |
| **90** (103 – 105) | 2.0's clean break (ruling 40) + the comment-keeping writer (ruling 10) | ✅ 90.A sets 1.x data aside, never reads or deletes it (`3821f49a7`); 90.B deletes the 1.x migration code (`2b925f02a`); 90.C configs keep their comments, every save whole or not at all (`0338d6474`). R2 closed (public repo) |
| **88.B / 88.A / 88.D** (106 – 108) | owner feature requests | ✅ `/mcstats` lists the child skills (`6578b80f3`); `/mining`, `/woodcutting`, … beside `/mcstats <skill>` (`a49938345`); a detail page per sub-skill (`15f6f9d39`) |
| **88.E** (109 – 113) | the five placeholder super abilities (ruling 12) | ✅ Maces' Shockwave, Archery's Explosive Shot, Crossbows' Super Shotgun, Tridents' Tempest, Spears' Skewer (`241dbbf61` – `14cc22c07`) |
| **88.C C.1 – C.5** (115 – 119) | modded items and blocks | ✅ per-stop table in §88.C (section-94 archive); the design (C-D1 – C-D8) is there too, and still binds |
| **88.C C.6 – C.7** (120 – 123) | in-game modded fixtures + `compat.*` scenarios; the mod-author docs | ✅ C.6a / C.6b: probe-jar fixtures on every node of every loader, `compat.*` scenarios in gate 15. C.7: `wiki/Mod-Compatibility.md` + `mcmmo-compat.schema.json` (its `$id` URL serves only after 85.K) |
| **91** | the tenth archive | ✅ `TODO.md` 2,972 → 798 lines |
| **92** (124 – 126) | the open rows blocking 85.J's proof; the play-test | ✅ M1: gate 15's budget scales with the registry (600 s + 30 s each); the "order-dependence" was two harness timing races; whole registry 229 / 229 three times. M2: the play-test as gate 15 `taming.pet.*` + gate 14 screenshots; it found and fixed a pet reach fix that never worked and Forge's misaligned number boxes. Forge's mooshroom shear dupe documented, not reported (owner) |
| **93** (127 – 140) | multi-language support | ✅ every message in the player's own client language, English as the per-key fallback; upstream's 20 languages, all `TRANSLATED_IN_FULL`; guards on keys, placeholders and UTF-8; a corrected-by-hand section no script rewrites; English fingerprints, so a reworded English string fails until its translations follow; gate 15 `locale.*` on all four loaders; `wiki/Translations.md` |
| **94** (128 – 130) | the remaining open rows I could close | ✅ M1: Repair / Salvage durability is an `int`; enchantment ids keyed by full id. M2: Forge 26.3 → `66.1.9`; the comment pass. M3: gate 16 `jar-linkage-check.py` replaces gates 4 / 12; gate 15 `respawn.session` on four loaders; `brew-smoke.sh` reads boot-check's launcher stamp; the other stated gaps given written dispositions |

---

## §85 — `26.x` on Fabric, Quilt, NeoForge and Forge, in the CTCL layout; `1.21.x` frozen — ⬜ IN PROGRESS (85.A – 85.I + R-am done; 85.J – 85.M next, after the open rows)

**Owner 2026-10-27, two messages:**
1. *"we want to add support for the 26.x versions for quilt, forge and neoforge. 1.21.x versions stay
   frozen."*
2. *"1.21.11 stays as fabric only. we are freezing 1.21.11. as for the repo layout, the CTCL repo is a
   perfect example of how i want things setup, where main only has readme info etc and no real code,
   and branches for each major version. ideally we produce as few jars as possible. but only within
   reason."*

Tier 2: many sessions. It changes the build, the release pipeline, the branch topology and most of
`scripts/`. *(Its plan said "Nothing below is built" when written; 85.A – 85.H and R-am are now done.)*

### Rulings (owner, 2026-10-27): archived

R-ad – R-am, the band name, the session 25 – 27 scope and milestone notes and the template import are verbatim in the
section-90 archive (moved by §91); the binding ones are summarised under *RULINGS* at the top. **They still bind**
unless a later ruling revises them. The one still ahead: **85.L** deletes the three superseded per-line releases only
after the band release is verified, jars backed up first, each deletion quoted with its target list.

### The plan — what is left (85.J – 85.M)

85.A – 85.I are done; the whole plan as written is in the section-90 archive (moved by §91). Still ahead, verbatim from it:

```
85.J release    port CTCL's tools/release.py + ci.yml shape to mc/26.x: a run on each band push;
                verify matrix = loader x pin; publish refuses unless the staged jars == the planned
                jars and each jar's metadata declares <version>+<range>. One tag
                `v<mod>+26.1-26.3` and ONE release carrying every jar. First release: 2.0.0
                (ruling 39; was MINOR 1.6.0), only after everything else here (§90's road). Reconcile with R-t's stale-version gate before
                porting (CTCL takes the version from tags). AGENTS.md hard rule before the push:
                client + built-jar checks on every loader x version, recorded here.
85.K master     ⚠️ SUPERSEDED by §99 (session 147: docs only, no merges either way). Verbatim:
                AFTER 85.J's first release is published and read back:
                strip `master` to README, wiki/, AGENTS.md, TODO.md, a new BANDS.md (CTCL's) and
                band-neutral tooling. release.yml leaves master IN THE SAME COMMIT: that commit
                deletes src/**, which matches release.yml's paths filter. Verify no run fires.
                Rewrite AGENTS.md's Multi-version section to the CTCL rules: tooling/docs land on
                master and merge master -> band, never band -> master; fixes on the band; a new band
                only for a major code change.
                Guards whose whole premise is SEVERAL LIVE BRANCHES lose their subject: drift-audit
                (+ its weekly workflow), branch-file-identity-, gradle-key-identity-,
                build-gradle-identity- and manifest-identity-audit. 🔴 Retiring a guard is an AGENTS
                absolute stop: each one is listed, the owner confirms it at this step, and its reason
                is recorded. Never deleted silently.
                Read back (88.C C.7): https://raw.githubusercontent.com/Wulfic/mcMMO-Singleplayer/master/wiki/
                mcmmo-compat.schema.json must serve the schema. It is the `$id` / `$schema` URL that
                wiki/Mod-Compatibility.md gives mod authors, and it 404s until mc/26.x's wiki/ reaches master.
     Rollback:  the strip is one commit (git revert); the code also lives on mc/26.x.
85.L old bands  mc/26.2 and mc/26.1.2 -> [archived], KEPT. master's code history stays in git.
                Their per-line releases (mc26.1.2-v1.5.2, mc26.2-v1.5.2, mc26.3-v1.5.2) are
                superseded by the band release. Deleting them is outward-facing, so it's an OWNER
                CALL. Recommendation: delete after the band release is verified, jars backed up
                first (as §84.5 did).
85.M docs       master's README names each band: 26.x (loaders + versions), 1.21.11 frozen and
                Fabric only, the archived bands. Install page per loader. Caveat-expiry pass: grep
                the symptom ("Fabric only", "requires Fabric API", "master is the newest band").
                Known instance (found by C.7's pass, left for here): wiki/Hunter.md "Modded mobs are handled
                for free, since Fabric writes into the same attribute registry".
```

### 85.A – 85.H and R-am (milestones 1 – 27): done, archived

Their rulings, file-by-file plans and RESULTs (exit codes, mutations seen red, stated gaps) are verbatim in the
section-85-M27 archive; the one-line outcomes are in the closed-sections table above, and every still-open row they
raised is in *Open rows* below. **A ruling recorded there still binds** unless a later ruling here revises it.

### 85.I (milestones 28 – 29): done, archived

M28's measurements, the M29 plan, rulings 1 – 4 and D1 – D4, and the RESULTs of parts A (`ba910f01e` + `a7d28035b`),
B (`b19a3fbcb`, `releaseJars`) and C (`cdf0bb3c1`, every release jar booted on every loader × version it claims) are
verbatim in the section-87-E7a-2 archive (moved by §89). Their rulings still bind.

### What I am NOT doing

- ~~No Stonecutter migration~~: **lifted by R-aj** (owner, session 25). Stonecutter is the build for
  `mc/26.x`.
- **Nothing on any `1.21.x` branch after 85.A.**
- **No Quilt-specific build and no QSL. No snapshot targets.**
- **No new gameplay.** Behaviour parity only. A feature a loader can't reproduce becomes a stated gap
  in the README, not a silent one.
- **No branch is deleted, and the default branch is not renamed.**

---

## §95 — the eleventh archive, and the wiki written for 2.0 (session 141) — ✅ DONE (M1, M2), NOT PUSHED

**Owner, 2026-11-25 (session 141):** *"lets first cleanup oldd todo items, and update the wiki. then give me a rundown
of whats left to complete still before we run final tests"*. Docs only, Tier 1. **Asked first, answered:** the live
GitHub wiki (last written 2026-07-28, `9a39e445b`; 17 pages stale, 6 missing) is **not** pushed now. `wiki/` is
updated in the repo this session; right after 2.0.0 publishes (85.J) I back up the live wiki repo and push `wiki/` to
it, so the live wiki never describes a jar nobody can download. This revises R-k (agents never push the live wiki)
for that one push. One stop, after M2, with the rundown.

**M1 — the eleventh archive.** Verbatim, on the precedent of §82, §86, §89 and §91. **Rollback anchors:** HEAD
`2ee55581b`, `TODO.md` blob `c49c30b83` (2,106 lines, LF). Undo while unpushed: `git checkout 2ee55581b -- TODO.md`
and delete the one new archive file (new, so nothing else is lost).
- **Moved verbatim** to `plans/completed/TODO-multiversion-through-section-94.md`: the rest of §88 (its header, 88.C's
  design, C.1 – C.5 pointer, C.6, C.7), §91, §92, §93, §94, and every closed `[x]` open row.
- **Rewritten live, on purpose:** the archive list, the `§n` resolution sentence, the closed-sections table (rows for
  88.C C.6 – C.7, §91 – §94), *What's left before 2.0*, the §85 heading, the *Open rows* preamble.
- **Kept live:** §85's 85.J – 85.M plan; the open rows (`fishing.ice_fishing`, pre-release pins, 85.M jar names,
  the `Latest` badge); the ship gate; risks; rules; deferred.
- Splitter (scratchpad s141 `todo95/split.py`): dry-run by default, refuses an existing archive, temp file + replace,
  and checks each moved block is a byte-exact block of the archive and every non-blank old line is in one of the two.

- **M1 RESULT (session 141, 2026-11-25): `TODO.md` 2,140 → 504 lines (212 KB → 64 KB); the eleventh archive holds
  the 1,631 moved lines verbatim (16 pieces: five sections, eleven closed rows).** Checked by the splitter: each
  moved block is a byte-exact block of the archive, and every non-blank line of the old file (`ea8a7b338`) is in the
  new `TODO.md` or the archive except the 35 rewritten on purpose (archive list, resolution sentence, the 88.C table
  row, *What's left* items 2 – 5, the §85 heading, the *Open rows* preamble; old wording at `ea8a7b338`). Nothing in
  the moved range was still open: L4's open item closed in L5, L7's in L8a; the rest point at 85.J's proof or 85.M.

**M2 — `wiki/` and `README.md` for 2.0** (the 85.M row, moved up: the jar names are fixed by `releaseJars` since 85.I).
Installation's requirements, jar table and steps per loader (one jar per Minecraft line, every loader inside); README's
install table; Building-from-Source for Stonecutter (qualified tasks, `build/release/`, the band table); Home.md's
Fabric-only rows (left by C.7); Hunter.md's *"since Fabric writes"* line; README's `PLAYTEST_G.md` pointers (gate 15
replaced that plan). The 1.5.2 / 1.4.0 jars stay documented as what they are. Caveat pass on the symptoms (*Fabric
only*, *requires Fabric API*, `build/libs`, `+mc26`). Proof: the docs guards (`BandDocsMatchRealityTest` and the other
wiki / README readers) in common 26.3's suite, exit 0, totals read from the XML.

**NOT doing:** renumbering; editing archived text; any code; pushing anything (the live wiki waits for 2.0.0);
`mod_version` (85.J's).

- **M2 RESULT (session 141, 2026-11-25): `wiki/` and `README.md` written for 2.0, NOT PUSHED.**
  - **Install docs (the 85.M row):** README and Installation give 2.0's three jar names, a per-node minimums table read
    from `gradle.properties` (Fabric Loader floor, Fabric API tested, Forge Config API Port floor, NeoForge / Forge
    ranges), install steps per loader, and the 1.21.x jars as frozen / archived, Fabric only. Building-from-Source and
    README's build section: Stonecutter projects and nodes, qualified tasks, `releaseJars` → `build/release/`, the
    branch table, the 2.0 tag. Home's table (it still said 26.1 – 26.2) and status bullets (a ~1,600-case suite;
    Cooking "not played at all", while gate 15 has 13 Cooking scenarios); `PLAYTEST_G.md` no longer called the
    verification plan (README ×2, Building-from-Source ×2); footer, Differences, Troubleshooting made loader-neutral.
  - **"26.x jars" → "2.0 jars", 63 lines in 8 files** (and *"the 26.x release"* → *2.0*): v1.5.2 also shipped 26.x
    jars, so the old wording was ambiguous to exactly the players reading it. The one anchor moved with it
    (`#settingstoml-26x-jars` → `#settingstoml-20-jars`, 5 links). Super-Abilities said copper's tier came with
    *"mcMMO's first 26.x release"* (that was v1.3.0; it is 2.0's).
  - **Caveat pass found a stale claim no symptom grep would:** Configuration.md promised *"your YAML values carry over,
    once"* into `settings.toml`; 90.B deleted that seed (`SettingsSeedTest`, `2b925f02a`). Now: a new file holds the
    defaults (`McMMOSettingsSpec.writeCorrected`). Hunter's *"Fabric writes into the same attribute registry"* is now
    true for every loader, checked in bytecode: NeoForge `26.3.0.99` and Forge `66.1.9` patch `DefaultAttributes.getSupplier`
    / `hasSupplier` to read the mod attribute view; Fabric API `FabricDefaultAttributeRegistry.register` `put`s into the
    vanilla map. Left-click-air (×3): not wired on any loader (no NeoForge / Forge code either), reason made neutral.
  - **Proof, final tree:** `:common:26.3:test` + `:common:26.3:tagBoundTest` = **2,454 + 13 = 2,467**, `:fabric:26.3:test`
    **54**, all `--rerun`, 0 failures, 0 stale XML (scratchpad s141 `todo95/gate1b.txt`, `tally.py`); equal to §93 L8b's
    figures for that node. ⚠️ The first run's tally read only `test/` and showed 2,454: the two-task trap
    (memory `gradle-two-test-tasks-suite-total`), not a regression. **Mutation:** one new README anchor broken →
    `ModCompatDocsTest.everyWikiLinkReachesAPageAndHeading` FAILED (1 of 9); README restored, SHA-1 identical.
  - **Pins re-checked** (open row): nothing to move. **Not run, by plan:** gates 2 / 3 / 14 / 15 (no jar changed);
    the other nodes' suites (docs are read from the repo root, the same files on every node).


---

## §96 — gate 15 `fishing.ice_fishing` INCONCLUSIVE (session 142) — ✅ DONE (M1), NOT PUSHED

**Owner, 2026-11-25 (session 142):** *"continue with the project, ask any questions early, you make the major technical
decisions"*. The open row below, first on *What's left*. Tier 1: harness code only (`src/clientSmoke`), nothing that ships.
One stop, after M1 (diagnosis, fix, proof); 85.J only after that review.

**What the old runs already say (scratchpad logs, sessions 122 – 130):** 11 *"hook never settled"* notes in 7 runs,
on every loader, in all three rounds (over water too, not just over stone). **Every one at y −60.0 with x and z
within 0.1 of a block centre**: (2394.4 / 2394.5, −2.5) ×4, (2376.5, −6.5) ×2, (2379.5 / 2379.6, 2.5) ×2, (347.6, −9.5),
(356.5, −5.5), (2390.5, −9.5). The player stands at the origin's block centre (`Taming.home`), and a cast at pitch 20
should land 4 – 5 blocks out in +x, so the hook looks like it **never left the player's feet**. Not proven: no log
kept the arena origin.

**M1a — make the data survive.** `ScenarioRunner` appends `ctx.note`s to a PASS line only; FAIL, INCONCLUSIVE and the
timeout drop them, so no failing occurrence was ever readable. One static `ScenarioRunner.line(kind, id, ms, why,
notes)` builds every verdict line with the notes; a unit test (`ScenarioRunnerLineTest`) fails if any verdict loses
them. The *never settled* note says where relative to the origin, the player's offset, the hook's motion, age,
collisions, hooked entity and the blocks in and under it.
**M1b — reproduce and read.** `--only fishing.ice_fishing` on fabric 26.3, repeated until a stuck hook shows (budget:
6 runs). Fix what the data shows. Never raise `CASTS` blind.
**M1c — proof.** gate 1 (`:common:26.3:test`, `tagBoundTest`, `:fabric:26.3:test`); `--only fishing.` on all four
loaders at 26.3, ×2 on fabric; `--control` on fabric. Exit codes and totals here.

**NOT doing:** any change to shipped code unless the data puts the fault in mcMMO (then this is a bug, and re-planned);
raising `CASTS` or a timeout to hide it; 85.J.

- **M1 RESULT (session 142, 2026-11-25): the harness, not mcMMO. Fixed in `142d8bad5`, NOT PUSHED.**
  - **Cause, proven:** vanilla 26.3 `FishingHook.tick` zeroes a landed FLYING hook's motion and skips gravity while
    `onGround()`, so its next `move` is zero, and `Entity.move` sets `verticalCollision = false` on a zero move:
    `onGround()` is true on **alternate ticks only**. A live trace (temporary code, removed; hook age, `G` = onGround,
    `L` = `landed()`, per poll) read `5-L 6GL 7-L 8GL 9-L 9-L 10GL 12GL 13-L 14GL 16GL 17-L`: the flag alternates,
    and the server poll (a client → server round trip) sometimes steps 2 ticks, which keeps it on one phase. A run
    where every step is 2 and starts on the off tick never sees `onGround()`: *"no cast settled"*. That fits every
    old occurrence: deep in a whole-registry run, under load. ⚠️ The *"player's feet"* reading above was wrong: the
    cast varies by about 1 %, so it lands at a near-fixed point, and x = n.5 said nothing.
  - **Fix:** `Fishing.landed()` = `onGround()`, or at rest (speed² < 1e-6) with a block 0.05 under the hook's box;
    true on both phases (`L` on every trace entry after landing). Used by the settle poll, `hookCreature`'s miss poll
    and the two *"landed outside the pool"* guards, which a hook on land also passed on its off ticks.
  - **Notes on every verdict:** `ScenarioRunner.line()`; `ScenarioRunnerLineTest` 4 tests, and the old PASS-only rule
    put back fails 2 of them (seen red, restored, SHA-1 identical).
  - **Reproduction, stated:** 6 isolated `--only fishing.ice_fishing` runs on fabric 26.3 all PASSED with no stuck
    hook (budget spent), so the trace proved the mechanism instead. ⚠️ **No test fails deterministically if
    `landed()` is reverted:** the failure needs a timing lock that appears under load, a unit test has no level, and a
    harness-only scenario would PASS under `--control`. The trace above is the evidence; 85.J's whole-registry runs
    are the next place it would show.
  - **Proof (scratchpad s142 `chain96.txt`, on the committed code bar a comment and parentheses, recompiled):** gate 1
    `:common:26.3:test` + `tagBoundTest` **2,471** (2,467 + 4), `:fabric:26.3:test` **54**, 0 failures, 0 stale XML;
    clientSmoke compiles on 26.2 and 26.1.2. Gate 15 `--only fishing.` (11 scenarios) **11 / 11 PASS, exit 0** on
    Fabric 0.19.5 (×2), Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.9, all at 26.3, no *"never settled"* note in
    any; `--control` on Fabric **11 / 11 FAILED, exit 0** (`fishing.ice_fishing` among them: *"a hole is due"*).
  - **Not run, by plan:** gates 2 / 3 / 14 (no mod code or mixin changed); the whole registry (85.J's release proof).

---

## §97 — 85.J: the band release pipeline, and 2.0.0 (session 143) — ⬜ IN PROGRESS: M1 + M2 done; M3 (the release push) waits for the owner

**Owner, 2026-11-25 (session 143):** *"continue with the project, ask any questions early, you make the major
technical decisions"*. Tier 2 (a release). Asked up front, answered:
1. **One CI dry push:** yes. After M1's review I push `mc/26.x` once at `2.0.0-SNAPSHOT`, which cannot release, to
   prove the workflow on GitHub's Linux runners before the release push.
2. **Old 2.x releases:** keep only the newest (the per-line policy carried over). Never touches a `1.x` tag.
3. **`scripts/release-sweep-selftest.sh`:** retire it on `mc/26.x` (it tests `release.yml`'s sweep, which leaves
   with `release.yml`; `release.py cleanup` and its tests replace it). It stays on `master` and the frozen branches.

**Milestones, a stop after each:** M1 the pipeline (below) · M2 the dry push + CI read back, then `mod_version=2.0.0`
and the full release proof (gates 1, 2, 16, 3, 14, 15 whole registry + control, every loader × version) recorded
here · M3 the release push (owner's go), read back the release + `Latest`, then the live wiki push (85.M (b)).

**Decision D1, the version rule (supersedes the strip rule of R-t's era):** Maven semantics. `X-SNAPSHOT` builds and
**never** releases; a bare `X` releases as tag `vX+26.1-26.3` when that tag is free. R-t kept: a bare `X` whose tag
already points at another commit **fails** the run (a forgotten bump is loud), and so does a `X-SNAPSHOT` or bare `X`
at or below the newest released 2.x version. Nothing strips `-SNAPSHOT` any more, so the resolved version must equal
the declared one exactly. Why: under the strip rule every push releases, so neither a dry run nor ordinary
development on the branch is possible without a release. Rejected: CTCL's version-from-conventional-commits (the TODO
plan fixes `mod_version=2.0.0` by hand, and this repo's commit types never fed a version).

**Decision D2, what CI proves:** gate 1 on every branch × node with JUnit totals read (a zero count or any failure
fails the run), `releaseJars`, and `publish`'s guards. Gates 2, 3, 14, 15 and 16 stay **local**, recorded here before
the push (AGENTS.md hard rule): gate 16 needs Loom's cached 26.1 / 26.1.1 jars, which no CI node builds, and 14 / 15
need a real client. No paths filter: every push to `mc/26.x` runs (public repo, no minutes).

**M1, file by file:**
```
+ scripts/release.py           plan / publish / cleanup, from ../CTCL 10765e8 tools/release.py, mcMMO's layout:
                               branch mc/26.x, nodes = supported_minecraft_versions.<node>, one jar per node
                               mcmmo-<v>+<first-last>-Fabric-Quilt-Forge-NeoForge.jar, tags from ls-remote, D1.
                               publish: exactly the planned jars; each jar's fabric.mod.json, neoforge.mods.toml and
                               mods.toml declare <v>+mc<label> and exactly the node's Minecraft versions; release notes
                               = release-notes/<v>.md (required for a major or a first release) + a table read from
                               the jars; --latest, then read back assets and the Latest badge (closes the badge row).
                               cleanup: dry run unless --force, refuses an empty band / unknown keep tag / newer tags.
+ scripts/test_release.py      every refusal fed its bad input; frozen tags (mc26.3-v1.5.2) never a cleanup target.
+ .github/workflows/ci.yml     plan (python tests, plan) -> test (matrix node: gate 1, JUnit totals) -> jars
                               (releaseJars, stage the planned jars) -> release (publish, cleanup --force).
+ scripts/ci_junit_totals.py   + its test: tests > 0, failures + errors == 0, per branch x node.
+ scripts/test_ci_workflow.py  every Gradle task qualified (:branch:node:), release gated on plan + test + jars.
+ release-notes/2.0.0.md       leads with the clean break (ruling 40).
- .github/workflows/release.yml, scripts/release-sweep-selftest.sh (restore either: git checkout 9b70f9b2a -- <path>)
~ fabric/.../BandVersionLabelTest, common/.../BandToolchainLevelTest: retargeted to ci.yml + release.py (D1).
~ scripts/ci-watch.sh          workflow "CI", ci.yml; no paths filter = a run is always expected.
~ gradle.properties            mod_version=2.0.0-SNAPSHOT; the comment rewritten for D1.
~ fabric.mod.json description  "singleplayer Fabric mod" -> "singleplayer mod" (it ships on four loaders).
~ AGENTS.md, TODO.md, wiki     "do not push before 85.J" lifted; tag + jar names checked against the plan (85.M (a)).
```
**Rollback:** every M1 change is a commit on unpushed `mc/26.x` (`git revert`). The dry push is a branch push only:
no tag, no release.

**NOT doing:** gate 3 / 14 / 15 / 16 in CI (D2); Modrinth or CurseForge; touching `master`'s `release.yml` (85.K);
any `1.x` release (85.L); a conventional-commit version bump.

- **M1 RESULT (session 143, 2026-11-25): the pipeline is written and proven locally. NOT PUSHED.**
  - **Gate 1, every branch × node** (scratchpad s143 `chain97.txt`, tests `--rerun`, `tagBoundTest` with common, stale
    XML counted): common **2,471 / 2,467 / 2,467** (26.3 / 26.2 / 26.1.2), fabric **54**, neoforge **18**, forge **29**
    on each node; 0 failures, 0 errors, 0 stale XML, every Gradle exit 0. `ci_junit_totals.py` agreed on all 12.
    `:releaseJars` wrote exactly `mcmmo-2.0.0-SNAPSHOT+{26.1-26.1.2,26.2,26.3}-Fabric-Quilt-Forge-NeoForge.jar`;
    `release.py check-jars` passed all three; `release.py plan` = `2.0.0-SNAPSHOT`, release=false.
  - **Script tests:** `python -m unittest discover -s scripts -p "test_*.py"` 79 / 79 (test_release 27,
    test_ci_junit_totals 7, test_ci_workflow 14, test_mclaunch 31). `ci-watch.sh --self-test` 9 / 9, `--mutate` 5 / 5 caught.
  - **Mutations, each seen red, files restored SHA-1 identical:** release.py ×6 against test_release (a snapshot
    releases, R-t removed, Latest unchecked, cleanup acts without `--force`, Minecraft claim unchecked, notes not
    required); ci.yml ×8 against test_ci_workflow on copies (release ignores the test job, a paths filter, a bare
    `build`, publish without `--force`, JUnit totals dropped, a literal JDK, a branch dropped from the loop, `mc/**`),
    with a no-op control that SURVIVED; ci.yml / release.py ×6 against the two Java guards (J1 – J6), Gradle without
    `--rerun`, so `ci.yml` and `release.py` are proven declared `:test` inputs.
  - ⚠️ **The first Java-guard mutation run was vacuous**: `cmd /c gradlew.bat` from Python never launched Gradle, and
    all six "kills" were that launch failure. Found by the control; the harness now runs the control first and
    calls `gradlew.bat` by absolute path. Re-run: controls exit 0, 6 / 6 killed, and the J6 XML names the targeted
    assertion (gotchas.md 2026-11-25).
  - **Not run, by plan:** gates 2 / 3 / 14 / 15 / 16 (M2: nothing in a jar's code changed in M1 except
    `fabric.mod.json`'s description). CI itself: only GitHub can run it (M2's dry push).

**M2 (session 144).** Owner, 2026-11-25: *"continue with the project, ask any questions early, you make the major
technical decisions"*. Asked up front, answered:
1. **Dry push: now.** `mc/26.x` at `2.0.0-SNAPSHOT` (it cannot tag or release). Undo: `git push origin --delete mc/26.x`.
2. **Release push: stop for the owner's go.** M2 ends with the whole proof recorded here and committed; the push of
   `mod_version=2.0.0` (which publishes) waits for an explicit go, even if every gate is green.
3. **85.L: delete** `mc26.1.2-v1.5.2`, `mc26.2-v1.5.2`, `mc26.3-v1.5.2` once 2.0.0 is published and read back, every
   asset downloaded and SHA-checked into a local backup first. Releases only: the tags stay.

- **M2a RESULT, the dry push (session 144, 2026-11-25):** `mc/26.x` pushed at `f916c946e` (`2.0.0-SNAPSHOT`), a new
  branch on `origin`. CI run `45690824522`: **plan, gate 1 × 3 nodes and jars all succeeded on ubuntu-24.04; release
  skipped**, as D1 requires of a SNAPSHOT. The CI's own JUnit totals equal the local ones exactly: common
  **2471 / 2467 / 2467** (26.3 / 26.2 / 26.1.2), fabric **54**, neoforge **18**, forge **29** on each node, 0 failures.
  `check-jars` passed all three jars on Linux. `ci-watch.sh` exit 0. Read back: no `v2*` tag on `origin`, `gh release
  list` unchanged (`mc26.3-v1.5.2` still Latest). Nothing Linux-only needed fixing.

- **M2b plan, the release proof (session 144), on `b5c7ea0c3` (`mod_version=2.0.0`, committed, NOT pushed: a push
  now releases).** Runners in the s144 scratchpad: `prep.sh` (part P) and `grid.sh` (the grid).
  - **Part P, sequential:** gate 1 every branch × node (`--rerun`, `tagBoundTest`, exact common totals 2471 / 2467 /
    2467, stale XML counted, `ci_junit_totals.py`); gate 2 Fabric per node, NeoForge per node's patched jar, Forge on
    all five pins' `recompiled.jar` (62.0.9, 63.0.2, 64.1.5, 65.1.5, 66.1.9); `probeJar :releaseJars`, SHA-256 of the
    three release jars recorded; `check-jars --version 2.0.0`; `plan` must say `release=true`; gate 16 + `--control`;
    gate 4 `--self-test` + `--check`; the boot-check and client-world-check self-tests. Gate 2 runs after gate 1 here
    (a change from the table's order) so the non-active nodes' Stonecutter copies are this tree's.
  - **The grid, session 66's 21 cells** with Forge 26.3 at 66.1.9 (§94 M2): 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3 ×
    Fabric (node pin; 26.3 also the floor 0.19.4), Quilt 0.30.2, NeoForge (26.1.0.19-beta, 26.1.1.15-beta, 26.1.2.124,
    26.2.0.93, 26.3.0.99), Forge (62.0.9, 63.0.2, 64.1.5, 65.1.5, 66.1.9). Every cell runs the release jar of the node
    that claims its version, plus that node's probe.
  - **Gate 3 + gate 14:** two streams at once, as session 66 (one server stream, one client stream, opposite order).
  - **Gate 15, whole registry on all 21 cells:** two lanes at once, split by loader so no install directory is shared:
    Fabric + Quilt (11 cells), NeoForge + Forge (10 cells). Then `--control` (whole registry) on one 26.3 cell per
    loader. *Why two lanes:* about 63 min per cell alone (§92), so 25 runs sequential is over a day. *Risk:* load can
    expose timing-sensitive scenarios (§96 was one). A cell that goes INCONCLUSIVE or FAILs is re-run **alone**, and
    both results are recorded; a FAIL that repeats alone stops the release.
  - **Inputs held:** the release jars' SHA-256 re-checked after the last run, so every cell proved the same bytes.
  - **Exit 2 is never a pass:** re-run once after reading why; a second exit 2 is recorded as not proven.
  - **NOT doing:** the push (owner's go); 85.L (after the release); any code change unless a cell fails, and then I stop
    and diagnose first.

- **M2c plan (session 145): `respawn.session` INCONCLUSIVE on the NeoForge 26.1.x betas, a harness fix.** Owner s145:
  review first, no push this milestone.
  - **Found:** the grid's 4 red cells were INCONCLUSIVE only, zero FAIL. Re-run alone (s144 `g15-R.txt`):
    quilt-26.1.2 and neo-26.3 240/240 exit 0 (load); neo-26.1 and neo-26.1.1 INCONCLUSIVE **again**, only
    `respawn.session` "the arena took the whole grace period". First time this scenario ever ran on those two cells
    (§94 M3b proved it on 26.3 cells). `--only respawn` on neo-26.1 passes (strike +643 ms after the press, deadline
    +3677 ms). An instrumented whole-registry run on neo-26.1 (marks from the Respawn press on): the server saw the
    new player at **+2522 ms** (alone +124), hurtable +3640, strike **+5357**, deadline +4592. mcMMO stamped on time
    (stamp second starts at press +92 ms); the **server** stalled. The grace is wall-clock (legacy), so the scenario
    raced server lag. No assertion ever failed.
  - **Choice (mine):** when the strike's step comes after the real grace has ended, it re-stamps with mcMMO's own
    `actualizeRespawnATS()` in that same server step and notes it. The stamp-at-respawn stays asserted on its own
    (`getRespawnATS() >= pressed`); halved + 0 XP inside, paid after, stay asserted. Every verdict carries the
    timeline as a note. *Rejected:* a longer margin (cannot beat a 4 s stall in a 5 s grace); a retry loop of
    deaths (the stall recurs late in the run); moving the respawn point near the arena (guesses at the stall's cause,
    still a race).
  - **Proof (the release jars do not change; only the probe's `RespawnScenarios` does):** gate 1 common 26.3; every
    node's probe rebuilt; whole registry with the new probe on neo-26.1 and neo-26.1.1 (exit 0); `--only respawn` on
    all 21 cells (exit 0) so the changed scenario is proven everywhere; `--only respawn --control` on one 26.3 cell per
    loader (every scenario FAILED); mutation: `isRespawnGracePeriodOver()` returns `true` in a NeoForge 26.1.2 jar,
    whole registry on neo-26.1, `respawn.session` must FAIL at grace.in; release SHA-256 re-checked at the end.
  - **Stated deviation:** the 19 cells that passed 240/240 keep that result, run with the old probe on the same
    release jars. The new probe differs only in `respawn.session`, which the `--only respawn` sweep re-proves on
    every cell. The owner reviews this before any push.

- **M2 RESULT, the 2.0.0 release proof (sessions 144 – 145, 2026-11-25 – 12-01). Every gate exit 0. NOT PUSHED:
  the release push (M3) waits for the owner's go.** Release jars, SHA-256, unchanged from part P to the last run
  (re-checked 2026-11-30 17:09, 22:38, 12-01 01:15 and after the mutation):
  `mcmmo-2.0.0+26.1-26.1.2-…jar` `345e54a8…`, `…+26.2-…jar` `ce7c2536…`, `…+26.3-…jar` `20e40d7f…` (built at `b5c7ea0c3`;
  `bf798083a` and M2c touch only harness code, not the jars).

  | gate | scope | result |
  |---|---|---|
  | 1 unit | every branch × node, `--rerun`, `tagBoundTest` | common 2471 / 2467 / 2467, fabric 54, neoforge 18, forge 29 per node; 0 fail, 0 stale; `ci_junit_totals.py` PASS × 12. After M2c: common 26.3 2471 / 0 |
  | 2 mixins | fabric × 3 nodes, neoforge × 3, forge × 5 pins | PASS × 11 |
  | jars | `check-jars --version 2.0.0`, `plan` | 3 jars, all three metadata files agree; `release=true`, tag `v2.0.0+26.1-26.3` free |
  | 16 linkage | 3 jars × 5 versions, + `--control` | PASS (0 unresolved); control 7 member + 5 class unresolved, as it must |
  | 4 + self-tests | gate 4 `--self-test` / `--check`; boot-check, client-world-check | exit 0; 143 / 0 and 107 / 0 |
  | 3 boot | 21 cells, run 2 (after `bf798083a`) | 21 / 21 exit 0 (Fabric/Quilt PASS 12 + 13, NeoForge/Forge PASS 44 + 13) |
  | 14 client world | 21 cells, run 2 | 21 / 21 exit 0 |
  | 15 whole registry | 21 cells, two lanes | 17 / 21 240/240 exit 0; 4 exit 1, INCONCLUSIVE only, 0 FAIL (below) |
  | 15 re-run alone | the 4 | quilt-26.1.2, neo-26.3 240/240 exit 0; neo-26.1, neo-26.1.1 `respawn.session` INCONCLUSIVE again → M2c |
  | 15 after M2c | neo-26.1, neo-26.1.1 whole registry, new probe | 240/240 exit 0 each (the re-stamp fired in both) |
  | 15 respawn sweep | `--only respawn`, 21 cells, new probe | 21 / 21 PASS (real stamp kept on all: strike +430 – 650 ms, deadline ≥ +3673 ms) |
  | 15 control | whole registry, one 26.3 cell per loader (old probe) | 4 / 4: 240 FAIL each, exit 0 |
  | 15 control, respawn | `--only respawn --control`, the same 4 cells (new probe) | 4 / 4 FAIL, exit 0 |
  | M2c mutation | `isRespawnGracePeriodOver()` → `true`, NeoForge 26.1.2 jar, whole registry neo-26.1 | **killed**: 239 PASS, `respawn.session` FAIL "grace.in: Parkour gained 2400.0, expected 0.0"; source reverted, the rebuilt jar byte-identical (`094b330d`) |

  - **The first run's 4 red cells, recorded:** quilt-26.1.2 `combat.xp.every_entity` (zombie_villager's hit not seen
    within 45 ticks); neo-26.3 `herbalism.farmers_diet` (bread bites at ranks 4 / 5 not finished within 100 ticks);
    neo-26.1.1 `taming.pet.reach` (wolf strayed to 31.0 blocks) + `respawn.session`; neo-26.1 `respawn.session`. The
    first three did not repeat alone: load from the parallel lane, as the plan's risk line said.
  - **Gap, stated:** the mutation run's strike came at +3517 ms, inside the real deadline (+3759), so it killed the
    mutant on the real-stamp path. The re-stamp path ends in the same `scoreStrike` assertion, but no run has fed it a
    mutant (the stall is not deterministic; 4 of 5 whole-registry runs on these cells hit it).
  - **Evidence:** s144 scratchpad (`prep.txt`, `g3-A2.txt`, `g14-B2.txt`, `g15-F/N.txt`, `g15c-*.txt`, `g15-R.txt`,
    `g15-run1/`), s145 scratchpad (`m2c.txt`, `g15-M.txt`, `g15r-R.txt`, `g15rc-C.txt`, `mut/`).

## §98 — 2.0.0 did not start on NeoForge 26.3.0.118, the newest build its range admits (session 146) — ✅ M1 fixed; the full re-proof waits for the release call

**Owner, 2026-12-01 (session 146):** *"continue with the project, ask any questions early, you make the major
technical decisions"*. Asked up front: (1) push + release 2.0.0 now? **Not yet.** (2) the live wiki push after the
release, backed up first: yes. (3) 85.L as approved in session 144: yes. So this session is local work only.

**Found (M1, a pin re-check):** the pre-release pins have nothing to move (NeoForge 26.1.0 / 26.1.1 beta only, Forge
no `-recommended` for 26.1 / 26.1.1, Quilt 0.30.2, no new Minecraft release; 26.4 is `26.4-pre-2`). 85.M (a) holds:
jar names, tag and the minimums table match `release.py plan` and `gradle.properties`, no edit. But **full releases
newer than every pin** now exist, inside the ranges the jars declare, and no gate had run one: Fabric Loader 0.20.1
(+ Fabric API 0.167.0 / 0.161.0 / 0.155.3), NeoForge 26.3.0.118 / 26.2.0.95 / 26.1.2.130, Forge 65.1.6 / 64.1.6
(`-latest`). Gate 3 (with probe, two boots) of the **proven** release jars on those 8 cells: 7 exit 0;
**NeoForge 26.3.0.118 exit 1**: `MixinTransformerError`, `NeoForgeLavaFluidStoneFormationMixin` *"(0/1) succeeded"*,
the server never started. Every NeoForge 26.3 player on the newest build could not start 2.0.0: the #20 class.

**Cause, measured** (`javap` on every installed `minecraft-server-patched` jar): NeoForge places lava's stone with
`LevelAccessor.setBlock(pos, fireFluidPlaceBlockEvent(...), 3)` on 26.1.0.19-beta, 26.1.1.15-beta, 26.1.2.124 / .130,
26.2.0.93 / .95, 26.3.0.99, and with `LevelAccessor.setBlockAndUpdate(pos, fireFluidPlaceBlockEvent(...))` on
**26.3.0.118**. Gate 2 against the .118 server-patched jar: ZERO = this injector only, every other server-side injector
equal to .99 (73 OK + the known SLICE + UNDER). A server jar cannot see client mixins: gates 14 / 15 cover those.

**Choice (mine):** one injector, `at = { setBlock(…I)Z, setBlockAndUpdate(…)Z }`, `allow = 1`: exactly one site on any
build. Pin, floor and compile target stay 26.3.0.99. *Rejected:* raise the floor to .118 and retarget (refuses players
on .99 – .117 for nothing, and moves the compile pin under every NeoForge gate); `require = 0` (a silent loss of the
feature instead of a crash: the opposite of the guard's job).

**Process gap, closed here:** the release proof ran every node's **pin / floor** and no build above it, so a range's
upper part was a claim nobody had proven (R15). From now on the release proof adds, per node, **each loader's newest
full-release build** (gate 2 against its patched jar, gate 3, and gate 14 + 15 on the cell that is new), re-measured
when the proof starts. AGENTS.md's release rule says so.

**M1 plan (the fix), file by file:**
```
~ neoforge/.../NeoForgeLavaFluidStoneFormationMixin.java   the two-form @At; javadoc states the measured builds
~ AGENTS.md            release rule: the newest full-release build of each loader per node joins the proof
~ TODO.md              this section
```
**Proof:** gate 1 neoforge × 3 nodes (`--rerun`); gate 2 `--jar` on all 8 installed NeoForge server-patched jars
(exit 0 each) + every node's moddev patched jar; **mutation** (drop the second `@At`): gate 2 on .118 must be ZERO
exit 1, and gate 3 on .118 must exit 1, then revert; gate 3 NeoForge on all 8 builds with the rebuilt jars; gate 16 on
the rebuilt jars; gates 14 + 15 (whole registry) on neo-26.3 at **.118**, plus 15 `--control` there.
**Rollback:** one commit, `git revert`. Nothing pushed.
**NOT doing:** the full 21-cell re-proof of the rebuilt jars (the release jars change, so the M2 proof no longer
covers the bytes that would ship: it is re-run as its own milestone when the owner calls the release); the push.

- **M1 RESULT (session 146, 2026-12-01): fixed; every gate run exit 0. NOT PUSHED.** Rebuilt release jars (they
  carry the NeoForge half, so all three change): `…+26.1-26.1.2-…jar` `b76063b3…`, `…+26.2-…jar` `abf2dd04…`,
  `…+26.3-…jar` `c1888cbf…` (the M2-proven `345e54a8` / `ce7c2536` / `20e40d7f` are kept in the s146 scratchpad
  `proven/`). `check-jars --version 2.0.0` passes all three.

  | gate | scope | result |
  |---|---|---|
  | 3 before the fix | the M2-proven jars, newest builds: Fabric Loader 0.20.1 + Fabric API 0.167.0 / 0.161.0 / 0.155.3 × 3 nodes, NeoForge 26.3.0.118 / 26.2.0.95 / 26.1.2.130, Forge 65.1.6 / 64.1.6 | 7 / 8 exit 0; **NeoForge 26.3.0.118 exit 1** (the finding) |
  | 1 unit | neoforge × 3 nodes, `--rerun` | 18 / 0 each, 0 stale |
  | 2 mixins | NeoForge: 3 moddev patched jars + 8 installed server-patched builds (26.1.0.19-beta → 26.3.0.118) | 11 / 11 exit 0; the lava injector `OK computed=1` on every one |
  | 2 mutation | the `setBlockAndUpdate` `@At` removed (a copy under `build/`), against .118 and .99 | **killed** on .118: `ZERO`, exit 1. Survives on .99, exit 0: a pin-only proof cannot see it, the §98 process gap in one line |
  | 16 linkage | 3 rebuilt jars × 5 versions + `--control` | PASS; control 7 member + 5 class unresolved |
  | 3 boot | NeoForge, rebuilt jars, all 8 builds above, with probe (two boots) | 8 / 8 exit 0, `PASS 13` each; on .118 the probe's `lavaStone` step reads *"markLavaFormed fired"* and *"stone formed in the water"*: the injector fires, not only applies |
  | 14 client world | neo-26.3 at **26.3.0.118** | exit 0 |
  | 15 whole registry | neo-26.3 at 26.3.0.118 | 240 / 240 PASS, exit 0 |
  | 15 control | neo-26.3 at 26.3.0.118 | 240 / 240 FAIL, exit 0 (held) |

  - **Revert test:** the pre-fix jar *is* the reverted code, and it fails gate 3 on .118 (exit 1, above); the
    source-level mutation fails gate 2 there. No JUnit test can see it: the call lives in NeoForge's patched bytes.
  - **Not re-run on the rebuilt jars:** the other 20 grid cells, and Fabric / Quilt / Forge at all. Only NeoForge
    code changed, but the release jars' bytes did, so the full proof is re-run before M3 (AGENTS.md rule 4 included).
  - **Evidence:** s146 scratchpad `newest.txt` + `newest-*.log`, `m1.txt` (+ `gate2-*.log`, `g3-neo-*.log`),
    `m1c.txt` (+ `g14-` / `g15-` / `g15c-neo-26.3.0.118.log`), `mut2/`.

- **M2 RESULT (session 147, 2026-12-01): the pre-release check the OWNER scoped; every run exit 0.** Owner, session
  147: *"for the changes that were made lets run only essential tests pertinent to the changes, no need to run the
  full 24 hour suite"*, and chose *launch check per loader*. ⚠️ **This is an owner waiver of the full 21-cell gate 15
  grid (AGENTS.md release rule 3) for 2.0.0, recorded here, not a pass of it.** What it rests on: the only code change
  since the full M2 proof (§97) is the NeoForge lava mixin (`372f63629`), which M1 above proved on all 8 NeoForge
  builds, including gate 15's whole registry and control on 26.3.0.118. The jars run are the bytes that ship from this
  commit's code: `b76063b3` / `abf2dd04` / `c1888cbf`, unchanged after the run.

  | gate | scope | result |
  |---|---|---|
  | `check-jars --version 2.0.0` | the 3 release jars | exit 0 |
  | 16 linkage | 3 jars × 5 versions, + `--control` | PASS; control 7 member + 5 class unresolved |
  | 3, 14 self-tests | `boot-check.sh`, `client-world-check.sh` | 143 / 0, 107 / 0 |
  | 3 boot (probe, two boots) | the 26.3 jar on Fabric Loader 0.20.1 + Fabric API 0.167.0, Quilt 0.30.2, Forge 66.1.9 (each the newest full release) | 3 / 3 exit 0 |
  | 14 client world | the same three cells, a real client, two new worlds each | 3 / 3 exit 0 |
  | 3, 14, 15 NeoForge | 26.3.0.118, the same `c1888cbf` jar | M1 above, exit 0 |

  **Not run, by the waiver:** gate 15 on Fabric / Quilt / Forge, and gates 3 / 14 on the 26.1.2 and 26.2 nodes for
  those three loaders with these bytes (their M2 runs were on the pre-§98 jars, whose Fabric / Quilt / Forge code is
  identical). Evidence: s147 scratchpad `ess.txt` + `g3-*.log`, `g14-*.log`. Drift audit disabled the same session
  (owner: yes; `gh workflow enable 332230816` undoes it).

- **M3 RESULT (session 147, 2026-12-01): pushed and published.** CI run `46631683410` success; release
  `v2.0.0+26.1-26.3` published as Latest, tag at `50181f862`, 3 assets. ⚠️ **The published jars are not the proven
  bytes:** `32dd2196` / `33cdf472` / `8effdd2a` against the local `b76063b3` / `abf2dd04` / `c1888cbf`. Measured: the
  classes are identical; only 11–12 `.yml` / `.json` resources differ, by **CRLF** (a Windows checkout with
  `core.autocrlf=true` and `* text=auto`) against CI's LF. So the **published** 26.3 jar was booted too (gate 3, probe,
  two boots): Fabric Loader 0.20.1, Quilt 0.30.2, NeoForge 26.3.0.118, Forge 66.1.9, **4 / 4 exit 0**, jar hashes
  unchanged after the run (s147 scratchpad `pub.txt`, `pub-g3-*.log`). The gap is closed for later releases by §99 M4
  (`.gitattributes` `eol=lf` on those types, so a local build is CI's build byte for byte).


---

## §99 — 85.K: `master` becomes docs only (session 147) — ✅ K1 built (`664e532e7`); ✅ K2 pushed (`e5ab51a6e`); ✅ 85.L (session 150); ✅ M4 (session 151); ⬜ M5

**Owner, 2026-12-01 (session 147):** *"continue with the project, ask any questions early, you make the major
technical decisions"*. Asked up front: (1) scope: **M2 only**, this plan, no code, no re-proof this session; (2) when a
later re-proof is all green: **stop for the owner's go**, no push; (3) `master` after 85.K: **docs only**, scripts stay
on the band (replaces *"docs and band-neutral tooling"* in the §85 plan and the header above; R-ae's own words were
*"main only has readme info etc and no real code"*).

**When:** after 2.0.0 is pushed, published and read back (§97 M3, which waits on the §98 re-proof and the owner's go),
and after the live wiki push (85.M (b)). Then 85.K (this), then 85.L. 85.M (c), *"master's README names each band"*,
is folded into this section (`BANDS.md`).

**Measured, 2026-12-01:**
1. Local `master` is **7 commits ahead** of `origin/master` (`56daca4e2` … `53e93483f`: 85.A, 85.B, 85.D.0, never
   pushed) and is an ancestor of `mc/26.x`.
2. `origin/master` still carries `drift-audit.yml` (weekly schedule) and `release.yml`. Drift audit run `46372474912`
   (2026-11-30) **failed**: `UNDECLARED: mc/26.x`, `[ABSENT] scripts/drift-audit.py … on origin/mc/26.x`,
   `[KEY-MISSING] minecraft_version`. The retired guards (R-al) see the dry-pushed band. It fails every Monday until
   `7736960bc` (their retirement) reaches `origin/master`.
3. 🔴 **Pushing `master` as it stands fires `release.yml`.** The 7 commits touch `src/**`, `build.gradle` and
   `gradle.properties` (its `paths` filter); `mod_version=1.5.2-SNAPSHOT` → `1.5.2`, which shipped `ad462bdf9`, so R-t
   refuses: a red run at best, and at worst (an R-t defect) a re-release of `mc26.3-v1.5.2` that takes `Latest` from
   2.0.0. A push event runs the workflow files **of the pushed head commit**, so the strip commit (no `release.yml`)
   must be `master`'s head when it is pushed.
4. 🔴 **`master` is an ancestor of the band, so after the strip, `git merge master` into a band applies the strip's
   deletions to it: the band's code is deleted.** The old rule *"tooling and docs land on master and merge master →
   band"* (AGENTS.md, §85 plan) is unsafe and is withdrawn now (AGENTS.md edited in this commit).
5. 20 band tests read `README.md` / `wiki/` (`NodePaths.repo`): the docs are **guarded on the band**. A docs-only
   `master` has no build and no tests, so the band stays the source of truth and `master` carries a copy.
6. Every path `master` drops is on `mc/26.x` (`legacy/` 388 files, `plans/` 21, `breeder`, `Jenkinsfile`,
   `.gitleaks.toml`) or is `master`'s frozen 26.3 code, reachable at tag `mc26.3-v1.5.2` (`ad462bdf9`, on `origin`;
   85.L keeps tags) and in history.
7. Relative links in the band's `README.md` + `wiki/*.md`, resolved against a docs-only tree: **one breaks**,
   README's `plans/completed/` (line 204). `../../wiki/*` and `../../releases` are GitHub-relative and work from any
   branch.
8. The schema URL `raw.githubusercontent.com/Wulfic/mcMMO-Singleplayer/master/wiki/mcmmo-compat.schema.json` (88.C C.7,
   the `$id`) needs `wiki/` on `master`. Kept on `master`: the default branch outlives band names (`mc/26.x` →
   `mc/27.x`).

**Decisions (mine):**
- **D1, `master`'s file set is an allowlist**, exactly: from the band, `README.md`, `wiki/**`, `LICENSE`,
  `McMMO.png`, `.gitattributes`, `.github/FUNDING.yml`; `master`-only, authored on the band under `master-docs/`:
  `BANDS.md` (each band, its Minecraft versions, loaders, branch, release, frozen or current: 85.M (c)), `AGENTS.md`
  (what `master` is, where work happens, the no-merge rule) and `.gitignore`. **Everything else leaves `master`**:
  `src/` (831 files), `legacy/`, `plans/`, `scripts/`, `gradle/`, `gradlew*`, `build.gradle`, `settings.gradle`,
  `gradle.properties`, `Jenkinsfile`, `breeder`, `.gitleaks.toml`, `TODO.md` (work is tracked on the band; a stale
  TODO on the default branch is the #7 shape) and `.github/workflows/release.yml`.
- **D2, one writer: `scripts/master-docs.py` on `mc/26.x`.** `master`'s next tree is a function of the band's tree
  alone (D1), built with git plumbing: a temporary index (`GIT_INDEX_FILE`), `update-index --add --cacheinfo` per
  allowlisted blob, `write-tree`, `commit-tree -p <master>`, `update-ref refs/heads/master <new> <old>`. It never
  checks out `master` and never touches a working tree. The first run **is** the strip; every later run is the docs
  sync.
  - **Dry run by default:** prints added / changed / removed paths **with counts** against `master`'s current tree;
    `--force` writes the ref. A tree identical to `master`'s is a no-op (no empty commit).
  - **Refuses (exit 1, nothing written):** a computed path outside D1 (the docs-only invariant, checked on the result
    every run); a relative link in a synced `.md` that does not resolve in the computed tree; a band whose `wiki/` or
    `README.md` is missing or empty (an empty source would delete `master`'s wiki: the empty-filter case); `master`
    moved since it was read (`update-ref`'s old value); a source ref other than `mc/26.x` unless named explicitly.
  - **Logs** the old and new `master` SHAs and the undo (`git update-ref refs/heads/master <old>`, local, until a push).
  - **Tests:** `scripts/test_master_docs.py` (unittest, a throwaway repo in a temp dir) feeds each refusal its bad
    input and asserts `refs/heads/master` is **unchanged**; a dry run leaves the ref unchanged; a good run's tree
    equals D1 exactly. A mutation of the allowlist check (accept everything) must turn its test red before it is
    called done.
- **D3:** the band's README link `plans/completed/` becomes an absolute URL to `tree/mc/26.x/plans/completed`.
- **D4, no merges between `master` and any band, either direction, ever.** `master` is written only by
  `scripts/master-docs.py`. AGENTS.md *Multi-version* item 1 says so (this commit); the §85 plan's 85.K text is
  superseded by this section.
- **D5:** the propagation-guard retirement the old 85.K text asked the owner to confirm was confirmed as R-al and
  committed as `7736960bc` (85.D.0); it reaches `origin` with this push. Nothing more to confirm.
- **D6:** no branch for `master`'s frozen 26.3 code: tag `mc26.3-v1.5.2` keeps it (the no-new-branches rule).

**After the release, before any band push:** the first `mc/26.x` commit after the 2.0.0 push is
`mod_version=2.0.1-SNAPSHOT`. A bare `2.0.0` on a newer commit fails CI by design (R-t).

**Milestones (each stops for owner review):**
```
K1  on mc/26.x, after the 2.0.1-SNAPSHOT bump, nothing pushed:
    + scripts/master-docs.py          D2
    + scripts/test_master_docs.py     every refusal fed its bad input; ref unchanged asserted
    + master-docs/BANDS.md            the band table (from `gh release list` + gradle.properties, measured)
    + master-docs/AGENTS.md           master's purpose, where work happens, D4
    + master-docs/.gitignore
    ~ README.md                       D3 link; a line pointing to BANDS.md
    ~ AGENTS.md                       Multi-version + Skills/Memory notes: master written only by the script
    ~ TODO.md                         this section's RESULT
    proof: test_master_docs.py exit 0 + the allowlist mutation seen red; the dry run's list and counts
           pasted here; gate 1 common (the README / wiki guards still pass)
K2  `scripts/master-docs.py --force` builds the strip commit on LOCAL master; `git ls-tree -r master` == D1;
    then, on the owner's go, `git push origin master` (8 commits; head = the strip: no release.yml and no
    drift-audit.yml at head). Verify: `gh run list --branch master` shows no run for the new head; the raw
    schema URL serves 200 and its `$id` equals that URL; the repo landing page renders README + BANDS.md.
```

**Rollback:** before the push, `git update-ref refs/heads/master 53e93483f` (the script prints the exact old SHA).
After the push, **fix forward** with the script: a `git revert` of the strip would restore `release.yml` at `master`'s
head and fire the run finding 3 describes, so any revert must drop `.github/workflows/release.yml` in the same commit.
Never a force push to `master` (an absolute stop).

**Until K2 lands:** the weekly drift audit on `origin/master` stays red (finding 2). Stopping it early means
`gh workflow disable "Band drift audit"` (undo: `gh workflow enable`), a repo-settings change: an owner call, asked at
this milestone's stop, not done.

**NOT doing:** creating, deleting or renaming any branch; moving or deleting any tag; touching a frozen band; a build,
test or workflow on `master` (docs only, nothing to run); moving the band's doc guards; 85.L (its own step); any push
in K1.

- **K1 RESULT (sessions 147 + 148, 2026-12-01): built, `cee63847d` (2.0.1-SNAPSHOT) + `664e532e7`.** Proof re-run
  in session 148 on the committed tree:

  | check | result |
  |---|---|
  | `scripts/test_master_docs.py` | 19 / 19 OK, exit 0 |
  | mutation: the allowlist check returns `[]` (accept everything), the test run against that copy | **killed**: 2 FAIL (`test_allowlist_check_itself`, `test_refuses_a_path_outside_the_allowlist`) |
  | dry run on the real repo, `python scripts/master-docs.py` | exit 0; master's next tree **30 files: add 4, change 21, remove 1275**; `master` unchanged at `53e93483f` |
  | gate 1 common + fabric, Python script suite (s147 `k1.txt`) | exit 0, exit 0; 98 Python tests OK |

- **K2 RESULT (session 149, 2026-12-01): `master` is docs only, pushed.** `python scripts/master-docs.py` (dry run)
  printed the K1 numbers again (30 files; add 4, change 21, remove 1275), then `--force` wrote
  `53e93483f` → **`e5ab51a6e`** (*"docs: master from mc/26.x 69e923fdf6d6"*). Checked outside the script before the push:

  | check | result |
  |---|---|
  | `git ls-tree -r master` against D1 | 30 paths: the 8 named files + 22 `wiki/`; **0 outside the allowlist**; `.github/` holds `FUNDING.yml` only |
  | blobs against the band | `wiki/` tree id equal to `mc/26.x:wiki`; README, LICENSE, McMMO.png, `.gitattributes`, `FUNDING.yml` equal; BANDS / AGENTS / `.gitignore` equal `master-docs/*` |
  | second dry run | *"master already matches mc/26.x: nothing to write"* (add 0, change 0, remove 0) |
  | `git push origin master` | fast-forward `b86c807ff..e5ab51a6e` (8 commits), exit 0, no force |
  | `gh run list --branch master` | **no run** for `e5ab51a6e` (newest is the 2026-11-30 drift audit on `b86c807ff`); no run on any branch from the push |
  | raw schema URL | HTTP 200, `$id` equals the URL |
  | landing page | `repos/…/readme` serves `README.md` blob `a8b73abc` (the band's); raw `BANDS.md`, `AGENTS.md` 200; `v2.0.0+26.1-26.3` still Latest |

  The weekly drift audit no longer exists at `master`'s head (and stays disabled). **From here, `master` changes only
  through `scripts/master-docs.py --force` + a fast-forward push.** Undo after the push: fix forward with the script.

- **85.L RESULT (session 150, 2026-12-01): the three `26.x` `v1.5.2` releases are deleted; their tags stay.**

  | step | result |
  |---|---|
  | targets (`gh release view`) | `mc26.1.2-v1.5.2` (id 399648016), `mc26.2-v1.5.2` (399648097), `mc26.3-v1.5.2` (399649511); 2 assets each; none Latest; none immutable |
  | backup | `C:/Users/tyler/Repos/mcMMO-release-backup-2026-12-01/<tag>/`: both jars, `release.json` (full metadata + body), `notes.md`; `RESTORE.md` = the exact `gh release create <tag> --verify-tag --latest=false …` per release |
  | backup verified | **6 / 6**: SHA-256 == GitHub's asset `digest`, size equal, `zipfile.testzip()` clean (866 – 929 entries each); exit 0 |
  | `gh release delete <tag> --yes` (no `--cleanup-tag`), one at a time | exit 0 × 3; each `gh release view` → *release not found* |
  | tags on `origin` after | `53561ea93`, `a66a90ed9`, `ad462bdf9`: unchanged |
  | read back | `gh release list`: 8 left (2.0.0 Latest, `mc1.21.11-v1.5.2`, six `v1.4.0`), none touched; API `releases/latest` = `v2.0.0+26.1-26.3`; `tree/mc26.3-v1.5.2` 200 |

  Docs: README, Building-from-Source and `BANDS.md` already said *"their v1.5.2 releases were removed, the tags kept"*
  (written in K1), and are true now. Fixed in this commit: AGENTS.md's band table and its *"release stays
  downloadable"* line; TODO *What ships today*. No `master`-synced file changed (the script's dry run: nothing to write).

**M4 — `eol=lf`, so the proven jar is the shipped jar (session 151, plan).** *Why:* §98 M3 found 2.0.0's CI jars differ
from the locally proven ones in 11 – 12 resources: `* text=auto` + `core.autocrlf=true` checks text out CRLF here and LF
on CI's ubuntu runner, and `processResources` copies bytes verbatim. **Measured 2026-12-02:** the index is clean (1719
`i/lf`, 3 binary, 2 empty; no `i/crlf`), so no committed content changes; the working tree has 678 `w/crlf` (609 Java,
26 yml, 2 json, 1 toml, …) and 3 `w/mixed` (`treasures.yml`, `settings-ids.txt`, `jar-linkage-check.py`).

**Decisions (mine):** `* text=auto eol=lf` for **every** text file, not a per-extension list: a list misses the next
resource type, and Java sources carry no CRLF dependency. `*.bat text eol=crlf` (`cmd` needs it); `*.jar binary`
(the wrapper jar is detected binary today, now it is declared). Kept: `*.png`, `*.wav` binary, `*.sh` eol=lf.
```
~ .gitattributes                     the rules above
+ scripts/test_gitattributes.py      (a) `git check-attr` says eol=lf for every tracked text resource under
                                     */src/main/resources (floor: >= 400 files) and crlf for gradlew.bat;
                                     (b) every tracked resource's working-tree bytes have no CR its index blob
                                     lacks (the actual divergence: fails here, passes on CI); CI runs it with
                                     the other scripts/test_*.py
  working tree                       re-written to LF only where CRLF->LF of the file == its index blob ==
                                     HEAD's (a lossless, script-checked rewrite; never .gitignore)
~ TODO.md                            this plan + RESULT
```
**Proof:** the test red on the old `.gitattributes` (mutation) and green on the new; gate 1 (`:common` + every loader
on the active node) unchanged; push the snapshot, then CI's `release-jars` artifact SHA-256 == the local
`:releaseJars` output, jar by jar; `master-docs.py` dry run (only `.gitattributes`) then `--force` + fast-forward push.
**Undo:** before the push, `git revert`; the working-tree rewrite needs none (each file equals its committed blob).
**NOT doing:** re-encoding any committed blob, touching `.gitignore`, a release.

- **M4 RESULT (session 151, 2026-12-02): a local release jar is CI's, byte for byte.** Two causes, two commits:

  | step | result |
  |---|---|
  | `scripts/test_gitattributes.py` | red on the old `.gitattributes` (3 fail incl. 27 CR resources), green after; mutations: old `.gitattributes` 2 FAIL, one injected CRLF line 1 FAIL; Python suite 102 / 102 |
  | working tree | 678 files re-written LF, each == its index blob == HEAD's (0 refused); `git diff --cached` empty |
  | gate 1, node 26.3, every branch | exit 0 × 4; common 2471, fabric 54, neoforge 18, forge 29 (== the last figures); `ci_junit_totals.py` exit 0 |
  | `3bcbf8887` pushed; CI 46829517388 | green, release skipped; **jars still differ**: 1 / 1157 entries, `META-INF/jarjar/metadata.json`, 307 B CRLF local vs 291 B LF, all 3 nodes |
  | cause 2 | ModDevGradle's and ForgeGradle's jarJar **generate** that file with the platform separator; no attribute reaches it |
  | `39d21e3fd` | `ReleaseJarMerge.PLATFORM_EOL_TEXT`: exact paths read CRLF as LF (merge + verify); self-test: CRLF + LF merge ships LF, C4 (CRLF outside the list) refused; mutations: empty list fails the first, canonicalize-all gets C4 accepted |
  | CI 46830556599 on `39d21e3fd` vs local `:releaseJars` of the same commit | **identical, 3 / 3**: 26.1-26.1.2 `be740b51…`, 26.2 `3c0ab809…`, 26.3 `0f08d4b1…`; release skipped; `v2.0.0+26.1-26.3` still Latest |
  | `master` re-sync | dry run: change `.gitattributes` only (30 files); `--force` `e5ab51a6e` → `fe65cb38a`; blob == band; pushed ff, no run, schema 200 |

  The local 2.0.0 proof jars (`b76063b3…` etc.) blocked `releaseJars` (its stranger-file guard) and were **moved**, not
  deleted, to `C:/Users/tyler/Repos/mcMMO-proof-jars-2.0.0-local/` (sha256 checked after the move; `README.txt` = undo).

**Session 151 (owner, 2026-12-02):** same words. Asked up front (session 150's yeses not inherited), all **yes**: M4
full (commit, snapshot push, CI-vs-local jar hashes, `master` re-sync); M5 close-out with a snapshot push; M6 close
GitHub issue #22 with a cited comment (88.B `6578b80f3`, in `v2.0.0+26.1-26.3`) after re-checking its proof.

**Session 150 (owner, 2026-12-01):** same words. Asked up front (session 149's yeses not inherited), all **yes**: M3 85.L
(backup first, tags kept, docs fixed); M4 `.gitattributes` `eol=lf`, commit + push (snapshot) + `master` re-sync; M5
close-out (85.M (a) docs against what 2.0.0 shipped, the Latest row, the pins, §85 done + archive), push (snapshot).

**Session 149 (owner, 2026-12-01):** same words. Re-asked up front (session 148's yeses not inherited), all **yes**:
K2 strip + push; 85.L after a verified backup, tags kept; M4 commit + push (snapshot).

**Session 148 (owner, 2026-12-01):** *"continue with the project, ask any questions early, you make the major
technical decisions"*. Asked up front, all **yes**: M1 push `mc/26.x` (snapshot, CI only) + the live wiki push; M2
K2; M3 85.L. **M4, mine:** `.gitattributes` `eol=lf` on resource types so the proven jar is the shipped jar (§98 M3).

---

## Open rows — everything not done, in one place

*Collected by §86 from the closed sections they were raised in. Closed rows move to an archive at each cleanup (the
last eleven to the section-94 archive, §95); only open ones stay here.*

**Ruling 39 (session 103): every row here is done before 2.0.0 ships**, in the order of *What's left before 2.0* (top
of this file). §88, §90, §92, §93 and §94 are done; what remains is these rows, then 85.J release plumbing (2.0.0),
85.K `master` strip, 85.L the old per-line releases, 85.M docs.

- [x] ✅ **Closed by §96 (session 142, `142d8bad5`):** a landed hook is `onGround()` every other tick, and the poll
      could lock on the off tick; `Fishing.landed()` holds on both. Moves to an archive at the next cleanup.
      Was: 🔴 **Gate 15 `fishing.ice_fishing` goes INCONCLUSIVE intermittently: *"no cast settled in 3 rounds"*** on the
      *"Fishing 50, ice over stone"* cast. Seen three times, each time passing on a re-run: 88.C C.4 (forge 66.1.0
      grid), §94 M2 (forge 66.1.9 whole registry, run 1), §93 L1 (fabric 0.19.5 whole registry, run 1). It blocks
      85.J, whose release proof is the whole registry on every cell with no INCONCLUSIVE. **Data so far:** a PASS line
      keeps the scenario's `ctx.note`s, the INCONCLUSIVE line did not, so no failing occurrence has them. L1's run 2
      PASSED with one retried cast: *"the hook never settled ((2388.5, -60.0, 6.5)); cast again"*, a hook at rest at
      y −60.0 that is neither `isInWater()` nor `onGround()`. So the likely cause is a hook stuck on the ice (or the
      ice / water boundary) three casts in a row. **First step:** make an INCONCLUSIVE keep its notes, then read where
      the hooks stopped; do not raise `CASTS` blind.
- [ ] **Pre-release pins, each dated at its pin (AGENTS.md *Build matrix*).** Re-check each at every band change.
      **Re-checked 2026-11-25 (§95): nothing to move.** NeoForge's newest for 26.1 / 26.1.1 are still `26.1.0.19-beta` /
      `26.1.1.15-beta`; Forge promotes no `-recommended` for 26.1 / 26.1.1 (`-latest` = the pins); Quilt's newest
      release is still 0.30.2 (its newest beta is now `0.31.0-beta.6`).
  - NeoForge `26.1.0.19-beta` / `26.1.1.15-beta`, the 26.1.2 node's floors for 26.1 / 26.1.1 (2026-10-28): NeoForge
    has no release on those lines. Move each to a release if one ships (`maven.neoforged.net` metadata).
  - Forge `62.0.9` / `63.0.2`, the 26.1.2 node's floors: `-latest`, not `-recommended`. Move if Forge promotes a build.
  - ✅ **Moved by §94 M2 (session 129):** Forge 26.3 pin and floor `66.1.0` -> **`66.1.9`** (`-recommended` and `-latest`,
    2026-11-19), with that node's gates 1, 2, 3, 14 and 15 (whole registry) on Forge. Was: pinned `66.1.0`, and Forge now promotes **`66.1.8` as `-recommended`** (promotions, 2026-11-18, §92 M2).
    The rule takes `-recommended`: move the pin (and `forge_range.26.3`'s floor) with that node's full proof.
  - `quilt_dev_loader_version=0.31.0-beta.4`, the Quilt **dev** run only (2026-10-29, 85.F ruling 7): Quilt
    0.30.1 / 0.30.2's dev mode never runs mcMMO's entrypoint. Move to a release that does, then drop its
    `ReleaseOnlyPinsTest.ALLOWED` entry.
- [ ] **85.M — the release jar names reach the docs, and the live wiki.** ✅ **Written by §95 M2 (session 141):**
      README, Installation (requirements, the per-loader minimums table, steps per loader), Building-from-Source
      (Stonecutter tasks, `build/release/`, the branch table), Home and the per-loader lines elsewhere; "26.x jars" now
      reads "2.0 jars" throughout. **Still open, at 85.J:** (a) check the docs against what 85.J actually ships: the
      jar names, the tag (`v<version>+26.1-26.3` in Building-from-Source and README), and the minimums table against
      `gradle.properties`; (b) ✅ **the live wiki push, done session 148:** backup `9a39e445b` verified
      (`C:/Users/tyler/Repos/mcMMO-wiki-backup-2026-12-01.git` + `.bundle`, *"complete history"*); the committed
      `mc/26.x` `wiki/` blobs (22 files: 15 changed, 6 added, 1 unchanged, 0 removed) pushed as `c9f5b2716`, a fast-forward; the
      live tree's blob set equals `mc/26.x:wiki/`; Home, Cooking, Mod-Compatibility and Installation serve 200 with the
      2.0 text. Undo: a `git revert` commit on the wiki, never a force push; (c) 85.M's
      own list (master's README naming each band): folded into 85.K as `BANDS.md` (§99 D1).
- [ ] 🔴 **The `Latest` release badge race** (§80, §81): won by the wrong band twice. 85.J replaces the per-line
      `release.yml` with one band release, which takes away the race's subject. Verify that at 85.J rather than
      fixing the old workflow.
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
| 8 | `ci-watch.sh` | after a push; meaningful again once 85.J's workflow exists |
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
| R2 | CI time | ✅ closed (session 103): the repo is public, so standard GitHub runners cost no minutes. The ~146 runner-minutes per push CTCL measured cost wall-clock time, not money |
| R11 | A release fails and nobody finds out | 🟡 `ci-watch.sh` reports four states, but it is still a person running a command. A real close needs a notification |
| R12 | A skill is inert on a version and nothing says so | 🟡 `SkillAvailability`'s registry-probed `GATED` map + `SkillGatePartitionTest`. The map is hand-maintained; forgetting it is loud. Only `SPEARS` fires on a real version |
| R15 | A wrong per-node pick fails at **runtime**, past every compile and unit test | 🔴 the only guard is booting every version in each jar's range on every loader (gates 3 + 14), which 85.I and 85.J do |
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
- **Line endings:** `TODO.md` is LF; `AGENTS.md`, `README.md` and `wiki/` are CRLF in the working copy
  (`core.autocrlf=true`). A byte-level splice must keep the file's own ending. MSYS `grep`/`sed` strip the CR they
  emit; measure bytes in Python.
- **One Gradle task per invocation on Windows** for suites (DOS error 1455 when several nodes' test JVMs start at
  once), and `--no-parallel` for node builds.

---

## Deferred (explicitly out of scope)

- **NeoForge / Forge / Quilt on `1.21.x`.** That line is frozen and Fabric only (R-ad). On `26.x` they are §85's work.
- **The whole `1.20` line, and anything older** (R-x, 2026-08-20). ⚠️ Withdrawn on **scope**, not on measured cost:
  no `1.20` cost figure exists in this repo, and none may be written from memory.
- **Snapshot targets.** AGENTS.md *Build matrix*: full releases only, and no declared range that admits a snapshot.
- **Test-suite split by cost** (old Phase 4.4). Trigger: any node's build exceeding ~30 min.
