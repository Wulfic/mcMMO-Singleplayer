# Building from Source

This page is about the current line, branch **`mc/26.x`** (Minecraft 26.1 – 26.4.1, mcMMO 2.0 and later). The frozen and archived branches are described [at the end](#branches-bands-and-releases).

## Requirements

**JDK 25** (the frozen `1.21.x` branches: JDK 21). That's it — the Gradle wrapper handles everything else.

## Build

`mc/26.x` is one [Stonecutter](https://stonecutter.kikugie.dev/) build. It has a loader-free **`common`** project and one project per loader jar, **`fabric`**, **`neoforge`** and **`forge`**, and each project has a **node** per Minecraft line: `26.1.2` (which ships to 26.1, 26.1.1 and 26.1.2), `26.2`, `26.3` and `26.4.1` (which ships to 26.4 and 26.4.1). Quilt runs the Fabric jar, so it has no project of its own; `gradle.properties`' `quilt_unsupported.<node>` names a node no Quilt Loader can run yet (26.4.1), and a test fails the day one can.

```bash
./gradlew releaseJars
```

That writes the four release jars, one per Minecraft line with every loader inside (no Quilt in the 26.4 one: no Quilt Loader runs 26.4 yet), to `build/release/`:

```
mcmmo-<version>+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar
mcmmo-<version>+26.2-Fabric-Quilt-Forge-NeoForge.jar
mcmmo-<version>+26.3-Fabric-Quilt-Forge-NeoForge.jar
mcmmo-<version>+26.4-26.4.1-Fabric-Forge-NeoForge.jar
```

Before it writes them, it checks that each merged jar holds what its loader jars held. One project's own output is under `<project>/versions/<node>/build/`.

**The JUnit suite runs as part of `build`, so a failing test fails the build.** That is deliberate — there is no green build with red tests.

## Useful targets

⚠️ **Name the project and the node.** A bare task name runs in **every** node: `./gradlew runServer` starts a server for each of them on one port.

```bash
./gradlew :common:26.3:test           # the loader-free suite on one node
./gradlew :fabric:26.3:build          # one loader's jar and suite on one node
./gradlew :fabric:26.3:runServer      # a dev server
./gradlew :fabric:26.3:runClient      # a dev client
```

The source is committed with one node active (`stonecutter.active` in `stonecutter.gradle`); the other nodes' differences sit in `//? if` blocks. To edit another node as plain Java, run `./gradlew "Set active project to <node>"`, and `./gradlew "Reset active project"` before you commit.

---

## Project layout

| Path | What's in it |
|---|---|
| `common/src/main/java/com/gmail/nossr50/` | The mod, loader-free. Ported mcMMO code keeps its original package structure; `mc/` holds the Minecraft-facing glue (listeners, commands, client screens, mixins), and `loader/` is the seam each loader implements. |
| `common/src/main/resources/` | Shipped YAML configs, mixin manifests, the `data/` pack, and the translations. |
| `common/src/test/` | The JUnit suite for everything loader-free. |
| `common/src/clientSmoke/` | The in-game feature tests: scenarios a real game client runs in a new survival world (`ScenarioRegistry`). |
| `fabric/`, `neoforge/`, `forge/` | Each loader's entry point, event wiring and storage, behind the `loader/` seam, with its own tests and client game test. |
| `legacy/` | **The vendored upstream Bukkit tree**, kept in-repo for reference during porting. Not compiled. |
| `plans/completed/` | Design docs for the new skills, and the archived TODO history. |
| `scripts/` | The release gates and dev helpers: boot checks, the client world check, the mixin and jar-linkage audits. |
| `wiki/` | This wiki's source. |

---

## Architecture notes

A few conventions worth knowing before you send a patch.

### MC-free cores

Skill logic is kept **free of `net.minecraft` types** wherever possible, with Minecraft-typed glue in a thin layer around it. This is what lets most of the suite run as plain JUnit without a game bootstrap. If you're adding a mechanic, put the arithmetic in an MC-free class and the block/entity access in the listener.

### The adapter layer

`platform/` wraps Minecraft types (players, items, blocks) behind final wrapper classes. Mockito 5 mocks final classes out of the box, so these are mockable in MC-free tests.

### Mixins

Some behaviour needs a mixin because no loader has an event for it. The mixins live in `common` (`mcmmo.mixins.json`, `mcmmo.client.mixins.json`) and apply on all four loaders. Three hard-won rules:

- **An unresolvable `@Slice` is silently dropped, not raised** — and the injector then binds *everywhere* in the method. `defaultRequire=1` will not catch this, because `require` is a *minimum*. **Always add `allow = N` to a slice-anchored injector.**
- `assertDoesNotThrow(Class.forName(...))` proves nothing for a class the test harness already loads. Assert a structural marker instead — an `@Unique` field, or the handler method in `getDeclaredMethods()`.
- **A mixin that is never *declared* is invisible to every test you have.** Deleting one name from the mixin manifest `mcmmo.mixins.json` was measured against the whole suite and scored **0 failures, 0 errors** — `defaultRequire=1` only fires when Mixin *tries* to apply an injection and fails, and an undeclared mixin is never tried. The target class loads perfectly, and the gameplay that mixin implements silently stops happening. **A new mixin needs its source file *and* its manifest entry**; `MixinManifestDeclarationTest` is what now says so.

### Enum names are save keys

`PrimarySkillType.name()` **is** the on-disk save key and the milestone advancement filename. Renaming a constant silently orphans player data — the profile loader falls back to the starting level and the plaque simply stops firing, with no error.

**So don't rename one.** Since 2.0 there is no rename table (`SkillRenames` was removed with the 1.x migration code), so a rename needs a migration written for it, with a test.

### Sub-skill parents come from the enum name prefix

`SkillTools` resolves a sub-skill's parent by matching the enum name up to the first `_` against the primary skill names. So `PARKOUR_SNOW_WALKER` gates on Parkour, and `UNARMORED_IRON_SKIN` vs `UNARMED_IRON_GRIP` resolve to different skills — the match is `equalsIgnoreCase` on the *whole* prefix, not `startsWith`, so those two can't collide.

**A rename would silently re-gate a sub-skill.** Be careful.

---

## Testing

Every project runs its own suite on every node: the loader-free `common` suite has over 2,400 cases, and each loader adds its own. Registry-backed tests in `common` run under a `fabric-loader-junit` harness; call `McTestRegistries.bootstrap()` in `@BeforeAll`. Compare a node's totals only against that node's own last run.

```bash
./gradlew :common:26.3:test
```

**Beyond unit tests, a change isn't done until it runs in the game.** Before a release, every jar is booted on a real dedicated server, and a real game client creates and joins a new world, for every loader and Minecraft version the jar claims. Then the in-game feature tests run every scenario in that client. `AGENTS.md` lists the gates and the scripts that run them.

---

## Branches, bands and releases

| Branch | Minecraft | |
|---|---|---|
| `mc/26.x` | 26.1 – 26.4.1 | **current**: Fabric, NeoForge and Forge; Quilt on 26.1 – 26.3 |
| `master` | — | **documentation only** (README, `BANDS.md`, this wiki), written from `mc/26.x` by `scripts/master-docs.py`; never merged with a band. Its 26.3 v1.5.2 code is kept at tag `mc26.3-v1.5.2` |
| `mc/26.2` | 26.2 | **archived**: replaced by 2.0; its v1.5.2 release removed, branch and tag kept |
| `mc/26.1.2` | 26.1 – 26.1.2 | **archived**: replaced by 2.0; its v1.5.2 release removed, branch and tag kept |
| `mc/1.21.11` | 1.21.11 | **frozen** at v1.5.2, Fabric only |
| `mc/1.21.10` | 1.21.9 – 1.21.10 | **archived** at v1.4.0 |
| `mc/1.21.8` | 1.21.6 – 1.21.8 | **archived** at v1.4.0 |
| `mc/1.21.5` | 1.21.5 | **archived** at v1.4.0 |
| `mc/1.21.4` | 1.21.4 | **archived** at v1.4.0 |
| `mc/1.21.3` | 1.21.2 – 1.21.3 | **archived** at v1.4.0 |
| `mc/1.21.1` | 1.21 – 1.21.1 | **archived** at v1.4.0 |

**Fixes and features go to `mc/26.x` only.** A frozen or archived branch is kept, not deleted, and its published releases stay downloadable (except the three 26.x v1.5.2 releases that 2.0 replaced). It gets no further fixes, so it drifts from the current line by design. A new Minecraft version joins `mc/26.x` as a new node once its full suite passes and it boots; a new branch is cut only for a major code change.

The frozen branches are each a single-version Fabric build: a branch pins its own `minecraft_version`, `java_version` and band range in `fabric.mod.json`, and `./gradlew build` produces its jar in `build/libs/`. The `1.21.x` branches also pin `yarn_mappings`; the `26.x` line has no such key, because Minecraft ships unobfuscated from `26.1` and yarn publishes nothing for it.

**Releases.** One release carries every jar of the line and is tagged with the line's range: 2.1 is `v<version>+26.1-26.4.1` (four jars; 2.0 was `+26.1-26.3`, three). GitHub Actions (`.github/workflows/ci.yml`) builds and tests every node on every push to `mc/26.x`; `mod_version` in `gradle.properties` decides the rest. A `-SNAPSHOT` version (`2.0.1-SNAPSHOT`) is built and never released, and a plain one (`2.0.1`) is released once, with the band's older 2.x release removed so that only the newest stays. A plain version that was already released from another commit fails the run, so a forgotten version bump is an error rather than a second release under the same name. The frozen branches released one jar per Minecraft line, tagged `mc<minecraft version>-v<mod version>` (the jar itself is named like `mcmmo-<version>+mc1.21.6-1.21.8.jar`); each line's `mc<version>-v` prefix is how the old release automation found and retired that line's previous release.

---

## Contributing

File bug reports as [Issues](https://github.com/Wulfic/mcMMO-Singleplayer/issues); PRs are welcome too — **on this repo, not upstream mcMMO**, which maintains the Bukkit/Spigot plugin and cannot act on a report about this mod. Two things that make a PR much easier to take:

1. **Tests.** New mechanics need unit coverage; bug fixes need a test that fails without the fix.
2. **Say what you observed, not what you expected.** "Seems fine" isn't a verification — a `/mcstats` delta, a message on screen, or a block that changed is.

**Balance feedback on the new skills is especially wanted right now.** Their XP rates are starting estimates, not measured numbers (the movement reference speeds have been measured in game).
