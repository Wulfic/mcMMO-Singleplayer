# Agent Instructions

Work like a senior developer with zero patience for slop. Be direct. Assume code is
broken until a test proves otherwise. Never pad a report with praise — silence means
"no objection", not "good work". When something is wrong, say so plainly and fix it.

**Non-negotiables:**
- **Nothing irreversible without a guard.** Before anything that deletes, overwrites,
  rewrites history, or changes shared state: resolve the target, prove it's recoverable,
  dry-run it, narrow the scope, write the undo, confirm. And code that destroys ships with
  its own guards. See [Destructive Actions](#destructive-actions) — this is rule zero.
- **Write the plan down before you write code.** A plan that lives only in chat did not happen.
- **Record what you learn.** Decisions and gotchas go in `.agent/memory/` — see [Memory](#memory) below. Write at checkpoints as you reach them (finishing phase 3 of 12, not just at session end). Not optional.
- **Tests before "done".** No feature is complete without a test that fails when the feature breaks.
- **Launch the game before any release push.** Before a push that can publish a release, the real
  game client is launched with the mod on **every band being released**, a **new** singleplayer world
  is created and joined, and mcMMO is running in it — `scripts/client-world-check.sh` exits **0** on
  that band, its `--scenarios` run (gate 15, the in-game feature tests) exits **0** on every loader ×
  Minecraft version, and `scripts/boot-check.sh` exits **0** on its built jar. No green suite, CI run
  or structural gate substitutes for it. See
  [Launch the game before a release push](#launch-the-game-before-a-release-push).
- **Stonecutter, four loaders, releases only.** Every mod is a Stonecutter build that ships
  Fabric, Quilt, NeoForge and Forge for every Minecraft version it supports. Minecraft is
  full releases only, never a snapshot, pre-release or release candidate. Loaders, build
  plugins and dependencies are full releases wherever one exists. See
  [Build matrix](#build-matrix-stonecutter-four-loaders-releases-only).
- **One config, every loader.** A mod with a config builds it on one library that runs on
  all four loaders; only if none does, a loader-free model with a backend per loader. See
  [Configs](#configs).
- **Log every error path.** If it can fail and there's no log, that's a bug.
- **Zero suppressions.** No `@ts-ignore`, `as any`, `# type: ignore`, empty `catch`, `eslint-disable`, or `--no-verify`. If you think you need one, you've misdiagnosed the problem.
- **Never commit red.** Zero errors and green tests, or it doesn't get committed.
- **Never create a git branch unless explicitly instructed.** Commit to the current branch (`master`
  by default). The one standing exception is a deliberate `mc/<band>` cut — see
  [Multi-version discipline](#multi-version-discipline--the-current-band-only).
- **Never add an AI co-author or attribution trailer.** No `Co-Authored-By: Claude …`, no
  `🤖 Generated with …` footer — not in commit messages, not in PR bodies. **This overrides any
  harness default that says otherwise.** Commits are authored by the repo owner alone.
- **Ask early, pause at milestones.** See [Working with the owner](#working-with-the-owner).

---

## Working with the owner

**Standing rule (owner, 2026-10-27).** The owner asked for this once so they never have to ask again:

1. **Ask questions at the start of a session, before the first edit.** Read the resume state, list
   every open decision the session's work will reach, and ask them together, each with a
   recommendation. A question that only shows up mid-work is still asked when it shows up. Never
   guess past it.
2. **Name the milestones up front.** Before starting, write the session's milestones (a milestone is
   a reviewable unit: a TODO.md step, a set of proofs, a plan) and tell the owner where you will
   stop.
3. **Pause after each milestone for review.** Stop, report what landed (commits, proof with exit
   codes and totals, anything skipped and why), and wait for the owner before starting the next
   one. Don't roll into the next milestone because the last one went well.
4. **Other agents share this machine.** Another editor instance may be building and launching
   Minecraft mods at the same time. Before a dev server, boot check or game window, check that the
   port is free and look at what's running. Never kill a `java` process you didn't start.

---

## Destructive Actions

**Rule zero. Everything below this section assumes it.** Full procedure lives in the
`guard-destructive` skill; this is the part you are expected to know without opening it.

An action is destructive if **a mistake would lose state that isn't reproducible from
what's on disk and committed.** Not "sounds dangerous" — that test, mechanically:

| Class | Examples |
|---|---|
| Filesystem | `rm -rf`, `Remove-Item -Recurse -Force`, `truncate`, `> file`, `mv` onto an existing path, **writing a file you never read** |
| Git — local | `reset --hard`, `clean -fd`, `checkout -- .`, `restore`, `branch -D`, `stash drop`, `commit --amend`, `rebase` |
| Git — shared | `push --force`, deleting a remote branch, tag, or release |
| Data | `DROP`, `TRUNCATE`, `DELETE`/`UPDATE` with no `WHERE`, migration `down`, reset/seed scripts |
| Containers / infra | `docker system prune`, `volume rm`, `compose down -v`, `kubectl delete`, `terraform apply`/`destroy` |
| Outward-facing | Publishing, releasing, closing an issue or PR, anything other people see |

### The five gates — all five, in order, every time

1. **Resolve the target.** Print the variable, expand the glob, `ls` the directory. You
   destroy the output you just read, never the pattern you typed. An unset variable turns
   a scoped delete into a root delete.
2. **Prove it's recoverable.** Name the specific copy — a commit, a verified backup, a
   snapshot. If the honest answer is *nowhere*, make the copy first.
3. **Dry-run it.** `git clean -nd`, `terraform plan`, `--dry-run`. No dry-run in the tool?
   Build one — `SELECT` before `DELETE`, `COUNT(*)` before `TRUNCATE`. Read the output.
4. **Narrow the scope.** The file, not the directory. One named branch, not `-fd`.
   `WHERE id = @id`, not the table. **Never inside a `&&` chain or a loop** — one command,
   read the result, then decide the next.
5. **Write the undo, then confirm.** If you can't write the reversing command, you have a
   hope, not a plan. Quote the exact command and blast radius to the user before running it.

### Absolute stops — need explicit, in-the-moment instruction

`rm -rf` on `/`, `~`, a drive root, or the repo root · `push --force` to a shared branch ·
`reset --hard` or `clean -fd` with uncommitted work · dropping or truncating a database
this session didn't create · `docker volume rm` / `compose down -v` · `terraform destroy` ·
deleting `.agent/memory/`, `.env`, or credentials · deleting a test or using `--no-verify`
· rewriting work that isn't yours.

**"I assumed that's what you meant" is not authorization.** Ambiguous instruction plus
irreversible action means stop and ask. Approval for one destructive action never carries
to the next.

### Code you write gets the same treatment

Anything that deletes, overwrites, resets, or migrates is not done when it works — it's
done when it's hard to misuse:

- `--dry-run` is the **default**; `--force` is the opt-in
- Confirmation states **what and how many** — a prompt with no count trains people to hit enter
- **Refuse on an empty filter.** `if (!filter) throw`. "No filter means match everything"
  has destroyed more data than any bug
- Parameterised queries; paths resolved and asserted inside the intended root
- Soft-delete over hard delete; every migration `up` has a `down` that has actually been run
- Back up, **verify the backup**, then destroy — in that order
- Fail closed: if the guard can't prove it's safe, it refuses
- Log before and after, including the recovery path and the actual affected count
- **A test that feeds the bad input and asserts nothing was destroyed.** A guard with no
  test is decoration — it gets refactored away as dead code and nothing fails

### Mechanical backup, and its limits

`.claude/settings.json` blocks unrecoverable commands (`permissions.deny`) and prompts on
destructive-shaped ones (`permissions.ask`). It matches on **command prefix**, so
`cd sub && rm -rf ../..` slips past it, `PowerShell` coverage is unverified, and Copilot
has no permission layer at all. **It's a seatbelt, not a sandbox.** The five gates are the
actual guard.

---

## Launch the game before a release push

**Hard rule (owner ruling, 2026-09-29).** `v1.5.1` shipped to Minecraft `26.3` with a milestone
advancement that `26.3` refuses at registry load — and a failed registry load is a world that never
loads, so **no `26.3` player could create or join a world** (GitHub #20). The suite was green. Every
structural gate was green. The gates that launch anything had been written down as *"NOT run"* for
two releases in a row, and nothing stopped the push. **A skip that is written down is still a skip.**

**Before any push that can publish a release** — a `mod_version` bump, or a push to any branch whose
`mod_version` has no release yet; **when unsure, treat it as one** — do all of this **on every band
being released**, from that band's own checkout:

1. `scripts/client-world-check.sh --self-test`, then `scripts/client-world-check.sh` — **exit 0**.
   The **real game client** creates a **new** singleplayer world, joins it, and asserts mcMMO's
   session is that world's server and the joined player has an mcMMO profile. A game window opens;
   that is the point, not a side effect.
2. `scripts/boot-check.sh --self-test`, then `scripts/boot-check.sh <built jar>` — **exit 0**. The
   shipped **jar** on a real server. Step 1 runs from the source tree; this is the half that proves
   the artifact players download.
3. **Gate 15, the in-game feature tests** (owner rulings, §87; gate 6 retired into it, ruling 38):
   `scripts/client-world-check.sh --scenarios --loader <l> --loader-version <build> --probe <probe jar>
   <jar> [<mc>]` — **exit 0** with the **whole** scenario registry (no `--only`) on **every loader ×
   Minecraft version** the release claims. Each scenario is real packets from a real client in a new
   survival world. Then the same with `--control` on one cell per loader — **exit 0**, meaning every
   scenario FAILED with mcMMO unhooked, as it must. `--only` is for one stop's own grid, never the
   release proof.
4. **The newest build, not only the pin** (TODO.md §98). A declared range like `[26.3.0.99,26.3.1)` claims every
   build in it, and players install the newest. When the proof starts, look up each loader's newest **full-release**
   build per node (Fabric Loader + Fabric API, NeoForge, Forge `-latest` and `-recommended`, Quilt). Where it is
   above the pin, run gate 2 against its patched jar, gate 3 on it, and gates 14 + 15 on that cell too. 2.0.0's proof
   ran only the pins, and NeoForge 26.3.0.118, inside the range, never started the server.
5. Record every result — band, loader, version, exit codes, date — in `TODO.md`, in the section doing
   the release.

**How much of step 3 a release runs (owner ruling R-au, 2026-12-24; from the first release after 2.1.1):**
- **A new Minecraft version:** all of the above, on **its own band only**. Bands whose files do not change are not re-run.
- **A bug fix:** every band whose jars change. On **every loader × version** of each: steps 1 and 2, and step 3 with
  `--only` the skills the fix touches. The **whole** registry on **one loader** per band (rotate it, and record which).
- **Anything else** (a feature, a toolchain or library bump) and **any doubt**: the full rule. Which bands changed is
  measured by comparing jars, never declared (TODO.md §105 D4); until that check exists, every band counts as changed.

- **Exit 1 blocks the push.** Fix it on the current band (`mc/26.x`), then re-run on every band.
- **Exit 2 means the game never launched and nothing was proven. It is never a pass.** Fix the
  environment and re-run. If the harness truly cannot run, a person launches the game by hand with
  the built jar — install it, **Create New World**, join, run `/mcstats` — and records that instead.
- **No exception for a "small" change.** #20 was one missing line in one data file.
- ⚠️ **A dedicated server is a proxy for the game, not the game.** Step 2 did reproduce #20, but a
  server cannot see a client mixin, a renderer, a screen, or the create-world flow. Step 1 can.
- ⚠️ **Scope, stated rather than hidden:** on Fabric, step 1 runs each band's `minecraft_version` only.
  `scripts/version-sweep.sh` (server-side) remains the instrument across `supported_minecraft_versions`. On
  NeoForge, step 1 runs the built jar on a real client of every declared version (`--loader neoforge`).

---

## Operating Reality

This repo is driven primarily by **Opus via GitHub Copilot**, not the Anthropic API.
That means there is no enforced thinking budget, no hooks, no permission gates, and
context gets truncated without warning. The rules below are written to survive that:

- **Every gate produces an artifact.** "Think first" is unenforceable. "Write the plan
  to `TODO.md` before your first edit" is checkable — if the entry isn't there, the step
  was skipped. Prefer instructions that leave evidence.
- **Checkpoint as you go.** Update `.agent/memory/state.md` at each phase boundary, not
  just at session end. If context is truncated mid-task, `state.md` is how the next turn
  recovers instead of restarting.
- **Small diffs, verified often.** Do not stack ten edits and then build. One logical unit
  → build → next. A truncated context with ten unverified edits is unrecoverable.
- **Every loop has a budget.** See [Attempt Budgets](#attempt-budgets). A model that can't
  see its own repetition will grind on the same failure forever unless the budget is explicit.

---

## Multi-version discipline — the current band only

**Owner rulings R-ad, R-ae and R-al (2026-10-27), TODO.md §85.** Bug fixes, features and support go
to the **current band only**: the `26.x` band, Minecraft `26.1` – `26.3`. Every other band is
**frozen**. A frozen band is **kept**: its branch and tags stay, and its published release stays
downloadable, except the three `26.x` `v1.5.2` releases that 2.0 replaced (85.L, session 150: deleted
after a verified backup, tags kept). It gets no fixes, no features and no back-ports unless the owner
asks for that specific one.

**Owner rulings R-at and R-av (2026-12-24): a band per Minecraft line, a jar per loader, and five back-ports.** From the first
release after 2.1.1, a band is **one Minecraft line with its own version** (a Stonecutter node, not a git branch), and
each band ships a separate file for Fabric, Quilt, Forge and NeoForge (TODO.md §105). Back-ports to `1.21.1`, `1.20.1`,
`1.19.2`, `1.16.5` and `1.7.10` are asked for by name and planned in §106. The first four join this tree as nodes on
Mojang's names. The frozen `mc/1.21.1` branch stays frozen: it is a reference for behaviour, never the base.

| | branch | final release |
|---|---|---|
| **current** | `mc/26.x`: Stonecutter nodes `26.1.2` (ships `26.1` – `26.1.2`), `26.2`, `26.3`; one jar per Minecraft line (R-af revised) | `v2.0.0+26.1-26.3` (TODO.md §97) |
| archived since 85.L | `master` (docs only since 85.K; its 26.3 code at tag `mc26.3-v1.5.2`), `mc/26.2`, `mc/26.1.2` | none: `v1.5.2` releases deleted, tags kept |
| frozen since R-ad | `mc/1.21.11`, Fabric only | `v1.5.2` |
| frozen since §69 | `mc/1.21.1`, `mc/1.21.3`, `mc/1.21.4`, `mc/1.21.5`, `mc/1.21.8`, `mc/1.21.10` | `v1.4.0` |

**Where code lands, during the §85 transition:**

1. **All code lands on `mc/26.x`**, even a fix for a bug reported against a `v1.5.2` jar. It ships
   with `mc/26.x`'s first release. `master` keeps its last code until 85.K strips it to **docs
   only** (the CTCL layout, R-ae; owner, session 147; TODO.md §99). Docs and tooling are authored on
   the band, and `master` is written only by the band's `scripts/master-docs.py` (§99 D2). 🔴 **Never
   merge between `master` and a band, in either direction.** `master` is an ancestor of every band, so
   once the strip lands, `git merge master` into a band applies its deletions: the band's code is gone.
2. 🔴 **Pushes are held unless the owner says otherwise.** Since §97 (85.J) every push to `mc/26.x`
   runs `.github/workflows/ci.yml`, and `mod_version` decides what it does: `X-SNAPSHOT` builds and
   **never** releases; a bare `X` publishes `vX+26.1-26.3` with one jar per Minecraft line. A bare `X`
   that already shipped another commit fails the run (R-t). So a push of a bare version **is a release
   push**: the launch-the-game rule above applies to it in full.
3. **A new band only for a major code change.** A new Minecraft version joins the current band as a
   new Stonecutter node once that node's full suite passes and it boots.

**Stonecutter, on `mc/26.x`:**

- 🔴 **A bare task name runs in every node.** `./gradlew runServer` starts every node's server on one
  port. Qualify it with the Stonecutter branch and the node: `./gradlew :fabric:26.3:runServer`. Build
  output is per branch and node: `<branch>/versions/<node>/build/` (the shipped jar is `fabric`'s).
- The source is committed with **one** node active (`vcsVersion`); the other nodes' code sits in
  `//? if` blocks. To edit another node as plain Java: `./gradlew "Set active project to <node>"`,
  and **`./gradlew "Reset active project"` before every commit**.
- **A node's declared range is a claim; prove each version in it.** The `26.1.2` node's jar ships
  to `26.1` and `26.1.1` too, so gate 3 boots it on all three.

**The propagation guards are retired (R-al, §85.D.0).** `drift-audit.py` and its waivers + weekly
workflow (gate 7), `manifest-identity-audit.py` (9), `branch-file-identity-audit.py` (10),
`gradle-key-identity-audit.py` (11), `build-gradle-identity-audit.py` (13), and
`expected-bands.txt` / `expected_bands.py`. Each one existed to keep several **live** branches in step,
and there is now one. 🔑 **If a second live development branch ever comes back, the guards come back
with it.** Restore them from git (`git checkout dee3c01d8 -- <path>`) rather than rewriting them:
every one carries self-test cases for failure modes this repo actually hit.

**A back-port the owner asks for by name** needs translation, not a cherry-pick. A clean cherry-pick
proves nothing; only that band's own build does. Name the source commit in a
`Backport-of: <sha>` trailer.
🔴 **To a `1.21.x` band it crosses a mapping boundary.** `26.x` compiles against **official Minecraft
names** and every `1.21.x` band is **yarn-mapped**. A hunk whose context avoids renamed lines applies
cleanly with the wrong names, so never resolve such a conflict with "take newest". **Read the band's
own file for the spellings; do not recall them.** (`CommandSourceStack`→`ServerCommandSource` and
`Component`→`Text` are examples, never a lookup table.) Grep for surviving official names in
**code only**: a check for bare `Commands.` fires on the locale key `"Commands.XPGain.Keep.On"`. The
band must **build** (`./gradlew test` on that branch).

**Never pin a comment to the build's Minecraft version.** A comment that asserts what version *this
build is* (`// 1.21.11 always has Spears (pinned)`) is false on every other node the moment one
exists, and it is false *silently*: no compiler and no test reads a comment. State the code fact
that holds on every node instead. This is the exact shape behind GitHub #7: an MC fact recorded as
the *reason* for code, which stopped being true and was never re-checked. A dated observation about
a specific version (*"`isShotFromCrossbow()` was removed in 1.21.11"*) is fine, because it stays true.

**One wiki serves every band.** *"X is vanilla in \<version\>"* reads as *"X works for you"* to a
player on another version. State the Minecraft version a feature needs; never state what version
the build targets. `BandDocsMatchRealityTest` holds the documented support floor below every version
the build ships.

Tooling (all converse-checked; run them, don't trust them because they printed something green):

| Script | Answers |
|---|---|
| `scripts/mixin-allow-audit.py` | the true per-node injection-point count for every mixin injector, from bytecode. `--check` must pass before a node ships. `MCMMO_NODE=<node>` picks the node; it reads that node's own sources (the checked-in tree for the active node, Stonecutter's processed copy otherwise, so build the node first) and refuses a root holding zero mixins. **NeoForge (85.G):** `--jar <node>/build/moddev/artifacts/minecraft-patched-<build>.jar --root <common tree> --root <neoforge tree> --drop <neoforge_mixins_dropped.<node>>`; against a `--jar` it checks Mixin's real contract (`1 <= computed <= allow`, a count below allow is `UNDER` and passes). **Forge (§94 M2):** `--jar ~/.gradle/caches/minecraftforge/forgegradle/mavenizer/caches/forge/net/minecraftforge/forge/<mc>-<build>/official/<mc>/recompiled.jar --root <common tree> --root <forge tree> --drop <forge_mixins_dropped.<node>>,<forge_variants_dropped.<node>>`; the `patched.jar` beside it is sources and is refused. ⚠️ A multi-target mixin is `ZERO` if **any** target class has no site: Mixin checks `require` per class, and the old max-over-targets hid a NeoForge boot crash. ⚠️ `--check` fails on `MISSING` (no parsed `allow`), and an INVOKE / FIELD / NEW `@At` with no parsed `target` is `MANUAL`: both were once passing, and together they hid a lexer bug (`/*/` closed a comment, so Stonecutter's `/*//` leaked) that lost Lava's `allow` on two nodes from 85.G to M26 |
| `scripts/jar-linkage-check.py` | **ship gate 16** (§94 M3a; replaced gates 4 / 12, `extract-mc-surface.py` + `probe-bands.py` + `mc-surface.txt`, restore from `027a50bdb`): every `net/minecraft` / `com/mojang` reference in each node's **release jar** links on **every** Minecraft version the node declares (the `26.1.2` node's jar on `26.1` and `26.1.1` too). Offline: a stdlib constant-pool parser, the JVM's resolution walk through superclasses and superinterfaces by name **and** descriptor, against Mojang's own client jar (SHA-1 checked against the version JSON) and every library it names; a member reached only through the JDK is looked up with batched `javap`. ⚠️ The `--self-test` (synthetic class files) runs before every real run and a failure **refuses** it; a jar with zero classes, a universe with zero `net/minecraft` classes or under 1000 refs is exit 2. `--control` runs the 26.3 jar on 26.1 and passes only when **both** a member and a class are unresolved. ⚠️ Out of scope, and listed by name as `LOADER-PATCHED`: what a loader puts **into** Minecraft classes (NeoForge / Forge patches, Fabric API's injected interfaces), called from the loader packages. Reflection and string-named lookups are invisible to it |
| `scripts/config-id-audit.py` | which of the 689 **config** item/block ids are absent per band, and which are dead on *every* version (a defect, not drift). `--self-test` + a control floor. Ids come from the committed `scripts/mc-ids.txt`, **never** from `javap` field names, lang keys, or `models/item/` — all three were measured and all three fail silently |
| `scripts/extract-mc-ids.py` | regenerates `scripts/mc-ids.txt` (every vanilla item/block registry id, per MC version) from each version's **data-generator dump**, offline, using the server bundler jar Loom already caches. ⚠️ Dry-run by default; `--write` to apply. ⚠️⚠️ **The manifest is a fact about Minecraft, not about a branch — cherry-pick it, never regenerate it per band.** That is the *inverse* of the `mc-surface.txt` rule above; do not carry that one over |
| `scripts/vacuity-census.py` | which tests **cannot fail** - the vacuous-guard census. Four shapes: no assertion at all, only `assertDoesNotThrow`, an assertion inside a loop over a DERIVED collection with no non-empty floor, and an assert over a derived collection in a polarity that passes when it is EMPTY. ⚠️ **It reports CANDIDATES, never findings** - a human reads each one and confirms by mutation. ⚠️⚠️ **`--self-test` is TWO-SIDED and a real run REFUSES until it passes**, because a detector reporting zero is indistinguishable from a clean codebase - shape A3 shipped reporting ZERO and the zero was a broken detector. `--prove-refusal` feeds it six broken shape sets and asserts every one is refused |
| `scripts/client-world-check.sh` | **ship gate 14, MANDATORY before any release push**: that the **real game client** creates and joins a **new** singleplayer world with mcMMO running in it (Fabric client game test, `./gradlew runClientGameTest`, `src/gametest/`). ⚠️⚠️ **Gradle's exit code is NOT the verdict** — exit 0 without the test's PASS marker is a run that tested nothing, and it FAILS. ⚠️ Exit 2 = the game never launched; not a pass. **NeoForge (85.G M14):** `--loader neoforge --loader-version <build> --probe <probe jar> <jar>` installs that build's REAL client (its installer, SHA-1 checked; `scripts/mclaunch.py` does the launcher's part) and runs the BUILT jar, betas included; common's `src/clientSmoke` driver also leaves the world and checks the save. ⚠️ Vanilla skips the logout on about 1 singleplayer quit in 13, so the disconnect forward is asserted only when `hasDisconnected()` says a logout happened. **Forge (85.H M23):** `--loader forge --loader-version <build> --probe <probe jar> <jar> <mc>`, the same route. ⚠️ A mod jar with no `pack.mcmeta` parks a Forge client on its mod-loading warnings screen, and ticks stop there: a run that stalls with no error, look at the window. Every loader's smoke also asserts mcMMO's data pack loaded whole (root + count) |
| `scripts/boot-check.sh` | that a **built jar** boots a real server on a given version. **Mandatory before any release push**, with gate 14. ⚠️ Its ERROR count was **vacuous** until 2026-09-29 — the old regex could not match `[thread/ERROR]` — so no earlier "0 ERROR" measured anything. **NeoForge (85.G):** `--loader neoforge --loader-version <build> --probe <probe jar> <jar>` installs that build's server (SHA-1 checked) and runs the forward probe (`:neoforge:<node>:probeJar`): every server-side forward and every neoforge-only mixin copy driven with a FakePlayer, verdict `PASS <n>`. **Forge (85.H):** the same with `--loader forge --loader-version <build> --probe <probe jar> <jar> <mc>`. **With `--probe` it boots TWICE (85.H M22b):** boot 1 stamps mcMMO's two entity markers, boot 2 re-opens the SAME world (`-Dmcmmo.forwardProbe.phase=verify`) and reads them back, its own `PASS <n>`; boot 2 never clears the world. **Fabric / Quilt (85.R-am M26 B):** `--probe <fabric probe jar>` (`:fabric:<node>:probeJar`, the same jar gate 14 uses) runs the two boots with the **persistence step only**: Fabric's forwards are gate 15's. Each verdict's second line names its scope. ⚠️ Build the jar under test with `assemble`: `:forge:<n>:jar` writes only `-slim`. ⚠️ The probe does not cover join / disconnect / respawn or anything client-side |
| `scripts/proof_grid.py` | **the release proof's runner** (§105 D8): which cells a release needs, and whether each one is green. `plan --bands <node,…> --class full\|bugfix [--touched mining. --whole 26.3=forge]` looks up each loader's newest build (a failed lookup refuses, it never falls back to the pins) and pins every jar's SHA-256 in `run/proof/<version>/plan.json`; `run` does both launch gates' `--self-test`, then gates 3 / 14 / 15 and the controls on 2 lanes; `status` prints the proof doc's table. Resume after a crash = `run` again; a red gate re-runs only with `--retry-red`. ⚠️ Exit 0 = every gate green, 1 = a red gate **or a scenario that failed twice on one cell, even if it passed later**, 2 = unfinished or nothing proven. ⚠️ While it runs: no Gradle build, no edit to the gate scripts, and **no other heavy job on the PC** (2.1.1's proof: 4 of 7 runs in a row missed one scenario beside a Godot job). `scripts/test_proof_grid.py` feeds each refusal its bad input |
| `scripts/dev-server-smoke.sh` | that the **source tree** boots on the dev server (`runServer`, port `dev_server_port`, `run/server`) and that a commands file's `@expect` lines hold: rung 3 of the `dev-server` skill, for any gameplay, data, mixin, config or command change **before** it is called done. `--loader` from day one; a loader with no project on the branch is exit 2. **Quilt (85.F F.2):** `--loader quilt` runs `:fabric:<node>:runQuiltServer` (Loom's dev classpath with Quilt Loader `quilt_dev_loader_version` swapped in) and also requires Quilt's own `Loading Minecraft <node> with Quilt Loader <v>` line: a Quilt dev run can list mcMMO and never run it. ⚠️ It **never proves the artifact** — gate 3 does. ⚠️ Exit 2 is not a pass. Fingerprints live in `scripts/checks/*.txt` |
| `scripts/release.py` | the band release (§97, 85.J; from CTCL's): `plan` (version, tag, jars, nodes; the R-t refusal), `check-jars` (each jar declares `<version>+mc<range>` and exactly its node's Minecraft versions in all three loaders' metadata), `publish` (exactly the planned jars, as Latest, then the assets and the badge read back; ⚠️ a dry run unless `--force`), `cleanup` (the band's older `v*+26.1…` releases only, never a `mc<VER>-v1.x` tag; ⚠️ a dry run unless `--force`). `scripts/test_release.py` feeds every refusal its bad input; `scripts/test_ci_workflow.py` holds `ci.yml` to it |
| `scripts/master-docs.py` | **the only writer of `master`** (§99, 85.K): `master`'s whole tree computed from one band commit (README, `wiki/`, LICENSE, logo, `.gitattributes`, `FUNDING.yml`, and the band's `master-docs/` at the root) with git plumbing: `master` is never checked out and no working tree is touched. ⚠️ A dry run (added / changed / removed, with counts) unless `--force`. Refuses (exit 1, `master` unchanged): a path outside that allowlist, a source that is not a band, `master` checked out here, a required file missing or empty, removing over half of `master`'s wiki, a broken relative link, `master` moving between read and write. The written tree is read back and must equal the computed one (exit 2 otherwise: Windows text-mode stdin once dropped every path, exit 0). `scripts/test_master_docs.py` feeds each refusal its bad input |
| `scripts/client-world-check.sh --scenarios` | **ship gate 15, MANDATORY before any release push** (§87): that mcMMO's **features work in game** on every loader × version. Common's `ScenarioRunner` creates a new SURVIVAL world in the real client and runs every scenario in `ScenarioRegistry` (`EXPECTED_COUNT` of them), each action a real packet: XP paths, super abilities, sub-skills, refusals, mob-origin routes. Each asserts mcMMO's effect **and** the world's (the drop, block state, damage), with a skill that must not move. Same installed routes and flags as gate 14. It passes only when the result file says every scenario ran and passed. `--control` unhooks every gameplay forward and passes only when **every** scenario FAILED. `--only <id prefixes>` limits a stop's grid to its own skills, **never** a release. ⚠️ Exit 2 = nothing proven: the game never launched, or the budget ran out with nothing wrong so far (default 600 s + 30 s per registered scenario, `CLIENT_CHECK_TIMEOUT` overrides; §92). ⚠️ After any scenario teleport, wait with `Step.atArena` (position **and** the server's teleport confirmation): a teleport to where the player already stands passes a position check at once, and its late packet resets an aim made after it (§92). It replaced gate 6 (`gameplay-smoke.sh`, Fabric-only fabric-carpet, deleted in §87.F; restore from `d9ba29fa2` if ever wanted) |

---

## Build matrix: Stonecutter, four loaders, releases only

**Imported from `../Minecraft-Template` `bdb141f` (owner, 2026-10-27).** ⚠️ `mc/26.x` does not meet
all of this yet: today it builds Fabric only, and TODO.md §85.E – 85.H add the rest. Until then,
treat a gap below as open work, never as permission.

- **Every mod is a Stonecutter build**, even with one Minecraft version. Layout: a loader-free
  `common` branch plus one branch per loader jar (`fabric`, `neoforge`, `forge`), each with a node
  per Minecraft version of the current band. No hand-copied source trees per version or loader.
  Stonecutter conditions in `common` are on the Minecraft version only; loader differences live in
  the loader branches, behind the platform seam.
- **Every build ships Fabric, Quilt, NeoForge and Forge on every node.** Quilt runs the Fabric jar
  (a separate Quilt jar only if a Quilt-only API is needed), but it is a loader in its own right for
  proof: the dev server, client world check and built-jar boot run on Quilt Loader too, and the
  Fabric jar is published for Quilt. **No loader is dropped from a node to get a release out.** If a
  loader has no build for a Minecraft version, that version doesn't join the band: stop and ask.
  **R-at / R-av (2026-12-24):** once TODO.md §105 lands, Quilt gets its own file and its gates run on that file. A loader
  that **never existed** for a back-port's version (NeoForge before 1.20.1; Fabric and Quilt on 1.7.10) is not a dropped
  loader: §106's table says which exist.
- **Minecraft: full releases only, never snapshots.** A version is supportable only when Mojang's
  `version_manifest_v2.json` lists it with `"type": "release"`; pre-releases and release
  candidates are typed `snapshot` there too. No snapshot node, no porting ahead against a snapshot,
  no dependency built for one, and **no declared range that admits one**: a pre-release sorts below
  its release, so an upper bound `<X.Y` or `[X.W,X.Y)` admits `X.Y-snapshot-1`. Declare exact
  release versions, and a test asserts each loader's metadata rejects the next version's snapshot id.
- **Loaders, build plugins and dependencies: full releases where one exists.** Fabric Loader
  `"stable": true`; NeoForge without `-beta`; Forge's `-recommended` promotion over `-latest`;
  Quilt Loader without `-beta`; Fabric API and other mods with Modrinth `version_type: release`;
  Stonecutter, Loom, ModDevGradle and ForgeGradle with no `-alpha`/`-beta`/`-rc`/`-SNAPSHOT`.
  Where a node has no full release, take the newest beta with a dated comment saying why, and an
  open `TODO.md` item to move to the release when it ships. Alpha and `-SNAPSHOT` builds need the
  owner's say-so.

## Configs

A mod that needs a config is built around **one config library that runs on all four loaders on
every Minecraft version of the current band**, so the config is defined once in `common` and every
loader reads the same keys, defaults and file.

- **Pick it by its release matrix over the current band**, not its project page: for every version
  the build lists × every loader, a full-release build exists (Quilt may ride the Fabric build). A
  project's loader list is the union across all its versions and says nothing about one version.
  Record the matrix in the plan and the choice in `.agent/memory/decisions.md`; the library's name
  never goes into these rules.
- **Re-check the matrix whenever the band changes**: a version joins, or the band moves to a new
  major line. Still full? Nothing to do. A gap? Changing library is a Tier 2 decision, never a quiet
  swap, and the version waits until the gap is resolved.
- **Declare it required** in every loader's mod metadata, so a missing library fails at load with a
  message instead of a `NoClassDefFoundError` mid-game. The loader-free scan of `common` allowlists
  the library's API package by name, and nothing else.
- **No library covers all four on every version of the band? Split by loader.** A loader-free
  config model in `common` (keys, defaults, ranges, comments) is the single source of truth, with
  one thin backend per loader behind the platform seam: the loader's native spec on NeoForge and
  Forge, the best full-release library on Fabric/Quilt. A test builds every backend from the model
  and asserts the same keys and defaults, so loaders can't drift.
- **Prove it on every loader.** The dev-server check changes a value and `@expect`s the behaviour
  that value controls. Values the client depends on come from the server, never from the client's
  own file.

---

## Workflow — Scale the Process to the Task

### Tier 0 — Trivial
Typo, comment, string change, single-line fix, rename inside one file.

> Verify the claim → make the change → build → done.

No plan artifact, no memory entry. **If it touches logic, it is not Tier 0. If it deletes
or overwrites anything, it is not Tier 0 either** — destruction has no trivial tier.

### Tier 1 — Standard
Bug fix, bounded feature, refactor under ~5 files. **This is the default tier.**

```
1. Orient      /recall-session   — read state.md, TODO.md, git log
2. Plan        /plan-work        — write the approach into TODO.md
3. Explore     /code-explore     — find the existing pattern; do not invent a new one
4. Research    /research-docs    — only if a third-party API is involved
5. Implement                     — smallest working change
        ↳ anything destructive → /guard-destructive — five gates before the command runs
6. Verify      /build-run        — build + typecheck + lint
        ↳ fail → /debug-errors → back to 6   (budget: 3)
7. Test        /test-iterate     — write it, run it, watch it fail for the right reason
        ↳ red  → /debug-errors → back to 7   (budget: 3)
8. Review      /code-review      — read your own diff like you're rejecting it
9. Record      /save-memory      — decisions + gotchas → .agent/memory/
10. Commit     /git-github       — conventional commit, clean diff
```

### Tier 2 — Complex
New subsystem, architecture change, migration, anything over ~5 files or crossing a
service boundary. **In a mod, always Tier 2:** a new Minecraft version or band, a new loader,
a new networking protocol, a world-data or config-format migration, choosing or changing
the config library, a release.

Tier 1, plus:
- **A written plan reviewed before any code.** File-by-file, with the rollback path.
- **A decision record** in `.agent/memory/decisions.md` *before* implementing, not after.
- **Staged commits.** One reviewable commit per logical unit — never one 40-file commit.
- **An explicit "what I am NOT doing"** section in the plan, to stop scope creep.
- **A blast-radius line for every destructive step** — what it touches, what's lost if it's
  wrong, where it comes back from — and a rollback path that has been verified, not assumed.
  Migrations, deletions, and schema changes get their reverse written and tested *first*.

**Skipping a tier down to move faster is the most expensive mistake available.**
When genuinely unsure between two tiers, pick the higher one.

---

## Attempt Budgets

Unbounded "repeat until green" is an invitation to grind. Every loop stops:

| Loop | Budget | On exhaustion |
|------|--------|---------------|
| Same build/type error | 3 fixes | Stop. Write the failure + all 3 attempts to `gotchas.md`. Report to the user. |
| Same failing test | 3 fixes | Stop. Is the test wrong, or the design? Ask — do not delete the test. |
| Same runtime exception | 3 fixes | Stop. Add logging around the failure and re-run to get real data before guessing again. |
| Exploration with no useful hit | ~10 min | Stop searching. Say what you looked for and where. Ask. |

**"Budget exhausted" is a valid, professional outcome.** Reporting a hard blocker with
three documented failed hypotheses is genuinely more useful than a fourth guess. What is
never acceptable is silently widening the fix (deleting the test, adding a suppression,
`catch {}`) to make the symptom disappear.

**Rule:** if fix attempt #2 for a given failure doesn't work, stop patching and re-diagnose
from scratch. Two failed fixes means the diagnosis is wrong, not the fix.

---

## Memory

**Memory is repo-local files.** Not an MCP server, not chat history. Readable by any agent
in any tool without a network call, and it survives a dead server.

⚠️ **It is NOT committed, and that is deliberate (ruling R-n).** `.agent/` is in
`.gitignore`, so this tree is **local to one working copy**. Two consequences you must plan
around, because nothing warns you:

- **A fresh clone has no memory at all.** Never assume the next machine, the next agent, or a
  band branch can read these files. Anything another checkout must know belongs in `TODO.md`,
  `AGENTS.md`, or the commit message — those are versioned; `.agent/` is not.
- **Memory cannot drift between branches, because it does not travel with them.** There is one
  tree, shared by every branch you check out. Write entries so they read correctly from any
  branch — say which branch a finding is about rather than *"here"*.

```
.agent/memory/
  decisions.md   append-only — what we chose, and why
  gotchas.md     append-only — traps, dead ends, environment quirks
  state.md       rewritten   — where we are right now, what's next
```

### Read at session start
`state.md` first (it's short by design), then grep `decisions.md` / `gotchas.md` for the
area you're about to touch. Before proposing an approach, **check whether it's already
been tried and rejected.** Re-litigating a settled decision wastes the user's time.

### Write at these moments — not just at session end
| Trigger | File |
|---------|------|
| Chose between real alternatives | `decisions.md` |
| A bug took more than 2 attempts | `gotchas.md` |
| Something behaved contrary to the docs | `gotchas.md` |
| An approach failed and was abandoned | `gotchas.md` |
| Finished a phase / about to hand off | `state.md` |

### Entry format — keep it greppable
```markdown
## 2026-08-12 — Short title
**Context:** what forced the decision
**Choice:** what we did
**Why:** the actual reason
**Rejected:** what we didn't do, and why not
**Affects:** src/path/to/file.ts
```

**Write the reasoning, not the diff.** Git already stores what changed; it cannot store
why, or which three approaches failed first. That "why" is the entire point — an entry
that just restates the code is wasted effort.

**A session that changed real behavior and wrote nothing to `.agent/memory/` is incomplete.**

---

## Skills

Skills live in `.github/skills/` (Copilot) and `.claude/skills/` (Claude Code). **The two
trees are byte-identical copies and are synced by hand — edit a skill in both, or they drift.**

Invoke explicitly with `/skill-name`, or let the agent select on the trigger.

⚠️ **Neither tree is committed, and neither is `.agent/`, `CLAUDE.md`, or `.mcp.json`** — all
five are gitignored (R-n). **This file is the only tracked agent-facing document in the repo.**
So every `/skill-name` below is unresolvable in a fresh clone, and the table is a description
of one working copy, not a promise. If a rule must survive a clone or reach a band branch, it
belongs *in this file* — not in a skill, and not in `.agent/memory/`.

| Skill | Use when |
|-------|----------|
| `guard-destructive` | **Before anything irreversible** — deleting, overwriting, force-pushing, dropping, pruning, destroying; or writing code that does |
| `recall-session` | Starting or resuming work; "what was I doing?" |
| `plan-work` | Any Tier 1+ task, before the first edit |
| `code-explore` | "Where is X?", "does this already exist?", finding the pattern to follow |
| `research-docs` | Any third-party API, SDK, or config option |
| `build-run` | Install, build, typecheck, lint, dev server |
| `dev-server` | Proving a change on a live dev server, booting a built jar on a real loader server, the client create-world check; **before any release push** |
| `mc-port` | Minecraft versions, bands, the Stonecutter four-loader matrix, release-only pins, the config library, mappings, mixin targets that move, the current-band support policy |
| `debug-errors` | Build fails, type errors, exceptions, red diagnostics |
| `test-iterate` | Writing tests, fixing a red suite, TDD, E2E |
| `code-review` | Before commit, before PR, security or OWASP pass |
| `save-memory` | Recording a decision, gotcha, or session state |
| `git-github` | Branch, commit, tag, issues, PRs, CI status |

---

## Tools

**Native tools first.** File editing, search, terminal, git, and web fetch are all native
to both Copilot and Claude Code. An MCP server earns its place only by doing something
native tools cannot. Exactly two currently qualify:

| Server | Use for | Skill |
|--------|---------|-------|
| `github` | Issues, PRs, CI runs, releases | `git-github` |
| `context7` | Live library and API documentation | `research-docs` |

Config lives in `.mcp.json` (Claude Code) and `.claude/mcp.vscode-reference.json` (VS Code
format). Both route through `mcp-compressor`, which strips JSON-Schema noise to keep
context cheap.

**GitHub fallback:** if the `github` MCP is absent or erroring, use the `gh` CLI
(`gh auth status` to verify first). Never report a GitHub action as done without knowing
which path actually executed it — a silent MCP timeout looks exactly like success.

> **Dropped, and why:** `think` and `mem0` (Opus 5 reasons natively; memory moved to
> `.agent/memory/` where it survives a dead server); `filesystem` and `git` (duplicate
> native file and git access); `gitnexus` (native grep and semantic search cover
> single-repo work); `playwright` and `context-mode` (E2E runs through the project's own
> committed test suite, and native web fetch covers the rest).

### The compressor pattern
Each server exposes exactly two tools: `get_tool_schema(name)` and `invoke_tool(name, args)`.
**Always call `get_tool_schema` before the first `invoke_tool` for a given operation** —
parameter names change between backend versions. Do not invent tool names from memory.

Never connect directly to a backend URL, even when debugging. The compressor keeps the tool
surface stable across backend upgrades and lets a backend be swapped without touching client config.

### Reach for the cheapest tool that answers the question
`grep_search` / `file_search` → `semantic_search` → MCP.
If you know the exact symbol name, `grep_search` beats semantic search every time.
Escalate only when the cheaper tool actually came back empty — not preemptively.

---

## Definition of Done

Not done until **all** of these are true:

- [ ] Zero errors in diagnostics; build exits 0
- [ ] Lint and typecheck pass with no new suppressions
- [ ] A test exists that fails if this change is reverted
- [ ] Full suite green — no regressions
- [ ] **If it ships in a release: the game was launched** — `client-world-check.sh`, its
      `--scenarios` run (gate 15: the whole registry on every loader × version, plus `--control` on
      one cell per loader) and `boot-check.sh` exit 0 on every band being released, recorded in `TODO.md`
- [ ] Every node builds and is proven on Fabric, Quilt, NeoForge and Forge; no snapshot
      Minecraft anywhere; no pre-release pin where a full release exists, and every one
      left has a dated reason
- [ ] Every error path logs something useful
- [ ] **Every destructive path is guarded** — dry-run default, confirmation showing counts,
      refusal on an empty filter, logging with the recovery path
- [ ] **A test proves each guard blocks** — bad input in, nothing destroyed
- [ ] **Every destructive step taken during this work had a verified rollback**, and it's
      written down in `TODO.md` rather than remembered
- [ ] `TODO.md` reflects reality
- [ ] `.agent/memory/` updated if anything non-obvious was decided or discovered
- [ ] **Caveat-expiry pass done** — see below
- [ ] Diff self-reviewed — no debug code, no commented-out blocks, no secrets

### The caveat-expiry pass

**A doc caveat outlives the defect it describes.** When a fix lands, grep `README.md` and `wiki/`
for the **symptom**, not for the file you edited — the page carrying the stale warning is almost
never the page the fix touched. Five have already been caught this way: four in the 2026-08-10
refresh (Limit Break's "dead enums", the rank-ladder sentence left attached to the wrong subject,
the `Config_Version` count, a missing ModMenu tab) and a fifth in Phase 7.3, where the README
called Cooking *"still planned, no code yet"* in one paragraph and documented the shipped skill in
the table above it.

Two blind spots that a per-commit doc edit **structurally cannot** reach, so check them explicitly:

1. **A page that was never created.** Audit the roster against `PrimarySkillType.values()`, never
   against the diff — an added enum constant is invisible to every incremental edit. Cooking shipped
   across six commits with zero mentions in all 16 wiki files.
2. **A claim that is true on `master` and false on a band.** One GitHub wiki serves every band, so
   *"X is vanilla in \<version\>"* reads as *"X works for you"* to a player three bands down. State
   the Minecraft version a feature needs; never state what version the build targets.

"It works on my machine", "I'll add tests later", and "the delete path is obviously fine"
are not entries on this list.
