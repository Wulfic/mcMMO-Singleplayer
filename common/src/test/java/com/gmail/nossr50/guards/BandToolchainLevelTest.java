package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import com.gmail.nossr50.util.NodePaths;

/**
 * <b>The per-band toolchain guard</b> (ruling R-aa, multi-version TODO &sect;41.1): the JDK level
 * this band compiles against is declared <em>once</em>, in {@code gradle.properties}, and every
 * consumer reads it.
 *
 * <p><b>Why this guard exists.</b> {@code 26.x} requires Java 25 — Mojang's own version manifest
 * says {@code javaVersion.majorVersion: 25} for {@code 26.1} through {@code 26.2} — while every
 * {@code 1.21.x} band requires 21. That number used to be hardcoded in <b>five</b> places: four in
 * {@code build.gradle} ({@code sourceCompatibility}, {@code targetCompatibility}, the toolchain and
 * {@code options.release}) and a fifth in {@code .github/workflows/release.yml}, which was stuck at
 * {@code '21'} on <em>all eight branches including the one that needs 25</em>.
 *
 * <p>So the workflow refers to the key and the <em>value</em> lives in {@code gradle.properties}.
 * On {@code mc/26.x} the workflow is {@code ci.yml} (TODO.md &sect;97, 85.J): its plan job reads the
 * key through {@code scripts/release.py}, and every {@code setup-java} installs the plan's output.
 *
 * <p><b>&#9888;&#9888; The assertion that carries the weight is
 * {@link #theCompiledBytecodeTargetsTheDeclaredLevel()}.</b> Checking that the build handed us a
 * number matching {@code gradle.properties} proves only that two strings agree — a
 * {@code build.gradle} that had kept its literal {@code 25} and also passed a literal {@code 25} to
 * the test would pass it. Reading the class-file major version out of this very test's own
 * {@code .class} bytes proves {@code javac} actually ran with {@code --release <n>}, which is the
 * fact the players' launcher enforces.
 *
 * <p>The failure mode being prevented is silent in every direction that matters: a band compiled
 * against the wrong release <em>builds</em> clean, <em>tests</em> clean, and dies at the player's
 * launcher with {@code UnsupportedClassVersionError}. No gate in this repository would see it.
 *
 * <p>&#9888; <b>This class must not live in {@code com.gmail.nossr50.mc.mixin}</b> — same
 * reason as {@link BandVersionLabelTest}: the Mixin transformer claims every class in the package
 * {@code mcmmo.mixins.json} declares, including a test.
 */
class BandToolchainLevelTest {

    /** Relative to the project dir, which Gradle sets as the test working directory. */
    private static final Path GRADLE_PROPERTIES = NodePaths.repo("gradle.properties");

    private static final Path CI_WORKFLOW = NodePaths.repo(".github", "workflows", "ci.yml");

    private static final Path RELEASE_TOOL = NodePaths.repo("scripts", "release.py");

    /** {@code java_version=25} — ignores comment lines. */
    private static final Pattern JAVA_VERSION =
            Pattern.compile("^\\s*java_version\\s*=\\s*(\\S.*?)\\s*$", Pattern.MULTILINE);

    /**
     * A hardcoded JDK level in the workflow — {@code java-version: '21'} or {@code java-version: 21}.
     *
     * <p>Deliberately does NOT match {@code java-version: ${{ ... }}}, which is the form R-aa
     * requires: {@code $} is excluded from the value.
     */
    private static final Pattern HARDCODED_JAVA_VERSION =
            Pattern.compile("^\\s*java-version\\s*:\\s*['\"]?(\\d+)['\"]?\\s*$", Pattern.MULTILINE);

    /**
     * The plan job's declared output. Without it {@code needs.plan.outputs.java_version} is empty.
     *
     * <p>&#9888; This exists because the export's absence was <em>measured</em> vacuous on
     * {@code release.yml}: deleting it left the suite green, since the other assertions still
     * matched other text in the file.
     */
    private static final Pattern PLAN_EXPORTS_JAVA = Pattern.compile(
            "(?m)^      java_version: \\$\\{\\{ steps\\.plan\\.outputs\\.java_version }}$");

    /** Every JDK the workflow installs must be the planned one. */
    private static final String PLANNED_JDK = "java-version: ${{ needs.plan.outputs.java_version }}";

    /** A job's {@code needs:} that includes the plan job: {@code needs: plan} or {@code needs: [plan, ...]}. */
    private static final Pattern NEEDS_PLAN =
            Pattern.compile("(?m)^    needs: (plan|\\[(?:[\\w-]+, )*plan(?:, [\\w-]+)*\\])$");

    /** The class-file major version for Java N is N + 44 (Java 8 is 52, 21 is 65, 25 is 69). */
    private static final int CLASS_FILE_MAJOR_OFFSET = 44;

    // -----------------------------------------------------------------------------------------
    // The load-bearing direction: what the compiler ACTUALLY did, not what a file says it did.
    // -----------------------------------------------------------------------------------------

    /**
     * The bytecode this suite is running from must target exactly the declared level.
     *
     * <p>This is the assertion that cannot be satisfied by two files agreeing with each other. If
     * {@code build.gradle} ignored {@code java_version} and kept a literal, the class files would
     * carry the literal's major version and this fails.
     */
    @Test
    void theCompiledBytecodeTargetsTheDeclaredLevel() throws Exception {
        final int declared = declaredJavaVersion();
        final int major = classFileMajorVersion();
        assertEquals(declared + CLASS_FILE_MAJOR_OFFSET, major,
                () -> "gradle.properties declares java_version=" + declared + ", so javac should "
                        + "have compiled with --release " + declared + " and emitted class-file "
                        + "major version " + (declared + CLASS_FILE_MAJOR_OFFSET) + ". This class "
                        + "is actually major version " + major + " (Java "
                        + (major - CLASS_FILE_MAJOR_OFFSET) + "). build.gradle is not reading the "
                        + "key -- see ruling R-aa. A band compiled against the wrong release builds "
                        + "clean, tests clean, and fails at the player's launcher with "
                        + "UnsupportedClassVersionError.");
    }

    /**
     * The build resolved the same level the file declares.
     *
     * <p>Weaker than the bytecode check above and kept because it names the <em>wiring</em>
     * specifically: it fails when {@code build.gradle} stops handing the value over, which is the
     * first thing a well-meaning simplification deletes.
     */
    @Test
    void theBuildResolvedTheDeclaredLevel() {
        final String resolved = System.getProperty("mcmmo.build.javaVersion");
        assertNotNull(resolved, "build.gradle no longer hands the test suite "
                + "mcmmo.build.javaVersion. Without it this guard cannot tell what the build "
                + "actually resolved and would be checking gradle.properties against itself.");
        assertEquals(declaredJavaVersion(), Integer.parseInt(resolved.trim()),
                () -> "the build resolved Java " + resolved + " but gradle.properties declares "
                        + declaredJavaVersion() + ".");
    }

    // -----------------------------------------------------------------------------------------
    // The workflow states no number of its own: the plan reads java_version and hands it on.
    // -----------------------------------------------------------------------------------------

    @Test
    void theCiWorkflowPinsNoJdkLevelOfItsOwn() {
        final String yaml = read(CI_WORKFLOW);
        final Matcher m = HARDCODED_JAVA_VERSION.matcher(yaml);
        final boolean hardcoded = m.find();
        assertFalse(hardcoded, () -> CI_WORKFLOW + " hardcodes java-version: " + m.group(1)
                + ". The level is declared once, in gradle.properties (java_version); a literal here "
                + "is a second copy that goes stale, as release.yml's '21' did on all eight branches "
                + "including the one needing 25. See ruling R-aa.");
    }

    /**
     * The plan job EXPORTS the level {@code scripts/release.py} read out of {@code gradle.properties},
     * and every {@code setup-java} installs that output.
     */
    @Test
    void theCiWorkflowInstallsTheLevelThePlanRead() {
        final String yaml = read(CI_WORKFLOW);
        assertTrue(PLAN_EXPORTS_JAVA.matcher(yaml).find(), () -> CI_WORKFLOW + " no longer declares "
                + "the plan job output java_version: ${{ steps.plan.outputs.java_version }}. An output "
                + "that is never declared is empty, and setup-java would be handed nothing.");
        final int setups = count(yaml, "uses: actions/setup-java@");
        assertTrue(setups > 0, () -> CI_WORKFLOW + " no longer sets up a JDK at all.");
        assertEquals(setups, count(yaml, PLANNED_JDK), () -> "every setup-java in " + CI_WORKFLOW
                + " must say " + PLANNED_JDK + ", or it installs a level nothing declares.");
        final String tool = read(RELEASE_TOOL);
        assertTrue(tool.contains("props.get(\"java_version\"") && tool.contains("\"java_version\": band.java_version"),
                () -> RELEASE_TOOL + " no longer reads java_version out of gradle.properties into the "
                        + "plan's java_version output. Reading a value and not using it is the shape of "
                        + "every vacuous guard in this repository.");
    }

    /**
     * Every job that installs a JDK must need the plan job, or the output it installs is empty.
     *
     * <p>Ordering assertions look pedantic until they fire. {@code BandVersionLabelTest} carries the
     * same shape for the stale-{@code mod_version} refusal.
     */
    @Test
    void everyJobThatInstallsAJdkNeedsThePlan() {
        final String yaml = read(CI_WORKFLOW);
        final int jobsAt = yaml.indexOf("\njobs:\n");
        assertTrue(jobsAt >= 0, () -> CI_WORKFLOW + " has no jobs: block.");
        int checked = 0;
        for (String job : yaml.substring(jobsAt).split("\n(?=  [a-z][\\w-]*:\n)")) {
            if (job.contains("uses: actions/setup-java@")) {
                checked++;
                assertTrue(NEEDS_PLAN.matcher(job).find(), () -> "a job in " + CI_WORKFLOW
                        + " installs a JDK without needing the plan job: " + job.lines().findFirst().orElse(""));
            }
        }
        final int jdkJobs = checked;
        assertTrue(jdkJobs >= 2, () -> "expected the test and jars jobs to install a JDK; found " + jdkJobs);
    }

    // -----------------------------------------------------------------------------------------
    // The declared value itself.
    // -----------------------------------------------------------------------------------------

    @Test
    void theDeclaredLevelIsAPlainMajorVersion() {
        final String raw = rawJavaVersion();
        assertTrue(raw.matches("\\d+"), () -> "gradle.properties has java_version='" + raw
                + "'. Write the major version alone, e.g. java_version=21 -- both build.gradle and "
                + "scripts/release.py parse it as a plain integer.");
        final int level = Integer.parseInt(raw);
        assertTrue(level >= 21, () -> "gradle.properties declares java_version=" + level
                + ". No supported band builds below Java 21 (the 1.21.x line's requirement), so "
                + "this is a typo or a copy from somewhere older.");
    }

    // -----------------------------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------------------------

    private int declaredJavaVersion() {
        return Integer.parseInt(rawJavaVersion());
    }

    private String rawJavaVersion() {
        final Matcher m = JAVA_VERSION.matcher(read(GRADLE_PROPERTIES));
        assertTrue(m.find(), () -> GRADLE_PROPERTIES + " declares no java_version. It is a PER-BAND "
                + "fact (26.x needs 25, the 1.21.x bands need 21) that build.gradle and "
                + "scripts/release.py both read from there -- see ruling R-aa. build.gradle refuses to "
                + "configure without it, so a green run here with the key missing is impossible; "
                + "if you are reading this, the key was removed and something re-added a literal.");
        return m.group(1).trim();
    }

    /** Bytes 6-7 of any class file are its major version, big-endian. */
    private int classFileMajorVersion() throws IOException {
        final String resource = "/" + getClass().getName().replace('.', '/') + ".class";
        try (InputStream in = getClass().getResourceAsStream(resource)) {
            assertNotNull(in, () -> "cannot read this test's own class file at " + resource
                    + ", so the compiled bytecode level cannot be checked.");
            final byte[] head = in.readNBytes(8);
            assertEquals(8, head.length, "class file is truncated");
            assertEquals((byte) 0xCA, head[0], "not a class file (bad magic)");
            return ((head[6] & 0xFF) << 8) | (head[7] & 0xFF);
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + path.toAbsolutePath(), e);
        }
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + needle.length())) {
            n++;
        }
        return n;
    }
}
