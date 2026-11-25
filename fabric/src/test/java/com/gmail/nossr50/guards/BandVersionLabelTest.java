package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.fabricmc.loader.impl.game.minecraft.McVersionLookup;
import org.junit.jupiter.api.Test;
import com.gmail.nossr50.util.NodePaths;

/**
 * <b>The band-label guard</b> (multi-version TODO §10.2c): the Minecraft versions stamped into the
 * jar's <em>name</em> must be the versions the <em>loader</em> will actually accept.
 *
 * <p><b>Why this guard exists.</b> One jar serves a whole band (ruling R-a), so the same fact is
 * written down twice, in two files, in two different languages:
 *
 * <ul>
 *   <li>{@code supported_minecraft_versions} in {@code gradle.properties} — a plain list, and the
 *       thing {@code build.gradle} turns into the {@code +mc1.21.6-1.21.8} suffix on the filename.
 *       This is what a <b>player reads</b> when choosing a download.</li>
 *   <li>{@code depends.minecraft} in {@code fabric.mod.json} — a version <em>predicate</em>, and the
 *       only one of the two that is <b>enforced</b>. This is what actually refuses to boot.</li>
 * </ul>
 *
 * <p>Nothing but this test connects them. Let them drift and the failure is silent in the direction
 * that matters most: the filename advertises a version the loader then rejects, so the download is
 * simply broken for whoever trusted the name. That is a support ticket, not a stack trace.
 *
 * <p><b>Why the predicate is evaluated, not pattern-matched.</b> The range is parsed with Fabric's own
 * {@link VersionPredicate}, the same engine the loader runs at startup. A regex over {@code ">=1.21.6
 * <1.21.9"} would be re-deriving semver comparison — and would answer confidently and wrongly the
 * first time a band uses a form the regex did not anticipate ({@code ~1.21.11} is already in use on
 * one branch and means something a naive reader gets wrong).
 *
 * <p><b>Why the build's own version is imported rather than recomputed.</b> {@code build.gradle}
 * hands this test the version string it really produced, via the {@code mcmmo.build.version} system
 * property. Recomputing the label here instead would build a second implementation of the same rule,
 * and a second implementation keeps passing when the first one breaks — the exact shape of a vacuous
 * guard. {@link #theBuildWiringIsPresent()} fails if that hand-off is ever removed, so the
 * cross-check cannot be silently disconnected.
 *
 * <p><b>Exact releases, and nothing else (TODO.md 85.D milestone 3).</b> This guard used to permit
 * {@code ~26.3}, the idiom for "this line, from here up". Measured against the loader's own version
 * normalization, that idiom admits {@code 26.3.1-pre-1} and {@code 26.3.1-rc-1} (and the untested
 * release {@code 26.3.1}), and {@code >=26.1 <26.2} admits {@code 26.2-snapshot-1}: a pre-release sorts
 * below its release, so every upper bound lets one in. {@code depends.minecraft} is now
 * {@code supported_minecraft_versions} itself, as an array of exact versions;
 * {@link #theLoaderRangeIsExactlyTheDeclaredReleases()} holds that, and
 * {@link #theLoaderRefusesEveryNonReleaseIdAroundTheBand()} probes the ids the loader would really
 * see.
 *
 * <p>⚠️ <b>This class must not live in {@code com.gmail.nossr50.mc.mixin}.</b> That package is the
 * one declared by {@code mcmmo.mixins.json}, and the suite runs under {@code fabric-loader-junit}'s
 * Knot classloader, so the Mixin transformer claims every class in it — including a test. The result
 * is a load failure before any assertion runs. Same reason {@link MixinAllowCoverageTest} lives here.
 */
class BandVersionLabelTest {

    /** Relative to the project dir, which Gradle sets as the test working directory. */
    private static final Path GRADLE_PROPERTIES = NodePaths.repo("gradle.properties");

    private static final Path FABRIC_MOD_JSON =
            NodePaths.processedResources().resolve(Path.of("fabric.mod.json"));

    private static final Path CI_WORKFLOW = NodePaths.repo(".github", "workflows", "ci.yml");

    private static final Path RELEASE_TOOL = NodePaths.repo("scripts", "release.py");

    private static final Path RELEASE_TOOL_TEST = NodePaths.repo("scripts", "test_release.py");

    /** release.py's R-t refusal: a bare version whose tag points at another commit raises, never warns. */
    private static final Pattern STALE_REFUSAL = Pattern.compile(
            "if tags\\[tag\\] != head:\\n\\s+raise ReleaseError\\(f\"\\{tag\\} already shipped commit");

    /** {@code 1.0.0} or {@code 1.0.0-SNAPSHOT} — three unpadded numeric segments, nothing else. */
    private static final Pattern FORK_MOD_VERSION =
            Pattern.compile("^(\\d+)\\.(\\d+)\\.(\\d+)(-SNAPSHOT)?$");

    /** {@code supported_minecraft_versions=1.21.6,1.21.7,1.21.8} — ignores comment lines. */
    private static final Pattern BAND_VERSIONS =
            Pattern.compile("^\\s*" + Pattern.quote(NodePaths.nodeKey("supported_minecraft_versions"))
                    + "\\s*=\\s*(\\S.*?)\\s*$", Pattern.MULTILINE);

    private static final Pattern MOD_VERSION =
            Pattern.compile("^\\s*mod_version\\s*=\\s*(\\S.*?)\\s*$", Pattern.MULTILINE);

    /**
     * A Minecraft release version.
     *
     * <p>&#9888;&#9888; <b>The patch component is OPTIONAL, and that is not laxity.</b> Mojang ships
     * the first release of a minor line with two components - {@code 1.21}, {@code 1.20},
     * {@code 1.19} - and only the follow-ups carry a patch. {@code 1.21} is the real, literal
     * version string; there is no {@code 1.21.0} to write instead, and {@code gradle.properties}
     * must spell it the way the launcher and the loader do.
     *
     * <p>This pattern demanded all three components until 2026-08-19, which made every {@code x.y}
     * band unshippable: {@code mc/1.21.1} declares {@code supported_minecraft_versions=1.21,1.21.1}
     * and failed its own label guard on the correct value. Every version on the {@code 1.20} line
     * (R-v) has the same shape, so this is a prerequisite for &sect;22, not a fix local to one band.
     *
     * <p>A missing patch reads as {@code 0}, which is what the loader's own semver does - but only
     * for a genuinely well-formed {@code major.minor}. Anything else is still rejected; see
     * {@link #theDetectorFiresOnADriftedListAndOnAGap()}.
     */
    private static final Pattern SEMVER = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?$");

    // -----------------------------------------------------------------------------------------
    // The load-bearing direction: the filename must never advertise a version the loader refuses.
    // -----------------------------------------------------------------------------------------

    @Test
    void everyDeclaredBandVersionSatisfiesTheLoaderPredicate() throws Exception {
        final List<String> declared = declaredBandVersions();
        final List<String> predicateSource = minecraftDependPredicates();
        final List<VersionPredicate> predicate = parsePredicates(predicateSource);

        final List<String> rejected = new ArrayList<>();
        for (String version : declared) {
            if (!loaderAccepts(predicate, Version.parse(version))) {
                rejected.add(version);
            }
        }

        assertTrue(
                rejected.isEmpty(),
                "gradle.properties advertises Minecraft " + rejected + " in the jar name, but "
                        + FABRIC_MOD_JSON + "'s depends.minecraft (" + predicateSource + ") REFUSES "
                        + "them. The download would be broken for exactly the players who trusted the "
                        + "filename. Fix whichever of the two is wrong — they are one fact.");
    }

    /**
     * A range label claims everything between its endpoints. {@code +mc1.21.6-1.21.8} tells a
     * {@code 1.21.7} player the file is for them, so a declared list that skips {@code 1.21.7} makes
     * the label a lie even though both endpoints check out.
     */
    @Test
    void theDeclaredListIsAscendingAndHasNoGaps() {
        final List<String> declared = declaredBandVersions();
        assertFalse(declared.isEmpty(), "supported_minecraft_versions must not be empty");

        for (String version : declared) {
            assertTrue(
                    SEMVER.matcher(version).matches(),
                    "supported_minecraft_versions entry \"" + version + "\" is not a bare "
                            + "major.minor.patch version");
        }

        for (int i = 1; i < declared.size(); i++) {
            final String previous = declared.get(i - 1);
            final String current = declared.get(i);
            assertEquals(
                    nextPatch(previous),
                    current,
                    "supported_minecraft_versions must be ascending with no gaps: " + previous
                            + " is followed by " + current + ", but the jar is labelled as the range "
                            + declared.getFirst() + "-" + declared.getLast() + ", which claims every "
                            + "version in between.");
        }
    }

    /**
     * The lower bound must be tight. If the jar really runs on the version below the declared
     * minimum, the label hides it and those players never find the file — the mirror image of
     * {@link #everyDeclaredBandVersionSatisfiesTheLoaderPredicate()}, and invisible without this.
     */
    @Test
    void theRangeDoesNotReachBelowTheDeclaredMinimum() throws Exception {
        final List<String> declared = declaredBandVersions();
        final List<String> predicateSource = minecraftDependPredicates();
        final List<VersionPredicate> predicate = parsePredicates(predicateSource);

        final String below = previousPatch(declared.getFirst());
        if (below == null) {
            return; // patch 0: there is no previous patch on this minor line to probe.
        }

        assertFalse(
                loaderAccepts(predicate, Version.parse(below)),
                "depends.minecraft (" + predicateSource + ") also accepts Minecraft " + below
                        + ", which is BELOW the declared band minimum " + declared.getFirst()
                        + ". The jar runs there but its name never says so, so those players cannot "
                        + "tell this build is for them.");
    }

    /**
     * A predicate with no upper bound claims every future Minecraft version, including ones that will
     * break it. Fails a bare {@code >=1.21.6}. Kept beside the exactness checks below because it
     * names the failure in the terms a reader of an open range needs.
     */
    @Test
    void theRangeIsNotUnboundedAboveTheBand() throws Exception {
        final List<String> declared = declaredBandVersions();
        final List<String> predicateSource = minecraftDependPredicates();
        final List<VersionPredicate> predicate = parsePredicates(predicateSource);

        final String nextMinorZero = nextMinor(declared.getLast());
        assertFalse(
                loaderAccepts(predicate, Version.parse(nextMinorZero)),
                "depends.minecraft (" + predicateSource + ") accepts " + nextMinorZero
                        + ", so it is effectively unbounded above this band. A Minecraft version that "
                        + "does not exist yet cannot have been tested; the loader would let it boot "
                        + "anyway.");
    }

    /**
     * {@code depends.minecraft} is {@code supported_minecraft_versions}, item for item: one exact
     * version per declared release. Every declared entry is a bare release
     * ({@link #theDeclaredListIsAscendingAndHasNoGaps()}), so equality also says no item is a range
     * operator, a wildcard or a snapshot id.
     */
    @Test
    void theLoaderRangeIsExactlyTheDeclaredReleases() {
        assertEquals(
                declaredBandVersions(),
                minecraftDependPredicates(),
                FABRIC_MOD_JSON + "'s depends.minecraft must list exactly supported_minecraft_versions, "
                        + "one bare version per item. build.gradle writes it from that key; a range here "
                        + "(~26.3, >=26.1 <26.2) admits pre-releases the loader would boot unproven.");
    }

    /**
     * The loader refuses every non-release id around the band: each declared version's own
     * snapshot, pre-release and release candidate, the same for the next patch and the next minor,
     * and those two untested releases themselves. Each id goes through the loader's own
     * normalization first, because {@code 26.4-snapshot-6} is matched as {@code 26.4-alpha.6}.
     */
    @Test
    void theLoaderRefusesEveryNonReleaseIdAroundTheBand() throws Exception {
        final List<String> predicateSource = minecraftDependPredicates();
        final List<String> admitted =
                admittedNonReleaseIds(parsePredicates(predicateSource), declaredBandVersions());
        assertTrue(
                admitted.isEmpty(),
                "depends.minecraft (" + predicateSource + ") lets the loader boot " + admitted
                        + ". None is a release this band was proven on. Full releases only (AGENTS.md, "
                        + "Build matrix): declare exact versions.");
    }

    /**
     * The probe above must fire on the ranges it replaced, or an empty result proves nothing. Also
     * pins the normalization it relies on: if the loader ever matches snapshot ids differently, this
     * fails before the probe silently stops matching anything.
     */
    @Test
    void theNonReleaseProbeFiresOnTheRangesItReplaced() throws Exception {
        assertEquals("26.4-alpha.6", normalizedMinecraftId("26.4-snapshot-6"));
        assertEquals("26.3.1-rc.1", normalizedMinecraftId("26.3.1-rc-1"));
        assertEquals("26.3", normalizedMinecraftId("26.3"));

        final List<String> line261 = List.of("26.1", "26.1.1", "26.1.2");
        final List<String> wasNode2612 =
                admittedNonReleaseIds(parsePredicates(List.of(">=26.1 <26.2")), line261);
        assertTrue(wasNode2612.contains("26.2-snapshot-1 (26.2-alpha.1)"),
                ">=26.1 <26.2 admits the next minor's snapshot; the probe reported " + wasNode2612);
        final List<String> wasNode263 =
                admittedNonReleaseIds(parsePredicates(List.of("~26.3")), List.of("26.3"));
        assertTrue(wasNode263.contains("26.3.1-pre-1 (26.3.1-pre.1)")
                        && wasNode263.contains("26.3.1 (26.3.1)"),
                "~26.3 admits the next patch's pre-release and the untested hotfix; the probe reported "
                        + wasNode263);

        assertEquals(List.of(), admittedNonReleaseIds(parsePredicates(line261), line261),
                "an exact array of the declared releases admits none of the probe ids");
    }

    // -----------------------------------------------------------------------------------------
    // The cross-check against what build.gradle really computed.
    // -----------------------------------------------------------------------------------------

    @Test
    void theBuildWiringIsPresent() {
        assertNotNull(
                System.getProperty("mcmmo.build.version"),
                "build.gradle no longer passes -Dmcmmo.build.version to the test JVM, so every "
                        + "cross-check in this class silently stopped testing build.gradle. Restore the "
                        + "systemProperty in the `test { }` block.");
        assertNotNull(
                System.getProperty("mcmmo.build.bandVersions"),
                "build.gradle no longer passes -Dmcmmo.build.bandVersions to the test JVM. Restore the "
                        + "systemProperty in the `test { }` block.");
        assertNotNull(
                System.getProperty("mcmmo.build.modVersion"),
                "build.gradle no longer passes -Dmcmmo.build.modVersion to the test JVM, so this class "
                        + "would fall back to reading mod_version off disk — the exact defect that made "
                        + "every band's release build fail. Restore the systemProperty.");
    }

    /**
     * The resolved {@code mod_version} is exactly the one in {@code gradle.properties} (TODO.md &sect;97,
     * D1). Nothing overrides it any more: the old {@code release.yml} built with
     * {@code -Pmod_version=<base minus -SNAPSHOT>}, while {@code ci.yml} builds the declared value and
     * releases it only when it is bare. Any difference is drift: a stale configuration cache, or a
     * hand-typed {@code -P} override that would mint a jar named after a version nobody declared.
     */
    @Test
    void theResolvedModVersionIsExactlyTheDeclaredOne() {
        assertEquals(
                modVersion(),
                resolvedModVersion(),
                "build.gradle resolved a different mod_version than gradle.properties declares. That "
                        + "means a stale configuration cache or a -Pmod_version override, and the jar would "
                        + "be named after an undeclared version. Nothing strips -SNAPSHOT any more (D1).");
    }

    /**
     * <b>The version line is this fork's own, and its FORM is load-bearing</b> (ruling R-s, TODO.md
     * Phase 13).
     *
     * <p>Until 2026-08-18 {@code mod_version} was {@code 2.2.050-SNAPSHOT} — upstream mcMMO's Bukkit
     * plugin number, borrowed by a singleplayer Fabric fork that shares none of its release cadence.
     * Two separate things were wrong with it, and only one of them is cosmetic:
     *
     * <ul>
     *   <li><b>The padded patch does not survive Fabric's parser.</b> {@code Version.parse("2.2.050")}
     *       reports {@code 2.2.50}, so the jar filename said {@code 2.2.050+mc1.21.11} while ModMenu
     *       said {@code 2.2.50+mc1.21.11} — the same download identifying itself two ways depending on
     *       where you read it. That is TODO.md 10.0 defect 3, left open pending this ruling.
     *   <li><b>Sharing upstream's number invites a comparison that is meaningless.</b>
     * </ul>
     *
     * <p>So this asserts the ROUND TRIP, not just the shape: any version whose friendly form differs
     * from what is written on disk is rejected, whatever produced it. A regex alone would pass
     * {@code 2.2.050} again the day somebody re-pads a segment "so it sorts".
     */
    @Test
    void theModVersionIsThisForksOwnUnpaddedSemver() throws Exception {
        final String declared = modVersion();
        assertTrue(
                FORK_MOD_VERSION.matcher(declared).matches(),
                "gradle.properties declares mod_version=\"" + declared + "\". This fork's version "
                        + "line is plain three-segment semver, optionally -SNAPSHOT (e.g. "
                        + "1.0.0-SNAPSHOT). See TODO.md Phase 13.");

        final String base = stripSnapshot(declared);
        assertTrue(
                roundTripsThroughFabric(base),
                "mod_version \"" + declared + "\" does not survive Fabric's own parser: "
                        + "Version.parse(\"" + base + "\") reports \""
                        + Version.parse(base).getFriendlyString() + "\". The jar filename would "
                        + "advertise one version while ModMenu shows another. Do not zero-pad a "
                        + "segment — that is exactly how 2.2.050 came to display as 2.2.50.");
    }

    /**
     * <b>The release path must still REFUSE a version that already shipped</b> (ruling R-t).
     *
     * <p>⚠️ This guard exists because the requirement was previously written down as a
     * <em>comment</em>. TODO.md Phase 10 dropped the {@code -build.<run#>} suffix and noted that
     * "releasing now requires BUMPING mod_version" — then shipped nothing that checked anybody had.
     * So {@code mc1.21.11-v2.2.050} was re-used on every push for months: each run force-moved a tag
     * clones had already fetched, orphaned the previous release as a same-tag draft, and reported
     * success. A gate that can be deleted without anything going red is the same as no gate.
     *
     * <p><b>On {@code mc/26.x} (TODO.md &sect;97, D1)</b> the refusal is {@code scripts/release.py}'s
     * plan: a bare {@code mod_version} whose tag already points at another commit RAISES, and the run
     * fails before anything is built or tagged. A re-run of the same commit still plans a release
     * (publish then checks the release is whole), which is what {@code workflow_dispatch} is for.
     * {@code scripts/test_release.py} drives the refusal with its bad input; this guard holds the
     * wiring that makes it a gate: the refusal raises (never a warning), its test exists, the plan
     * job runs it, and nothing can tag or publish except a job that needs the plan and its verdict.
     */
    @Test
    void theCiWorkflowRefusesAStaleModVersionBeforeAnythingIsTagged() {
        final String tool = read(RELEASE_TOOL);
        assertTrue(STALE_REFUSAL.matcher(tool).find(), RELEASE_TOOL + " no longer RAISES when a bare "
                + "mod_version's tag already shipped another commit. Without it, a forgotten bump is a "
                + "silent no-release (or worse) instead of a red run. See ruling R-t, TODO.md Phase 13.");
        assertTrue(read(RELEASE_TOOL_TEST).contains("def test_a_forgotten_bump_fails_loudly("),
                RELEASE_TOOL_TEST + " no longer feeds the refusal its bad input; a gate nobody fails is "
                        + "the same as no gate.");

        final String workflow = read(CI_WORKFLOW);
        final int plan = workflow.indexOf("python3 scripts/release.py plan ");
        final int releaseJob = workflow.indexOf("\n  release:\n");
        assertTrue(plan >= 0, CI_WORKFLOW + " no longer runs scripts/release.py plan.");
        assertTrue(releaseJob > plan, CI_WORKFLOW + " has no release job after the plan.");
        final String release = workflow.substring(releaseJob);
        assertTrue(release.contains("needs: [plan, test, jars]")
                        && release.contains("needs.plan.outputs.release == 'true'"),
                "the release job no longer needs the plan and its release verdict: it could tag and "
                        + "publish a version the plan refused.");
        assertEquals(1, workflow.split("scripts/release.py publish ", -1).length - 1,
                "publish must appear exactly once, in the release job.");
        assertTrue(release.contains("scripts/release.py publish "),
                "publish runs outside the release job, where nothing gates it on the plan.");
        assertFalse(workflow.contains("git tag ") || workflow.contains("git push"),
                CI_WORKFLOW + " tags or pushes by itself. Only release.py publish may tag, after its "
                        + "own checks; a tag step in the workflow is exactly what R-t's ordering rule was about.");
    }

    /**
     * The converse for {@link #theModVersionIsThisForksOwnUnpaddedSemver()}. Drives both rules with
     * values no current build produces, so the guard is proven able to FAIL — a shape check that has
     * only ever seen a passing input is indistinguishable from one that returns true.
     */
    @Test
    void theForkVersionRulesRejectTheUpstreamAndPaddedForms() throws Exception {
        assertTrue(FORK_MOD_VERSION.matcher("1.0.0").matches());
        assertTrue(FORK_MOD_VERSION.matcher("1.0.0-SNAPSHOT").matches());
        assertTrue(FORK_MOD_VERSION.matcher("12.4.37-SNAPSHOT").matches());
        assertFalse(FORK_MOD_VERSION.matcher("1.0").matches(), "two segments is not this line");
        assertFalse(
                FORK_MOD_VERSION.matcher("1.0.0-build.7").matches(), "the run-number suffix is gone");
        assertFalse(FORK_MOD_VERSION.matcher("v1.0.0").matches(), "the v lives on the TAG, not here");

        // The shape check ALONE is not enough, and this is the pair that proves it: 2.2.050 matches
        // three-numeric-segments perfectly well and is still the exact defect being retired.
        assertTrue(FORK_MOD_VERSION.matcher("2.2.050-SNAPSHOT").matches());
        assertFalse(roundTripsThroughFabric("2.2.050"), "Fabric reports 2.2.050 as 2.2.50");
        assertEquals("2.2.50", Version.parse("2.2.050").getFriendlyString());

        assertTrue(roundTripsThroughFabric("1.0.0"));
        assertFalse(roundTripsThroughFabric("1.0.00"));
    }

    /**
     * build.gradle must have parsed the same list this test reads off disk. Catches a stale
     * configuration cache and a mis-split property (a trailing comma yielding a phantom entry).
     */
    @Test
    void theBuildParsedTheSameBandList() {
        final String fromBuild = System.getProperty("mcmmo.build.bandVersions");
        assertNotNull(fromBuild, "see theBuildWiringIsPresent()");

        assertEquals(
                String.join(",", declaredBandVersions()),
                fromBuild,
                "build.gradle parsed a different band list than gradle.properties declares.");
    }

    /**
     * The exact string that becomes the jar filename and the mod's reported version. Two failures
     * live here: a label built from the wrong end of the list, and a version string the loader cannot
     * parse — which would be discovered at boot, per band, by a player.
     */
    @Test
    void theComputedVersionCarriesTheBandLabelAndIsLoaderParseable() throws Exception {
        final String fromBuild = System.getProperty("mcmmo.build.version");
        assertNotNull(fromBuild, "see theBuildWiringIsPresent()");

        final List<String> declared = declaredBandVersions();
        final String expectedLabel = expectedBandLabel(declared);
        // ⚠️ resolvedModVersion(), NOT modVersion(): this assertion is about the LABEL, built on what
        // Gradle resolved. Rebuilding it from gradle.properties' text failed every band's release
        // build back when release.yml overrode mod_version (Phase 10). The declared-vs-resolved
        // relationship is checked by theResolvedModVersionIsExactlyTheDeclaredOne().
        final String expected = resolvedModVersion() + "+" + expectedLabel;

        assertEquals(
                expected,
                fromBuild,
                "the version build.gradle computed does not carry this band's label. The jar would be "
                        + "named after the wrong Minecraft versions.");

        // ⚠️ SEMANTIC, not merely "parsed". Measured against fabric-loader 0.19.3 on 2026-08-13:
        // Version.parse("not-a-version") does NOT throw — it returns a StringVersion, whose
        // getFriendlyString() echoes the input back verbatim. So asserting "it parsed" or "the label
        // survived the round-trip" passes for outright garbage; the check has to be that the result is
        // a SemanticVersion, which is what makes the version orderable at all. Build metadata after
        // '+' is exactly the part a hand-built version string gets wrong, and getting it wrong
        // downgrades the mod to a non-comparable version instead of failing.
        final Version parsed = Version.parse(fromBuild);
        assertInstanceOf(
                SemanticVersion.class,
                parsed,
                "Fabric could not read \"" + fromBuild + "\" as a semantic version; it degraded to "
                        + parsed.getClass().getSimpleName() + ", which no longer compares against "
                        + "other versions. Nothing at boot would report this.");
        assertTrue(
                parsed.getFriendlyString().contains(expectedLabel),
                "Fabric parsed \"" + fromBuild + "\" as \"" + parsed.getFriendlyString()
                        + "\", dropping the band label.");
    }

    // -----------------------------------------------------------------------------------------
    // Converse checks. A guard that has never failed is not known to work.
    // -----------------------------------------------------------------------------------------

    /**
     * {@link #stripSnapshot} is what {@link #theModVersionIsThisForksOwnUnpaddedSemver()} round-trips
     * through Fabric, so it must strip a SUFFIX and nothing else.
     *
     * <p>The declared-vs-resolved converse moved with the release path (D1): {@code scripts/release.py}
     * refuses a {@code --version} other than {@code mod_version} in {@code publish} and {@code check-jars},
     * and {@code scripts/test_release.py} feeds it one. In this class the two operands are the same
     * string by construction on every build, so a converse here would test {@code String.equals}.
     */
    @Test
    void theSnapshotStripIsASuffixOperation() {
        assertEquals("2.2.050", stripSnapshot("2.2.050-SNAPSHOT"));
        assertEquals("2.2.050", stripSnapshot("2.2.050"), "stripping must be idempotent");
        assertEquals("2.2.050-SNAPSHOT-1", stripSnapshot("2.2.050-SNAPSHOT-1"), "a suffix, not a substring");
    }

    @Test
    void theLabelRuleDistinguishesASingleVersionFromARange() {
        assertEquals("mc1.21.5", expectedBandLabel(List.of("1.21.5")));
        assertEquals("mc1.21.6-1.21.8", expectedBandLabel(List.of("1.21.6", "1.21.7", "1.21.8")));
        assertEquals("mc1.21.9-1.21.10", expectedBandLabel(List.of("1.21.9", "1.21.10")));

        // The endpoints, not the count: a two-version band is still a range.
        assertFalse(
                expectedBandLabel(List.of("1.21.9", "1.21.10")).equals("mc1.21.9"),
                "a multi-version band must not be labelled with only its lower endpoint");
    }

    /**
     * The detector must fire on inputs it is supposed to reject. Without this, every assertion above
     * could be passing because the comparison is inert rather than because the repo is correct.
     */
    @Test
    void theDetectorFiresOnADriftedListAndOnAGap() throws Exception {
        final VersionPredicate band = VersionPredicate.parse(">=1.21.6 <1.21.9");

        // Claims a version the predicate refuses -> the filename-lies case.
        assertFalse(band.test(Version.parse("1.21.5")), "1.21.5 is outside >=1.21.6 <1.21.9");
        assertFalse(band.test(Version.parse("1.21.9")), "1.21.9 is outside >=1.21.6 <1.21.9");
        assertTrue(band.test(Version.parse("1.21.7")), "1.21.7 is inside >=1.21.6 <1.21.9");

        // The unbounded-above case that theRangeIsNotUnboundedAboveTheBand() must catch.
        assertTrue(
                VersionPredicate.parse(">=1.21.6").test(Version.parse("1.22.0")),
                "a bare >=1.21.6 does accept 1.22.0 — this is the condition that test rejects");
        assertFalse(
                VersionPredicate.parse("~1.21.11").test(Version.parse("1.22.0")),
                "~1.21.11 is bounded at the next minor (but admits the next patch's pre-releases, "
                        + "which theLoaderRefusesEveryNonReleaseIdAroundTheBand() catches)");

        // The gap case: nextPatch is what theDeclaredListIsAscendingAndHasNoGaps() compares against.
        assertEquals("1.21.7", nextPatch("1.21.6"));
        assertFalse("1.21.8".equals(nextPatch("1.21.6")), "a skipped 1.21.7 must not read as adjacent");

        // ⚠️⚠️ THIS ASSERTION USED TO READ assertThrows(..., () -> nextPatch("1.21")), on
        // the premise that a two-component version is malformed. THAT PREMISE IS FALSE: `1.21` is a
        // real Minecraft release -- Mojang ships the head of every minor line with two components and
        // adds a patch only to the follow-ups -- and the band cut for it declares exactly that, so
        // the guard was failing the correct value. A two-component release is patch 0.
        assertEquals("1.21.1", nextPatch("1.21"), "1.21 is a real release and precedes 1.21.1");
        assertEquals("1.20.1", nextPatch("1.20"), "the whole 1.20 line (R-v) has this shape too");
        // ⚠️ THIS ASSERTION USED TO READ assertNull(previousPatch("1.21"), ...), on the reading
        // that a two-component version is patch 0 and therefore has nothing below it. That reading is
        // load-bearing in the wrong direction: theRangeDoesNotReachBelowTheDeclaredMinimum returns
        // early on null, so a band whose declared minimum is two-component -- `26.2` on master today
        // -- ran that guard as a no-op and reported green. 1.20 and 26.1 are both real releases and
        // both are correctly rejected by their band's predicate, so the guard can and must probe them.
        assertEquals("1.20", previousPatch("1.21"), "1.20 is the release below 1.21");
        assertEquals("26.1", previousPatch("26.2"), "26.1 is the release below 26.2 on Mojang's "
                + "YY.drop scheme -- the exact case that turned this guard off");
        assertNull(previousPatch("1.21.0"), "an explicit .0 patch has no predecessor to step to");
        assertNull(previousPatch("26.0"), "nor does the first drop of a year");

        // The intent the old assertion was reaching for survives, aimed at input that really is
        // malformed: a version must be rejected rather than silently treated as zero.
        assertThrows(IllegalArgumentException.class, () -> nextPatch("1"));
        assertThrows(IllegalArgumentException.class, () -> nextPatch("1.21.x"));
        assertThrows(IllegalArgumentException.class, () -> nextPatch("1.21-pre1"));
        assertThrows(IllegalArgumentException.class, () -> nextPatch(""));

        // ⚠️ Pins the trap that made the assertion above non-vacuous. Fabric does NOT reject a
        // nonsense version — it hands back a StringVersion that echoes the input, so a
        // "did it parse / did the label survive" check cannot tell garbage from a real version. If a
        // future loader starts throwing here instead, this fails and the sibling assertion can relax.
        final Version degraded = Version.parse("not-a-version");
        assertFalse(
                degraded instanceof SemanticVersion,
                "fabric-loader used to degrade an unparseable version to StringVersion rather than "
                        + "throwing; that is why the band-label check asserts SemanticVersion");
        assertEquals(
                "not-a-version",
                degraded.getFriendlyString(),
                "StringVersion echoes its input — the reason a contains() check alone is vacuous");
    }

    // -----------------------------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------------------------

    /** Mirrors the rule in build.gradle: one version is a point, more than one is an endpoint range. */
    private static String expectedBandLabel(List<String> declared) {
        return declared.size() == 1
                ? "mc" + declared.getFirst()
                : "mc" + declared.getFirst() + "-" + declared.getLast();
    }

    private static List<String> declaredBandVersions() {
        final Matcher matcher = BAND_VERSIONS.matcher(readStripped(GRADLE_PROPERTIES));
        assertTrue(
                matcher.find(),
                "gradle.properties declares no supported_minecraft_versions. build.gradle needs it to "
                        + "name the jar after the Minecraft versions this band's single jar runs on.");

        final List<String> versions = new ArrayList<>();
        for (String piece : matcher.group(1).split(",")) {
            final String trimmed = piece.trim();
            if (!trimmed.isEmpty()) {
                versions.add(trimmed);
            }
        }
        return versions;
    }

    /**
     * The {@code mod_version} as <em>declared in the file</em>. ⚠️ This is NOT necessarily the one the
     * build used — see {@link #resolvedModVersion()}. Use this only to check the declared-vs-resolved
     * relationship; never to rebuild the expected jar version.
     */
    private static String modVersion() {
        final Matcher matcher = MOD_VERSION.matcher(readStripped(GRADLE_PROPERTIES));
        assertTrue(matcher.find(), "gradle.properties declares no mod_version");
        return matcher.group(1);
    }

    /** The {@code mod_version} Gradle actually resolved, {@code -Pmod_version} override included. */
    private static String resolvedModVersion() {
        final String resolved = System.getProperty("mcmmo.build.modVersion");
        assertNotNull(resolved, "see theBuildWiringIsPresent()");
        return resolved;
    }

    /**
     * Whether Fabric reports the version back exactly as written. {@code Version#getFriendlyString}
     * is what ModMenu renders and what the loader compares, so a value that does not survive this
     * round trip is one the jar filename and the running game disagree about.
     */
    private static boolean roundTripsThroughFabric(String version) throws Exception {
        return Version.parse(version).getFriendlyString().equals(version);
    }

    private static String stripSnapshot(String version) {
        return version.endsWith("-SNAPSHOT")
                ? version.substring(0, version.length() - "-SNAPSHOT".length())
                : version;
    }

    /**
     * The built {@code depends.minecraft}, as the list of predicate strings the loader reads. A JSON
     * array is an OR of its items; a lone string is read as a one-item list, so a regression to the
     * old form is still evaluated (and then refused by the exactness checks) rather than unparsed.
     */
    private static List<String> minecraftDependPredicates() {
        final JsonObject depends =
                JsonParser.parseString(read(FABRIC_MOD_JSON)).getAsJsonObject().getAsJsonObject("depends");
        assertNotNull(depends, FABRIC_MOD_JSON + " declares no depends block");
        final JsonElement minecraft = depends.get("minecraft");
        assertNotNull(minecraft, FABRIC_MOD_JSON + " declares no depends.minecraft");

        final List<String> sources = new ArrayList<>();
        if (minecraft.isJsonArray()) {
            for (JsonElement item : minecraft.getAsJsonArray()) {
                sources.add(item.getAsString());
            }
        } else {
            sources.add(minecraft.getAsString());
        }
        assertFalse(sources.isEmpty(), FABRIC_MOD_JSON + "'s depends.minecraft is an empty array");
        return sources;
    }

    private static List<VersionPredicate> parsePredicates(List<String> sources) throws Exception {
        final List<VersionPredicate> predicates = new ArrayList<>();
        for (String source : sources) {
            predicates.add(VersionPredicate.parse(source));
        }
        return predicates;
    }

    /** The loader's reading of a {@code depends} array: the dependency holds if any item matches. */
    private static boolean loaderAccepts(List<VersionPredicate> predicates, Version version) {
        return predicates.stream().anyMatch(predicate -> predicate.test(version));
    }

    /**
     * The id the loader matches {@code depends.minecraft} against when the game reports
     * {@code id}. This is loader internals ({@code impl}) on purpose: the probe must see exactly what
     * the loader sees, and a re-implemented normalization would be a second rule that drifts.
     */
    private static String normalizedMinecraftId(String id) {
        return McVersionLookup.normalizeVersion(id, McVersionLookup.getRelease(id));
    }

    /**
     * Every non-release Minecraft id around {@code declared} that {@code predicates} would let boot,
     * as {@code "<id> (<normalized>)"}. Probed: each declared version's {@code -snapshot-1},
     * {@code -pre-1} and {@code -rc-1}; the same for the next patch and the next minor; and the next
     * patch and next minor releases, which exist on no list this band was proven on.
     */
    private static List<String> admittedNonReleaseIds(List<VersionPredicate> predicates, List<String> declared)
            throws Exception {
        final String last = declared.getLast();
        final int[] parts = split(last);
        final String hotfix = nextPatch(last);
        final String nextMinorRelease = parts[0] + "." + (parts[1] + 1);

        final List<String> bases = new ArrayList<>(declared);
        bases.add(hotfix);
        bases.add(nextMinorRelease);
        final List<String> probes = new ArrayList<>();
        for (String base : bases) {
            probes.add(base + "-snapshot-1");
            probes.add(base + "-pre-1");
            probes.add(base + "-rc-1");
        }
        probes.add(hotfix);
        probes.add(nextMinorRelease);

        final List<String> admitted = new ArrayList<>();
        for (String id : probes) {
            final String normalized = normalizedMinecraftId(id);
            if (loaderAccepts(predicates, Version.parse(normalized))) {
                admitted.add(id + " (" + normalized + ")");
            }
        }
        return admitted;
    }

    private static String nextPatch(String version) {
        final int[] parts = split(version);
        return parts[0] + "." + parts[1] + "." + (parts[2] + 1);
    }

    /**
     * The released Minecraft version immediately below {@code version}, or {@code null} when there
     * is none to probe.
     *
     * <p>⚠️⚠️ <b>A two-component version is NOT a dead end, and treating it as one made this
     * test's caller inert on the branch it matters most.</b> The rule is: decrement the component
     * the version actually spells. {@code 1.21.6} → {@code 1.21.5}, and {@code 26.2} →
     * {@code 26.1} — both of which are real, released versions that a predicate can be tested
     * against.
     *
     * <p>Returning {@code null} for {@code 26.2} is what the two-components-are-patch-0 reading
     * does, and {@link #theRangeDoesNotReachBelowTheDeclaredMinimum()} responds to {@code null} by
     * returning early. On a band whose whole declared list is {@code 26.2} that turns the lower-bound
     * guard off entirely — green, and proving nothing, on the one branch currently being ported.
     * {@code 26.1} exists, {@code ~26.2} correctly rejects it, and the guard should say so.
     *
     * <p>An explicit {@code x.y.0} still returns {@code null}: there is no {@code x.y.-1}, and no
     * Minecraft release is spelled with a literal trailing {@code .0} anyway. So does {@code x.0}.
     */
    private static String previousPatch(String version) {
        final int[] parts = split(version);
        if (parts[2] > 0) {
            return parts[0] + "." + parts[1] + "." + (parts[2] - 1);
        }
        if (!spellsAPatch(version) && parts[1] > 0) {
            return parts[0] + "." + (parts[1] - 1);
        }
        return null;
    }

    /**
     * Whether {@code version} was written with a third component at all, as opposed to having one
     * inferred as 0. {@link #split} deliberately erases that distinction — for comparison it does
     * not matter — but for stepping DOWN it is the whole question: {@code 1.21} steps to
     * {@code 1.20}, while a hypothetical {@code 1.21.0} steps nowhere.
     */
    private static boolean spellsAPatch(String version) {
        final Matcher matcher = SEMVER.matcher(version);
        return matcher.matches() && matcher.group(3) != null;
    }

    private static String nextMinor(String version) {
        final int[] parts = split(version);
        return parts[0] + "." + (parts[1] + 1) + ".0";
    }

    private static int[] split(String version) {
        final Matcher matcher = SEMVER.matcher(version);
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "not a bare major.minor.patch version: \"" + version + "\"");
        }
        // group(3) is null for a two-component release such as `1.21`, which is patch 0.
        return new int[] {
            Integer.parseInt(matcher.group(1)),
            Integer.parseInt(matcher.group(2)),
            matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3))
        };
    }

    /**
     * Comment lines are removed before matching. {@code gradle.properties} documents this band's
     * versions in prose directly above the property, so a naive match can bind to a commented-out or
     * illustrative value instead of the live one — the same trap {@link MixinAllowCoverageTest}
     * documents for javadoc.
     */
    private static String readStripped(Path file) {
        final StringBuilder stripped = new StringBuilder();
        for (String line : read(file).split("\\R")) {
            if (!line.stripLeading().startsWith("#")) {
                stripped.append(line).append('\n');
            }
        }
        return stripped.toString();
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file.toAbsolutePath(), e);
        }
    }
}
