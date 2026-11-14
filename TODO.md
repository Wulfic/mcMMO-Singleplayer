# Multi-Version Support — Development TODO

**Scope (§85, owner 2026-10-27):** **one development branch, `mc/26.x`**, a Stonecutter build with nodes `26.1.2`
(ships `26.1` – `26.1.2`), `26.2` and `26.3`, on **Fabric, Quilt, NeoForge and Forge**. Every other branch is
**frozen**: kept, its release still downloadable, no fixes or back-ports unless the owner names one (R-ad, R-al).
`1.21.x` stays Fabric only. The `1.20` line is out of scope on **scope grounds, never measured** (R-x).

**Strategy:** the CTCL layout (R-ae). `master` ends as docs and band-neutral tooling with no mod code (85.K). A new
Minecraft version joins `mc/26.x` as a Stonecutter node once its full suite passes and it boots. A new band branch
only for a major code change. Jars: **one per Minecraft line, each carrying every loader** (R-af revised, 85.I).
AGENTS.md *Multi-version discipline* is the binding text; this file tracks the work.

> **Archives — EIGHT files.** They hold the evidence this file summarises. **Do not re-derive a number that lives in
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
| gates | *The ship gate* below. Gates 3 and 14 take `--loader` and run per loader × Minecraft version |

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

---

## §8.3, §9, §22 – §84, and §85's finished milestones — closed, and where the reasoning lives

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

🔑 **How to resolve a `§n` reference with no heading in this file:** §9, §82 – §84 and §85's 85.A – M27 headings are in the section-85-M27 archive; §65 – §81 are in the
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
                `v<mod>+26.1-26.3` and ONE release carrying every jar. First release: MINOR
                (1.6.0 — new loaders are a feature). Reconcile with R-t's stale-version gate before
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

### 85.I milestones 28 + 29 — rulings 1-4 (session 62, 2026-11-04), asked before the first edit

1. **M27 accepted. 85.I comes before 85.J.** R-af revised needs three jars that each carry every loader, and 85.J
   publishes those jars. (The M27 NEXT line above named 85.J, but 85.I had never started.)
2. **Two milestones, a stop after each.** M28 = measure + this plan's detail for M29. Trial jars are built in the
   scratchpad, and nothing is committed except TODO.md / memory. M29 = the `releaseJars` task, its self-test and the
   full proof.
3. **If a measured collision can't be removed: STOP with the numbers.** A split into two jars per line is not
   pre-authorised. (R-af allows a per-family split only where version RANGES differ, and ours don't.)
4. **Jar names take CTCL's form:** `mcmmo-<version>+<range>-Fabric-Quilt-Forge-NeoForge.jar`, with `<range>` =
   `26.1-26.1.2` / `26.2` / `26.3`. A loader is named only if the jar's metadata declares it (Quilt per R-ag, which has
   a release pin on all five versions).

### 85.I M28 — plan (session 62), written before the first measurement

**Measured before planning (2026-11-04, the 26.3 jars from M27's builds, a byte-level entry diff):** 712 entries are
byte-identical in the Fabric, NeoForge and Forge jars. CTCL's strict merge (every shared path byte-equal, manifest
main attributes must agree) would refuse three collisions:
- **C1. 13 common classes differ on Forge only** (12 mixins + `PlayerMovementTracker`). Fabric's and NeoForge's copies
  are byte-equal to `common`'s own compile output, and Forge's (compiled from common's sources by ForgeGradle) are not.
  Two shapes, from javap: `@ModifyArg(at=…)` written as an ARRAY `[@At]` on Fabric/NeoForge and a single `@At` on
  Forge; `world.dimension().equals(…)` invoking `Object.equals` on Fabric/NeoForge and `ResourceKey.equals` on Forge.
  The `-slim` jar already differs, so jarJar is not the cause.
- **C2. `mcmmo.mixins.json` is one path with three contents**, because each loader drops the common mixins it replaces
  (`forge_mixins_dropped` / `neoforge_mixins_dropped`).
- **C3. `META-INF/jarjar/metadata.json` is one path read by BOTH NeoForge and Forge**: snakeyaml +
  `mixinextras-neoforge` in one, snakeyaml + `mixinextras-forge` in the other.
- Manifests: no conflicting key (Fabric's Loom attributes, Forge's `MixinConfigs`). Open: does NeoForge also read
  `MixinConfigs`? If it does, Forge's `mcmmo.forge.mixins.json` would load on NeoForge.

**M28 steps (measure, never recall; each result is written into M28's RESULT):**
- **S0.** List java processes; `assemble` the `26.3` and `26.1.2` nodes of fabric / neoforge / forge, one invocation
  each, `--no-parallel`; re-run the entry diff on both lines (the scratch script `jardiff.py`).
- **S1 (C1 cause).** Which `ModifyArg` (and other annotation) class each loader's compile classpath resolves (jar +
  version, `at()`'s return type by javap), and why javac picks a different owner for `equals`. Then a scratch-only
  attempt: can Forge's compile be made to emit common's bytes (the same annotation API ahead on its classpath)?
  Result: the cause, plus one of "fixable at build" / "not fixable".
- **S2 (does Forge's Mixin read the array shape?).** A trial jar `T26.3` assembled by a scratch Python script:
  - every shared entry from the Fabric/NeoForge bytes;
  - each loader's owned entries (its metadata, its package, its mixin configs, its nested jars);
  - C2 resolved by name: Fabric keeps `mcmmo.mixins.json`; NeoForge and Forge each get their filtered copy under a
    distinct name, which their own metadata then names (`neoforge.mods.toml [[mixins]]`, Forge's `MixinConfigs`);
  - C3: one `metadata.json` listing snakeyaml + BOTH MixinExtras jars (the variant to measure first).
  Gate 3 `--probe` on `T26.3`: Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0. Gate 14 on `T26.3`: Forge
  66.1.0 + NeoForge 26.3.0.99 (client mixins + the settings screens). Each log is grepped for: the mixin configs each
  loader actually loaded (C2, and NeoForge vs `MixinConfigs`), the MixinExtras version that won and any duplicate-package
  / module error (C3), and Forge's mixin application of the 12 array-shaped injectors (C1).
- **S3 (the oldest pins, where MixinExtras matters).** The same assembly for `T26.1.2`. Gate 3 `--probe` on NeoForge
  `26.1.0.19-beta` (bundles 0.5.3) and Forge `62.0.9`.
- **S4.** For each collision that fails in S2/S3, at most 3 variants (attempt budget), e.g. C3: nest only one
  MixinExtras jar under a neutral identifier, or one per loader under a loader-filtered entry. A variant is measured,
  not argued.
- **S5.** Write M29's file-by-file plan (the `releaseJars` task modelled on `../CTCL/gradle/release.gradle`, read not
  recalled; its synthetic-jar self-test, including one refusal case per collision; the release-jar byte check; the full
  proof matrix) and a decision record in `.agent/memory/decisions.md`. Then STOP.

**Proof for M28:** each measurement is a gate run with its exit code and a log grep, listed in RESULT. A trial jar is
evidence, never a release candidate. **NOT doing in M28:** any change under `common/`, `fabric/`, `neoforge/`, `forge/`,
`gradle/` or `scripts/`; a version bump; 85.J; a push.
**Rollback:** nothing to roll back. Trial jars and gate run dirs live in the scratchpad or gitignored `run/` / `build/`.

- **RESULT (M28, session 62, 2026-11-04): all three collisions are explained and all three can be removed. One jar per
  line works on every loader measured. STOP for review. Nothing outside TODO.md / memory changed. NOT PUSHED.**
  - **S0.** 80 tasks up to date (the jars are HEAD's). All three lines show the same three collisions and nothing else:
    712 (26.3) / 713 (26.2, 26.1.2) entries byte-identical across Fabric, NeoForge and Forge.
  - **S1 — C1's cause (javap of every Mixin API on each compileClasspath).** Fabric's `net.fabricmc:sponge-mixin`
    **0.17.4** widened `at()` / `slice()` to ARRAYS on `@Redirect` / `@ModifyArg` / `@ModifyArgs` / `@ModifyVariable`.
    **0.17.3** and upstream `org.spongepowered:mixin` 0.8.7 keep them single. Per project: common 26.1.2 / 26.2 = 0.17.3,
    **common 26.3 = 0.17.4**, **neoforge = 0.17.4 on every node**, forge = upstream. So javac writes `at=[@At]` or `at=@At`
    from the same source, depending on the node. 12 of the 13 classes differ in that shape ONLY (javap diff after
    normalising it). The 13th, `PlayerMovementTracker`, differs because Forge patches `ResourceKey` with an `equals`
    override (`patches/net/minecraft/resources/ResourceKey.java.patch`, userdev 66.1.0), so javac qualifies
    `.equals` as `ResourceKey.equals` on Forge and `Object.equals` on vanilla. Same dispatch at runtime.
  - 🔴 **This also explains the two "MixinExtras too old" crashes** (2026-10-28 NeoForge betas on 0.5.3, 2026-10-29 Fabric
    0.19.3 on 26.3 with 0.5.4). Both were `ClassCastException: ArrayList cannot be cast to AnnotationNode` in
    `FactoryRedirectWrapperMixinTransformer`, i.e. the ARRAY shape. "The crash needs 26.3 code" was wrong: it needs 26.3's
    compile classpath. gotchas.md 2026-11-04.
  - **S2 — C3, variant 1 (one metadata.json listing snakeyaml + BOTH MixinExtras jars): FAIL.** Gate 3 Forge 66.1.0
    exit 1: `ResolutionException: Modules mixinextras.neoforge and MixinExtras export package com.llamalad7.mixinextras…`.
    The JarJar metadata format has no per-loader filter, and the two families' MixinExtras are different modules with
    overlapping packages, so no listing of MixinExtras can serve both. NeoForge 26.3.0.99's universal jar already
    bundles mixinextras-neoforge 0.5.5.
  - **S4 — C3, variant 2 (single-shape common mixins + NO nested MixinExtras on NeoForge/Forge, snakeyaml only): PASS
    on every run.** The trial jars `T26.3` / `T26.1.2` (scratchpad `trialmerge.py --jarjar none --shape single`; the 12
    single-shape mixins taken from the build that had them; NeoForge's own 2 `@ModifyArg` left array-shaped): **gate 3
    `--probe`, all exit 0, 0 ERROR lines:** Forge 66.1.0 (MixinExtras 0.5.4, PASS 41 / 11) · NeoForge 26.3.0.99 (0.5.5,
    PASS 41 / 11) · Fabric 0.19.5 26.3 (0.5.5, PASS 9 / 11) · Quilt 0.30.2 26.3 (0.5.5, PASS 9 / 11) · NeoForge
    26.1.0.19-beta (**bundled 0.5.3**, PASS 41 / 11) · Forge 62.0.9 (**bundled 0.5.3**, PASS 41 / 11). **Gate 14, real
    client, all exit 0 (two new worlds, 336 advancements, the loader's screen check held):** Forge 66.1.0 · NeoForge
    26.3.0.99 · NeoForge 26.1.0.19-beta.
  - **The `@Redirect` really applied under 0.5.3** (the 2026-10-29 rule: "boots clean" proves nothing about an unloaded
    target). Re-run with `-Dmixin.debug.export=true`: the exported `FishingHook` holds
    `redirect$…$mcmmo$masterAnglerWaitCountdown` on NeoForge 26.1.0.19-beta, Forge 62.0.9 and NeoForge 26.3.0.99.
  - **CONTROL, seen red:** the same 26.3 merge with the ARRAY shape and nothing nested, on Forge 66.1.0 (bundled 0.5.4):
    gate 3 **exit 1**, `ClassCastException: class java.util.ArrayList cannot be cast to class …AnnotationNode`. So the
    shape alone is the cause, shown by contrast and not by argument. ⚠️ That crash broke log4j's appender: `latest.log`
    held 0 ERROR lines and `java.exit` read 0, and the trace is only in `server-console.out`. boot-check still said FAIL,
    because it keys on `Done (`.
  - **C2: resolved by name, measured.** With `-Dmixin.debug.verbose=true`, NeoForge applied
    `mcmmo.common.neoforge.mixins.json` + `mcmmo.neoforge.mixins.json` + `mcmmo.client.mixins.json` and **never**
    `mcmmo.forge.mixins.json`, so NeoForge does not read Forge's `MixinConfigs` manifest attribute. Forge applied
    `mcmmo.common.forge.mixins.json` + `mcmmo.forge.mixins.json` + `mcmmo.client.mixins.json`.
  - **Manifests:** union of main attributes, no conflicting key on any line. Once MixinExtras leaves them, both
    `metadata.json` files list snakeyaml only, written in the same format (CRLF, 2-space). M29's strict check proves
    byte equality.
  - Budget: C3 took 2 of its 3 variants; C1 and C2 took 1 each. Java processes listed before every phase: only this
    session's Gradle daemon (19172, not stopped).
  - Runners + evidence: session-62 scratchpad `jardiff.py`, `trialmerge.py`, `shapecheck.py`, `s2-runs.sh`,
    `s2b-runs.sh`, `s2c-clients.sh`, `s2*-results.txt`, the `*.latest.log` copies.
  - ⚠️ **Not measured in M28 (M29's full proof covers them):** Forge 63.0.2 / 64.1.5 / 65.1.5, NeoForge 26.1.1.15-beta /
    26.1.2.124 / 26.2.0.93 without the nest; the 26.2 line at all; Fabric/Quilt clients on a merged jar; Fabric
    0.19.4 (the 26.3 floor) and Quilt 0.30.2 on 26.1 / 26.2.

### 85.I M29 — plan (session 62), for review; no code until the owner accepts it

**Decisions this plan asks for (each with a recommendation):**
- **D1 — single-shape mixins everywhere, and NO nested MixinExtras on NeoForge or Forge.** Recommended: it is the only
  measured way one jar serves both families (variant 1 crashed), and it removes the root cause of two crashes instead
  of out-versioning it. 🔴 It **reverses** session 40's owner-approved nest of mixinextras-neoforge 0.5.5 (2026-10-28)
  and 85.H's nest of mixinextras-forge 0.5.5. Each loader then runs its own bundled MixinExtras (0.5.3 on NeoForge
  26.1 / 26.1.1 and Forge 62 / 63; 0.5.4 / 0.5.5 elsewhere), and every one of those pins is booted in the proof.
- **D2 — how the single shape is made: pin the compile-time Mixin API on `compileClasspath` only** to
  `net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7` (a release, the one 26.1.2 / 26.2 already compile against) for common
  and neoforge on every node, with a dated comment. The runtime and dev runs keep each loader's own Mixin. Fallback, if
  Loom or ModDevGradle won't take a compile-only pin: compile against upstream `org.spongepowered:mixin:0.8.7` (Forge's).
  Rejected: rewriting class files after javac (a bytecode patch nobody reads).
- **D3 — `PlayerMovementTracker`: `Objects.equals(world.dimension(), previousWorld)`.** Same semantics (`dimension()`
  is non-null; it still dispatches to Forge's override) and the same bytes on vanilla and Forge, so the merge stays
  CTCL-strict (every shared path byte-equal, no exception list). Rejected: an allowlist of classes allowed to differ.
- **D4 — Fabric's nested mixinextras-fabric 0.5.5 stays** (`fabric.mod.json` `jars`, no collision with anything).
  Dropping it is a separate question, not 85.I's.

**Files (D1–D4 accepted):**
```
~ common/build.gradle, neoforge/build.gradle      compileClasspath: sponge-mixin 0.17.3 (D2), dated comment
~ neoforge/build.gradle                           no jarJar of mixinextras-neoforge; processResources writes common's
                                                  filtered config as mcmmo.common.neoforge.mixins.json (not mcmmo.mixins.json)
~ neoforge/src/main/resources/META-INF/neoforge.mods.toml   [[mixins]] config = "mcmmo.common.neoforge.mixins.json"
~ forge/build.gradle                              no jarJar of mixinextras-forge; mcmmo.common.forge.mixins.json; the
                                                  MixinConfigs attribute names it
~ neoforge/.../NeoForgeJarJarTest, forge/.../ForgeJarJarTest
      📝 expectation CHANGES (named here so it isn't silent): from "nests MixinExtras 0.5.5" to "nests snakeyaml ONLY, no
      MixinExtras" (a MixinExtras entry is the measured split-package crash). Their variant / mixin-config tests follow the rename.
~ common/.../PlayerMovementTracker.java           D3
+ common/src/test/.../guards/MixinAnnotationShapeTest.java
      Reads this node's compiled mixin classes (ASM) and fails on any array-valued at / slice on Redirect / ModifyArg /
      ModifyArgs / ModifyVariable, naming class + method. Floor: at least the 15 injectors M28 counted, so an empty scan
      can't pass. Seen red by compiling one node against 0.17.4.
+ gradle/release.gradle + stonecutter.gradle (root): `releaseJars`, ported from ../CTCL/gradle/release.gradle (read at M29,
      never recalled): loaderOwned per loader (metadata, entrypoint package, own mixin configs, nested jars, pack.mcmeta,
      LICENSE_*); every other path byte-equal or REFUSE; manifests' main attributes merged, conflicting key = REFUSE;
      temp file + atomic move; refuses a foreign file in build/release; name mcmmo-<v>+<range>-Fabric-Quilt-Forge-NeoForge.jar
      (ruling 4), with <range> from supported_minecraft_versions. A loader is named only if its metadata is in the jar.
      `checkReleaseJarMerge`: synthetic jars, one refusal case per collision (a differing class, a same-name mixin config
      with other contents, two different metadata.json) + a manifest conflict + a stranger file. Each must refuse and
      write nothing.
~ scripts/ (as few as possible): boot-check / client-world-check already take any jar path. Only a jar-name parser that
      assumes +mc<line> changes, found by grep at M29.
~ README / wiki: the jar names, caveat grep for "-neoforge" / "-forge" jar names and "mcmmo-<v>+mc".
```

**Proof (AGENTS.md 85.I: each RELEASE jar itself, on every loader x version it claims):**
build + suites, every branch x 3 nodes (common's total = M27's + the shape test); `checkReleaseJarMerge`; `releaseJars`
→ exactly 3 jars, and `shapecheck` on each reads 0 array-shaped on the four single-upstream injectors.
Then per merged jar: **gate 3 `--probe`** on Fabric (node pin + the floor), Quilt 0.30.2, NeoForge (every pin incl. both
betas), Forge (62.0.9 / 63.0.2 / 64.1.5 / 65.1.5 / 66.1.0), on every version the jar claims = 26.1 / 26.1.1 / 26.1.2 / 26.2
/ 26.3. **Gate 14** on the same loader x version grid (Fabric real install, Quilt, NeoForge, Forge). The
`-Dmixin.debug.export` FishingHook check on the four 0.5.3 pins. The array-shape control seen red once (exit 1, same
ClassCastException). Every result recorded here, with exit codes.

**NOT doing in M29:** 85.J (tags, release.py, CI, version bump); deleting any per-loader jar task (the per-loader jars
stay as build intermediates and for the loader suites); dropping Fabric's MixinExtras nest (D4); a push.
**Rollback:** each commit reverts alone. `releaseJars` writes only `build/release/` and refuses to overwrite a stranger.
Nothing is deleted outside build dirs.
**Commits (each green before the next):** (1) D2 + D3 + the shape guard, (2) D1 + C2 rename + the two JarJar test
expectations, (3) `releaseJars` + its self-test, (4) docs + the proof RESULT.

### 85.I M29 — rulings D1 – D4 (session 63, 2026-11-04)

**Owner, session 63:** *"you make the major technical decisions"*. So D1 – D4 are mine, taken as recommended above.
Each is recorded with its reason in `.agent/memory/decisions.md`.
- **D1 accepted: single-shape mixins everywhere, NO nested MixinExtras on NeoForge or Forge.** 🔴 This reverses the
  owner-approved nest of session 40 (NeoForge) and 85.H (Forge). The reversal is deliberate: M28 measured the nest as
  a workaround for the array shape, not a fix, and two MixinExtras in one jar crash Forge (split package).
- **D2 accepted: `compileClasspath` pinned to `net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7`** for common and neoforge
  on every node, with the upstream-Mixin fallback if a plugin refuses the pin.
- **D3 accepted: `Objects.equals` in `PlayerMovementTracker`**, so the merge stays byte-strict with no exception list.
- **D4 accepted: Fabric's nested mixinextras-fabric 0.5.5 stays.**
- **Stops (owner: a stop after each major section):** M29 part A = commits (1) + (2) with every node's suite; part B
  = commit (3) `releaseJars` + its refusal self-test; part C = the full proof matrix + commit (4) docs. Gate 14's game
  windows run when part C starts (owner, session 63).

- **RESULT (M29 part A, session 64, 2026-11-04): commits (1) `ba910f01e` + (2) `a7d28035b`. STOP for review. NOT PUSHED.**
  - **Plan correction, measured:** `dependencyInsight` showed **fabric 26.3** compiling against sponge-mixin 0.17.4 as
    well (Fabric Loader 0.19.5), not only common + neoforge. So the D2 pin lives in `gradle/node-keys.gradle`, which
    every branch applies (`gradle.properties mixin_api_version`; forge's upstream Mixin never matches the rule). After
    it: compileClasspath 0.17.3, runtimeClasspath still 0.17.4, on common / fabric / neoforge 26.3.
  - **`MixinAnnotationShapeTest` seen red first:** on 26.3 before the pin, 14 array-shaped at / slice in 12 classes
    (exactly M28's C1 set bar `PlayerMovementTracker`); green after. Its bytecode count must equal the source count.
  - **Suites, `:<branch>:<node>:build` one invocation each, `--no-parallel`, all 12 exit 0, 0 failures:** after (1):
    common 1973 / 1973 / 1977 (+2 each), fabric 54, neoforge 15, forge 21. After (2): the same, neoforge 16 (+1).
  - **Mutations, each red on its target only, files restored by hash:** neoforge.mods.toml back to `mcmmo.mixins.json`;
    a MixinExtras nest on NeoForge; the same on Forge; Forge's `MixinConfigs` back to `mcmmo.mixins.json`. ⚠️ A
    mutation run rebuilds the jar under test, so neoforge + forge 26.3 were rebuilt clean afterwards (exit 0, 16 / 21).
  - **The three loader jars per node, entry by entry:** every shared entry byte-identical except `MANIFEST.MF` (727 of
    728 on 26.1.2 and 26.2, 726 of 727 on 26.3). `META-INF/jarjar/metadata.json` byte-equal NeoForge vs Forge, snakeyaml
    2.3 only. C1, C2 and C3 are gone at the build; the manifest union is part B's.
  - **Not done in part A:** no game launched (part C boots every loader x version on the merged jars); no doc change
    (caveat grep of README / wiki / AGENTS.md for MixinExtras or the config name: no claim to expire). Pre-existing,
    not this change: `wiki/Building-from-Source.md:62` still says `src/main/resources/mcmmo.mixins.json` (now under
    `common/`), in *Open rows*.
  - ⬜ **NEXT:** owner review → part B (`releaseJars` + `checkReleaseJarMerge`). Part B also scans the MERGED jar for the
    array shape: the common test reads common's own classes, and only the merge check sees what ships.

- **Part B — file plan (session 65, 2026-11-04), written before the first edit.** Owner: *"continue ... stop after each
  major section, you make the major technical decisions"*. No open question: D1 – D4 and ruling 4 cover it.
  - **Measured first (the 26.3 jars of part A, entry by entry):** every path not in all three loader jars is one of:
    Fabric `fabric.mod.json`, `META-INF/jars/`, `com/gmail/nossr50/fabric/`, `LICENSE_mcmmo`; NeoForge
    `META-INF/neoforge.mods.toml`, `com/gmail/nossr50/neoforge/`, `mcmmo.common.neoforge.mixins.json`,
    `mcmmo.neoforge.mixins.json`, `LICENSE_mcmmo-neoforge`; Forge `META-INF/mods.toml`, `com/gmail/nossr50/forge/`,
    `mcmmo.common.forge.mixins.json`, `mcmmo.forge.mixins.json`, `pack.mcmeta`, `LICENSE_mcmmo-forge`; and
    `META-INF/jarjar/` (NeoForge + Forge, byte-equal). So `loaderOwned` is that list, and `META-INF/jarjar/` is owned by
    both Forge-family loaders. M28's trial (DEFLATED entries, nested jars included) booted every loader: same here.
  - `+ gradle/release.gradle`, applied by `stonecutter.gradle` (the root). CTCL is a plain multi-project build; ours is
    branches x nodes, so the wiring is new and the merge is CTCL's. Changes from CTCL, each for a reason:
    (a) the merge writes a temp jar, then **verifies it before the move**: the byte check against each loader jar
    (ignoring only paths another loader owns and this one doesn't, so a path in one jar and owned by nobody is
    refused) and an ASM scan for array-shaped `at` / `slice` on the four widened annotations over every `@Mixin` class,
    with a floor; a failed check leaves no jar. (b) Every node needs all three loader jars (AGENTS.md: no loader
    dropped). (c) Loaders in the name come from the metadata found in the jars (ruling 4), Quilt with `fabric.mod.json`.
    (d) Configuration-cache safe: helpers are static methods of a script class, the doLast reads no `project`.
  - `checkReleaseJarMerge` (synthetic jars), each refusal must throw its own message AND write nothing: a differing
    shared class (C1), `mcmmo.mixins.json` with other contents (C2), two different `metadata.json` (C3), a manifest
    conflict, an unowned path in one loader jar, an array-shaped mixin, a scan below its floor, a per-loader jar whose
    name carries another version, a stranger file in the release dir. Plus the clean case: four loaders named,
    `MixinConfigs` kept, every loader jar's entries present byte for byte.
  - **Proof for part B:** `checkReleaseJarMerge` exit 0 with every OK line; `releaseJars` exit 0 writing exactly 3 jars;
    an independent Python re-check of each (entries = union of its three loader jars, byte-equal, 0 array-shaped).
    Mutations on the REAL run, each refused with nothing written: a stranger jar in `build/release/`; `pack.mcmeta`
    dropped from Forge's owned list. The 12 node builds re-run only if a node build file changes (none planned).
  - **NOT doing in part B:** any game launch (part C), scripts, docs beyond this file, 85.J's naming of the tag / upload.
  - **Rollback:** one commit, reverts alone; `releaseJars` writes only `build/release/` and deletes nothing.

- **RESULT (M29 part B, session 65, 2026-11-04): commit (3), `releaseJars` + `checkReleaseJarMerge`. STOP for review.
  NOT PUSHED.** Java processes listed before the first Gradle run: only this repo's daemon (19172), not stopped.
  - **`checkReleaseJarMerge` exit 0, 13 cases:** the clean merge (four loaders named, both manifests' attributes kept,
    exactly the union of entries) and a loader named only when its metadata is present; refused, each with its own
    message, no jar and no `.tmp` left: C1, C2, C3, a manifest conflict, an unowned path in one loader jar, a loader jar
    carrying another's path, an array-shaped `@Redirect` at, a `.class` that isn't a class file, a scan below its floor,
    a node missing NeoForge, a loader jar of another version, a stranger in the release dir (left untouched).
  - **`releaseJars` exit 0, exactly 3 jars:** `mcmmo-1.5.2-SNAPSHOT+26.1-26.1.2-…`, `…+26.2-…`, `…+26.3-Fabric-Quilt-Forge-
    NeoForge.jar`, each "verified, 17 widened injectors, none array-shaped". Configuration cache stored and REUSED, both
    exit 0. **Byte-reproducible:** after mutation 4 recompiled the loader jars, the rebuilt release jars equal the first
    run's SHA-256 exactly.
  - **Independent re-check (scratch Python + M28's javap `shapecheck.py`, not the Groovy under test):** each release jar's
    entries = the union of its three loader jars (770 / 770 / 769), byte-equal, manifest = the attribute union; javap:
    18 at / slice values, all single (common 15, neoforge 2, forge 1), 0 array-shaped.
  - **Mutations, each red, the 3 release jars unchanged by hash, every file restored by hash:** (1) a stranger jar in
    `build/release/` → refused, stranger untouched. (2) `pack.mcmeta` out of Forge's OWNED → refused naming
    `pack.mcmeta`. ⚠️ First run was caught by the SELF-TEST's fixture, not the real merge; re-run with
    `-x checkReleaseJarMerge`, refused naming the real 26.1.2 jar (gotchas.md 2026-11-04). (3) the `verify` call removed
    → `checkReleaseJarMerge` fails "accepted". (4) the D2 compile pin disabled → the loader jars rebuild and the real merge
    refuses: `AbstractFurnaceSmeltMixin.class differs` (26.1.2, NeoForge's 0.17.4 copy vs Fabric's 0.17.3).
  - ⚠️ **Stated limit:** on real jars a common-class shape change is refused as C1 BEFORE the shape scan (Forge compiles
    against upstream Mixin, so its copy stays single). The scan is the backstop for loader-OWNED mixins (NeoForge 2,
    Forge 1); its refusal is proven on synthetic jars only.
  - **Suites, the 12 node builds, one invocation each, `--no-parallel`, test tasks forced (`--rerun`), all exit 0, 0
    failures:** common 1973 / 1973 / 1977, fabric 54, neoforge 16, forge 21 (= part A).
  - **Not done in part B:** no game launched; no script or doc change (the jar names reach README / wiki in part C).
  - ⬜ **NEXT:** owner review → part C: gate 3 `--probe` + gate 14 on the three release jars, every loader x version they
    claim, the four 0.5.3 FishingHook exports, the array-shape control once; then commit (4) docs + RESULT.

- **Part C — plan (session 66, 2026-11-04), written before the first run.** Owner: *"continue ... stop after each major
  section, you make the major technical decisions"*. No open question: the grid is the M29 plan's, and gate 14's windows
  were agreed in session 63. One stop, after commit (4).
  - **Inputs:** the three `build/release/` jars of part B (SHA-256 recorded before the first run, re-checked after the
    last, so every cell proves the same bytes); the nine probe jars rebuilt by `probeJar` first (Forge's probe changed in
    M27, so a stale probe is possible; Gradle's up-to-date verdict is recorded).
  - **The grid: 21 cells, each gate runs every one.** Fabric = the node's pin; on 26.3 the floor 0.19.4 as well.
    ```
    jar        mc      Fabric          Quilt   NeoForge          Forge
    26.1-26.1.2 26.1   0.19.3          0.30.2  26.1.0.19-beta    62.0.9
                26.1.1 0.19.3          0.30.2  26.1.1.15-beta    63.0.2
                26.1.2 0.19.3          0.30.2  26.1.2.124        64.1.5
    26.2        26.2   0.19.3          0.30.2  26.2.0.93         65.1.5
    26.3        26.3   0.19.5, 0.19.4  0.30.2  26.3.0.99         66.1.0
    ```
    **Gate 3** = `boot-check.sh --probe` (two boots each, PASS on both verdicts, 0 ERROR lines, the MixinExtras version
    that loaded). **Gate 14** = `client-world-check.sh` with `--loader <l> --loader-version <v> --probe` (the REAL install
    for every loader, Fabric included). `--self-test` of each script first.
  - **The four 0.5.3 pins** (NeoForge 26.1.0.19-beta / 26.1.1.15-beta, Forge 62.0.9 / 63.0.2; which MixinExtras each
    bundles is read from its log, not assumed): gate 3 again with `-Dmixin.debug.export=true`, and the exported
    `FishingHook` must hold mcMMO's `redirect$…masterAnglerWaitCountdown`.
  - **The control, once:** the 26.3 release jar with the 12 common mixins swapped for array-shaped copies (M28's control
    jar, after a javap check that the only difference is the annotation's shape). Gate 3 Forge 66.1.0 must exit 1 with
    `ClassCastException … AnnotationNode`. It's built in the scratchpad and is never a release candidate.
  - **Running:** two streams at once (one gate 3 runner, one gate 14 runner; separate `server/` and `client/` dirs),
    each sequential, in opposite line order so no new install is staged by both at once. Java processes are listed
    before each stream starts. A cell exiting 2 is re-run once after reading why; a second exit 2 is recorded as not
    proven, never as a pass.
  - **Commit (4):** README / wiki name the release jars (one per Minecraft line, every loader), after a caveat grep for
    per-loader jar names (`mcmmo-neoforge-`, `mcmmo-forge-`, `+mc26`) and per-loader download wording; plus this RESULT.
  - **NOT doing in part C:** 85.J (tags, release.py, CI, version bump); a push; any code change. If a cell exits 1, I
    stop and diagnose before touching code.
  - **Rollback:** docs only, one commit, reverts alone. Gate runs write only `run/real/` (gitignored) and the scratchpad.

- **RESULT (M29 part C, session 66, 2026-11-04): 85.I is DONE. Every release jar booted on every loader x version it
  claims, server and real client. STOP for review. NOT PUSHED.** Java processes listed before each stream: only this
  repo's Gradle daemon (19172), not stopped. Ports 25565 / 25580 free.
  - **Inputs held:** the nine `probeJar` tasks UP-TO-DATE (probes = HEAD). The three release jars' SHA-256 before the
    first run equal the after-last-run values (`b3697ab9…` 26.1-26.1.2, `80f893cc…` 26.2, `87ac0f2a…` 26.3), so all 47
    runs below proved the same bytes. `boot-check --self-test` 143 / 0, `client-world-check --self-test` 68 / 0.
  - **Gate 3 `--probe`: 21 / 21 exit 0.** NeoForge + Forge `PASS 41` (forward + persistence) and Fabric + Quilt `PASS 9`
    (persistence only, as M26 B scoped it) on boot 1, `PASS 11` on boot 2, every cell. 0 ERROR / FATAL lines on either
    boot except the allowlisted harness line `No key layers in MapLike[{}]` (the superflat `server.properties`; one
    Fabric boot). MixinExtras that loaded, read from each log: **0.5.3** on NeoForge 26.1.0.19-beta / 26.1.1.15-beta and
    Forge 62.0.9 / 63.0.2; **0.5.4** on Forge 64.1.5 / 65.1.5 / 66.1.0; **0.5.5** on every other cell (Fabric / Quilt's
    nest, NeoForge's own).
  - **Gate 14 (real client, real install, new worlds): 21 / 21 exit 0**, each `PASSED on` line naming exactly the
    loader + version + Minecraft asked: Fabric 0.19.3 x4 + 0.19.5 + 0.19.4 (the 26.3 floor, first time on a client),
    Quilt 0.30.2 x5, NeoForge x5 (both betas), Forge x5. Each: two new worlds, 336 advancements, a profile, the
    `skills.mining_enabled` flip, the loader's screen check, the disconnect forward.
  - **The four 0.5.3 pins, re-run with `-Dmixin.debug.export=true`: exit 0 x4**, and each exported `FishingHook` holds
    `redirect$…$mcmmo$masterAnglerWaitCountdown` + `modify$…boostVanillaFishingXp` + `modify$…onFishCaught`. So the
    `@Redirect` applied under the oldest MixinExtras, not merely booted.
  - **CONTROL, seen red:** the 26.3 release jar with its 12 common mixins swapped for M28's array-shaped copies
    (`mkcontrol.py`: a class is swapped only if its constant-pool-free javap differs in the `at=[@` brackets alone; the
    check refused two different mixins and `PlayerMovementTracker`'s one-instruction owner change). Gate 3 Forge 66.1.0
    **exit 1**, `ClassCastException: class java.util.ArrayList cannot be cast to class …AnnotationNode`, never reached
    `Done (`. Same failure as M28, on M29's own jar.
  - **Docs: no change in commit (4), a decision.** README.md:31-33 and wiki/Installation.md:20-22 name the per-line
    Fabric jars `mcmmo-<version>+mc26.x.jar`, which is what a player can download today (`v1.5.2`). The release jars
    exist only after 85.J, and renaming them on a Fabric-only install table would be half true. So the jar names move
    to 85.M with the per-loader install text (row in *Open rows*). Caveat grep run: no README / wiki line names a
    `mcmmo-neoforge-` / `mcmmo-forge-` jar.
  - **Not done in part C:** no code change; gate 6 not run (Fabric 26.3 only, unchanged since part B); no push.
  - Runners + evidence: session-66 scratchpad `cells.sh`, `g3.sh`, `g14.sh`, `gx.sh`, `mkcontrol.py`, `g3/`, `g14/`,
    `gx/`, `*-results.txt`, `release-sha-before.txt`.
  - ⬜ **NEXT:** owner review → **§87.A** (in-game feature tests: measure + plan, no code). 85.J waits for all of §87.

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

## §86 — the eighth archive: closed history out, the header rewritten for `mc/26.x` — ✅ DONE (local commit)

**Owner, 2026-11-04 (session 63):** *"continue with the project ... clean up the todo list while your at it"*, and
on asking: **verbatim archive**, as the seven before it. Milestone 1 of the session, a stop after it.

**Rollback anchors:** HEAD `c1c7f8ea0`, `TODO.md` blob `3287b0e74` (5,820 lines, LF). Undo while unpushed:
`git checkout c1c7f8ea0 -- TODO.md` and delete the one new archive file (new, so nothing else is lost).

**Plan:**
1. Move VERBATIM to `plans/completed/TODO-multiversion-through-section-85-M27.md`: the old header sections (*WHERE
   THIS STANDS*, *What ships today*, *Skill coverage*, *What is genuinely missing*, the RULINGS table, the per-band
   recipe), §9, §82 – §84, §85's measured-before / stop-rule blocks and its finished milestones 85.A – M27, and the
   old *Other open work*, *ship gate*, *risk register*, *carried debt*, *standing rules* and *deferred* sections.
2. Rewrite what a session reads first for the world that exists: one development branch `mc/26.x`, four loaders,
   frozen bands. Commands, not values.
3. Keep live: §85's owner text, rulings and plan (85.J – 85.M are still ahead), 85.I (M28's RESULT is M29's evidence),
   the closed-sections table (gains §9, §82 – §84 and one row per finished §85 milestone).
4. Every still-open row found inside a closed section moves to one *Open rows* list. Each was checked against the
   code first: the Fabric installer pin, both 85.B script bugs and the audit lexer row are already fixed.
5. Verify: every archived line appears in the archive, in order, byte for byte; every `§n` still resolves.

**NOT doing:** renumbering anything (source comments cite `§n`); editing archived text; touching any band's copy;
touching `.agent/memory/` beyond the session checkpoint.

- **RESULT (session 63, 2026-11-04): `TODO.md` 5,847 → ~780 lines (527 KB → 82 KB); the eighth archive holds the
  other 5,313 verbatim.** Checked twice: by the splitter (every moved range is a byte-exact block of the archive) and
  independently against the committed blob `3287b0e74`: of its 5,821 lines, every non-blank line is in the new
  `TODO.md` or the archive except **exactly the five rewritten on purpose** (two headings, the archive-list sentence,
  the `§n` resolution sentence, §85's *"Nothing below is built"*). No test or script reads `TODO.md` as a file; code
  cites it in comments only, and every cited section resolves (live, or in an archive).
  - **Rewritten for `mc/26.x`:** the scope/strategy lines, *WHERE THIS STANDS* (commands), *What ships today* (the
    frozen releases), RULINGS (the binding list), the ship gate (per loader × version, retired and suspended gates
    marked), the risk register (open rows only, + R15 / R16 from §85's risks), standing rules, deferred.
  - **Open rows found inside closed sections and carried:** the NeoForge beta + Forge `-latest` floors, the Quilt dev
    beta, the Comment pass, the `Latest` race, the two suspended-gate script defects, gate 6's missing NeoForge/Forge
    form, the stated coverage gaps, the trailer hazard. **Checked against the code and left closed:** the Fabric
    installer literal (both smokes read `fabric_installer_version`), 85.B's two bugs (`await_server_stop`,
    `log_errors`), the audit's MISSING row (M26 C), the `--require-bands` floor and `TODO.md`-propagation rows (their
    subject retired with R-al).
  - **Measured while rewriting gate 4's row:** `config-id-audit.py --self-test` and `--check` exit 0 on `mc/26.x`.
  - Splitter: session-63 scratchpad `todo86/assemble.py` (dry-run default, temp file + replace, refuses an existing
    archive).

---

## §87 — in-game feature tests on every loader × version — ⬜ IN PROGRESS (87.A – 87.E7a-2 done; next 87.E7a-3 the store's dead ids)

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

### 87.A — measured (session 67, 2026-11-04), no code

Each line names its instrument. Sources: the 26.3 node of each loader (NeoForge `26.3.0.99` patched sources, Forge
`66.1.0` userdev patches, Fabric API `fabric-events-interaction-v0` mixin bytecode via `javap -v`). 🔑 87.B re-measures
rows M2 and M3 on the 26.1.2 node's floors (NeoForge betas, Forge 62/63) before trusting them there.

| # | question | answer |
|---|---|---|
| M1 | where chance rolls draw from | **One seam:** `Probability.isSuccessfulRoll(p)` = `p >= ThreadLocalRandom.current().nextDouble(1D)`, a `private static` in an interface. All three `evaluate` overloads go through it (read). 21 other draws outside it (grep `nextInt/nextDouble/nextFloat/nextBoolean/ThreadLocalRandom.current()`): Fishing treasure pick + wear (8), Tree Feller orb/drop counts (2), Call of the Wild stats (3), egg-hatch / fishing-wait / bobber mixins (4), sounds (4). None of those decide whether a sub-skill fires |
| M1′ | 🔴 **the trap in forcing it** | forcing the DRAW to `0.0` makes `p >= 0.0` true for **p = 0**, so a rank-locked sub-skill (probability 0) would "fire" and the scenario would pass on a bug. Force-on = draw `Double.MIN_VALUE` (true iff p > 0); force-off = draw `1.0` (true only for p ≥ 1, a guaranteed effect, which is correct) |
| M2 | which hooks a direct server call skips | **Only one: entity use on Fabric.** `UseEntityCallback` is fired from `ServerGamePacketListenerImpl` (Fabric API mixin) and nowhere else; NeoForge fires `EntityInteract` and Forge `EntityInteractSpecific` inside `Player.interactOn`, and our NeoForge/Forge `*PlayerEntityInteractMixin` also inject `interactOn`. So `player.interactOn(...)` skips mcMMO on Fabric/Quilt and reaches it on NeoForge/Forge: a loader-dependent false FAIL. Every other forward fires inside a method the packet handler calls: break (Fabric `PlayerBlockBreakEvents` in `ServerPlayerGameMode`; NeoForge/Forge our `*BlockBreakMixin` on `destroyBlock`, Forge also `onBlockBreakEvent` there), use item / use item on / attack block (`ServerPlayerGameMode.useItem` / `useItemOn` / `handleBlockBreakAction` on all three), damage (`LivingEntity.hurtServer`), death (`LivingEntity.die`). No mixin of ours targets `ServerGamePacketListenerImpl` (grep of every `@Mixin` in common/fabric/neoforge/forge) |
| M3 | XP and creative | `McMMOPlayer.beginUnsharedXpGain` returns at once for a creative player (`McMMOPlayer.java:540`), and `BlockBreakListener` gates bonus drops on creative (`:161`, `:271`, `:376`, `:665`). Gate 14's worlds are CREATIVE, so a scenario player must be switched to SURVIVAL or every XP check fails for the wrong reason. XP is applied synchronously on the server thread (`beginXpGain` → `applyXpGain` → `checkXp`); ability end/tool-lower are `McMMOMod.getScheduler().runLater` tasks, so ability scenarios span server ticks |
| M4 | how a scenario reads the profile without a disk race | in memory, on the server thread: `UserManager.getPlayer(uuid).getProfile()`, as `ClientSmoke.trackIfReady` already does. Disk is only read for persistence, which gate 14 already proves |
| M5 | how cooldowns tick | wall clock: deactivation / cooldown timestamps from `System.currentTimeMillis()` stored on the profile (`McMMOPlayer.java:1298`, `:1415`, `SkillUtils.java:51`). A cooldown scenario checks the refusal right after use, then moves the **stored** timestamp into the past and checks the re-activation. No clock seam, no 240 s waits |
| M6 | how a control can unhook mcMMO | `RecordingLoaderEvents` (clientSmoke source set, probe jars only) already wraps every handler mcMMO registers, on all four loaders. A control mode there registers none. ⚠️ It does **not** unhook common mixins (furnace, brewing, shears, lava, explosions, …): those scenarios get their converse from the 0 % twin and a mutation instead (design below) |
| M7 | roster | 26 / 16 / 111 (corrected above). Child skills: `SkillTools.java:452` (`SALVAGE, SMELTING`). XP call sites outside `McMMOPlayer`: 30 (grep `beginXpGain\|applyXpGain\|beginUnsharedXpGain`), in 19 files |
| M8 | runtime | gate 14 took **~1.5 min per cell** in session 66 (log timestamps in session 66's `g14-results.txt`, a scratchpad file), so a cell launch costs ~30 min across 21 cells before any scenario runs |

### 87.A — design decisions (mine, under the owner's delegation; decisions.md 2026-11-04 "§87 scenario harness")

1. **Gate 15 is its own launch per cell**, through `client-world-check.sh --scenarios` (the same installers, launcher,
   probe jar and built jar as gate 14), with `-Dmcmmo.scenarios=<result>` in place of `-Dmcmmo.clientSmoke`. Gate 14's
   proven flow is left alone, and a failure says which gate it belongs to. Cost: +21 launches (~30 min, M8).
2. **Every player action is a real serverbound packet sent from the client** (`minecraft.getConnection().send(...)`
   on the client thread), so it crosses the real connection and the real packet handler on every loader: M2's Fabric
   gap cannot happen by construction. Break = `ServerboundPlayerActionPacket` START, the real number of ticks the tool
   needs, then STOP (the server checks progress itself); use = `ServerboundUseItemPacket` / `ServerboundUseItemOnPacket`;
   entities = `ServerboundInteractPacket`; sneak / glide = `ServerboundPlayerCommandPacket`; containers =
   `ServerboundContainerClickPacket`; movement = the client player's own movement. **World events with no packet**
   (smelting, brewing, growth, explosions, lava) are driven by world ticks, the player placing / opening what mcMMO
   attributes to them through packets first. Results are read on the server thread (M4).
3. **Each scenario also asserts the forward it rides moved** (the recorder's count, as gate 14's join check). That
   separates *"the action never reached mcMMO"* (harness or loader wiring, reported INCONCLUSIVE with the count) from
   *"mcMMO heard it and did the wrong thing"* (FAIL).
4. **Rolls:** a probe-only mixin on mcMMO's roll, set per scenario to OFF / NATURAL / ON with M1′'s draws. To make that
   a mixin on a concrete method, the draw moves out of the interface into one `final class RollDraw { static double
   next() }` in `common` (production refactor, behaviour identical, no test hook in the release jar). A chance
   scenario runs twice: ON must show the effect, OFF must not. The 21 other draws are asserted by range / membership
   (e.g. a treasure is in the table for that rank), never forced.
5. **Converse proof, three kinds, each seen red:** (a) the whole suite under the **unhooked control** (M6): every scenario that rides a LoaderEvents forward must come out FAIL or INCONCLUSIVE, and the script asserts it
   per scenario by name; (b) every scenario's own twin (roll OFF, level below the unlock rank, ability not readied, or
   the skill switched off in settings.toml) must not show the effect; (c) one source mutation per scenario family,
   recorded with its exit code.
6. **One world per cell**: SURVIVAL, flat, difficulty NORMAL (zombies must not despawn), `doDaylightCycle`/`doMobSpawning`/`doWeatherCycle` off. Each
   scenario gets its own arena (a fixed x offset), and a reset before it: inventory, effects, health, hunger, every
   skill to 0, abilities and cooldowns cleared, then the levels the scenario needs set through the profile. A scenario
   reads every rank / unlock level / XP value from mcMMO's own config at run time, never a literal.
7. **Result file**: one line per scenario (`PASS|FAIL|INCONCLUSIVE <id> <ms> <why>`), then a summary. The script fails
   unless every registered scenario ran and passed, and the number that RAN equals the registry's size, which a test
   in `common` compares against a committed count (a floor over the declared list alone is blind to a loop that never
   ran, memory *declared-length-floor-blind*).
8. **No gameplay fixes inside §87's commits.** A scenario that finds a bug is committed red-marked as a KNOWN-FAIL
   entry with the bug's own TODO row, fixed in its own commit, then the entry is removed. A KNOWN-FAIL entry blocks
   85.J (owner ruling, session 66) and the script prints every one.

### 87.B — plan, file by file (the harness + Mining end to end)

| file | change |
|---|---|
| `common/src/main/java/com/gmail/nossr50/util/random/RollDraw.java` | new: `final class`, `static double next()` = `ThreadLocalRandom.current().nextDouble(1D)` |
| `common/src/main/java/com/gmail/nossr50/util/random/Probability.java` | `isSuccessfulRoll` draws from `RollDraw.next()`; nothing else changes |
| `common/src/test/.../util/random/RollDrawTest.java` | the draw stays in `[0, 1)`; `Probability.ofValue(0).evaluate()` is false over 10⁵ draws (pins M1′ against a future `>`/`>=` edit) |
| `common/src/clientSmoke/.../scenario/Scenario.java`, `ScenarioContext.java`, `ScenarioRunner.java`, `ScenarioRegistry.java`, `Verdict.java` | the loader-free suite: a tick-driven state machine on the client thread (as `ClientSmoke`), each scenario a list of steps (send packets, wait ticks, read on the server thread); the reset of decision 6; per-scenario timing |
| `common/src/clientSmoke/.../scenario/Packets.java` | the packet builders of decision 2 (break with real tick count, use, use-on, interact, command, click) |
| `common/src/clientSmoke/.../scenario/MiningScenarios.java` | `mining.xp` (stone with an iron pickaxe: Mining XP up by the config value, Woodcutting unchanged, `beforeBlockBreak`/`afterBlockBreak` counts up, the block gone); `mining.double_drops` ON + OFF (drop count 2 vs 1 at the rank that unlocks it); `mining.super_breaker` (ready with use item, break, ability flag on, the block breaks at the ability's speed, XP; refused while on cooldown; accepted after the stored cooldown is moved back) |
| `common/src/clientSmoke/.../probe/mixin/RollDrawProbeMixin.java` + the probe mixin configs of each loader | OFF / NATURAL / ON for `RollDraw.next()` |
| `common/src/clientSmoke/.../probe/RecordingLoaderEvents.java` | the unhooked control mode (`-Dmcmmo.scenarios.control=unhooked`): record, do not register |
| `fabric/src/probe/.../McMMOFabricClientSmoke.java`, `neoforge/src/gametest/.../McMMONeoForgeClientSmoke.java`, the Forge equivalent | start the runner when `mcmmo.scenarios` is set, in place of `ClientSmoke` |
| `common/src/test/.../ScenarioRegistryTest.java` | registry size = the committed count; ids unique; every scenario names its twin |
| `scripts/client-world-check.sh` | `--scenarios [--control]`: the property swap, the per-scenario verdict parse, the ran-count floor, `--control` inverted per scenario by name; `--self-test` cases for each new refusal (missing line, a count below the registry, a PASS under the control) |
| `TODO.md` | 87.B RESULT: 21 cells × the Mining scenarios exit 0, the control exit 0 meaning *failed as it must*, the mutations (drop the XP call in `BlockBreakListener`; force `RollDraw` constant) red |

**Proof for 87.B:** builds + suites per branch × node (gate 1); `--scenarios` on all 21 cells exit 0; `--control` on
at least one cell per loader; both mutations red on one cell; the probe-free release jars' SHA unchanged by this
milestone apart from `RollDraw` (it ships), re-proven with gate 3 + gate 14 on one cell per loader.

**87.B progress (session 68, 2026-11-04), before the owner's correction below:** RollDraw seam + RollDrawTest (5);
the harness (`clientsmoke/scenario/`, `ClientDriver`, roll mixin config on all three probe jars, the unhooked control in
`RecordingLoaderEvents`); 4 Mining scenarios on stone; `client-world-check.sh --scenarios [--control]`, self-test 90/0.
Measured on Fabric 0.19.5 / 26.3 only: run 4/4 PASS exit 0; control 4/4 FAIL (exit 0 = held); mutations, each red on
its predicted scenarios only: (a) no XP award → 4 FAIL, exit 1; (b) Double Drops adds 0 + (c) Super Breaker no
Efficiency buff → `double_drops.on` + `super_breaker` FAIL, the other two PASS, exit 1; unit: `>=`→`>` reds 3 RollDrawTest
cases, count 4→5 reds 2 ScenarioRegistryTest cases. (Superseded by the RESULT below.)

### 87.B — revised scope (owner, session 68: *"your tests don't test while in survival, and you're not testing on
### enough blocks — while mining, how do we know drop rate is working correctly?"*)

The 4 scenarios above prove the mechanisms SWITCH (ON fires, OFF does not, on one block). They do not prove the rate is
the configured one, or that every configured block pays. Revised (my calls, recorded in decisions.md 2026-11-04):
1. **Survival is asserted, not assumed.** The reset checks the server's game mode AND waits for the client to report
   SURVIVAL. New `mining.xp.creative`: a creative break pays nothing and drops no bonus, then the same player switched
   to survival is paid (the positive half keeps it failing under the control).
2. **Every configured block, per Minecraft version.** `mining.xp.every_block`: every registered block whose
   experience.yml Mining value is > 0, each placed alone and broken with a netherite pickaxe (Efficiency V, so
   obsidian / ancient debris finish), Mining XP = config × multipliers, at a level the gain cannot level past.
   `mining.double_drops.every_block.{on,off}`: every block with `Bonus_Drops.Mining` true (minus `isDropIllegal`):
   the drop count must be in `[2·min, 2·max]` ON and `[min, max]` OFF, where min / max is vanilla's own drop for that
   block and tool, sampled 32× on the server first (exact for fixed drops, a range for redstone / lapis / glowstone).
   A block that cannot stand alone is listed as skipped in the PASS line, never dropped silently. All failing blocks
   are reported together, not just the first.
3. **The rate, pinned exactly.** New forced-draw mode: a draw at the expected chance ± 1e-9, where expected is
   `min(L / MaxBonusLevel, 1) × ChanceMax / 100` computed in the scenario from advanced.yml (never through
   ProbabilityUtil). `mining.double_drops.rate`: levels 1, 25%, 50%, 99% of MaxBonusLevel (all below Mother Lode),
   just below must double, just above must not. `mining.double_drops.super_breaker_rate`: the same with Super Breaker
   on, at chance × advanced.yml's multiplier (GitHub #5). `mining.mother_lode.rate`: at its unlock, the triple-drop roll's
   boundary. No natural-roll statistics in game (slow and flaky); RollDrawTest covers the draw's range.
4. Scenario timeouts per scenario (the sweeps take minutes); the PASS line carries the coverage ("63 blocks, 2 skipped:
   …"). The pattern (every config entry + boundary-pinned rates + survival asserted + a creative twin) is §87's rule
   for 87.C – 87.E, not a Mining special.

- **RESULT (87.B, session 68, 2026-11-04). STOP for review. NOT PUSHED.**
  - **Scenarios (8):** `mining.xp.every_block`, `mining.xp.creative`, `mining.double_drops.every_block.{on,off}`,
    `mining.double_drops.rate`, `mining.mother_lode.rate`, `mining.super_breaker.drop_rate`, `mining.super_breaker`.
  - **Gate 15 on the three release jars, 21 cells (`client-world-check.sh --scenarios`): 21 / 21 exit 0, 8 / 8 PASS
    each.** Coverage identical on every cell: Mining XP **100 / 100** blocks; bonus drops **48 / 52**, skipped by name
    (gilded_blackstone: vanilla's drop can be zero; small / medium / large amethyst bud: vanilla drops nothing with a
    pickaxe). Rate boundaries: Double Drops 8 points (4 levels), Mother Lode 2, Super Breaker's boost 3. ~6 min a cell.
  - **Control (`--control`): Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4 held**,
    every scenario FAIL (never INCONCLUSIVE: the forwards fired, mcMMO was unhooked).
  - **Mutations, each red on exactly its predicted scenarios (Fabric 26.3), sources restored, diff re-checked:**
    (a) no XP award; (b) Double Drops adds 0; (c) Super Breaker gives no Efficiency; (d) the chance formula 10 % low,
    which reds ONLY the just-below draws (4 of 8 Double Drops points, Mother Lode's triple, Super Breaker's boosted
    point) while the ON / OFF sweeps stay green, so the rate scenarios measure the rate; (e) bonus drops allowed in
    creative. Unit: `>=` → `>` in `RollDraw.succeeds` reds 3 RollDrawTest cases; count 4 → 5 reds ScenarioRegistryTest.
  - **Gate 1:** 12 builds exit 0, 0 failures, all XML fresh: common 1985 / 1981 / 1981 (26.3 / 26.2 / 26.1.2, = baseline
    + 8: RollDrawTest 5, ScenarioRegistryTest 3), fabric 54, neoforge 16, forge 21 (unchanged). After the last harness
    edit: the three new / scanned test classes re-run per node, green; script self-test 90 / 0.
  - **Release jars:** carry `RollDraw` and no probe class; rebuilt after every harness change, SHA-256 identical each time.
  - **Found by the wider scope (each fixed in the harness, none in mcMMO):** a waterlogged sculk-vein state flooded the
    arena (mining in water = 1/25 speed); config.yml gives bonus drops to cobblestone and polished basalt, which
    experience.yml pays no XP (so a drop scenario's proof is mcMMO's roll, not XP); vanilla silently drops a use-on while
    it awaits a position confirm (resent up to 3×, named in the verdict; 0 resends in the final grid); **a slime killed
    the player** on two cells (superflat y = -60; `Slime` is an `Enemy`, not a `Monster`) → every reset is PEACEFUL,
    SPAWN_MONSTERS off, every Enemy cleared, a dead player named at once; one control run caught a FAIL mislabelled
    INCONCLUSIVE (Super Breaker drop rate) and refused it.
  - **Config observed:** this install runs RetroMode (Mother Lode at 1000, Double Drops 0.1 % a level); every rank and
    chance is read at run time, so the scenarios hold in either mode.
  - **Not done in 87.B:** decision 8's KNOWN-FAIL entry type (lands with the first scenario that finds a real bug);
    AGENTS.md / ship-gate text for gate 15 (87.F); every other skill (87.C – 87.E, same pattern).
  - ⬜ **NEXT:** owner review → 87.C (every skill's main XP path, the same every-entry + survival + control pattern).

### 87.C — split into seven stops (session 69, 2026-11-04; my call under the delegation)

26 skills in one review is not reviewable. 87.C is the **main XP path** only: each skill's own bonus drops, treasures
and procs are sub-skills, and stay in 87.E. Each stop follows 87.B's pattern: every config entry, survival asserted,
a creative or wrong-input twin, the unhooked control, mutations seen red, gate 15 on 21 cells.

| stop | skills | why grouped |
|---|---|---|
| **87.C1** | Woodcutting, Excavation, plus the gathering dispatch rule over all four block skills | one block sweep, one listener path (`awardBlockXp`) |
| 87.C2 | Herbalism | three paths of its own (maturity-gated crops, multi-block plants, delayed chorus), and plants that need a support |
| 87.C3 | Swords, Axes, Unarmed, Maces, Spears, Hunter, Unarmored | attack packets on a mob; XP per hit by entity type |
| 87.C4 | Archery, Crossbows, Tridents | projectiles: draw / load / throw over real ticks |
| 87.C5a | Taming, Fishing | interact packets on animals; the fishing wait (split from C5, session 73) |
| 87.C5b | Husbandry | seven verbs over 28 species and the breeding cap: one review on its own |
| 87.C6a | Repair, Salvage | anvil clicks (split from C6, session 75) |
| 87.C6b | Smelting, Cooking | furnace, smoker, campfire, crafting grid |
| 87.C6c | Alchemy | the Concoctions tier fix, then 439 brews |
| 87.C7 | Stealth, Flying, Parkour, Swimming | client-scripted movement |

### 87.C1 — the gathering rule (owner ruling, session 69)

**Found while planning 87.C1, by reading, not by a scenario.** The port pays block-break XP with **any tool or a bare
hand**, in the order Mining → Woodcutting → Excavation → Herbalism (`BlockBreakXp.GATHERING_SKILLS`, since the Phase 3
wiring `2dee33c82`, 2026-07-07; never recorded as a decision). Legacy `BlockListener.onBlockBreak` (`legacy/`, lines
438 – 497) is an `if / else if` chain: **Herbalism first, any tool**; Mining only with a pickaxe or a hoe (on a block
with Mining XP or one a pickaxe is meant for); Woodcutting only with an axe; Excavation only with a shovel. The branch
also owns that skill's bonus drops, treasures and Tree Feller / Giga Drill. Measured over the bundled experience.yml:
three blocks sit in two skills (Shroomlight Woodcutting 100 / Herbalism 250; Nether and Warped Wart Block 1 / 3), and
the port paid Woodcutting where legacy paid Herbalism.

- 🔴 **Ruling (owner, session 69, asked with "legacy rules" as the recommendation): legacy rules.** Herbalism first
  with any tool; Mining needs a pickaxe or hoe, Woodcutting an axe, Excavation a shovel; each skill's bonus drops,
  treasures and super-ability block work run only in its own branch.
- [x] **The fix, its own commit (decision 8)** — DONE session 69: `BlockBreakXpTest` 31 / 31 green, and 17 red with
  the old any-tool resolver swapped back in (the 11 wrong-tool cases, the 5 shared-block cases, the cobblestone
  branch); gate 1 12 / 12 exit 0, 0 failures (common 2010 / 2006 / 2006 = baseline + 25, fabric 54, neoforge 16,
  forge 21); wiki/Skills.md names each skill's tool, qualified by jar. The tool is read in BEFORE: by AFTER a tool
  used up by the break has left the hand. Its in-game proof is 87.C1's scenarios.
  The plan as written: `BlockBreakXp.branch(blockId, GatherTool)` (pure, MC-free) returns the
  legacy branch; `BlockBreakListener`'s single-block path runs only that branch's XP, bonus drops, treasures, Giga
  Drill and Tree Feller. Lake Raider (Swimming, a port addition) stays independent. Crop and multi-block plant paths are
  Herbalism already and are untouched. `BlockBreakXpTest` rewritten to the per-tool rule and seen red against the old
  resolver.

### 87.C1 — plan, file by file

| file | change |
|---|---|
| `common/src/main/java/com/gmail/nossr50/skills/GatherTool.java` | new: `PICKAXE, HOE, AXE, SHOVEL, OTHER` |
| `common/src/main/java/com/gmail/nossr50/skills/BlockBreakXp.java` | `branch(blockId, tool)` (legacy order and tool gate); `resolve(blockId, tool)` = the branch's skill and its XP, or null; the any-tool `resolve(blockId)` goes |
| `common/src/main/java/com/gmail/nossr50/platform/ItemUtils.java` | `gatherTool(ItemStack)` |
| `common/src/main/java/com/gmail/nossr50/mc/listeners/BlockBreakListener.java` | the single-block path dispatches on the branch (XP; Mining / Woodcutting / Herbalism bonus drops; Excavation treasures + Giga Drill; Tree Feller) |
| `common/src/test/java/com/gmail/nossr50/skills/BlockBreakXpTest.java` | the matrix: each skill's block × each tool; the three shared blocks pay Herbalism with an axe; a hoe pays Mining; a pickaxe-intended block with no XP is the Mining branch with no reward |
| `common/src/clientSmoke/.../scenario/BlockSweeps.java` | new: Mining's sweep helpers made skill-generic (`placeAlone`, `xpBlocks(skill)`, `expectedXp(skill, block)`, `levelThatHolds(skill, gain)`, the legacy rule restated from `legacy/`, independent of `BlockBreakXp`); `MiningScenarios` uses them, no behaviour change |
| `common/src/clientSmoke/.../scenario/GatheringScenarios.java` | new: `woodcutting.xp.every_block` (netherite axe), `excavation.xp.every_block` (netherite shovel, rolls OFF so no treasure XP); each block paid to the skill the legacy rule names (the 3 shared blocks → Herbalism, named in the PASS line). `gathering.xp.creative` (log + dirt pay nothing in creative, then pay in survival). `gathering.xp.tool_gate` (stone, oak log, dirt, Shroomlight, a poppy × bare hand, stick, pickaxe, hoe, axe, shovel: exactly the legacy skill moves, by its config XP, or nothing). `gathering.bonus.tool_gate` (rolls ON at each bonus sub-skill's unlock: a bonus round only in the block's own branch; dirt pays no Excavation XP, so no treasure, with a wrong tool) |
| `ScenarioRegistry.java` + `ScenarioRegistryTest` | 8 → 13 |
| `TODO.md` | RESULT |

**Why the tool gate is a matrix of 5 blocks, not every block × every tool:** the rule is keyed on the tool and the
branch, never on the block; every block's own XP is already covered once per skill by the sweeps, with the right
tool. Every block × 6 tools would add Mining's 100 blocks by hand (obsidian by hand is 250 s).

**Proof for 87.C1:** gate 1 (12 builds, JUnit totals from fresh XML); `dev-server-smoke.sh` on Fabric 26.3 (a gameplay
change); gate 15 on all 21 cells exit 0; `--control` on one cell per loader; mutations red on exactly their
predicted scenarios: (a) the tool gate removed (any tool pays), (b) Woodcutting ahead of Herbalism, (c) no Excavation
XP award. The release jar changes this time (the fix ships), so gates 3 and 14 also run on one cell per loader.
**Predictions, written before any mutation ran:** (a) red: `gathering.xp.tool_gate`, `gathering.bonus.tool_gate`;
the other 11 green. (b) red: `woodcutting.xp.every_block` (the 3 shared blocks), `gathering.xp.tool_gate`
(Shroomlight × axe), `gathering.bonus.tool_gate` (Shroomlight × axe moves Woodcutting); the other 10 green. (c) red:
`excavation.xp.every_block`, `gathering.xp.creative`, `gathering.xp.tool_gate` (dirt × shovel);
`gathering.bonus.tool_gate` not predicted (it depends on whether a dirt treasure pays XP at that level); the rest green.

**87.C1 progress (session 69), found by the first gate-15 runs on Fabric 26.3, each fixed before the grid:**
- 🔴 **The game paused itself** ("Saving and pausing game..." as the scenarios began: the window lost focus to another
  program on this machine). A paused singleplayer game stops its server's world ticks, so every break stalled:
  Mining's sweep ran past its 600 s timeout (145 s in 87.B) and the client was killed at 900 s. Harness fix:
  `ScenarioRunner` switches `pauseOnLostFocus` off and closes any pause screen during RUN (its own `onClose`, as Esc),
  logged. gotchas.md 2026-11-04.
- 🔴 **Polished basalt's Mining bonus row became unreachable** under the ruling: no Mining XP, and absent from the
  pickaxe list legacy's Mining branch also accepts (legacy's list has `basalt`, not `polished_basalt`). Both Mining
  every-block drop sweeps went red on it. My call: add it to `MaterialMapStore.intendedToolPickAxe` (vanilla mines it
  with a pickaxe; that also puts it in Super Breaker's set, like basalt), its own commit, guarded by the new
  `BonusDropRowsReachableTest` (139 rows; red on exactly `Mining.Polished_Basalt` before the line, green after). The
  test names the 8 rows that stay unreachable with their reasons: 3 Woodcutting rows on Herbalism blocks, 2 Herbalism
  rows on stems (Woodcutting's), and 3 Herbalism rows with no XP of their own (vines, bamboo sapling), which ride the
  multi-block plant path and are measured at 87.C2.
- **My expectation was wrong, not mcMMO:** oak log × axe with every roll ON gave 2 bonus rounds. Clean Cuts has no
  rank of its own; it is gated on Harvest Lumber's rank 1 and rolls its own chance, exactly as legacy
  (`WoodcuttingManager#checkCleanCutsActivation`). The scenario now computes each branch's rounds from advanced.yml's
  chance at the level it set (`configuredChance`, moved to `BlockSweeps`).
- Third run: **13 / 13 PASS** on Fabric 0.19.5 / 26.3; no pause that run (so the guard did not fire; it is in place,
  not proven in action). Coverage: Woodcutting XP 50 / 50 blocks (3 paid to Herbalism by the legacy order),
  Excavation 16 / 16, tool gate 30 / 30 cells, bonus tool gate 17 / 17.
- **Mutations (Fabric 26.3, each applied by script, the release jars rebuilt, the sources restored and `cmp`-checked,
  the release jars' SHA back to the pre-mutation value after the final rebuild): each red on exactly its prediction.**
  (a) tool gate removed → `gathering.xp.tool_gate` 14 / 30 cells, `gathering.bonus.tool_gate` 9 / 17; 11 green.
  (b) Woodcutting before Herbalism → `woodcutting.xp.every_block` 3 / 50 (the wart blocks, Shroomlight),
  `gathering.xp.tool_gate` and `gathering.bonus.tool_gate` on Shroomlight × axe only; 10 green.
  (c) no Excavation XP → `excavation.xp.every_block` 16 / 16, `gathering.xp.creative`, `gathering.xp.tool_gate` on
  dirt × shovel only; 10 green, `gathering.bonus.tool_gate` among them (the unpredicted row: there the dirt treasure's
  own XP moves Excavation).

- **RESULT (87.C1, session 69, 2026-11-04). STOP for review. NOT PUSHED.** Three local commits: the gathering fix
  (633047863), the polished-basalt fix + `BonusDropRowsReachableTest`, the scenarios.
  - **Scenarios (13 = Mining's 8 + 5):** `woodcutting.xp.every_block`, `excavation.xp.every_block`,
    `gathering.xp.creative`, `gathering.xp.tool_gate`, `gathering.bonus.tool_gate`.
  - **Gate 15 on the three release jars, 21 cells: 21 / 21 exit 0, 13 / 13 PASS each** (~8 min a cell). Coverage on
    every cell: Woodcutting 50 / 50 blocks, Excavation 16 / 16, tool gate 30 / 30, bonus gate 17 / 17; Mining as 87.B.
  - **Control (`--control`), one cell per loader on 26.3 (Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge
    66.1.0): 4 / 4 held**, 13 / 13 FAIL each, none INCONCLUSIVE.
  - **Mutations:** all three red on exactly their predictions (above).
  - **Gate 1 on the final tree:** 12 builds exit 0, 0 failures, all XML fresh: common 2011 / 2007 / 2007 (26.3 / 26.2
    / 26.1.2 = 87.B's + 25 BlockBreakXpTest + 1 BonusDropRowsReachableTest), fabric 54, neoforge 16, forge 21.
  - **The jars the grid tested are this tree's:** after gate 1, the 3 release jars and 9 probe jars were rebuilt and
    all 12 match the grid's SHA-256 byte for byte.
  - **Release jars changed (both fixes ship), so on one cell per loader (26.3):** gate 3 `--probe` exit 0 ×4 (PASS 11
    each), gate 14 exit 0 ×4, both self-tests exit 0; `dev-server-smoke.sh --loader fabric` exit 0 (PROVEN). One
    runner slip, not a gate failure: Fabric gate 3 first ran with `--loader-version`, which Fabric refuses (exit 2,
    nothing proven); re-run with the version positional, as documented: exit 0 on Fabric Loader 0.19.5.
  - **Not proven:** the pause guard firing (no cell paused after it landed); gate 3 / 14 on 26.2 and the 26.1.x
    versions (gate 15's 21 cells booted and joined each of them with these jars).
  - ⬜ **NEXT:** owner review → 87.C2 (Herbalism: crops by maturity, multi-block plants, chorus, plants that need a
    support; and the 3 Herbalism bonus rows with no XP of their own).

**NOT doing in 87.C1:** Herbalism's own paths (87.C2); bonus-drop *rates* for Woodcutting / Excavation treasures
(sub-skills, 87.E); the hand-placed-block rule (an anti-exploit, 87.E); the ability-readying gate in
`SuperAbilityListener` (87.D); the KNOWN-FAIL entry type (the fix lands before its scenario, so no red entry exists).

### 87.C2 — Herbalism: measured (session 70, 2026-11-05, by reading `BlockBreakListener`, `HerbalismManager`, `legacy/`)

Herbalism pays through **four** paths, and only one of them is the gathering rule 87.C1 tested:
1. **Multi-block plants** (`MaterialMapStore` sets: cactus, cactus flower, chorus, sugar cane, kelp, tall seagrass,
   tall grass, large fern, bamboo, twisting vines body; hanging: weeping vines body, cave vines body, pale hanging
   moss). Snapshotted in BEFORE, then three shapes: chorus flood fill (up + 4 sides), cactus column, a straight scan
   up (down for a hanging plant) that stops at the first block outside the sets. Every block is paid at once except
   the non-origin chorus blocks, which are paid 40 ticks later **only if they fell**. Then the tall-plant cap
   (`LimitTallPlantFarming`: cactus 3, sugar cane 3, bamboo 20, kelp 26, chorus plant 22 × the origin's XP).
2. **Maturity-gated crops**: an ageable block with Herbalism XP that is neither bizarre (cactus, kelp, sugar cane,
   bamboo) nor chorus. Pays only at its maximum age (sweet berry bush: age ≥ 2) and **ignores the hand-placed flag**
   (legacy: a crop you planted pays once it grew). On 26.3 that is wheat, carrots, potatoes, beetroots, nether wart,
   cocoa, sweet berry bush and cave vines (head, age 0 – 25).
3. **The gathering rule** (87.C1): every other Herbalism block, any tool, hand-placed blocks pay nothing.
4. **Berry harvest** (`SuperAbilityListener#maybeHarvestBerryBush`, legacy `processBerryBushHarvesting`): right-click
   a sweet berry bush at age 2 → its XP, age 3 → twice, paid a tick later only if the bush was actually reaped.

- 🔴 **Found: a cactus broken in the middle pays for the blocks below it**, which stay standing and pay again when
  broken. `MultiBlockPlantTraversal.addCactusColumn` walks up AND down (legacy's intended walk; legacy's own never ran,
  so real legacy paid one block). **Ruling (owner, session 70, asked with this as the recommendation): pay what
  falls** — the cactus column walks up only, like sugar cane, still capped at 3 blocks of XP. Its own commit
  (decision 8), `MultiBlockPlantTraversalTest` rewritten red-first, wiki *Differences* line updated.
- **The 3 Herbalism bonus rows with no XP of their own** (`Weeping_Vines`, `Twisting_Vines`, `Bamboo_Sapling`,
  `BonusDropRowsReachableTest`): unreachable in legacy too. Legacy's Herbalism branch runs only for a block with
  Herbalism XP, and its scan stops at a head (`weeping_vines`, `twisting_vines`) that is in neither set; a bamboo
  sapling is below the bamboo it grows into, and the scan goes up. **My call: kept as named dead rows, legacy-faithful;
  the test's reasons now say so** instead of "measured at §87.C2".
- **Carried to 87.E, not touched here (bonus drops are sub-skills):** legacy filtered every bonus drop by the
  **dropped item's** type too (`BlockListener#onBlockDropItem` re-checks `Bonus_Drops` for each item, and backs out
  when more than one block item dropped). The port rolls the whole loot table again (`BlockDrops.dropBonusLoot`), so
  a mature wheat's bonus round doubles its seeds as well, and that class's javadoc ("the only observable difference
  from legacy is … Fortune") is wrong. Measure first at 87.E; it may be an owner question.

### 87.C2 — plan, file by file (my calls under the delegation; decisions.md 2026-11-05)

| file | change |
|---|---|
| `common/src/main/java/com/gmail/nossr50/skills/herbalism/MultiBlockPlantTraversal.java` | cactus walks up only (the ruling); javadoc says why |
| `common/src/test/java/com/gmail/nossr50/skills/herbalism/MultiBlockPlantTraversalTest.java` | the both-ways case becomes "broken in the middle takes itself and what is above, never what is below"; seen red on the old walk first |
| `wiki/Differences-from-mcMMO.md` | the chorus line becomes "A chorus tree or a cactus pays for every block that falls" |
| `common/src/test/java/com/gmail/nossr50/skills/BonusDropRowsReachableTest.java` | the 3 reasons: dead in legacy too |
| `common/src/clientSmoke/.../scenario/PlantSpecimens.java` | new: stands any Herbalism block in its smallest natural form, searching a support catalog (the floor, farmland, sand with water beside it, soul sand, nylium, end stone, moss, clay, water below, a ceiling, a wall behind) and its states until `canSurvive`; both halves of a two-block plant; an ageable at a given age; columns for the multi-block cases. The legacy plant rule restated from `legacy/` (the sets, the three shapes with the cactus ruling, the maturity rule, the tall-plant limits), never read from mcMMO's own classes, as `BlockSweeps.legacyPayer` |
| `common/src/clientSmoke/.../scenario/HerbalismScenarios.java` | new, 7 scenarios (below) |
| `ScenarioRegistry.java` + `ScenarioRegistryTest` | 13 → 20 |
| `TODO.md` | RESULT |

**Scenarios (all with an Efficiency V netherite hoe unless a tool is the point, rolls OFF so no bonus round or Green
Thumb replant moves anything, survival asserted by the reset):**
- `herbalism.xp.every_block`: every block experience.yml pays Herbalism for, read from this Minecraft's registry, in
  its smallest natural form (an ageable at its maximum age): Herbalism moves by the restated rule's figure × the
  multipliers, no other skill moves. Blocks that cannot stand here are skips named in the PASS line.
- `herbalism.xp.maturity`: every maturity-gated crop (found by its `age` property, not a list) at every age: paid at
  maturity only. Plus a crop **planted by a real use-on packet** (the placed flag is set, asserted), grown by setting
  its age: paid when mature, nothing at age 0; a poppy placed the same way pays nothing (the contrast that shows the
  bypass is the crops' alone).
- `herbalism.xp.multi_block`: sugar cane 3 and 5 tall (5 is capped to 3), cactus 3 tall broken at the bottom and in
  the middle (the ruling: 2 blocks, and the bottom block still pays its own 30 after), cactus with its flower, bamboo,
  a kelp column, twisting vines, weeping vines, cave vines and pale hanging moss hanging, tall grass broken from the
  bottom (both halves) and from the top (one). Each: XP = the restated rule, and **every block paid fell** (the
  ruling's invariant, checked on every case).
- `herbalism.xp.chorus`: a branched chorus tree on end stone broken at its base: only the origin is paid at once; 40+
  ticks later the rest, exactly the blocks that fell; and a side branch broken off pays only that branch.
- `herbalism.xp.berry_harvest`: right-click a sweet berry bush (real use-on packets) at ages 0 – 3: 0, 0, its XP,
  twice it; bone meal on an age-2 bush grows it instead of reaping it and pays nothing.
- `herbalism.xp.creative`: mature wheat, a poppy, 2-tall sugar cane and a chorus flower pay nothing in creative, then
  pay in survival.
- `herbalism.xp.any_tool`: mature wheat (crop path), 2-tall sugar cane (multi-block path) and a dandelion (gathering
  path) × bare hand, stick, pickaxe, hoe, axe, shovel, sword: Herbalism pays the same each time (the crop and plant
  paths never go through `BlockBreakXp.branch`, so 87.C1's matrix did not cover them).

**Proof for 87.C2:** gate 1 (12 builds, JUnit totals from fresh XML); `dev-server-smoke.sh --loader fabric` on 26.3
(the fix is gameplay); gate 15 on all 21 cells exit 0; `--control` on one cell per loader (each scenario must FAIL);
the release jar changes (the fix ships), so gates 3 + 14 on one cell per loader. **Mutations, predicted before any
runs:** (a) the cactus walk back to both ways → red `herbalism.xp.multi_block` (the middle break) only; (b) the
maturity gate removed (`isAgeableMature` always true) → red `herbalism.xp.maturity` only (every_block places crops
mature); (c) the chorus delay check removed (pay the snapshot at once) → red `herbalism.xp.chorus` only; (d) no
berry XP → red `herbalism.xp.berry_harvest` only. Every other scenario green under each.

**87.C2 progress (session 70), found by the first gate-15 runs on Fabric 26.3, each fixed in the harness:**
- Run 1, 19 / 20: `herbalism.xp.multi_block` red on kelp and on the case after it: **Swimming moved**. A broken kelp
  column leaves water sources that reach the player inside the settle, and Swimming pays for time in water. The
  scenario was right to fail it; the arena now rings any plant that holds water with glass (`PlantSpecimens.enclose`).
  Same run: `tall_seagrass` was a skip; its lower half stands only where a water source already is, so a support
  "a water source, ringed with glass" was added.
- Run 2, 19 / 20: `herbalism.xp.every_block` INCONCLUSIVE on `vine`, "broken but the forward never reached mcMMO".
  That new support came early in the list: the vine clung to the glass ring and the water placed above it washed it
  away, no player involved. The support moved last with water at the plant's own block only, and `stand` prefers a
  state vanilla would not reshape (`Block.updateFromNeighbourShapes`). gotchas.md 2026-11-05.
- Random ticks are off in the gate-15 world (`ScenarioRunner.prepare`, `RANDOM_TICK_SPEED` 0): a crop growing
  between standing and breaking would change what a maturity cell pays.
- Run 3: **20 / 20 PASS**.

- **RESULT (87.C2, session 70, 2026-11-05). STOP for review. NOT PUSHED.** Two local commits: the cactus fix
  (ee14fbece) and the scenarios.
  - **Scenarios (20 = 13 + 7):** `herbalism.xp.every_block`, `.maturity`, `.multi_block`, `.chorus`,
    `.berry_harvest`, `.creative`, `.any_tool`.
  - **Gate 15 on the three release jars, 21 cells: 21 / 21 exit 0, 20 / 20 PASS each** (~11 min a cell). Coverage
    identical on every cell, 26.1 to 26.3: Herbalism XP **106 / 106** blocks, none skipped; crop × age **65 / 65**
    (8 crops); multi-block cases 15 / 15; chorus: the base break 6 / 6 other blocks fell, the side branch 1 / 4;
    berry bush 4 ages + bone meal; creative 4 / 4; plant × tool 21 / 21.
  - **Control (`--control`), one cell per loader on 26.3 (Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge
    66.1.0): 4 / 4 held**, 20 / 20 FAIL each, none INCONCLUSIVE.
  - **Mutations (Fabric 26.3), each red on exactly its prediction, the other 19 green, sources restored and
    `cmp`-checked, the release jars' SHA-256 back to the pre-mutation value:** (a) cactus walks both ways →
    `multi_block` on "cactus 3 tall, broken in the middle" only (90 paid, the rule 60); (b) maturity gate removed →
    `maturity` 56 / 65 cells, exactly every immature age (its planted-crop steps did not run: the sweep fails first);
    (c) chorus delay removed → `chorus` at "only the block broken is paid at once" (22 = the whole tree under the
    22× tall-plant cap, the rule 1); (d) no berry XP → `berry_harvest` ages 2 and 3 only.
  - **Gate 1 on the final tree:** 12 builds exit 0, 0 failures, XML fresh: common 2012 / 2008 / 2008 (= the fix's
    figure), fabric 54, neoforge 16, forge 21. NeoForge and Forge were up to date (inputs unchanged since the fix),
    so their 6 suites were re-run with `cleanTest` to write fresh XML: 16 / 21 each, 0 failures.
  - **Release jars changed (the fix ships), so on one cell per loader (26.3):** gate 3 `--probe` exit 0 ×4 (PASS 11
    each), gate 14 exit 0 ×4, both self-tests exit 0; `dev-server-smoke.sh --loader fabric --node 26.3` exit 0
    (PROVEN). The runner now passes Fabric's gate-3 loader version positionally (87.C1's slip, not repeated).
  - **The jars the gates tested are this tree's:** release + 9 probe jars hashed before the grid and after the
    smoke, byte-identical.
  - **Not proven:** gates 3 / 14 on 26.2 and 26.1.x (gate 15's 21 cells booted and joined each with these jars);
    the 3 dead Herbalism bonus rows in game (read from `legacy/`, held by `BonusDropRowsReachableTest`).
  - ⬜ **NEXT:** owner review → 87.C3 (Swords, Axes, Unarmed, Maces, Spears, Hunter, Unarmored: attack packets on a
    mob, XP per hit by entity type).

**NOT doing in 87.C2:** Herbalism bonus drops and their rates, Green Thumb, Hylian Luck, Shroom Thumb, Farmer's
Diet (sub-skills, 87.E); Green Terra (87.D); the AFK-on-a-vehicle rule and the hand-placed rule for non-crops
(anti-exploits, 87.E, except the poppy contrast above); the bonus item-type question (87.E, above).

### 87.C3 — melee combat: measured (session 71, 2026-11-05; `javap -c` on the five 26.x merged jars, `legacy/`, the port)

| # | question | answer |
|---|---|---|
| C3-M1 | how a melee hit reaches the server | the client's left click sends `ServerboundAttackPacket(entityId)` (one int, the same on 26.1, 26.1.1, 26.1.2, 26.2, 26.3) → `ServerGamePacketListenerImpl.handleAttack` → `ServerPlayer.attack`. 🔴 **A held spear (`PIERCING_WEAPON` component) makes `handleAttack` return without attacking**: the client sends `ServerboundPlayerActionPacket` action `STAB` instead (`MultiPlayerGameMode.piercingAttack`), and the server runs `PiercingWeapon.attack` → `LivingEntity.stabAttack` on every entity along the look ray. 🔴 Both refuse a swing while `cannotAttackWithItem` (the attack cooldown, with a small tolerance): a scenario waits for a full charge before every hit |
| C3-M2 | the per-hit formula, port vs legacy | identical: the entity's `Combat.Multiplier` row by category (Animal: its row, else `Animals`; Monster: its row, else 0; anything else: its row, else 1.0; a player-made iron golem nothing), × 10, × the spawn-origin multiplier, × the arm's multiplier; credited damage = min(what landed, the health it had), capped at `ExploitFix.Combat.XPCeiling.Damage_Limit` (100); `(int)` truncation; then the skill and global modifiers of every gain |
| C3-M3 | the weapon dispatch, port vs legacy | identical: sword → Swords, axe → Axes, mace → Maces, trident (melee) → Tridents, spear → Spears (legacy keys on the `spear` damage type, which every spear stamps), an empty hand → Unarmed (any non-tool too when `Items_As_Unarmed`, default false); anything else pays nothing |
| C3-M4 | 🔴 **own pet** | legacy returns before the weapon dispatch when the target is the attacker's own tamed pet (`isFriendlyPet`): no ability activation, no bonus, no XP. And `processCombatXP` multiplies a mob a player tamed by `Experience_Formula.Player_Tamed.Multiplier` (code default 0.0, never in the shipped yml), so an arrow into a pet pays 0 too. The port has neither: the pet check sits only in the AoE path (`CombatUtils.shouldBeAffected`), and `ExperienceConfig.getTamedMobXpMultiplier` is read by nothing. **Ruling (owner, session 71, asked with this as the recommendation): legacy.** |
| C3-M5 | spawn origin | `EntityType.create(level, reason)` stamps the origin: `COMMAND` / `SPAWN_ITEM_USE` / `DISPENSER` → Eggs (0), `SPAWNER` → Mobspawners (0), `STRUCTURE` → Nether_Portal (0), `BREEDING` → Breeding (1.0). A harness mob spawned "by command" pays nothing by design, so scenarios create with `NATURAL`, and without `finalizeSpawn` (no random armour, babies or jockeys) |
| C3-M6 | Hunter | per KILL: the tier's price (experience.yml `Hunter.Tier_1..4`), the tier from advanced.yml's rule (non-monster T1, or T2 at ≥ 60 health; monster T2, T3 at ≥ 30 health or ≥ 6 attack, T4 at ≥ 150 health; `Tiers.Overrides` first). Gates: the killing blow is the player's, PVE switch, not a summon, not a built golem (iron when player-made, snow, copper), spawn origin counts. Kill counts live on the profile and survive the reset; Mob Mastery adds damage AFTER the XP is paid, so the reset clears them |
| C3-M7 | Unarmored | the pre-armour damage of a hit by a living attacker other than the player, while every armour slot is empty: min(damage, 20) × `Unarmored.XP_Per_Damage`, at most `Max_Awards_Per_Attacker` (20) times per attacker. PEACEFUL zeroes mob damage to a player, so combat scenarios raise the difficulty to NORMAL for themselves (NORMAL leaves a mob's damage unscaled) |
| C3-M8 | damage added after the XP | Agility Smash (sprinting), Stealth Assassin (sneaking), Hunter Mob Mastery: scenarios stand still, unsneaked, kills cleared, so the health a mob loses is the damage the XP was paid on |
| C3-M9 | 🔴 the control's blind spot | melee and Unarmored XP run from `LivingEntityDamageMixin` → `EntityDamageListener.onModifyAppliedDamage`, a COMMON mixin, not a LoaderEvents forward, so the unhooked control (§87.A M6) leaves them running and every combat scenario would PASS under it |

**My calls (decisions.md 2026-11-05 "§87.C3"):**
1. **The control unhooks the damage seam too**: a probe-only mixin in `mcmmo_scenario.mixins.json` (all three probe jars) on `EntityDamageListener.onModifyAppliedDamage` and `recordPreArmorDamage` returns vanilla's amount while `-Dmcmmo.scenarios.control=unhooked`. Same mechanism as `RollDrawProbeMixin`.
2. **The ruling's reach**: a player's MELEE hit on their own pet gets nothing from mcMMO (weapon arm with its ability activation, bonus and XP; and the port's own melee additions Smash, Assassin and Hunter mastery). A projectile keeps its bonuses (legacy) and pays XP × Player_Tamed. A pet someone else tamed (LAN): × Player_Tamed, only when no spawn-origin marker applies first (legacy's `else if` order). **Hunter** (a port skill) does not count a kill of a tamed creature, the same farm. `Player_Tamed` joins the shipped experience.yml under `Experience_Formula`, so an operator can see it.
3. Every scenario hits through a real attack / STAB packet at full charge; a mob stands 2 blocks in front (plus half its width), NoAI, persistent; the scenario asserts the `allowDamage` forward (or `afterDeath` for a kill) moved, so an attack the server dropped is INCONCLUSIVE, never a verdict.
4. The XP figure is restated in the harness from legacy (C3-M2) and Hunter's tier from advanced.yml's own rule (C3-M6), never read through `CombatXp` / `MobTiers`.

### 87.C3 — plan, file by file

**Commit 1, the fix (decision 8), red-first:**

| file | change |
|---|---|
| `common/.../mc/listeners/EntityDamageListener.java` | `isOwnPet(target, attacker)`; the melee arms (weapon, Smash, Assassin, Hunter mastery's melee half) return the amount untouched for it |
| `common/.../platform/CombatUtils.java` | `processCombatXP`: a tamed target with no origin marker × `getTamedMobXpMultiplier()` |
| `common/.../mc/listeners/HunterListener.java` | `qualifyingKiller`: a tamed victim does not count |
| `common/src/main/resources/experience.yml` | `Experience_Formula.Player_Tamed.Multiplier: 0` with a comment |
| `common/src/test/.../EntityDamageListenerOwnPetTest.java` (new), `HunterListenerTest` | own pet: no bonus, no XP, no activation; someone else's pet: bonus, XP × Player_Tamed; untamed: unchanged; a bred tamed animal: Breeding wins; Hunter refuses a tamed victim. Seen red before the fix |
| `wiki/Differences-from-mcMMO.md` | caveat pass for pets / tamed (grep the symptom) |

**Commit 2, the scenarios:**

| file | change |
|---|---|
| `common/src/clientSmoke/.../scenario/mixin/ControlDamageProbeMixin.java` + `mcmmo_scenario.mixins.json` | call 1 |
| `common/src/clientSmoke/.../scenario/Actions.java` | `attack(entity)` (attack packet, waits for a full charge first) and `stab()`; each waits for its forward |
| `common/src/clientSmoke/.../scenario/Mobs.java` (new) | spawn a living type NATURAL (or a given origin), NoAI, in front of the player at reach; `combatXp(...)` restated (C3-M2); `hunterTier(...)` restated (C3-M6); the list of every living type this Minecraft registers |
| `common/src/clientSmoke/.../scenario/ScenarioContext.java` | reset clears Hunter kill counts; `difficulty(NORMAL)` helper |
| `common/src/clientSmoke/.../scenario/CombatScenarios.java` (new) | 9 scenarios, below |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 20 → 29 |

**Scenarios (rolls OFF, every combat skill at a level the gain cannot complete, survival asserted):**
- `combat.xp.every_entity`: every living type this Minecraft registers bar the player, one hit with a netherite sword: Swords = the restated formula on the health it lost; Hunter may move only if it died; no other skill. Skips named (a type the attack cannot reach or that cannot stand here).
- `combat.xp.weapons`: a fresh zombie per item: every sword, axe, mace, spear (STAB) and trident, a bare hand → its skill by the formula; a pickaxe, shovel, hoe, stick, bow and a block → nothing (`Items_As_Unarmed` read: when on, the non-tools pay Unarmed).
- `combat.xp.creative`: a creative hit pays nothing, then the same player in survival is paid.
- `combat.xp.origin`: zombies created SPAWNER, COMMAND, STRUCTURE and a cow created BREEDING: per-hit XP × the origin's multiplier (0, 0, 0, 1.0); a NATURAL one pays in full.
- `combat.xp.own_pet` (the ruling): the player's own wolf hit with a sword at a Swords level where the bonus is > 0: no XP, and it loses exactly what an untamed wolf hit the same way loses minus mcMMO's bonus (the untamed one pays, keeping the scenario red under the control).
- `hunter.xp.every_entity`: every living type, health set to 1, killed by one sword hit: Hunter = its restated tier's price, its kill count + 1; Swords by the formula on 1 health.
- `hunter.xp.gates`: SPAWNER / COMMAND / BREEDING creatures, a player-made iron golem, a snow golem and the player's own tamed wolf killed → no Hunter XP or count; a zombie killed by something else (generic damage) → nothing; a NATURAL zombie → paid.
- `unarmored.xp`: a NoAI zombie's own `doHurtTarget` on the bare player: Unarmored = min(damage, 20) × XP_Per_Damage; the same with a leather chestplate on → nothing; cactus damage (no living attacker) → nothing.
- `unarmored.xp.attacker_cap`: one zombie pays exactly `Max_Awards_Per_Attacker` hits, the next pays nothing; a second zombie pays again.

**Proof for 87.C3:** gate 1 (12 builds, fresh XML); `dev-server-smoke.sh --loader fabric` on 26.3 (gameplay fix); gate 15 on all 21 cells exit 0; `--control` on one cell per loader, every scenario FAIL; gates 3 + 14 on one cell per loader (the release jar changes). **Mutations, predicted before any run:** (a) no `processCombatXP` in the melee arm → red `combat.xp.every_entity`, `.weapons`, `.creative`, `.origin`, `.own_pet` (its untamed half) and both `hunter.*` (their Swords checks); (b) the origin multiplier ignored → `combat.xp.origin` and `hunter.xp.gates` (it scores Swords on its spawner, egg and portal zombies too; corrected before any mutation ran, session 71); (c) the own-pet check removed → `combat.xp.own_pet` only; (d) no Hunter kill XP → `hunter.xp.every_entity` and `hunter.xp.gates` (its natural zombie); (e) no Unarmored award → `unarmored.xp` and `.attacker_cap`; (f) the spear arm removed from `classifyMainHand` → `combat.xp.weapons` on the spears only.

**NOT doing in 87.C3:** the super abilities (Serrated Strikes, Skull Splitter, Berserk, Maces' and Spears' abilities: 87.D); the sub-skills (Stab, Axe Mastery, Critical Strikes, Rupture, Disarm, Cripple, Momentum, Iron Skin, Thorny Skin, Dodge, Counter Attack, Mob Mastery thresholds, Trophy Hunter: 87.E); PvP (no second player); the per-skill PVE switches (87.E with the other config toggles); thrown tridents and projectiles (87.C4); the XP ceiling at 100 damage (no vanilla melee hit reaches it).

**Risk:** gate 15 grows to ~17 min a cell (~6 h for 21 cells, sequential, because other sessions share the machine). It is the release gate, so the full grid stays the milestone proof; revisited if a stop's grid passes 8 h.

**87.C3 progress (session 71), found by the first gate-15 runs:**
- **The suite outgrew gate 14's client timeout.** 29 scenarios take ~14 min a cell; a Quilt 26.3 client that had written
  29/29 PASS was still quitting at 900 s and was killed (exit 143). `client-world-check.sh --scenarios` now defaults to
  2400 s (`CLIENT_CHECK_TIMEOUT` still overrides); gate 14 keeps 900.
- **A new shipped YAML key trips the YAML guard once per existing run dir** (gotchas.md 2026-11-05): mcMMO's updater
  appended `Player_Tamed` to each cell's old experience.yml. Measured: the only change is those 2 lines. The 20 stale
  copies were backed up (session scratchpad `yml-backup/`, cmp-verified) and removed, so each cell writes a current one.
- 🔴 **NeoForge discarded every mcMMO damage change** (neo-26.3, `combat.xp.weapons` bare hand: a zombie lost 0.94
  and Unarmed was paid for 3.8; `combat.xp.own_pet`: a wild wolf lost 8 to a sword that paid Swords for 10.5).
  Measured with `javap -c` on NeoForge's patched jars for 26.1.2, 26.2 and 26.3: `LivingEntity#actuallyHurt` and
  `Player#actuallyHurt` call `getDamageAfterMagicAbsorb` (common's seam) and `pop` the result; the damage applied is the
  `DamageContainer`'s, through `CommonHooks.onLivingDamagePre`. So since 85.G, on NeoForge, no mcMMO bonus or reduction
  made at the seam ever landed (weapon bonuses, Dodge, Roll, Taming's), while its XP was paid on the changed figure.
  Forge 66 keeps vanilla's shape (stores the return). Gate 3's forward probe proves the hook fires, never its effect.
  **Fix (my call, decision 8, its own commit):** the common mixin records mcMMO's change (result − input, after the
  whole call, keyed to the entity, `EntityDamageListener#recordAppliedDamageChange`); a NeoForge `LivingDamageEvent.Pre`
  listener at HIGHEST adds it to the container (`NeoForgeAppliedDamage`). No mixin dropped (85.G's 5th-drop stop is
  not reached), other mods' container reductions kept, Fabric and Forge unchanged. `AppliedDamageChangeTest` (4) holds
  the hand-off (red with the clear removed: 2 of 4). The in-game proof is the NeoForge cells' `combat.xp.weapons` and
  `.own_pet`, red before the fix.
- **Owner, session 71:** *"while we build new ingame tests for the remaining skills, we can skip previous skills full
  test runs to save time."* → `client-world-check.sh --scenarios --only <id prefixes>` (`-Dmcmmo.scenarios.only`): the
  header names the filter and what it selected, the script requires ran == selected ≥ 1 with every line inside the
  filter, and calls the run **PARTIAL, never a release proof** (85.J and any release push need the whole registry).
  Self-test 100 / 0 (10 new cases; its exit code was 1 until the declared count moved to 100, see the RESULT);
  the outside-the-filter guard seen red. 87.C3's grid, control and mutations run
  `--only combat.,hunter.,unarmored.` (9 scenarios).
- **Mutation added, predicted before it ran:** (g) the change record removed from the common mixin, on neo-26.3 →
  red `combat.xp.weapons` (the weapons whose bonus is > 0 at the level set) and `combat.xp.own_pet` (the wild wolf),
  the other 7 green; on Fabric nothing reads the record, so (g) is not run there.
- 🔴 **A harness race, found by the filtered grid (fabricfloor-26.3):** a wild wolf took a 64 % swing. The server
  resets the attack charge on the player's tick after the held item changes, and a poll right after a scenario put the
  sword in hand still read the old full charge. `Actions.attack` now needs a full charge on 3 server polls running.
  Release jars unchanged by it (SHA-256 compared).

- **RESULT (87.C3, session 71, 2026-11-05). STOP for review. NOT PUSHED.** Three local commits: the own-pet ruling
  (8225b3180), the NeoForge damage fix (1a497d606), and the scenarios + `--only` + timeout.
  - **Scenarios (29 = 20 + 9):** `combat.xp.every_entity`, `.weapons`, `.creative`, `.origin`, `.own_pet`,
    `hunter.xp.every_entity`, `.gates`, `unarmored.xp`, `.attacker_cap`.
  - **Gate 15, `--only combat.,hunter.,unarmored.` (owner's per-stop rule), the three release jars, 21 cells: 21 / 21
    exit 0, 9 / 9 PASS each** (1 h 48 min, ~5 min a cell). Coverage identical within each line: every living type
    this Minecraft registers bar the player, **91 / 92 on 26.2 and 26.3, 90 / 91 on 26.1.x**, one skip everywhere
    (armor_stand: it handles its own hits, no damage forward fires), the same for the Hunter kill sweep; weapons
    **30 / 30** (every sword, axe and spear by vanilla's tags, trident, mace, bare hand, 6 non-weapons); origins 6 / 6;
    refused kills 7 / 7; the per-attacker cap 21 / 21 strikes.
  - **Before the NeoForge fix, unfiltered:** fabric-26.3 29 / 29 (twice), fabricfloor-26.3 and quilt-26.3 29 / 29;
    neo-26.3 27 / 29 (`weapons` bare hand, `own_pet`), the bug above. The 20 earlier scenarios were not re-run on the
    other cells (owner's rule; the full registry is 85.J's release proof).
  - **Control (`--control`, filtered), Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4
    held**, 9 / 9 FAIL each, none INCONCLUSIVE (the damage seam's probe unhook took effect: every melee and Unarmored
    figure 0).
  - **Mutations, filtered, sources restored and `cmp`-checked after each, release jars back to the grid's SHA:**
    (a) no melee XP → exactly its 7 predicted; (b) origin multiplier ignored → `origin` + `hunter.xp.gates` (the
    corrected prediction); (c) own-pet check removed → `own_pet` only ("the pet lost 10.5, the wild wolf 10.5");
    (d) no Hunter kill XP → both `hunter.*` only; (f) spear arm removed → `weapons` on the 7 spears only;
    (g) on neo-26.3, the change record removed → `weapons` (bare hand) and `own_pet` only, the pre-fix symptom
    exactly. **(e) no Unarmored award → `unarmored.xp` and `.attacker_cap` as predicted, PLUS one unpredicted FAIL:
    `hunter.xp.every_entity` on a camel, Swords paid 24 where the formula says 12 (exactly twice).** Unrelated to
    Unarmored; the camel passed in 27 other runs this session, including 3 dedicated re-runs of that scenario on the
    same cell. Cause unknown → Open row; the score line now names how many damage forwards the swing produced, so the
    next occurrence says whether it was two hits.
  - **Gate 1:** after the own-pet fix 12 / 12 (common 2020 / 2016 / 2016); after the NeoForge fix 12 / 12, 0 failures,
    XML fresh (common 2024 / 2020 / 2020, fabric 54, neoforge 16, forge 21). After the last harness edit:
    `ScenarioRegistryTest` per node green, probe jars rebuilt on every node.
  - **Release jars changed (both fixes ship), so on one cell per loader (26.3):** gate 3 `--probe` exit 0 × 4 (PASS 11
    each), gate 14 exit 0 × 4, boot-check self-test exit 0; `dev-server-smoke.sh --loader fabric --node 26.3` PROVEN,
    exit 0. `client-world-check.sh --self-test` exit 0, 100 / 0: 🔴 it had printed 100 / 0 and exited **1** at first,
    because its floor is the exact declared count (90); the count is now 100 (gotchas.md 2026-11-05).
  - **The YAML guard on the new key:** 20 client copies (gate 15 / 14) and 5 server copies (gates 3 and the dev smoke)
    of experience.yml, each differing only by the 2 `Player_Tamed` lines, backed up and removed (session scratchpad
    `yml-backup/`); undo = copy back.
  - **Not proven:** gates 3 / 14 on 26.2 and 26.1.x (gate 15's cells booted and joined each); the earlier 20
    scenarios on the NeoForge fix's jars outside neo-26.3's unfiltered run (owner's rule: 85.J re-runs everything);
    the camel row below.
  - ⬜ **NEXT:** owner review → 87.C4 (Archery, Crossbows, Tridents: projectiles over real ticks), filtered to them.

### 87.C4 — projectiles: measured (session 72, 2026-11-05; `javap -c` on the 26.1.2 / 26.2 / 26.3 merged jars, `legacy/`, the port)

| # | question | answer |
|---|---|---|
| C4-M1 | how a shot reaches the server | bow / trident: `ServerboundUseItemPacket(hand, seq, yRot, xRot)` starts the use (`handleUseItem` snaps the player to the packet's rotation on all three nodes; the record became a class-with-getters below 26.3 but the constructor is the same), the server counts the draw on its own ticks, `ServerboundPlayerActionPacket` `RELEASE_USE_ITEM` → `releaseUsing`. Crossbow: one use + release loads it (25 ticks, `getChargeDuration` 1.25 s), a second use fires. A thrown trident needs 10 ticks held |
| C4-M2 | the flight | `AbstractArrow.tick` (26.3): move by the velocity, then × 0.99 (air drag), then − 0.05 gravity; the projectile is created at the shooter's `(x, eyeY − 0.1, z)` (same bytecode on 26.1.2). Launch speed: bow `power × 3.0`, crossbow arrow 3.15 (firework 1.6), trident 2.5. A player's shot carries a random spread (`triangle(0, 0.0172275)` per axis) the harness cannot pin, so a long shot can miss |
| C4-M3 | the rule, port vs legacy | identical: a thrown trident → Tridents, per-hit XP, flat; an arrow with a crossbow as its weapon → Crossbows, × the range multiplier; any other player arrow → Archery, × range × bow force. Range = `1 + min(d, 50) × Experience_Values.Archery.Distance_Multiplier` (0.025), d from where the arrow was created to the target's feet when struck. Force = `min(BowItem.getPowerForTime(ticks) × Skills.Archery.ForceMultiplier (2.0), 1)`. The multiplier scales the per-hit base before truncation (legacy `processCombatXP`), and the C3 origin / Player_Tamed rules apply unchanged (own pet: an arrow keeps its bonus, pays × Player_Tamed = 0) |
| C4-M4 | 🔴 the legacy quirk (owner ruling, session 72, asked: **keep legacy**) | only a plain / tipped `Arrow` is stamped at launch, so a **spectral arrow** pays no range bonus and full force at any draw, and a **thrown trident** no range bonus |
| C4-M5 | loader difference | bow force is captured at `BowItem.releaseUsing` HEAD by common's `BowShootMixin` on Fabric / Quilt and by `NeoForgeBowShootMixin` / `ForgeBowShootMixin` on the other two (one more RETURN each). So the force scenario is the one a loader can break |
| C4-M6 | Hunter | `qualifyingKiller` takes `source.getEntity()`, the shooter: an arrow kill is the player's |
| C4-M7 | the control | projectile XP is paid at the damage seam (`EntityDamageListener.onModifyAppliedDamage`), which C3's `ControlDamageProbeMixin` already unhooks |

**My calls (decisions.md 2026-11-05 "§87.C4"):**
1. **Aim by simulating vanilla's flight** (C4-M2) to the target's centre, solving the pitch; the yaw is the arena's +x. A
   shot whose projectile lands or vanishes without the target's health moving is a **miss**, re-shot up to 6 times and
   named in the verdict; never scored. Target lanes run +x from the player (later arenas, still empty, lie that way).
2. **The draw is read, not assumed.** A probe-only mixin on `BowItem.releaseUsing` HEAD records the server's own use
   ticks; the scenario scores the force from vanilla's `BowItem.getPowerForTime` on that figure and advanced.yml.
3. **The range is restated** from where vanilla creates the arrow (shooter `eyeY − 0.1`) to the struck target's feet,
   scored over d ± 0.01 (the XP is monotone in d and in the health lost, so both ends bound it).
4. Each shot gets a fresh creature (knockback moves a struck one); a creature with fire resistance and no AI, as in C3.

### 87.C4 — plan, file by file

| file | change |
|---|---|
| `common/src/clientSmoke/.../scenario/mixin/BowDrawProbeMixin.java` + `mcmmo_scenario.mixins.json` | record `getUseDuration − remaining` for a player's bow release (decision 2) |
| `common/src/clientSmoke/.../scenario/Ranged.java` (new) | the aim solver; steps `drawBow(ticks)`, `loadCrossbow`, `fireCrossbow`, `throwTrident`, each a use packet carrying the aim + the release, then wait for the hit or the miss and re-shoot; remembers the shot's origin, the creature's position and its health before / after |
| `common/src/clientSmoke/.../scenario/Mobs.java` | `spawn` at a given range; `clearLane` (creatures, items and the player's projectiles along the lane); `legacyHitXp` takes the ranged multiplier |
| `common/src/clientSmoke/.../scenario/RangedScenarios.java` (new) | 9 scenarios, below |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 29 → 38 |

**Scenarios (rolls OFF, the skill at a level the gain cannot complete, survival asserted, nothing else may move):**
- `archery.xp.distance`: a full draw (force 1) at a zombie 3, 20, 40 and 60 blocks off: Archery = legacy per hit × the
  range multiplier; 60 shows the clamp at 50.
- `archery.xp.force`: draws of ~4, 7, 10 and 20 ticks at 3 blocks: × the force from the recorded draw.
- `archery.xp.spectral`: a spectral arrow, short draw, at 40 blocks: × 1 (the ruling); then a plain arrow the same way
  pays its range and force (keeps it red under the control).
- `crossbows.xp.distance`: a loaded crossbow at 3, 20, 40, 60 blocks: Crossbows × range, Archery unmoved; a spectral
  bolt at 40: × 1.
- `tridents.xp.thrown`: a thrown trident at 3 and 20 blocks: Tridents = per hit, × 1 at both.
- `ranged.xp.creative`: a creative bow shot pays nothing; the same in survival pays.
- `ranged.xp.not_a_skill`: a firework fired from a crossbow and an arrow from a dispenser hurt a zombie and pay
  nothing; then a plain bow shot pays.
- `ranged.xp.own_pet`: an arrow into the player's own wolf pays nothing (× Player_Tamed); into a wild wolf, paid.
- `hunter.xp.ranged_kill`: an arrow kills a zombie set to 1 health: Hunter = its tier's price, kill count + 1; Archery
  by the formula.

**Proof for 87.C4:** gate 1 (12 builds, fresh XML); gate 15 `--only archery.,crossbows.,tridents.,ranged.,hunter.xp.ranged`
on all 21 cells exit 0; `--control` on one cell per loader (26.3), every scenario FAIL; mutations on fabric-26.3,
predicted before each run and written here first: (a) range multiplier forced to 1; (b) bow force ignored; (c)
`isCrossbowShot` always false; (d) the thrown-trident arm pays nothing; (e) Player_Tamed not applied; (f) spectral
arrows stamped like plain ones;
plus (g) on neo-26.3, the force capture removed from `NeoForgeBowShootMixin` (C4-M5). **Predicted red, written before
any mutation ran (session 72):** (a) every scenario but `tridents.xp.thrown` (each has a plain-arrow shot past 3 blocks,
or its paying half does); (b) `archery.xp.force` only (its short draws); (c) `crossbows.xp.distance` only (Archery
paid, Crossbows not); (d) `tridents.xp.thrown` only; (e) `ranged.xp.own_pet` only; (f) `archery.xp.spectral` and
`crossbows.xp.distance` (its spectral bolt) only; (g) `archery.xp.force` only. No release-jar change is planned
(harness only); the release jars' SHA-256 is compared before and after, and gates 3 / 14 re-run only if it moves.

**NOT doing in 87.C4:** Explosive Shot / Super Shotgun / Tridents' ability (87.D); Skill Shot, Arrow Retrieval, Daze,
Powered Shot, Impale, Multishot / Piercing counts (87.E); riptide; PvP; tipped-arrow effects.

**87.C4 progress (session 72), found by the runs, each fixed in the harness (none in mcMMO):**
- 🔴 **A raw use packet cannot draw a bow** (read before the first run): the server syncs "using an item" to the
  player's own client, which then sends its own release on its next tick unless the use key is held. Every shot is
  therefore the client's real input: the client player turned to the aim, the use key held for the draw.
- **A 0-tick key hold is never seen** (first shakeout, fabric-26.3, 7 / 9): the client reads keys at the start of a tick
  and the steps run at its end, so the crossbow's one-tick "fire" press never happened. `holdUse` holds at least 1 read.
- `hunter.xp.ranged_kill` read the entity registry while the list was built: `ScenarioRegistryTest` (no bootstrap) went
  red 3 / 3; the lookup moved into a step.
- 🔴 **Two Forge cells "missed" whole ranges** (first grid: forge-26.3, forge-26.1.1). My first guess, the client's
  aim drifting, was **wrong**: the miss diagnostics added for it showed the server aimed exactly as planned every time.
  The cause was the miss detector: one poll per CLIENT tick, so on a lagging server two polls fell in one server tick
  and a shot read twice in mid-air looked "stopped". It now compares positions only when the game time moved. (The
  per-tick aim re-assert added on the wrong guess stays, labelled defensive.)
- **A 3-tick bow hold is an edge** (second grid, neo-26.1.2): the server counted 2, below vanilla's 0.1 power, and the
  bow never fired. Measured: the server counts a hold up to 2 ticks either way. Short draws are 5 / 7 / 9.
- ⚠️ **Evidence lost and recovered:** the copied mutation runner opens with `rm -rf` of gate 15's output folder and
  deleted the second grid's collected results; recovered from the append-only progress log and each cell's own
  `mcmmo-scenarios.txt`. The runner now archives instead. The final grid below was re-run whole.

- **RESULT (87.C4, session 72, 2026-11-06). STOP for review. NOT PUSHED.** One local commit, harness only.
  - **Scenarios (38 = 29 + 9):** `archery.xp.distance`, `.force`, `.spectral`, `crossbows.xp.distance`,
    `tridents.xp.thrown`, `ranged.xp.creative`, `.not_a_skill`, `.own_pet`, `hunter.xp.ranged_kill`.
  - **Gate 15, `--only archery.,crossbows.,tridents.,ranged.,hunter.xp.ranged` (PARTIAL by the owner's per-stop rule),
    the three release jars, final harness, 21 cells: 21 / 21 exit 0, 9 / 9 PASS each** (~2 min a cell). Coverage on
    every cell: bow and crossbow at 3.36 / 20.06 / 40.03 / 60.02 blocks from the shot's origin (x1.084 / x1.501 /
    x2.001 / x2.25, the 50-block cap); bow draws counted 5 / 7 / 9 ticks (force 0.375 / 0.548 / 0.735; fabric-26.3 drew
    4 once, fabric-26.1.2 6 once) and full draws 21 to 26 ticks (force 1); spectral arrow and spectral bolt flat; thrown trident flat at 3 and
    20 blocks; a creative shot, a crossbow firework and a dispenser arrow pay nothing; own wolf paid 0, wild wolf paid;
    an arrow kill paid Hunter its tier and the kill count. Misses: a handful across the grid, each re-shot, every
    target struck by shot 3, every miss named in its PASS line.
  - **Control (`--control`, filtered), Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4
    held**, 9 / 9 FAIL each, none INCONCLUSIVE (twice: on the harness before the last two fixes, and on the final one).
  - **Mutations, every one red on exactly its predicted scenarios (predictions above, written first), sources restored
    and `cmp`-checked after each, release jars back to the same SHA-256:** (a) range multiplier 1 → 8 red, only
    `tridents.xp.thrown` green; (b) bow force ignored → `archery.xp.force` only; (c) `isCrossbowShot` false →
    `crossbows.xp.distance` only; (d) no thrown-trident XP → `tridents.xp.thrown` only; (e) Player_Tamed not applied →
    `ranged.xp.own_pet` only; (f) spectral arrows stamped → `archery.xp.spectral` and the spectral bolt of
    `crossbows.xp.distance` only (paid x2.0 for "flat"); (g) on neo-26.3, `NeoForgeBowShootMixin`'s force capture
    removed → `archery.xp.force` only (its 3 short draws: C4-M5's loader difference is caught). (a) – (g) ran on the
    harness before the last two fixes; (b) and (g), the two that touch the changed scenario, re-ran on the final one.
  - **Gate 1:** 12 builds exit 0, 0 failures, fresh XML (common 2024 / 2020 / 2020, fabric 54, forge 21; NeoForge's
    suite was up to date, nothing it reads changed, so no fresh XML there). After the later harness-only edits:
    `compileClientSmokeJava` x 3 nodes and `ScenarioRegistryTest` per node green (3 / 3 each). Gate 2 (`mixin-allow-
    audit.py --check`, 26.3) exit 0, 61 injectors (it scans the shipped tree; the new probe mixin is not in it).
  - **Release jars:** SHA-256 identical to session 71's grid before, during and after (harness-only stop), so gates 3 /
    14 were not re-run.
  - **No mcMMO defect found:** legacy and the port agree on every projectile rule measured (C4-M3).
  - ⬜ **NEXT:** owner review → 87.C5 (Taming, Husbandry, Fishing), filtered to them.

### 87.C5a — Taming + Fishing: measured (session 73, 2026-11-06; `javap -c` on all five 26.x merged jars, `legacy/`, the port)

**Split (my call, session 73):** Husbandry has seven XP verbs over 28 species plus the breeding award cap, so 87.C5 is
two stops: **87.C5a** Taming + Fishing (this one), **87.C5b** Husbandry.

| # | question | answer |
|---|---|---|
| C5-M1 | where vanilla tames a creature to a player | two methods only, on 26.1, 26.1.1, 26.1.2, 26.2 and 26.3 alike (a call-site scan of every class under `net/minecraft/world/entity/`, scratchpad `c5/callers.py`): `TamableAnimal.tame(Player)` from `Wolf.tryToTame` (a bone, 1 in 3), `Cat.tryToTame` (`#cat_food`, 1 in 3), `Parrot.mobInteract` (`#parrot_food`, 1 in 10) and `AbstractNautilus.tryToTame` (`#nautilus_taming_items`, 1 in 3; Nautilus and Zombie Nautilus); and `AbstractHorse.tameWithName(Player)` from `RunAroundLikeCrazyGoal.tick` alone, which `AbstractHorse.registerGoals` and `Llama.registerGoals` add (Horse, Donkey, Mule, Zombie Horse, Llama, Trader Llama). Each is hooked by a COMMON mixin (`TameableEntityTameMixin` at `tame` TAIL, `AbstractHorseBondMixin` at `tameWithName` RETURN true), no loader forward |
| C5-M2 | the rows vanilla can never pay | 11 of `Animal_Taming`'s 21: **Camel, Camel_Husk** (`Camel.registerGoals` overrides the horse goals: ridden untamed, never tamed), **Skeleton_Horse** (`SkeletonHorse.mobInteract` returns PASS while untamed; the trap's horses are created tamed), **Sniffer, Ocelot, Fox, Panda, Bee, Goat, Axolotl, Frog** (no call to either method: ocelot and fox *trust* is not taming). The same in legacy (Bukkit's `EntityTameEvent` fires from the same two paths), and experience.yml's own comment says so. Trader Llama is tameable and has **no** row: it must pay 0 |
| C5-M3 | the horse family's roll | `RunAroundLikeCrazyGoal.tick`: once the 1-in-~50 check fires with a player aboard, `random.nextInt(getMaxTemper()) < getTemper()` tames, else temper + 5 and the rider is thrown. `AbstractHorse.setTemper(int)` / `getMaxTemper()` are public on every node, so a temper at the maximum makes the first check tame (the roll pinned, as `Rolls` pins mcMMO's) |
| C5-M4 | 🔴 **spawn origin, port vs legacy** | legacy `EntityListener#onEntityTame` pays nothing for a creature flagged `EGG_MOB` or `MOB_SPAWNER_MOB`. The port's `TamingListener` pays the row whatever the origin, and its javadoc says those flags have "no singleplayer analogue", false since Hunter's stage 1: `MobOrigins` stamps `PLAYER_PLACED` (egg, `/summon`, dispenser) and `SPAWNER`. **Ruling (owner, session 73, asked with this as the recommendation): legacy, on the port's origin set: a creature marked `PLAYER_PLACED` or `SPAWNER` pays no Taming XP.** (My question said "the same set Hunter uses"; Hunter refuses BRED and STRUCTURE too. The ruling's text names PLAYER_PLACED and SPAWNER only, so a bred foal and a witch-hut cat keep paying, as in legacy.) |
| C5-M5 | Fishing's XP, port vs legacy | identical on the catch path: `Override_Vanilla_Treasures` (shipped on) turns every non-fish catch into one salmon first, then each caught stack pays its `Experience_Values.Fishing` row, then the Treasure Hunter roll (`FishingListener.maybeCatchTreasure`) may add the treasure's XP. ⚠️ One difference, NOT on this stop's path: a catch inside 1 s of the last (`isFishingTooOften`) loses its XP in both, but legacy also deleted the item and the orb, and the port keeps them. Carried to 87.E (exploit fixes) as an Open row, asked there |
| C5-M6 | what can move Fishing XP besides the row | the treasure roll: Treasure Hunter is rank 1 from level 1, so any level a gain cannot complete has a tier ≥ 1 and a ~9 % chance to add treasure XP and replace the fish. That draw is `ThreadLocalRandom`, not `RollDraw` (§87.A M1's 21 other draws). Shake needs a hooked mob; Magic Hunter needs a treasure |
| C5-M7 | the wait | `FishingHook.catchingFish`: `timeUntilLured` = `Mth.nextInt(100, 600)` (through `FishingWaitTimeMixin`'s redirect, Master Angler) − the rod's Lure (100 ticks a level), then `timeUntilHooked` 20 – 80, then a bite (`nibble`) of 20 – 40 ticks to reel in. Lure III ≈ 7 s a catch. Rain, and sky cover, change the rate; gate 15's world has no weather and an open sky. `nibble` / `timeUntilLured` are private fields (an accessor reads them) |
| C5-M8 | the packets | entity use = `ServerboundInteractPacket(entityId, hand, hit location − entity position, secondary)` on every node (one constructor), handled by `ServerPlayer.interactOn` within 3 blocks of interaction range; Fabric's `UseEntityCallback` fires in that handler (§87.A M2), so the `useEntity` forward moves. Cast and reel = the use key on the client with a rod in hand (`useItem` forward) |
| C5-M9 | the control | both XP paths are common mixins into `TamingListener.onEntityTamed` and `FishingListener.onFishCaught`, not LoaderEvents forwards, so the unhooked control needs a probe mixin on each (as C3-M9) |

**My calls (decisions.md 2026-11-06 "§87.C5a"):**
1. **Every row, from the config:** the taming sweep is every entity type whose `Animal_Taming` row is > 0, plus every
   tameable type with no row (pays 0). A type with a row and no taming route is skipped by name only when C5-M2
   measured it unreachable; any other is a FAIL, so a row added later cannot be skipped silently.
2. **Vanilla's taming roll is retried, not pinned** (food routes: a fixed number of feeds, ≥ 1 − 10⁻⁵ to tame), and
   the horse family's is pinned by temper (C5-M3). Every failed feed is checked to pay nothing.
3. **The catch is pinned, the wait is not.** A probe mixin on `FishingListener.onFishCaught` HEAD replaces vanilla's
   loot with the item the scenario names (the same list vanilla then spawns, so the player receives it), so all four
   fish rows and the override are covered in six casts instead of hoping for a 2 % tropical fish. The real wait runs
   (it exercises `FishingWaitTimeMixin` on every loader, the redirect with a crash history) and is noted per catch.
4. **The treasure roll is pinned off with the other rolls:** under `Rolls.OFF` a probe mixin makes
   `FishingManager.rollFishingTreasure` return empty, so a catch's XP is its row alone (C5-M6). Treasure is 87.E.
5. **The ruling is a pure function:** `TamingManager.paysForOrigin(MobOrigin)`, an exhaustive switch (a new origin is a
   compile error); `UNKNOWN` refuses, as `MobOrigin`'s fail-closed contract says.

### 87.C5a — plan, file by file

| file | change |
|---|---|
| `common/.../skills/taming/TamingManager.java` | `static boolean paysForOrigin(MobOrigin)`: NATURAL, BRED, STRUCTURE pay; PLAYER_PLACED, SPAWNER, UNKNOWN do not |
| `common/.../mc/listeners/TamingListener.java` | refuse the award when `!paysForOrigin(MobOrigins.of(tamed))`, debug-logged; javadoc's "no singleplayer analogue" corrected |
| `common/src/test/.../skills/taming/TamingOriginTest.java` (new) | every `MobOrigin` constant's answer |
| `common/src/main/resources/experience.yml` | one comment line on `Animal_Taming`: a placed or spawner creature pays nothing |
| `common/src/clientSmoke/.../scenario/Actions.java` | `interact(what, target)`: a `ServerboundInteractPacket` with the main hand, waits for the `useEntity` forward |
| `common/src/clientSmoke/.../scenario/Taming.java` (new) | the taming routes (C5-M1, items resolved from the item tags at run time), the measured-unreachable list (C5-M2), and the steps: feed until tamed / ride with temper at the maximum until tamed |
| `common/src/clientSmoke/.../scenario/TamingScenarios.java` (new) | 3 scenarios, below |
| `common/src/clientSmoke/.../scenario/Fishing.java` (new) | the pool (dug into the arena floor, restored after), cast / wait for the bite / reel, the forced catch |
| `common/src/clientSmoke/.../scenario/FishingScenarios.java` (new) | 2 scenarios, below |
| `common/src/clientSmoke/.../scenario/mixin/` `ControlTamingProbeMixin`, `FishingCatchProbeMixin`, `FishingTreasureProbeMixin`, `FishingHookProbeAccessor` + `mcmmo_scenario.mixins.json` | the control's reach (C5-M9), the forced catch (call 3), the treasure pin (call 4), the bite read |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 38 → 43 |

**Scenarios (rolls OFF, the skill at a level the gain cannot complete, survival asserted, nothing else may move):**
- `taming.xp.every_animal`: every row (call 1): XP 0 through every failed feed, the row × modifiers once when tamed,
  the creature tamed and owned by the player; Trader Llama tamed for 0; the 11 C5-M2 rows skipped by name.
- `taming.xp.origin`: wolves created by a spawn egg (`SPAWN_ITEM_USE`), `COMMAND`, `DISPENSER` and `SPAWNER` tame for
  0 (the ruling); `BREEDING` and `STRUCTURE` wolves pay; then a `NATURAL` wolf pays.
- `taming.xp.creative`: a wolf tamed in creative pays nothing; the same in survival pays.
- `fishing.xp.every_catch`: one cast per item: every item with a `Fishing` row > 0 (cod, salmon, tropical fish,
  pufferfish), then a junk item and a vanilla treasure: with the override on, each arrives as one salmon paying
  Salmon's row (off: as itself, paying 0). The player receives the expected item every time.
- `fishing.xp.creative`: a creative catch pays nothing; the same in survival pays.

**Proof for 87.C5a:** gate 1 (12 builds, fresh XML); gate 15 `--only taming.,fishing.` on all 21 cells exit 0;
`--control` on one cell per loader (26.3), every scenario FAIL; the fix changes the release jars, so gates 3 + 14 on
one cell per loader and the Fabric dev smoke; mutations on fabric-26.3, predicted here before any runs: (a)
`awardTamingXP` pays nothing → all three `taming.` scenarios, no `fishing.` one; (b) `paysForOrigin` always true (the
ruling reverted) → `taming.xp.origin` only; (c) `AbstractHorseBondMixin`'s award removed → `taming.xp.every_animal`
only (its horse rows); (d) the catch XP keyed on the item before the override → `fishing.xp.every_catch` only (junk and
treasure pay 0); (e) creative's XP refusal in `McMMOPlayer.beginUnsharedXpGain` removed → `taming.xp.creative` and
`fishing.xp.creative` only.

**NOT doing in 87.C5a:** Husbandry (87.C5b); Call of the Wild, Beast Lore, pet combat, Shake, Treasure Hunter, Magic
Hunter, Master Angler's numbers, ice fishing, the overfishing and too-often gates (87.E); taming in water; a LAN
player's pet.

**87.C5a progress (session 73), found by the runs, fixed in the harness (none in mcMMO):**
- First grid: 20 / 21; forge-26.2's **first cast of the fishing sweep sent no hook out**. The cast is the client's own
  key press, and the client casts only a rod it knows it holds: the step had just put the rod in the server's hand.
  Now the scenario waits for the client to hold the rod, and a press that sends no hook is pressed again and named
  (0 recasts in the final grid). The grid and the control were re-run whole on the fixed harness.

- **RESULT (87.C5a, session 73, 2026-11-06). STOP for review. NOT PUSHED.** Two local commits: `88bc191c4` (the
  ruling's fix) and the harness.
  - **Scenarios (43 = 38 + 5):** `taming.xp.every_animal`, `.origin`, `.creative`, `fishing.xp.every_catch`,
    `.creative`.
  - **Gate 15, `--only taming.,fishing.` (PARTIAL by the owner's per-stop rule), the three release jars, final
    harness, 21 cells: 21 / 21 exit 0, 5 / 5 PASS each.** Coverage identical on every cell: Taming **11 of 22**
    sweep rows tamed and paid exactly their row (cat, donkey, horse, llama, mule, nautilus, parrot, wolf, zombie horse,
    zombie nautilus; Trader Llama tamed for 0), the 11 C5-M2 rows skipped by name; every failed feed paid nothing
    (at most 28 feeds, a parrot; every horse-family tame on its first ride, 126 of 126); origins: spawn egg, `/summon`,
    dispenser, spawner tamed for 0, bred, structure and natural paid 250. Fishing: cod 100, pufferfish 2400, salmon
    600, tropical fish 10000, a bowl and a name tag each arrived as one salmon and paid 600; a creative tame and a
    creative catch paid nothing, the same in survival paid. 168 real catches, bites after 107 – 346 ticks in the water
    (mean 231; the real wait, through `FishingWaitTimeMixin`, on every loader), 0 recasts, 0 resent interacts.
  - **Control (`--control`, filtered), Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4
    held**, 5 / 5 FAIL each, none INCONCLUSIVE (twice: on the first harness and on the final one).
  - **Mutations (fabric-26.3, final harness), every one red on exactly its predicted scenarios, sources restored and
    `cmp`-checked, release jars back to the post-fix SHA-256:** (a) `awardTamingXP` pays nothing → the three `taming.`
    scenarios, both `fishing.` green; (b) the ruling reverted → `taming.xp.origin` only (the four placed / spawner
    wolves paid 250); (c) `AbstractHorseBondMixin`'s award removed → `taming.xp.every_animal` only (its five
    horse-family rows); (d) the catch XP keyed before the override → `fishing.xp.every_catch` only (bowl and name tag
    paid 0); (e) creative's XP refusal removed → `taming.xp.creative` and `fishing.xp.creative` only.
  - **Gate 1:** 12 builds exit 0, 0 failures, fresh XML: common 2025 / 2021 / 2021 (+1, `TamingOriginTest`), fabric 54,
    neoforge 16, forge 21. After the final harness edit: `compileClientSmokeJava` + `ScenarioRegistryTest` per node,
    green.
  - **The fix ships, so:** gate 3 (`boot-check.sh --probe`, persistence PASS 11) and gate 14 exit 0 on fabric-26.3,
    quilt-26.3, neo-26.3, forge-26.3, both self-tests exit 0; `dev-server-smoke.sh --loader fabric --node 26.3`
    PROVEN, its self-test 88 / 0. Release jars rebuilt after the harness changes: SHA-256 unchanged from the fix's.
  - **Defect fixed:** placed and spawner creatures paid Taming XP (C5-M4, owner ruling, `88bc191c4`). No other
    difference from legacy on these paths; the too-often catch difference (C5-M5) is an Open row for 87.E.
  - ⬜ **NEXT:** owner review → 87.C5b (Husbandry), `--only husbandry.`.

### 87.C5b — Husbandry: measured (session 74, 2026-11-06; `javap -c` on all five 26.x merged jars, NeoForge 26.2 sources)

Husbandry is a port-only skill (no `legacy/` counterpart): the spec is `experience.yml`'s comments,
`plans/completed/husbandry.md` and `HusbandryListener`'s javadoc. Seven XP verbs: breed (per species, 28 rows),
raise (breed row × `Raise_Multiplier`), feed a baby (flat, gated on the species having a breed row), shear, hive,
milk, brush (flat), plus the breed award cap (8 per 30 s) and the per-animal harvest cooldown (milk and brush, 300 s).
Every fact below is **identical on 26.1, 26.1.1, 26.1.2, 26.2 and 26.3** (scratchpad `c5b/species.py`, `callers.py`).

| # | question | answer |
|---|---|---|
| C5b-M1 | where a breeding reaches mcMMO | `BredAnimalsTrigger.trigger` (`BredAnimalsCriterionMixin`; the class moved package at 26.2, the mixin already gates it) has three callers: `Animal.finalizeSpawnChildFromBreeding`, `Fox$FoxBreedGoal.breed`, `Turtle$TurtleBreedGoal.breed`. Frog and Sniffer reach the first through their own `spawnChildFromBreeding`, with a null child (eggs / spawn) |
| C5b-M2 | each species' breeding | love comes from `isFood` (an item tag per species) through `Animal.mobInteract`, or from `handleEating` for the horse family (golden carrot / apple), llama and trader llama (hay bale) and camel (cactus). Extra conditions read from bytecode: wolf and cat must be tamed (`canMate`), a tamed wolf at full health or the food heals instead; horse, donkey, llama, trader llama need `isTamed` and full health (`canParent`), camel's `isTamed` is a constant true; nautilus breeds only tamed (`AbstractNautilus.isFood`); turtle not carrying an egg; armadillo not scared; hoglin not pacified (and it zombifies in the overworld unless immune); panda needs one bamboo block within 8 horizontal / 3 up (`PandaBreedGoal.canFindBamboo`); sniffer idling / scenting / happy |
| C5b-M3 | 🔴 **the rows vanilla can never breed** | **Happy_Ghast** (`HappyGhast.canFallInLove` = constant false) and **Mule** (`AbstractHorse.canMate` = constant false; Mule does not override). A mule foal comes from horse × donkey: that breeding pays the parent's row, the foal's raise pays Mule's. Unpriced and also never bred: Camel_Husk, Zombie_Horse (`canFallInLove` false), Skeleton_Horse (`canMate` false), Zombie_Nautilus (no offspring) |
| C5b-M4 | 🔴 **Happy_Ghast's raise half** | a ghastling hatches from a waterlogged **dried ghast block** (`DriedGhastBlock.spawnGhastling`, `EntitySpawnReason.BREEDING`, hydration 3 levels × 5000 ticks = 12.5 min), never from a breeding, so it carries no bred-by marker and its growing up pays nothing; the row's comment says it is "raised". The row still gates the feed verb (`HappyGhast.mobInteract` hands a baby to `Animal.mobInteract` → `ageUp`) |
| C5b-M5 | the feed verb's callers | `ageUp(IZ)` from `Animal.mobInteract`, `Panda.mobInteract`, `Dolphin.mobInteract` (no row: pays 0), and on 26.3 `SulfurCube.mobInteract` (no row); `ageUp(I)` from horse / llama / camel `handleEating`, `Tadpole.feed` (no row) and `Sheep.ate` (grass, no player: refused by the interaction stash) |
| C5b-M6 | the harvest funnels | shear: `dropFromShearingLootTable` from `Sheep.shear`, `MushroomCow.shear`, `SnowGolem.shear`, `Bogged.spawnShearedMushrooms` (a copper golem never reaches it: pays 0). **NeoForge** shears through `ShearsItem.interactLivingEntity` → `IShearable.onSheared` → vanilla `shear` → the same funnel (sources). Milk: `ItemUtils.createFilledResult` in `AbstractCow` / `Goat` / `MushroomCow.mobInteract`. Brush: `Armadillo.brushOffScute` from `mobInteract` and a dispenser (brusher null: pays 0). Hive: `BeehiveBlock.useItemOn`; the shears dispenser calls `dropHoneycomb` directly (pays 0) |
| C5b-M7 | rolls | every Husbandry roll (Twins, Accelerated Growth's feed bonus, Bountiful Harvest, the durability save, Beekeeper, Brood, Hidden Bounty) goes through `ProbabilityUtil` → `RollDraw`, so `Rolls.OFF` pins them all, Hidden Bounty's extra XP included. Multi-Breed has no roll and unlocks at level 1 (`skillranks.yml`): feeding one parent sets its mate in love too, which changes no XP |
| C5b-M8 | state that outlives a scenario | the breed award window lives on the player's `HusbandryManager` (private fields), and the scenario reset does not clear it, so a sweep of 26 breedings would hit the cap after 8 |
| C5b-M9 | the control | every Husbandry award runs from a COMMON mixin into a static `HusbandryListener` method, never a LoaderEvents forward: the unhooked control needs a probe mixin there (as C5-M9) |
| C5b-M10 | persisting a placer | `SavedDataType` / `SavedDataStorage.computeIfAbsent` / `ServerLevel.getDataStorage()` have identical signatures on all five versions, so vanilla's per-level saved data can carry mcMMO state with the world save |

**Rulings (owner, session 74, asked with a recommendation each):**
1. **Happy Ghast: make raising a ghastling pay** (not my recommendation, which was "keep, fix the comment"). The
   player who placed the dried ghast block is credited when the ghastling grows up, at Happy_Ghast's row × the raise
   multiplier, as if they had bred it.
2. **Spawn origin: Husbandry pays any origin** (recommended). A spawn-egg pair breeds and raises for the full row.
3. **Mule: keep** (recommended). The row prices the foal; one comment line says so.

**My calls (decisions.md 2026-11-06 "§87.C5b"):**
1. **The placer persists with the world** (C5b-M4: 12.5 min of hydration is long enough to quit, the lesson that made
   the bred-by marker persistent). One `SavedData` per level, `mcmmo:ghastling_placers`: block position → placer
   UUID, written at `DriedGhastBlock.setPlacedBy` by a server player, consumed at `spawnGhastling`, which marks the
   ghastling bred-by the placer exactly as `claimOffspring` marks a calf (Accelerated Growth applied too when the placer
   is online). No breed XP and no award-cap slot at the hatch: the ruling pays the raise. **Bounded**: a placement
   prunes entries whose block is loaded and no longer a dried ghast, and the map keeps the newest 1,024. A dried ghast
   moved by a piston or placed by a dispenser hatches unmarked and pays nothing.
2. **The sweep is generic over vanilla, the routes are measured:** every `EntityType` whose fresh instance is an
   `Animal` joins; a priced row breeds by its measured route (C5b-M2) and pays its row once; a priced row with no route
   must be in the measured never-bred list (C5b-M3) with its reason, else it FAILS. Food is found at run time through
   the animal's own `isFood`, bar the `handleEating` species.
3. **Breeding needs AI, feeding does not:** both parents are fed through interact packets with AI off (they cannot
   wander out of reach or be tempted), then AI on and the scenario waits for the breeding. The award window is reset
   before each breeding by a probe accessor (C5b-M8); the cap has its own scenario from a fresh window.
4. **Raise is scored on the child the breeding made:** its age is set to −2 and vanilla's own ageing crosses it to
   adult through `setAge`, the path `PassiveEntityGrowthMixin` hooks. A second crossing of the same animal pays nothing.
5. **Each harvest verb's converse is vanilla's own automation:** a dispenser shearing a sheep, brushing an armadillo
   and shearing a full hive each pays 0 while vanilla delivers the drop.

### 87.C5b — plan, file by file

**Commit 1 — the ruling's feature (ships):**

| file | change |
|---|---|
| `common/.../skills/husbandry/GhastlingPlacers.java` (new) | MC-free: insertion-ordered `long` position → `UUID`; `record`, `consume`, `prune(LongPredicate)`, newest-1,024 bound; snapshot / restore for the codec |
| `common/.../mc/listeners/GhastlingPlacerData.java` (new) | the `SavedData` wrapper: `SavedDataType` `mcmmo:ghastling_placers`, its codec, `of(ServerLevel)`, `setDirty` on every change |
| `common/.../mc/mixin/DriedGhastBlockMixin.java` (new) + `mcmmo.mixins.json` and each loader's common mixin config | `setPlacedBy` TAIL → `HusbandryListener.onDriedGhastPlaced`; `spawnGhastling`'s `addFreshEntity` argument → `HusbandryListener.onGhastlingHatched`; `allow = 1` each |
| `common/.../mc/listeners/HusbandryListener.java` | the two handlers; the hatch reuses `claimOffspring`'s marking (refactored to take the placer's UUID and an optional manager) |
| `common/src/test/.../skills/husbandry/GhastlingPlacersTest.java` (new) | consume once, overwrite, prune, the bound, snapshot round trip, a null UUID refused |
| `common/src/main/resources/experience.yml` | Happy_Ghast: never breeds, its raise pays for a ghastling hatched from a dried ghast the player placed; Mule: the row prices a mule foal's raise |
| `wiki/Husbandry.md` | the same two facts (caveat-expiry pass over `wiki/` and `README.md` for happy ghast / mule) |

**Commit 2 — the harness (probe jars only):**

| file | change |
|---|---|
| `common/src/clientSmoke/.../scenario/Husbandry.java` (new) | the routes (C5b-M2), the never-bred reasons (C5b-M3), the pair spawn + setup (tame, bamboo, immunity), feed-then-AI breeding, the child found, the raise, the award window reset |
| `common/src/clientSmoke/.../scenario/HusbandryScenarios.java` (new) | 9 scenarios, below |
| `common/src/clientSmoke/.../scenario/mixin/ControlHusbandryProbeMixin.java`, `HusbandryManagerProbeAccessor.java` + `mcmmo_scenario.mixins.json` | the control's reach (C5b-M9); the window reset (call 3) |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 43 → 52 |

**Scenarios (rolls OFF, Husbandry at a level the gain cannot complete, survival asserted, nothing else may move):**
- `husbandry.xp.breed.every_species`: every priced row by its route, the row once per breeding; then that breeding's
  child grown up pays row × `Raise_Multiplier` once (egg layers: no child, named); the mule foal from horse × donkey;
  Happy_Ghast and Mule's own breeding skipped by name (C5b-M3).
- `husbandry.xp.feed_baby`: every priced species' baby fed once by its food: vanilla grew it and it paid `Feed_Baby`;
  a dolphin calf (no row) grew and paid 0.
- `husbandry.xp.raise.ghastling`: a dried ghast the player placed in water (use-on packet), hydrated to the maximum
  and ticked: the ghastling grows up and pays Happy_Ghast × `Raise_Multiplier`; one placed by the server pays 0.
- `husbandry.xp.shear`: sheep, mooshroom, snow golem, bogged pay `Shear` once with their drop; a bare sheep and a
  copper golem's poppy pay 0; a dispenser shearing a sheep pays 0 and the wool drops.
- `husbandry.xp.milk`: cow and goat (bucket), mooshroom (bowl) pay `Milk`; the same cow again inside the cooldown, and
  the bowled mooshroom with a bucket, give milk and pay 0; the cow's stored cooldown moved past pays again.
- `husbandry.xp.brush`: an armadillo pays `Brush` with its scute; again inside the cooldown: scute, 0; a dispenser's
  brush: scute, 0.
- `husbandry.xp.hive`: a full hive with shears and with a bottle each pays `Hive_Harvest` and its drop; an empty hive
  pays 0; a dispenser's shears on a full hive pays 0.
- `husbandry.xp.breed_cap`: nine cow pairs fed in one window: `Breed_Xp_Awards_Per_Window` of them pay, the rest 0,
  and only the paid breedings' calves pay their raise; after the window a tenth pays.
- `husbandry.xp.creative`: a creative breeding pays nothing; the same in survival pays.

**Proof for 87.C5b:** gate 1 (12 builds, fresh XML); the mixin audit `--check` on all three nodes plus `--jar` for
NeoForge and Forge (a new injector); gate 15 `--only husbandry.` on all 21 cells exit 0; `--control` one cell per
loader (26.3), every scenario FAIL; commit 1 ships, so gates 3 + 14 on one cell per loader and the Fabric dev smoke;
mutations on fabric-26.3, predicted before any run: (a) `onBreed` pays nothing → `breed.every_species`, `breed_cap`,
`creative` only; (b) the award cap off → `breed_cap` only; (c) the harvest cooldown off → `milk`, `brush` only; (d) the
shear funnel's award removed → `shear` only; (e) the ghastling left unmarked → `raise.ghastling` only; (f) the feed
verb's breed-row gate removed → `feed_baby` only (the dolphin pays).

**NOT doing in 87.C5b:** Twins, Multi-Breed's reach, Accelerated Growth's numbers, Bountiful Harvest, Beekeeper,
Brood, Selective Breeding, Hidden Bounty, Herdsman's Call (87.D / 87.E); persistence of the placer across a restart in
game (vanilla's saved data; gate 3's probe could add it at 87.E); a piston-moved or dispenser-placed dried ghast
paying (stated limitation); the grass-eating lamb (an 87.E exploit row).

**87.C5b progress (session 74), found by the runs, each fixed in the harness (none in mcMMO):** a llama created without
`finalizeSpawn` has strength 0 and `Llama.getBreedOffspring`'s `nextInt(0)` CRASHED the server (parents are now
finalized, riders stripped, made adult: `Hoglin.finalizeSpawn` rolls a baby ~1 in 5); tamed pairs followed their owner
20 blocks off until their love ran out (they breed with the player at home; every pair placed side by side); a lazy
panda never reached its mate (NORMAL genes); `EntityType.create` returns null in peaceful for a hoglin, which the first
harness turned into a silent sweep SKIP of a priced row (now easy difficulty, and a creation failure is INCONCLUSIVE);
`Items.WHITE_WOOL` exists on 26.1.x only (the `#wool` tag); a cow herd can strand one cow (the cap counts breedings by
calves, two pairs over the cap). 🔴 **And one Forge bug:** Forge 62.0.9 / 63.0.2 / 64.1.5 turn a mooshroom's five red
mushrooms into five copies of the player's shears (Open row); found because the scenario checks vanilla's delivery.

- **RESULT (87.C5b, session 74, 2026-11-06). STOP for review. NOT PUSHED.** Two local commits: `4840ee14c` (ruling 1's
  feature) and the harness.
  - **Scenarios (52 = 43 + 9):** `husbandry.xp.breed.every_species`, `.feed_baby`, `.raise.ghastling`, `.shear`, `.milk`,
    `.brush`, `.hive`, `.breed_cap`, `.creative`.
  - **Gate 15, `--only husbandry.` (PARTIAL by the owner's per-stop rule), the three release jars, final harness, 21
    cells: 21 / 21 exit 0, 9 / 9 PASS each** (quilt-26.1.2 first exited 2, a maven.fabricmc.net timeout before launch,
    nothing proven; re-run exit 0). Coverage identical on every cell: **27 of 29 breed rows bred** by real interact
    packets and paid exactly their row, and each bearer's child raised for its row × 1.0 once, a second crossing 0
    (turtle, frog, sniffer lay eggs: no child; the mule foal of horse × donkey paid 1200 then raised as Mule for 1200);
    Happy_Ghast and Mule's own breeding skipped by their measured reasons. **28 of 29 babies** fed once paid Feed_Baby
    50 (happy ghast and mule included), the dolphin calf 0; frog skipped (`canBeABaby` false). Ghastling from a placed
    dried ghast raised for 1200, one the server placed 0. Shear: sheep, mooshroom, snow golem, bogged 300 each; bare
    sheep, copper golem's poppy, a dispenser's shears 0. Milk: cow, goat, mooshroom stew 200; inside the cooldown 0;
    after it 200. Brush 300, inside the cooldown 0, a dispenser 0. Hive: shears 500, bottle 500, empty 0, a dispenser 0.
    Cap 8 / 30 s: 10 breedings paid 8, their calves 8; after the window a pair paid 350. Creative paid 0, survival 350.
    The Forge shears note on exactly forge-26.1, forge-26.1.1, forge-26.1.2.
  - **Control (`--control`, filtered), Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4
    held**, 9 / 9 FAIL each, none INCONCLUSIVE (on the first harness and again on the final one).
  - **Mutations (fabric-26.3), each red on exactly its predicted scenarios, sources restored and `cmp`-checked, release
    jars back to commit 1's SHA-256:** (a) `onBreed` pays nothing → `breed.every_species`, `breed_cap`, `creative`; (b) the
    cap off → `breed_cap` only (3500 for 10 breedings); (c) the harvest cooldown off → `milk`, `brush`; (d) the shear
    award removed → `shear`; (e) the ghastling unmarked → `raise.ghastling`; (f) the feed gate removed → `feed_baby`
    (the dolphin paid 50). a + b re-run on the final harness (the cap scenario changed); c – f ran on the first.
  - **Gate 1:** commit 1: 12 builds exit 0, fresh XML, common 2038 / 2034 / 2034 (+13: `GhastlingPlacersTest` 9,
    `GhastlingPlacerDataTest` 4), fabric 54, neoforge 16, forge 21; two unit mutations red. Harness: `compileClientSmokeJava`
    + `ScenarioRegistryTest` per node green. `mixin-allow-audit --check`: Fabric × 3 nodes, NeoForge `--jar` × 3, Forge
    `--jar` × 5 pins, both new injectors allow 1 computed 1.
  - **Commit 1 ships, so:** gate 3 (`boot-check --probe`, PASS 11) and gate 14 exit 0 on fabric-26.3, quilt-26.3,
    neo-26.3, forge-26.3, both self-tests exit 0; `dev-server-smoke.sh --loader fabric --node 26.3` exit 0, self-test 0.
    Release jars rebuilt after every harness change: SHA-256 unchanged from commit 1's.
  - **Defects:** none in mcMMO on these paths. Feature added by ruling 1. Forge 26.1.x shears dupe → Open row (owner).
  - ⬜ **NEXT:** owner review → 87.C6 (Repair, Salvage, Smelting, Cooking, Alchemy), `--only repair.,salvage.,smelting.,cooking.,alchemy.`.

### 87.C6 — Repair, Salvage, Smelting, Cooking, Alchemy: measured (session 75, 2026-11-09, by reading the port and `legacy/`)

C5b was accepted ("continue", session 75). Each stop below re-measures its own seams on the five merged jars before
its code; these rows are what the questions were asked from.

| # | question | answer |
|---|---|---|
| C6-M1 | Repair | `RepairSalvageListener.onUseBlock` (a LoaderEvents forward): the block is `Anvil_Material` (IRON_BLOCK) and the main hand is a repairable (registry path → `RepairableManager`). `Confirm_Required: true` → the first click arms (`lastClick` = now, in s), a click within 3 s performs; `lastClick` is not moved by a perform. New damage = `max(d − base × (1 + Repair Mastery) × (Super Repair ? 2 : 1), 0)`, base = `MaximumDurability / MinimumQuantity`; XP = `(d − new) / MaximumDurability × XpMultiplier × Repair.Base × <category>`. ⚠️ **Corrected at 87.C6a (read while writing the harness): `MaximumDurability` is the item's own max** (`RepairConfig` / `SalvageConfig` read `Materials.maxDamage`; the file's `MaximumDurability` is read only for an item with no vanilla max, so its `crossbow` 326 and `mace` 250 are never used). `MinimumQuantity`, `XpMultiplier` and the XP table do come from the config. Repair Mastery from level 1 (deterministic), Super Repair a roll. **77 repairables, every `MinimumLevel` 0.** Arcane Forging only touches an enchanted item |
| C6-M2 | Salvage | **pays no XP** (legacy neither; it is a child of Repair + Fishing, level = their mean). Gold block. Yield = `min(floor(MaximumQuantity × (max − damage) / max), limit)`, limit = 1 at Scrap Collector rank 1, else 2 × rank. 🔴 **At rank 0 the limit is 0: the port consumes the item and pops an empty stack** (read; a fresh player is Salvage 0). Legacy `PlayerListener` (lines 740 – 745) never claimed the click until `SALVAGE_SCRAP_COLLECTOR` was unlocked. 73 salvageables, 20 with `MinimumLevel` 50 or 100 |
| C6-M3 | Smelting | **Pays no XP anywhere:** GitHub #19 (`childSkillFeedsParents(SMELTING) = false`; experience.yml calls the table inert). The furnace owner map (`onUseBlock` on any `AbstractFurnaceBlockEntity`) still drives Fuel Efficiency and Second Smelt; Understanding the Art rides the extractor through a mixin, not the owner map |
| C6-M4 | Cooking | three seams: furnace / smoker (the food branch of `onFurnaceSmelt`, owner map, keyed on the INPUT, `Cook` table), campfire (`CampfireCookMixin`, owner by `onUseBlock`, `Cook` table, Master Chef on the result), crafting grid (`CraftingResultSlotMixin` at the HEAD of `onCrafted`, keyed on the RESULT × the slot's batch count, `Craft` table: a common mixin, so the control needs a probe mixin there). Cap `Max_Cooks_Per_Hour` 1200 ITEMS per 3600 s of world time |
| C6-M5 | Alchemy | owner by `onUseBlock`; the brew by `BrewingStandBlockEntityMixin` (`canCraft` forced for an mcMMO brew, `craft` replaced). XP per transformed bottle = `Potion_Brewing.Stage_N`, N from `PotionStage` (Stage_5 = 0). potions.yml: 224 potions, **439 transitions**. 🔴 **Concoctions tiers are not applied** (`isValidIngredient` checks tier 8, the class doc says why: `canCraft` has no position). Legacy `AlchemyBrewCheckTask` started an mcMMO brew only for an ingredient in the stand owner's tier; tier 1 = the vanilla ingredients, tiers 2 – 8 = mcMMO's own potions |

**Rulings (owner, session 75, asked before the first edit, each with a recommendation; all three as recommended):**
1. **Forge 26.1.x shears dupe (C5b's open row): document + a drafted upstream report.** A known-issue line on the
   wiki (Troubleshooting); I write the bug report with the bytecode evidence and the owner files it (public). Forge's
   maven, read 2026-11-09: 26.1 and 26.1.1 have no build after 62.0.9 / 63.0.2, so no floor move can fix them.
2. **Salvage before Scrap Collector rank 1: the legacy rule.** The gold block does nothing, the item stays in the
   hand. Its own commit with a test (decision 8).
3. **Concoctions: the legacy tier gate, fixed in C6** in its own commit before Alchemy's sweep, so the sweep proves
   both sides (an in-tier brew pays, an above-tier ingredient does not brew mcMMO's potion).

**My calls (decisions.md 2026-11-09 "§87.C6"):**
1. **C6 is three stops:** **C6a** Repair + Salvage (anvil clicks), **C6b** Smelting + Cooking (furnace, smoker,
   campfire, crafting grid), **C6c** Alchemy (the tier fix, then 439 transitions). One review each.
2. **Smelting's scenario proves the #19 rule, not an XP path:** every priced Smelting input smelted in a furnace the
   player opened moves no skill, and the owner's Fuel Efficiency burn time is the positive half that keeps it red
   under the control (C6b).
3. **The anvil sweeps prove the confirmation per item** (clock reset, click 1 changes nothing, click 2 repairs), and
   hold the shipped config to the game: an item whose config `MaximumDurability` is not its own max damage FAILS,
   because the repair amount and the XP are both computed against the config number. ⚠️ **Premise corrected at
   87.C6a:** the loaded max IS the item's own (C6-M1), so that check cannot fail on the shipped config. The harness
   keeps it (`Anvils.damaged`: the loaded max must equal the stack's) as a guard on the loader seam, and states it
   that way; the config numbers it does hold to the game are the quantities, multipliers and XP.

### 87.C6a — plan, file by file (Repair + Salvage)

**Commit 1 — ruling 2 (ships):**

| file | change |
|---|---|
| `common/.../mc/listeners/RepairSalvageListener.java` | `handleSalvageInteraction`: Scrap Collector not unlocked → `PASS` before the confirmation, nothing touched (legacy `PlayerListener` gate). The client-side fire still claims the click (it cannot read the profile), so the item is not used either; the server's `PASS` lets vanilla have the block click, which on a gold block does nothing |
| `common/src/test/.../mc/listeners/RepairSalvageListenerTest.java` | a Salvage-0 server click passes, never asks the confirmation, keeps the item; a rank-1 click still reaches the confirmation |
| `wiki/Skills.md` / the Salvage text that names Scrap Collector | caveat-expiry pass: grep the wiki for *salvage* and say the anvil needs Scrap Collector rank 1 where Salvage's use is described |

**Commit 2 — the harness (probe jars only), plus ruling 1's docs:**

| file | change |
|---|---|
| `common/src/clientSmoke/.../scenario/Anvils.java` (new) | the sweeps' shared steps: place the anvil, hold the item, reset the anvil clock, the two use-on packets, the expected new damage / XP / yield restated from the config (`Repairable` / `Salvageable` values, experience.yml, advanced.yml's Repair Mastery, skillranks' Scrap Collector), the popped-item count |
| `common/src/clientSmoke/.../scenario/AnvilScenarios.java` (new) | 6 scenarios, below |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 52 → 58 |
| `wiki/Troubleshooting.md` | ruling 1: *"Shearing a mooshroom gave me shears"*, Forge 62.0.9 / 63.0.2 / 64.1.5 (Minecraft 26.1 – 26.1.2), Forge's bug, with or without mcMMO |
| scratchpad `forge-shears-report.md` | ruling 1: the upstream report draft, handed to the owner, not filed |

**Scenarios (rolls OFF, survival asserted, a level that holds the gain, no other non-child skill may move):**
- `repair.xp.every_item`: every item mcMMO calls repairable, damaged to half its max: click 1 arms (damage, material,
  XP unchanged), click 2 repairs to the expected damage, takes one material, pays the expected Repair XP.
- `repair.refusals`: a full-durability item and a damaged one with no material in the inventory: nothing consumed,
  no XP, damage unchanged; then the damaged one with its material repairs (the positive half).
- `repair.xp.creative`: a creative repair pays nothing; the same in survival pays.
- `salvage.every_item`: every salvageable, a quarter damaged, at a Salvage level above every `MinimumLevel` (Repair =
  Fishing = that level): the item is gone, the expected yield pops above the anvil, nothing moved (Salvage pays no XP).
- `salvage.min_level`: an item whose `MinimumLevel` is above the player's Salvage level is refused (item kept, nothing
  pops); at the level it salvages.
- `salvage.scrap_collector`: ruling 2. At Salvage 0 the click salvages nothing and the item stays; at Scrap
  Collector rank 1 it salvages, capped at 1.

**Proof for 87.C6a:** gate 1 on commit 1 (12 builds, fresh XML); gate 15 `--only repair.,salvage.` on all 21 cells
exit 0; `--control` one cell per loader (26.3), every scenario FAIL; commit 1 ships, so gates 3 + 14 on one cell per
loader and the Fabric dev smoke; mutations on fabric-26.3, predicted before any run (corrected while writing the
harness, still before any run: every repair scenario ends in a paid repair at a level with Repair Mastery, and every
pair checks the confirmation): (a) `awardRepairXp` pays nothing → `repair.xp.every_item`, `repair.refusals`,
`repair.xp.creative`; (b) Repair's confirmation off → the same three; (c) the salvage yield + 1 → `salvage.every_item`
only (`salvage.min_level` salvages a netherite sword, yield 4 at Salvage 100, where RetroMode's Scrap Collector rank 2
caps at 4, so + 1 is capped away; `salvage.scrap_collector` is capped at 1); (d) commit 1 reverted →
`salvage.scrap_collector` only; (e) Repair Mastery off → the three repair scenarios.

**NOT doing in 87.C6a:** Super Repair's rate, Arcane Forging, Arcane Salvage, enchanted repair materials (87.E);
legacy's `Abilities_Only_When_Sneaking` gate on the anvil click (not ported; an 87.E row); a disabled Repair or
Salvage still working the anvil (GitHub #10 gates XP only, by design).

**87.C6a RESULT (session 75, 2026-11-09): ✅ DONE.** Commits `3f7b42306` (ruling 2, ships) and the harness commit.
  - **Commit 1, gate 1:** 12 builds exit 0, fresh XML, common 2040 / 2036 / 2036 (+2:
    `RepairSalvageListenerTest`'s Salvage-0 PASS and rank-1 confirmation tests), fabric 54, neoforge 16, forge 21.
    Unit mutation (the gate → `if (false)`) reds exactly the Salvage-0 test.
  - **Gate 15, `--only repair.,salvage.` (PARTIAL by the owner's per-stop rule), the three release jars, 21 cells:
    21 / 21 exit 0, 6 / 6 PASS each, the PASS lines byte-identical on every cell** (md5 over the lines minus timing).
    Repair: **77 of 77 repairables** damaged to half, click 1 armed only, click 2 repaired to the computed damage, took
    one material and paid the computed XP; full durability, no material and creative each refused with nothing
    taken or paid, then the positive half paid. Damageable items mcMMO repairs none of: turtle_helmet, wolf_armor,
    the four chainmail pieces, brush (the shipped `repair.vanilla.yml` lists none of them). Salvage: **73 of 73
    salvageables** at Salvage 400 (Scrap Collector limit 16) gone, the computed yield popped, no skill moved;
    netherite sword refused below `MinimumLevel` 100 and salvaged at it; at Salvage 0 the gold block did nothing and
    the item stayed (ruling 2 in game), at rank 1 it salvaged capped at 1.
  - **Control (`--control`, filtered), Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4
    held**, 6 / 6 FAIL each (click 1 arms nothing unhooked), none INCONCLUSIVE.
  - **Mutations (fabric-26.3), sources restored and `cmp`-checked, release jars back to commit 1's SHA-256:** (a)
    `awardRepairXp` pays nothing → `repair.xp.every_item`, `repair.refusals`, `repair.xp.creative` ✅ as predicted; (b)
    Repair's confirmation off → the same three ✅; (c) salvage yield + 1 → `salvage.every_item` only ✅; (d) commit 1
    reverted → `salvage.scrap_collector` only ✅ ("a Salvage-0 click armed the confirmation"); (e) Repair Mastery off →
    **`repair.xp.every_item` only, on 28 of its 77 items. ❌ Predicted the three repair scenarios: wrong.** Measured
    reason: `repair.refusals` and `repair.xp.creative` stage the first repairable in registry order,
    `carrot_on_a_stick` (max 25, `MinimumQuantity` 1): one material repairs its half damage to 0 with or without
    Mastery, so the clamp hides it; the same clamp hides it on 49 of the sweep's 77. Still red, on 28 items; no
    harness change (those two scenarios test refusals and creative, not Mastery).
  - **Commit 1 ships, so:** gate 3 (`boot-check --probe`, PASS 11) and gate 14 exit 0 on fabric-26.3, quilt-26.3,
    neo-26.3, forge-26.3, both self-tests exit 0; `dev-server-smoke.sh --loader fabric --node 26.3` exit 0, self-test 0.
    Release SHA-256 (26.1 – 26.1.2 `a1929f64…`, 26.2 `6604cfde…`, 26.3 `e8295671…`) unchanged by every harness rebuild.
  - **Commit 2, gate 1:** 12 builds on the commit-2 tree, see the commit message.
  - **Found:** (1) `wiki/XP-and-Levelling.md` said salvaging splits XP between Repair and Fishing; Salvage pays none
    (fixed in commit 1). (2) `wiki/Skills.md` said repair material tiers unlock at rising Repair levels; every shipped
    `MinimumLevel` is 0 (fixed in commit 2). (3) C6-M1 and call 3 overstated the config's role in the max (corrected
    above). (4) Harness trap, caught on the first shakedown: a step built with a value that is only known when an
    earlier step runs captured `null` at construction (`scoredRepair(path[0], …)`); it now takes a `Supplier`.
  - **Ruling 1 delivered:** `wiki/Troubleshooting.md` names the Forge builds; the upstream report is drafted for the
    owner to file (not filed by me). It states what was measured: the bytecode on all five Forge pins, and the dupe
    observed in game with mcMMO installed; a Forge-only run was not done.
  - **Defects in mcMMO:** one, ruling 2's (a Salvage-0 click consumed the item for nothing), fixed by commit 1.
  - ⬜ **NEXT:** owner review → 87.C6b (Smelting, Cooking), `--only smelting.,cooking.`.

### 87.C6b — Smelting + Cooking: measured (session 76, 2026-11-09; `javap -p` on all five 26.x merged jars, `legacy/`, the port)

C6a was accepted ("continue", session 76). No owner question this stop: the three C6 rulings cover it, and nothing
measured below is a behaviour call.

| # | question | answer |
|---|---|---|
| C6b-M1 | the vanilla surface the harness touches, per version | **identical on 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3:** `AbstractFurnaceBlockEntity` private `litTotalTime` / `cookingTimer`; `RecipeBookMenu.handlePlacement(boolean useMaxItems, boolean creative, RecipeHolder, ServerLevel, Inventory)` (the server half of a recipe-book click; `CraftingMenu` and `InventoryMenu` via `AbstractCraftingMenu`); `Recipe.display()` → `RecipeDisplay.result()` → `SlotDisplay.ItemStackSlotDisplay.stack()` → `ItemStackTemplate.item()` / `count()` (`ShapedRecipe` / `ShapelessRecipe.result` is private); `RecipeManager.getRecipeFor(type, input, level)`; `CampfireBlockEntity.getItems()`; `ResultSlot.removeCount` + `checkTakeAchievements`. 🔑 The client click is **`MultiPlayerGameMode.handleContainerInput(id, slot, button, ContainerInput, player)`** (`ContainerInput.PICKUP` / `QUICK_MOVE`): `handleInventoryMouseClick` / `ClickType` do not exist on any 26.x |
| C6b-M2 | the Crafter | `CrafterBlock` references `ResultSlot` **0 times on all five** (`javap -c`), so `CraftingResultSlotMixin` cannot pay an auto-crafter, as `CookingListener`'s class doc claims. Shipped behaviour, held in game below |
| C6b-M3 | legacy's Fuel Efficiency gate | legacy `ItemUtils.isSmeltable` = Smelting XP ≥ 1 (`legacy/…/ItemUtils.java:529`), the port's `SmeltingManager.isSmeltable` too. 🔴 **So the Smelting XP table is not inert**: a row's value decides whether that ore gets Fuel Efficiency (0 = none). experience.yml (*"tuning these numbers has no effect"*) and `wiki/XP-and-Levelling.md:179` (*"inert"*) overstate it |
| C6b-M4 | `Max_Cooks_Per_Hour`'s window | **fixed, from the first paid cook** (`CookingManager.claimCooks`), as `wiki/Cooking.md` says; experience.yml's comment says *"one rolling hour"*: wrong |
| C6b-M5 | timing | vanilla 200 ticks furnace, 100 smoker / blast furnace, 600 campfire. One station at a time ≈ 12 min a cell; every station of a sweep at once ≈ 2 min |
| C6b-M6 | how often a server poll runs | once per **client** tick (`Step.ServerStep` posts through `server.execute`), not once per server tick: two finishes inside one client tick would read as one XP delta |
| C6b-M7 | Smelting's level | child of Mining + Repair (`SkillTools.SMELTING_PARENTS`); Fuel Efficiency × (rank + 1), ranks 1 – 3 (`SmeltingManager.getFuelEfficiencyMultiplier`, a code ladder, not config) |

**My calls (decisions.md 2026-11-09 "§87.C6b"):**
1. **Every station of a sweep runs at once, and each finish is matched to its own XP.** Stations are claimed by a real
   use-on first; then one server loop stages a station every 20 **server** ticks (`level.getGameTime()`) and, on every
   poll, takes the XP delta since the last poll as the pay for the stations that finished in between. One finish per
   poll is the rule (finishes are ≥ 20 ticks apart); a poll that sees two checks their sum and names both in the PASS
   line. The campfire is the exception: its claim IS the placement (use-on with the food in hand), so the placements
   are spaced by waits, all done before the first 600-tick cook can finish (asserted).
2. **Fuel Efficiency is judged against an unowned twin**, the same block type with the same input and fuel, never
   clicked: its lit total is vanilla's, measured beside it, not restated. Owned = twin × (rank + 1). The twin also shows
   that an unowned furnace pays nobody.
3. **Crafting:** the grid is filled by vanilla's own recipe-book placement on the server (`handlePlacement`), and the
   take is a real container click from the client. A recipe is found by its display result, never by id.
4. **The cap is reached by real crafts** (shift-clicked cookie batches) and the window is moved back through a probe
   accessor on `CookingManager` (§87.A M5's stored-timestamp rule). The cap notification stays with
   `CookingManagerTest` (a chat line; nothing in game reads it back).
5. **Control:** the furnace and campfire pay through the owner map, which only the `useBlock` forward fills, so the
   recorder's control covers them; the crafting grid is a common mixin, so a probe mixin cancels
   `CookingListener.onCraftedItemTaken` while the control is active (the `ControlTamingProbeMixin` shape).
6. `ScenarioContext.reset` closes an open container: these are the first scenarios that open one.

### 87.C6b — plan, file by file

**Commit 1 — C6b-M3 / M4 docs (ships; the release jar's experience.yml):**

| file | change |
|---|---|
| `common/src/main/resources/experience.yml` | the Smelting table: read for Fuel Efficiency's gate (a row ≥ 1), XP discarded; `Max_Cooks_Per_Hour`: a fixed hour from the first paid cook, not rolling |
| `wiki/XP-and-Levelling.md` | :179, the same correction for the Smelting table |

**Commit 2 — the harness (probe jars only):**

| file | change |
|---|---|
| `common/src/clientSmoke/.../scenario/Kitchens.java` (new) | stations (placement ring within reach, claim, stage, finish), the staged loop of call 1, recipe lookups per type, the crafting table / inventory grid / take / shift-click, the expected XP restated from experience.yml |
| `common/src/clientSmoke/.../scenario/KitchenScenarios.java` (new) | 10 scenarios, below |
| `.../scenario/mixin/FurnaceProbeAccessor.java` (new) | `litTotalTime` getter |
| `.../scenario/mixin/CookingManagerProbeAccessor.java` (new) | the cap window's open flag and start tick |
| `.../scenario/mixin/ControlCookingProbeMixin.java` (new) | call 5 |
| `common/src/clientSmoke/resources/mcmmo_scenario.mixins.json` | the three |
| `ScenarioContext.reset` | call 6 |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 58 → 68 |

**Scenarios (rolls OFF, survival asserted, a level that holds the gain):**
- `smelting.no_xp.every_input`: every Smelting-table row with a furnace recipe in a furnace and with a blasting recipe
  in a blast furnace, each claimed, Mining = Repair at Fuel Efficiency's top rank: each smelts one item into the
  recipe's result, **no skill moves** (#19), each lit total = its twin's × (rank + 1). Rows with neither recipe are named.
- `cooking.furnace.every_input`: every Cook-table row with a smelting recipe in a furnace and with a smoking recipe in a
  smoker: each finish pays its row × multipliers (Chorus_Fruit 0), one result in the output, nothing else moves.
- `cooking.campfire.every_input`: every Cook row with a campfire recipe, placed by a use-on with the food in hand: each
  finish pays its row, the cooked item on the ground.
- `cooking.furnace.unowned`: a furnace nobody clicked cooks a priced input and pays nothing; clicked, the next pays.
- `cooking.craft.every_result`: every Craft row with a crafting recipe, at a crafting table, one take: row × the
  result's count (0 rows pay 0), the result on the cursor.
- `cooking.craft.shift_click`: one shift-click of a full grid of the paid row with the largest result count: row ×
  count × crafts.
- `cooking.craft.inventory_grid`: a paid shapeless recipe of ≤ 4 ingredients in the player's own 2×2 grid pays.
- `cooking.craft.crafter`: a Crafter fed the same shapeless recipe and pulsed by a redstone block pays nothing (the
  result pops out); the same recipe taken by hand at a table pays.
- `cooking.rate_cap`: shift-clicked batches past `Max_Cooks_Per_Hour`: exactly the cap is paid, the next take pays 0;
  the window moved back, the next pays again.
- `cooking.xp.creative`: a creative take pays nothing; the same in survival pays.

**Proof:** gate 1 on commit 1 (12 builds, fresh XML); gate 15 `--only smelting.,cooking.` on all 21 cells exit 0;
`--control` one cell per loader (26.3), every scenario FAIL; commit 1 ships, so gates 3 + 14 on one cell per loader and
the Fabric dev smoke. Mutations on fabric-26.3, predicted before any run: (a) `CookingManager.onCook` pays nothing →
`cooking.furnace.every_input`, `cooking.campfire.every_input`, `cooking.furnace.unowned`; (b) the craft pays for one item
whatever the batch → `cooking.craft.every_result` (rows with a count > 1), `cooking.craft.shift_click`,
`cooking.rate_cap`; (c) Fuel Efficiency off → `smelting.no_xp.every_input` only; (d) GitHub #19 reverted (a smelt pays
its Smelting row to the parents) → `smelting.no_xp.every_input` only; (e) the cap ignored → `cooking.rate_cap` only.

**NOT doing in 87.C6b:** Second Smelt, Master Chef, Kitchen Efficiency, Understanding the Art, Power Cook (sub-skills,
87.E); the cap's chat line (unit-tested); hopper-fed furnaces (the owner map does not care who filled it).

**87.C6b RESULT (session 76, 2026-11-09): ✅ DONE.** Commits `6a5babbaf` (C6b-M3 / M4 docs, ships) and the harness commit.
  - **Commit 1, gate 1:** 12 builds exit 0, fresh XML, common 2040 / 2036 / 2036, fabric 54, neoforge 16, forge 21.
  - **Gate 15, `--only smelting.,cooking.` (PARTIAL by the owner's per-stop rule), the three release jars, 21 cells, on
    the final harness: 21 / 21 exit 0, 10 / 10 PASS each, every PASS line byte-identical on every cell** (minus timing),
    no payment ever booked as a group. Coverage: Smelting **47 stations** (45 owned: every Smelting row in a furnace and
    a blast furnace wherever vanilla smelts it, 2 unowned twins; `Copper_Nugget` has no recipe), no skill moved, every
    owned station burned its coal 4x its twin (Fuel Efficiency rank 3 at Smelting 750). Cooking: **10 furnace + 9
    smoker + 9 campfire cooks**, each paid its own row (Chorus_Fruit 0); the unowned furnace paid nobody, clicked it
    paid; **12 / 12 Craft rows** paid row x the recipe's count (the five 0 rows nothing); a shift-click of 64 cookie
    crafts paid 512 items; the 2x2 grid paid; a Crafter's mushroom stew paid nothing, the same by hand paid; **1,536
    cookies crafted, exactly 1,200 paid**, the next take 0, after the window moved back it paid; creative 0, survival paid.
  - **Control (`--control`, filtered), Fabric 0.19.5, Quilt 0.30.2, NeoForge 26.3.0.99, Forge 66.1.0 on 26.3: 4 / 4
    held** on the final harness, 10 / 10 FAIL each, none INCONCLUSIVE, each in its positive half (owned furnaces burned
    the twin's 1,600 ticks; every priced cook and take paid 0; Chorus_Fruit and the 0 Craft rows still passed).
  - **Mutations (fabric-26.3), all five red on exactly their predicted scenarios**, sources restored and `cmp`-checked,
    release jars back to commit 1's SHA-256: (a) a cook pays nothing → furnace, campfire, unowned; (b) a craft pays one
    item → `craft.every_result` (Cookie only), `shift_click` (paid 640 = 64 crafts x 1, so each pass of vanilla's
    shift-click loop pays: the listener's batch claim holds), `rate_cap`; (c) Fuel Efficiency off → `smelting.no_xp`
    only; (d) #19 reverted → `smelting.no_xp` only (Mining and Repair +1,322.5 each); (e) the cap ignored → `rate_cap`
    only (1,536 items paid 15,360). ⚠️ They ran on the harness one step before the final one (the crafter fix below
    only adds a clean-up between the Crafter's half and the hand half; none predicted `craft.crafter` red).
  - **Commit 1 ships, so:** gate 3 (`boot-check --probe`, PASS 11) and gate 14 exit 0 on fabric-26.3, quilt-26.3,
    neo-26.3, forge-26.3, both self-tests exit 0; `dev-server-smoke.sh --loader fabric --node 26.3` exit 0, self-test 0.
    Release SHA-256 (26.1 – 26.1.2 `4fea1f34…`, 26.2 `d9264e78…`, 26.3 `659c833e…`) unchanged by every harness rebuild.
  - **Commit 2, gate 1** (final tree): 12 builds exit 0, common 2040 / 2036 / 2036 fresh; the loader tests were
    UP-TO-DATE (no fresh XML), so they were forced (`test --rerun`, one node per invocation): fabric 54, neoforge 16,
    forge 21 on every node, fresh XML.
  - **Found, both harness, neither mcMMO:** (1) 🔴 **a campfire's drop rolls away.** Vanilla drops the result at a
    random point of the campfire's own block, often inside its 7/16-high collision, and pushes it out: a census caught
    a cooked chicken going from (0.49, 0.41, 0.65) to (0.54, 0.00, 3.17) in ~20 s. Counted at scoring, 4 of 12 cells
    reported a drop "missing"; now counted at the poll that sees the cook finish, with a 16-block census on any miss.
    (2) **The Crafter's thrown result was picked up during the hand half** (forge-26.1.1: the table's take counted 2);
    it is now discarded before. Both in gotchas.md (2026-11-09).
  - **Found in the docs (commit 1):** the Smelting table is not inert (it gates Fuel Efficiency); the cap's hour is
    fixed, not rolling. **Defects in mcMMO: none.**
  - ⬜ **NEXT:** owner review → 87.C6c (the Concoctions tier fix, ruling 3, then Alchemy's 439 transitions).

### 87.C6c — Alchemy: measured (session 77, 2026-11-10; `javap -c` on all five 26.x merged jars, the NeoForge 26.1.2 / 26.3 and Forge 62.0.9 / 66.1.0 patched jars, `legacy/`, the port)

C6b was accepted ("continue", session 77).

| # | question | answer |
|---|---|---|
| C6c-M1 | 🔴 **can a player put an mcMMO ingredient in the stand at all?** | **No, on any version or loader.** `BrewingStandMenu$IngredientsSlot.mayPlace` = `PotionBrewing.isIngredient` (26.1 – 26.2) / `RecipePropertySet.test` (26.3), and `BrewingStandBlockEntity.canPlaceItem` (hoppers) the same; NeoForge and Forge keep both calls. The port overrides neither and registers no recipe. So carrot, slime ball, quartz, apple, rotten flesh, brown mushroom, ink sac, fern, poisonous potato and golden apple can never be placed: **tiers 4 – 8 are wholly unreachable**, tiers 2 – 3 except phantom membrane and rabbit foot. Gate 5 never saw it: `brew-smoke.sh` puts its golden apple in with `data merge`. `wiki/Differences-from-mcMMO.md:120` says the tree "loads and works" |
| C6c-M2 | legacy's placement rule | `InventoryListener.onInventoryClickEvent` (click, right-click, shift-click via `transferItems`) and `onInventoryDragEvent`: an ingredient the **clicking player's** tier allows goes in (`isValidIngredientByPlayer`; Concoctions disabled → tier 1). Hoppers: vanilla only (Bukkit refused the rest; *"TODO: Update this when we fix loading from hoppers"*) |
| C6c-M3 | legacy's brew gate | `AlchemyBrewCheckTask`: the **stand owner's** tier (owner = last player to click the stand's inventory), **tier 1 when there is no online owner** |
| C6c-M4 | the seams | `quickMoveStack` and `moveItemStackTo` both ask `ingredientSlot.mayPlace` (all five), so one HEAD hook on `IngredientsSlot.mayPlace` covers click, right-click and shift-click; the slot has no player, the menu's 4-arg constructor (the 2-arg one delegates) has the `Inventory`. `isBrewable` is called by `BrewingStandBlockEntity.serverTick` only (class census, vanilla + NeoForge + Forge); before 26.3 it gets `(PotionBrewing, NonNullList)`, **no position**; 26.3 passes the stand. `doBrew` has the position on every version. `canPlaceItem` is an instance method (position via `getBlockPos`) |
| C6c-M5 | potions.yml dead ends (for the sweep, C6c-2) | **TALL_GRASS**: 2 transitions, in no Concoctions tier. **WATER_LILY**: tier 1, no transition. **POTION_OF_WATER_UNCRAFTABLE** (13 transitions) is shadowed: `getPotion(item)` scans file order and `POTION_OF_EMPTY` (same `UNCRAFTABLE` type, no effects) matches first. Measured from the file; the sweep confirms in game |
| C6c-M6 | the hopper option | config.yml ships `Skills.Alchemy.Enabled_for_Hoppers: true` (*"brew Rank 1 Alchemy potions"*); `GeneralConfig.getEnabledForHoppers()` has no caller. `Prevent_Hopper_Transfer_Ingredients` / `_Bottles` have none either |

**Rulings (owner, session 77, asked before the first edit with a recommendation):**
4. **mcMMO ingredients go in by hand AND by hopper** (recommendation was hand only, legacy). By hand: the clicking
   player's tier. By hopper: the stand owner's tier (no owner: tier 1). The brew: the owner's tier.
5. **An above-tier vanilla ingredient** (phantom membrane, rabbit foot): **vanilla brews it, no Alchemy XP** (legacy;
   as recommended).

**My calls (decisions.md 2026-11-10 "§87.C6c"):**
1. **Two stops.** C6c-1 = the fix (ships), proven by unit tests, the mixin audit, gate 5 and gates 3 + 14; STOP.
   C6c-2 = the harness and the sweep that prove it in game on 21 cells; STOP.
2. **One tier resolver**, `AlchemyListener.tierOf(owner)`: Concoctions rank when the sub-skill is enabled, else 1;
   no owner / not loaded → 1 (legacy). Placement by hand passes the clicking player, hopper and brew pass the stand
   owner.
3. **The brew gate before 26.3**: `serverTick`'s HEAD hook (already there for Catalysis) records the stand being
   ticked; `isBrewable` uses it only when that stand's item list IS the list passed (identity), otherwise tier 1 and a
   warning once. Tier 1 is the strictest answer, so the gate can never let `isBrewable` start a brew that `doBrew`
   then refuses: `doBrew` runs only after `isBrewable` was true, and a recipe mcMMO refuses falls through to vanilla's
   own craft. 26.3 reads the stand off the parameter; `doBrew` uses its position on every version.
4. **The slot decides on the server only.** The client keeps vanilla's prediction (it cannot know the tier without
   reading server state from the client thread); the server's click places the item and its slot sync corrects the
   client. Cost: a shift-click of an mcMMO ingredient flickers for a tick. Proven in game at C6c-2 with real clicks.
5. **`Enabled_for_Hoppers: false`** keeps hoppers vanilla-only; the shipped comment ("Rank 1") is corrected to the
   owner's tier. The two `Prevent_Hopper_Transfer_*` keys stay unwired: an Open row, not this fix.
6. **Gate 5 changes scenario, not purpose:** its stand has no owner, so tier 8's golden apple no longer brews there
   (correct now). New default `POTION_OF_RESISTANCE + REDSTONE → POTION_OF_RESISTANCE_EXTENDED`: a tier-1 ingredient
   on mcMMO's own potion, which vanilla has no recipe for; the script's vanilla control must still fail.

### 87.C6c-1 — plan, file by file (the fix; ships)

| file | change |
|---|---|
| `common/.../skills/alchemy/AlchemyPotionBrewer.java` | `isValidIngredient(item, tier)`, `isValidBrew(slots, tier)`, `finishBrewing(slots, owner, tier)` read `getIngredients(tier)`; the class doc's "deferred tier gating" paragraph replaced by the rule |
| `common/.../mc/listeners/AlchemyListener.java` | `tierOf(McMMOPlayer)`; `ownerTier(pos)`; `mayPlaceByHand(ServerPlayer, stack)`; `mayPlaceByHopper(pos, stack)` (`Enabled_for_Hoppers`); the ticking-stand record + `tierForSlots(slots)` (call 3); `isValidBrew` / `onBrewCraft` take the tier |
| `common/.../mc/mixin/BrewingStandBlockEntityMixin.java` | `isBrewable` / `doBrew` pass the tier; `serverTick` HEAD records the stand; new `canPlaceItem` HEAD (slot 3, server level) → `mayPlaceByHopper` |
| `common/.../mc/mixin/BrewingStandIngredientSlotMixin.java` (new) | `@Mixin(targets = "…BrewingStandMenu$IngredientsSlot")`, a player field set through a duck interface; `mayPlace` HEAD → `mayPlaceByHand` for a `ServerPlayer` |
| `common/.../mc/mixin/BrewingStandMenuMixin.java` (new) | 4-arg constructor TAIL: hand `inventory.player` to the ingredient slot |
| `common/src/main/resources/mcmmo.mixins.json` | the two new mixins |
| `common/src/main/resources/config.yml` | `Enabled_for_Hoppers` comment: the owner's tier |
| `common/src/test/.../AlchemyPotionBrewerTest.java` | tier gating both sides: a tier-2 ingredient is no brew at tier 1 and brews at tier 2; `finishBrewing` at too low a tier touches nothing and pays nothing |
| `common/src/test/.../mc/listeners/AlchemyListenerTest.java` (new or extended) | `tierOf`: no owner 1, Concoctions disabled 1, rank N → N; `tierForSlots` identity hit / miss (miss = 1); hopper option off refuses |
| `scripts/brew-smoke.sh` | call 6: the default scenario and its doc block |
| `wiki/Differences-from-mcMMO.md`, `wiki/Skills.md` (Alchemy), `wiki/Configuration.md` if it names the hopper key | caveat-expiry pass: grep *Concoctions*, *tier*, *brew*, *ingredient*, *hopper* across README + wiki |

**Proof for C6c-1:** gate 2 (`mixin-allow-audit --check`: Fabric × 3 nodes, NeoForge `--jar` × 3, Forge `--jar` × 5
pins; every new injector allow 1 computed 1); gate 1 (12 builds, fresh XML, the new tests counted); unit mutations seen
red (tier forced to 8 → the tier tests; the identity check dropped → its test); gate 5 on Fabric 26.3 with its control;
gates 3 + 14 on one cell per loader (26.3) + the Fabric dev smoke (the fix ships). The placement and brew gates in a
running game are C6c-2's first scenarios.

**NOT doing in C6c-1:** `Prevent_Hopper_Transfer_*` (Open row); the potions.yml dead ends of C6c-M5 (measured in game
at C6c-2, then an owner question if any is a config fix); custom potion names / lore / colour (cosmetic, deferred since
the port); Catalysis' rate and Concoctions' rank ladder in game (87.E); a client-side tier prediction (call 4).

**87.C6c-1 RESULT (session 77, 2026-11-10): ✅ DONE, the commit after `ef4f7c36f`. STOP for review. NOT PUSHED.**
  - **Gate 1:** 12 builds exit 0, every JUnit XML fresh: common 2057 / 2053 / 2053 (26.3 / 26.2 / 26.1.2; C6b's
    2040 / 2036 / 2036 + 17: `AlchemyListenerTest` 11 new, `AlchemyPotionBrewerTest` +5, `MixinApplicationTest` +1),
    fabric 54, neoforge 16, forge 21 on every node.
  - **Gate 2:** `mixin-allow-audit --check` exit 0 on Fabric × 3 nodes, NeoForge `--jar` × 3, Forge `--jar` × 5 pins;
    the three new injectors (`mayPlace` HEAD, `canPlaceItem` HEAD, the menu's `<init>` TAIL) allow 1 computed 1 on all
    eleven. 🔴 **The audit could not read `@Mixin(targets = "…")`** (only `X.class`), so the slot mixin parsed with no
    target and audited ZERO; `mixin_parse` now reads string targets (binary or internal names), self-test 51 → 53
    (F23, Q28), both red with the new parse disabled.
  - **Unit mutations (26.3), sources restored and `cmp`-checked:** `tierOf` → 8 on every path: 8 red (✅ count; ❌ one
    name: I predicted `aBrewCheckOnAnyOtherListIsTierOne`, measured `aBrewCheckFromTheTickingStandUsesItsOwnersTier`,
    because a miss returns tier 1 without asking `tierOf`); a narrower first attempt (only the final `return` → 8)
    reds 4, the rank-reading tests, as that mutation should; identity check → `true`: exactly
    `aBrewCheckOnAnyOtherListIsTierOne` ✅; the brewer ignores the tier: exactly the 4 tier tests ✅.
  - **Gate 5 (`brew-smoke.sh`, Fabric 26.3, the release jar):** self-test exit 0; the new default exit 0: vanilla left
    the redstone alone, mcMMO brewed `POTION_OF_RESISTANCE` → `_EXTENDED` (450 → 900). And the **tier gate on a real
    server**: the old default (awkward + golden apple, tier 8) in the same unowned stand, mcMMO side: bottle still
    awkward, apple still there, fuel 20 untouched, BrewTime 0. Before this fix that run brewed.
  - **Gates 3 + 14 (the fix ships):** `boot-check --probe` (PASS 11) and `client-world-check` exit 0 on fabric-26.3
    (0.19.5), quilt-26.3 (0.30.2), neo-26.3 (26.3.0.99), forge-26.3 (66.1.0); both self-tests exit 0.
    `dev-server-smoke.sh --loader fabric --node 26.3` exit 0, self-test exit 0. Release SHA-256: 26.1 – 26.1.2
    `55fb1318…`, 26.2 `706246f6…`, 26.3 `69ee47cd…` (the C6c-2 harness must leave them unchanged).
  - **Not yet proven in a running game, by design (C6c-2's first scenarios):** placement by a real click / shift-click
    / hopper, at and above the tier, and the owned-stand brew paying XP; the client's one-tick flicker (call 4).
  - ⬜ **NEXT:** owner review → 87.C6c-2 (the harness: placement + tier scenarios first, then the 439 transitions).

### 87.C6c-2 — measured + plan (session 78, 2026-11-10)

C6c-1 was accepted ("continue", session 78).

| # | question | answer |
|---|---|---|
| C6c-M7 | the file's dead ends, measured from `potions.yml` (byte-identical to `legacy/`) | 439 transitions under 232 potions. **TALL_GRASS** is the only transition ingredient in no tier (2: `SPLASH_` / `LINGERING_POTION_OF_AWKWARD` → `_OF_SATURATION`); the normal Saturation potion uses **FERN** (tier 6), and 1.12's fern was `LONG_GRASS:2`, so TALL_GRASS is a mis-flattening. **WATER_LILY** is the only tier ingredient with no transition. Heaviest ingredients: GUNPOWDER 78, DRAGON_BREATH 78, REDSTONE 76 |
| C6c-M8 | the brew's numbers | `Stage_1 .. 5` = 666 / 1111 / 1750 / 2250 / **0** (a same-stage swap pays nothing). Concoctions rank 8 at Alchemy 100 (Standard). Catalysis reaches its max speed 4.0 at 100, so an owned stand brews in **100 ticks**; an unowned one in vanilla's 400 |
| C6c-M9 | the fix's migration | `ConfigLoader` runs `migrateMovedPaths` before `copyMissingDefaults`; a `SkillRenames.MovedPath` scoped to `potions.yml` carries a player's `…Children.TALL_GRASS` value to `…Children.FERN` and deletes the old key. `copyMissingDefaults` alone would add FERN but leave the dead key |

**Rulings (owner, session 78, asked before the first edit with a recommendation):**
6. **TALL_GRASS → FERN** in both awkward splash / lingering potions, with a migration for existing files (as
   recommended). Ships.
7. **WATER_LILY and the shadowed `POTION_OF_WATER_UNCRAFTABLE` stay**; the sweep checks what really happens and names
   them (as recommended).

**My calls:**
1. **Two commits, one stop.** Commit 1 = ruling 6 (ships: potions.yml, the `MovedPath`, a migration test, docs).
   Commit 2 = the harness. STOP after both.
2. **The sweep puts bottles and ingredients in directly** (`setItem` on the stand); placement has its own three
   scenarios with real clicks and a real hopper. Direct insertion is what lets the sweep reach every row, and the brew
   gate (`isBrewable` at the owner's tier) is still the one under test.
3. **Stands are reused**: 24 owned stands in the r = 2 ring (claimed once by a real use-on), started 5 ticks apart;
   each takes the next transition when it finishes. ~439 × 5 ticks ≈ 2 min per cell. One bottle per stand, so a
   payment names one transition; a group inside one poll is scored as a sum and noted (C6b's rule).
4. **Expectations are restated, not asked of mcMMO.** Rows come from the raw YAML (file order). The input bottle and
   the child are built by `PotionConfig` (its builder is `PotionConfigTest`'s), checked independently by item type
   (the row's `Material`); the stage is restated from vanilla `PotionContents` (an effect +1, `strong_` or an amplified
   custom effect +1, `long_` +1, splash / lingering +1, cap 5; a non-water input at the output's stage → 5), the price
   from experience.yml. Shadowing is restated too: the first potion in file order whose item equals the input bottle
   decides the brew. Every row's ingredient must be in a tier (a FAIL: that is the check that keeps ruling 6 fixed).
5. **XP is read per poll and zeroed in-level after each booking** (`setSkillXpLevel`), at a level ≥ 100 that holds
   five Stage_4 brews: 439 brews pay ~650k XP, which no level holds.
6. **The control cuts the four seams** (`ControlAlchemyProbeMixin`, probe jars only): `mayPlaceByHand`,
   `mayPlaceByHopper`, both brew checks → false. The `useBlock` forward is already cut, so stands go unowned.
7. **`Enabled_for_Hoppers: false`** is the hopper scenario's own converse, flipped through the config accessor and
   restored by the scenario and by `ScenarioContext.reset`.

### 87.C6c-2 — plan, file by file

| file | change |
|---|---|
| `common/src/main/resources/potions.yml` | (commit 1) `TALL_GRASS:` → `FERN:` under `SPLASH_` and `LINGERING_POTION_OF_AWKWARD` |
| `common/.../util/skills/SkillRenames.java` | (commit 1) two `MovedPath("potions.yml", …TALL_GRASS, …FERN)` with the reason |
| `common/src/test/.../config/…` | (commit 1) an existing potions.yml holding `TALL_GRASS` loads with FERN brewing Saturation, the old key gone; a customised value carried; a fresh file untouched |
| `wiki/` + README | (commit 1) caveat-expiry pass: *tall grass*, *saturation*, *fern* |
| `common/src/clientSmoke/.../scenario/Brews.java` (new) | rows, the stage restatement, the stand pool + poll loop |
| `.../scenario/AlchemyScenarios.java` (new) | 8 scenarios, below |
| `.../scenario/mixin/ControlAlchemyProbeMixin.java` (new) | call 6 |
| `mcmmo_scenario.mixins.json`, `ScenarioContext.reset`, `ScenarioRegistry` + test | 68 → 76 |

**Scenarios (rolls OFF, survival, the menu opened by a real use-on, clicks as real container packets):**
- `alchemy.place.click`: at Concoctions tier 2, PICKUP onto the ingredient slot: CARROT (tier 2) goes in, QUARTZ
  (tier 3) stays on the cursor, NETHER_WART (vanilla) goes in; a right-click puts in one carrot of four. Server and
  client agree after the sync.
- `alchemy.place.shift_click`: QUICK_MOVE from the inventory: CARROT lands in the ingredient slot, QUARTZ does not.
- `alchemy.place.hopper`: a hopper above an owned stand (tier 2): CARROT in, QUARTZ stays in the hopper; above an
  unowned stand: STONE (tier 1) in, CARROT stays; `Enabled_for_Hoppers: false`: STONE stays.
- `alchemy.tier.brew_gate`: owner at tier 2, inserted directly: AWKWARD + QUARTZ never starts (bottle and quartz
  untouched); AWKWARD + CARROT brews its child and pays. Owner at tier 1: AWKWARD + PHANTOM_MEMBRANE brews vanilla's
  slow falling and pays 0 (ruling 5); at tier 2 the same pays.
- `alchemy.brew.unowned`: a tier-1 transition vanilla has no recipe for, in a stand nobody clicked, brews (tier 1)
  and pays nobody; clicked, the same brew pays.
- `alchemy.brew.three_bottles`: three different inputs, one GUNPOWDER: three children, one gunpowder used, the sum
  of three stages paid.
- `alchemy.brew.every_transition`: all 439 (call 4), each its child + its stage price, one ingredient used; the
  shadowed and WATER_LILY rows named.
- `alchemy.xp.creative`: a creative owner's brew completes and pays nothing; in survival the same pays.

**Proof:** commit 1: gate 1 (12 builds, fresh XML), gate 2 not touched (no mixin), gates 3 + 14 on one cell per loader
(26.3) + the Fabric dev smoke. Commit 2: gate 15 `--only alchemy.` on all 21 cells exit 0; `--control` one cell per
loader (26.3), every scenario FAIL; gate 1 with the loader tests forced fresh; release SHA unchanged by commit 2.
Mutations on fabric-26.3, predicted before any run: (a) `mayPlaceByHand` → false: `place.click`, `place.shift_click`;
(b) `tierOf` → 8: `place.click`, `place.shift_click`, `place.hopper`, `tier.brew_gate`; (c) `mayPlaceByHopper` →
false: `place.hopper`; (d) the brewer pays nothing: `tier.brew_gate`, `brew.unowned`, `brew.three_bottles`,
`brew.every_transition`, `xp.creative`; (e) ruling 6 reverted in potions.yml: `brew.every_transition` only.

**Proof run 1 (session 78, 2026-11-10) — RED, three harness defects, no mod defect.** Commit 1's gates all exit 0
(gate 1 12/12 + loader tests fresh; gate 5; gates 3 + 14 ×4 after the one-time migration, gotchas.md). Commit 2:
1. **Grid 21/21 exit 1, the same one FAIL each:** `three_bottles` booked 1111 XP mid-brew. `tier.brew_gate` leaves its
   AWKWARD + QUARTZ stand loaded (refused at tier 2, rightly); `three_bottles` raises the same player to tier 8, and that
   stand starts and pays. Fix: every stand and hopper an Alchemy scenario places is emptied by the next reset
   (`Brews.emptyPlaced`). The one-off stray in an earlier `every_transition` smoke was the same leak.
2. **Mutation (d) left `brew.unowned` green:** its REDSTONE extension of POTION_OF_RESISTANCE is a same-stage swap,
   stage 5, priced 0, so "the clicked brew pays" could not fail. Fix: GLOWSTONE_DUST (stage 3, 1750), and
   `mcmmoBrew` now refuses a row priced 0. Legacy prices it the same way (not a mod defect).
3. **Control: `every_transition` INCONCLUSIVE, not FAIL:** at vanilla's 400 ticks a brew, 439 brews over 24 stands
   overrun the 7200-tick window. Fix: on its last poll `Brews.run` FAILs with the brews already measured wrong;
   INCONCLUSIVE is left for a timeout where nothing measured is wrong.
4. Mutation (c)'s client exited 1 at load, with no crash report, and the console log was overwritten by (d): cause
   unknown. `mut9.sh` now keeps each run's console. Mutations a, b, e matched their predictions apart from item 1.
Run 2 re-runs all of commit 2's proof on the fixed harness.

**RESULT (proof run 2, session 78, 2026-11-10) — ✅ 87.C6c-2 DONE.** Commit 1 = `304a708af` (proof above). Commit 2
(the harness, registry 68 → 76):
- Gate 1: 12 builds exit 0, 0 failures (common 2060 / 2056 / 2056; common's XML is run 1's, same main source: commit 2
  touches only `clientSmoke`); loader tests forced fresh ×9, 54 / 16 / 21 each, 0 failures. All nine probe jars newer
  than the newest source.
- Release SHA after the build and after the mutations = commit 1's (`7b01d4d2` / `553698e3` / `ba9082ff`).
- Gate 15 `--only alchemy.` on all 21 cells: exit 0, 8/8 each. `every_transition`: 439 transitions, 438 brewed, 15
  shadowed (named), the one skipped is the SPLASH Wind Charging + DRAGON_BREATH row whose child is not defined in
  potions.yml (owner question); no ingredient outside every tier (ruling 6 holds).
- Control ×4 (26.3, every loader): exit 0, 8/8 FAIL each, `every_transition` included (436 failures over the 431
  brews that ended; the message counts failures, a brew can carry two: wording kept, as `scored()` has it).
- Mutations on fabric-26.3, each exactly as predicted: (a) `place.click`, `place.shift_click`; (b) those +
  `place.hopper`, `tier.brew_gate`; (c) `place.hopper`; (d) `tier.brew_gate`, `brew.unowned`, `three_bottles`,
  `every_transition`, `xp.creative`; (e) `every_transition`. (c) ran clean: run 1's exit 1 was not the mutation.

**NOT doing in 87.C6c-2:** Catalysis' rate and Concoctions' rank ladder as sub-skills (87.E; Catalysis is only why a
brew takes 100 ticks here); `Prevent_Hopper_Transfer_*` (Open row); custom names / lore / colour; the client's
one-tick flicker beyond "server and client agree after the sync".

### 87.C7 — Stealth, Flying, Parkour, Swimming: measured (session 79, 2026-11-10, by reading the port)

C6c-2 was accepted ("continue", session 79).

| # | question | answer |
|---|---|---|
| C7-M1 | where travel XP is paid | `PlayerMovementTracker.tickPlayer`, on the `endServerTick` forward: horizontal distance since the last tick's sample, a teleport guard (`> 10` blocks or `< 1e-4` is no travel), then `classifyMedium` (passenger or sneaking → none; fall-flying → AIR; in water → WATER; sprinting → LAND; else none) → `MovementManager.onMovementTick`. Sneaking goes to `tickStealth` → `StealthManager.onSneakTick` instead, and only on the ground, out of water, not gliding, not a passenger, **with a movement key held** (`getLastClientInput`, `ExploitFix.Stealth.Require_Movement_Input`, default true) |
| C7-M2 | the rate | `SpeedNormalisedXp`: per tick `baseline × multiplier × min(d, ref / 20) / ref`, into a per-medium accumulator; whole XP flushed through `beginXpGain` (skill + global multipliers). Travel: baseline 15, ref Land 5.61 / Water 3.16 / Air 30.0, multiplier 1.0 / 1.15 / 0.6. Stealth: baseline 50, ref 1.295. The carried remainder is in `[0, 1)`, so over a window the paid XP is within 1 of the restated sum |
| C7-M3 | Parkour's other path | fall damage (`allowDamage` forward) → `MovementManager.processFallDamage`: Roll has no ranks, so every fall rolls; a fall that does not roll pays `int(min(20, damage) × Fall)` (600). Exploit guard (on by default): a landing block already in the player's fall history pays 0, as does an ender pearl in hand or riding; and a 3 s Roll-XP cooldown that lengthens on every early retry. Neither the history nor the cooldown is cleared by `ScenarioContext.reset` |
| C7-M4 | 🔴 **the control does not reach any of it** | `RecordingLoaderEvents` cuts the gameplay forwards but always passes `endServerTick` through (the scheduler rides it), so under the unhooked control the tracker still pays. Fall XP rides `allowDamage`, which IS cut |
| C7-M5 | the arena | arenas sit 16 blocks apart along +x (`ScenarioRunner.ARENA_SPACING`), so a runway runs along **+z** from its origin. Superflat: grass at origin y − 1, dirt y − 2 / y − 3, bedrock y − 4: a 2-deep channel fits in the ground |
| C7-M6 | the open owner question this stop answers with numbers | experience.yml calls the Water, Air and sneak reference speeds estimates "to be MEASURED in-game". Ruling 9 below |

**Rulings (owner, session 79, asked before the first edit with a recommendation):**
8. **Fix legacy's `LINGERING_POTION_WIND_CHARGING` key** (the `OF_` is missing; splash Wind Charging + dragon's breath
   names `LINGERING_POTION_OF_WIND_CHARGING`, the file's only broken reference) **with a migration** (as recommended).
   Ships, its own commit, before the C7 harness.
9. **Measure, ask at the stop** (as recommended): C7 asserts the rate the config states, and records the measured
   sprint / swim / glide / sneak speeds per cell. Any retune is a separate balance decision.
10. **The comment-stripping config writer gets its own stop after §87, before 85.J** (as recommended): Open rows.

**My calls:**
1. **Two commits, one stop.** Commit 1 = ruling 8. Commit 2 = the harness. STOP after both.
2. **The rate is restated per tick from vanilla's own positions**, not from mcMMO's: a probe mixin at
   `MinecraftServer.tickServer` TAIL records the player's position and state (sprinting, in water, fall-flying, shift,
   on ground, passenger, the last client input) every tick. That is the phase every loader's end-tick forward fires in,
   with no packet handled between, so the samples are mcMMO's. The window's start and end XP and the record are read
   in one server task each; paid must lie within 1 of the restated sum (C7-M2's remainder). Classification and the
   clamp are restated in the harness, never called.
3. **Every action is real client input**: `keyUp` / `keySprint` / `keyShift` / `keyJump` held through `KeyMapping`,
   the yaw set on the client, a glide started by a real jump press (`START_FALL_FLYING`), a rocket by a real use-item.
   Server steps only build the arena, teleport, set levels, equip and give effects. Every held key is released by the
   runner at a scenario's start and verdict, as `keyUse` already is.
4. **A negative claim always carries a positive half**, so it FAILs under the control (C6b's rule): walking pays
   nothing, then the same runway sprinted pays.
5. **The control gets its own seam** (C7-M4): `ControlMovementProbeMixin` (probe jars only) makes
   `MovementManager.onMovementTick` and `StealthManager.onSneakTick` pay nothing under the control. Cutting
   `endServerTick` itself would stop mcMMO's scheduler under every scenario.
6. **Parkour's fall XP is in C7** (it is how legacy's Acrobatics earned, and fall damage is the action); Roll's damage
   reduction, Graceful Roll and Dodge stay sub-skills (87.E). Rolls OFF, at a level where Roll's chance is below 1, so
   the forced-off draw cannot roll.
7. **Not a scenario: the teleport guard.** A teleport mid-sprint is worth at most one clamped tick (< 1 XP at Land),
   which the ±1 tolerance cannot see; its job is position bookkeeping, covered by unit tests.
8. **Each PASS line carries the measured mean speed** over the moving ticks (ruling 9).

### 87.C7 — plan, file by file

| file | change |
|---|---|
| `common/src/main/resources/potions.yml` | (commit 1) `LINGERING_POTION_WIND_CHARGING:` → `LINGERING_POTION_OF_WIND_CHARGING:` |
| `common/.../util/skills/SkillRenames.java` | (commit 1) `MovedPath("potions.yml", Potions.LINGERING_POTION_WIND_CHARGING, Potions.LINGERING_POTION_OF_WIND_CHARGING)` with the reason |
| `common/src/test/.../alchemy/PotionConfigTest.java` | (commit 1) every child the file names is a defined potion (floored at 439); splash Wind Charging + DRAGON_BREATH brews the lingering one; an old file's section (with a player's own edit) moves, the old key gone |
| `wiki/` + README | (commit 1) caveat-expiry pass: *wind charging*, *lingering* |
| `common/src/clientSmoke/.../scenario/Travel.java` (new) | the tick record, the restated classification + clamp, runway / channel / glide builders, key helpers |
| `.../scenario/MovementScenarios.java` (new) | the scenarios below |
| `.../scenario/mixin/TravelRecordProbeMixin.java` (new) | call 2 |
| `.../scenario/mixin/ControlMovementProbeMixin.java` (new) | call 5 |
| `.../scenario/mixin/ControlStealthProbeMixin.java`, `MovementManagerProbeAccessor.java` (new) | call 5 for sneak XP; the fall scenario clears the Roll-XP cooldown (C7-M3) |
| `mcmmo_scenario.mixins.json`, `ScenarioRunner` (release every movement key, stop the record), `ScenarioRegistry` + test | 76 → 86 |

**Scenarios (survival, rolls OFF, a level that holds the gain, each skill but the one under test must not move):**
- `parkour.xp.sprint`: sprint along the runway ~6 s: Parkour = restated; the speed noted.
- `parkour.xp.walk`: walk the same runway: nothing paid; then sprint it: Parkour paid (positive half).
- `parkour.xp.clamp`: sprint under Speed II: most ticks above the clamp (else INCONCLUSIVE); paid = the clamped sum and
  below the unclamped sum by more than 1.
- `parkour.xp.creative`: a creative sprint pays nothing; switched to survival, the same pays.
- `parkour.fall.xp`: fall 10 blocks onto a fresh block: Parkour = `int(min(20, health lost) × Fall)` scaled; again onto
  the same block: nothing (history); after the cooldown, onto a fresh block: paid.
- `swimming.xp.swim`: forward along a 2-deep channel, then sprint-swim it: Swimming = restated; Parkour unchanged.
- `swimming.xp.crouched`: crouched along the channel: neither Swimming nor Stealth; uncrouched: Swimming paid.
- `flying.xp.glide`: from 60 blocks up, a real jump starts the glide: Flying = restated, measured before landing.
- ~~`flying.xp.rocket_clamp`~~ **dropped while writing it (my call):** a rocket reaches only ~10% above Air's 30 b/s
  reference, so the clamp's effect over a few seconds is about the ±1 XP tolerance and cannot be told apart. The clamp
  is the same function for every medium, and is shown on land (Speed II, ~40% over) and in water (sprint-swimming,
  ~75% over Water's 3.16).
- `stealth.xp.sneak`: shift + forward on the ground: Stealth = restated (baseline 50, ref 1.295); Parkour unchanged.
- `stealth.xp.no_input`: crouched and shoved by a server-sent velocity with no key held, displaced ≥ 1 block on the
  ground: nothing paid; then shift + forward: paid.

**Proof:** commit 1: gate 1 (12 builds, fresh XML); gate 15 `--only alchemy.` one cell per loader (26.3), the
`every_transition` line brewing all 439; gates 3 + 14 one cell per loader (26.3). Commit 2: gate 15 `--only
parkour.,swimming.,flying.,stealth.` on all 21 cells exit 0; `--control` one cell per loader (26.3), every scenario
FAIL; gate 1 with the loader tests forced fresh; release SHA unchanged by commit 2. Mutations on fabric-26.3, each
predicted before it runs (written here before the first): (a) the medium multiplier ignored; (b) the clamp removed;
(c) the Stealth input gate always true; (d) `classifyMedium` ignores sneaking; (e) the fall-history check removed;
(f) the Stealth dispatch moved under the medium guard.
**Predictions (written before the first mutation ran):** (a) Water ×1.15 and Air ×0.6 are lost, Land is 1.0:
`swimming.xp.swim`, `swimming.xp.crouched` (its upright half), `flying.xp.glide`; every `parkour.` and `stealth.` stays
green. (b) red exactly where a PASS line's "clamped X of Y raw XP" in the unmutated run shows Y − X > 1: certainly
`parkour.xp.clamp` and `swimming.xp.swim`; `parkour.xp.sprint` / `walk` / `creative`, `flying.xp.glide` and the
`stealth.` pair decided from those numbers before (b) runs. **(b), decided from smoke 3 (fabric-26.3, 20.0 TPS), before (b) ran:**
red `parkour.xp.sprint` (clamp took 3.1), `parkour.xp.walk` and `parkour.xp.creative` (their sprint halves, ~2.5 / ~2),
`parkour.xp.clamp` (29.1), `swimming.xp.swim` (sprint-swim 15.8); green `flying.xp.glide` (0.7), `stealth.xp.sneak`
(0.6), `stealth.xp.no_input`, `swimming.xp.crouched` (its upright floor walk is below the reference), `parkour.fall.xp`.
⚠️ The margins are per-tick: a run whose server dips below 20 TPS lengthens each step (smoke 1 measured exactly that)
and can push glide / sneak over 1. (c) `stealth.xp.no_input` only. (d) `swimming.xp.crouched`
only. (e) `parkour.fall.xp` only (its repeat fall waits out the Roll-XP cooldown first, so the history alone refuses
it). (f) `stealth.xp.sneak`, `stealth.xp.no_input` (its positive half).
**Added after run 1 (session 79), written before either ran:** (a)–(f) leave the two twin halves that pay nothing (a
walk; a creative sprint) without a mutation of their own: (b) was meant to hold them through their sprint halves and did
not (run 1 below). (g) `classifyMedium` returns LAND for any ground movement, not only a sprint → red
`parkour.xp.walk` (its walk half: ~87 ticks at 3.97 b/s, ~16 raw Parkour); possibly any sprint window (its
deceleration after the keys go up, ~0.9 raw, at the tolerance), `parkour.fall.xp` (the teleport tick over the next
landing block) and `stealth.xp.sneak` (the drift after Shift goes up, ~0.2 raw). (h) `beginUnsharedXpGain`'s creative
refusal removed → `parkour.xp.creative` only. (e′) (e) again on the fall fix → `parkour.fall.xp` only, at "fall again".

**RESULT, commit 1 (ruling 8; session 79, 2026-11-10):** unit: PotionConfigTest 15/15, ConfigLoaderTest 32/32; reverted
key reds 4 (every child defined, dragon's breath brew, the migration, the shipped-file moved-path guard), dropped
MovedPath reds 1 (the migration: the player's edit lost). Gate 1: 12 builds exit 0, 0 failures, fresh XML (common 2063 /
2059 / 2059). Release SHA `8a3fddd7` / `1494571a` / `8070afc8`. Gates 3 + 14 on fabric / quilt / neo / forge 26.3: run 1
exit 1 ×8, the one reason `potions.yml changed during the run` (the migration, by design; every file converged on one
hash), run 2 exit 0 ×8. Gate 15 `--only alchemy.` ×4 (26.3): exit 0, 8/8 each; `every_transition` **439 of 439
brewed** (C6c-2: 438 + the Wind Charging row skipped).

**Commit 2, run 1 (session 79): RED, a harness defect; fixed, re-run below.** Gate 1: 12 builds exit 0, 0 failures
(common 2063 / 2059 / 2059), loader tests forced fresh 9/9; release SHA = commit 1's. Grid ×21: 9 cells 10/10, **12
cells red on `parkour.fall.xp` alone**, every one `7 damage` paid as 4200 while the harness read `6.0 damage` (3600).
Cause (**WRONG, see run 2**; kept as diagnosed then): the scenario reset leaves food 20 + saturation 5, which heals 1 HP every 10 ticks, and the read comes up to 3
ticks after the landing, so the health lost understated the damage on about one paying fall in three. mcMMO was right
every time. Fix: food 17 / saturation 0 for the falls (vanilla regenerates at 18+), and the read is INCONCLUSIVE unless
the health lost is the 7 a 10-block fall deals. 17 cells also exited 1 on `potions.yml changed during the run`: commit
1's one-time migration reaching cells gates 3 + 14 had not run (each of them converged on `5116ee38`). Control ×4: 0/10
each, exit 0. Mutations: (a) exactly as predicted. **(b) missed both ways:** `walk` and `creative` stayed green (their
sprint halves' clamp margin in that run was under 1) while `crouched`, `glide`, `sneak` and `no_input` went red (sneak's
window restated 205 against 297 in other runs: the server applied the client's moves unevenly, so many ticks sat over
the clamp). The clamp margin is a per-run quantity set by how evenly the server applies moves, not a property of the
scenario; `parkour.xp.clamp` (which requires unclamped − clamped ≥ 3, else INCONCLUSIVE) and `parkour.xp.sprint` carry
(b). (c) and (f) exactly. (d) and (e) exactly, plus the fall flake above. Mutations (g) and (h) were added (above) for
the walk and creative halves that pay nothing, which nothing had yet falsified.

**Commit 2, run 2 (session 79): the food diagnosis was WRONG.** Gate 1 green again, release SHA = commit 1. Grid ×21: 7
cells 10/10 and **14 INCONCLUSIVE on the new damage check** (`took 6.0 health, not the 7.0`), with food 17 and no
saturation. The Forge control hit it too, with mcMMO unhooked, so this is vanilla. Re-diagnosed from the bytecode
(attempt 3, from scratch): every scenario runs in PEACEFUL (`ScenarioContext.reset`), and `ServerPlayer.tick` heals 1 HP
every 20 ticks in peaceful **whatever the food**, gated only on `GameRules.NATURAL_HEALTH_REGENERATION`, which
`FoodData.tick` obeys too. Fix: the fall turns that rule off, and `reset()` turns it back on (vanilla's default) for every
scenario. Smoke on fabric + quilt 26.3: 6 falls, all 7 damage, PASS. Control ×4: fabric / quilt / neo 0/10 exit 0; forge
9 FAIL + the 1 INCONCLUSIVE (exit 1). Mutations: (e′) INCONCLUSIVE on the same read, so it is re-run on the fix. **(g)
as predicted:** `walk` red (its walk paid 46 Parkour); of the "possibly" list, `clamp` (75 vs 73.2: the deceleration
after the keys go up), `fall` (4201: the teleport tick over the landing block) and `sneak` (Parkour +52) went red;
`sprint` and `creative`'s survival half stayed inside 1. **(h) exactly:** `creative` red (+44 Parkour in creative), plus
the fall INCONCLUSIVE above.

**RESULT, commit 2 (run 3, session 79, 2026-11-10): ✅ 87.C7 done.** Gate 1: 12 builds exit 0, 0 failures (common 2063 /
2059 / 2059, fabric 54, neoforge 16, forge 21 per node), loader tests forced fresh 9/9. Release SHA = commit 1's
(`8a3fddd7` / `1494571a` / `8070afc8`; commit 2 is harness only), and again after the mutations. **Gate 15 `--only
parkour.,swimming.,flying.,stealth.` on all 21 cells: exit 0 ×21, 10/10 each (210 of 210).** Control on fabric / quilt /
neo / forge 26.3: exit 0 ×4, 0/10 each. **(e″) exactly:** `parkour.fall.xp` red at "fall again" (7 damage paid 4200,
expected 0). Every scenario is now shown able to fail by at least one mutation: sprint (b), walk (g), clamp (b, g),
creative (h), fall (e, g), swim (a, b), crouched (a, d), glide (a), sneak (f, g), no_input (c, f).
**Measured speeds (ruling 9; real b/s, at 19.9 – 20.4 TPS):** on the clean cells (half of them, e.g. fabric-26.3) sprint
5.65, walk 3.97, Speed II sprint 7.76, channel floor 1.70 – 1.73, sprint-swim 3.14 – 3.20, crouched in water 0.53, glide
(pitch 20°) 21.3 – 21.7, sneak 1.29. Against the references: **Land 5.61** (sprint ~1% over), **Water 3.16** (sprint-swim
at it; walking the floor pays at ~55% of it), **Air 30** (a 20° glide reaches ~72% of it), **Sneak 1.295** (at it). On
the other ~10 cells some windows read above vanilla's own maxima (walk to 5.23, sneak to 2.30, glide to 37.8, all at a
20.0 TPS average): moves delivered unevenly, not a faster player. The payment checks hold on them because mcMMO and the
restatement read the same positions. No retune made (ruling 9): the owner decides at the stop.

**NOT doing in 87.C7:** Second Wind and Smoke Bomb (87.D); Fleet Footed, Padfoot, Lead Lungs, Solar Wings, Snow Walker,
Roll's reduction, Graceful Roll, Dodge (87.E; Fleet Footed and Padfoot may change the speed here, which the per-tick
restatement absorbs); vehicles (one `isPassenger` check, unit-tested); the teleport guard (call 7); any retune
(ruling 9).

**Ruling 9 answered (owner, session 80, 2026-11-11): no retune.** The four reference speeds stay; experience.yml's
"starting estimates, should be MEASURED" comments are replaced with the measured numbers above (87.D1 commit 1, with
README / wiki lines that call the reference speeds estimates).

### 87.D — super abilities: measured (session 80, 2026-11-11, by reading the port and `legacy/`)

87.C7 was accepted ("continue", session 80).

| # | question | answer |
|---|---|---|
| D-M1 | how many abilities have behaviour | **11 of 16.** `EXPLOSIVE_SHOT`, `SUPER_SHOTGUN`, `TRIDENTS_SUPER_ABILITY`, `MACES_SUPER_ABILITY`, `SPEARS_SUPER_ABILITY` are referenced only by `SkillTools`' parent map (grep over `common/src/main`), have no `SubSkillType` (`PlaceholderSuperAbilityTest`), and legacy references them only in tests. The scenario table below promised them; it was written before this was measured |
| D-M2 | the ready → strike flow | right-click (`SuperAbilityListener` use-block / use-item forwards) → `processAbilityActivation`: refused when the skill is off (`SkillGating`), `Only_Activate_When_Sneaking` and not sneaking, `/mcability` off (`getAbilityUse`), **any** ability already on, or (not Axes / Woodcutting) on cooldown; else the tool readies and `ToolLowerTask` lowers it **4 s** later. The use-block arm also needs `Abilities.Enabled`, a block that `canActivateTools`, not a till, and the off-hand rule (`Offhand_Blocks_Readying`, ships false; sneaking or riding exempts). Strike (attack-block forward) → `checkAbilityActivation`: refused when the skill is off, already on, **below the unlock rank** (message), on cooldown; else on, stamped, tool lowered, `AbilityDisableTask` scheduled |
| D-M3 | duration | seconds = `min(2 + min(CapLevel, level) / IncreaseLevel, Max_Seconds.<ability>)`, `Max_Seconds` 0 = uncapped (`calculateAbilityActivationTicks` + `PerksUtils.handleActivationPerks`; advanced.yml RetroMode IncreaseLevel 50, CapLevel **1000**; 500 is only the code's fallback when the key is missing, corrected in 87.D3). Cooldown + deactivation are wall-clock stamps (87.A M5) |
| D-M4 | Giga Drill Breaker | the break runs `awardBlockXp` + `awardExcavationTreasures` **twice more** (3× XP and 3 independent treasure rolls), Efficiency = `EnchantBuff` on the shovel while on (as Super Breaker), and the shovel takes `Durability_Loss` extra per break |
| D-M5 | Tree Feller | breaking a log with it on walks the tree (`TreeFellerTraversal`, cap `Tree_Feller_Threshold` = blocks incl. leaves, unit-tested); a player-placed log or leaf is excluded (classified OTHER: not felled, not walked through); each felled log drops its stacks + Harvest Lumber rounds, XP per log (`processTreeFellerXPGains`, minus 5 per log when `isTreeFellerXPReduced`); leaves drop loot 24% of the time; the axe takes logs × `Durability_Loss`, and an axe that cannot take it **splinters**: the fell aborts (the durability is still spent). 🔴 **Legacy then deals random damage `nextInt((int)(health − 1))`; the port deals none** (`TreeFellerProcessor` PORT note; the wiki does not say). ⚠️ Legacy's draw throws for 1 ≤ health < 2 (`nextInt(0)`) |
| D-M6 | the threshold cache | `WoodcuttingManager` copies `Tree_Feller_Threshold` at construction. **Not stale in play:** configs and the settings overlay load once per world session (`ConfigBootstrap.loadAll` at server start, `SettingsOverlay` javadoc) and managers are built at join, after. So gate 15 cannot vary it without rebuilding the manager: the cap stays unit-tested (`TreeFellerTraversalTest#thresholdStopsRunawayPropagation`) |
| D-M7 | Green Terra | ready a hoe (not on a tillable block: GitHub #1), strike a block `affectedByGreenTerra` or `canMakeMossy` → on, **and the same strike converts it** (cobblestone → mossy, …) for one `wheat_seeds` from the inventory (none: no conversion, a message). While on: Herbalism bonus drops are 2 extra rounds (triple), Green Thumb replant always succeeds |
| D-M8 | Berserk's block half | bare-fisted ready (use-block with an empty hand: the client sends no use-item packet for an empty hand), strike dirt / gravel / sand / snow / glass → on, and that strike insta-breaks it (`destroyBlock`, so a normal break with drops); later strikes insta-break too. Block Cracker (bricks crack) is a sub-skill: 87.E. Berserk's damage is 87.D2 |

**Rulings (owner, session 80, asked before the first edit with a recommendation):**
11. **Ruling 9: no retune** (as recommended). Above.
12. **The five placeholder abilities get designed and implemented** (not the recommendation, which was "assert inert").
    New gameplay, so **not inside §87**: a new §88.E, Tier 2, its own design stop. 87.D tests the 11 that have behaviour.
13. **Tree Feller's splinter deals legacy's damage** (as recommended): random, never lethal. Ships in 87.D1 commit 1.

**My calls (the split):** 87.D is three stops, each like an 87.C stop (rolls pinned, a twin per effect, the control,
mutations seen red, gate 15 `--only` on 21 cells):

| stop | abilities | why grouped |
|---|---|---|
| **87.D1** | the shared ready / strike / duration / cooldown machinery, Giga Drill Breaker, Tree Feller (+ splinter fix), Green Terra, Berserk's block half | block strikes; one listener (`SuperAbilityListener`) |
| 87.D2 | Serrated Strikes, Skull Splitter, Berserk's damage | combat: a readied weapon, a hit, a second mob in range |
| 87.D3 | Blast Mining, Second Wind (land / water / air), Smoke Bomb, Herdsman's Call | detonator + the three item-triggered abilities. ⚠️ Caveat found in D1: wiki Super-Abilities' Second Wind table says "Parkour 250", Movement-Skills.md:104 says #17.4 moved it to 50: measure skillranks.yml, fix the stale one |

### 87.D1 — plan, file by file

**Commit 1 (ships): ruling 13 + ruling 11's comments.**

| file | change |
|---|---|
| `common/.../platform/skills/TreeFellerProcessor.java` | on a splinter, after the message: `CombatUtils.dealSplinterDamage(breaker)`; the PORT note goes |
| `common/.../platform/CombatUtils.java` | `splinterDamage(health, IntUnaryOperator draw)` (MC-free: 0 when `(int)(health − 1) < 1`, else `draw(n)` with n = `(int)(health − 1)`), and `dealSplinterDamage(ServerPlayer)`: generic damage under `IN_MCMMO_DAMAGE` (legacy's no-attacker `safeDealDamage` marked its damage as mcMMO's own, so mcMMO's listeners skip it: no Unarmored XP, no Roll / Dodge). Logs the amount at debug |
| `common/src/test/.../CombatUtilsSplinterTest.java` (new) | the draw's bound is `(int)(health − 1)`; never lethal over every health 1 – 40 in 0.5 steps (worst draw); 0 below 2 health (legacy's throw, guarded); a draw outside the bound is refused |
| `common/src/main/resources/experience.yml` | the Land / Water / Air and Stealth reference-speed comments: measured numbers (87.C7) replace "estimates, should be MEASURED" |
| README + `wiki/` | caveat pass: *splinter* (Woodcutting / Super-Abilities pages say the damage), *reference speeds … estimates* (README:435, Home.md:50, Building-from-Source.md:126), and `Tree_Feller_Threshold` = blocks incl. leaves |

**Commit 2 (harness only): 15 scenarios, registry 86 → 101** (the list below named 16; `skill_disabled` dropped).

| file | change |
|---|---|
| `.../scenario/Abilities.java` (new) | ready / strike / wait-for-end helpers for any `SuperAbilityType`; the duration restatement (D-M3) from advanced.yml + config.yml; `ConfigOverrides` (in-memory set of a loaded YAML key through `ConfigLoaderProbeAccessor`, every one restored by `reset()`) |
| `.../scenario/AbilityScenarios.java` (new) | the scenarios below |
| `Actions.java` | `strike(...)`: START_DESTROY_BLOCK only (an insta-break needs no STOP); `command(...)`: a real chat-command packet (`/mcability`) |
| `ScenarioContext.reset()` | restore every config override; `/mcability` back on |
| `ScenarioRegistry` + `ScenarioRegistryTest` | 86 → 101 |

**Scenarios (survival, rolls OFF unless named, a level that holds the ability, each skill but the one under test must not
move):**
- `abilities.duration`: Giga Drill Breaker at its unlock level and at unlock + 2 × IncreaseLevel: the stamped length =
  D-M3's seconds, and it really ends within 1 s of the stamp; with `Max_Seconds.Giga_Drill_Breaker` set below the
  formula, the length is the cap.
- `abilities.rank_locked`: Excavation one level below the unlock: the shovel readies (legacy: no rank gate on readying),
  the strike activates nothing; at the unlock it does (positive half).
- `abilities.tool_lowers`: a readied shovel with no strike is lowered after 4 s (80 ticks ± 5), and a strike then
  activates nothing; readied again and struck at once: on.
- `abilities.one_at_a_time`: Giga Drill Breaker on, a pickaxe in hand: right-click readies nothing; after it ends and the
  stamp moves: readies.
- `abilities.mcability`: `/mcability` from the client: right-click readies nothing; `/mcability` again: readies.
- `abilities.sneak_only`: `Only_Activate_When_Sneaking` on: an upright right-click readies nothing; with Shift held:
  readies.
- `abilities.offhand`: a torch in the off hand readies (ships false); `Offhand_Blocks_Readying` on: refused; on + Shift:
  readies (the exemption).
- `abilities.globally_off`: `Abilities.Enabled` false: readies nothing; true: readies.
- ~~`abilities.skill_disabled`~~ **dropped while writing it (my call):** `CoreSkillsConfig` copies the disabled set at
  load, so a skill cannot be switched off mid-world (correct in play: per world session, which gate 14's world 2 proves);
  the two gates are unit-tested (`SkillGatingTest#aDisabledSkillReadiesNoTool`, `#aDisabledSkillCannotActivateItsSuperAbility`).
- `excavation.giga_drill`: shovel readied on sand, strike-break sand: on; that break paid 3 × one break's Excavation XP
  (measured by a break before the ready); Efficiency = `EnchantBuff` while on, gone after; the shovel lost 1 +
  `Durability_Loss`; cooldown refuses, moved stamp readies.
- `excavation.giga_drill.treasures`: rolls ON at a level every sand treasure allows: treasures from one break under Giga
  Drill Breaker = 3 × one break without it.
- `woodcutting.tree_feller`: a 5-log oak + crown built by the server; axe readied on the grass, strike-break the bottom
  log: 5 oak logs on the ground, no log or leaf left, Woodcutting XP = the first log's + Σ `processTreeFellerXPGains`
  restated from experience.yml, the axe lost 1 + 4 × `Durability_Loss`.
- `woodcutting.tree_feller.player_placed`: 3 server logs + 1 log the player placed by a real packet on top: the placed
  log stands, the logs below it fell.
- `woodcutting.tree_feller.splinter`: an axe with less durability left than the fell needs, regeneration off: the fell
  aborts (the logs stand), the axe's durability was spent, the player alive with damage in `[0, (int)(h − 1) − 1]`;
  three trees in one activation, at least one splinter dealt damage (all-zero = (1/19)³; INCONCLUSIVE, not FAIL).
- `herbalism.green_terra`: a hoe readied on cobblestone, one wheat seed: the strike turns Green Terra on and that
  cobblestone mossy, the seed gone; a second cobblestone with no seed stays; mature wheat broken with rolls ON drops 3
  wheat (1 + 2 rounds), with rolls OFF 1 wheat and the crop replanted (Green Thumb's bypass).
- `unarmed.berserk.blocks`: an empty hand readied on dirt, one strike (no STOP): Berserk on, the dirt gone at once and
  dropped; glass: shattered at once; stone: still there.

**Proof:** commit 1: unit (the new test, mutations: bound +1, the `< 2` guard removed, the damage call removed, each red);
gate 1 (12 builds, fresh XML); gates 3 + 14 on 26.3 ×4 (the release jar changed). Commit 2: gate 1 with the loader tests
forced fresh; release SHA = commit 1's; gate 15 `--only abilities.,excavation.giga_drill,woodcutting.tree_feller,
herbalism.green_terra,unarmed.berserk` ×21 exit 0; the control ×4, every scenario FAIL / INCONCLUSIVE.
**Mutations, my call: batched** by disjoint predictions (one build + one fabric-26.3 run per batch; a batch whose run
aborts is split and re-run): **B1** (a) Giga Drill's two bonus rounds removed → `giga_drill`, `giga_drill.treasures`;
(b) the placed-block exclusion removed → `tree_feller.player_placed`; (c) the Green Terra seed check skipped →
`green_terra`; (d) Berserk's insta-break removed → `berserk.blocks`; (o) Tree Feller's durability cost removed →
`tree_feller` (axe) and `splinter` (never splinters) (moved here from B4 before any run, so B4's predictions stay
disjoint). **B2** (e) the sneak-only read ignored →
`sneak_only`; (f) `ToolLowerTask` 4 s → 40 s → `tool_lowers`; (g) the rank gate removed → `rank_locked`; (h) the
any-ability-on loop removed → `one_at_a_time`. **B3** (i) `getAbilityUse` ignored → `mcability`; (j) the
`Abilities.Enabled` gate removed from use-block → `globally_off`; (k) the off-hand sneak exemption removed → `offhand`;
(p, added after run 1, before it ran) `AbilityDisableTask`'s delay + 20 ticks, the stored deactivation untouched →
`duration` (only the tick bracket can see it: (m) moves the stamp too, and the stamp check catches (m) first).
**B4** (m) the duration's `2 +` → `3 +` → `duration`;
(n) the splinter damage call removed → `splinter` (INCONCLUSIVE "all three drew 0" predicted). Predictions are written
here before any runs; a scenario red in a batch it was not predicted for is investigated, never waved through.

**Run 1 (session 80, 2026-11-11): two harness defects, found by B1's three unpredicted reds.** Gate 1 green, grid ×21
exit 0, control ×4 every scenario FAIL; B3 / B4 red exactly as predicted (B4 (n) INCONCLUSIVE as predicted). B2 was
**not**: `offhand`, predicted under (f), PASSED (first read as "as predicted": wrong, caught in run 2). B1 was red on its
7 predicted **and** on `abilities.duration`, `rank_locked`, `tool_lowers`, none of which its edits touch.
(1) `duration` measured the length as the difference of two **client-paced polls** (`ServerStep` posts once per client
tick): every run on record read 57 – 58 ticks for 60, 97 – 98 for 100 (108 samples), a −2/−3 bias against a ±3
tolerance, and B1's run, scenario 1 straight after the world join, read 56. A latent flake, not a B1 effect. Fixed: the
true length is bracketed, activation in [tick before the strike, first poll on], end in (last poll on, first poll off],
±1 tick; FAIL only when the restated length is outside, INCONCLUSIVE when the bracket is wider than 10 ticks (a 20-tick
error could hide inside it). Measured: 56 .. 62 around 60, 96 .. 102 around 100. (2) A FAILed scenario never reaches its
`settle()`, and the scenario context (where the last ready's tick lived) is rebuilt per scenario, so its live
`ToolLowerTask` lowered the **next** scenario's tool 19 ticks early, and its disable task could end the next ability
early: one FAIL cascaded into two. `reset()` cannot cancel a scheduled task. Fixed: the ready tick is a static horizon,
and the runner's first step for **every** scenario waits until no ability is on, no tool is ready and the horizon is
past (INCONCLUSIVE past 1200 ticks). Because that step runs before all 101 scenarios, run 2 adds the full registry on
fabric-26.3 once.

**Run 2 (session 80): green, and it exposed run 1's B2 miss; the horizon fix was itself unsound.** Gate 1 green, grid
×21 exit 0, **full registry 101/101 on fabric-26.3**, control ×4 every scenario FAIL; B1 exactly its 7, B3 exactly its 4
with (p) caught by the bracket alone ("lasted 74 .. 82 server ticks, which cannot be 60"), B4 as predicted, B2 its 5
**including `offhand`**. Run 1's B2 timeline explains the miss: under (f) (40 s lower) `duration`'s three readies were
each consumed by a strike, so settle saw no tool ready and the restated 85-tick horizon past, while three 40 s lower
tasks were still scheduled; one fired inside `offhand`'s 120-tick wait and lowered its shovel: a **false PASS**. The
horizon restates the delay the mutation changes, so it could not see it; run 2's red was timing luck. Fixed: settle and
the runner's quiet step wait until no `ToolLowerTask` / `AbilityDisableTask` is left in mcMMO's `TickScheduler` (two
probe-only accessors, `TickSchedulerProbeAccessor` + `TickSchedulerEntryProbeAccessor`; the release jar is untouched),
and `tool_lowers` now (1) requires the probe to see the task its ready scheduled, so a settle can never be vacuous, and
(2) judges the 4 s in the same bracket (`Abilities.within`), not a −5 / +2 poll difference. Harness mutation **(q)**:
`abilityTasks()` returns 0 → predicted `tool_lowers` INCONCLUSIVE. Run 3 = run 2 + (q).

**RESULT, commit 2 = run 3 (session 80, 2026-11-11):** gate 1: 12 builds exit 0, 0 failures (common 2067 / 2063 /
2063), loader tests forced fresh ×9 exit 0. Release SHA = commit 1's (`2543ec19` / `c8f9aebf` / `8414afd3`) before and
after the mutations: the harness never reaches the release jar. Gate 15 `--only abilities.,excavation.giga_drill,
woodcutting.tree_feller,herbalism.green_terra,unarmed.berserk`: **exit 0 ×21, 15/15 on every cell**. **Full registry
101/101 on fabric-26.3** (the quiet step runs before every scenario). Control ×4: every scenario FAIL (15/15 ×4).
Mutations on fabric-26.3, each red exactly as predicted and nowhere else: B1 7 (`giga_drill`, `giga_drill.treasures`,
`tree_feller`, `tree_feller.player_placed`, `splinter`, `green_terra`, `berserk.blocks`); B2 5 (`rank_locked`,
`tool_lowers`, `one_at_a_time`, `sneak_only`, `offhand`); B3 4 (`duration` by the bracket alone: "lasted 74 .. 83 server
ticks, which cannot be 60", `mcability`, `offhand`, `globally_off`); B4 `duration` (the stamp) + `splinter`
INCONCLUSIVE "all three drew 0 [0, 0, 0]"; (q) `tool_lowers` INCONCLUSIVE "a ready scheduled no ToolLowerTask the probe
can see". Sources restored byte-exact (cmp) after every batch. (q) also read `duration` INCONCLUSIVE: its first
bracket was 52 .. 63, 11 wide, over the then-limit 10, the first activation after the world join (client stall; (q)
does not touch that path). Every bracket on record: 5 – 9 wide, that one 11. `MAX_BRACKET_TICKS` 10 → 15 (any error
over 0.75 s still falls outside; it only narrows the INCONCLUSIVE branch, so no recorded PASS / FAIL changes); after it,
smoke 15/15 on fabric-26.3 and the probe jars of every node and loader compile. Measured: 3 s = 55 .. 62, 5 s = 96 ..
102, 4 s = 76 .. 82, the 4 s lower 76 .. 82; splinter damage e.g. [13, 1, 0], [14, 2, 2].

**RESULT, commit 1 (rulings 11 + 13; session 80, 2026-11-11):** unit: `SplinterDamageTest` 4/4; mutations: the bound
+1 → 3 red (`theDrawIsAskedForLegacysBound`, `neverLethalAtAnyHealth`, `noDamageAndNoDrawBelowTwoHealth`), the `< 1`
guard removed → `noDamageAndNoDrawBelowTwoHealth`, the refusal removed → `aDrawOutsideTheBoundIsRefused`; source
restored byte-exact. (The plan's third unit mutation, the damage call removed, is not visible to a unit test: it is
B4 (n) in gate 15.) Gate 1: 12 builds exit 0, 0 failures, fresh XML (common 2067 / 2063 / 2063 = C7's + 4). Release SHA
`2543ec19` / `c8f9aebf` / `8414afd3`. Gates 3 + 14 on fabric / quilt / neo / forge 26.3: self-tests exit 0, **exit 0 ×8**.
The in-game proof of the damage is gate 15's `woodcutting.tree_feller.splinter` (commit 2).

**NOT doing in 87.D1:** Block Cracker, Leaf Blower, Harvest Lumber's rate, Knock on Wood, Green Thumb's rank rate
(87.E); the threshold in game (D-M6); Super Breaker again (87.B); the five placeholders (§88.E); Tree Feller's sound.

### 87.D2 — Serrated Strikes, Skull Splitter, Berserk's damage: measured (session 81, 2026-11-11, by reading the port, `legacy/` and the 26.1 / 26.3 jars)

87.D1 was accepted ("continue", session 81).

| # | question | answer |
|---|---|---|
| D2-M1 | the combat activation | a readied sword / axe / empty hand plus a melee hit on a living creature → `EntityDamageListener#maybeActivateSuperAbility` → `checkAbilityActivation` (the D1 gates), **before** the damage bonus, so the activating hit is itself buffed and itself cleaves (legacy's order). The ready is D1's: `readyToolSkills` on a use-block, which readies Swords and Unarmed too |
| D2-M2 | the AoE (`CombatUtils#applyAbilityAoE`) | every other `LivingEntity` whose box touches the struck one's box inflated by **2.5**, up to `weaponTier(main hand)` of them, each takes `max(damage, 1)` through `safeDealDamage` (a player-attack source under `IN_MCMMO_DAMAGE`: no mcMMO bonus, **no XP**). Never the player, never the player's own pet (`shouldBeAffected`). Swords' AoE also rolls Rupture on each one struck. `damage` = the **unboosted** post-armor hit (`amount`, before Stab / Axe Mastery / crits) ÷ `SerratedStrikes.DamageModifier` (4.0); Skull Splitter ÷ `SkullSplitter.DamageModifier` (2.0) × the swing's charge. Both match legacy 2.2.050 line for line |
| D2-M3 | how many it strikes | `weaponTier`: wood 1, stone 2, iron 3, gold 1, diamond 4, netherite 5, **anything else 0**. 🔴 **Copper is "anything else"**: a copper sword's or axe's AoE strikes nobody. Legacy 2.2.050's `CombatUtils#getTier` has the same gap (copper tools came after it was written; `MaterialMapStore` does list copper tools, and Repair / Salvage tier them). Vanilla `ToolMaterial.COPPER` (26.1 + 26.3 `javap -c`): durability 190 (stone 131, iron 250), speed 5.0, **damage bonus 1.0 = stone's**. `weaponTier` is the only tool ladder in the port without a copper arm |
| D2-M4 | Berserk's damage | `MeleeDamageBonus` Unarmed arm: `boosted = amount + SteelArm × s`, then `boosted += ((boosted × 1.5) × s − boosted) × s` (charge `s` applied twice: legacy's, preserved), Limit Break after (off by default: `canApplyLimitBreakPVE`). At a full charge: ×1.5 of the fist's damage plus Steel Arm |
| D2-M5 | vanilla's sweep | a full-charge sword hit on the ground also sweeps creatures inside the struck box inflated (1.0, 0.25, 1.0). A creature 1.0 – 2.5 blocks from the struck one's box is in the AoE and out of the sweep; the scenarios place them there, so a sweep can never be read as the AoE |

**Ruling (owner, session 81, asked before the first edit with a recommendation):**
14. **Copper = 2, stone's tier** (as recommended). Ships in 87.D2 commit 1.

**My calls:** one stop (87.D2), two commits, as D1. The ladder moves into `MaterialMapStore` (MC-free, beside the material
lists it reads), so the unit test sees every material list, and a future tool material with no tier fails a test.

### 87.D2 — plan, file by file

**Commit 1 (ships): ruling 14.**

| file | change |
|---|---|
| `common/.../util/MaterialMapStore.java` | `getWeaponTier(id)`: legacy's ladder + copper 2, 0 for anything else; a package-private `weaponIds()` (the sword + axe lists), for the test |
| `common/.../platform/CombatUtils.java` | `weaponTier` delegates to it; javadoc says copper and why |
| `common/src/test/.../util/MaterialMapStoreTest.java` | the ladder per material for sword and axe; copper = stone; every id in the sword and axe lists has a tier above 0 (the guard that would have caught copper); an unknown id is 0 |
| `wiki/Super-Abilities.md` (+ README if it says it) | the AoE: radius, damage ÷ 4 / ÷ 2, how many per material (copper included), never you or your own pets, no XP for the cleaved |

**Commit 2 (harness only): 5 scenarios, registry 101 → 106, new `CombatAbilityScenarios.java`.** Every creature: no AI,
armour attribute 0 (so a hit's damage is the attack's), 100 health (nothing dies: no Hunter), fire resistance. Rolls OFF
unless named. The expected cleave damage is restated from the player's `ATTACK_DAMAGE` attribute (vanilla's figure for a
full-charge, non-crit hit on an unarmoured target) and advanced.yml's modifier.
- `swords.serrated_strikes`: a netherite sword, a struck zombie, three zombies and the player's own wolf around it (D2-M5
  spacing). (1) No ready: the swing cleaves nobody, Swords pays only the struck zombie's legacy figure. (2) Readied on
  the floor, the same swing: Serrated Strikes on, each of the three lost exactly `max(attack ÷ 4, 1)`, the wolf and the
  player untouched, Swords paid only the struck zombie's figure, no Rupture on any (rolls OFF). (3) Ended, cooldown
  moved, rolls ON: readied again, swing: each of the three carries a Rupture, the wolf none.
- `axes.skull_splitter`: the same (1) + (2) with a netherite axe, ÷ 2; Woodcutting does not move.
- `swords.serrated_strikes.tiers` / `axes.skull_splitter.tiers`: every sword / axe this Minecraft tags (`ItemTags`),
  one activation each, a struck zombie with seven around it: exactly the restated count are struck (wood / gold 1,
  stone / copper 2, iron 3, diamond 4, netherite 5); a tagged material with no restated count is a FAIL (a new material
  must be ruled, not defaulted).
- `unarmed.berserk.damage`: bare-fisted at Berserk's unlock. (1) Not readied: a punch loses `d0`. (2) Readied on the
  floor, a punch: Berserk on, that punch lost `1.5 × d0` (Limit Break off is required). (3) After it ends: `d0` again.
  Unarmed pays legacy's figure for what each punch took.

**Proof:** commit 1: unit (mutations: the copper arm removed → red; stone ↔ iron swapped → red); gate 1 (12 builds);
gates 3 + 14 on 26.3 ×4 (the release jar changed). Commit 2: gate 1, loader tests forced fresh; release SHA = commit 1's;
gate 15 `--only swords.serrated_strikes,axes.skull_splitter,unarmed.berserk.damage` ×21 exit 0; control ×4, every scenario
FAIL / INCONCLUSIVE. **Mutations, batched by disjoint predictions, written before any run:** **B1** (a) copper's arm
removed → both `.tiers`; (b) Serrated Strikes' modifier read → `/ 2.0` → `swords.serrated_strikes`; (c) Skull Splitter's
`× attack strength` → `× 0.5` → `axes.skull_splitter`; (d) Berserk 1.5 → 2.0 → `unarmed.berserk.damage`. **B2** (e) the
own-pet arm of `shouldBeAffected` removed → `swords.serrated_strikes`, `axes.skull_splitter` (the wolf struck); (f) wood
1 → 2 → both `.tiers`. **B3** (g) `maybeActivateSuperAbility`'s call removed → all five. **B4** (h) the Rupture roll in
the AoE removed → `swords.serrated_strikes`.

**RESULT, commit 1 (ruling 14; session 81, 2026-11-11):** unit: `MaterialMapStoreTest` 13/13 (3 new); mutations:
copper's arm removed → `weaponTierLadderPerMaterial` + `everySwordAndAxeHasAWeaponTier` red, stone ↔ iron →
`weaponTierLadderPerMaterial` red; source restored byte-exact (cmp). Gate 1: 12 builds exit 0, 0 failures, fresh XML
(common 2070 / 2066 / 2066 = D1's + 3). Release SHA `36e7fa58` / `cf643c91` / `da4a9310`. Gates 3 + 14 on fabric /
quilt / neo / forge 26.3: self-tests exit 0, **exit 0 ×8** (probe PASS 11 each, as D1). The in-game proof of the copper
count is gate 15's `.tiers` scenarios (commit 2).

**Run 1 of commit 2 (session 81) found two things in my own proof, before any commit.** (1) **The batches were not
disjoint.** (b) and (c) change the cleave every material deals, so B1's `.tiers` went red on **wooden**, the first
material, and (a) was never what failed: B1 did not prove that gate 15 sees the copper count. (2) **A red material
poisoned the rest.** A material's sequence that fails never reaches its `cooldownPassed`, so every later material
read "ready did not ready the SWORD" and went unmeasured (B1, B2: "7 of 7 failed", six of them on the ready). Fix:
each material starts from `fresh(ctx)` (no ability, no readied tool, no cooldown, as `ScenarioContext#reset`).
**Re-run, predicted before it ran:** gate 1 (12 builds, the probe jars fresh); `.tiers` ×21 exit 0 and the control ×4
every scenario FAIL; **B1a** (a) alone → `swords.serrated_strikes.tiers` and `axes.skull_splitter.tiers` red with
**1 of 7** failed in each, the copper one, on its count (struck 0, not 2); the other three pass. **B1b** (b) alone →
`swords.serrated_strikes` red, and `swords.serrated_strikes.tiers` red with **7 of 7** failed **each on its cleave**
(none on the ready); the axe two and Berserk pass.

**RESULT, commit 2 (session 81, 2026-11-11): ✅ 87.D2 done.** Run 1 (harness without `fresh`): gate 1 12 builds exit 0,
0 failures, loader tests forced fresh (common 2070 / 2066 / 2066); release SHA = commit 1's; gate 15 `--only` the five
×21 **exit 0, 5/5 each**; control ×4 every scenario FAIL; B1 red ×5, B2 red ×4 (Berserk passes: the wolf struck,
wood struck 2 not 1), B3 red ×5 ("the readied swing did not turn … on"), B4 red ×1 (0 of 3 bleed); each as predicted,
with B1's `.tiers` reds not attributable to (a) (above). Re-run (with `fresh`): gate 1 12 builds exit 0, 0 failures,
probe jars 9 fresh; release SHA = commit 1's; `.tiers` ×21 **exit 0, 2/2 each**; control ×4 both FAIL; **B1a** red on
the two `.tiers` only, **1 of 7** each, copper, "struck 0 of the 7 … not 2"; **B1b** red on `swords.serrated_strikes`
(4.0 not 2.0) and `.tiers` **7 of 7, each on its cleave** (wooden 2.0 not 1.0 … netherite 4.0 not 2.0, the struck counts
1/2/2/1/3/4/5 = the ladder); every mutation restored byte-exact (cmp); release SHA = commit 1's after the mutations.

**NOT doing in 87.D2:** Rupture's bleed numbers, Counter Attack, Stab, Steel Arm, crits, Greater Impact, Armor Impact,
Limit Break (87.E); a partial-charge swing (Berserk's double charge scaling and Skull Splitter's charge are
unit-tested, `UnarmedManagerTest`, `MeleeDamageBonusTest`, `AxesManagerTest`; a timed partial swing would be a flake); the AoE on armour stands; the post-armor
seam (`TUNING`, CONVERSION_TODO §F).

### 87.D3 — Blast Mining, Second Wind, Smoke Bomb, Herdsman's Call: measured (session 82, 2026-11-11, by reading the port and the NeoForge 26.2 patched source)

87.D2 was accepted ("continue", session 82).

| # | question | answer |
|---|---|---|
| D3-M1 | Blast Mining's trigger | `SuperAbilityListener#onUseItem` → `canDetonate()` (Blast Mining rank 1 = Mining **100** RetroMode, **sneaking**, a pickaxe or `Detonator_Item` in the main hand) → `BlastMiningListener#remoteDetonation`: cooldown first (`Skills.TooTired`, upstream's order), then `player.pick(100)` must hit a TNT block; a `PrimedTnt` with **fuse 0** is spawned there, tagged `mcmmo:tracked_tnt` = the player's UUID in `MetadataStore` (the vanilla owner is NOT the test: a hand-lit TNT has one too), the TNT block set to air, cooldown stamped (`Cooldowns.Blast_Mining` 60 s; no duration, no ability mode). Within reach the client sends use-ON the TNT instead, which `onUseBlock` refuses while `canDetonate()` (legacy's "don't light it at your feet"), so a scenario detonates from outside reach |
| D3-M2 | Blast Mining's payout | `ExplosionDropsMixin` (HEAD of `ServerExplosion#interactWithBlocks`) → `processBlastDrops`, only for a tracked TNT whose detonator is online and has the sub-skill. Per destroyed block: a player-placed one is skipped (no XP, no drop; flag cleared); spawner / budding amethyst / infested skipped; an **ore** (Mining XP ≠ 0 and `BlockUtils.isOre`) adds its experience.yml XP and drops its pickaxe loot once per `rollOreDropRounds(min(1/r × (1 + OreBonus), 3))` round (+ `DropMultiplier − 1` extra copies on a coin flip); anything else drops **its own block** on a flat 10 % roll (`rollDebrisDrop`). Vanilla's drops are suppressed (the drop-collector `@ModifyArg`). XP is paid once, `PVE`, whatever the rolls. Every roll draws through `RollDraw` (the harness's pin). At rank 1 with rolls ON: `oreYield` < 1, so exactly **1 round** and **0 extras** (`DropMultiplier` rank 1 = 1): each destroyed ore drops its loot once, each destroyed stone drops one stone; rolls OFF: **nothing drops** |
| D3-M3 | Second Wind | `SecondWindListener` on the use-item forward with `Second_Wind_Item` (`FEATHER`): refused without touching the cooldown when already on, `/mcability` off, **not moving** (`classifyMedium` null: standing, walking, sneaking, riding → `NotMoving`), on cooldown (`TooTired`), or the medium's own skill below **50** (`Locked`; one rank per skill since #17.4). Else on, stamped, `AbilityDisableTask` after the length (D-M3, scaled on the medium's skill). Bodies: **land** (sprinting) Dart: the player lunges along the look vector (`DartKnockback` 1.5), every living thing in the path box (6 blocks, ±1.5) takes `DartDamage` **6.0** as a player attack plus knockback; **water** Aquaman: Strength + Regeneration at `AquamanAmplifier` 1, Night Vision + Dolphin's Grace; **air** (gliding) Limitless: velocity += look × `LimitlessBoost` 1.2 + (0, 0.5, 0), sent to the client explicitly (`ClientboundSetEntityMotionPacket`). A feather is `OTHER` to `classifyMainHand` (`Unarmed_Items_As_Unarmed` ships false), so the Dart's hits pay no combat XP and get no bonus |
| D3-M4 | 🔴 **Aquaman's effects last 3 ticks** | `durationTicks(…)` returns `calculateAbilityActivationTicks`, which is **seconds** (D-M3; the core path multiplies it by 1000 for the stamp and by 20 for the task, as Second Wind's own stamp and task do). `computeSecondWind(medium, seconds)` stores it as `durationTicks`, and `aquaman` hands it to `MobEffectInstance` as **ticks**: at Swimming 50 the buffs last 3 ticks of a 3 s ability, at 1000 22 ticks of 22 s. `MovementTravelTest` feeds `computeSecondWind` 100 directly and `SecondWindListenerTest` mocks the length, so neither sees the units. Dart and Limitless are instant and unaffected |
| D3-M5 | Smoke Bomb | `SmokeBombListener`, `Smoke_Bomb_Item` (`GUNPOWDER`, not consumed): silent refusal below Stealth **1000** (`canSmokeBomb`), `TooTired` on cooldown; else on, and **Invisibility** for `max(seconds × 20, SmokeBomb.DurationTicks 100)` ticks, amplifier 0, no particles, icon shown; the ability's stamp and disable task use the **same** tick count (so the two end together). At 1000: 22 s → **440** ticks (CapLevel 1000) |
| D3-M6 | Herdsman's Call | `HerdsmansCallListener`, `Herdsmans_Call_Item` (`GOAT_HORN`, not consumed; vanilla still toots): silent refusal below Husbandry **100**, `TooTired` on cooldown; else on for `max(seconds × 20, HerdsmansCall.DurationTicks 200)` (at 100: 4 s = 80 → **200**). While on, three effects read `getAbilityMode`: (1) every harvest skips `harvestCooldownElapsed` **without stamping** (so after the call the animal's old cooldown, default 300 s, still runs); (2) `rollBonusHarvestDrop` always wins (each shear / brush drop spawned twice; Bountiful Harvest's own rank not required); (3) each tick, every `Animal` within `Radius` 16 of the player whose navigation is done is sent `moveTo(player, 1.25)` (`PlayerMovementTracker#callTheHerd`) |
| D3-M7 | ⚠️ the horn's vanilla cooldown | a goat horn puts itself on a 140-tick item cooldown. NeoForge 26.2.0.93's patched `ServerPlayerGameMode#useItem` returns PASS on an item cooldown **before** `CommonHooks.onItemRightClick` (the use-item forward), so a second horn press inside 7 s reaches no mcMMO listener there. Herdsman's Call's own cooldown is 240 s, so no player sees it; a scenario that presses twice must clear the item cooldown first (setup, not judged) |
| D3-M8 | the caveat (D1) | `skillranks.yml`: Parkour / Swimming / Flying `SecondWind` RetroMode **50** (Standard 5). `Movement-Skills.md` says 50 (#17.4) and is right; **`wiki/Super-Abilities.md`'s Second Wind table says 250 ×3 and is stale** |

**Ruling (owner, session 82, asked before the first edit with a recommendation):**
15. **Aquaman's buffs last the ability's full length** (seconds × 20), as recommended. Ships in 87.D3 commit 1.

**My calls:** one stop, two commits, as D1 / D2. Bigger Bombs' radius and Demolitions Expertise' self-damage cut are
sub-skills riding their own mixin / damage path: **87.E** (first tier, mixin-driven). Blast Mining's higher-rank extras
(more rounds, `DropMultiplier`) stay unit-tested (`MiningManagerTest`); gate 15 pins rank 1's exact counts.

### 87.D3 — plan, file by file

**Commit 1 (ships): ruling 15 + the caveat.**

| file | change |
|---|---|
| `common/.../mc/listeners/SecondWindListener.java` | `durationTicks` → `durationSeconds` (it is seconds; the name was the bug's cover); `activate` passes `seconds × TICK_CONVERSION_FACTOR` to `computeSecondWind`, stamps `seconds × 1000` ms and schedules the task at `seconds × 20` ticks (unchanged numbers); javadoc says why |
| `common/src/test/.../mc/listeners/SecondWindListenerTest.java` | the renamed method; a new test that the resolved Aquaman result's `durationTicks` is the length in seconds × 20 (through a package-private `resolve(mmoPlayer, medium)` that `activate` uses, so the test reads what the effect gets) |
| `wiki/Super-Abilities.md` | Second Wind unlocks: 250 → **50** ×3 (D3-M8), and the water body's buffs last the ability's length |
| `wiki/Movement-Skills.md`, `wiki/Stealth.md`, README | the caveat pass found two more stale claims, fixed here: the gliding body is an **instant** impulse (look × 1.2 + lift), not "a 1.2× burst for the ability's duration" (Movement-Skills, Super-Abilities, README); Smoke Bomb lasts the ability's length, **22 s** at its unlock (Stealth 1000; the commit said 12 s from the code's fallback CapLevel 500, corrected by a follow-up commit after gate 15 measured 440 ticks), not "100 ticks (5 s)", which is only the floor (Super-Abilities, Stealth, README) |

**Commit 2 (harness only): 6 scenarios, registry 106 → 112, new `ItemAbilityScenarios.java`.** Survival, rolls OFF
unless named, every skill but the one under test must not move (Parkour also pays the sprint in `parkour.second_wind`,
so it is excluded there and its XP is not judged). Each item press is a real use-item packet (`Ranged.holdUse`), and its
`useItem` forward must move or the step is INCONCLUSIVE.
- `mining.blast_mining`: an arena 12 blocks out along +x: a TNT block with iron ore and stone around it, one iron ore
  placed by the player's own use-on packet. Mining 99, sneaking, iron pickaxe, aimed at the TNT: the press detonates
  nothing (the TNT stands). Mining 100 (rank 1), rolls OFF: the TNT block is gone and a blast happened; Mining XP = Σ
  experience.yml `Iron_Ore` over the destroyed **natural** ores (the placed one, destroyed, pays nothing); **no item** on
  the ground. Press again at once, a fresh TNT: refused (`TooTired`, the TNT stands); cooldown moved, rolls ON: each
  destroyed natural ore dropped exactly one `raw_iron` and each destroyed stone one `stone` (D3-M2), the placed ore
  nothing. Twin: an untracked `PrimedTnt` the server primes with the player as its owner (a hand-lit one's shape) pays no
  XP (vanilla's drops are not judged).
- `parkour.second_wind`: feather, Parkour 50. Standing: the press is refused, ability off, no cooldown. Parkour 49,
  sprinting: refused (`Locked`), no cooldown. Parkour 50, sprinting at a zombie in the path (no AI, armour 0, 100 health,
  as D2): on; the zombie lost exactly **6.0**; no combat skill moved. Ends in the bracket of `seconds(50) × 20`. Pressed
  again sprinting: `TooTired`, off; cooldown moved: on.
- `swimming.second_wind`: feather, Swimming 50, moving in the channel: on; Strength amp 1, Regeneration amp 1, Night
  Vision, Dolphin's Grace, each with `seconds(50) × 20` = 60 ticks left at the first read, less the ticks since the
  press (ruling 15: before the fix, 3); the ability ends in the same bracket, and the effects are gone within 20 ticks of it.
- `flying.second_wind`: feather, Flying 50, gliding: on; the **client's** velocity jumps by at least 80 % of the restated
  burst (look × 1.2 + (0, 0.5, 0)) within 3 ticks of the forward (no jump = the server-only velocity bug the javadoc
  names). Flying 49: refused, no jump.
- `stealth.smoke_bomb`: gunpowder. Stealth 999: refused silently, no effect, no cooldown. 1000: on; Invisibility amp 0,
  particles **off**, icon on, **440** ticks at the first read minus the ticks since the forward (± slack); the gunpowder
  count unchanged; the ability ends in the bracket of 440, and Invisibility is gone within 20 ticks of it. Pressed again:
  `TooTired`; cooldown moved: on.
- `husbandry.herdsmans_call`: goat horn. An armadillo; right before each horn press, a cow with AI 6 blocks away and one
  36 away (outside 16; a stroll targets ≤ 10 blocks, so neither crosses the box first).
  Husbandry 99: horn → refused. Before any call: brush the armadillo → pays Brush, 1 scute; again → pays nothing, 1
  scute (its cooldown). Husbandry 100, horn (its vanilla item cooldown waited out, D3-M7): on, for **200** ticks (the floor); the near
  cow's navigation now ends within 2 blocks of the player, the far cow's does not; brush twice → each pays Brush and
  drops **2** scutes (rolls OFF, so not Bountiful Harvest). After it ends: brush → pays nothing (the call did not stamp).

| file | change |
|---|---|
| `.../scenario/ItemAbilityScenarios.java` (new) | the six scenarios, and `press`: the use key held with the movement keys while the server is polled on the same ticks, so the tick an ability turned on is bracketed within one poll; INCONCLUSIVE when the `useItem` forward never moves (kept in this file, not `Abilities`: only these six press an item into the air) |
| `ScenarioRegistry` | 106 → 112 (`ScenarioRegistryTest` holds `all()` to it; no edit) |

**Proof:** commit 1: unit (mutation: `resolve` back to seconds → the new test red); gate 1 (12 builds); gates 3 + 14 on
26.3 ×4 (the release jar changed). Commit 2: gate 1, loader tests forced fresh; release SHA = commit 1's; gate 15
`--only` the six ×21 exit 0; control ×4, every scenario FAIL / INCONCLUSIVE. **Mutations, batched by disjoint
predictions, written before any run (fabric 26.3):** **B1**, each reddens exactly its one scenario: (a) ruling 15
reverted (Aquaman gets seconds) → `swimming.second_wind`; (b) Smoke Bomb's `addEffect` removed → `stealth.smoke_bomb`;
(c) `harvestCooldownElapsed`'s call bypass removed → `husbandry.herdsmans_call`; (d) `processBlastDrops`' `applyXpGain`
removed → `mining.blast_mining`; (e) the Dart's `hurtServer` removed → `parkour.second_wind`; (f) Limitless' boost and
lift × 0 → `flying.second_wind`. **B2:** (g) `rollBonusHarvestDrop`'s call arm removed → `husbandry.herdsmans_call`;
(h) `rollDebrisDrop` always false → `mining.blast_mining`; (i) Second Wind's cooldown check removed →
`parkour.second_wind`; (j) `canSmokeBomb` gate removed → `stealth.smoke_bomb`. **B3:** (k) `startBlastMiningCooldown`
removed → `mining.blast_mining`; (l) `callTheHerd`'s `moveTo` removed → `husbandry.herdsmans_call`. **B4:** (m) the
placed-ore guard in `processBlastDrops` removed → `mining.blast_mining`.

**RESULT, commit 1 (ruling 15; session 82, 2026-11-11):** unit: `SecondWindListenerTest` 4/4 (1 new), `MovementTravelTest` 35/35; mutation: `resolve` back to seconds -> `theTimedBodyLastsTheAbilitysLengthInTicks` red (1 of 4, `computeSecondWind(LAND, 3)` not 60); source restored byte-exact (cmp). Gate 1: 12 builds exit 0, 0 failures, fresh XML (common 2071 / 2067 / 2067 = D2's + 1). Release SHA `5f9c2967` / `03ee0d3b` / `c7ad221a`. Gates 3 + 14 on fabric / quilt / neo / forge 26.3: self-tests exit 0, **exit 0 x8** (probe PASS 11 each). The caveat pass found two more stale doc claims (Soar's duration, Smoke Bomb's 5 s), fixed in this commit.

**Shakeout of commit 2 (fabric 26.3, before the grid), three findings:** (1) **my harness, 5 reds in smoke run 1**:
`turnedOn` asserted `isAbilityOnCooldown` while the ability ran, which is `!getAbilityMode && timeRemaining > 0`, false
by definition; it now reads the stamp (`calculateTimeRemaining > 0`). (2) **a docs number of mine was wrong**: gate 15
restated Smoke Bomb at Stealth 1000 as **440 ticks** from the live config, and commit 1's docs said 12 s. advanced.yml
ships `RetroMode.CapLevel: 1000`; 500 (D-M3, and my 12 s) is only `getAbilityLengthCap`'s fallback for a missing key.
**22 s**: README, wiki/Stealth, wiki/Super-Abilities fixed in their own follow-up commit; D-M3 and D3-M4 / M5 corrected
above. (3) **a flake, 1 run in 9**: `husbandry.herdsmans_call` never saw the near cow called (the cause was not
captured; 8 more runs passed, diagnostics added). The AI cows had been spawned at setup, 10 and 26 blocks out, ~15 s
before the horn, so where they stood at the horn was up to their strolls; they are now spawned right before each press,
6 and 36 out (a stroll targets ≤ 10 blocks), and the check names the cow's path, ground state and the live radius when
it fails. 3 runs alone after the change: pass.

**RESULT, commit 2 (session 82, 2026-11-11): ✅ 87.D3 done.** Gate 1: 12 builds exit 0, 0 failures (common 2071 / 2067 /
2067); the 9 loader suites, found UP-TO-DATE, forced fresh: 9 / 9 exit 0, fabric 54, neoforge 16, forge 21 per node, 0 failures, no stale XML. Probe jars 9, none stale. Release SHA =
commit 1's, before and after the mutations. Gate 15 `--only` the six **×21: exit 0, 6/6 on every cell** (Fabric 0.19.4
floor and 0.19.5, Quilt, NeoForge betas on 26.1 / 26.1.1, Forge; the goat horn reached mcMMO on every NeoForge / Forge
cell). Measured on every cell: Dart 6.0, Aquaman's four effects 57 of 60 ticks left at the first read and the ability
57 .. 61, Limitless jump 1.15 – 1.17 against a restated 1.13 (refused: 0.02), Smoke Bomb 437 of 440, Herdsman's Call
196 .. 201 for 200, blast site A 4 natural ores paid 3600 with nothing on the ground, site B one raw iron per ore and
one of each other block. Control ×4 (fabric / quilt / neo / forge 26.3): every scenario FAIL. **Mutations (fabric 26.3),
each red on its predicted scenario and only there:** B1 6 of 6 ((a) "no strength": 3-tick effects had expired by the
read; (c) went red on the scute count first, 1 not 2: the removed bypass also skips the doubling branch); B2 4 of 6 =
(g) herdsman 1 scute, (h) site B no debris, (i) the in-cooldown Dart press turned it on, (j) Smoke Bomb one below the
unlock; B3 2 of 6 = (k) blast (red one step earlier than written: site A's own "a detonation starts the cooldown"),
(l) herdsman ("path none, navigation idle; herd radius 16.0, the call on"); B4 1 of 6 = (m) blast, site A paid for the
placed ore (read as 880 into the next level: the extra 900 completed one, since the level was sized for 4 ores). Every
mutated file restored byte-exact (cmp).

**NOT doing in 87.D3:** Bigger Bombs, Demolitions Expertise (87.E); Blast Mining above rank 1 (unit-tested); the Dart's
knockback number and Limitless' exact trajectory (vanilla physics after the impulse); Smoke Bomb's effect on mob
targeting (vanilla Invisibility's); the herd reaching the player through terrain (vanilla navigation); milk / shear /
hive under the call (one verb proves the shared bypass and doubling seams; the four verbs share them by construction,
`HusbandryListener` + `rollBonusHarvestDrop`).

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
| | Axe Mastery, Critical Strikes, Greater Impact, Armor Impact | 🆕 | E7a |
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

Totals after E7a-1: ✅ **81**, 🔇 **1**, 🆕 **29** = 111, + Mob Mastery 🆕 (E6b: 75 / 1 / 35; E6a: 73 / 1 / 37; E5b: 65 / 1 / 45, never moved onto this line at E5b; E5a: 59 / 1 / 51; E4b: 54 / 1 / 56; E4a: 50 / 1 / 60; E3b: 46 / 1 / 64; E3a: 42 / 1 / 68; E2b: 37 / 1 / 73; E2a: 33 / 1 / 77; E1: 28 / 1 / 82; E0 counted 24 / 1 / 86).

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

### 87.E1 — plan, file by file

**Measured for E1:** Bigger Bombs unlocks with Blast Mining (both rank 1 = Mining 100 RetroMode) and adds
`BlastRadiusModifier` (rank 1–2: +1.0, 3–4: +2.0, …) to the TNT's power 4 (`TntExplodeMixin`). Demolitions Expertise's
rank 1 is also 100, but it cuts nothing until the first Blast Mining rank with a `BlastDamageDecrease` above 0 (rank 4 =
Mining 500: 25 %); it applies only to the detonator's own tracked TNT, post-armor. Vanilla scales explosion damage to a
player by difficulty (PEACEFUL: none), so its scenario raises the difficulty to NORMAL. Leaf Blower (Woodcutting 150): an
axe's START_DESTROY on a leaf insta-breaks it (`SuperAbilityListener#onAttackBlock`); without it an axe takes 6 ticks on
leaves, so START alone breaks nothing. Knock on Wood (300 / 600): in Tree Feller, a leaf that loses its 24 % loot gate
still drops the saplings of its own loot table (rank 1), and at rank 2 a 10 % static roll (`RollDraw`) awards XP orbs.

**Commit 1 (ships): ruling 16 + the Knock on Wood seam.**

| file | change |
|---|---|
| `common/.../commands/skills/ArcheryStatsRenderer.java` | no Daze line (the `canDaze` / `dazeChance` fields go); javadoc says why |
| `common/.../commands/skills/SkillStatsRenderer.java` | found while writing: Daze was listed **twice** on `/mcstats archery`, also in the shared sub-skill list ("Daze - Disorients foes…"); it is removed there too, next to the Limit-Break-off rule |
| `common/src/test/.../commands/skills/SkillStatsRendererTest.java` | `archeryNeverAdvertisesDaze`: at Archery 0 / 1 / 500 / 1000 no line names Daze, and Skill Shot is listed (the control: the list rendered) |
| `common/.../platform/skills/TreeFellerProcessor.java` | the leaf gate `nextInt(100) > 75` → `LEAF_KEEPS_ITS_LOOT = Probability.ofValue(0.24)` (the same 24 %, through `RollDraw`) |
| `common/src/test/.../platform/skills/TreeFellerLeafGateTest.java` (new) | pins 0.24; the draw itself is proven in game (`woodcutting.knock_on_wood`, tree 1) |
| `common/src/main/resources/advanced.yml` | `Archery.Daze`: the keys are kept so an existing config still validates, and do nothing |
| `wiki/Skills.md`, `wiki/Differences-from-mcMMO.md` | Daze: no effect in singleplayer (upstream dazes only another player), not on `/mcstats`; Differences lists it under "Everything multiplayer", with v1.5.2 and older still showing the chance. README does not name Daze |

**RESULT, commit 1 (session 83, 2026-11-11):** unit: `SkillStatsRendererTest` 29/29 (1 new), `TreeFellerLeafGateTest` 1/1;
mutations, each alone: the sub-skill-list removal undone → `archeryNeverAdvertisesDaze` red; the old renderer restored
(stat line back) → the same test red; 0.24 → 0.25 → `TreeFellerLeafGateTest` red; every file restored byte-exact (cmp),
then the suite green again. Gate 1: 12 builds exit 0, 0 failures, fresh XML (common 2073 / 2069 / 2069 = D3's + 2).
Release SHA `89495c8f` / `bb9099bd` / `c1b5574d`. Gates 3 + 14 on fabric / quilt / neo / forge 26.3: self-tests exit 0,
**exit 0 x8** (probe PASS 11 each).

**Commit 2 (harness only): `BlastAndLeafScenarios.java` (new), registry 112 → 117.** Five D3 helpers in
`ItemAbilityScenarios` become package-private (`Press`, `holding`, `detonate`, `site`, `sturdy`, `unlock`,
`STURDY_HEALTH`), nothing else there changes. An explosion's damage is restated from vanilla's
`ExplosionDamageCalculator#getEntityDamageAmount` (`p = (1 − d / 2P) × exposure`, `(p² + p) / 2 × 7 × 2P + 1`) with
vanilla's own `ServerExplosion.getSeenPercent`, read with the TNT block gone (the detonation sets it to air first,
D3-M1); the centre is where the charge is when it explodes: its bottom centre, lifted by its one tick of flight (0.2 up
less gravity's 0.04, see the shakeout), + 0.0625 × its height (`PrimedTnt#explode`). Its sideways nudge (0.02 in a random
direction) cannot be known, so the damage is checked against a range: min .. max over 360 nudge directions, ± 0.01.
Never read from mcMMO.
- `mining.bigger_bombs`: two TNT along +z (14, 40), a sturdy NoAI cow 9 blocks past each. Mining at Bigger Bombs' unlock
  (100), the pickaxe press: the cow loses the restated damage for power 4 + `BlastRadiusModifier` (rank 1: 5, reach 10;
  vanilla's 4 reaches 8, so the cow is out of its range, required). Twin: an untracked TNT primed by the server with the
  player as owner: its cow untouched.
- `mining.demolitions_expertise`: NORMAL (PEACEFUL zeroes explosion damage to a player), regeneration off, two TNT, the
  player 10 blocks short of each, full health, no armour. The cut's rank is read from advanced.yml (the first
  `BlastDamageDecrease` above 0: rank 4 = Mining 500); one level below it (499, rank 3) the player loses vanilla's full
  restated damage (~9.2), at it (500) that less the cut (25 %: ~6.9). Required: ranks 3 and 4 blast at one power, the
  exposure is 1, the hit is survivable.
- `mining.blast_mining.flint_and_steel` (E-M8): Mining 100, flint & steel. (1) Sneaking, a use-on the TNT beside the
  player: refused (no fire beside it, not primed, the TNT stands, the flint & steel unworn, no cooldown). (2) Upright,
  the same use-on: vanilla lights it (the primed TNT is then discarded). (3) Sneaking, a press aimed at a TNT 14 off:
  detonated, cooldown on. Under the control (1) places fire (vanilla's sneaking use-on), a FAIL.
- `woodcutting.leaf_blower`: persistent oak leaves at head height, an iron axe (required: it needs > 1 tick on leaves).
  One strike (START, then ABORT) at Woodcutting 149: the leaves stand; at 150: gone, and the break forward moved (a
  player's break, so drops and events, not a set-to-air).
- `woodcutting.knock_on_wood`: four 6-log oaks, each crown = Tree Feller's 20-block ring at heights 2 – 6 + the block
  above the top log (101 leaves, all inside the walk), an iron axe with **Fortune III** per tree (vanilla's oak sapling
  chance 10 %, so 101 leaves drop none 1 time in ~40 000; at the plain 5 %, 1 in ~170). One Tree Feller per tree, at:
  (1) 299, rolls OFF: no sapling, stick or apple, no XP orb; (2) 300 (rank 1), rolls OFF: ≥ 1 sapling, no stick or apple,
  no orb; (3) 300, rolls ON: no orb (rank 2's); (4) 600 (rank 2), rolls ON: XP orbs (on the ground, or already picked up:
  `totalExperience` moved). Each level is required to hold the fell's XP, so the rank cannot change mid-fell. Tree (1)
  is the leaf gate's in-game proof: before commit 1, ~24 of its 101 leaves kept their loot.

**Mutation batches (fabric 26.3), predictions written before any run.** Each batch's predictions are disjoint by scenario.
- **B1** (each reddens exactly its one scenario): (b) `handleOwnBlastDamage` returns the hit unchanged →
  `mining.demolitions_expertise` ((2) loses the full ~9.2); (c) `onUseBlock`'s TNT refusal removed →
  `mining.blast_mining.flint_and_steel` ((1): fire beside the TNT, vanilla's sneaking use-on); (d) the Leaf Blower branch
  removed from `processAbilityEffects` → `woodcutting.leaf_blower` ((2) the leaves stand); (e) Knock on Wood's sapling
  salvage removed → `woodcutting.knock_on_wood` (tree (2): no sapling).
- **B2:** (a) `TntExplodeMixin` passes vanilla's power through → `mining.bigger_bombs` (the cow untouched) **and**
  `mining.demolitions_expertise` (power 4 does not reach 10 blocks: no damage, the "(1)" check reds first); (f) the leaf
  gate back to `ThreadLocalRandom.nextInt(100) > 75` → `woodcutting.knock_on_wood` (tree (1) drops loot; red ~97 % of
  runs: a passing leaf drops nothing ~86 % of the time with Fortune III, and (1 − 0.24 × 0.14)^101 ≈ 0.03).
- **B3:** (g) Knock on Wood's rank-2 check on the orb roll removed → `woodcutting.knock_on_wood` (tree (3): orbs);
  (h) `canDetonate`'s detonator-item arm removed → `mining.blast_mining.flint_and_steel` ((1) not refused: fire).

**Proof:** commit 1 as D3 (unit + a mutation per test; gate 1; gates 3 + 14 on 26.3 ×4). Commit 2: gate 1, loaders
forced fresh, release SHA = commit 1's, gate 15 `--only` the five ×21, control ×4, B1 – B3.

**NOT doing in E1:** Blast Mining above rank 1 beyond what Demolitions needs; Leaf Blower ranks 2 – 3 (E-M7); Knock on Wood's
orb count (random by design, asserted only as ≥ 1).

**Shakeout (fabric 26.3, before the grid).** Smoke 1: 3 of 5 passed; `mining.bigger_bombs` (the cow lost 4.7735, restated
4.8491) and `mining.demolitions_expertise` (the player lost 9.0656, restated 9.1658) failed. **A harness error, not mcMMO:**
a `PrimedTnt` made with fuse 0 still runs one tick before it explodes, and that tick moves it. Its constructor launches it
0.2 up and 0.02 sideways in a random direction; `tick` applies gravity (−0.04), moves, and only then reads the fuse. So it
explodes 0.16 higher and 0.02 off where the restatement had it. The centre is lifted by 0.16 and the unknowable nudge
becomes a range (see above). Both failed readings fall inside the new ranges. Smoke 2: 5 / 5. Recorded in
`.agent/memory/gotchas.md`. No mcMMO defect was found in E1.

**RESULT, commit 2 (session 83, 2026-11-11):** gate 1: 12 builds exit 0, 0 failures, fresh XML (common 2073 / 2069 / 2069,
as commit 1: harness only). Loaders forced fresh ×9 exit 0; probe jars 9 fresh; release SHA = commit 1's
(`89495c8f` / `bb9099bd` / `c1b5574d`, before and after the mutations). Gate 15 `--only` the five ×21: **exit 0, 5 / 5 on
every cell**. Readings over the 21 cells:
- `mining.bigger_bombs`: power 5.0, exposure 1.0, restated 4.7548 .. 4.9227; the cow lost 4.7628 .. 4.9216.
- `mining.demolitions_expertise`: restated 9.0621 .. 9.2486 below the cut, lost 9.0623 .. 9.2476; at the cut (rank 4,
  25 %) restated 6.7966 .. 6.9365, lost 6.7967 .. 6.9312.
- `woodcutting.knock_on_wood`: (1) nothing; (2) 13 saplings only; (3) 11 saplings + 4 sticks, no orb; (4) 14 saplings,
  300 .. 332 orbs on the ground, 7 .. 147 XP picked up. The loot counts were identical on every cell.

Control ×4 (fabric / quilt / neo / forge 26.3): **every scenario FAILED** at its first mcMMO claim (Bigger Bombs and Demolitions:
the press does not detonate; flint & steel: fire beside the TNT; Leaf Blower: the leaves stand; Knock on Wood: the axe
does not ready). Mutations, as predicted: **B1** red exactly demolitions ((2) lost 9.2146, outside the cut's range),
flint_and_steel ((1) fire), leaf_blower ((2) the leaves stand), knock_on_wood ((2) 0 saplings); bigger_bombs passed.
**B2** red exactly bigger_bombs (the cow lost 0.0), demolitions ((1) lost 0.0) and knock_on_wood ((1) 6 saplings below
rank 1). **B3** red exactly flint_and_steel ((1) fire) and knock_on_wood ((3) 320 orbs below rank 2). Each batch was
restored, and the final rebuild's SHA matched commit 1's; the mutated sources are clean in `git status`.

### 87.E2 — Smelting, Cooking, Repair, Salvage, Alchemy sub-skills: measured (session 84, 2026-11-12, by reading the port, `legacy/`, the configs)

87.E1 was accepted ("continue with the project", session 84).

| # | question | answer |
|---|---|---|
| E2-M1 | Second Smelt | no rank ladder; chance `ChanceMax 50 × Smelting / MaxBonusLevel 1000` (RetroMode), Smelting = the mean of Mining and Repair; one roll per finished smelt (`SmeltingListener.onSmeltComplete`, `AbstractFurnaceSmeltMixin`, on every `AbstractFurnaceBlockEntity`), owner map only; keyed on the **result** being in `Bonus_Drops.Smelting` (11 rows); the room check reads the output after vanilla's merge (`count < max`, so 62 before → 64, 63 before → 64) |
| E2-M2 | Understanding the Art | the **extractor's** rank, not the owner's (`FurnaceOutputSlotMixin`, a common mixin on `checkTakeAchievements`, so the unhooked control needs a probe cut). Multiplier `max(1, rank)`: rank 1 (Smelting 100) is **×1**, rank 2 (250) ×2 … rank 8 (1000) ×8. Legacy is the same (`SmeltingCommand` reads the rank; the boost multiplies Bukkit's rounded `getExpToDrop`). Noted, not changed (as E-M7). Only the product of a SMELTING recipe with an ore-block input (gold ingot yes, green dye no), multiplied after vanilla's own rounding |
| E2-M3 | Kitchen Efficiency | the owner's Cooking rank, burn time × 2 / 3 / 4 at 250 / 500 / 850, only for an input priced above 0 under `Cook` (`isCookable`): sand and chorus fruit (priced 0) burn at vanilla time. Furnace and smoker |
| E2-M4 | 🔴 **Master Chef has no rank gate** | `isMasterChefSuccessful` checks `isSubSkillEnabled` (the skill switch) and rolls `33 × Cooking / 1000`; nothing checks the rank, so it fires from Cooking 1 (up to 1.6 % of cooks below its rank-1 unlock at 50). The wiki and `/mcstats` say it unlocks at 50. Super Repair checks its rank; `Permissions.canUseSubSkill` is the GitHub #11 helper for exactly this. **Owner ruling 17 (session 84, recommended): gate it at rank 1.** Ranks 2 – 5 change nothing (the chance is level-linear; the wiki says it "scales with your level"): noted. Keyed on the **result** in `Bonus_Drops.Cooking` (9 rows); furnace, smoker and campfire (the scattered stack + 1, no room check) |
| E2-M5 | Power Cook | `FoodComponentMixin` (common, `onConsume` TAIL) → `FoodListener.applyPowerCook`: the eaten food's `Power_Cook_Effects` row (15 rows, three of them stews that leave a bowl; plan first said 11, corrected by smoke 1), `Seconds_Per_Rank × 20` ticks (3 s at Cooking 100 … 15 s at 1000), amplifier 0, through vanilla's `addEffect` (a stronger effect is kept: unit-tested). Any eaten food in the table, whoever cooked it. The control needs a probe cut |
| E2-M6 | the draws | every E2a roll goes `ProbabilityUtil` → `Probability.evaluate` → `RollDraw.succeeds`, which always draws: no unseamed draw (E-M6) in E2a |
| E2-M7 | the split (my call) | **E2a** = Smelting + Cooking (furnaces, campfire, eating): Second Smelt, Understanding the Art, Kitchen Efficiency, Master Chef, Power Cook. **E2b** = Super Repair, Arcane Forging, Arcane Salvage (anvils), Catalysis (brewing), its own stop. Measured for E2b and kept for it: Arcane Forging's keep chance (10 % at rank 1) is always below its avoid-downgrade chance (25 %), and Arcane Salvage's full (2.5 %) above its partial (2.0 %), so one constant forced draw cannot reach DOWNGRADED or PARTIAL: E2b adds a draw sequence to `Rolls` |

### 87.E2a — plan, file by file

**Commit 1 (ships): ruling 17.**

| file | change |
|---|---|
| `common/.../skills/cooking/CookingManager.java` | `isMasterChefSuccessful`: `Permissions.canUseSubSkill` (skill switch + rank 1) in place of `isSubSkillEnabled`; javadoc says why |
| `common/src/test/.../skills/cooking/CookingManagerTest.java` | `masterChefIsLockedBelowItsFirstRank`: at Cooking 49 (one below `MASTER_CHEF_RETRO[0]`) 2 000 rolls give 0 wins (before the fix: p = 1.617 %, a miss 1 time in ~10^14); at 50, 2 000 rolls give ≥ 1 (the control: the roll is reachable) |
| `wiki/Cooking.md` | Master Chef: "no second helping before rank 1", and v1.5.2 and older could roll from Cooking 1 (the caveat, version-qualified) |

**RESULT, commit 1 (session 84, 2026-11-12):** unit: `CookingManagerTest` 45/45 (1 new); mutation, ruling 17 reverted
(`isSubSkillEnabled`) → `masterChefIsLockedBelowItsFirstRank` red (21 wins in 2 000 at Cooking 49), restored byte-exact
(cmp). Gate 1: 12 builds exit 0, 0 failures, fresh XML (common 2074 / 2070 / 2070 = E1's + 1). Release SHA `ceadd727` /
`47435951` / `545c4b64`. Gates 3 + 14 on fabric / quilt / neo / forge 26.3: self-tests exit 0, **exit 0 ×8** (probe
PASS 11 each). Caveat pass: `wiki/Skills.md` already says "Unlocks at 50"; nothing else claims a roll below it.

**Commit 2 (harness only): `KitchenBonusScenarios.java` (new), registry 117 → 124.** `Kitchens.Station` gains an
expected result count (Rolls ON makes 2). Two probe-only control cuts, the `ControlCookingProbeMixin` shape:
`ControlSmeltingProbeMixin` (cancels `SmeltingListener.beginFurnaceExtract`) and `ControlFoodProbeMixin` (cancels
`FoodListener.onFoodConsumed`; E3's diets reuse it). Every chance is restated from the loaded advanced.yml and
skillranks.yml, every result from vanilla's recipe lookup, never asked of mcMMO.
- `smelting.second_smelt.every_result`: rolls ON, Smelting 1000. Every `Bonus_Drops.Smelting` result that a Smelting
  row's input smelts into in a furnace: an owned furnace ends with 2, its unowned twin with 1. An owned furnace whose
  result is not listed (sand → glass): 1. Room: an owned furnace with 62 of the result before → 64, with 63 → 64.
- `smelting.second_smelt.rate`: Smelting 500, p = 0.25 from the config. One owned furnace at draw p − 1e-9 → 2, then at
  p + 1e-9 → 1; Smelting 0 with rolls ON → 1 (ON never fires a zero chance).
- `smelting.understanding_the_art`: an **unowned** furnace smelts N gold ore (recipe XP 1.0, read from the recipe; N × XP
  must be whole, else INCONCLUSIVE), the player opens it and takes the ingots by a real click. The orb XP (picked up +
  still on the ground) = N × XP × `max(1, rank)`: at Smelting 249 (rank 1) ×1, 250 ×2, 1000 ×8. At 1000, cactus →
  green dye (not an ore product): ×1.
- `cooking.kitchen_efficiency`: one Cook-priced input in a furnace and a smoker, owned, against unowned twins, at Cooking
  249 (×1), 250 (×2), 500 (×3), 850 (×4); at 850 an owned furnace of sand (priced nowhere) and of chorus fruit (priced 0)
  burns at its twin's time.
- `cooking.master_chef.every_result`: rolls ON. Every `Bonus_Drops.Cooking` result a Cook row makes, in a furnace, a
  smoker and on a campfire, all claimed: at Cooking 49 one each, at 50 two each (each cook also pays its row, as C6b).
  Before commit 1 the 49 round is red.
- `cooking.master_chef.rate`: Cooking 500, p = 0.165; an owned furnace at p − 1e-9 → 2, at p + 1e-9 → 1.
- `cooking.power_cook`: hunger lowered, the food eaten by a real held use from the client. Cooked beef at Cooking 99: no
  effect; at 100: Strength, amplifier 0, 60 ticks less the ticks since the bite. At 1000 every `Power_Cook_Effects` row
  (effect id = the row's value lower-cased in the effect registry; a row that does not resolve FAILS): its effect, 300
  ticks. Raw beef (no row) at 1000: no effect.

**Mutation batches (fabric 26.3), predictions written before any run; disjoint by scenario within a batch.**
- **B1:** (a) `isSecondSmeltSuccessful` returns false → `second_smelt.every_result` + `second_smelt.rate`; (b)
  `boostVanillaXp` returns `amount` → `understanding_the_art` (250: ×1); (c) `CookingManager.boostFuelTime` returns
  `burnTime` → `kitchen_efficiency` (250: ×1); (d) `applyPowerCook` returns at once → `power_cook` (100: no effect);
  (e) ruling 17 reverted (`isSubSkillEnabled`) → `master_chef.every_result` only (49: twos), `.rate` passes (500 > 50).
- **B2:** (f) Master Chef rolls with a 1.01 multiplier → `master_chef.rate` only (p + 1e-9 fires); (g) the room check
  `<=` → `second_smelt.every_result` only (63 → 65); (h) the smelted-ore gate removed from `beginFurnaceExtract` →
  `understanding_the_art` only (green dye ×8); (i) Power Cook's duration in seconds, not ticks → `power_cook` only.

**Proof:** commit 1 as E1 (unit + its mutation; gate 1; gates 3 + 14 on 26.3 ×4). Commit 2: gate 1, loaders forced
fresh, release SHA = commit 1's, gate 15 `--only` the seven ×21, control ×4, B1 + B2.

**RESULT, commit 2 (session 84, 2026-11-12):** gate 1: 12 builds exit 0, 0 failures (common 2074 / 2070 / 2070,
fabric 54, neoforge 16, forge 21 ×3); loader suites forced fresh, 0 stale XML; 9 probe jars newer than the newest
source; release SHA = commit 1's before and after the mutations. **Gate 15, the seven ×21: 7/7 PASS on all 21 cells**,
0 inconclusive. Readings (identical on every cell): Second Smelt 25 furnaces, 12 owned with room; Understanding the Art
gold ore 2 XP at Smelting 249 (×1), 4 at 250 (×2), 16 at 1000 (×8), cactus 2 at 1000 (×1); Kitchen Efficiency Beef
furnace / smoker 1600 / 800 at 249, 3200 / 1600 at 250, 4800 / 2400 at 500, 6400 / 3200 at 850, sand and chorus fruit
1600 (= twin); Master Chef 18 furnace + smoker and 9 campfire cooks at 49 and at 50; Power Cook 18 bites, 60 ticks at
rank 1, 300 at the top. **Control ×4 (fabric / quilt / neo / forge 26.3): 0 of 7 pass on every cell.** Mutations, each
batch exactly as predicted: **B1** 6 fail / 1 pass (a: rolled 0 times; b: 250 paid 2, not 4; c: 250 burned 1600, not
3200; d: no effect; e: 49 made twos; `master_chef.rate` passed); **B2** 4 fail / 3 pass (f: p + 1e-9 made 2; g: 65
ingots; h: cactus 16 XP; i: 3 ticks, not 60). Sources restored (`git status` clean outside the harness).
Smoke shakeout (two runs, fabric 26.3, before the chain): a stew leaves its bowl in the hand, so "the hand no longer
holds the food" is the bite's end, not "the hand is empty"; 26.3 has no `Items.GREEN_DYE`, the cactus result is
resolved by id (gotchas.md). The plan said 11 `Power_Cook_Effects` rows; the config has 15 (E2-M5 corrected).

**NOT doing in E2a:** Understanding the Art's rank 1 = ×1 and Master Chef's ranks 2 – 5 (both noted, legacy / by design);
Power Cook's stronger-effect rule in game (vanilla's, unit-tested); a blast furnace for Kitchen Efficiency (it cooks no
food); E2b's four.

### 87.E2b — Repair, Salvage, Alchemy sub-skills: measured (session 85, 2026-11-12, by reading the port, `legacy/`, the configs)

87.E2a was accepted ("continue with the project", session 85). **No owner question:** nothing measured below changes
behaviour; the one wrong thing is a docs claim (E2b-M5), my call.

| # | question | answer |
|---|---|---|
| E2b-M1 | Super Repair | rank 1 only (Repair 400 RetroMode), gated by `RankUtils.hasUnlockedSubskill` + the skill switch in `RepairSalvageListener#rollSuperRepair`, then `isSkillRNGSuccessful`: `ChanceMax 100 × level / MaxBonusLevel 1000`, so **40 % the moment it unlocks** and 100 % at 1000. A success doubles the repair amount **after** Repair Mastery (`repairCalculate`: `(int)(base + base × share)`, then `× 2`), clamped at 0 damage. Rolled after Arcane Forging. Legacy identical |
| E2b-M2 | Arcane Forging | per enchantment, two rolls: keep (`Keep_Enchants_Chance.Rank_n`: 10, 20, 30, 40, 50, 50, 60, 60) and avoid-downgrade (`100 − Downgrades_Chance.Rank_n`: 25, 50, 60, 70, 75, 80, 85, 90). Lost / one level lower (level > 1 only) / kept. **Rank 0 (below Repair 100) strips every enchantment** before any roll (`canKeepEnchants`); rank 0 also reads a missing `Rank_0` key, so its keep chance is 0 anyway, and the guard is visible only by removing the strip itself (mutation b). Over-max levels are clamped to the enchantment's max first (`ExploitFix.UnsafeEnchantments` false). The port draws both rolls eagerly; legacy drew the second only after a kept roll (`RepairSalvageListener` javadoc). Legacy identical otherwise |
| E2b-M3 | Arcane Salvage | rank 1 at Salvage 100 (the mean of Repair and Fishing). Per enchantment: full (`ExtractFullEnchant`: 2.5 … 32.5), else partial at level − 1 (`ExtractPartialEnchant`: 2.0 … 17.5, level > 1 only), else failed. All failed, or below rank 1: no book; the salvage itself still yields. The book pops out of the anvil top with the materials. Eager draws again (legacy: partial drawn only after a failed full). Legacy identical otherwise |
| E2b-M4 | Catalysis | `1 + 3 × (level − 0) / (1000 − 0)`, capped at `MaxSpeed 4`: rank 1 unlocks at 0 (RetroMode), so it is never "locked", and Alchemy 0 is vanilla speed. The **stand owner's** speed, captured on the brew's first tick (`CatalysisTimer`), applied from the common `BrewingStandBlockEntityMixin#serverTick` HEAD; an unowned stand brews at 1.0. Lucky is never granted (`Permissions.lucky` returns false), so no 4/3. Legacy identical |
| E2b-M5 | 🔴 **a docs claim players read** | `wiki/Skills.md:365` says Arcane Forging repairs "**without destroying the enchantments**": at rank 1 each enchantment is **lost 90 %** of the time. `:424` says Arcane Salvage "extracts enchantments into books" with no hint that rank 1 extracts one in full 2.5 % of the time. My call: state the chances (E2b commit 1, docs only, no jar change) |
| E2b-M6 | the draws | every E2b roll goes `ProbabilityUtil` → `Probability.evaluate` → `RollDraw.succeeds`: no unseamed draw (E-M6). One constant draw cannot reach DOWNGRADED (keep < avoid at every rank) or PARTIAL (full > partial at every rank), measured from the config above |

### 87.E2b — plan, file by file

**Commit 1 (ships, docs only): E2b-M5.** `wiki/Skills.md` Arcane Forging and Arcane Salvage rows (and the matching
`/mcstats` wording is untouched: it already prints the chances). No jar change: the release SHA must stay 25bdc5a00's.

**Commit 2 (harness only): `RepairAlchemyBonusScenarios.java` (new), registry 124 → 131.**
- `Rolls.cycle(double...)`: a repeating draw pattern (each draw in (0, 1]), cleared by `set` / `force`; `RollsTest` (new,
  common test) pins order, wrap, clear and the (0, 1] refusal. 🔑 **Only uniform patterns are used**, every enchantment
  at level > 1 under the two-draw patterns, so a scenario passes whether mcMMO draws the second roll eagerly (the port)
  or only when it is reached (legacy): both consume the same two draws per enchantment. A level-1 enchantment is staged
  alone.
- `ControlAlchemyProbeMixin` gains a cut on `AlchemyListener.applyCatalysis` (a common mixin's target), so the control
  never depends on the owner map staying empty.
- Every chance is read from the loaded advanced.yml / skillranks.yml, every enchantment's max from vanilla, never asked
  of mcMMO's managers.

Scenarios:
- `repair.super_repair`: rolls ON, an unenchanted repairable whose doubled repair still leaves damage (picked, required).
  Repair one below Super Repair's rank 1: the Repair Mastery amount; at rank 1: twice it; both pay the XP of the damage
  actually restored.
- `repair.super_repair.rate`: Repair = MaxBonusLevel / 2, p from the config: draw p − 1e-9 → doubled, p + 1e-9 → single.
- `repair.arcane_forging`: an item with three enchantments at level > 1, one of them above its max. Repair one below
  rank 1, rolls ON: no enchantment left. Rank 1, ON: all kept, the over-max one at its max. Rank 1, OFF: none left.
  Rank 1, pattern (keep, fail-avoid) = (MIN, 1.0): each one level lower. A level-1 enchantment alone under the same
  pattern: kept at 1.
- `repair.arcane_forging.rate`: every rank at its unlock level: constant `keep − 1e-9` → all kept at full level (requires
  keep < avoid, the config's shape); `keep + 1e-9` → none left; pattern (MIN, `avoid − 1e-9`) → all kept; (MIN,
  `avoid + 1e-9`) → all one lower. 32 repairs. (Ranks 4 – 8 sit at or above Super Repair's unlock, so a repair may
  double: these rounds assert the enchantments only.)
- `salvage.arcane_salvage`: Salvage one below rank 1, ON: no book, the yield pops. Rank 1, ON: a book with every
  enchantment at full level (over-max clamped). OFF: no book. Pattern (fail-full, partial) = (1.0, MIN): a book with each
  one level lower. A level-1 enchantment alone under the same pattern: no book.
- `salvage.arcane_salvage.rate`: every rank at its unlock: `full − 1e-9` → full book; `full + 1e-9` → no book (requires
  partial < full); pattern (1.0, `partial − 1e-9`) → book one lower; (1.0, `partial + 1e-9`) → no book. 32 salvages.
- `alchemy.catalysis`: an owned (claimed) and an unowned stand brew the same water + nether wart side by side, the
  duration of each measured from the first tick it is seen brewing to the tick it is seen done. At Alchemy 0 the two
  durations are equal; at MaxBonusLevel / 2 and at MaxBonusLevel the owned one is the unowned one / the config's speed,
  ± 1 tick (the measured vanilla 400 / 2.5 = 160, / 4 = 100).

**Mutation batches (fabric 26.3), predictions written before any run; disjoint by scenario within a batch.**
- **B1:** (a) Super Repair's success discarded, its draw kept (`roll && false`: `false && roll` would also skip the draw that `arcane_forging.rate` counts at ranks 4 – 8, and B1 would stop being disjoint) → `super_repair` (rank 1 single) + `super_repair.rate`; (b) the rank-0 strip
  removed from `applyArcaneForging` → `arcane_forging` only (rank 0 keeps; `.rate` passes, it never sits at rank 0);
  (c) the partial branch of `SalvageManager.resolveEnchantOutcome` removed → `arcane_salvage` (the pattern round: no
  book) + `arcane_salvage.rate` (`partial − 1e-9`: no book); (d) `applyCatalysis` returns at once → `catalysis` only.
  **Predicted 6 fail / 1 pass** (`arcane_forging.rate`).
- **B2:** (e) the avoid-downgrade roll against `getDowngradeEnchantChance()` instead of `100 −` it →
  `arcane_forging.rate` only (rank 1: (MIN, 0.25 + 1e-9) is kept, not lowered; the (MIN, 1.0) round still lowers);
  (f) Arcane Salvage's full roll against the partial chance → `arcane_salvage.rate` only (`full − 1e-9` gives no book);
  (g) Super Repair rolled with a 1.01 multiplier → `super_repair.rate` only (p + 1e-9 doubles); (h) `CatalysisTimer`
  drops the carried fraction → `catalysis` only (2.5 burns 2 a tick: 200, not 160; 4.0 is whole, unaffected).
  **Predicted 4 fail / 3 pass** (`super_repair`, `arcane_forging`, `arcane_salvage`).

**Proof:** commit 1: the doc-guard tests (`:common:26.3:test`) green, release SHA = 25bdc5a00's. Commit 2: `RollsTest`
red under a broken `cycle` (its own mutation), gate 1 ×12, loader suites forced fresh, probe jars fresh, release SHA =
25bdc5a00's, gate 15 `--only` the seven ×21, control ×4 (all seven FAIL), B1 + B2 as predicted.

**RESULT, commit 1 (session 85, 2026-11-12): `d3ff73a67`.** Every wiki-reading test forced fresh on common 26.3:
7 suites, 128 tests, 0 failures. Docs only; the release SHA stayed 25bdc5a00's (checked again in commit 2's chain).
The caveat pass widened it to `wiki/Troubleshooting.md` and `wiki/Differences-from-mcMMO.md:81`, which explained
only the below-rank-1 total loss.

**RESULT, commit 2 (session 85, 2026-11-12):** `RollsTest` 6/6; the no-wrap mutation of `Rolls.cycle` turned
`aCycleHandsOutItsDrawsInOrderAndWraps` red, source restored. Gate 1: 12 builds exit 0, 0 failures (common 2080 / 2076
/ 2076 = E2a's + 6, fabric 54, neoforge 16, forge 21 ×3); loader suites forced fresh 9/9, 0 stale XML; 9 probe jars
newer than the newest source (the first chain stopped there: a byte-identical restore of `Rolls.java` gave it a newer
mtime and Gradle called the probe jar up to date; `probeJar --rerun`, never the check relaxed); release SHA =
25bdc5a00's before and after the mutations. **Gate 15, the seven ×21: 7/7 PASS on all 21 cells**, 0 inconclusive,
every rate scenario 32/32 rounds. Catalysis, every cell: the twin 399 – 401 ticks, owned = twin at Alchemy 0, 159 – 161
at 2.5, 99 – 101 at 4.0 (the observation tick is ±1; the check is |owned − twin / speed| ≤ 1). **Control ×4 (fabric
/ quilt / neo / forge 26.3): 0 of 7 pass on every cell** (Repair / Salvage: the confirmation click is never armed;
Catalysis: the used stand is not the player's). Mutations, each batch exactly as predicted: **B1** 6 fail / 1 pass
(a: a single repair where the double was due, elytra 431 → 334 at rank 1 (237 due), 431 → 323 at p − 1e-9 (215 due);
b: rank 0 kept all three; c: no partial book, 1 of 5 and 8 of 32 rounds; d: owned = twin, 401 at 2.5 and 400 at 4.0;
`arcane_forging.rate` passed); **B2** 4 fail / 3 pass (e: 12 of 32 rate rounds, a spare draw above the avoid chance
still kept; f: 8 of 32 rounds, `full − 1e-9` gave no book; g: 431 → 215 at p + 1e-9, 323 due; h: 200 ticks at 2.5,
160 due, 4.0 unaffected). Sources
restored (`git status` clean outside the harness). Smoke 1 (fabric 26.3, before the chain): 7/7, no shakeout needed.
Found, carried (not fixed, Open rows): `ScenarioRegistryTest` red when run alone; the four enchant switches' off paths.

**NOT doing in E2b:** `May_Lose_Enchants` / `Downgrades_Enabled` / `EnchantLossEnabled` / `EnchantDowngradeEnabled`
off. ⚠️ Measured: `RepairManagerTest` / `SalvageManagerTest` assert only that they **default to true**, so their
off paths are untested anywhere; shipped on, and a player who turns one off gets legacy's branch. Left open as a
carried row, not claimed covered. Catalysis's capture-at-start (a timing detail, unit-tested in
`CatalysisTimerTest`); Leaf Blower-style unused ranks (none here); a hopper-fed brew for Catalysis (ownership is C6c's).

### 87.E3 — Fishing, the diets, Lake Raider, Athlete: measured (session 86, 2026-11-12, by reading the port, `legacy/`, the configs, `javap -c` on 26.3's `FishingHook`)

**Owner rulings, session 86 (asked mid-session with recommendations, all taken as recommended except 20):**
**18.** Athlete keeps discounting EVERY exhaustion source while sprinting (jumps, mining, damage mid-sprint), not
only the sprint-movement cost; E3b pins it and the wiki says it. **19.** `Rolls.isOff()` (no caller once
`FishingTreasureProbeMixin` goes) is deleted with its `RollsTest` case. **20.** After E3b, continue into E4 in the
same run (the owner is away; nothing is pushed).

87.E2b was accepted ("continue with the project", session 86). **No owner question:** everything below is legacy's
behaviour or a deviation the code already documents; the wrong things are docs claims (E3-M7, E3-M8), my call.
**E3 is split (my call): E3a = Fishing's five (this stop), E3b = Fisherman's Diet, Farmer's Diet, Lake Raider,
Athlete + the Movement-Skills table.** Fishing alone needs a jar change (E-M6) and about 60 real casts a cell.

| # | question | answer |
|---|---|---|
| E3-M1 | the draws (E-M6) | `FishingListener` draws **six** decisions from `ThreadLocalRandom`, none through `RollDraw`: the treasure roll (`nextDouble() * 100`), the rarity bucket pick (`nextInt`), the book's enchantment pick (`nextInt`), Magic Hunter's rarity roll (`nextDouble() * 100`), Magic Hunter's halving walk (`nextInt(specificChance) != 0`), Shake's drop pick (`nextInt(100)`, legacy's integer roll). Two more draw an ORDER or a COUNT, not a chance: Magic Hunter's `Collections.shuffle` (legacy's fairness device) and a treasure's random wear. Shake's success roll already goes `ProbabilityUtil` → `RollDraw` |
| E3-M2 | Master Angler | vanilla 26.3 draws the wait in one place, `timeUntilLured = Mth.nextInt(random, 100, 600) - lureSpeed` (`catchingFish`, javap; `lureSpeed` = 100 a Lure level); a value ≤ 0 is redrawn the next tick (why Lure > III "breaks fishing"). `FishingWaitTimeMixin` redirects that `nextInt` into `FishingListener#resolveWaitCountdown`: from Fishing 1 (rank 1 RetroMode) and only with a rod in the main hand and none in the off hand, min = max(100 − 10r − boat 10, 40), max = max(600 − 30r − boat 30 − lure, 100) (`Tick_Reduction_Per_Rank`, `Boat_Tick_Reduction`, `Tick_Reduction_Caps`), and with Lure the add-back cancels vanilla's subtraction (legacy `setApplyLure(false)`). Legacy identical but for the documented per-redraw application |
| E3-M3 | Treasure Hunter | tier = Treasure Hunter rank (1 at Fishing 1, 8 at 1000). Roll `d × 100 × (1 − LotS × Lure_Modifier 4 / 100)` walked MYTHIC → COMMON over `Item_Drop_Rates.Tier_t`, cumulative (tier totals 9.12 … 20.35 %); a hit picks uniformly in that rarity's bucket (file order: COMMON[0] = leather boots, LEGENDARY[10] = the enchanted book). `Extra_Fish` off: the treasure replaces the catch, base XP is still the catch's. Treasure XP is the entry's `XP`. `VanillaXPMultiplier.Rank_t` multiplies the orb, kept at vanilla when the product is ≤ 1 (tier 0 reads a missing key as 0: legacy's load-bearing guard). A book takes one (enchantment, level) uniformly from the whole registry (no whitelist shipped), never Magic Hunter. Legacy identical |
| E3-M4 | Magic Hunter | rank 1 at 200, needs Treasure Hunter unlocked too; only `MaterialMapStore#isEnchantable` treasures (leather boots yes, lapis no). Rarity roll over `Enchantment_Drop_Rates.Tier_t` (a SEPARATE table: tier totals 6.13 … 25.75 %, every tier differs from the item table), candidates = that band's `Enchantments_Rarity` entries vanilla's `canEnchant` accepts, shuffled; the walk accepts the first non-conflicting one for certain, then 1 in 2, 1 in 4 … (counter doubles only on an accept). The port also rejects a conflict with the running selection (documented deviation: upstream's guard was vacuous). ⚠️ MYTHIC and LEGENDARY list the same 21 entries, so no scenario can tell those two bands apart by the enchantments |
| E3-M5 | Shake | rank 1 at 150, 8 ranks to 700; `ShakeChance.Rank_r` 15 … 75 %, a static roll. Then the integer pick `[0, 100)` against the mob's cumulative `Drop_Chance`s (cow: milk 2, leather 49, beef 49), the drop at the mob, damage `min(max(maxHealth / 4, 1), 10)` as the player's own (no combat XP), flat `Experience_Values.Fishing.Shake` XP. A wool drop off an already sheared sheep: nothing at all. The player arm (head, inventory steal) is dropped (no other player). Legacy identical otherwise (`shakeCheck` read) |
| E3-M6 | Ice Fishing | rank 1 at 50. Reeling a hook that is not in water and hooks nothing: the block under the player's crosshair (`pick(100)`, no fluids) must be ICE with water 1 – 4 blocks below; it and its ICE neighbours in the 3×3 become water sources. Deviations already documented: the "3 below or icy biome" test is a 1 – 4 scan, and legacy's auto-recast is not ported |
| E3-M7 | 🔴 docs players read | `wiki/Skills.md` Fishing table: Shake "off a hooked mob **or player**" (no other player exists here), Ice Fishing "Fish **in icy biomes**" (the biome is never read; it melts a hole), Magic Hunter "enchanted items **and enchanted books**" (books are Treasure Hunter's, Magic Hunter never touches one). My call: state what each does (E3a commit 2, docs only) |
| E3-M8 | 🔴 docs players read (E3b) | `wiki/Movement-Skills.md` sub-skill table, Unlocks column: Athlete **50** (skillranks RetroMode 150), Smash **150** (1000), Snow Walker **100** (450); the other rows hold. No test reads that table, so it rotted when 17.4 re-spread the ranks. E3b fixes it and pins every row against the loaded skillranks.yml |
| E3-M9 | the overfishing gate | `ExploitFix.Fishing` ships on: the 10th catch inside one 3-block cast box is confiscated and pays nothing, and the counter lives on the player's `FishingManager` across scenarios. C5a stayed under it (8 catches); E3a's ~60 would not. The harness moves the remembered cast box away before each catch through the public `FishingManager#processExploiting` (a reset, not an expectation) |

### 87.E3a — plan, file by file

**Commit 1 (ships): the six draws through `RollDraw` (E3-M1).**
- `RollDraw`: `public static double draw()` (the natural draw, `[0, 1)`) and `public static int index(int bound)` =
  `min((int) (draw × bound), bound − 1)`, refusing `bound ≤ 0` like `nextInt`. Same distribution as `nextInt(bound)` up
  to `bound / 2^53`; the clamp only matters for the probe's forced 1.0 (OFF → the last index).
- `FishingListener`: treasure roll `RollDraw.draw() × 100`, bucket `RollDraw::index`, book pick `RollDraw::index`,
  Magic Hunter rarity `RollDraw.draw() × 100`, walk `RollDraw::index`, Shake drop `RollDraw.index(100)`. The shuffle
  and the wear keep `ThreadLocalRandom` (an order and an amount, E-M6's rule). Javadoc says which is which.
- `RollDrawTest`: `index` edges (0 → 0, MIN → 0, just below 1 → bound − 1, 1.0 → bound − 1, bound 1 → 0, bound 0
  refused) and a flat histogram over `i / 1000` for bound 10; OFF (1.0) × 100 clears every fishing table (each tier's
  total < 100). Seen red under a broken `index` (no clamp) before it is trusted.
- A consequence for the harness: OFF now yields no treasure on its own, so `FishingTreasureProbeMixin` goes (commit 3).

**Commit 2 (docs only): E3-M7**, `wiki/Skills.md`'s three Fishing rows; the caveat grep for the same claims across
`wiki/` and `README.md`.

**Commit 3 (harness only): `FishingBonusScenarios.java` (new), registry 131 → 139.**
- `Rolls.sequence(double tail, double... draws)`: the draws in order, then `tail` for every later roll (a catch draws
  treasure, bucket, then Magic Hunter's rarity and a walk of unknown length). `RollsTest` + order, tail, refusal.
- `Fishing.java`: the cast / wait / reel machinery shared by `scoredCatch` and a new `bonusCatch`; `WaitPin` {NATURAL,
  LOW, HIGH} read by a probe redirect of `resolveWaitCountdown`'s two `Mth.nextInt` calls (LOW → the lower bound, HIGH
  → the upper), so a wait is exact; `forgetCasts(ctx)` (E3-M9); the pool can be iced over (E3-M6).
- Probe mixins: `FishingListenerProbeMixin` (the wait pin; `boostVanillaXp`'s in → out recorded),
  `FishingHookProbeAccessor` + `timeUntilLured`, `ControlFishingProbeMixin` (under the control: `onEntityHooked`,
  `tryIceFishing` cut, `resolveWaitCountdown` = vanilla's own draw, `boostVanillaXp` = unchanged). `FishingTreasureProbeMixin`
  removed (commit 1 made it redundant).
- Every bound, chance, rate, list and level is restated from the loaded advanced.yml / skillranks.yml /
  fishing_treasures.yml / experience.yml, every enchantment fact from vanilla; nothing is asked of `FishingManager`.

Scenarios (each round resets the Fishing level, so an XP gain never moves a tier):
- `fishing.master_angler`: cast, read the hook's `timeUntilLured` the first tick it is positive (≤ 2 below the stored
  value: vanilla decrements 0 – 2 a tick), discard the hook. Pinned LOW and HIGH: Fishing 0, plain rod → 100 / 600;
  rank 1 (Fishing 1) → 90 / 570; rank 8 (Fishing 900) → 40 / 360; rank 8 + Lure III → 40 / 100 (the fold); rank 1 in a
  boat → 80 / 540; rank 8 with a rod in each hand → 100 / 600 (vanilla). 12 casts, no bite waited.
- `fishing.treasure_hunter` (waits pinned LOW, cod forced as the catch): OFF → the cod; a level that holds the gain,
  sequence (tier total − ε, MIN), tail 1.0 → leather boots replace the cod, Fishing pays the cod's row + the boots' XP;
  Luck of the Sea III with draw `total / (100 × 0.88) − ε` → a treasure, the same draw on a plain rod → none; tier 8,
  (LEGENDARY's upper bound − ε, the book's slot, MIN) → a book storing the registry pool's first (enchantment, level),
  and with 1.0 last → the last enchantment at its max level; the orb: Fishing 0 → vanilla's amount, a tier with a
  multiplier > 1 → amount × it, the player's experience moves by exactly that.
- `fishing.treasure_hunter.rate`: every tier at its unlock: (total − ε, MIN) → COMMON[0]; total + ε → no treasure; tier 8:
  each band's upper bound − ε → that band's [0]; (total − ε, 1.0) → COMMON's last. 22 catches.
- `fishing.magic_hunter`: Fishing 199 (unlock − 1), (tier total − ε, MIN), tail MIN → boots, unenchanted; Fishing 200,
  (…, enchant COMMON bound − ε), tail MIN → boots with a maximal set of pairwise-compatible COMMON-band enchantments
  vanilla allows on boots, each at its configured level; tail 1.0 → exactly one; enchant total + ε → none; lapis
  (COMMON[9]) under tail MIN → 20 lapis, nothing enchanted (not enchantable).
- `fishing.magic_hunter.rate`: every tier from Magic Hunter's unlock (tier 1 at 200, then tiers 2 – 8): enchant total
  − ε, tail 1.0 → exactly one COMMON-band enchantment; total + ε → none; tier 8: each band's bound − ε → one enchantment
  of that band at its level (or none, if no entry of the band fits boots; computed, not assumed). 21 catches.
- `fishing.shake` (a no-AI cow 3 blocks out, healed and put back each round): Fishing 149, ON → no drop, no damage, no
  XP; 150, (MIN, MIN) → a milk bucket, the cow down `min(max(10 / 4, 1), 10)`, Fishing + the Shake XP; (MIN, 1.0) →
  beef; OFF → nothing; a sheared sheep under (MIN, MIN) → nothing, an unsheared one → its first drop, then sheared.
- `fishing.shake.rate`: every rank at its unlock: (chance − ε, MIN) → milk; chance + ε → nothing. 16 reels.
- `fishing.ice_fishing` (the pool iced over at the surface): a cast lands on the ice; reel while looking at it. Fishing 49
  → no ice melts; 50 → the crosshair block and its 8 neighbours are water, every other ice block stands; 50 over dry
  ground (stone under the ice) → nothing melts.

**Mutation batches (fabric 26.3), predictions written before any run; disjoint by scenario within a batch.**
- **B1:** (a) `masterAnglerWaitTimes` passes `boatBonus = false` → `master_angler` only (boat round 90, 80 due);
  (b) `rollFishingTreasure` ignores Luck of the Sea → `treasure_hunter` only (the luck round finds nothing; `.rate`
  fishes with no luck); (c) `rollMagicHunterRarity` walks `getItemDropRate` → `magic_hunter` (enchant total + ε at tier
  1 is 6.13 %, inside the item table's 9.12 %: enchanted) + `magic_hunter.rate`; (d) Shake deals no damage →
  `shake` + `shake.rate` (corrected before any run: the harness's shake round checks the damage in both);
  (e) Ice Fishing melts the clicked block alone → `ice_fishing` only. **Predicted 7 fail / 1 pass**
  (`treasure_hunter.rate`).
- **B2:** (f) `getShakeChance` reads rank + 1 → `shake.rate` only (chance + ε still shakes; `shake` rank 1 ON / OFF
  unaffected); (g) the bucket pick always 0 → `treasure_hunter` (a nautilus shell for the book) + `.rate` (COMMON's last)
  + `magic_hunter` (boots for the lapis); (h) `resolveWaitCountdown` drops the Lure add-back → `master_angler` only (rank
  8 + Lure III stores 40 − 300: redrawn every tick, no countdown ever appears, FAIL). **Predicted 5 fail / 3 pass**
  (`magic_hunter.rate`, `shake`, `ice_fishing`).

**Proof:** commit 1: `RollDrawTest` red under its own mutation, gate 1 ×12, loader suites forced fresh, `releaseJars`
(new SHA anchor), gates 3 + 14 on the release jars ×4 loaders on 26.3 (as E1 / E2a). Commit 2: the wiki-reading tests
forced fresh, release SHA unchanged. Commit 3: `RollsTest` red under its own mutation, gate 1 ×12, loaders fresh, probe
jars fresh, release SHA = commit 1's, smoke on fabric 26.3, gate 15 `--only` the eight + C5a's two (their catch helper
moved) ×21, control ×4 (all ten FAIL), B1 + B2 as predicted.

**RESULT, commit 1 (session 86, 2026-11-12):** `RollDrawTest` 9/0 + `FishingManagerTest` 52/0 (new: index edges,
refusal, flat histogram, natural bounds; a roll of 100 wins nothing at any shipped tier); the no-clamp mutation of
`RollDraw.index` turned `anIndexIsTheDrawsShareOfTheBoundClampedToTheLastEntry` red (13 due, 14 seen), source
restored. Gate 1: 12 builds exit 0, 0 failures (common 2085 / 2081 / 2081 = E2b's + 5, fabric 54, neoforge 16, forge 21
×3); loader suites forced fresh 9/9, 0 stale; `releaseJars` exit 0, SHA moved (the new anchor, `sha-e3ac1.keep`:
26.3 `6af5f06d…`); gates 3 + 14 on fabric / quilt / neo / forge 26.3: 8/8 exit 0 (self-tests exit 0).

**RESULT, commit 2 (docs, session 86): `90f3ebe85`.** The common 26.3 suite run fresh, 0 failures; release SHA unchanged.

**RESULT, commit 3 (harness, session 86, 2026-11-12).** Smoke 1 (fabric 26.3): 9/10, Master Angler INCONCLUSIVE on
harness bugs (the cast-only helper waited for the client at the arena while it sat in a boat; that round's boat then
caught the next round's cast): fixed, smoke 2 2/2, every read wait 1 – 3 ticks under its bound. `RollsTest` red under a
wrapping `sequence` (0.25 seen, the 1.0 tail due), restored. **Chain 1:** gate 1 ×12 green (common 2087 / 2083 / 2083),
loaders fresh 9/9, release SHA = commit 1's; grid **17 / 21**: 🔴 the NeoForge 26.1 / 26.1.1 BETA clients crashed on
the first fishing tick (MixinExtras 0.5.3 `FactoryRedirectWrapper`: `ArrayList cannot be cast to AnnotationNode`):
NeoForge recompiles common's probe source on `gametestCompileClasspath`, which the M29 single-shape pin did not reach,
and the new `FishingListenerProbeMixin @Redirect` was written `at=[@At]` there (javap; common's own compile was
single). And forge 26.1.1 / 26.1.2: Shake's first reel dropped (the client's 4-tick right-click delay against a cast
that hooks a creature 3 blocks out in ~3 ticks). Control ×4: 0 / 10 on every cell. Mutations, exactly as predicted
(B1 corrected before the run): **B1** 7 fail / 1 pass (a: boat round 89 for 80; b: no luck treasure; c: enchanted past
the enchant total, 11 of 21 rate rounds; d: no damage, shake + rate; e: only the clicked ice melted; `.rate` of TH
passed); **B2** 5 fail / 3 pass (f: shook above the chance, 8 of 16; g: nautilus shell for the book, COMMON's first for
its last, boots for the lapis; h: rank-1 HIGH 600 for 570). Release SHA = commit 1's after. **Fixes:** the pin on
every `*CompileClasspath` (gradle/node-keys.gradle); new `NeoForgeProbeMixinShapeTest` over the gametest classes, red
under the old rule (names `FishingListenerProbeMixin`), green under the new; common's `MixinAnnotationShapeTest` also
reads the clientSmoke classes (passed under both rules: not the guard for this bug, says so); `ScenarioRegistryTest`
bootstraps Minecraft itself (a failed filtered run made Gradle schedule it FIRST in the next full run: 12 cascading
failures; closes the carried "red alone" row); Shake waits 6 ticks and re-presses the reel only while the hook is out.
**Chain 2:** gate 1 ×12 green (common 2089 / 2085 / 2085, neoforge 18), loaders fresh 9/9, probe jars rebuilt; the
in-chain shape check read 0 classes (a broken unzip glob, vacuous) and was redone by hand: 261 probe mixin classes,
18 widened injectors, 0 array-shaped, and the same check flags the old NeoForge class; release SHA = commit 1's;
**grid 21 / 21 cells × 10 / 10** (both NeoForge betas and both Forge cells included). Control ×4 (fabric / quilt /
neo / forge 26.3): 0 / 10 on every cell.
Mutations not re-run: the fixes change only the probe's annotation encoding and the reel timing, not mcMMO.

**NOT doing in E3a:** the diets, Lake Raider, Athlete, the Movement-Skills table (E3b); `Extra_Fish` on and
`Override_Vanilla_Treasures` off (shipped off / on; C5a covers the override); a book whitelist / blacklist (none
shipped); the overfishing punishment itself (C5a-era unit tests; the harness only steps around it); legacy's auto-recast
after Ice Fishing (documented deviation); telling MYTHIC from LEGENDARY by enchantment (E3-M4: identical lists).

### 87.E3b — the diets, Lake Raider, Athlete: measured (session 86, 2026-11-12, by reading the port, `legacy/`, the configs, `javap -c` on 26.1 / 26.3 `ServerPlayer`)

| # | question | answer |
|---|---|---|
| E3b-M1 | the diets | `FoodComponentMixin` (common, `FoodProperties#onConsume` TAIL) → `FoodListener`: after vanilla's own eat, a Farmer's food (baked potato, beetroot, bread, carrot, golden carrot, mushroom stew, pumpkin pie, cookie, melon slice, poisonous potato, potato, glow berries) adds the Herbalism `FarmersDiet` rank in food, a Fisherman's food (cod, salmon, tropical fish, cooked cod, cooked salmon; pufferfish deliberately not) the Fishing `FishermansDiet` rank; one or the other, never both. Saturation grows by `saturation × rank / nutrition`, clamped to the new food level; food clamps at 20. Ranks 1 – 5 at 200 … 1000 (RetroMode). Legacy identical (its two switch groups collapse, documented). `advanced.yml`'s `FishermansDiet.RankChange` / `FarmersDiet.RankChange` are read only by the validator: keys that change nothing (like E-M7), noted, not changed |
| E3b-M2 | Lake Raider | port-original (the Agility split). Breaking any block while the player's EYES are under water (`isUnderWater`), Swimming rank 1 (1000 RetroMode, the cap): a roll of `ChanceMax 15 % × min(level / 1000, 1)` (so 15 % at the only level it unlocks), then the block's EXCAVATION treasures walked in treasures.yml order, the first whose own static `Drop_Chance` roll passes drops; the treasure's Excavation level requirement is ignored and no XP is paid. Sand's walk: cake 0.05 % (level 750), soul sand 0.5 %, … Draws through `ProbabilityUtil` → `RollDraw` |
| E3b-M3 | Athlete | port-original. `HungerManagerExhaustionMixin` (common, `FoodData#addExhaustion` HEAD) scales EVERY exhaustion added while the server player is sprinting (ruling 18) by `1 − min(MaxExhaustionReduction 0.5, 0.95) × min(Parkour / 1000, 1)` from rank 1 (Parkour 150): 0.925 at 150, 0.5 at 1000. Vanilla 26.1 and 26.3 (javap `ServerPlayer`): on the ground while sprinting, `SPRINT_ONE_CM += cm` and exhaustion `0.1 × cm × 0.01`; a jump `JUMP += 1` and 0.2 sprinting, 0.05 not. So the stats restate the vanilla cost exactly |
| E3b-M4 | the controls | the diets' seam is cut by `ControlFoodProbeMixin` (E2a); Lake Raider rides the block-break forward the recorder cuts; Athlete's is a common mixin with no cut yet (new `ControlAthleteProbeMixin`) |
| E3b-M5 | 🔴 docs (E3-M8) | `wiki/Movement-Skills.md` Unlocks column: Athlete 50 → 150, Smash 150 → 1000, Snow Walker 100 → 450. Wiki Athlete rows say "sprinting costs less hunger" and nothing of ruling 18 |

### 87.E3b — plan, file by file

**Commit 1 (docs + a guard, no jar change):** `wiki/Movement-Skills.md` Unlocks column fixed, the Athlete row states
ruling 18; `wiki/Skills.md` Athlete row likewise. New `MovementSkillsWikiUnlocksTest` (common guards): every row of the
sub-skill table whose Unlocks cell is a number equals skillranks.yml's `RetroMode.Rank_1` for that skill (the "each of
the three" rows checked against all three skills), and every Parkour / Swimming / Flying key of skillranks.yml has a
row (a missing row fails, not just a wrong cell). Seen red on today's text first.

**Commit 2 (harness): `DietRaiderAthleteScenarios.java` (new), registry 139 → 144, `ControlAthleteProbeMixin` (new),
`FoodDataProbeAccessor` (new: `exhaustionLevel`).**
- `fishing.fishermans_diet`: every Fisherman's food at Fishing's top rank, Herbalism and Cooking 0, eaten from food 0
  saturation 0: food = nutrition + rank, saturation = min(vanilla's + saturation × rank / nutrition, food) (vanilla's
  values from the stack's own food component); cooked cod at one below rank 1 and at every rank's unlock; pufferfish at
  the top: vanilla; bread at Fishing's top, Herbalism 0: vanilla (never both). Nothing moves.
- `herbalism.farmers_diet`: the same for every Farmer's food; cooked cod at Herbalism's top, Fishing 0: vanilla.
- `swimming.lake_raider` (the player on the floor of the pool, eyes under water, sand placed beside them, broken by
  hand): Swimming 999, ON → only the sand; 1000, (MIN, MIN) → the sand + the cake (Excavation 0: the cake's 750 is
  ignored), nothing moves; (MIN, cake + ε, MIN) → the soul sand; OFF → only the sand; on land at 1000, ON → only the
  sand. Draws counted.
- `swimming.lake_raider.rate`: (15 % − ε, MIN) → the cake; 15 % + ε → only the sand.
- `parkour.athlete` (C7's runway): sprint 40 ticks at Parkour 149, 150 and 1000: the exhaustion added = 0.001 ×
  ΔSPRINT_ONE_CM × the multiplier (1 below rank 1); a sprint jump at 1000 adds 0.2 × 0.5 on top (ruling 18); a standing
  jump at 1000 adds 0.05 whole. The window is kept under vanilla's 4.0 rollover; Parkour's level must not move inside it.

**Mutations (fabric 26.3), predicted before any run.** **B1:** (a) `cooked_salmon` dropped from Fisherman's foods →
`fishermans_diet` only; (b) Farmer's Diet adds rank − 1 → `farmers_diet` only; (c) Lake Raider skips `isUnderWater` →
`lake_raider` only (the land round drops the cake); (d) Athlete skips `isSprinting` → `athlete` only (the standing jump
is discounted). **Predicted 4 fail / 1 pass** (`lake_raider.rate`). **B2:** (e) Lake Raider's main roll at twice the
chance → `lake_raider.rate` only; (f) Athlete's multiplier ignores the level (0.5 from rank 1) → `athlete` only (150 is
0.5, 0.925 due). **Predicted 2 fail / 3 pass.**

**Proof:** commit 1: the guard red on the old table, green after; the wiki tests forced fresh; release SHA unchanged.
Commit 2: gate 1 ×12, loaders fresh, probe jars fresh, release SHA = E3a commit 1's, smoke on fabric 26.3, gate 15
`--only` the five ×21, control ×4 (all five FAIL), B1 + B2 as predicted.

**RESULT, commit 1 (session 86, 2026-11-12):** `MovementSkillsWikiUnlocksTest` red on the old table ("Athlete
unlocks at Parkour 50; skillranks.yml Parkour.Athlete.RetroMode.Rank_1 ships 150"; the roster case passed: no row was
missing), green after the fix; the common 26.3 suite run fresh: 2078 tests, 0 failures. Docs + a test: no jar change.

**RESULT, commit 2 (harness, session 86, 2026-11-12).** Compiled first time; `ScenarioRegistryTest` green alone. Smoke 1
(fabric 26.3): 3/5, both Lake Raider scenarios FAIL on HARNESS: water refilling the broken sand's hole nudged the
player for 1.0 Swimming travel XP on two of five digs; now Swimming may move under 10 XP (every sand treasure's XP is
above it, required), everything else must not move. Smoke 2: 2/2. Chain: gate 1 ×12 green (common 2091 / 2087 /
2087), loaders fresh 9/9, probe jars rebuilt, shape check 279 mixin classes / 18 widened / 0 array, release SHA =
3f83a0410's; **grid 21 / 21 cells × 5 / 5**; control ×4: 0 / 5 on every cell; mutations exactly as predicted: **B1** 4
fail / 1 pass (a: cooked salmon at rank 5 ate as vanilla; b: 17 of 19 farmer bites one point short; c: the land dig
turned up treasure; d: the standing jump was discounted; `lake_raider.rate` passed); **B2** 2 fail / 3 pass (e: the
rate's "just above" dig drew 9 rolls for 1 due: the doubled chance passed and the treasure walk ran; f: Parkour 150
spent 0.5905 for 1.0924 due). Release SHA = commit 1's after. Athlete measured: 0.001 a cm at Parkour 149, 0.925 of it
at 150, 0.5 at 1000; a sprint jump's 0.2 halved, a standing jump's 0.05 whole (ruling 18).

**NOT doing in E3b:** Power Cook beside a diet (E2a); a diet food eaten at full hunger (vanilla's own clamp); Lake
Raider on every Excavation block (one block proves the walk; the tables are E2's era of `excavation.*`); Athlete while
swimming or crouching (no shipped behaviour differs).

### 87.E4 — Husbandry's sub-skills: measured (session 86, 2026-11-12, by reading the port, the configs, `wiki/Husbandry.md`)

Owner ruling 20: continue into E4 in the same run. Husbandry is a port-original skill, so "legacy identical" does not
apply: the bar is the code's own javadoc, the configs and `wiki/Husbandry.md`, and they agree on every number read
below (no docs defect found). **Split (my call): E4a = the breeding family (Multi-Breed, Twins, Accelerated Growth,
Selective Breeding), E4b = the harvest family (Bountiful Harvest, Beekeeper, Hidden Bounty, Brood).**

| # | sub-skill | measured (RetroMode; every roll through `ProbabilityUtil` → `RollDraw`) |
|---|---|---|
| E4-M1 | Multi-Breed | rank 1 at 1. Feeding one adult its breeding item also sets in love every OTHER alive adult (`age == 0`, `canFallInLove`) of the SAME type whose box meets the fed one's box inflated by `4 + 36 × min(L / 1000, 1)` blocks, hard-capped at 40 (`onLovePlayer`, a re-entry guard so the spread does not spread). No roll |
| E4-M2 | Twins | rank 1 at 1; `25 % × min(L / 1000, 1)`. A won roll makes a second baby of the same pair (`getBreedOffspring`), set baby, placed at the parent, claimed (bred-by + Accelerated Growth) like the first. Egg-layers (no child entity) never twin |
| E4-M3 | Accelerated Growth | rank 1 at 150. Passive: a bred baby's age becomes `max(round(age × (1 − 0.30 × min(L / 1000, 1))), …)`, floored at −1 (never an adult at birth). Active: a player's feed of a baby (`onGrowthApplied`) doubles the growth seconds on a `25 % × min(L / 1000, 1)` roll |
| E4-M4 | Selective Breeding | rank 1 at 250. A horse-family foal's three rolled attributes (`createOffspringAttribute`, `allow = 3`) become `v + b × (max − v)`, `b = 0.25 × min(L / 1000, 1)`, `v` clamped to `[min, max]` first; only when the breeding was a player's (`getLoveCause`) |
| E4-M5 | Bountiful Harvest | rank 1 at 1. Shear: a `50 % × min(L / 1000, 1)` roll drops every sheared stack twice; the shears' damage is skipped on a separate static `25 % × …` roll. Hive (comb or bottle): one extra helping on the same main roll. Brush: doubled drop |
| E4-M6 | Beekeeper | rank 1 at 100. Binary: a hive harvest with no campfire leaves the bees calm (`hiveHarvestLeavesBeesCalm`). Plus `30 % × …` for one more helping, stacking with Bountiful Harvest |
| E4-M7 | Hidden Bounty | rank 1 at 300; `20 % × …` main roll, then treasures.yml `Husbandry.<verb>` walked in order, each with its own static `Drop_Chance` (and level requirement), into the inventory, paying its XP |
| E4-M8 | Brood | rank 1 at 200. A thrown egg's 1-in-8 hatch roll forced on a `35 % × …` roll (`EggHatchMixin`, ordinal 0), and its 1-in-32 four-chick roll on a static `20 % × …` roll (ordinal 1); only for a player's egg |

### 87.E4a — plan, file by file (the breeding family)

**One commit (harness only): `HusbandryBreedScenarios.java` (new), five scenarios, registry 144 → 149.** Reuses C5b's `Husbandry`
(`spawn`, `prepare`, `food`, `scoredBreeding` pieces, `newborns`). Every radius, chance, factor and bias restated from
the loaded advanced.yml / skillranks.yml, vanilla's feed formula read from vanilla (`AgeableMob`'s own static).
- `husbandry.multi_breed`: cows on a line from the fed one. Husbandry 0 (locked): only the fed cow loves. At 1 and at
  500: a cow whose box is 0.5 inside the restated radius loves, one 0.5 outside does not; a calf and a pig inside do
  not; nothing else moves (no XP for a love).
- `husbandry.twins`: one real breeding (C5b's client feeds), rolls ON at Husbandry 1000: two calves, both baby; OFF:
  one. `husbandry.twins.rate`: at 1000, `0.25 − ε` → two, `0.25 + ε` → one.
- `husbandry.accelerated_growth`: a breeding at 149 → the calf at vanilla's −24000; at 150 and 1000 → the restated
  shortened age; a feed of a calf (ON) at 1000 → age moves by twice vanilla's `getSpeedUpSecondsWhenFeeding × 20`, OFF
  → once; at 149, ON → once.
- `husbandry.selective_breeding`: two horses bred by the player at 249, 250 and 1000; a probe records each
  `applyStatBias` (in, min, max, out): three calls per foal, each `out` = the restated bias, and the foal's base
  movement speed / jump strength / max health are exactly the three `out`s (the seam reaches the world).

**Mutations (fabric 26.3), predicted before any run, disjoint by scenario:** **B1:** (a) Multi-Breed's same-type
check dropped → `multi_breed` only (the pig loves); (b) Twins rolled against its chance × 2 → `twins.rate` only
(`0.25 + ε` twins; `twins` ON / OFF unaffected); (c) Accelerated Growth's acceleration ignores the level (0.30 from
rank 1) → `accelerated_growth` only (150's calf too young); (d) Selective Breeding's bias multiplies `v` instead of
`max − v` → `selective_breeding` only. **Predicted 4 fail / 1 pass** (`twins`). **B2:** (e) the active feed double
ignores its roll (always doubles) → `accelerated_growth` only (the OFF feed doubles); (f) Multi-Breed's radius ignores
the level (40 from rank 1) → `multi_breed` only. **Predicted 2 fail / 3 pass.**

**RESULT (session 86, 2026-11-12):** compiled first time, `ScenarioRegistryTest` green alone; smoke 1 (fabric 26.3)
5/5 (radius 4.036 at Husbandry 1, 22.000 at 500). Chain: gate 1 ×12 green (common 2091 / 2087 / 2087), loaders fresh
9/9, probe jars single-shaped (288 classes, 18 widened, 0 array), release SHA = 3f83a0410's; **grid 21 / 21 cells × 5 /
5**; control ×4: 0 / 5 on every cell; mutations exactly as predicted: **B1** 4 fail / 1 pass (a: the pig 3.90 blocks
off loved; b: the doubled chance twinned just above 0.25; c: Husbandry 150's calf born too young; d: a roll of 24.12 in
[15, 30] came out 25.62 at 250; `twins` passed); **B2** 2 fail / 3 pass (e: the OFF feeds at 150 and 1000 doubled; f:
a cow 5.44 blocks off loved at Husbandry 1). Release SHA = commit 1's after.

**NOT doing in E4a:** a Multi-Breed radius past 40 (the clamp is unit-tested); llamas and other horse-family species
(one horse proves the seam); egg-layers' twins (E4-M2 says none).

### 87.E4b — the harvest family: measured (session 87, 2026-11-12, by reading the port, the configs, treasures.yml, `wiki/Husbandry.md`, `plans/`)

The draft plan (written while E4a's chain ran) was measured against the code before any edit. Two defects, one plan
error:

| # | measured | verdict |
|---|---|---|
| E4b-M1 | 🔴 **Milking never rolls Bountiful Harvest.** `onMilked` pays the verb and rolls Hidden Bounty only; `rollBonusHarvestDrop` is never called, so Herdsman's Call (which forces that roll) never doubles milk either. The wiki (Bountiful Harvest "all four verbs", Skills.md row, Herdsman's Call "all four harvest verbs"), `PLAYTEST_G` HU59 + HU82 and `plans/completed/husbandry.md` stage 4 ("three verbs, one path") all say it does | **Owner ruling 21 (session 87): fix the code.** A won roll gives one more copy of what vanilla handed over (milk bucket, mushroom stew, suspicious stew with its effects), behind the same harvest cooldown as the XP. No durability roll: a bucket has none |
| E4b-M2 | 🔴 The wiki's Hidden Bounty table (and Skills.md's row) leave out **Leather ×1, 12 %, level 0, Milk**, which treasures.yml ships | docs fix + a guard test against treasures.yml |
| E4b-M3 | The draft said "a milk yields nothing at 300 (Milk lists only the name tag)": wrong, Milk lists the name tag (500) **and Leather (0)** | plan error, corrected below |
| E4b-M4 | Draw order per harvest (every rank-locked sub-skill short-circuits before drawing; every reached roll draws once). **Shear:** Hidden Bounty main → its treasures (only those whose level is reached, in file order, until one wins) → Bountiful main → (in `mobInteract` / NeoForge + Forge `ShearsItem`, after the loot) durability save. **Hive, shears:** Bountiful → Beekeeper → Hidden Bounty main → treasures → durability save. **Hive, bottle:** the same, no save. **Brush:** Bountiful → Hidden Bounty main → treasures → save. **Milk (after the fix):** Bountiful → Hidden Bounty main → treasures. **Egg:** Brood hatch (`ordinal 0`) → only if it hatched, the four-chick roll (`ordinal 1`) | the scenarios pin each draw by position (`Rolls.sequence`) and assert the forced-draw count |
| E4b-M5 | Vanilla yields: a snow golem's shear = 1 carved pumpkin, an armadillo's brush = 1 scute (no condition), a bottle = 1 honey bottle: fixed counts. A sheep's wool count is vanilla-random | the shear rounds use the **snow golem**: same funnel (`forEachShearedItem`), same NeoForge / Forge `ShearsItem` route as the sheep, and a count that doubles visibly. The hive's comb count is read from a no-bonus round, never restated |
| E4b-M6 | Beekeeper's binary half is vanilla's campfire branch; without it vanilla angers nearby bees (only when the hive holds bees) and drives its occupants out (EMERGENCY). ⚠️ Measured in smoke 2: on the arena's PEACEFUL **no bee keeps a target**, the released one included, so anger cannot be observed | asserted on the branch itself: a hive holding one bee keeps it (Beekeeper) or empties with one bee out (vanilla) |

### 87.E4b — plan, file by file (my calls under the delegation; decisions.md 2026-11-12 "§87.E4b")

**Commit 1 (ships): milking rolls Bountiful Harvest (ruling 21).**
- `CowMilkMixin` / `MooshroomStewMixin`: `@Inject` at `createFilledResult` → `@ModifyArg(index = 2)` on the same
  call (full-argument handler), so the hook sees the stack vanilla hands over; it returns it unchanged. Same point in
  the method, same `allow = 1`.
- `HusbandryListener.onMilked(Entity, Player, ItemStack result)`: inside the cooldown, after `onMilk()`, a won
  `rollBonusHarvestDrop()` gives `result.copy()` (`giveOrDrop`), then Hidden Bounty as before.
- `HusbandryListenerTest`: every `onMilked` call passes a milk bucket; new: a won roll hands over a separate copy, a
  lost one nothing, inside the cooldown no roll at all, a stew's copy keeps its components, Herdsman's Call doubles.
- `ControlHusbandryProbeMixin.onMilked` (harness): the new signature, or the probe jars fail to apply.
- Proof: gate 1 ×12, loader suites fresh, release jar SHA moves (new anchor), gates 3 + 14 on the four 26.3 cells.
- **RESULT (session 87):** the 4 new tests red with the bonus line removed (restored byte-exact); gate 1 ×12 green
  (common 2095 / 2091 / 2091), loader suites fresh 9 / 9; `mixin-allow-audit --check` rc 0 on 26.3 / 26.2 / 26.1.2
  (both milk `@ModifyArg`s computed 1 per target); release SHA moved (anchor `sha-e4bc1.keep`); gates 3 + 14 exit 0 on
  Fabric, Quilt, NeoForge and Forge 26.3 (self-tests exit 0).

**Commit 2 (docs):** wiki/Husbandry.md (Bountiful Harvest: milk's helping, one roll there; Hidden Bounty table +
Leather), wiki/Skills.md (Hidden Bounty row); `HusbandryWikiTreasuresTest` holds the table to treasures.yml's
`Husbandry` section (item, amount, chance, Retro_Mode level, verbs), seen red on the old table first.
**RESULT (session 87):** the guard red on the old table for exactly `[Husbandry.LEATHER]` (the four rows it did list
matched); after the edits every wiki-reading guard forced fresh, green: 4 common suites, 11 tests, and fabric's
`ModContactLinksTest` 5 / 5.

**Commit 3 (harness): `HusbandryHarvestScenarios.java` (new), seven scenarios, registry 149 → 156.**
`BroodProbeMixin` (common mixin on `HusbandryListener`, `remap = false`): while a scenario pins it, the `roll` argument
of `onEggHatchRoll` / `onFullClutchRoll` is forced to 1 (vanilla's own 1-in-8 and 1-in-32 miss, so only mcMMO can
hatch or make four), and each call is counted. `ControlHusbandryProbeMixin` gains the cuts this stop needs:
`onShearToolDamaged`, `onHiveToolDamaged`, `onBrushToolDamaged`, `hiveHarvestLeavesBeesCalm`, `onEggHatchRoll` and
`onFullClutchRoll` (the egg cuts return the pinned miss). Levels and chances restated from the loaded skillranks.yml,
advanced.yml and treasures.yml; nothing asked of `HusbandryManager`.
- `husbandry.bountiful_harvest`: a snow golem sheared by the client at Husbandry 0 under ON → 1 pumpkin, shears worn;
  at 1000, (HB miss, Bountiful MIN, save MIN) → 2, shears unworn; all 1.0 → 1, worn. A full hive at 1000, shears and
  bottle: a no-bonus round reads vanilla's yield, (Bountiful MIN, rest 1.0) yields twice it. An armadillo at 1000,
  (Bountiful MIN, HB miss, save MIN) → 2 scutes, brush unworn. A cow at 1000: (Bountiful MIN) → 2 milk buckets; all
  1.0 → 1. A mooshroom's stew the same.
- `husbandry.bountiful_harvest.rate`: the snow golem at 1000, (1.0, `0.50 − ε`, `0.25 − ε`) → 2, unworn; (1.0,
  `0.50 + ε`, `0.25 + ε`) → 1, worn.
- `husbandry.beekeeper`: a full hive holding one bee, no campfire, bottle: at 99 the bee is driven out (0 in, 1 out);
  at 100 it stays (1 in, 0 out). At 1000, (Bountiful 1.0, Beekeeper MIN) → vanilla's yield + 1; (MIN, MIN) → + 2 (the two stack).
- `husbandry.hidden_bounty`: a snow golem at 299 under ON → no treasure; at 300, (HB MIN, String MIN) → 2 string and
  the treasure's XP on top of Shear's (the name tag, 500, draws nothing); at 1000, (HB MIN, Name Tag MIN) → a name tag;
  all 1.0 → nothing. A cow at 300, (Bountiful 1.0, HB MIN, Leather MIN) → leather.
- `husbandry.hidden_bounty.rate`: the snow golem at 1000: (`0.20 − ε`, MIN) → name tag; (`0.20 + ε`) → nothing, one
  draw; (MIN, `0.04 − ε`) → name tag; (MIN, `0.04 + ε`, String 1.0) → nothing.
- `husbandry.brood`: one egg per round thrown by the client (a real use packet), vanilla pinned: at 199 under ON → no
  chick and no draw; at 200, ON → 4 chicks; (MIN, 1.0) → 1; OFF → 0.
- `husbandry.brood.rate`: at 1000: (`0.35 − ε`, 1.0) → 1 chick; (`0.35 + ε`) → 0; (MIN, `0.20 − ε`) → 4; (MIN, `0.20
  + ε`) → 1.

**Mutations (fabric 26.3), predicted before any run, disjoint by scenario** (`mute4b_edits.py`): **B1:** (a) a brush's
durability save never rolls → `bountiful_harvest` only (the brush is worn, one draw short); (b) Hidden Bounty's main
chance × 1.5 → `hidden_bounty.rate` only (`0.20 + ε` finds the name tag); (c) Beekeeper's calm ignores the level →
`beekeeper` only (at 99 the bees stay calm); (d) Brood's hatch roll ignores the rank gate → `brood` only (199 hatches).
**Predicted 4 fail / 3 pass.** **B2:** (e) Bountiful Harvest's chance × 1.5 → `bountiful_harvest.rate` only (`0.50 +
ε` doubles); (f) Hidden Bounty walks treasures ignoring their level → `hidden_bounty` only (300 finds the name tag, not
string; the cow finds the name tag, not leather); (g) the four-chick chance halved → `brood.rate` only (`0.20 − ε` makes
one). **Predicted 3 fail / 4 pass.** Each multiplier keeps every 1.0 draw a miss, so no other scenario moves.

**RESULT (session 87, 2026-11-12):** compiled on all three nodes first time; `ScenarioRegistryTest` 3 / 3 (registry
156). Smoke 1 (fabric 26.3) 6 / 7: Beekeeper's vanilla half asserted a bee's anger, and on PEACEFUL no bee keeps a
target (measured, smoke 2: the hive DID empty) → the branch is read off the hive (E4b-M6, gotchas.md); smoke 3 PASS.
Chain run 1: gate 1 ×12 green (common 2097 / 2093 / 2093), loaders fresh 9 / 9, probe jars 9 fresh, shape 297 classes /
36 widened / 0 bad, release SHA = commit 1's; grid **20 / 21** (quilt 26.3: one Brood egg never left the hand, a
swallowed use: the throw now retries like `Actions.useItemOn`, at most 3, each resend named); control ×4 0 / 7;
mutations exactly as predicted. **Run 2 (the committed code):** gate 1 + loaders + probe jars green again, **grid 21 /
21 cells × 7 / 7** (one interact resent on quilt 26.1.2, named), **control ×4 0 / 7**, **B1** fail = bountiful_harvest,
beekeeper, hidden_bounty.rate, brood; **B2** fail = bountiful_harvest.rate, hidden_bounty, brood.rate: exactly the
prediction; every edit restored byte-exact, release SHA = commit 1's before and after.

**NOT doing in E4b:** the sheep's wool (random count; the snow golem carries the same funnel); bucket-mob milking
(no Husbandry verb); a Hidden Bounty sweep of every verb × treasure (treasure selection is unit-tested; the scenarios
prove the seam on two verbs); a stew's suspicious effects in game (the copy is unit-tested).

### 87.E5 — movement passives, Roll, Dodge, Iron Skin: measured (session 88, 2026-11-12, by reading the port, `legacy/`, the configs, the wiki, `javap -c` on 26.1 – 26.3 `LivingEntity` and 26.3 `Attributes`)

87.E4b was accepted ("continue with the project", session 88).

| # | measured | verdict |
|---|---|---|
| E5-M1 | 🔴 **Flying's Fleet Footed and Glide compound every tick.** `LivingEntityGlideMixin` scales the return of `updateFallFlyingMovement`, which `travelFallFlying` stores (`setDeltaMovement`) and reads back the next tick. Horizontal ×(1 + 0.15 × min(L / 1000, 1)) per tick against vanilla's 0.99 drag grows without bound from Flying 68 (0.99 × (1 + b) > 1 ⇔ b > 0.0101); Glide's ×(1 − r) on a downward velocity compounds into a near-hover (at pitch 0 and r = 0.5 the terminal descent is about 1/50 of vanilla's), not "50 % more slowly". `flying.xp.glide` glides at Flying 1, so nothing saw it | **Owner ruling 22 (session 88): scale the step.** Both bonuses go into the tick's displacement (the argument of `travelFallFlying`'s one `move(MoverType, Vec3)` call, one per version on 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3); vanilla's velocity is untouched, so nothing compounds |
| E5-M2 | ⚠️ `GlideListener` runs on the **client thread** too (a common mixin on `LivingEntity`) and reads ranks through `RankUtils`, whose cache is a plain `HashMap`, filled lazily and nulled on a reload: the exact race `PowderSnowBlockMixin`'s javadoc refuses for Snow Walker | my call: the server tick publishes the two glide factors (a concurrent map, written only on change, dropped on quit and stop); both sides read only the map |
| E5-M3 | Graceful Roll: wiki (Skills.md, Movement-Skills.md) and advanced.yml say it negates twice the damage. The code, like legacy `Roll#rollCheck`, negates `DamageThreshold × 2` = 14 on both; Graceful only doubles the chance | **Owner ruling 23 (session 88): fix the docs.** E5b |
| E5-M4 | Every attribute the passives write (`movement_speed`, `water_movement_efficiency`, `sneaking_speed`, `armor`) is `setSyncable(true)` on 26.3, and player movement is the client's own | each scenario measures the client's movement (or the damage taken), not only the server's attribute |
| E5-M5 | Dodge's XP cap: legacy never stamps its tracker (a first dodge takes the `else`, which pays and stamps nothing), so upstream pays forever; the port stamps from the first pay, 6 awards per mob | kept (the cap is the intended design); E5b asserts it |
| E5-M6 | Second Wind's Limitless is a one-shot burst (`SecondWindListener`), not a per-tick factor | not affected by E5-M1 |
| E5-M7 | Docs nits: Skills.md's Dodge row leaves out that it is a chance; Fleet Footed (land) works only while sprinting; Padfoot "almost as fast as you walk" vs advanced.yml + Stealth.md "exactly walking speed" | E5b's docs commit |

**Split (my call): E5a = the air + water family** (Fleet Footed air + Glide with ruling 22's fix, Fleet Footed water, Lead
Lungs, Solar Wings); **E5b = the land family** (Fleet Footed land, Snow Walker, Roll + Graceful Roll, Dodge, Padfoot, Iron
Skin) + ruling 23's docs.

### 87.E5a — plan, file by file (my calls under the delegation; decisions.md 2026-11-12 "§87.E5a")

**Commit 1 (ships): ruling 22 + E5-M2.**
- `LivingEntityGlideMixin`: `@ModifyExpressionValue` on `updateFallFlyingMovement` → `@ModifyArg(index = 1)` on
  `travelFallFlying`'s `move(MoverType, Vec3)` call, `allow = 1`. The handler returns the scaled step; the stored
  velocity stays vanilla's.
- `GlideListener`: `scaleGlideStep(LivingEntity, Vec3)` reads the published factors (`publish(UUID, forwardBonus,
  descentReduction)`, `forget(UUID)`, `clear()`); `scale(Vec3, forward, descent)` is the pure math: x / z × (1 +
  forward), y × (1 − descent) only while y < 0; the same instance back when nothing applies.
- `PlayerMovementTracker`: `tickPlayer` publishes after Solar Wings (written only on change), `onQuit` forgets,
  `clear()` clears.
- `GlideListenerTest` (new): the math, upward motion untouched, nothing published → the same instance, a non-player
  untouched, publish / forget / clear, a 0 / 0 publish removes. Seen red against the old listener.
- Proof: gate 1 ×12, loader suites fresh, `mixin-allow-audit --check` on the three nodes, release SHA moves (new
  anchor), gates 3 + 14 on the four 26.3 cells.
- **RESULT (session 88):** `GlideListenerTest` 9 / 9, 1 red with upward motion scaled too (restored byte-exact); gate 1
  ×12 green (common 2106 / 2102 / 2102), loader suites fresh 9 / 9; `mixin-allow-audit --check` rc 0 on 26.3 / 26.2 /
  26.1.2 (the `@ModifyArg` computed 1); release SHA moved (anchor `sha-e5ac1.keep`); gates 3 + 14 exit 0 on Fabric,
  Quilt, NeoForge and Forge 26.3 (self-tests exit 0).

**Commit 2 (docs):** wiki/Movement-Skills.md + wiki/Skills.md: Fleet Footed (air) and Glide move you farther / drop you
less each tick; your momentum is vanilla's, so they never build on themselves.
**RESULT (session 88):** commit 1 = `031208b04`. Both pages also carry the "v1.5.2 and older" caveat (one wiki serves
every band). Every wiki-reading guard forced fresh, green: 4 common suites (11 tests) and fabric's `ModContactLinksTest`
5 / 5.

**Commit 3 (harness): `FlyingSwimmingScenarios.java` (new), four scenarios, registry 156 → 160.** Control cuts:
`ControlGlideProbeMixin` (`GlideListener.scaleGlideStep` → the step), `ControlMovementProbeMixin` +=
`consumeLeadLungsAirTopUp` → 0 and `getSolarWingsRepairAmount` → 0, `ControlAttributeProbeMixin`
(`SkillAttributeService.set` → 0, which E5b's land scenarios reuse). `ConfigOverrides.setAdvanced`. Every factor
restated from the loaded advanced.yml / skillranks.yml (`MaxBonus × min(L / MaxBonusLevel, 1)`, 0 below the unlock).
- `flying.glide.step`: `flying.xp.glide`'s glide (a real jump press, pitch 20° down) at Flying 0, 299 and 1000, one
  glide each, ≥ 30 gliding ticks. The client records every tick (its position change, its velocity after the tick):
  each tick with a horizontal velocity > 0.05 has Δh / v_h = 1 + F(L) ± 1e-6; each with v_y < −0.01 has Δy / v_y = 1
  − G(L) ± 1e-6. At 0 both are 1; at 299 Fleet Footed applies and Glide (unlock 300) does not; at 1000 both. The old
  mixin fails it (it moved by the stored velocity: Δ / v = 1).
- `swimming.fleet_footed`: the channel floor, forward only, 80 ticks at Swimming 0 and at 1000: the server's
  `water_movement_efficiency` = base + the restated bonus in water at 1000, the base at 0, the client's equal to the
  server's; speed ratio ≥ 1.4 (measured, noted); out of the water the modifier is gone.
- `swimming.lead_lungs`: a 1 × 1 water shaft 3 deep under a stone cap, the player at its floor; air over 100 ticks at
  Swimming 299, 300 and 1000: 299 drains exactly 100; 300 and 1000 drain `100 − ⌊100 p⌋ − {0, 1}` (the carried
  fraction), p restated.
- `flying.solar_wings`: `IntervalTicks` overridden to 20 (restored at reset; the shipped 100 is a pace, the seam is the
  same); an elytra worn at damage 100, time 6000, clear weather, open sky. At Flying 1000 on the ground every repair is
  −2 and repairs are 20 ticks apart (≥ 3 in 70 ticks); in the air (survival fly ability) −1; at 999 none in 70 ticks;
  at night (18000) at 1000 none.

**Mutations (fabric 26.3), predicted before any run, disjoint by scenario:** **B1:** (a) the step's forward scale
doubled (1 + 2F) → `glide.step` only; (b) Lead Lungs ignores its rank → `lead_lungs` only (299 tops up); (c) Solar
Wings ignores the grounded multiplier → `solar_wings` only (grounded −1). **Predicted 3 fail / 1 pass.** **B2:** (d)
Fleet Footed water reads the LAND medium's bonus slot (never set in water) → `fleet_footed` only; (e) Glide ignores
its unlock → `glide.step` only (299 descends less). **Predicted 2 fail / 2 pass.**

**RESULT (session 88, 2026-11-13):** commits 1 `031208b04` + 2 `a0bfa36be`. Compiled on all three nodes; smoke 1 died at
launch: `flying.solar_wings` read skillranks.yml while the registry was BUILT, before mcMMO loads a config (the round's
level is now read when it runs; new guard `ScenarioRegistryTest#theRegistryBuildsBeforeMcMMOLoadsAnyConfig`, red with
the eager read, green without, any class order; gotchas.md). Smoke 2: 2 PASS, 2 INCONCLUSIVE on the scenarios' own
precondition: the glide and the swim paid enough travel XP to take Flying / Swimming 0 → 1, where Fleet Footed unlocks.
Those rounds now freeze travel XP (`TravelXp`, honoured by `ControlMovementProbeMixin`, reset per scenario). Smoke 3 4 /
4: every gliding tick's step = velocity × 1.00000 / 1.04485 / 1.15000 across and 1 / 1 / 0.5 down at Flying 0 / 299 /
1000, top speed 1.74 b/tick at every level (vanilla's momentum, nothing compounds); swim ×1.88; air restored 22 and 75
vs 22.725 and 75.75; Solar Wings 6 / 3 / 0 / 0. Chain: gate 1 ×12 green (common 2107 / 2103 / 2103), loaders fresh 9 /
9, probe jars 9 fresh, shape 315 classes / 45 widened / 0 bad, release SHA = commit 1's; **grid 21 / 21 cells × 4 / 4**;
**control ×4 0 / 4**; **B1** fail = glide.step, lead_lungs, solar_wings (fleet_footed passed); **B2** fail = glide.step
(Glide at 299), fleet_footed: exactly the prediction; every edit restored byte-exact, release SHA = commit 1's after.

**NOT doing in E5a:** rocket boosts (vanilla velocity; the step scale covers them); Respiration / `oxygen_bonus`;
Depth Strider at the 1.0 cap; Solar Wings keeping its count through a tunnel; Limitless (D1, E5-M6).

### 87.E5b — the land family: measured + plan, file by file (session 89, 2026-11-13; my calls under the delegation; decisions.md 2026-11-13 "§87.E5b")

87.E5a was accepted ("continue with the project", session 89). **No owner question:** every gap below is legacy-identical
code whose docs misstate it, or was already ruled (22, 23, E5-M5). Measured by reading the port, `legacy/`, the three
configs and the wiki.

| # | measured | verdict |
|---|---|---|
| E5b-M1 | Roll: `rollCheck` negates `DamageThreshold × 2` = 14 standing or crouched; Graceful only doubles the chance (`getGracefulRollProbability`, legacy verbatim). Chance = `ChanceMax` 100 % × min(L / 1000, 1) on Parkour, no ranks. A survived roll pays `int(min(20, d) × Roll 600)`, a non-roll `× Fall 600`, on the full pre-roll d; the 3 s Roll-XP cooldown and the landing history gate both | ruling 23: docs |
| E5b-M2 | Dodge: chance 20 % × min(L / 1000, 1), rank 1 at Parkour 1; the hit becomes max(d / 2, 1); never when that is still fatal or while a shield is raised. XP = d × 800 (no damage cap, legacy), only from a `Mob`, 6 awards per mob under `ExploitFix.Movement` (E5-M5), none within 5 s of a respawn | docs: say it is a chance (E5-M7) |
| E5b-M3 | 🔴 docs: Movement-Skills.md "Other XP sources" calls Dodge 800 / Roll 600 / Fall 600 **flat awards**. Each is per point of damage (Roll and Fall to 20): a 17-damage fall pays 10,200 before multipliers, not 600 | docs |
| E5b-M4 | Fleet Footed (land): `movement_speed` × (1 + 0.20 × min(L / 1000, 1)), ADD_MULTIPLIED_TOTAL on top of vanilla's sprint, only while `classifyMedium` = LAND (sprinting, not crouched, not in water, not gliding); unlock Parkour 1. Skills.md and Movement-Skills.md say "move faster on land" | docs (E5-M7) |
| E5b-M5 | Padfoot: `sneaking_speed` + 0.7 × min(L / 1000, 1) (vanilla 0.3, clamped at 1.0), Stealth rank 1 at 1, set only while `isShiftKeyDown`. 0.3 + 0.7 = 1.0: advanced.yml and Stealth.md's body say "exactly walking speed", Skills.md and Stealth.md's heading line say "almost" | docs, from what `stealth.padfoot` measures |
| E5b-M6 | Iron Skin: `armor` + 7 / 11 / 15 / 20 at Unarmored 100 / 200 / 500 / 1000 (RetroMode ranks), only with all four HUMANOID_ARMOR slots empty (an elytra is in one: the wiki's "all four armour slots" holds) | none |
| E5b-M7 | Snow Walker: a set published from the server tick, read by `PowderSnowBlockMixin` on both sides; Parkour 450. The tick sweep runs under the unhooked control, so the control needs its own cut | `ControlSnowWalkerProbeMixin` |
| E5b-M8 | advanced.yml's Roll comment ("graceful roll doubles this number") is ruling 23's lie too, and advanced.yml ships in the jar | fixed in commit 1, so commit 1 moves the release SHA |

**Commit 1 (docs, ships advanced.yml's comment):** Skills.md Parkour rows: Dodge = a chance (up to 20 % at Parkour
1000) to halve an attack; Roll = negates up to 14 fall damage, Graceful doubles the odds, never the damage; Fleet Footed
= faster while sprinting, up to 20 % at Parkour 1000. Movement-Skills.md: the Dodge, Roll and Fleet Footed rows the same;
the XP table says per point of damage (Roll and Fall up to 20). Padfoot (Skills.md, Stealth.md's line) from the measured
ratio. advanced.yml's Roll comment. New guard `MovementWikiRollDodgeTest` (common): both pages' Roll rows state
`DamageThreshold × 2` from the loaded advanced.yml and never "twice the damage"; the Dodge rows state its `ChanceMax`;
the XP table says per point of damage. Seen red on the old pages first. Proof: gate 1 ×12, wiki guards forced fresh,
release SHA moves (anchor `sha-e5bc1.keep`), gates 3 + 14 on the four 26.3 cells.
**RESULT (session 89):** also fixed: the locale's Roll mechanics / tips / Graceful description (the same lie),
Dodge's description (a chance), the XP table's Feather Falling line (it multiplies Roll and Fall only, never Dodge), and
Padfoot's "almost" in Skills.md, Stealth.md and the locale (gate 15 measured the sneak at x1.00000 the walk at Stealth
1000). `MovementWikiRollDodgeTest` 6 / 6 red on HEAD's docs (each for its own claim), 6 / 6 green after. Gate 1 x12 green
(common 2113 / 2109 / 2109; it ran on the tree with commit 2's harness already applied, which commit 1's files do not
read), loader suites forced fresh 9 / 9, release SHA moved (anchor `sha-e5bc1.keep`), gates 3 + 14 exit 0 on Fabric,
Quilt, NeoForge and Forge 26.3 (self-tests exit 0).

**Commit 2 (harness): `LandPassiveScenarios.java` (new), six scenarios, registry 160 → 166.** Every factor restated from
the loaded advanced.yml / skillranks.yml (0 below the unlock), nothing asked of mcMMO's managers. Control cuts:
`ControlAttributeProbeMixin` (exists: Fleet Footed, Padfoot, Iron Skin), `ControlSnowWalkerProbeMixin` (new:
`PlayerMovementTracker.canWalkOnPowderSnow` → false), Roll and Dodge ride the damage forward (unhooked already).
`TravelXp` also freezes Stealth's sneak XP (`StealthManager.onSneakTick`).
- `parkour.fleet_footed`: the runway, travel XP frozen, Parkour 0 / 500 / 1000, a 60-tick sprint each: the server's
  modifier = F(L); the client's `movement_speed` = the server's; the client's steady ground speed (ticks 30 – 60) / Parkour
  0's = 1 + F(L) ± 0.002. At 1000 a walk (no sprint): no modifier, and the walk's speed = Parkour 0's walk ± 0.002.
- `parkour.snow_walker`: a powder-snow strip set into the runway floor, bare feet, a walk across it at Parkour 449 and
  450: at 449 the client sinks (feet below the floor top, `isInPowderSnow` on some tick); at 450 its feet stay at the top
  on every tick over the strip and it is never in the snow; the server agrees.
- `parkour.roll`: Parkour 300 (p = 0.3, Graceful 0.6), 20-block falls (17 damage) onto fresh blocks, the Roll-XP
  cooldown cleared before each: draw p − ε standing → 3 taken; p + ε standing → 17; 2p − ε crouched → 3 (Graceful
  negates the same 14); 2p + ε crouched → 17. Every fall pays `int(17 × 600)` scaled; nothing but Parkour moves.
- `parkour.dodge`: NORMAL, bare, Parkour 500 (p = 0.1), zombie strikes: draw p + ε → the full d, no Parkour XP; p − ε →
  max(d / 2, 1), d × 800 scaled. Then dodged strikes from the same zombie: 6 paid in all, the 7th still halves and pays 0;
  a second zombie's dodged strike pays.
- `stealth.padfoot`: the runway, sneak XP frozen, Stealth 0 / 500 / 1000, a 60-tick sneak each: the server's modifier =
  P(L); the client's `sneaking_speed` = 0.3 + P(L); its steady sneak speed / the Stealth-0 walk = 0.3 + P(L) ± 0.002 (1.0
  at 1000). Walking at 1000: no modifier.
- `unarmored.iron_skin`: NORMAL, bare, Unarmored 99 / 100 / 200 / 500 / 1000: armour 0 / 7 / 11 / 15 / 20 on the server
  and the client; a zombie strike takes d × (1 − min(20, max(a / 5, a − d / 2)) / 25) (vanilla's formula restated,
  toughness 0) ± 1e-4. At 1000 in a leather chestplate: the chestplate's armour alone.

**Mutations (fabric 26.3), predicted before any run, disjoint by scenario:** **B1:** (a) Fleet Footed (land) also while
walking → `fleet_footed` only; (b) Graceful uses the plain probability → `roll` only; (c) Iron Skin reads its tier one low
→ `iron_skin` only. **Predicted 3 fail / 3 pass.** **B2:** (d) Snow Walker published for everyone → `snow_walker` only;
(e) the Dodge cap one short (5 awards) → `dodge` only; (f) Padfoot ramps over twice its MaxBonusLevel → `padfoot` only.
**Predicted 3 fail / 3 pass.**

**RESULT (session 89, 2026-11-13):** commit 1 `bcc1acbb5`. Smoke 1 died at launch: `snowWalker()` / `ironSkin()` read
skillranks.yml while the registry was BUILT (E5a's trap again; its guard existed and was not run first: gotchas.md); the
levels are now read in the rounds. Smoke 2 5 / 6: Iron Skin's round stored the Unarmored level under the key `strike()`
overwrites with Parkour's (harness; renamed). Smoke 3 Iron Skin PASS. Measured on fabric 26.3: sprint x1.10000 / x1.20000
of Parkour 0's at 500 / 1000, the walk x1.00000; Padfoot's sneak x0.30000 / x0.65000 / x1.00000 the walk at Stealth 0 /
500 / 1000; Snow Walker at 449 sinks the full block (in the snow ~100 ticks), at 450 never; Roll leaves 3 of a 17-damage
fall standing or crouched; Dodge halves a 3.0 strike to 1.50; Iron Skin takes a 3.0 strike to 3.000 / 2.340 / 1.860 /
1.380 / 0.780, a leather chestplate at 1000 to 2.820 (armour 3, no skin). Speed tolerance tightened 0.002 -> 1e-4 from
those numbers. Chain: gate 1 x12 green (common 2113 / 2109 / 2109), loaders fresh 9 / 9, probe jars 9 fresh, shape 324
classes / 45 widened / 0 bad, release SHA = commit 1's; **grid 21 / 21 cells x 6 / 6**; **control x4 0 / 6**; **B1** fail
= fleet_footed, roll, iron_skin; **B2** fail = snow_walker, dodge, padfoot: exactly the prediction; every edit restored
byte-exact, release SHA = commit 1's after.

**NOT doing in E5b:** lightning Dodge; Dodge behind a raised shield; Feather Falling's ×2; fatal falls and fatal hits
(unit-tested: `MovementRollTest`, `MovementDodgeTest`); the respawn grace; Padfoot while crawling; Thorny Skin (E7b).

### 87.E6 — Taming's ten: measured (session 90, 2026-11-13, by reading the port, `legacy/`, the configs, the wiki, the locale, `javap` on 26.1 / 26.3)

87.E5b was accepted ("continue with the project", session 90). **Split in two stops (my call):** **E6a** = the eight
sub-skills on the pet damage seam; **E6b** = Call of the Wild + Beast Lore (a summon and an inspection, each with its
own instrument). Owner rulings asked first: **24** Holy Hound unlocks at its own rank, **25** Gore rolls, **26** a Call
of the Wild summon pays no tame XP (decisions.md 2026-11-13 "§87.E6").

| # | measured | verdict |
|---|---|---|
| E6-M1 | The eight damage arms are legacy line for line: the attacker arm (`applyWolfAttackBonus`: Fast Food Service on the unboosted hit, Pummel, Sharpened Claws +2.0, Gore + `amount × (2.0 − 1)`) and the defender arm (`handleWolfDamage`: Thick Fur ÷ 2.0 on melee / projectile and puts out burning; Environmentally Aware teleports on cactus / berry bush / stalagmite / fire / campfire / magma / lava unless the hit is lethal, and cancels FALL on `onAllowDamage`; Holy Hound heals by the MAGIC / INDIRECT_MAGIC / WITHER hit, then the hit lands; Shock Proof ÷ 6.0 on explosions and lightning). Seam = `getDamageAfterMagicAbsorb`'s return, i.e. post-armour | none |
| E6-M2 | 🔴 Holy Hound's gate reads **Environmentally Aware's** rank (Taming 100); skillranks.yml (`HolyHound` 350), `/mcstats` (`hasUnlocked(TAMING_HOLY_HOUND)`) and the rank-up advancement say 350. Legacy has the same typo | **ruling 24: fix** to its own rank (E6a commit 1) |
| E6-M3 | 🔴 Gore never rolls (legacy too; the port recorded it as a decision), yet `/mcstats` shows "Gore Chance" from `ChanceMax` 100 / `MaxBonusLevel` 1000 (15 % at 150) and advanced.yml's comment calls it a chance | **ruling 25: add the roll** (`isSkillRNGSuccessful(TAMING_GORE)`; E6a commit 1) |
| E6-M4 | 🔴 Call of the Wild builds the creature with `new Wolf(...)` (no `EntityType.create`, so no origin marker = NATURAL) and calls `tame(player)`, the method `TameableEntityTameMixin` hooks: a summoned wolf pays 250 tame XP, a cat 500, every summon. A horse goes through `setTamed` + `setOwner` and pays nothing. Legacy used Bukkit's `setOwner` (no `EntityTameEvent`): nothing | **ruling 26: no XP** (E6b commit 1) |
| E6-M5 | Fast Food Service (static 50 %) and Pummel (static 10 %) both draw through `Probability.evaluate` → `RollDraw`, so gate 15 pins them. Draw order in one bite: FFS (rank 200), Pummel (200), Gore (150, after ruling 25) | pinnable |
| E6-M6 | `Wolf.hurtServer` on 26.1 and 26.3 = `isInvulnerableTo`, `setOrderedToSit(false)`, `super.hurtServer`: no halving of mob hits (it existed in old versions). A scenario still never restates a vanilla number: each factor is the ratio to the **same hit one level below the unlock** | design |
| E6-M7 | 🔴 docs: Skills.md's Taming rows and the locale say Gore is a "critical strike that applies Rupture" (it never applied Rupture), Beast Lore inspects "wolves & ocelots" (an ocelot cannot be tamed; it reads any `OwnableEntity`), Thick Fur gives "fire resistance" (it halves melee / projectile hits and puts out burning; fire and lava still hurt), Holy Hound heals "instead of harmed" (a full-health wolf still takes the hit); no row states a number or an unlock level | docs (E6a commit 2) |
| E6-M8 | Every damage arm rides `onModifyAppliedDamage` (cut by `ControlDamageProbeMixin`) or the `allowDamage` forward (unhooked by the recorder's control mode) | no new control cut |
| E6-M9 | Beast Lore's whole effect is a chat line; the harness reads no chat. `ChatComponent.allMessages` is the same private field on 26.1 / 26.2 / 26.3 (`javap -p`) → an `@Accessor`, in the scenario mixin config's **`client`** list (gate 3's dedicated server loads the same probe jar and has no `ChatComponent`) | E6b instrument |

### 87.E6a — the pet damage family: plan, file by file (my calls under the delegation; decisions.md 2026-11-13 "§87.E6")

**Commit 1 (ships; rulings 24 + 25):** `TamingManager.canUseHolyHound` reads `TAMING_HOLY_HOUND`; new
`TamingManager.rollGore()` = `ProbabilityUtil.isSkillRNGSuccessful(TAMING_GORE, mmoPlayer)`; `applyWolfAttackBonus`
adds Gore only when `canUseGore() && rollGore()`; javadocs that say "Gore does not roll" / "legacy quirk" rewritten.
Tests: `TamingManagerTest` Holy Hound 349 locked / 350 unlocked (replaces `holyHoundUnlocksOffEnvironmentallyAwareRankLadder`,
whose answer ruling 24 changed), Gore's probability = 0.15 at 150 and 1.0 at 1000 from the loaded advanced.yml, Gore
off at `ChanceMax` 0 and on at 100 at the unlock; an `applyWolfAttackBonus`-level test that a lost Gore roll adds
nothing. Each seen red on HEAD first. Proof: gate 1 ×12.

**Commit 2 (docs, ships the locale):** Skills.md's Taming table gains an Unlock column (RetroMode, from skillranks.yml)
and states what each does with its number: Gore a chance (up to 100 % at Taming 1000) to double a bite; Sharpened
Claws +2 damage; Fast Food Service 50 % to heal the wolf by the damage it dealt; Pummel 10 % to knock the target back;
Thick Fur halves melee and projectile hits and puts out burning; Shock Proof explosions and lightning ÷ 6; Holy Hound
heals magic, poison and wither damage back (a hurt wolf loses nothing, a full-health one still takes the hit);
Environmentally Aware no fall damage, and a wolf hurt by cactus, berry bush, stalagmite, fire, campfire, magma or lava
is teleported to you unless the hit would kill it. Beast Lore "any tamed animal" (E6b proves the readout). Locale:
Gore / Beast Lore / Thick Fur / Holy Hound descriptions and `Taming.Ability.Bonus.3`. Differences-from-mcMMO.md: Gore
rolls, Holy Hound at its own rank (both differ from upstream). `plans/PLAYTEST_G.md`'s Gore lines (caveat expiry).
Guard `TamingWikiTest` (common): every row's number and unlock from the loaded configs, never "Rupture", never
"ocelot". Seen red on HEAD's docs first. Proof: gate 1 ×12, wiki guards forced fresh, release SHA moves, **gates 3 +
14 on the four 26.3 cells** (once, on commit 2's shipped bytes: commit 1's code is in them).

**RESULT, commits 1 + 2 (session 90):** commit 1 `eadfe3a28`. `holyHoundUnlocksOnItsOwnRankLadder` and
`goreRollsItsChance` red with the old gate and an always-winning roll (each for its own reason), green after; gate 1 ×12
green (common 2115 / 2111 / 2111), loader suites forced fresh 9 / 9. The planned `applyWolfAttackBonus`-level test was
dropped: the arm is private behind the whole combat stack, and `taming.gore`'s lost-roll round plus mutation (a) guard
the call site in game. Commit 2: `TamingWikiTest` 7 / 7 red on HEAD's docs (each for its own claim), then 6 / 7: it also
caught `Taming.SubSkill.CallOfTheWild.Description.2` naming the cod summon "(Ocelot)" (it is a cat; the line is read
nowhere in code), fixed to "(Cat)", 7 / 7. Gate 1 ×12 green (common 2122 / 2118 / 2118), wiki guards forced fresh 90 / 90
×3, loaders fresh 9 / 9, release SHA moved (anchor `sha-e6ac2.keep`), gates 3 + 14 exit 0 on Fabric, Quilt, NeoForge and
Forge 26.3 (self-tests exit 0).

**Commit 3 (harness): `TamingCombatScenarios.java` (new), eight scenarios, registry 166 → 174.** A tamed wolf is made
with `setTame(true, true)` + the owner set (never `tame(player)`, which pays tame XP); levels set per round; every
factor is restated from the loaded advanced.yml / skillranks.yml and measured as a ratio to the same hit one level
below the unlock (E6-M6). Bites are the wolf's own melee (`Mob#doHurtTarget`, what its AI calls) on a NoAI cow with
its max health raised; strikes on the wolf are a zombie's `doHurtTarget` (NORMAL, as E5b). Each bite also asserts
Taming XP moved and Husbandry did not.
- `taming.gore`: Taming 149 → the bite takes b; 150, draw p − ε (p = 0.15) → 2b; p + ε → b.
- `taming.sharpened_claws`: Gore forced on, 749 → 2b; 750 → 2b + 2.0.
- `taming.fast_food_service`: the wolf at half health; 199 → unchanged; 200, FFS draw won → + b (b from the
  baseline bite); lost → unchanged.
- `taming.pummel`: 199, and 200 with the Pummel draw lost → the target's horizontal speed right after the bite = v0;
  200 won → its velocity is along the wolf's look and its speed exceeds v0 by about 1.5 / 2 (vanilla's knockback
  halves what is there); thresholds tightened from the smoke's numbers, as E5b did.
- `taming.thick_fur`: a zombie's strike and an arrow with a fixed launch, 249 → d; 250 → d / 2.0. A burning wolf: at
  250 its fire is out after its first burn tick; at 249 it still burns 40 ticks later.
- `taming.shock_proof`: one `Level#explode` (no block damage) at a fixed offset, 499 → e; 500 → e / 6.0.
- `taming.holy_hound`: Poison II and Wither II on a half-health wolf: 349 → it loses each hit; 350 → its health never
  moves; a full-health wolf at 350 loses the hit.
- `taming.environmentally_aware`: a 10-block fall, 99 → it takes the fall; 100 → no hurt at all. On magma and on a lit
  campfire: 99 → it stays put; 100 → after its first hit it stands at the owner, and that hit still landed.

**Mutations (fabric 26.3), predicted before any run, disjoint by scenario:** **B1:** (a) Gore ignores its roll →
`gore` only (`sharpened_claws` forces it on anyway); (b) Thick Fur divides by its modifier + 1 → `thick_fur` only;
(c) Pummel's velocity 0 → `pummel` only; (d) Holy Hound back on Environmentally Aware's rank → `holy_hound` only.
**Predicted 4 fail / 4 pass.** **B2:** (e) Shock Proof reads Thick Fur's modifier → `shock_proof` only; (f) Fast Food
Service heals twice the damage → `fast_food_service` only; (g) the FALL arm never cancels → `environmentally_aware`
only; (h) Sharpened Claws' bonus doubled → `sharpened_claws` only. **Predicted 4 fail / 4 pass.**

**Run 1 (session 90, on commit 2's code):** smoke 1 8 / 8 first try; the numbers read before trusting it (bite 3.936 =
4 through the zombie's 2 armour, Gore 7.872, Claws 9.872, Fast Food 20 → 23.94, Pummel v.x 0.40 → 1.15, Thick Fur 3 →
1.5 and 4 → 2, Shock Proof 15.2188 → 2.5365, magma and campfire teleport to 0.00 from the player). Pummel tightened from
a floor (0.6) to the measured gain 0.75 ± 1e-4; smoke 2 8 / 8 (poison and wither 1.00 below, 0.00 at, 1.00 at full
health; a 10-block fall 7.00 below, none at). **Grid: 16 / 16 Fabric, Quilt and Forge cells 8 / 8; all 5 NeoForge
cells (betas too) 7 / 8, `taming.holy_hound` INCONCLUSIVE: the poison hit is not `minecraft:magic`.** 🔴 **E6-M10:**
NeoForge's patched `PoisonMobEffect` deals `NeoForgeMod.POISON_DAMAGE` (`neoforge:poison`, message id still "magic");
Forge 66.1.0 patches only `MobEffect`. So on NeoForge, Holy Hound never healed poison. Control ×4: 0 passes. **B2**
exactly as predicted. **B1 6 fail / 2 pass, NOT as predicted:** mutation (a) deleted the `rollGore()` call, so every
bite past Gore's unlock drew one roll fewer and the per-bite draw count failed `sharpened_claws`, `fast_food_service`
and `pummel` too, and stopped `pummel` and `gore` before their own checks: (c) was never exercised. Revised (a): Gore
draws, then ignores the result (`rollGore() || true`); B1 re-run on the final code (gotchas.md).

**Commit 3 (ships, my call: a NeoForge parity defect, the intent is the docs' "magic, poison and wither"):**
`LoaderServices.isPoisonDamage(DamageSource)`, abstract so every loader answers: Fabric / Quilt and Forge `false`
(vanilla's poison is magic there), NeoForge `is(NeoForgeMod.POISON_DAMAGE)` (present in every NeoForge build the band
declares, measured from each universal jar); `isHolyHoundCause` asks it. `EntityDamageListenerHolyHoundCauseTest`
(the loader's own poison type is a cause; red with the query removed). The harness's poison precondition accepts a
`*:poison` type, restated by id, never asked of mcMMO. Proof: gate 1 ×12, release SHA moves (anchor `sha-e6ac3.keep`),
gates 3 + 14 ×4 26.3; then the whole harness chain again on the final code (grid ×21, control ×4, B1 revised + B2).
Commit 4 = the harness.

**RESULT (session 90):** commit 3 `0ffb38131`: `EntityDamageListenerHolyHoundCauseTest` red with the loader query
removed (only `aLoadersOwnPoisonTypeIsHealedBackToo`), gate 1 ×12 green (common 2125 / 2121 / 2121), loaders fresh
9 / 9, release SHA moved (anchor `sha-e6ac3.keep`), gates 3 + 14 exit 0 on Fabric, Quilt, NeoForge and Forge 26.3;
neo-26.3 smoke 8 / 8 after (poison 1.00 below, 0.00 at, 1.00 at full health, as every other loader). **Run 2 (final
code):** gate 1 ×12, loaders 9 / 9, probe jars 9 fresh, shape 324 / 45 / 0 bad, release SHA = commit 3's. **Grid 20 /
21 cells × 8 / 8**; forge-26.1.1 `taming.environmentally_aware` failed once: the teleported wolf read **0.20** from the
player (0.00 on every other cell and in run 1 on the same cell): it lands inside the player's hitbox and vanilla's
entity push parts them before the poll; the 0.05 bound was mine, never measured. Now "within 1.0 of the player, from 4
away"; forge-26.1.1 and fabric-26.3 re-run 8 / 8 each (the control's unhooked wolf stays 4.0 away, still a FAIL).
**Control ×4: 0 / 8 passes.** **B1 (revised a): fail = gore, pummel, thick_fur, holy_hound, each at its own check;
B2: fail = sharpened_claws, fast_food_service, shock_proof, environmentally_aware: exactly the prediction.** Every edit
restored byte-exact, release SHA = commit 3's after.

**NOT doing in E6a:** a lethal hit (no teleport; unit-tested `environmentallyAwareLeavesAWolfToDieWhenTheHitIsLethal`),
lava and lightning (lava kills, lightning sets fire; both map through the arms the scenarios already prove), wolf
armour, cats and parrots (the arms are `Wolf`-only, as legacy), Call of the Wild and Beast Lore (E6b).

### 87.E6b — Call of the Wild + Beast Lore: measured + plan, file by file (session 91, 2026-11-13; my calls under the delegation; decisions.md 2026-11-13 "§87.E6b")

87.E6a was accepted ("continue with the project", session 91). No new owner question: ruling 26 (a summon pays no
tame XP) was asked in session 90; E6b-M3 below is a legacy-parity defect, my call.

| # | measured (how) | verdict |
|---|---|---|
| E6b-M1 | (read) The summon: a sneaking `START_DESTROY_BLOCK` with a summon item in the main hand → the `attackBlock` forward → `SuperAbilityListener.onAttackBlock` → `CallOfTheWildHandler.processCallOfTheWild` (the click is consumed, FAIL). Gate: `TAMING_CALL_OF_THE_WILD` rank 1 = Taming 1 (both modes) + a 150 ms wall-clock debounce. config.yml: Wolf 10 `BONE`, cap 2; Cat (`Ocelot` section) 10 `COD`, cap 1; Horse 10 `APPLE`, cap 1; one per summon, 240 s each. The cost is paid once if at least one animal came; the cap counts **live** summons; short stack = `NeedMoreItems` with the difference, nothing paid. Lifespan = a `TickScheduler` task of `Summon_Length × 20` ticks that `discard()`s (no death, no drops: the port's recorded deviation) and says `TimeExpired`. Legacy line for line but for ownership (E6-M4) | none |
| E6b-M2 | (`javap -c` 26.1 + 26.3) vanilla `TamableAnimal.tame(Player)` = `setTame(true, true)`, `setOwner(player)`, `CriteriaTriggers.TAME_ANIMAL.trigger`. `TameableEntityTameMixin` hooks `tame`'s TAIL. `setTame` / `setOwner(LivingEntity)` exist with the same signature on 26.1 / 26.2 / 26.3 | ruling 26 = the first two calls without `tame`: no mixin, no XP, no tame advancement (legacy's Bukkit `setOwner` fired none) |
| E6b-M3 | 🔴 (read; red to be seen first, commit 1) **A summon outlives its session whenever no logout runs for its owner.** The only cleanup is `PlayerSessionListener.onQuit`, **after** its `mmoPlayer == null` return; `McMMOMod.onServerStopping` clears `UserManager` and never touches the tracker. Two routes: (1) vanilla skips the singleplayer logout about 1 quit in 13 (gotchas.md 2026-10-29); (2) a logout that runs inside `stopServer`'s `PlayerList.removeAll` comes after the stopping forward cleared `UserManager`, so `onQuit` returns before `cleanupPlayer`. Then the summon (tamed, named, persistence required) is written into the save: a free permanent pet. And the tracker lives for the JVM: the dead session's entity is never `isRemoved`, so it still counts toward the cap, and the next world opened in the same game refuses that summon. Legacy: Bukkit quits every player before `onDisable`, so never | **fix** (commit 1): every summon despawns at the session's end, whoever logged out |
| E6b-M4 | (read) Beast Lore: a direct melee by a player holding a `BONE` (not crouching: crouching adds Hunter's Quarry Sense) on any `OwnableEntity`, tamed **or wild**, at Taming 1; the hit is cancelled; one chat line: header, `Owner (<name>)` when it has one, `Health (h/max)`; a horse, donkey, mule or camel (not a llama) adds speed `MOVEMENT_SPEED × 43` and jump by the wiki's cubic. Legacy identical. Skills.md and the locale say "a tamed animal" | docs (commit 2): tamed or wild |
| E6b-M5 | (`javap -p` 26.1 / 26.2 / 26.3) `ChatComponent.allMessages` is `private final List<GuiMessage>` and `GuiMessage.content()` a `Component`, same package on all three | E6b instrument: an `@Accessor`, in a new **`client`** list of `mcmmo_scenario.mixins.json` (gate 3's dedicated server loads the same probe jar) |
| E6b-M6 | (read) The control: the summon rides the `attackBlock` forward and Beast Lore the `allowDamage` forward, both unhooked by the recorder's control mode | no new control cut |

**Commit 1 (ships; E6b-M3):** `TransientEntityTracker.cleanupAll()` (despawns every player's summons, iterating copies,
one summon's exception logged and the rest still despawned); `McMMOMod.onServerStopping` calls it right after
`UserManager.clearAll()` (so no owner lookup succeeds and no chat goes into a closing session) and before the chunk
save; `PlayerSessionListener.onQuit` runs `cleanupPlayer` before its `mmoPlayer == null` return. Tests:
`TransientEntityTrackerTest` cleanupAll despawns every player's summons and empties `isTransient`; a summon that throws
does not stop the rest; idempotent. **The in-game instrument, red first:** `ProbeRun`'s persistence step (gate 3
`--probe`, all four loaders, two boots): STAMP spawns a wolf at a fixed UUID, persistence required, registered as a
`CotwSummon` for an owner who never logs in (route 1 / 2's shape), plus a control persistent wolf; VERIFY asserts the
control wolf loaded and the summon did not. Seen red on HEAD's mod code (fabric 26.3), then green. Proof: gate 1 ×12,
loaders fresh, release SHA moves (anchor `sha-e6bc1.keep`), gates 3 + 14 ×4 26.3.

**RESULT, commit 1 (session 91):** red first on HEAD's mod code (fabric 26.3, gate 3 `--probe`): exit 1, `FAIL:
summonVerify: the Call of the Wild summon was not saved`, the control wolf loaded: E6b-M3 measured, not just read.
After the fix: gate 1 ×12 green (common 2127 / 2123 / 2123, +2 `TransientEntityTrackerTest`), loaders fresh 9 / 9, probe
jars rebuilt, release SHA moved (anchor `sha-e6bc1.keep`), gates 3 + 14 exit 0 on Fabric, Quilt, NeoForge and Forge
26.3 (self-tests exit 0); boot 1 PASS 12 (Fabric / Quilt) and 44 (NeoForge / Forge), verify PASS 13 with both
`summonVerify` checks on every loader.

**Commit 2 (ships; ruling 26 + docs):** `CallOfTheWildHandler.applyOwnership`: a `TamableAnimal` gets `setTame(true,
true)` + `setOwner(player)`; javadoc says why never `tame`. Docs: Skills.md's Call of the Wild row (cost, cap and
lifespan per animal from config.yml; a summon pays no Taming XP; it leaves when its time is up or you leave the world)
and Beast Lore row (tamed or wild; a wild one shows no owner; the blow does no damage); locale Beast Lore description.
`TamingWikiTest` gains the COTW numbers from the loaded config.yml and "tamed or wild". **Red first:** the harness
(commit 3's file, applied early) on fabric 26.3 with commit 1's code: every summon scenario FAILs on Taming XP moved
(+250 wolf / +500 cat), the horse and Beast Lore checks pass. Proof: gate 1 ×12, guards fresh, loaders fresh, release SHA
moves (anchor `sha-e6bc2.keep`), gates 3 + 14 ×4 26.3.

**RESULT, commit 2 (session 91):** red first, as predicted: the harness on fabric 26.3 with commit 1's code, 1 / 4
pass: `call_of_the_wild` and `.cap` FAIL `TAMING 1:0.0 -> 1:250.0`, `.cat_horse` FAIL `1:0.0 -> 1:500.0`, `beast_lore`
PASS (horse readout `Owner (McMMOSmoke) Health (52/53)`, speed 9.675, jump 2.892; the wild wolf `Health (8/8)`, no
owner). `TamingWikiTest` 2 / 8 red on HEAD's docs (each new check for its own claim), 8 / 8 after. Gate 1 ×12 green
(common 2128 / 2124 / 2124), wiki guards forced fresh 91 ×3, loaders fresh 9 / 9, probe jars rebuilt, release SHA moved
(anchor `sha-e6bc2.keep`), gates 3 + 14 exit 0 on Fabric, Quilt, NeoForge and Forge 26.3. 🔑 E6b-M5 was incomplete:
the chat is `Gui.getChat()` on 26.1 and `Gui.hud.getChat()` from 26.2 (javap; a Stonecutter branch in the harness).

**Commit 3 (harness): `TamingSummonScenarios.java` (new), four scenarios, registry 174 → 178**, plus
`ChatComponentProbeAccessor` (client list) and a `TickSchedulerEntryProbeAccessor` setter for `remaining`. Each summon
is a real sneaking left-click on a block (`Abilities.withShift` + `Actions.strike`); every number is restated from the
loaded config.yml / advanced.yml / locale, never asked of mcMMO's tables; chat is read on the client.
- `taming.call_of_the_wild`: Taming 0 + 10 bones → no wolf, 10 bones, no chat line. Taming 1 → exactly one new wolf
  near the player: tame, owned by the player, adult, max health 20 = health, the locale's name, persistence required;
  0 bones; Taming XP and Husbandry XP unchanged (ruling 26); `Success.WithLifespan` with 240 in chat. Its despawn task
  (the scheduler entry the summon added) has `Summon_Length × 20` = 4800 ticks left; moved to 1 → the wolf is removed,
  not dead, no drops; `TimeExpired` in chat.
- `taming.call_of_the_wild.cap`: Taming 1, 30 bones: two summons (the debounce waited out on the wall clock) → 2 wolves,
  10 bones; a third → `Limit` naming 2 in chat, still 2, 10 bones kept. Then 9 bones → `NeedMoreItems` naming 1, 9 kept.
- `taming.call_of_the_wild.cat_horse`: 10 cod → one cat, tame, owned, adult, Taming XP unchanged; a second cod summon →
  `Limit` naming 1. 10 apples → one horse, tamed, owned, max health in [15, 30] = health, jump strength in advanced.yml's
  [Min, Max]; Taming XP unchanged.
- `taming.beast_lore`: a horse tamed to the player and a wild wolf, NoAI. Taming 0, bone: the horse takes the hit, no
  Beast Lore line. Taming 1: the horse's health unchanged, the line = the locale's header + `Owner (<player>)` +
  `Health (h/max)` + speed `MOVEMENT_SPEED × 43` + jump by the wiki cubic (restated in the harness); the wild wolf:
  health unchanged, no owner part; a cow: takes the hit, no line.

**Mutations (fabric 26.3), predicted before any run** (revised while writing the harness, before it ran: (c) also lets
a second cat through, so it fails `.cat_horse` too, and (b) and (e) both land on `beast_lore`, so they are split):
**B1:** (a) a `TamableAnimal` owned via `tame(player)` again → `call_of_the_wild`, `.cap`, `.cat_horse` fail (XP);
**3 fail / 1 pass.** **B2:** (b) Beast Lore no longer cancels the hit → `beast_lore`; (c) the cap check `>` for `>=` →
`.cap` and `.cat_horse`; (d) lifespan scheduled `× 10` ticks → `call_of_the_wild`; **4 fail / 0 pass.** **B3:** (e)
Beast Lore's speed × 42 → `beast_lore` only; **1 fail / 3 pass.** Grid ×21 `--only taming.call_of_the_wild,taming.beast_lore`, control ×4 (0 passes).

**RESULT, commit 3 (session 91):** smoke 1 on commit 1's code = the ruling-26 red above. Smokes 2 – 4 found four
harness bugs, no mcMMO defect (gotchas.md 2026-11-13): the lifespan bound was a guessed 2-tick slack (5 – 10 measured;
now the server's tick count since the strike), a `ctx.remember` key used twice, the TimeExpired chat mark taken after
the despawn was triggered (the line was in the client log), and (grid run 1, fabric-26.2) a cancelled blow read as
health 52 → 53: vanilla heals a horse by 1 at random, 1 tick in 900 (`AbstractHorse.aiStep`, javap 26.2), so a landed
blow is now read from `hurtTime`. Smoke 4: 4 / 4 (the despawn task 4794 of 4800 ticks, 9 ticks after the strike).
**Run 1 (final mod code, commit 2):** anchors ok, gate 1 ×12, loaders 9 / 9, probe jars 9 fresh, shape 333 / 45 / 0 bad,
release SHA = commit 2's. Grid 20 / 21 × 4 / 4 (fabric-26.2 `beast_lore`: the horse regen above). Control ×4: 0 / 4
passes (every summon "one wolf / cat not within 40 ticks", the blow lands 52 → 51). **B1:** fail = `call_of_the_wild`,
`.cap` (+250), `.cat_horse` (+500), pass = `beast_lore`; **B2:** fail = all four (`call_of_the_wild` 2393 ticks left,
`.cap` and `.cat_horse` "1 appeared", `beast_lore` 52 → 51); **B3:** fail = `beast_lore` only (speed 9.45 for
9.675): exactly the prediction. **Run 2 (the `hurtTime` check, `--only taming.beast_lore`):** registry test, probe jars
fresh, release SHA = commit 2's; grid **21 / 21**; control ×4 FAIL (hurt time 6, 52 → 51); B2 and B3 FAIL as predicted;
release SHA = commit 2's after; every mutated file restored byte-exact.

**NOT doing in E6b:** vanilla's tame advancement on a summon (dropped with `tame`, unasserted: earlier scenarios already
granted it in the shared world); the summon particle and sound; left-click air (documented as not wired); Beast Lore +
Quarry Sense together (E8); the "sic your wolves" `attackTarget` sweep (C3's `combat.xp.own_pet` neighbour; not a
sub-skill).

### 87.E7a — the melee sub-skills: measured (session 92, 2026-11-13, by reading the port, `legacy/`, the configs, the wiki, the locale)

87.E6b was accepted ("continue with the project", session 92). **Split in two stops (my call):** **E7a-1** = Swords +
Unarmed (Stab, Rupture, Counter Attack, Steel Arm Style, Arrow Deflect, Block Cracker); **E7a-2** = Axes (Axe Mastery,
Critical Strikes, Greater Impact, Armor Impact). Owner rulings asked first: **27** Rupture gets its explosion, **28**
`/mcstats swords` shows the mob numbers only (decisions.md 2026-11-13 "§87.E7a").

| # | measured (how) | verdict |
|---|---|---|
| E7a-M1 | (read) Every bonus is added in `MeleeDamageBonus.applyBonus` on `getDamageAfterMagicAbsorb`'s return (post-armour, the port-wide K1 seam) and scaled by the swing's charge: Stab `Base_Damage 1.0 + rank × Per_Rank_Multiplier 1.5` (ranks 750 / 1000 RetroMode → +2.5 / +4.0); Steel Arm Style `0.5 + rank / 2`, `+ 1 + rank − 18` from rank 18 (rank 1 at Unarmed 1 = +1.0, rank 20 at 1000 = +13.5; = the `Override` table); Axe Mastery rank × 1.0 (50 / 100 / 150 / 200). Legacy line for line | none |
| E7a-M2 | 🔴 (read; `grep` for callers) **Rupture never explodes**: the wiki ("ends in an explosion if not reapplied within 5 s"), the locale ("ends explosively"), advanced.yml's comment and its `Explosion_Damage` table (10 / 20 / 30 / 40 by rank) all say it does; `AdvancedConfig.getRuptureExplosionDamage` has no caller. Legacy (2.2.023+) never explodes either | **ruling 27: implement it** (E7a-1 commit 1) |
| E7a-M3 | (read) Rupture: rank 1 at Swords 1 (150 / 750 / 900); chance `Chance_To_Apply_On_Hit` 15 / 33 / 40 / 66 % × the swing's charge, a static draw (`RollDraw`); only a hit that leaves the target alive; one bleed per target, a new hit **restarts** it without a roll; `Tick_Interval_Damage.Against_Mobs` 0.5 / 0.75 / 0.9 / 1.0 written straight to health every 10 ticks for `Duration_In_Seconds` 5 (cap 200 ticks): 10 ticks per bleed, never below 0.01 health | none |
| E7a-M4 | (read) `/mcstats swords` prints Rupture's duration and tick damage "vs Players" beside "vs Mobs"; nothing in singleplayer can rupture a player (the Daze shape, ruling 16) | **ruling 28: mob numbers only** (commit 2) |
| E7a-M5 | (read) Counter Attack: rank 1 at Swords 200; chance `ChanceMax` 30 % at `MaxBonusLevel` 1000 (6 % at 200); a living **direct** attacker, a sword in the main hand; reflects `damage / DamageModifier 2.0` through `safeDealDamage` (the player's attack, inside `IN_MCMMO_DAMAGE`: no Swords XP). `damage` = what the player takes **after armour** and after Dodge: legacy read Bukkit's pre-armour `getDamage()`. Same for an unarmoured player | my call: keep the port-wide seam, docs say "half the damage you take" |
| E7a-M6 | (read) Arrow Deflect: rank 1 at Unarmed 200; `ChanceMax` 50 % at 1000 (10 % at 200); `isUnarmed()` and a direct `Arrow` (tipped included; spectral arrows and tridents are not `Arrow`, legacy's Bukkit line); cancels the hit on the `allowDamage` forward (no damage, no knockback) | none |
| E7a-M7 | (read) Block Cracker: rank 1 at Unarmed 500; only while Berserk is on, bare-handed; `isBlockCrackerAllowed`; no roll (`isNonRNGSkillActivationSuccessful` = true); 6 conversions (stone / infested stone / deepslate bricks, deepslate tiles, polished blackstone bricks, nether bricks → cracked), each also block-cracker-whitelisted (`UnarmedTest`) | none |
| E7a-M8 | (read) Axes for E7a-2: Critical Strikes rank 1 at 1, `ChanceMax` 37.5 % at 1000, × charge on the draw **and** on the bonus (`(total × PVE_Modifier 2.0 − total) × charge`); Greater Impact rank 1 at 250, static 25 % × charge, unarmoured targets only, +2.0 × charge and a fling along the look × 1.5; Armor Impact rank 1 at 1 (20 ranks), static 25 % × charge per armour piece, durability `(int)(6.5 × rank × (0.6 + 0.4 / (Unbreaking + 1)))`. advanced.yml's Armor Impact comment names two keys that do not exist (`IncreaseLevel`, `MaxPercentageDurabilityDamage`) | E7a-2 docs |
| E7a-M9 | (read) Every arm rides `onModifyAppliedDamage` (cut by `ControlDamageProbeMixin`), the `allowDamage` forward or the `attackBlock` forward (unhooked by the recorder's control mode) | no new control cut |

### 87.E7a-1 — Swords + Unarmed: plan, file by file (my calls under the delegation; decisions.md 2026-11-13 "§87.E7a")

**Ruling 27's design (my calls):** the bleed explodes **once, at its natural end** (5 s after the hit that started or
last restarted it, capped at 200 ticks), and only if the target is still there: never after it died or was removed,
never when the world closes. Damage = `Explosion_Damage.Against_Mobs.Rank_<the Rupture rank the bleed started at>`,
dealt through the normal damage pipeline as the player's attack (`CombatUtils.safeDealDamage`): armour reduces it, it
can kill (the kill is the player's, so vanilla drops and Hunter pay), and it pays no Swords XP (mcMMO's own damage, as
Counter Attack and the AoEs). Only the bleeding creature is hit: no blocks, no area. If the player has left the world
it does not fire (logged). Serrated Strikes' bleeds are the same task, so they explode too. The ticks stay non-lethal.

**Commit 1 (ships; ruling 27):** `RuptureTask` takes the source `PlatformPlayer` and the explosion damage; its expiry
branch runs the final tick, then `explode()` (target valid → `target.damageBy(source, explosionDamage)` + the Greater
Impact particle), then `endRupture()`. `PlatformLivingEntity.damageBy(PlatformPlayer, double)` (the player gone →
debug log, nothing). `SwordsManager.processRupture` passes `getRuptureExplosionDamage(false, rank)`. advanced.yml's
Explosion comment states it. Tests (`RuptureTaskTest`): one explosion at expiry with the rank's figure; a refresh
moves it; none when the target became invalid; none twice. Red first on HEAD (no explosion). Proof: gate 1 ×12.

**RESULT, commit 1 (session 92):** `RuptureTaskTest` 12 / 12 (7 kept on the new constructor + 5 new: once at the full
length, a restart moves it, never on a target that is gone, none at 0, dealt by the profile's *current* player). Red
first: with the `explode()` call deleted, exactly the 4 positive tests fail (`explosionLandsOnce…`, `…MovesWith…`,
`…DealtByTheSourcesCurrentPlayer`, `durationIsTruncated…`), the 2 "never" tests pass; source restored byte-exact. Gate
1 ×12 exit 0 (common 2133 / 2129 / 2129), loader suites forced fresh 9 / 9. Gates 3 + 14 run on commit 2's bytes.

**Commit 2 (ships; ruling 28 + docs):** `SwordsStatsRenderer` shows duration, tick damage **and explosion damage**
against mobs only; locale `Swords.SubSkill.Rupture.Stat.Extra` / `.TickDamage` / `.ExplosionDamage` one placeholder
each. Skills.md's Swords and Unarmed tables gain an Unlock column (RetroMode) and state each number: Stab +2.5 at 750,
+4.0 at 1000; Rupture's chance, tick damage, 5 s, never kills, then the explosion (10 – 40, armour applies, can kill), a
new hit restarts it; Counter Attack 6 % at 200 up to 30 % at 1000, half the damage you take back at a melee attacker
while you hold a sword; Steel Arm Style +1.0 at 1 up to +13.5 at 1000; Arrow Deflect 10 % at 200 up to 50 % at 1000,
bare-handed, arrows only (not spectral arrows or tridents). Differences-from-mcMMO.md: Rupture explodes (upstream 2.2
does not). Guard `SwordsUnarmedWikiTest` (common): every number from the loaded configs. Seen red on HEAD's docs first.
Proof: gate 1 ×12, wiki guards fresh, loaders fresh, release SHA moves (anchor `sha-e7a1c2.keep`), gates 3 + 14 ×4 26.3.

**RESULT, commit 2 (session 92):** `SwordsUnarmedWikiTest` 6 / 6 red on HEAD's docs (each on its own claim), 6 / 6
after. `SkillStatsRendererTest#swordsShowsRuptureAgainstMobsOnlyWithItsExplosion` (new) red with HEAD's renderer (no
explosion line), green after. Gate 1 ×12 exit 0 (common 2140 / 2136 / 2136), wiki guards forced fresh 97 ×3, loaders
fresh 9 / 9, probe jars rebuilt, release SHA moved (anchor `sha-e7a1c2.keep`), gates 3 + 14 exit 0 on Fabric, Quilt,
NeoForge and Forge 26.3 (self-tests exit 0; persistence probe PASS 13 each).

**Commit 3 (harness): `MeleeSubSkillScenarios.java` (new), six scenarios, registry 178 → 184.** Sturdy NoAI zombies
(armour 0, 100 health, fire resistance) as D2; Limit Break off asserted; every number restated from the loaded
advanced.yml / skillranks.yml; each damage factor measured against the same hit one level below the unlock.
- `swords.stab`: netherite sword, rolls OFF; Swords 749 → d; 750 → d + 2.5; 1000 → d + 4.0. Swords XP moved, Axes not.
- `swords.rupture`: Swords 0, rolls ON → no bleed. Swords 1: draw p + ε (p = 0.15) → no bleed, health still d lost
  110 ticks later; p − ε → bleeding; when it ends: lost d + 10 × 0.5 + 10 (explosion), Swords XP unchanged by it. A
  second hit 60 ticks in restarts it (no explosion at the first expiry). Rank 4 (900): 10 × 1.0 + 40. An armoured
  twin's explosion loss = `safeDealDamage(twin', 10)`'s on an identical twin. A zombie left with 4 health after the
  hit: alive with ≥ 0.01 through the ticks, dead at the explosion.
- `swords.counter_attack`: NORMAL; a zombie's `doHurtTarget` on the sword-holding player (Parkour, Unarmored 0):
  Swords 199 → the zombie loses nothing; 200, draw p − ε (p = 0.06) → it loses half what the player lost; p + ε →
  nothing; empty hand, draw won → nothing. Swords XP unchanged.
- `unarmed.steel_arm_style`: bare fist, Berserk off: Unarmed 0 → d; 1 → d + 1.0; 1000 → d + 13.5.
- `unarmed.arrow_deflect`: NORMAL; an arrow launched at the player: Unarmed 199 → hit; 200, draw p − ε (p = 0.10) →
  no health lost (the chat line is not read: the chat reader is TamingSummonScenarios' and moves between 26.1 and
  26.2); p + ε → hit; a sword in hand, draw won → hit; a spectral arrow, bare,
  draw won → hit.
- `unarmed.block_cracker`: Berserk on (readied, real activation): Unarmed 499 → stone bricks stay; 500 → each of the 6
  conversions cracks, stone stays; Berserk off → stays; `isBlockCrackerAllowed` false (ConfigOverrides) → stays.

**Mutations (fabric 26.3), predicted before any run, disjoint by scenario:** **B1:** (a) Stab drops the rank term →
`stab` only; (b) the explosion never fires → `rupture` only; (c) Counter Attack reflects the whole hit → `counter_attack`
only; (d) Block Cracker skips its unlock check → `block_cracker` only. **Predicted 4 fail / 2 pass.** **B2:** (e) Steel
Arm Style loses the rank-18 term → `steel_arm_style` only; (f) Arrow Deflect ignores `isUnarmed` → `arrow_deflect` only;
(g) the tick damage doubled → `rupture` only. **Predicted 3 fail / 3 pass.** Grid ×21 `--only swords.,unarmed.` (the
explosion changes every sword hit's aftermath, so D2's Swords and Berserk scenarios run too), control ×4 (0 passes).

**Shakeout of commit 3 (fabric 26.3, before the grid): three defects, all in my harness, none in mcMMO.** (1)
ScenarioRegistryTest 4 / 4 red: two step timeouts read the bleed length from advanced.yml while the registry was being
built; they now derive from `RuptureTask.MAX_RUPTURE_TICKS` (no config read). (2) Smoke 1, `rup.full` "the last tick
took 0.0": separate steps (wait, assert not exploded, then poll) started polling late, after the explosion; the one
poll that caught it read 77.0 = 100 − 8 − 5 − 10, so the explosion was right. The bleed is now polled every tick from
right after the hit, and "not early" / "alive through the ticks" are records of that one poll. (3) Smoke 4, the
armoured round: my "no early explosion" bound was half the blast, too low once armour reduces it; the bound is now the
ticks alone (most lost while bleeding ≤ (ticks − 1) × tick), and the end tick sits within [length − 5, length + 10]
(read lag 5: a measured 98 of 100). Player regeneration is off in the arena (a gamerule) so health reads are exact.
Smoke 6 `--only swords.,unarmed.`: 10 / 10.

**RESULT, commit 3 (session 92): ✅ 87.E7a-1 done.** Measured in game: Stab 8.0 → 10.5 (750) → 12.0 (1000); Counter
Attack: the zombie loses 1.5 when the player loses 3.0 (1 draw); Steel Arm Style 1.0 → 2.0 (1) → 14.5 (1000); Arrow
Deflect: a hit takes 4.0, a won deflect 0 (1 draw), a sword in hand or a spectral arrow still takes 4.0 (0 draws: not
rolled); Block Cracker: all 6 conversions on one strike, nothing below 500, with Berserk off, or with the switch off;
Rupture rank 1: the last poll takes 10.5 (tick 0.5 + explosion 10), 15.0 in all; rank 4: 41, 50 in all; armoured
explosion 8.0 = its twin's `safeDealDamage(10)`; the weak zombie holds ≥ 0.01 through the ticks and dies at the
explosion. Gate 1 ×12 exit 0 (common 2140 / 2136 / 2136; forge's XML read stale = up-to-date, so the 9 loader suites
were forced fresh: 9 / 9 exit 0, 0 failures). Probe jars 9, none stale; shapecheck 333 mixin classes, bad 0. Release
SHA = commit 2's before and after (the harness never ships). Gate 15 `--only swords.,unarmed.` **×21: exit 0, 10 / 10
on every cell** (Fabric 0.19.4 floor and 0.19.5, Quilt, NeoForge incl. the 26.1 / 26.1.1 betas, Forge). Control ×4
(fabric / quilt / neo / forge 26.3): 0 / 10 on each. **Mutations (fabric 26.3), exactly as predicted:** B1 4 fail / 6
pass = (a) `stab` 9.0 not 10.5, (b) `rupture` last tick 0.5 not 10.5, (c) `counter_attack` 3.0 not 1.5, (d)
`block_cracker` cracked below the unlock; B2 3 fail / 7 pass = (e) `steel_arm_style` 11.5 not 14.5, (f) `arrow_deflect`
a sword in hand deflected, (g) `rupture` lost 9.0 while bleeding, more than the ticks' 4.5. Every mutated file restored
(clean `git diff`).

**NOT doing in E7a-1:** a Rupture against a player (none in singleplayer); Serrated Strikes' bleeds exploding (same
task, unit-proved, D2's scenario clears its creatures first); the explosion's particle; Limit Break (E9).

### 87.E7a-2 — Axes: measured + plan, file by file (session 93, 2026-11-13; my calls under the delegation; decisions.md 2026-11-13 "§87.E7a-2")

87.E7a-1 was accepted ("continue with the project", session 93). Owner rulings asked first: **29** a turtle shell
counts as armour (fix the id); **30** the store's other dead ids get their own stop, **87.E7a-3**, right after this one.

| # | measured (how) | verdict |
|---|---|---|
| E7a2-M1 | (read `MeleeDamageBonus`, `AxesManager`) The chain, legacy's order: Axe Mastery `rank × RankDamageMultiplier 1.0` (ranks at 50 / 100 / 150 / 200, no roll) × charge; then **either** Armor Impact (the target wears a piece mcMMO counts as armour) **or** Greater Impact (it wears none); then Critical Strikes on the total so far. Every term lands on `getDamageAfterMagicAbsorb`'s return (post-armour, the K1 seam): a crit doubles the post-armour total, Axe Mastery and Greater Impact included | none (E7a-M5's call, port-wide) |
| E7a2-M2 | (read) Critical Strikes: rank 1 at Axes 1; chance `37.5 % × level / 1000` (0.0375 % per level, `MaxBonusLevel` 1000), × charge on the draw; bonus `(total × PVE_Modifier 2.0 − total) × charge` | none |
| E7a2-M3 | (read) Greater Impact: rank 1 at Axes 250; static 25 % × charge; +2.0 × charge; `setDeltaMovement(look × 1.5)`, then vanilla's own knockback after the hit halves it (Pummel's measured 0.75 gain, E6a). Legacy (Bukkit) had the same order | none |
| E7a2-M4 | (read) Armor Impact: rank 1 at Axes 1, 20 ranks (1, 100, 150 … 1000); per worn piece a static 25 % × charge draw; durability `(int) min(6.5 × rank × (0.6 + 0.4 / (Unbreaking + 1)), max)`, then `min(damage + that, max)`: a piece can reach 0 left, never breaks on this hit (legacy `handleArmorDurabilityChange(…, 1)`, same) | none |
| E7a2-M5 | 🔴 (read; `scripts/mc-ids.txt`) `MaterialMapStore` lists `turtle_shell`; the item's id is `turtle_helmet` (0 hits for `turtle_shell` in any version's registry, 17 for `turtle_helmet`). A mob in a turtle shell is "unarmoured": Greater Impact fires on it, Armor Impact never wears it. Upstream has the same id. `isArmor` reaches only Axes and repair / salvage classification (no turtle shell is repairable) | **ruling 29: fix** (commit 1) |
| E7a2-M6 | (a script over `MaterialMapStore`'s literal ids against `scripts/mc-ids.txt`) 645 ids, 63 no vanilla id: 18 harmless `gold_*` / `wood_*` aliases beside their `golden_*` / `wooden_*`; ~45 with no correct twin (Super Breaker's pickaxe list: `block_of_iron` …, `lapis_lazuli_block`, `red_netherbrick_*`; `ores`: `quartz_ore`, `lapis_lazuli_ore`; food `raw_beef` …; mossy `grass_path`) | **ruling 30: own stop 87.E7a-3** |
| E7a2-M7 | (read) Docs: wiki Skills.md's Axes table has a "Ranks" column and no numbers ("Double damage", "Bonus damage"); advanced.yml's ArmorImpact comment names two keys that do not exist (`IncreaseLevel`, `MaxPercentageDurabilityDamage` "20 %"); `/mcstats axes` says "Deal 6.5 Bonus DMG to armor" at rank 1: it is durability, and the hit takes `(int)` 6 | commit 2 |
| E7a2-M8 | (read) A natural zombie may spawn wearing random armour (`finalizeSpawn`): the harness empties all four slots before every swing, then dresses what the round needs | harness |

**Commit 1 (ships; ruling 29):** `MaterialMapStore`: `turtle_shell` → `turtle_helmet` in `armors` and
`enchantables`. Tests: `MaterialMapStoreTest` (`isArmor("turtle_helmet")`, `isEnchantable`), `ItemUtilsTest`
(`ItemUtils.isArmor(new ItemStack(Items.TURTLE_HELMET))`). Red first on HEAD. Proof: gate 1 ×12, loaders fresh.

**RESULT, commit 1 (session 93):** red first on HEAD: exactly the two new tests failed
(`theTurtleShellIsArmourByItsRegistryId`, `theTurtleShellItemIsArmour`), green with the fix. The dead
`enchantables.add("turtle_shell")` went too (`enchantables` already takes every armour id). Gate 1 ×12 exit 0 (common
2142 / 2138 / 2138), loader suites forced fresh 9 / 9 exit 0. Gates 3 + 14 run on commit 2's bytes.

**Commit 2 (ships; docs):** wiki Skills.md's Axes table gets "Unlocks at" and the numbers (E7a2-M1..M4), a turtle
shell counts as armour; Differences-from-mcMMO.md: the turtle shell row; advanced.yml's ArmorImpact comment states the
real formula and the cap; locale `Axes.Ability.Bonus.3` = durability off each piece, and `AxesStatsRenderer` shows the
`(int)` figure the hit takes. Guard `AxesWikiTest` (common), every number from the loaded configs, red on HEAD's docs
first; the renderer test red on HEAD's renderer. Proof: gate 1 ×12, wiki guards fresh, loaders fresh, release SHA
moves (anchor `sha-e7a2c2.keep`), gates 3 + 14 ×4 26.3.

**RESULT, commit 2 (session 93):** `AxesWikiTest` 8 / 8 red on HEAD's docs, each on its own claim, 8 / 8 after;
`SkillStatsRendererTest#axesShowsArmorImpactAsTheDurabilityTheHitTakes` red on HEAD's renderer, green after. The yml
guard first matched `IncreaseLevel` file-wide and failed on the real `Ability.Length` key: it is now scoped to the
ArmorImpact block, and seen red alone against HEAD's advanced.yml (a first attempt at that red was a compile error and
an unswapped file: gotchas.md 2026-11-13). The SteelArmStyle block has the same kind of stale comment: an Open row.
Gate 1 ×12 exit 0 (common 2151 / 2147 / 2147), wiki guards forced fresh 105 ×3, loaders fresh 9 / 9, probe jars rebuilt,
release SHA moved (anchor `sha-e7a2c2.keep`), gates 3 + 14 exit 0 on Fabric, Quilt, NeoForge and Forge 26.3 (self-tests
exit 0; persistence probe PASS 13 each).

**Commit 3 (harness): `AxesSubSkillScenarios.java` (new), four scenarios, registry 184 → 188.** Sturdy NoAI
husks (planned as zombies, as in E7a-1; see RESULT), every armour slot emptied first; Limit Break off asserted; numbers from the loaded configs; damage as
the difference to the same hit one level below. `Actions.attack` also remembers the target's velocity in the poll that
reads the hit (`key.v`).
- `axes.axe_mastery`: rolls OFF; Axes 49 → d; 50 → d + 1; 200 → d + 4.
- `axes.critical_strikes`: Axes 0, rolls ON → no draw, d. Axes 249 (Greater Impact locked): a draw above p → B
  (= d + 4); below p → 2B, 1 draw each.
- `axes.greater_impact`: Axes 249, draws [win] then lose → no fling, B (the win goes to the crit and loses to its 9 %).
  Axes 250, draws [p − ε] then lose → B + 2.0 and a horizontal velocity gain of 0.75 × the player's horizontal look
  over the 249 hit, 2 draws; [p + ε] → B, no gain, 2 draws. An iron-helmeted zombie at 250, every draw won but the
  crit → the same damage as at 249, no gain, the helmet worn.
- `axes.armor_impact`: four iron pieces. Axes 0, rolls ON → each piece worn by vanilla alone (W_i). Axes 1, pattern
  win / lose / win / lose then lose → feet and chest worn W + 6, legs and head W. Axes 1000: a leather helmet, a diamond
  chestplate with Unbreaking III, iron leggings, iron boots, all won → helmet at max (still worn, not broken), chest W +
  91, legs and boots W + 130. A turtle shell alone at 250 (Armor Impact rank 5), all won but the crit → worn W + 32, no
  fling.

**Mutations (fabric 26.3), predicted before any run (D2's two Axes scenarios run too and pass under every batch):**
**B1:** (a) Axe Mastery's bonus drops the rank → `axe_mastery` (rank 4 adds 1); (b) the crit returns the total, not the
delta → `critical_strikes` (3B); (c) Armor Impact rolls once for all pieces → `armor_impact` (rank 1: 2 draws, all four
worn); (d) Greater Impact flings nothing → `greater_impact`. **Predicted 4 fail.** **B2:** (e) Greater Impact runs on
armoured targets too (no armour gate, `if` not `else if`) → `greater_impact` (+2 and a fling on the helmeted zombie, 3
draws) **and** `armor_impact` (one more draw on the all-won rounds); (g) Critical Strikes ignores its unlock →
`critical_strikes` (Axes 0 draws 1). **Predicted 3 fail.** **B3:** (f) Armor Impact drops the Unbreaking factor →
`armor_impact` (130, not 91). **Predicted 1 fail.** **B4:** (h) commit 1 reverted (the store's `turtle_shell` back)
→ `armor_impact` (the turtle shell takes 0 and is flung). **Predicted 1 fail.** *(Revised before any run, session 93: (e) cannot be made disjoint
from `armor_impact` without dropping its draw counts, so (f) moved to its own batch; `ai.locked` is a baseline and no
longer counts draws, so (g) lands on `critical_strikes` alone.)* Grid ×21 `--only axes.`, control ×4 (0 passes).

**RESULT, commit 3 (session 93): ✅ 87.E7a-2 done.** Smoke 1 (fabric 26.3) failed `armor_impact` on its helmet rounds
(the turtle shell 32 where 33 was expected; the iron helmet 27 where 32 was expected). The cause is vanilla, not mcMMO: in
26.3 a hit never wears a mob's armour (`LivingEntity.hurtArmor` is empty, and `Mob` does not override it), but
`Mob#burnUndead` wears a sun-sensitive mob's helmet by `random.nextInt(2)` every daylight tick, and fire resistance does
not stop it. The scenarios now spawn **husks**, which are not sun-sensitive, and each round asserts that its vanilla twin
wore **0**. Smoke 2: 6 / 6. Measured in game: Axe Mastery 10 → 11 (Axes 50) → 14 (200); a won crit at Axes 249 took 14 →
28; Greater Impact 14 → 16 with velocity x 0.40 → 1.15 (a gain of 0.75: 1.5 × look, halved by vanilla's knockback); Armor
Impact rank 1 wore feet and chest 6 each and legs and head 0; at rank 20, boots and leggings took 130 each, the Unbreaking
III chestplate 91, and the leather helmet 55 / 55 (at max, not broken); the turtle shell at rank 5 took 32; on the
armoured rounds, 2 draws and no fling. Gate 1 ×12 exit 0 (common 2151 / 2147 / 2147, unchanged: the harness is not in
gate 1), loaders fresh 9 / 9, shapecheck bad = 0, release SHA = commit 2's. Grid ×21 `--only axes.`: 6 / 6 on every cell
(E7a-2's four plus D2's two). Control ×4 (Fabric, Quilt, NeoForge, Forge 26.3): 0 / 6 each. Mutations, **every batch as
predicted**: B1 4 fail (`axe_mastery` 11 not 14; `critical_strikes` 33 not 22; `greater_impact` gain 0; `armor_impact`
2 draws not 5); B2 3 fail (`critical_strikes` locked drew 1; `greater_impact` armoured drew 3; `armor_impact` 6 draws not
5); B3 1 fail (the chestplate took 130, not 91); B4 1 fail (the turtle shell took 0, not 32). Every mutated file was
restored byte-exact (clean `git status`), and the release SHA after the final rebuild = commit 2's.

**NOT doing in E7a-2:** the other dead ids (E7a-3, ruling 30); Axes Limit Break (E9); Skull Splitter (D2 covers it);
a swing not fully charged (every term's `× charge` is unit-proved; the harness swings at full charge); a player target
(none in singleplayer).

### 87.E7a-3 — the store's dead ids (ruling 30): measured, plan written at its start

E7a2-M6's list. Correct each id to its vanilla name, drop the dead aliases, and a guard that every id in
`MaterialMapStore` is a vanilla id in `scripts/mc-ids.txt` on a version the band ships.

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

## §88 — owner feature requests (session 77, 2026-11-10) — ⬜ NOT STARTED, sequenced last

**Owner, 2026-11-10, while C6c-1's gate 1 ran:** four features, *"add these things to the end of the todo list."*
Placed after everything else (§87, then 85.J – 85.M). ⚠️ Re-ask at §88's start whether any of it must ship in the
first 26.x release (that would move it before 85.J). Each is its own stop: measure + plan (Tier 2 for 88.C), then
code, a test that fails when it breaks, the dev smoke, and a gate 15 scenario where it is in-game behaviour.

| # | request (owner's words, condensed) | what exists today (measured 2026-11-10) | open at its stop |
|---|---|---|---|
| 88.A | **`/mining`, `/woodcutting`, … beside `/mcstats mining`**, so players who know the server plugin need not relearn commands | `mc/commands/McMMOCommands` registers `mcmmo`, `mcstats`, `mcability`, `mcrefresh`, `addlevels`, `addxp`. Legacy had one command per skill (`legacy/…/commands/skills/*Command.java`) | one alias per skill (26 incl. children) to the same handler as `/mcstats <skill>`; a name another mod already registers (collision rule: skip + log, never override); disabled / version-gated skills (Spears) answer as `/mcstats` does; the renamed skills (memory *skill-renames*) get the legacy spelling too or not; `wiki/Commands.md` |
| 88.B | **child skills (Salvage, Smelting) missing from the `/mcstats` list** | the list loops `SkillTools.NON_CHILD_SKILLS` (`McMMOCommands.java:212`); `/mcstats salvage` works (per-skill renderer handles children, `SkillStatsRenderer.java:118`) | show children with their level marked as derived from the parents (no XP bar: a child has no XP of its own); whether the power level counts them (legacy: no); a test over the rendered list against `PrimarySkillType.values()` |
| 88.C | **modded items and blocks**: sensible defaults for mods nobody configured, and a simple file a mod author ships in their own mod that mcMMO picks up, so their ores / weapons get real XP values | the YAML configs key on registry ids and `platform/Materials` already accepts a namespaced id; nothing reads another mod's file, and nothing gives an unconfigured modded block or item any value. Legacy had per-mod configs (`mods/*.yml`, `datatypes/mods/CustomTool`) edited by the server owner, not shipped by the mod | **Tier 2** (a new data format other mods depend on). Candidate shape, to be decided with the owner: a **data-pack path** (`data/<namespace>/mcmmo/…json`) a mod ships as a plain resource, read on every loader by a reload listener, no compile dependency on mcMMO; precedence user config > mod's file > defaults. Defaults from **tags** (`c:ores`, `minecraft:logs`, `minecraft:mineable/*`, `c:tools/*`, the weapon tags) and from item components (tool, weapon damage). Scope: which tables (XP per skill, bonus drops, repair / salvage, alchemy ingredients, fishing loot?); a published schema + example page for mod authors; a validator that logs every rejected entry (never silent) |
| 88.D | **a detailed description for every sub-skill**: `/mcstats mining blast-mining` and `/mining blast-mining` | every sub-skill has `<Skill>.SubSkill.<Name>.Name` / `.Description` / `.Stat` locale keys (126 `Description` lines in `locale_en_US.properties`); legacy had `/mmoinfo <subskill>` (`MmoInfoCommand`, `Commands.MmoInfo.*` keys, 9 kept) | the token spelling (`blast-mining` from `BLAST_MINING`, tab-completion per skill); content per sub-skill: description, rank ladder and the player's rank, the current chance / value from `advanced.yml`, what unlocks next; **all 111** (`SubSkillType`), with a test that every one renders non-empty and the version-gated ones say why they are off |
| 88.E | **design and implement the five placeholder super abilities** (owner ruling 12, session 80, 2026-11-11; asked during 87.D with "assert inert" recommended): Explosive Shot (Archery), Super Shotgun (Crossbows), Tridents', Maces', Spears' | registered `SuperAbilityType` constants with no behaviour, no `SubSkillType`, no rank ladder, no config, no `/mcstats` line; upstream never shipped any (87.D D-M1; `PlaceholderSuperAbilityTest` pins the set; wiki Super-Abilities "Not implemented") | **Tier 2**, a design stop first: what each does (no upstream design exists to port), the ready gesture per weapon (a bow / crossbow / trident right-click is already the weapon's own use), unlock ranks, cooldown + `Max_Seconds` keys, locale, `/mcstats` + plaques, Spears' version gate; then one gate 15 scenario per ability (as 87.D); `PlaceholderSuperAbilityTest` shrinks deliberately; the wiki's "Not implemented" sections |

---

## Open rows — everything not done, in one place

*Collected by §86 from the closed sections they were raised in. Each was checked against the code before it was
carried (the Fabric installer literal, both 85.B script bugs and the audit's MISSING row are already fixed, and
stayed in the archive).*

**The §85 work still ahead:** 85.I is done (M29 C, session 66); next **all of §87** (owner ruling, session 66), then 85.J release plumbing, 85.K `master` strip, 85.L the old
per-line releases, 85.M docs. The plan is §85 *The plan*.

- [ ] 🔴 **§87 — in-game feature tests on every loader × version** (owner, session 66): today no skill feature is
      checked in a running game on 20 of 21 cells. Plan + milestones in §87: 87.A (session 67), 87.B Mining (68),
      87.C1 Woodcutting + Excavation + the gathering rule (69), 87.C2 Herbalism (70), 87.C3 melee combat (71), 87.C4
      projectiles (72), 87.C5a Taming + Fishing (73), 87.C5b Husbandry (74), 87.C6a Repair + Salvage (75), 87.C6b Smelting + Cooking (76), 87.C6c-1 the Concoctions fix (77), 87.C6c-2 Alchemy's 439 brews (78), 87.C7 the movement skills (79) done; 87.D – F next. Per-stop grids run `--only` that stop's skills (owner, session 71); 85.J
      runs the whole registry.
- [ ] ⚠️ **A camel kill paid Swords twice, once in 28 runs** (87.C3, mutation (e)'s run on fabric-26.3:
      `hunter.xp.every_entity`, 24 XP where the formula says 12; not reproduced in 3 dedicated re-runs). Cause unknown:
      two hits, or one hit paid twice. The score line now names the damage forwards per swing; read it on the next one.
- [ ] 🔴 **Forge 26.1.x duplicates shears on every mooshroom shear** (found by gate 15, 87.C5b, session 74; NOT an
      mcMMO defect, mcMMO pays correctly). Forge 62.0.9, 63.0.2 and 64.1.5 patch `MushroomCow.shearInternal`; its drop
      collector `lambda$shearInternal$2(list, tool, level, drop)` runs `list.add(tool)` (bytecode `aload_1`), so the five
      red mushrooms arrive as five copies of the player's shears. Forge 65.1.5 / 66.1.0 have no such patch. Players on
      our `26.1.2` jar + Forge can dupe shears with or without mcMMO. **Ruled (session 75): document on the wiki +
      a drafted upstream report the owner files** (87.C6a). Gate 15 accepts that delivery by name and notes it in the
      PASS line. **Delivered (87.C6a):** the wiki entry, and the report drafted and handed to the owner; open until
      the owner files it. Re-check at 85.J whether a later 26.1.2 build (64.1.6 is `-latest` today) still carries the patch.
- [ ] ⚠️ **A catch inside 1 s of the last, for 87.E** (found reading `legacy/` at 87.C5a, C5-M5): both refuse its
      Fishing XP (`isFishingTooOften`), but legacy also deleted the caught item and zeroed the orb, and the port keeps
      both. An owner question when 87.E reaches the exploit gates.
- [ ] ⚠️ **Bonus drops vs legacy, for 87.E** (found reading `legacy/` at 87.C2): legacy re-checked `Bonus_Drops` against
      each **dropped item's** type (`BlockListener#onBlockDropItem`) and backed out when more than one block item
      dropped; the port re-rolls the whole loot table (`BlockDrops.dropBonusLoot`), so a mature wheat's bonus round
      doubles its seeds too, and that class's javadoc claim "the only observable difference … is Fortune" is false.
      Measure at 87.E; it may be an owner question.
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
- [ ] ⚠️ **Gate 6 (`gameplay-smoke.sh`) has no NeoForge / Forge form** (it drives a player with fabric-carpet). The
      earning paths there are proven by the forward probe (gate 3 `--probe`) and the client smoke only.
- [ ] **Stated coverage gaps** (each recorded in the RESULT that found it; none is a known defect):
  - no gate drives a death, so **respawn** is unproven on NeoForge and Forge; the server forward probe covers no
    join / disconnect / respawn, and nothing client-side;
  - the persistence markers are stamped through the `EntityData` seam, not mcMMO's real breeding / spawner paths;
  - Fabric's server forwards are gate 6's, run on 26.3 only since 85.E;
  - the settings screens' number boxes (typing, red text, Done disabled) are proven by `SettingsDraftTest`, not on a
    client; window resize and the pause-menu route to Forge's Mods list were never exercised;
  - `dev-server-smoke.sh`'s leaked-JVM stop branch ran on synthetic process lists only;
  - `brew-smoke.sh` / `gameplay-smoke.sh` launch whatever launcher `boot-check.sh` last staged for that Minecraft.
- [ ] ⚠️ **Sixteen frozen-band commits of 2026-08-31 carry a `Backport-of:` trailer git's parser cannot see** (no
      blank line before it). Matters only to new tooling built on `%(trailers)`, and only for a named back-port.
      Remedy for new work: `printf '%s\n\nBackport-of: %s\n' "$(git log -1 --format=%B)" "$SRC"`.
- [ ] ⚠️ **A config migration strips the player's comments** (found at 87.C6c-2). `YamlConfiguration.save` re-dumps
      the whole file through snakeyaml: every comment and the original indent are gone, and it writes the file in place
      (no temp + replace, so a crash mid-write truncates it). It runs on every `MovedPath`, `Retune` and
      `copyMissingDefaults` back-fill; the TALL_GRASS -> FERN move (304a708af) is the first since the YAML guard to
      reach players' `potions.yml`. The data is right (verified leaf-for-leaf); the formatting is lost. A fix changes
      how every config is written. **Ruled (owner, session 79, ruling 10): its own stop after §87, before 85.J**:
      a comment-keeping round trip, written to a temp file then moved over, and a test that a migrated file keeps
      its comments.
- [ ] ⚠️ **`Skills.Alchemy.Prevent_Hopper_Transfer_Ingredients` / `_Bottles` are read by nothing** (found at 87.C6c,
      C6c-M6). config.yml now says so in their comments. Legacy cancelled the hopper move; wiring them is a few lines
      in `BrewingStandBlockEntityMixin`'s `canPlaceItem` hook plus tests. An 87.E row unless the owner wants it sooner.
- [ ] ⚠️ **advanced.yml's SteelArmStyle comment names three keys nothing reads** (found at 87.E7a-2): `BonusMin`,
      `BonusMax`, `IncreaseLevel` above `Damage_Override` (the formula is `UnarmedManager`'s, E7a-M1). Upstream's comment.
      A docs fix with a guard scoped to that block (as `AxesWikiTest#armorImpactsCommentNamesOnlyKeysThatExist`); E9.
- [ ] ⚠️ **The four enchant switches' OFF paths are untested anywhere** (found at 87.E2b): `Repair.May_Lose_Enchants`,
      `Repair.Downgrades_Enabled`, `Salvage.EnchantLossEnabled`, `Salvage.EnchantDowngradeEnabled`.
      `RepairManagerTest` / `SalvageManagerTest` assert only that they default to true; gate 15 runs them on. A player
      who turns one off gets the ported branch unproven. Unit tests on the managers' off branches; an 87.E9 row.
- [x] ✅ **`ScenarioRegistryTest` is red when run alone** (found at 87.E2b): CLOSED in §87.E3a commit 3, the test
      bootstraps Minecraft itself (it had also taken 12 other suites down once Gradle scheduled it first).
- [ ] **§88 — owner feature requests (session 77)**: per-skill commands (`/mining`), child skills in the `/mcstats`
      list, modded-item defaults + a file mod authors ship, sub-skill detail pages (`/mcstats mining blast-mining`).
      Sequenced last; re-ask at its start whether any must ship in the first 26.x release.
- The owner's uncommitted `.gitignore` line (`scratchpad/`) is not ours: never stage it.

---

## The ship gate — on `mc/26.x`, before any push that can release

**A person runs these.** Gate numbers are kept because source comments, scripts and the archives cite them. Every
gate's `--self-test` runs first; **exit 2 is never a pass** (the environment failed and nothing was proven).

🔴 **Gates 3 and 14 are MANDATORY before any push that can release** (AGENTS.md hard rule, §83): on **every loader ×
every Minecraft version** the jar being released claims, from that band's own checkout, results recorded here.

| # | gate | on `mc/26.x` |
|---|---|---|
| 1 | build + suites | `./gradlew :<branch>:<node>:build --no-parallel`, one invocation per branch (`common fabric neoforge forge`) × node. ⚠️ `BUILD SUCCESSFUL` is not "the tests ran": read the JUnit XML totals. Compare against the same node's last figure, never across nodes or dates |
| 2 | `mixin-allow-audit.py --check` | Fabric per node (`MCMMO_NODE=<node>`); NeoForge / Forge against the patched jar (`--jar … --root … --drop …`, AGENTS.md). Run **before** gate 1. `--check` fails on `MISSING` and `MANUAL` |
| 3 | `boot-check.sh` | the **built jar** on a real server, per loader × version: `MCMMO_NODE=<node> scripts/boot-check.sh [--loader neoforge\|forge\|quilt --loader-version <build>] --probe <probe jar> <jar> <mc>`. With `--probe` it boots twice (persistence). Build Forge with `assemble` (`:jar` writes only `-slim`). `BOOT_CHECK_PORT=<n>` if 25565 is busy |
| 4 | `extract-mc-surface.py` / `config-id-audit.py` | ⏸ the manifest half is suspended (Open rows). `config-id-audit.py --self-test` then `--check` (the committed `scripts/mc-ids.txt`): both exit 0 on `mc/26.x`, measured 2026-11-04 (§86) |
| 5 | `brew-smoke.sh` | Fabric only; passes **with** its vanilla control failing. `BREW_SMOKE_PORT=<n>` |
| 6 | `gameplay-smoke.sh` | Fabric only (carpet). `GAMEPLAY_SMOKE_CONTROL=1` must fail, and the control **inverts** its exit code (0 = failed as it must) |
| 7, 9, 10, 11, 13 | 🪦 retired (R-al) | they kept several live branches in step. Restore from `dee3c01d8` if a second live development branch returns |
| 8 | `ci-watch.sh` | after a push; meaningful again once 85.J's workflow exists |
| 12 | `probe-bands.py --check` | ⏸ suspended (Open rows) |
| 14 | `client-world-check.sh` | the **real game client** creates and joins a **new** world, per loader × version: `--loader fabric\|quilt\|neoforge\|forge --loader-version <build> --probe <probe jar> <jar> [<mc>]`. A game window opens; that is the point. ⚠️ Gradle's exit code is not the verdict: no PASS marker = FAIL |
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
| R2 | CI time | ⚠️ 85.J: CTCL measured ~146 runner-minutes per push for a 14-job matrix against the 2,000-minute free tier. Ours will be similar |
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
- **Trophy Hunter gameplay proof.** Wiring-proven, not gameplay-proven: it is rank-gated and the smoke player is
  Hunter 0. First thing to add if `gameplay-smoke.sh` is extended.
