# Multi-Version Support — Development TODO

**Scope (§85, owner 2026-10-27):** **one development branch, `mc/26.x`**, a Stonecutter build with nodes `26.1.2`
(ships `26.1` – `26.1.2`), `26.2` and `26.3`, on **Fabric, Quilt, NeoForge and Forge**. Every other branch is
**frozen**: kept, its release still downloadable, no fixes or back-ports unless the owner names one (R-ad, R-al).
`1.21.x` stays Fabric only. The `1.20` line is out of scope on **scope grounds, never measured** (R-x).

**Strategy:** the CTCL layout (R-ae). `master` ends as docs and band-neutral tooling with no mod code (85.K). A new
Minecraft version joins `mc/26.x` as a Stonecutter node once its full suite passes and it boots. A new band branch
only for a major code change. Jars: **one per Minecraft line, each carrying every loader** (R-af revised, 85.I).
AGENTS.md *Multi-version discipline* is the binding text; this file tracks the work.

> **Archives — TEN files.** They hold the evidence this file summarises. **Do not re-derive a number that lives in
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

---

## 🔴 WHERE THIS STANDS RIGHT NOW — read before touching anything

🔑 **This block carries COMMANDS, not values.** Its earlier editions went stale five times, each time because the
commit that changed a status never updated the sentence stating it (§82). The newest dated status is the top
*RESULT* line in the newest open section (*What's left before 2.0* names it), and `.agent/memory/state.md` in this
working copy.

| question | run this — never quote the previous answer |
|---|---|
| where development happens | `mc/26.x`. All code lands there (AGENTS.md). 🔴 **Do not push it before 85.J**: it still carries the old per-line `release.yml` |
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

**Nothing from `mc/26.x` yet.** Its first release is 85.J. What players can download is the frozen bands' last
releases, one jar per band, Fabric only:

| branch | Minecraft | final release |
|---|---|---|
| `master` (26.3 code until 85.K) | `26.3` | `v1.5.2` |
| `mc/26.2` | `26.2` | `v1.5.2` |
| `mc/26.1.2` | `26.1` – `26.1.2` | `v1.5.2` |
| `mc/1.21.11` | `1.21.11` | `v1.5.2` |
| `mc/1.21.1`, `mc/1.21.3`, `mc/1.21.4`, `mc/1.21.5`, `mc/1.21.8`, `mc/1.21.10` | `1.21` – `1.21.10` | `v1.4.0` |

Tag shape `mc<VER>-v<mod_version>`. ⚠️ The table states the **shape** of what shipped. `gh release list` is the
answer; re-measure before repeating a version. 85.L deletes the three `26.x` per-line releases once the band release is
verified (owner ruling, jars backed up first).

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

*Rewritten by §91 from §90's* The road to 2.0 *(verbatim in the section-90 archive). Each item's detail is in the
section or open row it names. Update this list in the commit that changes a status.*

1. ✅ **§90**, the clean break + the comment-keeping writer (session 105).
2. ✅ **§88, the owner's feature requests.** 88.A, 88.B, 88.D and 88.E are done (sessions 106 – 113). **88.C** (modded
   items and blocks) is done (sessions 114 – 123; C.7, the mod-author docs + JSON Schema, session 123). Owner accepted
   C.7 (session 124).
3. **Open rows I can close** (*Open rows* below; the rest are **§94**, session 128): ✅ gate 15's whole-registry timeout and its order-dependence
   (§92 M1, session 125); ✅ the YAML Repair / Salvage `short` durability wrap and ✅ enchantment ids keyed by path (§94 M1); the
   ✅ comment pass; ✅ re-check the pre-release pins (§94 M2: Forge 26.3 -> 66.1.9); ✅ gates 4 / 12 retired, replaced by
   gate 16 (§94 M3a); ✅ re-check the Forge mooshroom-shears patch (§92 M2: 64.1.6 still dupes); ✅ the stated coverage
   gaps, each closed or given a written disposition (§94 M3b / M3c: gate 15 `respawn.session` on all four loaders);
   ✅ the `Backport-of:` trailer row (closed as not applicable, §94 M2). The pre-release pin row stays open by nature
   (re-checked at every band change).
4. ✅ **The live play-test and the Forge report** (§92 M2, session 126): the play-test was done by me in the real
   client as gate 15 scenarios + gate 14 screenshots (owner, session 124: *"you test theem"*) and found two defects,
   both fixed; the Forge report is **not filed** (owner, session 126: *"skip reporting it to them"*).
5. **Multi-language support** (owner, session 127, 2026-11-18: *"before we do the final release we should add multi
   language support"*). Tier 2; planned as its own section before any code. **Today, measured:** every chat / command
   message goes through `LocaleLoader`, which loads **only** `locale_en_US.properties` (1570 lines) and pins
   `Locale.US` whatever the player's language; the client-side `assets/mcmmo/lang/en_us.json` (339 keys: the settings
   screens) is English only; the advancements are not yet counted. `legacy/` carries no translations. **Technical
   direction (mine):** each message in the **player's own** client language (the language the client reports to the
   server, so a singleplayer world and a server with players in different languages both work), English as the
   per-key fallback, a guard that every locale's keys and `{0}` placeholders match English, and gate 15 scenarios
   that see a translated message in game. Owner answered (session 127): upstream mcMMO's translations + AI gap-fill,
   every upstream language (20 + English). Plan and milestones: **§93**.
6. **85.J release:** CTCL's `release.py` + `ci.yml`, `mod_version=2.0.0`, tag `v2.0.0+26.1-26.3`, release notes that
   lead with the clean break, the jar-name docs (moved up from 85.M). Then the full release proof (gates 3, 14, 15 on
   every loader × version, plus control), recorded here. **Push on the owner's go only.**
7. **85.K** (`master` stripped to docs + tooling), **85.L** (delete the three superseded `26.x` per-line releases:
   an owner call, jars backed up first), **85.M** (docs per loader), after the release is published and read back.

---

## §8.3, §9, §22 – §84, and §85's finished milestones — closed, and where the reasoning lives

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

🔑 **How to resolve a `§n` reference with no heading in this file:** §87's 87.E0 – 87.F, §89, §90, 88.A / 88.B / 88.D / 88.E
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
| **88.C C.1 – C.5** (115 – 119) | modded items and blocks | ✅ per-stop table in §88.C; the design (C-D1 – C-D8) stays live there |

---

## §85 — `26.x` on Fabric, Quilt, NeoForge and Forge, in the CTCL layout; `1.21.x` frozen — ⬜ IN PROGRESS (85.A – 85.I + R-am done; 85.J – 85.M after §88 and the open rows)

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
85.K master     AFTER 85.J's first release is published and read back:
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

## §88 — owner feature requests (session 77, 2026-11-10) — ✅ DONE (88.A, 88.B, 88.D, 88.E done sessions 106 – 113; 88.C sessions 114 – 123); before 85.J under ruling 39

**Owner, 2026-11-10, while C6c-1's gate 1 ran:** four features, *"add these things to the end of the todo list."*
Placed after everything else (§87, then 85.J – 85.M). ⚠️ Re-ask at §88's start whether any of it must ship in the
first 26.x release (that would move it before 85.J). Each is its own stop: measure + plan (Tier 2 for 88.C), then
code, a test that fails when it breaks, the dev smoke, and a gate 15 scenario where it is in-game behaviour.

**Owner answers (session 105, 2026-11-15), asked at the session's start:**
- **88.E:** I propose a design per ability at 88.E's design stop (effect, gesture, unlock rank, cooldown); no code
  before the owner's yes.
- **88.C: full scope** for 2.0: the mod-author file covers XP, bonus drops, repair and salvage, not XP only (my
  recommendation was XP only). The schema is a public contract, so 88.C's design stop fixes it with versioning first.
- The *"re-ask whether any of it must ship in the first release"* line above is closed by ruling 39: all of §88 ships
  before 2.0.

The request table and the four finished stops (**88.B**, **88.A**, **88.D**, **88.E**) are verbatim in the
section-90 archive (moved by §91); their one-line outcomes are in the closed-sections table.

### 88.C — modded items and blocks: tag defaults + a mod-author file (session 114, Tier 2) — ✅ DONE (C.0 – C.5 sessions 114 – 119; C.6a / C.6b sessions 120 / 122; C.7 session 123)

**Restore point:** `14cc22c07`. This stop writes only TODO.md + `.agent/memory/`; nothing to undo in code.

**Owner, session 105:** full scope: the mod-author file covers XP, bonus drops, repair and salvage. The schema is a
public contract, so it is fixed here, versioned, before any code.
**Owner, session 114 (asked at the start):**
1. An unconfigured modded **ore** pays **tier-scaled** Mining XP from its harvest tag (numbers in `experience.yml`).
2. Unconfigured modded gear: **Repair and Salvage both automatic** (my recommendation was Salvage opt-in; see C-D6 for
   how the automatic quantity is kept from minting materials).
3. An unconfigured modded **hostile mob** pays a **1.0** combat multiplier (today 0).
4. **`/mcmmo inspect`**: yes.

#### Measured (2026-11-15, `mc/26.x` at `14cc22c07`)

- **Every lookup strips the namespace.** `ConfigStringUtils.getMaterialConfigString` / `getConfigEntityTypeString`
  drop it, and `ItemUtils.idPath` / the `BlockRules` callers pass a bare path into `MaterialMapStore`. So
  `othermod:diamond_ore` silently pays vanilla Diamond_Ore's 2400, `othermod:iron_sword` is an iron sword (Swords skill,
  iron tier, repair table row), and a player cannot configure one without also configuring the other. 🔴 This is a
  defect today, not only a missing feature.
- **Classification is hardcoded vanilla paths** (`MaterialMapStore`, 1446 lines): `isSword`, `isPickAxe`, `isOre`,
  `isIntendedToolPickaxe`, `isTreeFellerDestructible`, armor tiers … A modded sword is not a sword; a modded ore is
  not an ore; Super Breaker ignores a modded pickaxe block with no Mining XP row.
- **XP / bonus drops / combat** come from `experience.yml` + `config.yml` via the bare config string. An explicit
  `0` is **dropped at load** (`ExperienceConfig`: `if (xp > 0) put`), so "absent" and "disabled" read the same. An
  unlisted MONSTER pays **0** (`CombatXp.baseXp`), OTHER 1.0, ANIMAL `Animals` 1.0.
- **Repair / salvage** tables come from `repair.vanilla.yml` / `salvage.vanilla.yml`, keyed by path; quantities from
  `SkillUtils.getRepairAndSalvageQuantities`, a suffix table (`_sword` → 2 …) that never reads a recipe.
- **Load point:** `ConfigBootstrap.loadAll` at server start (`McMMOMod.onServerStarting`), once per world session.
  Registries, tags and the server's data packs are all bound by then. **No reload listener exists on any loader.**
- **Tags, from each node's jar** (26.1, 26.1.1, 26.1.2, 26.2, 26.3): `minecraft:swords|axes|pickaxes|shovels|hoes|
  spears`, `minecraft:enchantable/bow|crossbow|trident|mace`, `minecraft:head_armor|chest_armor|leg_armor|foot_armor`,
  `minecraft:mineable/*`, `minecraft:needs_stone_tool|needs_iron_tool|needs_diamond_tool`, `minecraft:logs`,
  `minecraft:crops` on **every** node. ⚠️ `minecraft:ores` is **26.3 only**; earlier nodes need the `c:ores`
  convention tag (Fabric API + NeoForge ship it; Forge to be measured at C.2).
- Every modded tool already declares its anvil repair material in the `minecraft:repairable` item component, and its
  durability in `max_damage`.

#### Decisions (mine, under the owner's "you make the major technical decisions")

- **C-D1 The file is a data-pack resource**, `data/<namespace>/mcmmo/compat/<any>.json`, which a mod ships as a plain
  resource in its own jar (every loader adds mod jars as data packs) and a modpack can ship in a data pack. No compile
  or runtime dependency on mcMMO; a mod without mcMMO installed is unaffected. Rejected: a file in `config/` (that is
  the player's, and a mod cannot ship into it); per-loader entrypoints (four APIs, and Quilt/Fabric/Forge differ).
- **C-D2 Read in `common` at server start**, from `MinecraftServer.getResourceManager().listResources("mcmmo/compat",
  …)`, beside `ConfigBootstrap.loadAll`. Vanilla API only, so **no per-loader code**. Like the YAML, it takes effect
  per world session: `/reload` and `/datapack enable` mid-session do not re-read it (documented, NOT doing below).
- **C-D3 Precedence, per (table, id):** player YAML (an explicit key, **0 / false included**) → mod files (data pack
  order, later wins; every override logged naming both files) → tag defaults → nothing. 🔑 **Mod files and tag
  defaults apply only to non-`minecraft` ids.** Vanilla content is the shipped YAML's and the player's alone: a mod
  file entry naming a `minecraft:` id is rejected (WARN), and a `#tag` entry expands to its non-`minecraft` members
  only (one INFO count line), so a mod cannot re-balance vanilla behind the player's back, and a player who deleted a
  vanilla row is never overruled by a default.
- **C-D4 Namespace-correct keying.** A bare YAML key (`Diamond_Ore`) means **`minecraft:` only**; a modded id is
  keyed by its full id (`"create:zinc_ore": 900`, quoted). `MaterialMapStore`'s vanilla lists answer for `minecraft:`
  ids only. A bare YAML key that matches no vanilla id but does match a loaded modded path is WARNed with the namespaced
  spelling to use. 2.0 is the clean break (§90 moved every 1.x config root aside), so no migration is owed. An id whose
  path contains `.` cannot be a YAML key (the YAML path separator): WARN naming it; the mod file handles it.
- **C-D5 Schema v1** (one document per file, every table optional, additive tables need no bump):

  ```json
  {
    "format": 1,
    "block_xp":    { "mining": { "examplemod:ruby_ore": 1300, "#examplemod:ruby_ores": 1300 },
                     "woodcutting": {}, "excavation": {}, "herbalism": {} },
    "bonus_drops": { "mining": ["examplemod:ruby_ore"], "woodcutting": [], "herbalism": [] },
    "combat_xp":   { "examplemod:goblin": 2.5 },
    "repair":  { "examplemod:ruby_sword": { "material": "examplemod:ruby", "minimum_level": 0,
                                            "xp_multiplier": 1.0, "minimum_quantity": 2 } },
    "salvage": { "examplemod:ruby_sword": { "material": "examplemod:ruby", "maximum_quantity": 2,
                                            "minimum_level": 0, "xp_multiplier": 1.0 } }
  }
  ```

  Validation, never silent: `format` missing / not an integer / **higher than this mcMMO knows** → the whole file is
  rejected with one ERROR naming file and format (a newer file is refused, never half-read). Unknown top-level table
  or skill → WARN, skipped (forward-compatible additions). Each bad entry (unknown id, wrong type, negative number,
  `minecraft:` id, `0` XP from a file) → WARN naming file + entry, that entry skipped, the rest kept. One INFO summary
  line per file: accepted / rejected counts. A JSON Schema file and a worked example ship in `wiki/`.
  `format` is bumped only for an **incompatible** change; mcMMO keeps reading every older format it ever shipped.
- **C-D6 Tag defaults** (non-`minecraft` ids only; each number a new `experience.yml` / `config.yml` key):
  - Classification: an item in `#minecraft:swords|axes|pickaxes|shovels|hoes|spears` or
    `#minecraft:enchantable/bow|crossbow|trident|mace` is that weapon / tool for every skill, super ability and
    sub-skill; `#minecraft:head_armor` … `foot_armor` is armor (Unarmored, Repair item type). A block in
    `#minecraft:mineable/pickaxe` is Super Breaker's; in `#minecraft:leaves` Tree Feller's.
  - **Mining XP, ores** (`#c:ores`, plus `#minecraft:ores` where it exists): `needs_diamond_tool` 2400,
    `needs_iron_tool` 1300, `needs_stone_tool` 900, none 400 (owner answer 1). Mining bonus drops on.
  - **Woodcutting XP, `#minecraft:logs`:** 70 (Oak_Log's), bonus drops on. **Herbalism, `#minecraft:crops`:** 50
    (Wheat's), bonus drops on; replant follows vanilla's age property as for vanilla crops.
  - **Combat, an unlisted modded MONSTER:** 1.0 (owner answer 3); ANIMAL / OTHER keep today's 1.0 fallbacks.
  - **Repair, automatic** (owner answer 2): an item with `max_damage > 0` and a `minecraft:repairable` component is
    repairable with any member of that set; minimum level 0, XP multiplier 1, minimum quantity = the salvage count
    below, else the suffix table, else 1.
  - **Salvage, automatic** (owner answer 2), quantity rule so it can never mint: the number of ingredient slots that
    accept the repair material in a crafting recipe (shaped / shapeless) or the smithing addition that **produces this
    item**, read from the live `RecipeManager` at server start; the **smallest** over all such recipes; returned
    material = the first member of the repairable set that recipe accepts. No recipe consumes the material → **not
    salvageable**, one summary line + `/mcmmo inspect` says why. So salvage gives back at most what crafting it cost.
- **C-D7 One resolver, MC-free.** A new `config/compat/` package: `CompatFile` (parse + validate one JSON document
  → entries + diagnostics), `CompatTable` (merge YAML → files → defaults per (table, id), each value carrying its
  **source**), unit-tested without Minecraft. A thin `mc/compat/CompatLoader` does the MC part (list resources, expand
  tags, read components and recipes) and hands plain strings to the core. The existing getters
  (`ExperienceConfig.getXp`, `GeneralConfig.getDoubleDropsEnabled`, `CombatXp.baseXp`, the repair / salvage managers,
  `ItemUtils.is*`) consult it for namespaced ids; vanilla paths take today's route unchanged.
- **C-D8 `/mcmmo inspect`** (owner answer 4): held item + the block looked at (5 blocks) + the entity looked at: per
  table the value **and its source** (`experience.yml`, `mod file <ns>:<path> (pack <name>)`, `default: #c:ores +
  needs_iron_tool`, `none`). Player-only, no permission gate (singleplayer). Locale keys `Commands.Inspect.*`.

#### Milestones — each a stop for the owner's review

| stop | content | proof |
|---|---|---|
| **C.0** | this design | owner's yes |
| **C.1** | namespace-correct keying (C-D4) + explicit 0 / false kept for namespaced keys. Fixes the vanilla bleed-through on its own | unit: `othermod:diamond_ore` pays 0, `"othermod:diamond_ore": 5` pays 5, `othermod:iron_sword` is no iron sword; mutation |
| **C.2** | tag classification + tag defaults (C-D6 minus repair / salvage), new YAML keys; measure `c:ores` on Forge | unit over a fake tag view; gate 1 every node |
| **C.3** | schema v1 parser / validator + `CompatTable` precedence + `CompatLoader` for XP, bonus drops, combat | unit: every rejection path logs + is skipped, newer format refused, precedence chain, pack-order override logged |
| **C.4** | repair + salvage: automatic (component + recipe count) and file entries | unit: count rule incl. smithing + no-recipe refusal; mutation |
| **C.5** | `/mcmmo inspect` | unit on the source labels; dev smoke `@expect` |
| **C.6** | in-game fixtures (+ C.5's look-at `/mcmmo inspect` run by a real player: it needs one, so no console smoke reaches it): the probe jar (already on every loader's gate 14 / 15 classpath; to be confirmed) registers `mcmmo_probe:probe_ore` (`c:ores` + `needs_iron_tool`), `probe_sword` (`minecraft:swords`, repairable iron, 2-ingot recipe) and ships `data/mcmmo_probe/mcmmo/compat/probe.json` with a filed ore | gate 15 scenarios `compat.*` (tier XP, file XP beats tag, Swords XP from the modded sword, repair, salvage count) + `--control`, 4 loaders × 26.3; gate 3 (a new server-start path) |
| **C.7** | docs: `wiki/Mod-Compatibility.md` (for mod authors: path, schema, example, precedence, validation, inspect), the JSON Schema, README / `Configuration.md` links, caveat-expiry pass | links resolve; `BandDocsMatchRealityTest` |

**Rollback:** every stop is a local commit that `git revert`s cleanly (new package + getter edits; new YAML keys are
additive). Before each gate 14 / 15 run the 26.3 cells' shipped YAML is reset per the E.x routine (backup, cmp,
remove; undo = copy back), because C.2 adds `experience.yml` keys.

#### C.1 – C.5 (sessions 115 – 119): done, archived

Each stop's owner notes, plan, RESULT (gate totals, mutations, gate 14 / 15 runs) and NOT-doing list are verbatim in
the section-90 archive (moved by §91).

| stop | commit | what landed |
|---|---|---|
| C.1 | `4731d6116` | every registry lookup keyed by namespace: a modded id never reads a vanilla row |
| C.2 | `be7841a13` | tag classification + tag defaults for modded items, blocks and mobs |
| C.3 | `27ec43637` | mod compat files (schema v1): XP, bonus drops, combat values; precedence YAML → files → tags |
| C.4 | `9278b4383` | Repair + Salvage for modded gear: automatic from the repair component and recipes, plus mod-file entries |
| C.5 | `b5c1801c1` | `/mcmmo inspect`: what a block, item or mob is worth to mcMMO, and where each value comes from |

#### C.6 — in-game modded fixtures + `compat.*` scenarios (sessions 120, 122) — ✅ DONE: C.6a and C.6b (local commits)

**Owner, session 120:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.5. Asked at the start: **a modded hostile mob too: yes** (the probe registers a
monster on every loader, so the 1.0 modded-monster default is proven in game, not only by unit tests).
**Restore point:** `b5c1801c1`. Two stops (my call: the fixtures on four loaders are a reviewable unit by themselves,
and they touch every registry-wide sweep gate 15 already runs).

**Measured (2026-11-16):**
- `Item.Properties.setId / sword(ToolMaterial, float, float) / useItemDescriptionPrefix`, `ToolMaterial`'s public
  record constructor, `BlockBehaviour.Properties.setId / requiresCorrectToolForDrops`, `CropBlock(Properties)` +
  `getBaseSeedId()`, `EntityType.Builder.of(...).build(ResourceKey)`, `monster.zombie.Zombie(EntityType, Level)` +
  `createAttributes()`, `ZombieRenderer(Context)`: identical on 26.1.2 / 26.2 / 26.3 (javap).
- Fabric API 0.161.0+26.3: `FabricDefaultAttributeRegistry.register` (object-builder 24.1.9), `EntityRendererRegistry
  .register` (rendering-v1 27.0.14). NeoForge 26.3.0.99: mod-bus `RegisterEvent`, `EntityAttributeCreationEvent`,
  `EntityRenderersEvent.RegisterRenderers`. Forge 66.1.0 (EventBus 7): `RegisterEvent.getBus(context.getModBusGroup())`,
  static `EntityAttributeCreationEvent.BUS`, `EntityRenderersEvent.RegisterRenderers.BUS`. Other nodes: the build says.
- The probe jars: Fabric / Quilt mod id `mcmmo_probe`, NeoForge / Forge `mcmmo_gametest`. Content namespace is
  `mcmmo_probe` on all four (one set of data files, one set of ids in the scenarios); whether Forge / NeoForge log a
  namespace-mismatch line is measured in C.6a's gate 14 logs.
- 🔴 **16 sweeps in gate 15's scenarios iterate the whole registry or a vanilla tag** (`Anvils` ×3, `BlockSweeps`,
  `CombatAbilityScenarios` (`#minecraft:swords`/`axes` tiers), `CombatScenarios` (weapon matrix by tag), `Fishing`,
  `HerbalismScenarios`, `Husbandry` ×2, `KitchenBonusScenarios`, `Kitchens`, `MiningScenarios`, `Mobs`, `Taming` ×2).
  Probe content tagged `#minecraft:swords` would join the vanilla weapon matrix with expectations computed from a bare
  path. No gate script reads the compat / scan log lines (they were read by hand in C.2 – C.5).

**C.6a — the fixtures (stop 1).**
1. **`clientsmoke/fixture/ProbeContent`** (common's clientSmoke source, so every loader's probe compiles the same one):
   the ids and factories, handed to a per-loader sink in registry order (blocks, items, entity types). Content:
   - `mcmmo_probe:probe_ore`: `#c:ores` + `#minecraft:needs_iron_tool` + `#minecraft:mineable/pickaxe`, needs the
     right tool, drops itself. Tag default: Mining 1300, bonus drops on.
   - `mcmmo_probe:probe_filed_ore`: `#c:ores` + `#minecraft:needs_stone_tool` (tag default 900), **and** the probe's
     compat file pays it **1500** with bonus drops on: file beats tag, two distinct numbers.
   - `mcmmo_probe:probe_sword`: a sword on a probe `ToolMaterial` (durability **1600**, repaired with
     `#minecraft:iron_tool_materials`), `#minecraft:swords`, shaped recipe 2 iron ingots + 1 stick. 1600 sits between
     the vanilla ladder's diamond (1561) and netherite (2031) rungs, so a tier read from the repair material (iron)
     would be wrong and visible. Automatic Repair: iron ingot ×2; automatic Salvage: iron ingot ×2.
   - `mcmmo_probe:probe_crop` (a `CropBlock`, `#minecraft:crops`, seeds `mcmmo_probe:probe_seeds` as its block item,
     drops its seeds): tag default Herbalism 50, Green Thumb replant.
   - `mcmmo_probe:probe_monster`: a `Zombie` under its own `EntityType` (MONSTER), zombie attributes and renderer:
     unlisted modded monster → combat ×1.0.
   - Client assets reuse vanilla models (iron ore, coal ore, iron sword, wheat stages, wheat seeds); a lang file.
   - `data/mcmmo_probe/mcmmo/compat/probe.json`: `format 1`, the filed ore's 1500 XP and bonus drops.
2. **Per-loader registration** in each probe's entrypoint, **unconditional** (the probe is never on a player's install,
   and content cannot be half-registered: a registered mob with no renderer crashes the client). Fabric:
   `Registry.register` + attributes in `onInitialize`, renderer in the client entrypoint. NeoForge: the mod bus
   (`IEventBus` constructor parameter). Forge: `RegisterEvent.getBus(modBusGroup)` + the two static buses.
3. **Every vanilla sweep says so:** a `Vanilla` helper (`items()`, `blocks()`, `entityTypes()`: `minecraft:` ids only)
   replaces each of the 16 iterations; a tag-based sweep filters through it too. A ratchet test (common's test source
   set, like `RegistryKeyRatchetTest`) fails on any `BuiltInRegistries.<X>` iteration in `clientsmoke/scenario/`
   outside `Vanilla`. Rejected: letting the modded sword join the vanilla matrices (their expectations key by bare path
   and vanilla tier names; modded content gets its own scenarios in C.6b, where each expectation is stated).

**C.6a proof:** gate 2; gate 1 common ×3 + loaders 26.3 (+ the ratchet); `assemble` on every node of every loader
branch (the probe compiles on 26.1.2 / 26.2 / 26.3); gate 14 on Fabric, Quilt, NeoForge, Forge × 26.3, and from each
log: the tag scan counts include the probe's 2 ores / 1 sword / 1 crop, the compat loader reads **1 file, 0 refused**
with the filed ore's values, GearScan registers **1 automatic repair + 1 automatic salvage**, the vanilla self-check
line is unchanged, no ERROR; gate 15 `--only` the families whose sweeps changed, on one 26.3 cell (`mining.,
herbalism.,combat.,swords.,axes.,repair.,salvage.,fishing.,husbandry.,taming.` + Kitchens' prefix).

**C.6a RESULT (session 120, 2026-11-16, uncommitted tree on `b5c1801c1`) — ✅ DONE (local commit), NOT PUSHED; owner
review next:**
- `assemble`-equivalent `probeJar` on **every node of every loader branch** (9 jars, 26.1.2 / 26.2 / 26.3): exit 0, so the
  fixtures compile against every node; only pre-existing deprecations. Fabric API's `EntityRendererRegistry` is deprecated
  in 0.161.0: the probe uses vanilla `EntityRenderers.register`, which Fabric API's transitive access wideners open.
- Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2404 / 2400 / 2400**, 0 failures, stale_xml 0 (C.5 +
  `VanillaSweepRatchetTest` 2); fabric / neoforge / forge 26.3 = 54 / 18 / 29, 0 failures. ⚠️ The first chain run stopped
  on `stale_xml=1`: `--rerun` applies only to the task named before it, so `tagBoundTest` (the second suite) was served
  up to date from my build ten minutes earlier. The chain now re-runs both; the second run was clean.
- Mutation: one sweep (`Mobs.livingTypes`) back to `BuiltInRegistries.ENTITY_TYPE` → the ratchet FAILS naming
  `Mobs.java:62`; restored byte-identical.
- Gate 14 exit 0 on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3, and on **each**, read from
  the console: `registered 3 blocks, 4 items, 1 entity type under mcmmo_probe`; the tag scan `4 modded items, 3 modded
  blocks … sword=1 … ores=2 pickaxe_mineable=2 … crops=1`; `Mod compat files: 1 read, 0 refused; values: block_xp 1,
  bonus_drops 1`; GearScan `1 damageable modded items, 79 crafting / smithing recipes read; repair … + 1 automatic;
  salvage … + 1 automatic`; the vanilla self-check line **unchanged** (57 agree, mace, elytra, 18); **no WARN or ERROR
  names `mcmmo_probe`** on any loader (so registering under a namespace other than the Forge / NeoForge mod id is
  silent). This is the first in-game proof of an **accepted** mod compat file and an **automatic** modded repair /
  salvage entry, on all four loaders. Cell YAML dry run: 16 identical, 0 refused (nothing removed).
- Gate 15 `--only mining.,herbalism.,combat.,swords.,axes.,repair.,salvage.` on fabric-26.3: **56 / 56 PASS** with the
  fixtures live (the families whose sweeps the probe's sword, ores, crop, monster and repairables could enter). The
  other sweep edits are mechanical (compile + ratchet); the whole registry runs in C.6b.
- Review fix: five probe docs / metadata (`fabric.mod.json`, both `mods.toml`, three entrypoint javadocs) said the probe
  "does nothing" without its property; they now say it always registers the modded content.

**C.6b — the scenarios (stop 2).** `CompatScenarios`: `compat.ore_tier` (probe_ore → 1300 Mining XP, Mining only),
`compat.file_beats_tag` (filed ore → 1500, not 900), `compat.bonus_drops` (forced roll → a second drop of each ore),
`compat.sword_xp` (probe_sword hit → Swords XP, Unarmed unmoved), `compat.weapon_tier` (Serrated Strikes reaches the
ladder tier's target count), `compat.repair` (anvil + iron ingot restores durability, Repair XP), `compat.salvage`
(at most 2 iron ingots back, Salvage XP), `compat.crop` (mature crop → 50 Herbalism XP + replanted), `compat.monster`
(probe_monster hit → Combat XP at ×1.0), `compat.inspect.look_at` (a real player's `/mcmmo inspect` looking at the
probe ore holding the sword: the chat rows name `default: #c:ores + needs_iron_tool` and `automatic: …`).
`EXPECTED_COUNT` +10. **Proof:** gate 15 `--only compat.` on 4 loaders × 26.3 + `--control` on one cell per loader
(every compat scenario FAILS unhooked); the whole registry once on fabric-26.3 (the fixtures are live in every
scenario now); gate 3 boot of the built jar with the probe on 4 loaders × 26.3 (a new server-start path with real
content).

**C.6b plan (session 122; owner: "continue … you make the major technical decisions", taken as the yes on C.6a).**
Restore point `536f639ce`. One new file, `clientsmoke/scenario/CompatScenarios.java`, registered last; small seams in
`CombatAbilityScenarios` (the per-weapon tier activation shared with the vanilla sweep, `restatedTier` package-
private) and `Mobs` (legacy's per-hit formula for a stated base). Every expectation is **restated in the scenario**
from the fixture's own facts (`ProbeContent`: iron tier, 1500 filed, durability 1600, 2-ingot recipe) and the
experience.yml `Mod_Defaults.*` keys read as numbers, never from `xpSourced` / `GearDefaults` (mcMMO grading itself):
- `compat.weapon_tier`'s count is the ladder restated from the vanilla swords / axes in the registry (lowest
  durability per tier; highest tier the sword reaches: diamond, 4), never the repair material's (iron, 3).
- `compat.repair` / `compat.salvage` first check the registered entry **is** the fixture (material `iron_ingot`,
  quantity 2, maximum durability 1600), then score the anvil with `Anvils`' restated arithmetic.
- 🔑 `compat.inspect.look_at` would pass under the unhooked control on chat alone (a command is no forward). So it
  ends with gameplay: after the rows, the same ore is broken and the Mining XP paid must equal the number inspect
  printed. Under the control that break pays nothing, so it FAILs; with mcMMO on it proves inspect tells the truth.
- Every lookup of a probe id is in a step (`ScenarioRegistryTest` builds the registry with no probe content and no
  config); an absent probe id is INCONCLUSIVE (the probe is not on the classpath), never a pass.
- Decision on the whole-registry run (open rows: 66 min, and four known order-dependent scenarios): run it with
  `CLIENT_CHECK_TIMEOUT=5400`. If only the known four (`combat.xp.every_entity`, `husbandry.brood`,
  `husbandry.brood.rate`, `fishing.ice_fishing`) fail, it is recorded against that open row and does not block C.6b;
  any other failure, or any `compat.*` failure, does.

**C.6b RESULT (session 122, 2026-11-17, uncommitted tree on `536f639ce`) — ✅ DONE (local commit), NOT PUSHED; owner
review next:**
- Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2404 / 2400 / 2400**, fabric / neoforge / forge 26.3 = **54 /
  18 / 29**, 0 failures, stale_xml 0 (unchanged from C.6a: the scenarios are client-side; `ScenarioRegistryTest` holds
  the new `EXPECTED_COUNT` 228 and builds the registry with no probe content and no config). Probe jars carry
  `CompatScenarios` + the fixtures (3 of 3 on each); cell YAML dry run 16 identical, 0 refused.
- Gate 15 `--only compat.` on **Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3: 10 / 10 PASS on
  each**, exit 0 (`compat.weapon_tier`: the restated ladder puts durability 1600 at tier 4, 4 struck). `--control
  --only compat.` on the same four cells: **10 / 10 FAIL on each**, exit 0 (the control held).
- Mutation: tag default asked before the mod file in `ExperienceConfig.xpSourced` → `compat.file_beats_tag` FAILs
  ("Mining gained 900.0 XP; the probe's compat file says 1500.0"), `compat.ore_tier` still PASSes; restored
  byte-identical (`cmp` + `git diff` clean).
- Gate 3 with the probe, 4 loaders × 26.3: **exit 0 on each** (Fabric / Quilt PASS 12 + 13 persistence; NeoForge /
  Forge PASS 44 forward + 13 persistence). Each server log reads the probe content: 4 items / 3 blocks scanned, `Mod
  compat files: 1 read, 0 refused`, 1 automatic repair + 1 automatic salvage, no WARN / ERROR naming `mcmmo_probe`.
  ⚠️ Each cell's FIRST boot exited 1 on the YAML guard only (`config / experience / skillranks / advanced.yml changed
  during the run`): its server config dir was last seeded 2026-11-15, and 88.E + C.2 added 44 keys since. Before the
  boots each dir was missing keys only (0 extra, 0 changed); after, every file equals the shipped one leaf-for-leaf; the
  second boot exits 0 (gotchas 2026-11-17). Not a C.6b effect: C.6b changes nothing in mcMMO's jar.
- **Whole registry on fabric-26.3** (`CLIENT_CHECK_TIMEOUT=5400`): 228 ran in 62 min, **225 PASS, 3 FAIL, 0
  INCONCLUSIVE**; every `compat.*` PASS. The three FAILs are the known order-dependent set (open row): `combat.xp.every_entity`
  (skeleton_horse this time: 80 XP for 15 → 8, formula 69 – 70), `husbandry.brood` and `husbandry.brood.rate` ("hatched 0
  chicks"). `fishing.ice_fishing` passed this run. Recorded against that open row, not blocking (plan above).

**Rollback:** each stop is one local commit that `git revert`s cleanly (probe source + data, scenario sweeps, a test).
Nothing in mcMMO's shipped jar changes in C.6a. Cell YAML: dry-run checked before gate 14 (no new key expected).

**NOT doing in C.6:** probe content on a player's install (never); the fixtures on 26.1.2 / 26.2 at runtime (they
compile there; gate 15 on 26.3, as C.2 – C.5); a YAML-row-beats-file scenario (unit-proven since C.3: there is no
in-memory override for `experience.yml` and adding one is test plumbing, not a feature); modded content in the
vanilla sweeps.

#### C.7 — the mod-author docs (session 123) — ✅ DONE (local commit), NOT PUSHED; owner review next

**Owner, session 123:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.6b. No owner question: every choice here is technical. **Restore point**
`3f9f37e7f`. One milestone, one local commit.

**Decisions (mine):**
- **The schema lives at `wiki/mcmmo-compat.schema.json`**, one file describing every format this mcMMO reads (today
  only 1), so its URL never changes. `$id` = the raw `master` URL (master keeps `wiki/` after 85.K; a read-back is on
  85.K's list). Rejected: one schema file per format (a second URL per bump, for no reader); the GitHub wiki's raw URL
  (no workflow publishes `wiki/`; the repo path is the one we control).
- **The schema is strict** (`additionalProperties: false` on the root, each table and each gear entry), where the
  parser is lenient (unknown table / skill / field = WARN, skipped). The schema is for an author's editor: a typo
  should be flagged there. The parser's leniency stays for forward compatibility (an older mcMMO reading a newer
  additive table).
- **No JSON Schema validator joins the build.** `ModCompatDocsTest` pins schema <-> parser (tables, skills, gear
  fields, `format` ceiling, both directions) and page example <-> parser; the schema <-> example check ran once in a
  scratch venv (`jsonschema` 4.23.0). A validator library is a new test dependency on four loader classpaths for one
  file.
- **A wiki link check** (every `](Page#anchor)` in `wiki/*.md` and every `../../wiki/` / `#` link in `README.md`, with
  GitHub's anchor rule) joins the same test: C.7 adds links in five files and nothing checked a wiki link before.
  Today's tree: 0 broken.

**Landed:** `wiki/Mod-Compatibility.md` (what tags give for free; the file's path; a full example; each table and gear
field with its unstated default; what a file cannot do; precedence; validation and the log lines; `/mcmmo inspect`;
versioning); `wiki/mcmmo-compat.schema.json`; links from `_Sidebar.md`, `Home.md`, `Configuration.md`, `README.md`
(config table row), `Differences-from-mcMMO.md` (*Added*); `CompatFile.Table.skills()` / `gearFields()` public, and
`gear()` checks unknown fields through `gearFields()` (one list for the parser and the test);
`gradle/node-shared.gradle` declares `wiki/**/*.json` a test input.
**Caveat pass** (grep by symptom: modded / other mods / custom item / `mods/*.yml` / vanilla only): one wrong claim
fixed, `Configuration.md`'s `Enabled: false` comment said modded content then "gets nothing unless a row names it";
the mod's own file still applies (`ExperienceConfig.xpSourced`, `CombatXp.baseSourced`, `GearDefaults.resolve` all ask
the file before the switch). One loader-scoped line left for 85.M (`Hunter.md`, "since Fabric writes ...", noted there).
Each page claim was read against the code before the test pinned it; two corrected in the draft (a modded mob is hostile
by class, `Monster`, not spawn category; ranged weapons also take `#c:tools/*`).

**C.7 RESULT (session 123, 2026-11-17, uncommitted tree on `3f9f37e7f`):**
- Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2413 / 2409 / 2409** (each +9, `ModCompatDocsTest`), fabric /
  neoforge / forge 26.3 = **54 / 18 / 29** (unchanged), 0 failures, stale_xml 0.
- Mutation, four at once, each killed by its own test with the right message, then restored byte-identical (`cmp`):
  schema drops `block_xp.excavation` → `schemaSkillsAreExactlyTheParsersSkills`; `CompatFile.FORMAT = 2` →
  `schemaFormatIsTheParsersFormat`; the page's goblin at `0` → `everyExampleOnThePageParsesWithNoWarning` (names the
  parser's WARN); `_Sidebar.md` → `Mod-Compatability` → `everyWikiLinkReachesAPageAndHeading`. Each check also has a
  negative twin in the class (examples against an empty game: all rejected; a synthetic page: 2 broken links found).
- Cache: a schema-only edit (one appended space) re-ran `:common:26.3:test` (was UP-TO-DATE before the declaration was
  proven); restored byte-identical.
- Schema, once, `jsonschema` 4.23.0 in a scratch venv: the schema is valid draft 2020-12; the page's example is valid;
  8 bad files rejected (a `minecraft:` key, 0 XP, format 2, an unknown table, a repair entry with `maximum_quantity`,
  `bonus_drops.excavation`, no `format`, an upper-case id); a `minecraft:` material and a `#c:` tag accepted.
- Gates 3 / 14 / 15 not run: nothing in the jar's behaviour changed (two accessors made public; `gear()`'s unknown-field
  test reads the same four names through `gearFields()`, covered by `CompatFileTest:287`). They run in 85.J's release
  proof.

**NOT doing in C.7:** publishing the wiki (no workflow does; it goes with the release docs); a validator dependency;
Home.md's Fabric-only rows (85.M); a page per loader (the file is loader-free).

**NOT doing in 88.C:** `/reload` / mid-session `/datapack enable` re-reads (a per-world-session read, like the YAML);
tables beyond the owner's scope (Smelting / Alchemy / Fishing loot / treasures / Excavation XP for modded soil, which
has no reliable tag): each is an additive table later, no format bump; letting a mod file change any `minecraft:` id;
legacy's `mods/*.yml` server-owner files; a GUI; any frozen band.

---

## §91 — the tenth archive: §87, §90 and §88's finished stops out — ✅ DONE

**Owner, 2026-11-16 (session 121):** *"clean up the todo list of old items, and give mee a run down of wwhats left to
do"*. Verbatim, on the precedent of §82, §86 and §89.

**Rollback anchors:** HEAD `2632b5b83`, `TODO.md` blob `ca77ef8f0` (2,972 lines, LF). Undo while unpushed:
`git checkout 2632b5b83 -- TODO.md` and delete the one new archive file (new, so nothing else is lost).

**Moved verbatim** to `plans/completed/TODO-multiversion-through-section-90.md`: §85's 2026-10-27 rulings, its whole plan block and its planning risks; all of
§87; all of §90 (with *The road to 2.0*); §88's request table and 88.A / 88.B / 88.D / 88.E; 88.C's C.1 – C.5; §89;
the four closed `[x]` open rows and the old §88 open row. **Rewritten live, on purpose:** the archive list, the
status pointer in *Where this stands*, the `§n` resolution sentence, the §85 and §88 headings, *The road to 2.0* (now
*What's left before 2.0*), the §88 open row. **Kept live:** 88.C's design, milestones and C.6; *Open rows*; the ship
gate; risks; rules; §85's 85.J – 85.M plan lines (copied, verbatim).

**NOT doing:** renumbering (source comments cite `TODO.md §n` throughout; each resolves through an archive); editing
archived text; any code.

- **RESULT (session 121, 2026-11-17): `TODO.md` 2,972 → 798 lines (299 KB → 87 KB); the tenth
  archive holds the 2,305 moved lines verbatim.** Checked by the splitter: each moved block is a byte-exact block
  of the archive, and every non-blank line of the old file is in the new `TODO.md` or the archive except the
  6 rewritten on purpose. Splitter: session-121 scratchpad `todo91/split.py` (dry-run default, temp file +
  replace, refuses an existing archive).

---

## §92 — the open rows that block 85.J's release proof, and the play-test (session 124) — ✅ DONE (M1 session 125, M2 session 126)

**Owner, session 124:** *"continue with the project, ask any questions early, you make the major technical
decisions"*, taken as the yes on C.7. Asked about the two owner-only blockers (the live play-test, the Forge upstream
report): *"you test theem"*. So the play-test is mine now (M2). **Filing** the Forge report is outward-facing and in
the owner's name: I re-verify the bug and hand over the draft; it is filed only on the owner's explicit go.
**Restore point** `fe95b52de`. Never stage `.gitignore` or the 6 plaque json files (not ours).

**Milestones — each a stop for the owner's review:**
- **M1 — gate 15's whole registry: order-independent and inside its timeout** (the two 🔴 open rows below).
- **M2 — the play-test, by me in the real client:** Taming (a passive wolf closes on a zombie shot at ~25 blocks;
  sneak-right-click with a bone) as gate 15 scenarios where none exist yet; the Skills tab, its locked rows and the
  greyed state, captured as screenshots from the real client and looked at; the Forge mooshroom shear dupe re-tested
  on the newest Forge build of each 26.1.x line.

### M1 — plan

**Read before planning** (both whole-registry runs' result files, s115 and s122):
- `combat.xp.every_entity`: the victim moves (allay in s115, skeleton_horse in s122), and both misses are the same
  shape: the XP is legacy's figure for **one more** health than the before/after reading shows (allay 16 = 8 × 2 for
  20 → 13; skeleton_horse 80 = 8 × 10 for 15 → 8). `Actions.attack` already takes "before" at the hit (`Health`,
  §87 T2) but still **polls** "after" a tick later, and both creatures heal in `aiStep` (an allay 1 every 10 ticks,
  `AbstractHorse` 1 in 900 per tick). **Hypothesis 1:** a heal between the hit and the poll; not order-dependence at
  all, a timing flake whose odds grow with the sweep.
- `husbandry.brood` / `.rate`: every round that **expects** a chick hatched 0; every round expecting 0 passed. The
  hatch check runs before the draw-count check, so whether mcMMO drew the rolls is unknown. Vanilla
  (`ThrownEgg.onHit`, 26.3 bytecode) creates each chick, `setAge(-24000)`, then `fudgePositionAfterSizeChange`;
  a failed fudge **breaks the loop silently**. Unknown so far; reproduce first.

**Steps:**
1. Reproduce brood with `--only husbandry.` (one skill's scenarios, a few minutes), then widen by prefix until it
   fails. Make a brood failure **diagnose itself** either way: every chicken within 32 blocks (age, position), where
   the egg was last seen, and the draw count, in the FAIL line.
2. Fix hypothesis 1 at its root: the probe records the target's health **after** `actuallyHurt` for the hit
   (as `Health` does for "before"), and `Actions.attack`'s "after" uses it. A scenario that fails if the polled value
   is used again (a target that heals every tick).
3. Timeout: the default `--scenarios` budget scales with the number of scenarios the run will execute (measured 62 min
   for 228 on fabric-26.3; budget = fixed overhead + a per-scenario allowance with ~2x headroom). A timeout prints
   how far the run got, and is **exit 2** (nothing proven) unless a scenario already FAILED (exit 1).
4. Proof: gate 1 (all nodes), gate 2, the whole registry on fabric-26.3 **twice** and on one other loader once,
   228 / 228 each, under the **default** timeout.

**NOT doing in M1:** the other open rows (durability `short`, enchantment ids, comment pass, pins, gates 4 / 12):
they follow, in that order, after M2; any change to what mcMMO pays.

**Found (session 124).** Neither failure was order-dependence of game state; both were scenario-harness timing, and
mcMMO paid correctly every time.
- **`combat.xp.every_entity`: hypothesis 1 confirmed.** A heal between the hit and the poll. Fix: the probe reads the
  victim's health at every return of `LivingEntity.actuallyHurt` (`HitHealthProbeMixin`,
  `ProbeRecorder.recordHurt` / `healthAfterLastHurtAfter`), and `Actions.attack` scores "after" from it
  (`Health.afterTheHit`). New scenario **`combat.xp.healing_target`** (a cow with Regeneration X, swung until one
  swing's poll shows the heal; every swing scored): PASS ("landed at 92.0, polled at 93.0, round 1"), and with the
  polled value restored it FAILs exactly as s122 did ("SWORDS gained 80.0 XP for 100.0 -> 93.0 health; legacy's
  formula says 69.0 to 70.0"). `EXPECTED_COUNT` 228 -> **229**.
- **`husbandry.brood` / `.rate`: a teleport race.** `--only husbandry.` 22/22; bisect half A (mining .. taming +
  brood) 88/88; half B (fishing .. spears + brood) 108/110, the brood pair FAILED. The new FAIL text: "2 of 2
  forced rolls drawn ... 4 chicken(s) within 48 [age -23998 at +14.1 +0.0 +0.1] x4". mcMMO drew both rolls and
  the chicks hatched, **14 blocks out**, past the 12-block count: a flat throw. Each egg round re-homes the player
  with a teleport (pitch 0) to where they already stand, so the "client is at the arena" wait held at once; the
  client aimed 60 degrees down, and the late teleport packet reset the pitch before the throw. A loaded long run loses
  that race. Fix: `Step.atArena` waits for the position **and** the server's teleport confirmation
  (`ServerGamePacketListenerProbeAccessor`, `awaitingPositionFromClient == null`; same field on all four MC
  versions); all 14 `clientAtOrigin` waits replaced. Half B with the fix: **110/110**. The failing direction is the
  unfixed code itself, measured three times (s115, s122, half B today).
- **Timeout:** default budget = 600 s + 30 s x the registered count (229 -> 7470 s); a killed run is **exit 2**
  ("NOTHING PROVEN", how far it got) unless a wrong verdict is already in the console (exit 1). Self-test 100 -> 107;
  mutation (a FAIL never counts as wrong) turns 3 checks red.
- Brood's FAIL now names the draws, where the egg was last seen and every chicken within 48 blocks: kept, since
  it is what found the race.

**M1 RESULT (sessions 124 – 125, 2026-11-17 / 18, tree on `fe95b52de` + M1; ✅ DONE):**
- Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2416 / 2412 / 2412** (each +3,
  `ProbeRecorderDamageHealthTest`), fabric / neoforge / forge 26.3 = **54 / 18 / 29**, 0 failures, stale_xml 0.
- `client-world-check.sh --self-test` 107 / 107.
- Gate 15, the whole registry under the **default** budget (7470 s), session 125, 2026-11-18: fabric-26.3 run 1
  **229 / 229** exit 0 in 3769 s; run 2 **229 / 229** exit 0 in 3780 s; neoforge-26.3 (26.3.0.99) **229 / 229** exit 0
  in 3775 s. In all three: `combat.xp.healing_target` saw its heal in round 1 (landed 92.0, polled 94.0);
  `every_entity` 91 of 92 types (armor_stand skipped as before); `husbandry.brood` / `.rate` hatched the chicks due.
- `--only combat.xp.healing_target` on quilt-26.3 (0.30.2) and forge-26.3 (66.1.0): PASS, exit 0 each (landed 92.0,
  polled 93.0), so both new probe mixins apply on all four loaders; `--control` on fabric-26.3: the scenario FAILED
  (0 XP for 100 → 92), control held, exit 0.
- Both 🔴 open rows below closed by this result.

### M2 — plan (session 126, 2026-11-18)

**Owner, session 126:** *"continue with the project, ask any questions early, you make the major technical
decisions"*, taken as the yes on M1. Asked how the Forge mooshroom report should reach Forge (recommended: review,
then I file): **"skip reporting it to them"**. So **no upstream report is filed, by anyone**; the wiki entry stays
the delivery. Restore point `d5ee182b4`. Never stage `.gitignore` or the 6 plaque json files.

**Read before planning:**
- **No gate 15 scenario touches pet combat at all.** The 15 `taming.*` scenarios cover tame XP, the sub-skills and
  Call of the Wild; `PetCombatModeListener` (the stance gesture) and `PetCombatSweep` (the reach boost + aggressive
  acquisition) have unit tests only. That is the play-test debt, exactly.
- 🔴 **Suspected defect, unmeasured:** `PetCombatSweep` boosts `FOLLOW_RANGE` only for a pet that **holds** a target
  at a sweep (every 20 ticks). Vanilla's `TargetGoal.canContinueToUse` drops a target past the follow distance
  (16), and `OwnerHurtTargetGoal` re-acquires only when the owner's last-hurt timestamp changes. If that reading is
  right, a wolf sicced at 25 blocks loses its target within a tick and the sweep never sees it: the reach fix would
  never have worked in a world. The scenario decides it; I do not fix on a reading.
- **The Skills tab's "locked row / greyed state" no longer exists**: Cloth was deleted in R-am, and with it
  `isLockedByVersion` (85.R-am ruling 5). What is left to see is the Skills section itself on each loader's screen
  (NeoForge's `ConfigurationScreen`, native or via Forge Config API Port; mcMMO's own on Forge) and the one greyed
  state that remains: a Forge number box holding invalid text (red, Done inactive), today a stated coverage gap.
- **Forge 26.1.x newest builds (promotions, 2026-11-18):** 26.1 `62.0.9`, 26.1.1 `63.0.2` (both already measured),
  26.1.2 `64.1.6` (`-latest`; `64.1.5` is `-recommended` and pinned). 64.1.6 is the only build not yet checked.

**Steps:**
1. **Pet combat scenarios** (new `TamingPetScenarios`, each real packets / real keys from the client):
   - `taming.pet.reach` — passive stance (the default), a tamed wolf with AI standing behind the player, a NoAI
     zombie 25 blocks down the lane; the player shoots it with a bow. PASS when the wolf reaches the zombie and bites
     it inside 20 s. Under `--control` every `SkillAttributeService.set` is 0 (`ControlAttributeProbeMixin`), so the
     wolf keeps vanilla's 16: it must FAIL there, which also measures that vanilla really does not close.
   - `taming.pet.stance` — the gesture through the client's own keys: sneak held, a bone in hand, the crosshair on
     the wolf, the use key pressed. PASS when the player's stance flips (PASSIVE → AGGRESSIVE → PASSIVE on a second
     press) and the wolf did **not** sit; then the same click unsneaked sits the wolf (vanilla kept). Control: the
     useEntity forward is cut, so the wolf sits and the stance does not move: FAIL.
   - `taming.pet.aggressive` — AGGRESSIVE: a NoAI zombie 8 blocks off that the player never hit is acquired and
     bitten inside 20 s; then PASSIVE, a fresh zombie: no acquisition in 10 s (the negative twin). Control: new
     `ControlPetCombatProbeMixin` cancels `PetCombatSweep.acquire`, so the aggressive half FAILs.
   - `EXPECTED_COUNT` 229 → 232. A failure here is a real defect: fix it at its root (budget 3), with the scenario
     as its test.
2. **The settings screens, seen:** the clientSmoke settings walk saves a screenshot of the section list and of the
   Skills section on every loader, and on Forge also a number box holding out-of-range text, asserting it red and
   Done inactive (closes that coverage gap). I open each PNG and look at it; what I saw goes in the RESULT.
3. **Forge mooshroom on 64.1.6:** the husbandry shear scenario on forge-26.1.2 with 64.1.6, plus the bytecode
   check of `MushroomCow.shearInternal`'s collector. `wiki/Troubleshooting.md` names whatever builds actually dupe.
   The open row closes as "documented; report not filed (owner, session 126)".
4. **Proof:** gate 2; gate 1 every branch × node; `--only taming.pet.` on fabric / quilt / neoforge / forge × 26.3,
   and `--control --only taming.pet.` on the same four (every one FAILs); gate 14 on the four 26.3 cells (the settings
   walk is gate 14's); the screenshots looked at.

**NOT doing in M2:** filing anything upstream (owner); the other open rows (durability `short`, enchantment ids,
comment pass, pins, gates 4 / 12), which follow M2; the Forge 26.3 pin (66.1.0 → the new `-recommended` 66.1.8) is
the pins row's, noted there; any change to what mcMMO pays.

**M2 RESULT (session 126, 2026-11-18, tree on `d5ee182b4` + M2; ✅ DONE, local commit, NOT PUSHED; owner review next):**
- 🔴 **Defect 1, found by the play-test: the pet reach fix never worked in a world, in any shipped jar.**
  `taming.pet.reach` on the pre-fix jar: FAIL, "target none, follow range 16.0 (base 16.0)", wolf still 20.5 blocks
  off 20 s after the strike. Vanilla takes and drops the target inside one server tick (`TargetGoal.canContinueToUse`
  past `getFollowDistance()`, bytecode 26.3; the control's per-tick sample never once sees a target: "held 0 ticks"),
  and `PetCombatSweep` boosted only a pet holding one at its 20-tick sweep. The unit tests mocked `getTarget()` to
  return the zombie, the state the world never holds long enough to be seen. **Fix:** `MobTargetEngageMixin` (HEAD of
  `Mob.setTarget`, allow 1; 1 site on Fabric, NeoForge's patched and Forge's recompiled jar) ->
  `PetCombatSweep.onTargetSet` raises the reach the moment a player's tamed, standing wolf takes a target; the sweep
  still takes it off. With it: target at +1 - 2 ticks, held at follow range 32, bite 117 - 150 ticks after the strike.
  `PetCombatSweepTest` +4, `MixinApplicationTest` +1; mutation (`onTargetSet` returns at once) turns
  `aPetTakingATargetIsBoostedAtOnceWithoutASweep` red (expected 16.0, was 0.0); restored byte-identical.
- 🔴 **Defect 2, found by the screenshots: Forge's number boxes were not in a column.** A `StringWidget` with a max
  width is only as wide as its text (`getWidth()` = min(max, text), javap), so each box sat where its label ended.
  Fixed in `McMMOSettingsScreen.number()` (the gap is what is left of the row). New check in gate 14: every number box
  on the category ends at one x. Unfixed: FAIL "edges 251, 273, 289, 307"; fixed: PASS.
- **The play-test, as gate 15 scenarios** (`TamingPetScenarios`, real keys and packets): `taming.pet.reach`,
  `taming.pet.stance` (sneak + right-click with a bone through the client's own crosshair and use key: PASSIVE ->
  AGGRESSIVE -> PASSIVE, the wolf never sits; a plain right-click still sits it), `taming.pet.aggressive` (+ its
  passive twin). `ControlPetCombatProbeMixin` cuts the aggressive pick under `--control`; `ScenarioContext.reset` puts
  the stance back to PASSIVE. `EXPECTED_COUNT` 229 -> **232**. The reach scenario records a per-tick chase trace in
  every verdict, and requires (INCONCLUSIVE) the wolf within the engage range at the strike: one fixed run FAILED
  because the AI wolf had wandered ~7 blocks back while the bow was drawn (4 / 4 PASS with the trace; the wolf is now
  heeled right before the shot).
- **The Skills tab, seen:** the locked rows no longer exist (Cloth deleted, 85.R-am ruling 5). Gate 14 now pictures
  the settings screens on every loader (`SettingsScreenshots`, a tick-driven SHOTS step; the old checks ran in one
  call, so no frame was ever drawn) into `run/real/<loader>/26.3/<build>/client/game/screenshots/`. Looked at: the
  section list and the Skills section on all four (NeoForge's screen via FCAP on Fabric / Quilt, native on NeoForge;
  mcMMO's own on Forge), and on Forge an out-of-range Autosave Interval: red `0`, the tooltip "Not a value from 1 to
  60. Done saves nothing until this is fixed.", Done greyed (asserted inactive, and active again once back in range).
  The first picture was the Mojang loading overlay: the stage now waits for no overlay. NeoForge titles the file
  "Local", Fabric / Quilt "Common": the deliberate version-conditioned registration, not a defect.
- **Forge mooshroom:** `husbandry.xp.shear` on Forge **64.1.6** (newest 26.1.2 build): "the loader dropped 5 shears and
  no mushrooms", Husbandry paid 300 correctly; the session 127 agent confirmed `list.add(aload_1)` in 64.1.6's
  bytecode. 62.0.9 / 63.0.2 are still the newest on their lines. `wiki/Troubleshooting.md` names 64.1.6. **No upstream
  report (owner, session 126).**
- **Caveat pass:** `wiki/Skills.md` and `wiki/Configuration.md` said the reach was fixed and that a wolf "stands next to
  you holding a target"; both now give the real mechanism and say 1.5.2 and older jars did not have a working fix.
- **Proof:** gate 2 exit 0 (Fabric 26.3 / 26.2 / 26.1.2, NeoForge 26.3.0.99 patched, Forge 66.1.0 recompiled). Gate 1:
  common 26.3 / 26.2 / 26.1.2 = **2421 / 2417 / 2417** (+5 each), fabric / neoforge / forge 26.3 = **54 / 18 / 29**,
  0 failures, stale_xml 0. Gate 15 `--only taming.pet.` on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge
  66.1.0 x 26.3: **3 / 3 PASS each**, exit 0; `--control` on the same four: **3 / 3 FAIL each**, exit 0. Gate 14 on the
  same four: PASS, exit 0, screenshots saved. Not run in M2: the whole registry (85.J's release proof runs it).

---

## §93 — multi-language support (session 127, Tier 2) — ✅ L1 DONE (session 131), L2 DONE (session 132), L3 DONE (session 133), L4 DONE (session 134), L5 DONE (session 135), L6 DONE (session 136), L7 DONE (sessions 137 + 138), L8a DONE (session 139), L8b DONE (session 140) — ✅ §93 DONE; next 85.J

**Owner, session 127 (2026-11-18):** *"also in the todo before we do the final release we should add multi language
support"*. Asked: where the text comes from, and which languages. Answers: **upstream mcMMO's community translations
plus AI gap-fill** (AI-made strings marked so players can correct them), and **every language upstream ships**.
Technical design is mine (owner, standing). Decision record: `.agent/memory/decisions.md`, 2026-11-18.

**Measured (read-only, session 127):**
- Server side: `LocaleLoader` loads only `locale_en_US.properties` (1408 keys, 1570 lines), pinned to `Locale.US`;
  **138** `getString` call sites in **25** files; no `{n,number,..}` / `{n,choice,..}` format specs; 18 hard-coded
  `Component.literal("..")` strings in `McMMOCommands`. Strings reach players through `PlatformPlayer.sendMessage`
  (String → `TextUtils.toText`). `config.yml` `General.Locale: en_US` is **dead**: nothing reads it.
- Client side: `assets/mcmmo/lang/en_us.json` holds 339 keys (the settings screens). All **341** advancement files
  carry literal English `"text"`, none `"translate"`.
- Upstream (`mcMMO-Dev/mcMMO` `058279c14`, GPL-3.0 like this repo): 20 languages besides English. Of the port's 1408
  keys, **1051** still have upstream's exact English, **34** are reworded (upstream's translation is of the old text),
  **323** are port-only. Usable upstream strings (same English, translated, non-empty), share of the port's keys:
  zh_CN 73, es 71, ja_JP / pt_BR / it / zh_TW 69 – 70, ru / ko / de / hu_HU 65 – 66, fr / pl / lt_LT 63,
  th_TH 30, cs_CZ 36, da / nl 25, fi 10, cy 9, sv 8 (%). 0 – 10 per language have `{n}` placeholders that disagree
  with English: those are rejected, not repaired.

**Design (mine):**
1. **Each message in the recipient's own language**, resolved on the server from the language the client reports
   (`ServerPlayer.clientInformation().language()`, updated live when they change it), so singleplayer and a server
   with players in different languages both work, **and a player without the mod installed still gets their
   language**. An explicit locale parameter: `LocaleLoader.getString(McLocale, key, args)`; the existing no-locale
   form stays English for the console and the log. *Rejected:* `Component.translatable` everywhere (rewrites the
   String message pipeline at 138 sites, and a client without mcMMO's assets would see only English); a thread-local
   "current recipient" (hidden state, wrong the first time a message is built for one player and sent to another).
2. **Fallback per key**: `de_at` → `de` → English; a missing key never shows `!key!` to a player in a language that
   lacks it. Minecraft's language codes (`pt_br`, `zh_cn`, `es_mx`...) map to the locale files explicitly, not via
   the JVM default locale (`ResourceBundle`'s default fallback consults it; ours must not).
3. **`General.Locale`** becomes `auto` (default: each player's own language) or a code that forces one language for
   everyone. An existing config holding the old shipped `en_US` (which was never read) migrates to `auto`, logged.
4. **Advancements and screens** go through the client's own lang files: `"translate"` + `"fallback"` (the English),
   so a client without mcMMO's assets still reads English, never a raw key.
5. **Provenance in the file**: each locale file says which upstream commit its human translations came from, and
   AI-made strings sit in one marked section (`# Machine-translated for 2.0.0 - corrections welcome`). A corrected
   string moves out of that section; a guard keeps the section honest.
6. **Guards (tests):** every locale's keys ⊆ English's; `{n}` placeholders identical to English per key; colour codes
   well formed; every advancement text is `translate` with a fallback equal to `en_us.json`; no locale file the
   resolver cannot reach; the language-code map round-trips. Each with a negative twin.

**Milestones (each a stop for the owner's review):**
- **L1 — the machinery, proven with one language.** McLocale + resolver + per-player resolution at the 138 sites
  and the `SubSkillType.getLocale*` helpers; `General.Locale` auto / forced + migration; the 18 literals into the
  locale; the guards; German imported from upstream as the first proof language. Gate 15: a scenario switches the
  real client to `de_de` and sees a German mcMMO message, `de_at` falls back to German, an unknown language gets
  English, a forced `General.Locale` wins; `--control` FAILs.
- **L2 — upstream import, all 20 languages**, by `scripts/import-upstream-locales.py` (pinned commit, dry-run
  default, `--write` to apply; prints per language what it took and what it rejected and why).
- **L3 — advancements and screens to `translate` + `fallback`**; gate 15 sees a translated advancement title.
- **L4 – L7 — AI gap-fill**, five languages per stop, every gap (port-only, reworded, rejected and missing keys,
  the lang json keys) in the marked section; the guards hold; a spot check by back-translation recorded per language.
- **L8 — proof + docs:** gate 1 / 2 / 15 (`--only` the locale scenarios on all four loaders × 26.3, control);
  `wiki/Translations.md` (how to fix a string, where the files live, what the marked section means);
  `wiki/Configuration.md` `General.Locale`; the caveat-expiry pass for "English only".

**NOT doing:** translating the wiki; languages upstream does not ship; right-to-left layout (no upstream language
needs it); changing any message's English text beyond the 18 literals moved into the locale; anything about XP.

### L1 — plan (session 131, 2026-11-23)

Owner, session 131: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on §94 M3. No owner-only question in L1 (all technical; push hold stands). Stop after L1.

**Decisions (mine), L1:**
- **One API, no implicit English.** `LocaleLoader.getString(McLocale, key, args)`; the no-locale form is DELETED so the
  compiler finds every one of the 138 sites. Console / log / tests pass `McLocale.ENGLISH` explicitly; a ratchet test
  allowlists the main-source files that may name `McLocale.ENGLISH` (a player-facing file using it is the bug the
  ratchet exists to catch). *Rejected:* keeping `getString(key)` as an English default (every missed site compiles).
- **Resolver tiers** (`McLocale.resolve`, pure, no MC types): normalise (lower case; must match
  `[a-z]{2,3}(_[a-z0-9]{2,8})?`, else English: the client sends this string, it is untrusted) → exact shipped file
  (case-insensitive, `pt_br` → `pt_BR`) → explicit alias (`zh_hk` → `zh_TW`, the one ambiguous pair upstream ships)
  → language-only file (`de_at` → `de`) → the ONLY file of that language (`pt_pt` → `pt_BR`) → English. Per key, the
  chain is walked, then English, then `!key!` + a warn. Instances interned by resolved chain (bounded by the shipped
  set, so a client cycling language codes cannot grow a map). The shipped table is a constant; a test proves it
  equals the files on the classpath.
- **Files read as strict UTF-8** (`PropertyResourceBundle(Reader)` over a REPORTing decoder): a mis-encoded
  translation fails the guard test, never renders as mojibake. A shipped table entry whose file is missing logs an
  error and falls back to English.
- **`General.Locale`**: `auto` (shipped default) or a code (`de`, `de_de`, `pt_BR`: same resolver). Read on every
  message, so `/mcreload` and gate 15's in-memory override take effect live. **The old shipped `en_US` is READ as
  `auto`, logged once at load; the file is NOT rewritten** (it was never read, so no one relied on it; no write to the
  owner's config for a cosmetic value). An invalid value warns at load and reads as `auto`.
- **Recipient locale**: `PlatformPlayer.locale()` = `ServerPlayer.clientInformation().language()` (javap: identical
  on 26.1.2 / 26.2 / 26.3) through the config; `PlatformPlayer.localeOf(@Nullable ServerPlayer)` for command sources
  (console → English). Read per message: a client changing language is live, nothing cached per player.
- **Numbers keep `Locale.US` in `MessageFormat`**: today's output unchanged, and consistent with the stats renderers'
  pre-formatted decimals. Known limit, recorded; revisit only if a translator asks.
- **The importer lands in L1** (`scripts/import-upstream-locales.py`, pinned `058279c14`, dry-run default, `--write`,
  `--lang`), run for `de` only; L2 runs it for the other 19. Takes a key only when upstream's English equals ours, the
  translation is non-empty and differs from upstream's English, and `{n}` placeholders match; prints every rejection.

**Files:**
1. `common/.../locale/McLocale.java` (new), `LocaleLoader.java` (rewritten core; colour pipeline untouched).
2. `platform/PlatformPlayer.java` `locale()` / `localeOf`; `McMMOPlayer.locale()`.
3. `config/GeneralConfig.java` `getLocaleSetting()` + load-time log; `config.yml` `Locale: auto` + comment.
4. The 25 caller files + `SubSkillType` / `SuperAbilityType` / `SkillTools` helpers take `McLocale`; helpers with no
   caller are deleted rather than converted.
5. `McMMOCommands`: the 18 literals → `Commands.mcMMO.*` keys in `locale_en_US.properties` (same rendered text).
6. `scripts/import-upstream-locales.py` + its `--self-test`; `locale_de.properties` (provenance header; an empty
   `# Machine-translated for 2.0.0 - corrections welcome` section).
7. Tests: `McLocaleTest` (tiers, garbage, interning, round-trip per shipped file), `LocaleFilesTest` (keys ⊆ English,
   placeholders equal, colour tokens well formed, strict UTF-8, shipped table == classpath; each with a negative twin
   on a synthetic file), `LocaleLoaderTest` (per-key fallback, `!key!`), `LocaleCallSiteRatchetTest` (ENGLISH
   allowlist; no `Component.literal("<letters>` in `McMMOCommands`), `GeneralConfig` `en_US` → auto.
8. Gate 15 `LocaleScenarios` (registered before `RespawnScenarios`, which stays last): `locale.client_language`
   (real client `options.languageCode = de_de` + `broadcastOptions()`, server sees it, a Call of the Wild summon's chat
   line is the German text and differs from the English), `locale.region_fallback` (`de_at` → German),
   `locale.unknown` (`is_is`, which upstream does not ship → English), `locale.forced` (client `en_us`,
   `General.Locale = de` → German). `ScenarioContext.reset` restores the starting language on client and server.
   Under `--control` the summon is unhooked, no line arrives: FAIL.

**Proof:** gate 1 (common × 3 nodes + loaders; baseline 2427/2423/2423 + 54/18/29, new tests added); gate 15
`--only locale.,taming.summon,compat.inspect` × fabric / quilt / neoforge / forge on 26.3 + `--control` × 4; the
WHOLE registry on fabric 26.3 once (every message site changed); `vacuity-census.py` over the new tests.
**Rollback:** code only, three commits on `mc/26.x`; `git revert` each. Nothing destructive; no user file written.
**NOT doing in L1:** the other 19 languages (L2), advancements / screens / `en_us.json` (L3), AI strings (L4+),
wiki (L8), number formatting per locale.

### L1 — RESULT (session 131, 2026-11-23) — ✅ DONE (local commits on `mc/26.x`), NOT PUSHED

**What landed, beyond the plan:**
- **Scope widened on purpose:** the code held about 40 more player-facing English fragments than the 18 literals the
  plan counted (`SkillListRenderer` is the whole `/mcstats` screen; the sub-skill line's *Locked / Rank / Unlocked*;
  the unit words *blocks*, *per*, *tier*; the Call of the Wild animal names; the world-inactive notice). All moved to
  **36 port-only keys** in `locale_en_US.properties` (`Commands.mcMMO.*`, `Stats.List.*`, `Stats.SubSkill.*`,
  `Stats.Unit.*`, `Taming.Summon.Type.*`); their English renders byte-identical (tests pin it).
- **The locale-less `getString(key)` is deleted**, not kept as an English default (the plan's design 1 had kept it):
  javac found every site. The console, the log and tests pass `McLocale.ENGLISH`; `LocaleCallSiteRatchetTest` allowlists
  the two main files that may (`PlatformPlayer`, `GeneralConfig`) and requires zero hard-coded chat literals.
- **No `MessageFormat` pass without arguments**: a stray brace in a translation can no longer throw.
- **German:** `locale_de.properties`, 915 keys from upstream `058279c14` by `scripts/import-upstream-locales.py`
  (self-test, three mutations of it killed); the machine-translated section is present and empty.
- **Known limits, stated:** the unit symbols *s* and *%* stay in code; `/mcmmo inspect`'s provenance details (quoted
  config file names) stay English; vanilla creature names in Quarry Sense and Beast Lore come from the server's
  English; numbers are US-formatted in every language.
- **Harness fix found by the whole-registry run:** `respawn.session` (§94 M3b) was proven only alone. Its first
  whole-registry run went INCONCLUSIVE at *"the zombie's strike did not land"*: on 26.x vanilla refuses every hit on a
  respawned player until the client reports its world loaded (`ServerPlayer.isInvulnerableTo` reads
  `connection.hasClientLoaded()` and `isChangingDimension()`; javap, identical on 26.1.2 / 26.2 / 26.3), and the
  arena teleport's confirmation can arrive first. The strike now waits on that exact predicate, and its failure
  message prints every input to it. Diagnosis from the bytecode and the 2 s timing, not observed directly; the
  message is there so a recurrence carries data.

**Proof** (the L1 tree on `573bd5012`; chain logs in scratchpad s131 `chain-l1*.txt`):
- Gate 1: common **2449 / 2445 / 2445** (26.3 / 26.2 / 26.1.2; baseline 2427 / 2423 / 2423, +22 each), loaders 26.3
  fabric **54**, neoforge **18**, forge **29**; 0 failures, 0 stale XML, every run exit 0. After the respawn fix:
  common 26.3 **2449**, 0 failures.
- `probeJar releaseJars` exit 0, `locale_de.properties` in the release jar. Gate 16: self-test 22 / 0, **PASS 3 jars
  × 5 cells**.
- Gate 14: self-test 107 / 0; **PASS** fabric 0.19.5, quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9.
- Gate 15 `--only locale.,taming.,compat.inspect,hunter.quarry_sense` (24 scenarios): **24 / 24** on fabric 0.19.5,
  quilt 0.30.2, neoforge 26.3.0.99 and forge 66.1.9; `--control --only locale.` on each: **4 / 4 FAILED** (at the
  summon), exit 0.
- **Mutations of `PlatformPlayer.localeOf` (fabric, `--only locale.`), both killed where predicted:** A (client
  language ignored) failed exactly `locale.client_language` + `locale.region_fallback`; B (`General.Locale` ignored)
  failed exactly `locale.forced`. The file was restored and cmp-checked.
- Gate 15 **whole registry, fabric 0.19.5:** run 1 (before the respawn fix) 235 PASS + 2 INCONCLUSIVE
  (`respawn.session`, above; `fishing.ice_fishing`, open row below), exit 1. **Run 2 (final tree): 237 / 237, exit 0**
  (63 min). After the fix, `--only respawn.` **PASS** on all four loaders; `--control` fabric **FAILED** at the rebind
  check, exit 0.
- `vacuity-census.py`: none of the new tests is a candidate. Caveat pass: no README or wiki page claims English only.

**Not run, with the reason:** gates 2 and 3 (no mixin and no loader source changed; gate 14 booted the built jar on all
four loaders); the whole registry on Quilt / NeoForge / Forge (85.J's release proof; a stop's grid is its own skills).

### L2 — plan (session 132, 2026-11-23)

Owner, session 132: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L1. No owner-only question in L2 (all technical; the push hold stands). **One milestone: L2. Stop
after it.**

**Measured (dry run `--all`, upstream `058279c14`, port English 1442 keys):** keys taken per language: zh_CN 1028,
es 998, pt_BR 992, zh_TW 988, ja_JP 987, it 978, ru 941, ko 928, de 915 (unchanged: the dry run would rewrite it
915 → 915), hu_HU 910, lt_LT 890, pl 888, fr 878, cs_CZ 508, th_TH 424, da 352, nl 351, fi 153, cy 131, sv 125.
Minecraft 26.1 / 26.2 / 26.3 clients offer the same **142** language codes (asset indexes 30 / 32 / 34); two of
them, `esan` and `enws`, are four letters with no region, and L1's normaliser (`[a-z]{2,3}`) calls them *"not a
language code"*: wrong words for a real Minecraft language (they read English either way, logged once each).

**Decisions (mine), L2:**
- **Ship all 20, the thin ones too** (sv 8 %, cy 9 %, fi 10 %). The owner asked for every language upstream ships; a
  key a file lacks reads English per key, and L4 – L7 fill the gaps. *Rejected:* a coverage floor below which a
  language is held back (the player gets English for that key either way; holding the file back only hides the
  human strings it has).
- **The language part of a code may be 2 – 8 letters** (BCP 47's bound), so every Minecraft code is well formed.
- **A committed list of Minecraft's 142 client codes** (test resource, its source and the one-liner that regenerates
  it in its header) and a test: every code is well formed; each code whose language upstream ships reads the file
  the table says (`es_mx` → `es`, `ko_kr` → `ko`, `pt_pt` → `pt_BR`, `zh_hk` → `zh_TW`, `nl_be` → `nl`...); every
  other code reads English; **every shipped file is read by at least one real client code** (L1's reachability test
  used each file's own suffix, which only `General.Locale` sends). Negative twin on a synthetic file.
- **Every value of every file parses as the pattern `formatString` builds** (quotes doubled, `MessageFormat`), and a
  key whose English has `{n}` renders every argument. L1 compared placeholders as a multiset, so a stray `{` or a
  `{name}` in a community string passed and would throw in that player's chat path. Negative twin. A value that
  fails is dropped by the importer (a ninth rejection reason, self-tested), never hand-edited, so `--write` stays
  the one source of the human section.
- **Gate 15 proves the two tiers no German scenario reaches:** `locale.alias` (client `zh_hk` → Traditional Chinese)
  and `locale.only_file` (client `pt_pt` → Brazilian Portuguese). `EXPECTED_COUNT` 237 → 239; `RespawnScenarios`
  stays last.

**Files:** `locale_*.properties` × 19 new (importer `--write --all`; `de` must come out byte-identical);
`McLocale.java` (`SHIPPED`, `CODE`); `scripts/import-upstream-locales.py` (pattern check + self-test case);
`McLocaleTest`, `LocaleFilesTest`, `common/src/test/resources/minecraft-language-codes.txt`; `LocaleScenarios`,
`ScenarioRegistry.EXPECTED_COUNT`.

**Proof:** gate 1 (common × 3 nodes + loaders 26.3; baseline 2449 / 2445 / 2445 + 54 / 18 / 29); `probeJar
releaseJars` and 21 locale files in each release jar; gate 15 `--only locale.` (6) on fabric / quilt / neoforge /
forge 26.3 + `--control --only locale.` on fabric; mutations (alias removed; a stray brace in one file) each killed
by the named test. **Rollback:** code and data only, commits on `mc/26.x`, `git revert`. Nothing destructive.
**NOT doing in L2:** advancements / screens (L3); AI strings (L4+); wiki (L8); any change to a translation's text
(a bad string is rejected, not repaired); the `fishing.ice_fishing` open row (blocks 85.J, not L2).

### L2 — RESULT (session 132, 2026-11-23) — ✅ DONE (local commits on `mc/26.x`), NOT PUSHED

- **20 languages ship** (19 new files + German, which the import rewrote byte-identical): the per-language counts
  above, unchanged by the new rule (no upstream string at `058279c14` has a stray brace; the rule guards the next
  import). `McLocale.SHIPPED` lists all 20; the code pattern takes a 2 – 8 letter language.
- **Guards added (+3 tests per common node):** `McLocaleTest.everyRealClientCodeReadsTheFileItShould` (142 client
  codes, a hand-written table of the 33 that read a file, every shipped file read by a real code) and its twin;
  `LocaleFilesTest.everyValueFormatsAndRendersEveryArgument` (English + 20 files), twin in `theChecksSeeEveryDefect`.
  Importer: 9th rejection reason, self-test cases.
- **Mutations, each killed by the predicted test only:** `zh_hk` alias removed → `everyRealClientCodeReadsTheFileItShould`
  (`zh_hk=[]`) + `everyTierResolvesAgainstARicherShippedSet`; a stray `{` in `locale_fr` `Commands.Party.Status` →
  `everyValueFormatsAndRendersEveryArgument` alone (*"Unmatched braces"*; L1's placeholder check stayed green, so the
  gap was real); code pattern back to `{2,3}` → both client-code tests (`esan`, `enws`); importer `stray_brace` →
  `False` → self-test 4 failures. Every file restored, cmp-checked.
- **Proof** (scratchpad s132 `chain-l2.txt`): gate 1 common **2452 / 2448 / 2448** (26.3 / 26.2 / 26.1.2; +3 each),
  loaders 26.3 fabric **54**, neoforge **18**, forge **29**; 0 failures, 0 stale XML, every run exit 0. `probeJar
  releaseJars` exit 0; **21** locale files in each of the 3 release jars. Gate 15 `--only locale.` (6 of 239):
  **6 / 6** on fabric 0.19.5, quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9 (`locale.alias` and `locale.only_file`
  PASS on each); `--control --only locale.` fabric **6 / 6 FAILED** at the summon, exit 0.
- **Not run, with the reason:** gates 2, 3, 14, 16 (no mixin, loader or Minecraft-facing code changed; the jars differ
  by data files and the resolver's table); the whole registry (85.J's release proof).
- **Known limit, stated:** `esan` (Andalusian) and other dialect codes read English, not Spanish: no guess (Minecraft's
  own fallback is en_us too).

### L3 — plan (session 133, 2026-11-23)

Owner, session 133: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L2. No owner-only question in L3 (all technical; the push hold stands). **One milestone: L3. Stop
after it.**

**Measured (read-only, session 133):**
- The 341 advancement files are written by `scripts/gen-milestone-advancements.sh` from parts: skill name (`${skill^}`,
  equal to `Overhaul.Name.<Skill>` for all 26), a role table (26), tier names (5), power names (6), and sub-skill names
  read from `<Parent>.SubSkill.<Camel>.Name`. Every title / description is a literal `"text"`.
- Upstream already translates the parts: `Overhaul.Name.*` in 14 – 18 of 26 for 13 languages, sub-skill names in 7 – 91
  per language (de 72, zh_CN 91, sv 11). The templates ("%s Unlocked"), roles and tiers are port-only.
- The screens already render through `Component.translatable`; their English has one source, the settings catalogue
  (`McMMOSettings` + `SettingsScreenText`), which `SettingsTranslationsTest` holds `en_us.json` to (339 keys, exactly).
- The root's description says *"the twenty-seven skills"*; there are 26 (Agility retired 2026-08-17). Stale.
- Minecraft's client loads `en_us.json` and then the **exact** selected code's file, per key; there is no `de_at` →
  `de_de` step. A Super Breaker rank-1 unlock is level 5 (standard) and fires a rank plaque from the real XP path.

**Decisions (mine), L3:**
1. **The locale `.properties` file is the one source per language for client strings too.** A key starting `mcmmo.` is
   a client string, in Minecraft's own format (`%s`, `%1$s`, `%%`; never `{n}`): the server never reads it, and the L1 /
   L2 machinery (provenance header, the machine-translated section, the guards) covers it with no second mechanism.
   `assets/mcmmo/lang/*.json` become **generated, committed** files. *Rejected:* hand-kept per-language JSON (JSON has no
   comments, so no provenance or marked section; and Minecraft needs one file per client code, 33 of them).
2. **English client text keeps its existing sources:** the settings catalogue (Java) for the screens, and new
   `mcmmo.advancement.*` keys in `locale_en_US.properties` for the plaques (the role / tier / power tables move out of
   the bash script into them, comments with them). `en_us.json` = catalogue + those keys + derived names.
3. **Derived name keys, no copies:** `mcmmo.skill.<skill>` ← `Overhaul.Name.<Skill>`, `mcmmo.subskill.<enum>` ←
   `<Parent>.SubSkill.<Camel>.Name` (ranked sub-skills only), in every language that has them. Upstream's human names
   reach the plaques now; a name that is not a clean Minecraft string (colour token, `{`, bad `%`) is left out for that
   language (reads English) and printed.
4. **Composed plaques, `translate` + `fallback` at every level:** a title is a template key with its parts as
   `with` arguments, each itself `translate` + `fallback`; numbers are plain text arguments. Power titles and
   descriptions are flat keys per tier (the number is written in the translation, so `10,000` can become `10.000`).
   A client without mcMMO's assets renders the fallbacks: exactly today's English. *Rejected:* flat strings per
   advancement (156 level / maxed titles x 20 languages for the AI stops, and the sub-skill name would be translated
   twice, differently).
5. **One file per real client code:** `<code>.json` for each of the 33 Minecraft codes that L2's table resolves to a
   non-English file (`de_de`, `de_at`, `de_ch`...), its content the resolved chain's `mcmmo.` keys + derived names.
   None for `en_*` (Minecraft reads `en_us.json` for a missing key anyway).
6. **The generator is Java** (`ClientLangFiles` in common's test sources: it reuses `McLocale`, `Properties`' own parser
   and the real enums), run by `./gradlew :common:26.3:clientLang` (JavaExec): **dry run by default**, `--write` writes
   each file through a temp file + replace, and it **never deletes**: a committed file it would not produce is printed
   and fails the golden test, for a person to `git rm`.
7. **The root description is corrected** to not count the skills (*"Every milestone you have earned, in every
   skill."*). The one English change in L3, on purpose.

**Files:** `ClientLangFiles.java` (new, test sources); `common/build.gradle` (`clientLang` task);
`assets/mcmmo/lang/en_us.json` (regenerated; the 339 screen entries unchanged) + 33 new `<code>.json`;
`locale_en_US.properties` (`mcmmo.advancement.*`); `scripts/gen-milestone-advancements.sh` (components, reads the
keys); 341 advancement files (regenerated); `SettingsTranslationsTest` (catalogue ⊆ `en_us.json`, value for value);
tests: `ClientLangFilesTest` (committed == derived; negative twins: a `{0}` in an `mcmmo.` key, a colour token, a bad
`%`, a key English lacks), `MilestoneAdvancementTranslationTest` (every advancement text decoded by Minecraft's codec
is `translate` with a fallback at every level; rendered through Minecraft's `Language` with `en_us.json` and with no
lang file the text is identical; every key it names is in `en_us.json`); `LocaleFilesTest` (an `mcmmo.` key is
checked against `en_us.json`, not the server English); gate 15 `locale.advancement` (`EXPECTED_COUNT` 239 → 240,
`RespawnScenarios` stays last).

**Gate 15 `locale.advancement`:** Mining at level 4, XP one short of 5, a real stone block broken by the real client:
the Super Breaker rank plaque reaches the client. Its title, rendered against a language built from the **client's
own resource manager** for `en_us` + `de_de` (the jar's packed files on that loader), reads the upstream German
sub-skill name and differs from English; rendered for `en_us` alone it reads exactly *"Super Breaker Unlocked"*.
Under `--control` no XP, no plaque: FAIL. (The language is injected for the render and restored, not switched through
the Language screen: that is vanilla's menu, and a resource reload per scenario costs seconds for nothing mcMMO owns.)

**Proof:** gate 1 (common × 3 nodes + loaders 26.3; baseline 2452 / 2448 / 2448 + 54 / 18 / 29); a one-off check that
all 341 advancements render the same English before and after (bar the root description); `probeJar releaseJars` and
the 34 lang files in each release jar; **gate 14 on fabric / quilt / neoforge / forge 26.3 and fabric 26.1.2 + 26.2**
(advancement data changed: the #20 class, and gate 14 counts every mcMMO advancement loaded); gate 15 `--only
locale.` (7) × 4 loaders + `--control --only locale.` fabric; mutations: a fallback dropped from one file, a German
lang file removed from the jar, a `{0}` in an `mcmmo.` key, each killed by the named check.
**Rollback:** code and data only, commits on `mc/26.x`, `git revert`. Nothing destructive; the generator never deletes.
**NOT doing in L3:** any translated template, role or screen string (L4 – L7); a resource reload in gate 15; wiki
(L8); translating `/mcmmo` chat (done in L1); the `fishing.ice_fishing` open row.

### L3 — RESULT (session 133, 2026-11-24) — ✅ DONE (local commits on `mc/26.x`), NOT PUSHED

- **Client strings have one source per language.** `ClientLangFiles` (common test sources) + `./gradlew
  :common:26.3:clientLang [--args=--write]` writes **34** lang files: `en_us` (476 keys: 339 screen, 137 derived names;
  plus the 54 `mcmmo.advancement.*` keys = 530) and one per real client code L2's table resolves (33: `de_de`, `de_at`,
  `de_ch`, `es_*` ×7, `fr_*` ×3, `zh_hk` = `zh_tw`, `pt_pt` = `pt_br`, ...). German plaques now name upstream's human
  sub-skill and skill names (de 72 keys, zh_CN 93, sv / th 8).
- **The 341 plaques are `translate` + `fallback` at every level.** Rendered English is identical to before for 340
  (one-off check, scratchpad `adv_english.py`); the root's description no longer counts the skills (*"twenty-seven"*,
  26 exist): *"Every milestone you have earned, in every skill."* The role / tier / power tables moved from the bash
  script into `locale_en_US.properties`, reasons with them.
- **Upstream defects found, not repaired:** `locale_cs_CZ` `Axes.SubSkill.SkullSplitter.Name` and `locale_da`
  `Taming.SubSkill.BeastLore.Name` hold an ability's activation message (`&a**...**`), not a name. The generator leaves
  both out (those players read English on the plaque) and prints why; their chat still shows the upstream text. L4's
  gap-fill can correct them in the machine-translated section.
- **Guards:** `ClientLangFilesTest` (6: committed == generated, no translator-written client string left out, the
  per-code copies, the rule twins, broken English stops the run), `MilestoneAdvancementTranslationTest` (3: every text
  `translate` + fallback through Minecraft's codec; Minecraft's `Language` renders the same with `en_us.json` and with
  none; a German positive; twins), `SettingsTranslationsTest` (catalogue ⊆ `en_us.json`), `LocaleFilesTest` (a
  translation may write screen keys), `MilestoneAdvancementResourcesTest` (reads the fallbacks).
- **Mutations, each killed by the predicted check only:** a fallback dropped from one plaque → Translation test +
  Resources test (2); `en_us.json` drifted (`Miner` → `Digger`) → golden + render-equality; `{0}` in an English
  `mcmmo.` key → every `ClientLangFilesTest` that derives (English stops the run); **`de_de.json` deleted from a
  scratch copy of the 26.3 jar → gate 15 `locale.advancement` FAIL** (*"in German the plaque reads 'Super Breaker
  Unlocked'"*). Files restored and cmp-checked; the real jar untouched (SHA-1 `d943b5590`).
- **Proof** (scratchpad s133 `chain-l3.txt` + `chain-l3-run1.txt`): gate 1 common **2461 / 2457 / 2457** (26.3 / 26.2 /
  26.1.2; +9 each), loaders 26.3 fabric **54**, neoforge **18**, forge **29**; 0 failures, 0 stale XML, every run exit
  0. `probeJar releaseJars` exit 0; each of the 3 release jars holds **21** locale + **34** lang files. **Gate 14**
  (advancement data changed: the #20 class; it counts every mcMMO advancement loaded): self-test 107 / 0; **PASS** on
  fabric 0.19.5, quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9 at 26.3, and fabric 0.19.5 at **26.2** and
  **26.1.2**. **Gate 15** `--only locale.` (7 of 240): **7 / 7** on all four loaders; `--control` fabric **7 / 7
  FAILED** (`locale.advancement` at *"the plaque reaches the client"*), exit 0. `vacuity-census.py`: no new
  candidate. Caveat pass: no README / wiki claim touched.
- **Not run, with the reason:** gates 2, 3, 16 (no mixin, loader or Minecraft-linking main code changed: the new
  Java is test / clientSmoke code; gate 14 booted each built jar); the whole registry (85.J's release proof); gate 14
  on Fabric 26.1 / 26.1.1 (gate 14's Fabric scope is each node's `minecraft_version`; 85.J's boot sweep covers them).
- **Proof-harness slip, mine:** the chain's first gate 14 26.1.2 cell exited 2 in 0 s (it named the probe jar
  `+mc26.1.2`; the node names it `+mc26.1-26.1.2`). Nothing launched, so nothing was proven; fixed and re-run: PASS.

### L4 — plan (session 134, 2026-11-24)

Owner, session 134: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L3. Asked at the start: once a language is filled, does a new English string fail a test until
it is translated? **Owner: yes, the test enforces** (rejected: English fallback with a release-time gap report).

**Measured (session 134):** English = 1496 server keys (`locale_en_US`, incl. the 54 `mcmmo.advancement.*`) + 339
screen keys (the settings catalogue). Gap per language (keys the file lacks): de 920, es 837, fr 957, pt_BR 843,
ru 894, it 857, ja_JP 848, ko 907, zh_CN 807, zh_TW 847, hu_HU 925, lt_LT 945, pl 947, cs_CZ 1327, nl 1484,
da 1483, th_TH 1411, fi 1682, cy 1704, sv 1710: **22 335** strings, about 1.1 M English characters.

**Stops (mine), by players reached and gap size:** **L4 = de, es, fr, pt_BR, ru** (4451 strings);
L5 = zh_CN, zh_TW, ja_JP, ko, it; L6 = pl, hu_HU, lt_LT, cs_CZ, nl; L7 = da, th_TH, fi, cy, sv.

**Decisions (mine), L4:**
1. **`scripts/machine-translations.py`** (stdlib; reuses the importer's parser, escaper, atomic write and checks by
   import, so the two cannot disagree): `--gaps --lang X` prints the work list (every English key the file lacks,
   server and screen, with its English) and a glossary (the file's own names for every skill and sub-skill, so the
   machine strings call things what the human ones do); `--apply FRAGMENT --lang X` checks a fragment and merges it
   into the marked section in English key order: **dry run by default**, `--write` to apply, temp file + replace,
   **never removes** a line (a key already in the file is refused, not replaced); `--sample --lang X` picks the
   back-translation spot check (seeded); `--self-test` runs first and a real run refuses until it passes.
   A fragment key is refused when it is not English's, is a derived name key (`mcmmo.skill.*` / `mcmmo.subskill.*`),
   is already in the file, is blank, changes the `{n}` multiset, has a stray brace, a colour code mcMMO does not
   render or a doubled apostrophe; a client key (screen / `mcmmo.`) also when it carries a colour code or `{n}`, or
   uses other `%s` arguments than English.
2. **Guards (`LocaleFilesTest`):** no key defined twice in one file (Properties keeps the last one silently, so a
   machine line could shadow a human one unseen); every language in `TRANSLATED_IN_FULL` has every English server and
   screen key (owner's ruling; grows by five per stop); a machine-section string resolves through `LocaleLoader` for
   a German player (the real file, the real loader). Each with a negative twin.
3. **Upstream name defects** (cs_CZ `SkullSplitter.Name`, da `BeastLore.Name`, found in L3): the importer gains a
   10th rejection, *"a name key holding a colour code"* (a skill / sub-skill name is plain text in English); re-run
   `--all` and only those keys may move. They become gaps that L6 / L7 fill. Dry run first, diff read.
4. **Translation style:** follow the language's upstream register (German *du*, French *tu*/*vous* as upstream
   writes it...) and the glossary; keep every colour code, `{n}`, `%s` and `[[TOKEN]]` where the sentence needs it;
   keep `mcMMO`, command names (`/mcstats`) and config keys literal.
5. **Spot check per language:** 12 seeded machine strings, back-translated to English by a separate pass and
   recorded beside the English in the RESULT.

**Files:** `scripts/machine-translations.py` (new), `scripts/import-upstream-locales.py` (10th rejection + its
self-test case), `locale_{de,es,fr,pt_BR,ru}.properties` (marked section), `assets/mcmmo/lang/*.json` (regenerated by
`:common:26.3:clientLang`), `LocaleFilesTest`, possibly `ClientLangFilesTest` expectations.
**Proof:** script `--self-test`; gate 1 (common × 3 nodes + loaders 26.3; baseline 2461 / 2457 / 2457 + 54 / 18 /
29); `probeJar releaseJars`; gate 15 `--only locale.` × 4 loaders 26.3 + `--control` fabric (the lang files every
client loads changed); mutations: a machine line duplicating a human key, a key removed from a filled language, a
`{0}` dropped from a machine string, each killed by the named check.
**Rollback:** data, tests and a script on `mc/26.x`, `git revert`. The script never deletes; the importer re-run is
dry-run first and its diff is read before `--write`.
**NOT doing in L4:** the other 15 languages (L5 – L7); any human translation's text; number formatting; wiki (L8);
the `fishing.ice_fishing` open row.

### L4 — RESULT (session 134, 2026-11-24) — 🟡 filled + gate 1 green; gate 15 grid INCOMPLETE at session end, NOT PUSHED

- **Commits:** 62cefefa0 importer 10th rejection (cs/da name defects become gaps; only those 2 keys moved over all 20);
  97cd727dc tool + guards + German 919; 0eb188da1 es 836; 355afb9fb fr 956; 4fb581d06 pt_BR 842; 147ea8ad4 ru 893;
  fd4a7b004 tool prints UTF-8 on a Windows console; b0923d784 German "Dauer von <Name>" → "Dauer: <Name>" (8 lines).
  `TRANSLATED_IN_FULL` = de, es, fr, pt_BR, ru (1834 keys each, 0 English keys missing; client files 530 keys, 0 left out).
- **Mutations, each killed by its check only:** duplicate human key below the marker (de) → `noFileDefinesAKeyTwice`;
  `JSON.Rank` removed (es) → `everyLanguageTranslatedInFullHasEveryEnglishString`; `{0}` dropped (fr) →
  `everyFileIsStrictUtf8...` + `everyValueFormats...`. Files restored, hash-identical.
- **Spot check** (`--sample --n 12 --seed l4`, back-translated): de, es, fr, pt_BR, ru 12 / 12 keep the meaning; one
  defect class found in German (wrong case after "von", 8 lines) and fixed in b0923d784.
- **Proof** (scratchpad s134 `chain-l4.txt`): gate 1 common **2465 / 2461 / 2461**, fabric **54**, neoforge **18**, forge
  **29**, 0 failures, 0 stale XML, all exit 0; jars × 3 each 21 locale + 34 lang files; gate 15 `--only locale.` fabric
  0.19.5 26.3 **7 / 7 PASS**. ⚠️ Gate 1 may have read locale_de before b0923d784 landed (a server-only text change).
- **Gate 15 `--only locale.` (7 of 240), 26.3:** quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9 each **7 / 7 PASS**,
  exit 0; `--control` fabric **7 / 7 FAILED** as it must, exit 0; chain `CHAIN-DONE` 03:08:58.
- **Still open:** a locale-test re-run on HEAD (b0923d784 may postdate gate 1's read of locale_de); owner review.

### L5 — plan (session 135, 2026-11-24)

Owner, session 135: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L4. No owner-only question in L5: the languages, stops, style and the full-translation ruling
were all set in L4. Another editor instance works on a separate Minecraft project on this machine: no java process,
port or game window is touched that this session did not start.

**Measured (session 135, `--gaps`):** zh_CN 806, zh_TW 846, ja_JP 847, ko 906, it 856 = **4261** strings, 936 distinct
keys (796 common to all five).

**Decisions (mine), L5:**
1. **Same tool, same guards, no code change.** `scripts/machine-translations.py --apply` is the only way in;
   `TRANSLATED_IN_FULL` grows to ten. The L4 mutations proved each guard; L5 re-proves the one it extends (a key
   removed from zh_TW fails `everyLanguageTranslatedInFullHasEveryEnglishString`).
2. **Each file's own vocabulary wins** (the `--gaps` glossary). zh_TW is written as Taiwan Traditional Chinese with
   Taiwan's terms (伺服器, 設定, 物品), never a character conversion of zh_CN. A glossary name carrying an annotation
   (zh_CN `SkullSplitter.Name` = "斩首者 (主动技能)") is used bare inside a sentence.
3. **Register follows upstream's file:** ja_JP polite (です／ます) as upstream writes it, ko formal (합니다) likewise,
   Italian as its upstream file addresses the player.
4. **CJK punctuation:** full-width （），。！？：in running text where the upstream file uses it; ASCII kept wherever it
   is syntax: colour codes, `{n}`, `%s`, `[[TOKEN]]`, `/commands`, config keys, `mcMMO`. Full-width braces are not
   MessageFormat braces, so a full-width ｛ can never pass as a placeholder: the `{n}` multiset check sees it missing.
5. **No new gate 15 scenario for a CJK language.** The chat path is byte-agnostic past the UTF-8 decoder that German
   (multi-byte umlauts) already drives in game, and `LocaleFilesTest` reads every file as strict UTF-8.
6. **Spot check per language:** `--sample --n 12 --seed l5`, back-translated, recorded beside the English.

**Files:** `locale_{zh_CN,zh_TW,ja_JP,ko,it}.properties` (marked section only), `assets/mcmmo/lang/*.json`
(regenerated by `:common:26.3:clientLang`), `LocaleFilesTest.TRANSLATED_IN_FULL`.
**Proof:** gate 1 (common × 3 nodes + loaders 26.3; baseline 2465 / 2461 / 2461 + 54 / 18 / 29, no test count change);
`probeJar releaseJars` (21 locale + 34 lang files per jar); gate 15 `--only locale.` × 4 loaders 26.3 + `--control`
fabric; the zh_TW mutation above.
**Rollback:** data and one test constant on `mc/26.x`, one commit per language, `git revert`. The tool never removes a
line.
**NOT doing in L5:** L6 / L7 languages; any human translation's text (an upstream defect seen is recorded, not fixed);
number formatting; wiki (L8); the `fishing.ice_fishing` open row.

### L5 — RESULT (session 135, 2026-11-24) — ✅ filled + proven (local commits on `mc/26.x`), NOT PUSHED

- **Commits:** 1785e7b76 plan; 5011dbb99 zh_CN 806; ea5c89ca4 zh_TW 846 (+ zh_hk.json, which zh_HK clients read);
  8e911c536 ja_JP 847; 8d91150fb ko 906; be690d6f5 five ja / ko lines renamed to the file's own sub-skill names;
  1594590d6 it 856. `TRANSLATED_IN_FULL` = ten languages, each 1834 keys, 0 English keys missing; every client lang
  file 530 keys, 0 left out. ⚠️ 5011dbb99's message says the locale test classes are 57 tests: **wrong, they are 55**
  (8 classes; a miscount, not a test change).
- **L4's open item closed:** the full common 26.3 suite on HEAD be6f91ada: 2465 tests, 0 failures, 0 stale, exit 0.
- **Name check (new, scratch `namecheck.py`):** every sub-skill / skill named in a machine string's English must appear
  as the file's own name for it. Found 7 lines rendered afresh: ja Catalysis + Pummel, ko Catalysis + Greater Impact
  (x2) + Pummel (fixed be690d6f5), it Greater Impact + Pummel (fixed before apply). zh_CN, zh_TW clean. Remaining hits
  read and dismissed: a skill name inside a sub-skill name (Trophy *Hunter*), verbs (泳ぐ, *Plana*), a stat label
  ("Fuel Efficiency"), and ko Excavation / Herbalism, where upstream has two names and the correct one (발굴, 약초학)
  is used on purpose. **Recommended for L6:** make it a report mode of `scripts/machine-translations.py`.
- **Mutation, killed by its check only:** `JSON.Rank` removed from zh_TW → `everyLanguageTranslatedInFullHasEveryEnglish
  String` fails (11 tests, that 1 failed); file restored, byte-identical.
- **Spot check** (`--sample --n 12 --seed l5`, back-translated): zh_CN, zh_TW, ja_JP, ko, it 12 / 12 keep the meaning
  (3 of the 60 are word-free format strings copied as-is). No new defect class beyond the name check's.
- **Upstream defects seen, not fixed (human text above the marker):** ja_JP `Guides.{Crossbows,Tridents,Maces}.*` hold
  untranslated English plus a stale "WIP skill" line; zh_TW Limit Break descriptions stop after the first sentence and
  its ability `Other.Off` lines read "進入冷卻" (enters cooldown); ja_JP ability `Off` lines read "を消耗した"
  ("consumed"); ko names Excavation twice (파괴 / 발굴) and Herbalism twice (약초 채집 / 약초학).
- **Proof** (scratchpad s135 `chain-l5.txt`, HEAD 1594590d6, `CHAIN-DONE` 07:03:35): gate 1 common **2465 / 2461 /
  2461**, fabric **54**, neoforge **18**, forge **29**, 0 failures, 0 stale XML, all exit 0; `probeJar releaseJars`,
  jars × 3 each 21 locale + 34 lang files; gate 15 `--only locale.` (7 of 240), 26.3: fabric 0.19.5, quilt 0.30.2,
  neoforge 26.3.0.99, forge 66.1.9 each **7 / 7 PASS**, exit 0; `--control` fabric **7 / 7 FAILED** as it must, exit 0.
- **Not run, by plan:** gate 14 / gate 3 / the whole gate 15 registry (release proof, 85.J); no push.

### L6 — plan (session 136, 2026-11-24)

Owner, session 136: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L5. No owner-only question in L6 (languages, stops, style and the full-translation ruling were set
in L4). Another editor instance shares this machine: java PID 6408 was running at session start and is not mine; no
java process, port or game window is touched that this session did not start. Stop after the L6 RESULT.

**Measured (session 136, `--gaps`):** pl 946, hu_HU 924, lt_LT 944, cs_CZ 1327, nl 1483 = **5624** strings.

**Decisions (mine), L6:**
1. **The name check becomes `--names --lang X [--fragment F]`** in `scripts/machine-translations.py` (L5's
   recommendation; the scratch `namecheck.py` is gone). For every machine string (and every fragment string), each
   skill / sub-skill / item name its English holds (`Overhaul.Name.*`, `*.SubSkill.*.Name`, `Item.*.Name`; a name
   inside a longer matched name is skipped, so *Trophy Hunter* does not ask for *Hunter*) must appear in the
   translation as the file's own name. **Stem match**, because pl / cs / lt / hu decline a name inside a sentence
   (*Górnictwo* → *Górnictwa*, *Bányászat* → *Bányászatot*): a Latin / Cyrillic word of 6+ letters matches on its first
   `max(4, len-3)` letters, case-folded; a CJK or short word matches whole; a parenthesised annotation and colour codes
   are stripped from the name. **A report, exit 0 with its hit count**: L5 showed hits a reader dismisses (a verb, a
   stat label, a word with two upstream names), so it cannot be a gate. Self-test: a hit, an inflected non-hit, a
   nested name skipped.
2. **Register follows each upstream file:** pl *ty*, cs *ty*, hu informal (*vagy*), nl *je / jij*, lt *jūs* (85 vs 21
   forms upstream). Each file's own names win (the glossary); where upstream left a name English or a gap (cs / nl
   are 36 % / 25 % human), the machine section supplies it and every machine string uses that one name.
3. **cs_CZ `Skills.SkullSplitter...Name`**, the upstream defect the importer turned into a gap in L4, is filled here.
4. **Same tool, same guards:** `--apply` is the only way in; `TRANSLATED_IN_FULL` grows to 15.

**Files:** `scripts/machine-translations.py` (`--names` + self-test cases), `locale_{pl,hu_HU,lt_LT,cs_CZ,nl}.properties`
(marked section only), `assets/mcmmo/lang/*.json` (regenerated by `:common:26.3:clientLang`),
`LocaleFilesTest.TRANSLATED_IN_FULL`.
**Proof:** tool `--self-test`; `--names` read per language; gate 1 (common × 3 nodes + loaders 26.3; baseline 2465 /
2461 / 2461 + 54 / 18 / 29, no test count change); `probeJar releaseJars` (21 locale + 34 lang files per jar); gate 15
`--only locale.` × 4 loaders 26.3 + `--control` fabric; mutation: a key removed from nl fails
`everyLanguageTranslatedInFullHasEveryEnglishString`; spot check `--sample --n 12 --seed l6`, back-translated.
**Rollback:** a script mode, data and one test constant on `mc/26.x`, one commit per language, `git revert`. The tool
never removes a line.
**NOT doing in L6:** L7 languages; any human translation's text (a defect seen is recorded, not fixed); number
formatting; wiki (L8); the `fishing.ice_fishing` open row.

### L6 — RESULT (session 136, 2026-11-24) — ✅ filled + proven (local commits on `mc/26.x`), NOT PUSHED

- **Commits:** 39c1a3a43 plan; c7044e459 + 1ce78620a `--names` (and its fix: a colour code glued to a name defeated
  the word boundary; one hit per string and name); 0d5be173b pl 946; 62b103774 hu_HU 924; 825878b84 lt_LT 944;
  0ad2828d1 `--apply` refuses a word mixing Latin and Cyrillic letters; 9eff2659c cs_CZ 1327 (fills the Axes Skull
  Splitter name the importer refused in L4); c50a11adb nl 1483; e8f1223df lt_LT standalone labels to the nominative
  (58 lines). `TRANSLATED_IN_FULL` = 15 languages, each 1834 keys, 0 English keys missing; client lang files 530 keys.
- **Tool:** `--names` is a report (exit 0 with a count), stem-matched for declined names; self-test x6, the stem and
  nesting logic and both fixes each mutated → self-test fails; converse check on the pre-be690d6f5 ja/ko files reports
  L5's lines, and none after. Hits per language, all read and dismissed (declension, a verb, a stat label, activity
  nouns): pl 6, hu_HU 1, lt_LT 22, cs_CZ 6, nl 1. One real hit fixed before apply (cs particle label used a declined
  form with diacritics where the file's name is `Vyssi ucinek`).
- **Homoglyph:** a Cyrillic е typed into a Czech word passed every check; found by a one-off scan, fixed before apply,
  and now refused by `--apply` (self-test x13; check off → fails; 0 hits in all 13 filled machine sections).
- **Mutation, killed by its check only:** `JSON.Rank` removed from nl → `everyLanguageTranslatedInFullHasEveryEnglish
  String` fails (11 tests, that 1); restored, identical.
- **Spot check** (`--sample --n 12 --seed l6`, back-translated): pl, hu_HU, cs_CZ, nl 12 / 12 keep the meaning; lt_LT
  11 / 12: `Husbandry.Listener` read "Gyvulininkystės įgūdžių:" (a genitive, "of husbandry skills:", left dangling).
  Upstream lt keeps its genitive skill names only before a head noun and writes labels as nominatives ("Alchemija:"),
  so all 58 standalone labels (20 `JSON.<Skill>`, 12 `Listener`, 26 settings toggles) were rewritten (e8f1223df), by a
  scratch script that touched only those machine lines and asserted nothing else changed.
- **Locale test classes:** 58 tests (LocaleFiles 11, LocaleLoader 12, McLocale 10, ClientLangFiles 6,
  SkillLocaleCompleteness 6, SettingsTranslations 1, MilestoneAdvancementResources 9, MilestoneAdvancementTranslation 3).
  No test was added since L5, so L5's "55" counted a different set; stated per class from now on.
- **Upstream defects seen, not fixed (human text above the marker):** ru `Commands.PowerLevel.Leaderboard` "Tаблица" and
  `Guides.Alchemy.Section.0` "ОПЫTА" (Latin T inside Cyrillic); pl names Unarmed "Niezręczność" (clumsiness); pl
  `Excavation.SubSkill.GigaDrillBreaker.Name` "Giga Wiertłol" (its messages say "Giga Wiertło"); cs sub-skill names
  without diacritics or in English (`Vyssi ucinek`, `Green Terra (SCHOPNOST)`, "Volání divociny"), used as spelled.
- **Proof** (scratchpad s136 `chain-l6.txt`, HEAD e8f1223df, `CHAIN-DONE` 15:43:47): gate 1 common **2465 / 2461 /
  2461**, fabric **54**, neoforge **18**, forge **29**, 0 failures, 0 stale XML, all exit 0; `probeJar releaseJars`, jars
  × 3 each 21 locale + 34 lang files; gate 15 `--only locale.` (7 of 240), 26.3: fabric 0.19.5, quilt 0.30.2, neoforge
  26.3.0.99, forge 66.1.9 each **7 / 7 PASS**, exit 0; `--control` fabric **7 / 7 FAILED** as it must, exit 0.
- **Not run, by plan:** gate 14 / gate 3 / the whole gate 15 registry (release proof, 85.J); no push.

### L7 — plan (session 137, 2026-11-24)

Owner, session 137: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L6. No owner-only question in L7 (languages, stops, style and the full-translation ruling were set
in L4). Another editor instance shares this machine: java PIDs 6408 (VS Code language server) and 24284 were running at
session start and are not mine; no java process, port or game window is touched that this session did not start. Stop
after the L7 RESULT.

**Measured (session 137, `--gaps`):** da 1483, th_TH 1410, fi 1681, cy 1703, sv 1709 = **7986** strings. Upstream's
human share is the smallest of all 20 (8 – 30 %), so most of each file's names are chosen here.

**Decisions (mine), L7:**
1. **Register follows each upstream file:** da *du* (37 forms, 0 *De*), sv *du* (18, 0 *Ni*), fi *sinä* (9, 0 *te*),
   cy *chi* (14, 0 *ti*), th *คุณ* (69).
2. **Names: the file's own wherever it has one, with two rules for a file that disagrees with itself.** (a) da gives
   five skills two names (`Excavation.Listener` *Udgravning* vs `SkillName` *UDVINDING*; Fiskeri / FISKER; Urtekundskab
   / NATURMEDICIN; Minedrift / MINER; Tæmning / TÆMMER), fi one (Kaivuu / KAIVANTO): the noun the `Listener` uses wins.
   (b) A skill named only by a verb (da *Reparer*, sv *Reparera*, sv *Tämja*) gets the noun (*Reparation*,
   *Reparation*, *Tämjning*), because the name sits in sentences and labels as a noun. Every machine string uses the
   one name chosen.
3. **th_TH keeps English skill, ability and sub-skill names**, as upstream's own Thai does in every `Listener`
   (`ทักษะ Mining:`) and activation message; a Thai sub-skill name upstream has (the Repair family, *ซ่อมแซม*) is used.
   The text around the names is Thai. *Rejected:* Thai names in the machine section only, which would give one skill two
   names in one file.
4. **Templates never put a particle, article or mutating word on a substituted name** (L5's rule), which in cy also
   keeps a name out of Welsh initial mutation (*Mwyngloddio* stays as spelled after a colon). The `--names` report is
   stem-matched for Latin script; a mutated cy name or an inflected fi name it flags is read, not "fixed".
5. **Same tool, same guards:** `--apply` is the only way in; `TRANSLATED_IN_FULL` grows to 20, which is every language
   upstream ships.

**Files:** `locale_{da,th_TH,fi,cy,sv}.properties` (marked section only), `assets/mcmmo/lang/*.json` (regenerated by
`:common:26.3:clientLang`), `LocaleFilesTest.TRANSLATED_IN_FULL`.
**Proof:** `--names` read per language; gate 1 (common × 3 nodes + loaders 26.3; baseline 2465 / 2461 / 2461 + 54 /
18 / 29, no test count change); `probeJar releaseJars` (21 locale + 34 lang files per jar); gate 15 `--only locale.`
× 4 loaders 26.3 + `--control` fabric; mutation: a key removed from sv fails
`everyLanguageTranslatedInFullHasEveryEnglishString`; spot check `--sample --n 12 --seed l7`, back-translated.
**Rollback:** data and one test constant on `mc/26.x`, one commit per language, `git revert`. The tool never removes
a line.
**NOT doing in L7:** any human translation's text (a defect seen is recorded, not fixed); number formatting; wiki
(L8); the `fishing.ice_fishing` open row.

### L7 — RESULT (sessions 137 + 138, 2026-11-24) — ✅ filled + proven (local commits on `mc/26.x`), NOT PUSHED

- **Commits:** 29ea67ecb plan; 53cd62fde da 1483; 184defa26 th_TH 1410; dff060924 fi 1681; daac0e59a cy 1703;
  53384bfed sv 1709 (= the plan's 7986); 40209650a the Limit Break PVE tooltip in English + 15 languages (below).
  `TRANSLATED_IN_FULL` = **20 languages, every one upstream ships**, each 1834 keys, 0 English keys missing; client
  lang files 530 keys. Locale test classes 58 / 58 after each language.
- **Names:** per decision 2, the `Listener` noun won where upstream named a skill twice (da ×5, fi Kaivuu) and a
  verb-only name became the noun (da/sv *Reparation*, sv *Tämjning*); th_TH keeps English names (decision 3).
  `--names` hits, all read: da 1 (a verb), th_TH 33 (Repair skill vs sub-skill share an English name; verbs), fi 19
  (declension, verbs, a sibling sub-skill's own name: the Woodcutting guide's *Puusato* is Harvest Lumber), cy 7
  (initial mutation in running prose, *a Physgota*, *o Fwyngloddio*; upstream's own cy names two double-drop
  sub-skills in English, "Double Drops", used as spelled), sv 7 (verbs). Caught before apply in session 137: a cy
  colour code glued into a word (`&chleddyf`, found by the per-chunk colour-code-set check), sv `particles_bleed`, th
  Daze.
- **Mutation, killed by its check only:** `Commands.XPGain.Cooking` removed from sv →
  `everyLanguageTranslatedInFullHasEveryEnglishString` fails naming `sv` and that key (11 tests, that 1); restored
  from the scratch copy, tree clean.
- **Spot check** (`--sample --n 12 --seed l7`, back-translated): da, th_TH, cy, sv 12 / 12 keep the meaning; fi
  11 / 12. The miss was `mcmmo.configuration.skills_general_limit_break_allow_pve.tooltip`: English "mods that add
  humanoid NPCs will have those NPCs take the full bonus too" was read as "the NPCs **get** the bonus". The same key
  in all 20: **15** said "receive" (de pt_BR ru ja_JP ko pl hu_HU lt_LT cs_CZ nl da th_TH fi cy sv), so a warning
  about the player's own hits read as "NPCs get stronger"; es fr it zh_CN zh_TW said "suffer". The cause was the
  English. 40209650a rewords it ("humanoid NPCs that mods add take the full bonus damage from your hits too") and
  rewrites the 15 sentences, each in its language's take/suffer-damage idiom, by a scratch script (dry run first,
  exactly one line and one ⚠ per file or refuse, temp + replace); en_us.json + 19 regional lang files regenerated;
  locale + settings tests 73 / 73. Wiki and `advanced.yml` keep their English ("take the full bonus"), which reads
  correctly in context; L8 decides.
- **Style notes, not defects:** da `exploit_fix_husbandry_harvest_cooldown_seconds.tooltip` "betaler igen" is a
  literal "pays again" (understood); th_TH `mcmmo.advancement.role.hunter` renders "Slayer" as นักล่า ("hunter"),
  on theme for the skill.
- 🟡 **Open, found here:** nothing marks a translation stale when its **English is reworded**. `TRANSLATED_IN_FULL`
  fails on a new key, never on a changed one, so 40209650a's English change would have passed every test with all 20
  translations of the old text. A fix needs a recorded English fingerprint per machine string (a design change to
  the marked section's format); not built in L7.
- **Proof:** (scratchpad s138 `chain-l7.txt`, HEAD 40209650a, `CHAIN-DONE` 20:16:46, checked against the disk: log mtime,
  every step's own log and `g15/*.out`): gate 1 common **2465 / 2461 / 2461**, fabric **54**, neoforge **18**, forge
  **29**, 0 failures, 0 stale XML, all exit 0; `probeJar releaseJars`, jars × 3 each 21 locale + 34 lang files; gate 15
  `--only locale.` (7 of 240), 26.3: fabric 0.19.5, quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9 each **7 / 7 PASS**,
  exit 0; `--control` fabric **7 / 7 FAILED** as it must, exit 0. ⚠️ This session's background-task notices and
  Monitor events reported steps the disk did not have yet (`.agent/memory/gotchas.md`); none is used here.
- **Not run, by plan:** gate 14 / gate 3 / the whole gate 15 registry (release proof, 85.J); no push.

### L8 — plan (session 139, 2026-11-24)

Owner, session 139: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L7. No owner-only question: corrections reach the repo the way every other report does (issues,
PRs welcome: `wiki/Building-from-Source.md`, `wiki/Home.md`). L8 grows by two tooling rows found while planning its
docs, because the page cannot honestly tell a translator how to fix a string until both exist.

**Found (measured, session 139):**
- **A correction has nowhere safe to live.** `import-upstream-locales.py --write` rewrites everything above the
  machine marker, so a player's fix to an upstream string is lost at the next re-import; `machine-translations.py
  --apply` re-sorts everything below it, so a fix written there sits under *"Machine-translated"* forever. Design 5
  (*"a corrected string moves out of that section"*) names no destination.
- **L7's open row:** a reworded English string marks no translation stale (40209650a would have passed with all 20
  translations of the old text).
- Docs: zero mentions of languages, locale or translation in `README.md` and all 18 wiki pages (only
  `Building-from-Source.md:35`'s *"locale"* in the resources row). `Configuration.md` has no `General.Locale`.
  Limit Break's *"those NPCs take the full bonus too"* in `Skills.md:21`, `Differences-from-mcMMO.md:69`,
  `Troubleshooting.md:111`, `advanced.yml:102-104`.

**Decisions (mine), L8:**
1. **A third section, `# Corrected by hand - no script rewrites these lines`, at the end of every locale file.** Order:
   upstream import / machine / corrected. The importer keeps it verbatim and does not import a key it holds; `--apply`
   merges only into the machine section and keeps it verbatim. **`machine-translations.py --correct FRAGMENT --lang x`**
   (dry run default, `--write`): each key checked by the same `problems()`, its old line removed from whichever
   section held it, the new one added to the corrected section; prints old → new per key; round-trip check; temp +
   replace. A hand edit in the GitHub web editor is equally valid; the tests check the result. *Rejected:* corrections
   in place above the marker (lost on re-import); a per-key "human" comment tag (Properties drops comments, so no
   tool or test could read it cheaply).
2. **English fingerprints: `common/src/test/resources/locale-english-fingerprints.txt`**, one line per English key
   (server keys of `locale_en_US` + the screen keys): the key and the first 16 hex digits of SHA-256 over the UTF-8
   English **that every translation of the key translates**. One fingerprint per key, not per language: all 20 are
   `TRANSLATED_IN_FULL`, so a reworded English string makes every translation of it stale at once. A test fails when
   the set differs from English's keys or any hash differs from today's English, naming the key and the command.
   Written only by the script: `--stale` (report; exit 1 when anything is stale, new or orphaned), `--fingerprint`
   (adds new keys and drops orphans; **refuses** to touch a key whose English changed), `--retire KEYS` (changed
   English: removes that key's line from every locale file, any section, then re-fingerprints it, so
   `TRANSLATED_IN_FULL` fails until each language is re-translated through `--gaps` / `--apply`), `--same-meaning
   KEYS` (changed English, same meaning, e.g. a typo: re-fingerprints, translations kept). `--retire` and
   `--same-meaning` refuse an empty key list and a key that is not stale. Test resources, so Gradle sees the file as a
   test input (no cached pass, `gradle-undeclared-input-cached-pass`). *Rejected:* a fingerprint per language
   (20 × 1835 lines for a state that is all-or-nothing today); storing the English text (a second copy of English
   that diffs noisily; `git log -p` has the old text); hashing in a comment beside each translated line (Properties
   drops comments, and the human section is the importer's).
3. **Limit Break wording:** the four doc / config places say *"take the full bonus damage from your hits too"*, as the
   tooltip now does. Same meaning; the English reader stops having two phrasings for one rule.
4. **Docs:** new `wiki/Translations.md` (the 21 languages and how each player gets theirs; what the three sections
   mean; how to report or fix a string, by hand or by `--correct`; what a maintainer runs when English changes;
   where the files live; the known limits: numbers keep US formatting, the wiki is English); `Configuration.md` a
   `General.Locale` entry (and `config.yml` in *The files*); `_Sidebar.md` + `Home.md` link it; `README.md` one
   line. Caveat-expiry pass: grep for the symptom (*English*, *language*, *translat*, *locale*), not the files edited.

**Milestones (each a stop for the owner's review):**
- **L8a — the tooling:** decisions 1 and 2. Commits: (i) the corrected section in both scripts + their self-tests +
  `LocaleFilesTest` (marker once per file, after the machine marker; negative twins) + the marker added to the 20
  files; (ii) the fingerprint file + `--stale` / `--fingerprint` / `--retire` / `--same-meaning` + self-tests +
  `LocaleFilesTest` fingerprint check with its twins (changed, missing, orphan). Mutations: reword one English string
  → the fingerprint test fails naming it; `--retire` it → `TRANSLATED_IN_FULL` fails naming 20 languages; restore.
- **L8b — docs + proof:** decisions 3 and 4, then gate 1 (common × 3 + loaders), gate 2 (`mixin-allow-audit.py
  --check`, nothing mixin-side changed: the proof that nothing did), gate 15 `--only locale.` × fabric / quilt /
  neoforge / forge on 26.3 + `--control` fabric; RESULT here; §93 closes.

**Rollback:** code, data and docs only, commits on `mc/26.x`, `git revert` each. Every locale file write goes through
temp + replace after a dry run; the 20 files are committed before any tool touches them.
**NOT doing in L8:** a per-language fingerprint; re-importing from a newer upstream commit; translating the wiki;
number formatting per locale; gate 14 / gate 3 / the whole registry (85.J's release proof); any push.

### L8a — RESULT (session 139, 2026-11-24) — ✅ DONE (ddcdc0089, 5cdc04b33), NOT PUSHED

- **Corrected section** (ddcdc0089): marker added to the 20 files by a scratch script (dry run, parsed pairs asserted
  unchanged per file, temp + replace; 1834 keys each before and after). `LocaleFilesTest.sectionProblems` + twins
  (missing, twice, swapped, marker text inside a value). Mutation: the marker removed from sv → exactly
  `everyTranslationSaysWhereItsStringsCameFrom` fails, naming sv. Both scripts' new functions, each broken in memory
  (8 mutations), fail their self-tests. `--correct` dry run on the real `de` file: an unchanged value refused, two
  fixes shown with the section each came from (upstream, machine), nothing written.
- **Fingerprints** (5cdc04b33): **1835** keys. Baseline checked against history, not assumed: since the L2 import
  (db099bfe2) exactly one English string changed (the Limit Break tooltip, re-translated by 40209650a). Mutation on
  `Ability.Generic.Refresh`: reworded → only `everyTranslationTranslatesTodaysEnglish` fails, naming it; `--retire`
  refusals exit 1 (empty list, `" , "`, a key that is not stale); `--retire --write` drops 20 lines → only
  `TRANSLATED_IN_FULL` fails. **Found and fixed here:** that test stopped at the first language (`nl`); it now names
  all 20 at once. `--same-meaning --write` changes one fingerprint line, suite green. Restored byte-identical (SHA-1
  of all 22 files) after each.
- **Suite:** common 26.3 `test` **2454** (241 XML, all fresh) + `tagBoundTest` **13** = 2467 = L7's 2465 + 2 new,
  0 failures (before the message fix); after it, locale + settings + milestone classes 101 / 101. Vacuity census: no
  candidate in `LocaleFilesTest`. Gate 1 on every node + loaders is L8b's proof.
- ⚠️ Two tool traps, in `.agent/memory/gotchas.md`: the Bash tool collapses `\\` before a heredoc's Python sees it
  (a scripted Java edit got real newlines in string literals; restored from HEAD, redone with Edit); the Edit tool
  once left `LocaleFilesTest.java` CRLF in the working tree (`git ls-files --eol` shows it; grep here hides `\r`).

### L8b — RESULT (session 140, 2026-11-25) — ✅ DONE (8677b5773, fce5ae988), NOT PUSHED; §93 closes

Owner, session 140: *"continue with the project, ask any questions early, you make the major technical decisions"*.
Taken as the yes on L8a. No owner-only question.
- **Limit Break wording** (8677b5773): `Skills.md`, `Differences-from-mcMMO.md`, `Troubleshooting.md`, `advanced.yml`
  now say the NPCs *"take the full bonus damage from your hits too"*, as the tooltip does since 40209650a. No test
  pinned the old text (grepped).
- **Docs** (fce5ae988): new `wiki/Translations.md`: the 21 languages, their Minecraft codes, and the human / machine
  split **measured** per file (section line counts, e.g. zh_CN 1028 / 806, sv 125 / 1709; 0 corrected anywhere yet); how a
  player gets theirs and what stays English; forcing one language; on a server (chat translated without the mod,
  plaques and screens need it); fixing a string (issue, or a PR into the corrected section by hand or `--correct`;
  the line rules, read from `problems()` / `bad_colours` / `placeholders` rather than recalled; `clientLang --write` for
  `mcmmo.*` keys); the three sections; the maintainer's `--stale` / `--fingerprint` / `--retire` / `--same-meaning`;
  known limits. `Configuration.md`: *Choose the language* + the `config.yml` row (an unshipped forced code reads
  English, checked in `McLocale.of`, not the plan's "reads as auto"). `Differences-from-mcMMO.md`: per-player language
  is a behaviour row. Links: `_Sidebar.md`, `Home.md`, `README.md`. `LocaleFilesTest`'s fingerprint message already
  named `wiki/Translations.md`; it now exists.
- **Caveat-expiry pass:** grep of README, wiki, shipped YAML, `PLAYTEST_G.md` and main sources for *English only /
  untranslated / not translated / single language*: nothing stale (one dated past-tense javadoc in `GeneralConfig`,
  correct). Left alone, tracked elsewhere: `Home.md`'s Fabric-only rows (85.M), `Building-from-Source.md`'s
  pre-Stonecutter layout.
- **Proof** (scratchpad s140 `chain-l8.txt`, HEAD fce5ae988, `CHAIN-DONE` 01:38:33, every step's own log and
  `g15/*.out` read on disk): gate 1 common **2467 / 2463 / 2463** (26.3 / 26.2 / 26.1.2), fabric **54**, neoforge
  **18**, forge **29**, 0 failures, 0 stale XML, all exit 0; gate 2 `mixin-allow-audit.py --check` **PASS** on all
  three nodes; jars × 3 each 21 locale + 34 lang files; gate 15 `--only locale.` (7 of 240), 26.3: fabric 0.19.5,
  quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9 each **7 / 7 PASS**, exit 0; `--control` fabric **7 / 7 FAILED**
  as it must, exit 0.
- **Not run, by plan:** gate 14 / gate 3 / the whole gate 15 registry (85.J's release proof); no push.

---

## §94 — the remaining open rows I can close (session 128, Tier 1 per stop) — ✅ DONE (M1 s128, M2 s129, M3 s130)

**Owner, session 128 (2026-11-18):** *"continue with the project, ask any questions early, you make the major
technical decisions"*. Taken as the yes on §92 M2 and on the §93 plan. No owner-only call is in this section: every
row is technical, and the push hold stands. **Restore point** `b9439e4e1`. Never stage `.gitignore` or the 6 plaque
json files (line-ending noise, not ours).

**Milestones — each a stop for the owner's review:**
- **M1 — the two code rows.** (a) Repair / Salvage durability widened from `short` to `int` end to end
  (`Repairable`, `Salvageable`, their factories and simple types, `RepairConfig`, `SalvageConfig`, `RepairManager`,
  `SalvageManager`, `RepairSalvageListener`, `GearDefaults`), and C.4's *"durability above 32767"* refusal deleted
  with it: Minecraft's own `max_damage` and damage value are `int`. (b) Enchantment ids keyed by `RegistryKeys.key`
  (path for `minecraft:`, whole id for any other namespace) in the fished-book pool and its whitelist / blacklist, so
  `othermod:fortune` neither matches the `Fortune` row nor **overwrites** vanilla Fortune in the pool (today's map is
  keyed by path, so the later of the two silently replaces the other). `RegistryKeyRatchetTest` loses its
  `FishingListener` row.
- **M2 — pins, comments, two closures.** Re-check every pre-release pin against its source today; move Forge 26.3 to
  the `-recommended` build with that node's proof (gate 1, gate 3, gate 14, gate 15 `--only` a sample + control) on
  Forge; the comment pass (`nossr50.fabric` names, Building-from-Source line 62); close the `Backport-of:` row as not
  applicable (frozen history is never rewritten); decide gates 4 / 12.
- **M3 — the coverage gaps.** A gate 15 death + respawn scenario on all four loaders (mcMMO's profile and the
  respawn grace survive the respawn); a written disposition for each other stated gap. **Added by M2's gates 4 / 12
  ruling:** a per-jar linkage check (every `net.minecraft` / `com.mojang` reference in each built jar resolves in every
  Minecraft version its node declares, with a `--self-test` and a control), then `extract-mc-surface.py`,
  `probe-bands.py` and `scripts/mc-surface.txt` deleted (restore point named in the commit) and
  `MixinManifestDeclarationTest`'s floor moved off `mc-surface.txt`.

**Decisions (mine), M1:**
- **Widen, not refuse.** *Rejected:* a WARN-and-refuse in the two YAML loaders (C.4's shape). It keeps a limit that
  exists only because legacy Bukkit held durability as a `short`; a modded item with 40000 durability would stay
  unrepairable for no reason Minecraft has. Widening removes the limit at its source, and with it the C.4 refusal
  and its count in the `mcMMO/ModGear` line.
- **Enchantments use the same key rule as items, blocks and entities** (`RegistryKeys.key`), not a fourth one.

**Decisions (mine), M2 (session 129, 2026-11-19):**
- **Pins, re-checked against each source today** (promotions_slim.json, maven.neoforged.net metadata,
  meta.quiltmc.org): only Forge 26.3 moved. `26.3-recommended` = `66.1.9`; NeoForge 26.1 / 26.1.1 still 0 releases
  (33 / 14 betas); Forge 26.1 / 26.1.1 still `-latest` only (62.0.9 / 63.0.2); Forge 26.1.2 / 26.2 pins equal
  `-recommended` (64.1.5 / 65.1.5); Quilt's newest release is still 0.30.2 (newest beta 0.31.0-beta.6), so the dev
  beta stays. NeoForge has newer **releases** on every line (26.3.0.113 etc.): not moved, a release pin already meets
  the rule and a bump is its own change with its own proof.
- **The Forge 26.3 floor moves with the pin** (`[66.1.9,67)`): the floor is the build proven on the line, as on every
  other node. No `mc/26.x` jar has shipped, so no player is on 66.1.0 – 66.1.8 with it.
  *Rejected:* keeping 66.1.0 as the floor; it would need its own proof re-run on every later change.
- **Gate 15 on the moved cell is the whole registry, not a sample**: a pin move is release-relevant and the release
  proof needs it anyway. `--control` with a sample (`combat.,archery.,mining.,taming.pet.,husbandry.xp.shear`).
- **Gates 4 / 12: retired in their current form, replaced in M3.** Both were built to plan ports across yarn bands
  from one manifest per branch; on `mc/26.x` gate 1 compiles every node against its own Minecraft and gate 2 checks
  every mixin site per node. The one risk still uncovered is a node jar running on a version it was not compiled
  against (26.1.2's jar on 26.1 / 26.1.1): a call into code no scenario reaches would fail there at run time. A
  per-jar linkage check against each declared version (26.x is unobfuscated, so names match without mappings) covers
  exactly that. *Rejected:* re-plumbing both scripts per node; a two-step manifest pipeline to answer a one-step
  question. Their two carried defects (exit 1 on an exception, the 42 / 41 warning) go with them.
- **`Backport-of:` row closed, not applicable.** Nothing in `scripts/` or `.github/` reads `%(trailers)` or
  `Backport-of`; fixing the old trailers means rewriting frozen shared history (a force-push, an absolute stop). The
  remedy line stays for new back-ports. (Measured today: 25 such commits on `--all`; the row's 16 was a lower bound.)
- **Comment pass:** 62 stale names in 41 files (`com.gmail.nossr50.fabric.*`, `fabric/mixin/`, `fabric/listeners/`)
  -> `mc`, comment lines only, every target class checked to exist. `wiki/Building-from-Source.md` line 62 now names
  the manifest without a path (true on every band); its layout table (line 34) waits for 85.M as planned.

**NOT doing:** changing any repair or salvage formula; Magic Hunter's own enchantment resolution (it already parses a
full `Identifier`); the 85.M docs row (after 85.J); the `Latest` badge row (verified at 85.J).

### M1 — RESULT (session 128, 2026-11-18) — ✅ DONE, not pushed

- **Durability:** `short` -> `int` in every type and call named above, plus clientSmoke `Anvils.damaged`. C.4's refusal
  deleted (`CompatFile.MAX_DURABILITY`, `Resolution.tooDurable`, the summary's *"N refused"* tail). `RepairManager`'s
  clamp is now `repairAmount <= 0 -> Integer.MAX_VALUE` (a full repair, as before for every vanilla item). Wiki
  `Mod-Compatibility.md` no longer states the 32767 cap.
- **Enchantments:** worse than the row said. The pool map was keyed by path, so `othermod:fortune` **replaced**
  vanilla Fortune in the pool, not just matched its row. Now `RegistryKeys.key` in the pool and in the whitelist /
  blacklist; `fishing_treasures.yml` says how to name a mod's enchantment.
- **Tests (+6 per node):** `CompatFileTest` (40000 accepted; the bad-gear case removed), `GearDefaultsTest` (a 40000
  item gets both entries at 40000 / 4 = 10000, from a 4-ruby recipe fixture), `RepairManagerTest`,
  `RepairSalvageDatatypeTest`, `SalvageManagerTest`, `FishingTreasureBookTest` (3: bare / `minecraft:` / namespaced
  rows each name one enchantment). `RegistryKeyRatchetTest` lost its `FishingListener` row, so a revert to `getPath`
  fails it.
- **Mutations:** 6 / 6 killed, each with a *"N tests completed, 1 failed"* line, after an unmutated control passed.
  ⚠️ The first two runs were **vacuous** (`cmd /c gradlew.bat` never resolved, every run exit 1 = "KILLED"), and m3 was
  first mis-scoped (widened the condition, kept the new body); both caught and re-run (gotchas.md).
- **Proof:** gate 2 PASS fabric 26.3 / 26.2 / 26.1.2. Gate 1 common **2427 / 2423 / 2423** (26.3 / 26.2 / 26.1.2, each
  +6), loaders 26.3 fabric 54, neoforge 18, forge 29, 0 failures. `probeJar releaseJars` exit 0. Gate 15 `--only
  repair.,salvage.,fishing.,compat.repair,compat.salvage` (25 scenarios) × 26.3: fabric 0.19.5 25 / 25, quilt 0.30.2
  25 / 25, neoforge 26.3.0.99 25 / 25, forge 66.1.0 24 PASS + 1 INCONCLUSIVE (`fishing.ice_fishing`: *"no cast settled
  in 3 rounds"*, a precondition, not a verdict), re-run alone 1 / 1 PASS. `--control` fabric: 25 / 25 FAILED, as it must.


### M2 — RESULT (session 129, 2026-11-19) — ✅ DONE, not pushed

- **Pins:** Forge 26.3 pin and floor `66.1.0` -> `66.1.9`; every other pre-release pin re-checked and unchanged (the
  decisions above). Forge's patched Minecraft sources differ in one file between the two builds
  (`TeleportRandomlyConsumeEffect`, which mcMMO does not touch).
- **Comment pass, `Backport-of:` row, gates 4 / 12:** as the decisions above; the gates 4 / 12 replacement is M3's.
- **Two gate 15 harness defects found by the proof, both fixed (mcMMO was right both times):**
  1. **The player's hurt frames.** The first whole-registry run on Forge ever: `unarmored.xp.attacker_cap` strike 1 paid
     200 where 300 was expected. A ServerPlayer counts `hurtTime` down in the entity tick its client's movement drives
     and the damage cooldown in `ServerPlayer.tick`; `hurtTime == 0` with the cooldown still above 10 makes vanilla deal
     `damage - lastHurt`. `Step.outOfHurtFrames` waits on vanilla's own bound (`damageCooldownTime` on 26.3,
     `invulnerableTime` on 26.1 – 26.2, a Stonecutter switch); the 4 player-side waits use it. ⚠️ A race: reverting the
     fix fails only when the clocks drift, so no single run proves it; the whole registry passing on Forge, and the
     five scenarios on every other loader, is the evidence.
  2. **The seam scenarios could never fail under `--control`.** `readSeam` graded "no seam record" INCONCLUSIVE, and the
     control cuts the seam, so the 8 seam scenarios ended INCONCLUSIVE there; the script fails a control on any
     INCONCLUSIVE (since 87.B). 87.T recorded that red control as "0 passes (45 FAIL + 6 INCONCLUSIVE each)". Now a
     FAIL: each caller has already seen the hit land through the loader's damage forward. The test that fails on a
     revert is the whole-registry control below. 🔑 **A control's verdict is its exit code, never a pass count.**
- **Proof, all on `mc/26.x` 26.3 with the uncommitted M2 tree:**
  - gate 2 Forge (`recompiled.jar`): 66.1.0 control PASS 77, 66.1.9 PASS 77, per-injector rows identical.
  - gate 1 (run 3, the committed tree): common **2427 / 2423 / 2423**, loaders fabric 54, neoforge 18, forge 29,
    0 failures, 0 stale XML. `probeJar releaseJars` exit 0; the 26.3 merged jar declares `[66.1.9,67)`.
  - gate 3 Forge 66.1.9: self-test 143 / 0; PASS 44 + persistence PASS 13 (runs 1, 2, 3).
  - gate 14 Forge 66.1.9: self-test 107 / 0; PASS (runs 1, 2, 3).
  - gate 15 Forge 66.1.9, **whole registry: 232 / 232** (run 2; run 1 was 230 + defect 1 + `fishing.ice_fishing`
    INCONCLUSIVE). `--only parkour.,unarmored.` 16 / 16 on fabric 0.19.5, quilt 0.30.2, neoforge 26.3.0.99 (run 2;
    fabric's first try was exit 2, a DNS failure on maven.fabricmc.net, re-run). `--only archery.,crossbows.,tridents.,hunter.`
    19 / 19 (run 3, after defect 2's fix).
  - **gate 15 `--control` Forge 66.1.9, whole registry: 232 / 232 FAILED, exit 0** (run 3): the first whole-registry
    control to hold.
  - Not re-run after defect 2's fix: the whole-registry run (defect 2's change touches only the no-record path, and the
    seam grid re-proved the pass path on Forge).

### M3 — plan (session 130, 2026-11-19)

**Owner, session 130:** *"continue with the project, ask any questions early, you make the major technical
decisions"*. Taken as the yes on M2. No owner-only question in M3: every row is technical, and the push hold stands.
**Restore point** `027a50bdb`. Three commits, one per part, each with its own proof; one stop at the end.

**M3a — `scripts/jar-linkage-check.py`, the per-jar linkage check (replaces gates 4 / 12).**
- **Question it answers:** does every `net/minecraft/**` and `com/mojang/**` reference in a built release jar resolve on
  every Minecraft version that jar's node declares? It covers the 26.1.2 node's jar running on 26.1 / 26.1.1, the one
  risk M2 named as uncovered: a call into code no scenario reaches would fail only at run time there.
- **How:** a class-file constant-pool parser (stdlib Python, no `javap` per class). The universe per version is the
  official client jar Loom caches (`~/.gradle/caches/fabric-loom/<v>/minecraft-client.jar`: client + common classes,
  unobfuscated on 26.x) plus every library its version JSON (`mojang_minecraft_info.json`) names, from the Gradle
  module cache. A missing jar or library is exit 2 (environment), never a skip.
- **What is checked:** every `CONSTANT_Class`; every field / method / interface-method ref (name + descriptor),
  resolved the JVM's way through superclasses and superinterfaces; the class names inside every descriptor; each
  class's own super / interfaces and its declared members' descriptors. A ref owned by a jar class is checked only
  when its supertypes reach Minecraft (a mixin extending `Entity`). A member the walk does not find in Minecraft but
  whose supertypes reach the JDK (`Enum.ordinal()` called on a Minecraft enum) is looked up with one batched `javap`.
- **Loader jars:** the merged jar also holds `neoforge/` and `forge/` classes, which may call methods the loaders
  patch into Minecraft. Measured first; if any such refs exist they are checked against that loader's patched jar for
  the version, or listed by name as out of scope with the reason. Decided on the measurement, recorded in the RESULT.
- **Guards:** `--self-test` on synthesized class files (resolved / missing class / missing method / inherited through
  a superclass and through an interface / a jar-owned ref reaching Minecraft / the JDK fallback / a wrong descriptor),
  two-sided: a real run refuses until it passes. A real run refuses a jar with zero classes, a universe with zero
  `net/minecraft` classes, or fewer than 1000 refs checked. `--control`: the **26.3** jar against **26.1** must find
  unresolved refs (a cross-line jar cannot link), so a resolver that resolves everything fails its control.
- **Then:** `extract-mc-surface.py`, `probe-bands.py`, `scripts/mc-surface.txt` deleted (restore:
  `git checkout 027a50bdb -- <path>`). `MixinManifestDeclarationTest`'s floor moves off `mc-surface.txt` onto the
  processed manifest (source walk >= declared names; declared >= 30 against a double-empty parse), with a mutation
  run (the walk matching nothing must fail it). Stale mentions in live files (AGENTS.md tooling rows, test comments,
  `derive-official-names.py --surface`) updated. The archive under `plans/` is history and is not edited.
- **Ship gate:** a new row (gate 16) in *The ship gate* and AGENTS.md's tooling table; gates 4 / 12 rows say retired.

**M3b — gate 15 `respawn.*`, death and respawn on all four loaders.**
- A survival player with known XP is killed; the client presses Respawn (`LocalPlayer.respawn()`, the death screen's
  own `PERFORM_RESPAWN` packet). Asserted: a new `ServerPlayer`, alive at full health (the world's effect); mcMMO's
  handle rebound to it (`PlatformPlayer.unwrap() == ` the server's player); the same profile with every skill's
  level and XP unchanged; `respawnATS` stamped at the respawn, not at login. Then the respawn grace, end to end: a
  forced Dodge inside `PLAYER_RESPAWN_COOLDOWN_SECONDS` halves the hit and pays nothing, and the same Dodge after the
  grace pays. The control cuts the respawn forward, so the rebind and stamp assertions fail there, as they must.
- Proof: the `respawn.` grid on fabric, quilt, neoforge, forge (26.3) + `--control` on each; `EXPECTED_COUNT` moves.

**M3c — written dispositions for the other stated gaps** (each kept, covered, or closed with its reason in the open
rows). Then the M3 proof: gate 1 (all nodes), gate 2, gate 3, gate 14, the new gate 16 on every node, and gate 15's
new scenarios ×4 + control.

**M3a — RESULT (session 130, 2026-11-19):**
- `scripts/jar-linkage-check.py` (gate 16): self-test 22 / 22 (two-sided: 9 cases must report UNRESOLVED). Real run,
  the release jars built 2026-11-19 05:01 (s129 run 3): **3 jars × 5 version cells PASS, 0 unresolved**: 26.3 5175
  refs, 26.2 5151, 26.1.2's jar 5141 on each of 26.1 / 26.1.1 / 26.1.2. About 6 s, offline.
- **`--control` (26.3 jar on 26.1): PASS, 7 member + 5 class refs unresolved**, every one a real 26.3-only API
  (`LivingEntity.knockback(DDD DamageSource F)`, `BlockTransformer`, `EntitySpawnRequest`, `EntityTypes`,
  `ResourceManager.listResourceStacks`, `Gui.setScreen`, `BlockStateProvider.getOptionalState`).
- **Mutation:** the member resolver forced to accept everything: self-test 16 / 22, the real run refused (exit 1).
- **Loader jars, measured:** 8 refs per jar are `LOADER-PATCHED`, all the entity-data seam: NeoForge `Entity.getData`
  / `setData` / `hasData` / `removeData`, Forge `Entity.getPersistentData`, and Fabric API's injected
  `Entity.getAttached` / `setAttached` / `removeAttached` (AttachmentTarget). None is in common. Ruled out of scope
  and named in the output: gate 3's persistence step drives exactly these on every loader × declared version.
- Deleted `extract-mc-surface.py`, `probe-bands.py`, `mc-surface.txt` (restore `git checkout 027a50bdb -- <path>`);
  nothing live read them. `derive-official-names.py --surface` names the restore command.
- `MixinManifestDeclarationTest`: floor now source walk >= declared (51 on 26.3) and declared >= 30. 3 / 3 on 26.3,
  26.2, 26.1.2. **Mutations 2 / 2 killed**: the walk matching nothing ("found only 0 @Mixin files against 51"), and
  the walk plus an empty manifest parse ("declares only 0 mixins (floor 30)"). ⚠️ The first walk mutation was
  **vacuous** (`sed -i` never matched and rewrote the CRLFs; gotchas.md 2026-11-19).

**M3b + M3c — RESULT (session 130, 2026-11-19):**
- **Gate 15 `respawn.session`** (`RespawnScenarios`, registered last; `EXPECTED_COUNT` 232 -> 233), `--only respawn.` on
  26.3: **PASS on fabric 0.19.5, quilt 0.30.2, neoforge 26.3.0.99, forge 66.1.9**; `--control` on each: **FAILED, exit
  0**, every time at the rebind check (*"mcMMO's handle is not the new player (it is the old one, removed=true)"*).
  ⚠️ Vanilla gives the respawned player the old entity id, so the handle is compared by identity, never by id.
- **Mutations of mcMMO's own code (fabric), both killed:** `onRespawn` without `actualizeRespawnATS` fails at *"respawn
  stamp is 1795089585, before the respawn at 1795089588"*; `isRespawnGracePeriodOver` forced true fails at
  *"grace.in: Parkour gained 2400.0, expected 0.0"*. Both files restored, clean vs HEAD.
- **`brew-smoke.sh`** reads boot-check's launcher stamp (the gap's fix; see the open rows), self-test 34 / 34; the stamp
  check removed fails 4 of its 5 new cases.
- **The other stated gaps:** dispositions written in the open rows (one covered by composition, two accepted).
- **Final proof (the committed tree, chain-m3):** gate 1 common **2427 / 2423 / 2423** (26.3 / 26.2 / 26.1.2), loaders
  26.3 fabric **54**, neoforge **18**, forge **29**, 0 failures, 0 stale XML; jars rebuilt; gate 16 **3 jars × 5 cells
  PASS** + control PASS (7 member + 5 class); gate 5 self-test 34 / 34; gate 15 `respawn.` fabric on the final jars PASS.
- **Not re-run, with the reason:** gates 2, 3 and 14. M3 changed no `common/src/main`, mixin or loader source (the
  chain asserts `common/src/main/java` equals HEAD); gate 14's driver reads the scenario registry only in
  `--scenarios` mode. The whole-registry gate 15 run is 85.J's release proof.

**NOT doing in M3:** re-plumbing gates 4 / 12; checking Fabric API / NeoForge / Forge API refs (each loader's own
pin is proven by gates 3 / 14 / 15 on that build); a dodge or respawn rule change; pushing.

---

## §95 — the eleventh archive, and the wiki written for 2.0 (session 141) — ⬜ IN PROGRESS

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

**M2 — `wiki/` and `README.md` for 2.0** (the 85.M row, moved up: the jar names are fixed by `releaseJars` since 85.I).
Installation's requirements, jar table and steps per loader (one jar per Minecraft line, every loader inside); README's
install table; Building-from-Source for Stonecutter (qualified tasks, `build/release/`, the band table); Home.md's
Fabric-only rows (left by C.7); Hunter.md's *"since Fabric writes"* line; README's `PLAYTEST_G.md` pointers (gate 15
replaced that plan). The 1.5.2 / 1.4.0 jars stay documented as what they are. Caveat pass on the symptoms (*Fabric
only*, *requires Fabric API*, `build/libs`, `+mc26`). Proof: the docs guards (`BandDocsMatchRealityTest` and the other
wiki / README readers) in common 26.3's suite, exit 0, totals read from the XML.

**NOT doing:** renumbering; editing archived text; any code; pushing anything (the live wiki waits for 2.0.0);
`mod_version` (85.J's).

---

## Open rows — everything not done, in one place

*Collected by §86 from the closed sections they were raised in. Each was checked against the code before it was
carried (the Fabric installer literal, both 85.B script bugs and the audit's MISSING row are already fixed, and
stayed in the archive).*

**The §85 work still ahead:** 85.I is done (M29 C, session 66); **§87** (owner ruling, session 66) done in session 102. **Ruling 39
(session 103): every row here is done before 2.0.0 ships**, in the order of *What's left before 2.0* (top of this file): §90, §88, these rows, then
85.J release plumbing (2.0.0), 85.K `master` strip, 85.L the old per-line releases, 85.M docs.

- [x] ✅ **Closed by §92 M1 (session 125):** default budget now 600 s + 30 s × registered count, a kill is exit 2.
      🔴 **Gate 15's default client timeout cannot fit the whole registry any more** (found 88.C C.1, session 115).
      `client-world-check.sh` gives a `--scenarios` run 2400 s unless `CLIENT_CHECK_TIMEOUT` is set, sized when the
      suite had 29 scenarios (§87.C3). With 218, fabric-26.3 had passed 132 / 218 (0 failed, steady progress) when
      it was killed at 2400 s: about 66 minutes for the whole registry on this machine. 85.J's release proof runs the
      whole registry on every cell, so it must set `CLIENT_CHECK_TIMEOUT` (C.1 used 5400) or the default must scale
      with the count. A timeout is exit 1 here, which is misleading: nothing failed, nothing was proven. Measured
      (88.C C.6b, session 122): 228 scenarios took 62 min on fabric-26.3 under `CLIENT_CHECK_TIMEOUT=5400`.
- [x] ✅ **Closed by §92 M1 (session 125):** not order-dependence; two harness timing races (a heal before the poll,
      a late teleport packet resetting the aim). Whole registry 229 / 229 three times.
      🔴 **Gate 15's whole registry is not order-independent** (found 88.C C.1, session 115). In one 218-scenario
      run on fabric-26.3, `combat.xp.every_entity` (allay: 16 XP for 20 → 13 health, formula says 13 – 14),
      `husbandry.brood` and `husbandry.brood.rate` ("the egg hatched 0 chicks, 4 due") FAILED and
      `fishing.ice_fishing` was INCONCLUSIVE; the same jar with `--only` those four passed 8 / 8 over two runs. Suspects:
      chickens / allays left by earlier scenarios (entity cramming, a heal tick), world time / weather. 85.J's release
      proof is the whole registry on every cell, so this blocks it: find what the earlier scenarios leave behind, and
      first confirm on the pre-C.1 jar that it is not C.1 (results: scratchpad s115 `g15/`). **Second data point
      (88.C C.6b, session 122, 228 scenarios, 62 min under `CLIENT_CHECK_TIMEOUT=5400`):** 225 PASS, the same three
      FAIL (`combat.xp.every_entity` now on skeleton_horse: 80 XP for 15 → 8, formula 69 – 70; both brood scenarios
      "hatched 0 chicks"), `fishing.ice_fishing` PASS. So the victim in `every_entity` moves; the brood pair is stable.
- [x] ✅ **Closed by §94 M1 (session 128):** durability is an `int` end to end, and C.4's 32767 refusal is gone with it.
      **A YAML Repair / Salvage row for an item above 32767 durability wraps negative** (found planning 88.C C.4,
      session 118). `Repairable` / `Salvageable` hold durability as a `short`, and `RepairConfig` / `SalvageConfig`
      cast `max_damage` straight in, so a player's row for a modded item with `max_damage` 40000 repairs by a negative
      amount. C.4 refuses such items for mod files and automatic entries (counted in the `mcMMO/ModGear` line); the
      YAML path is pre-existing and unchanged. Fix: refuse (WARN) in both loaders, or widen the type.
- [x] ✅ **Closed by §94 M1 (session 128):** the book pool and its filters use `RegistryKeys.key`; the ratchet row is gone.
      **Enchantment ids are still keyed by path** (found planning 88.C C.1, session 115). `FishingListener`'s
      enchanted-treasure whitelist maps each enchantment by `identifier().getPath()`, so another mod's
      `othermod:mending` matches the `Mending` row the way `othermod:diamond_ore` matched `Diamond_Ore` before C.1.
      Another registry, outside C.1's items / blocks / entities; on `RegistryKeyRatchetTest`'s allowlist until fixed
      (then drop that allowlist row, which the test's exact count forces).
- [x] ✅ **Closed by §92 M2 (session 126):** documented on the wiki (now naming 64.1.6, which still dupes, measured in
      game); the upstream report is not filed (owner: *"skip reporting it to them"*).
      🔴 **Forge 26.1.x duplicates shears on every mooshroom shear** (found by gate 15, 87.C5b, session 74; NOT an
      mcMMO defect, mcMMO pays correctly). Forge 62.0.9, 63.0.2 and 64.1.5 patch `MushroomCow.shearInternal`; its drop
      collector `lambda$shearInternal$2(list, tool, level, drop)` runs `list.add(tool)` (bytecode `aload_1`), so the five
      red mushrooms arrive as five copies of the player's shears. Forge 65.1.5 / 66.1.0 have no such patch. Players on
      our `26.1.2` jar + Forge can dupe shears with or without mcMMO. **Ruled (session 75): document on the wiki +
      a drafted upstream report the owner files** (87.C6a). Gate 15 accepts that delivery by name and notes it in the
      PASS line. **Delivered (87.C6a):** the wiki entry, and the report drafted and handed to the owner; open until
      the owner files it. Re-check at 85.J whether a later 26.1.2 build (64.1.6 is `-latest` today) still carries the patch.
- [x] ✅ **Closed by §92 M2 (session 126):** done by me as gate 15 `taming.pet.*` + gate 14 screenshots; found and fixed
      the reach fix that never worked and Forge's misaligned number boxes. The suspect named below was not it.
      🔴 **THE LIVE PLAY-TEST — owner only. Oldest debt in the queue.** **Taming:** shoot a zombie at ~25 blocks
      with a wolf at your heels in **passive** mode and watch it close; then sneak-right-click it with a bone.
      **Skills tab:** neither the tab, nor a locked row, nor the greyed state has ever been seen rendered. Next suspect
      if a boosted wolf still will not close: `FollowOwnerGoal` outranking `MeleeAttackGoal`. **Budget: 3 attempts.**
- [ ] 🔴 **Gate 15 `fishing.ice_fishing` goes INCONCLUSIVE intermittently: *"no cast settled in 3 rounds"*** on the
      *"Fishing 50, ice over stone"* cast. Seen three times, each time passing on a re-run: 88.C C.4 (forge 66.1.0
      grid), §94 M2 (forge 66.1.9 whole registry, run 1), §93 L1 (fabric 0.19.5 whole registry, run 1). It blocks
      85.J, whose release proof is the whole registry on every cell with no INCONCLUSIVE. **Data so far:** a PASS line
      keeps the scenario's `ctx.note`s, the INCONCLUSIVE line did not, so no failing occurrence has them. L1's run 2
      PASSED with one retried cast: *"the hook never settled ((2388.5, -60.0, 6.5)); cast again"*, a hook at rest at
      y −60.0 that is neither `isInWater()` nor `onGround()`. So the likely cause is a hook stuck on the ice (or the
      ice / water boundary) three casts in a row. **First step:** make an INCONCLUSIVE keep its notes, then read where
      the hooks stopped; do not raise `CASTS` blind.
- [ ] **Pre-release pins, each dated at its pin (AGENTS.md *Build matrix*).** Re-check each at every band change:
  - NeoForge `26.1.0.19-beta` / `26.1.1.15-beta`, the 26.1.2 node's floors for 26.1 / 26.1.1 (2026-10-28): NeoForge
    has no release on those lines. Move each to a release if one ships (`maven.neoforged.net` metadata).
  - Forge `62.0.9` / `63.0.2`, the 26.1.2 node's floors: `-latest`, not `-recommended`. Move if Forge promotes a build.
  - ✅ **Moved by §94 M2 (session 129):** Forge 26.3 pin and floor `66.1.0` -> **`66.1.9`** (`-recommended` and `-latest`,
    2026-11-19), with that node's gates 1, 2, 3, 14 and 15 (whole registry) on Forge. Was: pinned `66.1.0`, and Forge now promotes **`66.1.8` as `-recommended`** (promotions, 2026-11-18, §92 M2).
    The rule takes `-recommended`: move the pin (and `forge_range.26.3`'s floor) with that node's full proof.
  - `quilt_dev_loader_version=0.31.0-beta.4`, the Quilt **dev** run only (2026-10-29, 85.F ruling 7): Quilt
    0.30.1 / 0.30.2's dev mode never runs mcMMO's entrypoint. Move to a release that does, then drop its
    `ReleaseOnlyPinsTest.ALLOWED` entry.
- [ ] **85.M — the release jar names reach the docs** (M29 C, session 66): README.md:31-33 and wiki/Installation.md:20-22
      name `mcmmo-<version>+mc26.x.jar` (the v1.5.2 Fabric jars); after 85.J they become
      `mcmmo-<version>+<range>-Fabric-Quilt-Forge-NeoForge.jar`, one per Minecraft line, with per-loader install text.
      wiki/Building-from-Source.md:10-22 (bare `./gradlew runServer` starts EVERY node; output is per branch/node and
      `build/release/`, not `build/libs/`), :113 and :115 (per-band tags) are stale for `mc/26.x` too.
- [x] ✅ **Closed by §94 M2 (session 129):** 62 names in 41 files -> `mc`; Building-from-Source line 62 made band-neutral.
      Line 34 (the layout table) is 85.M's, with the rest of that page.
      **Comment pass (85.E M9 ruling 2):** Java comments still naming `com.gmail.nossr50.fabric` / `fabric/mixin` /
      `fabric/listeners` for classes now under `mc` (`grep -rn 'nossr50\.fabric' common/src`), and
      `wiki/Building-from-Source.md:34`, which waits for 85.M (one wiki serves the frozen bands too). Same page, line
      62: `src/main/resources/mcmmo.mixins.json` is under `common/` on `mc/26.x` (found by M29 A's caveat grep).
- [ ] 🔴 **The `Latest` release badge race** (§80, §81): won by the wrong band twice. 85.J replaces the per-line
      `release.yml` with one band release, which takes away the race's subject. Verify that at 85.J rather than
      fixing the old workflow.
- [x] ✅ **Done by §94 M3a (session 130, `2636a62be`): gate 16 `jar-linkage-check.py`; the scripts deleted.** **Ruled by §94 M2 (session 129): retired, replaced by a per-jar linkage check in §94 M3** (which also deletes the
      scripts and moves `MixinManifestDeclarationTest`'s floor off `mc-surface.txt`). Reasoning: §94 *Decisions, M2*.
      ⏸ **Gates 4 and 12 suspended on `mc/26.x`** (`extract-mc-surface.py`, `probe-bands.py`): one project, one
      manifest. 85.J decides whether they are re-plumbed per node. If they are, fix two carried defects with them:
      `probe-bands.py` exits **1** on an uncaught exception (should be 2, environment), and `extract-mc-surface.py`'s
      *"expected 42 mixin files, found 41"* warning, never investigated.
- [x] ✅ **Stated coverage gaps: each given a disposition by §94 M3c (session 130)** (each was recorded in the RESULT
      that found it; none was a known defect):
  - ✅ **Closed (M3b):** *no gate drives a death, so respawn is unproven on NeoForge and Forge.* Gate 15
    `respawn.session` kills the player, presses the death screen's own Respawn button and asserts the new entity, the
    same profile, the rebound handle, the respawn stamp and the Dodge grace end to end, on fabric, quilt, neoforge and
    forge, with its control failing on each. Join and disconnect are gate 14's (a new world joined and left on every
    loader), and gates 14 / 15 are the client. The server forward probe's own scope stays as `ProbeRun` states it.
  - **Covered by composition, kept stated:** *the persistence markers are stamped through the `EntityData` seam, not
    mcMMO's real breeding / spawner paths.* The real routes (`combat.xp.origin.routes`: spawner, `/summon`, spawn egg,
    dispenser; the `husbandry.*breed*` scenarios) write through that same seam (`MobOrigins` ->
    `Loader.entityData()`), and mcMMO's payout reads it back in gate 15; gate 3's two boots prove the seam survives a
    save on every loader × declared version. Not proven in one run: a real-route marker across a save. Reopen if a
    route ever writes around the seam.
  - **Accepted, kept stated:** *settings screens: window resize, and the pause-menu route to Forge's Mods list.* A resize
    rebuilds the screen through its own `init`, the code gate 14 opens, drives and pictures; the pause-menu route is
    Forge's navigation to the same factory gate 14 calls. Reopen on a layout report.
  - **Accepted, kept stated:** *`dev-server-smoke.sh`'s leaked-JVM stop branch ran on synthetic process lists only.*
    Driving it for real means leaking a server JVM on a machine other agents share; the selection logic runs on
    synthetic lists, and the self-test asserts the stop is by PID only, never by image name.
  - ✅ **Fixed (M3c):** *`brew-smoke.sh` launches whatever launcher `boot-check.sh` last staged for that Minecraft.* It now
    reads boot-check's `fabric-server-launch.for` stamp, fetches on a miss through a temp file and writes the stamp, and
    a failed fetch is exit 2 (was 1, a brewing failure). Self-test +5 cases (34 / 34); dropping the stamp check fails 4.
- [x] ✅ **Closed by §94 M2 (session 129), not applicable:** no tooling reads `%(trailers)` or `Backport-of`, and fixing
      it means rewriting frozen shared history. 25 such commits on `--all` today (16 was a lower bound).
      ⚠️ **Sixteen frozen-band commits of 2026-08-31 carry a `Backport-of:` trailer git's parser cannot see** (no
      blank line before it). Matters only to new tooling built on `%(trailers)`, and only for a named back-port.
      Remedy for new work: `printf '%s\n\nBackport-of: %s\n' "$(git log -1 --format=%B)" "$SRC"`.
- [x] **§88 — owner feature requests (session 77)**: 88.A – 88.E all done (88.C's last stop, C.7, session 123).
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
