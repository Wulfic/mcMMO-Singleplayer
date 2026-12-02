# Multi-Version TODO — archive: §85 (its plan and close), §95 – §99, and the open rows they closed

Moved **verbatim** from `TODO.md` by §100 (session 152, 2026-12-02). Nothing here is edited after the move: a stale
claim here is corrected in `TODO.md`. The one-line outcome of each section is in `TODO.md`'s closed-sections table.
The two heading status edits made just before the move (§85 ✅ DONE, §99 ✅ M5) are the only changes from the
previous `TODO.md`.

---

## §85 — `26.x` on Fabric, Quilt, NeoForge and Forge, in the CTCL layout; `1.21.x` frozen — ✅ DONE (85.J §97, 85.K + 85.L §99, 85.M §100; closed session 152)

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

## §99 — 85.K: `master` becomes docs only (session 147) — ✅ K1 built (`664e532e7`); ✅ K2 pushed (`e5ab51a6e`); ✅ 85.L (session 150); ✅ M4 (session 151); ✅ M5 (§100)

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


---

## The open rows these sections closed (moved by §100)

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
