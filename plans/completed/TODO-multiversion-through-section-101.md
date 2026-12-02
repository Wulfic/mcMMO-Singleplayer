# Multi-Version TODO — archive: the closed-sections index, §100, and old rulings and rows

Moved **verbatim** from `TODO.md` by §101 (session 152, 2026-12-02). Nothing here is edited after the move: a stale
claim here is corrected in `TODO.md`. Each part below is one block cut from `TODO.md` as it stood after `f813180fd`.

---

## ⟪moved⟫ The closed-sections block (one-line outcomes of §8.3 – §99, the §n resolution notes)

## §8.3, §9, §22 – §99 — closed, and where the reasoning lives

**§85 (its rulings pointer, the 85.J – 85.M plan, *What I am NOT doing*), §95 – §99 and the three open rows they
closed are in the section-99 archive (moved by §100).**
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

🔑 **How to resolve a `§n` reference with no heading in this file:** §85 (its plan and 85.J – 85.M text) and
§95 – §99 are in the section-99 archive; §88's own header, 88.C's design (C-D1 – C-D8),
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
| **95** (141) | the eleventh archive; `wiki/` + README written for 2.0 | ✅ `TODO.md` 2,140 → 504 lines; the wiki pushed live after 2.0.0 published (85.M (b), session 148, backup first) |
| **96** (142) | gate 15 `fishing.ice_fishing` INCONCLUSIVE | ✅ the harness, not mcMMO: a landed hook is `onGround()` every other tick; `Fishing.landed()` holds on both (`142d8bad5`) |
| **97** (143 – 147) | 85.J: the band release pipeline, and 2.0.0 | ✅ CTCL's `release.py` + `ci.yml`; the full release proof, every gate exit 0; `v2.0.0+26.1-26.3` published as Latest 2026-12-01 (CI `46631683410`, tag `50181f862`, 3 jars). The `Latest` race lost its subject: one band release per push |
| **98** (146 – 147) | 2.0.0 did not start on NeoForge 26.3.0.118, inside its range | ✅ fixed before publishing; the newest in-range build of every loader booted (AGENTS.md *newest build, not only the pin*); the published jars booted too |
| **99** (147 – 151) | 85.K `master` docs only; 85.L; M4 `eol=lf` | ✅ `scripts/master-docs.py` is `master`'s only writer (`e5ab51a6e`, docs only); the three `26.x` v1.5.2 releases deleted after a verified backup, tags kept; a local release jar equals CI's byte for byte (`39d21e3fd`) |
| **85** (25 – 152) | `26.x` on four loaders in the CTCL layout; `1.21.x` frozen | ✅ closed by §100: 85.A – 85.I above, 85.J §97, 85.K + 85.L §99, 85.M (docs checked against what shipped, plus a guard) §100 |

---

---

## ⟪moved⟫ §100 (M5, M6)

## §100 — 2.0.0 shipped, §85 closed; the project is in maintenance (session 152) — ✅ M5; ✅ M6

**M5 — §85 close-out (session 152, plan).** **Measured 2026-12-02:**
1. Shipped: `v2.0.0+26.1-26.3` (Latest by `releases/latest`; tag `50181f862`), three assets
   `mcmmo-2.0.0+{26.1-26.1.2,26.2,26.3}-Fabric-Quilt-Forge-NeoForge.jar`. README, Installation and Building-from-Source
   name exactly that shape and the tag shape `v<version>+26.1-26.3`. ✅ 85.M (a), names and tag.
2. Installation's per-loader minimums table, the Quilt line and the Mod Menu line equal `gradle.properties` cell by cell
   (by hand). **Nothing holds them there:** `BandDocsMatchRealityTest` reads only the support floor, so the next pin move
   leaves the table stale with every test green (the #7 shape).
3. `wiki/Installation.md` names `mcmmo-1.5.2+mc26.3.jar` as a pre-2.0 jar; 85.L deleted that release.
4. Pins (live metadata): NeoForge 26.1 / 26.1.1 still beta-only (`26.1.0.19-beta`, `26.1.1.15-beta`); Forge 26.1 / 26.1.1
   promote no `-recommended` (`-latest` 62.0.9 / 63.0.2 = the floors); Quilt's newest release 0.30.2, newest beta
   `0.31.0-beta.6`. **No pre-release pin can move.** Newest in-range builds: Fabric Loader 0.20.1, NeoForge
   26.1.2.130 / 26.2.0.95, Forge `-latest` 64.1.6 / 65.1.6, all already booted by §98 (M1 / M3); **NeoForge
   26.3.0.119 is new** (after .118, the build §98 found broken) and no gate has run it. Minecraft: release 26.3,
   newest `26.4-pre-3` (no node).
5. The `Latest` race: one band release per push (`release.py publish` marks it Latest, reads the badge back), and every
   per-line `release.yml` is gone (master's at K2; frozen bands push nothing). The race has no subject. ✅ row closed.

**Decisions (mine):** a guard for 2, not a by-hand check that rots: `InstallationMinimumsMatchPinsTest` (common). Nodes
from `settings.gradle` (`versions '…'`, floor ≥ 1); per node, the row whose label is that node's
`supported_minecraft_versions` (`first – last`); Fabric Loader `≥ loader_floor`, Fabric API `` `fabric_version` ``,
FCAP `≥ fcap_version`, NeoForge / Forge from the **range's lower bounds** (what the loader enforces; one interval →
`≥ lo`, several → `<mc>: ≥ lo` per supported version joined by ` · `); the Quilt line names `quilt_loader_version`; the
Mod Menu line has `` `modmenu_version` on <label> `` per node. Row count must equal node count (a missing row fails).
One pure function feeds the real check and a self-test: a mutated cell and a dropped row must each be reported.
Item 4's NeoForge 26.3.0.119 is not a pin move: gate 3 boots the **published** 26.3 jar (downloaded, SHA-256 checked
against the release digest) on it, as §98 M3 did for .118. Exit 1 there is a player-facing break and stops M5.
```
+ common/src/test/java/com/gmail/nossr50/guards/InstallationMinimumsMatchPinsTest.java
~ wiki/Installation.md        item 3: say the 26.x v1.5.2 releases were removed (tags kept)
~ README.md                   the same sentence (it had the same claim, without the file name)
~ TODO.md                     open rows: 85.M + Latest closed; pins re-check dated; §85 DONE; §85 + §95 – §99 to an
                              archive (the twelfth), header list + closed-sections table updated
```
**Proof:** the new test green; mutation (one cell in `wiki/Installation.md` changed) red, then restored; gate 1 `:common`
on node 26.3 (totals vs 2471 + the new tests); push `mc/26.x` (2.0.1-SNAPSHOT), CI green, no release made, 2.0.0 still
Latest; `master-docs.py` dry run, then `--force` + fast-forward push only if it lists the wiki change.
**Undo:** before the push, `git revert`; after, fix forward. **NOT doing:** moving any pin, any gate beyond gate 1 and
the one gate 3 cell, a release, touching a frozen band.

- **M5 RESULT (session 152, 2026-12-02): §85 is closed; the docs match what shipped, and now a test holds them.**

  | step | result |
  |---|---|
  | `InstallationMinimumsMatchPinsTest` | 5 / 5 green on node 26.3 (the real check + 4 self-tests) |
  | mutation: `wiki/Installation.md` 26.2 Forge `≥ 65.1.5` → `≥ 65.1.6` | **killed**: exactly the real check red (*"node 26.2, Forge: doc `≥ 65.1.6`, pins say `≥ 65.1.5`"*), self-tests green; restored |
  | mutation: the column loop never runs (`i < 0`) | **killed**: `aChangedCellIsReported` red (*"exactly one new finding: []"*); restored |
  | ⚠️ found on the way | the first self-test asserted "exactly one finding" on the mutated **real** doc, so a doc already wrong made it red for the wrong reason; every self-test now counts findings beyond the unmutated doc's own |
  | caveat-expiry grep (`Fabric only`, `requires Fabric API`, `newest band`, Hunter's *"since Fabric writes"*) | every hit scoped to 1.21.x; the Hunter line is gone. Fixed: Installation + README's pre-2.0 26.x jars now say their releases were removed |
  | gate 1 `:common:26.3:build` | exit 0; **2,476** = 2,463 `test` + 13 `tagBoundTest`, 0 failures (last 2,471 + the 5 new) |
  | gate 3, **published** 26.3 jar (`8effdd2a…` == release digest) on NeoForge **26.3.0.119** + probe `2.0.0` | self-test 143 / 143; exit 0: boot 1 probe PASS 44, boot 2 persistence PASS 13, ERROR/FATAL 0, mixin failures 0; jar hash unchanged after |
  | `TODO.md` | 1,133 → ~440 lines; §85 + §95 – §99 + 3 closed open rows verbatim to the twelfth archive (`TODO-multiversion-through-section-99.md`) |
  | `32b083c63` pushed (`39d21e3fd..32b083c63`, 2.0.1-SNAPSHOT); CI `46836920008` | success: plan, jars, gate 1 × 3 nodes; release **skipped**; `releases/latest` still `v2.0.0+26.1-26.3` |
  | `master` re-sync | dry run: change `README.md`, `wiki/Installation.md` only (30 files); `--force` `fe65cb38a` → `946f15b1e`, both blobs == band; pushed ff; no run fired |

**M6 — close GitHub #22 (plan).** *"child skills (smelting, salvage) dont show up in the list when you type /mcstats"*.
Re-check first, at the tag, not on the branch: the fix `6578b80f3` (88.B) is an ancestor of `v2.0.0+26.1-26.3`;
`/mcstats` calls `SkillListRenderer.render` there; `SkillListRendererTest` (5 tests) is there and passes in this
session's gate 1; the client smoke's `checkList` (every child skill listed with `(child of …)` and no XP figure) is there,
and gate 14 ran it on every loader × version of the release proof (§97 M2, §98). Then one comment citing the commit, the
release and the tests, and close as completed. **Undo:** `gh issue reopen 22`. If any check fails: no comment, stop.

**Owner, 2026-12-02 (session 152):** same words. Asked up front (session 151's yeses not inherited), all **yes**: M5
close-out with a snapshot push; M6 re-check #22's proof, then close it with a cited comment; after M6, **stop** and
record the project as maintenance (no speculative 26.4 work).

- **M6 RESULT (session 152, 2026-12-02): GitHub #22 closed as completed.** Re-checked at the tag first: `6578b80f3` is
  an ancestor of `v2.0.0+26.1-26.3`; `McMMOCommands` calls `SkillListRenderer.render` there; `SkillListRendererTest`
  5 / 5 in this session's gate 1; `ClientSmoke.checkList` is there (gate 14 ran it on every release cell). One comment
  (issuecomment-7338998669) cites the release, the commit and both tests; `gh issue view 22`: CLOSED / COMPLETED.
  ⚠️ Its example line first read *"child of Mining, Repair"*; the real format (`Stats.List.Skill.Child`, parents joined
  by ` + `) is *"child of Mining + Repair"*, corrected in the same comment minutes later. No open issues remain.

---

---

## ⟪moved⟫ RULINGS: ruling 39 (done)

- 🔴 **Ruling 39 (owner, session 103, 2026-11-15):** *"everything in the todo list needs to be completed, and when
  released it will move to version 2.0"*. **No release until every open row and every section here is done**, §88
  included. The first `mc/26.x` release is **`2.0.0`**, not 1.6.0. Order: *The road to 2.0* (§90).

---

## ⟪moved⟫ RULINGS: ruling 41 (superseded by 40)

- **Ruling 41 (owner, session 103):** re-document comment-free config files once (my rec). **Superseded by ruling
  40**: 1.x files are set aside, and 2.0 writes every file fresh with its comments, so there is nothing to
  re-document. No code.

---

## ⟪moved⟫ RULINGS: R-d (the playtest happened, §92 M2)

- **R-d** the
  playtest's build (ruled before R-ae; which branch it uses now is asked when the playtest happens)

---

## ⟪moved⟫ Risk register: R2 (closed)

| R2 | CI time | ✅ closed (session 103): the repo is public, so standard GitHub runners cost no minutes. The ~146 runner-minutes per push CTCL measured cost wall-clock time, not money |

---

## ⟪moved⟫ Open rows: the Forge 26.3 pin sub-row (moved by §94 M2)

  - ✅ **Moved by §94 M2 (session 129):** Forge 26.3 pin and floor `66.1.0` -> **`66.1.9`** (`-recommended` and `-latest`,
    2026-11-19), with that node's gates 1, 2, 3, 14 and 15 (whole registry) on Forge. Was: pinned `66.1.0`, and Forge now promotes **`66.1.8` as `-recommended`** (promotions, 2026-11-18, §92 M2).
    The rule takes `-recommended`: move the pin (and `forge_range.26.3`'s floor) with that node's full proof.

