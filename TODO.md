# Multi-Version Support — Development TODO

**Scope:** 🔴 **CHANGING, see §85 (owner, 2026-10-27).** `26.x` becomes **one band branch for
`26.1` – `26.3` on Fabric, Quilt, NeoForge and Forge**, aiming at **one jar**. The repo moves to the
**CTCL layout**: `master` carries docs and tooling and **no mod code**, with one branch per major
version. **`1.21.x` is frozen and stays Fabric only** (R-ad, `mc/1.21.11` included). Until §85
lands, what ships is Fabric only, on every stable **`1.21.x` (12)** and **`26.x` (4)**, and the
strategy below still binds. The `1.20` line was ruled IN by R-v and back OUT by **R-x**
(2026-08-20) before any of it was built — it is out of scope on **scope grounds, never measured**.

**Strategy:** branch-per-band (ruling **R-a**). `master` **is** the newest band; `mc/**` exists only
for older bands and is cut by hand. A **band** = a contiguous range of MC versions across which
mcMMO's touched surface is identical, measured by `scripts/probe-bands.py` against the 1415-record
manifest — a lookup, not a judgment call.

> **Archives — SEVEN files, and they hold the evidence this one summarises.**
> ⚠️ This line said *"five"* while **six** existed — the section-64 archive was never added to it.
> A list of archives is itself a thing that rots; §82 added the two missing entries.
> Phases 0–7: [plans/completed/TODO-multiversion-phases-0-7.md](plans/completed/TODO-multiversion-phases-0-7.md).
> Everything through Phase 21 (verbatim copy at `06eaaf7ae`):
> [plans/completed/TODO-multiversion-through-phase-21.md](plans/completed/TODO-multiversion-through-phase-21.md).
> **§8.3 and §22 – §33** (verbatim copy at `d5fb36dbf`, the whole `26.2` port):
> [plans/completed/TODO-multiversion-through-section-33.md](plans/completed/TODO-multiversion-through-section-33.md).
> **§37 – §47** (verbatim copy at `ee57abdec`, the nine-branch ship and the harness work):
> [plans/completed/TODO-multiversion-through-section-47.md](plans/completed/TODO-multiversion-through-section-47.md).
> **§48 – §61** (verbatim copy at `11708ca06`, the config-id gate's growth to every kind, the
> `26.x` rename's tail, and the three-gate push that closed the declared range):
> [plans/completed/TODO-multiversion-through-section-61.md](plans/completed/TODO-multiversion-through-section-61.md).
> **§62 – §64** (verbatim copy at `c1a07f64d`, the three code guards):
> [plans/completed/TODO-multiversion-through-section-64.md](plans/completed/TODO-multiversion-through-section-64.md).
> **§65 – §81** (verbatim copy at `0626fe8e0`, the archive/release pair, the GitHub issue queue,
> the 26.3 topology change and the whole vacuity-census family):
> [plans/completed/TODO-multiversion-through-section-81.md](plans/completed/TODO-multiversion-through-section-81.md).
>
> ⚠️ **Do not re-derive a number that lives in an archive, and do not re-open a call recorded there.**
> The `2,639 → 0` compile ladder, the `54 → 0` injector re-derivation and the `186 → 1` suite triage
> each cost a session; this file carries the *result*, the archive carries *how it was arrived at* and
> what was refuted on the way. **Everything below is forward work.**

---

## 🔴 WHERE THIS STANDS RIGHT NOW — read before touching anything

🔴 **This block has now been stale FIVE times, and §82 is the fifth correction.** The edition §82
replaced said **nine branches**, `master` at **`26.2`**, and releases at **`v1.3.x`** — all three
already false since §69 and §80. Its own second paragraph had named the cause four editions earlier:
**a status sentence is never updated by the commit that changes the status, because nothing reads
it.** Saying so did not stop it happening again.

🔑 **So this edition carries COMMANDS, not values.** The `vs origin`, `releases`, `mod_version` and
suite-total rows each gave up their number after rotting; §82 applies that same remedy to the whole
block rather than a sixth time to one row.

| question | run this — never quote the previous answer |
|---|---|
| which bands are **live** | `python scripts/expected_bands.py --list` · `--list-archived` · `--list-all`. ⚠️ **`master` is never listed and IS a live band** (R-a) — the `mc/**` floor is one lower than the band count |
| branches vs `origin` | `git rev-list --left-right --count origin/<b>...<b>` per branch; the loop over all of them is in `.agent/memory/state.md` |
| what **this** branch targets | `grep -E '^(minecraft_version\|supported_minecraft_versions\|mod_version\|java_version)=' gradle.properties`, on the branch you are standing on |
| what actually **shipped** | `gh release list`. ⚠️ A tag is not a release, and `git tag --list` errs in **both directions at once** — `git ls-remote --tags origin` is the instrument |
| suite | `./gradlew test`. ⚠️ **TWO test tasks — the baseline is the SUM**; quoting one reads as a 13-test regression that does not exist. Per-band totals legitimately differ and **no branch is expected to lead** |
| gates | *The ship gate* below, run inside `git clone --local --no-hardlinks . <scratch>` — four gates prefer **remote** refs and will grade a stale remote from this working copy |

📌 **Measured 2026-09-29 (§84) as a DATED SAMPLE, not a carried fact:** ten branches — four live
(`master` at `26.3`, `mc/26.2`, `mc/26.1.2`, `mc/1.21.11`) and six archived `1.21.x` — all four live
at `0 ahead / 0 behind origin`, `mod_version=1.5.2-SNAPSHOT`, `v1.5.2` published to the live four
with `Latest` on `mc26.3-v1.5.2`, and **20 of 20 GitHub issues CLOSED**. Re-measure before
repeating any of it.

⚠️ **A clean compile and a green gate are STRUCTURAL.** §32 found a mixin bound to the *wrong live
method* while every structural gate read green, `mc/1.21.1` shipped a `/summon` origin gap past
67/67 injectors and a clean boot, and §42 found an injector on a new band that compiled perfectly
and bound to **nothing**. Application is not coverage.

---

## What ships today — **four live bands, six archived, all ten on the remote**

🔴 **This table has now gone stale THREE times, and the third was a missing ROW, not a wrong value.**
The 2026-08-26 edition was headed *"6 branches pushed"* with `mc/26.1.2` omitted and every tag at
`v1.2.0`. Its replacement then sat at `v1.3.1` through three bumps. The edition §82 replaced had
learned to drop the version — and still **omitted `mc/26.2` entirely** while handing `master` the
`26.2` row that branch now owns. §69 Phase C cut the band and added a row here to nothing.
🔑 **Dropping a rotting NUMBER does not protect a rotting SHAPE.** The remedy that saved the version
cells is useless against a missing row, because nothing counts the rows.

⚠️ **There is no per-version jar and there never was. One jar covers a band**, via the range in its
own `fabric.mod.json`.

✅ **Measured 2026-09-23 (§82)** from each branch's `fabric.mod.json` and `gradle.properties` —
`git show <branch>:<path>`, not read off one checkout.

| Branch | MC versions covered | `depends.minecraft` | |
|---|---|---|---|
| `master` | `26.3` | `~26.3` | **live** |
| `mc/26.2` | `26.2` | `~26.2` | **live** |
| `mc/26.1.2` | `26.1`, `26.1.1`, `26.1.2` | `>=26.1 <26.2` | **live** |
| `mc/1.21.11` | `1.21.11` | `~1.21.11` | **live** |
| `mc/1.21.10` | `1.21.9`, `1.21.10` | `>=1.21.9 <1.21.11` | 📦 archived |
| `mc/1.21.8` | `1.21.6`, `1.21.7`, `1.21.8` | `>=1.21.6 <1.21.9` | 📦 archived |
| `mc/1.21.5` | `1.21.5` | `>=1.21.5 <1.21.6` | 📦 archived |
| `mc/1.21.4` | `1.21.4` | `>=1.21.4 <1.21.5` | 📦 archived |
| `mc/1.21.3` | `1.21.2`, `1.21.3` | `>=1.21.2 <1.21.4` | 📦 archived |
| `mc/1.21.1` | `1.21`, `1.21.1` | `>=1.21 <1.21.2` | 📦 archived |

🔑 **📦 archived means KEPT, NOT DELETED** (§69 Phase D, owner ruling). The branch stays, its
published **`v1.4.0`** stays downloadable, and only **propagation and auditing** stop. Drift against
an archived band is **expected and is not a finding** — that is the whole point, because a guard that
is red for an expected reason is a guard people stop reading. The declaration is
`scripts/expected-bands.txt`; **read it before you back-port.**

**Shipped coverage is continuous `1.21` → `1.21.11` plus `26.1` → `26.3`.** 🔴 **THE VERSION HAS LEFT
THIS TABLE, AND THAT IS THE FIX.** It read `v1.3.4` in nine cells after already going three bumps
stale once. The tag **shape** is the stable fact — `mc<VER>-v<mod_version>`; the version inside it is
not. **Measure it, never quote it:** `git ls-remote --tags origin` for what shipped, and
`grep -E '^mod_version=' gradle.properties` for what the next push would ship.
⚠️ A tag list proves a TAG exists, not that a RELEASE did — `gh release list` is that question.
🔑 **`git tag --list` is not the instrument**: a local tag list is a **cache**, and it was once wrong
in both directions at once — six tags the remote did not have, one it did. Agreement today is not a
property of the instrument.
✅ **The six `v2.2.050` tags are DELETED and their provenance is settled (§63).** `2.2.050` **was**
this repo's `mod_version` until R-s. 🔴 **They were a lower bound, not a count — 62 local tags are
absent from the remote**, same cause; the rest await the owner's call (see *Carried debt*).

🔑 **NO ship gate reads the remote TAG list — and this sentence no longer carries a COUNT, which is
the fix.** It said *"the eleven gates"* until §56.4 added gate 12, then *"the twelve gates"* until
§78 added gate 13 — **the same number rotting three times inside a sentence that stayed true
throughout.** The claim is about what the gates do not do; the tally only ever supplied a way to be
wrong. Gates 9/10/11/13 compare branches; the release sweep enumerates `gh release list`, which a
bare tag is invisible to. ⚠️ One bare tag exists and is not a release: `v1.21.11-baseline`.
🔴 **The `Latest` release badge is decided by a RACE and has now been won by the wrong band TWICE**
(§80, §81 — the second time by the **oldest** band). **A symptom fixed twice is a cause that needs
fixing**; it is an open row in *Carried debt*.

---

## Skill coverage per band — audited 2026-08-19

**Does every band ship every skill?** Answered mechanically, by comparing git **blob shas** across
branches rather than by reading the code on one of them — `PrimarySkillType.java`,
`SkillAvailability.java` and `SkillGating.java` were byte-identical on all seven.
⚠️ **"All seven" is the 2026-08-19 population and there are TEN branches now** (four live, six
archived). The audit has **not** been re-run since; re-run it before quoting it, and note that an
archived band is expected to drift and is not a finding.

✅ **26 skill constants**, identical everywhere. *(AGILITY is deliberately absent — retired
2026-08-17, its perks re-parented onto Parkour, Swimming and Flying.)*

✅ **Exactly one version gate exists.** `SkillAvailability#isSkillSupported` returns `true` for
everything except entries in its **skill → required-id-paths** map, and each entry is decided by a
**registry probe** — *does this version have the item?* — never by a version number. `SPEARS` is the
only row that fires on a real band.

🟡 **The `MACES` row is INERT on every in-scope version.** `Items.MACE` ships from `1.20.5` and R-x
withdrew the `1.20` line, so nothing that exists can disable it. The code stays — the *mechanism* is
live via `SPEARS`, and `26.x` will need it — but this is the **vacuity shape this repo has caught
thirteen times**. Its disabling half is reachable only through `setSupportedForTesting`.
⚠️ **Do not read a green `MACES` test as evidence the gate works on a real band.**
⚠️ **Do not close a future gap by adding a version number.** One registry expression, correct on every
band, needing no edit when the next band is cut: add a `GATED` map entry, never a second hardcoded
field.
✅ **Residual (risk R12) — CLOSED by §64.2 (2026-09-10).** This read *"the map is hand-maintained.
A NEW skill whose items postdate the floor is added to `PrimarySkillType` and to nothing else, and
nothing goes red."* `SkillAvailability.UNGATED` now records the other half of the decision and
`SkillGatePartitionTest` requires every constant to sit in exactly one of the two sets, so a skill
added to the enum alone fails the build naming both remedies. 🔑 **It found a real omission on its
first run** — `WOODCUTTING`, the last constant, which a comma-anchored regex over the enum source
silently drops. The enum has **26** constants; two sessions independently measured 25.

🔴 **That audit is a statement about SOURCE.** Identical source proves the skill *roster* is uniform;
it does not prove a skill *fires*. The per-band evidence for "it fires" is gate 1's suite count and
gate 6's `gameplay-smoke.sh` count. ✅ **Both have now run on `26.2`** — the suite at 1,861 green
and the smoke at **36 / 0 / 0** (§47) — and on `mc/26.1.2` too (§43.1).
⚠️ **That closes the evidence gap this paragraph was written for; it does not upgrade the audit.**
Identical source still proves only that the roster is uniform.

---

## What is genuinely missing — **nothing in the declared scope**

| Band | MC versions | Status |
|---|---|---|
| `1.21` … `1.21.10` | **11 versions, 6 bands** | 📦 **SHIPPED, THEN ARCHIVED (§69 Phase D, 2026-09-22).** Final release **`v1.4.0`**, still downloadable. The branches are **kept**; propagation and auditing stopped |
| `1.21.11` | 1 version | ✅ **SHIPPED — `mc/1.21.11`, live.** The only `1.21.x` band still propagated to |
| `26.1.x` | `26.1`, `26.1.1`, `26.1.2` | ✅ **SHIPPED — `mc/26.1.2`, live.** The three differ on **zero of 1424** records (§39), so one branch serves all three |
| `26.2` | `26.2` | ✅ **SHIPPED — `mc/26.2`, live.** Cut from `master` by §69 Phase C when `master` moved up |
| `26.3` | `26.3` | ✅ **SHIPPED — `master`, live** (§69 Phase C, released by §80/§81) |
| `1.20.x` | `1.20` … `1.20.6` | 🚫 **OUT OF SCOPE (R-x)** — withdrawn on scope grounds, **never priced** |

🔴 **"Nothing is missing" is a statement about the LIVE set, and the scope it is measured against
MOVED IN BOTH DIRECTIONS.** The old declared range was 16 versions over nine bands. §69 Phase C added
`26.3` and §69 Phase D stopped propagating to six bands, so today **17 versions are downloadable and
four bands are maintained.** A fix now reaches `26.3`, `26.2`, `26.1.x` and `1.21.11`; **eleven
`1.21.x` versions keep serving `v1.4.0` indefinitely.** That is the deliberate outcome, not drift.
🔑 **Do not read this row as a regression to repair.** Re-opening an archived band means moving its
line above `[archived]` **and propagating everything it missed in the same change** — never one
without the other.

⚠️⚠️ **Read a probe-row count as *rows to look at*, never as work to do.** The completed bands are the
calibration and the counts over-predict by 3–6× (`mc/1.21.10`: 10 rows → **1** real change;
`mc/1.21.8`: 32 → **6**; `mc/1.21.1`: 125 → mostly one mechanical rename apiece). What a row count
cannot price is the difference between a **signature change** and an **absence**: `getEntityWorld`
cost `mc/1.21.5` **3** broken sites and `mc/1.21.8` **57**, from the same one row.
🔑 **And the estimate errs the same way at the top of the range.** §31 priced **54 seam redesigns**;
there were **0**. §32.0 priced **8 handler rewrites**; there were **4**, only 2 touching a handler.
**An over-estimate reads as diligence and nobody audits it.** Re-derive the work from the symbols
before trusting any multiplier.

---

## RULINGS

Carried forward and still binding: **R-a** branch-per-band · **R-c/P2-a…e** full platform seal ·
**R-d** playtest stays on master builds · **R-e** `26.x` is its own mini-project · **R-f** master =
newest band · **R-g** as narrowed by **R-r** (`.github/` is back on `master`, holding three files) ·
**R-h** pushes are mine once gates are green · **R-i/R-j/R-k** shared docs are byte-identical on
every branch, the live wiki is never pushed · **R-n** `.agent/` is not committed · **R-o** push all
branches · **R-p** keep the `2.2.050`-style padding *(superseded in practice by Phase 13's `1.x`
line)* · **R-q** band-appropriate equivalents carry `Backport-of:` · **R-s/R-t/R-u** · **P16-1**
`--check` is read-only · **P19-1** the shared governance layer is byte-identical on every branch.

| # | Question | Ruling |
|---|---|---|
| **R-l** | Support floor (2026-08-12) | ✅ **RULED (owner) — superseded R-b's `1.21.5` floor.** Floor moved to **`1.21`**; ship all 12 `1.21.x` + all 4 `26.x`. R-v superseded it for one day; **R-x
withdrew R-v, so R-l's 16-version target is LIVE again and is the current scope.** |
| **R-m** | Band `1.21.1`'s "three absent subsystems" | 🔴 **SUPERSEDED by R-m′ — its premise was measured FALSE. Nothing is disabled.** |
| **R-m′** | What band `1.21.1` really needs (2026-08-19) | ✅ **RULED (owner).** Measured against the real `1.21.1` merged jar with `scripts/javap-mc.sh`: the `EntityAttributes` family is a **rename**, not an absence (all 31 fields present, under a prefix); the eating seam and the sneak seam are absent **as named** but each has a direct predecessor. **Nothing ships disabled**, the `SkillGating` work is **cancelled**, and 8.3 needs **no `master`-side change**. Detail in §8.3. |
| **R-v** | **Extend the floor to `1.20` (owner-ruled 2026-08-19)** | 🔴 **WITHDRAWN BY R-x (2026-08-20) — one day live, nothing built under it.** It had ruled: **support the FULL `1.20` line — `1.20` through `1.20.6`, all 7 versions.** Asked explicitly because of the cost cliff: the DataComponents API does not exist below `1.20.5`, and the mod's item-data, enchantment, food and potion layers are written entirely against it. The owner was shown that this is a **data-layer re-implementation, not a rename sweep**, and chose the full line anyway. **Superseded R-l's floor and deleted the "versions below `1.21`: not requested" line from Deferred.** Target rose 16 → 23 versions. **All of that is reversed.** |
| **R-x** | **Drop the `1.20` line (owner-ruled 2026-08-20)** | ✅ **RULED (owner): the supported range is `1.21` – `1.21.11` plus `26.x`. No `1.20.x` version is supported.** Withdraws R-v and restores R-l's **16-version** target. ⚠️⚠️ **This is a SCOPE ruling, not a feasibility finding.** 22.0 never ran to completion — it was stopped mid-run — so **the `1.20` line was never priced**, and nothing may be written anywhere claiming it was found too expensive. §9 (`26.x`) is explicitly **unaffected** and remains the next project. |
| **R-w** | **`mod_version` for this cycle (owner-ruled 2026-08-20)** | ✅ **RULED (owner): `1.2.0-SNAPSHOT`, minor not patch.** §22.1's `MACES` gate is a user-visible behaviour change — a skill can now vanish on a band — not a bug fix. Nothing has released since `v1.1.0`, and R-t's gate has been refusing every push on all seven branches since. Per R-p the value is identical on every branch; per **R-w′** below, no gate checks that. |
| **R-y** | **Does the identity guard cover `README.md`/`wiki/`? (owner-ruled 2026-08-20)** | ✅ **RULED (owner): YES — both are IN `branch-file-identity-audit.py`.** Closes the call carried from §21.6. R9's noise argument is about a *per-push* audit and does not transfer to a **ship gate**. 🔑 **It found a real defect on its first run**: `mc/1.21.1` had corrected a `wiki/Husbandry.md` sentence that is false on that band, **on that band only** — a rule-1 violation, invisible to `drift-audit.py` by design (it asks whether a `master` commit reached a band, never whether a band holds a fix `master` lacks), so six branches served wrong text to a shipped band's players with every gate green. 🔴 **Depends on R-x.** `BandDocsMatchRealityTest` needs the documented floor strictly below every version a branch ships; `1.20.6` covers all seven **only because no band ships below `1.21`**. Reopen the `1.20` line and these two files must leave the set in the same change, or no state satisfies both guards. |
| **R-z** | **Which branch becomes `26.x`? (owner-ruled 2026-08-20)** | ✅ **RULED (owner): `26.x` becomes `master`, and `1.21.11` is cut to `mc/1.21.11`.** Follows from R-f (master = newest supported band) once `26.1 > 1.21.11` is granted. 🔴 **It trips R10 for as long as the cut is held**: `mc/1.21.11` and `origin/master` both sit at `minecraft_version=1.21.11`, and two branches on one value means each release run reaps the other's release. The mitigation is that the cut stays **unpushed** until `master` compiles — so **R-z is the reason nothing may be pushed**, not merely a topology note. ⚠️ Recorded here on 2026-08-20 because it had been ruled in §27 and written only to `.agent/memory/`, which is not committed (R-n) and therefore invisible to a fresh clone. |
| **R-aa** | **Java 25 vs gate 10 (owner-ruled 2026-08-20)** | ✅ **RULED (owner): read the Java level from a new per-band `gradle.properties` key.** `26.x` needs Java 25 (Mojang’s own manifest requirement, §27) while `release.yml:117` pins `'21'` and must stay byte-identical on every branch under **P19-1** — no single state satisfies both. The workflow text becomes identical again by referring to the key; the **value** is per-band, exactly like `minecraft_version`. Classifies as `BAND_LOCAL` in `gradle-key-identity-audit.py`, so it needs **no new mechanism** — the existing per-key guard already covers it. **Rejected:** installing both JDKs on every branch — it keeps the text identical too, but selects the level *implicitly* via toolchain resolution instead of declaring it, and R-y’s precedent is that a shared file states its per-band facts rather than inferring them. ⚠️ **Ruled, not built.** It lands in the same change that makes `master` pushable; building it earlier would put a `25` in a workflow on six branches that need `21`. |
| **R-ab** | **Gate 7 is permanently red — how? (owner-ruled 2026-08-26)** | ✅ **RULED (owner): a waiver file, `scripts/drift-waivers.txt`.** The same **11** `master`-only `26.x` commits read MISSING on every band; they cannot be back-ported by construction, they should have carried `Backport-not-needed:`, and **six are already published** so amending them is off the table — AGENTS.md forbids applying the opt-out retroactively regardless. So gate 7 fails on every run for a reason no work clears, which is exactly how the **12th** missing commit — a genuine forgotten back-port — becomes invisible. 🔑 **The waiver is structurally retroactive-only: it declares a `cutoff:` sha and REFUSES any waiver whose commit is not an ancestor of it**, so it cannot decay into a general escape hatch that repeals rule 3 — widening the exception means moving the cutoff, which is one reviewable line in a diff. **Rejected:** a `Backport-base:` marker moving each band's base below the `26.x` rename — cheaper to read, but it drops any genuine pre-rename drift out of the window along with the 11. ⚠️ **Explicitly NOT ruled:** lowering `--require-bands` or not running the gate. Both are the make-the-symptom-disappear move AGENTS.md's attempt-budget section names outright. Built in §40. |
| **R-ac** | **§41 + §42 scope and the push hold (owner-ruled 2026-08-26)** | ✅ **RULED (owner), three parts.** (1) **Build the whole R-aa bundle** — the per-band `java_version` key, the `mod_version` bump, §37's deferred commit B and the docs pass, as ONE change per branch, because each alone touches `gradle.properties` and fires a release run R-t refuses. (2) **Cut `mc/26.1.2` this session**, which closes the declared 16-version scope at nine branches — subject to the one check §39 left open: whether `0.155.2+26.1.2` actually LOADS on `26.1`, read out of the jar's own `fabric.mod.json`, not assumed. (3) 📌 **The push hold STANDS**, re-confirmed for the third session running. Nothing is pushed; re-ask. ✅ **SPENT — the hold was lifted by §43 and every hold since by §80** (re-asked a thirteenth time, lifted on a measured condition). 🔑 **A session-scoped hold is RE-ASKED, never inherited** — that is why this row records the answer of its own day and does not carry forward. R14's ~24% suite flake is a second reason — a red release run is currently indistinguishable from a real regression. |

### 🔑 What R-m′ taught, and why it is written down here

R-m was a **cost** re-scope, not a feasibility finding: stop-loss 6.4 fired because `1.21.1` shows
125 probe rows against the largest completed band's 32 (**3.9×**). That was the right rule to apply —
but **a probe-row count measures SYMBOLS THAT MOVED, not WORK.**

⚠️ R-m had also gone stale on its own terms: it named **Agility**, retired 2026-08-17, and predated
the Taming reach fix. Neither error was visible from the ruling itself. **This is the GitHub #7 shape
— a decision recorded as the reason for code, which stopped being true and was never re-checked.**
Apply the same suspicion to R-v's own cost estimates — and note that R-v never got as far as a
measurement before R-x withdrew it, so there is nothing to re-derive: **there is no `1.20` cost
figure in this repo, and there must not be one written from memory.**

---

## The per-band recipe — used by every band cut

Each branch is cut **from `master`, never from the previous band** — otherwise band N inherits band
N−1's back-compat fixes and the diffs stop being independent. The *learning* transfers even though
the branch does not.

- [ ] **x.1** `git switch -c mc/<band>` off `master`.
- [ ] **x.2** First commit pins that band's toolchain in `gradle.properties` **and nothing else**:
      `minecraft_version`, `yarn_mappings`, `loader_version`, `fabric_version`, ModMenu, Cloth.
      ⚠️ **Look the yarn build number up** — it is not derivable from the version
      (`1.21` → `build.9`, `1.21.1` → `build.3`, `1.21.2` → `build.1`, `1.21.3` → `build.2`,
      `1.21.4` → `build.8`).
- [ ] **x.3** `fabric.mod.json` `depends.minecraft` = the band's **range**, not its newest version.
- [ ] **x.4** Verify `.github` inheritance: `git ls-tree -r --name-only HEAD -- .github` on the fresh
      branch must list **exactly three paths** (`FUNDING.yml`, `workflows/release.yml`,
      `workflows/drift-audit.yml`). `.github/` is in `.gitignore`, so anything absent must be re-added
      with `git add -f` **by explicit path** — never `git add -f .github`, which sweeps in the 12
      untracked Copilot files no branch tracks.
- [ ] **x.5** Compile. Work errors against `plans/BAND_TABLE.md`. **Fix inside `fabric/` and
      `platform/` only** — `PlatformBoundaryGuardTest` must stay green. Phase 2's blast-radius cap has
      held on two real MC API breaks.
- [ ] **x.6** 🔑 **Ask first, every band: can `master` absorb the difference instead?** Widening
      `CHEAT_COMMAND` to `Predicate` on `master` cut `mc/1.21.10`'s whole main-source diff to one
      token. It fails when there is no overlapping name on both sides (`getEntityPos`), so ask, don't
      assume.

      ⚠️⚠️ **Then measure the absorption's actual reach — MC API availability is NOT monotonic.**
      `f73031ed9` absorbed the world accessor and its commit message claimed that made one expression
      correct on every band. It does not. Measured across all 12 cached merged jars, reading **both**
      `Entity` and `ServerPlayerEntity` because javap never lists inherited members:

      | MC | `Entity#getEntityWorld()` | `ServerPlayerEntity` covariant | the expression that compiles |
      |---|---|---|---|
      | `1.21` – `1.21.5` | ✅ returns `World` | ❌ none (`getServerWorld()`) | `(ServerWorld) getEntityWorld()` — cast **required** |
      | `1.21.6` – `1.21.8` | ❌ **absent** | `ServerWorld getWorld()` | `getWorld()` — the cast form **does not compile** |
      | `1.21.9` – `1.21.11` | ✅ | ✅ `ServerWorld getEntityWorld()` | either; the cast is a no-op |

      Present at `1.21.5`, gone at `1.21.6`–`1.21.8`, **back** at `1.21.9` — yarn mapping churn, not a
      linear deprecation. An absorption verified against the newest and the oldest version in scope
      can still be **false in the middle**, and `master` compiles either way so nothing would show it.
- [ ] **x.7** 🔑 **Run ship-gate 2 (`mixin-allow-audit.py`) BEFORE gate 1.** 8.2.5b's lesson:
      *"20 compile errors → 0" was NOT the finish line* — four more injectors were broken and
      **compiled perfectly**. Then run the full gate. Then push.
- [ ] **x.8** Back-port anything that belongs on `master` **to `master` first**, then to every other
      band with `Backport-of:` trailers.
- [ ] **x.9** Declare the new band: add its branch name to **`scripts/expected-bands.txt`**, on
      `master` first and then on every band. The floor is what makes *"found no bands"* fail instead
      of reading as a clean audit. Leaving it stale is under-strict rather than noisy — the audit
      still passes — which is exactly why nothing will remind you to do it.
      ✅ **§64.3 collapsed four hand-kept numbers into one declared list.** The floor used to be
      typed into `BAND_COUNT` in `.github/workflows/drift-audit.yml` **and** into ship-gate steps 9,
      10 and 11; `BAND_COUNT` is **gone**, and every consumer now reads
      `python scripts/expected_bands.py --count`. Adding a band is **one line in one file**.
      🔑 **And the check got stronger in the same move: a count became a SET.** A *renamed*
      band keeps the count and breaks the set — the old floor could never see it.
      `python scripts/expected_bands.py --verify` reports both directions by name.
      ⚠️ **It is still hand-maintained.** What changed is the number of copies and the strength of
      the check, not that a human declares it. Run `--self-test` first: *"sets match"* is also what a
      broken comparator prints.
      🔴 **Never regenerate the declaration by globbing `mc/**`.** That makes the comparison
      `len(x) >= len(x)` — always true — and deletes the guard while leaving it looking present.
      `--require-bands` exists *precisely* because that enumeration can come back short.
      ⚠️ **They are allowed to differ by design** — `--require-bands` counts `mc/**` only and
      `master` lives outside that namespace, so a floor one too high returns exit 2 while the same
      run still prints *"No drift"*.
      🔑 **This line used to carry the number, and the number rotted.** It read *"At `6` since
      2026-08-19"* until 2026-09-10, left behind by §43.3's raise to 8 in the ordinary way: the commit
      that changed the status did not update the row that states it. Same defect §62 found six times,
      same fix L587 already prescribes — **stop carrying the number, name the command.** 🔴 It costs
      more here than in a status table, because **a recipe is read at the NEXT band cut**: `6` would
      have set the floor two bands too low, the audit would have passed, and nothing would have said so.
      Raised as 8.3's x.9 one release cycle late, which is itself the evidence: 8.3 shipped and
      released with the floor still admitting five bands, and every gate stayed green throughout.
- [ ] **x.10** ⚠️ **Move the documented support floor in the SAME commit.** `README.md` and
      `wiki/Installation.md` both carry a *"Minecraft **&lt;version&gt; and older are not supported**"*
      sentence — `1.20.6` as of 8.3. That
      sentence is **false on any band below it** and `BandDocsMatchRealityTest` will fail there. Both
      files, on every branch.

---

## §9 — the `26.x` band — ✅ CLOSED (shipped on `master` and `mc/26.1.2`)

🔴 **Its residue is NOT closed** — the open list at the foot of this section (R13, §31.5's
collision sites, the bare loom id, the `TODO.md` invariant) is live and is the reason this section is
still here rather than in an archive. ✅ `config.yml` **left that list on 2026-08-27 (§50)**.

**Its own mini-project (R-e). Do not absorb it into a sweep.**

From `26.1` Minecraft **ships unobfuscated** — verified against the real artifact (`26.2` server jar:
7,434 `net/minecraft/*` classes, zero obfuscated names). Mappings are absent because they are no
longer *needed*, not because tooling is missing. But **Mojang names are not yarn names, and the
schemes differ structurally** (`net.minecraft.item.ItemStack` → `net.minecraft.world.item.ItemStack`;
`ServerPlayerEntity` → `ServerPlayer`; `FoodComponent` → `FoodProperties`), so this band is a
**wholesale rename of the entire MC-facing surface**.

🔑🔑 **This is what vindicated R-a.** No preprocessor directive can bridge an identifier rename of
this size; a branch is the only honest representation.

🔑🔑 **And it is what vindicated Phase 2's platform seal.** The rename hit **96 of the 295 main source
files — every one of them in `fabric/` (74) or `platform/` (22), and 0 of the other 189.** Recipe
**x.5** predicted exactly that on the evidence of two ordinary API breaks; it then held against the
largest input it will ever be given.

| | state |
|---|---|
| **9.1** derive the yarn→official table | ✅ **DONE (§25).** `scripts/derive-official-names.py`, three-way join through Mojang's own ProGuard map, 43-check self-test, **100% of the 1,389 MC symbols**. ⚠️ The table is `1.21.11`→`1.21.11`: it prices the **translation**, never the `26.1` API delta. Never quote the 100% as a §9 estimate |
| **9.2** toolchain | ✅ **DONE (§27), and its premise was measured FALSE.** `26.x` builds on the **existing Loom 1.17.13**. What changed: plugin id → `net.fabricmc.fabric-loom`, `mappings` line **removed entirely**, `modImplementation` → `implementation`, Java 21 → **25** (Mojang's own manifest requirement) |
| **9.3** translate the source **and** the tooling | ✅ **SOURCE DONE (§28–§33)**: 2,639 → 0 compile errors, 54 → 0 dead injectors, 186 → 1 red tests. ✅ **TOOLING DONE (§38, §36)** — see the checklist below, every box ticked |
| **9.4** cut the band | ✅ **DONE (§42).** (a) *Which branch?* — ruled: `26.x` **becomes `master`** and `1.21.11` was cut to `mc/1.21.11` (R-z, honouring R-f). (b) *One band or two?* — ✅ **TWO, and it is MEASURED now (§38), not inferred.** `probe-bands.py --versions 26.1,26.2 --control 26.2` on `master`: control green, **84 of 1424 records vary**, and the two versions do **not** collapse into one band. The ecosystem split (`[26.1, 26.1.1, 26.1.2]` vs `[26.2]`) reached the same conclusion by a different route. **`master` takes `26.2` alone; `26.1.x` is a future band.** ✅ **§39 closed the residue**: `26.1.1` and `26.1.2` were Loom-resolved and probed, and all three `26.1.x` versions are **identical on 1424 of 1424 records** — so the `26.1.x` line is ONE band, `mc/26.1.2`, and the declared 16-version scope needs exactly **one more branch** |
| **9.5** full ship gate | ✅ **RUN (§35, §43.4).** Gate 1 (suite 1,861), gate 2 (`ZERO=0 OK=60 SLICE=1`), gate 3 (`boot-check.sh`, exit 0) and gate 6 (**36/0/0**, control failing as it must) are all green on `26.2`; gates 7/8/9/10/11 ran post-push in §43.4 and 7/9/10/11 again in a local clone after §47. ✅ **Gates 4 and 5 have BOTH now run on `26.2`, and this row's caveat was FALSE when read.** It said neither had a recorded `26.2` run — but §56.1 recorded gate 5's first `26.2` run, PASSED, **in this same file**, and the row was never revisited. 🔴 **It was not inert: a peer session quoted it back as fact on 2026-09-01**, which is what a stale caveat costs. §59 then ran both on `26.2` against the shipped `v1.3.4` jar — gate 5 PASSED with its vanilla control failing as it must, and gate 4 self-test PASS + `--check` exit 0 over **1011 references / 30 sections / 8 files**, 0 dead-on-every-version. ⚠️ *Absence of evidence* was the right words for the wrong row — the evidence existed two thousand lines below |

### ✅ 9.3's tooling half — DONE (§36, §38). What used to read yarn names

The band cannot run its own gates until its tooling speaks official names.

- [x] ✅ **`probe-bands.py` speaks official names (§38)** — jar resolution moved to the shared
      `scripts/loomjar.py`, plus a **cross-naming refusal**, a **non-relocating control** and a
      `--self-test`. `master` is probeable, and 9.4(b) is now measured rather than inferred.
- [x] ✅ **`javap-mc.sh` resolves through the same module (§38)** — and it had been serving a
      **wrong answer on `1.21.11` since §33**: `sort | head -1` picked the mojmap `loom.mappings`
      jar over the yarn one, so `net.minecraft.item.ItemStack` read *class not found* under a
      confident `# javap against Minecraft 1.21.11` banner. Now has a `--self-test` too.
- [x] ✅ **`scripts/mc-surface.txt` regenerated under official names (§36).** 1415 yarn records →
      **1433 official**, `--check` **PASS**. `./gradlew classes testClasses` ran first and
      `build/classes` was complete (537 class files, the same number `--check` disassembles).
- [x] ✅ **Nested-type spelling normalised in `extract-mc-surface.py` (§36)**, bundled with the
      regeneration exactly as planned. `normalise_nested()` + `import_map()` fold `Outer.Inner` to the
      JVM binary `Outer$Inner` **at the import step**, which is where the two scans diverged: the
      bytecode scan always reads `$` out of a constant pool, the source scan took the spelling
      straight off an `import` line. One import — `AttributeModifier.Operation` in
      `SkillAttributeService` — produced a dotted `CLASS` row and two dotted `STATICFIELD` rows for a
      type the bytecode side spelled with `$`. **Dotted-nested rows: 3 → 0.**
      🔑 **It was survivable only because TWO consumers carried the workaround** (`probe-bands.py`
      and `derive-official-names.py` both have a `name_candidates()` that maps the dotted tail back).
      A third consumer that forgets simply reports the type ABSENT on every band — a false positive
      shaped exactly like a real API removal.
      ⚠️ Split at the **outermost** capitalised segment. Stopping at the first `Upper.Upper` pair from
      the end renders `Outer.Inner.Leaf` as `Outer.Inner$Leaf`, a binary name nothing resolves.
      ✅ Seven unit cases (including three negatives and the non-MC `java.util.Map.Entry`), plus a
      **mutation verified to go red on 5 checks** when the pre-fix behaviour is restored.
- [x] ✅ **`mixin-allow-audit.py` runs on a `26.x` branch** — `find_jar` falls back to
      `minecraft-merged-deobf-<mc>.jar`. 26.x ships unobfuscated and yarn publishes nothing for it, so
      the old glob for the *yarn-remapped* artifact could never match: **the one gate that can see a
      mixin selector was unusable on the only branch whose selectors had just been rewritten.**
- [x] ✅ **`scripts/mixin-target-sizer.py`** — new. Classifies every injector target off `26.2`
      bytecode, and `--shadows` covers the `@Shadow`/`@Accessor`/`@Invoker` blind spot below.

### ⬜ Carried out of §31 – §33 — the open list

- [x] ✅ **`boot-check.sh` on `26.2`** — PASSED 2026-08-25 (§35). The R-z hold condition, discharged.
      🔑 **Loom registers NO `remapJar` on `26.x`**, because Minecraft ships unobfuscated there and
      `build.gradle` names no mappings artifact — so the shipping artifact is the plain `jar` task.
      `./gradlew remapJar` fails with *"Task 'remapJar' not found"* on this branch and works on every
      band branch, which is a per-band build-graph difference no gate in this repo looks at.
- [x] ✅ **The docs pass — DONE.** `README.md` carries the `26.2` and `26.1 – 26.1.2` rows, and the
      *"neither is the `26.x` line yet"* floor sentence is gone from `README.md` and `wiki/**` alike
      (grepped 2026-08-26, zero hits). The suite is 0-failure on all nine, so the deliberately-red
      test is green too. ⚠️ This row sat unchecked while the work was already shipped — the same
      *"a status row is never updated by the commit that changes the status"* shape as the vs-origin
      row above, and the second instance found in one pass.
- [x] ✅ **The owed gate-10/11 sweep — DONE (§37).** Gates 9, 10 and 11 all exit 0 at `--local`.
      **9 paths** for gate 10 (all `scripts/**`; `master` proved the winner on every one) and **1 key**
      for gate 11 (`mockito_version`). ⚠️ **`.gitignore` was NOT owed** — the `30.6` / `.hprof` claim
      that stood here was stale, all eight branches already carry blob `b432715f0`.
      🔑 Mockito had to move: `5.14.2` carries **Byte Buddy 1.15.4**, which rejects **Java 25 (class
      file 69)** outright, so every mocking test threw on the 26.x toolchain. *(An earlier edition of
      this line blamed `1.17.7` — that is the version `5.23.0` carries, i.e. the fix, not the fault.)*
      It stays `SHARED`, and its **floor is set by the newest JDK any band uses**, which R-aa makes
      band-local.
      ✅ **"A newer Mockito is fine on the bands' Java 21" is now MEASURED, not asserted** (§37): the
      full suite ran on all seven bands under `5.23.0` — 1846 to 1854 executed, 0 failures each, with
      75 test files importing `org.mockito`.
      🔴 `gradle.properties` is inside `release.yml`'s `paths:` filter, so the mockito half **rides the
      `mod_version` bump with R-aa** or it fires seven release runs R-t refuses. §37 splits the commits.
- [x] ✅ **R-aa — the per-band `java_version` key — BUILT (§41.1).** `release.yml` no longer pins a
      number: a *"Read the JDK level this band builds with"* step reads `java_version` from
      `gradle.properties`, errors on an absent or non-integer value, and feeds
      `java-version: ${{ steps.jdk.outputs.java_version }}` at line 142. Verified against the file
      2026-08-26. ⚠️ This row still read *"Ruled, not built. `release.yml:117` still pins `'21'`"*
      four sections after §41 marked all five of its sub-boxes done — third instance in one pass.
- [x] ✅ **R13 — CLOSED 2026-08-27 (§54).** `--overload-rebind` reports the sites ARMED for a
      silent rebind, from ONE branch and BEFORE a version moves: **2,251 MC call sites, 129 owner
      types resolved against the jar, ZERO armed.** 🔑 The planned cross-band descriptor diff
      **could not work** — master is official-named and the bands are yarn, so every descriptor
      differs by construction. 🔴 The load-bearing half is the **return-type** condition: without
      it all four `Mth.clamp` sites report and javac rejects every one at the use site.
      ⚠️ Composes with `--type-agnostic`; neither is complete alone. Original text: §33.4 closed
      the `equals` family only. *Any*
      method whose narrow overload is deleted while a wider one survives rebinds **silently**, because
      javac must accept it by the language rules. No gate covers the general case.
- [x] ✅ **§31.5 — the collision review list — CLOSED 2026-08-27 (§51).** `--receivers` resolves
      every site's receiver from bytecode in two stages — is it an MC type (542 → 200), and does
      that type actually carry the collision (200 → **39**). **All 39 read by hand, zero defects.**
      ⚠️ **The carried "562 over 38" was stale**; it measured **542 over 35**, closed incidentally in
      §31 – §33 with no commit updating the row.
      🔑 Zero is credible only because 51.3 re-introduced the real `Registry#getId` defect and
      **watched it survive the filter and get reported** — on the exact line it originally lived on.
      🔑🔑 **The finding is where the risk actually sits:** for all 8 surviving names the yarn and
      mojmap members differ in arity or return type, so javac catches a mis-bind. The one that got
      through did so because `equals(Object)` **erased** the type difference. See the new row below.
      Sampling says they are dominated by false positives (`Map.get`, `List.add` on plain Java
      collections sharing a name with a colliding MC member) — but `Registry#getId` was 42 sites,
      **12 of which javac never mentioned**, and one was a live `equals()` in main source returning
      false forever. Plan: (a) filter mechanically on receiver type, reporting the before/after count;
      (b) read every survivor by hand, recording the count **reviewed**, not just fixed; (c) a
      mutation re-introducing one `BuiltInRegistries.*.getId(` that must survive the filter and be
      reported — **a filter never shown to catch anything is a filter that removes everything.**
- [x] ✅ **`config.yml` joins the config-id gate — CLOSED 2026-08-27 (§50).** It is now read by
      **both** halves: `config-id-audit.py` (9 sections, +186 refs → **875 across 7 files**) and a new
      `ConfigYamlBonusDropsTest` on the live registry, inside gate 1.
      🔑 **This row understated the defect by 26×.** It named one dead id; measuring found **26 dead
      on every supported version**, and the two that mattered were **not** the one that had been
      noticed — `Block_Of_Amethyst` (not a registry id on any version, while `experience.yml` pays it
      500 XP) and a `Chain` with no `Iron_Chain` beside it (chains lost their bonus roll on the four
      newest bands). **A carried row naming a specific defect is a lower bound, never a count.**
- [x] ✅ **`advanced.yml` joins the config-id gate — CLOSED 2026-08-27 (§52), and the row was
      pointing at the wrong file.** `advanced.yml` has ONE id-keyed table (`Hunter.Tiers.Overrides`,
      two keys) and **both are live on every supported version** — the work as specified finds
      nothing. The real gap was a whole KIND: `mc-ids.txt` carried `block` and `item` only, so all
      138 entity-keyed rows had never been audited on any branch. 🔴 **Six defects, two of them
      severe**: `Vex` and `Creaking` paid **zero** combat XP (an ABSENT row, which no id audit can
      see), and `Snow_Golem`'s deliberate `0.0` was inert under the Bukkit spelling. See §52.
- [x] ✅ **`build.gradle:2`'s bare `fabric-loom` id — MEASURED, CLOSED by §64.1 (2026-09-10).**
      The wording above was *"Resolved on `master` (it is the explicit non-remap id); what the
      **bare** id does on the `1.21.x` branches is inferred, not measured"* — and §62 carried it
      across **verbatim, deliberately, "including wording I think is now wrong"**. 🔑 **Measuring it
      is the event that earns the rewrite; until 64.1 there was nothing to replace it with.**
      Read out of Loom 1.17.13's bytecode: five plugin ids are registered, and
      `LoomGradleExtensionImpl`'s constructor branches on `hasPlugin("net.fabricmc.fabric-loom")`,
      setting `disableObfuscation=true` and `finalizeValue()`-ing it — forced and unoverridable —
      which forces `dontRemap`. The bare id leaves both computed. So the parenthetical was **right**,
      and §35's *"Loom registers no `remapJar` on `26.x`"* now has its mechanism.
      ⚠️ **Reading the wrapper classes alone gives the opposite, convincing answer**: both
      `LoomNoRemapGradlePlugin` and `LoomRemapGradlePlugin` merely `plugins.apply("fabric-loom")`.
      🔴 **The row was right that it matters, and understated how**: a *coordinated* conversion of a
      band to `master`'s whole posture is internally coherent and no gate inspects that line —
      `build.gradle` is outside gate 10's identity set by design and gate 11 reads
      `gradle.properties` keys only. Guarded by `BandLoomRemapPostureTest`, anchored to
      `minecraft_version` rather than to self-consistency, because self-consistency calls the
      converted band correct.
      ⚠️ **Corrected while measuring:** the conversion does fail today, but *incidentally* — on
      `cloth-config`'s access widener, an optional dependency, with an error naming the wrong
      culprit. Not "no gate catches it"; "nothing names it, and the accidental catch can vanish".
- [x] 🚫 **RETIRED 2026-09-22 by owner ruling (§71, ruling 2). `TODO.md` has NO cross-branch identity
      invariant any more, and that is now the deliberate, recorded state rather than a default.**
      **Why retired rather than repaired:** the `26.x` split already decided it. `master` genuinely
      does not describe the same product as `mc/1.21.11`, so one blob across ten branches would
      require the document to be **wrong on nine of them**. Byte-identity would have bought
      consistency at the cost of correctness — and **R-y's first run proved the band can be the one
      that is right**, with identity intact the whole time.
      🔑 **The failure this closes is not the drift; it is the SILENCE.** The row below predicted its
      own ending in writing (*"decided by default rather than at 9.5"*), the default won anyway, and
      **no gate went red** because `TODO.md` sits in the seam: excluded from `drift-audit.py`
      (propagation), absent from `branch-file-identity-audit.py` (identity). **A written prediction
      is not a guard.**
      ⚠️ **The seam is NOT closed, and must not be read as closed.** Retiring the invariant means
      nothing is expected of `TODO.md` across branches — it does **not** mean something now checks it.
      This is the **second** file to fall in that exact gap (`mod_version` was the first, closed by
      **R-w′**'s per-key guard). **Two is a pattern: when a shared file needs neither equality nor
      propagation, no guard in this repo covers it.**
      🔴 **Do NOT "restore" one blob in a later session.** It is retired on purpose; re-propagating
      `TODO.md` to the bands would knowingly ship a wrong document to nine of them.
      ✅ **What `TODO.md` still owes, unchanged:** it stays `master`-authoritative and
      **excluded from propagation**. Band-specific notes belong in the band's own copy.

- [x] ⬜ **The original row, kept verbatim below because the reasoning is the record.**
      **`TODO.md`'s one-blob-on-every-branch invariant.** `master` no longer describes the same
      product as the bands, so propagation cannot fix the drift this time. Decide at 9.5 whether the
      invariant survives the `26.x` split at all.
      📌 **Measured 2026-09-01: the invariant HOLDS — `git rev-parse <b>:TODO.md` is one blob on
      all nine.** 🔴 **That measurement does NOT answer this row, and must not be read as closing it.**
      The row is about whether the CONTENT is true per band; byte-identity is a fact about BYTES. Nine
      identical copies of a document describing `master` is exactly consistent with the concern — it is
      arguably the concern itself. **R-y's first run found `master` and five bands serving a claim that
      was FALSE on `mc/1.21.1`, with byte-identity intact throughout, and the BAND was right.**
      🔑 **Cross-branch equality is not correctness.** What the measurement does buy: declining to
      propagate a `TODO.md` edit would break a nine-way identity by OMISSION, which is this row being
      decided by default rather than at 9.5.
      🔴🔴 **AND THAT IS EXACTLY WHAT HAPPENED. Re-measured 2026-09-22 (§70): the invariant is
      BROKEN — `git rev-parse <b>:TODO.md` yields THREE distinct blobs, not one.**
      `master` alone · `mc/26.2` alone · and **one shared blob on the other seven**
      (`mc/26.1.2`, `mc/1.21.11` and all six archived bands).
      🔑 **The row called its own ending and nothing read it back.** It named "decided by default
      rather than at 9.5" as the failure mode, wrote that down, and then the default won — silently,
      with no gate red, because `TODO.md` is outside gate 9 (propagation) **and** outside gate 10
      (identity). It sits in the seam between the two guards, which is why nothing reported this.
      ⚠️ **The 2026-09-01 line above is KEPT, not corrected in place.** It was true when measured;
      the defect is that it was read as a standing fact for three weeks. A dated measurement is a
      snapshot — this is the same lesson as the *"status row cannot count the commit it is written
      in"* block at the top of this file, arriving in a second place.
      ✅ **ANSWERED 2026-09-22 — the owner took the recommendation and the invariant is RETIRED.**
      See the retirement block immediately above; this paragraph is the question it answers.
      The recommendation on file was *"retire it explicitly, since a guard nobody can satisfy is one
      people learn to ignore"*, and that is the ruling. 🔑 **It was asked, not assumed** — deciding it
      silently is the precise failure §70 reported about this very row.

### 🔑🔑 The five blind spots §29 – §33 found — every one read GREEN on every gate

**This is the part of the archive worth re-reading before writing any guard.** Each is a defect class
this repo's whole gate stack reports as passing, and three are blind **by construction**:

1. **A member that is PRESENT but WRONG.** A compiler loop cannot see it. All 27
   `int cannot be dereferenced` errors were one row (`Registry#getId`) and were caught only by luck of
   the return type; 12 more sites produced **no diagnostic at all**.
2. **A mixin that APPLIES but binds the wrong live method.** `FireworkRocketEntityMixin` selected
   `explode` where the real work moved to `dealExplosionDamage`; `allow=1 computed=1` — a clean row.
   **Application is not correctness, and `--check` cannot tell the two states apart.**
3. **A seam that became a PASS-THROUGH.** `EntityTypeSpawnOriginMixin`'s `create` chain inverted, so
   every caller building its own `EntitySpawnRequest` walked past the injector unstamped — and an
   unstamped mob counts toward mob mastery. The only symptom was `allow=2 computed=1`, which **loads
   fine, because `allow` is an upper bound.**
4. **`@Shadow` / `@Accessor` / `@Invoker` members.** A `@Shadow` is declared *in the mixin*, so javac
   type-checks it against the mixin's own declaration and never asks whether the target has it;
   `@Accessor` names its field in a **string**. `mixin-allow-audit.py` scores injectors only. It fails
   at mixin **apply** time — game start, after every gate is green. **4 of 8 were still yarn, and none
   were broken by 26.x: they were missed by the original port and wrong on every band since.**
5. **A Minecraft name surviving as a STRING LITERAL.** No renamer parses it, javac cannot see inside
   it. §33.5's Husbandry failure was exactly this.

⚠️ **`26.1 > 1.21.11` sorts correctly under semver**, so version *predicates* need no special-casing.
The obstacle was never the version string.

---

## §8.3, §22 – §81 — closed, and where the reasoning lives

Full text in **five** archives:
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

🔑 **How to resolve a `§n` reference with no heading in this file:** §65 – §81 are in the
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

---


## §82 — the seventh archive + the memory compaction — ✅ DONE

**Owner-scoped 2026-09-23:** *"cleanup the todo list and your memory, optimize it as it has become
large and bloated."* Measured before planning, not estimated:

| artifact | before | what it is |
|---|---|---|
| `TODO.md` | **5,074 lines / 415 KB** | §65 – §81 are **3,844 of those lines (76%)**, every one ✅ DONE and none archived |
| `.agent/memory/state.md` | **159 KB / 2,469 lines** | AGENTS.md calls it *"short by design"*. It is the third-largest file in the tree |
| `.agent/memory/gotchas.md` | **437 KB / 6,142 lines** | append-only, never split |
| `.agent/memory/decisions.md` | **304 KB / 4,149 lines** | append-only, never split |
| auto-memory `resume-here.md` | **471 KB / 5,681 lines** | **141 stacked resume points** back to 2026-08-05; all but the newest are `(previous)` |
| auto-memory tree | **2.3 MB / 263 files** | index `MEMORY.md` at 152 lines |

**Rollback anchors, recorded before the first write:**
- pre-§82 `master` tip: **`0626fe8e0`** · pre-§82 `TODO.md` blob: **`9e47c978f`**
- full backup of both uncommitted memory trees + `TODO.md`:
  **`.agent/backup-cleanup-20260923.tar.gz`** (271 entries, gitignored, checksum-verified against
  source before any edit). `.agent/` is not committed (R-n), so git is **not** a rollback path for
  the memory half — this tarball is the only one.

🔴 **`.agent/memory/` deletion is an AGENTS.md absolute stop. Nothing in this section deletes a
memory file.** Every compaction is a **split**: the bulk moves to a dated archive file beside it and
the live file keeps the pointer. Byte count is preserved across the pair and asserted after each move.

### What this found before writing anything

- 🔴 **The `WHERE THIS STANDS RIGHT NOW` block is stale for the FIFTH time** — the exact rot it
  warns about in its own second paragraph. It says **nine branches**, `master` at **`26.2`**, and
  releases at **`v1.3.x`**. Measured: **ten branches** (4 live + 6 archived per
  `scripts/expected-bands.txt`), `master` at **`26.3`**, `mod_version` **`1.5.1-SNAPSHOT`**.
- 🔴 **`What ships today` omits `mc/26.2` entirely** and still gives `master` the `26.2` row that
  branch now owns. The band cut (§69 Phase C) added a row and nothing added it here.
- 🔴 **§68.P is headed ⬜ OPEN and its own body says every phase is DONE or CANCELLED.** This is the
  **fourth** correction to that block, which is the finding its own text already names.
- ✅ **Every "closes HELD until push" hold (§68, §73, §75 – §79) is DISCHARGED** — measured, not
  assumed: all four live bands are `0 ahead / 0 behind` `origin`, and `gh issue list --state all`
  returns **19 of 19 CLOSED**. Those status lines are stale, not blocking.
- ⚠️ **The one-blob invariant is ALREADY broken — THREE distinct `TODO.md` blobs** across the four
  live bands (`master` `9e47c978f`, `mc/26.2` `4a4fc1e2a`, `mc/26.1.2` + `mc/1.21.11` `2f1cd09b0`).
  Known seam hazard; `TODO.md` is excluded from propagation by design. **Reported, not fixed here.**

### The plan

```
1  extract §65 - §81 VERBATIM  -> plans/completed/TODO-multiversion-through-section-81.md
2  append 17 compressed rows to the §8.3/§22-§64 archive table; retitle it §8.3, §22 - §81
3  correctness pass on the SURVIVING live sections against measurement (the six finds above)
4  .agent/memory/  state.md rewritten as a real snapshot; gotchas/decisions split at a date
5  auto-memory     resume-here.md keeps the live point + recent; the 141-deep stack archived
6  MEMORY.md index compressed
```

### What I am NOT doing

- **Not deleting a single memory file, entry or TODO section.** Every byte moves to an archive that
  sits beside the original. A `§n` reference must still resolve — that is the rule the six existing
  archives are built on and it does not get weakened for a tidy-up.
- **Not propagating `TODO.md` to the bands.** §65 was owner-scoped *"on all the branches"*; this one
  was not, and `TODO.md` is deliberately outside both propagation guards. **Flagged for the owner.**
- **Not renumbering any section.** 71 source comments cite `§n` numbers across 11 files; renumbering
  to tidy is the one change no doc pass would catch.
- **Not rewriting `gotchas.md`/`decisions.md` content.** They are append-only by contract. A split
  preserves that; an edit would not.
- **Not touching `TODO.md`'s open rows** — the live play-test, the risk register and carried debt
  carry forward unchanged except where measurement falsified a specific claim.

### ✅ RESULT — measured after, not estimated

| artifact | before | after | |
|---|---|---|---|
| `TODO.md` | 5,074 lines / 415 KB | **~1,390 lines / ~144 KB** | §65 – §81 verbatim in the seventh archive |
| `.agent/memory/state.md` | 159 KB / 29 session blocks | **15 KB / 3 blocks** | 26 blocks verbatim in `state-archive-through-session-17.md` |
| `.agent/memory/gotchas.md` | 437 KB / 322 entries | **147 KB / 113** | 209 August entries in `gotchas-archive-2026-08.md` |
| `.agent/memory/decisions.md` | 304 KB / 168 entries | **87 KB / 51** | 117 August entries in `decisions-archive-2026-08.md` |
| auto-memory `resume-here.md` | 471 KB / 118 resume points | **7 KB / 3** | 115 verbatim in `resume-archive.md` |
| auto-memory `MEMORY.md` | 25.0 KB | **22.6 KB** | only 10% — see below |

⚠️ **That first row is APPROXIMATE ON PURPOSE, and the reason is this section.** It first read
*"1,337 lines"* — measured correctly, and made wrong by the act of writing this results block into
the file it was measuring. **A status row cannot count the commit it is written in**, which is the
lesson the `vs origin` row learned three corrections ago; §82 managed to re-discover it in its own
closing table. `wc -l TODO.md` is the answer, and it always will be.

**What a session actually reads first went `.agent/memory/` 900 KB → 254 KB and auto-memory
494 KB → 30 KB.** Total bytes on disk are **unchanged**: every split was verified by asserting the
moved blocks still appear verbatim in the archive **and** in the live file before the replace landed.

⚠️ **`MEMORY.md` only came down 10%, and that is the honest ceiling.** It is 263 pointers; the link
text *is* the file. Buying more would mean dropping pointers, which is the one thing an index must
not do. **The win was never there** — it was in `resume-here.md`, which is loaded beside it every
session and was **21× larger than the index it supplements.**

### 🔑 What this pass is worth carrying

1. 🔴 **The two biggest files were both a POINTER that had become a LOG.** `state.md` (*"short by
   design"*, per AGENTS.md, and the **first** thing read at session start) held 29 stacked session
   blocks; `resume-here.md` (*"exact next actions"*) held 118 stacked resume points. Neither had a
   rule saying *"replace"*, so *"prepend, leave the rest intact"* became the convention — and each
   grew without any single commit doing anything wrong. **A file whose job is to say WHERE TO START
   must have a bound, or it becomes the thing you have to read before you can start.**
2. 🔴 **Dropping a rotting NUMBER does not protect a rotting SHAPE.** *What ships today* had learned
   the hard-won lesson and dropped its version cells — then **omitted `mc/26.2` entirely** when §69
   Phase C cut the band. The remedy that saves a cell cannot save a **missing row**, because nothing
   counts the rows. Same for the header archive list: it said *"five files"* while six existed.
3. ⚠️ **A status block that warns about its own staleness still goes stale.** `WHERE THIS STANDS`
   opened by naming the cause — *a status sentence is never updated by the commit that changes the
   status* — in its **fourth** edition, and was wrong again by its fifth. Naming a failure mode in
   prose does not install a guard against it. **It now carries the command, not the value.**
4. 🔑 **Archiving is the only compaction that is safe to do unattended.** Every step here was a
   **split with a verbatim assertion**, never an edit or a summary. That is what made a 1.1 MB
   reduction reviewable in one pass — and it is why `gotchas.md`/`decisions.md` stayed append-only
   in fact as well as in name.

### ⬜ Carried out of this section

- [ ] ⚠️ **`TODO.md` is NOT propagated to the bands, and its blob is already THREE-WAY split**
      (`master`, `mc/26.2`, and `mc/26.1.2` = `mc/1.21.11`). §71 ruling 2 retired the one-blob
      invariant deliberately, so this is not a defect — but a band reading its own copy is now
      reading a **5,000-line pre-§82 file**. **Owner call: propagate this cleanup, or let the bands
      keep their own?** §65 was explicitly scoped *"on all the branches"*; §82 was not.
- [x] ✅ **`extract-mc-surface.py --check` was RED on the three non-`master` live bands — CLOSED by
      §83.** Each band's manifest was regenerated on its own build while back-porting #20's codec test
      (never copied), picking up the missing `Blocks#CRAFTING_TABLE` records; `--check` and gate 12
      pass on all four live bands.
- [ ] 🔴 **The `Latest` badge race** — won by the wrong band twice (§80, §81). Cause still open.
      ✅ **§84 avoided it by PUSH ORDER, with no hand edit:** the three bands first, `master` only
      after their releases published, so `mc26.3` published last and took the badge. A procedure,
      not a fix — a `release.yml` `make_latest` pin is still the cause-level close.

---


## §83 — GitHub #20: `26.3` cannot create or join a world; the launch-the-game rule — ✅ DONE (NOT pushed)

**Owner 2026-09-29:** *"i want to add a hard rule that before a version push to git, we confirm the
game works, by actually launching the game into a world with the mod in place, as the 26.3 version
fails to load a new world at all and we didnt catch it before release! check the issues page and
close the issue with no comment"* — plus the player's client log from #20.

### What was measured before planning

- 🔴 **Cause:** `data/mcmmo/advancement/milestone/root.json` has a `display` and no `background`.
  `26.3`'s `Advancement.validate` (bytecode-read, not recalled) refuses **parentless + display + no
  background** with *"Visible advancement roots must have background"*, and **parent + background**
  with *"Only advancement roots can have background"*. ⚠️ *"Visible"* means **has a display** — it
  does not read `hidden`. Registry load fails, so the world never loads: create **and** join.
- ✅ **Only `26.3` enforces it.** The string is absent from the `26.2`, `26.1.2` and `1.21.11` merged
  jars. The `background` format is identical on all four live versions —
  `minecraft:gui/advancements/backgrounds/stone`, as vanilla's own `story/root` writes it.
- 🔴🔴 **Gate 3 WOULD HAVE CAUGHT IT, and was never run.** `boot-check.sh` on the **shipped**
  `mcmmo-1.5.1+mc26.3.jar` (sha256 `9516ddd…`, downloaded from the release, not rebuilt) reproduces
  the player's exception and *"Failed to load datapacks, can't proceed with server load"*. §80 and
  §81 both record **"Gates 1, 3, 4, 5, 6 were NOT run"** — honestly, and nothing stopped the push.
  **A gate that is optional in practice is not a gate.** That is what the owner's rule closes.
- 🔴 **Gate 3's `ERROR/FATAL lines: 0` check is VACUOUS and always was.** Its regex
  `\[ERROR\]|\[FATAL\]` cannot match Fabric's `[Worker-Main-13/ERROR]` format; it prints **0** over
  a log holding **2** ERROR lines. Every recorded *"0 ERROR"* from gate 3 measured nothing. The #20
  crash still fails gate 3 only because the server never reaches `Done (`.
- ⚠️ **A dedicated server is a proxy, not the game.** Vanilla `--quickPlaySingleplayer` shows an
  error screen for a missing world rather than creating one (bytecode-read), so the only automated
  way to drive the client's own **create-new-world** path is Fabric's client game-test API
  (`fabric-client-gametest-api-v1`, already in the 26.3 Fabric API set).

### The plan

```
83.1  fix       gen-milestone-advancements.sh writes `background` on the ROOT only; regenerate
83.2  test      decode every shipped advancement through Minecraft's own Advancement.CODEC on
                bootstrapped registries -- red on the pre-fix root on 26.3, green after
83.3  gate 3    count ERROR/FATAL in the format the log actually uses; self-test both polarities
83.4  gate 14   client-world-check: the REAL client creates a NEW singleplayer world with the mod
                loaded (Loom client game test) -- control: must FAIL on the pre-fix root
83.5  rule      AGENTS.md non-negotiable + ship gate 14 below; no release push without it
83.6  bands     propagate to mc/26.2, mc/26.1.2, mc/1.21.11 from a scratch clone (Backport-of);
                1.21.11 is yarn-named -> translate, never "take master"; each band must BUILD
83.7  issue     close #20, no comment (owner instruction)
```

**Rollback:** pre-§83 `master` tip **`1ef59066b`**; every step is an ordinary commit, reverted with
`git revert`. Nothing in §83 deletes, force-pushes or rewrites history.

### What I am NOT doing

- **Not pushing or releasing.** Not asked — and the rule being added requires gate 14 green on every
  band first. The release decision stays with the owner.
- **Not touching the six archived bands.** Propagation stopped at §69 Phase D, and none of them runs
  a Minecraft that enforces the check.
- **Not running gate 14 across every version in a band's range** — `minecraft_version` only. The
  server-side range sweep (`version-sweep.sh`) stays the range instrument; the limit is stated in
  the gate text rather than hidden.
- **Not fixing the `Latest` badge race or the red `extract-mc-surface.py --check` bands** — carried
  from §82, unrelated to #20. *(The second was closed anyway, as a side effect — see below.)*

### ✅ RESULT — measured, per band

`master` commits: `24d385d0c` fix · `a8a2d7151` gate-3 ERROR count · `e103d7283` gate 14 ·
`8bcb077f0` the rule · `e63c3badd` gate 14 on every band's API. Each back-ported to all three live
bands with `Backport-of:` (5 commits per band). **#20 closed, no comment**, via `gh` (the GitHub MCP
server did not connect this session).

| gate | `master` (26.3) | `mc/26.2` | `mc/26.1.2` | `mc/1.21.11` |
|---|---|---|---|---|
| 1 build + suite (`-Pmod_version=1.5.1`, `> Task :test` bare) | ✅ 177 / 1,961 / 0 | ✅ 177 / 1,957 / 0 | ✅ 177 / 1,957 / 0 | ✅ 176 / 1,951 / 0 |
| 3 `boot-check.sh` on the BUILT jar | ✅ 0 ERROR (+1 excl.) | ✅ | ✅ | ✅ |
| 14 `client-world-check.sh` | ✅ | ✅ | ✅ | ✅ |
| 12 `probe-bands --check` | ✅ 26.3 | ✅ 26.2 | ✅ 26.1, 26.1.1, 26.1.2 | ✅ 1.21.11 |
| `extract-mc-surface --check` | ✅ | ✅ | ✅ | ✅ |

Cross-branch, from a fresh local clone: gate 7 **0 MISSING** on all three · gate 9 distinct · gate 10
**56 shared paths identical** · gate 11 0 violations · gate 13 agrees except declared rules. Every
self-test first. **Gates 2, 4, 5, 6, 8 not run** — nothing they read changed, and 8 is post-push.
⚠️ Suite rows are **per band**; §81 recorded no band totals, so the band check is *"the two new classes
are present and passing"* (codec 3/3, resources 9/9 on every band), not a subtraction.

**Controls — the reason to believe the rows above:**
- Codec test red on the pre-fix root with the player's exact message; red again with a background on
  a child (*"Only advancement roots can have background"*). Structural test red on both.
- Gate 14 with the pre-fix root: **exit 1**, *"Visible advancement roots must have background"* —
  run twice, on both versions of the game test. With the fix: **exit 0**.
- Gate 3 on the **shipped** v1.5.1 jar: **exit 1**. The fixed jar: **exit 0**.
- Gate 3's new ERROR matcher: the old regex fails 4 of its 6 new self-test cases; dropping the
  harness-line exclusion fails 2. Gate 14's wrapper: a *"trust Gradle's exit code"* mutant fails the
  zero-test case.

**What this found beyond #20:**
- 🔴 **Gate 3's `0 ERROR` could never fail** (regex vs the log's `[thread/ERROR]` format). Fixed.
- 🔴 **Gate 13 had no row in the ship-gate list** while the list's own sentence said *"Twelve gates
  are listed"*. Row added; the sentence now carries the counting command, not a number.
- 🔴 **The first cut of gate 14 compiled on only TWO of the four live bands.** The bands span four
  generations of Fabric's client game-test API (4.3.5 · 5.1.0 · 6.0.0 · 6.0.7); `getConnection()` and
  the server `waitFor` arrived in 6.0.0. `client-world-check.sh` reported **exit 2** — *nothing
  proven* — on the other two, which is the contract working. Rewritten to the common subset.
- ⚠️ **A clean cherry-pick onto a 26.x band FAILED TO COMPILE** — 26.3 renamed
  `VanillaRegistries.createLookup` → `createWorldLookup` and `DisplayInfo.getBackground` →
  `background`. The translation hazard is not only yarn-vs-official.
- ⚠️ **`probe-bands.py` crashed (exit 1) in a deep scratch clone** — a Python `scandir` past Windows'
  260-char path limit inside the project-local Loom cache. An uncaught traceback exits **1**, the same
  code as a real finding. Re-run from a short-path clone: green. Carried below.

### ⬜ Carried out of this section

- [x] ✅ **SHIPPED by §84 as `v1.5.2`** (owner: *"bump version to 1.5.2 and push"*). Was: Nothing is pushed: `master` is 9 ahead of `origin`, each live
      band 5 ahead. `mod_version` is still `1.5.1-SNAPSHOT` and `1.5.1` **is already released**, so a
      push alone would build and **not** release — the fix needs a `mod_version` bump (to `1.5.2`) on
      every live band, then the push. Under the new rule, gates 3 and 14 are already green on all four
      bands for this code; a bump-only change leaves that true, but **re-run gate 14 per band after the
      bump anyway** — it is the rule, and it is ~1.5 min a band.
- [ ] ⚠️ **`probe-bands.py` exits 1 on an uncaught exception** — indistinguishable from its own
      "minecraft_version not in supported" exit 1. It should report an environment failure as exit 2,
      as `boot-check.sh` and `client-world-check.sh` do. Trigger: any path over 260 chars.
- [ ] ⚠️ `extract-mc-surface.py` prints *"WARN: expected 42 mixin files, found 41"* on `master` —
      pre-existing, not touched by §83, not investigated.
- [ ] 🔴 **The `Latest` badge race** — still carried from §80/§81/§82.

---

## §84 — ship `v1.5.2`: the #20 fix to all four live bands — ✅ DONE, SHIPPED

**Owner 2026-09-29:** *"bump version to 1.5.2 and push"* — the owner call §83 carried.

### What was measured before planning

- `master` is **+10** vs `origin` (4 × §82 docs, 6 × §83); `mc/26.2`, `mc/26.1.2`, `mc/1.21.11` are
  **+5** each (§83's back-ports). All four read `mod_version=1.5.1-SNAPSHOT`, and `v1.5.1` **is
  published** on all four — so without a bump R-t's *"Refuse a stale mod_version"* kills every run.
- `origin/master` already reads `minecraft_version=26.3`, so no two refs share a Minecraft line and
  push order is **not** load-bearing for R10 this time (§80's ordering constraint does not apply).
- A successful run **reaps that band's `v1.5.1` release and tag** (`release.yml`, *"Delete previous
  release on this Minecraft line"*). That is the designed behaviour, and replacing the 26.3 jar that
  cannot load a world is the point — but it is outward-facing and not undone by a `git revert`.

### The plan

```
84.1 bump    master: mod_version 1.5.1-SNAPSHOT -> 1.5.2-SNAPSHOT  (PATCH: one bug fix + tooling)
84.2 bands   cherry-pick to mc/26.2, mc/26.1.2, mc/1.21.11 with Backport-of: (worktrees in scratch)
84.3 gates   per band, from that band's own checkout, AFTER the bump -- the §83 hard rule:
               1   build + suite, -Pmod_version=1.5.2, --no-build-cache cleanTest; `> Task :test` bare
               3   boot-check.sh --self-test, then on the BUILT jar
               14  client-world-check.sh --self-test, then the run (a game window opens)
84.4 cross   from a fresh `git clone --local --no-hardlinks`: gates 7, 9, 10, 11, 13
84.5 backup  gh release download the four v1.5.1 jars + record their tag shas -- the reap deletes them
84.6 record  gate results below; commit
84.7 push    master, mc/26.2, mc/26.1.2, mc/1.21.11 -- fast-forwards only, checked before pushing
84.8 verify  four runs green by conclusion; gh release list = 4 live at v1.5.2, 6 archived at
             v1.4.0, 0 drafts; Latest badge on mc26.3-v1.5.2 (fix by hand + re-read if the race took it)
```

**Rollback:** pre-§84 tips are `master` `5d5dcc7b0`, `mc/26.2` `20e154bd3`, `mc/26.1.2` `b70ef2ef7`,
`mc/1.21.11` `8a0dd8b70`. Before the push, every step is a local commit (`git revert`). After it,
the undo is **forward**: a bad `v1.5.2` is superseded by a `1.5.3` bump; the reaped `v1.5.1` jars
come back from the 84.5 download or a rebuild of the recorded tag sha. Nothing is force-pushed.

### What I am NOT doing

- **Not fixing the `Latest` badge race's cause** (`make_latest` in `release.yml`). It fires four more
  release runs and needs its own session (row in *Carried debt*). The symptom is fixed
  by hand in 84.8 if it recurs, and re-read.
- **Not touching the six archived bands** — they keep `v1.4.0` (§69 Phase D).
- **Not running gates 4, 5, 6** — a `mod_version` bump changes nothing they read. Stated, not hidden.
- **Not closing the other §83 carried rows** (`probe-bands.py` exit code, the mixin-count WARN).

### ✅ Gates — measured 2026-09-29, AFTER the bump, each band from its own checkout

Bump: `master` `9d0dd3561`; `Backport-of:` it on `mc/26.2` `a66a90ed9`, `mc/26.1.2` `53561ea93`,
`mc/1.21.11` `112be73a2`. Each cherry-pick staged **one line** (`mod_version`) — read, not assumed.

| gate | `master` (26.3) | `mc/26.2` | `mc/26.1.2` | `mc/1.21.11` |
|---|---|---|---|---|
| 1 build + suite (`-Pmod_version=1.5.2 --no-build-cache cleanTest`), `> Task :test` bare, JUnit XML | ✅ exit 0 · 176+1 / 1,948+13 = **1,961** / 0 | ✅ exit 0 · 177 / 1,957 / 0 | ✅ exit 0 · 177 / 1,957 / 0 | ✅ exit 0 · 176 / 1,951 / 0 |
| 3 `boot-check.sh --self-test` (20/20), then the BUILT jar | ✅ **exit 0** · 0 ERROR (+1 excl.) · 0 mixin | ✅ **exit 0** · same | ✅ **exit 0** · same | ✅ **exit 0** · same |
| 14 `client-world-check.sh --self-test` (7/7), then the real client | ✅ **exit 0** · new world created + joined | ✅ **exit 0** | ✅ **exit 0** | ✅ **exit 0** |
| built jar: `fabric.mod.json` version · root `background` present | `1.5.2+mc26.3` · ✅ | `1.5.2+mc26.2` · ✅ | `1.5.2+mc26.1-26.1.2` · ✅ | `1.5.2+mc1.21.11` · ✅ |

Suite totals equal §83's per band exactly, as a bump-only change should — a drop would have meant
something was disabled. Built-jar sha256 prefixes: `772abc3475a6` · `bae46921542b` · `9a2e6fb72045`
· `acb2098c9e89` (local builds; CI builds its own from the same commits).

Cross-branch, from a fresh `git clone --local --no-hardlinks` (every self-test first, all exit 0):
gate 7 **0 MISSING** on all three bands · gate 9 no collisions · gate 10 **56 shared paths identical**
· gate 11 all four live refs `mod_version=1.5.2-SNAPSHOT`, `minecraft_version` distinct · gate 13
agrees except declared rules. `expected_bands.py --verify` 9 declared, none undeclared.

**84.5 backup — done before the push.** The four `v1.5.1` release jars (+ sources) downloaded and
`testzip`-clean; the 26.3 jar's sha256 `9516ddd…` matches the shipped jar §83 recorded. Tag shas the
reap will delete: `mc26.3` `35b1a4261` · `mc26.2` `f0553576e` · `mc26.1.2` `296fa182a` ·
`mc1.21.11` `414c7a7dc`.

### ✅ RESULT — the push, read back from GitHub rather than inferred

- **Pushed in two steps, on purpose:** the three bands first (`git push origin mc/26.2 mc/26.1.2
  mc/1.21.11`), then `master` only after all three had **published**. Every push a fast-forward,
  re-checked against a fresh fetch immediately before it.
- **Four release runs green by exit code AND per step:** `36655713979` (26.2), `36655714171`
  (26.1.2), `36655714089` (1.21.11), `36656005454` (26.3) — each shows *Refuse a stale mod_version*,
  *Create and push tag*, *Build*, *Publish release*, *Delete previous release* = success.
  **Gate 8** (`ci-watch.sh --mutate`, all mutations caught; then `HEAD` per branch) **exit 0** × 4.
- **`gh release list`: 10 releases, 0 drafts** — four live at `v1.5.2`, the six archived untouched at
  `v1.4.0`. `git ls-remote --tags origin`: exactly the four `v1.5.2` tags on the `v1.5` line; the four
  `v1.5.1` releases and tags reaped, as designed.
- ✅ **`Latest` = `mc26.3-v1.5.2`, and no hand edit was needed** — `gh api .../releases/latest` read
  back. The ordering above is why: `26.3` published at 01:39:47, three minutes after the last band.
  🔑 **That defuses the race by procedure, not by fixing it** — the cause row stays open.
- ✅ **The SHIPPED jars, downloaded from the releases (not the local builds):** all four carry
  `fabric.mod.json` version `1.5.2+mc<band>` and the milestone root's `background`. **Gate 3 on the
  shipped `mcmmo-1.5.2+mc26.3.jar`: exit 0**, 0 ERROR, 0 mixin failures — the artifact a 26.3 player
  downloads, on the version #20 broke.
- **20 of 20 GitHub issues closed.**

⚠️ **Not run, and not claimed:** gates 2, 4, 5, 6, 12 — a `mod_version` bump changes nothing they
read, and §83 ran 12 on this exact code. Gate 14 covers `minecraft_version` per band only, as stated
in the gate.

---

## §85 — `26.x` on Fabric, Quilt, NeoForge and Forge, in the CTCL layout; `1.21.x` frozen — ⬜ PLANNED, nothing built

**Owner 2026-10-27, two messages:**
1. *"we want to add support for the 26.x versions for quilt, forge and neoforge. 1.21.x versions stay
   frozen."*
2. *"1.21.11 stays as fabric only. we are freezing 1.21.11. as for the repo layout, the CTCL repo is a
   perfect example of how i want things setup, where main only has readme info etc and no real code,
   and branches for each major version. ideally we produce as few jars as possible. but only within
   reason."*

Tier 2: many sessions. It changes the build, the release pipeline, the branch topology and most of
`scripts/`. **Nothing below is built.**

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

### What was measured before planning (2026-10-27, `master` at `d2160f22f`)

- **The loader coupling is narrow.** **20 of 295** `src/main` files import `net.fabricmc`, all under
  `com/gmail/nossr50/fabric/`: the two entrypoints, `McMMOAttachments`, `McMMOCommands`,
  `PlayerSessionListener`, 14 listeners, the ModMenu integration. Fabric API modules used, by import
  count: `event.player` 12 · `event.lifecycle` 4 · `entity.event` 4 · `networking.v1` 2 ·
  `attachment.v1` 2 · `command.v2` 1. Six `src/test` + `src/gametest` files touch `net.fabricmc`.
- **95** files import `net.minecraft`. On `26.x` all loaders run the same unobfuscated Mojang names, so
  **that coupling is not a loader problem.**
- 🔴 **The Deferred row's blocker looks mis-scoped for `26.x`.** It held NeoForge/Forge *"blocked on
  `platform/` being real interfaces"*. That is a seam over **Minecraft**, and every 26.x loader gives
  the same Minecraft. A second loader needs a seam over the **loader**: the 20 files above.
  ⚠️ This is an inference from import counts; 85.E proves it by compiling `common` with no loader on
  its classpath.
- No access widener exists, so nothing needs translating to an access transformer. Both mixin configs
  say `compatibilityLevel: JAVA_21`, the level Forge's Mixin accepts. 41 mixin classes, 2 configs.
- **Persistence a new loader must reproduce:** two persistent **entity** attachments, `BRED_BY` and
  `MOB_ORIGIN`. Placed-block flags go to their own file (`<world>/mcmmo/placed_blocks.dat`), so Forge
  26.3 not saving **chunk** capabilities does not reach them.
- 🔴 **The three 26.x branches differ today in 16 Java files plus metadata** (`git diff --shortstat`
  over `src/main`):

| from → to | files | lines |
|---|---|---|
| `mc/26.1.2` → `mc/26.2` | 7 | +24 / −31 |
| `mc/26.2` → `master` (26.3) | 11 | +121 / −105 |
| `mc/26.1.2` → `master`, end to end | 17 | +144 / −135 |

  11 of the 16 Java files are mixins or accessors. **These are API changes, not renames.** 26.3 tills
  through the `BLOCK_TRANSFORMER` data component instead of `HoeItem`'s tilling map. The
  `BrewingStandBlockEntity` brew hooks take the block entity instead of `PotionBrewing` + slots.
  `Player.drop` gained a `Prediction` argument. `Util.getPlatform().openUri` became
  `Blaze3D.openPath`.
- 🔴 **So one 26.x jar cannot come from one source compiled once.** CTCL manages it because its code
  uses only API that is identical on every version (its `ClientSmoke` says so in its javadoc). A class
  compiled against 26.1 cannot name 26.3's `BlockTransformer`.
- **What exists upstream, read from metadata (never from memory):**

| loader | `26.1` | `26.1.1` | `26.1.2` | `26.2` | `26.3` | source |
|---|---|---|---|---|---|---|
| NeoForge | `26.1.0.*` (33 builds) | `26.1.1.*` (14) | `26.1.2.*` (122) | `26.2.0.*` (92) | `26.3.0.*` (95) | `maven.neoforged.net` metadata |
| Forge | `62.0.9` | `63.0.2` | `64.1.5` rec. | `65.1.5` rec. | `66.1.0` rec. | `promotions_slim.json` |
| Quilt loader | not checked | not checked | not checked | not checked | listed by meta | `meta.quiltmc.org`; newest loader `0.31.0-beta.4`, **beta only** |

- ⚠️ **Forge has a different major for each `26.1` patch** (62 / 63 / 64), and NeoForge publishes a
  line per patch. Whether one NeoForge or Forge jar loads on all three is unknown; each version gets
  proven.
- 🔴 **Gate 6 (`gameplay-smoke.sh`) drives its player with fabric-carpet**, which does not exist on
  NeoForge or Forge. **Gate 14 is a Fabric client game test.** R-ai covers gate 14's half; gate 6 has
  no NeoForge/Forge form yet.

### "Within reason": the jar-count stop rule (R-af)

| shape | jars for `26.x` | how the 16 differences are carried |
|---|---|---|
| **1 — one jar, version adapters** (recommended) | **1**, all loaders | a source set per Minecraft line (`v26_1`, `v26_2`, `v26_3`), each compiled against its own Minecraft, all packed into the one jar. A small `VersionAdapter` interface in `common` picks one at startup from the running version, and an `IMixinConfigPlugin` applies only that version's mixin variants |
| 2 — one jar per Minecraft line | 3, each all loaders | per-line source sets or Stonecutter, one jar per line. Today's count, merged across loaders |
| 3 — split by loader family | +1 on top of 1 or 2 | CTCL's own `v1.1.0` fallback: Fabric+Quilt in one jar and Forge+NeoForge in another, **only** where their version ranges differ |

**Take shape 1 if 85.C classifies every difference as one of:**
- (a) a call that exists on all three versions: unify it, no adapter;
- (b) a contained adapter seam.

**Stop rule:** if adapters exceed **~10 seams**, or any mixin cannot be expressed as a plugin-gated
variant, fall back to shape 2 and bring the numbers to the owner before building. ⚠️ A wrong
adapter pick fails at **runtime**, not compile time, so every version in the range has to boot and
pass the client check (85.D).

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

### ✅ 85.A — RESULT (2026-10-27, session 25, LOCAL ONLY, nothing pushed)

Two commits on `master`, each cherry-picked to `mc/26.2` and `mc/26.1.2` with a `Backport-of:`
trailer. `mc/1.21.11` is untouched, which is the freeze.

| `master` | `mc/26.2` | `mc/26.1.2` | what |
|---|---|---|---|
| `56daca4e2` | `a6715a2dc` | `6336c14f5` | `mc/1.21.11` → `[archived]`; AGENTS.md live table, translation-rule note, `dev-server` + `mc-port` in the skills table |
| `3886c6a13` | `845a30c87` | `a57552181` | delete the eleven R-ab waivers; AGENTS.md's two descriptions of the file |

🔑 **The second commit was not in the plan, and the gate is what found it.** After the first commit,
gate 7 read **0 MISSING on both live bands and still exited 1**, because all eleven
`scripts/drift-waivers.txt` entries were now **STALE**. They excused `26.x`-conversion commits that
could never reach a yarn band, and `mc/1.21.11` was the last live yarn band. R-ab says a stale waiver
gets deleted, so they were. The cutoff stays, and the file names the commit to restore them from.

**Proof, from a fresh `git clone --local --no-hardlinks` (so `origin/*` = the unpushed local
branches), floor `--count` = **2**:**

| gate | self-test | run | reading |
|---|---|---|---|
| 7 `expected_bands.py` | exit 0 | `--verify` exit 0 | 9 declared: 2 live, 7 archived; also exit 0 against the real origin |
| 7 `drift-audit.py` | exit 0 | **exit 0** | 26.1.2: 76 propagated, 0 MISSING · 26.2: 26 propagated, 0 MISSING · 0 retro-waived, 0 STALE |
| 9 manifest identity | exit 0 | exit 0 | no collisions |
| 10 branch-file identity | exit 0 | exit 0 | 56 shared paths byte-identical |
| 11 gradle-key identity | exit 0 | exit 0 | 12 keys, 10 shared / 2 distinct |
| 13 build-gradle identity | exit 0 | exit 0 | no STALE rule; residue 452/457 and 12/12 |

- **No Gradle run, on purpose:** neither commit touches a file the build or any test reads (grepped
  `src/` for `expected-bands`, `drift-waivers` and `AGENTS.md`: comments only). Gates 1/3/14 are
  release gates, and nothing is released.
- **`release.yml`:** none of `AGENTS.md`, `scripts/expected-bands.txt` or `scripts/drift-waivers.txt`
  matches its `paths:` list, so pushing these commits later fires no release.
- ⚠️ **Push order when the owner lifts the no-push:** push all three branches together. Gate 10 grades
  `origin`, and a partial push reads as drift.

### 85.B — plan (session 25), written before the code

**Overlap decided: no merge. `gameplay-smoke.sh`/`boot-check.sh` stay, and the new script is
separate.** Those two run the **built jar** on a freshly downloaded loader server (rung 6), and
gameplay-smoke needs carpet. `dev-server-smoke.sh` runs the **source tree** through `runServer`
(rung 3) with console-only commands. The shared parts are copied by contract and not re-invented:
the `/(ERROR|FATAL)\]` matcher, the `FAILED TO BIND` → exit 2 rule, and the Windows process
mechanics (`tail -f` on a regular file, never a mkfifo, never `wait`, reap only our own tail by PID).

The repo setup the `dev-server` skill's Part A asks for, all missing today:
1. `dev_server_port=25580` in `gradle.properties`. Taken across the owner's repos, measured: 25565,
   25566, 25567, 25571, 25575, 25577, 25599. It is passed as `--port` on the server run.
2. `loom.runs`: server → `run/server`, client → `run/client`. Today both share `run/`. Gate 14 runs in
   `build/run/` and is not touched.
3. `prepareDevServerRunDir`: writes `run/server/eula.txt` and an empty `server.properties`, each
   **only if absent**, and `runServer` depends on it. It must be configuration-cache safe.
4. `scripts/dev-server-smoke.sh [--loader fabric] [commands-file]`: exit 0/1/2, a fresh log via a
   marker, a built-in console canary, `@expect` / `@allow-error` / `@sh`, `stop` on stdin, never kills
   java. `--loader` resolves to a qualified task (`fabric` → `:runServer` until 85.E's split); a
   loader with no project on this branch is exit 2, not a skip.
5. `--self-test`: drives the real verdict function with synthetic logs in both polarities, including
   ERROR, FATAL, an INFO line that merely says `[ERROR]`, a stale log, a port bind failure, a dead
   console and a missing `@expect`.
6. `scripts/checks/boot.txt`: the fingerprint. `/mcmmo` renders and `/mcstats` dispatches.

**Proof:** `--self-test` exit 0; a real Fabric run exit 0; the same check with the effect reverted
(the `/mcmmo` locale string temporarily changed) exits **1**, and then the edit is reverted.
**Propagation:** `build.gradle`, `gradle.properties` (shared key), `scripts/**` and `AGENTS.md` go to
`mc/26.2` + `mc/26.1.2`, and each band builds before its commit.

### ✅ 85.B — RESULT (session 25, LOCAL ONLY)

`master` `44a7e1588`. Measured on `master` (26.3):

| check | result |
|---|---|
| `dev-server-smoke.sh --self-test` | **exit 0**, 27/27 ran. Two mutants each turn it red: the old bare `\[ERROR\]` regex (4 cases fail) and a dropped freshness check (1 fails). A first mutant attempt via `sed` **never applied** (0 lines changed); it was redone in Python with an applied-count assert |
| run 1, fresh `run/server` | exit **1**: two harness defects, both fixed. Vanilla's first-boot `[main/ERROR] Failed to load properties` (now an empty `server.properties` is pre-written), and the `All dimensions are saved` fingerprint, which 26.3 no longer logs |
| run 2, fresh `run/server` again (run 1's dir renamed to `run/server.85b-run1`) | **exit 0**: server on `*:25580`, canary echoed, 4/4 `@expect`, **0 ERROR lines in the log**, `BUILD SUCCESSFUL` |
| run 3, `/mcmmo` reply reverted in source | **exit 1**, exactly `@expect Use /mcstats to view your skills` failed. Source restored, `git diff -- src/` empty |
| `./gradlew build` | exit 0 · `test` **1948** + `tagBoundTest` **13** = **1,961**, both tasks executed (not cached), equal to §84 |

⚠️ **Push consequence:** this commit touches `build.gradle` + `gradle.properties`, which are in
`release.yml`'s `paths:`. A push fires each branch's release run, and R-t's stale-version gate will
refuse it (`1.5.2` already shipped), so each run goes red without publishing. 85.A's commits don't
fire it. Owner call when the push hold lifts: push as-is and accept three red runs, or hold the push
until 85.J's version bump.

### ✅ 85.C — the measurement (session 25): the stop rule picked SHAPE 1; **the owner chose SHAPE 2** (R-af revised)

Five instruments, because each one is blind where another sees:

| instrument | what it read | result |
|---|---|---|
| `git diff` of `src/main` across the three branches | source | **15** Java files differ, not the 16 recorded above, plus `fabric.mod.json` and `mcmmo.mixins.json` |
| a constant-pool linkage check (scratch `linkage.py`, new) | the **shipped** `mcmmo-1.5.2+mc26.3.jar`, every `net/minecraft` field/method ref resolved through supertypes in each version's merged jar | **13 refs + 6 classes fail somewhere, all inside 8 of our 355 classes.** 0 broken overrides (the 1 class with an MC supertype, `McMMOInfoScreen`, overrides 3 methods, all present on all 5) |
| `mixin-allow-audit.py --mc <v>` over `master`'s mixins | injection points from bytecode | 26.3: 0 ZERO · 26.2: **2** ZERO · 26.1 / 26.1.1 / 26.1.2: **5** ZERO each |
| `probe-bands.py` over `master`'s manifest | declarations, main **and test** tree | 26.1 = 26.1.1 = 26.1.2 resolve byte-identically, so **3 Minecraft lines, not 5**. 111 varying records, most test-only |
| the same linkage check over Fabric API (`fapi_linkage.py`, new) | our 19 FAPI refs vs each version's FAPI bundle (0.145.1 … 0.161.0) | **0 fail.** FAPI adds no seams |

🔑 **Why the linkage check exists:** a source-identical line can fail to link. `Potions.HEALING` is
`Holder$Reference` on 26.1.x and `Holder` from 26.2. Both compile from the same source, but the field
descriptors differ, so 26.3-compiled code throws `NoSuchFieldError` on 26.1. No source diff can
show that. (That one is test-only, since `main` never references it.)
🔑 **Why the probe is still needed:** `BrewingStandBlockEntityMixin` targets `isBrewable` **by name**,
so the allow-audit counts it as binding on 26.2, but its handler signature only fits 26.3. Only the
probe's declaration diff caught it.

**Classification.** "Where" is the version boundary; `≤26.2 | 26.3` means one form before 26.3 and one from it.

| # | ours | the difference | where | class |
|---|---|---|---|---|
| 1 | `CallOfTheWildHandler` | `EntityType.WOLF` → `EntityTypes.WOLF` (constants moved class) | 26.1.x \| 26.2+ | **(a)** `BuiltInRegistries.ENTITY_TYPE` by id, present on all 5 |
| 2 | `EndermanEndermiteLureMixin` | class `EnderMan` → `Enderman` | ≤26.2 \| 26.3 | **(a)** compare the entity type's registry id, not the class |
| 3 | `BrewingStandBrewTimeAccessor` | new `items` accessor | field on all 5 | **(a)** |
| 4 | `EntityDamageListener`, `SecondWindListener` | `knockback(DDD)` → `knockback(DDD, DamageSource, F)` | 26.1.x \| 26.2+ | **(b) seam 1** |
| 5 | `HusbandryListener` | `drop(stack, Z)` → `+ Prediction` | ≤26.2 \| 26.3 | **(b) seam 2**. `Entity#spawnAtLocation` exists on all 5 and would make it (a), but it drops at the feet instead of throwing: a behaviour change, owner's call |
| 6 | `McMMOInfoScreen` (client) | `Util.getPlatform().openUri` → `Blaze3D.openPath` | ≤26.2 \| 26.3 | **(b) seam 3** |
| 7 | `SuperAbilityListener` + `HoeTillingActionsAccessor` | `HoeItem.TILLABLES` → the `BLOCK_TRANSFORMER` component | ≤26.2 \| 26.3 | **(b) seam 4**; the accessor becomes a ≤26.2-only gated mixin |
| 8 | `AbstractFurnaceSmeltMixin` | `@At` target descriptor | ≤26.2 \| 26.3 | mixin variant |
| 9 | `LavaFluidStoneFormationMixin` | `@At` target method | ≤26.2 \| 26.3 | mixin variant |
| 10 | `BrewingStandBlockEntityMixin` | 3 handler signatures | ≤26.2 \| 26.3 | mixin variant |
| 11 | `BredAnimalsCriterionMixin` | target class package | 26.1.x \| 26.2+ | mixin variant |
| 12 | `EntityTypeSpawnOriginMixin` | target descriptor + `EntitySpawnRequest` | 26.1.x \| 26.2+ | mixin variant |
| 13 | `FishingBobberUseMixin` | `@At` target package | 26.1.x \| 26.2+ | mixin variant |

**(c) neither: none.** Against the stop rule: **4 adapter seams** (rule: ~10), and every mixin
difference is a whole-class alternative an `IMixinConfigPlugin` can pick by version (6 pairs plus 1
gated accessor). **→ the rule picked Shape 1.**

🔑 **The owner chose Shape 2 (R-af revised) with Stonecutter (R-aj), and R-ak turned #5 into an (a).**
So 85.D carries **3 seams + 6 mixin pairs** as `//?` blocks across three nodes. Each node compiles
against its own Minecraft, which retires two of the open points below: the test-tree question (each
node compiles and runs its own suite) and the runtime adapter pick. What still holds is that each
jar ships to a RANGE (the 26.1.x jar → 26.1, 26.1.1, 26.1.2), and booting each claimed version
remains the proof.

⚠️ **What this does NOT prove, and 85.D has to:**
- **Linking is not working.** Behaviour can change under an unchanged signature. Booting every
  version (gates 3 + 14 + the dev-server smoke) is still the only proof.
- 🔴 **The TEST tree is compiled against ONE version.** Most of the probe's 111 varying records are
  test references (`Potions` descriptors, `VanillaRegistries#createWorldLookup`). The suite has run
  against 26.3 only. Whether 85.D runs it per version (three test source sets? a classpath swap?) is
  undecided. It is the largest open design question in 85.D, and it is not in the seam count.
- **ModMenu + Cloth Config** (client, optional) were not measured per version.
- The tools and raw outputs are kept in `run/harness/85c/` (gitignored, this working copy only):
  `linkage.py`, `fapi_linkage.py`, the linkage report, the probe table, three mixin-audit runs.
- The linkage check is scratch tooling. Under shape 2 its job shrinks to *each jar against every
  version in its own range*, which is cheap and still worth a gate, with a self-test where a planted
  missing ref must fail. Decide at 85.D.

### ⬜ Carried out of 85.B (found while building it, not fixed in it)

- ⚠️ **26.3 never logs `All dimensions are saved`.** Measured across `build/boot-check/*/`: every
  `1.21.x` and `26.1`–`26.2` log has it, and 26.3's has none. `boot-check.sh:459`,
  `brew-smoke.sh:520` and `gameplay-smoke.sh:540` each poll for it for up to 90 s after `stop`, so
  on 26.3 each one waits out the whole 90 s. None of them **asserts** on it, so no verdict is wrong;
  the cost is wall-clock time. Fix: poll for the run's own exit, or for vanilla `Stopping server`
  (present on all 17 versions), as `dev-server-smoke.sh` does.
- 🔴 **Gate 6's ERROR count is still §83's vacuous regex.** `gameplay-smoke.sh:548` +
  `:568` use `\[ERROR\]|\[FATAL\]`, which cannot match `[thread/ERROR]`. §83 fixed it in
  `boot-check.sh` and not in the sibling. Severity is bounded: gate 6 treats ERROR lines as
  **advisory** and never fails on them (carpet is loaded). But the advisory has printed `0` on every
  run, so its "review the ERROR lines" prompt has never fired. Fix: reuse `log_errors`' anchored form.

### 85.D — plan (session 26), written before the code

**85.D.0 — retire the propagation guards (R-al), on `master`.** Two commits:
1. `chore(85.D.0)`: `git rm` exactly these 9 paths: `scripts/drift-audit.py`,
   `scripts/drift-waivers.txt`, `.github/workflows/drift-audit.yml`,
   `scripts/branch-file-identity-audit.py`, `scripts/gradle-key-identity-audit.py`,
   `scripts/build-gradle-identity-audit.py`, `scripts/manifest-identity-audit.py`,
   `scripts/expected-bands.txt`, `scripts/expected_bands.py`. Then fix every live reference
   (`git grep`, measured: comments only, in `build.gradle:340`, `gradle.properties:35`,
   `derive-official-names.py`, `extract-mc-surface.py`, `gameplay-smoke.sh`, `mixin-allow-audit.py`,
   `probe-bands.py`, `BandDocsMatchRealityTest`, `ConfigIdManifestTest`,
   `WorkflowYamlWellFormedTest`). ⚠️ `extract-mc-surface.py:515` writes its text into the generated
   manifest's header, so editing it changes `mc-surface.txt`. Leave that string alone, or
   regenerate the manifest in the same commit.
2. `docs(85.D.0)`: AGENTS.md (rewrite *Multi-version discipline* to "current band only", drop the
   retired rows from the tooling table), README:397, `wiki/Building-from-Source.md` §§ on archiving +
   back-ports, this file's ship-gate list (gates 7/9/10/11/13 marked retired), risk rows R8/R10/R11.
- **Undo:** `git revert` the commit, or `git checkout dee3c01d8 -- <the 9 paths>`.
- **Proof:** `./gradlew build` exit 0 with totals equal to 85.B (1948 + 13). `WorkflowYamlWellFormedTest`
  still scans a non-empty set (`release.yml`). `git grep` finds no reference to a deleted path outside
  `plans/completed/` and this file's history.
- **Not propagated:** `mc/26.2` / `mc/26.1.2` are frozen (R-al). Their AGENTS.md copies keep the old
  rules. Nobody works there any more, and that is recorded, not fixed.

✅ **85.D.0 — RESULT (session 26, local only).** `master` `7736960bc` (the 9 files deleted, comments
fixed) plus a docs commit (AGENTS.md *Multi-version discipline* rewritten as "current band only", the 5
tooling rows dropped; README; wiki; this file's gates 7/9/10/11/13 and R8 marked retired in place).
`./gradlew build` exit 0 after each commit: `test` 1948 + `tagBoundTest` 13 = **1,961**, both
executed, equal to 85.B. Found on the way and fixed: README said *"Requires JDK 21"* on a branch
that compiles at 25, and the wiki still called `mc/1.21.11` "current" (85.A had missed it).

**85.D.1 — cut `mc/26.x` from `master`'s tip** (after D.0). This is the deliberate band cut AGENTS.md
allows. `release.yml` **stays** on the branch: `WorkflowYamlWellFormedTest` fails closed on an empty
workflow set, and the push hold means nothing fires. 🔴 **Pushing `mc/26.x` before 85.J would run the
old `release.yml` on a Stonecutter build.** 85.J replaces it.

**85.D.2 — Stonecutter, Fabric only, a single project** (`create(rootProject)`, node dirs
`versions/<node>/`). `src/` stays where it is, so 85.E moves each file once (into `common/` or
`fabric/`), not twice. `vcsVersion = 26.3`, so the checked-in code is today's `master` code and the
older forms sit in `//? if` blocks. Plugin pins come from the portal / maven.kikugie.dev, with the
coordinates checked. `loom-back-compat` isn't needed, because every node is unobfuscated
(`net.fabricmc.fabric-loom`). Per-node keys in `gradle.properties` (`fabric_version.<node>`,
`supported_minecraft_versions.<node>`, `modmenu_version.<node>`, `cloth_config_version.<node>`)
take **each branch's current values, no bumps**. One commit per node, each green:
1. **26.3 only.** Controller + central script; the node builds the same jar and the same suite
   (1961) as `master`. Every guard test that reads `gradle.properties` / `build.gradle` (14 files,
   grepped) learns the per-node keys.
2. **+ 26.2.** `//? if` blocks for the 26.2↔26.3 differences, main and test (16 files, see the 85.C
   table). `mcmmo.mixins.json`'s `HoeTillingActionsAccessor` entry and `fabric.mod.json`'s
   `minecraft` / `fabricloader` values become per-node (processResources expand, or an overlay;
   picked by what `MixinManifestDeclarationTest` can still read). Suite = 26.2's 1957.
3. **+ 26.1.2.** The 26.1.2↔26.2 differences (16 files). Suite = 26.1.2's 1957.
4. **85.C's (a) unifications for real:** CallOfTheWild + Enderman by registry id; the `items`
   accessor on every node. Each one shrinks a `//?` block to nothing.
5. **R-ak:** Husbandry's full-inventory drop → `spawnAtLocation` on every node, with a test that fails
   on the old call. Caveat pass: grep `wiki/` for the thrown-item wording.
6. **Scripts that run "the" project:** `dev-server-smoke.sh` and `client-world-check.sh` gain
   `--node <v>` and run `:<v>:runServer` / `:<v>:runClientGameTest`. A bare task runs **every** node on
   one port. `boot-check.sh` already takes a jar + version.
- **Proof, per node:** `./gradlew :<v>:build` exit 0, with suite totals equal to that branch's §84
  numbers (+ R-ak's test); dev-server smoke exit 0; gate 14 exit 0. **Gate 3 on all five versions**,
  each with its own line's jar (the 26.1.2 jar on 26.1, 26.1.1 and 26.1.2).
- 🔑 **Correction to 85.D's proof line above:** gate 14 runs the source tree's client, which is the
  node's own Minecraft, so it can't reach 26.1 / 26.1.1. That is AGENTS.md's already-stated gate 14
  scope (*"each band's `minecraft_version` only"*). Gate 3 covers those two.
- **Deferred to 85.E, stated:** gates 4 / 12 (`extract-mc-surface.py`, `probe-bands.py`) assume one
  manifest per branch, and they need a manifest per node. Not run in 85.D.

✅ **85.D.1 + 85.D.2 steps 1–3 — RESULT (session 26, local only, on `mc/26.x`).**

| commit | what | proof |
|---|---|---|
| `1fc71f6d0` | Stonecutter 0.9.8, node 26.3; `nodeProp`, `NodePaths`, `scripts/lib/node-props.sh`, `--node` on dev-server-smoke + client-world-check, loomjar node-aware | suite 1961; jar = master's bar 4 manifest attrs; dev-server smoke `--node 26.3` exit 0 |
| `e0c5dffee` | restore LF blobs in 11 test files (1fc71f6d0 stored them CRLF; gotchas.md) | `-w --ignore-cr-at-eol` diff empty |
| `0faad8516` | node 26.2: `//? if >=26.3` blocks, HoeTillingActionsAccessor back, `mixins_dropped.26.3` | 26.2 suite **1957**; jar ≡ `mc/26.2`'s; dev-server smoke `--node 26.2` exit 0 |
| `c28ac5b28` | node 26.1.2: `//? if >=26.2` blocks | 26.1.2 suite **1957**; jar ≡ `mc/26.1.2`'s |
| `59fa7ce5b` | CombatMultiplierCoverageTest if-only block | round trip through 26.1.2 byte-identical |

- **"≡" means:** scratch `jarcmp.py`: same entries, classes equal under `javap -v` minus line-number
  tables, resources equal CR-stripped. Its control (26.2 node vs 26.3 node) names all 8 real
  differences, including the two `@At`-only mixins that `javap -c` missed.
- **Round trip:** `"Set active project to <node>"` + `"Reset active project"` returns a byte-identical
  tree for 26.2 and 26.1.2. Run it after every block edit, on a committed tree.

✅ **85.D steps 4 + 5 — RESULT (session 27, milestone 1, local only).**

| commit | what | proof |
|---|---|---|
| `7ad1b7b29` | Enderman by registry id (`CombatUtils.isEnderman`); `items` accessor on every node (javap: same field on all 5) | new `CombatUtilsEndermanIdTest`; mutation `"endermen"` fails 2/2 |
| `f41754c4d` | R-ak: `giveOrDrop` → `spawnAtLocation(level, stack)` (javap: same on all 5) | new `HusbandryGiveOrDropTest`; mutation (old `drop` call) fails it |

Suites, each task executed: 26.3 **1952 + 13 = 1965**, 26.2 **1953 + 8 = 1961**, 26.1.2 **1953 + 8 =
1961** (each = the step-3 total + 4). The round trip through 26.2 and 26.1.2 is byte-clean. Caveat pass:
no README or wiki text described the thrown drop.
🔑 **85.C's (a) for CallOfTheWild was wrong; it stays a `//?` block.** Creating by id needs
`EntityType.create`, whose signature also differs (`EntitySpawnReason` on 26.1.x, `EntitySpawnRequest`
from 26.2) and which runs our `EntityTypeSpawnOriginMixin`, so summons would gain a MOB_ORIGIN stamp.
The alternative is an unchecked cast into the `Wolf`/`Cat`/`Horse` constructors. Neither is a
unification.

✅ **85.D launch proofs — RESULT (session 28, milestone 2, 2026-10-27, `mc/26.x` at `b68da6db4`, local only).**
Every self-test first: dev-server-smoke 28/28, client-world-check 9/9, boot-check 20/20, each exit 0.

| proof | 26.1 | 26.1.1 | 26.1.2 | 26.2 | 26.3 |
|---|---|---|---|---|---|
| dev-server smoke `--node <n>` + `boot.txt` (source tree) | n/a | n/a | **0** (this session) | 0 (s26) | 0 (s26) |
| gate 14 `client-world-check.sh --node <n>` (real client, new world) | n/a | n/a | **0** | **0** | **0** |
| gate 3 `boot-check.sh` on the node's built jar, via `version-sweep.sh --gates 3` | **0** | **0** | **0** | **0** | **0** |

- Each log names its own Minecraft (`Loading Minecraft <v>`), so no run proved a different version.
- Jars (sha256 prefix): 26.1.2 node `dada3d2b2372`, 26.2 `e4e01477a0d2`, 26.3 `1968a17d0c67`.
- Gate 3 took the newest Fabric API per version from maven metadata (26.1 `0.145.1+26.1`, 26.1.1
  `0.145.4+26.1.1`, 26.1.2 `0.155.3+26.1.2`, 26.2 `0.161.0+26.2`, 26.3 `0.165.0+26.3`), not the build
  pins. That is what a player installs. 0 ERROR/FATAL lines on all five, bar the harness's own
  superflat line.
- Scope, stated: gate 14 reaches each node's own Minecraft only, so 26.1 and 26.1.1 are proven
  server-side (gate 3). Fabric only, because 85.E–85.H add the other loaders.

⬜ **85.D remaining:** the snapshot-range fix flagged under the template import above (milestone 3).
`release.yml` on `mc/26.x` still reads `minecraft_version`: never push before 85.J.

### 85.D milestone 3 — plan (session 29), written before the code

**Measured first** (fabric-loader 0.19.5's own `McVersionLookup.normalizeVersion` + `VersionPredicate`,
scratch probe): the loader matches `depends.minecraft` against the **normalized** id, so
`26.4-snapshot-6` is `26.4-alpha.6`, `26.3-pre-1` is `26.3-pre.1`, `26.3-rc-1` is `26.3-rc.1`. Today:

| node | `minecraft_range` | admits (normalized) |
|---|---|---|
| 26.3 | `~26.3` | `26.3.1-pre.1`, `26.3.1-rc.1`, and the untested release `26.3.1` |
| 26.2 | `~26.2` | `26.2.1-rc.1`, `26.2.1` |
| 26.1.2 | `>=26.1 <26.2` | `26.2-alpha.1`, `26.2-pre.1`, `26.2-rc.1`, `26.1.3-rc.1` |

🔑 `~26.3` does reject `26.4-alpha.6`, so the next-minor snapshot alone would not have caught the
tilde nodes: the hole there is the **next patch's** pre-releases. The test probes both.

**Change (owner shape, session 28): one source of truth.**
1. `gradle.properties`: delete the three `minecraft_range.<node>` keys and their comment; reword the
   `supported_minecraft_versions` comment (it is no longer "redundant with" anything; it is the source).
2. `build.gradle`: drop `minecraftRange`; refuse at configuration any `supported_minecraft_versions`
   entry that is not a bare release (`^\d+\.\d+(\.\d+)?$`), so a snapshot id cannot even be declared;
   expand `fabric.mod.json` with the list joined as JSON string items.
3. `fabric.mod.json`: `"minecraft": ["${minecraftVersions}"]` (source stays valid JSON). A JSON array
   in `depends` is an OR of exact versions.
4. `BandVersionLabelTest`: read `depends.minecraft` with Gson as a list (string or array); every
   existing check evaluates "any predicate matches". New: (a) the list **equals** the declared
   versions and every entry is a bare release; (b) the loader refuses every non-release id around
   the band, derived from the declared list (`<v>-snapshot-1`, `-pre-1`, `-rc-1` for each declared
   version, for its next patch and for the next minor, plus the next patch and next minor releases),
   **normalized through the loader's own `McVersionLookup`**; (c) converse: the same check over the
   old `~26.3` and `>=26.1 <26.2` reports admitted ids, so (b) cannot pass by being inert.
5. Caveat pass: grep README + wiki for `~26`, `minecraft_range`, "26.3.1", "later 26.x".

**Proof:** suite per node (3); mutation: put `"~26.3"` back in the processed metadata path → (a) and (b)
fail; gate 3 (`version-sweep.sh --gates 3`) on all five versions with each node's rebuilt jar, since
the loader now enforces a new predicate; round trip through 26.2 / 26.1.2 clean.
**Consequence, stated:** a Mojang hotfix (e.g. `26.3.1`) is refused until it is added to the list and
proven. That is the rule's point, not a side effect.
**NOT doing:** the `fabricloader` floor, the ModMenu beta pin (R-am removes Cloth; ModMenu's pin is
re-checked in M4), anything on another loader.

✅ **85.D milestone 3 — RESULT (session 29, 2026-10-27, local only).** Built metadata, per node jar:
`["26.3"]`, `["26.2"]`, `["26.1", "26.1.1", "26.1.2"]`.

| proof | result |
|---|---|
| suite, `test` + `tagBoundTest`, each task executed | 26.3 **1968**, 26.2 **1964**, 26.1.2 **1964** (= milestone 1 + 3 new), 0 failed |
| mutation 1: `"~${minecraftVersions}"` (old string form) | 2 of 17 fail: exactness + non-release probe; it names `26.3.1-snapshot-1`, `-pre-1`, `-rc-1`, `26.3.1` |
| mutation 2: `supported_minecraft_versions.26.3=26.3,26.4-snapshot-6` | configuration refuses, exit 1, names the id |
| gate 3 on the rebuilt jars (`version-sweep.sh --gates 3`, self-tests 20/20 each) | **0** on 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3; each log `Loading Minecraft <v>`; 0 ERROR/FATAL |

- Jars (sha256 prefix): 26.1.2 `dfcb78306dd9`, 26.2 `3f2d2495015c`, 26.3 `6c95ba877b0b`.
- No `//?` block touched, so the Stonecutter round trip has nothing to move. Gate 14 not re-run: this
  change is loader metadata, and gate 3 is the check that runs the real loader on the built jar.
- Caveat pass: no README or wiki text describes the ranges. **Found, not fixed (owner call):**
  `wiki/Installation.md` says *Java 21 or newer* (26.x needs 25) and calls `1.21.11` *under current
  development* (frozen since R-ad).

### 85.R-am — plan (session 30, milestone 4), written before any code

Tier 2: a config-format migration that touches every loader. **No code in this milestone.**

**Rulings this plan rests on** (owner, sessions 27 – 30):

| | ruling |
|---|---|
| scope | **menu settings only**: the settings the in-game menu edits today move to a TOML `ModConfigSpec`. The 12 mcMMO YAML files stay YAML |
| type | **COMMON**: one global TOML, so a setting applies to every world, as it does today |
| YAML keys | **left in place, ignored, logged**. A YAML value that differs from the TOML gets a warning. Nothing in the player's YAML is rewritten |
| seed | **once, from the player's YAML**: when the TOML does not exist yet, the moved keys take the player's current YAML values |
| Fabric/Quilt menu | ModMenu stays an **optional** entry point opening the FCAP screen. Cloth leaves |
| FCAP delivery | **required, separate install** on Fabric/Quilt and Forge, declared in metadata, never jar-in-jar |
| Forge menu | **our own screen** (no library offers one on Forge 26.x, below) |
| defaults I stated, not objected to | code against **NeoForge's** `ModConfigSpec` API (native on NeoForge, FCAP elsewhere); every moved setting `worldRestart()`, which is today's *"takes effect on the next world load"* |

**Measured (session 30, never recalled):**

- **FCAP release matrix** (Modrinth, `version_type: release`): `26.1.5` (26.1 / 26.1.1 / 26.1.2), `26.2.1`
  (26.2), `26.3.1` (26.3), each on fabric, forge and neoforge. The Fabric build requires Fabric API
  (`>=0.160.6` on 26.3) and `fabricloader >=0.19.4`, recommends ModMenu, and bundles NightConfig
  `core` + `toml` 3.8.x. MPL-2.0.
- **What each FCAP 26.3.1 jar carries** (its class listing + `javap`):
  - Fabric: `net.neoforged.neoforge.common.ModConfigSpec`, `net.neoforged.fml.config.ModConfig$Type`,
    the ported `net.neoforged.neoforge.client.gui.ConfigurationScreen`,
    `fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry#register(String, ModConfig.Type,
    IConfigSpec[, String fileName])` and `...api.v5.client.ConfigScreenFactoryRegistry#register(String,
    BiFunction<String, Screen, Screen>)`. 🔑 **FCAP's own `modmenu` entrypoint** (`ModMenuApiImpl`)
    hands every registered factory to ModMenu through `getProvidedConfigScreenFactories`. So
    registering `ConfigurationScreen::new` **is** the optional ModMenu entry. mcMMO needs no ModMenu
    code and no ModMenu compile dependency.
  - Forge: `ModConfigSpec` + `fuzs.forgeconfigapiport.forge.api.v5.NeoForgeConfigRegistry#register(String,
    net.minecraftforge.fml.config.ModConfig.Type, IConfigSpec[, String])`. **No screen.**
  - NeoForge: none of this is needed, because `ModConfigSpec` and `ConfigurationScreen` are native.
- **Forge 26.x has no config-screen library.** Forge's own tree (branches `26.1`, `26.3`) has only
  `net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(BiFunction<Minecraft, Screen, Screen>)`,
  an `IExtensionPoint`, plus `ModListScreen`. On Modrinth (release builds), Configured is Fabric-only on
  26.x, and Cloth Config and YACL are Fabric + NeoForge only. ⚠️ `ConfigScreenHandler.java` has a
  different blob on `26.1` and `26.3`, so 85.H re-reads it per node from the patched jar.
- **The code:** the catalogue is `McMMOSettings.all()`, which spans `config.yml`, `experience.yml`,
  `advanced.yml` and `coreskills.yml`. One row (`boolMirrored`) fans out to several YAML paths. The game
  reads those files only through `ConfigLoader` subclasses built in `ConfigBootstrap.loadAll`, at server
  start. `ConfigLoader` saves only **inside its constructor** (lines 101, 127, 176, 260). The one other
  `config.save` is `RankConfig`, and that file is not in the catalogue. **No client-side class reads
  any of the four files**, so a COMMON config (never synced to a client) meets the *Configs* rule: the
  value comes from the server's file. Neither `ConfigRetunes` entry targets a catalogue key.
- **No Skills-tab row can be version-locked on 26.x**: Spears and Maces exist on every version, so
  `isLockedByVersion` is never true here. The FCAP screen has no read-only row, and nothing is lost.
  `SkillAvailability`'s force-disable stays.

**Design**

1. **Model (`common`, loader-free).** A new `McMMOSettingsSpec` builds one `ModConfigSpec` from
   `McMMOSettings.all()`, so the catalogue stays the single source of truth and its existing guards
   (`McMMOSettingsTest`, `CatalogueKeysReachCodeTest`, `CoreSkillsCatalogueTest`) keep pinning it.
   - One TOML section per category, and the key is a new **stable `id`** field on `ConfigSetting`
     (`[a-z0-9_]+`, e.g. `mining_xp_multiplier`). It is not derived from the label or the YAML path,
     so renaming either can't orphan a player's saved value.
   - `define` / `defineInRange` take the catalogue's default, min and max, and every entry is
     `worldRestart()`.
   - Label and tooltip become translation keys `mcmmo.configuration.<id>` (+ `.tooltip`) in
     `en_us.json`, the keys `ConfigurationScreen` reads.
   - File: `config/mcmmo/settings.toml`, next to the YAMLs. ⚠️ Not yet proven: that FCAP and NeoForge
     accept a sub-directory file name. If either refuses, fall back to `config/mcmmo-common.toml` and
     record which one refused.
   - The loader-free scan of `common` allowlists `net.neoforged.neoforge.common` and
     `net.neoforged.fml.config` by name, and nothing else (the *Configs* rule).
2. **Overlay (`ConfigLoader`).** `ConfigBootstrap.loadAll` takes a snapshot of the spec's values
   (`Map<file, Map<path, value>>`, mirrors expanded) and passes it into each `ConfigLoader`.
   - The overlay runs as the constructor's **last** step, after its last save, and writes into the
     in-memory `config` only. **It is never saved.** A comment at the call site says why it must stay
     last.
   - Logging: the first world load of a game session logs each moved key once at INFO (*"<file>:<path>
     is set in settings.toml; the YAML value is ignored"*). A YAML value that differs from the TOML is
     a WARN on every load.
   - If the spec never loaded (an empty snapshot), the overlay applies nothing, logs ERROR, and the game
     runs on the YAML values. It fails toward the player's own file, never toward defaults.
3. **Seed (once).** The platform records `fresh = !Files.exists(tomlPath)` **before** it registers the
   spec. In the config's Loading event, if `fresh`:
   - each catalogue key whose YAML file exists takes that file's value, then the TOML is saved once;
   - an out-of-range or mistyped YAML value keeps the default and logs a WARN;
   - the seeded count is logged.
   A non-fresh TOML is never touched, and the YAML is never written. 🔑 Deleting `settings.toml`
   re-imports from the YAML. The README says so, and that is the player's undo.
4. **Platform seam, per loader** (the config half of 85.E's seam list):

| loader | register | screen |
|---|---|---|
| Fabric / Quilt | `ConfigRegistry.INSTANCE.register("mcmmo", COMMON, spec, "mcmmo/settings.toml")` | `ConfigScreenFactoryRegistry.INSTANCE.register("mcmmo", ConfigurationScreen::new)`; ModMenu shows it through FCAP |
| NeoForge | the mod container's `registerConfig` (verify by `javap` at 85.G) | `IConfigScreenFactory` → `ConfigurationScreen` (verify at 85.G) |
| Forge | `NeoForgeConfigRegistry.INSTANCE.register(...)` | our `McMMOSettingsScreen` through `ConfigScreenHandler.ConfigScreenFactory` |

5. **Forge screen (owner, session 30).** `McMMOSettingsScreen` lives in `common`'s client package, built
   from vanilla widgets and the spec's `ConfigValue`s only. Only Forge registers it.
   - Layout: a category list, then one screen per category. A `CycleButton` for a boolean, an `EditBox`
     with range validation for an int or a double. Tooltips come from the catalogue, and the screen
     carries the *"takes effect on the next world load"* line.
   - Done saves through the spec. Cancel discards.
   - No search and no undo: that is NeoForge's screen, not ours to re-create.
6. **Removed:** `ClothConfigScreenBuilder`, `McMMOModMenuIntegration`, `McMMOInfoScreen` (and with it
   the `Blaze3D.openPath` / `openUri` version seam), `ConfigDocument`, `ConfigSession`, the `modmenu`
   entrypoint, Cloth from the build and ModMenu's `compileOnly`. ModMenu stays `localRuntime` so dev
   runs can click through it.
   🔴 **`ConfigSessionTest` dies with `ConfigSession`.** Deleting a test is an absolute stop, so the
   owner confirms it by name at R-am.1. The behaviours it covers that survive (a value round trip, no
   write for an unchanged value) move to the new seed/overlay tests first.
7. **Metadata + pins:** `fcap_version.<node>` = `26.1.5` / `26.2.1` / `26.3.1`.
   `depends.forgeconfigapiport >= <pin>` in `fabric.mod.json` and in Forge's `mods.toml`. NeoForge
   declares nothing, because the API is native. A metadata test asserts the dependency on each loader.

**Tests (each one watched failing first):**

| test | fails when |
|---|---|
| `SettingsSpecMatchesCatalogueTest` | a catalogue row has no TOML entry, or a different default, range or type; ids are not unique or not `[a-z0-9_]+` |
| `SettingsIdStabilityTest` + a committed id list | a shipped id is renamed or removed, because that would orphan players' values. Ids may be added |
| `SettingsOverlayTest` | a getter returns the YAML value for a moved key; a mirror is not applied; **the YAML file's bytes change** (sha before = after); a differing value logs no WARN; an empty snapshot changes anything or logs no ERROR |
| `SettingsSeedTest` | `fresh` YAML values are not imported; a **non-fresh TOML is modified** (bytes compared); an out-of-range value is imported; the YAML is written |
| `NoRetuneTargetsMovedKeyTest` | a `ConfigRetunes` entry targets a catalogue key: a retune rewrites the YAML, which the TOML now overrides, so it would silently do nothing |
| translation test | an id lacks `mcmmo.configuration.<id>`, or a tooltip lacks its `.tooltip` |
| loader-free scan of `common` | `common` imports a config package beyond the two allowlisted |

**Live proof, per loader as each lands:** dev-server smoke with a commands file whose `@expect` depends
on a TOML value (a skill master switch off → its `/mcstats` line is absent), plus a run with the TOML
value flipped back. Gate 14 (Fabric) opens `ConfigurationScreen` for `mcmmo` and asserts it builds one
section per category. ClientSmoke on NeoForge does the same. On Forge it opens `McMMOSettingsScreen`,
flips a boolean, saves, and asserts the TOML changed on disk.

**Sequence, each a reviewable milestone:**
- **R-am.1** comes after 85.E's split: model + overlay + seed in `common`, plus Fabric registration and
  the removals. Proven on Fabric, then on Quilt in 85.F.
- **R-am.2** is in 85.G: NeoForge registration + screen.
- **R-am.3** is in 85.H: Forge registration + `McMMOSettingsScreen`.

**Blast radius + rollback:**
- Seeding writes one **new** file and refuses if the file exists: `SettingsSeedTest` feeds it an
  existing TOML and asserts its bytes are unchanged.
- No step writes the player's YAML: `SettingsOverlayTest` and `SettingsSeedTest` compare bytes.
- **A player's undo:** downgrade the jar and every value comes from the untouched YAML again. Only the
  edits made in the TOML since are lost. Delete `settings.toml` to re-import from the YAML.
- **The code's undo:** `git revert` of each R-am commit, because the removed classes live in git.

**NOT doing:**
- Moving any other YAML key or file, or changing any default.
- Live reload mid-session, or a SERVER-type synced config.
- Re-creating NeoForge's screen features on Forge.
- A screen for the 1.21.x bands.
- Bundling FCAP.

✅ **M4 ACCEPTED as written (owner, session 31).** `ConfigSessionTest`'s deletion is still asked by name
when R-am.1 starts.

### 85.D milestone 5 — plan (session 31), written before the code

**Rulings (owner, session 31):** ModMenu moves on **26.3 only**. 85.E copies `../Commitment`'s layout
(M6 is that plan, no code). The two carried 85.B script defects are fixed in 85.E's script pass.

**Measured (Modrinth API, 2026-10-27):** ModMenu `21.0.0` is `release` for 26.3 (2026-09-23). Its
`fabric.mod.json` `depends` is byte-for-byte the beta's: `fabricloader >=0.19.2`, `minecraft >=26.3-`,
4 FAPI modules. So nothing else moves. 26.2 `20.0.1` and 26.1.2 `18.0.0` are already releases. Newer
patches `20.0.3` / `18.0.2` exist and are **not** taken (ruling).

**Change:**
1. `gradle.properties`: `modmenu_version.26.3=21.0.0`; replace the "BETA on 26.3" comment with the dated
   release fact.
2. **New guard `ReleaseOnlyPinsTest`** (AGENTS *Build matrix*: "full releases where one exists"). It
   reads every dependency or plugin pin in `gradle.properties` (`*_version` keys, minus `mod_version`
   and `java_version`, which are not dependencies), `settings.gradle` and `stonecutter.gradle`
   (`id '…' version '…'`), and refuses any pin carrying `alpha|beta|rc|pre|snapshot` (case-insensitive)
   unless an in-test allowlist entry names it with a date and a reason. The allowlist is empty today.
   - A non-empty floor: it must find ≥ 1 pin in each of the three files, so a broken regex can't pass
     by finding nothing.
   - A converse: the same scan, run over planted text (`modmenu_version.26.3=21.0.0-beta.1`, a plugin
     `version '1.0-SNAPSHOT'`), must report both.
   - `build.gradle`: `settings.gradle` and `stonecutter.gradle` become declared `:test` inputs, or the
     guard gets a cached pass.
3. Docs (README.md + wiki): the 26.3 Mod Menu cell → `21.0.0` (README:27, Installation.md:18,
   Optional-Integrations.md:20). `1.21.11` is **frozen** (R-ad, final release `v1.5.2`), not "under
   current development" (README:9, Installation.md:7, the "later fixes land on the bands above"
   sentences, Optional-Integrations' `1.21.11` row). Java: Installation.md:10 says `21 or newer`, and
   26.x needs 25. Building-from-Source.md:5 says `JDK 21`. Both get README:365's wording. The floor
   sentence (`1.21.10 and older are not supported`) stays identical in both files
   (`BandDocsMatchRealityTest`).

**Proof:** guard watched failing first (red with the beta pin, green after the bump); `./gradlew build`
on every node, with totals = M3's + the new test's cases; `dependencies` shows `modmenu:21.0.0` on
26.3; gate 14 `--node 26.3` after `--self-test` (ModMenu loads in that client via `localRuntime`), and
the log names `modmenu 21.0.0`. Caveat pass: grep README + wiki for `beta`, `current development`,
`JDK 21`.

**NOT doing:** the "one build per band" / jar-name framing (85.I / 85.M rewrite it), the Cloth column
(R-am.1 removes it), ModMenu on 26.2 / 26.1.2, the Quilt beta loader (85.F adds that pin, and with it
the first allowlist entry).

✅ **85.D milestone 5 — RESULT (session 31, 2026-10-27, local only).**

| proof | result |
|---|---|
| `ReleaseOnlyPinsTest` before the bump (26.3) | **red**, 1 of 5: names exactly `gradle.properties:modmenu_version.26.3=21.0.0-beta.1` |
| suite after, `./gradlew :<n>:build --no-parallel`, Gradle exit 0, `test` + `tagBoundTest` each executed | 26.3 **1973**, 26.2 **1969**, 26.1.2 **1969** (= M3 + 5), 0 failed |
| `dependencyInsight` 26.3 | `com.terraformersmc:modmenu:21.0.0`, status `release` |
| gate 14 `client-world-check.sh --node 26.3` (self-test 9/9 first) | **exit 0**; log `Loading Minecraft 26.3`, `- modmenu 21.0.0` |

- Caveat pass (README + wiki: `beta`, `current development`, `JDK 21`, `Java 21`, `21 or newer`): every
  hit left is a true `1.21.x` statement or the floor sentence.
- ⚠️ The first build ran all three nodes in **one parallel** invocation and every `:test` died with
  *"paging file is too small"* (Windows commit charge, not RAM). Its XML showed 0 failures over fewer
  tests. Re-run with `--no-parallel`. Recorded in `gotchas.md`. A node total counts only with Gradle exit
  0 **and** the expected count.
- Gate 3 not run: no shipped-jar content changed (ModMenu is `compileOnly` + `localRuntime`, never
  bundled, and the metadata did not move).

### 85.E — plan (session 32, milestone 6), written before any code

**Rulings (owner, session 32):** M5 accepted. Listener **logic goes to `common`, with thin per-loader
registration**. The **rename is its own commit**, after a move that changes no behaviour, to the root
**`com.gmail.nossr50.mc.*`**. A plain per-package rename collides because `commands/` already exists and
is MC-free. Gates 4 + 12 get **per-node manifests in this step's script pass**. Model: `../Commitment`
@ `033e1fa`, read from its `settings.gradle`, `common/build.gradle`, `fabric/build.gradle` and
`platform/Platform.java`, not recalled.

**Measured before planning (mc/26.x @ `fcedef832`):**

- `com/gmail/nossr50/fabric/` = **80 main files, 16,130 lines**: listeners 24, mixin 42, client 8,
  commands 1, root 5. Only **20** import `net.fabricmc`. Fabric API is **16 types**, almost all in a
  `register()` method: `UseBlockCallback` ×5, `UseItemCallback` ×4, `ServerLivingEntityEvents`
  (`ALLOW_DAMAGE`, `AFTER_DEATH`) ×3, `ServerTickEvents.END_SERVER_TICK` ×2, `ServerLifecycleEvents`
  (`STARTING`, `STARTED`, `STOPPING`, `END_DATA_PACK_RELOAD`), `ServerPlayConnectionEvents`
  (`JOIN`, `DISCONNECT`) ×2, `ServerPlayerEvents.AFTER_RESPAWN`, `PlayerBlockBreakEvents` (`BEFORE`,
  `AFTER`), `AttackBlockCallback`, `UseEntityCallback`, `CommandRegistrationCallback`,
  `AttachmentRegistry`, `FabricLoader` (`getConfigDir`, `isModLoaded`), `Mod/ClientModInitializer`.
- **No code fires a Fabric event** (no `invoker()`). Every other hit is a comment.
- 🔴 **Five calls carry no import**: Fabric *interface-injects* `getAttached` / `setAttached` /
  `removeAttached` into `Entity`. `HusbandryListener:244,470`, `platform/MobOrigins:78,122,148`. An
  import count misses them, and `common` will not compile with them, so they need a seam.
- **Registration order is behaviour.** Fabric API runs callbacks in registration order (the first
  non-`PASS` `UseBlockCallback` wins). Today the order is in one place, `McMMOMod.onInitialize` lines
  197–265.
- `client/modmenu/`: only `ClothConfigScreenBuilder` (Cloth) and `McMMOModMenuIntegration` (ModMenu,
  `FabricLoader`) are loader-bound. `McMMOSettings`, `ConfigSetting`, `ConfigSession`, `ConfigDocument`
  and `McMMOInfoScreen` are MC-only, and 5 test files use them.
- Name-bound strings: `build.gradle`'s `tagBoundTest` filter, the `package` in `mcmmo.mixins.json`,
  `extract-mc-surface.py`'s `MIXIN_DIR`, `PlatformBoundaryGuardTest`'s `/fabric/` segment.
- Ten test files read build files or resolved build properties (`BandLoomRemapPostureTest`,
  `BandToolchainLevelTest`, `BandVersionLabelTest`, `CompilerErrorCapTest`, `MixinApplicationTest`,
  `MockitoAgentPreinstalledTest`, `ReleaseOnlyPinsTest`, `TestModsDirectoryTest`,
  `WorkflowYamlWellFormedTest`, `SuperAbilityListenerTillingTest`).
- Scripts that assume one project: `node-props.sh` `declared_nodes` (reads *every* `versions` line, and
  there will be two), `dev-server-smoke.sh:71`, `client-world-check.sh:51,154`, `brew-smoke.sh:152`,
  `version-sweep.sh:110`, `mixin-allow-audit.py:616` / `mixin_parse.py:421` (`--root src/main/java`),
  `extract-mc-surface.py:130-134`, `probe-bands.py` (one `mc-surface.txt`), `vacuity-census.py:611`,
  `gen-milestone-advancements.sh:57-59`.
- Suite baseline (M5, `test` + `tagBoundTest`): **26.3 1973 · 26.2 1969 · 26.1.2 1969**.

**Design: the seam.** It is a new package `com.gmail.nossr50.loader` in `common` (mcMMO's `platform/` is
the *Minecraft* seam, so the name was taken):

| file | what it is |
|---|---|
| `LoaderEvents` | one registration method per event above, each taking a functional interface declared in the same file with **Minecraft-typed** parameters. The signatures are read with `javap` from each node's Fabric API jar, never recalled. Where Fabric passes a Fabric type (`JOIN`'s packet handler), the seam passes the type mcMMO actually reads (`ServerPlayer`) |
| `LoaderServices` | `name()`, `version()`, `configDir()` |
| `EntityData` | bred-by get/set/remove, mob-origin get/set. Fabric keeps today's attachment ids, so saved worlds keep their data |
| `Loader` | install-once holder (Commitment's `Platform` pattern): a second `install` throws, and so does access before install, each with a message |

🔑 **Why an interface, not one registrar per loader.** Each listener keeps a
`register(LoaderEvents)` in `common`, and `McMMOMod.init` calls them in today's order. The wiring list
and its order then exist **once**. A loader only implements `LoaderEvents`, which is about 15
one-line forwards. With a registrar per loader, a listener added on Fabric and forgotten on NeoForge
would be a feature that is missing without any warning. This stays inside the ruling: the per-loader
part is thin, and the logic is in `common`.

**Which files go where.** A file goes to `fabric/` **iff** it imports `net.fabricmc`,
`com.terraformersmc` or `me.shedaniel` once E.1 is done. That is 7 files: `McMMOFabric` (entrypoint),
`McMMOClient`, `FabricLoaderEvents`, `FabricLoaderServices`, `McMMOAttachments` (now `EntityData`'s
Fabric impl), `ClothConfigScreenBuilder` and `McMMOModMenuIntegration`. Every other main file and every
resource except `fabric.mod.json` goes to `common`. Tests go to `fabric/src/test` iff they import a
Fabric/ModMenu/Cloth type **or** guard something only fabric's build produces: `McMMOAttachmentsTest`,
`BandVersionLabelTest` (the jar's version), `MixinApplicationTest` (mixins apply only where
`fabric.mod.json` is) and `BandLoomRemapPostureTest` (fabric's Loom + Fabric API posture; `common` gets
its own case asserting **no** Fabric API). Every other test goes to `common`. `src/gametest` goes to
`fabric/`.

```
E.1 seam      Still ONE project, no file moves, so the seam is proven on the build that exists.
              + loader/{LoaderEvents,LoaderServices,EntityData,Loader}.java
              + fabric/McMMOFabric.java (ModInitializer): install the Fabric impls, call McMMOMod.init.
                McMMOMod STAYS the loader-free hub (ruling, session 33: its 200 referencing files
                keep their call sites; E.3 moves its package once). fabric.mod.json `main` ->
                McMMOFabric.
              + fabric/{FabricLoaderEvents,FabricLoaderServices}.java; McMMOAttachments implements
                EntityData.
              ~ 13 listeners + PlayerSessionListener + PlayerMovementTracker + McMMOCommands:
                register() -> register(LoaderEvents); their Fabric imports go. Handlers named from
                another package become public; no handler body changes.
              ~ HusbandryListener, platform/MobOrigins: the 5 injected calls -> Loader.entityData().
              ~ McMMOMod: FabricLoader.getConfigDir() -> Loader.services().configDir().
              + test LoaderTest: double install throws, access before install throws.
              + test RegistrationOrderTest: McMMOMod.init against a recording LoaderEvents asserts
                today's order, copied from McMMOMod:197-265 BEFORE the edit. Mutation: swap two
                register calls -> red, before it counts.
   Proof:     each node `:<n>:build --no-parallel` exit 0, totals = M5 + the new tests; dev-server
              smoke per node; gate 14 on 26.3 (the client entrypoint changed); gate 6
              gameplay-smoke on 26.3 (every earning path's registration moved).

E.2 move      Stonecutter branches `common` + `fabric` (Commitment's layout). NO Java body changes.
              ~ settings.gradle: branch('common') + branch('fabric'), versions 26.1.2/26.2/26.3,
                vcsVersion 26.3.
              ~ build.gradle -> git mv to fabric/build.gradle (keeps its history), then split:
                + gradle/node-shared.gradle, applied by both: nodeProp, the band-version parse and
                  the release-only refusal, Java level, -Xmaxerrs, the Test block (mockito agent,
                  mcmmo.build.* properties).
                + common/build.gradle: Loom, minecraft, fabric-loader (Mixin + fabric-loader-junit
                  only), snakeyaml `implementation`, test deps, `test` + `tagBoundTest`, publishes
                  commonJava / commonResources. NO Fabric API.
                  fabric/build.gradle: Fabric API, ModMenu/Cloth compileOnly + localRuntime,
                  snakeyaml `include`, compiles common's sources + resources into its jar,
                  fabric.mod.json expansion, mixins_dropped, runs, fabricApi configureTests,
                  jar + LICENSE, its own `test`.
              ~ git mv per the placement rule above: src/main -> common/src/main + fabric/src/main;
                src/test -> common/src/test + fabric/src/test; src/gametest -> fabric/src/gametest.
              ~ NodePaths: mainJava() = common's; + fabricMainJava().
              + test LoaderFreeTest (common): no net.fabricmc / net.neoforged / net.minecraftforge /
                org.quiltmc / com.terraformersmc / me.shedaniel import or qualified reference in
                common/src/main/java. Inputs declared (inputs.dir), or Gradle serves a cached pass.
                A floor on the files scanned. A self-test plants an import and must see red.
              ~ Dev-server run dir -> run/fabric/<node>/server (a loader per dir from 85.G on). The
                old run/<node>/ dirs are LEFT, not deleted. Root versions/<node>/ (untracked build
                output) is LEFT too.
   Proof:     `git diff -M --cached --summary` shows every moved .java / resource as a 100% rename,
              except the build files and NodePaths. Blobs LF (gotcha: 1fc71f6d0 stored CRLF).
              Totals per node: common + fabric = E.1's + LoaderFreeTest, and compared PER CLASS, not
              only by sum. The shipped jar's entries are byte-identical to E.1's jar, per node (entry
              contents, not the zip). Dev-server smoke, gate 14 and gate 3 on every node.

E.3 rename    Separate commit (ruling). Only packages, plus the strings that name them.
              ~ common: fabric/{listeners,commands,mixin,client} and the loader-free root files
                (McMMOMod, CotwSummon, ConfigBootstrap, PlayerSessionListener)
                -> com.gmail.nossr50.mc.{listeners,commands,mixin,client,...}; the loader-free
                settings model (McMMOSettings, ConfigSetting, ConfigSession, ConfigDocument,
                McMMOInfoScreen) -> mc.client.settings. Tests follow their subject's package.
              ~ fabric keeps com.gmail.nossr50.fabric, so fabric.mod.json's entrypoints don't move.
              ~ mcmmo.mixins.json + mcmmo.client.mixins.json `package`; the tagBoundTest filter;
                PlatformBoundaryGuardTest segments -> /mc/ + /platform/ + /loader/ (its javadoc too;
                E.1 added /loader/, see the E.1 result).
              Before the commit: grep for "com.gmail.nossr50.fabric string literals and for any
              class name persisted to disk. Each hit is listed and resolved.
   Proof:     totals = E.2's per class; the jar's class count equal, the names differing only by
              prefix; mixin-allow-audit --check per node; dev-server smoke, gates 14 + 3 on every node.

E.4 scripts   Each script is fixed, then its --self-test runs, then a real run.
              ~ node-props.sh: nodes per branch; refuse if common and fabric declare different nodes.
              ~ dev-server-smoke.sh: :fabric:<node>:runServer, run/fabric/<node>/server.
              ~ client-world-check.sh: :fabric:<node>:runClientGameTest; the screenshot path.
              ~ brew-smoke.sh:152, version-sweep.sh:110: fabric/versions/<node>/build/libs.
              ~ CARRIED 85.B (1): boot-check.sh:459, brew-smoke.sh:520, gameplay-smoke.sh:540 stop
                polling `All dimensions are saved` (26.3 never logs it, so each waits 90 s). They
                wait for the process exit or `Stopping server`, as dev-server-smoke does. Proof:
                26.3 wall-clock before/after, measured.
              ~ CARRIED 85.B (2): gameplay-smoke.sh:548,568 ERROR regex -> boot-check's anchored
                log_errors form; a self-test case with a `[Server thread/ERROR]` line must count 1.
              ~ mixin-allow-audit.py / mixin_parse.py: default root common/src/main/java; refuse a
                root holding zero mixins.
              ~ gate 4 extract-mc-surface.py: source trees common + fabric (main + test); class trees
                <branch>/versions/<node>/build/classes; --node; manifests scripts/mc-surface/<node>.txt
                (git mv mc-surface.txt -> 26.3.txt; generate 26.2 + 26.1.2 and commit them).
              ~ gate 12 probe-bands.py: reads the node's manifest, checks every version in that node's
                supported_minecraft_versions; a missing node manifest is refused.
              ~ vacuity-census.py: scans both test trees by default; the two-sided self-test still
                gates it.
              ~ gen-milestone-advancements.sh: common/ paths. config-id-audit.py: paths checked.
              ~ AGENTS.md Stonecutter bullets: `:fabric:26.3:runServer`, `<branch>/versions/<node>/build/`.
   Proof:     every touched --self-test exit 0; per node: gates 3, 4 (--check), 12 (--check), 14,
              dev-server smoke, mixin-allow-audit --check; gate 6 on 26.3. 85.E's row proof: suite
              EQUAL to 85.D's plus the named new tests, gates 3 + 14 on every version.
```

**Ruling (owner, session 33):** M6 accepted. The hub keeps the name `McMMOMod`; the thin Fabric
entrypoint is a new `McMMOFabric`, replacing the `McMMOCore` split above (200 files would have been
edited twice, here and again in E.3).

**Milestones:** M7 = E.1, M8 = E.2, M9 = E.3, M10 = E.4, each paused for review. Local commits on
`mc/26.x` only, no push.

**Rollback:** every step is one or more local commits, never pushed, so `git revert <sha>` undoes it.
Nothing is deleted. Files move by `git mv` (history kept). The old run dirs and the root `versions/`
build output stay where they are.

**What I am NOT doing in 85.E:** no NeoForge, Forge or Quilt project (85.F–H). No R-am work: ModMenu +
Cloth move into `fabric/` untouched, and R-am.1 removes them. No gameplay or behaviour change. No
rewrite of comments that name a Fabric event: they stay true while Fabric is the only loader, and the
per-loader pass belongs to 85.G, once NeoForge's equivalents are read. No `release.yml`, no push. No
change on any frozen branch. Not the one-shot migration tools (`rename-to-official.py`,
`derive-official-names.py`, `rename-damage-audit.py`, `mixin-target-sizer.py`), which are not gates.

**Risks:**
- 🔴 A `common` test that relied on Fabric applying mixins (because `fabric.mod.json` was on its
  classpath) can fail, or worse, **pass without testing anything** once mixins stop applying in
  common's test JVM. That is why E.2 compares per class, and any class whose count or result moves
  is read.
- 🔴 Registration order: `RegistrationOrderTest` holds it. Gate 6 is the live cross-check.
- ⚠️ Windows commit memory: one node per Gradle run with `--no-parallel` (gotchas.md, M5).
- ⚠️ Stonecutter: `Reset active project` before every commit; `//? if` blocks move with their file.
- ⚠️ Jar byte-equality can fail for a reason that is not a defect (e.g. entry order or a manifest
  attribute). Any differing entry is named and explained, never waved through.

### 85.E milestone 7 (E.1, the loader seam) — RESULT (session 33, 2026-10-27)

Still one project, no file moved. Only these 7 main files now import `net.fabricmc` /
`com.terraformersmc` / `me.shedaniel`: `McMMOFabric`, `FabricLoaderEvents`, `FabricLoaderServices`,
`McMMOAttachments`, `McMMOClient`, `ClothConfigScreenBuilder`, `McMMOModMenuIntegration`. There are 0
interface-injected attachment calls outside `McMMOAttachments`.

- `loader/{LoaderEvents,LoaderServices,EntityData,Loader}`. The 17 event signatures were read with
  `javap` from each node's Fabric API (0.161.0+26.3, 0.158.0+26.2, 0.155.2+26.1.2), and they are
  **identical on all three**, so there are no `//? if` blocks in the seam. Every parameter is a
  Minecraft type; join/disconnect unwrap Fabric's packet listener to `ServerPlayer`.
- **Owner ruling (start of session 33):** the hub keeps the name `McMMOMod`, with `static init(LoaderEvents)`.
  The new `McMMOFabric` installs the Fabric impls and calls it. `fabric.mod.json` `main` -> `McMMOFabric`.
  The boot line is `"mcMMO ({}) initializing."` with the loader's name, byte-identical on Fabric (gates
  3, 6 and dev-server-smoke grep it).
- 16 `register()` -> `register(LoaderEvents)`, no handler body changed. 5 attachment calls ->
  `Loader.entityData()`.
- **Three changes from the plan as written** (decisions.md):
  1. `Loader.install` is idempotent for the SAME instances and throws for different ones
     (Commitment's `Platform`), because test classes in one fork share the test loader.
  2. `/loader/` is a third `PlatformBoundaryGuardTest` segment, not an exemption (session-32 package
     ruling). E.3 keeps it.
  3. No `LoaderServices.version()`: nothing reads it.
- Tests: + `RegistrationOrderTest` (1, the 27 registrations in shipped order), + `LoaderTest` (5),
  + `McMMOAttachmentsTest.theEntityDataSeamReadsAndWritesTheRightAttachment` (1), + test fixture
  `loader/TestLoader` (forwards `EntityData` to a per-test delegate; fails closed without one).
  `MobOriginsTest`, `HunterListenerTest`, `EntityDamageListenerHunterTest` and `HusbandryListenerTest`
  now verify and stub a mocked `EntityData` instead of `setAttached` / `getAttached` on the entity.
  Husbandry's per-mock slot is replaced by an identity map behind the mock.
- **Mutations, each seen red, then reverted with the file byte-identical:** swapping the Cooking and
  Repair `register` calls in `init` fails `RegistrationOrderTest` with its own message; pointing
  `setMobOrigin` at `BRED_BY` fails the new attachments case (`wanted mcmmo:mob_origin`).

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:<n>:build --no-parallel` | exit 0 | exit 0 | exit 0 |
| suite (`test` + `tagBoundTest`), 0 fail / 0 skip | **1980** = 1973 + 7 | **1976** = 1969 + 7 | **1976** = 1969 + 7 |
| dev-server-smoke `boot.txt` (self-test 28/28 exit 0) | exit 0 | exit 0 | exit 0 |
| gate 14 client-world-check (self-test 9/9 exit 0) | exit 0 | — | — |
| gate 6 gameplay-smoke on the built jar, port 25581 (self-test 19/19) | exit 0, 36 pass, 0 ERROR | — | — |

Gates 14 and 6 ran on 26.3 only, as the plan scoped them. Gate 3 is not part of E.1's proof; E.2 runs it
on every node.

### 85.E milestone 8 (E.2, the move) — rulings and plan amendments (session 34, 2026-10-27)

**Rulings (owner, start of session 34):** M7 (`aea83f07d`) accepted. M8 = E.2 only, then pause. Local
commits on `mc/26.x`, no push.

1. **The script path pieces move from E.4 into E.2**, so that E.2 is proven by the real gates. Found
   while reading for this milestone: `dev-server-smoke.sh` exits 2 by design once `common/` or `fabric/`
   exists ("teach it the split first"), so E.2's proof could not run. E.2 now also covers:
   `lib/node-props.sh` + `loomjar.py` `declared_nodes` (they read every `versions` line, and there will
   be one per branch: read them per branch, and refuse if `common` and `fabric` differ),
   `dev-server-smoke.sh` `resolve_loader` (`:fabric:<node>:runServer`, `run/fabric/<node>/server`),
   `client-world-check.sh` (`:fabric:<node>:runClientGameTest`, the screenshot path), and the jar lookups
   in `brew-smoke.sh:152` and `version-sweep.sh:110` (`fabric/versions/<node>/build/libs`). Each one gets
   its `--self-test` run. **E.4 keeps** the gate 4/12 per-node manifests, the two carried 85.B defects,
   the mixin-audit root, vacuity-census, gen-milestone-advancements and the AGENTS.md bullets.
2. **common's test JVM loads mcMMO's mixins** through a test-only mod metadata,
   `common/src/test/resources/fabric.mod.json` (id `mcmmo`, both mixin configs, **no entrypoints**, and
   no `fabric-api` dependency, because common has none). Today ~every guard javadoc relies on
   fabric-loader-junit applying `mcmmo.mixins.json`, so without this they would fail or pass while testing
   nothing. `guards/MixinApplicationTest.theMixinsWereActuallyApplied` is the anti-vacuity check. It now
   proves the test metadata works, so it **stays in common**. `fabric/MixinApplicationTest` stays with it,
   in common, for the same reason.

**Amendments that follow from those rulings and from measuring:**

- **Placement rule, widened:** a test also goes to `fabric/src/test` if it reads a file that only the
  fabric branch has. That adds `ModContactLinksTest`, which reads `fabric.mod.json`'s contact block. The
  final fabric test set is `McMMOAttachmentsTest`, `BandVersionLabelTest`, `BandLoomRemapPostureTest` and
  `ModContactLinksTest`. Both `MixinApplicationTest`s move out of the fabric list (ruling 2).
- **`mixins_dropped` runs in both branches' `processResources`**, through one shared function. common's
  test JVM loads `mcmmo.mixins.json` from common's processed resources, and on 26.3 an undropped
  `HoeTillingActionsAccessor` names a class that is `//? if`-gated out of that node.
- `NodePaths` gets no `fabricMainJava()`. No test that remains in common reads fabric's sources.
- **fabric's tests use common's test helpers** (`NodePaths`, `McTestRegistries`). common hands its
  compiled test **classes** to fabric's test classpath (`commonTestClasses`). It does not hand over its
  test resources, because its test `fabric.mod.json` would be a second `mcmmo` there.

**Ruling 3 (owner, mid-session 34): Fabric API on common's test RUNTIME only (`testRuntimeOnly`).**
Measured first: without it, common's 26.3 suite had exactly 2 reds, `BlockUtilsTest`'s "tags are unbound"
precondition and `SuperAbilityListenerTillingTest` at init (`Registry is already frozen`). Cause, read
from bytecode: Fabric API's `registry-sync` `BootstrapMixin` replaces vanilla's
`BuiltInRegistries.bootStrap()` call with `createContents()` alone. With Fabric API in the JVM the
registries are therefore **not frozen and tags not bound** at bootstrap. Vanilla's `bootStrap()` freezes
them and binds every tag to **empty** (`BuiltInRegistries.java:413`). Every test JVM until now had Fabric
API, and those two harnesses depend on that. With `testRuntimeOnly`, common's tests run on the E.1 state,
and main and test code still compile without Fabric API. `LoaderFreeTest` allows a loader API on
`testRuntimeOnly` and forbids it on every other configuration, with a self-test for both sides.
⬜ **Open for 85.G:** a NeoForge-shaped test JVM for common (NeoForge's bootstrap is not Fabric's), or
NeoForge's own suite carries that proof. Decide there.

### 85.E milestone 8 (E.2, the move) — RESULT (session 34, 2026-10-27)

The Stonecutter branches `common` + `fabric` replace the one project. Nodes 26.1.2 / 26.2 / 26.3 are
declared in both, `vcsVersion` 26.3. **No Java body changed.** The 842 moved files are 100% renames.
Outside the build files, the only edited Java is: `NodePaths` (the path and its javadoc),
`BandLoomRemapPostureTest` (reads `fabric/build.gradle`), `PlatformBoundaryGuardTest` (`strip` and
`withoutImports` are now package-private, for `LoaderFreeTest`), and one comment in `McTestRegistries`.

- **Build:** `build.gradle` was `git mv`'d to `fabric/build.gradle` and split.
  `gradle/node-shared.gradle` holds what both branches need: node props, the band label and
  release-only refusal, the Java level, the test deps, `mixins_dropped`, and the whole `Test` block.
  `common/build.gradle` has no Fabric API on any compile configuration (ruling 3 puts it on
  `testRuntimeOnly`), and it exports `commonJava` / `commonResources` / `commonTestClasses`.
  `fabric/build.gradle` compiles common's sources and resources into the one shipped jar.
  The dev server run dir is `run/fabric/<node>/server`. The old `run/<node>/` and root
  `versions/<node>/` dirs were left, not deleted.
- **Tests:** + `LoaderFreeTest` (common, 5). It forbids a loader import or a qualified reference in
  `common/src/main/java`, and a loader API on any configuration of `common/build.gradle` except
  `testRuntimeOnly`. A self-test checks both sides of each detector, and there is a floor on the files
  scanned. fabric's tests: `McMMOAttachmentsTest`, `BandVersionLabelTest`,
  `BandLoomRemapPostureTest`, `ModContactLinksTest`. Everything else is in common.
- **Scripts (ruling 1):** `node-props.sh` and `loomjar.py` read each branch's nodes, and refuse when
  `common` and `fabric` declare different ones (new self-test cases in both).
  `dev-server-smoke.sh` targets `:fabric:<node>:runServer` and `run/fabric/<node>/server`. It refuses a
  half-split tree and any loader it has not been taught (self-test 28 → 36).
  `client-world-check.sh` targets `:fabric:<node>:runClientGameTest`, plus the screenshot path
  (self-test 9 → 10). `brew-smoke.sh` and `version-sweep.sh` read jars from
  `fabric/versions/<node>/build/libs`.
- **Mutations.** Each was seen red, then reverted, and the file was confirmed sha256-identical:

  | mutation | went red |
  |---|---|
  | delete common's test `fabric.mod.json` | both `MixinApplicationTest`s |
  | plant a `net.fabricmc` import in `loader/Loader.java`, and `implementation` fabric-api in `common/build.gradle` | both `LoaderFreeTest` checks |
  | `loomjar.branch_nodes` ignores the branch | 5 self-test cases |
  | disable `node-props.sh`'s mismatch refusal | the dev-server-smoke case "branches declaring DIFFERENT nodes" |

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:common:<n>:build` + `:fabric:<n>:build`, `--no-parallel` | exit 0 | exit 0 | exit 0 |
| suite, per class vs E.1 (0 fail / 0 skip) | **1985** = 1980 + LoaderFreeTest 5; no other class moved | **1981** = 1976 + 5; no other class moved | **1981** = 1976 + 5; no other class moved |
| shipped jar vs E.1, sha256 per entry | 731 / 731 entries, 0 differ | 732 / 732, 0 differ | 732 / 732, 0 differ |
| sources jar vs E.1, sha256 per entry | 657 / 657, 0 differ | 657 / 657, 0 differ | 657 / 657, 0 differ |
| dev-server-smoke `boot.txt` (self-test 36/36 exit 0) | exit 0 | exit 0 | exit 0 |
| gate 14 client-world-check (self-test 10/10 exit 0) | exit 0 | exit 0 | exit 0 |
| gate 3 boot-check on the built jar, port 25581 (self-test 20/20 exit 0) | 26.3: exit 0 | 26.2: exit 0 | 26.1, 26.1.1, 26.1.2: exit 0 each |

Every gate 3 run logged 0 ERROR / FATAL and 0 mixin failures; the harness's own superflat line is
excluded, as before. The other checks ran before the commit: every rename in
`git diff -M --cached --summary` is 100%, every blob is LF, and `git diff --cached --check` is clean.

⚠️ **One environment failure, stated, not hidden.** The first final-tree run of 26.1.2 failed in both
test JVMs with "insufficient memory": only 2 GB of commit charge was free while another session ran a
Gradle build. No process was killed. Re-run with common and fabric as **separate** Gradle invocations
once 8 GB was free: exit 0 and exact (row above).

**Left for E.4, as scoped:** the AGENTS.md Stonecutter bullets (`:26.3:runServer` →
`:fabric:26.3:runServer`, `<branch>/versions/<node>/build/`) and the test comments that still say
"build.gradle". Not touched: `scripts/loomjar.py --help` crashes with an argparse traceback. This
predates E.2; its `--self-test` and real runs work.

### 85.E milestone 9 (E.3, the rename) — rulings (session 35, 2026-10-28)

**Rulings (owner, start of session 35):** M8 (`35dbc4673`) accepted. M9 = E.3 only, one local commit
on `mc/26.x`, no push, then pause.

1. **The four root files go to `com.gmail.nossr50.mc`** (`mc.McMMOMod`, `mc.ConfigBootstrap`,
   `mc.CotwSummon`, `mc.PlayerSessionListener`): a pure prefix swap. The only non-prefix move is the
   one already planned, the settings model `fabric.client.modmenu.*` → `mc.client.settings`.
2. **Only code that compiles, plus strings read at run or test time.** Package and import lines,
   the `fabric.mod.json`-adjacent mixin `package` strings, the `tagBoundTest` filter,
   `MixinManifestDeclarationTest.DECLARED_PACKAGE`, `PlatformBoundaryGuardTest`'s segment and its
   assertion messages. **Every comment and javadoc that names the old package is left as it is**,
   `{@link com.gmail.nossr50.fabric…}` included. That is safe for the build because no task runs
   javadoc (measured: no `javadoc` / `doclint` in any build file). They are listed for a later
   comment pass, row below.

Measured before the edit: no class name is persisted. Loggers use fixed strings (`"mcMMO"`,
`"mcMMO/FoodListener"`, `"mcMMO/ConfigGui"`), attachment ids are `mcmmo:` ids, and `fabric.mod.json`
names only fabric-branch classes, which stay put.

- ⬜ **Comment pass (owner ruling 2, deferred):** Java comments naming `com.gmail.nossr50.fabric` /
  `fabric/mixin` / `fabric/listeners` for classes that are now under `mc`; also
  `wiki/Building-from-Source.md:34` (one wiki serves the frozen bands too, so it waits for 85.K).

### 85.E milestone 9 (E.3, the rename) — RESULT (session 35, 2026-10-28)

`common` has no `com.gmail.nossr50.fabric` package any more. The 107 files (76 main + 31 test) were moved
with `git mv` to `com.gmail.nossr50.mc.*`: root (`McMMOMod`, `ConfigBootstrap`, `CotwSummon`,
`PlayerSessionListener`), `mc.listeners`, `mc.commands`, `mc.mixin`, and the settings model
→ `mc.client.settings`. `fabric` keeps `com.gmail.nossr50.fabric` (7 main + 1 test), so
`fabric.mod.json` is unchanged.

- **Edited:** 107 `package` lines and 228 `import` lines across 246 files, done by a script driven by
  the old → new class map (it refused to run if any import was left pointing at the old package). Also
  3 Stonecutter-**disabled** imports (`/*import …HoeTillingActionsAccessor;` in `SuperAbilityListener`,
  `MixinApplicationTest` and `SuperAbilityListenerTillingTest`). They are code for 26.1.x / 26.2, so a
  26.3 compile cannot see them. Plus 8 imports in 5 fabric-branch files that had used the moved classes
  through the shared package. Strings: both mixin configs' `package`, the two `tagBoundTest` filter
  lines, `MixinManifestDeclarationTest.DECLARED_PACKAGE`, and `PlatformBoundaryGuardTest`'s segment
  `/fabric/` → `/mc/` with its three assertion messages.
- **Not edited (ruling 2):** every comment and javadoc. `git grep com.gmail.nossr50.fabric` in
  `common/` now hits only comments.
- **Jar proof** (scratchpad `jarcmp.py`): for every class, `javap -c -p` of the E.2 class with the rename
  applied must equal the E.3 class, and non-class entries must be byte-identical. The rename is applied
  in all three spellings: slash, dot, and javac's `$SwitchMap$com$gmail$…` field (gotchas.md).
  Converse: E.2's 26.2 jar against E.3's 26.3 jar reports 7 differences, exit 1.

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:common:<n>:build`, then `:fabric:<n>:build`, `--no-parallel` | exit 0 | exit 0 | exit 0 |
| suite, per class vs E.2 (old names mapped) | **1985**, 183 classes, 0 differ | **1981**, 183, 0 differ | **1981**, 183, 0 differ |
| shipped jar vs E.2: entries / classes (moved) | 731 / 375 (88): equivalent | 732 / 376 (89): equivalent | 732 / 376 (89): equivalent |
| resources changed | the 2 mixin configs, `package` only | same; `mcmmo.mixins.json` also CRLF→LF | same as 26.2 |
| `mixin-allow-audit --check` (self-test 34 checks exit 0) | exit 0, 60 OK + 1 SLICE | exit 0, 59 OK + 1 SLICE + 1 MISSING | same as 26.2 |
| dev-server-smoke `boot.txt` (self-test 36/36) | exit 0 | exit 0 | exit 0 |
| gate 14 client-world-check (self-test 10/10) | exit 0 | exit 0 | exit 0 |
| gate 3 boot-check on the built jar, port 25581 (self-test 20/20) | 26.3: exit 0 | 26.2: exit 0 | 26.1, 26.1.1, 26.1.2: exit 0 each |

Every gate 3 run: 0 ERROR / FATAL (the harness's own superflat line excluded, as before), 0 mixin failures.

- **CRLF→LF, explained rather than waved through.** The repo blob is LF (`git ls-files --eol`: `i/lf`).
  The E.2 jar carried CRLF because processResources copies the autocrlf working-copy file as it is, and
  `sed -i` left that file LF. 26.3 is unaffected: `mixins_dropped` rewrites the file there.
- **Pre-existing, not E.3's:** the 26.2 / 26.1.2 MISSING row is `LavaFluidStoneFormationMixin:39`
  (`@Inject`, no `allow`, computed 8). `--check` passes MISSING by design. The audit's 26.2 / 26.1.2
  input is the node's processed sources (`common/versions/<n>/build/generated/stonecutter/main/java`).
  Converse: 26.2's jar against 26.3's unprocessed tree gives 2 ZERO, exit 1.
- **Left for E.4, as scoped:** `extract-mc-surface.py`'s `MIXIN_DIR` (`…/fabric/mixin`) and its header
  string. Gate 4 has been unrunnable since E.2 (its `SRC` is the empty root `src/main/java`), and E.4
  rewrites it for per-node manifests anyway.

### 85.E milestone 10 (E.4, the scripts, LEAN) — rulings and plan (session 36, 2026-10-28)

**Rulings (owner, start of session 36):** M10 = all of E.4 in one milestone, then pause. Local commit on
`mc/26.x`, no push. The owner asked whether to start a fresh test suite, because sessions were going into
tests rather than loaders. Measured first: §85's 18 commits changed 17,081 test lines, and 15,234 of them
are the two CRLF→LF commits (`1fc71f6d0`, `e0c5dffee`). Real test edits come to about 1,850 lines, and
nearly all of them follow a main-code change. The suite passed E.1–E.3 with identical per-class results.
**Ruling: keep the suite and cut the overhead instead:**

1. **Lean E.4.** Fix the cheap script paths and the two carried 85.B defects. **Gates 4 + 12 are
   SUSPENDED, not retired:** the code stays as it is, and it is re-plumbed for per-node manifests at
   release prep (85.J), and only if it is still wanted then. Today gate 4 refuses ("no mixin files"),
   so it fails closed.
2. **Proof per milestone from now on:** build + full suite + dev-server smoke on every node. Gates 3
   and 14 run **before any release push** (AGENTS.md, unchanged), and also in a milestone that changes
   boot or loader code. No more per-entry jar comparison unless a milestone claims "no behaviour change".
3. The test comments that say "build.gradle" go to the **Comment pass** row (M9 ruling 2). The
   uncommitted `.gitignore` line `scratchpad/` is not this session's and stays unstaged.
   `loomjar.py --help` gets fixed.
4. Next milestone: **85.F/G NeoForge**.

**Plan (each script: fix, then its `--self-test`, then a real run):**

```
~ mixin-allow-audit.py   --root default: the active node's common tree (common/src/main/java on
                         vcsVersion, else common/versions/<n>/build/generated/stonecutter/main/java),
                         refuse a root holding zero mixins. mixin_parse.py: same default.
~ vacuity-census.py      --root default scans common/src/test AND fabric/src/test.
~ gen-milestone-advancements.sh, config-id-audit.py   common/src/main/... paths.
~ loomjar.py             --help crashed: cp1252 stdout cannot encode the docstring. Reconfigure
                         stdout/stderr to UTF-8 (probe-bands' idiom).
~ CARRIED 85.B (1)       boot-check.sh:461, brew-smoke.sh:524, gameplay-smoke.sh:542 stop waiting for
                         `All dimensions are saved` (26.3 never logs it, so each waits 90 s). They wait
                         for the process to exit, as dev-server-smoke does. Proof: 26.3 wall-clock,
                         before and after.
~ CARRIED 85.B (2)       gameplay-smoke.sh ERROR regex -> boot-check's anchored log_errors form; a
                         self-test case with a `[Server thread/ERROR]` line must count 1.
~ AGENTS.md              Stonecutter bullets (`:fabric:26.3:runServer`, `<branch>/versions/<node>/build/`);
                         gates 4 + 12 marked SUSPENDED in the tooling table.
~ TODO.md ship gate      a one-line SUSPENDED note on gates 4 and 12.
Proof: every touched --self-test exit 0; build + suite + dev-server smoke on every node; gate 3 on
26.3 for the shutdown-wait change (it touches boot-check itself) and gate 6 on 26.3 for gameplay-smoke.
```

**What I am NOT doing:** no gate 4/12 rewrite, no per-node manifests, no comment edits, no new loader,
no push.

### 85.E milestone 10 (E.4, lean) — RESULT (session 36, 2026-10-28)

No Java changed. Scripts, AGENTS.md and TODO.md only.

- **mixin-allow-audit.py:** the default root is the node's own tree: the checked-in `common/src/main/java`
  for the active node, Stonecutter's processed copy for any other (`root_for`). A missing root or a
  root with zero injectors is refused with exit 2. The old default `src/main/java` used to pass `--check`
  with zero results. New self-test `audit root` (5 cases). `mixin_parse.py`: same default.
- **vacuity-census.py:** scans `common/src/test` + `fabric/src/test` by default, and refuses a missing
  root or one with zero tests **per root**, not only on the sum. 1945 methods = 1902 + 43, 19 candidates
  (all in common).
- **config-id-audit.py:** resources from `common/`, and the control is the node (`loomjar.mcmmo_node`).
  The old `minecraft_version` key no longer exists, so `--check` had exited 1 with "no minecraft_version".
- **gen-milestone-advancements.sh:** `common/` paths. Real run: it `rm -rf`s and regenerates its 336
  files (backup taken first). `git diff` was 0 bytes, so the output is identical to HEAD.
- **loomjar.py `--help`:** it crashed because cp1252 stdout cannot encode the docstring. stdout and stderr
  are now reconfigured to UTF-8.
- **Carried 85.B (1), the shutdown wait:** new `scripts/lib/server-log.sh` `await_server_stop`
  (`Stopping server` seen, then the log quiet for 3 s), used by boot-check, brew-smoke and
  gameplay-smoke. **A second defect was found:** a 26.2 log has `All dimensions are saved` 5 s *before*
  `stop`, so the old wait could end on the wrong save. `log_errors` moved into the same lib, verbatim.
  **Gate 3 on 26.3: 151 s → 51 s**, exit 0 both times.
- **Carried 85.B (2):** gameplay-smoke counts with `log_errors`. Self-test 19 → 22, including a check
  that its own verdict line uses `log_errors` and no bare `\[ERROR\]` grep remains.
- **AGENTS.md:** the Stonecutter bullet now reads `:fabric:26.3:runServer`, `<branch>/versions/<node>/build/`.
  The mixin-audit row says per node. The gate 4 and 12 rows are marked ⏸ SUSPENDED.

**Mutations, each seen red, then reverted with the file sha256-identical:** wait for
`All dimensions are saved` again → 3 boot-check self-test cases red. gameplay-smoke verdict back on the
`\[ERROR\]` regex → its source check red.
⚠️ **A mutation that stayed green, stated:** deleting the CR allowance in `await_server_stop` left
the self-test green, because git-bash's grep strips CR before matching. The allowance is kept for other
greps, and the case is labelled as unable to fail on Windows.

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:common:<n>:build`, then `:fabric:<n>:build`, `--no-parallel --no-build-cache`, cleanTest | exit 0 | exit 0 | exit 0 |
| suite (test tasks executed, not cached), 0 fail / 0 skip | **1985** (= M9) | **1981** (= M9) | **1981** (= M9) |
| `mixin-allow-audit --check`, default root | exit 0, 60 OK + 1 SLICE | exit 0, 59 OK + 1 SLICE + 1 MISSING | same as 26.2 |
| `config-id-audit --check` (self-test exit 0) | exit 0 | exit 0 | exit 0 |
| dev-server-smoke `boot.txt` (self-test 36/36) | exit 0 | exit 0 | exit 0 |

Self-tests, exit 0: loomjar (all), mixin-allow-audit (+ audit root), vacuity-census (34 cases + 6
refusals), boot-check 20 → 24, gameplay-smoke 19 → 22, brew-smoke 27. **Real runs on 26.3:** gate 3
exit 0 (0 ERROR, 0 mixin failures); gate 6 exit 0, 36 passed, 0 ERROR lines (the first count from this
harness that measures anything); gate 5 exit 0.

### 85.G milestone 11 (the NeoForge plan) — rulings (session 37, 2026-10-28)

**Rulings (owner, start of session 37), each asked with a recommendation:**

1. **M10 (`64b3bc3c9`) ACCEPTED.** This session is **85.G NeoForge only**. 85.F Quilt is a later
   milestone of its own: measured today, Quilt Loader's newest release is `0.30.1` and `0.31.0-beta.4`
   is still beta, so 85.F first has to measure whether a release Quilt Loader loads 26.x at all.
2. **NeoForge on 26.1 / 26.1.1: declare them, proven on betas.** Measured from
   `maven.neoforged.net` metadata today: `26.1.0.*` has 33 builds and **0 releases** (newest
   `26.1.0.19-beta`), and `26.1.1.*` has 14 builds and **0 releases** (newest `26.1.1.15-beta`).
   Releases start at `26.1.2.124`, `26.2.0.93` and `26.3.0.99`. So the 26.1.x jar's NeoForge metadata
   declares 26.1, 26.1.1 and 26.1.2, it compiles against the 26.1.2 release, and it is proven on each
   beta. Each beta gets a dated comment and an open TODO row to move to a release if one ships (AGENTS.md
   *Build matrix*).
3. **NeoForge first, with no settings screen.** Behaviour parity: the YAML config works as on Fabric.
   R-am.1 + R-am.2 come later as one milestone. Nothing ships before 85.J.
4. **A world moved between loaders loses the two entity markers** (`bred_by`, `mob_origin`). Fabric
   and NeoForge store attachments under different NBT keys. Accepted as a gap and documented in the
   README and wiki at 85.M. No migration code.

**Decided in the plan, open to objection at its review:** `common`'s suite stays on Fabric's test JVM
only (closes M8's open item), NeoForge's "after block break" comes from a neoforge-branch mixin, and a
mixin target that NeoForge's patches move gets a neoforge-only variant.

**Milestones:** M11 = this plan, file by file, no code, then a pause. The plan proposes M12+.

### 85.G — plan (session 37, milestone 11), written before any code

Tier 2 (a new loader). Model: `../Commitment` `9872952` (its `neoforge/build.gradle`, `stonecutter.gradle`,
`scripts/server-jars.sh`) and `../CTCL` (its `ClientSmoke` + `CtclNeoForgeClientSmoke`), read today, not recalled.

#### What was measured (2026-10-28), and what it decides

Sources: `maven.neoforged.net` `maven-metadata.xml`. The `-sources.jar` and `-universal.jar` of every build
below are in the session scratchpad (`nf-dl/`). NeoForge's patched Minecraft sources for `26.3.0.95` were read
from Commitment's `neoforge/versions/26.3/build/moddev/artifacts/`. Fabric API `0.161.0+26.3`'s own mixins were
read with `javap -v` from the nested `fabric-events-interaction`, `fabric-entity-events` and
`fabric-lifecycle-events` jars.

| | `26.1` | `26.1.1` | `26.1.2` | `26.2` | `26.3` |
|---|---|---|---|---|---|
| NeoForge build proven (ruling 2) | `26.1.0.19-beta` | `26.1.1.15-beta` | `26.1.2.124` | `26.2.0.93` | `26.3.0.99` |
| a release? | no, 0 of 33 | no, 0 of 14 | yes, newest | yes, newest | yes, newest |
| MixinExtras bundled (`META-INF/jarjar/metadata.json`) | **0.5.3** | **0.5.3** | 0.5.5 | 0.5.5 | 0.5.5 |
| `BlockEvent.BreakEvent` | yes | yes | **no** | no | no |
| `level.block.BreakBlockEvent` | **no** | **no** | yes | yes | yes |
| `PlayerInteractEvent.EntityInteractSpecific` | yes | yes | yes | **no** (merged into `EntityInteract(…, Vec3 location)`) | no |
| `TagsUpdatedEvent` shape | old | old | old | old | **sealed, new** |

The 26.1.2 node compiles against `26.1.2.124`, and its jar has to link on the two 26.1 betas as well. So:

1. 🔴 **NeoForge's break event cannot be used.** `BreakBlockEvent` is absent on both betas and `BreakEvent` is
   absent on the pin, so either choice is a `NoClassDefFoundError` on one side of the 26.1.x line. **Both break
   hooks come from a neoforge-branch mixin** on `ServerPlayerGameMode.destroyBlock`, which names only Minecraft:
   BEFORE at `INVOKE Block.playerWillDestroy` (Fabric API's exact target, and it survives NeoForge's patch), and
   AFTER at the patched method's `removeBlock(…)` call when that returns true, before `playerDestroy`. That's
   the point Fabric API reaches through `Block.destroy`, which NeoForge moved into its `removeBlock` helper.
   ⚠️ Read on 26.3.0.95's patched source only. G.1 reads the patched `destroyBlock` of every pin, and G.2 boots
   the betas.
2. **`TagsUpdatedEvent` is not used.** The reload hook is `OnDatapackSyncEvent` with `getPlayer() == null`,
   which fires once per successful `/reload`, the same as Fabric's `END_DATA_PACK_RELOAD`. Its code is identical
   on every build.
3. 🔴 **The betas' MixinExtras 0.5.3 is a real risk.** Commitment measured NeoForge builds with MixinExtras
   0.5.4 dying at server start on an INVOKE `@Redirect` (its gotchas.md 2026-10-28, `ClassCastException` in
   `FactoryRedirectWrapperMixinTransformer`). mcMMO has one, of the same shape, in `FishingWaitTimeMixin`.
   Whether 0.5.3 has the bug is **not known, and it gets booted rather than guessed** (G.2). If it crashes, here
   are the options for the owner, in the order I'd recommend them: (a) the NeoForge jar jar-in-jars MixinExtras
   0.5.5, so FML's JarJar picks the highest version; (b) rewrite that one `@Redirect` as `@WrapOperation`, which
   is common code and so changes Fabric too; (c) narrow NeoForge back to 26.1.2 and revisit ruling 2.
4. Everything else the port compiles against is the same code on every build, from 26.1.0.19-beta to 26.3.0.99
   (diffed with comments stripped): `PlayerInteractEvent` except the 26.2 merge, `PlayerEvent`'s login, logout
   and respawn events, `LivingIncomingDamageEvent`, `LivingDeathEvent`, `ServerAboutToStart`/`Started`/`Stopping`,
   `ServerTickEvent`, `RegisterCommandsEvent`, `AttachmentType`, `NeoForgeRegistries`. `DeferredRegister` only
   loses deprecated overloads that mcMMO doesn't call.
5. **No NeoForge build bundles snakeyaml**, so the NeoForge jar nests it through MDG's `jarJar`, as Fabric does
   with `include`.

**How each seam call maps (the timing is read from patched sources, never assumed):**

| `LoaderEvents` | NeoForge (`NeoForge.EVENT_BUS`) | parity notes |
|---|---|---|
| `onUseBlock` | `PlayerInteractEvent.RightClickBlock` | both sides. Non-`PASS` → `setCanceled(true)` + `setCancellationResult(r)`. **Each forward returns at once if the event is already cancelled**, which keeps Fabric's "first non-PASS wins" |
| `onUseItem` | `RightClickItem` | same |
| `onAttackBlock` | `LeftClickBlock`, `Action.START` only | Fabric fires on the start of a break: at the head of `handleBlockBreakAction` on the server, and at `startDestroyBlock` on the client |
| `onUseEntity` | 26.1.2 node: `EntityInteractSpecific` (hit) + `EntityInteract` (no hit); 26.2+: `EntityInteract` | a `//? if` in the neoforge branch. The hit is unused (`PetCombatModeListener`), so it is passed as `null` when the event has no hit |
| `onBeforeBlockBreak` / `onAfterBlockBreak` | **mixin** `NeoForgeBlockBreakMixin` (point 1) | the cancel path copies Fabric API's: return `false` and resend the block to the client |
| `onAllowDamage` | `LivingIncomingDamageEvent` | fires at the same line as Fabric's `ALLOW_DAMAGE`, just before `isSleeping()` in `hurtServer`. `false` → cancel |
| `onAfterDeath` | `LivingDeathEvent`, `EventPriority.LOWEST`, skipped when cancelled or client-side | ⚠️ **timing differs**: it fires at the top of `die()`, before the loot drops, and Fabric fires after them at `broadcastEntityEvent`. The two handlers (Hunter counters, Archery arrow returns) don't read the loot. Stated, not hidden |
| `onServerStarting` | 🔴 **`ServerAboutToStartEvent`**, not `ServerStartingEvent` | Fabric's fires before `initServer` and so before `loadLevel`. NeoForge's `ServerStartingEvent` fires **after** `loadLevel` (`DedicatedServer:286`, `IntegratedServer:112`), so the spawn chunks would load before mcMMO binds its session and placed-block store |
| `onServerStarted` / `onServerStopping` | `ServerStartedEvent` / `ServerStoppingEvent` | |
| `onEndServerTick` | `ServerTickEvent.Post` | |
| `onEndDataPackReload` | `OnDatapackSyncEvent`, `getPlayer() == null` | `success` is always true: a failed reload doesn't sync. mcMMO ignores the flag |
| `onPlayerJoin` / `onPlayerDisconnect` | `PlayerLoggedInEvent` / `PlayerLoggedOutEvent` | |
| `onAfterRespawn` | `PlayerRespawnEvent`; `alive = isEndConquered()` | NeoForge has no old player there. The one caller ignores it, so **the seam narrows** to `(newPlayer, alive)`: a common + fabric edit, no behaviour change |
| `onRegisterCommands` | `RegisterCommandsEvent` | |
| `EntityData` | `AttachmentType` via `DeferredRegister` on `NeoForgeRegistries.ATTACHMENT_TYPES`, `serialize(codec.fieldOf("value"))`, no `copyOnDeath` | ids `mcmmo:bred_by` and `mcmmo:mob_origin` move to constants in common's `EntityData`, and both loaders read them. Reads check `hasData` first, so the default supplier never runs. Ruling 4: a world moved between loaders loses both markers |
| `LoaderServices` | `name()` = `NeoForge`, `configDir()` = `FMLPaths.CONFIGDIR.get()` | |

#### The plan, file by file

```
G.1 — the neoforge branch builds, boots its dev server and passes the smoke, on all three nodes   (M12)
  + settings.gradle          branch('neoforge') { versions '26.1.2', '26.2', '26.3' }. MDG 2.0.148 resolves from the
                             Plugin Portal (its POM: HTTP 200, 2026-10-28), so no new plugin repository.
  ~ stonecutter.gradle       id 'net.neoforged.moddev' version "${moddev_version}" apply false (2.0.148, release).
  ~ gradle.properties        moddev_version; neoforge_version.<node> = 26.1.2.124 / 26.2.0.93 / 26.3.0.99;
                             neoforge_floor.<node> + neoforge_minecraft_range.<node> (below); neoforge_icon_key.<node>
                             (logoFile on 26.1.2, iconFile on 26.2/26.3 - Commitment's reading of those jars, re-read
                             here); each dated, with the beta row's comment (ruling 2).
  + gradle/node-keys.gradle  EXTRACTED VERBATIM from node-shared.gradle: nodeProp, bandVersions + the release-only
                             check, version, java level, compiler flags, the mixins_dropped processResources. The Loom
                             and fabric-loader-junit test half stays in node-shared.gradle, which applies node-keys
                             first. Fabric's built jar and suite must come out unchanged (checked, below).
  + neoforge/build.gradle    MDG; common's sources + resources compiled in (commonJava/commonResources, as fabric);
                             jarJar snakeyaml; runs server (run/neoforge/<node>/server, --nogui --port
                             dev_server_port, standardInput = System.in - Commitment's fix, without it `stop` never
                             arrives) and client (run/neoforge/<node>/client); eula/server.properties written only if
                             absent (fabric's prepareDevServerRunDir); processResources expands neoforge.mods.toml.
  + neoforge/src/main/resources/META-INF/neoforge.mods.toml
                             mod mcmmo; [[mixins]] mcmmo.mixins.json + mcmmo.client.mixins.json +
                             mcmmo.neoforge.mixins.json; dependencies: neoforge required, minecraft required.
                             Ranges, exact releases only, as Maven unions (FML's parser):
                               minecraft 26.1.2 node: [26.1],[26.1.1],[26.1.2]   26.2: [26.2]   26.3: [26.3]
                               neoforge  26.1.2 node: [26.1.0.19-beta,26.1.1),[26.1.1.15-beta,26.1.2),[26.1.2.124,26.1.3)
                                         26.2: [26.2.0.93,26.2.1)   26.3: [26.3.0.99,26.3.1)
                             The floor is the build proven on each line, the same rule as fabricloader >= pin.
  + neoforge/src/main/resources/mcmmo.neoforge.mixins.json   NeoForgeBlockBreakMixin (+ any variant G.1 finds).
  + neoforge/src/main/java/com/gmail/nossr50/neoforge/
      McMMONeoForge.java           @Mod("mcmmo"): attachments DeferredRegister on the mod bus FIRST, then
                                   Loader.install, then McMMOMod.init(new NeoForgeLoaderEvents()).
      NeoForgeLoaderEvents.java    the table above; one listener per call, in call order, NORMAL priority (LOWEST
                                   for death), so registration order stays mcMMO's order.
      NeoForgeLoaderServices.java  name + FMLPaths.CONFIGDIR.
      McMMONeoForgeAttachments.java  EntityData on AttachmentType.
      client/McMMONeoForgeClient.java  @Mod(value="mcmmo", dist=CLIENT), the scaffold log line Fabric's has.
      mixin/NeoForgeBlockBreakMixin.java
  ~ common loader/LoaderEvents.AfterRespawn  -> (ServerPlayer newPlayer, boolean alive). ~ PlayerSessionListener,
                             ~ fabric FabricLoaderEvents (drops oldPlayer). No behaviour change.
  ~ common loader/EntityData  + BRED_BY_ID / MOB_ORIGIN_ID path constants; ~ fabric McMMOAttachments reads them.
  ~ mcmmo.mixins.json drops   if a common mixin cannot apply over NeoForge's patch: a neoforge-only variant in
                             mcmmo.neoforge.mixins.json + `neoforge_mixins_dropped.<node>` (node-keys refuses an
                             unknown name, as mixins_dropped does). Each one found is listed in the RESULT.
  + neoforge/src/test/…/NeoForgeMetadataTest   reads the BUILT neoforge.mods.toml of its node: minecraft range ==
                             supported_minecraft_versions exactly; FML's own VersionRange accepts each declared
                             release and REJECTS the next snapshot, pre-release and rc ids (26.4-snapshot-1,
                             26.3.1-pre-1, 26.3.1-rc-1, and 26.1.3 / 26.2.1 / 26.3.1); the neoforge floor is the pin
                             on the pin's line. Seen red by planting a ~-range.
  + neoforge/src/test/…/EntityDataIdsTest      both loaders' attachment ids are common's constants (reads the two
                             sources), so the ids can't drift between loaders. Seen red by editing one id.
  = common LoaderFreeTest    already refuses net.neoforged / net.minecraftforge in common's sources and build file
                             (checked 2026-10-28); G.3's new clientSmoke source set joins its scanned roots.
  ~ scripts/dev-server-smoke.sh  resolve_loader neoforge -> :neoforge:<node>:runServer | run/neoforge/<node>/server |
                             "mcMMO \(NeoForge\) initializing"; --self-test gains the neoforge row.
  Proof: :common / :fabric / :neoforge build on every node (--no-parallel); common + fabric suites per class EQUAL
         to M10 (1985/1981/1981); fabric jar entries identical to M10 except none (node-keys is a pure extraction);
         mixin-allow-audit --check; dev-server-smoke --loader neoforge boot.txt exit 0 on every node, 0 ERROR,
         0 mixin failures; dev-server-smoke --loader fabric exit 0 on every node (the seam edit).

G.2 — the BUILT jar on real NeoForge servers, all five versions, + the forward probe                 (M13)
  ~ scripts/boot-check.sh    --loader neoforge --loader-version <build>: installs that build's server with its
                             installer, SHA-1 checked (port Commitment's server-jars.sh loader_server into
                             scripts/lib/), drops the built jar in mods/, boots, /mcstats, stop, the same log_errors
                             verdict. --self-test gains the NeoForge argument rows.
  + a server-side probe mod (neoforge/src/gametest, mod id mcmmo_gametest, never in the jar): with
                             -Dmcmmo.forwardProbe=<file> it wraps NeoForgeLoaderEvents in a recorder, and at
                             ServerStarted it drives each server-side forward through vanilla's own path with a
                             FakePlayer (destroyBlock, useItemOn, useItem, hurtServer, die, /reload, command
                             dispatch, tick) and writes PASS or FAIL: <forward>. It is the NeoForge stand-in for
                             gate 6, which has no carpet here. NOT covered by it: join/disconnect/respawn (G.3's
                             client covers join), client-side fires.
  Proof: gate 3 --loader neoforge exit 0 on 26.1 (26.1.0.19-beta), 26.1.1 (26.1.1.15-beta), 26.1.2, 26.2, 26.3,
         each with its line's jar; the probe PASS on the same five. 🔴 The MixinExtras 0.5.3 question (point 3)
         is answered here, and if it crashes I stop and bring the options.

G.3 — the real client, CTCL's ClientSmoke (R-ai)                                                     (M14)
  + common/src/clientSmoke/java/…/ClientSmoke.java   loader-free, Minecraft only: create a NEW superflat world
                             through createWorldOpenFlows, wait for the join, assert what gate 14 asserts
                             (mcMMO's session server IS this world's server, the player has a profile), write
                             PASS / FAIL: <reason>, quit. A timeout writes FAIL. LoaderFreeTest scans it.
  + neoforge/src/gametest/…/McMMONeoForgeClientSmoke.java   @Mod(dist=CLIENT), active only with
                             -Dmcmmo.clientSmoke=<file>; ScreenEvent.Init.Post / Closing + ClientTickEvent.Post.
  ~ neoforge/build.gradle    a clientSmoke run (MDG client, gametest source set).
  ~ scripts/client-world-check.sh   --loader neoforge: runs it, exit 0 only on a fresh PASS line (Gradle's exit
                             code is not the verdict, as on Fabric); --self-test rows.
  ⚠️ Open, decided with numbers in M14: how the client check reaches the two BETA versions, which MDG can only
     run by compiling against them. Options: an MDG client of that build loading the built jar from mods/, or
     CTCL's mclaunch.py. Recommendation then, not now.
  Proof: client-world-check --loader neoforge PASS on every version; the Fabric gate 14 unchanged on 26.3.
```

**Proof scope (owner's lean ruling, M10):** each milestone runs build + suite + dev-server smoke on every node.
G.2 and G.3 change how the mod boots on a loader, so gates 3 and 14 run there as well. There's no per-entry jar
comparison, except G.1's Fabric jar, because G.1 claims the Fabric side doesn't change.

**What I am NOT doing in 85.G:** no Quilt (85.F), no Forge (85.H), no settings screen and no R-am work (ruling
3), no jar merge across loaders (85.I), no release, CI or push, no cross-loader world migration (ruling 4), no
gameplay or behaviour change on Fabric, and no NeoForge-run unit tests of common (ruling: common's suite stays on
Fabric's test JVM).

**Blast radius + rollback:**
- Every commit is local on `mc/26.x`, one per milestone at least, and each undoes with `git revert`. The new
  branch is new directories plus four settings lines.
- Run dirs are new paths under `run/neoforge/` and `run/real/neoforge/` (gitignored). Nothing in `run/fabric/` is
  touched. The only deletes are copies of Commitment's guarded pattern: one named directory under a node's
  `build/`, asserted inside it, and refused otherwise.
- The server installer downloads go to `run/real/neoforge/<node>/<build>/` and are checked against the maven's
  SHA-1 before they're used. A mismatch keeps nothing.
- Other agents share this machine, so before any boot I check that the port (`dev_server_port` 25580) is free and
  look at the `java` processes. I never kill one I didn't start.

### 85.G milestone 12 (G.1) — rulings (session 38, 2026-10-28)

1. **M11 (`3b5d4e101`) ACCEPTED as written**, with its three "decided in the plan" items included.
2. **G.1 lands as three staged local commits:** (a) the `gradle/node-keys.gradle` extraction, with Fabric's
   jar and suite proven unchanged; (b) the narrowed `AfterRespawn` seam and the `EntityData` id constants, no
   behaviour change; (c) the `neoforge` branch and the smoke script's row. No push.
3. **Mixin gaps:** a neoforge-only variant is allowed for **at most two** common mixins, each one listed in the
   RESULT. A third means the plan's assumption is wrong, so I stop and report.
4. M12 = G.1 only. I pause after it.

**Rulings (owner, start of session 39, 2026-10-28)**, for the rest of G.1(c):

5. **NeoForge's Minecraft range is DERIVED** from `supported_minecraft_versions.<node>` (as a Maven union
   of exact releases), and there is no `neoforge_minecraft_range.<node>` key. This deviates from the plan
   above, and it's accepted: Fabric's and NeoForge's metadata now read one key, so the two can't declare
   different Minecraft sets.
6. **G.1 proves the mixins statically:** `scripts/mixin-allow-audit.py` gains `--jar <path>`, and `--check`
   runs common's mixins and neoforge's mixin against each node's NeoForge-patched Minecraft jar. The console
   smoke can't prove this because it never loads `ServerPlayerGameMode`.

**🔴 Finding (session 39, 2026-10-28): ruling 3's cap is exceeded, so I stopped and asked.** Measured with
`mixin-allow-audit.py --check --jar <node>/build/moddev/artifacts/minecraft-patched-<build>.jar` (common's tree
regenerated first), then read in each pin's patched sources. Fabric's own baseline on 26.3 is clean
(`SLICE=1 OK=60`). NeoForge's patches hit **four** common mixins:

| common mixin | measured, NeoForge | NeoForge's patch | at runtime |
|---|---|---|---|
| `BowShootMixin` RETURN, allow=4 | 5 sites, all 3 nodes | `if (timeHeld < 0) return false;` (ArrowLooseEvent) | 🔴 hard failure: Mixin's `InjectionInfo` throws *"Critical injection failure: … %d succeeded of %d allowed"*. The extra site would clear correctly |
| `PlayerEntityInteractMixin` RETURN, allow=4 | 5 sites, all 3 nodes | `if (cancelResult != null) return cancelResult;` (EntityInteract) | 🔴 same |
| `LavaFluidStoneFormationMixin` INVOKE | 0 sites on 26.3 only | NeoForge kept `setBlock(pos, fireFluidPlaceBlockEvent(…), 3)` where vanilla 26.3 moved to `setBlockAndUpdate` | 🔴 `defaultRequire` failure on 26.3. 26.2 and 26.1.2 use `setBlock` on both loaders, so common's target binds |
| `EntityTypeSpawnOriginMixin` RETURN, allow=2 | 1 site, all 3 nodes | `create` is one ternary return | ✅ fine at runtime (allow is a maximum), both paths still stamped. Only the audit's exact equality flags it |

- NeoForge runs the same `net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7` as Fabric (its runtime classpath).
- `NeoForgeBlockBreakMixin`'s targets were read on every pin: one `playerWillDestroy` call in `destroyBlock`, and
  one `Block.destroy` call in the private `removeBlock`, whose only two callers are in `destroyBlock` after
  BEFORE. 26.2 is byte-identical to 26.3; 26.1.2 differs only in shape (an `else` chain).
- ⚠️ **A pre-existing audit blind spot, Fabric included:** on a non-active node, the parser can't read the
  `//? if` form of Lava's `@At` in Stonecutter's processed copy, so it reports `MISSING` (no allow, no target
  filter), and `--check` still passes. It's carried, not fixed in G.1.

**Rulings on the finding (owner, session 39):**

7. **Ruling 3's cap rises to THREE**, and these are the three: neoforge-only copies of `BowShootMixin` and
   `PlayerEntityInteractMixin` (allow=5) and `LavaFluidStoneFormationMixin` (target `setBlock(BlockPos,
   BlockState,int)`, NeoForge's call on all three nodes). Common's three are dropped on every neoforge node by
   `neoforge_mixins_dropped.<node>`. Each variant calls the same common handler, and a test pins that. Fabric's
   jar doesn't change. A fourth still means stop.
8. **`--check` against a `--jar` enforces Mixin's real contract**, `1 <= computed <= allow`, and prints each count
   below its allow as `UNDER` (it passes and is listed). A run with no `--jar` (Fabric's) stays exact.
   `EntityTypeSpawnOriginMixin` is the one `UNDER` row today.

**🔴 Second finding (session 39): a FOURTH common mixin, so I stopped and asked again.** The first NeoForge boot
(26.3) died in `Blocks.<clinit>`: *"ShearableInteractMixin … (0/1) succeeded. Scanned 0 target(s)"*. The audit had
called it OK. 🔑 **That's an audit defect older than NeoForge:** `computed` was the max over target classes, so
`Sheep:0 MushroomCow:1 SnowGolem:0 Bogged:0` read OK, while Mixin checks `require` in each target class. Fixed: any
target at 0 is `ZERO` (self-test F15 + Q22, 40 checks). Fabric stays clean on all three nodes, so nothing was
hiding there. Re-audited, NeoForge has exactly this one more, on all three nodes.
- What NeoForge did: `Sheep`, `SnowGolem` and `Bogged` `mobInteract` read `if (false && itemStack.is(SHEARS))`
  (javac drops the branch), and their shearing moved to `ShearsItem.interactLivingEntity` → `IShearable`, which
  calls `stack.hurtAndBreak(1, player, slot)`. `MushroomCow` keeps vanilla's path.
- Experiment, reverted sha-identical: with `ShearableInteractMixin` also dropped, the NeoForge 26.3 dev-server
  smoke is **PROVEN** (exit 0, 0 ERROR). So it's the only remaining blocker on a console boot.

9. **(owner, session 39) The cap rises to FOUR.** NeoForge drops `ShearableInteractMixin` and ships two parts in its
   place: a `MushroomCow`-only copy, and a mixin on `ShearsItem.interactLivingEntity`'s `hurtAndBreak` call that
   captures the sheared entity. Both call the same `HusbandryListener.onShearToolDamaged`. The variants test
   learns that one original can map to two copies. A fifth still means stop.

### 85.G milestone 12 (G.1) — RESULT (sessions 38 + 39, 2026-10-28)

Three local commits, not pushed: (a) `ddc1746fe`, (b) `22efc50f1`, (c) this one. ✅ **The `neoforge` branch builds,
boots its dev server and passes the smoke on all three nodes.** Fabric is unchanged: (c) touches no `common/` or
`fabric/` source.

**(c), what landed:** `settings.gradle` `branch('neoforge')`; ModDevGradle 2.0.148 in `stonecutter.gradle`; per-node
`neoforge_version` (26.1.2.124 / 26.2.0.93 / 26.3.0.99), `neoforge_range`, `neoforge_icon_key` and
`neoforge_mixins_dropped` in `gradle.properties`; `neoforge/` (entrypoints, `NeoForgeLoaderEvents`, attachments,
the block-break mixin, four copies and one replacement of common mixins, three test classes). The smoke script
resolves `--loader neoforge`. `node-props.sh` refuses a neoforge branch whose nodes differ from common's.
`mixin-allow-audit.py` gained `--jar`, a repeatable `--root`, `--drop`, `UNDER`, and the per-target `ZERO` fix.

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:neoforge:<n>:build` (tests) | ✅ 12/12 | ✅ 12/12 | ✅ 12/12 |
| audit `--check --jar` NeoForge (common + neoforge, 4 dropped) | ✅ exit 0, `SLICE=1 UNDER=1 OK=62` | ✅ same | ✅ same |
| `dev-server-smoke --loader neoforge boot.txt` | ✅ exit 0, 0 ERROR | ✅ exit 0, 0 ERROR | ✅ exit 0, 0 ERROR |
| common + fabric suites, one node per invocation, Gradle exit 0 | ✅ 1942 + 44 = **1986** | ✅ 1938 + 44 = **1982** | ✅ **1982** |
| audit `--check` Fabric (exact) | ✅ exit 0 | ✅ exit 0 | ✅ exit 0 |
| `dev-server-smoke --loader fabric boot.txt` | ✅ exit 0, 0 ERROR | ✅ exit 0, 0 ERROR | ✅ exit 0, 0 ERROR |
| `dev-server-smoke.sh --self-test` / `mixin-allow-audit.py --self-test` | ✅ 41/41 / ✅ 40 checks + 8 root cases | | |

- **Every new guard seen RED, then restored sha-identical:** an open-ended neoforge range, a floor below the pin, a
  half-open Minecraft range, a literal attachment id, a copy's handler drifting, an original not dropped, a copy not
  registered, an unknown drop name (refused at `processResources`), a replacement no longer calling the common
  handler, a copy reaching a class its original never targeted. That's 10 mutations, each red in the intended test.
- **Measured, not assumed:** the icon key per build (26.2/26.3 read `iconFile` and warn on `logoFile`; the 26.1.x
  builds have no `iconFile` reader), and `ServerPlayerGameMode.destroyBlock`/`removeBlock` on each pin. Shearing XP
  on NeoForge still reaches common's `dropFromShearingLootTable` hook (`IShearable.onSheared` → `shear`), read
  statically. G.2's probe exercises it live.
- **Deviations from the plan, each ruled:** the derived Minecraft range (5); the attachment-id test reads SOURCES,
  because NeoForge's holders need a bootstrapped game (*"Not bootstrapped (called from registry
  minecraft:game_event)"*), which is the plan's original wording; four replaced common mixins (rulings 7 + 9),
  not "at most two".
- The 5 `[deprecation]` warnings in NeoForge's compile are NeoForge's own patches deprecating vanilla methods
  (`getItemEnchantmentLevel`, `getEnchantments`, `finalizeSpawn`, `canEnchant`) in favour of its extensions. Not
  touched: common compiles for both loaders.
- ⚠️ **No handler of a copy or the replacement has RUN yet.** A mixin applies when its target class loads, and a
  console boot loads only what bootstrap touches (the Shearable crash fired inside `Blocks.<clinit>`). Classes
  like `ServerPlayerGameMode` and `Player` aren't guaranteed to load without a player. So these are proven
  **statically** (audit + variants test), plus "applied without error" for whatever the boot did load. G.2's
  FakePlayer probe is their first live run.
- ⚠️ Running all six suites in one Gradle invocation exhausted Windows commit memory (DOS 1455, gotchas.md
  2026-10-27) even with `--no-parallel`. One node per invocation is the rule, now confirmed twice.

**Open rows:**
- [ ] **NeoForge betas (dated 2026-10-28, ruling 2):** the 26.1.2 node declares `26.1.0.19-beta` and `26.1.1.15-beta`
      as floors for 26.1 and 26.1.1, because NeoForge has no release build on those lines. Move each to a release
      if one ships (re-check `maven.neoforged.net` metadata at every band change).
- [x] ✅ **closed by M26 part C (session 60): a `/*/` lexer bug, fixed; `--check` x3 nodes + 8 `--jar` runs exit 0.** **Carried audit blind spot:** on a non-active node, `mixin-allow-audit.py` can't parse the `//? if` form of
      `LavaFluidStoneFormationMixin`'s `@At` in Stonecutter's processed tree, so it reads `MISSING` (and passes) on
      **Fabric** 26.2 / 26.1.2. On NeoForge that mixin is dropped. Fix it in the audit's parser, own milestone.
- ⬜ **NEXT:** M13 = G.2 (the built jar on real NeoForge servers on all five versions, the MixinExtras 0.5.3
  question on the betas, and the forward probe).

### 85.G milestone 13 (G.2) — rulings (session 40, 2026-10-28)

1. **M12 (`833165757`) ACCEPTED** ("continue").
2. **M13 = all of G.2, one milestone**, one pause at the end (gate 3 ×5 + the probe together).
3. **MixinExtras, pre-approved fix (a):** if a beta server dies on MixinExtras 0.5.3, the NeoForge jar nests
   MixinExtras 0.5.5 through `jarJar`, NeoForge jar only. If (a) does not fix it, stop and ask.
4. **The probe covers the seam forwards AND the mixin copies:** bow release (+ the ArrowLoose cancel exit), entity
   interact (+ the EntityInteract cancel exit), lava→stone, shearing a sheep (the `ShearsItem` replacement) and a
   mooshroom, and the break mixin. Each asserts the common handler was reached.

### 85.G milestone 13 (G.2) — the detail, written before any code

```
+ scripts/lib/server-jars.sh   ported from ../Commitment d7581d7: fetch_checked (SHA-1 or nothing kept),
                               loader_artifact / loader_args / loader_server, NEOFORGE ONLY (Forge adds its row in
                               85.H; an untested row is dead code). Paths absolute from $REPO, not cwd-relative.
~ scripts/boot-check.sh        --loader fabric|neoforge (default fabric: every existing call unchanged),
                               --loader-version <build> (required for neoforge), --probe <jar> (neoforge only).
                               NeoForge: install that build's server into run/real/neoforge/<mc>/<build>/server
                               (cached by stamp), stage mcMMO (+ probe) in mods/, launch
                               `java -Xmx2G [-Dmcmmo.forwardProbe=…] @user_jvm_args.txt @<args> nogui`, the same
                               canary / mcmmo / mcstats / stop / log_errors verdict, init marker per loader. With
                               --probe: wait for the probe's "all steps ran" line before `stop`, then the verdict
                               file must be FRESH and read PASS. The work dir is asserted inside run/real/neoforge/
                               or build/boot-check/ before any rm. --self-test: the argument refusals (exit 2),
                               loader_artifact / loader_args, fetch_checked keeping nothing on a bad SHA-1 (stub
                               curl), probe_verdict on synthetic files, the work-dir guard refusing a path outside.
+ neoforge gametest source set  (neoforge/src/gametest/, never in mcMMO's jar) -> its own jar
                               mcmmo-neoforge-probe-<v>.jar, mod id mcmmo_gametest, requires mcmmo.
    McMMOForwardProbe          @Mod; inactive (one log line) unless -Dmcmmo.forwardProbe=<file>. A tick-driven
                               sequence from ServerStarted, FakePlayer in the overworld, a forceloaded site at y=100:
                               destroyBlock / handleBlockBreakAction START / useItemOn / useItem / interactOn(pig) /
                               interactOn(cancelled) / shears on a sheep and a mooshroom / bow release (+ cancelled)
                               / hurtServer / kill / lava over water / `reload` / the command tree. Each step asserts
                               its recorder counts ROSE during that step. Verdict written at ServerStopped (so
                               serverStopping is in it): `PASS <n>` or `FAIL: <names>`.
    RecordingLoaderEvents      LoaderEvents decorator: each handler records its forward's name, then delegates.
    mixin/ (probe only)        @ModifyArg on McMMONeoForge's McMMOMod.init(...) call -> the decorator; HEAD
                               recorders on Archery.begin/endBowShot, HusbandryListener.begin/endPlayerInteraction
                               + onShearToolDamaged (by species), BlockUtils.markLavaFormed.
  NOT covered, stated: playerJoin / playerDisconnect / afterRespawn (a FakePlayer never logs in; G.3's client
  covers join), every client-side fire.
Proof: boot-check --self-test; gate 3 --loader neoforge --probe exit 0 on 26.1 (26.1.0.19-beta), 26.1.1
       (26.1.1.15-beta), 26.1.2 (26.1.2.124), 26.2 (26.2.0.93), 26.3 (26.3.0.99), each with its line's jar, probe PASS;
       the probe seen FAIL with one forward unwired (mutation, restored sha-identical); Fabric gate 3 on 26.3 exit 0
       (the script edit); neoforge build x3, fabric smoke 26.3 (nothing in common/fabric changes, so no suite re-run
       unless one does).
```

### 85.G milestone 13 (G.2) — RESULT (session 40, 2026-10-28)

Local commits, not pushed. ✅ **mcMMO's BUILT NeoForge jar boots a real NeoForge server on all five declared
Minecraft versions, and the forward probe passes on every one.** Fabric is unchanged (no `common/` or `fabric/` edit).

| gate 3 `--loader neoforge --probe`, BOOT_CHECK_PORT=25580 | NeoForge build | jar (node) | exit | ERROR | mixin fail | probe | MixinExtras loaded |
|---|---|---|---|---|---|---|---|
| 26.1   | `26.1.0.19-beta` | 26.1.2 `02373c24` | ✅ 0 | 0 | 0 | ✅ PASS 37 | 0.5.5 (nested) |
| 26.1.1 | `26.1.1.15-beta` | 26.1.2 `02373c24` | ✅ 0 | 0 | 0 | ✅ PASS 37 | 0.5.5 (nested) |
| 26.1.2 | `26.1.2.124`     | 26.1.2 `02373c24` | ✅ 0 | 0 | 0 | ✅ PASS 37 | 0.5.5 |
| 26.2   | `26.2.0.93`      | 26.2 `05308067`   | ✅ 0 | 0 | 0 | ✅ PASS 37 | 0.5.5 |
| 26.3   | `26.3.0.99`      | 26.3 `174b8b91`   | ✅ 0 | 0 | 0 | ✅ PASS 37 | 0.5.5 |

(jar = SHA-1 prefix of the jar booted. ERROR = log_errors lines beyond the harness's own superflat line.)

- 🔴 **Plan point 3 ANSWERED, MEASURED: MixinExtras 0.5.3 kills the server.** First run on both betas: exit 1,
  `MixinTransformerError` at bootstrap, `ClassCastException: ArrayList cannot be cast to AnnotationNode` in 0.5.3's
  `FactoryRedirectWrapperMixinTransformer`. The pins passed. **Fix (a), pre-approved (ruling 3):** the NeoForge jar
  nests `mixinextras-neoforge` `[0.5.5,)` (`neoforge_mixinextras_version`, dated). The betas declare `[0.5.3,)`, so
  JarJar takes ours: both logs read `MixinExtrasServiceImpl(version=0.5.5)`, and both pass. `NeoForgeJarJarTest`
  (+2 tests) pins the nesting and that its range rejects 0.5.3. The fix changes every node's jar, so 26.2 and 26.3
  were re-run on the new jars (the table). The 26.1.2 jar rebuilt with the test is byte-identical to the one proven.
- **The probe (ruling 4), 37 checks:** 15 steps through vanilla's own paths with a FakePlayer: the break mixin
  (BEFORE / AFTER + block gone), attackBlock, useBlock, useItem, useEntity + the interact copy's HEAD/RETURN, **the
  EntityInteract cancel exit** (begin + end fire, mcMMO's forward does NOT), sheep via the `ShearsItem` replacement
  (+ sheared), mooshroom via its copy, bow + **the ArrowLoose cancel exit**, allowDamage, afterDeath, lava→stone via
  the Lava copy (+ stone present), `/reload`, the command tree, and 5 lifecycle forwards. Each step passes only on
  counts that rose during it. **Not covered, stated:** join / disconnect / respawn (no login), client-side fires.
- **Seen RED, each restored sha-identical:** M1 `onUseItem` unwired → probe `FAIL: useItem`, gate exit 1. M2
  `NeoForgeShearsItemShearMixin` unregistered (built without tests, which also catch it) → `FAIL: shearSheep`, exit 1.
  M3 the nested MixinExtras removed → NeoForgeJarJarTest 2 red. M4 its range widened to `[0.5.3,)` → 1 red.
  boot-check: the work-dir roots without their trailing `/` → 2 red, **and the script deleted inside the sibling
  dir**; the lone-flag check removed → 1 red.
- **Other proof:** `:neoforge:<n>:build` ✅ ×3, 14/14 tests each; `boot-check.sh --self-test` ✅ 60/60 (36 new);
  Fabric gate 3 on 26.3 through the edited script ✅ exit 0, 0 ERROR; `ReleaseOnlyPinsTest` ✅ 5/5 with the new pin.
- **New:** `scripts/lib/server-jars.sh` (Commitment's installer half, NeoForge only); `boot-check.sh` `--loader`,
  `--loader-version` (Minecraft derived from the build, a mismatch refused), `--probe`, a work-dir guard ahead of
  every delete; `neoforge/src/gametest/` → `:neoforge:<n>:probeJar` (never in mcMMO's jar: 0 probe entries in it).
- ⚠️ A self-test defect found and fixed on the way: the outside-dir case shared one directory across runs, so a
  mutated run's leftover failed the next run. Each run gets its own dir now and removes both named files.

**Open rows:**
- [ ] **NeoForge betas (carried from M12, dated 2026-10-28):** the 26.1 / 26.1.1 floors are betas. Move each to a
      release if one ships, and re-read its bundled MixinExtras when it does.
- [x] ✅ **closed by M26 part C (session 60): a `/*/` lexer bug, fixed; `--check` x3 nodes + 8 `--jar` runs exit 0.** **Carried audit blind spot (M12):** `mixin-allow-audit.py` reads Lava's `//? if` `@At` as `MISSING` on non-active
      Fabric nodes.
- ⬜ **NEXT:** M14 = G.3 (the real client, CTCL's ClientSmoke), including how it reaches the two beta versions.

### 85.G milestone 14 (G.3) — rulings (session 41, 2026-10-29)

Measured first (the plan left this open "to be decided with numbers"): `../CTCL` ran exactly this route on this machine
on 2026-10-01: NeoForge's own installer (`--install-client`) put a real client in a launcher dir, `tools/mclaunch.py`
did the launcher's part, and its client smoke passed on all five versions, **including `26.1.0.19-beta` and
`26.1.1.15-beta`**, about 30–40 s per client. Install sizes: 115 MB of libraries per 26.1.x install, 134 MB per
26.2/26.3. The asset store is about 490 MB, content-addressed, downloaded once.

1. **M13 accepted** ("continue"). **Client route: a REAL install on all five versions.** NeoForge's installer installs
   the client for each build, `mclaunch.py` (ported with its tests) prepares it, and the **built** jar goes in
   `mods/`. One path for betas and releases, and it proves the shipped jar. The plan's MDG dev `clientSmoke` run is
   dropped.
2. **Assertions: gate 14 + disconnect.** Everything Fabric's gate 14 asserts (a new world created and joined, mcMMO's
   session server IS that world's server, a profile store is bound, the player has a profile), plus: after leaving
   the world through the pause menu's own path, the disconnect forward ran, the player is no longer tracked, and a
   level added in the world is on disk. This covers part of G.2's stated join/disconnect gap.
3. **M14 = all of G.3, one milestone**, one pause at the end. Local commits, no push.
4. **(asked mid-work, after a measured failure) The disconnect check is an exact biconditional.** The first 5-version
   run failed once on `26.1.1.15-beta`: "the disconnect forward never reached mcMMO". The jar that passed on 26.1 failed
   there; 8 re-runs on both betas then passed. Cause, read in the patched sources: on a singleplayer quit the client
   closes its end and halts the server at the same moment. `PlayerList.removeAll()` → `disconnect()` →
   `executeBlocking(connection::handleDisconnection)`, and `handleDisconnection` does nothing while the channel is
   still open. So **vanilla itself skips the logout** about 1 run in 13 (measured), and mcMMO's server-stop save
   keeps the data (that run's log: "Saving mmoPlayers... (1)"). Ruling: the smoke keeps the `ServerPlayer` and after
   the quit reads `hasDisconnected()`, which is set by the line right before `PlayerList.remove` fires the logout
   event. If vanilla logged out, mcMMO's forward MUST have fired; if not, the run passes on the profile on disk and
   the PASS line says the forward is unproven on that run. Rejected: dropping the forward check (nothing proves it),
   and strict (a gate red for a vanilla race, which trains people to re-run reds).

### 85.G milestone 14 (G.3) — the detail, written before any code

```
+ common/src/clientSmoke/java/com/gmail/nossr50/clientsmoke/ClientSmoke.java
                     A source set of common: compiled there against common's main classes + Minecraft (so each node
                     proves it builds loader-free) and exported as `commonClientSmokeJava`, the Stonecutter-processed
                     srcDirs, the same way as commonJava. Never in any shipped jar. Modelled on ../CTCL 10765e8
                     ClientSmoke (tick-driven; screens come from the loader's events, because the screen field moved
                     after 26.1.2). Active only with -Dmcmmo.clientSmoke=<result file>. Steps, 180 s each, a timeout
                     is FAIL:
                       MENU     the first screen after load -> createFreshLevel(new name, creative, superflat preset
                                from the registry)
                       WORLD    level + player + singleplayer server, no screen -> on the server thread: McMMOMod.
                                getServer() == that server, getProfileStore() != null (kept for later)
                       PROFILE  UserManager tracks the player (600 ticks, as Fabric's gate 14); the join forward's
                                count rose; then addLevels(MINING, 7) and the expected level is kept
                       LEAVE    minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE): PauseScreen's own
                                "Save and Quit" call (read in the patched sources of 26.1.2 and 26.3; the signature is
                                identical on all three nodes by javap)
                       TITLE    getSingleplayerServer() == null -> the disconnect forward's count rose, UserManager no
                                longer tracks the player, store.loadProfile(uuid) reads the expected Mining level
                     Writes `PASS: <what>` or `FAIL: <step>: <why>`, then quits. Forward counts come in as a
                     ToIntFunction<String> from the loader's adapter, so common names no recorder.
                     ⚠️ Stated: the on-disk level proves the data survived leaving the world, by either save path
                     (quit or server stop). The disconnect FORWARD is proven by its count, not by the file.
~ common/build.gradle      the clientSmoke source set + its export.
~ LoaderFreeTest           also scans the clientSmoke tree (floored on files walked, as the main tree).
+ neoforge/src/gametest/.../McMMONeoForgeClientSmoke.java   @Mod(value = "mcmmo_gametest", dist = CLIENT): with
                     -Dmcmmo.clientSmoke, feeds ScreenEvent.Init.Post / Closing and ClientTickEvent.Post to the smoke,
                     and ProbeRecorder::count as the forward counts (the probe mixin already wraps every forward).
~ neoforge/build.gradle    the gametest source set also compiles common's clientSmoke dir. The probe jar carries both.
+ scripts/mclaunch.py, scripts/test_mclaunch.py   ported from ../CTCL 10765e8 tools/ (LAUNCHER_NAME mcmmo-mclaunch).
                     Writes the java command as JSON and starts nothing.
~ scripts/lib/server-jars.sh   loader_client neoforge <build> <dir>: launcher_profiles.json written if absent, then the
                     installer's --install-client, stamped like loader_server; version id neoforge-<build>.
~ scripts/client-world-check.sh   --loader neoforge --loader-version <build> --probe <probe jar> <mcmmo jar>. The
                     default stays fabric, and every existing call is unchanged. NeoForge: Minecraft derived from the
                     build (boot-check's rule), install into run/real/neoforge/<mc>/<build>/client, game dir
                     .../client/game with mods/ holding exactly those two jars, the stale result removed, mclaunch
                     (assets in ~/.gradle/caches/mcmmo-mclaunch/assets, MCLAUNCH_ASSETS overrides), java launched
                     from bash with its PID recorded, waited on for at most 15 min; on timeout ONLY that PID is killed.
                     Verdict: 2 = never launched (install or mclaunch failed, or no FML line in the console);
                     0 = a fresh result whose first line starts `PASS` AND the client exited 0; else 1.
                     The work dir is asserted inside run/real/neoforge/ before any delete. --self-test gains the
                     argument refusals, the NeoForge verdict rows, and runs test_mclaunch.
Proof: :common / :fabric / :neoforge build on every node (--no-parallel); common's suite per node, one node per
       invocation (LoaderFreeTest changed); neoforge tests x3; client-world-check --self-test; client-world-check
       --loader neoforge exit 0 on 26.1 (26.1.0.19-beta), 26.1.1 (26.1.1.15-beta), 26.1.2 (26.1.2.124), 26.2
       (26.2.0.93), 26.3 (26.3.0.99), each with its line's jars; Fabric gate 14 on 26.3 exit 0 (the script edit).
       Seen RED, each restored sha-identical: the NeoForge disconnect forward unwired -> FAIL at TITLE; the join forward
       unwired -> FAIL at PROFILE; LoaderFreeTest with a NeoForge import planted in ClientSmoke.
```

**Blast radius + rollback:** local commits on `mc/26.x`, each undone with `git revert`. New gitignored dirs under
`run/real/neoforge/<mc>/<build>/client`; a new ~490 MB asset cache under `~/.gradle/caches/mcmmo-mclaunch/`
(content-addressed, safe to delete, re-downloads). The only deletes: the stale result file and our own staged jars
in our own `mods/` dir, behind the work-dir guard. A game window opens five times; nothing should click it. Before
each launch I look at the running `java` processes and never kill one I didn't start.

**What I am NOT doing in M14:** no MDG dev client run (ruling 1), no vanilla-guest check, no respawn coverage, no
Forge or Quilt row, no settings screen, no push.

### 85.G milestone 14 (G.3) — RESULT (session 41, 2026-10-29)

Local commits, not pushed. ✅ **A real NeoForge client, installed by each build's own installer, creates and joins a
new world with mcMMO's BUILT jar, mcMMO runs in it, and leaving it saves the player, on all five declared Minecraft
versions, betas included.** No main code changed: the three mcMMO jars are byte-identical to M13's.

| `client-world-check.sh --loader neoforge` (final smoke, 2026-10-29) | NeoForge build | mcMMO jar | exit | mcMMO ERROR | mixin fail | vanilla logged out → forward |
|---|---|---|---|---|---|---|
| 26.1   | `26.1.0.19-beta` | 26.1.2 `02373c24` | ✅ 0 | 0 | 0 | yes → ✅ fired |
| 26.1.1 | `26.1.1.15-beta` | 26.1.2 `02373c24` | ✅ 0 | 0 | 0 | yes → ✅ fired |
| 26.1.2 | `26.1.2.124`     | 26.1.2 `02373c24` | ✅ 0 | 0 | 0 | yes → ✅ fired |
| 26.2   | `26.2.0.93`      | 26.2 `05308067`   | ✅ 0 | 0 | 0 | yes → ✅ fired |
| 26.3   | `26.3.0.99`      | 26.3 `174b8b91`   | ✅ 0 | 0 | 0 | yes → ✅ fired |

(ERROR: every console has 3–4 `/ERROR]` lines, all the offline account's: user properties, the profile key pair
(401), Realms. None is mcMMO's. MixinExtras 0.5.5 is the one loaded on all five, the betas through M13's nesting.)
Each run's smoke: the new world, mcMMO's session = its server, a profile store, a profile, the join forward,
`addLevels(MINING, 7)`, the pause menu's quit, the disconnect forward (ruling 4), untracked, Mining 7 read from disk.

- 🔴 **Ruling 4's finding, measured:** the first pass failed once on `26.1.1.15-beta` ("the disconnect forward never
  reached mcMMO"); 8 repeat runs on both betas passed. Vanilla skips the logout on a singleplayer quit when the client's
  channel close loses the race with `halt` (1 run in 13 here). The check is now the biconditional on
  `hasDisconnected()`. gotchas.md has it.
- **Seen RED, each restored sha-identical** (`NeoForgeLoaderEvents.java` `f579f0a4`, `ClientSmoke.java` `e6126e22`): M1 the
  NeoForge disconnect forward unwired → exit 1, `FAIL: TITLE: vanilla logged the player out, but the disconnect forward
  never reached mcMMO (playerDisconnect 0 -> 0)`. M2 the join forward unwired → exit 1, `FAIL: PROFILE: timed out after
  600 ticks (..., joins 0)`. M3 a NeoForge import planted in ClientSmoke → `LoaderFreeTest.theClientSmokeNamesNoLoader`
  red. The 26.3 jar rebuilt after M1/M2 is `174b8b91` again.

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| common `test` + `tagBoundTest`, ONE task per invocation | ✅ 1931 + 13 = **1944** | ✅ 1932 + 8 = **1940** | ✅ **1940** |
| fabric `test` | ✅ 44 | ✅ 44 | ✅ 44 |
| `:neoforge:<n>:build` (tests, probe jar) | ✅ 14/14 | ✅ 14/14 | ✅ 14/14 |

(= M12's 1942 / 1938 / 1938 + LoaderFreeTest's 2 new tests. 0 failures, 0 skipped, every task exit 0.)
`client-world-check.sh --self-test` ✅ 35/35 (25 new, `test_mclaunch.py` 21 tests among them); `boot-check.sh
--self-test` ✅ 60/60 (`neoforge_minecraft` moved to `lib/server-jars.sh`); Fabric gate 14 on 26.3 through the edited
script ✅ exit 0.

- **New:** `common/src/clientSmoke` (`ClientSmoke`, loader-free, compiled in common on every node, exported as
  `commonClientSmokeJava`); `McMMONeoForgeClientSmoke` in the probe jar; `scripts/mclaunch.py` + `test_mclaunch.py`
  (../CTCL 10765e8); `loader_client` / `loader_client_version` in `lib/server-jars.sh`; `client-world-check.sh
  --loader neoforge --loader-version <build> --probe <jar> <jar>`. The asset store is `~/.gradle/caches/mcmmo-mclaunch`.
- ⚠️ **Fixed on the way:** the export's `builtBy` named `stonecutterGenerate`, which only works on the ACTIVE node (a
  non-active node's clientSmoke dir comes from `stonecutterGenerateClientSmoke`), and common's test tasks read that dir
  without depending on it. Both found by building the non-active nodes. gotchas.md.
- ⚠️ **Environment, not a verdict:** running common and fabric `test` in ONE invocation died with DOS error 1455 again
  (the paging file), so every suite above ran one task per invocation.

**Open rows:**
- [ ] **NeoForge betas (carried, dated 2026-10-28):** move the 26.1 / 26.1.1 floors to releases if they ship.
- [x] ✅ **closed by M26 part C (session 60): a `/*/` lexer bug, fixed; `--check` x3 nodes + 8 `--jar` runs exit 0.** **Carried audit blind spot (M12):** `mixin-allow-audit.py` reads Lava's `//? if` `@At` as `MISSING` on non-active
      Fabric nodes.
- [ ] **Not covered, stated:** respawn on NeoForge (no gate drives a death); the disconnect forward on a run where
      vanilla skips the logout (the biconditional says so in that run's PASS line).
- ⬜ **NEXT:** 85.G is done (G.1 – G.3) once M14 is accepted. Then the owner picks: 85.F Quilt, 85.H Forge, or
  R-am (the settings screens).

### 85.F milestone 15 (the Quilt plan) — rulings (session 42, 2026-10-29)

Measured first (2026-10-29): `meta.quiltmc.org/v3/versions/loader` lists `0.31.0-beta.4` as newest, and the last
**full release** is `0.30.1`; no full release since. Forge's `promotions_slim.json` has `-recommended` for 26.1.2 /
26.2 / 26.3 only (26.1 `62.0.9` and 26.1.1 `63.0.2` are `-latest` only), noted here for 85.H.

1. **M14 accepted** ("continue"). **85.G is done.** **Next section: 85.F Quilt.**
2. **Quilt Loader pin: measure `0.30.1` first** on each of the five versions. Only where it can't load 26.x, pin
   `0.31.0-beta.4` with a dated comment and an open row here (AGENTS.md *Build matrix*).
3. **A Quilt dev run is added** (a `runServer` with Quilt Loader in place of Fabric Loader, no mod code), so
   `dev-server-smoke.sh --loader quilt` runs as AGENTS.md requires. Its refusal today ("proven with the built jar")
   goes.
4. **Client check: a real install + a probe**, the shape of 85.G ruling 1. Quilt's installer installs a real client
   per version, `mclaunch.py` launches it, and the BUILT Fabric jar + Fabric API + a small Fabric probe mod run
   common's `ClientSmoke`.
5. **M15 = the 85.F plan, measured, file by file, no code.** Pause for review after it.
6. **(asked mid-plan, after measuring) 26.3's `fabricloader` floor drops to `0.19.3`**, so Quilt's release `0.30.1`
   runs on all five versions and no beta ships. ../CTCL's rule: the floor sits at or below what every pinned Quilt
   provides, and a guard holds it there. Fabric Loader `0.19.3` on 26.3 becomes a declared claim, so gate 3 boots the
   26.3 jar on a real Fabric `0.19.3` server. The Fabric dev pin stays `0.19.5`. Rejected: Quilt beta on 26.3 only.
7. **(asked mid-plan) The Quilt DEV run uses `0.31.0-beta.4`**, dated, because `0.30.1`'s dev mode never runs mcMMO's
   entrypoint (measured below). The production proofs (gate 3, the client) stay on the release `0.30.1`. Rejected:
   dropping the dev run, which reverses ruling 3.

### 85.F — plan (session 42, milestone 15), written before any code

**Measured (2026-10-29, never recalled; tools and logs in the session-42 scratchpad):**

- **Quilt Loader provides an older `fabricloader`**, read from each jar's `quilt.mod.json` `provides`: `0.30.1` →
  `0.19.3`, `0.31.0-beta.4` → `0.19.5`. mcMMO's `fabric.mod.json` declares `fabricloader >= <the node's Fabric pin>`.
- **The built jars on a REAL Quilt server** (Quilt installer `0.15.1`, SHA-1 checked; `install server <mc> <loader>
  --download-server`; mods = the node's jar + the node's Fabric API):

| MC | Quilt Loader | mcMMO jar | result |
|---|---|---|---|
| 26.1   | `0.30.1` | 26.1.2 node | ✅ Done, `mcMMO (Fabric) initializing`, clean stop, 0 ERROR |
| 26.1.1 | `0.30.1` | 26.1.2 node | ✅ same |
| 26.1.2 | `0.30.1` | 26.1.2 node | ✅ same |
| 26.2   | `0.30.1` | 26.2 node   | ✅ same |
| 26.3   | `0.30.1` | 26.3 node   | ❌ refused at load: *"mcMMO requires version [0.19.5, ∞) of fabricloader … 0.19.3 provided by Quilt Loader"* → ruling 6 |
| 26.3   | `0.31.0-beta.4` | 26.3 node | ✅ Done, 0 ERROR |

  Fabric API's own floors are lower: `0.161.0+26.3` needs `fabricloader >= 0.19.3`, `0.158.0+26.2` and
  `0.155.2+26.1.2` need `>= 0.18.4`. So after ruling 6 nothing on the server side asks for more than `0.30.1` gives.
- **A Quilt dev run is possible without Quilt's Loom.** Loom 1.17.13 has no Quilt support (it reads only
  `fabric-installer.json`; Quilt Loader ships `quilt_installer.json`), and Quilt Loader reads none of Loom's
  `fabric.*` launch properties: it has `loader.development`, `loader.classPathGroups`,
  `loader.defaultMixinRemapType`. A hand launch of Loom's `runServer` classpath, with Fabric Loader's 8 jars and
  dev-launch-injector swapped for Quilt Loader + its declared libraries, `loader.*` properties and
  `org.quiltmc.loader.impl.launch.knot.KnotServer`:

| node | Quilt Loader (dev) | result |
|---|---|---|
| 26.3 | `0.31.0-beta.4` | ✅ mcMMO loaded from `build/classes` + `build/resources`, initialized, configs written, Done, 0 ERROR, 0 mixin failures |
| 26.2 | `0.31.0-beta.4` | ✅ same |
| 26.2 | `0.30.1` | 🔴 **SILENT NON-RUN**: mcMMO is in the mod list and its mixins apply, its `main` entrypoint is registered, and it never runs. No init line, no `config/mcmmo`, 0 ERROR, the server reaches Done. Repeated with a clean library set: same → ruling 7 |

  🔑 So **"mcMMO is in the mod list" proves nothing.** The Quilt smoke grades on mcMMO's own init and session lines,
  and on a `Loading Minecraft <mc> with Quilt Loader <v>` line, so a run that silently fell back to Fabric Loader
  is red too.
  ⚠️ The classpath must go in a java **argfile**. On Windows the 26.2 command line overflowed the 32K limit
  (`WinError 206`), as Loom's own `runServer` avoids with `@argFiles/runServer`.
- **A real Quilt client installs and prepares with the ported `mclaunch.py` unchanged**: `install client 26.2 0.30.1
  --no-profile` writes `versions/quilt-loader-0.30.1-26.2/` (`inheritsFrom 26.2`, main `KnotClient`); mclaunch read
  it, readied 97 libraries + the shared asset store, and wrote the command. Nothing was launched.
  ⚠️ Under the scratchpad it failed on Windows `MAX_PATH` (a netty library path is ~270 characters). Under
  `run/real/quilt/...` it works. The harness stays under `run/real/`.
- **What the client probe can reuse:** NeoForge's `RecordingLoaderEvents` and `ProbeRecorder` import nothing but
  `com.gmail.nossr50.loader.LoaderEvents`. `ClientSmoke` needs three hooks: screen opened, screen closed, end of
  client tick. Fabric API has all three (`ScreenEvents.AFTER_INIT`, `ScreenEvents.remove(screen)`,
  `ClientTickEvents.END_CLIENT_TICK`).
- **Precedent:** ../CTCL `10765e8` pins Quilt `0.30.1` on all five versions with a `checkQuiltFloor` task, and runs its
  Quilt client through Loom's production task with the loader jars swapped. That reaches only the project's own
  Minecraft version, which is why ruling 4 takes the real-install route instead.

**Design, file by file.** Three slices, each a milestone with a pause: **F.1** the floor + pins, **F.2** the dev run,
**F.3** gate 3 + the client on Quilt.

```
F.1  the floor and the pins (M16)
~ gradle.properties   quilt_loader_version=0.30.1 (production: gate 3 + the client, all five versions; a dated
                      comment with the table above); quilt_dev_loader_version=0.31.0-beta.4 (DEV RUN ONLY, dated, with
                      ruling 7's reason + an open row here); quilt_installer_version=0.15.1. New per-node
                      loader_floor.<node> = 0.19.3 on all three nodes: the floor fabric.mod.json declares, separate from
                      loader_version (the dev/compile pin, unchanged: 0.19.5 on 26.3).
~ gradle/node-keys.gradle   reads loader_floor like every node key (missing = refused, never a fallback to the pin).
~ fabric/build.gradle + fabric.mod.json   "fabricloader": ">=${loaderFloor}". The org.quiltmc maven, exclusiveContent
                      (group org.quiltmc only), and a `quiltLoaderJar` detached configuration for the guard below.
+ fabric/src/test/.../guards/QuiltFloorTest.java   fails when: a node's floor is above its loader_version; the floor is
                      above the fabricloader that quilt_loader_version PROVIDES (read from that jar's quilt.mod.json,
                      the jar handed in as a DECLARED test input, never an undeclared file, see gotchas "cached pass");
                      the built fabric.mod.json does not say ">=<floor>". Its pure check is also fed bad input in both
                      polarities (floor above pin, floor above Quilt's, equal = passes).
~ ReleaseOnlyPinsTest  quilt_loader_version and quilt_installer_version join the release-only keys;
                      quilt_dev_loader_version is the one allowed beta, by name, with the dated reason it checks for.
Proof: :fabric:<n>:build x3 (--no-parallel); fabric test x3; common test x3 (one task per invocation; only if a common
       file changed); QuiltFloorTest seen RED with loader_floor.26.3 put back to 0.19.5 and RED with a pin below the
       floor, each restored sha-identical. The 26.3 jar's fabric.mod.json reads ">=0.19.3". Gate 3 (Fabric) on 26.3
       with Fabric Loader 0.19.3 (`boot-check.sh <26.3 jar> 26.3 0.19.3`, ruling 6) AND with 0.19.5, exit 0.
       Fabric gate 14 on 26.3 exit 0 (the jar's metadata changed).

F.2  the Quilt dev run (M17)
~ fabric/build.gradle   `runQuiltServer` (JavaExec, group 'mcmmo'), built from Loom's runServer: the same classpath
                      minus EXACTLY Fabric Loader's 8 jars (fabric-loader, asm x5, sponge-mixin, mixinextras-fabric)
                      and dev-launch-injector, plus org.quiltmc:quilt-loader:<quilt_dev_loader_version> and the server +
                      common libraries its quilt-loader-<v>.json lists (CTCL's quiltLibraries). FAILS CLOSED unless
                      exactly those 9 were removed and no fabric-loader jar is left. The classpath goes in an argfile
                      it writes. -Dloader.development=true, -Dloader.classPathGroups=<main classes>;<main resources>,
                      -Dloader.defaultMixinRemapType=static, Loom's log4j config; main KnotServer; args --port
                      <dev_server_port> nogui; stdin wired as runServer's is. Run dir run/quilt/<node>/server, its
                      eula/server.properties written only if absent (prepareDevServerRunDir's rule, shared).
~ scripts/dev-server-smoke.sh   resolve_loader quilt -> `:fabric:<node>:runQuiltServer|run/quilt/<node>/server|
                      mcMMO \(Fabric\) initializing`, AND a required `Loading Minecraft <node> with Quilt Loader <dev
                      pin>` line, so a run that fell back to Fabric is red. --self-test: the quilt row flips from "refused"
                      to resolved, plus a case where the Quilt line is missing -> 1.
Proof: dev-server-smoke --loader quilt scripts/checks/boot.txt exit 0 on each node (26.1.2, 26.2, 26.3); its
       --self-test; --loader fabric unchanged, exit 0 on 26.3. Seen RED: quilt_dev_loader_version set to 0.30.1 (the
       silent non-run above) -> exit 1 on the missing init line; the Quilt line check fed a Fabric log -> 1.

F.3  gate 3 and the real client on Quilt (M18)
+ fabric/src/probe/   a new source set, NOT gametest (gate 14's dev run stays untouched), compiled against main's output
                      + common's clientSmoke dir (as neoforge's gametest does). Mod id `mcmmo_probe`, client only:
                        McMMOFabricClientSmoke (ClientModInitializer): ClientSmoke.fromSystemProperty(ProbeRecorder::count)
                          fed by ScreenEvents.AFTER_INIT / ScreenEvents.remove / ClientTickEvents.END_CLIENT_TICK.
                        McMMOFabricProbeMixin: @ModifyArg(allow = 1) on McMMOFabric.onInitialize's McMMOMod.init call
                          -> new RecordingLoaderEvents(events), the NeoForge probe's own seam.
                      fabric.mod.json with the same minecraft list and fabricloader floor as mcMMO's. probeJar ->
                      mcmmo-fabric-probe-<version>+mc<band>.jar, built by `assemble`, never shipped.
~ RecordingLoaderEvents + ProbeRecorder MOVE from neoforge/src/gametest to common/src/clientSmoke (package
                      com.gmail.nossr50.clientsmoke.probe), so both probes share one recorder. NeoForge's probe mixins
                      change imports only. LoaderFreeTest already scans that tree.
~ scripts/lib/server-jars.sh   loader_artifact / loader_server / loader_client learn `quilt`: the installer
                      org.quiltmc:quilt-installer:<quilt_installer_version> (SHA-1 checked), `install server <mc> <v>
                      --download-server` and `install client <mc> <v> --no-profile` (launcher_profiles.json written if
                      absent), client version id quilt-loader-<v>-<mc>, stamped like NeoForge's.
~ scripts/boot-check.sh   --loader quilt --loader-version <v> <jar> <mc> [fabricapi]: MC is REQUIRED (a Quilt version
                      doesn't imply one); fabric-api by Fabric's rule (cache, download, refuse). Work dir
                      run/real/quilt/<mc>/<v>/server, asserted inside run/real/quilt/ before any delete. Verdict as
                      Fabric's plus the Quilt loader line. --probe is refused for quilt (the probe is client-only).
~ scripts/client-world-check.sh   --loader quilt --loader-version <v> --probe <fabric probe jar> <jar> <mc>: the
                      NeoForge route (install, mods/ = exactly mcMMO + fabric-api + probe, stale result removed,
                      mclaunch, PID-owned launch, 15 min cap), exit 2 without the Quilt loader line in the console.
Proof: :fabric:<n>:build x3 incl. probeJar; :neoforge:<n>:build x3 (the move); common suite per node if LoaderFreeTest
       or a common file changed; boot-check + client-world-check --self-test. Then, on Quilt 0.30.1:
       boot-check --loader quilt exit 0 AND client-world-check --loader quilt exit 0 on 26.1, 26.1.1, 26.1.2 (26.1.2
       jar), 26.2, 26.3, each with its line's jar. NeoForge after the move: client-world-check --loader neoforge +
       boot-check --loader neoforge --probe on 26.3, exit 0. Fabric gate 14 on 26.3 exit 0.
       Seen RED, restored sha-identical: the probe's ModifyArg removed -> client FAIL at PROFILE (joins 0); the 26.3
       floor back at 0.19.5 -> Quilt gate 3 exit 1 (the refusal measured above).
```

**Blast radius + rollback:** local commits on `mc/26.x`, one per slice, each undone with `git revert`. The only
outward change is the 26.3 jar's declared `fabricloader` floor (`>=0.19.5` → `>=0.19.3`), and F.1 proves it on a
real Fabric `0.19.3` server before it is committed. New gitignored dirs under `run/quilt/` and `run/real/quilt/`.
The only deletes are the stale result file and our own staged jars in our own `mods/` dirs, behind the work-dir guard.
A game window opens five times in F.3. Before each launch I look at the running `java` processes and never kill one I
didn't start.

**What I am NOT doing in 85.F:**
- No Quilt-specific jar, no QSL, no Quilted Fabric API (R-ag). Quilt runs the Fabric jar with Fabric API.
- No server forward probe on Quilt. The server-side forwards are Fabric's code on the same Fabric API, and gate 6
  (carpet) stays Fabric only. Stated in the RESULT as a gap.
- No Fabric real-client check across all five versions, though the F.3 probe makes it cheap (Fabric gate 14 still
  covers each node's own version). Offered as a follow-up, not done.
- No release, no push, no jar-name change (85.I names the jars).
- No change to the Fabric dev/compile pin (`loader_version`).

### 85.F milestone 16 (F.1) — rulings (session 43, 2026-10-29)

1. **M15 accepted** ("continue"). **M16 = F.1 only** (the floor, the pins, `QuiltFloorTest`), then pause for review.
2. **The client half of 26.3's `fabricloader >= 0.19.3` claim is proven in F.3.** F.1 proves the server (gate 3 on a
   real Fabric `0.19.3` server). F.3 adds one run: `client-world-check` on a **real Fabric `0.19.3` client**, 26.3,
   built jar, with the F.3 probe. Until then the gap is an open row below. Nothing ships before F.3 (no push, no
   release). Rejected: server proof alone; keeping the 0.19.5 floor (a Quilt beta would ship).

- [x] **Open (F.1 → F.3):** 26.3 jar on a real Fabric Loader `0.19.3` CLIENT, not yet proven (ruling 2 above).
      **Closed by M19 (F.3b, 2026-10-29):** `client-world-check --loader fabric --loader-version 0.19.3` on 26.3, exit 0.
**🔴 Measured mid-M16 (2026-10-29): ruling 6's premise is FALSE for 26.3.** F.1's first cut, before ruling 3:
`loader_floor.<node>`, the Quilt pins, `QuiltFloorTest` (5 tests; mutations M1 / M2′ / M2″ / M3 each red for the right
reason, restored sha-identical), `ReleaseOnlyPinsTest` entry. Builds: fabric ×3, neoforge ×3 exit 0. Suites: common
1944/1940/1940 (`test` + `tagBoundTest`), fabric 49 ×3, neoforge 14 ×3. Then gate 3:

| run | loader that RAN (server's own line) | result |
|---|---|---|
| 26.3 jar, asked for Fabric `0.19.3` (old boot-check) | **`0.19.5`** | exit 0, a LIE: stale cached launcher |
| 26.3 jar, Fabric `0.19.3` (fixed boot-check) | `0.19.3` | 🔴 exit 1: `ClassCastException` in MixinExtras **0.5.4** `FactoryRedirectWrapperMixinTransformer`, transforming `FishingHook` |
| 26.3 jar, Fabric `0.19.5` (fixed boot-check) | `0.19.5` | ✅ exit 0, 0 ERROR, 0 mixin failures |
| 26.2 / 26.1.2 / 26.1 / 26.1.1 jars, Fabric `0.19.3` (2026-10-28 runs) | `0.19.3` | ✅ (their pin; the crash needs 26.3's code) |

Fabric Loader `0.19.3` and Quilt `0.30.1` both bundle MixinExtras `0.5.4` (the NeoForge betas' crash was `0.5.3`;
`0.5.5` is clean). So the 26.3 jar cannot run on either, and `>=0.19.3` on 26.3 would be a false claim. Owner, asked at once:

3. **Nest MixinExtras `0.5.5` in the Fabric jar** (`include`), the 85.G fix (a) shape. Floor `0.19.3` and release
   Quilt `0.30.1` stay. **Measured before anything is committed:** gate 3 on a real Fabric `0.19.3` AND a real Quilt
   `0.30.1` server, 26.3. If it doesn't hold, stop and ask again. Rejected: floor `0.19.5` + Quilt beta on 26.3;
   rewriting the mixin.
4. **The gate 3 fix is its own commit**, ahead of F.1.

### 85.F milestone 16 (F.1) — RESULT (session 43, 2026-10-29)

**What landed:** `loader_floor.<node>=0.19.3` (all three nodes) separate from the dev pin `loader_version`;
`quilt_loader_version=0.30.1`, `quilt_dev_loader_version=0.31.0-beta.4` (dated, allowed by name), `quilt_installer_version=0.15.1`;
**MixinExtras `0.5.5` in the Fabric jar** (`implementation` + `include`, `depends.mixinextras >=0.5.5`), one shared
`mixinextras_version` key (NeoForge's `neoforge_mixinextras_version` renamed into it). Guards: `QuiltFloorTest` (5),
`FabricNestedMixinExtrasTest` (2, reads the BUILT jar), `ReleaseOnlyPinsTest` (Quilt keys).

| proof | result |
|---|---|
| `:fabric:<n>:build` ×3, `:neoforge:<n>:build` ×3 | exit 0 |
| suites | common `test`+`tagBoundTest` **1944 / 1940 / 1940**, fabric **51** ×3, neoforge **14** ×3; 0 failed |
| mutations, each restored sha-identical | M1 26.3 floor → 0.19.5: `theFloorIsAtOrBelowBothLoaders` red · M2′ / M2″ each branch of the check disabled: planted test red · M3 fabric.mod.json literal `>=0.19.5`: `theBuiltFabricModJsonDeclaresTheFloor` red · M5 `include` removed: `theBuiltJarNestsThePinnedMixinExtras` red · M6 depends `>=0.5.4`: `theDeclaredDependencyRejects…` red. (M2 pin 0.19.2 < floor was red from the LOADER refusing the suite, not the guard: recorded, not counted.) |
| gate 3 Fabric, built jars, loader read from the SERVER's line | **0.19.3**: 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3 exit 0; **0.19.5**: 26.3 exit 0; 0 ERROR, 0 mixin failures each |
| Quilt `0.30.1`, real server (installer 0.15.1, SHA-1 checked), 26.3 | control (no nesting): exit 1, the 0.5.4 crash · nested: exit 0, "Loading Minecraft 26.3 with Quilt Loader 0.30.1", MixinExtras 0.5.5 from `<mods>\mcmmo…jar`, 0 ERROR (measurement harness, not a gate: F.3 adds `--loader quilt`) |
| gate 3 NeoForge 26.3 + probe | exit 0, PASS 37 |
| dev-server-smoke `--loader fabric` 26.3 / 26.2 / 26.1.2 | exit 0 ×3 |
| gate 14 Fabric 26.3 (real client, new world) | self-test 35/0; exit 0 |
| boot-check `--self-test` | 69/0 |

**Docs:** README / wiki Home / wiki Installation already said "Fabric Loader ≥ 0.19.3" for every band. That was FALSE
for 26.3 until now, and is true now. No doc change.
**Not covered, stated:** a real Fabric `0.19.3` CLIENT on 26.3 (open row, F.3); Quilt on 26.1.x / 26.2 with the
nested jar (session 42 measured them without nesting; F.3's gate 3 re-proves all five); `brew-smoke.sh` /
`gameplay-smoke.sh` launch whatever launcher boot-check LAST staged for that MC (pre-existing, not fixed).
⬜ **NEXT:** owner review of M16 → M17 = F.2 (the Quilt dev run).

**Gate 3 defect found and fixed (`23504845f`, `scripts/boot-check.sh`, ruling 4):** the Fabric work dir is keyed by Minecraft only
and the launcher was reused whatever loader was asked for, so every explicit-loader Fabric gate 3 ran the FIRST cached
loader. Now: a stamp (`fabric-server-launch.for`) forces a re-fetch for another loader (temp file + move), and the
verdict requires the server's own `Loading Minecraft <mc> with Fabric Loader <v>` line, else exit 2. Self-test 69/0
(+9). Seen working live: a lying stamp → exit 2 naming the loader that ran.

- [ ] **Beta pin (dated 2026-10-29):** `quilt_dev_loader_version=0.31.0-beta.4`, the Quilt dev run only (85.F ruling 7).
      Move it to a Quilt Loader release newer than `0.30.1` when one ships, then drop its `ReleaseOnlyPinsTest.ALLOWED`
      entry.

### 85.F milestone 17 (F.2) — rulings (session 44, 2026-10-29)

Measured first (2026-10-29): each Quilt Loader's launcher metadata (`quilt-loader-<v>.json`, Quilt maven) has TWO
library groups, `common` (sponge-mixin, ASM ×5, quilt-json5, quilt-config) and **`development`**
(`mixinextras-fabric`: **`0.5.4`** on `0.30.1`, **`0.5.5`** on `0.31.0-beta.4`). In production the loader jar nests
that MixinExtras itself (`META-INF/jars/mixinextras-fabric-0.5.4.jar` in `0.30.1`). The F.2 plan, ../CTCL, and session
42's spike all used `common` only, so **ruling 7's "0.30.1 dev never runs mcMMO" was measured without MixinExtras on
the classpath.**

1. **M16 accepted** ("continue"). **M17 = F.2 only**, then pause for review.
2. **runQuiltServer's classpath includes the `development` group**, plus `mixinextras-fabric:<mixinextras_version>`,
   resolved by Gradle to ONE MixinExtras, the newest (production's "newest nested copy wins"). Fails closed if more
   than one MixinExtras jar is left.
3. **Re-measure `0.30.1` dev with that classpath first**, on 26.2 and 26.3. If mcMMO initializes on both, the dev run
   uses the release `quilt_loader_version` and `quilt_dev_loader_version` + its `ReleaseOnlyPinsTest` allowance are
   removed (no beta anywhere). If it is still a silent non-run, `0.31.0-beta.4` stays (ruling 7) and the finding is
   recorded.

### 85.F milestone 17 (F.2) — RESULT (session 44, 2026-10-29)

**Ruling 3's outcome: `0.30.1` dev is STILL a silent non-run, with MixinExtras on the classpath.** Through the real
`runQuiltServer` on 26.2 (`ORG_GRADLE_PROJECT_quilt_dev_loader_version=0.30.1`): `Loading Minecraft 26.2 with Quilt
Loader 0.30.1`, MixinExtras **0.5.5** initialized, mcMMO in the mod list, server Done, 0 ERROR, and no `mcMMO (Fabric)
initializing`, no `config/mcmmo`. The missing library was not the cause. The outcome was decided on 26.2 alone, so 26.3
was not re-measured on 0.30.1. **`0.31.0-beta.4` stays** as the dev pin; its open row above stands.

**What landed:** `:fabric:<node>:runQuiltServer` (JavaExec, group `mcmmo`, `fabric/build.gradle`): Loom's `runServer`
classpath minus Fabric Loader, ASM ×5, sponge-mixin, mixinextras-fabric, dev-launch-injector (refused unless exactly those
9 came out, no Fabric Loader is left, one quilt-loader and one MixinExtras went in), plus Quilt Loader's `common` +
`development` libraries and mcMMO's `mixinextras_version`, newest kept (ruling 2). Classpath in an argfile;
`loader.development`, `loader.classPathGroups` = main classes + resources, `loader.defaultMixinRemapType=static`, Loom's
log4j config (`loom.log4jConfigs`); port `dev_server_port`; run dir `run/quilt/<node>/server`, eula + empty
server.properties written only if absent (the Fabric prep task, now shared). `dev-server-smoke.sh --loader quilt` resolves
to it and also requires `Loading Minecraft <node> with Quilt Loader <quilt_dev_loader_version>$` (a 4th resolver field,
empty for fabric/neoforge).

| proof | result |
|---|---|
| `dev-server-smoke --loader quilt scripts/checks/boot.txt`, final code | **26.3 / 26.2 / 26.1.2 exit 0**, each logs `Loading Minecraft <node> with Quilt Loader 0.31.0-beta.4` + `mcMMO (Fabric) initializing`, every `@expect`, 0 ERROR |
| `dev-server-smoke --loader fabric` 26.3 (the shared prep task) | exit 0 |
| `dev-server-smoke --self-test` | **55 / 0** (was 41; floor 55): 7 loader-line verdict cases, quilt resolution, no-pin and undeclared-node refusals |
| `:fabric:<n>:build` ×3 (`--no-parallel`) | exit 0; fabric tests 51 ×3, UP-TO-DATE (no test input changed) |
| `ReleaseOnlyPinsTest` (`:common:26.3:test`, gradle.properties comment changed) | 5 / 0, ran fresh |
| seen RED | `quilt_dev_loader_version=0.30.1` → exit 1 on the missing init line (the silent non-run) · verdict's loader-line check disabled → self-test 50 / 5, exactly the five loader-line cases · `dev-launch-injector` dropped from the swap regex → `runQuiltServer` refuses ("Expected to swap out …"), smoke exit 2; restored sha-identical |

**Not covered, stated:** the dev run is Quilt on Loom's classpath, not a Quilt install; the built jar on real Quilt is
F.3. No common or neoforge file changed, so their suites were not re-run.
⬜ **NEXT:** owner review of M17 → M18 = F.3 (gate 3 + the real client on Quilt, and the open Fabric `0.19.3` client row).

### 85.F milestones 18 + 19 (F.3) — rulings (session 45, 2026-10-29)

1. **M17 accepted** ("continue"). **F.3 is split:** **M18 = F.3a** the server side, **M19 = F.3b** the client side,
   a pause after each.
   - F.3a: `server-jars.sh` + `boot-check.sh --loader quilt`, the built jars on a real Quilt `0.30.1` server on all
     five versions.
   - F.3b: the probe source set, the recorder move, `client-world-check --loader quilt` on all five, the Fabric
     `0.19.3` client, and NeoForge re-run after the move.
2. **The real Fabric `0.19.3` client (the F.1 open row) runs through the script.** `client-world-check` learns
   `--loader fabric --loader-version <v> --probe <jar>`: the Fabric installer (SHA-1 checked), `mclaunch.py`, and the
   F.3 probe, on the same route as Quilt. Rejected: a one-off hand run; Loom's production client with the loader
   swapped.
3. **The real Fabric client also runs on all five versions in F.3b.** 26.1 and 26.1.1 have never had a client
   launched. The plan's "NOT doing: no Fabric real-client check across all five versions" is lifted.

### 85.F F.3a (M18) — plan (session 45), written before any code

Measured (2026-10-29): `quilt-installer-0.15.1.jar` from the Quilt maven matches its `.sha1`
(`e4c4e80c…`). The installer's CLI (`help`): `install server <mc> [<loader>] --install-dir=<dir> --download-server`
writes `quilt-server-launch.jar` + `server.jar` + `libraries/`; it is launched `java -jar quilt-server-launch.jar`.

```
~ scripts/lib/server-jars.sh   a `quilt` row. loader_artifact quilt <v> -> "<v> <Quilt maven>/quilt-installer/
                      <installer>/quilt-installer-<installer>" (installer = QUILT_INSTALLER_VERSION, set by the caller
                      from quilt_installer_version; empty = refused). loader_server quilt <v> <dir> <mc>: MC REQUIRED
                      (a Quilt build implies none), `install server <mc> <v> --install-dir=<dir> --download-server`,
                      stamp "loader=quilt version=<v> mc=<mc> installer=<i>", done only when quilt-server-launch.jar is
                      there. loader_args is NeoForge's only (Quilt has a launch jar, no argfile).
~ scripts/boot-check.sh   --loader quilt --loader-version <v> <jar> <mc> [fabricapi]. Refused (exit 2): no or a
                      malformed version, no MC, an MC this checkout's nodes don't declare in supported_minecraft_versions,
                      more positionals, --probe (the probe is client-only, F.3b). fabric-api by Fabric's rule (cache,
                      download, refuse) for the node whose supported_minecraft_versions holds <mc>. Work dir
                      run/real/quilt/<mc>/<v>/server, guarded by work_dir_ok. Verdict = Fabric's (init line
                      "mcMMO (Fabric) initializing") plus the server's own "Loading Minecraft <mc> with Quilt Loader
                      <v>" line; another loader or version = exit 2. fabric_loader_ran -> loader_ran <log> <Fabric|Quilt>.
                      --self-test: the quilt argument refusals, the converse staging (mcMMO + fabric-api, stale jar gone),
                      the coordinate, the stamp, the Quilt loader-line cases.
Proof: boot-check --self-test; then boot-check --loader quilt --loader-version 0.30.1 exit 0 on 26.1, 26.1.1, 26.1.2
       (26.1.2 jar), 26.2, 26.3, each with its line's built jar. Fabric gate 3 on 26.3 exit 0 (the shared code moved).
       NeoForge gate 3 + probe on 26.3 exit 0 (the same). Seen RED, restored sha-identical: the 26.3 floor back at
       0.19.5 (jar rebuilt) -> Quilt gate 3 exit 1 (the loader's refusal); the Quilt loader-line check fed a Fabric log
       -> the self-test red.
```

**NOT doing in F.3a:** no client, no probe, no code under `fabric/` or `common/` beyond the red mutation (rebuilt back
after it). No push.

### 85.F F.3a (M18) — RESULT (session 45, 2026-10-29)

**What landed:** `scripts/lib/server-jars.sh` has a `quilt` row: the installer `org.quiltmc:quilt-installer:<quilt_installer_version>`
(SHA-1 from its maven `.sha1`), `install server <mc> <v> --install-dir=<windows path> --download-server`, a stamp with
loader + MC + installer, done only when `quilt-server-launch.jar` is there. `loader_client` refuses Quilt until F.3b.
`scripts/lib/node-props.sh` has `node_for_minecraft <mc>`. `scripts/boot-check.sh --loader quilt --loader-version <v> <jar>
<mc> [fabricapi]` installs into `run/real/quilt/<mc>/<v>/server`. Its default fabric-api comes from the node that SHIPS
`<mc>`, never the active node. The verdict needs Quilt's own `Loading Minecraft <mc> with Quilt Loader <v>` line
(`fabric_loader_ran` → `loader_ran <log> <Fabric|Quilt>`).

| proof | result |
|---|---|
| `boot-check --self-test` | **85 / 0** (was 69): 6 Quilt argument refusals, the converse staging, 5 `node_for_minecraft`, the coordinate + refusals, 3 Quilt loader-line cases |
| `client-world-check --self-test` / `dev-server-smoke --self-test` (they source the changed libs) | 35 / 0 · 55 / 0 |
| **gate 3 on a real Quilt `0.30.1` server**, built jars at HEAD (`:fabric:<n>:assemble` UP-TO-DATE), loader read from the server's own line | **26.1, 26.1.1, 26.1.2** (26.1.2 jar, fabric-api `0.155.2+26.1.2`), **26.2** (`0.158.0+26.2`), **26.3** (`0.161.0+26.3`, MixinExtras 0.5.5 from the mcMMO jar): **exit 0 ×5**, 0 ERROR, 0 mixin failures |
| Fabric gate 3 26.3 (Fabric Loader `0.19.5`) | exit 0 |
| NeoForge gate 3 26.3 + probe (`:neoforge:26.3:assemble` first) | exit 0, PASS 37 |
| seen RED, each restored sha-identical | M1 `loader_floor.26.3=0.19.5`, jar rebuilt → Quilt gate 3 **exit 1**, *"mcMMO requires version [0.19.5, ∞) of fabricloader"*; rebuilt back, jar sha `106a6b0b…` identical · M2 `loader_ran` ignores the loader name → self-test 83 / 2, exactly the two cross-loader cases · M3 fabric-api from the active node → self-test 84 / 1, the converse staging case |

**Not covered, stated:** no server forward probe on Quilt (85.F plan's NOT-doing). The client is F.3b. No docs mention
Quilt yet (grep of README + wiki: none), so there's no caveat to expire.
⬜ **NEXT:** owner review of M18 → M19 = F.3b.

### 85.F F.3b (M19) — rulings (session 46, 2026-10-29)

Measured first (2026-10-29): Fabric meta now flags **`0.20.1`** as the only `stable: true` Fabric Loader (`0.19.5` and
`0.19.3` are full releases, no longer flagged). Fabric installer `1.1.2` is the stable one (maven `.sha1` matches,
`74685b5a…`). Its `client -dir <d> -mcversion <mc> -loader <v> -noprofile` (into `run/real/fabric/26.3/0.19.3/client`)
writes `versions/fabric-loader-<v>-<mc>/` (main `KnotClient`, `inheritsFrom <mc>`) and downloads the 7 loader
libraries itself. 🔴 **`mclaunch.py` checks no maven-style library** (`{name, url}`, no `downloads.artifact`): its
`library_path` returns an empty SHA-1 for them. Fabric's JSON lists `sha1` on 6 of 7 (not `fabric-loader`); Quilt's
lists it on **none** of its 9. Both mavens serve `<jar>.sha1`.

1. **M18 accepted** ("continue"). **M19 = F.3b**, then pause for review.
2. **Real Fabric client:** Fabric Loader `0.19.3` (the declared floor) on all five versions, plus `0.19.5` (26.3's
   pin) on 26.3, built jars.
3. **Fabric Loader `0.20.1`: measure, record, no pin change.** Gate 3 + the real client on 26.3. If it fails, stop
   and ask.
4. **`mclaunch.py` checks every maven-style library:** the entry's `sha1`, else the maven's `<url>.sha1` sidecar,
   else refuse. `test_mclaunch.py` covers all three, both polarities.

### 85.F F.3b (M19) — plan (session 46), written before any code

```
~ common/src/clientSmoke   RecordingLoaderEvents + ProbeRecorder MOVE here from neoforge/src/gametest (git mv), package
                      com.gmail.nossr50.clientsmoke.probe. They import only LoaderEvents, so LoaderFreeTest holds.
~ neoforge/src/gametest   imports only (McMMONeoForgeProbeMixin, McMMONeoForgeClientSmoke, McMMOForwardProbe, ProbeRun,
                      the other probe mixins as needed).
+ fabric/src/probe/   new source set (NOT gametest: gate 14's dev run is untouched), compiled against main's output +
                      classpath and common's clientSmoke SOURCE (neoforge's commonClientSmokeJava pattern). Mod id
                      `mcmmo_probe`, environment client, depends mcmmo + fabric-api, the node's fabricloader floor and
                      minecraft list (expanded like mcMMO's):
                        McMMOFabricClientSmoke (ClientModInitializer): ClientSmoke.fromSystemProperty(ProbeRecorder::count)
                          fed by ScreenEvents.AFTER_INIT (+ ScreenEvents.remove(screen)) and ClientTickEvents.END_CLIENT_TICK.
                        McMMOFabricProbeMixin: @ModifyArg(allow = 1) on McMMOFabric.onInitialize's McMMOMod.init call ->
                          new RecordingLoaderEvents(events). mcmmo_probe.mixins.json, required, defaultRequire 1.
~ fabric/build.gradle   the probe source set + processProbeResources + probeJar (mcmmo-fabric-probe-<version>+mc<band>.jar,
                      built by assemble, never shipped).
~ gradle.properties   fabric_installer_version=1.1.2 (release-only key in ReleaseOnlyPinsTest). boot-check's hard-coded
                      Fabric INSTALLER reads it; brew-smoke / gameplay-smoke keep their copies (open row below).
~ scripts/mclaunch.py + test_mclaunch.py   ruling 4. Maven-style with a url: entry sha1, else <url>.sha1, else refuse
                      (exit, naming the library). No url (an installer-made jar) and downloads.artifact: unchanged.
                      Applies to a file already on disk too, so the jars the Fabric/Quilt installers downloaded are checked.
~ scripts/lib/server-jars.sh   fabric + quilt CLIENT rows: loader_client_version <loader> <v> [<mc>] -> fabric-loader-<v>-<mc>
                      / quilt-loader-<v>-<mc>; loader_client <loader> <v> <dir> [<mc>]: MC required for both, Fabric
                      `client -dir <win> -mcversion <mc> -loader <v> -noprofile` (installer fabric_installer_version, SHA-1
                      checked), Quilt `install client <mc> <v> --install-dir=<win> --no-profile`; stamp with loader, MC,
                      installer; launcher_profiles.json written if absent.
+ scripts/lib/fabric-api.sh   stage_fabric_api <coord> <mods dir>: boot-check's cache -> maven -> refuse block, moved
                      verbatim so the client check stages the same jar the same way. boot-check sources it.
~ scripts/client-world-check.sh   --loader fabric|quilt --loader-version <v> --probe <fabric probe jar> <jar> <mc> [fabricapi]:
                      `--loader fabric` WITHOUT --loader-version stays the dev-tree gate 14. MC required and declared by a
                      node (node_for_minecraft); fabric-api from that node. run_neoforge generalised to one installed-client
                      route: client dir run/real/<loader>/<mc>/<v>/client (client_dir_ok learns the fabric + quilt roots),
                      mods/ = exactly mcMMO + fabric-api + probe (NeoForge: mcMMO + probe), stale result removed, mclaunch,
                      PID-owned launch, 15 min cap. The launch marker for fabric/quilt is the loader's own
                      `Loading Minecraft <mc> with <Fabric|Quilt> Loader <v>` line: absent or naming another loader or
                      version = exit 2. --self-test grows (verdicts, refusals, staging converse, dir guard, client ids).
Proof: :fabric:<n>:build x3 (probeJar), :neoforge:<n>:build x3, common test + tagBoundTest x3 (one task per invocation),
       fabric test x3 (ReleaseOnlyPinsTest is common's; the gradle.properties change). Self-tests: client-world-check,
       boot-check, dev-server-smoke, test_mclaunch.
       Real clients, built jars, new world each: Quilt 0.30.1 on 26.1 / 26.1.1 / 26.1.2 (26.1.2 jar), 26.2, 26.3;
       Fabric 0.19.3 on the same five; Fabric 0.19.5 on 26.3; Fabric 0.20.1 on 26.3 + gate 3 (ruling 3, measurement).
       NeoForge after the move: client-world-check --loader neoforge + boot-check --loader neoforge --probe, 26.3.
       Fabric gate 14 (dev tree) 26.3. Fabric gate 3 26.3 (boot-check's fabric-api block moved).
       Seen RED, restored sha-identical: the probe's ModifyArg removed -> client FAIL at PROFILE; a wrong sha1 sidecar
       -> mclaunch refuses (test); a Fabric line on a Quilt run -> env (self-test).
```

**Blast radius + rollback:** one local commit on `mc/26.x` (`git revert`). Deletes only in our own dirs: `mods/*.jar`
and the stale result inside `run/real/{fabric,quilt,neoforge}/…/client/game`, behind `client_dir_ok`. 14 game windows
open; before each I check running `java` processes and never kill one I didn't start.

**NOT doing in F.3b:** no pin change (ruling 3); no server forward probe on Quilt/Fabric; no change to brew-smoke /
gameplay-smoke; no push, no release.

### 85.F F.3b (M19) — RESULT (session 46, 2026-10-29)

**What landed:** `ProbeRecorder` + `RecordingLoaderEvents` moved to `common/src/clientSmoke` (`…clientsmoke.probe`), shared
by both probes. `fabric/src/probe` (mod `mcmmo_probe`, client only): `McMMOFabricClientSmoke` + `McMMOFabricProbeMixin`;
`:fabric:<node>:probeJar` (built by `assemble`). `fabric_installer_version=1.1.2` (release-only key; boot-check reads
it). `scripts/lib/fabric-api.sh` (`stage_fabric_api`, moved out of boot-check), `loader_ran` moved to
`lib/server-log.sh`, `server-jars.sh` Fabric + Quilt client rows. `client-world-check --loader quilt|fabric
--loader-version <v> --probe <jar> <jar> <mc> [fabricapi]` (one installed-client route with NeoForge's).
`mclaunch.py`: ruling 4, and **two defects the first Quilt run found** (it said exit 2, nothing proven): it took the
installers' 0-byte `<id>.jar` placeholder as the game jar, and never downloaded the vanilla client (Fabric's and
Quilt's installers leave that to the launcher). Now a jar counts only if it matches `downloads.client`'s sha1, else it
is downloaded into the vanilla version dir, checked (gotchas.md 2026-10-29).

| proof | result |
|---|---|
| `:fabric:<n>:build` ×3 (probeJar), `:neoforge:<n>:build` ×3, `--no-parallel`, one task per invocation | exit 0 ×6 |
| suites | common `test`+`tagBoundTest` **1944 / 1940 / 1940** (ran fresh), fabric **51** ×3, neoforge **14** ×3; 0 failed |
| self-tests | client-world-check **51 / 0** (was 35); boot-check **85 / 0**; dev-server-smoke **55 / 0**; test_mclaunch **31** (was 21) |
| **real Quilt `0.30.1` client**, built jar + fabric-api + probe, new world | **26.1, 26.1.1, 26.1.2** (26.1.2 jar), **26.2, 26.3: exit 0 ×5** |
| **real Fabric `0.19.3` client** (the floor), same | **26.1, 26.1.1, 26.1.2, 26.2, 26.3: exit 0 ×5** (26.3: MixinExtras 0.5.5, the nested one, initialized) |
| real Fabric `0.19.5` client (26.3's pin) | 26.3 exit 0 |
| **Fabric `0.20.1`** (ruling 3, measurement, no pin change) | real client 26.3 exit 0; gate 3 26.3 exit 0, 0 ERROR |
| every client console above | the loader line names exactly the loader + version asked; 0 mixin failures; ERROR lines only the offline account's (user properties, Realms, profile key) |
| Fabric gate 3 26.3 (`0.19.5`, boot-check's fabric-api block moved) | exit 0, 0 ERROR |
| NeoForge after the move: gate 3 + probe 26.3 / real client 26.3 | exit 0, PASS 37 / exit 0 |
| Fabric gate 14 (dev tree) 26.3 | exit 0 |
| seen RED, each restored sha-identical | probe's mixin dropped from `mcmmo_probe.mixins.json`, probe rebuilt → real Fabric 26.3 client **exit 1**, *"FAIL: PROFILE: the player has a profile, but the join forward never reached mcMMO"*; probe jar rebuilt to sha `29338a2e…` · Fabric verdict ignoring the version → self-test 49 / 2, exactly the two mismatch cases · `library_path` back to `""` for a maven entry → test_mclaunch 4 red · `version_jar` taking any existing jar → the placeholder test red |

**Not covered, stated:** no server forward probe on Quilt or Fabric (gate 6, carpet, stays Fabric's server forwards).
NeoForge re-ran on 26.3 only (the move changed imports, no logic). Docs: README / wiki name no Quilt and no client
check, so no caveat to expire.

- [ ] **Open (F.3b):** `brew-smoke.sh` and `gameplay-smoke.sh` still hard-code Fabric installer `1.1.2`; read
      `fabric_installer_version` instead.

⬜ **NEXT:** owner review of M19. 85.F (Quilt) is then done except the dated beta row; the owner picks 85.H Forge or R-am.

### 85.H milestone 20 (the Forge plan) — rulings (session 47, 2026-10-29)

Measured first (2026-10-29, `promotions_slim.json` + `maven.minecraftforge.net`): `-recommended` 26.1.2 `64.1.5`,
26.2 `65.1.5`, 26.3 `66.1.0` (`66.1.2` is `-latest` only); 26.1 `62.0.9` and 26.1.1 `63.0.2` are `-latest` only, each a
different Forge major. ForgeGradle newest `7.0.40` (`../CTCL` pins the same).

1. **M19 accepted.** **85.F is done** except the dated Quilt dev beta row (`quilt_dev_loader_version`).
2. **Next section: 85.H Forge**, before R-am. R-am then lands once across all four loaders.
3. **The Forge 26.1.2-node jar declares 26.1 – 26.1.2**: compiled against `64.1.5`, floors `62.0.9` / `63.0.2` pinned
   from `-latest` with a dated row (the shape of NeoForge's beta ruling), and each one proven by gate 3 + a real client.
   If an older major can't load the jar: narrow the range and ask.
4. **The F.3b open row** (`brew-smoke.sh` / `gameplay-smoke.sh` hard-code Fabric installer `1.1.2`) **folds into 85.H's
   script pass.**
5. **M20 = the 85.H plan, measured, file by file, no code.** Pause for review after it.
6. **(asked mid-plan, after measuring) Hooks fire at Fabric API's exact point.** Where a Forge event fires somewhere
   other than Fabric API's target, a forge-branch mixin fires the seam there instead: the damage veto (before
   `isSleeping()` in `LivingEntity.hurtServer`), and both block-break hooks. Rejected: `LivingAttackEvent` +
   `BreakEvent` with the differences written down.
7. **(asked mid-plan) MixinExtras:** first nest `0.5.5` via JarJar and measure whether Forge picks it. If it doesn't, a
   forge-only `FishingWaitTimeMixin` copy without `@Redirect` goes on `forge_mixins_dropped.<node>`, with no re-ask.
   Fabric, Quilt and NeoForge stay untouched. Rejected: a rewrite in common.
8. **(asked mid-plan) Entity markers on Forge: `Entity.getPersistentData()`**, keys `mcmmo:bred_by` / `mcmmo:mob_origin`.
   Rejected: capabilities.
9. **(asked mid-plan) The server forward probe is SHARED:** `ProbeRun`'s loader-free body moves to common behind a small
   adapter, the way F.3b moved `ProbeRecorder`. NeoForge's probe re-runs to prove no change. Rejected: a Forge copy.

### 85.H — plan (session 47, milestone 20), written before any code

Tier 2 (a new loader). Models: `../Commitment` `50c840a` (`forge/build.gradle`, its Forge `mods.toml` + `pack.mcmeta`,
`gradle.properties` forge keys) and `../CTCL` `10765e8` (`CtclForge`, `CtclForgeClientSmoke`, `pins.gradle`'s one-jar
Forge range across 62 / 63 / 64). Read today, not recalled.

#### What was measured (2026-10-29), and what it decides

Sources: `maven.minecraftforge.net`: the `-sources`, `-universal` and `-userdev` jar of each build below, every one
SHA-1 checked against the maven's `.sha1` (session-47 scratchpad `forge-dl/`). Patched + recompiled Minecraft for every
pin was already in ForgeGradle's mavenizer cache (`~/.gradle/caches/minecraftforge/forgegradle/mavenizer/caches/forge/
net/minecraftforge/forge/<mc>-<build>/official/<mc>/recompiled.jar`, from ../Commitment's runs). The mixin audit ran
against those jars.

| | `26.1` | `26.1.1` | `26.1.2` | `26.2` | `26.3` |
|---|---|---|---|---|---|
| Forge pin (ruling 3) | `62.0.9` (`-latest`) | `63.0.2` (`-latest`) | `64.1.5` (rec.) | `65.1.5` (rec.) | `66.1.0` (rec.; `66.1.2` is `-latest`) |
| EventBus | 7.0.1 | 7.0.1 | 7.0.5 | 7.0.5 | 7.0.6 |
| **MixinExtras bundled (boot library)** | **0.5.3** | **0.5.3** | **0.5.4** | **0.5.4** | **0.5.4** |
| Mixin | 0.8.7 (SpongePowered) on all five | | | | |
| snakeyaml | none on any | | | | |
| data pack format | 101 | 101 | 101 | 107 | 121 |

1. **One 26.1.x jar is viable (ruling 3).** Comment-stripped hashes of every Forge class the port names
   (`PlayerInteractEvent`, `BlockEvent`, `LivingAttackEvent`, `LivingDeathEvent`, `ServerAboutToStart`/`Started`/
   `StoppingEvent`, `TickEvent`, `OnDatapackSyncEvent`, `PlayerEvent`, `RegisterCommandsEvent`, `IForgeEntity`) are
   **identical on 62.0.9, 63.0.2 and 64.1.5**, and so is every mixin-audit row below. The 26.1.2 node compiles against
   `64.1.5`. 65 and 66 change only things mcMMO doesn't call (`TickEvent` accessors, `PlayerEvent.BreakSpeed`'s
   position, `BlockEvent`'s tool-action imports), and each of those nodes compiles against its own pin anyway.
2. 🔴 **Every Forge build bundles an older MixinExtras**, which is the class of crash F.1 and G.2 hit on
   `FishingWaitTimeMixin`'s `@Redirect`: 0.5.3 killed NeoForge's 26.1 betas, and 0.5.4 killed 26.3 under Fabric
   0.19.3 (gotchas.md 2026-10-28 and 2026-10-29). On Forge it is a **boot-layer library** (`libraries` in the userdev
   config), not a JarJar entry, so nesting 0.5.5 may not replace it. Ruling 7 sets the order of fixes. The dev run on
   26.3 (H.1) is the first place it can show.
3. **Forge 26.x has no data attachments and no FakePlayer.** Entity markers use `getPersistentData()` (ruling 8),
   saved under `ForgeData` on all five builds. The probe brings its own fake player (ruling 9).
4. **ForgeGradle 7.0.40 has no jar-in-jar.** Forge's own `net.minecraftforge.jarjar` Gradle plugin `0.2.3` (no
   suffix, on the Plugin Portal: POM HTTP 200) nests snakeyaml and MixinExtras. If it can't run beside FG7 on Gradle 9,
   the fallback is a hand-built `META-INF/jarjar/metadata.json` + `META-INF/jars/`, pinned by `ForgeJarJarTest`.
5. **Forge reads mixin configs only from the jar manifest** (`MixinConfigs`) **and `--mixin.config` in dev**. A dev mod
   needs classes + resources in one directory, the run tasks register late (`tasks.matching`), ForgeGradle doesn't
   apply `java`, and Forge loads a mod's data only with a `pack.mcmeta` (all read from Commitment + CTCL).
6. **Mixin audit against each pin's patched jar** (`mixin-allow-audit.py --jar`), compared with vanilla:

| mixin | 26.1 / 26.1.1 / 26.1.2 (62 / 63 / 64) | 26.2 (65) | 26.3 (66) | vanilla |
|---|---|---|---|---|
| `BowShootMixin` (`clearBowForce`) | MISMATCH allow 4, computed 5 | same | same | OK |
| `PlayerEntityInteractMixin` (`endInteraction`) | MISMATCH 4 / 5 | same | same | OK |
| `ShearableInteractMixin` | **ZERO** (all four targets) | OK | OK | OK |
| `LavaFluidStoneFormationMixin` | MISSING, the known non-active-node blind spot (computed 9; vanilla 8) | same | OK | OK |
| `EntityTypeSpawnOriginMixin` | UNDER 1 of 2 | same | same | OK |
| `FishingWaitTimeMixin` | SLICE (baseline, as vanilla) | same | same | SLICE |

   NeoForge's four copies, audited on Forge's jars: Bow, PlayerEntityInteract and the Sheep / SnowGolem / Bogged shear
   copies bind; `NeoForgeMushroomCowShearMixin` is ZERO on 62 / 63 / 64; `NeoForgeLavaFluidStoneFormationMixin` is
   ZERO on 66; `NeoForgeBlockBreakMixin` is ZERO everywhere. So **Forge gets its own variant set**, taken from
   NeoForge's where it binds and re-targeted where it doesn't. 🔴 The UNDER row passes Mixin's contract but means one
   of two spawn paths lost its origin stamp on Forge. H.1 finds which path and either adds a variant or states it.
   The Lava count gets read with the 26.2 and 26.1.2 nodes made active (Stonecutter), as G.1 did.

**How each seam call maps** (Forge 26.x is EventBus 7: `<Event>.BUS.addListener`, a `Predicate` listener returns
`true` to cancel, and a cancelled event stops later listeners, which keeps Fabric's "first non-PASS wins"):

| `LoaderEvents` | Forge | parity notes |
|---|---|---|
| `onUseBlock` | `PlayerInteractEvent.RightClickBlock` | non-`PASS` → `setCancellationResult(r)`, return `true` |
| `onUseItem` | `RightClickItem` | same |
| `onAttackBlock` | `LeftClickBlock`, `Action.START` only | cancel path resends the block + block entity, as on NeoForge |
| `onUseEntity` | `EntityInteractSpecific`, fired in `Player.interactOn` with the local hit on **all five builds** | world hit = local + entity position, as NeoForge's. One forward, no `//? if` |
| `onBeforeBlockBreak` / `onAfterBlockBreak` | **mixin** `ForgeBlockBreakMixin` (ruling 6) | Forge moves `playerWillDestroy` into `onDestroyedByPlayer` and the removal into a private `removeBlock(pos, canHarvest)`. BEFORE: after `blockActionRestricted`, before anything is changed. AFTER: at `Block.destroy` in that helper (both the creative and the normal path call it). ⚠️ Forge damages the tool **before** the removal; Fabric does it after. Read per pin from bytecode in H.1, and stated |
| `onAllowDamage` | **mixin** `ForgeAllowDamageMixin` (ruling 6) | Fabric API's target: before `isSleeping()` in `LivingEntity.hurtServer`, so after Forge's own `LivingAttackEvent` at the head. `Player.hurtServer` reaches it through `super` |
| `onAfterDeath` | `LivingDeathEvent`, lowest priority, a monitor that skips a cancelled one | ⚠️ fires at the top of `die()`, before the loot, the same difference NeoForge has. Neither handler reads the loot |
| `onServerStarting` | `ServerAboutToStartEvent` | fires before `loadLevel` on both `DedicatedServer` and `IntegratedServer` (read from the patches) |
| `onServerStarted` / `onServerStopping` | `ServerStartedEvent` / `ServerStoppingEvent` | |
| `onEndServerTick` | `TickEvent.ServerTickEvent.Post` | |
| `onEndDataPackReload` | `OnDatapackSyncEvent`, `getPlayer() == null` | as NeoForge |
| `onPlayerJoin` / `onPlayerDisconnect` / `onAfterRespawn` | `PlayerEvent.PlayerLoggedIn` / `LoggedOut` / `PlayerRespawnEvent` (`isEndConquered`) | records on EventBus 7 |
| `onRegisterCommands` | `RegisterCommandsEvent` | |
| `EntityData` | `getPersistentData()`, keys `mcmmo:` + common's `BRED_BY_ID` / `MOB_ORIGIN_ID` (ruling 8) | UUID through `UUIDUtil`'s codec, origin as a string. A world moved between loaders still loses both markers (85.G ruling 4) |
| `LoaderServices` | `name()` = `Forge`, `configDir()` = `FMLPaths.CONFIGDIR.get()` | |

#### The plan, file by file

```
H.1 — the forge branch builds, boots its dev server and passes the smoke, on all three nodes          (M21)
  ~ settings.gradle          branch('forge') { versions '26.1.2', '26.2', '26.3' }.
  ~ stonecutter.gradle       id 'net.minecraftforge.gradle' version "${forgegradle_version}" apply false (7.0.40, Plugin
                             Portal, POM 200), + id 'net.minecraftforge.jarjar' version "${forge_jarjar_version}" (0.2.3).
  ~ gradle.properties        forgegradle_version, forge_jarjar_version; forge_version.<node> = 64.1.5 / 65.1.5 / 66.1.0;
                             forge_range.<node> (a Maven union, one interval per Minecraft line, floor = the build proven):
                               26.1.2 node: [62.0.9,63),[63.0.2,64),[64.1.5,65)   26.2: [65.1.5,66)   26.3: [66.1.0,67)
                             forge_pack_format.<node> = 101 / 107 / 121; forge_mixins_dropped.<node> (from H.1's audit).
                             Each dated; the 62.0.9 / 63.0.2 row says they are -latest only (ruling 3).
  + forge/build.gradle       ForgeGradle; `java` applied explicitly; common's sources + resources compiled in
                             (commonJava / commonResources, as neoforge); one output dir per source set; jarJar
                             snakeyaml (+ MixinExtras, ruling 7); jar manifest MixinConfigs = mcmmo.mixins.json,
                             mcmmo.client.mixins.json, mcmmo.forge.mixins.json; runs server (run/forge/<node>/server,
                             --nogui --port dev_server_port, standardInput = System.in, --mixin.config each) and client;
                             prepareDevServerRunDir (eula + empty server.properties, only if absent); processResources
                             expands mods.toml + pack.mcmeta and applies forge_mixins_dropped (refuses an unknown name).
  + forge/src/main/resources/META-INF/mods.toml   javafml, loaderVersion "[<lowest major>,)"; mod mcmmo; forge required
                             (forge_range); minecraft required, exact releases as a Maven union ([26.1],[26.1.1],[26.1.2]
                             / [26.2] / [26.3]); logoFile.
  + forge/src/main/resources/pack.mcmeta          min_format = max_format = forge_pack_format.<node>.
  + forge/src/main/resources/mcmmo.forge.mixins.json
  + forge/src/main/java/com/gmail/nossr50/forge/
      McMMOForge.java            @Mod("mcmmo"): Loader.install, then McMMOMod.init(new ForgeLoaderEvents()); the client
                                 class only behind FMLEnvironment.dist == CLIENT (Forge's @Mod has no dist).
      ForgeLoaderEvents.java     the table above.
      ForgeLoaderServices.java   name + FMLPaths.CONFIGDIR.
      ForgeEntityData.java       EntityData on getPersistentData().
      ForgeBlockBreaks.java      holds the two break handlers (NeoForgeBlockBreaks' shape).
      client/McMMOForgeClient.java  the scaffold log line Fabric's and NeoForge's have.
      mixin/ForgeBlockBreakMixin, ForgeAllowDamageMixin, + the variants H.1's audit requires (expected: Bow,
                                 PlayerEntityInteract, the shear set on the 26.1.2 node, possibly Lava and EntityType
                                 spawn origin). Each one a forge-only copy, as NeoForge's.
  + forge/src/test/…/ForgeMetadataTest      reads the BUILT mods.toml + pack.mcmeta of its node: minecraft range ==
                             supported_minecraft_versions exactly; Forge's maven-artifact VersionRange accepts each
                             declared release and REJECTS 26.4-snapshot-1 / 26.3.1-pre-1 / 26.3.1-rc-1 / 26.3.1 (per
                             node); forge floor == pin on the pin's line, and the 62.0.9 / 63.0.2 floors on the 26.1.2
                             node; loaderVersion accepts each declared build's major; pack format == the node's. Seen red
                             by planting a ~-range.
  + forge/src/test/…/ForgeMixinVariantsTest  every forge_mixins_dropped name has a forge copy and vice versa (the shape
                             of NeoForgeMixinVariantsTest).
  + forge/src/test/…/ForgeJarJarTest         the built jar nests snakeyaml (and MixinExtras if ruling 7's first step
                             holds) with metadata Forge's JarJar reads. Seen red by dropping one.
  ~ neoforge/src/test/…/EntityDataIdsTest    gains the forge source, so the three loaders' ids are common's constants.
  = common LoaderFreeTest    already refuses net.minecraftforge in common (re-checked in H.1).
  ~ scripts/dev-server-smoke.sh  resolve_loader forge -> :forge:<node>:runServer | run/forge/<node>/server |
                             "mcMMO \(Forge\) initializing"; the "not taught yet" refusal goes; --self-test gains the row.
  ~ scripts/mixin-allow-audit.py  nothing new expected (--jar / --root / --drop already exist); --check on the Forge jar.
  Proof: :common / :fabric / :neoforge / :forge build on every node (--no-parallel, one task per invocation); suites
         common + fabric + neoforge per class EQUAL to M19 (1944 / 1940 / 1940, 51 ×3, 14 ×3) + forge's new tests;
         mixin-allow-audit --check against each pin's patched jar with forge_mixins_dropped (5 jars, 3 nodes made
         active); dev-server-smoke --loader forge boot.txt exit 0 on every node, 0 ERROR, 0 mixin failures, and the
         MixinExtras version Forge actually loaded, read from the log; dev-server-smoke --loader fabric on 26.3 (shared
         files unchanged).

H.2 — the BUILT jar on real Forge servers, all five versions, + the shared forward probe              (M22)
  ~ scripts/lib/server-jars.sh   forge row: the build's installer from maven.minecraftforge.net, SHA-1 checked,
                             --installServer into run/real/forge/<mc>/<build>/server, launched by its args file.
  ~ scripts/boot-check.sh    --loader forge --loader-version <build> [--probe <jar>]: stage, boot, /mcstats, stop, the
                             same log_errors verdict, Forge's own loader line required (the 85.F lesson); self-test rows.
  ~ common/src/clientSmoke (or a new common probe set)  ProbeRun's loader-free body, behind a ProbeLoader adapter (fake
                             player, the few loader events it fires). neoforge/src/gametest shrinks to the adapter.
  + forge/src/gametest       mod mcmmo_gametest (never in mcMMO's jar): McMMOForgeForwardProbe, a minimal probe-only fake
                             ServerPlayer (with a connection that drops packets), the recorder mixin; probeJar task.
                             A second phase checks ruling 8: stamp both markers, save, restart the same world, read them.
  ~ scripts/brew-smoke.sh, scripts/gameplay-smoke.sh   read fabric_installer_version instead of "1.1.2" (ruling 4).
  Proof: gate 3 --loader forge exit 0 + probe PASS on 26.1 (62.0.9), 26.1.1 (63.0.2), 26.1.2, 26.2, 26.3, each with its
         line's jar; the persistence phase PASS; NeoForge gate 3 + probe on 26.3 (the move) exit 0 / PASS 37; boot-check
         self-test, brew-smoke + gameplay-smoke self-tests. 🔴 Ruling 7's MixinExtras question is answered here on
         62 / 63 / 66 at the latest.

H.3 — the real Forge client, all five versions                                                      (M23)
  + forge/src/gametest/…/McMMOForgeClientSmoke  common's ClientSmoke on ScreenEvent.Init.Post / Closing +
                             TickEvent.ClientTickEvent.Post (CTCL's shape), active only with -Dmcmmo.clientSmoke.
  ~ scripts/lib/server-jars.sh   forge client row: installer --installClient into a launcher dir; mclaunch.py launches it.
  ~ scripts/client-world-check.sh  --loader forge --loader-version <v> --probe <jar> <jar> <mc>: the installed-client route
                             NeoForge, Quilt and Fabric already share; exit 0 only on a fresh PASS; self-test rows.
  Proof: client-world-check --loader forge exit 0 on all five versions, with Forge's loader line, 0 mixin failures, and
         mcMMO's lang keys resolved in the client log (the mod pack carries the DATA format; resource format is
         84 / 88 / 97, so a skipped assets pack would show here); NeoForge real client on 26.3 (shared driver).
```

**Proof scope (M10's lean ruling):** build + suite + dev-server smoke on every node at each milestone; gates 3 and 14
where a milestone changes how the jar boots. No per-entry jar comparison: no Fabric or NeoForge source changes in H.1.

**What I am NOT doing in 85.H:** no R-am / settings screen (ruling 2: after 85.H), no jar merge across loaders (85.I), no
release, CI or push, no Forge `-latest` pin where a `-recommended` exists, no change to Fabric, Quilt or NeoForge
behaviour (the H.2 probe move is a pure move, proven by NeoForge's probe), no rewrite of any common mixin (ruling 7), no
cross-loader world migration, no carpet / gate 6 on Forge (the probe stands in, as on NeoForge).

**Risks:**
- 🔴 MixinExtras (point 2). Ruling 7 decides the fix; the dev run on 26.3 shows it first.
- 🔴 `net.minecraftforge.jarjar` 0.2.3 is a year old and may not apply beside FG7 on Gradle 9. Fallback in point 4.
- ⚠️ The UNDER row: a spawn path whose origin stamp is lost on Forge, unless H.1 finds a variant.
- ⚠️ Forge's mod pack declares the data format only; whether Forge loads the assets half on a different resource
  format is checked in H.3, not assumed.
- ⚠️ 62.0.9 / 63.0.2 are `-latest`, not `-recommended`: ruling 3 accepts them, each dated, with a row to move them if
  Forge ever promotes a build.

**Blast radius + rollback:**
- Every commit is local on `mc/26.x`, one per milestone at least, and each undoes with `git revert`. The new branch is
  new directories plus settings / stonecutter / gradle.properties lines.
- Run dirs are new paths under `run/forge/` and `run/real/forge/` (gitignored). Nothing under `run/fabric/`,
  `run/neoforge/` or `run/real/{fabric,quilt,neoforge}/` is touched. The only deletes are copies of the guarded patterns
  already in the repo: one named directory, asserted inside its root, refused otherwise.
- Installers go to `run/real/forge/<mc>/<build>/` and are checked against the maven's SHA-1 before use. A mismatch keeps
  nothing.
- Other agents share this machine: before any boot, check that the port (25580) is free and look at the `java`
  processes. Never kill one I didn't start.

### 85.H milestone 21 (H.1) — rulings (session 48, 2026-10-29)

1. **M20 accepted** ("continue with the project"). M21 = H.1 as planned; pause after it.
2. **Forge's tool damage before the removal: measure, then state it.** H.1 reads the order per pin from bytecode
   (`removeBlock` vs the tool's `mineBlock`). If confirmed, it is a stated Forge-only gap: on the swing that BREAKS the
   tool, `onBlockBroken` sees an empty main hand, so Tree Feller (`isAxe`) and the Giga Drill bonus do not fire on that
   last block. A test pins the order. Forge's own behaviour is not changed. Rejected: a pre-damage snapshot through the
   seam (changes every loader), a mixin reordering Forge's damage (changes every mod in a pack).
3. **The UNDER spawn-origin row:** find the lost path; a forge-only re-targeted variant **if a survival player can
   reach it**, otherwise a stated gap in TODO.md, no variant.
4. **Variant cap:** every variant the M20 plan names (block break, allow damage, Bow, PlayerEntityInteract, the shear
   set on the 26.1.2 node, Lava, spawn origin) goes in without a re-ask. **One outside that list = stop and ask.**

### 85.H milestone 21 (H.1) — RESULT (session 48, 2026-10-29)

The `forge` branch builds, tests and boots its dev server on all three nodes. Nothing pushed.

**Measured on the way, and what it decided** (javap of each pin's patched jar + the userdev patches, 2026-10-29):
- **Ruling 2's gap is real on every pin** (62, 63 by patch hash, 64, 65, 66): `destroyBlock` calls `ItemStack.mineBlock`
  before Forge's private `removeBlock(BlockPos, boolean)`, which calls `Block.destroy`. Stated in `ForgeBlockBreakMixin`'s
  javadoc; `ForgeBreakOrderTest` reads the patched class with `java.lang.classfile` and fails if Forge ever reorders.
- **Ruling 3: no spawn path is lost, so no variant.** Forge patches `EntityType` but not `create()`; ForgeGradle
  recompiles the class and javac folds `create()`'s two returns into ONE `areturn` (all five pins). The UNDER 1/2 row
  is that artifact. A RETURN injector still sees both paths.
- **Lava: no variant.** `spreadTo`'s target appears once on every pin (`setBlock` on 62-65, `setBlockAndUpdate` on 66),
  so common's `allow = 1` binds. The audit's MISSING row is a parser defect, open row below.
- **Shearing:** 62/63/64 turn off all four species' `mobInteract` shearing and shear in
  `ShearsItem.interactLivingEntity` (one `hurtAndBreak`); 65/66 shear in `mobInteract` again. So
  `ForgeShearsItemShearMixin` (all four species, MushroomCow included, unlike NeoForge's) is on the 26.1.2 node only,
  by a new `forge_variants_dropped.<node>` key (decisions.md).
- **Variants, all inside ruling 4's list:** `ForgeBlockBreakMixin` (BEFORE at `preventsBlockDrops`, AFTER at
  `Block.destroy` in `removeBlock`), `ForgeAllowDamageMixin` (at `isSleeping` in `hurtServer`), `ForgeBowShootMixin` and
  `ForgePlayerEntityInteractMixin` (allow 5: Forge's ArrowLoose and EntityInteractSpecific cancel exits),
  `ForgeShearsItemShearMixin`. Five; nothing outside the list.
- 🔑 **MixinExtras (ruling 7), first answer:** in the dev run Forge's own MixinExtras is a JarJar CANDIDATE
  (`JarJar Candidated for io.github.llamalad7:mixinextras-forge`), not a fixed boot library, so the nested 0.5.5 can
  compete in production. And Forge 66 dev on its bundled 0.5.4 applies mcMMO's `@Redirect` to `FishingHook` cleanly:
  measured with `-Dmixin.debug.export=true`, the exported `FishingHook.class` holds
  `redirect$…$mcmmo$masterAnglerWaitCountdown`. The Fabric 0.19.3 crash class does not occur here. Still open for H.2:
  production, and 62/63's 0.5.3.

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:forge:<n>:build` (one invocation each) | ✅ | ✅ | ✅ |
| forge suite (Metadata 6, JarJar 3, MixinVariants 7, BreakOrder 3) | ✅ 19/19 | ✅ 19/19 | ✅ 19/19 |
| built `mods.toml` forge / minecraft range | `[66.1.0,67)` / `[26.3]` | `[65.1.5,66)` / `[26.2]` | `[62.0.9,63),[63.0.2,64),[64.1.5,65)` / `[26.1],[26.1.1],[26.1.2]`, loaderVersion `[62,)` |
| `mixin-allow-audit.py --jar <pin's recompiled.jar> --check` (common + forge roots, forge drops) | ✅ exit 0 (66.1.0) | ✅ exit 0 (65.1.5) | ✅ exit 0 on 62.0.9, 63.0.2, 64.1.5 |
| `dev-server-smoke --loader forge boot.txt` | ✅ exit 0 | ✅ exit 0 | ✅ exit 0 |
| dev log: ERROR lines / mixin failures / MixinExtras / Forge | 0 / 0 / 0.5.4 / 66.1.0 | 0 / 0 / 0.5.4 / 65.1.5 | 0 / 0 / 0.5.4 / 64.1.5 |
| common `test` + `tagBoundTest`, `--rerun`, one task per invocation | ✅ 1931 + 13 = **1944** | ✅ 1932 + 8 = **1940** | ✅ **1940** |
| fabric `test` / neoforge `test` (`--rerun`) | ✅ 51 / 15 | ✅ 51 / 15 | ✅ 51 / 15 |
| `dev-server-smoke --loader fabric` (shared files changed) | ✅ exit 0 | — | — |
| `dev-server-smoke --self-test` | ✅ 58/0 (55 + 3 forge rows) | | |

Suites equal M19 everywhere. neoforge 14 → 15 is `EntityDataIdsTest.forgeKeysOnCommonsConstantsAndNoLiteral` (the Forge
keys are common's constants). Mutations, through `-P` overrides on `:forge:26.3:test` (no file touched), each red on the
right test: `forge_range.26.3=[66.1.0,)` → `forgeIsOneMajorPerMinecraftReleaseFlooredAtTheProvenBuild`;
`mixinextras_version=0.5.4` → `theNestedRangeRejectsEveryVersionForgeBundles`; `forge_variants_dropped.26.3=` (empty) →
`theDropListIsExactlyTheKeptVariantsOriginals` + `theBuiltManifestsLoadEachBehaviourExactlyOnce`. Clean rerun 19/19.

**Not proven by H.1, stated:** a console boot never loads `ServerPlayerGameMode` (no player), so the break hooks are
proven by the audit counts only until H.2's probe drives a fake player. Gates 3 and 14 on Forge are H.2 / H.3.

**Open rows out of H.1:**
- [x] ✅ **closed by M26 part C (session 60): a `/*/` lexer bug, fixed; `--check` x3 nodes + 8 `--jar` runs exit 0.** `mixin-allow-audit.py` reads `LavaFluidStoneFormationMixin` as MISSING (`allow=-`) on the 26.2 and 26.1.2 nodes,
      ACTIVE or not, on vanilla too: an annotation whose `target` sits in a `//? if` / `/* … */` switch loses its
      `allow = 1`. `--check` passes (MISSING doesn't fail), so the row is blind there. Measured by javap instead (1 site).
- [x] The F.3b row (`brew-smoke.sh` / `gameplay-smoke.sh` hard-code Fabric installer `1.1.2`) is H.2's script pass, per
      ruling 4 of M20. **Done in M22a**: both read `fabric_installer_version`.

### 85.H milestone 22 (H.2) — rulings (session 49, 2026-10-31)

1. **M21 accepted** ("continue with the project"). **H.2 is SPLIT**, the way F.3 was, with a pause after each half:
   - **M22a:** `ProbeRun` moves to common behind a loader adapter (a pure move: NeoForge's probe must read `PASS 37`
     unchanged), the Forge probe (`forge/src/gametest`, a probe-only fake `ServerPlayer`), `boot-check --loader forge`
     + the server installer row, gate 3 + probe PASS on 26.1 (62.0.9), 26.1.1 (63.0.2), 26.1.2, 26.2 and 26.3, and the
     brew-smoke / gameplay-smoke `fabric_installer_version` row. Ruling 7's MixinExtras question gets answered here.
   - **M22b:** ruling 8's persistence phase.
2. **Persistence = two boots on the same world.** Boot 1 stamps `mcmmo:bred_by` + `mcmmo:mob_origin` on an entity and
   stops. `boot-check` boots the same world again without clearing it (`-Dmcmmo.forwardProbe.phase=verify`, `--probe`
   runs only), and the probe finds the entity by UUID and reads both markers back. Rejected: one boot with a chunk
   unload / reload (it involves no restart).
3. **The persistence phase runs on NeoForge too**, because the probe is shared. NeoForge's attachments have never been
   proven across a restart. Its count rises from 37, and the new total gets recorded. Rejected: Forge only.

### 85.H milestone 22a (H.2, first half) — RESULT (session 49, 2026-10-31)

The BUILT Forge jar boots a real Forge server on all five versions, and the shared forward probe passes on each.
Nothing pushed.

**What changed:**
- **The probe is shared (ruling 9).** `ProbeRun` and the three probe mixins that target common classes (Archery,
  BlockUtils, HusbandryListener) moved to `common/src/clientSmoke` (`com.gmail.nossr50.clientsmoke.probe`). Their
  config `mcmmo_probe.mixins.json` comes from common through a new `commonClientSmokeResources` configuration. A
  loader hands `ProbeRun` a fake player (`ProbeRun.Loader`) and asks `cancelInteract` / `cancelArrow` from its own
  HIGHEST listeners. NeoForge keeps only the adapter (`FakePlayerFactory::get`) and its recorder mixin.
- **The Forge probe** (`forge/src/gametest`, `:forge:<node>:probeJar`, never in mcMMO's jar): `McMMOForgeForwardProbe`,
  `ProbePlayer` (a `ServerPlayer` on a channel-less `Connection` whose `send` overloads drop everything; Forge 26.x has
  no FakePlayer), and `McMMOForgeProbeMixin`. Both mixin configs are in the probe jar's manifest `MixinConfigs`.
  ⚠️ In a `ServerPlayer` subclass a bare `Connection` resolves to the inherited `WaypointTransmitter.Connection`
  (javac: "Connection is abstract"), so it is written qualified.
- **`boot-check --loader forge --loader-version <build> [--probe <jar>] <jar> <mc>`.** The Minecraft version is
  required and must be declared by a node. `server-jars.sh` gets a Forge row: the installer named by `<mc>-<build>` from
  `maven.minecraftforge.net` (SHA-1 checked), `--installServer`, launched by its `win_args.txt`. `forge_ran` reads
  Forge's own `Forge mod loading, version <b>, for MC <mc>` line (another build = exit 2). `mixinextras_loaded` prints
  the MixinExtras that initialised, on every loader.
- 🔴 **A real Forge defect, found by the probe:** `ForgeLoaderEvents.onAfterDeath` was an EventBus 7 **monitor**. A
  cancellable bus whose normal-listener list is empty installs a NO-OP invoker (`invalidateInvoker`, read in 7.0.1
  bytecode and 7.0.5 / 7.0.6 source), so a monitor that is the bus's only listener never runs. mcMMO's afterDeath
  (Hunter counters, Archery arrow returns) **never fired on Forge** unless another mod listened to `LivingDeathEvent`.
  First run on 66.1.0: 36 checks passed, `death: afterDeath fired` FAILED. Two diagnostic listeners made it pass, which
  pointed at the cause. Fixed to `Priority.LOWEST` returning `false`, NeoForge's shape (a cancelled death still never
  reaches it). The probe step is the test: red on the monitor, green on LOWEST (gotchas.md 2026-10-31).
- **brew-smoke / gameplay-smoke** read `fabric_installer_version` (the F.3b row), validated as a release. Each
  self-test fails on a literal comeback (both halves: no literal AND the one read is there; seen red by restoring
  `"1.1.2"`).
- 🔑 **Ruling 7, answered: Forge picks the nested MixinExtras 0.5.5** on every pin, 62 / 63 (which bundle 0.5.3)
  included. `FishingWaitTimeMixin`'s `@Redirect` applies (0 mixin failures, the probe's run is clean), so no forge-only
  copy is needed.

| proof (built jar + probe jar of the node) | 26.1 (62.0.9) | 26.1.1 (63.0.2) | 26.1.2 (64.1.5) | 26.2 (65.1.5) | 26.3 (66.1.0) |
|---|---|---|---|---|---|
| `boot-check --loader forge --probe` | ✅ exit 0 | ✅ exit 0 | ✅ exit 0 | ✅ exit 0 | ✅ exit 0 |
| Forge's own line / MixinExtras loaded | ✅ / 0.5.5 | ✅ / 0.5.5 | ✅ / 0.5.5 | ✅ / 0.5.5 | ✅ / 0.5.5 |
| ERROR lines / mixin failures | 0 / 0 | 0 / 0 | 0 / 0 | 0 / 0 | 0 / 0 |
| forward probe | PASS 37 | PASS 37 | PASS 37 | PASS 37 | PASS 37 |

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:fabric` / `:neoforge` / `:forge:<n>:build` (one invocation each) | ✅ | ✅ | ✅ |
| common `test` + `tagBoundTest` (`--rerun`) | ✅ 1931 + 13 = **1944** | ✅ 1932 + 8 = **1940** | ✅ **1940** |
| fabric / neoforge / forge `test` (`--rerun`) | ✅ 51 / 15 / 19 | ✅ 51 / 15 / 19 | ✅ 51 / 15 / 19 |
| NeoForge gate 3 + probe after the move (26.3.0.99) | ✅ exit 0, **PASS 37** (unchanged) | — | — |
| `dev-server-smoke --loader forge boot.txt` (ForgeLoaderEvents changed) | ✅ exit 0 | ✅ exit 0 | ✅ exit 0 |
| `dev-server-smoke --loader fabric boot.txt` (common/build.gradle changed) | ✅ exit 0 | — | — |
| `dev-server-smoke --self-test` | ✅ 58/0 | | |

Suites equal M21 everywhere: the move changed no test count, and LoaderFreeTest passes with `ProbeRun` and the
three mixins in common. Self-tests: `boot-check` **100/0** (85 + 15 Forge rows; the `forge_ran` rows seen red by
swapping its output order), `brew-smoke` 28/0, `gameplay-smoke` 23/0.

**Not proven by M22a, stated:** marker persistence across a restart (M22b), the real Forge client (H.3), and
join / disconnect / respawn on Forge (a fake player never logs in; H.3's client covers join).

### 85.H milestone 22b (H.2, second half) — rulings (session 50, 2026-10-31)

1. **M22a accepted** ("continue with the project"). M22b = ruling 8's persistence phase; pause after it.
2. **NeoForge on all five versions** too: 26.1 (`26.1.0.19-beta`), 26.1.1 (`26.1.1.15-beta`), 26.1.2, 26.2, 26.3.
   Rejected: 26.3 only (the betas' attachments would stay unproven).
3. **The verify boot runs the persistence read-back + the five lifecycle checks only**, into its own verdict file.
   Boot 1 keeps the 37 and gains the stamp checks. Rejected: the full 37 again (it proves nothing new).
4. **Every `--probe` run is two boots.** No flag. Rejected: an opt-in `--persist` (a gate that can be left off).
5. **Fabric / Quilt: an open row, not M22b.** Fabric's probe is client-only, so this gate cannot reach Fabric API's
   `createPersistent` attachments. Rejected: a Fabric server probe now (outside the H.2 plan).

### 85.H milestone 22b — plan (session 50), written before any code

```
~ common/src/clientSmoke/…/probe/ProbeRun.java
    + Phase (STAMP | VERIFY), read by each loader's adapter from -Dmcmmo.forwardProbe.phase (absent = STAMP; any
      other value = refuse: the verdict says FAIL "unknown phase", never a silent STAMP).
    + Step gains an optional `ready` test: the step is graded once ready is true or its timeout runs out (the VERIFY
      step waits for the entity sections to load). Every existing step keeps `ready = always`, so the 37 are unchanged.
    + STAMP adds one step, "persistStamp": two pigs at fixed UUIDs (MARKED, CONTROL) in the forceloaded chunks, no AI,
      no gravity, persistence-required. MARKED gets setBredBy(BREEDER) + setMobOrigin(SPAWNER's key) through
      Loader.entityData() (the seam mcMMO itself uses, so the loader's real storage is what is tested). Extras: the
      origin reads back; removeBredBy returns BREEDER (then it is set again); CONTROL reads null for both.
    + VERIFY runs one step, "persistVerify" (ready = both UUIDs resolve in the overworld, timeout 200 ticks): both pigs
      were loaded; MARKED's origin == SPAWNER's key; removeBredBy(MARKED) == BREEDER; CONTROL reads null for both
      (the converse: a reader returning a constant fails here). Then the lifecycle checks, as now.
~ neoforge/src/gametest/…/McMMOForwardProbe.java, forge/src/gametest/…/McMMOForgeForwardProbe.java
    pass the phase through. Nothing else.
~ scripts/boot-check.sh
    the launch → "Done (" → port / loader-line / never-booted classification moves into one function, run twice:
    boot 1 (world, logs, both verdict files cleared) as now; then, with --probe only, boot 2 on the SAME world
    (`-Dmcmmo.forwardProbe=forward-probe-verify.txt -Dmcmmo.forwardProbe.phase=verify`), clearing logs/ and its own
    verdict file but NEVER the world. Boot 1's log is kept as boot-1.log. Boot 1 is graded before boot 2 starts
    (boot 2 overwrites latest.log). Boot 2 is graded on: Done, 0 ERROR, 0 mixin failures, verify verdict PASS. A busy
    port on boot 2 is exit 2, as on boot 1.
    + boot_clear_paths <phase>: the paths each boot clears, a function so --self-test asserts it: boot 1's list holds
      the world, boot 2's holds logs + the verify verdict and NOT the world (seen red by adding the world to boot 2's).
Proof: :common / :neoforge / :forge build on every node (one task per invocation); suites equal M22a (1944 / 1940 / 1940,
       fabric 51, neoforge 15, forge 19 ×3); boot-check --self-test; gate 3 --loader forge --probe exit 0 on all five
       (62.0.9 / 63.0.2 / 64.1.5 / 65.1.5 / 66.1.0), --loader neoforge --probe exit 0 on all five, each boot-1 count
       and boot-2 count recorded. MUTATIONS, each on 26.3, a temporary edit then reverted (and the revert shown by
       `git diff` empty for that file): NeoForge attachments without `.serialize(...)` (the realistic defect: in
       memory, never saved) → boot 1 PASS, boot 2 FAIL on the read-back; Forge markers held in an in-memory map
       instead of getPersistentData() → the same.
```

**What I am NOT doing in M22b:** no Fabric / Quilt persistence (ruling 5), no change to `EntityData`, its NBT keys or
any loader's storage, no real mcMMO earning path through breeding or a spawner (the seam is called directly: the paths
that stamp are other gates'), no H.3 work.

**Blast radius + rollback:** one local commit on `mc/26.x`, `git revert` undoes it. boot-check's deletes stay
`clear_work` under `work_dir_ok`; boot 2 deletes LESS than boot 1, never more. The two mutations are edits of one
named file each, reverted with the Edit tool and proven by `git diff --stat` before the commit.

### 85.H milestone 22b (H.2, second half) — RESULT (session 50, 2026-10-31)

mcMMO's two entity markers (`mcmmo:bred_by`, `mcmmo:mob_origin`) survive a server restart on NeoForge and Forge, all
five versions each, proven on the BUILT jars. Nothing pushed.

**What changed:**
- `ProbeRun` has two phases (`-Dmcmmo.forwardProbe.phase`, absent = `stamp`, an unknown value = ABORTED + FAIL).
  STAMP = the 37 + `persistStamp` (4 checks): two pigs at fixed UUIDs made `NATURAL`, the marked one stamped through
  `Loader.entityData()` with a breeder and `SPAWNER`, both markers read back in the same boot, the control reads
  null. VERIFY = `persistVerify` (6 checks: both pigs loaded, both markers survived, the control still reads null) +
  the 5 lifecycle checks. `Step` gained a `ready` test (VERIFY waits for the entity sections to load).
- 🔑 The control pig needs `NATURAL`: the probe's old `COMMAND` maps to `PLAYER_PLACED`, which mcMMO's own spawn
  mixin stamps, so a `COMMAND` control could never read null (decisions.md 2026-10-31).
- `boot-check --probe` is always two boots (ruling 4). The launch moved into `boot_server <phase>`, run twice; what
  each boot clears is `boot_clear_paths` (boot 2 never the world); boot 2 starts only once boot 1's JVM has exited
  (`java.exit`, written by the pipeline's right-hand subshell: a live JVM still holds `session.lock`); boot 1's log
  is kept as `boot-1.log`; boot 1 is graded before boot 2 starts. The `clear_work` call-site guard follows the move:
  every `boot_server` call must also turn a 2 into `exit 2`.
- 🔴 **`:forge:<n>:jar` writes only `-slim.jar`.** The first Forge mutation run PASSED because it booted the old
  shipped jar; `assemble` builds the real one (gotchas.md 2026-10-31, AGENTS.md's boot-check row).

| `boot-check --probe` (built jar + probe jar of the node) | 26.1 | 26.1.1 | 26.1.2 | 26.2 | 26.3 |
|---|---|---|---|---|---|
| Forge build | 62.0.9 | 63.0.2 | 64.1.5 | 65.1.5 | 66.1.0 |
| Forge exit / boot 1 / boot 2 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 |
| NeoForge build | 26.1.0.19-beta | 26.1.1.15-beta | 26.1.2.124 | 26.2.0.93 | 26.3.0.99 |
| NeoForge exit / boot 1 / boot 2 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 | ✅ 0 / PASS 41 / PASS 11 |
| ERROR lines (both boots) / mixin failures / MixinExtras | 0 / 0 / 0.5.5, every cell | | | | |

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:fabric` / `:neoforge` / `:forge:<n>:build` + both `probeJar` (one invocation each, all 30 tasks exit 0) | ✅ | ✅ | ✅ |
| common `test` + `tagBoundTest` (`--rerun`) | ✅ 1931 + 13 = **1944** | ✅ 1932 + 8 = **1940** | ✅ **1940** |
| fabric / neoforge / forge `test` (`--rerun`) | ✅ 51 / 15 / 19 | ✅ 51 / 15 / 19 | ✅ 51 / 15 / 19 |
| `boot-check --self-test` | ✅ **111/0** (100 + 11 clear-path rows) | | |

**Mutations, each seen red, then reverted (`git diff` of the file empty before the commit):**
- Forge 26.3, `ForgeEntityData` keeping the markers in an in-memory map instead of `getPersistentData()`: exit 1,
  boot 1 PASS 41, boot 2 FAIL on exactly "origin survived" + "breeder survived" (both pigs loaded, controls clean).
- NeoForge 26.3, both attachments without `.serialize(...)`: exit 1, the same two checks, nothing else.
- `boot-check --self-test` with the world in boot 2's clear list: FAIL "boot 2 NEVER clears the world"; with boot 2's
  `(( rc == 2 )) && exit 2` removed: FAIL on the call-site guard (`boot_server 1 of 2`).

Suites equal M22a everywhere (no mcMMO source changed; `ProbeRun` is in the probe jars only), so no dev-server smoke
was re-run: the mod jars' code is M22a's.

**Not proven by M22b, stated:**
- [x] ✅ **closed by M26 part B (session 59): boot-check --probe Fabric x5 + Quilt x5.** **Fabric / Quilt marker persistence across a restart** (ruling 5): Fabric's probe is client-only, so this gate
      cannot reach Fabric API's `createPersistent` attachments. Open until a Fabric server-side probe exists.
- The markers through mcMMO's real stamping paths (breeding, a spawner) on NeoForge / Forge: the seam is called
  directly; those paths are other gates'. A world moved between loaders still loses both markers (85.G ruling 4).

### 85.H milestone 23 (H.3) — rulings (session 51, 2026-10-31)

1. **M22b accepted.** M23 = H.3 as planned (a real Forge client on all five versions), with ruling 2's change. Pause
   after it.
2. **The plan's "mcMMO's lang keys resolved" proof is replaced**, because it cannot be checked: measured, mcMMO ships
   no client assets except `assets/mcmmo/icon.png`, `mcmmo.client.mixins.json` lists no mixin, and the locale is read
   server-side from mcMMO's own files. The real risk is a loader silently skipping mcMMO's **data** pack (its 336
   milestone advancements, the #20 shape), which no gate asserts today. **The check goes in common's `ClientSmoke`**,
   so all four loaders get it. Proof: Forge ×5, plus Fabric, Quilt and NeoForge real clients on 26.3 (the shared
   driver changed). Rejected: a Forge-only check; dropping it with a stated gap.
3. **Forge's early-window timeout** (../CTCL, CI on Xvfb: `glfwCreateWindow` gets 10 s, then a non-daemon `y/n:`
   prompt keeps the dead JVM alive until the 15-minute kill): **no handling now.** If it shows here, stop and ask.
   The worst case is one timed-out run, which is exit 1 or 2, never a pass. Rejected: fail-fast exit 2; CTCL's one retry.

### 85.H milestone 23 (H.3) — plan (session 51), written before any code

```
~ common/src/clientSmoke/…/ClientSmoke.java
    checkSession (server thread) also checks mcMMO's data pack loaded: the advancement mcmmo:milestone/root exists,
    AND the number of mcmmo-namespace advancements loaded == the number of data/mcmmo/advancement/**.json files the
    server's resource manager lists (> 0). A skipped pack fails on root; one advancement refused at parse fails on the
    count. The PASS line names the count. Seen red by a mutation (a planted unparsable advancement in the built jar,
    or the expected count off by one), then reverted.
+ forge/src/gametest/…/probe/McMMOForgeClientSmoke.java
    common's ClientSmoke fed by ScreenEvent.Init.Post / ScreenEvent.Closing / TickEvent.ClientTickEvent.Post (../CTCL
    10765e8's shape, EventBus 7 `.BUS.addListener`), forward counts from ProbeRecorder. Called from
    McMMOForgeForwardProbe only when FMLEnvironment.dist == CLIENT (Forge's @Mod has no dist). Inactive without
    -Dmcmmo.clientSmoke, and says so in the log.
~ scripts/lib/server-jars.sh
    forge client row: loader_client_version forge <mc>-<build> = "<mc>-forge-<build>" (the id ../CTCL launches);
    loader_client forge runs the installer with --installClient <dir> (its spelling), SHA-1 checked like the server
    row. mclaunch.py already fetches the vanilla version JSON Forge's installer leaves out (CTCL trap 1); no change.
~ scripts/client-world-check.sh
    --loader forge --loader-version <build> --probe <probe jar> <jar> <mc>: <mc> required and declared by a node (as
    boot-check's forge row); run_installed forge; client_dir_ok gains run/real/forge/; launched_as_asked forge = Forge's
    own "Forge mod loading, version <build>, for MC <mc>" line (forge_ran, server-log.sh), naming exactly the build
    and Minecraft asked for, else exit 2. Self-test rows: verdicts (env on another build / another MC / no line, pass,
    fail), argument refusals, staging into a temp dir, the client id; the "unknown loader" row moves to another name.
Proof: :common / :fabric / :neoforge / :forge:<n>:build on every node (one task per invocation); suites equal M22b
       (1944 / 1940 / 1940, fabric 51, neoforge 15, forge 19 ×3); client-world-check --self-test; then real clients:
       --loader forge exit 0 on 26.1 (62.0.9), 26.1.1 (63.0.2), 26.1.2 (64.1.5), 26.2 (65.1.5), 26.3 (66.1.0), each
       with Forge's own line, 0 mixin failures, MixinExtras 0.5.5, and the advancement count in PASS; NeoForge
       (26.3.0.99), Quilt (0.30.1) and Fabric (0.19.3) real clients on 26.3 exit 0 (the shared ClientSmoke changed).
       Before every launch: the port and the running java processes are looked at; none I didn't start is touched.
```

**What I am NOT doing in M23:** no R-am / settings screen, no release, CI or push, no change to mcMMO's shipped code on
any loader (`ClientSmoke` and the Forge adapter are in the probe jars only), no early-window handling (ruling 3), no
re-run of Fabric / Quilt / NeoForge clients on the other four versions (ruling 2 names 26.3).

**Blast radius + rollback:** one local commit on `mc/26.x`, `git revert` undoes it. Client installs are new paths
under `run/real/forge/<mc>/<build>/client` (gitignored); the only deletes are `run_installed`'s existing `mods/*.jar`
and stale result file, inside `client_dir_ok`'s roots. The mutation is a temporary edit of one named file, reverted and
shown by `git diff` before the commit.

### 85.H milestone 23 (H.3) — RESULT (sessions 51–52, 2026-10-31 / 2026-11-02)

Gate 14 runs on a **real Forge client** on all five versions, proven on the BUILT jars, and common's `ClientSmoke` now
also asserts mcMMO's data pack loaded whole, on every loader. Nothing pushed.

**What changed:** the plan's files, plus:
- 🔴 **The Forge probe jar had no `pack.mcmeta`.** Forge calls that a mod-loading WARNING ("failed to load a valid
  ResourcePackInfo"); a server only logs it (M22a/b booted the same jar), but a client parks on Forge's warnings screen
  until someone clicks Proceed, and client ticks stop there, so the smoke cannot even time out. Session 51 read the
  stall as "ClientTickEvent.Post never fires"; first-call log lines showed both tick events DO arrive, a 100-tick
  heartbeat showed they stop after load, and a capture of the game window showed the screen (gotchas.md 2026-11-02).
  Fix: `forge/src/gametest/resources/pack.mcmeta` (`min/max_format` = `forge_pack_format`), expanded in
  `processGametestResources`, guarded by `ForgeMetadataTest.probePackFormatIsTheNodesDataFormat` (forge 19 → 20 tests).
  The probe only: mcMMO's jar already had one.
- 🔑 **`filesMatching` is not a task input.** The guard's mutation (pack.mcmeta un-listed) went red, but restoring the
  line left the stale unexpanded output in place. `processGametestResources` now declares the list (`expandedFiles`);
  measured: un-listed red, restored green. The other five resource tasks share the shape: open row below.
- The Forge adapter keeps its diagnostics (listeners registered, first Pre/Post tick, a 100-tick heartbeat naming the
  last screen opened and closed): a stalled run now says where it is.
- `client-world-check.sh`'s Forge usage line had lost its `\` + newline (the heredoc trap); restored.

| `client-world-check --loader forge` (built jar + probe jar of the node) | 26.1 | 26.1.1 | 26.1.2 | 26.2 | 26.3 |
|---|---|---|---|---|---|
| Forge build / node | 62.0.9 / 26.1.2 | 63.0.2 / 26.1.2 | 64.1.5 / 26.1.2 | 65.1.5 / 26.2 | 66.1.0 / 26.3 |
| exit / result | ✅ 0 / PASS | ✅ 0 / PASS | ✅ 0 / PASS | ✅ 0 / PASS | ✅ 0 / PASS |
| Forge's own line names the build + MC asked for | ✅ | ✅ | ✅ | ✅ | ✅ |
| advancements loaded / mixin failures / MixinExtras | 336 / 0 / 0.5.5 | 336 / 0 / 0.5.5 | 336 / 0 / 0.5.5 | 336 / 0 / 0.5.5 | 336 / 0 / 0.5.5 |

| the shared `ClientSmoke` changed, so (ruling 2), on 26.3 | exit / result | advancements / mixin failures / MixinExtras |
|---|---|---|
| NeoForge 26.3.0.99 (`--loader neoforge`) | ✅ 0 / PASS | 336 / 0 / 0.5.5 |
| Quilt Loader 0.30.1 (`--loader quilt`) | ✅ 0 / PASS | 336 / 0 / 0.5.5 |
| Fabric Loader 0.19.3 (`--loader fabric`) | ✅ 0 / PASS | 336 / 0 / 0.5.5 |

| proof | 26.3 | 26.2 | 26.1.2 |
|---|---|---|---|
| `:common` / `:fabric` / `:neoforge` / `:forge:<n>:build` (one invocation each, all 12 exit 0) | ✅ | ✅ | ✅ |
| common `test` + `tagBoundTest` (`--rerun`) | ✅ 1931 + 13 = **1944** | ✅ 1932 + 8 = **1940** | ✅ **1940** |
| fabric / neoforge / forge `test` (`--rerun`) | ✅ 51 / 15 / **20** | ✅ 51 / 15 / **20** | ✅ 51 / 15 / **20** |
| `client-world-check --self-test` | ✅ **68/0** | | |

**Mutations, each seen red, then reverted (`ClientSmoke.java` byte-identical to its backup; the planted jar was a copy
in the scratchpad):**
- The probe's `pack.mcmeta` removed: `probePackFormatIsTheNodesDataFormat` red (`NoSuchFileException`); not expanded:
  red on the assertion. (A declared single-file input failed Gradle's validation before the test ran: it is declared
  as the directory, so the TEST is what fails.)
- `ClientSmoke`, the expected count off by one: Forge 26.3 exit 1, `FAIL: SESSION: … loaded 336 of the 336 …`.
- `ClientSmoke`, a root id that does not exist (a skipped pack): exit 1, `FAIL: SESSION: mcMMO's data pack did not
  load: no mcmmo:milestone/root_m23_mutant (336 … listed, 336 loaded)`.
- 🔑 A copy of the built jar with one advancement that has no `criteria`: exit 1, but at **WORLD**, not SESSION. On
  26.x advancements load as a registry (`RegistryLoadTask`), so one parse error is fatal: "Failed to load datapacks,
  can't proceed with server load", which is #20's shape, and gate 14 catches it there. The data-pack check's count half
  therefore guards a loader that silently drops or filters files, not a refused parse.

⚠️ Three stalled runs (two before the fix, the planted-jar run) ended with a clean `Stopping!` after 1–3 minutes, before
any timeout: the window was closed from outside the harness. Each is exit 1, never a pass; noted in case it was not a
person.

**Open rows:**
- `filesMatching` lists undeclared as inputs in forge `processResources`, neoforge `processResources` +
  `processGametestResources`, fabric `processResources` + `processProbeResources`: un-listing a file keeps stale output
  until the task re-runs for another reason; a fresh checkout or `clean` build is unaffected. Fix = the `expandedFiles`
  line.
- NeoForge's probe jar has no `pack.mcmeta` either; its client showed no warnings screen (M14, and 26.3 here).

### 85.R-am milestone 24 — rulings (session 53, 2026-11-02)

1. **M23 accepted** ("continue"). **85.H is done.** Next section: **R-am** (M20 ruling 2: it lands once, on all four
   loaders).
2. **Quilt → `0.30.2`** on all five versions (full release; it provides `fabricloader 0.19.5`). `loader_floor.26.3` →
   `0.19.4`, FCAP 26.3.1's own floor. Re-prove Quilt x5 and Fabric at the new floor on 26.3, and re-measure whether
   0.30.2's dev mode runs mcMMO (if so, the `quilt_dev_loader_version` beta row closes). Rejected: pin FCAP `26.3.0`.
3. **`ConfigSessionTest` may be deleted, by name**, once its successor tests are written and seen red. The two
   `CoreSkillsCatalogueTest` cases that write through `ConfigSession` are rewritten through the spec, not deleted.
4. **Milestones:** M24 = this addendum (no code) · M25 = R-am.1 · M26 = R-am.2 · M27 = R-am.3. Pause after each.
5. **All four open rows fold into R-am:** the `filesMatching` inputs, NeoForge's probe `pack.mcmeta`, Fabric/Quilt
   marker persistence, the audit's Lava parser defect. Placement below.

### 85.R-am — plan addendum (session 53, milestone 24), measured, no code

M4's plan (above, `85.R-am — plan`) stands except where this says otherwise. Everything here was read today from
SHA-1-checked jars (Modrinth `sha1`, the Fuzs and Quilt mavens' `.sha1`) or the installed loaders under `run/real/`,
never recalled. Scratchpad of session 53: `fcap-dl/`, `fcap-maven/`, `quilt-dl/`, `apidiff/`.

#### What was measured (2026-11-02)

| FCAP (Modrinth, all `release`) | 26.1 / 26.1.1 / 26.1.2 | 26.2 | 26.3 |
|---|---|---|---|
| pin = newest release on the line | `26.1.5` | `26.2.1` | `26.3.1` |
| Fabric jar: `fabricloader` / `fabric-api` floor | `>=0.19.0` / `>=0.149.0` | `>=0.19.0` / `>=0.152.0` | 🔴 **`>=0.19.4`** / `>=0.160.6` |
| Forge jar: `forge` range | `[62.0.0,)` | `[65.0.0,)` | `[66.0.0,)` |
| NightConfig | Fabric nests core + toml 3.8.3 | 3.8.4 | 3.8.4. **The Forge jars nest nothing**: they use Forge's own |
| mod id / version | `forgeconfigapiport`, version = the pin, on every jar | | |

- 🔴 **The 26.3 conflict (ruling 2):** Quilt 0.30.1 `provides fabricloader 0.19.3` (its `quilt.mod.json`), so FCAP
  26.3.1 cannot load on it. **Quilt 0.30.2** (newest release on `meta.quiltmc.org`, after 85.F) provides `0.19.5`.
  FCAP `26.3.0` (`>=0.19.0`) was the rejected alternative. Our FAPI pins (0.155.2 / 0.158.0 / 0.161.0) clear every
  FCAP floor.
- **`common` compiles against `fuzs.forgeconfigapiport:forgeconfigapiport-common-neoforgeapi:<pin>`** (Fuzs' maven,
  `raw.githubusercontent.com/Fuzss/modresources/main/maven`, POM: NightConfig core + toml). Its classes are exactly
  `net.neoforged.neoforge.common.ModConfigSpec*` (14 + `TranslatableEnum`) and `net.neoforged.fml.config.IConfigSpec*`,
  the two packages the *Configs* rule allowlists, plus `fuzs.forgeconfigapiport.impl` (never imported by common).
  `ModConfig.Type` is **not** in it, so registration cannot live in common. That was already the plan.
- **One API everywhere.** `javap -public` of `ModConfigSpec`, its `Builder`, `ConfigValue`, `BooleanValue`,
  `IntValue`, `DoubleValue`, `RestartType`, `Range` and `IConfigSpec`: **byte-identical** across FCAP's common, Fabric
  and Forge jars on all three pins, and across native NeoForge on all five builds (26.1.0.19-beta, 26.1.1.15-beta,
  26.1.2.124, 26.2.0.93, 26.3.0.99). FCAP vs native differs in **one** method, `IConfigSpec.validateSpec(ModConfig)`,
  which mcMMO never calls. Every builder call the plan needs exists: `push`/`pop`, `comment`, `translation`,
  `worldRestart`, `define(String, boolean)`, both `defineInRange`, `build`, `isLoaded`, `set`, `save`.
- **Registration, per loader** (identical on every build of each loader that was read):

| loader | config | screen |
|---|---|---|
| Fabric / Quilt (FCAP 26.1.5 / 26.2.1 / 26.3.1) | `fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry.INSTANCE.register(String, ModConfig.Type, IConfigSpec, String)` | `…fabric.api.v5.client.ConfigScreenFactoryRegistry.INSTANCE.register(String, BiFunction<String, Screen, Screen>)` + `ConfigurationScreen(String, Screen)`; FCAP's own `modmenu` entrypoint hands it to ModMenu |
| NeoForge (5 builds) | `ModContainer.registerConfig(ModConfig.Type, IConfigSpec, String)` | `registerExtensionPoint(IConfigScreenFactory.class, …)`, `createScreen(ModContainer, Screen)` + `ConfigurationScreen(ModContainer, Screen)` |
| Forge (62.0.9 / 63.0.2 / 64.1.5 / 65.1.5 / 66.1.0) | `fuzs.forgeconfigapiport.forge.api.v5.NeoForgeConfigRegistry.INSTANCE.register(String, net.minecraftforge.fml.config.ModConfig.Type, IConfigSpec, String)` | `ModContainer.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, Supplier)`, factory `BiFunction<Minecraft, Screen, Screen>`. Public API **identical on all five builds**: session 30's "different blob on 26.1 and 26.3" is source text only |

- **Config Loading events:** FCAP Fabric has `ModConfigEvents.loading(modId)`; NeoForge has `ModConfigEvent.Loading`;
  **FCAP's Forge jar has no event class at all**, and whether a NeoForge-API spec on Forge fires Forge's
  `ModConfigEvent.Loading` is unknown. That decides design point B below.
- `ConfigurationScreen`'s own strings are `neoforge.configuration.uitext.*`, the same on native and FCAP. Per-value keys
  are built at run time, so mcMMO sets every key itself with `Builder.translation(...)` rather than relying on a
  derived default.
- mcMMO's code, re-read after 85.E's move: `ConfigLoader`'s only saves are still the four in its constructor (lines
  101 / 127 / 176 / 260); the catalogue is `com.gmail.nossr50.mc.client.settings.McMMOSettings.all()`; the Skills tab is
  built from the catalogue's categories (no separate row source). Fabric's wiring to remove: `fabric/…/client/modmenu/`
  (`ClothConfigScreenBuilder`, `McMMOModMenuIntegration`), the `modmenu` entrypoint and `cloth-config` in
  `fabric.mod.json`, `cloth_config_version.<node>`, ModMenu's `compileOnly`.

#### What changes in M4's plan

- **A. Compile source.** `common`: `compileOnly` (and `testImplementation`) on `forgeconfigapiport-common-neoforgeapi`
  at `fcap_version.<node>`, + NightConfig from its POM. `LoaderFreeTest`: allowlist exactly the two packages; a planted
  `fuzs.` import must fail it.
- **B. The seed runs loader-free, not in a Loading event.** `McMMOSettingsSpec.ensureSeeded()`: once per game session,
  only if `fresh` (recorded before registration) and `spec.isLoaded()`. It is called (1) by every loader's screen
  factory before the screen is built and (2) by `ConfigBootstrap.loadAll` before the overlay snapshot. Why: no seam
  method, and Forge's unknown event (above) stops mattering. 🔑 It also closes an edge M4 did not cover: a player who
  opens the screen at the title menu before any world sees their **YAML** values, not defaults. And their edits are not
  overwritten by a seed at world load, because the seed has already run. `SettingsSeedTest` gains exactly that case.
  Rejected: three Loading events (Forge's may not exist); seeding at world load only (the edge above).
- **C. Registration goes through the seam, in order, once.** `LoaderServices.registerCommonConfig(ModConfigSpec spec,
  String fileName)`, called by `McMMOMod.init` right after `fresh` is recorded. Each loader implements it with its row
  in the table. **Screens stay in each loader's client entrypoint.**
- **D. Sequence reordered (for review).** Registration lands on **all four loaders in R-am.1**, not one loader per
  milestone. Otherwise NeoForge and Forge would run between milestones with an overlay that never loaded (the plan's
  fail-safe path: ERROR + YAML values), and their 0-ERROR smokes would go red. The Fabric/Quilt screen and the
  removals also stay in R-am.1, because the Cloth screen writes YAML that the overlay now overrides. Its edits would
  silently do nothing. NeoForge and Forge have no in-game screen today, and they still have none until M26 / M27.
- **E. One file name on every loader.** `config/mcmmo/settings.toml` is proven on FCAP-Fabric in M25, on native
  NeoForge and FCAP-Forge as they register (also M25). If **any** refuses the sub-directory, **all** move to
  `config/mcmmo-common.toml` (one config, every loader). Nothing ships before 85.J, so no player sees a rename.
- **F. Pins + metadata.** `fcap_version.<node>` = `26.1.5` / `26.2.1` / `26.3.1`. `fabric.mod.json`: `depends
  forgeconfigapiport >=<pin>`, `fabricloader >=<loader_floor>` (26.3 → 0.19.4). Forge `mods.toml`: `forgeconfigapiport`
  mandatory, `[<pin>,)`. NeoForge declares nothing (native). Metadata tests assert each, and `QuiltFloorTest` re-pins
  the floor against 0.30.2's `provides`. `ReleaseOnlyPinsTest` already covers the new keys. Cloth goes; ModMenu stays
  `localRuntime` for dev clicks and as a `suggests`.
- **G. Every gate installs FCAP.** Dev runs (`runServer`, `runQuiltServer`, `runClientGameTest`, Forge's runs): Fuzs'
  maven, `localRuntime` / `runtimeOnly`. Real installs (`boot-check`, `client-world-check`, `brew-smoke`,
  `gameplay-smoke`): the Modrinth file for loader x pin, SHA-1 checked, staged into `mods/` from one table in
  `scripts/lib/`. **Control per loader:** the same run with FCAP left out must fail at load on mcMMO's own declared
  dependency, not later.

#### Milestones, file by file in outline (each one's detailed plan goes into TODO.md before its first edit)

```
M25 — R-am.1: the TOML on all four loaders + the Fabric/Quilt screen + the removals
  commit 1 (prep, open rows):  `expandedFiles` declared on fabric processResources + processProbeResources, neoforge
          processResources + processGametestResources, forge processResources (each: un-list red, restore green, as M23);
          NeoForge probe pack.mcmeta + its guard (Forge's shape).
  commit 2 (Quilt):  quilt_loader_version 0.30.2, loader_floor.26.3 0.19.4, QuiltFloorTest; gate 3 Quilt x5 + Fabric
          0.19.4 on 26.3; dev mode re-measured on 0.30.2.
  commits 3+ (R-am.1):  common McMMOSettingsSpec (+ ConfigSetting `id`, committed id list, translations), overlay,
          ensureSeeded; LoaderServices.registerCommonConfig on fabric / neoforge / forge; metadata + pins; gate plumbing
          (G); Fabric/Quilt screen via FCAP; the removals; successor tests seen red, then ConfigSessionTest deleted.
  Proof: build + suites, all loaders x 3 nodes; dev-server-smoke --loader fabric / quilt / neoforge / forge x3 with a
         settings commands file whose @expect flips with the TOML (both polarities); gate 3 x5 per loader with FCAP;
         the no-FCAP control red on Fabric, Quilt, Forge; gate 14 Fabric + Quilt x5 opening the FCAP screen (one section
         per category); YAML bytes unchanged across every run.
M26 — R-am.2: NeoForge's native screen + two tooling rows
  IConfigScreenFactory -> ConfigurationScreen (ensureSeeded first); gate 14 NeoForge x5 opens it.
  Fabric server forward probe (the shared ProbeRun behind a Fabric adapter, as H.2) -> boot-check --probe on Fabric x5
  and Quilt x5: the two-boot marker persistence (closes the M22b row).
  mixin-allow-audit: an injector `target` inside a `//? if` / `/* */` switch keeps its `allow` (closes the H.1 Lava row);
  self-test row planted from the Lava shape.
M27 — R-am.3: Forge's own McMMOSettingsScreen
  M4 point 5 (common client package, vanilla widgets, category list -> per-category screen, Done saves / Cancel
  discards); registered through ConfigScreenHandler.ConfigScreenFactory; gate 14 Forge x5 opens it, flips a boolean,
  saves, and asserts the TOML changed on disk and the YAML did not.
```

**Risks (new or changed):**
- ⚠️ `ModConfigSpec` outside a loader. The unit tests build and load a spec with no FCAP or NeoForge runtime. Whether
  it needs FCAP's `impl` services to load a config is measured in M25's first R-am commit, before the tests are written
  around it.
- ⚠️ FCAP-Forge runs on **Forge's** NightConfig. Gate 3 x5 on Forge proves it, or names the build that refuses.
- ⚠️ FCAP-Fabric on Quilt 0.30.2 is unproven anywhere; gate 3 + 14 Quilt x5.
- ⚠️ The `26.1.2` node's jar declares FCAP 26.1.5 for 26.1 / 26.1.1 too: proven on all three, as every gate does.

**NOT doing:** M4's list stands; plus no FCAP bundling on any loader, no NeoForge or Forge in-game screen before M26 /
M27, and no change to the 12 YAML files.

**Blast radius + rollback:** M4's stands (the TOML is a new file and the YAML is never written; `git revert` per commit;
the player's undo is deleting `settings.toml`). New: the Quilt pin move is one `gradle.properties` commit, reverted by
`git revert`. FCAP jars are staged only under gitignored `run/` dirs, each SHA-1 checked first.

### 85.R-am milestone 25 — rulings (session 54, 2026-11-02)

1. **M24 accepted**, design points **B** (loader-free `ensureSeeded`) and **D** (registration on all four loaders in
   R-am.1) included.
2. **M25 stays ONE milestone** as the addendum lists it (prep + Quilt + R-am.1), one pause at its end. Checkpoints go to
   `state.md` per commit.
3. The three stalled game windows of session 52 were closed **by the owner**. Not a harness defect.
4. **`ConfigSessionTest` is deleted by name** once its successors exist and were seen red (session 53 ruling 3 stands).
5. **`McMMOSettings.isLockedByVersion`, `unsupportedNotice` and `masterSwitchSkill` are deleted** with Cloth, and so
   are **two `CoreSkillsCatalogueTest` methods, by name**: `onlyAnUnfurnishableSkillRowIsLocked` and
   `aLockedRowDoesNotWriteAnything` (corrected count: two methods, not "three cases"; the second overrides session 53
   ruling 3's "rewritten", since no locked row exists to rewrite it against). `togglingARowOffActuallyDisablesTheSkill`
   is rewritten through the spec + overlay. `SkillAvailability`'s force-disable and its tests stay.
6. **Docs (C5): version-qualified now.** Each README / wiki passage about Mod Menu + Cloth says which jars it is for:
   from the 26.x release, Forge Config API Port + `config/mcmmo/settings.toml`; v1.5.2 and older, Mod Menu + Cloth.
   One wiki serves every band, and nothing is pushed before 85.J.
7. **Forge keeps a mitigation** for an FCAP-on-Forge Windows race (C4 below): mcMMO writes a correct settings.toml
   before registering on Forge. Open row: drop it once FCAP fixes the race. No upstream report unless the owner asks.

**Rulings 8-11 (owner, session 55, 2026-11-03), asked before the first edit:**

8. **Three stops, not one** (supersedes ruling 2's single pause): after C4, after C5, after C6 + the M25 proof.
9. **`writeCorrected` on a malformed or unwritable TOML: log + defer, then measure.** Found in session 55's review of
   the C4 diff: NightConfig's `load()` / `save()` throw unchecked (`ParsingException` / `WritingException`), so a bad
   settings.toml crashed Forge at mod construction with no mcMMO line, before FCAP's own recovery (its `ConfigTracker`
   backs the file up and recreates it) could run. Fix: catch, log ERROR with the path, return false, let the loader
   recover. C4's proof boots Forge 26.3 on a malformed file; if the Windows race crashes that boot, writeCorrected does
   the back-up + rewrite itself instead.
10. **`dev-server-smoke.sh`'s leaked JVM after a crashed boot is fixed in C6** (stop only the JVM the script started,
    log it, a self-test case). Until then: list java processes after every run, stop only my own.
11. **The fabric 26.2 fork-start failure (session 54 finding 4): a second sighting stops the proof** and is diagnosed
    (3-attempt budget) before C4 commits. Never commit red.

**Rulings 12-13 (owner, session 55), after ruling 9's measurement FALSIFIED its premise.** A malformed settings.toml
(`[general` + `= = 30`), dev server, 26.3: Fabric and NeoForge WARN "Failed to load config … Attempting to recreate",
rename it to `settings-1.toml.bak`, write defaults, boot (exit 0); **Forge refuses to start**: FCAP-on-Forge hands the
file to Forge's own `ConfigFileTypeHandler` → `ConfigLoadingException`, no backup, file untouched. Not the Windows race:
Forge has no recovery path at all. (FCAP's Fabric jar carries NeoForge's `ConfigTracker`; its Forge jar does not.)

12. **Forge: `writeCorrected` backs up + rewrites itself**, as the other three loaders do: rename to the next free
    `settings-N.toml.bak` (never over an existing file), verify, then write defaults; WARN with the backup path. A failed
    backup writes nothing (fail closed: Forge then refuses to start, naming the file).
13. **No re-seed of a recovered file**: it gets defaults, on every loader. The YAML may be stale; the WARN names the .bak.

**Rulings 14-17 (owner, session 56, 2026-11-03), asked before C5's first edit.** C4 accepted.

14. **`ConfigSessionTest`'s three catalogue cases move** into `McMMOSettingsTest` unchanged before the file is deleted
    (the firework row mirrors the deactivation key; no separate "off" row, #17.8; a row cannot mirror itself). Its four
    `ConfigSession` I/O cases go with the file: C3's settings tests are their successors.
15. **The screen is proven by gate 14 in C6**, not in C5. FCAP's `ConfigScreenFactoryRegistry` is write-only (`register`
    only, measured with `javap` on all three pins), so a C5 unit test would have to read FCAP's impl class. C5's commit
    and RESULT state that the screen has no test until C6.
16. **Install tables: prose now, tables in 85.J.** C5 version-qualifies the prose; the README / `wiki/Installation.md`
    tables stay v1.5.2 tables, labelled as such, and 85.J rebuilds them with the four-loader jars.
17. **`wiki/Configuration.md`: one `settings.toml` section + a line per YAML-file heading**, no per-key table.

**Rulings 18-21 (owner, session 57, 2026-11-03), asked before C6's first edit.** C5 accepted. Measured first: every
mcMMO command whose output shows a TOML key's effect needs a player, and the dev server has none; FCAP's
`ConfigScreenFactoryRegistryImpl` has a public `getConfigScreenFactories(Function)` (javap, identical on 26.1.5 / 26.2.1 /
26.3.1), the map FCAP's own `ModMenuApiImpl` hands ModMenu.

18. **The settings check is split by what can see it.** `dev-server-smoke`, 4 loaders x 3 nodes, both polarities: a
    pre-boot `@settings` line writes the TOML (the old file backed up and put back), and the overlay's "the TOML value
    is used" WARN is `@expect`ed in one polarity and `@reject`ed in the other. The behaviour is gate 14's: the real
    player's `/mcstats mining` in world 1 (enabled), the smoke sets the key through the spec and saves, and world 2
    answers "Mining is disabled.". One launch, both polarities.
19. **The screen is reached through FCAP's impl factory map** (`getConfigScreenFactories(identity)`), probe-only code; a
    failed cast or a missing `mcmmo` entry FAILS the run, never skips it.
20. **The no-FCAP control: one per jar**, each node's jar on its own version (26.1.2 / 26.2 / 26.3) on Fabric, Quilt,
    Forge: 9 boots.
21. **Gates 5 + 6 run once each on Fabric 26.3** in the M25 proof, after their `--self-test`.
22. **(asked mid-C6b) The `/mcstats <skill>` "is disabled" hint is fixed in C6b.** It told the player to re-enable the
    skill under `<Skill>.Enabled` in `coreskills.yml`, a key the TOML overrides since C3, so a dead key. It now names
    `skills.<skill>_enabled` in `config/mcmmo/settings.toml`, looked up from the catalogue, with a test that the key
    is one the spec defines. The version-gated branch is unchanged. Missed by C5's caveat pass: that pass grepped
    docs, and this text is in-game.

### 85.R-am milestone 25 — plan (session 54), written before the first edit

Commits in order, each green before the next (build + the suites it touches). ✅/⬜ per commit as it lands.

**✅ C1 — prep, the open rows (no R-am code).** RESULT below the list.
- `inputs.property 'expandedFiles', …` + `filesMatching(expanded)` on fabric `processResources` +
  `processProbeResources`, neoforge `processResources` + `processGametestResources`, forge `processResources` (forge
  `processGametestResources` has it since M23). Proof per task, as M23: un-list a file → its built copy is unexpanded
  (red), restore → expanded (green), with no `clean` between.
- NeoForge probe `pack.mcmeta` (gametest resources, expanded `packFormat`) + a guard in neoforge's metadata test of
  Forge's shape (`ForgeMetadataTest`), seen red with the file removed.
- **RESULT (C1):** the five tasks declare `expandedFiles`; mutation per task on 26.3 (list → `['no-such-file']`, no
  `clean`): built file unexpanded, restored → expanded, Gradle exit 0 on all 15 runs. (An empty list is not a usable
  mutation: Gradle refuses `filesMatching([])` at configuration.) `build` x3 nodes exit 0: fabric 51 / neoforge 15 /
  forge 20 per node, = M23. 🔑 **NeoForge `pack.mcmeta`: CLOSED BY MEASUREMENT, no file added.** NeoForge's **main**
  jar has never shipped one either, and M23's real NeoForge 26.3 client loaded "all 336 of mcMMO's advancements" from
  it: NeoForge synthesises a mod's pack metadata, Forge does not. A probe-only file would guard a failure NeoForge does
  not have, and a wrong `pack_format` in it would be a new way to break the probe.

**✅ C2 — Quilt 0.30.2.** `quilt_loader_version=0.30.2`, `loader_floor.26.3=0.19.4`; `QuiltFloorTest` re-pinned to
0.30.2's `provides`. Proof: fabric suite x3; `boot-check --loader quilt` x5 on 0.30.2; `boot-check --loader fabric
--loader-version 0.19.4` on 26.3. Dev mode: `quilt_dev_loader_version=0.30.2` measured with `dev-server-smoke --loader
quilt` on 26.3; if it runs mcMMO, the beta row closes and the key moves, else it stays with the date.
- **RESULT (C2):** `quilt_loader_version=0.30.2` (SHA-1 checked; its `quilt.mod.json` provides fabricloader `0.19.5`;
  `meta.quiltmc.org` lists it as the newest non-beta, 2026-11-02), `loader_floor.26.3=0.19.4`. `QuiltFloorTest` reads
  the provided version from the resolved jar, so it needed no re-pin: +1 planted case for R-am's shape. Fabric 26.3
  suite re-run: 51/0; fabric 26.2 + 26.1.2 `build` exit 0. Built 26.3 jar declares `fabricloader >=0.19.4`.
  `boot-check --loader quilt --loader-version 0.30.2`: **exit 0 on 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3** ("Quilt
  Loader 0.30.2" in each log). `boot-check` Fabric Loader **0.19.4** on 26.3: **exit 0**. 🔴 **Dev mode on 0.30.2:
  `dev-server-smoke --loader quilt --node 26.3` exit 1**, "Loading Minecraft 26.3 with Quilt Loader 0.30.2" and no
  mcMMO init line: the same silent non-run as 0.30.1, so `quilt_dev_loader_version` stays `0.31.0-beta.4` (comment
  dated). ⚠️ Stated: these runs were built from a working tree that also held C3's first lines (common's `compileOnly`
  FCAP dep + Fuzs' repo, referenced by no source yet), which ship nothing; the C2 commit leaves them out.

**✅ C3 — the model, in `common`, no loader wiring yet.** RESULT below C3's list.
- First, the measurement the addendum's risk asks for: a throwaway test builds a 2-key `ModConfigSpec`, loads it from
  a NightConfig `CommentedFileConfig` (`spec.acceptConfig`) with no FCAP `impl` on the classpath, reads, sets, saves.
  Its answer decides how the tests below load a spec; recorded in `gotchas.md` either way. Then the throwaway goes.
- `ConfigSetting` gains `id` (`[a-z0-9_]+`, unique). Hand rows get literal ids; generated rows derive from the enum
  (`<skill>_enabled`, `<skill>_xp_bar`, `xp_multiplier_<skill>`, `level_cap_<skill>`, `cooldown_<ability>`), all
  lower-case. Each category gets a stable section id (`general`, `skills`, `experience`, `xp_multipliers`, `abilities`,
  `level_caps`, `anti_cheat`, `effects`). Committed list: `common/src/test/resources/settings-ids.txt`
  (`<section>.<id>` per line).
- `McMMOSettingsSpec` (`mc.client.settings`… → **`com.gmail.nossr50.config.settings`**, because the server reads it):
  builds the spec (push section → `comment(tooltip)` → `translation("mcmmo.configuration.<id>")` → `worldRestart()` →
  `define` / `defineInRange`), `fileName()` = `mcmmo/settings.toml`, `snapshot()` → `SettingsOverlay`,
  `ensureSeeded(Path dataFolder)`, `markFresh(boolean)`.
- `SettingsOverlay` (immutable `Map<file, Map<path, Object>>`, mirrors expanded). ⚠️ **Deviation from M4 point 2**,
  stated: it reaches `ConfigLoader` through a static installed by `ConfigBootstrap.loadAll` in `try/finally`, not a
  constructor parameter, so 12 subclass constructors keep their signatures. `ConfigLoader`'s constructor applies
  `SettingsOverlay.forFile(fileName)` as its **last** statement (comment says why); not installed (unit tests, any
  caller outside `loadAll`) = no overlay and no log; installed but empty = ERROR once + YAML values.
- Logging as M4 point 2 (INFO once per session per moved key; WARN per load where YAML ≠ TOML).
- `en_us.json` (new, `assets/mcmmo/lang/`): `mcmmo.configuration.<id>`, `.tooltip`, and one key per section.
- Tests, each seen red first: `SettingsSpecMatchesCatalogueTest`, `SettingsIdStabilityTest`, `SettingsOverlayTest`
  (incl. YAML bytes unchanged, empty snapshot → ERROR + nothing changed), `SettingsSeedTest` (incl. non-fresh TOML
  bytes unchanged, out-of-range / mistyped YAML → default + WARN, **title-menu case**: a seed before any world, then
  an edit, then `loadAll` → the edit survives), `NoRetuneTargetsMovedKeyTest`, `SettingsTranslationsTest`.
  `LoaderFreeTest`: allowlist exactly `net.neoforged.neoforge.common` + `net.neoforged.fml.config`; a planted
  `fuzs.` import fails it.
- Build: `fcap_version.<node>` (26.1.5 / 26.2.1 / 26.3.1) in `gradle.properties`; common `compileOnly` +
  `testImplementation` on `fuzs.forgeconfigapiport:forgeconfigapiport-common-neoforgeapi` from Fuzs' maven
  (`includeGroup 'fuzs.forgeconfigapiport'`), NightConfig per its POM.
- **RESULT (C3):** measured first: a `ModConfigSpec` builds, `correct`s, loads through `acceptConfig(ILoadedConfig)`, reads,
  sets and saves in a plain test JVM, no FCAP service (gotchas.md). 🔴 FCAP's Gradle `.module` gives its runtime variant
  NO dependencies, so common's tests name NightConfig (`nightconfig_version.<node>`, from each pin's `.module`).
  183 keys (`settings-ids.txt`), 8 sections; `en_us.json` generated by `SettingsTranslationsTest`.
  **Four findings, each now pinned by a test:** (1) 🔴 the seed runs before the YAML loaders retune, so it would have
  copied the Stealth sneak baseline's OLD default (retune v1, GitHub #6) into every upgrader's TOML for good: the seed
  now applies a pending retune to the value it copies; `NoRetuneTargetsMovedKeyTest` names that one retune as predating
  the TOML and fails on any new one. (2) `ConfigValue.get()` on a `worldRestart()` value is a CACHE: a set after a read
  kept reading the old value; `value()` uses `getRaw()`. (3) The spec CLAMPS an out-of-range TOML number to its bound
  (mistyped → default); the test asserts the clamp, which is what proves the range. (4) `LoaderFreeTest` cut a reported
  line from the match start, which `\s*` can put on an earlier blank line: an EMPTY line slipped past the new artifact
  allowlist (first full run red on all 3 nodes, "expected [] but was []"); cut from the configuration word now, planted
  case added, mutation back → 2 red. Deviation from the plan, stated: Fuzs' repo is in `gradle/node-keys.gradle`, not
  node-shared (forge does not apply node-shared; Forge's compile failed to resolve FCAP on the first run). fabric +
  forge `compileOnly` FCAP land here so every loader compiles common's new sources.
  Mutations, settings tests on 26.3, **11/11 red**: overlay never applied; unloaded spec snapshots; seed ignores
  `fresh`; seed every call; no range check; retune ignored; mirrors dropped; cached `get()`; overlay before the
  constructor's saves; a section renamed; a range widened.
  `build` per node, one invocation each, exit 0: common **1967 / 1963 / 1963** (26.3 / 26.2 / 26.1.2; M23 1944 / 1940 /
  1940, +22 settings tests, +1 LoaderFreeTest), fabric 51, neoforge 15, forge 20 on each node, 0 failed / 0 skipped.

**✅ C4 — registration + metadata, all four loaders.** RESULT (session 55) below the session-54 STATUS.
- `LoaderServices.registerCommonConfig(ModConfigSpec, String fileName)`; `McMMOMod.init` records `fresh` (file absent)
  then registers, once, before any listener. Fabric/Quilt: FCAP `ConfigRegistry`; NeoForge: the `ModContainer` the
  mod constructor receives; Forge: FCAP `NeoForgeConfigRegistry`.
- Dev classpaths get FCAP for their loader (`localRuntime` / `runtimeOnly`, Fuzs' maven); Forge's jar for Forge, the
  Fabric jar for Fabric + `runQuiltServer`.
- Metadata: `fabric.mod.json` depends `forgeconfigapiport >=${fcapVersion}`, Cloth's `suggests` goes, ModMenu's stays;
  Forge `mods.toml` mandatory dependency `[<pin>,)`; NeoForge none. Metadata tests per loader assert it.
- `RegistrationOrderTest` (or its loader-side peer) pins: registration happens once, after `fresh`, before listeners.
- **STATUS (C4, session 54 end): code written, NOT committed, full proof NOT run.** Written: `LoaderServices.
  registerCommonConfig`; `McMMOSettingsSpec.register` (reads `fresh` BEFORE the loader creates the file) +
  `writeCorrected`; `McMMOMod.init` registers first; Fabric (FCAP `ConfigRegistry`), NeoForge (`ModContainer`,
  constructor-injected), Forge (FCAP `NeoForgeConfigRegistry` after `writeCorrected`); FCAP `localRuntime` +
  `testRuntimeOnly` (fabric), `runtimeOnly` (forge); `forgeconfigapiport` required in fabric.mod.json + mods.toml;
  `FcapDependencyTest`, `ForgeMetadataTest` +1, `SettingsRegistrationTest` (3), `RegistrationOrderTest` pins one
  registration; `TestLoader.useConfigDir/clearConfigDir`. Mutations red: fresh read after register; init skips
  register; fabric depends dropped; forge not mandatory; writeCorrected never/always writes (the "never" mutation first
  SURVIVED: the test read back through a fixture that corrects files; now reads raw).
  Measured so far: loader suites x3 green (fabric 52, neoforge 15, forge 21) BEFORE writeCorrected; dev-server-smoke
  26.3 fabric / quilt / neoforge exit 0 with `config/mcmmo/settings.toml` created (design point E holds: no loader
  refused the sub-directory); forge 26.3 with writeCorrected (experiment form) 3/3 fresh boots exit 0, seed 183/183.
  **Findings:** 🔴 (1) FML 12 (NeoForge 26.3) renamed `ModConfig.Type.COMMON` → `LOCAL` (same semantics per its
  javadoc); FML 11 (26.1.x, 26.2) keeps `COMMON` → Stonecutter switch in NeoForgeLoaderServices. M24 compared
  `ModConfigSpec` but never `ModConfig.Type`. 🔴 (2) FCAP 26.3.1 + Forge 66.1.0 on Windows: a new or incomplete
  settings.toml crashes the first server start (atomic replace → AccessDeniedException), 2/2 clean, any file name;
  the crashed JVM HANGS. Mitigation = ruling 7. (3) `dev-server-smoke.sh` returns after a crashed boot but leaves the
  server JVM alive (it confounded one experiment): open row. (4) fabric 26.2 suite: one test fork failed to start once
  (Fabric Loader init), 43/52 ran; not reproduced in 2 re-runs (52/52). Hypothesis only: parallel forks booting FCAP.
  **NEXT (session 55):** run `/tmp/c4proof.sh`'s steps (scratchpad `c4-wip.patch` holds the whole uncommitted diff):
  build every branch x3, then fresh-TOML dev smokes forge x3 + neoforge 26.2 / 26.1.2 (+ fabric/quilt x3); record
  RESULT; commit C4. Then C5 (screen: scratchpad `McMMOClient.c5.java`; removals; docs ruling 6), C6 (`scripts/lib/
  fcap.sh` is written + self-test 13/13 + 6 SHA-1s verified by real download, untracked; wire into the gates).
- **RESULT (C4, session 55, 2026-11-03).** The tree was first checked byte-equal to session 54's saved `c4-wip.patch`.
  Session 55's review found `writeCorrected` threw NightConfig's unchecked `ParsingException` / `WritingException`, so a
  malformed settings.toml crashed Forge at mod construction with no mcMMO line (rulings 9, 12, 13 above). Fixed:
  `writeCorrected` copies a malformed file to the next free `settings-N.toml.bak` (no `REPLACE_EXISTING`, deletes
  nothing, unlike the loaders' rotation), checks the copy with `Files.mismatch`, then writes defaults; a failed or
  unequal copy writes nothing (a `BackupCopier` seam lets the test fail it). `config.clear()` after the failed load was
  tried and REMOVED: a failed load keeps nothing on NightConfig 3.7.4 (Forge's), 3.8.3 and 3.8.4, measured with jshell,
  and the mutation that dropped it survived, so it guarded nothing. `SettingsRegistrationTest` 3 → 5 cases.
  Mutations on 26.3 (runner refuses a non-green baseline and deletes stale XML first), **4/4 red on the right test**:
  backup always `-1` with replace; backup never verified; failed backup still overwrites; old leave-to-the-loader.
  `build` per node, one invocation each, exit 0: common **1972 / 1968 / 1968** (26.3 / 26.2 / 26.1.2; C3 1967 / 1963 /
  1963: +5 registration), fabric **52**, neoforge **15**, forge **21** on every node, 0 failed / 0 skipped; finding (4)
  did not recur (fabric 52/52 x6 runs this session). Dev smokes, `scripts/checks/boot.txt`, settings.toml deleted first,
  **exit 0 on all 12**: forge / neoforge / fabric / quilt x 26.3 / 26.2 / 26.1.2, each `Done (`, "seeded 183 of 183",
  0 AccessDenied, YAML sha256 unchanged, no java process left alive (forge x3 re-run on the final code, exit 0 x3).
  **Malformed TOML** (`[general` + `= = 30`): Forge x3 exit 0 on the final code, WARN naming `settings-1.toml.bak`,
  the backup = the planted bytes, new file 240 keyed lines (= the Fabric / NeoForge recreations); before the fix Forge
  26.3 exit 1 "Failed to start the minecraft server". Fabric 26.3 + NeoForge 26.3: the loader's own recovery, exit 0.
  🔑 A recovered file gets defaults ("seeded" absent), per ruling 13.
  Deviation, stated: Cloth's `suggests` entry stays in C4 and goes in C5 with the Cloth screen it suggests for (C4's
  tree still ships that screen through the `modmenu` entrypoint).

**✅ C5 — the Fabric/Quilt screen + the removals.** RESULT below C5's list.
- Client entrypoint: `ConfigScreenFactoryRegistry.INSTANCE.register("mcmmo", (id, parent) -> { ensureSeeded; return
  new ConfigurationScreen(id, parent); })`.
- Removed: `ClothConfigScreenBuilder`, `McMMOModMenuIntegration`, `McMMOInfoScreen` (+ its open-path seam if it has
  one), `ConfigDocument`, `ConfigSession`, the `modmenu` entrypoint, `cloth_config_version.*`, ModMenu `compileOnly`,
  the lock helpers (ruling 5). Successors seen red, then **`ConfigSessionTest` deleted by name**; the two
  `CoreSkillsCatalogueTest` write cases rewritten through the spec. `ReleaseOnlyPinsTest` / `BandLoomRemapPostureTest`
  follow the keys.
- Caveat-expiry pass: grep README + `wiki/` for Cloth / ModMenu / "config screen" / hand-edit wording.
- **RESULT (C5, session 56, 2026-11-03).** `McMMOClient` registers `ConfigurationScreen` for `mcmmo` with FCAP's
  `ConfigScreenFactoryRegistry`, seeding first (session 54's saved edit, unchanged). FCAP's own `modmenu` entrypoint
  (`ModMenuApiImpl`, present in all three Fabric pins) is the ModMenu button, so mcMMO has no ModMenu code. Removed, by
  name (`git rm`, HEAD 80a63ea44 held every byte): `ClothConfigScreenBuilder`, `McMMOModMenuIntegration`,
  `McMMOInfoScreen` (no separate seam: its folder-open was inline), `ConfigDocument`, `ConfigSession`,
  `ConfigSessionTest`; the `modmenu` entrypoint; Cloth's `suggests`; Cloth's maven, deps and `cloth_config_version.*`;
  ModMenu `compileOnly` (its `localRuntime` stays, so a dev client shows the button); the lock helpers + the two
  `CoreSkillsCatalogueTest` methods (ruling 5). `togglingARowOffActuallyDisablesTheSkill` rewritten: spec set + save →
  a NEW spec loaded from the file → overlay → `CoreSkillsConfig`. Ruling 14's three cases moved to `McMMOSettingsTest`.
  New `FabricEntrypointsTest` (2): every entrypoint class named in the built fabric.mod.json exists (floor: >= 2 read),
  no `modmenu` entrypoint, no `cloth-config` anywhere, ModMenu still suggested. `ReleaseOnlyPinsTest` needed no change
  (`modmenu_version` stays; its Cloth line is a planted comment); `BandLoomRemapPostureTest`'s javadoc dated (Cloth was
  its incidental catch).
  Mutations on 26.3, **4/4 red on the named test**, files restored byte-equal, both classes green after: the toggle
  test with no TOML save; the overlay never setting a value (production); fabric.mod.json naming the deleted ModMenu
  class; Cloth's `suggests` back. 🔴 The first run scored two as SURVIVED with Gradle exit 1: JUnit names a `@TempDir`
  test `togglingARowOffActuallyDisablesTheSkill(Path)` and the scorer's regex allowed only `()`, so the testcase was
  never found and "absent" scored as "passed". Fixed: any parameter list, and a missing testcase now stops the run.
  `build` per node, one invocation each, exit 0: common **1966 / 1962 / 1962** (26.3 / 26.2 / 26.1.2; C4 1972 / 1968 /
  1968: −7 ConfigSessionTest, −2 lock cases, +3 moved), fabric **54** (+2), neoforge **15**, forge **21** on every
  node, 0 failed / 0 skipped. 26.2 and 26.1.2 ran after the docs edit, so their doc guards read the new pages.
  Docs (rulings 6, 16, 17): README, wiki Optional-Integrations / Configuration / Installation / Home / Super-Abilities /
  XP-and-Levelling. A `settings.toml (26.x jars)` section in Configuration.md; a 26.x line on every config-file row and
  every recipe whose key moved (skill switch, global multiplier, RetroMode, sneak-to-arm, off-hand rule, the four pet
  combat knobs, level caps, milestones, XP bars, the anti-cheat gates); FCAP named as required from the 26.x release;
  both install tables labelled as the v1.5.2 jars (85.J rebuilds them). Every remaining Cloth mention is inside a
  v1.5.2-qualified passage.
  🔴 **Stated gap (ruling 15): the screen itself has no test until C6's gate 14**; FCAP's registry is write-only.
  ⚠️ **M26 / M27 must update** the docs line "On NeoForge and Forge there is no in-game screen yet" (README +
  Optional-Integrations) when their screens land.

**⬜ C6 — gate plumbing (addendum G) + the proof run.**
- `scripts/lib/fcap.sh` (or the existing staging lib): one table loader x pin → Modrinth URL + SHA-1, staged into the
  run's `mods/` by `boot-check`, `client-world-check`, `brew-smoke`, `gameplay-smoke`; `--self-test` rows for a SHA
  mismatch and a missing row. Control flag (`--no-fcap`) runs the same boot without it.
- `scripts/checks/settings*.txt`: a commands file whose `@expect` flips with the TOML (a skill master switch off →
  its `/mcstats` line absent), run with the TOML set both ways.
- Gate 14 (Fabric + Quilt probe): `ClientSmoke` opens `ConfigurationScreen` for `mcmmo` and asserts one section per
  catalogue category; NeoForge/Forge clients assert only that the spec is loaded (screens are M26 / M27).

**C6 — the detail (session 57), written before the first edit; rulings 18-21 above.** Two commits, then the proof,
then the stop (ruling 8).

*C6a — scripts (no Java).*
- `scripts/lib/fcap.sh` (written in session 54, untracked): committed. The control stays the env var it was written
  with, `MCMMO_NO_FCAP=1`, not a `--no-fcap` flag (deviation, stated): every gate sources the lib, so one name covers
  all four without four argument parsers. Pin = `fcap_version` of the node that ships the run's Minecraft
  (`node_for_minecraft`), the same lookup fabric-api uses.
- `boot-check.sh`: `stage_fcap` after fabric-api, for fabric / quilt / forge. **Control verdict:** with
  `MCMMO_NO_FCAP=1`, exit 0 only if the server never reached `Done (` AND the log has the loader's missing-dependency
  line naming both `forgeconfigapiport` and `mcmmo`; a boot, or a failure for any other reason, is exit 1. The three
  loaders' line shapes are measured on the first control boot of each, then written into a function with self-test
  cases (a planted line per loader, a `Done (` log, an unrelated crash).
- `client-world-check.sh` (`run_installed`), `brew-smoke.sh`, `gameplay-smoke.sh`: `stage_fcap` beside fabric-api;
  the two smokes are Fabric-only, so fabric's row. Each `--self-test` gains a staged-FCAP case (a fake cache holding a
  planted file with the table's SHA-1 is not possible, so the case uses the STAGE_ONLY path against the real cache
  under `run/real/fcap/`, and a mismatch case with a planted wrong file, which must leave `mods/` without it).
- `scripts/lib/yaml-guard.sh` (new): `yaml_snapshot <config dir> <file>` / `yaml_unchanged <config dir> <file>`, the
  sha256 of every `*.yml` that existed before a run, compared after it; a changed or vanished file is a FAIL naming it.
  Used by dev-server-smoke (when a commands file has `@settings`), boot-check and client-world-check.
- `dev-server-smoke.sh`:
  - `@settings <section>.<key> = <value>`: before boot, the run dir's `config/mcmmo/settings.toml` is copied to
    `$WORK/settings.toml.before` (sha256 checked), then replaced by a file holding just those keys in their sections
    (the loader adds the rest with defaults); after the run the original is put back byte-equal, or removed if there
    was none. Path asserted under `$REPO/run/<loader>/<node>/server/`; a failed backup writes nothing (exit 2).
  - `@reject <regex>`: no log line may match.
  - **The leaked JVM (ruling 10):** before launch, record the java processes whose command line holds `$REPO`
    (PowerShell `Get-CimInstance Win32_Process`); after the run, the candidates are the NEW ones holding `$REPO`, minus
    Gradle's daemon and wrapper. Exactly one alive → stopped by PID, logged with its command line; more than one →
    none stopped, all listed, exit 2 (another session may share this working copy). The selection is a function the
    self-test drives with synthetic process lists (pre-existing, Gradle daemon, wrapper, another repo, two new = refuse).
  - Self-test floor raised to what then runs.
- `scripts/checks/settings-off.txt` / `settings-on.txt`: `@settings skills.mining_enabled = false` / `= true`, the boot
  fingerprint, and the overlay WARN (`Mining.Enabled is true here but false in config/mcmmo/settings.toml; the TOML
  value is used`, exact text read from `SettingsOverlay`) `@expect`ed / `@reject`ed.

- **STATUS (C6a, session 57): committed.** Self-tests: boot-check 124/0 (new floor 124), client-world-check 68/0,
  dev-server-smoke 88/0 (floor 55 → 88), brew-smoke 29/0, gameplay-smoke 24/0, lib/fcap 21 ok, lib/yaml-guard 10 ok.
  Mutations red: a cached FCAP file not re-checked (2 cases); the brew / gameplay call site swallowing a refusal.
  🔑 **The control lines, measured on real boots (26.3, before any regex was written):** Fabric 0.19.5 `- Mod 'mcMMO'
  (mcmmo) … requires version 26.3.1 or later of forgeconfigapiport, which is missing!`; Quilt 0.30.2 `mcMMO requires
  version [26.3.1, ∞) of forgeconfigapiport, which is missing!` (display name, not id); Forge 66.1.0 `Mod ID:
  'forgeconfigapiport', Requested by: 'mcmmo', … Actual version: '[MISSING]'`. Each control exit 0 on its own loader.
  A crashed boot no longer waits out the 420 s loop (it stops at `java.exit`). Dev smoke on fabric 26.3: settings-off
  and settings-on exit 0, one server JVM picked while it ran, settings.toml back at the same sha256, 11 YAML files
  byte-identical. 🔴 `ShellCrStripHazardTest` caught a bare `$'\r'` in my own new boot-check case (fixed: a variable).
  ⚠️ Stated gap: the leaked-JVM STOP branch ran on synthetic process lists only; no live run hung.

*C6b — gate 14 (Java).*
- `ClientSmoke` (common, every loader): at MENU, before any world, FAIL unless `McMMOSettingsSpec.get().spec()
  .isLoaded()` and `skills.mining_enabled` reads `true` (a run that crashed mid-way left it false: the FAIL names the
  file, nothing is deleted). Round 1 = today's flow + `/mcstats mining` dispatched on the server as the joined player
  (`createCommandSourceStack().withSource(recorder)`): its output must NOT contain "Mining is disabled.". After round
  1's TITLE checks: `set(mining_enabled, false)` + `spec().save()`, create a second new world; round 2: profile, then
  `/mcstats mining` must contain "Mining is disabled."; leave. `finish()` (PASS or FAIL) puts `mining_enabled` back to
  `true` and saves. Round 2 skips the Mining add / disk read-back (round 1 proves it; a disabled skill may refuse it).
- An optional `screenCheck` hook (`Function<Screen, String>`, null = ok) that the loader adapter passes in, run at
  MENU on the title screen, before world 1. That is also the title-menu edge of M24 point B (the factory seeds first).
- Fabric probe (`McMMOFabricClientSmoke`): the hook casts `ConfigScreenFactoryRegistry.INSTANCE` to
  `ConfigScreenFactoryRegistryImpl`, takes `getConfigScreenFactories(identity).get("mcmmo")` (absent / cast fails =
  FAIL), opens it over the title screen, reaches mcMMO's section list through the screen's own buttons, and asserts
  each of the 8 section labels (`I18n` of `mcmmo.configuration.<section>`, which must exist) appears exactly once,
  then returns to the title screen. Widget names are read from the node's Minecraft jar, never recalled.
- NeoForge / Forge adapters pass no hook (their screens are M26 / M27); their run proves the spec loaded + both rounds.
- `client-world-check.sh`: YAML guard around the launch; the self-test's PASS-marker contract cases stay.

- **STATUS (C6b, session 57).** `ClientSmoke`: spec loaded + `skills.mining_enabled` on before any world; world 1
  (`/mcstats mining` renders, Mining level saved to disk); FLIP on the real `TitleScreen`: `set` + `save`, the file
  read back says `false`; world 2 (`/mcstats mining` answers "<localized name> is disabled." and names
  `skills.mining_enabled` in settings.toml); `finish()` switches it back on, PASS or FAIL (seen on a real FAIL). Fabric
  probe `McMMOFabricScreenCheck`: FCAP impl map → `mcmmo` factory → `ConfigurationScreen` → its one config button
  pressed → the section list holds each of the 8 section labels once (all translated). Ruling 22: `reEnableHint`
  from `McMMOSettings.tomlKey`, `McMMOCommandsTest` +1 (red with the old YAML hint put back).
  🔴 **Measured on the way:** `Minecraft.setScreen` exists on 26.1.2 only; 26.2 / 26.3 open screens through
  `minecraft.gui.setScreen` (what FCAP's own buttons call on those pins, javap): a Stonecutter switch in the probe.
  `I18n.exists` is 26.1.2-only too (the check compares `I18n.get(key)` with the key). The localized skill name is
  `MINING`: my first literal "Mining is disabled." failed a correct run, so the line is built from the locale.
  Gate 14 Fabric 0.19.5 / 26.3 real client: **exit 0**, 336 advancements each world, screen list `[mcMMO Common
  Configuration, General..., Skills..., Effects..., Experience..., XP Multipliers..., Abilities..., Anti-Cheat...,
  Skill Level Caps..., Done]` (+ `Edit...` per section), YAML 11 files byte-identical. Mutations, each a real client
  run, **2/2 red at the right step**: screen registered under another id (MENU: "mcMMO registered no screen with
  FCAP"); the overlay never setting a value (STATS world 2: the screen rendered with the switch off).

- **RESULT (M25 proof, session 57, 2026-11-03, `mc/26.x` at `d3b270fae`): every step exit 0. Stop 3 of 3 (ruling
  8). NOT PUSHED.** Each step ran alone, in order; exit code per step, logs kept in the session scratchpad.
  - Build + suites, every branch x 3 nodes, exit 0, 0 failed / 0 skipped: common 1967 (26.3) / 1963 (26.2, 26.1.2);
    fabric 54, neoforge 15, forge 21 on each node.
  - Self-tests: boot-check 124/0, client-world-check 68/0, dev-server-smoke 88/0, brew-smoke 29/0, gameplay-smoke 24/0.
  - dev-server-smoke `settings-off` + `settings-on`, fabric / quilt / neoforge / forge x 26.3 / 26.2 / 26.1.2:
    **24/24 exit 0** (`PROVEN`); the overlay WARN present with the switch off and absent with it on, on every one;
    exactly one server JVM picked per run (24); settings.toml put back byte-equal (24); 11 YAML files byte-identical (24).
    No JVM leaked, so the stop branch ran in none of them (the gap stated under C6a stands).
  - Gate 3 (`boot-check.sh`, FCAP staged) x 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3 x fabric / quilt / neoforge / forge:
    **20/20 exit 0**; NeoForge + Forge forward probe `PASS 41` and persistence probe `PASS 11` on all 10; YAML
    byte-identical on all 20.
  - The no-FCAP control (`MCMMO_NO_FCAP=1`), fabric / quilt / forge x each node's jar: **9/9 exit 0** (`CONTROL held`:
    no `Done (`, the loader's missing-dependency line naming forgeconfigapiport + mcmmo). No YAML comparison there:
    the server stops at load, before mcMMO writes any.
  - Gate 14 (`client-world-check.sh`, real install + probe, game windows) Fabric x5 (0.19.3; 0.19.5 on 26.3), Quilt
    0.30.2 x5, NeoForge 26.3.0.99 and Forge 66.1.0 on 26.3: **12/12 exit 0**: two new worlds each, 336 advancements,
    profile, `/mcstats mining` renders with the switch on and answers "MINING is disabled. … 'skills.mining_enabled' in
    config/mcmmo/settings.toml" in world 2, switch restored. FCAP screen opened on all 10 Fabric/Quilt runs: the 8
    section labels once each. 🔴 **The 5 Quilt runs' YAML guard compared NOTHING**: their game dirs were new (no YAML
    before the run), so the guard printed a note, not a pass. **Re-ran the 5 Quilt clients on the now-seeded dirs: 5/5
    exit 0, YAML byte-identical on each.** So: YAML compared on 12/12 clients (7 first run + 5 rerun).
  - Gates 5 + 6 on Fabric 26.3 (ruling 21): brew-smoke exit 0 (vanilla control left the ingredient, mcMMO consumed it,
    the configured effect on the bottle); gameplay-smoke exit 0, 36 passed / 0 failed / 0 inconclusive, 0 ERROR lines.
  - Java processes listed before the server phases and before gate 14: only the Gradle daemon (6444, not stopped).
    After: only 6444.
  - ⚠️ Stated gaps: the leaked-JVM stop branch is proven on synthetic lists only; gate 14 on NeoForge / Forge runs 26.3
    only (ruling 20's plan; their screens are M26 / M27); the control is the env var, not a flag (deviation, C6a).
  - Open rows carried: M26 / M27 update the docs line "On NeoForge and Forge there is no in-game screen yet"; the
    FCAP-on-Forge `writeCorrected` mitigation row (ruling 12) stays open.

*Proof (M25), recorded in a RESULT block:* build per branch x 3 nodes; dev-server-smoke `settings-off` + `settings-on`
on fabric / quilt / neoforge / forge x 3 nodes (24); gate 3 x5 per loader with FCAP (20); the control x3 on Fabric,
Quilt, Forge (9); gate 14 Fabric + Quilt x5 (real install + probe), NeoForge + Forge on 26.3; gates 5 + 6 on Fabric
26.3; every self-test touched; YAML guard on every run. Java processes listed before each game window; only mine stopped.

*NOT doing in C6:* the dev-tree gate 14 (`WorldLoadClientGameTest`) gets no screen or settings check (the real-install
route is the x5 one); no screen on NeoForge / Forge; no ModMenu in any real install.

**Proof for M25 (recorded in a RESULT block here, exit codes + totals):** build + suites, every loader x 3 nodes;
dev-server-smoke fabric / quilt / neoforge / forge x3 with the settings check both polarities; gate 3 x5 per loader
with FCAP; the no-FCAP control red at load on Fabric, Quilt, Forge; gate 14 Fabric + Quilt x5 opening the screen,
NeoForge + Forge on 26.3; YAML sha256 identical before and after every run.

**NOT doing in M25:** NeoForge / Forge screens (M26 / M27), the Fabric marker persistence and Lava audit rows (M26),
any YAML key or default change, a push.

**Rollback:** each commit is `git revert`-able on its own; C5's removed classes come back from `C4`'s tree. Nothing
in M25 touches a player's YAML (tests compare bytes). Destructive steps: only C5's deletions (tracked files, in git)
and `run/` staging dirs (gitignored, re-downloadable, SHA-checked).

### 85.R-am milestone 26 (R-am.2) — rulings (session 58, 2026-11-03), asked before the first edit

1. **M25 accepted** ("continue with the project").
2. **Three stops:** after **A** (NeoForge settings screen + gate 14 NeoForge x5 + docs), after **B** (the Fabric /
   Quilt server probe: marker persistence), after **C** (the audit's Lava row).
3. **B is persistence only.** The Fabric adapter runs `persistStamp` (boot 1) and `persistVerify` + the lifecycle
   checks (boot 2), and closes exactly the M22b row. ProbeRun's 37 forward steps stay NeoForge / Forge's: they drive
   `Player.interactOn` (Fabric fires `UseEntityCallback` from the packet handler) and two cancel exits Fabric does not
   have. Fabric's forward paths stay gate 6's (carpet, a real player). The verdict names the scope that ran.
4. **Proof = what each part touches.** A: build + suites on every branch x3, dev-server-smoke neoforge x3, gate 3
   neoforge x5, gate 14 neoforge x5 (the screen). B: boot-check `--probe` fabric x5 + quilt x5, gate 14 Fabric + Quilt
   on 26.3 once (the probe jar changes). C: audit `--self-test` + `--check` on all three nodes, with a mutation.

### 85.R-am M26 part A — plan (session 58), written before the first edit

**Measured first (2026-11-03, javap + NeoForge's own sources jar, never recalled):**
- `IConfigScreenFactory` (`createScreen(ModContainer, Screen)`, `static getForMod(IModInfo)`), `ConfigurationScreen`
  and `ConfigurationScreen$ConfigurationSectionScreen`: public API **byte-identical** (`javap -public`, md5) on all five
  builds, 26.1.0.19-beta / 26.1.1.15-beta / 26.1.2.124 / 26.2.0.93 / 26.3.0.99.
- `ConfigurationScreen.addOptions` (sources, 26.1.2.124 and 26.3.0.99) iterates **every** `ModConfig.Type`, so 26.3's
  `LOCAL` registration is listed. 🔑 **When the mod has exactly one config, NeoForge presses its button itself**
  (`count == 1 → autoClose`, `btn.onPress(...)`): the screen opens straight onto the section list. So the NeoForge check
  expects the auto-open, and a top screen that stays put FAILS naming what it saw. ~~FCAP's Fabric copy did not do that
  in M25's runs~~ 🔴 **corrected during A: an inference, and false.** FCAP's port has the same branch (javap of
  `addOptions` on 26.1.5 / 26.2.1 / 26.3.1: `putfield autoClose` + the press). M25's Fabric check passed on a STALE
  screen (see A's RESULT), and A rewrites it to the same shape as NeoForge's. The two sources differ only in `setScreen` /
  `gui.setScreen`, `I18n.exists` / `Language.has` and `SERVER` / `SYNCED` (no bearing on a LOCAL / COMMON file).

**Files:**
```
~ neoforge/src/main/.../client/McMMONeoForgeClient.java
    ctor takes the ModContainer; registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> {
    McMMOSettingsSpec.get().ensureSeeded(<config dir>/mcmmo); return new ConfigurationScreen(mod, parent); }), the
    same factory body as Fabric's McMMOClient (M24 point B: seed before the screen is built). Javadoc: no longer a stub.
+ common/src/clientSmoke/.../clientsmoke/SettingsScreenWalk.java
    the loader-free half of McMMOFabricScreenCheck, moved: open a screen the loader's way, collect widgets (nested
    lists included), press a button, and the section-label check (each catalogue category's
    `neoforge.configuration.uitext.section` label once, each section key translated). LoaderFreeTest scans clientSmoke,
    so it imports Minecraft + mcMMO only; the `instanceof ConfigurationScreen` checks stay in each adapter.
~ fabric/src/probe/.../McMMOFabricScreenCheck.java
    keeps FCAP's impl-map lookup + its instanceof checks + the press of the one config button; calls the walk.
+ neoforge/src/gametest/.../probe/McMMONeoForgeScreenCheck.java
    factory = ModList.get().getModContainerById("mcmmo") + IConfigScreenFactory.getForMod(info) (absent = FAIL); the
    screen it builds must be a ConfigurationScreen; opened over the title screen, the shown screen must then be a
    ConfigurationSectionScreen (the auto-open); then the walk's section check; back to the title screen.
~ neoforge/src/gametest/.../probe/McMMONeoForgeClientSmoke.java
    fromSystemProperty(ProbeRecorder::count, new McMMONeoForgeScreenCheck()).
~ README.md:291, wiki/Optional-Integrations.md:19 (+ any other page the caveat pass finds by the symptom)
    NeoForge: its own built-in config screen (Mods list → mcMMO → Config); Forge: no in-game screen yet.
```

**Tests:** the screen has no unit test, as on Fabric (ruling 15: it needs a running client). Its test is gate 14's
screen check, watched red first: one real NeoForge 26.3 client with the registration removed must FAIL at MENU on
"no screen factory"; restored, exit 0. The Fabric refactor is proven by gate 14 Fabric 26.3 (exit 0, the same 8
labels) and one mutation there (the walk's section check made to look for a wrong key → FAIL).

**Proof (ruling 4):** `:common` / `:fabric` / `:neoforge` / `:forge` build on every node, one invocation each, totals
equal M25's (common 1967 / 1963 / 1963, fabric 54, neoforge 15, forge 21); dev-server-smoke `--loader neoforge`
settings-off + settings-on x3 nodes; gate 3 `--loader neoforge --probe` x5; gate 14 `--loader neoforge` x5 (both betas)
opening the screen; gate 14 Fabric 26.3 once (the walk moved). Java processes listed before every game window.

**NOT doing in A:** Forge's screen (M27), any change to the spec, the TOML, its keys or translations, a NeoForge
`*.configuration.title` key (the screen's fallback title is fine), B and C.

**Rollback:** one commit, `git revert`. Nothing destructive: no file is deleted (McMMOFabricScreenCheck shrinks; the
moved code lives in git), the gates write only gitignored `run/` dirs, and the YAML guard runs on every gate.

- **RESULT (M26 part A, session 58, 2026-11-03): every step exit 0. Stop 1 of 3 (ruling 2). NOT PUSHED.**
  - **What landed:** `McMMONeoForgeClient` registers `IConfigScreenFactory` → `ConfigurationScreen`, seeding first.
    `SettingsScreenWalk` (common `clientSmoke`) holds the loader-free half of the screen check, plus `current()`: the
    client's real current screen (`minecraft.gui.screen()` on >=26.2, the `minecraft.screen` field on 26.1.2, javap).
    `McMMONeoForgeScreenCheck`: `IConfigScreenFactory.getForMod` → `ConfigurationScreen` → the auto-opened section list
    → the 8 labels. Docs: README + Optional-Integrations name NeoForge's own screen (Mods → mcMMO → Config); Forge
    still has none. The caveat pass also fixed Optional-Integrations' "FCAP draws the settings screen", which is false
    on Forge (FCAP's Forge jar has no screen).
  - 🔴 **First gate 14 NeoForge x5: exit 1 on all five.** The screen check held, but ClientSmoke's own "left the
    client on the title screen" said `ConfigurationScreen`. Cause, read in 26.3.0.99's patched sources:
    `ScreenEvent.Init.Post` fires on a screen's **first** init only (the title screen shown again gets
    `repositionElements()` and no event), and a screen opened inside another's `init` posts its `Init.Post` **before**
    its parent's. Fix (one attempt): the NeoForge adapter reports screens on `ScreenEvent.Opening` (LOWEST,
    `getNewScreen()`), which `setScreen` posts for every screen it shows, before init (present on all five builds,
    javap; the same order in 26.1.2's `Minecraft.setScreen`). gotchas.md 2026-11-03.
  - 🔴 **Found in review: M25's Fabric check passed on a STALE screen.** FCAP's port auto-opens a single config as
    NeoForge does (javap of `addOptions`, all three pins). Fabric's `AFTER_INIT` posts out of order the same way, so
    the check's "the ConfigurationScreen was set but never shown" read the parent while the section list was showing.
    It then pressed the stale parent's button, which opened the section list a second time. The 8-label check was
    real; that assertion was not. Rewritten to NeoForge's shape (open, then `current()` must be the section list).
  - Build + suites, every branch x 3 nodes, one invocation each, exit 0, 0 failed / 0 skipped, **equal to M25**:
    common 1967 / 1963 / 1963 (26.3 / 26.2 / 26.1.2), fabric 54, neoforge 15, forge 21 on each node; `probeJar`
    fabric + neoforge x3. Common 26.3 re-run after the docs edit (its doc guards are declared inputs: both test tasks
    re-ran), exit 0. fabric + neoforge `build` x3 re-run after the adapter / Fabric-check edits: 6/6 exit 0, fabric 54, neoforge 15.
  - dev-server-smoke `--loader neoforge` settings-off + settings-on x 26.3 / 26.2 / 26.1.2: **6/6 exit 0**, settings.toml
    put back byte-equal, 11 YAML files byte-identical on each.
  - Gate 3 `--loader neoforge --probe` x 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3: **5/5 exit 0**, PASS 41 + PASS 11 on
    each, YAML compared on each. Run twice: again on the final probe jars (after the `Opening` fix), 5/5 exit 0.
  - Gate 14 `--loader neoforge` (real client, built jar) x 26.1.0.19-beta / 26.1.1.15-beta / 26.1.2.124 / 26.2.0.93 /
    26.3.0.99: **5/5 exit 0** after the fix. Each: "the loader's screen check held", section list `[mcMMO Common
    Configuration, , General..., Edit..., …, Skill Level Caps..., Edit..., Done]` (26.3: `mcMMO Local
    Configuration`, the LOCAL type), two worlds, 336 advancements, the settings.toml flip, YAML compared.
  - Gate 14 Fabric 0.19.5 / 26.3: exit 0 on the moved walk, and exit 0 again on the rewritten check, after mutation
    A3 was restored.
  - **Mutations, each a real client run, red at the named step, then restored (sha256 / `git diff` empty, no
    `MUTATION` marker left):** A1, NeoForge registration skipped → MENU "mcMMO registered no IConfigScreenFactory";
    A2, the walk's section key wrong (Fabric 26.3) → MENU "'…sectionX' is on the section list 0 time(s)"; A3, a second
    config registered on Fabric → MENU "did not open the section list itself … the client shows ConfigurationScreen
    [mcMMO Settings, , Common Options, …, Client Options, …]". A3 left `m26-mutation.toml` (21 bytes, mine) in the
    gitignored Fabric 26.3 client dir; that one file was removed.
  - Java processes listed before each server and game-window phase: only the Gradle daemon (6444, not stopped).
  - ⚠️ **Stated gaps:** the rewritten Fabric check ran on 26.3 only (ruling 4). Its shared code (`current()`'s 26.1.2
    and 26.2 branches, the walk) ran on NeoForge 26.1.x / 26.2; FCAP's 26.1.5 / 26.2.1 adapter path did not. Gate 14
    Fabric + Quilt x5 is the open row (B runs Fabric + Quilt on 26.3 once). Forge's client smoke still reports screens
    on its own events; check them for the same first-init-only shape before M27 trusts them.

### 85.R-am M26 part B — rulings 5-6 (session 59, 2026-11-03), asked before the first edit

5. **The server half extends `mcmmo_probe`** (`fabric/src/probe`): `environment` `"*"`, a `main` entrypoint that is
   inert without `-Dmcmmo.forwardProbe`. One Fabric probe jar per node, the same shape as NeoForge's and Forge's.
   Rejected: a second Fabric probe jar (two jars, more wiring).
6. **Gate 14 Fabric + Quilt on all five versions** (widens ruling 4's "26.3 once"), which closes A's stated gap: the
   rewritten Fabric screen check on FCAP 26.1.5 / 26.2.1.

### 85.R-am M26 part B — plan (session 59), written before the first edit

**Measured first:** Fabric's `EntityData` is `McMMOAttachments`: `AttachmentRegistry.createPersistent(id, codec)` for
both markers, registered in `McMMOFabric#onInitialize`. The probe's recorder mixin (`McMMOFabricProbeMixin`) wraps
`McMMOMod.init`'s `LoaderEvents` and has no client reference, so on a server it counts the five lifecycle forwards
ProbeRun grades. boot-check refuses `--probe` on fabric and quilt today (two self-test rows), and its boot-2 launch line
is NeoForge/Forge's (`NF_JAVA_TAIL`). Gate 3 Fabric per version = `MCMMO_NODE=<node> boot-check.sh <node jar> <mc>`
(loader 0.19.3 on the 26.1.2 / 26.2 nodes, 0.19.5 on 26.3).

**Files:**
```
~ common/src/clientSmoke/…/probe/ProbeRun.java
    + Scope (FORWARD | PERSISTENCE). The 3-arg constructor stays FORWARD (NeoForge, Forge: unchanged steps).
      `ProbeRun.persistenceOnly(Path, phase)`: STAMP = persistStamp only, VERIFY = persistVerify only, the 5 lifecycle
      checks on both; no fake player (no step uses one, so none is made: a FakePlayer failure would abort a run over
      something it does not test). The verdict's 2nd line names the scope ("scope: forward + persistence" /
      "scope: persistence only (the forward steps are gate 6's on this loader)"); the "not covered" line follows it.
+ fabric/src/probe/…/McMMOFabricServerProbe.java   (ModInitializer, the `main` entrypoint)
    no -Dmcmmo.forwardProbe = log "inactive" and return; else persistenceOnly + SERVER_STARTED -> start,
    END_SERVER_TICK -> tick, SERVER_STOPPED -> writeVerdict. Fabric has no cancel exits to feed.
~ fabric/src/probe/resources/fabric.mod.json      environment "*", + "main" entrypoint, description.
~ fabric/build.gradle                             the probe block's comment + probeJar description (client + server).
~ scripts/boot-check.sh
    --probe accepted on fabric and quilt (jar resolved and checked as on the others). The launch line moves into
    `launch_cmd <phase>` (1 = stamp props when --probe, 2 = verify props), per loader, so boot 2 relaunches the same
    loader (today it is hard-wired to NeoForge/Forge's tail). grade_probe prints the scope line.
    Self-test: the two "--probe on fabric/quilt -> exit 2" rows become converse staging rows (mcMMO + fabric-api +
    FCAP + the probe staged); new rows: launch_cmd for each loader x phase carries exactly that phase's props, and
    a run without --probe carries none. Seen red by a boot-2 line without the verify property.
~ AGENTS.md boot-check row: --probe on Fabric/Quilt (persistence only, two boots).
```

**Tests:** the probe is a gate, so its test is the gate run seen red: **mutation** on Fabric 26.3, both
`McMMOAttachments` markers made non-persistent (`AttachmentRegistry.create(id)`) → boot 1 PASS, boot 2 FAIL on exactly
"origin survived" + "breeder survived", then reverted (`git diff` of that file empty). boot-check `--self-test` gains
the launch_cmd rows above, seen red once.

**Proof (ruling 4 + 6):** `:common` / `:fabric` / `:neoforge` / `:forge:<n>:build` x3 nodes, one invocation each, totals
equal A's (common 1967 / 1963 / 1963, fabric 54, neoforge 15, forge 21); boot-check `--self-test`; boot-check `--probe`
Fabric x5 (26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3) and Quilt 0.30.2 x5, boot 1 + boot 2 PASS; NeoForge 26.3.0.99 and
Forge 66.1.0 `--probe` on 26.3 once each (ProbeRun changed under them: PASS 41 / PASS 11 expected); gate 14 Fabric x5
+ Quilt x5 (the probe jar now has a `main` entrypoint; the screen check on FCAP 26.1.5 / 26.2.1). Java processes
listed before every server and window phase.

**NOT doing in B:** the 37 forward steps on Fabric (ruling 3: gate 6's), any change to `McMMOAttachments` or any
loader's storage (the mutation is reverted), C (the Lava audit row), Forge's screen (M27), a push.

**Rollback:** one commit, `git revert`. Nothing destructive: no tracked file deleted; gates write only gitignored
`build/boot-check/` and `run/` dirs; boot 2 still clears less than boot 1 (`boot_clear_paths` unchanged).

- **RESULT (M26 part B, session 59, 2026-11-03): every step exit 0. Stop 2 of 3 (ruling 2). NOT PUSHED.**
  - **What landed:** `ProbeRun.Scope` (FORWARD = the 3-arg constructor, unchanged; PERSISTENCE = `persistenceOnly`,
    no fake player); the verdict's 2nd line names the scope. `McMMOFabricServerProbe`, the `main` entrypoint of
    `mcmmo_probe` (now `environment "*"`), inert without `-Dmcmmo.forwardProbe`. boot-check takes `--probe` on fabric and
    quilt; both boots' JVM lines come from one `launch_cmd` (🔴 boot 2's line was NeoForge/Forge's tail, inline: a Fabric
    boot 2 would have launched a NeoForge line). AGENTS.md's boot-check row names the Fabric/Quilt scope.
  - Build + suites, every branch x 3 nodes, one invocation each, exit 0, 0 failed / 0 skipped, **equal to A**: common
    1967 / 1963 / 1963, fabric 54, neoforge 15, forge 21 on each node. Each node's Fabric probe jar holds
    `McMMOFabricServerProbe` + `ProbeRun$Scope` and the `main` entrypoint.
  - `boot-check --self-test`: **143/0**. Seen red: boot 2's props set to the stamp phase → 4 FAIL (the four "boot 2 ->
    verify" rows), restored (sha256 equal, no marker).
  - `boot-check --probe` (built jar + the node's probe jar), boot 1 / boot 2, 0 ERROR lines on both boots, YAML
    byte-identical on all 12:

    | | 26.1 | 26.1.1 | 26.1.2 | 26.2 | 26.3 |
    |---|---|---|---|---|---|
    | Fabric (0.19.3; 0.19.5 on 26.3) | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 |
    | Quilt 0.30.2 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 | ✅ 0 / PASS 9 / PASS 11 |
    | NeoForge 26.3.0.99 / Forge 66.1.0 (ProbeRun changed under them) | | | | | ✅ 0 / PASS 41 / PASS 11, both |

    PASS 9 = persistStamp's 4 + the 5 lifecycle checks; PASS 11 = persistVerify's 6 + the 5.
  - **Mutation, Fabric 26.3:** both `McMMOAttachments` markers via `AttachmentRegistry.create(id)` (in memory, never
    saved) → exit 1, boot 1 PASS 9, boot 2 FAIL on exactly "origin survived" + "breeder survived" (both pigs loaded,
    controls clean). Restored (sha256 equal, `git diff` empty), rebuilt with `:fabric:26.3:build` (`createPersistent`
    back in the class), and every run above is on that rebuilt jar.
  - Gate 14 (real client, built jar + probe) Fabric 0.19.3 x 26.1 / 26.1.1 / 26.1.2 / 26.2, 0.19.5 x 26.3, Quilt 0.30.2
    x5: **10/10 exit 0**, the screen check held on each (FCAP 26.1.5 / 26.2.1 / 26.3.1: **closes A's stated gap**), YAML
    byte-identical on each, and each game log has the server probe's "inactive (no -Dmcmmo.forwardProbe)" line.
  - After the runs, a label fix only: boot 1's grade line said "forward probe: PASS 9 (persistence only …)", now
    "probe, boot 1". Nothing reads it (grep); self-test re-run 143/0.
  - Java processes listed before every server and window phase and after: only the Gradle daemon (6444, not stopped).
  - ✅ **Closes the M22b row** "Fabric / Quilt marker persistence across a restart".
  - ⚠️ **Stated gaps:** the markers are stamped through the `EntityData` seam, not mcMMO's real breeding / spawner paths
    (as on NeoForge / Forge, M22b); Fabric's forward paths stay gate 6's (ruling 3), run on 26.3 only in M25.

### 85.R-am M26 part C — rulings 7-9 (session 60, 2026-11-03), asked before the first edit

7. **`--check` fails on `MISSING`** (an injector with no parsed `allow`), as it does on MISMATCH / ZERO / MANUAL.
8. **An INVOKE / FIELD / NEW `@At` with no parsed `target` is MANUAL** (fails `--check`), not "every such op".
9. **Proof widened:** ruling 4's `--self-test` + `--check` x3 nodes + mutation, **plus** `--check` against NeoForge's 3
   patched jars (its drop list) and Forge's 5 pins' `recompiled.jar` (common + forge roots, forge drops).

### 85.R-am M26 part C — plan (session 60), written before the first edit

**Measured first (2026-11-03):** the Lava row is **not** a Stonecutter parser gap. `mixin_parse.strip_comments` starts
its `*/` search AT the opening `/`, so `/*/` reads as opened-and-closed. Stonecutter comments a block out as `/*//`
when the block starts with a `//` line, which is Lava's shape on 26.2 / 26.1.2 (active or not). The disabled
`setBlockAndUpdate` target becomes code, its `),` closes the `@At` early, `allow = 1` lands outside the annotation,
and the target parses as `""`, so `count_points` counts all 8 INVOKEs in `spreadTo`. Baseline `--check`: 26.3 exit 0
(OK=60 SLICE=1), 26.2 + 26.1.2 exit 0 with `MISSING=1 SLICE=1 OK=59` (Lava). With a fixed lexer (measured
in-process, no file changed): 0 MISSING and 0 target-less INVOKE/FIELD/NEW on all three nodes and the neoforge and
forge roots. `extract-mc-surface.py` and `rename-to-official.py` have their own strippers and both search after `/*`
(no defect); `mixin-target-sizer.py` and `rename-to-official.py` also import `mixin_parse.strip_comments`.

**Files:**
```
~ scripts/mixin_parse.py        strip_comments: blank the `/*` first, THEN search for `*/` (`/*/` and `/*//` stay
                                open; `/**/` still closes). Docstring: trap (c), the Stonecutter `/*//` shape.
~ scripts/mixin-allow-audit.py  count_points: INVOKE / FIELD / NEW with no target -> -1 (MANUAL), a note saying so
                                (ruling 8). CHECK_FAILS = {MISMATCH, ZERO, MANUAL, MISSING}, read by --check (ruling 7).
                                Self-test: Q12-Q14 rewritten (they asserted the old target-less count), + target-less
                                FIELD / NEW refused, + the fail set, + a lexer + parse section planted from the Lava
                                shape (Stonecutter's non-active form and the active form), floor re-set.
~ AGENTS.md                     the mixin-allow-audit row: MISSING fails --check; a target-less @At is MANUAL.
```

**Tests:** the gate's `--self-test` is its test. Seen red by **mutation** of the production code: the lexer fix
reverted → `--self-test` FAIL on the Lava rows, and `--check` on 26.2 exit 1 (MISSING now fails); `MISSING` taken out of
`CHECK_FAILS` → `--self-test` FAIL on the fail-set row. Both restored (sha256 equal).

**Proof (rulings 4 + 9):** `--self-test`; `--check` on 26.3 / 26.2 / 26.1.2 (vanilla, exact) with Lava reading OK
(allow 1, computed 1); NeoForge `--jar` x3 nodes (common + neoforge roots, `neoforge_mixins_dropped.<node>`); Forge
`--jar` x5 pins (62.0.9 / 63.0.2 / 64.1.5 on the 26.1.2 node, 65.1.5 on 26.2, 66.1.0 on 26.3; common + forge roots,
`forge_mixins_dropped` + `forge_variants_dropped`). `mixin-target-sizer.py --self-test` if it has one (shared lexer).

**NOT doing in C:** no Java, mixin or build change, so no jar changes and no game launch (nothing ships; no release
push); `extract-mc-surface.py` (suspended, own lexer, no defect); Forge's screen (M27); a push.

**Rollback:** one commit, `git revert`. Nothing destructive: scripts only, no file deleted, runs write nothing tracked.

- **RESULT (M26 part C, session 60, 2026-11-03): every step exit 0. Stop 3 of 3 (ruling 2). NOT PUSHED.**
  - **What landed:** `mixin_parse.strip_comments` blanks `/*` before searching for `*/` (and an unterminated comment no
    longer grows the output by 2: the length-preserved contract held only for terminated ones). `count_points`: a
    target-less INVOKE / FIELD / NEW is MANUAL (ruling 8). `CHECK_FAILS` adds MISSING (ruling 7). AGENTS.md's row.
  - `--self-test`: **51 checks** (was 40: Q12 -> F16, Q13 / Q14 given targets, + F17 F18 F19 Q23, + the lexer / Lava
    section F20 Q24 Q25 F21 F22 Q26 Q27), 22 firing / 26 quiet / 3 detector-mutation, exit 0. `mixin-target-sizer.py
    --self-test` (shares the lexer) 63/0 before and after.
  - **Mutation 1**, the lexer fix reverted: `--self-test` exit 1 on exactly F20, F21, F22; `--check` 26.2 exit 1 (Lava
    MANUAL, `allow=-`). **Mutation 2**, MISSING out of `CHECK_FAILS`: exit 1 on exactly F19. Both restored, sha256 equal
    to the pre-mutation backup.
  - `--check` (vanilla, exact), Lava `OK allow=1 computed=1` on every node:

    | node | before | after |
    |---|---|---|
    | 26.3 | exit 0, SLICE=1 OK=60 | exit 0, SLICE=1 OK=60 |
    | 26.2 | exit 0, MISSING=1 (Lava, computed 8) SLICE=1 OK=59 | exit 0, SLICE=1 OK=60 |
    | 26.1.2 | exit 0, MISSING=1 (Lava, computed 8) SLICE=1 OK=59 | exit 0, SLICE=1 OK=60 |

  - `--check --jar` (ruling 9), the node's processed trees checked current first (every source newer than its copy is
    byte-identical and has no `//?`), each **exit 0, SLICE=1 UNDER=1 OK=62 (total 64), 0 MISSING**:
    NeoForge 26.3.0.99 / 26.2.0.93 / 26.1.2.124 (common + neoforge roots, `neoforge_mixins_dropped`; the NeoForge Lava
    copy OK 1/1); Forge 66.1.0 / 65.1.5 / 64.1.5 / 63.0.2 / 62.0.9 `recompiled.jar` (common + forge roots,
    `forge_mixins_dropped` + `forge_variants_dropped`): **common's Lava OK 1/1 on all five pins**, where H.1 read
    MISSING on 62-65. The UNDER row is `EntityTypeSpawnOriginMixin` (known, ruling 8 of 85.G); SLICE is FishingWaitTime.
  - Runner: session-60 scratchpad `jar-audits.sh` (drop lists read from gradle.properties). No java process started.
  - ✅ Closes the H.1 row and the three carried M12 rows (marked above).
  - ⬜ NEXT: owner review -> M27 (Forge's own McMMOSettingsScreen; check Forge's client-smoke screen events for
    A's first-init-only shape first).

### 85.R-am milestone 27 (R-am.3) — rulings 1-4 (session 61, 2026-11-03), asked before the first edit

1. **M26 accepted** ("continue with the project").
2. **One stop**, at M27's end.
3. **Done / Cancel per category.** Each category screen's Done writes that category's edits to `settings.toml`, its
   Cancel discards them; the category list has only Done (back to the Mods list). Rejected: edits staged across
   categories with one Save on the list.
4. **Gate 14's Forge check flips through the screen, then restores:** Cancel leaves the file's bytes alone, Done writes
   `mining_enabled = false`, a second Done writes `true`. World 2 still flips Mining through the spec, so screen → spec
   and spec → game are each proven. Rejected: a new ClientSmoke hook driving world 2 through the screen.

### 85.R-am M27 — plan (session 61), written before the first edit

**Measured first (2026-11-03, Forge's own sources jars + javap, never recalled):**
- 🔴 **Forge has A's first-init-only shape on all five pins** (62.0.9 / 63.0.2 / 64.1.5 / 65.1.5 / 66.1.0): the
  `Screen.java` patch posts `ScreenEvent.Init.Post` inside `if (!this.initialized)`, the re-shown branch is
  `repositionElements()` with no event. `ScreenEvent.Opening` (`getNewScreen()`, cancellable bus) exists on all five,
  posted from `setScreen` (`Gui.java` patch on 26.3) before init. So the Forge smoke adapter moves to `Opening`, as
  NeoForge's did. Its own runs pass today only because no check re-shows the title screen.
- `ConfigScreenHandler.ConfigScreenFactory(BiFunction<Minecraft, Screen, Screen>)` + `getScreenFactoryFor(IModInfo)`:
  the same on all five (the 26.1.x / 26.2+ source differs only in a lambda parameter's name).
  `FMLJavaModLoadingContext.getContainer()` and `ModContainer.registerExtensionPoint(Class, Supplier)`: the same on
  62.0.9 / 64.1.5 / 65.1.5 / 66.1.0 (javap).
- Vanilla widgets on all three nodes (javap of Loom's merged jars): `HeaderAndFooterLayout`, `ScrollableLayout`,
  `LinearLayout`, `CycleButton` (+ `onOffBuilder`), `EditBox` (`setResponder`, `setTextColor`), `StringWidget`, `Tooltip`,
  `Button`. 26.2 / 26.3 only ADD methods (e.g. `ScrollableLayout`'s 4-arg ctor, `EditBox(Font, Component)`), so the
  screen uses the 26.1.2 subset and needs no `//? if` beyond `setScreen`.
- `common`'s main compiles against the merged jar (client classes visible); nothing in it names `net.minecraft.client`
  today. Forge's `Screen.onClose` is patched to `gui.popLayer()`, so the screens send the player back to their parent
  explicitly.
- `SettingsTranslationsTest` holds en_us.json to EXACTLY its expected map, so new UI strings join that map.

**Files:**
```
+ common/src/main/java/com/gmail/nossr50/mc/client/settings/SettingsDraft.java      (Minecraft-free)
    One category's edits over McMMOSettingsSpec: starts from the spec's values; setBoolean / setText (an int or a
    double typed as text, parsed locale-free, held to the row's range); invalid() names each bad row; commit() sets
    only CHANGED rows and saves once, and refuses (IllegalStateException, nothing set) while any row is invalid; no
    change = no save. A draft that is dropped writes nothing: that is Cancel.
+ common/src/main/java/com/gmail/nossr50/mc/client/settings/SettingsScreenText.java  (Minecraft-free)
    The screen's own keys + English (restart note, range hint, invalid-value hint, spec-not-loaded line), read by the
    screen and by SettingsTranslationsTest.expected().
+ common/src/main/java/com/gmail/nossr50/mc/client/settings/McMMOSettingsScreen.java
    The category list (title mcmmo.configuration.title, one button per category labelled by its section key, the
    restart note, Done -> parent) + McMMOSettingsScreen.Category (HeaderAndFooterLayout; a ScrollableLayout of rows: a
    CycleButton per boolean, label + EditBox per number, tooltips from .tooltip + the range; Done = draft.commit() then
    the list, disabled while a row is invalid; Cancel = the list). Spec not loaded = the list says so, no category
    opens, ERROR logged. Only Forge registers it (M4 point 5).
~ common/src/main/resources/assets/mcmmo/lang/en_us.json                            + SettingsScreenText's keys
~ common/src/test/.../SettingsTranslationsTest.java                                 expected() + SettingsScreenText
+ common/src/test/.../config/settings/SettingsDraftTest.java
~ forge/src/main/.../McMMOForge.java                                                hands the context to the client
~ forge/src/main/.../client/McMMOForgeClient.java
    init(context): registerExtensionPoint(ConfigScreenFactory.class, () -> new ConfigScreenFactory((mc, parent) -> {
    ensureSeeded(<config>/mcmmo); return new McMMOSettingsScreen(parent); })), NeoForge's factory body.
~ forge/src/gametest/.../probe/McMMOForgeClientSmoke.java   screens via ScreenEvent.Opening; + the screen check
+ forge/src/gametest/.../probe/McMMOForgeScreenCheck.java
    getScreenFactoryFor(mcMMO) (absent = FAIL) builds a McMMOSettingsScreen; shown over the title screen, current()
    must be it; it lists each category once; EVERY category opens to a Category holding exactly that category's row
    count of controls, Cancel returns to the list; then ruling 4 on Skills' Mining button: flip + Cancel -> sha256 of
    settings.toml unchanged and the spec still true; flip + Done -> the file says mining_enabled = false; flip + Done
    -> true. A failure mid-way puts the spec value back (finally). Back on the title screen.
~ README.md:291, wiki/Optional-Integrations.md:19 (+ whatever the caveat pass finds by the symptom "by hand" /
  "no in-game screen"): Forge = mcMMO's own screen, Mods -> mcMMO -> Config.
```

**Tests (each seen red first):** `SettingsDraftTest`: Cancel (no commit) leaves the file's bytes unchanged; commit
writes only changed rows and the value reads back from a re-loaded file; nothing changed = file bytes and mtime
unchanged; an out-of-range, unparsable, or decimal-for-int text is invalid and commit() refuses with the file
unchanged; "1,5" is invalid (locale-free); a boolean flipped twice is not a change. `SettingsTranslationsTest` covers
the new keys. The screen itself is proven by gate 14 (it needs a running client, as on Fabric and NeoForge), with
three **mutations**, each a real Forge 26.3 client, red at MENU, then restored (sha256 equal): registration skipped;
Done not committing; Cancel committing.

**Proof:** `:common` / `:fabric` / `:neoforge` / `:forge` build x3 nodes, one invocation each (common = C's 1967 / 1963
/ 1963 + the new cases; fabric 54, neoforge 15, forge 21); `client-world-check --self-test`; dev-server-smoke
`--loader forge` settings-off + settings-on x3 nodes (McMMOForge changed); gate 3 `--loader forge --probe` x5; gate 14
`--loader forge` x5 with the screen check; gate 14 Fabric 26.3 + NeoForge 26.3 once (common's main and en_us.json
changed under them). Java processes listed before every server and window phase.

**NOT doing in M27:** search, undo, per-entry reset (NeoForge's screen, M4's NOT list); the screen on any loader but
Forge; any change to the spec, its keys, ids or the catalogue's text; a push; 85.J.

**Rollback:** one commit, `git revert`. Nothing destructive: no file deleted; the screen writes only `settings.toml`
through the spec (SettingsDraftTest compares bytes; the gate restores the value it flipped); gates write only
gitignored `run/` / `build/` dirs.

- **RESULT (M27, session 61, 2026-11-03): every step exit 0. The one stop (ruling 2). NOT PUSHED.**
  - **What landed:** `SettingsDraft` (one category's edits, Done = `commit`, Cancel = drop; locale-free number parsing
    held to the row's range), `SettingsScreenText` (5 UI keys, en_us.json), `McMMOSettingsScreen` + `.Category` in
    common (vanilla layouts and widgets only, one `//? if` for `setScreen`), registered by `McMMOForgeClient` through
    `ConfigScreenHandler.ConfigScreenFactory` (seed first, as NeoForge). The Forge smoke adapter reports screens on
    `ScreenEvent.Opening`; `McMMOForgeScreenCheck` walks all 8 categories and flips Mining (ruling 4). README +
    Optional-Integrations: Forge's screen (Mods → mcMMO → Config, Done / Cancel per section). The caveat grep (by hand /
    no in-game screen / screen yet) found no other stale line.
  - 🔴 **First gate 14 Forge 26.3: FAIL, client exit 0 (no PASS file).** EventBus 7 REFUSES
    `CancellableEventBus.addListener(priority, false, Consumer)` at mod construction ("call addListener(byte,
    Consumer<T>) instead"), so the probe mod never loaded. Fix (one attempt): the base `(priority, Consumer)` overload
    (eventbus 7.0.1 / 7.0.5 / 7.0.6, javap). gotchas.md 2026-11-03.
  - Build + suites, every branch x 3 nodes, one invocation each, exit 0, 0 failed / 0 skipped: common **1975 / 1971 /
    1971** (= C + SettingsDraftTest's 8), fabric 54, neoforge 15, forge 21 on each node. Forge rebuilt (`build`) x3
    after the fix and the mutations: exit 0, 21 each; each node's probe jar holds no `addListener(BZ…)` call, and each
    jar's `Category` holds exactly one `SettingsDraft.commit` call (Done).
  - **Seen red first:** `SettingsDraftTest` 8/0, then three production mutations on 26.3, each restored (sha256 equal):
    commit never saves → `commitWritesTheChangedRowsAndTheyReadBack`; saves with nothing changed →
    `nothingChangedWritesNothing`; range check off → `anInvalidRowBlocksDoneAndWritesNothing` +
    `numbersParseLocaleFreeAndInRangeOnly` (a first run disabled only the min check, `false && A || B`; re-run with the
    whole check off). `SettingsTranslationsTest` red on the missing keys, green after.
  - `client-world-check --self-test`: 68 / 0.
  - **Gate mutations, each a rebuilt jar on a real Forge 66.1.0 client, exit 1 at MENU, then restored (sha256 equal to
    the backup, no MUTATION marker):** M1 registration skipped → "mcMMO registered no ConfigScreenFactory"; M2 Done
    without commit → "Done after flipping mining_enabled to false left the spec at true"; M3 Cancel commits → "Cancel
    after flipping mining_enabled changed …settings.toml or the spec". The client's TOML ends `mining_enabled = true`.
  - Gate 14 `--loader forge` (real client, built jar + probe) x 62.0.9 / 63.0.2 / 64.1.5 / 65.1.5 / 66.1.0: **5/5 exit 0**,
    each "the loader's screen check held", 336 advancements, two worlds, YAML byte-identical. 26.3's log: list `[mcMMO
    Settings, , General, Skills, Effects, Experience, XP Multipliers, Abilities, Anti-Cheat, Skill Level Caps, Changes
    take effect on the next world load., Done]`, two "1 setting(s) saved … [mining_enabled]" lines.
  - Gate 3 `--loader forge --probe` x5: **5/5 exit 0**, PASS 41 / PASS 11, 0 ERROR lines on both boots, YAML compared.
  - dev-server-smoke `--loader forge` settings-off + settings-on x 26.3 / 26.2 / 26.1.2: **6/6 exit 0**.
  - Common's jar content changed under the other loaders: gate 14 Fabric 0.19.5 / 26.3 and NeoForge 26.3.0.99 exit 0;
    gate 3 `--probe` Fabric 26.3 (PASS 9 / 11) and NeoForge 26.3 (PASS 41 / 11) exit 0 (added to the plan's list).
  - Java processes listed before every step: only the Gradle daemon (6444, not stopped), plus two of my own build's
    test forks before the self-test, gone after.
  - Runner: session-61 scratchpad `m27-proof.sh`, `m27-mutate.py`, `m27-mutations.sh`.
  - ⚠️ **Stated gaps:** the screen's number boxes (typing, red text, Done disabled) are proven by `SettingsDraftTest`,
    not on a client: the gate presses only the boolean toggle. Window resize / `rebuildWidgets` keeps a draft but was
    not exercised. The pause-menu route to Forge's Mods list was not opened.
  - ⬜ NEXT: owner review → the next R-am / §85 step (85.J release plumbing is the open one).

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

### Skills imported from `../Minecraft-Template` (2026-10-27): done, local only

Template `48ca808`. **New:** `dev-server`, `mc-port`. **Refreshed:** `build-run`, `code-explore`,
`code-review`, `debug-errors`, `git-github`, `guard-destructive`, `plan-work`, `recall-session`,
`research-docs`, `test-iterate`. Seven of these were still the template's unedited original. The other
three differed only in line endings, except `git-github`: our copy had **lost** the no-AI-attribution
paragraph, and the template version restores it. **Kept ours:** `save-memory`. The template has not
changed it since its first commit, and ours carries the R-n note. **Adapted:** `main` → `master` in
`git-github` and `recall-session`. Both trees are byte-identical. ⚠️ The skill trees are gitignored
(R-n), so this exists in this working copy only. **Not imported, owner call:** the template's
AGENTS.md *Minecraft Mod Development* section, and its `.claude/settings.json` deny on killing java
by name.

---

---

## Other open work — harness and playtest

*Closed items are summarised in one line each; the full reasoning is in the archives.*

**Closed 2026-08-19/20 — do not re-open:** `gradle-key-identity-audit.py` (ship-gate **11**, per-KEY,
closes R-w′) · `brew-smoke.sh` refuses an ambiguous jar glob instead of taking `find | head -1` ·
`combat-egg-control` → `combat-summon-control`, now asserting the **origin stamp** directly rather
than inferring it from XP staying flat · the smoke scorer discovers gated skills from the boot log
instead of grepping one hardcoded skill name (⚠️ the wording in `SkillAvailability#probe` is now an
**interface**, not prose) · the anti-vacuity floor is **derived**, not the constant `3 + sum(...)` it
used to be — exact at 30 when that closed, 36 as of §47, and it moves by itself with every phase
· R-y ruled `README.md`/`wiki/` **into** the identity guard (§24).

- [x] ✅ **THE SPAWN-EGG HALF IS DONE (§46, 2026-08-26) — and the 08-19 verdict was WRONG.**
      `combat-spawn-egg-control` drives a real `mooshroom_spawn_egg` through carpet's `use once`,
      green on `26.2`, both mutations red at exit 1. **Carpet's `use once` places a spawn egg
      perfectly well**; the recorded *"it will not"* was a false conclusion drawn from three correct
      refutations, and the recorded fallback was worse than useless — a **dispenser** yields
      `SpawnReason.DISPENSER`, a DIFFERENT constant, so it would have covered a third origin while
      reporting this gap closed. Full reasoning and the five refuted hypotheses in §46.
      ⚠️ `DISPENSER` was left as the only `PLAYER_PLACED` constant with no harness coverage.

- [x] ✅ **AND SO IS THE DISPENSER HALF (§47, 2026-08-27) — the set is CLOSED.**
      `combat-dispenser-control` loads a real `sniffer_spawn_egg` into a real dispenser and fires it
      with a redstone rising edge, green on `26.2` at **36 passed / 0 / 0**, with **three** mutations
      red at exit 1. The species is `sniffer` and not the mooshroom deliberately: the phase above
      creates a mooshroom of its own, and a probe that can tag the previous phase's mob is a **false
      PASS**. 🔑 M3 (power before loading) turned the rising-edge reasoning from an argument into a
      measurement. **All three constants mapping to `PLAYER_PLACED` — `COMMAND`, `SPAWN_ITEM_USE`,
      `DISPENSER` — now have live harness coverage, and there is no fourth.**

- [ ] 🔴 **THE LIVE PLAY-TEST — owner only. Oldest debt in the queue.**
      **Taming:** shoot a zombie at ~25 blocks with a wolf at your heels in **passive** mode and watch
      it close; then sneak-right-click it with a bone. **Skills tab:** neither the tab, nor a locked
      row, nor the greyed state has ever been seen rendered. Next suspect if a boosted wolf still will
      not close: `FollowOwnerGoal` outranking `MeleeAttackGoal`. **Budget: 3 attempts.**
- [x] ✅ **Manifest debt, piece 1 — CLOSED by §56.4 (2026-08-31).** Shipped as ship gate **12**:
      `probe-bands.py --check`, read-only, validating every record against **every version in
      `supported_minecraft_versions`** rather than `minecraft_version` alone. 7/7 mutations.
      ⚠️ The old wording of this row is corrected in §56.4 and repeated here because this is the copy
      people find: *"only this piece can"* tell a correct manifest from a correct manifest belonging
      to another branch was **FALSE**. §39 measured the `26.x` bands as differing on **zero of 1,424**
      records, so a manifest swapped between them resolves clean on both and this instrument is blind
      there **by construction**. That case is gate **10**'s (`manifest-identity-audit.py`, byte
      identity), and it is already green.
- [x] ✅ **`gameplay-smoke.sh`'s path bridge — CLOSED 2026-08-26 (§43.1).** The three call sites that
      needed a running server (`--commands`, `--check <log>`, `--check --profile`) all executed in the
      `26.1.2` run, which scored 30/30 with the mod-less control failing as it must.
- [x] ✅ **`ci-watch.sh --mutate` on Windows — CLOSED 2026-08-26 (§43.4).** Demonstrated, not
      asserted: 9 cases pass including *"path bridge holds with MSYS conversion OFF"*, and mutation
      **M5** (*hand the raw bash path to a native child*) is caught.

---

## The ship gate — run per band, before every push

**It is a person running ten commands, and that has not changed.** ⚠️ R-r put `release.yml` back on
every branch including `master`, so a push now *builds and runs the suite* again — but that is gate
**1 only**, it runs **after** the push rather than before it, and a red run reports to a tab nobody
watches (**R11**). Run the list first; the workflow is a backstop, never the check.

⏸ **Gates 4 and 12 are SUSPENDED on `mc/26.x` (owner, session 36, 85.E M10):** their code still
assumes one project and one `mc-surface.txt`. They are re-plumbed for per-node manifests at 85.J only if
still wanted. Until then, a run of either one proves nothing.
🪦 **Gates 7, 9, 10, 11 and 13 are RETIRED (R-al, §85.D.0)** along with the weekly `drift-audit.yml`: they kept several live branches in step, and there is now one development branch. **Gate 1 (per push, via `release.yml`) is the only unattended leg left.** The paragraph below is history.
⚠️ **Only gates 1, 7, 9, 10 and 11 have any unattended leg at all, and four of those are weekly.**
Gate 1 fires per push via `release.yml`; gates **7**, **9**, **10** and **11** run from
`.github/workflows/drift-audit.yml`, which GitHub fires **weekly and only from the default branch** —
inert on every band by construction. **Every other gate has no automation whatsoever.**
🔴 **Gates 3 and 14 are MANDATORY before any push that can release — AGENTS.md, owner hard rule
2026-09-29 (§83).** v1.5.0 and v1.5.1 both shipped with *"Gates 1, 3, 4, 5, 6 were NOT run"* written
down, and v1.5.1 left every 26.3 player unable to create or join a world (GitHub #20). A recorded
skip is still a skip.
🔴 **This line said *"Twelve gates are listed"* while gate 13 was MISSING from the list** — referenced
throughout since §78, never given a row (found in §83). A count in prose cannot see a missing row, so
this line no longer carries one: count with
`sed -n '/^## The ship gate/,/^## Risk register/p' TODO.md | grep -cE '^[0-9]+\. '`.
🔴 **This line used to end *"nothing else counts them"*, and that was FALSE when written.**
L114 said *"the **eleven** gates"* (bolded here so this citation does not match the grep below) — 915 lines earlier, stale since §56.4 added gate 12, and found by a
peer session in §64, not by this warning. 🔑 **The countermeasure was attached to the list rather
than to the number that rots**, and it read as sufficient precisely because it sounded like an
inventory. Worse, the stale sentence's *claim* was still true — no gate reads the remote tag list,
gate 12 included — so reading it carefully left you agreeing with it. **Grep the number, not the
noun:** `grep -nE '(eleven|twelve|thirteen|[0-9]+) gates' TODO.md` against
`sed -n '/^## The ship gate/,/^## Risk register/p' TODO.md | grep -cE '^[0-9]+\. '`.

1. `./gradlew --no-daemon --stacktrace build -Pmod_version=$(grep -E '^mod_version=' gradle.properties | cut -d= -f2 | sed 's/-SNAPSHOT$//')`
   — exit 0, suite green. 🔴 **DO NOT MATCH `master`'s TOTAL.** This line read *“count
   matching `master` (~1719)”* long after the real figure passed 1,800 — and the stale number hid a
   second defect in the instruction itself: **per-band counts are SUPPOSED to differ.** §57's
   table — the newest one taken on a SINGLE date, so the only one a comparison may use — spans
   **six distinct totals across the nine** (1,876 ×3 · 1,877 · 1,878 · 1,880 · 1,882 ×2 · 1,884).
   **Differing counts are the evidence each branch ran its OWN suite; a uniform number would be
   the suspicious result.** Read your own branch's `N executed` off the JUnit XML and compare it
   against **that branch's** own last figure. A count that DROPS means something was disabled to
   get there.
   🔴 **NO BRANCH IS EXPECTED TO LEAD, and the claim is direction-agnostic ON PURPOSE.** §23
   recorded bands running *higher* than `master`; on §57's same-date table `mc/1.21.4` (**171 /
   1,884**) is above `master` (**170 / 1,882**) while six bands sit below it. Both readings are
   real, and **either one stated as a rule sends someone to “fix” a branch that is fine.**
   ⚠️ **Do not compare across dates.** `master`'s 1,882 sits above every figure in §56.2's table
   purely because those predate §57 and §56.4 — a cross-date artifact, not a fact about `master`.
   **A figure from one date and a figure from another do not subtract, in either direction.**

   ⚠️⚠️ **The `-Pmod_version` override is NOT decoration.** A bare `./gradlew build` is not what CI
   runs, and that gap is how §10.7 shipped a guard green on all five branches and red on every
   release, blocking every band for a day with nothing reporting it. **A gate that does not reproduce
   the release command cannot certify a release.** ⚠️ Read Gradle's own exit code — `cmd | tail`
   returns *tail's*.

   ⚠️⚠️ **`BUILD SUCCESSFUL` does not mean the suite ran. Grep for `> Task :test`** and confirm it is
   bare — not `FROM-CACHE`, not `UP-TO-DATE`. Caught live: `BUILD SUCCESSFUL in 1m 21s` with
   `> Task :test FROM-CACHE`, about to certify a release on results the invocation never executed.
   ⚠️⚠️ **And a docs-only change leaves `test` up-to-date entirely** — `README.md`/`wiki/` are read via
   `Path.of(...)` and are **not declared Gradle inputs**, so the two doc guards silently do not run.
   **Read the `N executed` line, not the SUCCESSFUL line.** To force it:
   ```
   ./gradlew --no-daemon --stacktrace --no-build-cache cleanTest test -Pmod_version=<resolved>
   ```
   ⚠️ **Check `build/libs/` holds exactly one non-sources jar** before reading a jar name off it.
   `build` never cleans it; ten had accumulated on 2026-08-13. CI is immune (fresh checkout); a local
   `boot-check.sh` glob is not.
2. `python scripts/mixin-allow-audit.py --mc <version> --check` — 61/61. 🔑 **Run this BEFORE gate 1.**
   A `MISMATCH` is a fact to record, not a bug to suppress.
3. 🔴 **MANDATORY before any push that can release (with gate 14).**
   `scripts/boot-check.sh <jar> <version>` — 0 ERROR, 0 mixin failures, canary rejected.
   ⚠️ **Read the exit code: `1` = the mod is bad, `2` = ENVIRONMENT and nothing was proven about the
   mod.** `--self-test` first, as with every gate.
   🔴🔴 **Its `0 ERROR` was VACUOUS until §83 — every recorded run before 2026-09-29 measured
   nothing there.** The regex `\[ERROR\]` cannot match this log's `[thread/ERROR]` format, so it
   printed 0 over logs holding ERROR lines. It now counts the level bracket, excludes exactly one
   line by exact text (the harness's own superflat `No key layers in MapLike[{}]`, which vanilla logs
   with **no mod installed**), prints what it counted, and self-tests both polarities.
   🔑 **It reproduced GitHub #20 on the shipped jar** (exit 1, never reached `Done (`) — it was simply
   not run for v1.5.0 or v1.5.1.
   🔑 **Run it across the whole DECLARED RANGE, not just `minecraft_version`** —
   `scripts/version-sweep.sh` (§61) drives gates 3, 5 and 6 over every entry in
   `supported_minecraft_versions`, resolving each version's fabric-api itself. ⚠️ **That script is a
   DRIVER, not a thirteenth gate** — do not count it as one.
   ⚠️ **`BOOT_CHECK_PORT=<n>`** when something already holds 25565. Until §61 a busy port spent 420
   seconds and then reported exit **1** — the mod is bad — for a purely environmental fact.
4. `python scripts/config-id-audit.py --self-test` **then** `--check` — **0 dead-everywhere**,
   over **875 references / 26 sections / 7 files** as of §50. Reads the committed
   `scripts/mc-ids.txt`, so it needs no local Loom cache.
   ⚠️ **Cherry-pick `extract-mc-ids.py` + `mc-ids.txt` together** — the audit imports the generator's
   parser and refuses to run without it.
   ⚠️ **Two unresolved-on-control rows are CORRECT and must stay** — the `Chain`/`Iron_Chain` pair in
   `config.yml` and `experience.yml`. Exactly one of each pair is live per version; that is the
   both-names pattern working, and only DEAD-EVERYWHERE is a defect.
   🔑 **Since §50 this gate has a second, unattended leg**: `ConfigYamlBonusDropsTest` asks the
   **live registry** the same question inside gate 1, on every push, on every band. The script is
   still the only half that can compare *across* versions, so neither replaces the other.
   ⚠️ **It fails closed on an unclassified `Bonus_Drops` sub-section.** Adding one to `config.yml`
   without a `BONUS_DROP_KIND` entry refuses the run rather than skipping the section — trace the
   skill's bonus-drop seam and record BLOCK or ITEM. Note the kinds do **not** match
   `experience.yml`'s: both call Smelting an ITEM, but this file keys it on the furnace **result**
   and that one on the **input**.
5. `scripts/brew-smoke.sh` — passes **with** its vanilla control failing.
   ⚠️ **`BREW_SMOKE_PORT=<n>`**, as gate 3. 🔴 **And read the exit code here too, which until §61 you
   could not:** `both` mode captured each run's output with `$( )` and never read `$?`, so an
   ENVIRONMENT refusal was discarded and the run reported `❌ mcMMO did not brew` — having also
   printed `✅ mcMMO consumed the ingredient` about a server that never started. It now exits **2**.
   ⚠️ **The mcMMO config is regenerated every run as of §61.** It used to persist, and because the
   work dir is keyed on `$mode` rather than `$MC`, one 2026-08-14 tree served all sixteen versions.
6. `scripts/gameplay-smoke.sh` — **36 passed / 0 failed / 0 inconclusive** on `master`, and
   `GAMEPLAY_SMOKE_CONTROL=1` must **fail**.
   ⚠️⚠️ **The control run INVERTS its exit code**: **0** means it failed as it must, **1** means it
   PASSED without mcMMO and the scenario discriminates nothing. A driver that assumes the ordinary
   convention brands every correct control vacuous.
   ⚠️ **`GAMEPLAY_SMOKE_PORT=<n>`**, as gates 3 and 5.
   ⚠️ **This number moves whenever a phase is added, and it went stale unnoticed once already** — it
   read `29/29` through both §46 (+3) and up to §47 (+3), i.e. the caveat-expiry pass missed it twice
   because the phase commits touched the scenario file and not this line. The total is
   `3 + <version gates the boot log declares> + sum(len(up) + len(flat))` over the phase table, so a
   band declaring a different number of gates legitimately differs by that much. **Read the count out
   of `PHASES` rather than trusting this line**, and a total *below* the floor is the scorer's own
   anti-vacuity failure, not a phase failure.
7. 🪦 **RETIRED (R-al, §85.D.0)**: the script is deleted. Recover it from `dee3c01d8` if a second live development branch ever returns. The text below is kept as history. `python scripts/expected_bands.py --self-test` **then** `--verify`, **then**
   `python scripts/drift-audit.py --self-test` **then**
   `--master master --require-bands "$(python scripts/expected_bands.py --count)"` — **0 MISSING on
   every band**. ⚠️ It audits `origin/master`, so **push first, then audit**.
   🔑 **§64.3: the floor is declared once, in `scripts/expected-bands.txt`.** `--verify` is the
   half a count cannot do — it catches a **renamed** band, which leaves the count untouched.
   ⚠️⚠️ **It cannot see a docs-only commit** (Phase 21, defect B): docs are excluded from
   `PROPAGATABLE_PREFIXES` by design, so a docs edit propagates **iff its commit also touched `src/`**.
   Five bands once documented Agility as live while their jars had it retired, and the auditor printed
   *"No drift"* with **unchanged counts** throughout. A green run is not evidence about docs.
8. `scripts/ci-watch.sh --mutate` **then** `scripts/ci-watch.sh HEAD` — **after** the push; the only
   gate downstream of it. ⚠️ **Run it FROM the branch you pushed**, or it fails closed at exit 3
   (*cannot tell*). `CI_WATCH_BASE=<sha before the push>` is the override when the reflog is gone.
9. 🪦 **RETIRED (R-al, §85.D.0)**: the script is deleted. Recover it from `dee3c01d8` if a second live development branch ever returns. The text below is kept as history. `python scripts/manifest-identity-audit.py --self-test` **then**
   `--require-bands "$(python scripts/expected_bands.py --count)"` —
   **0 collisions**; every branch's `scripts/mc-surface.txt` distinct.
   ⚠️ **Defaults to `origin/**`, so push first — or pass `--local`.**
   ⚠️ **Exit 2 is not a pass** — fewer than two branches means zero pairs compared.
   🔑 **Distinct is not correct.** Six manifests that all differ can all six be wrong.
10. 🪦 **RETIRED (R-al, §85.D.0)**: the script is deleted. Recover it from `dee3c01d8` if a second live development branch ever returns. The text below is kept as history. `python scripts/branch-file-identity-audit.py --self-test` **then**
    `--require-bands "$(python scripts/expected_bands.py --count)"` —
    **0 differing paths**. The **inverse** of gate 9: `AGENTS.md`, `.gitignore`,
    `.github/workflows/*.yml`, `scripts/**` and — since **R-y** — `README.md` + `wiki/**` are one
    artifact every branch shares.
    ⚠️ **A gate-10 failure names a difference, not a culprit.** Decide which side is *correct* before
    converging: rule 1 says `master` usually is, but R-y's first run found the opposite — `master`
    and five bands carrying a wiki sentence that was **false**, fixed on `mc/1.21.1` alone.
    ⚠️ **`README.md` and `wiki/Installation.md` also carry the support-floor sentence that
    `BandDocsMatchRealityTest` requires to sit strictly below every version the branch ships.** One
    value (`1.20.6`) satisfies all seven **only while no band ships below `1.21`** (R-x). If that
    changes, those two files leave gate 10 in the same change — see the R-w′/gate-9 shape.
    ⚠️⚠️ **Gates 9 and 10 hold opposite invariants over `scripts/`.** `mc-surface.txt` must be
    **distinct** (gate 9) and is therefore **excluded** from gate 10. If it ever appears in both sets,
    no state satisfies both and nothing can ship. **Do not resolve a gate-10 failure by widening its
    exclusion list.**
    ⚠️ **Exit 2 is not a pass**, and this gate has an extra way to hit it: an empty path set means the
    include globs matched nothing.
    🔑 **Identical is not correct.** Six copies that agree can be six copies of the same wrong file.
11. 🪦 **RETIRED (R-al, §85.D.0)**: the script is deleted. Recover it from `dee3c01d8` if a second live development branch ever returns. The text below is kept as history. `python scripts/gradle-key-identity-audit.py --self-test` **then**
    `--require-bands "$(python scripts/expected_bands.py --count)"` —
    **0 violations**. The **per-KEY** guard (**R-w'**), and the reason it is a third script rather
    than a flag on gate 9 or 10: `gradle.properties` is the one shared file that can never be
    compared whole. `mod_version` must be **identical** on every branch (R-p) while
    `minecraft_version` must **differ** (R-a) — so gate 7 excludes the file and gate 10 cannot demand
    it, and the gap between them was exactly one key wide.
    🔴 **The failure it catches is silent:** a band left behind on `mod_version` hits R-t's stale-
    version gate and simply **stops releasing**, in a repo where a red release run is already the
    normal outcome of an ordinary push. §23 found it by hand; a table in this file was the only check.
    ⚠️ **Defaults to `origin/**`, so push first — or pass `--local`.**
    ⚠️ **Exit 2 is not a pass** — fewer than two branches means zero pairs compared.
    ⚠️ **It fails closed on an UNCLASSIFIED key only when that key DIFFERS between branches.** A new
    key that agrees everywhere is not reported, deliberately: a rule demanding every tuning knob be
    classified is one nobody maintains.
    🔑 **Agreement is not correctness.** Seven branches agreeing on `mod_version` proves they agree —
    not that the number is right, and not that anything released. `gh release list` is still the only
    thing that answers that.

12. `python scripts/probe-bands.py --self-test` **then** `python scripts/probe-bands.py --check` —
    **exit 0**. Every record in this branch's `mc-surface.txt` must resolve against the merged jar of
    **every version in `supported_minecraft_versions`**, not just `minecraft_version` (§56.4).
    🔑🔑 **The old single-version control is the defect this replaces.** `mc/26.1.2` ships to `26.1`,
    `26.1.1` and `26.1.2` and validated **only the last** — so a manifest naming a symbol that does
    not exist on `26.1` passed the probe, passed the build, passed the suite, and reached players as
    a `NoSuchMethodError`. **Two internally consistent facts with nothing joining them**, the fifth
    instance after §50, §52, §55 and §56.3.
    ⚠️ **An ABSENT on the primary and an ABSENT on a secondary are DIFFERENT findings** and the
    script says which: on `minecraft_version` the mod demonstrably compiles, so an ABSENT is a bug in
    the probe (`PROBE IS UNTRUSTWORTHY`); on any other declared version nothing compiles anything, so
    an ABSENT is a real shipping defect (`SHIPPING DEFECT`). Do not collapse the two.
    ⚠️ **`--check` is READ-ONLY, and that is load-bearing.** A bare run writes the tracked
    `plans/BAND_TABLE.md`, so a gate falling through to the writer would regenerate its own subject —
    the P16-1 defect. Proved read-only across a *failing* run, not just a passing one.
    ⚠️ **`--check` refuses `--allow-control-failures`** (exit 2). A gate that can be told to pass is
    not a gate.
    ⚠️ **A declared version whose jar is not Loom-cached is REFUSED (exit 3), never skipped** — a
    skipped control reads as a clean run, which is how §37 printed *"No drift"* over an exit of 2.
    ⚠️ **Exit 1 means `minecraft_version` is not in `supported_minecraft_versions`** — the branch
    compiling against a version it does not claim to ship to. Fix `gradle.properties`, not the script.

13. 🪦 **RETIRED (R-al, §85.D.0)**: the script is deleted. Recover it from `dee3c01d8` if a second live development branch ever returns. The text below is kept as history. `python scripts/build-gradle-identity-audit.py --self-test` **then**
    `--require-bands "$(python scripts/expected_bands.py --count)"` — **exit 0**. `build.gradle` and
    `settings.gradle` byte-identical on every live band **except** where a declared, reasoned rule
    says otherwise (the Loom plugin id, the yarn mapping/`mod*` configurations, `tagBoundTest`).
    Fails **closed** by construction: an undeclared difference matches no rule and diverges.
    ⚠️ Prefers **remote** refs — `--local` before a push, or run it in a local clone.
    ⚠️ **Exit 2 is not a pass.** 🔴 **A rule is a SPECIFICATION, not a mute button** — a rule matching
    nothing is reported STALE, and the residue must clear `--min-residue` or the run refuses.
    *(§78 added this gate; it had no row here until §83 — see the note above the list.)*

14. 🔴 **MANDATORY before any push that can release.** `scripts/client-world-check.sh --self-test`
    **then** `scripts/client-world-check.sh` — **exit 0, on every band being released.** The **real
    game client** creates a **new** singleplayer world with mcMMO loaded, joins it, and asserts
    mcMMO's session is that world's server and the joined player has an mcMMO profile (Fabric client
    game test, `./gradlew runClientGameTest`, `src/gametest/`). **A game window opens — that is the
    point.** ~1.5 min on `master`.
    🔑 **This is the gate GitHub #20 needed.** Gate 3 did reproduce #20 on a server, but a server is a
    proxy for the game: it cannot see a client mixin, a renderer, a screen, or the create-world flow.
    ✅ **Converse-checked on the #20 defect itself (§83):** with the pre-fix `root.json` it must exit
    **1**; with the fix, **0**.
    ⚠️⚠️ **Gradle's exit code is NOT the verdict.** Exit 0 without the test's PASS marker is a run that
    tested nothing — an entrypoint that was never found runs zero client tests and exits cleanly —
    and it **FAILS**. A PASS marker followed by a crash also fails.
    ⚠️ **Exit 2 = the game never launched; nothing proven.** Never a pass. If the harness truly cannot
    run, a person launches the game by hand with the built jar — **Create New World**, join, `/mcstats`
    — and records that instead. Never skip.
    ⚠️ **Scope, stated:** `minecraft_version` only, from the source tree. Gate 3 on the **built jar**
    is what proves the artifact, and `version-sweep.sh` covers the rest of the declared range.
    ⚠️⚠️ **The live bands span FOUR generations of Fabric's client game-test API** (4.3.5 · 5.1.0 ·
    6.0.0 · 6.0.7 as of §83). The test uses only calls all four have; a newer call compiles on
    `master` and breaks the older bands, where this gate then reports exit 2. javap it on all four
    before adding one — the test's javadoc lists what is common.

⚠️⚠️ **Nothing checks that these REMEDIES compose.** Phase 20: `MSYS2_ARG_CONV_EXCL='*'` — prescribed
by this repo's own gotchas for the Phase-18 `rev-parse` trap — silently turned two gate steps off. **A
test run in the shell that hides the bug proves nothing.**

---

## Risk register

✅ **R14 — CLOSED on `master` 2026-08-26 by §45**, and **pushed + released at `v1.3.1`** on all
nine branches by §49. Mockito's agent is now installed at VM start via `-javaagent`, so
`PremainAttachAccess` returns at **step 1** and never reaches `ByteBuddyAgent.install()`. Proved by
mechanism, not by one green run: the *"Mockito is currently self-attaching"* line and the dynamic
agent-load warning are **absent from all 166 files** in `build/test-results/test/`, where they were
present before. Guarded by `MockitoAgentPreinstalledTest`, 4/4 mutations observed.
🔴 **The remedy recorded below was WRONG, and wrong in the direction that hides the defect.**
`-XX:+EnableDynamicAgentLoading` is compared against a warning string at step 3 and is **never
consulted at step 4**, which self-attaches regardless — it silences the only visible tell and leaves
the race running. The guard now asserts that flag is **absent**. The original text is kept below
because the diagnosis was right and only the fix was wrong.

🆕 **R14 — the suite flakes at ~24% of tests, and the flake is indistinguishable from a regression.**
Byte Buddy's inline mock maker attaches an agent per test fork through an external helper process;
`maxParallelForks = 4` races it. Measured 2026-08-25 on `mc/1.21.10`: **449 of 1846 red**, then
**1846/0** on a clean re-run of the same commit. **Not caused by the Mockito bump** — the inline
mock maker is the 5.x default in `5.14.2` too. `release.yml` runs this suite on every push, where a
red run is already the normal outcome, so the failure mode is that a REAL regression gets re-run
away as "probably the flake". Remedy (`-XX:+EnableDynamicAgentLoading` or fewer forks) touches
`build.gradle`, which is inside `release.yml`'s `paths:` filter — same deferral shape as R-aa.


| # | Risk | State |
|---|---|---|
| R1 | Band count makes "all versions" unviable | ✅ **CLOSED AGAIN by R-x (2026-08-20).** R-v had re-opened it at ~11 bands; the `1.20` line is withdrawn, so ✅ **CLOSED HARDER by §69 Phase D (2026-09-22) — and by SHRINKING the audited set, not the shipped one.** This row read *"8 branches today … 9 once `26.1.x` is cut"*; the count reached **ten** and then stopped mattering. Six `1.21.x` bands are **archived** — kept and downloadable, no longer propagated to — so the quantity that drives cost is **4 live bands**, not the branch count. ⚠️ **Re-opens the moment a band is un-archived or the floor moves**, and un-archiving costs every missed back-port in the same change |
| R2 | CI time explodes | **Downgraded** — branches build independently. Trigger: ~30 min per band |
| R3 | Version-specific code leaks into skill logic | ✅ **CLOSED** — 26 → 0 leak sites; `PlatformBoundaryGuardTest` held on two real API breaks |
| R4 | Silent mixin misbinding via dropped `@Slice` | ✅ **CLOSED** — `allow = N` on all 61 injectors, measured from bytecode |
| R5 | Item-ID drift silently disables config rows | ✅ **CLOSED** — `config-id-audit.py` off a committed registry manifest, plus two per-band tests. ⚠️ Stays closed only while the manifest is **cherry-picked, never regenerated per band**. ⚠️ R-v's requirement to regenerate it for `1.20.x` is **withdrawn (R-x)**. `26.x` will still need its own regeneration, under **official** names — see 9.3 |
| R6 | Component-API cliff needs reimplementation | ✅ **CLOSED BY SCOPE (R-x, 2026-08-20)** — closed by moving the range, not by solving it. R-v had re-opened it at full height and the reasoning was sound: below `1.20.5` the DataComponents API does not exist at all, and 19 `DataComponentTypes` records plus the entire `ItemEnchantmentsComponent` layer have no predecessor there — only a different data model. **That cliff now sits outside the supported range**; every in-scope version has components. ⚠️ **Re-opens at full height the instant anyone proposes a floor below `1.20.5`.** The measurement is preserved in §22; the cost is not, because it was never taken |
| R7 | Live playtest disrupted | ✅ Phase 0 tag + instance backup |
| R8 | A fix lands on `master` and is silently never back-ported | ✅ **RETIRED with its subject (R-al, §85.D.0):** one development branch (`mc/26.x`), every other band frozen, so there is nothing to back-port to. It re-opens if a second live branch returns, and its guards come back from git with it. History: 🟡 **DOWNGRADED, not closed.** All three legs exist: the convention, `drift-audit.py`, and the weekly run — which fires only from `master` and has now fired unattended (run `32005557735`). ⚠️ **The unattended leg is weekly and reports to a tab nobody opens (R11)**, so between a commit and the next Monday detection is still *"somebody remembers"*. **Each new LIVE band multiplies this** — ⚠️ the numbers that stood here (*"7 today, 8 once `26.x` lands"*) are spent: it is **4 live** of ten branches since §69 Phase D, and the floor now comes from `scripts/expected-bands.txt` (a **set**, not a hand-typed count) rather than being raised per cut |
| R9 | A fix outside `src/` never reaches a band, and the docs deny a band that ships | 🟡 **RE-OPENED IN PART by Phase 21.** R9a (propagation of `scripts/`+`.github/`) and R9b (`BandDocsMatchRealityTest`) both hold. But Phase 21 found a **third** hole: **a docs edit propagates iff its commit also touched `src/`** — the effective policy was never *"docs are not propagated"*, it was a coin flip that reads as a deliberate exclusion in every document describing it. ⚠️ `BandDocsMatchRealityTest` is not broken and **could never catch it**: it asks *"is what this branch's docs say true HERE?"* and was correctly green on all five. **Cross-branch equality is not correctness; correctness-per-branch is not equality.** The open owner call in *Other open work* is the candidate fix |
| R10 | Two branches resolving to the same `minecraft_version` | 🟡 **DISCHARGED FOR NOW, and the reason it was thought LIVE is itself the lesson.** Measured 2026-08-24: `origin/master` is at `26.2` and `mc/1.21.11` is **absent from the remote**, so no two branches share a value. ⚠️ **That measurement is spent — `mc/1.21.11` HAS been pushed, and `master` has moved to `26.3` with `mc/26.2` cut beneath it.** Re-measured 2026-09-23 (§82): the ten branches hold ten distinct `minecraft_version` values, so R10 is discharged **again, for a different reason**. 🔴 **It is not the same hazard it was.** The live collision risk is now the `Latest` **release badge**, which has been won by the wrong band **twice** (§80, §81) — a separate open row. The plan had asserted for four days that both sat at `1.21.11` — true when written, false the moment `master` was pushed at `26.2`, and nothing reported the change. ⚠️ **It re-arms the instant `mc/1.21.11` is pushed**, which is why the two must diverge *before* either goes out. The tag-reaping sweep is live on every branch, `release.yml` detects a collision and emits a `::warning::` — deliberately not a failure, so **nothing stops it** |
| R11 | A band's release fails and nobody finds out | 🟡 **DOWNGRADED, still open.** It has happened once: §10.7 failed **four** band releases and was invisible for a day behind green local builds, a green ship gate, a green drift audit and a clean `git status`. `scripts/ci-watch.sh` (gate 8) reports four states rather than a boolean, because *"I could not see a run"* and *"the run passed"* are the two R11 conflates. ⚠️ **It is still a person running a command. A real close needs a notification, not a workflow** |
| **R12** | **A skill is inert on a band and nothing says so** | 🟡 **MITIGATED 2026-08-19 (§22.1).** `SkillAvailability` now carries a **skill → required-id-paths** map rather than one field per skill; `MACES` is gated alongside `SPEARS`, and gating the next one is a single `GATED` entry with no call-site edit. The javadoc claim that every other skill *"predates the floor of the supported range"* is gone — it was load-bearing prose and R-v falsified it in a day. ⚠️ **R-x makes that sentence true again and it stays out**: it was only ever true by accident of the floor. Proven by 21 tests (was 15), and by mutation: making the gate dead (`return true`) reddens exactly the 4 wiring tests. ⚠️ **The registry-driven test did NOT fail under that mutation** — this band has both items, so only the `setSupportedForTesting` seam reaches the disabling half. Vacuity confirmed empirically, not argued. ✅ **Residual 1 — CLOSED by §64.2 (2026-09-10).** It read *"the map is still a hand-maintained list; a NEW skill whose items postdate the floor is added to `PrimarySkillType` and to nothing else, and nothing goes red. Auditing skills against required ids is not yet mechanical."* `UNGATED` + `SkillGatePartitionTest` make the ungated case an explicit claim: every constant must be in exactly one of the two sets, checked by a pure function over an **injected** universe so the rejection cases can build the state a new constant creates — which cannot be manufactured on a live enum, the reason a values()-walking test could pass forever without being able to fail. 🔑 It caught `WOODCUTTING` on its first run (26 constants, not 25). ⚠️ **The map is still hand-maintained**; what is now mechanical is that forgetting it is LOUD. ⚠️ **Residual 2 (R-x):** with the `1.20` line withdrawn, the `MACES` entry can never fire on any in-scope version — the only row that still exercises the gate on a real band is `SPEARS` |

---

## Carried debt (open items only — closed rows are in the archives)

- [x] ✅ **The six `v2.2.050` tags — CLOSED by §63 (2026-09-10). Provenance settled, tags deleted.**
      They were an ordinary **moving release tag**, not an anomaly. `mod_version` **was**
      `2.2.050-SNAPSHOT` (upstream mcMMO's Bukkit number, borrowed); **R-s** retired it on 2026-08-18.
      🔑 **Why they sat on unrelated August commits:** R-s records that the tag step *force-deletes
      and re-pushes the ref*, and `mc<VER>-v2.2.050` was **re-used on every push for roughly a month**
      because nothing forced a bump. A tag that is re-pointed on every push is not a release marker;
      it lands wherever that push's HEAD was. R-s's own note measures `mc1.21.11-v2.2.050` as
      *local `f18cbef82` vs origin `44e3dc1d0`* — and `44e3dc1d0` is **exactly** where this clone's
      copy pointed, so what survived here was the origin side of that very measurement.
      🔑 **Why the remote is clean and the local copy was not:** R-s's reap sweep retired each band's
      `2.2.050` release *and its remote tag* automatically, and **`git fetch` never deletes a local
      tag** without `--prune-tags`. Nothing pushed, nothing outward-facing.
      ⚠️ The old text warned *"deleting a tag DRAFTS its release"*. True in general, **inapplicable
      here** — no remote tag, no remote release, so there is nothing to draft. Stated rather than
      assumed, because this repo already collected six orphaned drafts making that mistake.
      ↩️ **Undo:** `git tag mc1.21.3-v2.2.050 f3ef33c0c` · `mc1.21.4 4b2716be6` · `mc1.21.5 edd7a8932`
      · `mc1.21.8 6c4ec8db4` · `mc1.21.10 1608d5084` · `mc1.21.11 44e3dc1d0`. All six commits are
      reachable from a live branch, so the delete orphaned nothing (verified for all 62, not just six).

- [x] ✅ **CLOSED by §66 (2026-09-14) — both sites on the immune form, and two guards where there were none.** The CR-strip at `gameplay-smoke.sh:466` was one REFACTOR from a silent catastrophic
      no-op** (raised by §63, 2026-09-10, jointly with a peer session).
      🔴 **The shipped code is CORRECT — this is a latent hazard, not a defect.** `line="${line%$'\r'}"`
      strips properly at top level. **Move that same line inside a command substitution and it becomes
      a silent no-op**, because an unquoted `$'\r'` re-lexes to EMPTY inside `$( )`, so `${line%}` strips
      an empty suffix. Measured: top level `73746f70 0d` → `73746f70`; nested → `73746f70 0d` unchanged.
      Same syntax, same exit status, **no error**.
      🔴 **The symptom is the documented catastrophic one.** That line's own comment records that the
      harness's first run *"lost every `gamerule`, every `mine continuous` and every `attack
      continuous`"* — brigadier reads `false\r` as an invalid boolean — while commands with a greedy
      last argument still went through, **so the run looked like a partly-working scenario rather than
      a broken pipe.** A green-ish smoke run is the failure mode.
      ⚠️ **Second site: `gen-milestone-advancements.sh:272`**, identical construct.
      ✅ **`ci-watch.sh:423-425` is NOT affected** — it strips `$'\t'`, and **TAB survives the re-lex**;
      measured, nested and top level both yield `field`. Only **CR** is discarded. Do not "fix" those.
      ✅ **The immune form, if the code must move:** hold the CR in a variable —
      `CR=$(printf '\r'); line="${line%"$CR"}"` — measured correct **nested and at top level**.
      🔑 **Why this is a row and not a footnote: nothing in this repo asserts that the strip strips.**
      No test, no gate. Tidying that line into a shared helper called via `$( )` is an ordinary,
      well-intentioned refactor, and every instrument would stay green.
      ✅ **Not a hazard for `prop()`** (`boot-check.sh:27`, `brew-smoke.sh:53`, `gameplay-smoke.sh:307`):
      `gradle.properties` is 100% CRLF, but that is **output**-side, where `$( )` strips only the
      trailing `\r`\n` — and MSYS `grep` has already stripped the CR from the line it emits, with
      `tr -d '[:space:]'` as an explicit second guard. **Argument side and output side behave
      OPPOSITELY**; see `.agent/memory/gotchas.md` under 2026-09-10.
      ✅ **Closed by:** `ShellCrStripHazardTest` (shape, whole `scripts/` tree, 5 cases) +
      four `gameplay-smoke.sh --self-test` cases (behaviour, nested AND top level) + two
      `MilestoneAdvancementResourcesTest` cases (the second site has no self-test, so its
      strip is asserted through its OUTPUT). ⚠️ **The guard only works because `build.gradle`
      now declares `scripts/**/*.sh` a `:test` input** — measured: without it a real violation
      is a CACHED PASS. See §66.

- [x] ✅ **CLOSED 2026-09-22 (§71.10) — 65 deleted, not 56. Local 75 → 10, and the local tag set now
      equals the remote set exactly.** Owner-authorised in the moment, with the **re-measured** count
      on the table rather than the one written here.
      🔑🔑 **The count was wrong in the row that exists to warn that counts go wrong.** 6 → 62 → 56 →
      **65**: four numbers for one defect, and the row's own text already said *"a carried row naming
      a specific defect is a lower bound, never a count."* **Reading that sentence is not the same as
      applying it** — the fix was to re-measure before asking, which is what made the authorisation
      honest.
      ✅ Five gates run in full; undo is `scratchpad/UNDO-s10-tags.txt` (65 exact `git tag` lines, all
      commits reachability-checked, 0 unreachable). 🔴 `--prune-tags` was not used and must never be.

- [x] ⬜ **Original row, kept for the reasoning:** 56 MORE stale local-only tags, same cause — owner's call, raised by §63 (2026-09-10).
      🔑🔑 **"Six" was a lower bound, and the count was never the finding.** Measured:
      `comm -23 <(git tag -l | sort) <(git ls-remote --tags origin | sed 's|.*refs/tags/||' |
      grep -v '\^{}' | sort -u)` returns **62** — the six `v2.2.050` plus **56** superseded release
      tags (`v1.0.0` … `v1.3.3`) the reap sweep retired on the remote and nobody pruned locally.
      **Local 71, remote 10.** This is the same shape as the `config.yml` row that understated its
      defect by 26×: *a carried row naming a specific defect is a lower bound, never a count.*
      ⚠️ **Not deleted, deliberately** — the owner authorised the six, and 62 is a different blast
      radius than 6. All 62 were reachability-checked (0 unreachable), so the delete is safe whenever
      it is wanted. 🔴 **Do NOT reach for `git fetch --prune --prune-tags`**: it re-queries the remote
      and deletes whatever is not in the answer, so a network hiccup returning an empty tag list
      deletes **all 71**. Freeze the list to a file, read it, delete from the frozen list.
      ✅ **The other direction is CLOSED:** `mc26.1.2-v1.3.4` was on the remote and un-fetched here;
      §63 fetched it, so the local set is no longer missing anything (`comm -13` returns 0).
      🔑 **The lesson is about the INSTRUMENT and outlives the counts.** `git tag --list` was wrong in
      **both** directions at once — 62 tags the remote did not have, one it did — which is why it is the
      wrong instrument for *"what shipped"* even now that the two agree. **Agreement today is not a
      property of the instrument.** `git ls-remote --tags origin` is the instrument. A local tag list
      answering a question about releases is how §57 nearly missed a band being a release behind.
      ⚠️⚠️ **This row's own text was stale within the hour, and §63 wrote it that way:** the
      *"was never fetched here"* sentence was authored **before** the same session ran the fetch that
      falsified it. 🔑 **A fix and the sentence describing it are two separate writes, and only the
      first one is on anybody's checklist** — which is the whole reason the caveat-expiry pass greps for
      the **symptom** rather than the file just edited. Caught by a peer session re-reading the diff.
- [x] ✅ **CLOSED by §60 (2026-09-01) — all seven now boot, brew and play, and with §59's nine primaries that is ALL 16 declared versions.** Every one scored gate 3 clean, gate 5 with its vanilla control discriminating, and gate 6 **36 / 0 / 0** with a meaningful control. 🔑 **Closing it required a script change, not just runs**: `brew-smoke.sh` could only read `gradle.properties` (`2e29ec0cd`). 🔴 **And the sweep found a THIRD instance of the class** — `gameplay-smoke.sh` warned that a run would fail without fabric-api and then ran it, turning five environment failures into “the mod is bad” **and making their controls vacuous** (`801afafdd`). The original row read:
      Raised by §59, measured across all nine `supported_minecraft_versions` (2026-09-01):

      | band | declared | primary | NEVER exercised by gates 3/5/6 |
      |---|---|---|---|
      | `mc/26.1.2` | `26.1, 26.1.1, 26.1.2` | `26.1.2` | **`26.1`, `26.1.1`** |
      | `mc/1.21.8` | `1.21.6, 1.21.7, 1.21.8` | `1.21.8` | **`1.21.6`, `1.21.7`** |
      | `mc/1.21.10` | `1.21.9, 1.21.10` | `1.21.10` | **`1.21.9`** |
      | `mc/1.21.3` | `1.21.2, 1.21.3` | `1.21.3` | **`1.21.2`** |
      | `mc/1.21.1` | `1.21, 1.21.1` | `1.21.1` | **`1.21`** |

      `master`, `mc/1.21.11`, `mc/1.21.5` and `mc/1.21.4` declare exactly their primary and are
      genuinely covered. **§59 ran all nine bands green — at `minecraft_version` only.**
      🔑🔑 **This is §56.4's defect reappearing in three more gates, and that is the point.** §56.4
      found *"the manifest control validated ONE version while a band ships a RANGE"* and fixed it
      **for `probe-bands.py` alone** (gate 12, which now spans `supported_minecraft_versions`).
      Gates **3, 5 and 6 still mean per-PRIMARY-VERSION while calling themselves per-band.**
      **Fixing an instrument does not fix the CLASS.** A player installing the band's jar on `1.21.6`
      — which the release page tells them is supported — is running a configuration no gate has ever
      executed. ⚠️ **It is also not hypothetical for `26.1`/`26.1.1`**: those two were the exact pair
      §56.3 found gate 4 was blind to on a shipped band.
      ✅ **Mechanically closable — measured, not assumed.** Every one of the seven has fabric-api
      builds on `maven.fabricmc.net` (`1.21`→23, `1.21.2`→15, `1.21.6`→27, `1.21.7`→4, `1.21.9`→24,
      `26.1`→34, `26.1.1`→3), and gates 3 and 6 already take `<jar> <MC> <loader> <fapi>` as
      arguments, so they need no change at all — only driving.
      🔴 **Gate 5 is the one that cannot**: `brew-smoke.sh` reads `minecraft_version`,
      `loader_version` and `fabric_version` from `gradle.properties` with **no override**, so it can
      only ever test a band's primary. Its two siblings take them as arguments. Closing gate 5's half
      means giving it the same three arguments — a real change to a shared script, and therefore a
      cherry-pick to all nine branches under the identity guard.
      ⚠️ **Do not close this row by running gates 3 and 6 alone and calling the range covered** —
      that is the same "one instrument fixed, class still open" move this row exists to name.

- [x] ✅ **`-Xmaxerrs` — CLOSED 2026-08-26 (§44).** Lifted to 10,000 on `master` (`ee1340bd7`) and
      cherry-picked to all eight bands; all nine built green. Guarded by `CompilerErrorCapTest`,
      which reads the **resolved `compileJava` args**, not `build.gradle`'s text. ✅ **Pushed and
      released at `v1.3.1`** on all nine branches (§49).
- [x] ✅ **`mc/26.1.2`'s boot check and gameplay smoke — CLOSED 2026-08-26 (§43.1),** before the
      band was ever pushed: boot-check **exit 0** (0 ERROR, 0 mixin failures) and gameplay smoke
      **30 passed / 0 failed / 0 inconclusive**, with the mod-less control failing as it must.

- [x] ✅ **R14's suite flake — CLOSED 2026-08-26 (§45).** Mockito's agent is installed at VM start
      via `-javaagent` on `master` (`b92be8721`) and cherry-picked to all eight bands; all nine built
      green with the self-attach warning gone from every result file. Guarded by
      `MockitoAgentPreinstalledTest`, which reads **this JVM**, not `build.gradle`'s text. ✅
      **Pushed and released at `v1.3.1`** on all nine branches (§49).
      ⚠️ R14's originally-recorded remedy (`-XX:+EnableDynamicAgentLoading`) was **wrong**: it is
      compared against a warning string and never reaches the self-attaching call. Do not re-add it.

- [x] ✅ **Manifest debt piece 1 — CLOSED by §56.4 as ship gate 12.** Piece 2 shipped as
      `scripts/manifest-identity-audit.py` (Phase 18).
      🔑 **This row and *Other open work* disagreed — one ⬜, one ✅ — and the disagreement was
      resolved by reading the CODE, not by trusting the more recently edited row.** Piece 1 asked to
      *“validate manifest symbols against the band's merged jar; refuse a manifest naming a symbol
      the band does not have.”* `probe-bands.py --check` resolves every `mc-surface.txt` record
      against the merged jar of every declared version and returns **exit 3** with `❌ SHIPPING
      DEFECT` when one is absent. That is the mechanism, and it is **wider** than asked (every
      version in `supported_minecraft_versions`, not just the primary).
      🔴 **But the row's stated RATIONALE was false and does not close with it.** It claimed *“only
      this piece can”* tell a correct manifest from a correct manifest belonging to another branch.
      It cannot: §39 measured the `26.x` bands as differing on **zero of 1,424** records, so a manifest
      swapped between them resolves clean on both and gate 12 is blind there **by construction**.
      That case belongs to gate **10** (`manifest-identity-audit.py`, byte identity). ⚠️ **Closing a
      mechanism does not close the claim someone attached to it.**
- [ ] 🟡 **The `--require-bands` floor is hand-maintained** — now in **one** place,
      `scripts/expected-bands.txt`, read by every consumer as
      `python scripts/expected_bands.py --count`.
      ⚠️ **The box stays OPEN on purpose: a human still declares the list.** §64.3 changed the
      number of copies and the strength of the check, not that fact, and the declaration file says
      so itself. It stays listed because nothing reminds you: a stale floor is under-strict and the
      audit still passes.
      🔴 **This row's BODY was stale for one commit and the checkbox was not, which is the
      distinction worth keeping.** It read *"hand-maintained in `.github/workflows/drift-audit.yml`
      and in ship-gate steps 9, 10 and 11 — **Now 8**, raised in §43.3"*, and `ccb97fc4e` deleted
      `BAND_COUNT` from that workflow while claiming to close this box. **The mechanism changed and
      the claim attached to it did not** — the row two above already says exactly that, so this is
      that lesson recurring one row later and inside the commit that cites it. Caught in review by a
      peer session before it propagated to nine branches, not by any gate.
      ✅ **What §64.3 added beyond fewer copies: a count became a SET.** A *renamed* band keeps the
      count and breaks the set; `--verify` names both directions. Measured — renaming `mc/1.21.10`
      to `mc/1.21.010` leaves `--count` at 8 and `--verify` still exits 1.
      ⚠️ **8, not 9** — the declaration lists `mc/**` only, and `master` lives outside that
      namespace; one too many returns exit 2 while the same run still prints *"No drift"*.
- [x] ✅ **R13 — CLOSED 2026-08-27 (§54)**, `--overload-rebind`: 2,251 sites, ZERO armed.
      Carried out of §33; detail under §9 and §54.
      ✅ §31.5 is CLOSED (§51) — 39 sites reviewed, zero defects.
- [x] ✅ **The TYPE-AGNOSTIC call site — CLOSED 2026-08-27 (§53)**, `--type-agnostic`: 18 sites,
      all read, zero defects; it lands on the historical defect's own line.
      Originally raised out of §51 (2026-08-27).** §51 proved the collision
      residue is safe *because javac rejects a mis-bind whenever arity or return type differs*. The
      one defect that ever got through — `MANNEQUIN_ID.equals(BuiltInRegistries.ENTITY_TYPE.getId(…))`
      — got through because **`equals(Object)` erased the difference**: the `int` autoboxed, it
      compiled, and it returned `false` forever. **The risk is not the collision count; it is the
      set of call sites whose result is consumed type-agnostically** — `equals(Object)`, string
      concatenation, `var`, a raw generic. Nothing in this repo looks for that shape. It is a
      different instrument from `--receivers` and gets its own section.

- [x] ✅ **CLOSED 2026-09-22 by §72 — the five entries are DELETED and the guard is a BICONDITIONAL, mutation-tested 5/5.** Owner ruling: follow the Mob Mastery precedent rather than hand each a rank. 🔑 **The re-pointed guard reddens when it runs out of rank-less sub-skills to check**, which is what the old one could never do. ⚠️ The pass also found the **Ranks** column in `wiki/Skills.md` claiming **1** for four of the five — false before the edit, and invisible to both propagation guards because all six copies agreed. **Original row below, kept because the reasoning is the record:**

- [x] ⬜ **Five rank-less sub-skills carry `skillranks.yml` entries the runtime CANNOT read — and the
      guard that "closed" this reports them as handled.** Raised by §71 (2026-09-22), deliberately
      **not** fixed there.
      `ARCHERY_DAZE`, `PARKOUR_ROLL`, `HERBALISM_HYLIAN_LUCK`, `HERBALISM_SHROOM_THUMB`,
      `SMELTING_SECOND_SMELT` are all declared with `SubSkillType`'s **no-arg** constructor →
      `numRanks = 0` → `RankUtils.getRank` returns **-1** before the unlock level is consulted →
      `hasUnlockedSubskill` reads -1 as **always unlocked**. Their `Rank_1: 0` entries are parsed,
      validated, and **never read**.
      ✅ **Harmless today, and that is measured, not assumed:** all five are probability-ramped, so
      the ramp does the gating and the chance is ~0% at low level. `UNARMED_BLOCK_CRACKER` was the
      sixth and the only one with **no** ramp — that one was the real defect and §71 fixed it by
      giving it a rank.
      🔴 **The reason this is a row and not a footnote:
      `RankConfigTest.everySubSkillDeclaresItsUnlockLevel` is VACUOUS for exactly these five.** It
      asserts a YAML key exists at an address the runtime never visits for a rank-less sub-skill, so
      it can never fail for a real reason on them — while reporting the whole family as covered.
      **Vacuity #17, and it was introduced by the pass that was closing a vacuity.**
      ⚠️ **Do not "fix" this by deleting the five entries OR by handing each a rank** without a
      balance decision: a rank makes the level load-bearing (a real gameplay change, and it mints a
      milestone plaque per §71.8b), while deleting the entries makes the file honest but loses the
      declaration `everySubSkillDeclaresItsUnlockLevel` was written to enforce.
      ✅ **The precedent to copy is already in the docs:** `wiki/Skills.md:270` — Mob Mastery *"has no
      rank ladder and deliberately no `skillranks.yml` entry"*, because a rank display for it would
      lie. 🔑 **Whatever is chosen, the guard must be re-pointed at something a rank-less sub-skill
      can actually falsify**, or this closes a second time without closing.

- [ ] ⬜ **Sixteen `mc/**` commits of 2026-08-31 carry a `Backport-of:` trailer git's own parser
      CANNOT see.** §55's propagation appended the trailer directly after the last body line, with no
      blank line, so `git log --format='%(trailers:key=Backport-of,valueonly)'` returns **empty** for
      all sixteen. ✅ **Gate 7 is unaffected and this is deliberately NOT being repaired:**
      `drift-audit.py` matches `^\s*Backport-of:\s*([0-9a-fA-F]{7,40})\s*$` as a **multiline regex
      over the message text** (line 72), not through git's trailer parser, so the audit reads them
      correctly — a history rewrite would cost more than the defect. 🔴 **The reason this is a row
      and not a footnote: anything NEW built on `%(trailers)` will silently skip exactly those
      sixteen commits and report a clean pass.** Check against `drift-audit.py`'s regex, or accept
      the gap knowingly. ✅ The remedy for new work, verified on all eight bands:
      `printf '%s\n\nBackport-of: %s\n' "$(git log -1 --format=%B)" "$SRC"` — **the DOUBLE `\n` is
      the fix**, because `$(...)` strips `%B`'s own trailing newline. Verify with git's parser, and
      note the control: the source commit on `master` must return **empty**. A check asserting
      non-empty on all nine would pass a trailer wrongly applied to the source.

- [ ] ⬜ **Two agents in ONE working copy: `git add <path>` silently commits the other's work.**
      Every collision note in this repo assumes the conflict is on a **branch or a checkout** — two
      agents switching `HEAD`, a build reading a half-switched tree. 🔑🔑 **The hazard that actually
      nearly landed on 2026-09-01 was inside a SINGLE FILE's working copy**, and it is worse because
      git raises nothing: `git add TODO.md` stages the **whole file**, so a one-row edit would have
      shipped 44 lines of another session's unfinished §58 plan **under the wrong commit message**,
      with no conflict, no warning and an entirely ordinary-looking diff. ⚠️ **Path-scoping does NOT
      save you** — `git add <path>` is precisely the thing that does it, because their in-flight file
      and your target were the same file; scoping only helps when the two agents are in different
      files, which is the case everyone pictures and was not the case here. **The rule:**
      `git status --short` **and** `git diff --numstat <your exact paths>` **immediately before**
      staging — not at the top of the task — and treat a modified file you did not modify as a
      **stop, not a merge**. Never `git commit -a`. 🔑 **Liveness is irrelevant:** an uncommitted
      foreign diff is capturable whether that session is typing right now or stopped an hour ago, so
      the response never changes. ⚠️ **A peer's *"tree is free/clean"* is a TIMESTAMP, not a lock** —
      it was true when sent and false when acted on; require `git status --short` behind the claim
      and re-measure anyway, because their read is as stale as yours by the time it arrives.

- [ ] ⬜ **To tell live editing from residue read the MTIME, not a diff-size delta.** ⚠️ **This row
      exists because the rule was first recorded BACKWARDS and had to be falsified by another
      session.** The original claim was that two `--numstat` reads seconds apart distinguish active
      editing from a stale dirty tree (`62/3 → 66/4` across 37 seconds "proved someone typing").
      **False:** the mtimes were `01:22:42` and `01:23:06`, so those lines landed in the **two
      seconds after the first read** and the file was then **static for 35 seconds**. 🔑 **Two
      samples of a DERIVED quantity bracketing a single write are indistinguishable from continuous
      editing** — a step function read as a keystroke stream. 🔑🔑 **The direct measurement was in
      the same `ls -l` output the whole time**; the proxy was chosen with the better instrument
      already in hand, which is the part that generalises. ⚠️ And per the row above, the answer
      **changes no decision** — which is the tell: *a rule that cannot change a decision should be
      suspected of being decoration before it is trusted as detection.* The same test that has been
      finding vacuous guards here all along, applied to a note instead of an assertion.

---

## Standing rules that keep biting

- **Fixes land on `master` FIRST**, always. A fix authored directly on a band branch is a defect.
  Every band-propagation commit carries `Backport-of: <sha>`; a `master` commit that must not
  propagate says `Backport-not-needed: <reason>` **in the commit that made the decision**.
- **A docs-only commit reaches NO band.** Phase 21. If a docs fix must propagate, either give it a
  `src/` half or back-port it by hand — the auditor will print *"No drift"* either way.
- **Never pin a comment to the build's Minecraft version.** A dated observation (*"removed in
  1.21.11"*) stays true; a claim about what this build targets goes false silently on the next cut.
  Four have already rotted, one cited as the *reason* for absent code (GitHub #7).
- **Never resolve a band difference by changing `minecraft_version` on `master`.**
- **A guard that has never failed is not known to work.** Every script here carries a `--self-test` or
  a control run — because *"found nothing"* and *"there is nothing to find"* render identically.
  🔑 **Thirteen vacuous-assertion sightings so far** — the most recent a collision audit under-
  reporting by **52×** in the mode people actually run, exiting 1 either way so the exit code looked
  identical. Assume the next one is in whatever you are writing now.
- **A green gate is not evidence the code RUNS.** Five defect classes found in §29 – §33 read green on
  every gate this repo owns, three of them blind *by construction*: a member present but wrong, a
  mixin bound to the wrong live method, a seam that became a pass-through (`allow` is an **upper
  bound**), a `@Shadow`/`@Accessor` member javac never type-checks against the target, and a
  Minecraft name surviving as a **string literal**. Full detail under §9 — **read it before writing a
  guard**, because each one was found by pulling on a row that looked like tooling noise.
- **`BUILD SUCCESSFUL` is not "the tests ran."** Read the `N executed` line.
- **Caveat-expiry pass** on every docs change: grep the **symptom**, not the file you edited. One wiki
  serves every band, so *"X works in \<version\>"* reads as *"X works for you"* three bands down. And
  audit the skill roster against `PrimarySkillType.values()`, never against the diff.
- **Docs are CRLF in the working copy** (`core.autocrlf=true`). A byte-level splice must emit CRLF or
  the diff becomes the whole file. ⚠️ `git show <ref>:<path>` returns the **LF** blob — do not compare
  it against a working-copy file without normalising. ⚠️ And `sed` in this environment strips the CR:
  a `sed -n 'a,bp'` splice of a CRLF file silently produces LF output.

---

## Deferred (explicitly out of scope)

- ~~**NeoForge / Forge.**~~ ➡️ **UN-DEFERRED for the `26.x` band by §85 (owner, 2026-10-27).** §85
  measured the blocker below as probably **mis-scoped** for `26.x`: it is a seam over Minecraft, and
  a second loader needs a seam over the loader. Kept verbatim as the reasoning §85 is answering.
  NeoForge/Forge/Quilt on `1.21.x` stay out: that line is frozen and Fabric only (R-ad).
  Original row: blocked on `platform/` being real interfaces — today `PlatformPlayer`,
  `PlatformBlock`, `PlatformItem` and 7 others are `public final class` importing `net.minecraft`
  directly. A final class cannot have a second platform implementation. Never caught because
  Mockito 5's inline mock maker mocks final classes happily.
  🔑 **§22.2's item-data seam would have been the first step toward this with an independent reason to
  exist** — R-x withdrew it, so nothing in the queue moves `platform/` toward real interfaces. That
  work now has no sponsor, and it is worth knowing that this is what was lost with the `1.20` line.
- **The whole `1.20` line — `1.20` … `1.20.6` (7 versions).** ⬜ **Ruled out by R-x (2026-08-20)**,
  the day after R-v ruled it in. ⚠️ **Withdrawn on SCOPE, not on measured cost** — 22.0 never
  completed, so no `1.20` cost figure exists. See §22 for what *was* measured.
- **Versions below `1.20`.** Not requested.
- **Snapshot targets** (`26.3-snapshot-*`). Revisit once `26.3` is stable.
- **Test-suite split by cost** (old Phase 4.4). Trigger: any band's build exceeding ~30 min.
- **Trophy Hunter gameplay proof.** Wiring-proven on `mc/1.21.8` and `mc/1.21.5` but not
  gameplay-proven — it is rank-gated and the smoke player is Hunter 0. First thing to add if
  `gameplay-smoke.sh` is extended.
