# Multi-Version Support — Development TODO

**Scope (§85, owner 2026-10-27):** **one development branch, `mc/26.x`**, a Stonecutter build with nodes `26.1.2`
(ships `26.1` – `26.1.2`), `26.2` and `26.3`, on **Fabric, Quilt, NeoForge and Forge**. Every other branch is
**frozen**: kept, its release still downloadable, no fixes or back-ports unless the owner names one (R-ad, R-al).
`1.21.x` stays Fabric only. The `1.20` line is out of scope on **scope grounds, never measured** (R-x).

**Strategy:** the CTCL layout (R-ae). `master` ends as docs and band-neutral tooling with no mod code (85.K). A new
Minecraft version joins `mc/26.x` as a Stonecutter node once its full suite passes and it boots. A new band branch
only for a major code change. Jars: **one per Minecraft line, each carrying every loader** (R-af revised, 85.I).
AGENTS.md *Multi-version discipline* is the binding text; this file tracks the work.

> **Archives — NINE files.** They hold the evidence this file summarises. **Do not re-derive a number that lives in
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

---

## 🔴 WHERE THIS STANDS RIGHT NOW — read before touching anything

🔑 **This block carries COMMANDS, not values.** Its earlier editions went stale five times, each time because the
commit that changed a status never updated the sentence stating it (§82). The newest dated status is the top
*RESULT* line of the newest §85 milestone, and `.agent/memory/state.md` in this working copy.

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

## §8.3, §9, §22 – §84, and §85's finished milestones — closed, and where the reasoning lives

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

🔑 **How to resolve a `§n` reference with no heading in this file:** 85.I's M28 / M29, §86, and §87's 87.A – 87.D3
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

---

## §85 — `26.x` on Fabric, Quilt, NeoForge and Forge, in the CTCL layout; `1.21.x` frozen — ⬜ IN PROGRESS (85.A – 85.I + R-am done; §87 next, then 85.J)

**Owner 2026-10-27, two messages:**
1. *"we want to add support for the 26.x versions for quilt, forge and neoforge. 1.21.x versions stay
   frozen."*
2. *"1.21.11 stays as fabric only. we are freezing 1.21.11. as for the repo layout, the CTCL repo is a
   perfect example of how i want things setup, where main only has readme info etc and no real code,
   and branches for each major version. ideally we produce as few jars as possible. but only within
   reason."*

Tier 2: many sessions. It changes the build, the release pipeline, the branch topology and most of
`scripts/`. *(Its plan said "Nothing below is built" when written; 85.A – 85.H and R-am are now done.)*

### Rulings (owner, 2026-10-27)

- **R-ad — `1.21.x` is frozen, `mc/1.21.11` included, and it stays Fabric only.** Frozen means
  **kept**: the branch and its published `v1.5.2` release stay downloadable. It gets no fixes,
  features, back-ports or loaders unless the owner asks for that specific one. The six archived
  `1.21.x` bands are unchanged.
- **R-ae — the repo takes the CTCL layout** (`../CTCL`, its `BANDS.md`, read 2026-10-27):
  - **`master` holds the README, docs and agent tooling, and no mod code.** CTCL names it `main`. Ours
    stays `master`: renaming the default branch was not asked for.
  - **One branch per major version.** `1.21.x` is `mc/1.21.11` (frozen, Fabric), and the six archived
    bands stay as they are. **`26.x` becomes ONE new band branch covering `26.1` – `26.3` on all four
    loaders.** Its working name is **`mc/26.x`**, which keeps the `mc/` prefix that `release.yml`,
    `expected-bands.txt` and every guard match on. ⚠️ The name is my choice; confirm it at 85.D.
  - **CTCL's band rule:** a new band only for a **major code change**. A new Minecraft version joins
    the newest band if the band's full suite passes on it.
  - 🔴 **This supersedes R-a** (branch per *band of identical surface*), **R-f** (`master` = newest
    band) and the rule *"fixes land on `master` FIRST"*. With one live band and a codeless `master`,
    fixes land on the 26.x band. AGENTS.md's *Multi-version discipline* section is rewritten in 85.K,
    and until then it still binds as written.
- **R-af — as few jars as possible, within reason.** **Target: ONE jar for the whole `26.x` band and
  all four loaders.** CTCL ships exactly that (`ctcl-1.2.0+26.1-26.3-Fabric-Quilt-Forge-NeoForge.jar`).
  "Within reason" is decided by 85.C's numbers against the stop rule below, not by preference.
- **R-ag — Quilt rides inside the Fabric jar.** Quilted Fabric API stops at `1.20.1`. CTCL names Quilt
  in the jar only while every Fabric version also has a Quilt loader pin, and we copy that rule.
- **R-ai — the client check on NeoForge/Forge: answered by CTCL.** Neither loader has a client
  game-test API. CTCL's `common/src/gametestClient/.../ClientSmoke.java`, driven by a per-loader
  `*ClientSmoke`, creates a **new** superflat world through the real client, writes `PASS`/`FAIL` to a
  result file, and runs under Xvfb in CI. That meets AGENTS.md's launch-the-game rule. **Port it; no
  recurring manual launches.**
- **R-ah — the config screen off Fabric (owner, 2026-10-27, session 25):** *"use the cloth where
  possible, if no cloth is possible look for an alternative to utilize for the other loaders."* So
  Cloth Config wherever it exists for that loader × version (measured, not recalled). Where it does
  not exist, **find another config-screen library for that loader**, and do not fall back to "no
  screen". "No screen" is acceptable only once a search for an alternative has come up empty, and
  that search is recorded here.
- **The band name (owner, session 25): `mc/26.x`.** Confirmed, so 85.D does not need to ask.
- **85.L (owner, session 25): delete the superseded per-line releases once the band release is
  verified.** Back the jars up first, as §84.5 did. It is still an outward-facing action, so each
  deletion is quoted with its target list before it runs.
- 🔴 **R-af REVISED (owner, session 25, after 85.C's numbers): SHAPE 2, one jar per Minecraft line.**
  85.C's stop rule picked shape 1 (4 seams against ~10), and the owner chose shape 2 anyway. So
  `mc/26.x` builds **three jars, 26.1.x / 26.2 / 26.3, each for all loaders**. Each jar is compiled
  against its own Minecraft, so there's no runtime adapter pick and no cross-version linkage risk.
  The cost is that players pick the jar matching their version.
- **R-aj (owner, session 25): built with STONECUTTER**, the setup Commitment, enchanting-2 and
  the-continent already use. Commitment pairs it with per-loader nodes, so it's the working model.
  This lifts the *"No Stonecutter migration"* line below.
- **R-ak (owner, session 25): Husbandry's full-inventory drop uses `Entity#spawnAtLocation`** (on all
  five 26.x versions) instead of `Player#drop`, which changed in 26.3. The item lands at the player's
  feet instead of being thrown: a deliberate, small behaviour change on every version, and one seam
  fewer. It lands on `mc/26.x` in 85.D with a test, and the caveat pass greps the wiki for the old
  behaviour.
- **Session 25 scope (owner): commit locally, NO push.** The owner's `.gitignore` line
  (`scratchpad/`) stays uncommitted.
- 🔴 **R-al (owner, 2026-10-27, session 26): the propagation guards retire NOW, on `master`, before
  the cut.** Owner: *"i think we can cleanup lot of the propagation guards, since moving forward we
  are only supporting the current minecraft version. i.e 26.x versions currently."* Confirmed by name:
  gate 7 (`drift-audit.py`, `drift-waivers.txt`, the weekly `drift-audit.yml`, the `Backport-of:` /
  `Backport-not-needed:` trailer rules), gate 9 (`manifest-identity-audit.py`), gate 10
  (`branch-file-identity-audit.py` + the byte-identical rule P19-1 / R-y), gate 11
  (`gradle-key-identity-audit.py`), gate 13 (`build-gradle-identity-audit.py`), and
  `expected-bands.txt` / `expected_bands.py`. This pulls the guard half of 85.K forward.
  **Consequence, owner-confirmed:** from this point `master`, `mc/26.2` and `mc/26.1.2` are
  **frozen**: no code and no back-ports. Their `v1.5.2` releases stay up until 85.L. A fix needed
  before `mc/26.x` ships lands on `mc/26.x` and ships with it.
- 🔴 **R-am (owner, 2026-10-27, session 26): the config screen moves to the Forge config stack**,
  which REVISES R-ah (Cloth where possible). Owner: *"for the config menu we will bee moving to
  using forge config menu stuff"*. Read here as one Forge-style config library on all four
  loaders, which is the template's new *Configs* rule (AGENTS.md). ⚠️ **Not verified yet, and the
  rule requires it:** the library is chosen by its **release matrix** (26.1.x / 26.2 / 26.3 ×
  Fabric / NeoForge / Forge, full releases, from metadata), recorded in `decisions.md`, and declared
  required. A gap means the split-by-loader fallback, and that is a Tier 2 decision. Confirm the
  exact library with the owner when the matrix is read. Plan slot: a new step between 85.E and
  85.G, because it touches every loader.
- ✅ **R-am matrix READ (session 27, Modrinth API, `version_type: release` only): Forge Config API
  Port is full on every node.** `26.1.5` (game versions 26.1 / 26.1.1 / 26.1.2) · `26.2.1` (26.2) ·
  `26.3.1` (26.3), each on **fabric, forge and neoforge**. Quilt rides the Fabric build.
  🔴 **R-am scope (owner, session 27): menu settings only.** The settings the in-game menu edits today
  move to a `ModConfigSpec` (TOML) on all loaders, with a one-time migration of their current values
  from `config.yml`. The 12 mcMMO YAML files stay YAML. ModMenu + Cloth leave the build. That's a
  config-format migration, so it's Tier 2: a written plan, its decision record and owner review come
  before any code (session 27, milestone 4).
- **Session 27 milestones (owner-confirmed), each followed by a review pause:** (1) 85.D steps 4 + 5,
  (2) 85.D proofs (dev-server smoke 26.1.2, gate 14 per node, gate 3 on all five versions),
  (3) exact-release `minecraft_range` + a rejecting test, (4) R-am plan, no code.
- **Template import (owner, session 26):** `../Minecraft-Template` `bdb141f` → AGENTS.md gains
  *Build matrix* (Stonecutter, four loaders on every node, never snapshots, full-release pins) and
  *Configs*. 5 skills refreshed in both trees (`mc-port`, `code-review`, `dev-server`,
  `git-github` with `main`→`master` re-applied, `research-docs`); backup of the previous copies in
  the session-26 scratchpad. **What the new rules flag in today's build (open, 85.D/85.E):**
  - 🔴 **Ranges that admit a snapshot:** `minecraft_range.26.3=~26.3` and `.26.2=~26.2` (both
    `<26.4`/`<26.3` upper bounds), `.26.1.2=>=26.1 <26.2`. Declare exact releases (e.g.
    `26.1 || 26.1.1 || 26.1.2`), plus a test that each node's metadata rejects the next version's
    snapshot id.
  - ⚠️ **Betas pinned:** ModMenu `21.0.0-beta.1` on 26.3 (dated 2026-09-21, the only 26.3 build
    then; re-check for a release); Quilt Loader `0.31.0-beta.4` (85.F, no release exists). Each
    needs a dated comment and a TODO item, and this is that item.
  - ⚠️ Fabric only on every node until 85.E – 85.H; ModMenu + Cloth leave the build under R-am.
- **Push hold, standing (owner, session 26):** *"holding pushing to git moving forward unless i say
  otherwise, unless you need to test something to confirm it works via a live test."*

### The plan

The new band branch is cut in 85.D. Until then everything is a measurement or happens on `master`.
**Nothing is released until 85.J.**

```
85.A freeze     mc/1.21.11 -> [archived] in scripts/expected-bands.txt (R-ad; reuse the mechanism,
                no third "frozen" state). AGENTS.md live-set wording + the skills table gains
                `dev-server` and `mc-port` (AGENTS.md is byte-identical on every branch, P19-1).
     Proof:     expected_bands.py --verify; drift-audit --self-test + a run; gates 9/10/11/13 from a
                local clone. Confirm the push matches no release.yml `paths:` entry.
85.B dev-server rung 3 from the imported `dev-server` skill: scripts/dev-server-smoke.sh to its
                contract (exit 2 on a busy port, one qualified task, marker-file log freshness,
                @expect, ERROR regex `/(ERROR|FATAL)\]`, exit 0/1/2, --self-test in both polarities).
                It takes a LOADER argument from day one. Decide its overlap with gameplay-smoke.sh
                first; one harness, not two.
     Proof:     --self-test exit 0; Fabric run exit 0; the same check against a reverted effect
                exits 1.
85.C measure    classify each of the 16 differing files: (a) a call common to 26.1-26.3, (b) an
                adapter seam, (c) neither. javap each version's jar; never recall. Also check
                whether a jar compiled against 26.1 loads at all on 26.3. The result table goes
                here, with the shape the stop rule picks.
     Gate:      OWNER SIGN-OFF on the jar shape, with the numbers, before 85.D.
85.D band       cut mc/26.x from master's tip (master = the 26.3 code). From here ALL code lands on
                mc/26.x. Convert it to STONECUTTER (R-aj) with three version nodes: 26.1.2 (ships
                26.1-26.1.2), 26.2, 26.3. Carry 85.C's table as `//?` blocks: 3 seams + 6 mixin
                pairs, the 3 (a) unifications done for real, and R-ak's drop. Fabric only. Model:
                ../Commitment (read its build, never recall it).
     Proof:     THREE Fabric jars; the suite green ON EACH NODE (each node compiles its own test
                tree, so 85.C's test-tree question goes away); gates 3 + 14 exit 0 on EACH of 26.1,
                26.1.1, 26.1.2, 26.2, 26.3, each with its own line's jar.
85.E split      mc/26.x -> `common` + `fabric` (+ the version-adapter sets), NO behaviour change.
                The 20 fabric/ files reach the loader through small seams in common: lifecycle,
                player events, entity events, attachments, networking, commands, config screen.
                New test: common imports no net.fabricmc / net.neoforged / net.minecraftforge /
                org.quiltmc. Declare its inputs or Gradle serves a cached pass; its self-test plants
                an import. Every script that assumes ONE project/jar is fixed and self-tested again
                (boot-check, client-world-check, gameplay-smoke, mixin-allow-audit, extract-mc-surface,
                build-gradle-identity-audit rules, the release jar glob).
     Proof:     suite total EQUAL to 85.D's; gates 3 + 14 on every version.
85.F Quilt      no code. Quilt loader + FAPI + the Fabric jar, on every version that has a Quilt
                pin: boot, /mcstats, 0 ERROR, then the client.
     Proof:     recorded per version. If the beta loader can't load it: record it and ask.
85.G NeoForge   `neoforge` project on ModDevGradle (pins from metadata, coordinates curl-checked,
                dated). RegisterEvent / DeferredHolder, AttachmentType, the event bus, the payload
                registrar, RegisterCommandsEvent. javap the PATCHED jar for every injection target.
                Port CTCL's ClientSmoke (R-ai). Grep the GameTest log for ERROR after a green run.
     Proof:     common suite unchanged; dev-server smoke exit 0; built jar on a real NeoForge server
                0 ERROR; ClientSmoke PASS, on every NeoForge version in the range.
85.H Forge      ForgeGradle 7 (run* tasks register late: tasks.matching); mods.toml; pack.mcmeta IN
                THE JAR; MixinConfigs manifest attribute + --mixin.config in dev; a timeout on the
                GameTest server task; no FakePlayer; entity-capability persistence for the two
                attachments, checked explicitly. ClientSmoke as in 85.G.
     Proof:     as 85.G, per Forge major (62 / 63 / 64 / 65 / 66). Narrow Forge's declared range to
                what booted.
85.I jars      per MC line, package every loader into ONE jar (CTCL's `releaseJars`): three jars
                in all (R-af revised). Each jar's name lists its version range and the loaders its
                metadata actually declares. Split per loader family (shape 3) only where a range
                differs.
     Proof:     each RELEASE jar itself: boot + client check on every loader x version it claims.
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
     Rollback:  the strip is one commit (git revert); the code also lives on mc/26.x.
85.L old bands  mc/26.2 and mc/26.1.2 -> [archived], KEPT. master's code history stays in git.
                Their per-line releases (mc26.1.2-v1.5.2, mc26.2-v1.5.2, mc26.3-v1.5.2) are
                superseded by the band release. Deleting them is outward-facing, so it's an OWNER
                CALL. Recommendation: delete after the band release is verified, jars backed up
                first (as §84.5 did).
85.M docs       master's README names each band: 26.x (loaders + versions), 1.21.11 frozen and
                Fabric only, the archived bands. Install page per loader. Caveat-expiry pass: grep
                the symptom ("Fabric only", "requires Fabric API", "master is the newest band").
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

### Risks found while planning

- 🔴 A wrong version-adapter pick is a **runtime** failure that every compile and unit test passes. The
  only guard is booting every version in the range, so 85.D and 85.I prove each one.
- 🔴 85.K's strip commit touches `src/**`, which **matches `release.yml`'s `paths:` filter**. If that
  workflow is still on `master` when it lands, it fires on a branch with no build.
- 🔴 Every tool that picks "the jar" will see more than one. `mixin-allow-audit.py` already picked the
  wrong one once (by alphabet).
- ⚠️ Gate 6 (carpet) has no NeoForge/Forge form. Without one, the earning paths on those loaders are
  proven only by GameTests and ClientSmoke.
- ⚠️ CI cost: CTCL measured about 146 runner-minutes per push for a 14-job matrix. Ours would be
  similar per push, against the 2,000-minute free tier.

---

## §87 — in-game feature tests on every loader × version — ✅ DONE (87.A – 87.F; gate 15 is a ship gate in AGENTS.md, gate 6 deleted; D-87F-1 fixed)

**Owner, 2026-11-04 (session 66), while M29 C's gates ran:** *"these tests run the game, however they don't really
test anything about the mod in game, we need to develop proper tests in game to check all features work as intended,
as there are far too many versions for me to manually test."*

**🔴 Ruling (owner, session 66, asked with a recommendation of "87.A – C first"): ALL of §87 comes before 85.J.** No
band release until every skill, super ability and sub-skill scenario passes on every cell. Order: M29 C → §87.A – F →
85.J.

**What the in-game gates prove today (measured from the probe sources, session 66), and what they don't:**
- Gate 3 `--probe` = **plumbing**: each loader event (block break, use item / block / entity, damage, death, respawn,
  join, disconnect, bow shot, shear, lava, data-pack reload, lifecycle) reaches mcMMO's hook through that loader, plus
  the two persistence markers across two boots. It never checks the *effect*: no XP, no level, no ability, no drop.
- Gate 14 = the client creates and joins two worlds, 336 advancements load, the player has a profile, one config key
  (`skills.mining_enabled`) flips `/mcstats mining`, the settings screen opens, the disconnect forward runs.
- Gate 6 (`gameplay-smoke.sh`) is the only **feature** test (mining, digging, combat, repair, cooking, one super
  ability, scored from `/mcstats` + the profile YAML), and it is **Fabric only** (fabric-carpet's `/player`) and has run
  on 26.3 only since 85.E. So on 20 of the 21 loader × version cells, **no skill feature is checked in a running game.**
- The scale a person can't cover by hand: **26** skills (`PrimarySkillType`, 2 of them child skills: Salvage,
  Smelting), **16** super abilities (`SuperAbilityType`), **111** sub-skills (`SubSkillType`), on 21 loader × version
  cells per release. *(Corrected by 87.A: this line first said 25 skills and "~440 lines of sub-skills", both counted
  wrong. Measured by parsing each enum's constants, comments stripped.)*

**Design (my call under the owner's delegation; recorded in decisions.md when §87.A starts):**
- **One loader-free scenario suite in `common`** (a new source set beside `clientSmoke`, shipped only in the probe
  jars, never in the release jar). Each loader's probe jar runs it, so every cell of the existing grid carries it
  with no new per-loader harness.
- **The player is the REAL joined player, on gate 14's integrated server** (a real client, a real connection, every
  loader). Scenarios call the same server methods a packet handler calls (`gameMode.destroyBlock`, `attack`,
  `useItemOn`, …). This is higher fidelity than a fake player and is the one route that works on all four loaders.
  Gate 3's dedicated server keeps a FakePlayer variant only for what needs no client (spawners, explosions, brewing).
- **Each scenario scores two things:** mcMMO's own state (the skill's XP / level / ability flag moved, read from the
  profile) **and** the world effect (the drop, block state, damage dealt), with gate 6's negative co-assertion (one
  skill that must NOT move). An action the scenario can't confirm happened is INCONCLUSIVE, never PASS.
- **Randomness is pinned, not hoped away:** mcMMO's chance rolls go through one seam the probe can force to 0% / 100%
  (measured first: where every roll draws from). A scenario runs at 100% (the effect must happen) AND at 0% (it must
  not), so a feature that always or never fires is caught.
- **Converse proof, both kinds:** a vanilla control (the suite with mcMMO's hooks absent must report every scenario
  FAIL / INCONCLUSIVE, never PASS), and one mutation per scenario family seen red.
- It becomes **ship gate 15**, run on every cell before a release push, beside gates 3 and 14.

**Milestones (a stop after each):**
- **87.A — measure + plan, no code.** The chance-roll seam; which server methods each earning path enters on each
  loader (a forward that only fires from a packet handler would be missed by a direct call); how a scenario reads the
  profile without disk races; the scenario table (skill → action → expected XP / effect / must-not-move), file by
  file, with the vanilla control's design.
- **87.B — the harness + ONE skill end to end** (Mining: break stone, XP moves, Super Breaker readies and fires) on all
  21 cells, the control red, one mutation red.
- **87.C — every skill's main XP path** (25 scenarios).
- **87.D — every super ability** (16): activation, effect, cooldown.
- **87.E — sub-skills**, ranked by how likely a loader / version difference breaks them (mixin-driven first: fishing
  wait time, furnace, shears, explosions, growth, hunger), then the rest.
- **87.F — ship gate 15 written into AGENTS.md and the ship gate list**; gate 6 retired or kept as the Fabric-carpet
  cross-check (decided at 87.F with numbers).

### 87.A – 87.D3 and 87.E1 – 87.E7a-2: done, archived

Each stop's measurements, owner rulings 1 – 29, file-by-file plan, predicted mutations and RESULT are verbatim in the
section-87-E7a-2 archive (moved by §89); one row per stop group is in the closed-sections table above. **A ruling
recorded there still binds.** Kept live here: 87.E0's inventory and stop list (the map for 87.E7a-3 – E9), 87.E7a-3,
and the scenario table. The scenario harness's design (87.A) is in the archive and in the code
(`common/src/clientSmoke/.../scenario/`).

### 87.E0 — sub-skills: measured + the inventory (session 82, 2026-11-11, by reading the port, `legacy/`, the wiki and the 112 scenarios)

87.D3 was accepted ("continue with 87.E as well", session 82).

| # | question | answer |
|---|---|---|
| E-M1 | how many | **111** `SubSkillType` constants (parsed, comments stripped), 26 skills. Plus **Mob Mastery** (Hunter), real code (`HunterManager`, `HunterListener`) with **no** enum constant, so a list built from the enum alone would skip it: it gets its own row below |
| E-M2 | already proven in game | **24** are exercised by an existing scenario's asserts (read, not grepped: each "covered by" below names what the scenario checks). Two partials are **not** counted as covered: Rupture (D2 checks the bleed is applied, not its damage) and Stab (`combat.xp.own_pet` checks the wild wolf loses more than the pet, not the number) |
| E-M3 | 🔴 **Daze cannot fire** | legacy `ArcheryManager#canDaze` requires `target instanceof Player`; the port deliberately dropped it (`ArcheryManager` javadoc: singleplayer has no other player), yet `/mcstats archery` shows a Daze chance (`ArcheryStatsRenderer`) and `wiki/Skills.md:177` says it "disorients foes and deals extra damage". **Owner ruling 16 (session 82, recommended): make it honest now** |
| E-M4 | Verdant Bounty | a rider on Green Terra: `HerbalismManager#rollBonusDropCount` returns 2 while Green Terra is on, gated on nothing else; the `VerdantBounty` rank (RetroMode 1000) only decides whether `/mcstats` shows the triple line. **Legacy identical** (`markForBonusDrops`: `awardTriple = getAbilityMode(GREEN_TERRA)`; `HerbalismCommand` reads the rank). Kept as legacy |
| E-M5 | Limit Break ×8 | implemented, ship off (`Skills.General.LimitBreak.AllowPVE: false`), invisible while off (wiki Differences, a recorded owner decision). Tested with the switch on (`ConfigOverrides`, as D1) |
| E-M6 | ⚠️ draws outside the roll seam | `RollDraw` is the one seam gate 15 pins, and three sites draw from `ThreadLocalRandom` instead: `TreeFellerProcessor` (a leaf's 24 % loot gate `nextInt(100) > 75`, Knock on Wood's orb count), `FishingListener` (treasure rarity, enchant picks, wear, Shake's pick). My call: each stop that tests one routes its gate through `RollDraw` (same distribution, now pinnable) in its commit 1, with a unit test of the distribution's edges; a count (orbs, wear) stays random and is asserted as a range |
| E-M7 | Leaf Blower's ranks | `skillranks.yml` lists 3 ranks (150 / 350 / 650) for a constant declaring 1 (`WOODCUTTING_LEAF_BLOWER(1)`), so ranks 2 – 3 are read by nothing. Noted, not changed: a config key that changes nothing, owner's call if wanted |
| E-M8 | Blast Mining's other trigger | D3 detonated with a pickaxe; the default `Detonator_Name` is `FLINT_AND_STEEL` (`canDetonate`'s other arm), and the flint & steel use-ON a TNT within reach is refused so it is not lit at your feet (`SuperAbilityListener#onUseBlock`). Neither is exercised: E1 |

**The inventory (every sub-skill, once).** ✅ = an existing scenario asserts its effect · 🆕 = a new scenario, in the named stop ·
🔇 = no behaviour by ruling.

| skill | sub-skill | | where |
|---|---|---|---|
| Mining | Double Drops | ✅ | `mining.double_drops.*`, `gathering.bonus.tool_gate` (ON + OFF rounds per block) |
| | Mother Lode | ✅ | `mining.mother_lode.rate` |
| | Super Breaker | ✅ | `mining.super_breaker`, `.drop_rate` |
| | Blast Mining | ✅ | `mining.blast_mining` (D3); the flint & steel arm + the at-your-feet refusal: `mining.blast_mining.flint_and_steel` (E1) |
| | Bigger Bombs | ✅ | `mining.bigger_bombs` (E1) |
| | Demolitions Expertise | ✅ | `mining.demolitions_expertise` (E1) |
| Woodcutting | Tree Feller | ✅ | `woodcutting.tree_feller*` |
| | Harvest Lumber, Clean Cuts | ✅ | `gathering.bonus.tool_gate` (Clean Cuts' triple from Harvest Lumber's rank) |
| | Leaf Blower | ✅ | `woodcutting.leaf_blower` (E1; rank 1 only, E-M7) |
| | Knock on Wood | ✅ | `woodcutting.knock_on_wood` (E1; the leaf gate through `RollDraw`, E-M6) |
| Excavation | Giga Drill Breaker | ✅ | `excavation.giga_drill*` |
| | Archaeology | ✅ | `gathering.bonus.tool_gate`, `excavation.giga_drill.treasures` |
| Herbalism | Green Terra, Verdant Bounty | ✅ | `herbalism.green_terra` (triple with rolls ON, E-M4) |
| | Double Drops | ✅ | `gathering.bonus.tool_gate` |
| | Green Thumb | 🆕 | E9 (its own roll + ladder; the Green Terra bypass is ✅ in `herbalism.green_terra`) |
| | Farmer's Diet | ✅ | `herbalism.farmers_diet` (E3b) |
| | Hylian Luck, Shroom Thumb | 🆕 | E9 |
| Repair | Repair Mastery | ✅ | `repair.xp.every_item` (restated repaired damage) |
| | Super Repair, Arcane Forging | ✅ | `repair.super_repair*`, `repair.arcane_forging*` (E2b) |
| Salvage | Scrap Collector | ✅ | `salvage.scrap_collector` |
| | Arcane Salvage | ✅ | `salvage.arcane_salvage*` (E2b) |
| Smelting | Fuel Efficiency | ✅ | `smelting.no_xp.every_input` |
| | Second Smelt, Understanding the Art | ✅ | `smelting.second_smelt.*`, `smelting.understanding_the_art` |
| Cooking | Power Cook, Master Chef, Kitchen Efficiency | ✅ | `cooking.power_cook`, `cooking.master_chef.*`, `cooking.kitchen_efficiency` (E2a; Master Chef gated at rank 1, ruling 17) |
| Alchemy | Concoctions | ✅ | `alchemy.tier.brew_gate` |
| | Catalysis | ✅ | `alchemy.catalysis` (E2b) |
| Fishing | Master Angler, Treasure Hunter, Magic Hunter, Shake, Ice Fishing | ✅ | `fishing.master_angler`, `fishing.treasure_hunter*`, `fishing.magic_hunter*`, `fishing.shake*`, `fishing.ice_fishing` (E3a; the six decision draws through `RollDraw`) |
| | Fisherman's Diet | ✅ | `fishing.fishermans_diet` (E3b) |
| Swimming | Second Wind | ✅ | `swimming.second_wind` |
| | Lake Raider | ✅ | `swimming.lake_raider*` (E3b) |
| | Lead Lungs, Fleet Footed | ✅ | `swimming.lead_lungs`, `swimming.fleet_footed` (E5a) |
| Parkour | Second Wind | ✅ | `parkour.second_wind` |
| | Athlete | ✅ | `parkour.athlete` (E3b; ruling 18) |
| | Fleet Footed, Snow Walker, Roll, Dodge | ✅ | `parkour.fleet_footed`, `parkour.snow_walker`, `parkour.roll`, `parkour.dodge` (E5b; ruling 23) |
| | Smash | 🆕 | E7b |
| Flying | Second Wind | ✅ | `flying.second_wind` |
| | Glide, Solar Wings, Fleet Footed | ✅ | `flying.glide.step` (E5a; ruling 22), `flying.solar_wings` (E5a) |
| Husbandry | Herdsman's Call | ✅ | `husbandry.herdsmans_call` |
| | Multi-Breed, Twins, Selective Breeding, Accelerated Growth | ✅ | `husbandry.multi_breed`, `husbandry.twins*`, `husbandry.accelerated_growth`, `husbandry.selective_breeding` (E4a) |
| | Brood, Bountiful Harvest, Hidden Bounty, Beekeeper | ✅ | `husbandry.brood*`, `husbandry.bountiful_harvest*`, `husbandry.hidden_bounty*`, `husbandry.beekeeper` (E4b; ruling 21) |
| Stealth | Smoke Bomb | ✅ | `stealth.smoke_bomb` |
| | Padfoot | ✅ | `stealth.padfoot` (E5b) |
| | Assassin | 🆕 | E7b |
| Unarmored | Iron Skin | ✅ | `unarmored.iron_skin` (E5b) |
| | Thorny Skin | 🆕 | E7b |
| Taming | Gore, Sharpened Claws, Fast Food Service, Pummel, Thick Fur, Shock Proof, Holy Hound, Environmentally Aware | ✅ | `taming.gore`, `taming.sharpened_claws`, `taming.fast_food_service`, `taming.pummel`, `taming.thick_fur`, `taming.shock_proof`, `taming.holy_hound`, `taming.environmentally_aware` (E6a; rulings 24, 25) |
| | Call of the Wild, Beast Lore | ✅ | `taming.call_of_the_wild`, `.cap`, `.cat_horse`, `taming.beast_lore` (E6b; ruling 26, E6b-M3) |
| Swords | Serrated Strikes | ✅ | `swords.serrated_strikes*` |
| | Stab, Rupture, Counter Attack | ✅ | `swords.stab`, `swords.rupture` (ruling 27: it explodes), `swords.counter_attack` (E7a-1) |
| Axes | Skull Splitter | ✅ | `axes.skull_splitter*` |
| | Axe Mastery, Critical Strikes, Greater Impact, Armor Impact | ✅ | `axes.axe_mastery`, `axes.critical_strikes`, `axes.greater_impact`, `axes.armor_impact` (E7a-2; ruling 29) |
| Unarmed | Berserk | ✅ | `unarmed.berserk.*` |
| | Steel Arm Style, Block Cracker, Arrow Deflect | ✅ | `unarmed.steel_arm_style`, `unarmed.block_cracker`, `unarmed.arrow_deflect` (E7a-1) |
| Maces | Crush, Cripple | 🆕 | E7b |
| Spears | Spear Mastery, Momentum | 🆕 | E7b |
| Archery | Skill Shot, Arrow Retrieval | 🆕 | E8 |
| | Daze | 🔇 | ruling 16: hidden from `/mcstats`, wiki says PvP-only upstream; a unit test pins that it shows nothing (E1 commit 1) |
| Crossbows | Powered Shot, Trick Shot | 🆕 | E8 |
| Tridents | Impale | 🆕 | E8 |
| Hunter | Trophy Hunter, Quarry Sense, **Mob Mastery** (no enum constant, E-M1) | 🆕 | E8 |
| Limit Break | Swords, Axes, Unarmed, Maces, Spears, Archery, Crossbows, Tridents | 🆕 | E9 (`AllowPVE` on, E-M5) |

Totals after E7a-2: ✅ **85**, 🔇 **1**, 🆕 **25** = 111, + Mob Mastery 🆕 (E7a-1: 81 / 1 / 29, never moved onto this
line at E7a-2, corrected by §89; E6b: 75 / 1 / 35; E6a: 73 / 1 / 37; E5b: 65 / 1 / 45, never moved onto this line at E5b; E5a: 59 / 1 / 51; E4b: 54 / 1 / 56; E4a: 50 / 1 / 60; E3b: 46 / 1 / 64; E3a: 42 / 1 / 68; E2b: 37 / 1 / 73; E2a: 33 / 1 / 77; E1: 28 / 1 / 82; E0 counted 24 / 1 / 86).

**Stops (my call; mixin- or loader-sensitive first, as §87's plan says; each like a D stop: measure, plan, a stop):**

| stop | sub-skills | the seam it leans on |
|---|---|---|
| **E1** | Bigger Bombs, Demolitions Expertise, Blast Mining's flint & steel arm + the at-your-feet refusal, Leaf Blower, Knock on Wood; **Daze (ruling 16)** | `TntExplodeMixin`, `ExplosionDropsMixin`, the explosion damage forward, attack-block insta-break, Tree Feller's leaves |
| E2a | Second Smelt, Understanding the Art, Power Cook, Master Chef, Kitchen Efficiency | furnace / campfire mixins, `FurnaceOutputSlotMixin`, `FoodComponentMixin` |
| E2b | Super Repair, Arcane Forging, Arcane Salvage, Catalysis | the anvils, the brewing-stand mixins |
| E3 | Master Angler, Treasure Hunter, Magic Hunter, Shake, Ice Fishing, Fisherman's Diet, Farmer's Diet, Lake Raider, Athlete | `FishingWaitTimeMixin`, `FishingBobberUseMixin`, `FoodComponentMixin`, `HungerManagerExhaustionMixin` |
| E4 | Multi-Breed, Twins, Selective Breeding, Accelerated Growth, Brood, Bountiful Harvest, Hidden Bounty, Beekeeper | the breeding / growth / egg / hive / harvest mixins |
| E5 | Fleet Footed ×3, Snow Walker, Glide, Solar Wings, Lead Lungs, Padfoot, Roll, Dodge, Iron Skin (E5a air + water, E5b land) | `LivingEntityGlideMixin`, `PowderSnowBlockMixin`, attributes, the damage forward |
| E6 | Taming's ten | the pet damage path, Call of the Wild's sneak-strike |
| E7a | Stab, Rupture, Counter Attack, Axe Mastery, Critical Strikes, Greater Impact, Armor Impact, Steel Arm Style, Block Cracker, Arrow Deflect | melee damage, chance rolls ON + OFF |
| E7b | Crush, Cripple, Spear Mastery, Momentum, Smash, Assassin, Thorny Skin | the same |
| E8 | Skill Shot, Arrow Retrieval, Powered Shot, Trick Shot, Impale, Trophy Hunter, Quarry Sense, Mob Mastery | projectiles (C4's harness), `LivingEntityTrophyHunterMixin` |
| E9 | Green Thumb, Hylian Luck, Shroom Thumb, Limit Break ×8 | herbalism right-clicks, `AllowPVE` |

### §87's remainder — session 95 plan (owner, 2026-11-13: "work on the entire remaining items for 87, focus on getting the code portions done first so all the testing can be done at the end")

**Owner rulings asked first (decisions.md 2026-11-13 "§87 remainder"):** **31** Trick Shot is implemented (E8;
upstream's ricochet, never ported; /mcstats and the wiki promised it). **32** a catch inside 1 s of the last keeps the
port: only mcMMO's XP is refused, the vanilla catch and orb stay; documented. **33** bonus drops keep the port's
whole-loot-table re-roll; the false `BlockDrops` javadoc is fixed and Differences-from-mcMMO.md gets a row.

**Shape (my call under the delegation):** a **code phase** then a **test phase**. Each code stop = its fixes (red unit
test first), its docs + wiki guard, and its gate 15 scenarios with each mutation batch *predicted in writing*. A code
commit's proof is the cheap half of gate 1: `:common:26.3:build` (common's full suite on the active node), fabric 26.3
compile, the probe jar compiles and `ScenarioRegistryTest` passes. **Deferred to the test phase (T):** gate 1 ×12, every
new scenario's shakeout smoke, grid ×21 `--only` every family touched, control ×4, every predicted mutation batch, gates
3 + 14 ×4 on the final release bytes. ⚠️ Risk, stated: harness defects (every stop so far found 1 – 3 in its shakeout)
surface only at T, as fix-forward commits; a commit green on 26.3 could be red on another node (each code stop touches
common code with no Stonecutter condition, so it is unlikely; T's gate 1 ×12 catches it).

**Milestones, a stop after each:** **R1** E7a-3 code · **R2** E7b code · **R3** E8 code · **R4** E9 code (+ the 87.E open
rows) · **T** the whole test phase · **F** 87.F (gate 15 into AGENTS.md; gate 6 kept or retired, with numbers).

### 87.E7a-3 — the store's dead ids (ruling 30): measured + plan (session 95)

| # | measured (how) | verdict |
|---|---|---|
| E7a3-M1 | (`deadids.py` over `MaterialMapStore`'s `<set>.add("…")` and quoted literals, comments stripped, against `scripts/mc-ids.txt` ∪ of 26.1 – 26.3) 642 ids, **60** absent on every version the band ships: 38 in `intendedToolPickAxe` (2 also `ores`), `quartz_ore` (`ores`), 16 `wood_*` / `gold_*` aliases, 7 `raw_*` foods, `grass_path` | all fixed |
| E7a3-M2 | (read) `intendedToolPickAxe` feeds `BlockRules.affectedBySuperBreaker`: a pickaxe break of a listed block is **Mining's** branch (`BlockBreakXp.branch`: its bonus drops and XP, if configured) and a readied pickaxe strike on it **activates Super Breaker**. So `iron_block` etc. could not activate Super Breaker; after the fix they can (upstream's intent) | behaviour change, ruling 30 |
| E7a3-M3 | (read; `grep isFood(`) `foodItemWhiteList` / `isFood` have **no caller** in any source set (FoodComponentMixin replaced legacy's probe) | delete the list + accessor (dead code, not a fix) |
| E7a3-M4 | (read) the aliases' twins are present (`wooden_*`, `golden_*`, `dirt_path`); `ores` already has `nether_quartz_ore`, `lapis_ore` | drop the aliases |

**Mapping (my calls):** `block_of_<x>` → `<x>_block` (redstone, iron, diamond, emerald, gold, netherite, coal, quartz,
amethyst); `lapis_lazuli_block` / `_ore` → `lapis_block` / `lapis_ore`; `quartz_ore` → (twin present, dropped);
`chain` → `iron_chain`; `enchantment_table` → `enchanting_table`; `red_netherbrick_*` → `red_nether_brick_*`; the 1.17
snapshot copper names → today's (`lightly_weathered` → `exposed`, `semi_weathered` → `weathered`, and the old
`weathered` meant today's `oxidized`, so `oxidized_cut_copper_slab` / `_stairs` and their waxed twins join); category
names expand to their members **from the manifest**: `concrete` → the 16 `*_concrete`, `glazed_terracotta` → the 16
`*_glazed_terracotta`, `colored_terracotta` → the 16 dyed `*_terracotta`, `copper_blocks` → `copper_block`,
`{exposed,weathered,oxidized}_copper` and the 4 `waxed_` twins, `weighted_pressure_plates` → `light_` / `heavy_`.
**Dropped, no Java id exists:** `element_constructor`, `compound_creator`, `material_reducer`, `heat_block` (Education
Edition), `glowing_obsidian` (Pocket), `petrified_oak_stairs`, `smooth_stone_stairs`, `cut_sandstone_stairs`,
`cut_red_sandstone_stairs` (never existed).

**Commit 1 (ships):** the store fix. Tests: `MaterialMapStoreTest` (each corrected id is `isIntendedToolPickaxe`, the
`lapis_ore` / `iron_chain` / `dirt_path` reads) and the guard **`MaterialMapStoreVanillaIdsTest`** (common, `guards`):
every id in every `HashSet<String>` field of a live `MaterialMapStore` (reflection, so a new set is covered the day it is
added; a floor of ≥ 600 ids and ≥ 20 sets against a vacuous pass) is a block or item id in `scripts/mc-ids.txt` on at
least one version of the band (∪ every `supported_minecraft_versions.<node>` key). Red first on HEAD (60 ids named).
Docs: none name a dead id (grep at the commit). Wiki Differences-from-mcMMO.md: one row (Super Breaker now readies on
the storage blocks upstream meant).

**Gate 15 (written at R1, run at T):** `mining.super_breaker.storage_blocks`: a readied pickaxe strike on `iron_block`
activates Super Breaker; vanilla control: no activation. **Mutation (predicted):** **B1** commit 1's `iron_block`
reverted to `block_of_iron` → that scenario alone fails.

**RESULT, R1 code (session 95): 77e337b32 (ships) + 899a53305 (harness).** Guard red first on HEAD with exactly
the 60 ids plus one my literal scan missed: `mannequin` (an entity id) in the ability / tool blacklists, which are only
ever checked against block ids. Gone too. `:common:26.3:build` exit 0, 2,154 tests (2,151 + 3), 0 failures;
ScenarioRegistryTest at 189; `:fabric:26.3:compileJava` exit 0. ⬜ In-game proof (smoke, grid, control, B1): **T**.

**NOT doing in E7a-3:** deriving the pickaxe list from vanilla's `mineable/pickaxe` tag (a design change, §88.C's
ground); the copper chains / new 26.x blocks upstream never listed.

### 87.E7b — Crush, Cripple, Spear Mastery, Momentum, Smash, Assassin, Thorny Skin: measured + plan (session 95, R2)

87.E7a-3's R1 was accepted ("proceed", session 95). No owner question: the code matches its config and legacy (Crush,
Cripple, Spear Mastery, Momentum: legacy line for line, with the port's charge scaling already recorded in the managers'
javadoc; Smash, Assassin, Thorny Skin: port-original, D-S3). Every gap is in the docs.

| # | measured (read) | verdict |
|---|---|---|
| E7b-M1 | Crush `0.5 + rank` (`MacesManager`, no key), ranks at Maces 100 / 250 / 750 / 900 → +1.5 … +4.5, × charge in `MeleeDamageBonus`. Spear Mastery `Rank_Damage_Multiplier 0.4 × rank`, 8 ranks (50 … 1000) → +3.2, × charge | none |
| E7b-M2 | Cripple: rank 1 at Maces 50 (50 / 200 / 400 / 800), `Chance_To_Apply_On_Hit` 10 / 15 / 20 / 33 % × charge, static; only a hit the target survives (checked against the weapon-boosted damage), never on a target already slowed (checked before the rank and the draw); Slowness `Slowness_Level 2` (III) for `Duration_Ticks 30` | none |
| E7b-M3 | Momentum: rank 1 at Spears 1, 10 ranks (… 950); 5 … 50 % × charge, static; Speed amplifier 2 (III) for `20 × rank × 2` ticks (2 – 20 s), on the player, killing hit included; `addEffect` keeps a stronger Speed | none |
| E7b-M4 | Smash: unlock Parkour 1000, `ChanceMax 25` at `MaxBonusLevel 1000` (so 25 % at the unlock, Standard too), server `isSprinting()` and a direct melee hit with anything in hand; +`BonusDamage 2.0` flat (not × charge), extra `knockback(KnockbackStrength 0.8)` away from the player | docs: Movement-Skills.md said "up to +2" |
| E7b-M5 | Assassin: unlock Stealth 400, sneaking (`isShiftKeyDown`), no damage taken for `NoDamageWindowTicks 100`, × `1 + MaxDamageBonus 1.0 × level / 1000` (×1.4 at 400, ×2 at 1000) on the running total after Smash, before Mob Mastery | docs: Hunter.md's worked example used a ×3 backstab the shipped config cannot reach |
| E7b-M6 | Thorny Skin: unlock Unarmored 350, every armour slot empty, a **direct** living attacker; `MaxReflectDamage 1.0 × level / 1000` (0.35 at 350) through `safeDealDamage` (the player's attack: armour applies, no XP); no roll | none |
| E7b-M7 | Skills.md: Maces and Spears tables "Bonus damage." / "Chance to cripple your target." and a Ranks column; Smash / Assassin / Thorny Skin rows with no number | commit 1 |

**Commit 1 (ships; docs):** Skills.md's Maces and Spears tables get "Unlocks at" and every number (E7b-M1..M3); the Smash,
Assassin and Thorny Skin rows state theirs (M4..M6); Movement-Skills.md's Smash row drops "up to"; Hunter.md's example
uses ×2. Guard `MacesSpearsPassivesWikiTest` (common, 8 tests), every number from advanced.yml / skillranks.yml or the
code's own statics. Red first on HEAD's docs: 8 / 8, each on its own claim; the two secondary assertions (Movement-Skills,
Hunter.md) seen red alone with only those two pages reverted (2 / 8).

**Commit 2 (harness): `MacesSpearsPassiveScenarios.java` (new), seven scenarios, registry 189 → 196.** Sturdy NoAI husks
(nothing worn, armour 0, 100 health); Limit Break off asserted; damage as the difference to the same hit one level below.
- `maces.crush`: Maces 99 → d; 100 / 250 / 900 → d + 1.5 / 2.5 / 4.5. Rolls OFF.
- `maces.cripple`: Maces 49, rolls ON → no Slowness, 0 draws; 50, p − ε → Slowness III, ≤ 30 ticks (read lag 10), 1 draw;
  p + ε → none, 1 draw; a husk already in Slowness I, won → still I, 0 draws; a 1-health husk, won → dead, 0 draws; 800,
  p₄ − ε → slowed, 1 draw.
- `spears.spear_mastery`: Spears 49 → d; 50 → d + 0.4; 1000 → d + 3.2 (an iron spear's STAB).
- `spears.momentum`: Spears 0, ON → no Speed, 0 draws; 1, p − ε → the player has Speed III ≤ 40 ticks, 1 draw; p + ε →
  none; 950, p₁₀ − ε → ≤ 400 ticks.
- `parkour.smash`: a netherite sword at Swords 0, the server player set sprinting: Parkour 999, ON → d, 0 draws; 1000,
  p + ε → d, 1 draw; p − ε → d + 2.0 and the husk's horizontal speed higher than the lost round's (bound > 0.05, the
  measured gain is noted and the bound tightened at T: vanilla's own hurt and sprint knockbacks halve it after Smash's);
  walking, won → d, 0 draws.
- `stealth.assassin`: the same sword, 210 ticks with no damage first; sneaking (the client's shift key): Stealth 399 → d;
  400 → d × 1.4; 1000 → d × 2; upright at 1000 → d; sneaking at 1000 right after a 1.0 generic hit → d.
- `unarmored.thorny_skin`: NORMAL, a husk's `doHurtTarget` on the bare player: Unarmored 349 → the husk loses 0; 350 →
  0.35; 1000 → 1.0; a leather helmet at 1000 → 0.

**Mutations (fabric 26.3), predicted now, run at T, disjoint by scenario:** **B1:** (a) Crush drops its rank (`0.5 +
rank * 0`) → `maces.crush` only; (b) Cripple skips its "already slowed" return → `maces.cripple` only (the slowed round
draws 1 and its Slowness becomes III); (c) Spear Mastery doubled → `spears.spear_mastery` only; (d) Thorny Skin skips its
`isUnarmored` return → `unarmored.thorny_skin` only (the helmet round stings). **Predicted 4 fail / 3 pass.** **B2:** (e)
Momentum lasts `20 × rank` ticks → `spears.momentum` only; (f) Smash ignores `isSprinting` → `parkour.smash` only (the
walking round draws 1 and gains +2); (g) Assassin ignores the damage window → `stealth.assassin` only (the hurt round is
×2). **Predicted 3 fail / 4 pass.** Grid ×21 `--only maces.,spears.,parkour.,stealth.,unarmored.` (87.C3's Maces / Spears
XP and E5b's Parkour / Stealth / Unarmored scenarios run beside them), control ×4 (0 passes).

⚠️ **Risk for T:** the Smash rounds set the *server* player sprinting the tick before the client's attack packet; if
the server clears the flag in between, the won round draws 0 and the scenario FAILs on its draw count, not silently.

**RESULT, R2 code (session 95): 5726bf051 (docs, ships) + 66452c6f8 (harness).** Guard red first as recorded above.
`:common:26.3:build` exit 0, 2,162 tests (2,154 + 8), 0 failures, every XML fresh; ScenarioRegistryTest at 196;
`:fabric:26.3:compileJava` exit 0. ⬜ In-game proof (smoke, grid, control, B1 + B2): **T**.

**NOT doing in E7b:** a spear's charged (kinetic) attack (the harness strikes with STAB, the path 87.C3 proved); a
Cripple / Momentum swing that is not fully charged (unit-proved, `× charge`); Limit Break (E9).

### 87.E8 — Skill Shot, Arrow Retrieval, Powered Shot, Trick Shot, Impale, Trophy Hunter, Quarry Sense, Mob Mastery: measured + plan (session 96, R3)

R2 was accepted ("continue with the project", session 96). **Owner rulings asked first (decisions.md 2026-11-14
"§87.E8"):** **34** Trick Shot is gated at rank 1 (no ricochet below Crossbows 50; upstream's cap check skips the first
bounce, so a locked player got one); **35** a ricochet relaunches at upstream's speed 1.0 with spread 1.0 (a bolt flies
at 3.15).

| # | measured (how) | verdict |
|---|---|---|
| E8-M1 | (read upstream `CrossbowsManager` at e52371aeb, the newest in history; `Crossbows.processTrickShot`) a crossbow `Arrow` (Bukkit: not a spectral arrow) that hits a **block** spawns a new arrow at the hit point along `v − 2(v·n)n`, speed 1, spread 1; refused on the **first** bounce when the angle between `v` and the inward normal is under 45° (a head-on hit sticks, a glancing one bounces); later bounces have no angle check; capped at `bounces >= rank`, **checked only from the second bounce on** (ruling 34); copies crit, pierce, pickup, knockback, potion, custom effects, mcMMO's arrow metadata, and marks it a crossbow shot (upstream fix #5153: no Archery XP) | port it, in place |
| E8-M2 | (read 26.3 `AbstractArrow`, sources jar) `stepMoveAndHit` sets the arrow at the hit point, then `hitTargetOrDeflectSelf` → `onHit` → `onHitBlock`: `Projectile#onHitBlock` (the block's `onProjectileHit`: target block, bell), then the stick: back 0.05 × sign(v), velocity zero, hit sound, `IN_GROUND`, crit off, pierce 0, sound → `ARROW_HIT`. The next tick moves on from the velocity | **my call: reflect the arrow in place.** HEAD captures v, crit, pierce, sound; TAIL (vanilla's block effects and sound done, as upstream's event let them run) un-sticks it and `shoot(r, 1.0, 1.0)`. Every property upstream copies is simply kept; `getWeaponItem()` stays the crossbow, so a ricochet hit is Crossbows (Powered Shot + XP, never Archery) with no marker |
| E8-M3 | (read) the port's Skill Shot / Powered Shot: `min(in × (1 + rank × RankDamageMultiplier / 100), in + MaxDamage)`, 10 % per rank, 20 ranks, cap +9 (Powered Shot reads Archery's `SkillShot.MaxDamage`, as upstream does); no roll (`isNonRNGSkillActivationSuccessful`). Impale: rank 1 +1, rank r > 1 `1 + 0.5r` (+6 at 10), × charge in melee, flat thrown | none; docs |
| E8-M4 | (read) Arrow Retrieval: rolled **at launch** (`ProjectileListener`, chance to 100 % at Archery 1000), credited on the first hit, a stack dropped when the creature dies; unlock Archery 1 | none; docs |
| E8-M5 | (read) Hunter's three are port-original and Hunter.md states every number (mastery 500 / 2,500 / 10,000 → +1 / +2 / +3, melee × charge, ranged × `Ranged_Damage_Multiplier`; Trophy Hunter rank = mob tier, `ChanceMax 50`; Quarry Sense crouch + bone) | none |
| E8-M6 | (read) Skills.md's Archery / Crossbows / Tridents rows: "Increases bow damage." etc., no unlock, no number; Trick Shot "Ricochet arrows off steep angles" (backwards: steep hits stick). Skills.md line 3 + Home.md "27 skills … 3 child" (26 = 24 + 2; Skills.md's own table lists 2) | commit 2 |
| E8-M7 | (read) stale javadocs: `ArcheryManager` (Daze dropped "until the combat phase", distance XP "no consumer, paid per kill"), `CrossbowsManager` (ricochet "dropped until the combat phase"), `CrossbowsStatsRenderer` ("Limit Break omitted"), `EntityDamageListener#applyProjectileAttackBonus` ("Limit Break is dropped") + `applyPoweredShot` ("Archery's still owes its force half") | commit 2 |

**Commit 1 (ships): Trick Shot.** `CrossbowsManager#canTrickShot(bouncesSoFar, incidenceRadians)`: rank ≥ 1, the
sub-skill enabled, `bouncesSoFar < rank`, and on the first bounce an angle ≥ π/4 (ruling 34: the cap checked on every
bounce). `TrickShot` (MC-free statics: `reflect`, `incidenceAngle`, `RELAUNCH_SPEED = 1.0`, `RELAUNCH_SPREAD = 1.0`,
`MIN_FIRST_ANGLE = π/4`). `TrickShotArrow` (a duck: `mcmmo$trickShotBounces()`), implemented by the new common mixin
**`AbstractArrowTrickShotMixin`** (`onHitBlock` HEAD + TAIL, `allow = 1` each; server only; an `Arrow`, not spectral;
the weapon a crossbow; the owner a loaded `ServerPlayer`). Registered in `mcmmo.mixins.json`. Tests, red first:
`CrossbowsManagerTest` (locked → no bounce; rank 1 glancing → bounce, steep → none; the cap at rank 1 / 3; angle only on
the first), `TrickShotTest` (reflection off each face, the 45° edge both sides, a zero normal refused),
`MixinApplicationTest#trickShotMixinApplies` (`AbstractArrow` carries the hook and implements the duck).
`mixin-allow-audit.py --check` on 26.3. Gates 3 + 14 run at T (a new mixin on every loader).

**Commit 2 (ships; docs):** Skills.md's three ranged tables get "Unlocks at" and every number (M3, M4); Trick Shot's
row says what bounces (a glancing hit, ≥ 45° off head-on; the first bounce only), the speed (ruling 35), the cap, and
that a spectral arrow or a bow shot never ricochets; "26 skills — 24 primary, 2 child" (Skills.md, Home.md);
Differences-from-mcMMO.md: Trick Shot gated at its unlock (ruling 34). The M7 javadocs. Guard
**`RangedSubSkillsWikiTest`** (common, every number from advanced.yml / skillranks.yml / the code's statics), red first
on HEAD's docs.

**Commit 3 (harness): `RangedSubSkillScenarios.java` (new), eight scenarios, registry 196 → 204,** and
`DamageForwardProbeMixin` (probe jars only: `EntityDamageListener#onModifyAppliedDamage` HEAD / RETURN record the last
projectile hit's vanilla figure and mcMMO's result, so a bonus is scored exactly although an arrow's damage is random:
crit, spread). Sturdy NoAI husks as E7b. Shots are the client's own (`Ranged.shot`), except Trick Shot's: server-made
crossbow arrows with a fixed velocity, because the hook reads only the arrow's weapon and owner and a hand-aimed
glancing hit cannot be placed.
- `archery.skill_shot`: Archery at rank 1's unlock − 1 → out = in; rank 1 → `min(in × 1.1, in + 9)`; rank 20 →
  `min(in × 3, in + 9)`. 0 draws.
- `archery.arrow_retrieval`: Archery 0, won draw → the husk killed, no arrow dropped; Archery 1, `p − ε` → 1 arrow;
  `p + ε` → none; 1 draw per launch (a missed shot re-draws; counted per launch).
- `crossbows.powered_shot`: as Skill Shot, with Crossbows and Powered Shot's ladder.
- `crossbows.trick_shot` (a stone floor laid along the lane): Crossbows 49, a glancing shot (30° down) → sticks, 0
  bounces; 50 → 1 bounce (up, speed in [0.9, 1.05] the tick after), the next hit sticks, crit kept, the weapon still a
  crossbow; 50, steep (70° down) → sticks; 400 → 3 bounces then sticks; 400, a bow's arrow → sticks; 400, a spectral
  arrow from a crossbow → sticks.
- `tridents.impale`: thrown, Tridents at rank 1 − 1 → out = in; rank 1 → in + 1; rank 2 → in + 2; rank 10 → in + 6.
  Melee (a full-charge STAB-less trident swing): one level below vs rank 10 → + 6.
- `hunter.mob_mastery`: husk kills 499 → d; 500 / 2,500 / 10,000 → d + 1 / 2 / 3 (a full-charge fist); a full-draw
  arrow at 10,000 → out = in + 3 × `Ranged_Damage_Multiplier`.
- `hunter.trophy_hunter`: a NATURAL chicken at 1 health, killed by a fist (raw chicken: exactly 1 per roll): Hunter
  rank 1 − 1, won → 1 raw chicken, 0 draws; rank 1, `p − ε` → 2, 1 draw; `p + ε` → 1, 1 draw; rank 1 on a zombie
  (tier 2), won → 0 draws.
- `hunter.quarry_sense`: a bone, sneaking → the husk loses 0 and the client's chat shows the hunt log line with its
  kill count; a bone, upright → the hit lands, no line.

**Mutations (fabric 26.3), predicted now, run at T, disjoint by scenario:** **B1:** (a) Trick Shot skips its angle check
→ `crossbows.trick_shot` only (the steep round bounces); (b) Skill Shot's multiplier ×2 → `archery.skill_shot` only;
(c) Impale rank 1 = +2 → `tridents.impale` only; (d) Trophy Hunter ignores the tier gate → `hunter.trophy_hunter` only
(the zombie round draws 1). **Predicted 4 fail / 4 pass.** **B2:** (e) Trick Shot's cap checked only from the second
bounce (upstream's quirk) → `crossbows.trick_shot` only (the Crossbows 49 round bounces once); (f) Powered Shot's
multiplier ×2 → `crossbows.powered_shot` only; (g) mastery tier 1 = +1.5 → `hunter.mob_mastery` only; (h) Quarry Sense
ignores the crouch → `hunter.quarry_sense` only; (i) Arrow Retrieval never credits → `archery.arrow_retrieval` only.
**Predicted 5 fail / 3 pass.** Grid ×21 `--only archery.,crossbows.,tridents.,hunter.` (C4's ranged XP and the Hunter
scenarios beside them), control ×4 (0 passes).

⚠️ **Risk for T:** the Trick Shot floor bounce depends on vanilla's arrow physics after the relaunch (spread is random,
±~1°); the bounce count is read from the duck, not inferred from where the arrow lands, so geometry only has to keep
each hop on the floor.

**RESULT, R3 code (session 96): b8e9d8e64 (Trick Shot, ships) + 7a5c0a169 (docs, ships) + 769236f94 (harness).**
c1: 11 tests red first on stubs (the two "never bounces" cases pass on a stub that always refuses; B2 (e) is their
proof); `:common:26.3:build` 2,175 / 0; `mixin-allow-audit.py --check` (26.3) OK 68, both new injectors computed 1;
`:fabric:26.3:compileJava` + `probeJar` exit 0. c2: guard red first 8 / 8; the caveat pass also found the in-game
description ("Richochet arrows with steep angles", the same backwards claim), fixed and guarded; 2,183 / 0. c3:
ScenarioRegistryTest at 204; `:fabric:26.3:probeJar`, `:neoforge:26.3:probeJar`, `:forge:26.3:compileJava`,
NeoForgeProbeMixinShapeTest exit 0. **Changed from the plan while writing c3:** Trick Shot and Trophy Hunter run from
main-jar mixins, which the unhooked control does not reach, so both scenarios would have passed under it: two control
cuts (`ControlTrickShotProbeMixin`, `ControlTrophyHunterProbeMixin`) added. Mob Mastery writes the husk counter
through `PlayerProfileProbeAccessor` and restores it; each E8 scenario's arena heals a counter left at mastery (a
failed run would otherwise add +3 to every later husk hit). Arrow Retrieval asserts ≥ 1 draw per round, not "1 per
launch": `Ranged.shot` does not report how many launches a strike took. ⬜ In-game proof (smoke, grid, control, B1 +
B2, and gates 3 + 14 for the new main-jar mixin on every loader): **T**.

**NOT doing in E8:** a ricochet that then strikes a creature (the weapon stays the crossbow, so it is the ordinary
Crossbows path, unit-reasoned, not placed in game); Limit Break (E9); Daze (ruling 16); Trophy Hunter on tiers 2 – 4
loot (the tier gate is proven by the draw count; tier-2 loot has no fixed count to score).

### 87.E9 — Green Thumb, Hylian Luck, Shroom Thumb, Limit Break ×8 + the 87.E open rows: measured + plan (session 97, R4)

R3 was accepted ("continue with the project", session 97). **Owner rulings asked first (decisions.md 2026-11-14
"§87.E9"):** **36** Green Thumb's crop replant is gated at rank 1 (Herbalism 250), like rulings 17 and 34, Green Terra
included; **37** Hylian Luck ships graded `Drop_Chance`s, rarest first (the owner's pick over a random pick in code;
reaches new installs only, an existing `treasures.yml` keeps its values).

| # | measured (read; legacy = `legacy/` HerbalismManager, BlockListener, PlayerListener, CombatUtils, InventoryListener) | verdict |
|---|---|---|
| E9-M1 | Green Thumb **replant**: neither legacy nor the port checks the rank (`processGreenThumbPlants` has no `hasUnlockedSubskill`), so below rank 1 a hoe-broken crop replants at `Herbalism / 10` % (ChanceMax 100 at 1000), at age 0 (stage 0), and Green Terra (unlock 50) forces it. `/mcstats` (legacy and port) hides Green Thumb until 250 | ruling 36 |
| E9-M2 | Green Thumb **block** (wheat seeds on cobblestone, dirt, dirt path, stone bricks, cobblestone wall): rank-gated in both; one seed spent before the roll, so a lost roll costs it (legacy) | none; docs |
| E9-M3 | Hylian Luck: main roll `Herbalism / 100` % (ChanceMax 10), then the group's treasures walked in file order, first whose level is met and whose `Drop_Chance` rolls wins (legacy, no shuffle). All ten ship `Drop_Chance: 100`, so only melon seeds / carrot / emerald can ever drop; 7 of 10 rows unreachable. A pot struck on a lost roll is consumed (kept, Differences) | ruling 37 |
| E9-M4 | Shroom Thumb: a brown or red mushroom in hand, one of each in the pack, on dirt / grass block / dirt path; `Herbalism / 20` % (ChanceMax 50); the pair spent before the roll (legacy) | none; docs |
| E9-M5 | Limit Break ×8: `bonus = rank` (1 per 100 levels RetroMode), only while `AllowPVE`; melee × attack charge, added last (`MeleeDamageBonus`); arrow / bolt / thrown trident flat, after Skill Shot / Powered Shot / Impale. Legacy line for line (the armour-quality table is the recorded singleplayer collapse) | none; docs (the charge and the order are unstated) |
| E9-M6 | `Prevent_Hopper_Transfer_*`: legacy cancels any `InventoryMoveItemEvent` into a brewer by **item** (a non-potion = "ingredient", so it also blocks blaze-powder fuel and glass bottles). The port's hopper hook is `BrewingStandBlockEntity#canPlaceItem` HEAD, which (javap 26.1.2 / 26.2 / 26.3) no menu slot calls: only automation (hopper, dropper, hopper minecart, NeoForge/Forge item handlers) reaches it | my call: wire by **slot** (ingredient slot / the three bottle slots; fuel untouched), stated in config.yml |
| E9-M7 | the four enchant switches: Repair's `May_Lose_Enchants` gate sits in `RepairSalvageListener` (MC-typed, untestable); the other three are inside the managers' `resolveEnchantOutcome` | my call: lift Repair's gate into `RepairManager#rollsArcaneForging(bypass)`; unit-test all four OFF |
| E9-M8 | advanced.yml SteelArmStyle comment names `BonusMin` / `BonusMax` / `IncreaseLevel`; the code is `0.5 + rank / 2`, +1 more per rank from rank 18 (`UnarmedManager#getSteelArmStyleDamage`), `Damage_Override` reads `Override.Rank_N` with the formula as fallback | docs |
| E9-M9 | ruling 32: a catch inside 1 s pays no Fishing XP and rolls no treasure; the catch and orb stay (`FishingListener`). Ruling 33: `BlockDrops`' javadoc claims "the only observable difference … is Fortune"; the port re-rolls the whole loot table per bonus round (a wheat's seeds double too) | docs |

**Commits (each red first where it ships behaviour):**
1. **c1 (ships, ruling 36):** `HerbalismManager#rollGreenThumbReplant` refuses below rank 1 before Green Terra's bypass and
   before the draw. `HerbalismManagerTest`: the level-0 Green Terra test was the old answer, moved to 250; new: 249 +
   Green Terra → no replant; 249 without Green Terra → no success in 2,000 rolls (red on HEAD: ~25 % succeed).
2. **c2 (ships, ruling 37):** treasures.yml Hylian rows reordered rarest first with graded chances (bushes: cocoa beans
   20, pumpkin seeds 50, melon seeds 100; flowers: apple 20, potato 50, carrot 100; pots: diamond 5, emerald 15, gold
   nugget 40, copper nugget 100) and a header comment saying the walk is file order. Guard **`FirstMatchTreasuresReachableTest`**
   (common, `guards`): in every first-match table (Hylian groups, Hidden Bounty verbs), no row follows a row of the
   same group whose `Drop_Chance` is 100 and whose level requirement is ≤ its own. Red first on HEAD (7 rows).
3. **c3 (ships, my call E9-M6):** `AlchemyListener#hopperRefuses(slot)` over a MC-free `AlchemyPotionBrewer#hopperRefuses(slot,
   ingredients, bottles)`; the mixin's `canPlaceItem` handler answers `false` first, then its existing widen. Unit tests
   on the rule (each slot × each switch; fuel never) and on the config getters reading a written `config.yml`. config.yml
   comments say what each switch now does. `mixin-allow-audit.py --check` (no new injector).
4. **c4 (ships; open rows):** `RepairManager#rollsArcaneForging`; OFF tests for all four switches; the SteelArmStyle comment
   + `UnarmedSteelArmCommentTest`-style guard scoped to that block; `BlockDrops` javadoc (ruling 33); wiki: Skills.md
   Fishing note + Configuration.md `Fishing` row (ruling 32); Differences rows for rulings 32, 33.
5. **c5 (ships; docs):** Skills.md Herbalism table gets "Unlocks at" and every number (E9-M1..M4, rulings 36, 37, the
   Hylian treasure table with each row's effective share); the eight Limit Break rows + the note say "× your attack
   charge in melee, flat on an arrow / bolt / thrown trident, added after every other bonus"; Differences rows for
   rulings 36, 37. Guard **`HerbalismLimitBreakWikiTest`** (every number from advanced.yml / skillranks.yml /
   treasures.yml / the code's statics), red first on HEAD's docs.
6. **c6 (harness): `HerbalismLimitBreakScenarios.java` (new)**, registry 204 → 211:
   - `herbalism.green_thumb.replant`: mature wheat, an iron hoe, seeds in the pack. Herbalism 249, rolls ON → not
     replanted, no seed spent; 250 ON → wheat back at age 1 within 60 ticks, one seed spent; 250 OFF → not replanted;
     1000 ON → age 4; 250 ON sneaking → not replanted; an age-3 wheat at 250 ON → back at age 0.
   - `herbalism.green_thumb.block`: seeds on cobblestone: 249 ON → stays, seed kept; 250 ON → mossy cobblestone, one
     seed spent; 250 OFF → stays, one seed spent; dirt at 250 ON → grass block.
   - `herbalism.shroom_thumb`: a brown mushroom in hand, a red one in the pack, on dirt: ON → mycelium, one of each
     spent; OFF → dirt, one of each spent; no red mushroom, ON → dirt, nothing spent.
   - `herbalism.hylian_luck`: an iron sword. A poppy, OFF → the poppy drops; a poppy, ON → an apple, no poppy; a flower
     pot, OFF → gone, nothing drops; a pot, draws won / lost / lost / won → a gold nugget (ruling 37's reachability);
     Herbalism 0, ON → the poppy drops (the main chance is 0).
   - `limit_break.melee`: `AllowPVE` on through `ConfigOverrides`; per weapon (sword, axe, mace, trident, spear, fist)
     at 1000, rolls OFF, the same full-charge hit with the switch off then on → + 10; Swords 99 on → + 0; 100 on → + 1.
   - `limit_break.ranged`: a full-draw arrow, a crossbow bolt and a thrown trident at 1000, off → on: out rises by
     exactly 10 over the probe's `out` (unscaled).
   - `alchemy.hopper.prevent`: a hopper above a stand with nether wart, a hopper beside it with a water bottle and blaze
     powder. Both switches off → all three move; Ingredients on → the wart stays, bottle and powder move; Bottles on →
     the bottle stays, wart and powder move.
   Control cuts as E8 if a scenario runs from a main-jar mixin (the hopper one does: `ControlHopperPreventProbeMixin`).

**Mutations (fabric 26.3), predicted now, run at T, disjoint by scenario:** **B1:** (a) the rank gate removed from
`rollGreenThumbReplant` → `herbalism.green_thumb.replant` only (249 replants); (b) Shroom Thumb skips spending the red
mushroom → `herbalism.shroom_thumb` only; (c) Limit Break melee drops `× attackStrength` and adds 2 × rank →
`limit_break.melee` only; (d) the hopper rule ignores the Bottles switch → `alchemy.hopper.prevent` only. **Predicted
4 fail / 3 pass.** **B2:** (e) Green Thumb block skips spending the seed → `herbalism.green_thumb.block` only; (f) the
Hylian walk always takes the last row → `herbalism.hylian_luck` only; (g) ranged Limit Break 0 → `limit_break.ranged`
only. **Predicted 3 fail / 4 pass.** Grid ×21 `--only herbalism.,limit_break.,alchemy.` (C2's Herbalism XP, D's Green
Terra, C6c's Alchemy beside them), control ×4 (0 passes).

⚠️ **Risk for T:** `Rolls ON` forces every draw, so a mature wheat's Double Drops round also fires on the replant
scenario; it asserts the replant and the seed count, never the wheat count.

**RESULT, R4 code (session 97): 1a7691087 (ruling 36, ships) + b919bef0e (ruling 37, ships) + cef4c0991 (hopper
switches, ships) + edc667512 (open rows) + 6b22cc472 (docs) + e9e8481db (harness).** Every guard red first on HEAD:
HerbalismManagerTest 2 new (Green Terra at 249; 2,000 rolls at 249), FirstMatchTreasuresReachableTest 7 rows × 2 modes,
AlchemyListenerTest 2 end-to-end on a real `BrewingStandBlockEntity` (the ingredient slot answered true, the bottle
slots fell through to vanilla), SteelArmStyleCommentTest 2 / 2 and FishingDropsHopperDocsTest 3 / 4 with HEAD's files
swapped in (the fourth guards c3's config.yml), HerbalismLimitBreakWikiTest 6 / 6. The enchant-switch OFF tests pass on
HEAD by design (coverage of unproven branches): each asserts the shipped outcome and the OFF outcome on the same rolls,
so it cannot pass vacuously. `:common:26.3:build` 2,205 / 0 (2,183 + 22); `mixin-allow-audit.py --check` (26.3) OK 68;
`:fabric:26.3:compileJava`, `:neoforge:26.3:compileJava`, `:forge:26.3:compileJava`, both probe jars,
NeoForgeProbeMixinShapeTest 2 / 2, ScenarioRegistryTest 4 / 4 at 211. **Changed from the plan while writing:** c6 is
three files, not one (`HerbalismSubSkillScenarios` ×4, `LimitBreakScenarios` ×2, `alchemy.hopper.prevent` in
`AlchemyScenarios` beside its hopper helpers); the Green Thumb replant rounds assert the replant and its age, never a
seed count (the broken crop drops its own seeds, which the player may pick up); Hylian Luck's expected treasure is
walked from the LOADED treasures.yml with the round's draws, INCONCLUSIVE when that file predates ruling 37 (a run dir
keeps its config between runs); Limit Break melee scores the same hit with the switch off then on (whatever else the
weapon adds cancels), tolerance 0.02 for the two charges. Open rows closed by R4: the fast catch (ruling 32), bonus
drops vs legacy (ruling 33), `Prevent_Hopper_Transfer_*`, the SteelArmStyle comment, the four enchant switches' OFF
paths. ⬜ In-game proof (smoke, grid `--only herbalism.,limit_break.,alchemy.`, control ×4, B1 + B2, and gates 3 + 14
for the changed brewing-stand mixin on every loader): **T**.

**NOT doing in E9:** `Skills.Crossbows.PoweredShot.RankDamageMultiplier` stays absent from advanced.yml (adding a key
back-fills every player's file through the comment-stripping writer, the Open row ruled for after §87); migrating an
existing `treasures.yml` to ruling 37's values (same writer; the wiki tells a player how to take them); Hylian XP (the
`XP` field is read by nothing, legacy identical).

### T — the test phase for R1 – R4: plan (session 98)

R4 was accepted ("continue with the project", session 98). No owner question: T runs proofs whose shape R1 – R4 already
wrote down. **My calls (owner's delegation):**
- **Two stops.** **T1** shakeout: the 23 new scenarios on fabric 26.3 (release jars + probe jar rebuilt from HEAD),
  harness defects fixed forward (one commit per cause), until 23 / 23 pass on one smoke run. **T2** the chain on the
  final code: gate 1 ×12, loader tests forced fresh ×9, gate 2 (`mixin-allow-audit.py --check`, Fabric ×3 nodes),
  probe jars fresh ×9 + shapecheck, release jars (SHA kept), gates 3 + 14 on 26.3 ×4 loaders (Trick Shot's new mixin,
  the changed brewing-stand hook), the grid ×21, control ×4, the seven predicted mutation batches on fabric 26.3, release
  SHA unchanged after; then the RESULT here.
- **The grid's filter** (`--only`): the 23 new ids, plus every family whose **shipped** code R1 – R4 changed:
  `mining.super_breaker` (R1's store feeds it), `herbalism.` (rulings 36 / 37), `alchemy.` (the hopper hook), `archery.`,
  `crossbows.`, `tridents.`, `hunter.` (R3's arrow mixin and Hunter's three). R2 shipped docs only, so its families
  (Maces, Spears, Parkour, Stealth, Unarmored) run their 7 new ids alone. Measured cost from past runs: ~16 min of
  scenarios per cell. The control runs the same filter.
- **The 23:** R1 `mining.super_breaker.storage_blocks`; R2 `maces.crush`, `maces.cripple`, `spears.spear_mastery`,
  `spears.momentum`, `parkour.smash`, `stealth.assassin`, `unarmored.thorny_skin`; R3 `archery.skill_shot`,
  `archery.arrow_retrieval`, `crossbows.powered_shot`, `crossbows.trick_shot`, `tridents.impale`, `hunter.mob_mastery`,
  `hunter.trophy_hunter`, `hunter.quarry_sense`; R4 `herbalism.green_thumb.replant`, `herbalism.green_thumb.block`,
  `herbalism.shroom_thumb`, `herbalism.hylian_luck`, `limit_break.melee`, `limit_break.ranged`, `alchemy.hopper.prevent`.
- **Mutation batches** are exactly the predictions written at R1 (B1), R2 (B1, B2), R3 (B1, B2) and R4 (B1, B2). A
  shakeout fix that moves a prediction is revised **here, in writing, before** T2 runs it.
- A defect found in **mcMMO** (not the harness) stops T: it gets its own row and a red test first, and its ruling is
  asked if it is a behaviour call.

**NOT doing in T:** the full registry ×21 (85.J's release proof); gate 6; any new scenario.

**RESULT, T1 (session 98): ✅ 23 / 23 PASS on fabric 26.3 in one run (smoke 4), after three harness commits:
6bdca8f71, c260d5834, a43444f04.** Smoke 1: the client crashed at init (`greenThumbBlock` / `shroomThumb` built
`ItemStack`s while the registry was built, before item components are bound; `ScenarioRegistryTest` bootstraps fully
and cannot see it). Smoke 2: 20 / 23: `maces.cripple` FAIL (the 30-tick Slowness read after six swings had expired),
`hunter.trophy_hunter` INCONCLUSIVE (a NATURAL zombie's armour 2 takes a fist to 0.94, so 1 health survived),
`herbalism.hylian_luck` INCONCLUSIVE (a won Hylian cancels the vanilla break by design, so the after-break forward the
generic break step required never runs). Smoke 3: 22 / 23, `herbalism.hylian_luck` INCONCLUSIVE **as R4 designed it**:
the run dir's `treasures.yml` predates ruling 37. All 28 `run/real/*/*/*/client/game/config/mcmmo/treasures.yml`
were byte-identical (the old default): backed up to the session scratchpad (hash-verified), then removed, so every
cell regenerates ruling 37's file. Smoke 4: 23 / 23. **No mcMMO defect.** Measured in game, matching every plan
number: Crush +1.5 / +2.5 / +4.5; Cripple Slowness amplifier 2, 27 ticks left at read; Spear Mastery +0.4 / +3.2;
Momentum Speed 37 / 397 ticks; Smash +2.0 and +0.20 horizontal; Assassin ×1.4 / ×2.0; Thorny Skin 0.35 / 1.0, 0 with a
helmet; Skill Shot / Powered Shot 9 → 9.9, 10 → 19 (the +9 cap); Trick Shot 0 / 1 / 0 / 3 / 0 / 0 bounces; Impale +1 /
+2 / +6, melee +6; Mob Mastery +1 / +2 / +3, ranged +3; Trophy Hunter 1 / 2 / 1 chicken, zombie 0 draws; Green Thumb
replant at age 1 (rank 1) and 4 (rank 4), nothing at 249 / lost / sneaking; Hylian pot draws won / lost / lost / won →
gold nugget (ruling 37's third row, reachable); Limit Break +10 per weapon, +10 ranged after the bonuses. Harness
proof per commit: `ScenarioRegistryTest` 4 / 4, `:neoforge:26.3:probeJar`, `NeoForgeProbeMixinShapeTest` 2 / 2,
`:forge:26.3:compileJava` exit 0. **No mutation prediction moved.** ⬜ NEXT: owner review → T2.

**T2 runbook (session 99, written before the run).** T1 was accepted ("continue with the project"). No owner question.
One chain, stopping at the first red step: anchors (the 26 edits apply once each, source tree clean) → gate 1 ×12
(fresh XML per build) → loader tests `--rerun` ×9 → gate 2 (`--self-test`, then `MCMMO_NODE=<n> --mc <n> --check` for
26.3, 26.2, 26.1.2) → probe jars `--rerun` ×9, none older than the newest source, + shapecheck → `releaseJars`, SHA kept
→ gates 3 + 14 on 26.3 ×4 loaders (self-tests first; 10 × exit 0 wanted) → grid ×21 → control ×4 (0 passes wanted)
→ the seven batches on fabric 26.3 → final rebuild, SHA equal to the kept one, the 14 target files clean.
**My calls:** the grid filter is the plan's, spelled `mining.super_breaker,herbalism.,alchemy.,archery.,crossbows.,
tridents.,hunter.,limit_break.,` + R2's seven ids. Each batch runs `--only` **its own R's new ids** (the predictions
count those: 7 / 8 / 7), and R1 B1 runs `--only mining.super_breaker` so "that scenario alone" has siblings to stay
green. Two predictions read literally: R4 (c) "drops × attackStrength and adds 2 × rank" = the melee bonus `× 2`
instead of `× attackStrength` (the bonus is 1 per rank, so +20 at rank 10, full charge); R4 (g) "ranged Limit Break
0" zeroes all three ranged arms (arrow, bolt, thrown trident). 26 edits in 14 files; each batch restores its files
from copies taken first and `cmp`s them. Runner: session 99 scratchpad `chain-t2.sh`, `mut-t2.sh`, `mutt2_edits.py`.

**Prediction revised mid-run (session 99, written after R2B2's result and BEFORE R3B2 ran):** R2B2 (e) was masked:
`spears.momentum` passed with Speed 17 / 197 ticks (37 / 397 at T1), because `scoreSped` takes its expected length
from `SpearsManager.getMomentumTickDuration`, the code under test, loaded from the same mutated jar. An audit of the
six files holding the 23 for oracles that call mcMMO code found one more of the same shape: `hunter.mob_mastery`
reads `HunterManager.MASTERY_DAMAGE_BONUS` at run time, the array R3B2 (g) mutates. **So R3B2 is now predicted 4 fail
/ 4 pass: (g) masked, `hunter.mob_mastery` passes.** (`TrickShot.RELAUNCH_SPEED` is a compile-time constant, inlined
into the probe jar, so no mutation run can move it; same shape, fixed with the others.)

**Re-proof after the two harness fixes (session 99, written before it ran):** both fixes are harness-only, so the
release jars must keep the chain's SHA. The forward-health read runs through each loader's own `allowDamage` binding,
so one cell per loader plus the failed one: the grid filter on fabric-26.3, quilt-26.3, neo-26.3, forge-26.3 and
quilt-26.1.2 (51 / 51 each wanted); control on fabric-26.3 (0 passes); R2B2 and R3B2 again on fabric-26.3, now
predicted as R2 / R3 first wrote them: **R2B2 3 fail / 4 pass, R3B2 5 fail / 3 pass**. Not re-run: the other 16
grid cells and the five batches whose scenarios the fixes do not touch (their oracles were not the code under test).

**RESULT, T2 (session 99, 2026-11-14): ✅ T DONE. No mcMMO defect; two harness defects, fixed forward
(bf6b47f63, 79dfa28e0).** The chain on HEAD 8943f780e, one run, 02:41 → 10:37, stopped at nothing:
- Anchors: 26 edits / 7 batches / 14 files, source tree clean.
- **Gate 1 ×12: exit 0 ×12, 0 failures, every XML fresh:** common 2,205 / 2,201 / 2,201 (26.3 / 26.2 / 26.1.2),
  fabric 54, neoforge 18, forge 21 per node. **Loader tests `--rerun` ×9:** exit 0, same totals, 0 stale XML.
- **Gate 2:** `--self-test` 0; `--check` exit 0 on 26.3, 26.2, 26.1.2 ("every injector declares an allow, every allow
  reproduces, and none resolves to 0 sites").
- **Probe jars:** `probeJar --rerun` 0, 9 / 9, none older than the newest source; shapecheck 369 mixin classes,
  45 widened injectors, bad 0.
- **Release jars** (kept): 26.1-26.1.2 `85f056c7…`, 26.2 `c38285b5…`, 26.3 `edfbd115…`.
- **Gates 3 + 14 on 26.3, ×4 loaders: 10 / 10 exit 0** (both self-tests; boot-check `--probe` PASS 13 on Fabric,
  Quilt, NeoForge 26.3.0.99, Forge 66.1.0; client-world-check PASSED on each). Trick Shot's new mixin and the changed
  brewing-stand hook boot and join on every loader.
- **Grid ×21, 51 scenarios a cell: 20 cells 51 / 51; quilt-26.1.2 50 / 51**: `hunter.xp.every_entity` paid Swords 24
  for a zombie horse where the formula said 12, one damage forward: **harness defect 2** below, mcMMO was right.
- **Control ×4: 0 passes** (45 FAIL + 6 INCONCLUSIVE each).
- **Mutations on fabric-26.3, each batch `--only` its R's ids, sources restored and `cmp`'d after each:** R1B1 1 / 2
  (storage_blocks alone) ✅; R2B1 4 / 3 ✅; **R2B2 2 / 5 ✗ (predicted 3 / 4: (e) Momentum masked)**; R3B1 4 / 4 ✅;
  R3B2 4 / 4 (the revision written before it ran; (g) masked as predicted); R4B1 4 / 3 ✅; R4B2 3 / 4 ✅. Final
  rebuild = the kept SHA; the 14 files clean.
- **Harness defect 1 (bf6b47f63): an oracle read from the code under test.** `spears.momentum` took its expected
  length from `SpearsManager.getMomentumTickDuration` and `hunter.mob_mastery` its bonuses from
  `HunterManager.MASTERY_DAMAGE_BONUS`; the harness shares the JVM with the jar under test, so a mutation moved the
  expectation with it. Literals now (Speed III, 40 ticks a rank; +1 / +2 / +3 at 500 / 2,500 / 10,000; ruling 35's
  relaunch 1.0 too).
- **Harness defect 2 (79dfa28e0): a stale "before" health.** `AbstractHorse.aiStep` heals 1 in 1 of 900 ticks
  (bytecode, 26.1.2); the scenario read the 1-health horse while it waited for a full charge, and it was at 2 when
  struck. Same cause as 87.C3's camel (Open rows, closed below). The probe now records each victim's health at its
  `allowDamage` forward (before `actuallyHurt` on all three loaders) and both strike polls take `.before` from the
  target's first forward after the strike. `ProbeRecorderDamageHealthTest` 3 / 3, red 2 / 3 with the lookup taking
  the mark's own forward. common 2,208 / 2,204 / 2,204, 0 failures; probe jars 9 / 9; NeoForgeProbeMixinShapeTest 2 / 2.
- **Re-proof (12:38):** release SHA unchanged; the grid filter on fabric-26.3, quilt-26.3, neo-26.3, forge-26.3 and
  quilt-26.1.2: **51 / 51 ×5**; control fabric-26.3 0 passes; **R2B2 3 / 4 and R3B2 5 / 3, exactly R2's and R3's
  original predictions** (Momentum "17 ticks left, rank 1 gives 40"; Mastery "left at 2.5, expected 2.0"). Release
  SHA unchanged after (the runner's own "MOVED" line was its check reading 6 SHA lines: a Windows `mv` of the old
  results dir was refused, so both runs appended to one file; the last 3 and the jars on disk equal the kept SHA).
- **Not proven / left:** the 16 grid cells not re-run after the harness fixes (their scenarios' oracles and the
  forward binding are the same code the 5 cells ran); gate 6; the full registry ×21 (85.J). ⬜ NEXT: 87.F.

### 87.F — gate 15 becomes a ship gate; gate 6 is retired: measured + plan (session 100)

T2 was accepted ("continue with the project", session 100).

**Measured (session 100, by reading `scripts/gameplay_smoke_scenario.py` against the 211 scenarios):** gate 6 is 13
phases, Fabric only (fabric-carpet's fake player on a dedicated server), last run M25 on fabric 26.3 (36 / 0 / 0).
85.R-am ruling 3 left "Fabric's server forwards" to it. Gate 15 now drives those same forwards from a real client on
the 6 Fabric / Quilt cells. **9 of the 13 phases are already gate 15's**, on 21 cells: mine-natural
(`mining.xp.every_block`), dig-natural (`excavation.xp.every_block`), combat-fist / combat-sword (`combat.xp.weapons`),
repair / repair-control (`repair.xp.every_item`, `repair.refusals`), cook-campfire (`cooking.campfire.every_input`),
super-ability (`mining.super_breaker`), and combat-summon-control's COMMAND reason (`combat.xp.origin`).
**Four checks are gate 6's alone:**
1. **mine-placed:** a stone the player placed pays no Mining. Gate 15 proves the placed-block store only through Tree
   Feller (`woodcutting.tree_feller.player_placed`), never through the XP path's own gate
   (`BlockBreakListener`: `if (handPlaced) return;`).
2. – 4. **summon / spawn egg / dispenser:** a mob from each real route pays nothing (`Eggs.Multiplier: 0`). Gate 15's
   `combat.xp.origin` calls `EntityType.create(level, reason)` itself, which is the seam mcMMO stamps at
   (`EntityTypeSpawnOriginMixin`). So it proves the reason → origin map, and never that a vanilla route still reaches
   the seam. mc/1.21.1 broke on exactly that, one route at a time (`loadEntityWithPassengers` lost its reason). The
   routes matter most on NeoForge and Forge, which patch spawn eggs and dispenser behaviour.

**🔴 Ruling 38 (owner, session 100, asked with that recommendation): port the 4 into gate 15, then delete gate 6.**
Deleting it is recoverable: `git checkout <F2's parent> -- <paths>`, recorded beside gates 7 / 9 / 10 / 11 / 13.

**My calls (owner's delegation):**
- **Two new scenarios, registry 211 → 213.** `mining.xp.player_placed`: place a stone with a real use-on packet
  (`Actions.useItemOn`), break it with a pickaxe: nothing moves. Then a stone set by the world beside it: Mining
  is paid experience.yml's figure exactly (the control can't pass). `combat.xp.origin.routes`: a natural zombie pays
  Swords (the control breaks here), then one zombie per real route, each struck once and paying nothing: `/summon`
  (dispatched on the server's command source; the scenario world has `allowCommands=false`, and the route under test
  is `SummonCommand`, not the chat packet), a zombie spawn egg used on the floor (a real use-on packet), a dispenser
  holding one, powered by a redstone block. Each found zombie is pinned (no AI, fire resistance, off any jockey,
  snapped to melee reach) and scored by `scoredHit` against `Mobs.originMultiplier` for its route's reason.
- **One stop each.** **F1:** the two scenarios, proven: common ×3 builds (`ScenarioRegistryTest`), probe jars ×9 +
  shapecheck, release jars SHA unchanged (harness-only change), the grid ×21 `--only
  mining.xp.player_placed,combat.xp.origin` (3 scenarios a cell), control ×4 (0 passes), two mutation batches on
  fabric 26.3, and gate 6 run once more on fabric 26.3 at the same SHA: the last run of the gate being replaced.
  **F2:** AGENTS.md (the hard rule, the tooling table, Definition of Done) and the ship gate table name gate 15, then
  gate 6 is retired.
- **Gate 15's release requirement** (what F2 writes): the **whole** registry (no `--only`) on every loader ×
  Minecraft version the release claims, exit 0 on each; the control on one cell per loader, 0 passes each. That is
  ruling session 66's "every cell before a release push" plus session 71's "the full registry is the release proof".
- **Predicted mutations (fabric 26.3, `--only mining.xp.player_placed,combat.xp.origin`, 3 scenarios):**
  - **B1:** (a) `BlockBreakListener`'s `if (handPlaced)` → `if (false && handPlaced)` and (b) `MobOrigins.classify`
    moves `SPAWN_ITEM_USE` to the NATURAL arm → **2 fail / 1 pass**: `mining.xp.player_placed` (the placed stone pays),
    `combat.xp.origin.routes` at the spawn-egg leg; `combat.xp.origin` passes (no egg in it). Tree Feller's own
    placed check is a separate code path, so `woodcutting.tree_feller.player_placed` is not in the filter.
  - **B2:** (c) `classify` moves `DISPENSER` to the NATURAL arm → **1 fail / 2 pass**: `combat.xp.origin.routes` at
    the dispenser leg.
- **F2's deletion set (measured, every reference):** `scripts/gameplay-smoke.sh`, `scripts/gameplay_smoke_scenario.py`;
  `scripts/version-sweep.sh`'s gate 6 step (lines ~73 – 88 and 301 – 320); `ShellCrStripHazardTest`'s
  `gameplay-smoke.sh` case (its other sites stay); comments that name gate 6 as an owner (`boot-check.sh:39`,
  `SkillAvailability.java:202`, `MilestoneAdvancementResourcesTest.java:342`) say gate 15 or name the deleted file as
  history. Each edit is read first; the suite is run after.

**NOT doing in 87.F:** gate 5 (`brew-smoke.sh`, also Fabric only: its fate is not this stop's question); the full
registry ×21 (85.J); any shipped-code change; the Trophy Hunter row in *Deferred* (gate 15's `hunter.trophy_hunter`
covers it since R3; F2 closes the row).

**F1's first chain (0e9a0536f, 16:19 – 17:27):** every prediction held except one, on **every Forge cell (5 of 5)**:
`combat.xp.origin.routes` FAILED at `/summon` (a summoned zombie paid Swords **157.0**, legacy's figure 0.0). Fabric,
Quilt and NeoForge passed it on all 16 of their cells. So the "NOT doing: any shipped-code change" line above is
overridden by a defect, my call: an mcMMO defect found by the new scenario is fixed here, not deferred.

**🔴 D-87F-1 (mcMMO on Forge, every pin): a mob that is created and then loaded from NBT loses its origin mark.**
Read in Forge's own patched source, on all three pins (64.1.5, 65.1.5, 66.1.0): `Entity.load(ValueInput)` runs
`this.persistentData = input.read("ForgeData", ...).orElse(null)` **unconditionally**, and ruling 8 keeps mcMMO's
two markers (`mcmmo:mob_origin`, `mcmmo:bred_by`) in that tag. The stamp happens inside `EntityType.create`, and
`EntityType.create(ValueInput, ...)` / `loadEntityRecursive` call `entity.load(input)` right after. Two vanilla routes
go that way: `SummonCommand` (COMMAND) and **`BaseSpawner.serverTick`** (SPAWNER, `BaseSpawner:139` on 66.1.0).
**So on Forge, a spawner's mobs pay full XP and count toward mob mastery: the anti-farm gate is off for the farm
it exists for.** Spawn eggs and dispensers create without loading (no custom NBT on the egg), so they held.
`combat.xp.origin` missed it because it calls `create(level, reason)` itself; gate 3's Forge probe stamps markers
with `setMobOrigin` directly; gate 6 was Fabric only. **No scenario drove a real spawner, on any loader.**
- **The red test:** `combat.xp.origin.routes` gains a **spawner** leg, run before `/summon`: a spawner block set
  behind the spawn point by `/setblock` (on the server's source), its spawn data's entity tag carrying `Pos` (so the
  zombie lands on the point), `custom_spawn_rules: {}` (the arena is lit), `Delay 0`, a 32000-tick re-arm,
  `MaxNearbyEntities 1`. The mob comes from `BaseSpawner.serverTick`, the real route. Registry stays 213.
  **Predicted before the fix** (`--only combat.xp.origin.routes`, release jars unchanged, probe jars rebuilt):
  fabric 26.3 PASS; forge 26.3 FAIL at **"a spawner"**, Swords 157.0 against 0.0.
- **The fix, my call: Forge-only, at the root cause.** `ForgeEntityLoadMarkersMixin` wraps that one `PUTFIELD` in
  `Entity.load` (`@WrapOperation`, `allow = 1`): mcMMO's two keys the entity held before the load are carried into the
  loaded tag **only where the loaded tag lacks them**, so a saved mob's own `ForgeData` still wins (chunk loads,
  `/data merge`). The merge is a static on `ForgeEntityData` with a JUnit test. **Rejected:** re-stamping in common at
  the `EntityType.create(ValueInput, ...)` returns (it patches two entry points, and any other create-then-load route
  would stay broken on Forge); moving the markers off `persistentData` (a world-data migration, Tier 2, and ruling 8's).
- **Predicted after:** forge 26.3 `combat.xp.origin.routes` PASS (all four routes); the grid ×21 `--only F1` 3 / 3
  every cell; control ×4 0 passes; B1 / B2 as before (the spawner leg passes in both: neither mutation touches
  SPAWNER); **B3, new, on forge 26.3:** the mixin's merge returns the loaded tag unchanged → `combat.xp.origin.routes`
  FAILS at "a spawner", the other two pass. The release jars change (the Forge jar inside each), so F1's SHA is
  re-recorded, not compared with T2's. Gate 2 (`mixin-allow-audit.py --check`) on the Forge pins, and gate 3 with
  the Forge probe on 26.3 (boot 2 re-reads markers through this very `load`).

**F1 RESULT (sessions 100 – 101, HEAD `92e2f9153`, 2026-11-14): every prediction held. F1 is done; no open defect.**
- **Red → green:** before the fix, forge 26.3 `combat.xp.origin.routes` FAILED at "a spawner" (Swords 157.0 against
  0.0), fabric 26.3 PASSED; after it, 3 / 3.
- **Gate 1:** common 26.3 / 26.2 / 26.1.2 = 2,208 / 2,204 / 2,204 tests, 0 failures, 0 stale XML; forge ×3 = 29 each,
  `ForgeEntityLoadMarkersTest` ran on every node. **Gate 2:** `mixin-allow-audit.py --check` PASS on all 11 (fabric ×3,
  neoforge ×3, forge pins 62.0.9 / 63.0.2 / 64.1.5 / 65.1.5 / 66.1.0), the new mixin `allow=1 computed=1` on each
  Forge pin. **Probe jars** 9 fresh, shapecheck 369 mixin classes, 0 bad.
- **Release jars** (they change: the Forge jar inside each): 26.1-26.1.2 `cd98876f…`, 26.2 `f0f80e86…`, 26.3
  `b6b5a734…`. Rebuilt byte-identical after the mutations.
- **Gate 3 on every Forge cell** (`--probe`, two boots, boot 2 re-reads the markers through the patched `load`):
  26.3, 26.2, 26.1, 26.1.1, 26.1.2 exit 0, persistence PASS 13 each. ⚠️ The first attempt failed the YAML guard on the
  four cells whose config dated 2026-10-31: boot 1 ran the §87.C6c-2 / C7 `MovedPath` migrations (`potions.yml`
  TALL_GRASS → FERN, Wind Charging's `OF_`) once, as designed; the re-run was byte-identical. Measured: every
  `run/real` server cell older than 2026-11-10 still holds `TALL_GRASS` ×2, every migrated one 0. Not a defect.
- **The grid ×21** `--only mining.xp.player_placed,combat.xp.origin`: 3 / 3 on every cell (Fabric ×6 incl. the 0.19.4
  floor, Quilt ×5, NeoForge ×5, Forge ×5), 18:44 – 19:11. **Control ×4** (fabric / quilt / neoforge / forge 26.3):
  0 passes each.
- **Mutations:** B1 (fabric 26.3) 2 fail / 1 pass: `mining.xp.player_placed` (placed stone paid 15.0) and the
  spawn-egg leg. B2 1 / 2: the dispenser leg. **B3 (forge 26.3) 1 / 2: the spawner leg** (Swords 157.0). All as
  predicted. ⚠️ The restore build after B3 failed (VS Code's Pylance held the release jars open), which left the
  mutant on disk until it was rebuilt; the owner chose `python.analysis.exclude` for `build/`, `run/`, `.gradle/`
  in the gitignored `.vscode/settings.json`.
- **Gate 6, its last run** (fabric 26.3, the 26.3 release jar above, HEAD `92e2f9153`): self-test 24 / 0, run 36
  passed / 0 failed / 0 inconclusive, control 0 passed (held). Its four unique checks now live in gate 15.
- ✅ **F2** done, session 102 (RESULT below): AGENTS.md and the ship gate table name gate 15; gate 6 deleted.

**F2 plan, re-measured (session 102, HEAD `d9ba29fa2`).** F1 was accepted ("continue with the project").
- ⚠️ **The deletion set above was short by ten sites.** A grep for `gameplay-smoke|gameplay_smoke|gate 6` outside the
  archives and the two files also finds: `ProbeRun.java` (class doc, and two **emitted** strings: the verdict's
  `scope:` and `not covered:` lines say the Fabric forwards are "gate 6's"), `McMMOFabricServerProbe.java`,
  `McMMOForwardProbe.java`, `McMMOForgeForwardProbe.java`, `neoforge/build.gradle`, `forge/build.gradle` ("gate 6's
  stand-in"), `lib/server-log.sh`, `dev-server-smoke.sh`, `gradle.properties` (an open 85.F row about gate 6's copy of
  the Fabric installer version), `boot-check.sh:1020`, `brew-smoke.sh` (×3, present tense "sibling harnesses"). Nothing
  parses the probe's scope text (`boot-check.sh:1266` only echoes it). Dated measurements that name the file
  (`boot-check.sh:107`, `brew-smoke.sh:138`) are history and stay.
- ⚠️ **Gate 6 had two checks outside its 13 phases**, which 87.F's count missed: (a) `/mcstats` levels equal the saved
  profile's; (b) each `Version support: <SKILL> is available|disabled` boot line agrees with `/mcstats`'s listing.
  **My call: neither is ported.** (a) gate 14 already reads a Mining level back from the save after leaving a world,
  and renders `/mcstats mining` both enabled and disabled, on every loader. (b) every `mc/26.x` version has spears and
  maces, so gate 6 only ever saw "available" here; gate 15's `spears.*` / `maces.*` scenarios fail on a cell whose
  probe wrongly said "disabled", on 21 cells against gate 6's one, and `SkillAvailabilityRegistryTest` checks the probe
  against each node's real registry. The "disabled" direction is unreachable until a version without them joins.
- 🔑 **A trap the deletion opens:** `version-sweep.sh --gates 6` (or any unknown number) would then run nothing and
  print "✅ every requested gate passed". It gains a refusal (exit 2, naming gate 15 for 6) with self-test cases, and
  loses `control_label` / `control_wanted` (gate 6's inverted control, nothing else uses them).
- `ShellCrStripHazardTest`'s reach check names two scripts carrying the immune CR strip; `gameplay-smoke.sh` is replaced
  by `dev-server-smoke.sh`, which carries it too (measured), so the check still names two real sites.
- `SkillAvailability.java` is shipped code: its comment keeps its line count, so the release jars' SHA must not move.
- **Proof:** `version-sweep.sh --self-test` (20 before; after = 20 − 6 control cases + the refusal cases);
  `ShellCrStripHazardTest` red with the file deleted and the test unchanged, green after; common ×3 build (gate 1;
  2,208 / 2,204 / 2,204); release jars ×3 SHA unchanged against F1's; probe jars rebuild (ProbeRun's strings).
- **Rollback:** `git checkout d9ba29fa2 -- scripts/gameplay-smoke.sh scripts/gameplay_smoke_scenario.py
  scripts/version-sweep.sh`, then revert F2's commit for the docs.

**F2 RESULT (session 102, parent `d9ba29fa2`, 2026-11-14): done. §87 is done.**
- **Deleted:** `scripts/gameplay-smoke.sh`, `scripts/gameplay_smoke_scenario.py` (`git rm`; both clean at the parent).
  Every live reference re-pointed to gate 15 or kept as dated history; README and `wiki/` hold none (caveat pass).
  `gradle.properties`' "brew-smoke.sh and gameplay-smoke.sh still carry their own copy" line removed: brew-smoke has
  read the pin since 85.H M22a, so it was half stale before F2.
- **AGENTS.md:** the non-negotiable, the hard rule (new step 3: the whole registry ×every loader × version, `--control`
  on one cell per loader, `--only` never a release), the tooling table (gate 15's row replaces gameplay-smoke's;
  boot-check's "gate 6's" → gate 15's), Definition of Done. **Ship gate table:** 6 🪦 retired, 15 added, gates 3 / 14 /
  15 mandatory. Open rows: §87 closed, "gate 6 has no NeoForge / Forge form" closed, the Fabric-forwards gap line
  removed; *Deferred*: the Trophy Hunter row removed (`hunter.trophy_hunter`, since R3).
- **`version-sweep.sh`:** gates 3 and 5 only; `check_gates` refuses 6, an unknown gate, an empty list and commas only
  (exit 2). Self-test 20 → **21 / 0** (−3 `control_label`, −3 `control_wanted`, +7 `check_gates`). Mutant accepting 6:
  **2 fail** (the "6" and "3,6" cases). Live: `--gates 6` and `--gates ""` exit 2 with the message.
- **`ShellCrStripHazardTest`:** red with the file deleted and the test unchanged (`theScanReachesTheRealScripts`, found
  the strip in `[dev-server-smoke.sh, gen-milestone-advancements.sh]`), green after naming `dev-server-smoke.sh`.
- **Self-tests of the edited scripts:** boot-check 143 / 0, brew-smoke 29 / 0, dev-server-smoke 88 / 0.
- **Gate 1:** common 26.3 / 26.2 / 26.1.2 = 2,208 / 2,204 / 2,204, 0 failures, 0 stale XML (equal to F1's, same
  nodes); fabric / neoforge / forge 26.3 = 54 / 18 / 29, 0 failures. **Release jars ×3 SHA == F1's** (`cd98876f…`,
  `f0f80e86…`, `b6b5a734…`): no shipped byte moved. **Probe jars** ×9 fresh, shapecheck 369 mixin classes 0 bad, and
  every one carries the new `gate 15's on this loader` scope text.
- **Not run, stated:** gates 3 / 14 / 15 in game. F2 changed no shipped byte, and the probe-jar change is two verdict
  strings that `boot-check.sh` only echoes; 85.J's release proof runs all three on the final bytes.
- ⬜ **NEXT: 85.J** (release plumbing), owner's go.

### 87.C – 87.E — the scenario table (each row = scenario id → action → asserts; must-not-move skill in brackets)

Entries marked ⚠️ have a measurement left for their milestone, named in the row.

| skill | main XP path (87.C) | super ability (87.D) |
|---|---|---|
| Mining | break stone, pickaxe [Woodcutting] | Super Breaker (87.B); Blast Mining: TNT detonated by a readied player, ore drops + XP ⚠️ which hook attributes the explosion |
| Woodcutting | break a log, axe [Mining] | Tree Feller: a 5-log tree falls, all logs drop |
| Excavation | break dirt, shovel [Mining] | Giga Drill Breaker |
| Herbalism | break mature wheat (age 7), and that age 0 gives none [Mining] | Green Terra: cobble → mossy on use |
| Swords / Axes / Unarmed / Maces / Spears | attack a zombie with the weapon; XP per hit (memory *combat-xp-model*) [each other] | Serrated Strikes / Skull Splitter / Berserk: area damage to a second zombie. Maces' / Spears': placeholders, §88.E (D-M1) |
| Archery / Crossbows | bow drawn the real number of ticks and released / crossbow loaded + fired, at a zombie [Swords] | Explosive Shot / Super Shotgun: placeholders, §88.E (D-M1) |
| Tridents | thrown trident hits a zombie [Swords] | Tridents': placeholder, §88.E (D-M1) |
| Taming | tame a wolf with bones (interact packet) [Husbandry] | — (Call of the Wild is a sub-skill, 87.E) |
| Husbandry | breed two cows (two interact packets), shear a sheep [Taming] | Herdsman's Call |
| Fishing | cast, wait for the bite, reel in ⚠️ the wait: Master Angler's mixin shortens it; measure the real wait at 87.C [Mining] | — |
| Repair | damaged iron pickaxe + iron ingot on mcMMO's repair anvil (use-on) [Salvage] | — |
| Salvage (child) | an item on the salvage anvil: materials back, parents' levels unchanged | — |
| Smelting (child) | smelt ore in a furnace the player loaded; take the result (container click) | — |
| Cooking | cook beef in a furnace the player loaded; take it | — |
| Alchemy | brew in a stand the player loaded (~400 ticks) | — |
| Hunter | kill a zombie (death forward) [Swords' XP is the hit's, Hunter's the kill's] | — |
| Stealth | sneak N ticks (command packet) | Smoke Bomb |
| Unarmored | take a hit with no armour | — |
| Flying | glide with an elytra ⚠️ the client has to fly: measure how far a scripted glide gets at 87.C | Second Wind (Flying's) |
| Parkour / Swimming | the movement each pays for (`MovementManager`) ⚠️ which movement the client can script reliably | Second Wind (Parkour's / Swimming's) |

That covers all 26 skills and the 11 super abilities with behaviour (Second Wind is one ability reached through three
sub-skills; the other five are placeholders, ruling 12 → §88.E). **87.E (sub-skills, 111):** first those behind a mixin or a loader
difference (fishing wait, furnace / smelt, shears, explosions, growth, hunger, egg hatch, horse breeding, bow shot,
lava), then the chance sub-skills (ON + OFF each), then passives (Fleet Footed speed, Iron Skin damage reduction, …)
asserted from the attribute / damage number. 87.E starts with a list of all 111, each marked *scenario*, *covered by
<scenario>*, or *not testable in game, because …*, and no sub-skill leaves §87 unmarked.

**NOT doing in §87:** gameplay changes (a failing scenario is a bug report, fixed under its own row); client-side
rendering checks beyond what gate 14 already asserts; the frozen bands.
**Risks:** a direct server-method call can skip a loader event that only a packet fires (87.A measures this per path,
not argued); a 21-cell × ~60-scenario run is long, so the suite must report per-scenario timing and stay one world per
cell.

---

## §90 — 2.0's clean break (ruling 40) and the comment-keeping writer (ruling 10) — ✅ DONE (session 105, local commits)

**Why now:** ruling 10 (session 79) put the comment fix "after §87, before 85.J", and §87 is done. Ruling 40 changes
the ground under it: three of the four `save()` call sites exist only to migrate 1.x files. So the clean break goes
first and the writer last, which leaves the writer the least code to cover. Tier 2: it moves player data on disk and
deletes migration code.

**Measured (session 103, 2026-11-15), before any edit:**
- 🔴 **Worse than the Open row says.** `ConfigLoader.initConfig` writes a **fresh** file through
  `defaultConfig.save()` too, so a new install's `config.yml` has **0 comment lines**. The shipped file has 237
  (`build/boot-check/26.3/config/mcmmo/config.yml` against `common/src/main/resources/config.yml`). The 12 shipped
  files hold ~1,700 comment lines at a 4-space indent; every file a player has was written at 2 spaces with none.
- 🔴 **Player profiles** (`<world>/mcmmo/players/<uuid>.yml`, `FlatFileProfileStore:320`) go through the same in-place
  `save()`, so a crash mid-write truncates a player's progress. `RankConfig:199` too.
- ✅ **snakeyaml 2.3 keeps comments at the node level.** Spike (session-103 scratchpad `spike/Spike.java`): compose with
  `LoaderOptions.setProcessComments(true)` + serialize at indent 4 / indicator 4, then trim whitespace-only lines.
  **All 12 shipped files keep every comment with the data unchanged** (`Yaml.load` equal). Differing lines per file: 0
  – 15, every one a comment re-indented to the following key's level. No block scalars in any shipped file.
- Where the 1.x data lives: configs `<configDir>/mcmmo/` (global; `settings.toml` is in there and registers at mod
  init, `McMMOMod:202`); profiles + `placed_blocks.dat` `<world>/mcmmo/` (per world, bound at server start,
  `McMMOMod:313`).
- Live 1.x-compat code: `ConfigRetunes` (whole), `SkillRenames` (moved paths, legacy sections / paths / enum names),
  `ConfigLoader` (`applyRetunedDefaults`, `migrateMovedPaths`, `warnOnRenamed*`), `FlatFileProfileStore`
  (`savedKeyFor`, the re-save of a migrated profile), `McMMOSettingsSpec` (the seed: `markFresh`, `ensureSeeded`,
  `seedValue`, and its three loader-client callers), `AdvancedConfig:873`. Every other "legacy" / "migration" hit is
  a comment about the Bukkit plugin, not 1.x data.
- Tests that exercise it: whole files `SkillRenamesTest` (5), `NoRetuneTargetsMovedKeyTest` (2), `SettingsSeedTest`
  (8). Methods inside `ConfigLoaderTest`, `FlatFileProfileStoreTest`, `GeneralConfigTest`, `ExperienceConfigTest`,
  `PetFollowTeleportTest`, `HusbandryManagerTest`: the exact list is read at 90.B.
- The repo is **public**, so standard GitHub runners cost no minutes. **R2 (CI time) closes** on that.

### 90.A — the data-format fence (1.x data is set aside, never read, never deleted)

A **data root** is `<configDir>/mcmmo/` or `<world>/mcmmo/`. 2.0 marks each root it owns with a file
`mcmmo-format.txt` holding `2`.

| root state at startup | action |
|---|---|
| absent, or an empty directory | create it, write the marker |
| holds the marker with `2` | nothing |
| holds anything, **no marker** (= 1.x data) | **move the whole root** to a sibling `mcmmo-1.x-backup` (`-2`, `-3` … if taken; refuse past 99), then create it fresh with the marker |
| holds the marker with another value (a newer mcMMO) | **refuse**: mcMMO does not start; nothing moved, nothing written |
| the move fails (a locked file) | **refuse**: same. ERROR names both paths and the manual fix |

- **Where:** the config fence runs at mod init **before** `settings.toml` registers (`McMMOMod:202`), so no loader
  opens a 1.x file first. The world fence runs in `onServerStarting` **before** the profile store and
  `placed_blocks.dat` bind. One class in `common`, `config/DataFormatFence`, with the mover injected so the failure
  path is testable.
- **Guards:** move, never delete; never overwrite an existing backup; the root and the backup are asserted to be
  direct children of the intended parent (a root that resolves to the parent itself, or to a drive root, is refused);
  fail closed. A WARN before the move (what, where to, how many files) and an INFO after it (the backup path, and how
  to go back: rename it to `mcmmo` and use a 1.5.2 jar). There is no dry-run flag, because this is not a tool someone
  runs. The guards are the move-not-delete and the refusals.
- **Tests, each seen red by mutation:** 1.x root moved, backup byte-identical, fresh root marked; a marked root left
  alone across two starts (gate 3's boot 2 depends on this); a taken backup name goes to `-2` with the first backup
  untouched; an injected move failure moves nothing, writes nothing, and refuses; an unknown marker refuses; an
  absent root just gets marked; a root outside its parent refuses.
- **What the clean break does not touch:** mcMMO's marks inside the world's own NBT (mob origin markers, the
  attachments). Nothing promises they carry over, but nothing strips them either. `placed_blocks.dat` moves with
  `<world>/mcmmo/`, so blocks placed under 1.x count as natural under 2.0. That is accepted under ruling 40, and the
  release notes say so.
- **RESULT (session 103, 2026-11-15): ✅ 90.A done.** `config/DataFormatFence` + `DataFormatFenceTest` (12). The config
  fence runs in `McMMOMod.init` before `settings.toml` registers, and a refusal throws, which stops mod init. The world
  fence runs first in `onServerStarting`: a refusal leaves mcMMO inactive in that world and tells the joining player
  in chat. The profile store is now unbound at every start, so a refused world can't inherit the last world's store.
  `dev-server-smoke.sh`'s `@settings` refuses (2) a run dir holding unmarked 1.x data, because the check would
  silently run on the defaults, and marks a folder it creates (self-test 90/90; the refusal mutant goes red).
  **Mutations 6/6 red**, each caught by its own test: the post-move check, reusing a taken backup name, the marker
  written before the move, any marker accepted, no file-root check, no marker after the move. ⚠️ The first batch
  "passed" all six: the runner hit WSL's `bash` and read a stale XML (gotchas 2026-11-15).
  **Gate 1** exit 0: common 26.3 / 26.2 / 26.1.2 = **2220 / 2216 / 2216** (= session 102's 2208 / 2204 / 2204 + 12),
  fabric / neoforge / forge 26.3 = 54 / 18 / 29 (unchanged), 0 failures, 0 stale XML. Gate 2 not run: no mixin
  changed. **Dev-server smoke** Fabric 26.3 exit 0, on the run dir's REAL 1.x roots: `config/mcmmo` (17 files) and
  `world/mcmmo` were each moved to `*-1.x-backup`, **byte-identical by SHA-256**, and the fresh roots are marked `2`.
  The new `config.yml` is still the comment-free re-dump (410 lines); 90.C fixes that. Gates 3 + 14 are deferred to
  §90's end, as planned.

### 90.B — delete the 1.x migration code

The code listed under *Measured*, its resource stamps (`Config_Version`), and the comments that cite it. 🔴 **Deleting
a test is an AGENTS absolute stop:** the exact files and methods are quoted to the owner at this stop and deleted only
on an explicit yes. A test that also covers 2.0 behaviour is cut down to that part, not deleted. Restore point: 90.B's
parent commit, named in its RESULT. The caveat pass greps the wiki for the symptom ("migrated", "renamed",
"Config_Version", "your old config").

**Owner yes (session 104, 2026-11-15), to this exact list.** Restore point `3821f49a7`. Session 103's count
("ConfigLoaderTest 7") was low: it counted code lines naming the classes, not the moved-path / retune tests that run
through `TestConfig`.
- **Whole files (15):** `SkillRenamesTest` (5), `NoRetuneTargetsMovedKeyTest` (2), `SettingsSeedTest` (8).
- **Methods (34):** `ConfigLoaderTest` 23 of 26 (`anAcrobaticsSectionIsDetected…` through `neverInventsAKey…`; kept:
  `writesDefaultsToDiskWhenUserFileMissing`, `backfillsKeysMissingFromUserFile`,
  `preservesExistingUserValuesWithoutRewriteWhenComplete`); `GeneralConfigTest` 2 (pet radius migration);
  `ExperienceConfigTest` 4 (sneak baseline migration ×3, `aFreshExperienceConfigIsStamped…`); `FlatFileProfileStoreTest`
  4 (`savedKeyFor`); `SettingsRegistrationTest.anExistingFileIsNotFresh`.
- **Cut down (5):** `PetFollowTeleportTest.everyPlaceThePetRadiusDefaultIsWrittenDownAgrees` (retune half),
  `HusbandryManagerTest.theRadiusIsTheOnlyBoundOnTheSpread` (`SkillRenames` assertion), `SettingsRegistrationTest`'s
  other two freshness tests (`isFresh` lines), `FlatFileProfileStoreTest.agilityProgressIsNotMigrated…` (ACROBATICS
  legacy-key half; the unknown-key half stays).
- **My call, owner agreed:** `ConfigRetunes` goes whole with every `Config_Version` stamp; a 2.x default change that
  needs it restores it from `3821f49a7`.
- **Second owner yes (session 104), after gate 1 found them:** `PotionConfigTest.aFileWrittenBeforeTheFernFix…` and
  `…WindChargingFixMovesItsSection`. They reach the deleted table through a pre-fix `potions.yml` on disk and never
  name it, so no symbol grep lists them (gotchas 2026-11-15). The census was the red suite on every node and loader,
  run with `--continue`: these two, on all three common nodes, and nothing else.
- **RESULT (session 104, 2026-11-15): ✅ 90.B done.** Restore point `3821f49a7` (`git checkout 3821f49a7 -- <path>`).
  Deleted `ConfigRetunes`, `SkillRenames`, `ConfigLoader`'s retune / moved-path / renamed-section code,
  `FlatFileProfileStore.savedKeyFor` and its re-save, and `McMMOSettingsSpec`'s seed with its four callers
  (`ConfigBootstrap` + the Fabric / NeoForge / Forge client entry points). Comments that cited them now state the 2.0
  fact: a changed shipped default reaches only a new file, and renaming a `PrimarySkillType` constant loses progress
  unless a migration comes with it. **Caveat pass** (grep for "migrat", "renamed", "Config_Version", "retune"):
  Configuration (retune section and "Renamed and moved sections" → "Configs from mcMMO 1.x"), Installation (new "From
  mcMMO 1.x to 2.0 — a clean break": what moves where, how to go back, the refusals), Troubleshooting, Movement-Skills,
  Stealth, Building-from-Source, README. ⚠️ Building-from-Source's ask for bug reports had been satisfying
  `ModContactLinksTest` only through the deleted SkillRenames line ("…instead of a bug report"); its real request now
  says "File bug reports as [Issues]…". **Gate 1** exit 0, every XML fresh: common 26.3 / 26.2 / 26.1.2 =
  **2163 / 2159 / 2159** (= 2220 / 2216 / 2216 − 57, the count predicted from the old XML), fabric / neoforge / forge
  26.3 = 54 / 18 / 29. **Dev-server smoke** Fabric 26.3 on the marked 2.0 roots: boot, settings-off, settings-on all
  exit 0 (PROVEN; the YAML untouched, settings.toml put back byte-equal). Gate 2 not run: no mixin changed. No new
  behaviour test: the deleted code had no 2.0 input to act on, and 90.A's fence tests are what hold "no 1.x data is
  read".

### 90.C — the writer (ruling 10)

- **A fresh file is the shipped resource, byte for byte**: copied from the jar, not re-dumped.
- **Saving an existing file keeps its comments.** `YamlConfiguration` holds the comment-bearing node tree it loaded.
  `save` represents the current data, copies each key's comments from that tree, and takes a back-filled key's
  comments from the defaults' tree, so a new option arrives documented. The indent comes from the loaded file.
- **Every save writes a temp file in the same directory, then moves it over the target**
  (`ATOMIC_MOVE` + `REPLACE_EXISTING`). On failure the temp is removed, the original is untouched, and the
  `IOException` reaches the caller, which already logs. This covers configs, `RankConfig` and player profiles.
- **Tests:** every shipped file's fresh write is byte-equal to the resource; every shipped file's round trip keeps every
  comment line (the multiset of trimmed comment text) and its data; a back-filled key carries the default's comment;
  a player's own comment survives; an injected write failure leaves the original byte-identical with no temp left
  behind, for a config and for a profile. Mutations: drop the comment transfer, write in place.
- **RESULT (session 105, 2026-11-15): ✅ 90.C done, `0338d6474`.** Restore point `2b925f02a`. `config/AtomicWrite`
  (temp in the target's directory, **forced to disk**, then `ATOMIC_MOVE`; the force is new over session 104's draft,
  because without it a power cut after the rename can leave an empty file). `YamlConfiguration` keeps the composed
  comment tree and its indent; `save(file, fallback)` transfers key and value comments, keeps inline lists inline.
  `ConfigLoader`: a missing file is the jar resource's bytes; a back-fill saves with the defaults as comment fallback;
  `RankConfig`'s reset the same; `FlatFileProfileStore` saves through `AtomicWrite` (a package-private ctor takes the
  mover). `PlacedBlockStore` already had its own temp + move and is unchanged. **Tests:** `ConfigWriterTest` 9 (every
  shipped file's fresh write byte-equal, all 12 round-trips keep every comment, the data and the indent; back-fill
  comment; player comment kept; deleted comment stays deleted; move failure and write failure leave the file
  byte-identical with no temp; success leaves only the target; a whitespace-only line in a multi-line value survives)
  + `FlatFileProfileStoreTest` 1 (a failed save leaves the previous profile whole). **Mutations 9/9 red**: drop the
  transfer, write in place, keep the temp, re-dump a fresh file, back-fill without the fallback, value-node and
  key-node fallback preference (the first key-node mutant was mis-scoped and stayed green; gotchas 2026-11-15), the
  profile ignoring the mover, a fixed indent. The force has no test (it takes a power cut); code review only.
  **Gate 2** PASS. **Gate 1** exit 0, totals now ENFORCED by the chain (session 104's chain declared them and never
  compared): common 26.3 / 26.2 / 26.1.2 = **2173 / 2169 / 2169** (= 2163 / 2159 / 2159 + 10), fabric / neoforge /
  forge 26.3 = **54 / 18 / 29**, 0 stale XML. **Dev-server smoke** Fabric 26.3 on a PLANTED 1.x config root (the
  2.0 root with its marker removed; a hash-checked copy kept): exit 0, 8 / 8 `@expect` (the move, `-1.x-backup-2`, the
  way back, "writing the shipped file"); the backup byte-identical (14 files); **all 11 written configs byte-equal to
  the jar's** (`hidden.yml` is jar-only by design); `config.yml` 237 comment lines where the old re-dump had 0; 0
  ERROR. settings-off / settings-on exit 0, the YAML still byte-equal after. Wiki: Configuration's "one thing to know
  first" says a regenerated file has its comments and a save keeps yours; the caveat grep found no stale warning.
- **§90 closing proof (session 105): gates 3 + 14 on one cell per loader, 26.3**, release jars rebuilt at `0338d6474`.
  Run 1: every cell exit 1, **only** the YAML-unchanged guard, as planned: 77 / 77 FAIL lines are a pre-2.0 file
  replaced by the shipped bytes (each new hash == the resource's), nothing else. Guard not edited. **Run 2, all exit
  0:** fabric (Loader 0.19.5), quilt (0.30.2), neoforge (26.3.0.99), forge (66.1.0): gate 3 PASS with persistence PASS
  13 on both boots and 0 ERROR lines; gate 14 PASSED (real client, new world). Self-tests exit 0. A real client's
  `config.yml` (fabric, forge) is the shipped file with 237 comment lines. NOT the release proof (that is 85.J's).

**Proof for §90 (not the release proof):** gate 2; gate 1 on common × 3 nodes and each loader's 26.3 node;
`dev-server-smoke.sh` on Fabric 26.3 with a planted 1.x config root (`@expect` the move line, the backup, and a
fresh `config.yml` with comments); gates 3 + 14 on one cell per loader. ⚠️ The first gate 3 / 14 run on a reused
cell moves that cell's 1.x root aside and trips the YAML-unchanged guard once. That is expected; re-run, and never
edit the guard to allow it.

**NOT doing in §90:** removing the YAML rows that `settings.toml` overrides (a candidate for later, not this
section's work); touching world NBT; any frozen band; the release.

### The road to 2.0 (ruling 39; the order is my call, with the reason given)

1. ✅ **§90**: 90.A → stop → 90.B (with the test list for the owner) → stop → 90.C → stop. Done session 105.
2. **§88**: 88.B (✅ session 106), 88.A (✅ session 107), 88.D (✅ session 108), then 88.C and 88.E, each opening
   with its own Tier 2 design stop.
3. **The open rows I can close:** the comment pass; re-check the pre-release pins; decide gates 4 / 12 (re-plumb per
   node, or retire with a reason); re-check the Forge mooshroom shears patch; the stated coverage gaps, each closed or
   given a written disposition (respawn on NeoForge / Forge gets a gate 15 death scenario); the `Backport-of:`
   trailer row (closed as not applicable: frozen history is never rewritten).
4. **Owner-only rows, which block the release under ruling 39:** the live play-test, and filing the Forge upstream
   report.
5. **85.J release:** CTCL's `release.py` + `ci.yml`, `mod_version=2.0.0`, tag `v2.0.0+26.1-26.3`, release notes that
   lead with the clean break, and the jar-name docs (moved up from 85.M, because they must be true on release day).
   Then the full release proof (gates 3, 14, 15 on every loader × version, plus control), recorded here. **Push on
   the owner's go only.**
6. **85.K, 85.L, 85.M** after the release is published and read back, as planned.

---

## §88 — owner feature requests (session 77, 2026-11-10) — 🔄 IN PROGRESS (88.B done session 106, 88.A session 107, 88.D session 108, 88.E designs approved session 109, E.1 – E.5 done sessions 109 – 113; 88.C design stop session 114); before 85.J under ruling 39 (§90's road)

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

| # | request (owner's words, condensed) | what exists today (measured 2026-11-10) | open at its stop |
|---|---|---|---|
| 88.A | **`/mining`, `/woodcutting`, … beside `/mcstats mining`**, so players who know the server plugin need not relearn commands | `mc/commands/McMMOCommands` registers `mcmmo`, `mcstats`, `mcability`, `mcrefresh`, `addlevels`, `addxp`. Legacy had one command per skill (`legacy/…/commands/skills/*Command.java`) | one alias per skill (26 incl. children) to the same handler as `/mcstats <skill>`; a name another mod already registers (collision rule: skip + log, never override); disabled / version-gated skills (Spears) answer as `/mcstats` does; the renamed skills (memory *skill-renames*) get the legacy spelling too or not; `wiki/Commands.md` |
| 88.B | **child skills (Salvage, Smelting) missing from the `/mcstats` list** | the list loops `SkillTools.NON_CHILD_SKILLS` (`McMMOCommands.java:212`); `/mcstats salvage` works (per-skill renderer handles children, `SkillStatsRenderer.java:118`) | show children with their level marked as derived from the parents (no XP bar: a child has no XP of its own); whether the power level counts them (legacy: no); a test over the rendered list against `PrimarySkillType.values()` |
| 88.C | **modded items and blocks**: sensible defaults for mods nobody configured, and a simple file a mod author ships in their own mod that mcMMO picks up, so their ores / weapons get real XP values | the YAML configs key on registry ids and `platform/Materials` already accepts a namespaced id; nothing reads another mod's file, and nothing gives an unconfigured modded block or item any value. Legacy had per-mod configs (`mods/*.yml`, `datatypes/mods/CustomTool`) edited by the server owner, not shipped by the mod | **Tier 2** (a new data format other mods depend on). Candidate shape, to be decided with the owner: a **data-pack path** (`data/<namespace>/mcmmo/…json`) a mod ships as a plain resource, read on every loader by a reload listener, no compile dependency on mcMMO; precedence user config > mod's file > defaults. Defaults from **tags** (`c:ores`, `minecraft:logs`, `minecraft:mineable/*`, `c:tools/*`, the weapon tags) and from item components (tool, weapon damage). Scope: which tables (XP per skill, bonus drops, repair / salvage, alchemy ingredients, fishing loot?); a published schema + example page for mod authors; a validator that logs every rejected entry (never silent) |
| 88.D | **a detailed description for every sub-skill**: `/mcstats mining blast-mining` and `/mining blast-mining` | every sub-skill has `<Skill>.SubSkill.<Name>.Name` / `.Description` / `.Stat` locale keys (126 `Description` lines in `locale_en_US.properties`); legacy had `/mmoinfo <subskill>` (`MmoInfoCommand`, `Commands.MmoInfo.*` keys, 9 kept) | the token spelling (`blast-mining` from `BLAST_MINING`, tab-completion per skill); content per sub-skill: description, rank ladder and the player's rank, the current chance / value from `advanced.yml`, what unlocks next; **all 111** (`SubSkillType`), with a test that every one renders non-empty and the version-gated ones say why they are off |
| 88.E | **design and implement the five placeholder super abilities** (owner ruling 12, session 80, 2026-11-11; asked during 87.D with "assert inert" recommended): Explosive Shot (Archery), Super Shotgun (Crossbows), Tridents', Maces', Spears' | registered `SuperAbilityType` constants with no behaviour, no `SubSkillType`, no rank ladder, no config, no `/mcstats` line; upstream never shipped any (87.D D-M1; `PlaceholderSuperAbilityTest` pins the set; wiki Super-Abilities "Not implemented") | **Tier 2**, a design stop first: what each does (no upstream design exists to port), the ready gesture per weapon (a bow / crossbow / trident right-click is already the weapon's own use), unlock ranks, cooldown + `Max_Seconds` keys, locale, `/mcstats` + plaques, Spears' version gate; then one gate 15 scenario per ability (as 87.D); `PlaceholderSuperAbilityTest` shrinks deliberately; the wiki's "Not implemented" sections |

### 88.B — child skills in the `/mcstats` list (session 106, Tier 1) — ✅ DONE (local commit)

**Restore point:** `754a61c01`. Undo while unpushed: `git revert` the 88.B commit (new files + small edits only).

**Measured:** `McMMOCommands.stats` loops `SkillTools.NON_CHILD_SKILLS`, so Salvage and Smelting never appear;
`/mcstats salvage` works. A child's level is the mean of its parents' (capped) levels (`PlayerProfile.getChildSkillLevel`)
and its XP reads 0 (`getSkillXpLevel`). The power level sums `NON_CHILD_SKILLS` only. `PrimarySkillType` is declared
alphabetically, so Salvage / Smelting fall between Repair and Spears.

**Decisions (mine, owner delegated technical calls, session 106):**
1. One alphabetical list in `PrimarySkillType.values()` order; children in place, not a separate section.
2. A child's line is `<Name>: Lv.N (child of <Parent> + <Parent>)`, no XP figures (it has none; `0/0 XP` would read as
   broken). Parents named from `SkillTools.getChildSkillParents`, never re-listed.
3. Power level unchanged: children are not counted (legacy; counting them double-counts the parents). Pinned by a test.
4. A child is shown or hidden by its own `SkillGating.isSkillEnabled`, exactly as `/mcstats salvage` answers.
5. The list moves out of `McMMOCommands` into a Minecraft-free `commands/skills/SkillListRenderer` (§-coded lines,
   like `SkillStatsRenderer`), so it is unit-testable with a mocked player.

**Proof:** `SkillListRendererTest`: every `PrimarySkillType` enabled here is listed exactly once (walks `values()`, so a
new child cannot go missing silently); children carry no XP figure and name their parents; a disabled child is not
listed; the power line equals the sum over non-children. Mutation: restore the `NON_CHILD_SKILLS` loop -> red. In
game: gate 14's `ClientSmoke` also runs bare `/mcstats` in world 1 and requires a Salvage and a Smelting line.
Gate 1 (common ×3 exact totals + loaders 26.3), gate 14 one cell per loader. `wiki/Commands.md` + caveat grep.

**NOT doing:** per-skill commands (88.A), a child XP bar, any change to the power level or the per-skill screen.

- **RESULT (session 106, 2026-11-15): done.** In game (Forge 26.3, gate 14's log): `SALVAGE: Lv.0 (child of REPAIR +
  FISHING)`, `SMELTING: Lv.3 (child of MINING + REPAIR)` with Mining 7, `Power Level: 7`; 29 lines, all 26 skills.
  - `SkillListRendererTest` 5/5. Mutations 4/4 red (scratchpad `mut88b/mut.py`): M1 list loops `NON_CHILD_SKILLS`
    (3 fail), M2 child line takes the XP branch, M3 gating check dropped, M4 power level counts children.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2178 / 2174 / 2174** (90.C's 2173 / 2169 / 2169 + 5), loaders
    26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) on the rebuilt release jar + probes, exit **0** on Fabric 0.19.5, Quilt 0.30.2,
    NeoForge 26.3.0.99, Forge 66.1.0 (Minecraft 26.3); each PASS line says "/mcstats listed every child skill".
  - Gate 14's new check, mutated: a Fabric 26.3 jar built with M1 -> gate 14 exit **1**, `FAIL: STATS (world 1): /mcstats
    does not list the child skill SALVAGE`. Source restored (hash-checked), node jar rebuilt.
  - Not run, stated: gate 3 (no server boot path changed) and gate 15 (no gameplay changed); the 26.1.x / 26.2 cells of
    gate 14 (the release proof runs every cell). Docs: wiki Commands + Skills (the power-level sentence was wrong for the
    two children since they existed), README.

### 88.A — `/mining`, `/woodcutting`, … beside `/mcstats <skill>` (session 107, Tier 1) — ✅ DONE (local commit)

**Restore point:** `6578b80f3`. Undo while unpushed: `git revert` the 88.A commit (edits + one new locale key).

**Measured:** `/mcstats <skill>` runs `statsForSkill(source, token)` (retired table first, then `matchSkill`, then the
disabled answer, then `SkillStatsRenderer`), with a `keep` sub-literal (GitHub #17.1). `matchSkill` matches enum names
only. Each loader's command hook (`FabricLoaderEvents:107`, `NeoForgeLoaderEvents:237`, `ForgeLoaderEvents:216`) hands
`registerAll` the server dispatcher after vanilla has registered. Legacy's per-skill commands
(`legacy/…/commands/skills/*Command.java`): Acrobatics, Alchemy, Archery, Axes, Crossbows, Excavation, Fishing,
Herbalism, Maces, Mining, Repair, Salvage, Smelting, Spears, Swords, Taming, Tridents, Unarmed, Woodcutting. The one
legacy name with no live skill is **Acrobatics** (→ Agility → retired 2026-08-17 into Parkour / Swimming / Flying).
`McMMOCommandsTest#everyRegisteredCommandIsAccountedFor` fails on any command not in `commandGating()`.

**Decisions (mine, owner delegated technical calls, session 107):**
1. **One command per `PrimarySkillType.values()`** (26, children included), named `skill.name().toLowerCase(ROOT)`,
   ungated like `/mcstats`. Each is `/mcstats <skill>` with the token fixed: it calls the same `statsForSkill`, so a
   disabled or version-gated skill (Spears, Maces) answers exactly as `/mcstats spears` does. Built from `values()`, so
   a new skill gets its command with no edit here.
2. **`/<skill> keep`** too: the same sub-literal, so the subtree is identical. 88.D adds the sub-skill argument to
   both through one builder.
3. **Collision: skip + log, never override.** A root child of that name already in the dispatcher (vanilla, or a mod
   that registered first) → mcMMO does not touch it, logs one WARN naming the command and pointing at `/mcstats
   <skill>`. One INFO line per registration: how many per-skill commands registered, how many skipped. ⚠️ Stated
   limit: a mod registering the same name **after** mcMMO merges into mcMMO's node (Brigadier `addChild`), and mcMMO
   cannot see that. Not fixable from our side without a hook into the other mod; written in `wiki/Commands.md`.
4. **Retired names answer, not "Unknown command":** `/acrobatics` (the plugin's name) and `/agility` (1.x's) both
   print their retirement line. `acrobatics` joins `RETIRED_SKILLS` with a new key
   `Commands.Skills.Retired.Acrobatics`, so `/mcstats acrobatics` answers too instead of "Unknown skill" + a WARN.
   Ruling 40 is about data; a plugin player's muscle memory is exactly 88.A's request.
5. **`commandGating()` is derived**, not hand-listed for the 28 new names: the 6 fixed commands plus every skill
   command plus every retired alias, all `false`. The existing audit test then covers them.
6. In passing, in the same file: `/mcmmo`'s banner says *"(Fabric singleplayer port)"* on all four loaders → drop
   "Fabric", and name `/<skill>`; one orphaned Javadoc above `keepXpUpdates` removed.

**Proof:** `McMMOCommandsTest` new cases: every `PrimarySkillType` has a root command with a `keep` child and no
op gate; every retired alias is registered; a dispatcher pre-seeded with a foreign `/fishing` keeps that exact node
(same `Command` instance, no mcMMO `keep` grafted on) and every other skill still registers. Mutations: (M1) register
from `NON_CHILD_SKILLS` → red; (M2) drop the collision check → red; (M3) drop `acrobatics` from the table → red. In
game: gate 14's `ClientSmoke` runs `/mining` beside `/mcstats mining` in both worlds and requires **identical lines**
(world 2 = the disabled answer), and `/acrobatics` in world 1 requires the retirement line. Gate 1 (common ×3 exact
totals + loaders 26.3), gate 14 one cell per loader. `wiki/Commands.md`, README + caveat grep for "Unknown skill" and
"Fabric singleplayer port".

**NOT doing:** sub-skill detail (88.D), localized command names, a setting to switch the aliases off (nothing to
switch off: a collision is already skipped), `/mmoinfo`.

- **RESULT (session 107, 2026-11-15): done.** In game, on every loader: `registered 28 per-skill command(s); skipped 0
  already taken: []` (26 skills + `acrobatics` + `agility`; no vanilla or loader command holds a skill name on 26.3).
  - `McMMOCommandsTest` 7/7 (3 new). Mutations 3/3 red, each by its own test (scratchpad `mut88a/mut.py`, which now
    refuses a stale XML and a mutant with no failing testcase): M1 commands from `NON_CHILD_SKILLS`, M2 collision check
    dropped, M3 `acrobatics` row dropped.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2181 / 2177 / 2177** (88.B's 2178 / 2174 / 2174 + 3), loaders
    26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) on the rebuilt release jar + probes, exit **0** on Fabric 0.19.5, Quilt 0.30.2,
    NeoForge 26.3.0.99, Forge 66.1.0 (Minecraft 26.3); each PASS line says `/acrobatics named where its perks went;
    /mining answered exactly as /mcstats mining`.
  - Gate 14's new check, mutated: a Fabric 26.3 jar that never registers the per-skill commands -> gate 14 exit **1**,
    `FAIL: STATS (world 1): /mining did not answer what /mcstats mining did`. Source restored (hash-checked), node jar
    rebuilt.
  - Not run, stated: gate 3 (no server boot path changed), gate 15 (no gameplay changed), the 26.1.x / 26.2 cells of
    gate 14 (the release proof runs every cell). Docs: wiki Commands (the per-skill section said they were gone),
    Differences-from-mcMMO (same claim), Troubleshooting, README; `/mcmmo`'s banner no longer says "Fabric".

### 88.D — a detail page per sub-skill: `/mcstats mining blast-mining`, `/mining blast-mining` (session 108, Tier 1) — ✅ DONE (local commit)

**Restore point:** `a49938345`. Undo while unpushed: `git revert` the 88.D commit (edits, new classes, new locale keys).

**Measured:** 111 `SubSkillType` constants, each with `.Name` / `.Description` / `.Stat` locale keys. The skill screen
(`SkillStatsRenderer`) already prints name, rank and description per sub-skill, then a stats section from each skill's
`statsDisplay` (27 renderers, about 120 lines). Those lines are a flat `List<String>`, so nothing knows which sub-skill
a value belongs to. Most come from `getStatMessage(subSkill, …)`; about 30 are built straight from the locale and tagged
by nothing. One line is keyed to a sub-skill other than the one that gates it: Mining's blast radius uses Blast
Mining's `.Stat.Extra` key behind Bigger Bombs' gate. Sub-skill gating is the parent skill's switch only
(`SkillGating.isSubSkillEnabled`); the "off" cases a page must explain are a disabled or version-gated skill (the
`/mcstats <skill>` disabled answer), Limit Break while `skills_general_limit_break_allow_pve` is false, and Archery's
Daze (it dazes players only, so never in singleplayer; hidden from the skill screen, ruling 16). Five sub-skills
have no ranks (`numRanks = 0`: Daze, Hylian Luck, Shroom Thumb, Roll, Second Smelt) and are always unlocked.
`SubSkillType.getWikiUrl()` already turns `MINING_BLAST_MINING` into `blast-mining`.

**Decisions (mine, owner delegated technical calls, session 108):**
1. **Token** = the enum name after the skill prefix, lowercased, `_` → `-` (`getWikiUrl()`'s form), and English
   only. The doubled prefix stays: `archery-limit-break`, because stripping it would turn `REPAIR_REPAIR_MASTERY`
   into `mastery`. Tab completion means nobody types it out. Matching ignores case and accepts `_`. A test pins that
   the tokens are unique within each skill, legal in a Brigadier `word()`, and that none is `keep`.
2. **Grammar:** `/mcstats <skill> <sub-skill>` and `/<skill> <sub-skill>`, built once in `skillScreen` so the two
   cannot drift. Tab completion lists **every** sub-skill of that skill, including the ones that are off, because their
   pages say why. The suggestion path finds the skill without `matchSkill`, which would log a WARN for every half-typed
   name.
3. **Order of answers:** data not loaded → retired skill → unknown skill → skill disabled (word for word the
   `/mcstats <skill>` answer, version gate included) → unknown sub-skill (a failure listing that skill's tokens) → the
   page.
4. **Values have one source.** `statsDisplay` returns `StatLine(owner, text)`. `getStatMessage` returns its sub-skill
   as the owner, each hand-built line is tagged by hand, and the blast radius line is re-owned by Bigger Bombs. The skill
   screen prints every line as it does today (`SkillStatsRendererTest` pins that it is unchanged). The page prints only
   the lines its sub-skill owns. Lines owned by no sub-skill (Hunter's Mob Mastery table) stay on the skill screen only.
5. **Page** (new Minecraft-free `SubSkillPageRenderer`, §-coded lines, new `Commands.SubSkill.*` locale keys):
   header `<Sub-skill> (<Skill>)`; the description; the player's state (rank N/M, unlocked, locked with the unlock
   level, or always available); the whole rank ladder with each rank's unlock level and the reached ranks marked; what
   unlocks next and at what level (or "max rank"); the current values when unlocked; and the reason when the sub-skill
   is off. The Limit Break reason names the `settings.toml` key, which the command layer passes in, never spelled here.
6. **NOT doing:** `/mmoinfo` (legacy's separate command; both requested spellings are covered), a preview of
   values at a rank the player has not reached, localized tokens, clickable or hover text.

**Proof:** `SubSkillTokensTest` (all 111: unique per skill, legal, never `keep`, round trip, case and `_` accepted);
`SubSkillPageRendererTest` (all 111 render a header and description at level 0 and at max; locked shows the unlock
level; max shows M/M and "max rank"; rank-less says always available; Limit Break off and Daze each say why; Bigger
Bombs' page carries the radius line; **the owner rule**: for every skill at levels 0 … 1000, every stat line's owner
is unlocked at that level, which catches a line tagged to the wrong sub-skill; no unparsed `&` code on any page);
`McMMOCommandsTest` (every skill command and `/mcstats <skill>` has the sub-skill argument).
Mutations: M1 the page drops the owner filter; M2 Mining's double-drop line tagged to Mother Lode; M3 the Limit Break
reason dropped; M4 `skillScreen` without the argument. Each must turn a test red. In game: gate 14's `ClientSmoke` runs
`/mining double-drops` and `/mcstats mining double-drops` in both worlds and requires identical lines: in world 1 the
page with a value line, in world 2 the disabled answer. Gate 14 against a jar with no sub-skill argument must exit 1.
Gate 1 (common ×3 exact totals + loaders 26.3), gate 2, gate 14 one cell per loader. `wiki/Commands.md`, README, and a
caveat grep for any claim that sub-skill detail is missing.

- **RESULT (session 108, 2026-11-15): done.** In game (Forge 26.3, world 1, Mining 7): `/mining double-drops` answered
  `Double Drops (MINING)`, `Skillfully mine double the loot`, `Unlocked at Lv.1.`, `Stats`, `Double Drop Chance: 0.70%`,
  identical to `/mcstats mining double-drops`; `/mining roll` answered `MINING has no sub-skill called roll. Its
  sub-skills: bigger-bombs, blast-mining, demolitions-expertise, double-drops, mother-lode, super-breaker`. World 2
  (Mining off): the page gave the disabled answer word for word as `/mining` and `/mcstats mining` (full client log).
  - 22 hand-built lines: 17 tagged to their sub-skill (Axes 3, Salvage 2, Swords 3, Taming 7, Unarmed 1, Woodcutting 1),
    5 skill-wide (Cooking's hourly cap, Hunter's 4 Mob Mastery lines); 1 `getStatMessage` line re-owned (Mining's blast
    radius → Bigger Bombs). Every other line takes its owner from `getStatMessage`. The skill screens print what they did.
  - New tests 14: `SubSkillTokensTest` 3, `SubSkillPageRendererTest` 9, `McMMOCommandsTest` +2. Mutations 4/4 red, each
    by its named test (scratchpad `s108/mut88d/mut.py`, refuses stale XML): M1 owner filter dropped, M2 double drops tagged
    to Mother Lode (the owner rule and the page test), M3 Limit Break reason dropped, M4 argument missing.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2195 / 2191 / 2191** (88.A's 2181 / 2177 / 2177 + 14),
    loaders 26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) on the rebuilt release jar + probes, exit **0** on Fabric 0.19.5, Quilt 0.30.2,
    NeoForge 26.3.0.99, Forge 66.1.0 (Minecraft 26.3).
  - Gate 14's new check, mutated: a Fabric 26.3 jar whose `<sub-skill>` argument no player may use → gate 14 exit **1**,
    `FAIL: STATS (world 1): /mining double-drops did not answer what /mcstats mining double-drops did`. Source restored
    (hash-checked), node jar rebuilt.
  - ⚠️ Run 1 of the chain was stopped by me during gate 2 (to reformat 15 over-long lines) and logged `gate 2 exit=1
    ZERO=28`: the stop killed the bytecode scan, so every mixin after the cut counted zero. No mixin is in this diff;
    gate 2 alone then passed (exit 0), and run 2 passed it. Kept as `s108/chain-88d-run1-stopped.txt`.
  - Not run, stated: gate 3 (no server boot path changed), gate 15 (no gameplay changed), the 26.1.x / 26.2 cells of
    gate 14 (the release proof runs every cell). Docs: wiki Commands (new section), Differences-from-mcMMO
    (`/mmoinfo` is this page), README.

### 88.E — the five placeholder super abilities (session 109, Tier 2) — ✅ DONE (local commits; E.1 Shockwave, E.2 Explosive Shot, E.3 Super Shotgun, E.4 Tempest, E.5 Skewer, sessions 109 – 113)

**Owner approval (session 109, 2026-11-15), asked at the session's start:** *"Approve all five"*, as proposed below.
No upstream design exists for any of them (87.D D-M1), so these are new designs, not ports.

**Shared (all five):** unlock Rank 1 at Lv.5 Standard / Lv.50 Retro (as the other supers); `Abilities.Cooldowns.<Name>:
240`, `Abilities.Max_Seconds.<Name>: 0`; duration = the shared ability-length formula (2 s + 1 s per 50 levels);
locale `.Name` / `.Description` / `.Stat` + `<Skill>.Skills.<Name>.On/Off/Other.On/Other.Off/Refresh`; a `SubSkillType`
(so `/mcstats`, the sub-skill page, plaques and `/mcability` reach it); a ModMenu cooldown slider. The extra damage pays
the weapon skill's per-hit XP like any other hit from it (owner-approved; unlike Serrated Strikes / Skull Splitter,
whose AoE pays none, legacy's rule). Gesture: **Mace** = the normal ready (right-click a block or the air), the next
hit fires it. **Bow / crossbow / trident / spear** = **sneak + right-click** readies (the weapon's own draw / load /
throw / charge still happens; mcMMO only watches), the next shot / throw / hit inside the ready window fires it.

| stop | ability (skill) | effect, as approved |
|---|---|---|
| E.1 | **Shockwave** (Maces), was `MACES_SUPER_ABILITY` | each mace hit while active: hostile mobs within 3 blocks of the target take 50 % of the hit's damage and are knocked back; a falling smash attack doubles the radius; never players, the player's pets, passive mobs or villagers |
| E.2 | **Explosive Shot** (Archery) | every arrow fired while active explodes where it lands (power 2; TNT is 4); no block damage by default (`Breaks_Blocks: false`), no fire, never hurts the shooter or their pets |
| E.3 | **Super Shotgun** (Crossbows) | each crossbow shot while active also fires 4 extra bolts in a fan (±10°, ±20°); no ammo, cannot be picked up; stacks with Multishot |
| E.4 | **Tempest** (Tridents), was `TRIDENTS_SUPER_ABILITY` | a thrown trident hitting a mob while active calls a visual-only lightning bolt + bonus damage; no fire, no mob conversions, no storm needed; the trident flies straight back (as Loyalty) |
| E.5 | **Skewer** (Spears), was `SPEARS_SUPER_ABILITY` | a spear hit while active pierces: up to 3 more hostile mobs in a line up to 3 blocks behind the target take the same damage; Shockwave's exclusions |

Each stop: the constant renamed where it was a placeholder name (a `cooldowns.<OLD>` key in a profile is ignored on
load and dropped on save: placeholders were always 0, and 2.0 is a clean break, ruling 40), its `SubSkillType`, ranks,
config, locale, renderer line, `PlaceholderSuperAbilityTest` shrinks by one, a unit test, a gate 15 scenario (as 87.D),
the wiki's "Not implemented" section replaced. **NOT doing in 88.E:** PvP arms (singleplayer), a per-ability item
trigger (all five use the weapon), particles beyond what vanilla already plays, Max_Seconds defaults other than 0.

#### E.1 — Shockwave (Maces) — session 109 — ✅ DONE (local commit)

**Restore point:** `15f6f9d39`. Undo while unpushed: `git revert` the E.1 commit.

**Measured:** `ToolType.MACES` and `ItemUtils.isMace` exist (`isToolInHand(MACES)` works) but `SkillTools`' tool map
has no MACES row and `SuperAbilityListener#readyToolSkills` readies six skills, not Maces. The combat seam
(`EntityDamageListener#applyAttackerWeaponBonus`) calls `maybeActivateSuperAbility` (MACE arm empty) before the bonus
and runs Cripple after it. `MaceItem.canSmashAttack(LivingEntity)` and `DamageTypes.MACE_SMASH` exist on 26.1.2, 26.2 and
26.3 (javap). A smash hit's source is `MACE_SMASH`, and vanilla resets the fall distance only after the hurt returns.
`CombatUtils.safeDealDamage` deals damage mcMMO's own seam passes through (no XP, no bonus re-applied).

**Decisions (mine, inside the approved design):**
1. `MACES_SUPER_ABILITY` → `SHOCKWAVE` (config key `Shockwave`), `SubSkillType.MACES_SHOCKWAVE(1)`, token `shockwave`.
2. Ready: `MACES → ToolType.MACES` in the tool map, `readyToolSkills` readies Maces too; activation in
   `maybeActivateSuperAbility`'s MACE arm via `MacesManager#canActivateAbility` (prepared mace), exactly the Swords shape.
3. Body in `CombatUtils.applyShockwave`: around the struck target's box inflated by the radius; only `Enemy` mobs that
   are not the target, not a player, not owned by the attacker. Each: XP first (`processCombatXP` reads pre-hit health),
   then `safeDealDamage(fraction × boosted damage)`, then knockback away from the target. Smash = the source is
   `MACE_SMASH` → radius × multiplier. No cap on how many (the approved design names none).
4. Tunables in `advanced.yml` `Skills.Maces.Shockwave`: `Radius 3.0`, `Smash_Radius_Multiplier 2.0`,
   `Damage_Fraction 0.5`, `Knockback_Strength 0.6`; validated (radius > 0, multiplier ≥ 1, fraction in (0, 1],
   knockback ≥ 0).
5. `/mcstats maces` gains `Shockwave Length` (owner `MACES_SHOCKWAVE`), as Serrated Strikes'.

**Proof:** unit: `MacesManager` gates (not prepared / prepared / rank-locked), the radius math (smash × multiplier),
`AdvancedConfig` validation of the four keys, `PlaceholderSuperAbilityTest` down to four, the existing all-sub-skill tests
(pages, tokens, locale) now cover 112. Mutations: M1 the MACE activation arm emptied; M2 the `Enemy` filter dropped
(a cow is struck); M3 the XP call dropped; M4 smash multiplier ignored (unit). Gate 15: new `maces.shockwave` scenario —
(1) not readied: a mace hit on a zombie with zombies, a cow and the player's wolf around it splashes nobody; (2) readied
on the floor: the hit turns Shockwave on, each zombie within 3 blocks loses 50 % of the hit, a zombie beyond 3 blocks,
the cow and the wolf lose nothing, Maces is paid for the struck and every splashed zombie. Gate 1 (common ×3 exact
totals + loaders 26.3), gate 2, gate 14 one cell per loader, gate 15 `--only maces.` on every loader at 26.3. Wiki
Super-Abilities + Maces, README, caveat grep for "Not implemented" / "placeholder".

- **RESULT (session 109, 2026-11-15): done.** In game, every loader at 26.3: a readied mace hit of **8.5** turned Shockwave
  on; each zombie inside the radius lost **4.25**; the zombie beyond it, the cow and the player's wolf lost nothing; Maces
  gained legacy's figure for all four (421 – 425: a zombie pays 20 XP per health lost, 170 + 3 × 85).
  - Tests +9: `MacesManagerTest` 4 (gates, smash radius, damage share), `AdvancedConfigTest` 3 (shipped values, an
    out-of-range value refused back to its default, the boundaries honoured), `MeleeSuperAbilityActivationTest` 1, a
    `MacesSpearsPassivesWikiTest` case tying the wiki row's radius / smash radius / share to advanced.yml. Floors moved
    on purpose: 111 → 112 sub-skills, `PlaceholderSuperAbilityTest` five → four, `EXPECTED_COUNT` 213 → 214,
    settings id `abilities.cooldown_shockwave` appended, plaque `rank/maces_shockwave` generated.
  - Mutations 4/4 killed: M1 MACE activation arm emptied (`readiedMaceActivatesMaces`), M4 smash multiplier ignored
    (`aSmashAttackMultipliesTheShockwaveRadius`) — unit, scratchpad `s109/mut_unit.py`; M2 `Enemy` filter dropped → gate
    15 exit 1 `(2) Shockwave struck a cow (lost 4.25)`, M3 splash XP dropped → gate 15 exit 1 `Maces gained 170.0 XP; …
    says 421.0 to 425.0` — Fabric 26.3 mutant jars, `s109/mut-g15.sh`; source restored (hash-checked), node jar rebuilt.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2204 / 2200 / 2200** (88.D's 2195 / 2191 / 2191 + 9), loaders
    26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) exit **0** on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 (26.3).
  - Gate 15 `--only maces.shockwave` exit **0** on the same four cells; `--control` exit **0** on each (the scenario
    FAILED with mcMMO unhooked: `(1): Maces gained 0.0 XP`).
  - ⚠️ The first Fabric gate-15 try passed the scenario and exited 1 on the YAML guard: the new keys back-filled into
    the cell's stale advanced / config / skillranks.yml (gotchas 2026-11-05). Parsed diff vs the other 26.3 cells = exactly
    the 8 Shockwave keys. Those three files in the Quilt / NeoForge / Forge 26.3 client cells were backed up to
    `s109/yml-backup/` (cmp ok) and removed; undo = copy back. The chain's run 1 also stopped once on
    `MacesSpearsPassivesWikiTest` (my new Skills.md row was not in its table; fixed by extending the guard, not loosening it).
  - Not run, stated: gate 3 (no server boot path changed); the 26.1.x / 26.2 cells of gates 14 / 15 (the release proof
    runs every cell, full registry); in-game proof of the smash radius (unit only: a falling hit in the harness is
    timing-bound) and of the knockback.

#### E.2 — Explosive Shot (Archery) — session 110 — ✅ DONE (local commit)

**Restore point:** `241dbbf61`. Undo while unpushed: `git revert` the E.2 commit. Milestone: E.2 proven → STOP.

**Owner, session 110 (asked at the start):** the blast hits **hostile mobs only**, as Shockwave: never the shooter,
other players, the shooter's pets, passive mobs or villagers (the approved row named only the shooter and pets).

**Measured:** `ToolType.BOW` exists but `ItemUtils.isToolInHand(BOW)` is hard `false` and `SkillTools`' tool map has no
ARCHERY row (`ItemUtilsTest` / `SkillToolsTest` pin both: they move on purpose). A bow draw always goes through
`onUseItem` (vanilla sends the use packet even after a use-on-block passes). `BowShootMixin` brackets the arrow's spawn,
so `Archery.currentBowShotForce() != null` at `ProjectileListener.onProjectileSpawn` means "a player's bow shot".
`AbstractArrow` overrides `onHitEntity` / `onHitBlock` but not `Projectile#onHit` on 26.1.2, 26.2 and 26.3 (javap), so
one TAIL injection there sees both kinds of landing. `ServerExplosion#hurtEntities` (26.3 bytecode) asks the
`ExplosionDamageCalculator` per entity for `shouldDamageEntity` **and** `getKnockbackMultiplier`, and skips the push's
exposure read when both say no; `getEntities(source, box)` leaves the source entity out. `ServerLevel#explode` and the
three calculator methods have one shape on all three nodes. Blast Mining's drop hook acts only on a tagged `PrimedTnt`.
`DamageSources#explosion(null, shooter)` = type `EXPLOSION`, direct entity null, causing entity the shooter: every
existing seam arm needs the direct entity to be the attacker or a projectile, so none fires on it (read).

**Decisions (mine, inside the approved design):**
1. Ready: `ARCHERY → ToolType.BOW` in the tool map, `isToolInHand(BOW)` = `isBow`; `onUseItem` readies Archery only
   when the player is **sneaking** (a plain draw must not ready). Not added to `READYABLE_TOOLS`: the off-hand rule
   exempts a sneaking player, so a bow ready can never be blocked and a hint would lie.
2. Activation at the arrow's spawn: a player's bow shot with the bow readied → `checkAbilityActivation(ARCHERY)`, then
   every bow arrow spawned while Explosive Shot is on (rank unlocked) is marked; plain, tipped and spectral alike. The
   mark is cleared on the blast or after the same 2 minutes as the other arrow marks.
3. Blast: new `ProjectileExplosiveShotMixin` at `Projectile#onHit` TAIL → `ExplosiveShot.onArrowHit`: a marked arrow on
   the server, a non-MISS hit → the mark is removed (one blast per arrow), the arrow discarded if still in the world
   (stuck in a block, or bounced off), then `ServerLevel#explode(shooter, explosion(null, shooter), calculator, hit
   point, Power, fire=false, Breaks_Blocks ? TNT : NONE)`.
4. Victims: the calculator damages and pushes only `CombatUtils.isShockwaveTarget` (an `Enemy`, not a player, not the
   shooter's pet); everything else gets no damage and a 0 push: the shooter, items, frames, animals, villagers.
5. XP: a new seam arm pays Archery's per-hit XP on the damage that **lands** (after i-frames: a mob the arrow just hit
   is paid only for what the blast adds), times the arrow's own multiplier (draw force × fired-from distance), as for
   any arrow hit. It recognises the blast by a thread-local set only around `explode`. Paid in the seam, not in the
   calculator, because only the seam sees the landed amount.
6. `advanced.yml Skills.Archery.ExplosiveShot`: `Power 2.0` (> 0 and ≤ 8, else the default, warned once at load) and
   `Breaks_Blocks false`.
7. `/mcstats archery` gains `Explosive Shot Length`. Locale: the existing `.Off` (empty) and `.Refresh` (broken colour
   codes) fixed, `.Description` / `.Stat` written.

**Proof:** unit: `ArcheryManager` gates (not readied / readied / rank-locked / on), `AdvancedConfig` power range and
defaults, `isToolInHand(BOW)`, the tool map, `PlaceholderSuperAbilityTest` 4 → 3, sub-skill floors 112 → 113. Gate 15
`archery.explosive_shot`: the player's own wolf 8 blocks down the lane (the struck one must stay out of the blast or the
harness reads the strike as a miss; a pet is spared by its own rule, so a broken hostile rule shows on the cow instead);
beside it two zombies, a cow, and a zombie far beyond the blast. (1) a plain full draw at the wolf: nothing else loses
health, nothing readied, Archery paid for the wolf only (x Player_Tamed). (2) the same shot while sneaking: Explosive
Shot on; both zombies beside lose health; the far zombie and the cow lose nothing; the wolf's last damage is the arrow;
no block within 5 of the wolf changed; Archery = the wolf's hit + each zombie's blast, each × the shot's draw force × its
own range; the player's health unchanged. Mutations: M1 the sneak ready dropped, M2 the hostile filter dropped, M3 the
XP arm dropped (gate 15, mutant jars); M4 the power range check dropped (unit). Gate 1 (common × 3 + loaders 26.3), gate
2, gate 14 + gate 15 `--only archery.explosive_shot` (+ `--control`) on all four loaders at 26.3. Wiki + README +
caveat grep.

- **RESULT (session 110, 2026-11-15): done.** In game, every loader at 26.3: a plain full draw readied nothing and hurt
  nobody but the wolf; a sneaking draw turned Explosive Shot on and its arrow's blast took **12.7 – 14.2** from each zombie
  beside the wolf, nothing from the far zombie, the cow or the player, changed no block, and left the wolf's last damage
  the arrow. Archery was paid **645 – 651** (legacy's figure for both zombies' blast loss × force 1.0 × range 8.24; the
  wolf pays × Player_Tamed = 0, as any shot into your own pet).
  - Tests +9: `ArcheryManagerTest` 2, `AdvancedConfigTest` 3 (shipped values, 0 / -1 / 8.5 / 50 refused, 8.0 / 0.1 and
    `Breaks_Blocks: true` honoured), `BowReadyTest` 3, `RangedSubSkillsWikiTest` 1 (the Skills.md row's power, reach,
    gesture and who it spares, from advanced.yml). Floors moved on purpose: 112 → 113 sub-skills,
    `PlaceholderSuperAbilityTest` four → three, `EXPECTED_COUNT` 214 → 215, `isToolInHand(BOW)` false → a bow, the tool
    map's ARCHERY null → BOW, settings id `abilities.cooldown_explosive_shot` appended, plaque
    `rank/archery_explosive_shot` generated. Shockwave's filter renamed `isHostileAbilityTarget` (public, shared).
  - Mutations 6/6 killed. Gate 15, Fabric 26.3 mutant jars (scratchpad `s110/mut-g15.sh`, each source restored and
    hash-checked before the game launched, node jar rebuilt after): M1 sneak ready dropped → `(2) the sneaking shot did
    not turn Explosive Shot on`; M2 hostile rule dropped → `(2) the far zombie and the cow lost [0.0, 10.813423]`; M3 XP
    arm dropped → `(2): Archery gained 0.0 XP; … says 639.0`. Unit (`s110/mut_unit.py`): M4 power range check →
    `anOutOfRangeExplosiveShotPowerIsRefusedBackToItsDefault`, M5 sneak gate → `aPlainDrawReadiesNothing`, M6 bow-ready
    gate → `explosiveShotActivatesOnlyFromAReadiedBow`.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2213 / 2209 / 2209** (E.1's 2204 / 2200 / 2200 + 9), loaders
    26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) exit **0** on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 (26.3).
  - Gate 15 `--only archery.explosive_shot` exit **0** on the same four cells; `--control` exit **0** on each (the
    scenario FAILED with mcMMO unhooked: `(2) the sneaking shot did not turn Explosive Shot on`).
  - ⚠️ The scenario first struck a cow; planning M2 showed a broken hostile rule would also blast the struck cow, and the
    harness (strike = last damage is the arrow) would call that a miss, not name it. Restructured before any gate ran
    against it: the struck one is the player's own wolf (spared by the pet rule). (decisions.md 2026-11-15.)
  - ⚠️ First gate 14 run: Fabric exit 1 on the YAML guard, the known one-time back-fill of new shipped keys (gotchas
    2026-11-05). Parsed diff vs the Quilt cell = exactly the 6 Explosive Shot keys. advanced / config / skillranks.yml
    of the Quilt 0.30.2, NeoForge 26.3.0.99 and Forge 66.1.0 26.3 cells backed up to `s110/yml-backup/` (cmp ok) and
    removed; undo = copy back. Gate 14 re-run from the start on all four.
  - ⚠️ A TaskStop'd background chain kept running and two chains overlapped once; both killed, the proof re-run clean
    (gotchas 2026-11-15). Every number above is from the clean run.
  - Not run, stated: gate 3 (no server boot path changed); the 26.1.x / 26.2 cells of gates 14 / 15 (the release proof
    runs every cell, full registry); in game: the push, an arrow landing in a block, a spectral / tipped arrow,
    `Breaks_Blocks: true` (unit-read only). Scenario (1)'s XP check is 0 = 0 (the struck wolf pays × 0), so (1) proves
    "no blast, no ready", not the payment; (2) proves the payment.

#### E.3 — Super Shotgun (Crossbows) — session 111 — ✅ DONE (local commit)

**Restore point:** `4b36c73e0`. Undo while unpushed: `git revert` the E.3 commit. Milestone: E.3 proven → STOP.

**Owner, session 111 (asked at the start):** a crossbow loaded with a **firework rocket** fires 4 extra **rockets**:
the extras copy whatever is loaded (arrow, tipped, spectral, rocket), Multishot's own rule. A rocket's blast keeps
vanilla's rules (it is not mcMMO's blast).

**Measured (javap, 26.1.2 / 26.2 / 26.3 alike):** a crossbow fires only through `CrossbowItem#performShooting(Level,
LivingEntity, InteractionHand, ItemStack, float velocity, float inaccuracy, LivingEntity target)`: it clears
`CHARGED_PROJECTILES`, then `ProjectileWeaponItem#shoot` creates each projectile (`createProjectile(level, shooter,
weapon, ammo, crit)`: a rocket stack → `FireworkRocketEntity`, else the arrow with the weapon recorded), aims it
(`shootProjectile(shooter, projectile, index, velocity, inaccuracy, angle°, target)`: the view vector turned `angle`
about the shooter's up vector, plus the index's sound), spawns it through `Projectile#spawnProjectile` (mcMMO's launch
funnel) and charges 1 durability per projectile (3 for a rocket). Vanilla's fan: `n` loaded, spread `s` =
`processProjectileSpread` (Multishot 10°), angles `0, ±s/(n−1)·k`, so its outermost is `s` when `n > 1`, else 0. An ammo
stack carrying `INTANGIBLE_PROJECTILE` becomes an arrow with `pickup = CREATIVE_ONLY` (`AbstractArrow` constructor;
Multishot's own copies are made so). Every loader's use-item hook runs before the item's `use()`, so a sneaking
right-click on a loaded crossbow readies it and then fires in the same click; a ready lasts 4 s; an unboosted load is
25 ticks.

**Decisions (mine, inside the approved design):**
1. `SUPER_SHOTGUN` keeps its name (config key `Super_Shotgun`, locale `Crossbows.Skills.SSG.*`, legacy's family; the
   broken `&Super` colour code fixed), `SubSkillType.CROSSBOWS_SUPER_SHOTGUN(1)`, token `super-shotgun`.
2. Ready: `CROSSBOWS → ToolType.CROSSBOW` in the tool map; E.2's sneaking ready widens to both ranged weapons
   (`readyRangedWhenSneaking`: `processAbilityActivation` readies only the skill whose tool is held). A sneaking
   right-click readies whether it starts a load or fires a loaded crossbow.
3. New `CrossbowSuperShotgunMixin` on `performShooting`: HEAD (a server player, a loaded crossbow) →
   `SuperShotgun.beginShot`: a readied crossbow → `checkAbilityActivation(CROSSBOWS)`; if Super Shotgun is on (rank
   unlocked), keep the volley (a copy of the weapon, one intangible copy of the first loaded stack, vanilla's outermost
   angle) in a thread-local. TAIL → `SuperShotgun.endShot` spawns the extras through `CrossbowItemInvoker`
   (`createProjectile` + `shootProjectile` via `Projectile#spawnProjectile`, so every launch mark applies) and clears
   it. The weapon copy is HEAD's: a crossbow that broke on the shot still fires its extras as Crossbows shots.
   (Planned as RETURN with `allow = 4`; gate 2 measured vanilla's 3 returns against NeoForge's / Forge's 4. Every
   early return is a shot that did not happen, so TAIL, one point on every loader, is the exact hook. Ready and
   activation both happen at TAIL, so a cancelled shot neither turns the ability on nor fans.)
4. The fan **stacks with Multishot** by sitting outside vanilla's: extra `k` at `±(edge + step·(k/2 + 1))`, alternating
   sides; no Multishot → ±10°, ±20° (as approved); Multishot → ±20°, ±30° (seven bolts, 10° apart).
5. Extras are free: no ammo, **no durability**, no pickup (intangible). After launch they are ordinary crossbow shots:
   Powered Shot, Trick Shot and Crossbows' per-hit XP × range apply to each hit (the approved "pays like any hit").
6. `advanced.yml Skills.Crossbows.SuperShotgun`: `Extra_Bolts 4` (1 – 16) and `Spread_Degrees 10.0` ((0, 45]); out of
   range → the default, warned once at load (Explosive Shot's pattern).
7. `/mcstats crossbows` gains `Super Shotgun Length`. Locale `.Name/.Description/.Stat` + `.On/.Off/.Other.Off`.

**Proof:** unit: `CrossbowsManager` gates (not readied / readied / rank-locked / on), the fan's angles (none / Multishot
/ odd count), `AdvancedConfig` range + defaults, the sneaking crossbow ready (`BowReadyTest`), the tool map,
`PlaceholderSuperAbilityTest` 3 → 2, sub-skill floors 113 → 114. Gate 15 `crossbows.super_shotgun`: zombies (100
health) on an arc 10 blocks out at 0°, ±10°, ±20°. (1) a plain load + fire at the 0° one: nothing readied, nothing on,
only it loses health, Crossbows paid for it. (2) the same, sneaking: Super Shotgun on; all five lose health; Crossbows
= each one's hit × its range; the off-hand stack lost one arrow. (3) a Multishot crossbow, sneaking, aimed at the floor
of the cleared lane: 7 arrows land, bearings 0°, ±10°, ±20°, ±30° (± 2.5°); exactly 1 can be picked up; the off-hand
lost one arrow; the crossbow lost 3 durability (Multishot's own). `Ranged.watch` takes "the shot" as the new projectile
flying most nearly down the lane (unchanged for one projectile). Mutations: M1 the crossbow's sneaking ready dropped,
M2 no extras spawned, M3 extras tangible, M4 the fan ignores Multishot's edge (gate 15, mutant jars); M5 the
Extra_Bolts range check dropped (unit). Gate 1 (common × 3 + loaders 26.3), gate 2, gate 14 + gate 15
`--only crossbows.super_shotgun` (+ `--control`) on all four loaders at 26.3. Wiki + README + caveat grep.

**NOT doing in E.3:** a sound per extra beyond `shootProjectile`'s own; extras for a dispenser's or a mob's crossbow
(players only); changing a rocket's own blast rules.

- **RESULT (session 111, 2026-11-15): done.** In game, every loader at 26.3: a plain load + shot readied nothing and hit
  only the zombie on the lane; a sneaking load turned Super Shotgun on and the shot hit all five zombies on the arc
  (**15.9 – 19.8** each), Crossbows paid **2134 – 2356** (legacy's per-hit figure for the five × each one's range,
  ≈ 10.07), and the off hand lost one arrow. A Multishot crossbow fired sneaking put **7** arrows down at bearings
  −29.3 / −19.9 / −10.0 / 0.0 / 9.2 / 19.7 / 30.2 (Fabric shakeout), exactly **1** pickable, one arrow and **3**
  durability spent (Multishot's own; the extras cost none).
  - Tests +11: `CrossbowsManagerTest` 2, `AdvancedConfigTest` 3 (shipped values; 0 / -2 / 17 / 500 bolts and 0 / -10 /
    45.5 / 90 degrees refused; 16 / 1 bolts and 45 / 0.5 degrees honoured), `RangedReadyTest` +2 (was `BowReadyTest`,
    git-mv'd: the sneaking crossbow click readies Crossbows, a plain one nothing), `SuperShotgunTest` 3 (the fan without
    / with Multishot, odd counts), `RangedSubSkillsWikiTest` 1 (the Skills.md row's bolts, spread, both fans, gesture,
    cost and the rocket, from advanced.yml). Floors moved on purpose: 113 → 114 sub-skills,
    `PlaceholderSuperAbilityTest` three → two, `EXPECTED_COUNT` 215 → 216, the tool map's CROSSBOWS null → CROSSBOW,
    settings id `abilities.cooldown_super_shotgun` appended, plaque `rank/crossbows_super_shotgun` generated.
  - Mutations 7/7 killed. Gate 15, Fabric 26.3 mutant jars (`s111/mut-g15.sh`; each source restored and hash-checked
    before the game launched, node jar rebuilt after): M1 the crossbow's sneaking ready dropped → `(2) the sneaking
    load and shot did not turn Super_Shotgun on` (the runner's own expected string said `SUPER_SHOTGUN` and printed
    "NOT KILLED"; the enum prints `Super_Shotgun`, the failing check is the named one: killed, the runner's text was
    wrong); M2 no extras → `(2) the fan's zombies … lost [17.86, 0.0, 0.0, 0.0, 0.0]`; M3 extras tangible → `(3) 5 of
    the 7 arrows can be picked up`; M4 the fan ignores Multishot's edge → `(3) the arrows landed at [-20.7, -10.1,
    -9.7, 0.2, 8.6, 9.9, 19.0]`. Unit (`s111/mut_unit.py`): M5 the Extra_Bolts range check →
    `anOutOfRangeSuperShotgunValueIsRefusedBackToItsDefault`, M6 the readied-crossbow gate →
    `superShotgunActivatesOnlyFromAReadiedCrossbow`, M7 the Multishot edge in `extraAngles` →
    `withMultishotTheFanStartsOutsideMultishotsOwnBolts`.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2224 / 2220 / 2220** (E.2's 2213 / 2209 / 2209 + 11),
    loaders 26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) exit **0** on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 (26.3).
  - Gate 15 `--only crossbows.super_shotgun` exit **0** on the same four cells; `--control` exit **0** on each (the
    scenario FAILED with mcMMO unhooked: `(1): Crossbows gained 0.0 XP`).
  - ⚠️ Gate 2 refused the planned `@At("RETURN") allow = 4`: vanilla has 3 returns, NeoForge / Forge 4. Moved to TAIL
    (decision 3 above). ⚠️ `ChargedProjectiles#itemCopies()` is a List on 26.1.2 / 26.2 and a Stream on 26.3: the first
    jar build failed on those two nodes after 26.3's suite was green; `items()` is the same on all three (gotchas).
  - ⚠️ Scenario shakeout, before any gate ran: (3) first counted 3 arrows. A census found all 7, at the right bearings,
    ~25 blocks out with the outer ones at z ±14, past `Ranged.lane`'s ±8: the volley "aimed 15° down" flew level on
    the server. Now fired level and read within 48 blocks; the volley's arrows are discarded at the end (gotchas).
    `Ranged.watch` takes the shot as the new projectile flying most nearly down the lane (one projectile: unchanged).
  - The 26.3 cells' advanced / config / skillranks.yml (the four above) were proven parse-identical to HEAD's shipped
    files, backed up to `s111/yml-backup/` (cmp ok) and removed BEFORE gate 14, so the new keys' one-time back-fill
    never tripped the YAML guard; undo = copy back.
  - Not run, stated: gate 3 (no server boot path changed); the 26.1.x / 26.2 cells of gates 14 / 15 (the release proof
    runs every cell, full registry); in game: a loaded rocket (unit-read: the extras copy the loaded stack, and
    `createProjectile` makes a rocket of a rocket), a tipped / spectral bolt, a NeoForge / Forge cancelled shot
    (read, not driven), Trick Shot on an extra.

#### E.4 — Tempest (Tridents) — session 112 — ✅ DONE (local commit)

**Restore point:** `b3117757c`. Undo while unpushed: `git revert` the E.4 commit. Milestone: E.4 proven → STOP.

**Owner, session 112 (asked at the start):** the bonus is a **flat +5** (vanilla lightning's own damage), added to the
trident's hit, `advanced.yml Skills.Tridents.Tempest.Bonus_Damage`.

**Measured (javap, 26.1.2 / 26.2 / 26.3 alike):** a player's throw is `TridentItem#releaseUsing` →
`Projectile.spawnProjectileFromRotation(ThrownTrident::new, …)`, which reaches `Projectile#spawnProjectile` (mcMMO's
launch funnel, `ProjectileSpawnMixin`), owner = the player; a Riptide trident launches the player and throws nothing.
Loyalty is the synced byte `ThrownTrident.ID_LOYALTY` (private static), set from the item at construction and re-read
from the item on load; `tick()` flies the trident back when it is > 0 and the trident has dealt damage or sat in the
ground 4 ticks, so a hit and a miss both return. 🔴 **`LightningBolt.visualOnly` gates only `spawnFire` and the
entity-damage loop**: a visual-only bolt's server tick still calls `powerLightningRod`, `clearCopperOnLightningStrike`
(scrapes the copper under it), the `LIGHTNING_STRIKE` game event (sculk) and, at its end, the lightning advancement
trigger. `setVisualOnly(boolean)` exists on all three nodes.

**Decisions (mine, inside the approved design):**
1. `TRIDENTS_SUPER_ABILITY` → `TEMPEST` (config key `Tempest`; a `cooldowns.TRIDENTS_SUPER_ABILITY` profile key is
   ignored on load and dropped on save, ruling 40), `SubSkillType.TRIDENTS_TEMPEST(1)`, token `tempest`, locale
   `Tridents.Skills.Tempest.*` + `Tridents.SubSkill.Tempest.*`.
2. Ready: `TRIDENTS → ToolType.TRIDENTS` in the tool map; the sneaking ready (`readyRangedWhenSneaking`) readies
   Tridents too: a sneaking right-click starts the throw's charge and readies the trident. A melee hit with a readied
   trident does nothing (the ready waits for a throw). A Riptide trident readies and never throws, so its ready lapses.
3. Activation at the throw (`ProjectileListener.onProjectileSpawn`, a `ThrownTrident` a player owns →
   `Tempest.onThrow`): a readied trident → `checkAbilityActivation(TRIDENTS)`; every trident thrown while Tempest is on
   (rank unlocked) is marked and its Loyalty set to `max(own, 3)` through `ThrownTridentAccessor`, so it comes back
   whether it hits or misses (Loyalty's own rule). Mark cleared after 2 minutes as the arrow marks.
4. The strike, in the damage seam's trident arm (`applyTridentImpale`, after its PVE gate): a marked trident spends its
   mark (one strike per throw), adds `Bonus_Damage` before Limit Break and the XP (so Tridents pays per-hit XP on the
   whole hit, as approved), and calls a bolt at the struck mob's feet. The struck mob is whatever the trident hit, as
   Impale: the player chose it (no hostile filter; nothing else is touched).
5. The bolt is mcMMO's own, so it is visual only for real: `setVisualOnly(true)`, kept in `Tempest`'s weak set, and
   `LightningBoltTempestMixin` at `LightningBolt#tick` HEAD cancels the server tick of a bolt in that set (no copper
   scrape, no rod power, no game event, no advancement trigger, no fire, no damage) and discards it after 20 ticks.
   The client ticks its own copy: flash, sky flash and thunder are vanilla's.
6. `advanced.yml Skills.Tridents.Tempest.Bonus_Damage: 5.0`, (0, 20], else the default with a load warning.
7. `/mcstats tridents` gains `Tempest Length`. Locale `.Name/.Description/.Stat` + `.On/.Off/.Other.On/.Other.Off/
   .Refresh`.

**Proof:** unit: `TridentsManager` gates (not readied / readied / rank-locked / on), the loyalty rule, `AdvancedConfig`
range + default, the sneaking trident ready (`RangedReadyTest`), the tool map, `PlaceholderSuperAbilityTest` 2 → 1,
sub-skill floors 114 → 115. Gate 15 `tridents.tempest`: a sturdy zombie with its armour taken off (so damage is not
scaled), standing on weathered copper down the lane. (1) a plain throw: nothing readied, nothing on, no bolt, the
trident's Loyalty 0, Tridents paid legacy's per-hit figure. Health back to full. (2) a sneaking throw: Tempest on; the
zombie lost exactly `Bonus_Damage` more than in (1); a lightning bolt stood at it; the copper under it is still
weathered and no fire is near; the trident's Loyalty is 3; Tridents paid legacy's figure on what it lost. Mutations:
M1 the trident's sneaking ready dropped, M2 the bonus dropped, M3 the Loyalty not set, M4 the bolt's tick not
cancelled (copper scraped), M5 no bolt (gate 15, mutant jars); M6 the Bonus_Damage range check, M7 the readied-trident
gate (unit). Gate 1 (common × 3 + loaders 26.3), gate 2, gate 14 + gate 15 `--only tridents.tempest` (+ `--control`)
on all four loaders at 26.3. Wiki + README + caveat grep.

**NOT doing in E.4:** a storm, Channeling's rules, mob conversions (a charged creeper, a witch), a bolt on a block
hit (only a struck mob calls one), keeping the Loyalty across a save mid-flight (vanilla re-reads it from the item: the
trident then lands as a plain one), a Riptide arm.

- **RESULT (session 112, 2026-11-15): done.** In game, every loader at 26.3: a plain throw readied nothing, called no
  bolt and flew with Loyalty 0; the armourless zombie lost **11.0** (the trident's 8 plus Impale's rank bonus at the level the scenario held) and Tridents paid
  **220**. A sneaking throw turned Tempest on; one bolt stood at the struck zombie's feet; the trident flew with Loyalty
  **3**; the zombie lost **16.0**, exactly Bonus_Damage more; Tridents paid **320** (legacy's per-hit figure on the whole
  hit); 30 ticks on the bolt was gone, the weathered copper under it untouched, no fire near.
  - Tests +9: `TridentsManagerTest` 3 (readied gate, unlock + on gate, the Loyalty rule), `AdvancedConfigTest` 3
    (shipped 5, 0 / -5 / 20.5 / 1000 refused, 20 / 0.5 honoured), `RangedReadyTest` 2 (a sneaking trident click
    readies Tridents, a plain one nothing; the off-hand hint case gains a trident), `RangedSubSkillsWikiTest` 1 (the
    Skills.md row's bonus, gesture, Loyalty and "only for show", from advanced.yml and `TEMPEST_LOYALTY`). Floors
    moved on purpose: 114 → 115 sub-skills, `PlaceholderSuperAbilityTest` two → one (Spears), `EXPECTED_COUNT`
    216 → 217, the tool map's TRIDENTS null → TRIDENTS, settings id `abilities.cooldown_tempest` appended, plaque
    `rank/tridents_tempest` generated. `Ranged.watch` also remembers the striking projectile (`.projectile`).
  - Mutations 8/8 killed. Gate 15, Fabric 26.3 mutant jars (`s112/mut-g15-e4.sh`; each source restored and
    hash-checked before the game launched, node jar rebuilt after): M1 the trident's sneaking ready dropped → `(2) the
    sneaking throw did not turn Tempest on`; M2 bonus dropped → `Tempest added 0.0, not Bonus_Damage 5.0`; M3 Loyalty
    not set → `(2) the trident flew with Loyalty 0`; M4 the bolt's tick not cancelled → `the weathered copper under the
    zombie is now minecraft:copper_block: the bolt scraped it`; M5 no bolt → `(2) 0 lightning bolt(s) stood at the
    zombie's feet`. Unit (`s112/mut_unit_e4.py`): M6 the Bonus_Damage range check →
    `anOutOfRangeTempestBonusIsRefusedBackToItsDefault`, M7 the readied-trident gate →
    `tempestActivatesOnlyFromAReadiedTrident`, M8 the Loyalty max → `aTempestTridentReturnsWithLoyaltyThreeOrItsOwnHigherLevel`.
  - Gate 2 exit 0 (`LightningBoltTempestMixin` allow 1 = computed 1). Gate 1: common 26.3 / 26.2 / 26.1.2 =
    **2233 / 2229 / 2229** (E.3's 2224 / 2220 / 2220 + 9), loaders 26.3 fabric / neoforge / forge = **54 / 18 / 29**;
    all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) exit **0** on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 (26.3).
  - Gate 15 `--only tridents.tempest` exit **0** on the same four cells; `--control` exit **0** on each (the scenario
    FAILED with mcMMO unhooked: `(1) … TRIDENTS gained 0.0 XP`).
  - ⚠️ Measured while building: `EntityType.LIGHTNING_BOLT` → `EntityTypes` and `Blocks.WEATHERED_COPPER` → a
    `WeatheringCopperCollection` from 26.2 (a `//? if >=26.2` swap; the scenario reads the block by id), and 26.3 no
    longer bumps `Entity.tickCount` outside `tick()` (so the bolt's life is timed from the level's game time). All three
    nodes compiled before any test ran. The scenario looks for the bolt where the zombie stood at the hit: the hit's
    knockback slides it on (found reviewing, before the first run).
  - The 26.3 client cells' advanced / config / skillranks.yml (12 files) were proven parse-identical to HEAD's shipped
    files, backed up to `s112/yml-backup/` (cmp ok) and removed BEFORE gate 14; undo = copy back.
  - Not run, stated: gate 3 (no server boot path changed); the 26.1.x / 26.2 cells of gates 14 / 15 (the release proof
    runs every cell, full registry); in game: the trident's flight home (vanilla's, from the Loyalty byte the scenario
    reads), a miss, a Riptide trident, a lightning rod under the strike (the same cancelled tick as the copper).

#### E.5 — Skewer (Spears) — session 113 — ✅ DONE (local commit)

**Restore point:** `918a0964f`. Undo while unpushed: `git revert` the E.5 commit. Milestone: E.5 proven → STOP (the
last of 88.E; 88.C is next).

**Owner, session 113 (asked at the start):** Skewer pierces from **any spear hit, the jab and the charge** (a mounted
charge copies its own damage). The sneaking right-click that readies also starts the charge, so charging into a mob
turns Skewer on in one motion.

**Measured (javap, 26.1.2 / 26.2 / 26.3 alike):** a spear's left-click is `PiercingWeapon#attack` and its right-click
charge is `KineticWeapon#damageEntities`; **both** ask `ProjectileUtil.getHitEntitiesAlong(attacker, AttackRange, …)`
and call `LivingEntity#stabAttack` → `hurtServer` with the spear's damage source (direct entity = the player) for
**every** mob along the look inside the reach, so mcMMO's damage seam already sees each one as a spear hit, one call
per mob. A spear's `AttackRange` is reach 2 – 4.5 (creative 2 – 6.5), hitbox margin 0.125. So vanilla's jab already
pierces everything in reach; Skewer's line has to reach past it. `getAttackRangeWith`, `getEyePosition`,
`getLookAngle`, `AABB#clip` / `#contains`, `AttackRange#hitboxMargin` exist on all three nodes. No `ToolType` for a
spear yet (`Spears.Ability.Lower/Ready` locale keys already ship, from legacy). `TickScheduler.runLater(task, 0)` runs
at the end of a server tick, after the attack that scheduled it.

**Decisions (mine, inside the approved design):**
1. `SPEARS_SUPER_ABILITY` → `SKEWER` (config key `Skewer`; a `cooldowns.SPEARS_SUPER_ABILITY` profile key is ignored on
   load and dropped on save, ruling 40), `SubSkillType.SPEARS_SKEWER(1)`, token `skewer`, locale
   `Spears.Skills.Skewer.*` + `Spears.SubSkill.Skewer.*`.
2. Ready: new `ToolType.SPEARS`; `SPEARS → ToolType.SPEARS` in the tool map; `isToolInHand(SPEARS)` = `isSpear`; the
   sneaking ready (`readyRangedWhenSneaking`) readies Spears too. A plain right-click is the charge and readies nothing.
3. Activation: `maybeActivateSuperAbility`'s SPEAR arm, via `SpearsManager#canActivateAbility` (a readied spear), the
   Maces shape. Before the hit's bonus, so the activating hit skewers too.
4. Once per attack, not once per mob: while Skewer is on (`canUseSkewer`), the seam's spear arm records the hit in
   `platform/Skewer`, keyed by the player and the game tick: the struck mob's box (at the hit, before its knockback),
   the hit's boosted damage, the attacker's eye, look and the spear's hitbox margin. The first record of a tick
   schedules one `runLater(0)`, which fires the skewer after vanilla has struck everything in reach.
5. The line: it starts at the far side, along the look, of the **farthest** mob the attack struck and runs `Range`
   (3.0) blocks on. A mob is in it when its box, grown by the spear's hitbox margin, meets that segment. Taken: live
   hostile mobs (`isHostileAbilityTarget`, Shockwave's exclusions: never players, the player's pets, passive mobs or
   villagers) that this attack did not already strike, nearest first, at most `Max_Targets` (3). Each pays Spears'
   per-hit XP first (pre-hit health), then takes the damage the farthest struck mob took through `safeDealDamage`
   (no bonus twice, no second XP). The geometry and the pick are MC-free in `skills/spears/SkewerLine`.
6. `advanced.yml Skills.Spears.Skewer`: `Range 3.0` in (0, 8], `Max_Targets 3` in [1, 10]; out of range → the default
   with one load warning.
7. `/mcstats spears` gains `Skewer Length`. ModMenu cooldown slider, plaque `rank/spears_skewer` (generator).
8. `PlaceholderSuperAbilityTest`: the derived set is now **empty** and stays asserted empty, so a sixth placeholder
   fails it; its surface tests stay as the guard for that day (no test deleted).

**Proof:** unit: `SkewerLine` (start from the farthest struck, the range end, the margin, struck excluded, ineligible
skipped and not counted, nearest first, the cap), `SpearsManager` gates (not readied / readied / rank-locked / on),
`AdvancedConfig` range + defaults for both keys, the sneaking spear ready (`RangedReadyTest`), the tool map, the
activation arm (`MeleeSuperAbilityActivationTest`), `PlaceholderSuperAbilityTest` 1 → 0, sub-skill floors 115 → 116.
Gate 15 `spears.skewer`, a spear at Skewer's unlock, rolls OFF, the player facing +x level; sturdy armourless NoAI
creatures on the line: the struck zombie at 4.6 (inside the reach), a villager at 5.4, zombies at 6.2 and 7.0 (inside
the 3-block line), a zombie at 9.0 (past it). (1) a plain jab: only the struck zombie loses health, nothing readied or
on, Spears paid for it alone. (2) fresh creatures; a sneaking right-click (aimed at the sky) readies the spear; a jab:
Skewer on; the zombies at 6.2 and 7.0 each lose what the struck one lost; the villager and the zombie past the line
lose nothing; Spears paid for the three zombies. Mutations: M1 the spear's sneaking ready dropped, M2 the SPEAR
activation arm emptied, M3 the hostile filter dropped (the villager is struck), M4 no skewer fired (gate 15, mutant
jars); M5 the cap, M6 struck-mob exclusion, M7 the range end, M8 the Range check (unit). Gate 1 (common × 3 + loaders
26.3), gate 2, gate 14 + gate 15 `--only spears.skewer` (+ `--control`) on all four loaders at 26.3. Wiki + README +
caveat grep ("Not implemented", "placeholder").

**NOT doing in E.5:** a charge in the harness (a mounted charge's damage is speed-scaled and timing-bound; the charge
reaches the same seam arm as the jab, and that arm is what the scenario proves), knockback on the skewered, piercing
through blocks (the line ignores walls: it is 3 blocks), a particle trail, PvP.

- **RESULT (session 113, 2026-11-15): done.** In game, every loader at 26.3: a plain iron-spear jab on the zombie at 4.6
  readied nothing, turned nothing on, and only that zombie lost health (**3.8**); Spears paid legacy's figure for it. A
  sneaking right-click aimed at the sky readied the spear without turning Skewer on; the jab then turned it on; the
  zombie struck lost **3.8** and both zombies in the line lost **3.8** each; the villager in the line and the zombie past
  its end lost nothing; Spears paid legacy's figure for the three zombies.
  - Tests +19: `SkewerLineTest` 10 (no line without a strike; start at the farthest struck + range; struck order; range
    end; margin at the end and beside the line; struck excluded by id; ineligible skipped without using a place; nearest
    first + cap; a downward look), `SpearsManagerTest` 2, `AdvancedConfigTest` 3, `MeleeSuperAbilityActivationTest` 1
    (and the activation test now gives SPEAR a real `SpearsManager`: before, SPEAR was asserted inert against a null
    manager, which could not fail), `RangedReadyTest` 2, `MacesSpearsPassivesWikiTest` 1 (the Skewer row's range, cap,
    gesture, "a jab or a charge" and who it spares). Floors moved on purpose: 115 → 116 sub-skills,
    `PlaceholderSuperAbilityTest` one → **none** (asserted empty), `EXPECTED_COUNT` 217 → 218, tool map SPEARS null →
    SPEARS, `ItemUtilsTest` SPEARS case, settings id `abilities.cooldown_skewer`, plaque `rank/spears_skewer` generated
    (341 files; the other 340 unchanged in content).
  - Mutations 11/11 killed. Gate 15, Fabric 26.3 mutant jars (`s113/mut-g15-e5.sh`, each source restored and
    hash-checked before the game launched, node jar rebuilt after): M1 sneaking spear ready dropped → `(2) the sneaking
    right-click did not ready the spear`; M2 SPEAR activation arm emptied → `(2) the readied jab did not turn Skewer on`;
    M3 hostile filter dropped → `(2) Skewer struck the villager in the line (lost 3.800003)`; M4 no hit recorded →
    `(2) a zombie in the line lost 0.0`. Unit (`s113/mut_unit_e5.py`): M5 cap, M6 struck exclusion, M7 range end, M8
    the Range check, M9 farthest = last instead of max, M10 margin dropped, M11 the readied-spear gate, each by name.
  - Gate 2 exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2252 / 2248 / 2248** (E.4's 2233 / 2229 / 2229 + 19, as
    predicted), loaders 26.3 fabric / neoforge / forge = **54 / 18 / 29**; all 0 failures, 0 stale XML.
  - Gate 14 (`--self-test` exit 0) exit **0** on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 (26.3).
  - Gate 15 `--only spears.skewer` exit **0** on the same four cells; `--control` exit **0** on each (the scenario
    FAILED with mcMMO unhooked: `(1): Spears gained 0.0 XP`).
  - The 26.3 client cells' advanced / config / skillranks.yml (12 files) were proven parse-identical to HEAD's shipped
    files, backed up to `s113/yml-backup/` (cmp ok) and removed BEFORE gate 14; undo = copy back.
  - Not run, stated: gate 3 (no server boot path changed); the 26.1.x / 26.2 cells of gates 14 / 15 (the release proof
    runs every cell, full registry); in game: the charge (same seam arm; unit-covered geometry), the cap (the in-game
    line holds two zombies; `SkewerLineTest` + M5), a downward jab.

### 88.C — modded items and blocks: tag defaults + a mod-author file (session 114, Tier 2) — 🔄 IN PROGRESS (C.0 – C.5 done sessions 114 – 119; C.6a done session 120; C.6b next)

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

#### C.1 — namespace-correct keying (session 115) — ✅ DONE (local commit), NOT PUSHED; owner review next

**Owner, session 115:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.0. C.1 is this session's one milestone; stop after it for review.
**Restore point:** `24e332d81`.

**Plan.**
1. **One key rule, one place.** `util/text/RegistryKeys.key(String id)`, MC-free: a bare id or a `minecraft:` id →
   its path; any other namespace → the whole id, lower-cased. `platform/McKeys.of(Block | Item | ItemStack |
   EntityType | Identifier)` is the MC half. Every table mcMMO keys on a registry id (MaterialMapStore, BlockRules,
   repair / salvage, COTW, shake / treasure, conversions) now gets this key, so a vanilla id keys exactly as before and
   a modded id can never equal a vanilla row.
2. **`ConfigStringUtils`**: a non-`minecraft` id becomes its full lower-case id (`othermod:diamond_ore`, the YAML key a
   player writes, quoted); a vanilla id is unchanged (`Diamond_Ore`).
3. **Every key-producing namespace strip goes**: `ItemUtils.idPath`, `BlockUtils.idPath`, `BlockBreakListener.pathOf`,
   `BlastMiningListener.blockPath`, `SuperAbilityListener.blockPath / itemPath`, `RepairSalvageListener.itemPath`,
   `CallOfTheWildHandler`, `FishingListener` (catch XP, enchantable treasure, Shake), `FoodListener`,
   `HusbandryListener` ×2, `TamingListener`, `MobTiers`, `CombatUtils.weaponTier`, `SmeltingListener` ×2,
   `PlatformItem.getTypePath` callers (`AlchemyManager`, `SkillUtils`), `Materials.itemPath` + the repair / salvage
   material in `RepairConfig` / `SalvageConfig`, and the private strip helpers in `BlockBreakXp`, `HerbalismManager`,
   `MiningManager`.
4. **A ratchet test** scans `common/src/main/java` for a registry key turned into a bare path (`getKey(…).getPath()`,
   `identifier().getPath()`, `idOf(…).getPath()`, `getTypePath()`, a private strip helper) and fails on any line not
   on its allowlist, each allowlisted line with its reason. That is the test that fails when one call site regresses;
   unit tests alone would cover the helper, not the 25 callers.
5. **A bare YAML key that names no vanilla id but matches a loaded modded id's path** is WARNed by the existing
   unresolvable-row report, naming the namespaced spelling to use (C-D4).

**Decisions made while planning (mine):**
- **Explicit `0` / `false` for a namespaced key moves to C.2.** In C.1 there is no default for it to override, so
  "absent" and "0" both pay 0 and there is nothing to observe or test; C.2 adds it beside the defaults it beats.
- **Out of C.1, recorded:** enchantment ids (`FishingListener`'s whitelist strips them too: `othermod:mending` would
  match `Mending`) and potion ids are other registries; a follow-up row, not this stop.
- **Expected interim change (unpushed):** between C.1 and C.2 an unlisted modded MONSTER pays 0 (it used to pay its
  vanilla namesake's multiplier, or 0 if it had none); C.2 makes it 1.0.

**Proof:** unit (RegistryKeys, ConfigStringUtils, ExperienceConfig from YAML with a quoted namespaced key,
BlockBreakXp / CombatXp / MaterialMapStore on a modded key, the ratchet) + mutations (helper reverted to strip; one
call site reverted to `getPath()`); gate 2; gate 1 common ×3 + loaders 26.3; gate 15 **whole registry** on one 26.3
cell as the vanilla-regression check, since C.1 touches every skill's key path.

**RESULT (session 115, 2026-11-15/16, uncommitted tree on `24e332d81`):**
- Gate 2 `mixin-allow-audit --check` exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2268 / 2264 / 2264**, 0 failures,
  stale_xml 0 (E.5's 2252 / 2248 / 2248 + 16 new); fabric / neoforge / forge 26.3 = 54 / 18 / 29, 0 failures.
- Mutations **6 / 6 killed** (key strips every namespace; RepairSalvageListener back to `getPath()`; BlockBreakXp
  hand-strips; ConfigStringUtils capitalises a modded id; bare-key WARN dropped; bare-key detection never records).
  ⚠️ The first mutation run measured nothing (Python `bash` = WSL, no Gradle ran); the runner now calls
  `gradlew.bat` and reports HARNESS-ERROR on a missing fresh XML.
- Gate 14 exit 0 on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3.
- Gate 15 whole registry, fabric-26.3: run 1 killed at the 2400 s default (132 / 218 PASS, 0 FAIL; Open rows). Run 2
  (`CLIENT_CHECK_TIMEOUT=5400`): **214 PASS, 3 FAIL, 1 INCONCLUSIVE** (`combat.xp.every_entity` allay 16 XP for 7
  damage; `husbandry.brood` + `.rate` "hatched 0 chicks"; `fishing.ice_fishing` 1 of 3 not shown). The same jar,
  `--only` those four, **twice: 8 / 8 PASS**. None reads a registry key C.1 changed (brood = `EggHatchMixin` +
  `HusbandryManager`, untouched; allay keys `allay` as before), so this is order / world-state interference inside
  a whole-registry run, an Open row. ⚠️ Not proven against the pre-C.1 jar (a ~70 min run), stated as evidence.

#### C.2 — tag classification + tag defaults (session 116) — ✅ DONE (local commit), NOT PUSHED; owner review next

**Owner, session 116:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.1. C.2 is this session's one milestone; stop after it. Asked at the start:
1. **A modded weapon's tier** (Serrated Strikes / Skull Splitter target count): **durability ladder**. Its
   `max_damage` against the vanilla swords' and axes' own: the ladder is read from the live vanilla items at server
   start (lowest durability per tier), never pinned numbers; floor 1.
2. **Green Thumb replants a modded crop: yes**, for a crop whose block places from its own seed item
   (`Block#asItem`) and has an `age` property: final age = the wheat rule clamped below its max age.
**Restore point:** `4731d6116`.

**Measured (2026-11-16):** `c:ores` ships on every pinned build: Forge 62.0.9 / 63.0.2 / 64.x / 65.x / 66.x,
NeoForge 26.3.0.99, Fabric API's `fabric-convention-tags-v2` (required by our Fabric / Quilt jar). Item tags
`c:tools/bow|crossbow|mace|spear` on Fabric API + Forge, `c:tools/bow|crossbow|mace|trident` on NeoForge.

**Plan.**
1. **`config/compat/TagDefaults`, MC-free.** A snapshot built from plain strings: `item(id, tagIds, maxDamage)`,
   `block(id, tagIds, seedId, maxAge)`. It holds every rule: which tag means which class, ore tier (`needs_diamond` >
   `needs_iron` > `needs_stone` > none), the durability ladder (thresholds passed in), and **ignores `minecraft:` ids**
   (C-D3). Item classes: `minecraft:swords|axes|pickaxes|shovels|hoes|spears`, `minecraft:enchantable/bow|crossbow|
   trident|mace`, `c:tools/bow|crossbow|trident|mace|spear`, `minecraft:head_armor|chest_armor|leg_armor|foot_armor`.
   Blocks: ore = `c:ores` ∪ `minecraft:ores`; `minecraft:mineable/pickaxe`, `minecraft:leaves`, `minecraft:logs`,
   `minecraft:crops`. One installed instance (`install` / `current` / `reset`), `EMPTY` (disabled) by default.
2. **`mc/compat/TagDefaultsScan`** at server start, after `ConfigBootstrap.loadAll`: walks `BuiltInRegistries.ITEM`
   and `BLOCK`, hands each non-`minecraft` entry's tag ids, `max_damage`, seed and max age to the builder, installs
   the snapshot, logs one INFO summary (counts per class, plus `#minecraft:swords`' **vanilla** member count, which is
   non-zero only if tags are bound: the in-game proof the scan read real tags). Any throw → ERROR + `EMPTY`
   installed (fail closed: no defaults, vanilla untouched). `Mod_Defaults.Enabled: false` → `EMPTY`. Reset at stop.
3. **Consumers**, each `YAML → (C.3: mod files) → TagDefaults`, for namespaced keys only:
   - `MaterialMapStore.is*` (sword … mace, tool, armor, ore, intended-tool pickaxe, Tree Feller destructible) and
     `getWeaponTier` consult the snapshot after the vanilla set.
   - `ExperienceConfig.getXp`: an explicit YAML row wins **including `0`** for a namespaced key (C.1's moved item);
     else Mining ore tier XP / Woodcutting log / Herbalism crop from new `experience.yml` keys `Mod_Defaults.*`.
     Super Breaker, Tree Feller and Green Terra follow from XP as they do for vanilla.
   - `GeneralConfig.getDoubleDropsEnabled` / `getWoodcuttingDoubleDropsEnabled`: an explicit row wins **including
     `false`**; else on for a defaulted ore / log / crop, per `config.yml` `Mod_Defaults.Bonus_Drops.<Skill>`.
   - `CombatXp.baseXp`: an unlisted modded MONSTER pays `Mod_Defaults.Combat.Monster` (1.0); vanilla unlisted stays 0.
   - Green Thumb: `getGreenThumbReplantMaterial` / `resolveGreenThumbReplant` fall back to the snapshot's crop seed /
     max age.
4. **Keys** (back-filled into an existing file by `ConfigLoader`): `config.yml` `Mod_Defaults.Enabled`,
   `Mod_Defaults.Bonus_Drops.Mining|Woodcutting|Herbalism`; `experience.yml` `Mod_Defaults.Mining.Ore_Needs_Diamond_Tool
   2400 / Ore_Needs_Iron_Tool 1300 / Ore_Needs_Stone_Tool 900 / Ore 400`, `Mod_Defaults.Woodcutting.Log 70`,
   `Mod_Defaults.Herbalism.Crop 50`, `Mod_Defaults.Combat.Monster 1.0`.

**Proof:** unit (`TagDefaultsTest` over fake tag views: every class, ore tier order, ladder + floor, `minecraft:` ids
ignored, empty / disabled; consumer tests: modded ore XP per tier, explicit `0` / `false` beat the default, vanilla
unlisted unchanged, modded monster 1.0, modded sword is a sword with its ladder tier, BlockBreakXp branches; a
harness test that every vanilla sword / axe fed through the live ladder gets its own tier) + mutations; gate 2;
gate 1 common ×3 + loaders 26.3; gate 14 on 4 loaders × 26.3 with the summary line read from each log (the scan runs
on every loader's server-start event, which is per-loader timing); gate 15 `--only` mining, woodcutting, herbalism,
swords, axes, combat on one 26.3 cell (vanilla regression; modded content in game is C.6).
**C.6 gains** a `compat.crop` scenario (modded crop XP + replant) and `compat.weapon_tier`.

**RESULT (session 116, 2026-11-16, uncommitted tree on `4731d6116`):**
- Gate 2 `mixin-allow-audit --check` exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2292 / 2288 / 2288**, 0 failures,
  stale_xml 0 (C.1 + TagDefaultsTest 11, ModDefaultsTest 9, ModdedCropReplantTest 3, TagDefaultsScanLadderTest 1);
  fabric / neoforge / forge 26.3 = 54 / 18 / 29, 0 failures.
- Mutations **12 / 12 killed** (explicit 0 dropped; getXp ignores defaults; explicit `false` ignored; monster default
  dropped; isSword / getWeaponTier ignore modded; builder accepts `minecraft:`; iron ore reads stone; ladder `>` for
  `>=`; replant clamp dropped; scan ladder takes max; modded crop never replants). Scan-not-called is gate 14's.
- Gate 14 exit 0 on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3, and on **each** the scan's
  server-start line: `tags bound: #minecraft:swords has 7 vanilla members`, ladder `[0, 32, 131, 250, 1561, 2031]`, no
  ERROR. So tags are bound at server start on all four loaders (measured, not assumed).
- Gate 15 `--only mining.,woodcutting.,herbalism.,swords.,axes.,combat.` on fabric-26.3: **50 / 50 PASS** (vanilla
  regression; modded content in game is C.6).
- ⚠️ First gate 14 run went red: **"config.yml / experience.yml changed during the run"**. I had skipped the E.x YAML
  reset, reasoning that `ConfigLoader` back-fills new keys; that back-fill IS the change the gate refuses. Reset the 16
  cell files (each parse-identical to a shipped copy; byte-verified backups in scratchpad s116 `yml-backup/`), re-ran:
  green. Any stop that adds a shipped YAML key needs the reset (gotchas.md 2026-11-16).

**NOT doing in C.2:** repair / salvage (C.4); mod files (C.3); Excavation / `mineable/shovel` defaults (no reliable
tag, 88.C NOT doing); modded `isEnchantable` (fishing treasure, outside scope); re-scan on `/reload`.

#### C.3 — schema v1 reader + precedence + `CompatLoader` for XP, bonus drops, combat (session 117) — ✅ DONE (local commit), NOT PUSHED; owner review next

**Owner, session 117:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.2. C.3 is this session's one milestone; stop after it. No owner-level question was
open (schema, precedence and scope were fixed at C.0); the decisions below are mine.
**Restore point:** `be7841a13`.

**Measured (2026-11-16, javap on every node):** `ResourceManager.listResourceStacks(String, …)` / `listPacks()` /
`Resource.sourcePackId()` / `openAsReader()` / `MinecraftServer.getResourceManager()` on 26.1.2, 26.2 and 26.3. 🔑 The
filter parameter **changed type**: `Predicate<Identifier>` on 26.1.2 / 26.2, `ResourceManager.Selector`
(`boolean isIncluded(Identifier)`, functional) on 26.3, so a lambda compiles on all three and a method reference
typed as either does not. `HolderGetter.get(TagKey)` → `Optional<HolderSet.Named>` on every node (an absent tag is
told apart from an empty one). Gson is on `common`'s classpath via Minecraft (no new dependency). mcMMO registers no
content of its own, so the dev server has no non-`minecraft` id: an **accepted** entry in a real server is C.6's
(probe fixtures); C.3 proves the reading, tag lookup and rejection paths in a real server.

**Plan.**
1. **`config/compat/CompatFile`, MC-free.** Parses one document with Gson's streaming `JsonReader` into its own tree
   (strict, the whole document consumed), so a **duplicate key** is seen and WARNed (Gson's tree silently keeps the
   last). Validates against schema v1 (C-D5) and an `Ids` view (`exists(kind, id)`, `tag(kind, tagId)` → members or
   `null` for no such tag). Output: values (table, skill, key, number, `fromTag`) + diagnostics (level, message), never
   a log call, so every rejection path is asserted in a unit test.
   - **Whole file refused (ERROR):** not JSON, trailing content, top level not an object, `format` missing / not an
     integer / `< 1` / **`> 1`** (a newer file is refused, never half-read).
   - **WARN, skipped, rest kept:** unknown top-level table; `$schema` is accepted silently (C.7 ships a JSON Schema
     editors link to); unknown or wrong-table skill (`block_xp`: mining, woodcutting, excavation, herbalism;
     `bonus_drops`: mining, woodcutting, herbalism); a table of the wrong JSON type; an entry with no namespace, bad
     characters, a `minecraft:` id, an id no registry has, a tag that does not exist, a non-integer / non-positive /
     out-of-range XP, a non-positive combat multiplier, a non-string `bonus_drops` member; a duplicate key.
   - **INFO:** a tag's `minecraft:` members skipped (C-D3) and the count it expanded to; `repair` / `salvage` present
     (known v1 tables, applied from C.4: until then counted and named, never silently dropped); one summary per file.
   - **WARN cap:** at most 25 per file, then one line with the remaining count (a modpack file naming 200 absent mods
     would otherwise bury the log); the full list at DEBUG. The count is exact, so no rejection is silent.
   - **Within one file:** a direct id beats a tag that also covers it; two tags covering one id, the later wins.
2. **`config/compat/CompatTable`, MC-free.** Merges the files in pack order per (table, skill, key), each value
   carrying its **source** (file id + pack id, for C.5's inspect). 🔑 **Specificity first, then order:** a direct entry
   beats any tag expansion from any file; between two of the same specificity the later file wins and the override is
   logged naming both files and both values. Rejected: pure "later file wins" (a modpack's `#c:ores: 500` would
   flatten every mod's own explicit ore value, each logged, with no way back but a YAML row per ore). Installed like
   `TagDefaults` (`current` / `install` / `reset`, `EMPTY`). Also the file order rule (`order`: pack priority index,
   then id), pure, so it is unit-tested.
3. **`mc/compat/CompatLoader`** at server start, after `TagDefaultsScan`: `listResourceStacks("mcmmo/compat", *.json)`
   (a same-path file in a higher pack replaces a lower one, as for every data pack file; INFO names the shadowed
   pack), `Ids` over `BuiltInRegistries.BLOCK` / `ENTITY_TYPE` and their bound tags, logs every diagnostic under
   `mcMMO/ModCompat`, installs the table, one INFO summary (files read / refused, values per table; "no mod compat
   files" when none, which gate 14 reads on each loader). An unreadable file → ERROR, that file skipped. Any other
   throw → ERROR + `EMPTY` (fail closed: mod files ignored, defaults and vanilla untouched). Reset at stop.
4. **Consumers** (namespaced keys only; a file never holds a `minecraft:` key):
   - `ExperienceConfig.getXp`: YAML row (0 included) → **file** → tag default. `doesBlockGiveSkillXP`, Super Breaker,
     Tree Feller and Green Terra follow from it as they do for vanilla.
   - `GeneralConfig.getDoubleDropsEnabled`: YAML row (`false` included) → **file** (listed = on) → tag default.
   - `CombatXp.baseXp`: YAML row → **file** → today's fallback (MONSTER: modded default / vanilla 0; ANIMAL: `Animals`;
     OTHER: 1.0).

**Proof:** unit (`CompatFileTest`: every refusal and rejection path above produces its diagnostic and keeps the rest;
`CompatTableTest`: pack order, specificity, override line names both files, order rule, `EMPTY`; `ModCompatFileTest`:
YAML 0 / `false` beats the file, file beats the tag default, vanilla untouched, combat per category) + mutations;
gate 2; gate 1 common ×3 + loaders 26.3; gate 14 on 4 loaders × 26.3 with the summary line read from each log;
**dev-server smoke** on 26.3 with a temporary world data pack (a `format: 2` file refused, a `minecraft:` id and an
absent mod's id rejected, `#minecraft:logs` expanded against the live bound tag with its vanilla members skipped),
`@expect` on each line; gate 15 `--only mining.,woodcutting.,herbalism.,excavation.,swords.,axes.,combat.` on one
26.3 cell (vanilla regression). No new YAML key, so no cell YAML reset is owed (checked before gate 14 anyway).

**Rollback:** one local commit, `git revert`s cleanly (two new packages' files + three getter edits + one call in
`McMMOMod`). The dev-smoke data pack is a new directory I create under `run/server/world/datapacks/`; I remove exactly
that directory after the run (a copy stays in the session scratchpad).

**RESULT (session 117, 2026-11-16, uncommitted tree on `be7841a13`):**
- Gate 2 `mixin-allow-audit --check` exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2341 / 2337 / 2337**, 0 failures,
  stale_xml 0 (C.2 + CompatFileTest 33, CompatTableTest 8, CompatLoaderIdsTest 2, ModCompatFileTest 6); fabric /
  neoforge / forge 26.3 = 54 / 18 / 29, 0 failures.
- 🔑 The first gate 1 run went red on **C.1's `RegistryKeyRatchetTest`**: three new lines matched its strip pattern
  (`CompatFile`'s no-namespace colon test and `JsonReader.getPath()`, `CompatLoader`'s `*.json` resource filter). None
  keys a table; each is now on `ALLOWED` with its reason and exact count (a fourth hit in either file still fails).
  The ratchet did its job: my targeted run had not included `guards/`.
- Mutations **15 / 15 killed** (newer format accepted; `minecraft:` id accepted; tag keeps vanilla members; duplicate
  key unseen; tag beats direct in a file; 0 XP / 0 multiplier accepted; WARN cap off; earlier pack wins; specificity
  ignored; order ignores pack; skill case-sensitive; getXp / bonus drops ignore the file; combat file beats YAML).
  Not mutated: `CompatLoader`'s top-of-stack pick (vanilla's same-path rule; C.6's fixtures can cover it).
- **Dev-server smoke** fabric 26.3 exit 0 with a temporary world data pack: `format: 2` file refused whole (the one
  `@allow-error`), `minecraft:stone` / `minecraft:zombie` rejected, `absentmod:ruby_ore` and `#absentmod:ores`
  rejected, **`#minecraft:logs` expanded against the live bound tag with 48 vanilla members skipped,
  `#minecraft:skeletons` with 6**, `repair` counted, summary `1 read, 1 refused`. The pack was removed after (⚠️ the
  node's run dir is `run/fabric/26.3/server`, not `run/server`: gotchas.md 2026-11-16).
- Gate 14 exit 0 on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3, each console with the
  scan line (tags bound) **and** `No mod compat files … in this world's data packs.` and no compat ERROR: the new
  server-start path runs on all four loaders. Cell YAML checked first: parse-identical to shipped, no reset owed.
- Gate 15 `--only mining.,woodcutting.,herbalism.,excavation.,swords.,axes.,combat.` on fabric-26.3: **53 / 53 PASS**.
- Docs: `wiki/Configuration.md` gains one paragraph (row → mod file → tag default; vanilla never changed by a file).

**NOT doing in C.3:** repair / salvage application (C.4: read, counted, named, not applied); `/mcmmo inspect` (C.5,
the sources are stored for it); in-game fixtures for an accepted entry (C.6); docs and the JSON Schema (C.7); a
`config.yml` switch to ignore every mod file (per-entry YAML rows already win; additive later if asked); re-reading on
`/reload`.

#### C.4 — Repair + Salvage for modded gear: automatic (component + recipe count) and mod-file entries (session 118) — ✅ DONE (local commit), NOT PUSHED; owner review next

**Owner, session 118:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.3. C.4 is this session's one milestone; stop after it. Asked at the start:
1. **Automatic Salvage level: match vanilla.** A modded item's automatic Salvage minimum level is the lowest
   `MinimumLevel` vanilla Salvage requires for gear with the **same salvage material**, read from the live
   salvage table (diamond 50, iron 0); a material no vanilla salvageable uses → 0.
2. **Two new off switches:** `config.yml` `Mod_Defaults.Repair` and `Mod_Defaults.Salvage`, both `true`. Off means no
   automatic entries; YAML rows and mod-file entries still apply. (`Mod_Defaults.Enabled: false` turns both off too.)
**Restore point:** `27ec43637`.

**Measured (2026-11-16, javap on 26.1.2 / 26.2 / 26.3, identical on all three):** `MinecraftServer.getRecipeManager()`
→ `RecipeManager.getRecipes()` (`Collection<RecipeHolder<?>>`), `RecipeHolder.value()`, `Recipe.getType()`,
`Recipe.placementInfo()` → `PlacementInfo.ingredients()` / `isImpossibleToPlace()`, `Recipe.display()` →
`RecipeDisplay.result()` (`SlotDisplay`: `ItemSlotDisplay.item()` / `ItemStackSlotDisplay.stack()` →
`ItemStackTemplate.item()` + `count()`), `SmithingTransformRecipe.additionIngredient()` (`Optional<Ingredient>`),
`Ingredient.items()` (`Stream<Holder<Item>>`), `DataComponents.REPAIRABLE` → `Repairable.items()` (`HolderSet<Item>`,
`stream()`). A recipe's own result field is private on every node, so the result is read from its public `display()`.
⚠️ `Repairable` / `Salvageable` hold durability as a **`short`**: a modded `max_damage` above 32767 would wrap negative.

**Plan.**
1. **`CompatFile`: the `repair` and `salvage` tables are applied** (no longer "read, not applied"). New `Kind.ITEM`;
   `Table.REPAIR` / `Table.SALVAGE`, keyed by item id or `#item tag` (direct beats tag, as for every table). An entry
   is an object: `material` (required, an item id that exists; a `minecraft:` material is fine, only the **key** must
   not be vanilla), `minimum_level` (whole ≥ 0), `xp_multiplier` (> 0), and `minimum_quantity` (repair) /
   `maximum_quantity` (salvage) (whole ≥ 1). An unstated optional field takes the automatic value (step 3). WARN +
   entry skipped: not an object, no / bad / absent `material`, a bad field value, the keyed item has no durability
   (`max_damage` 0) or more than 32767. WARN + field ignored, entry kept: an unknown field (forward-compatible). `Ids`
   gains `maxDamage(itemId)`. `Value` / `CompatTable.Entry` carry a `Gear` (the parsed fields) for these two tables;
   an override between files compares the whole `Gear`.
2. **`config/compat/GearDefaults`, MC-free, the count rule (C-D6).** Built from plain strings: each modded item's
   `max_damage` and its `repairable` set (in the set's order); each crafting / smithing recipe whose result is one of
   those items: result id, result count, and per ingredient slot the item ids it accepts (crafting: every
   `placementInfo` slot; smithing: the addition slot only). `count(item, material)` = the **smallest** number of slots
   accepting `material` over the recipes producing `item` with result count 1 (a recipe making 2 is skipped: gear does
   not stack, and halving a slot count is how a salvage would mint); 0 when none.
   - **Automatic Salvage** (switch on, item not vanilla, has a set): material = the first set member some recipe
     counts > 0; quantity = that count. None → **not salvageable**, counted, and the reason kept for C.5's inspect.
   - **Automatic Repair** (switch on, item not vanilla, has a set): material = the salvage material when there is
     one, else the set's first member; minimum quantity = `count`, else the suffix table
     (`SkillUtils.getRepairAndSalvageQuantities`), else 1; minimum level 0; XP multiplier 1.
   - **Material family** (Repair XP `Experience_Values.Repair.<Family>`): the `MaterialType` the live vanilla
     repair table uses most for that same repair material (iron_ingot → Iron), else `OTHER`. **Salvage level floor**
     (owner answer 1): the lowest `MinimumLevel` of the live vanilla salvageables with that salvage material, else 0.
   - `max_damage` > 32767 → refused, counted (the anvil's vanilla repair is untouched).
3. **Precedence, per item: YAML row → mod file → automatic.** A file entry's unstated fields are filled from the
   automatic values for **its** material (`count(item, file material)`); a salvage entry that has no
   `maximum_quantity` and no recipe consuming its material falls back to the suffix table, else is skipped with a WARN
   naming the field to add (never a guessed count).
4. **`mc/compat/GearScan`** at server start, after `CompatLoader`: walks `BuiltInRegistries.ITEM` for non-`minecraft`
   items with `max_damage > 0`, reads `REPAIRABLE`, and `getRecipes()` of type `CRAFTING` / `SMITHING` (smithing:
   `SmithingTransformRecipe` only); registers the resolved entries into the session's `RepairableManager` /
   `SalvageableManager` **only for keys the YAML did not register** (so the YAML wins by construction, and every
   reader of the managers — anvil, `/repair`, `/salvage`, max-durability — sees them). One INFO summary (files /
   automatic / refused per table). 🔑 **A self-check measured in game:** the same count rule run over the **vanilla**
   gear in `repair.vanilla.yml` whose shipped material is in its own `repairable` set, compared with the shipped
   quantity: `recipe count check: N vanilla items agree, M differ [...]`. Not applied to vanilla (C-D3); it proves the
   recipe reader on every loader's gate 14. Any throw → ERROR, nothing registered (fail closed: YAML entries stand).

**Proof:** unit (`GearDefaultsTest`: shaped / shapeless / smithing counts, smallest over recipes, result count 2
skipped, first counted set member, no recipe → not salvageable with reason, repair suffix / 1 fallback, family and
level floor from the vanilla tables, 32767 cap, `minecraft:` ignored, switches off; `CompatFileTest` + `CompatTableTest`:
every new rejection path, tag expansion over items, gear override logged; precedence: YAML beats file beats automatic,
file fields filled from automatic) + mutations; gate 2; gate 1 common ×3 + loaders 26.3; dev-server smoke on fabric
26.3 (`@expect` the self-check line with `0 differ`, and a temporary world data pack's repair / salvage entries
rejected for an absent mod's item and a `minecraft:` key); gate 14 on 4 loaders × 26.3 with the GearScan line read
from each (🔴 new `config.yml` keys: cell YAML reset first, gotchas 2026-11-16); gate 15 `--only repair.,salvage.`
on one 26.3 cell (vanilla regression; modded gear in game is C.6).

**Rollback:** one local commit, `git revert`s cleanly. The cell YAML reset keeps byte-verified backups in the session
scratchpad (undo = copy back). The dev-smoke data pack goes under `run/fabric/26.3/server/world/datapacks/` and that one
directory is removed after (copy in scratchpad).

**RESULT (session 118, 2026-11-16, uncommitted tree on `27ec43637`):**
- Gate 2 `mixin-allow-audit --check` exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2379 / 2375 / 2375**, 0 failures,
  stale_xml 0 (C.3 + GearDefaultsTest 19, CompatFileTest +16 (17 new, the "not applied" test retired), CompatTableTest 1,
  CompatLoaderIdsTest 1, ModDefaultsTest 1); fabric / neoforge / forge 26.3 = 54 / 18 / 29, 0 failures.
- Mutations **23 / 23 killed** (two-result recipe counted; count takes largest; every slot counted; salvage material
  ignores recipes; level floor ignored / takes highest; family reads modded rows; too-durable resolved; YAML row
  ignored; file entry ignored; salvage switch ignored; file salvage quantity guessed; repair qty ignores count;
  vanilla resolved; self-check always agrees; gear durability unchecked; tag keeps undamageable; unknown field silent;
  material existence unchecked; quantity 0 accepted; gear override silent; master switch ignored; `LiveIds.maxDamage`
  constant). 🔑 **M13 survived first**: the only Repair-count assertion used a number equal to the `_sword` suffix
  fallback, so a count-ignoring resolver passed. Two assertions where count and suffix disagree killed it (gotchas).
  Not mutated: `GearScan` (MC-typed; its reader is proven by the self-check line below on every loader).
- **Dev-server smoke** fabric 26.3 exit 0 with a temporary world data pack: a `minecraft:` key, an absent mod's item,
  an absent item tag and an absent material rejected by name, `#minecraft:swords` expanded against the live bound item
  tag (7 vanilla members skipped), summary `repair 0, salvage 0`, and GearScan's summary + self-check. Pack removed.
- 🔑 **Self-check, measured in game** (the count rule over vanilla gear vs `repair.vanilla.yml`): **57 agree, 1 differs
  `[mace 1 (shipped 4)]`, 1 no recipe `[elytra]`, 18 not comparable**, 78 crafting / smithing recipes read. The mace
  row is a deliberate shipped value (4 breeze rods, upstream), not a reader defect; the chain pins exactly this line.
- Cell YAML reset first (16 files, each parse-identical to shipped; byte-verified backups s118 `yml-backup/`). Gate 14
  exit 0 on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3, each console with the scan, compat
  and GearScan lines and the identical self-check line, no ERROR: the recipe reader runs and agrees on all four loaders.
- Gate 15 `--only repair.,salvage.` on fabric-26.3: **12 / 12 PASS** (vanilla regression, incl. `repair.xp.every_item`
  and `salvage.every_item`; modded gear in game is C.6).
- Docs: `wiki/Configuration.md`: the two keys in the `config.yml` block and one paragraph on modded gear at the anvils.

**NOT doing in C.4:** `/mcmmo inspect` (C.5; the not-salvageable reason is kept for it); in-game modded fixtures
(C.6); docs + JSON Schema (C.7); fixing the `short` durability for a **YAML** row naming an item above 32767 (pre-existing,
an Open row); a "not salvageable" value in a mod file; accepting any member of a multi-item repair set at the anvil
(Repair consumes one named material, as vanilla rows do).

#### C.5 — `/mcmmo inspect` (session 119) — ✅ DONE (local commit), NOT PUSHED; owner review next

**Owner, session 119:** *"continue with the project, ask any questions early, you make the major technical
decisions"*: taken as the yes on C.4. C.5 is this session's one milestone; stop after it. Asked at the start:
1. **A by-id form too:** `/mcmmo inspect block|item|entity <id>` beside the look-at form; runs from the console.
2. **Verbosity:** every table with a value on its own line with its source; every empty table on **one** gray
   `none:` line, so "why does my ore pay nothing?" still has an answer.
**Restore point:** `9278b4383`.

**Plan.**
1. 🔑 **One resolution, two readers (my decision).** `inspect` must never show a value the game does not use, so the
   getters themselves become "value **and** source", and both gameplay and `inspect` read that one answer:
   `config/compat/Sourced<T>` (MC-free: value, `Origin` = `YAML | MOD_FILE | TAG_DEFAULT | AUTOMATIC | BUILT_IN | NONE`,
   a detail string). `ExperienceConfig.xpSourced(skill, key)` (getXp delegates), `GeneralConfig.bonusDropsSourced`
   (getDoubleDropsEnabled delegates), `CombatXp.baseSourced(id, category)` (baseXp delegates). Rejected: a separate
   inspect-only resolver re-asking each layer (a second copy of the precedence that drifts silently).
2. **`config/compat/Inspection`, MC-free:** the rows for one block / item / entity key from those resolvers plus
   `TagDefaults` (a modded id's tag classes, ore tier, log / leaves / crop), `MaterialMapStore` (an item's classes and
   tier) and the Repair / Salvage managers with `GearDefaults.Resolution` origins (+ `notSalvageableReason`) and the
   mod file's `CompatTable.Source`. Output: value rows + one `none` row. Source labels: `experience.yml`, `config.yml`,
   `repair.vanilla.yml`, `mod file <id> (pack <name>)` (+ `via #tag`), `default: <tags> -> <the key that sets it>`,
   `automatic: repairable component + recipe count`, `built in: <why>`, `none` (+ why when it is a switch).
3. **Command** (`McMMOCommands`): `/mcmmo inspect` (player: held item, block looked at within 5 blocks, entity looked at
   within 5 blocks; nothing → a failure line saying what to do) and `/mcmmo inspect block|item|entity <id>` (any
   source, id suggestions from the live registries; unknown id → failure naming it). Ungated (read-only, as `/mcmmo`).
   A by-id entity's category (MONSTER / ANIMAL / OTHER) comes from a transient instance (`EntityType.create`, never
   added to the level) through the same `categoryOf` the combat path uses; a throw → WARN logged + the type's spawn
   category, labelled as estimated.
4. **Locale:** `Commands.Inspect.*` in `locale_en_US.properties` (headers, the none line, failures).

**Proof:** unit (`InspectionTest` over the real bundled YAML + a tag view + a compat table: every `Origin` reached
for every table, the label text, the none line; a test that `xpSourced`/`bonusDropsSourced`/`baseSourced` values
equal the old getters' over every case) + mutations; `McMMOCommandsTest` (the `inspect` subtree registered, ungated);
gate 2; gate 1 common ×3 + loaders 26.3; dev-server smoke fabric 26.3 (console: `mcmmo inspect block
minecraft:diamond_ore` → `experience.yml`, `mcmmo inspect entity minecraft:zombie`, an unknown id refused, bare
`mcmmo inspect` → player required); gate 14 on 4 loaders × 26.3 (no new YAML keys, so no cell reset needed; checked
by grep before); gate 15 not needed (no gameplay path changes behaviour; the refactored getters are pinned by the
equality test and gate 1) — a `--only mining.,woodcutting.,herbalism.` run on one cell anyway as the regression.

**Rollback:** one local commit, `git revert`s cleanly. No data, no YAML key, no world change.

**RESULT (session 119, 2026-11-16, uncommitted tree on `9278b4383`):**
- Gate 2 `mixin-allow-audit --check` exit 0. Gate 1: common 26.3 / 26.2 / 26.1.2 = **2402 / 2398 / 2398**, 0 failures,
  stale_xml 0 (C.4 + InspectionTest 21 + McMMOCommandsTest 2); fabric / neoforge / forge 26.3 = 54 / 18 / 29, 0 failures.
- Mutations **22 / 22 killed** (YAML row labelled none; vanilla 0 row reads none; file XP skipped; `via #tag` dropped;
  bonus-drop file mislabelled; Animals row mislabelled; modded-monster default flipped; none line takes set rows;
  reasons not de-duplicated; AUTOMATIC / FILE gear origin ignored; not-salvageable reason dropped; vanilla class
  labelled as tags; tier for every item; inspect reads another key; CREATURE estimated OTHER; blank source accepted;
  Lily_Pad rule dropped; estimated label lost; ore-tier label constant; ore key swapped; subtree not registered).
  🔑 **M20 survived first**: the only tier label asserted was iron, so a label hard-coding "iron" passed. A stone and a
  no-tier ore with their own labels killed it (gotchas: the same shape as C.4's M13).
- **Dev-server smoke** fabric 26.3 exit 0 from the console: `diamond_ore` → `Mining XP: 2400 - experience.yml
  Experience_Values.Mining.Diamond_Ore`, the bonus-drop row, `Block class: ore, pickaxe block (Super Breaker)`, and ONE
  `none:` line for five tables with two reasons; `iron_sword` → class, tier 3, `Repair: iron_ingot x2, level 0, XP x0.5 -
  repair.vanilla.yml iron_sword` and its Salvage row; zombie / cow → category from a transient instance (never
  "estimated") + multiplier with its row; an unknown id refused by name; bare `inspect` → player required; no `!key!`.
- Gate 14 exit 0 on Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 × 26.3 (scan, compat, GearScan and the
  identical self-check line on each). Cell YAML: dry run 16 identical, **0 refused** (no key changed; nothing removed).
- Gate 15 `--only mining.,woodcutting.,herbalism.,excavation.,combat.xp.` on fabric-26.3: **42 / 42 PASS** (the rewritten
  getters' regression).
- ⚠️ **Not proven at runtime: the look-at form** (held item + `pick` + `ProjectileUtil.getEntityHitResult`). It needs a
  player; it compiles on all three nodes and its rows come from the same `Inspection` the by-id form proved. Moved to
  C.6 (a real-player scenario), not claimed here.
- Docs: `wiki/Commands.md` (row + section), README row, `Configuration.md` pointer; caveat pass: upstream's `/inspect`
  stays "not ported" on three pages, now saying it is not `/mcmmo inspect`.

**NOT doing in C.5:** in-game modded fixtures (C.6); docs page (C.7, one `Configuration.md` line here only);
inspect of Smelting / Alchemy / Fishing / treasures (outside 88.C's tables); clickable chat; a permission node.

#### C.6 — in-game modded fixtures + `compat.*` scenarios (session 120) — 🔄 IN PROGRESS: C.6a ✅ DONE (local commit), C.6b next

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

**Rollback:** each stop is one local commit that `git revert`s cleanly (probe source + data, scenario sweeps, a test).
Nothing in mcMMO's shipped jar changes in C.6a. Cell YAML: dry-run checked before gate 14 (no new key expected).

**NOT doing in C.6:** probe content on a player's install (never); the fixtures on 26.1.2 / 26.2 at runtime (they
compile there; gate 15 on 26.3, as C.2 – C.5); a YAML-row-beats-file scenario (unit-proven since C.3: there is no
in-memory override for `experience.yml` and adding one is test plumbing, not a feature); modded content in the
vanilla sweeps.

**NOT doing in 88.C:** `/reload` / mid-session `/datapack enable` re-reads (a per-world-session read, like the YAML);
tables beyond the owner's scope (Smelting / Alchemy / Fishing loot / treasures / Excavation XP for modded soil, which
has no reliable tag): each is an additive table later, no format bump; letting a mod file change any `minecraft:` id;
legacy's `mods/*.yml` server-owner files; a GUI; any frozen band.

---

## §89 — the ninth archive: §87's finished stops out — ✅ DONE (local commit)

**Owner, 2026-11-13 (session 94):** *"cleanup and aarchive the old items in todo as its getting bloated, and give me a
rough overviewe of wwhats left in thee todo list."* Verbatim, on the precedent of §82 and §86 (the owner chose verbatim
at §86).

**Rollback anchors:** HEAD `1748aae7c`, `TODO.md` blob `acd8b0e06` (4,340 lines, LF). Undo while unpushed:
`git checkout 1748aae7c -- TODO.md` and delete the one new archive file (new, so nothing else is lost).

**Plan:** move VERBATIM to `plans/completed/TODO-multiversion-through-section-87-E7a-2.md`: 85.I's M28 / M29 blocks,
§86, §87's 87.A – 87.D3 and 87.E1 – 87.E7a-2, and the one closed `[x]` open row. Keep live: §85's owner text, rulings,
plan and risks (85.J – 85.M are ahead); §87's header, 87.E0's inventory and stops (E7a-3 – E9 are ahead), 87.E7a-3 and
the scenario table; §88; *Open rows*, the ship gate, risks, rules. One closed-sections row per finished group. Verify:
every moved block byte-exact in the archive, and every non-blank line of the old file in the new file or the archive.

**Corrected while moving (live text only):** 87.E0's Axes row still read 🆕 after E7a-2 covered it (totals 81 / 1 / 29
→ 85 / 1 / 25); the *Open rows* §87 row still said *"87.D – F next"*; 87.E7a-3 cited E7a2-M6, which moved, so the
measurement is restated there.

**NOT doing:** renumbering (source comments cite `TODO.md §87.x` hundreds of times; every one resolves through the
archive); editing archived text; touching any frozen band's copy; any code.

- **RESULT (session 94, 2026-11-13): `TODO.md` 4,340 → ~890 lines (489 KB → ~100 KB); the ninth archive holds the
  3,511 moved lines verbatim.** Checked by the splitter: each moved block is a byte-exact block of the archive, and of
  the old file's non-blank lines every one is in the new `TODO.md` or the archive except **exactly the ten rewritten on
  purpose** (the archive count, the `§n` resolution sentence, 87.E0's Axes row and totals line, 87.E7a-3's first line,
  the five lines of the *Open rows* §87 row). No test or script reads `TODO.md` as a file; code cites it in comments
  only, and every cited section resolves (live, or in an archive). Splitter: session-94 scratchpad `todo89/split.py`
  (dry-run default, temp file + replace, refuses an existing archive).

---

## Open rows — everything not done, in one place

*Collected by §86 from the closed sections they were raised in. Each was checked against the code before it was
carried (the Fabric installer literal, both 85.B script bugs and the audit's MISSING row are already fixed, and
stayed in the archive).*

**The §85 work still ahead:** 85.I is done (M29 C, session 66); **§87** (owner ruling, session 66) done in session 102. **Ruling 39
(session 103): every row here is done before 2.0.0 ships**, in the order of §90's *The road to 2.0*: §90, §88, these rows, then
85.J release plumbing (2.0.0), 85.K `master` strip, 85.L the old per-line releases, 85.M docs.

- [x] ✅ **§87 — in-game feature tests on every loader × version** (owner, session 66). 87.A – 87.E7a-2 done
      (sessions 67 – 93; closed-sections table). The code of E7a-3, E7b, E8 and E9 is done (R1 – R4, sessions 95 –
      97), proven in game by T1 (session 98) and T2 (session 99: gates 1, 2, 3 + 14, the grid ×21, control, the seven
      mutation batches; RESULT under "T"). 87.F F1 done (gate 6's four checks in gate 15; D-87F-1, Forge spawner mobs unmarked, fixed: `92e2f9153`). 87.F F2 done (session 102): gate 15 is a ship gate in AGENTS.md, gate 6 deleted (ruling 38). Per-stop grids run `--only` that stop's skills (owner, session 71); 85.J runs the whole registry.
- [ ] 🔴 **Gate 15's default client timeout cannot fit the whole registry any more** (found 88.C C.1, session 115).
      `client-world-check.sh` gives a `--scenarios` run 2400 s unless `CLIENT_CHECK_TIMEOUT` is set, sized when the
      suite had 29 scenarios (§87.C3). With 218, fabric-26.3 had passed 132 / 218 (0 failed, steady progress) when
      it was killed at 2400 s: about 66 minutes for the whole registry on this machine. 85.J's release proof runs the
      whole registry on every cell, so it must set `CLIENT_CHECK_TIMEOUT` (C.1 used 5400) or the default must scale
      with the count. A timeout is exit 1 here, which is misleading: nothing failed, nothing was proven.
- [ ] 🔴 **Gate 15's whole registry is not order-independent** (found 88.C C.1, session 115). In one 218-scenario
      run on fabric-26.3, `combat.xp.every_entity` (allay: 16 XP for 20 → 13 health, formula says 13 – 14),
      `husbandry.brood` and `husbandry.brood.rate` ("the egg hatched 0 chicks, 4 due") FAILED and
      `fishing.ice_fishing` was INCONCLUSIVE; the same jar with `--only` those four passed 8 / 8 over two runs. Suspects:
      chickens / allays left by earlier scenarios (entity cramming, a heal tick), world time / weather. 85.J's release
      proof is the whole registry on every cell, so this blocks it: find what the earlier scenarios leave behind, and
      first confirm on the pre-C.1 jar that it is not C.1 (results: scratchpad s115 `g15/`).
- [ ] **A YAML Repair / Salvage row for an item above 32767 durability wraps negative** (found planning 88.C C.4,
      session 118). `Repairable` / `Salvageable` hold durability as a `short`, and `RepairConfig` / `SalvageConfig`
      cast `max_damage` straight in, so a player's row for a modded item with `max_damage` 40000 repairs by a negative
      amount. C.4 refuses such items for mod files and automatic entries (counted in the `mcMMO/ModGear` line); the
      YAML path is pre-existing and unchanged. Fix: refuse (WARN) in both loaders, or widen the type.
- [ ] **Enchantment ids are still keyed by path** (found planning 88.C C.1, session 115). `FishingListener`'s
      enchanted-treasure whitelist maps each enchantment by `identifier().getPath()`, so another mod's
      `othermod:mending` matches the `Mending` row the way `othermod:diamond_ore` matched `Diamond_Ore` before C.1.
      Another registry, outside C.1's items / blocks / entities; on `RegistryKeyRatchetTest`'s allowlist until fixed
      (then drop that allowlist row, which the test's exact count forces).
- [x] **A camel kill paid Swords twice, once in 28 runs** (87.C3). ✅ **Closed, T2 (session 99): not a defect in
      mcMMO.** A zombie horse did it again on quilt-26.1.2 with one damage forward: `AbstractHorse` heals 1 in 1 of 900
      ticks, so the 1-health target was at 2 when struck and mcMMO correctly paid for 2. The harness read "before" too
      early; 79dfa28e0 reads it at the hit's own damage forward.
- [ ] 🔴 **Forge 26.1.x duplicates shears on every mooshroom shear** (found by gate 15, 87.C5b, session 74; NOT an
      mcMMO defect, mcMMO pays correctly). Forge 62.0.9, 63.0.2 and 64.1.5 patch `MushroomCow.shearInternal`; its drop
      collector `lambda$shearInternal$2(list, tool, level, drop)` runs `list.add(tool)` (bytecode `aload_1`), so the five
      red mushrooms arrive as five copies of the player's shears. Forge 65.1.5 / 66.1.0 have no such patch. Players on
      our `26.1.2` jar + Forge can dupe shears with or without mcMMO. **Ruled (session 75): document on the wiki +
      a drafted upstream report the owner files** (87.C6a). Gate 15 accepts that delivery by name and notes it in the
      PASS line. **Delivered (87.C6a):** the wiki entry, and the report drafted and handed to the owner; open until
      the owner files it. Re-check at 85.J whether a later 26.1.2 build (64.1.6 is `-latest` today) still carries the patch.
- [ ] 🔴 **THE LIVE PLAY-TEST — owner only. Oldest debt in the queue.** **Taming:** shoot a zombie at ~25 blocks
      with a wolf at your heels in **passive** mode and watch it close; then sneak-right-click it with a bone.
      **Skills tab:** neither the tab, nor a locked row, nor the greyed state has ever been seen rendered. Next suspect
      if a boosted wolf still will not close: `FollowOwnerGoal` outranking `MeleeAttackGoal`. **Budget: 3 attempts.**
- [ ] **Pre-release pins, each dated at its pin (AGENTS.md *Build matrix*).** Re-check each at every band change:
  - NeoForge `26.1.0.19-beta` / `26.1.1.15-beta`, the 26.1.2 node's floors for 26.1 / 26.1.1 (2026-10-28): NeoForge
    has no release on those lines. Move each to a release if one ships (`maven.neoforged.net` metadata).
  - Forge `62.0.9` / `63.0.2`, the 26.1.2 node's floors: `-latest`, not `-recommended`. Move if Forge promotes a build.
  - `quilt_dev_loader_version=0.31.0-beta.4`, the Quilt **dev** run only (2026-10-29, 85.F ruling 7): Quilt
    0.30.1 / 0.30.2's dev mode never runs mcMMO's entrypoint. Move to a release that does, then drop its
    `ReleaseOnlyPinsTest.ALLOWED` entry.
- [ ] **85.M — the release jar names reach the docs** (M29 C, session 66): README.md:31-33 and wiki/Installation.md:20-22
      name `mcmmo-<version>+mc26.x.jar` (the v1.5.2 Fabric jars); after 85.J they become
      `mcmmo-<version>+<range>-Fabric-Quilt-Forge-NeoForge.jar`, one per Minecraft line, with per-loader install text.
      wiki/Building-from-Source.md:10-22 (bare `./gradlew runServer` starts EVERY node; output is per branch/node and
      `build/release/`, not `build/libs/`), :113 and :115 (per-band tags) are stale for `mc/26.x` too.
- [ ] **Comment pass (85.E M9 ruling 2):** Java comments still naming `com.gmail.nossr50.fabric` / `fabric/mixin` /
      `fabric/listeners` for classes now under `mc` (`grep -rn 'nossr50\.fabric' common/src`), and
      `wiki/Building-from-Source.md:34`, which waits for 85.M (one wiki serves the frozen bands too). Same page, line
      62: `src/main/resources/mcmmo.mixins.json` is under `common/` on `mc/26.x` (found by M29 A's caveat grep).
- [ ] 🔴 **The `Latest` release badge race** (§80, §81): won by the wrong band twice. 85.J replaces the per-line
      `release.yml` with one band release, which takes away the race's subject. Verify that at 85.J rather than
      fixing the old workflow.
- [ ] ⏸ **Gates 4 and 12 suspended on `mc/26.x`** (`extract-mc-surface.py`, `probe-bands.py`): one project, one
      manifest. 85.J decides whether they are re-plumbed per node. If they are, fix two carried defects with them:
      `probe-bands.py` exits **1** on an uncaught exception (should be 2, environment), and `extract-mc-surface.py`'s
      *"expected 42 mixin files, found 41"* warning, never investigated.
- [x] ✅ **Gate 6 (`gameplay-smoke.sh`) had no NeoForge / Forge form.** Closed by §87: gate 15 drives the earning
      paths from a real client on all four loaders × every version, and gate 6 is deleted (87.F F2).
- [ ] **Stated coverage gaps** (each recorded in the RESULT that found it; none is a known defect):
  - no gate drives a death, so **respawn** is unproven on NeoForge and Forge; the server forward probe covers no
    join / disconnect / respawn, and nothing client-side;
  - the persistence markers are stamped through the `EntityData` seam, not mcMMO's real breeding / spawner paths;
  - the settings screens' number boxes (typing, red text, Done disabled) are proven by `SettingsDraftTest`, not on a
    client; window resize and the pause-menu route to Forge's Mods list were never exercised;
  - `dev-server-smoke.sh`'s leaked-JVM stop branch ran on synthetic process lists only;
  - `brew-smoke.sh` launches whatever launcher `boot-check.sh` last staged for that Minecraft.
- [ ] ⚠️ **Sixteen frozen-band commits of 2026-08-31 carry a `Backport-of:` trailer git's parser cannot see** (no
      blank line before it). Matters only to new tooling built on `%(trailers)`, and only for a named back-port.
      Remedy for new work: `printf '%s\n\nBackport-of: %s\n' "$(git log -1 --format=%B)" "$SRC"`.
- [x] ✅ **Closed by §90.C (`0338d6474`, session 105):** fresh files are the shipped bytes, saves keep comments, every
      save is temp + force + atomic move. Original row kept below for the record.
      ⚠️ **A config migration strips the player's comments** (found at 87.C6c-2). `YamlConfiguration.save` re-dumps
      the whole file through snakeyaml: every comment and the original indent are gone, and it writes the file in place
      (no temp + replace, so a crash mid-write truncates it). It runs on every `MovedPath`, `Retune` and
      `copyMissingDefaults` back-fill; the TALL_GRASS -> FERN move (304a708af) is the first since the YAML guard to
      reach players' `potions.yml`. The data is right (verified leaf-for-leaf); the formatting is lost. A fix changes
      how every config is written. **Ruled (owner, session 79, ruling 10): its own stop after §87, before 85.J** — that stop is **§90.C** (session 103; fresh installs
      have no comments either, measured there):
      a comment-keeping round trip, written to a temp file then moved over, and a test that a migrated file keeps
      its comments.
- [ ] **§88 — owner feature requests (session 77)**: ~~per-skill commands (`/mining`)~~ (88.A ✅ session 107), ~~child
      skills in the `/mcstats` list~~ (88.B ✅ session 106), modded-item defaults + a file mod authors ship, ~~sub-skill detail pages (`/mcstats mining blast-mining`)~~ (88.D ✅ session 108), the five placeholder super abilities (88.E).
      Next on the road to 2.0 (ruling 39: all of it ships before 2.0); scope answers at §88 (session 105).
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
| 2 | `mixin-allow-audit.py --check` | Fabric per node (`MCMMO_NODE=<node>`); NeoForge / Forge against the patched jar (`--jar … --root … --drop …`, AGENTS.md). Run **before** gate 1. `--check` fails on `MISSING` and `MANUAL` |
| 3 | `boot-check.sh` | the **built jar** on a real server, per loader × version: `MCMMO_NODE=<node> scripts/boot-check.sh [--loader neoforge\|forge\|quilt --loader-version <build>] --probe <probe jar> <jar> <mc>`. With `--probe` it boots twice (persistence). Build Forge with `assemble` (`:jar` writes only `-slim`). `BOOT_CHECK_PORT=<n>` if 25565 is busy |
| 4 | `extract-mc-surface.py` / `config-id-audit.py` | ⏸ the manifest half is suspended (Open rows). `config-id-audit.py --self-test` then `--check` (the committed `scripts/mc-ids.txt`): both exit 0 on `mc/26.x`, measured 2026-11-04 (§86) |
| 5 | `brew-smoke.sh` | Fabric only; passes **with** its vanilla control failing. `BREW_SMOKE_PORT=<n>` |
| 6 | 🪦 retired (§87.F, ruling 38) | `gameplay-smoke.sh`, Fabric only (carpet). Its 13 phases are gate 15's scenarios. Restore from `d9ba29fa2` |
| 7, 9, 10, 11, 13 | 🪦 retired (R-al) | they kept several live branches in step. Restore from `dee3c01d8` if a second live development branch returns |
| 8 | `ci-watch.sh` | after a push; meaningful again once 85.J's workflow exists |
| 12 | `probe-bands.py --check` | ⏸ suspended (Open rows) |
| 14 | `client-world-check.sh` | the **real game client** creates and joins a **new** world, per loader × version: `--loader fabric\|quilt\|neoforge\|forge --loader-version <build> --probe <probe jar> <jar> [<mc>]`. A game window opens; that is the point. ⚠️ Gradle's exit code is not the verdict: no PASS marker = FAIL |
| 15 | `client-world-check.sh --scenarios` | the in-game feature tests (§87), same flags as 14. **Release:** the **whole** registry (no `--only`) exit 0 on every loader × version the jar claims, and `--control` exit 0 (every scenario failed, as it must) on one cell per loader. `--only` is a stop's own grid, never a release |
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
