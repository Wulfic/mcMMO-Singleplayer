package com.gmail.nossr50.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.forgespi.language.MavenVersionAdapter;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.Restriction;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

/**
 * The BUILT {@code mods.toml} and {@code pack.mcmeta} of this node, read with Forge's own range parser
 * ({@link MavenVersionAdapter}, forgespi 8.0.0 on every pin, 62 to 66): the jar declares exactly the Minecraft releases
 * it was proven on and the Forge builds it was proven on (TODO.md 85.H). AGENTS.md, Build matrix: no snapshot,
 * pre-release, release candidate or untested hotfix may get in, and a pre-release sorts BELOW its release, so a
 * half-open range would admit one. Shaped after {@code NeoForgeMetadataTest}.
 */
class ForgeMetadataTest {

    /** {@code modId = "x"} then, within the same block, {@code versionRange = "y"}. */
    private static final Pattern DEPENDENCY = Pattern.compile(
            "\\[\\[dependencies\\.mcmmo]]\\s*\\R\\s*modId\\s*=\\s*\"([^\"]+)\"(?:\\s*\\R(?!\\s*\\[)[^\\n]*)*?"
                    + "\\s*versionRange\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern LOADER_VERSION = Pattern.compile("(?m)^loaderVersion\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern PACK_FORMAT = Pattern.compile("\"(min_format|max_format)\"\\s*:\\s*(\\d+)");

    private static String prop(String key) {
        final String value = System.getProperty(key);
        assertNotNull(value, key + " is not set: forge/build.gradle passes it to every Test task");
        return value;
    }

    private static List<String> bandVersions() {
        return List.of(prop("mcmmo.build.bandVersions").split(","));
    }

    private static String builtToml() throws IOException {
        final String toml = Files.readString(Path.of(prop("mcmmo.builtModsToml")), StandardCharsets.UTF_8);
        assertFalse(toml.contains("${"), "the built mods.toml still holds an unexpanded ${...}");
        return toml;
    }

    static Map<String, String> dependencyRanges(String toml) {
        final Map<String, String> ranges = new LinkedHashMap<>();
        final Matcher m = DEPENDENCY.matcher(toml);
        while (m.find()) {
            ranges.put(m.group(1), m.group(2));
        }
        return ranges;
    }

    private static boolean admits(VersionRange range, String version) {
        return range.containsVersion(new DefaultArtifactVersion(version));
    }

    /** The ids a Minecraft range must reject: every snapshot shape near the band, and the next hotfix of each line. */
    private static List<String> mustReject(List<String> band) {
        final List<String> ids = new ArrayList<>();
        for (String v : band) {
            ids.add(v + "-pre-1");
            ids.add(v + "-rc-1");
            ids.add(v + "-snapshot-1");
            final String[] parts = v.split("\\.");
            final String hotfix = parts.length == 2 ? v + ".1" : parts[0] + "." + parts[1] + "."
                    + (Integer.parseInt(parts[2]) + 1);
            if (!band.contains(hotfix)) {
                ids.add(hotfix);
                ids.add(hotfix + "-pre-1");
                ids.add(hotfix + "-rc-1");
            }
        }
        final String[] last = band.get(band.size() - 1).split("\\.");
        final String next = last[0] + "." + (Integer.parseInt(last[1]) + 1);
        ids.add(next + "-snapshot-1");
        ids.add(next);
        ids.add("26w14a");
        return ids;
    }

    private static VersionRange forgeRange() throws IOException {
        final String declared = dependencyRanges(builtToml()).get("forge");
        assertNotNull(declared, "the built mods.toml declares no forge dependency");
        assertEquals(prop("mcmmo.build.forgeRange"), declared, "the built forge range is not gradle.properties'");
        return MavenVersionAdapter.createFromVersionSpec(declared);
    }

    private static int major(Restriction r) {
        return Integer.parseInt(r.getLowerBound().toString().split("\\.")[0]);
    }

    @Test
    void minecraftIsExactlyTheReleasesThisJarWasProvenOn() throws IOException {
        final List<String> band = bandVersions();
        final String declared = dependencyRanges(builtToml()).get("minecraft");
        assertNotNull(declared, "the built mods.toml declares no minecraft dependency");
        final VersionRange range = MavenVersionAdapter.createFromVersionSpec(declared);
        for (String v : band) {
            assertTrue(admits(range, v), "minecraft range " + declared + " rejects " + v
                    + ", which supported_minecraft_versions declares");
        }
        for (String id : mustReject(band)) {
            assertFalse(admits(range, id), "minecraft range " + declared + " admits " + id
                    + ", which no build was proven on (AGENTS.md: full releases only)");
        }
    }

    @Test
    void forgeFloorIsThePinOnThePinsLine() throws IOException {
        final String pin = prop("mcmmo.build.forgeVersion");
        final VersionRange range = forgeRange();
        assertTrue(admits(range, pin), "forge range " + range + " rejects the pin " + pin);
        final Restriction pinLine = range.getRestrictions().stream()
                .filter(r -> r.containsVersion(new DefaultArtifactVersion(pin))).findFirst().orElseThrow();
        assertTrue(pinLine.isLowerBoundInclusive(), "the pin's interval excludes its own floor: " + range);
        assertEquals(pin, pinLine.getLowerBound().toString(),
                "the floor on the pin's line must be the pin, the one build this jar was compiled and proven on");
    }

    /**
     * Forge publishes one major per Minecraft release (62 = 26.1, 63 = 26.1.1, 64 = 26.1.2, 65 = 26.2, 66 = 26.3), so the
     * range is one interval per release the jar ships to, each {@code [<floor>,<major + 1>)}: no build of another
     * Minecraft gets in, and nothing below the build proven on that line.
     */
    @Test
    void forgeIsOneMajorPerMinecraftReleaseFlooredAtTheProvenBuild() throws IOException {
        final List<String> band = bandVersions();
        final VersionRange range = forgeRange();
        final List<Restriction> lines = range.getRestrictions();
        assertEquals(band.size(), lines.size(),
                "forge range " + range + " needs one interval per Minecraft release the jar ships to " + band);
        int previous = -1;
        for (Restriction line : lines) {
            assertNotNull(line.getLowerBound(), "an interval with no floor admits every older Forge: " + range);
            assertTrue(line.isLowerBoundInclusive(), "an interval excludes the build it was proven on: " + range);
            final int major = major(line);
            assertTrue(major > previous, "the intervals must be distinct majors, ascending: " + range);
            previous = major;
            assertNotNull(line.getUpperBound(), "an open interval admits every later Forge major: " + range);
            assertEquals(String.valueOf(major + 1), line.getUpperBound().toString(),
                    "an interval must end at the next major, exclusive: " + range);
            assertFalse(line.isUpperBoundInclusive(), "an interval admits the next major's .0: " + range);
            assertFalse(admits(range, (major + 1) + ".0.0"), "forge range " + range + " admits " + (major + 1)
                    + ".0.0, a build for another Minecraft");
            final String floor = line.getLowerBound().toString();
            if (!floor.equals(major + ".0.0")) {
                assertFalse(admits(range, major + ".0.0"), "forge range " + range + " admits " + major
                        + ".0.0, below the build proven on that line");
            }
        }
    }

    /** javafml's version is Forge's major: the loader range must accept every major the forge range declares. */
    @Test
    void loaderVersionAcceptsEveryDeclaredMajor() throws IOException {
        final Matcher m = LOADER_VERSION.matcher(builtToml());
        assertTrue(m.find(), "the built mods.toml has no loaderVersion");
        final VersionRange loader = MavenVersionAdapter.createFromVersionSpec(m.group(1));
        for (Restriction line : forgeRange().getRestrictions()) {
            assertTrue(admits(loader, String.valueOf(major(line))), "loaderVersion " + m.group(1)
                    + " rejects javafml " + major(line) + ", so Forge " + line.getLowerBound() + " refuses the jar");
        }
    }

    /**
     * Forge Config API Port is REQUIRED from the node's pin (TODO.md 85.R-am): settings.toml is a NeoForge ModConfigSpec,
     * and without FCAP Forge must refuse mcMMO at load with a message, not run it with a config that never loaded.
     */
    @Test
    void forgeConfigApiPortIsAMandatoryDependencyFromThePin() throws IOException {
        final String toml = builtToml();
        assertEquals("[" + prop("mcmmo.build.fcapVersion") + ",)", dependencyRanges(toml).get("forgeconfigapiport"),
                "the built mods.toml must declare forgeconfigapiport from fcap_version");
        assertTrue(Pattern.compile("modId\\s*=\\s*\"forgeconfigapiport\"\\s*mandatory\\s*=\\s*true").matcher(toml).find(),
                "forgeconfigapiport must be mandatory: " + toml);
    }

    /** Without a pack.mcmeta for its own data format, Forge skips the mod's data (../Commitment). */
    @Test
    void packFormatIsTheNodesDataFormat() throws IOException {
        assertPackFormat("mcmmo.builtPackMcmeta");
    }

    /**
     * The probe jar too: without one, Forge's client stops on its mod-loading warnings screen and gate 14 never
     * reaches the title screen (TODO.md 85.H M23).
     */
    @Test
    void probePackFormatIsTheNodesDataFormat() throws IOException {
        assertPackFormat("mcmmo.builtProbePackMcmeta");
    }

    private static void assertPackFormat(String builtFileProperty) throws IOException {
        final String mcmeta = Files.readString(Path.of(prop(builtFileProperty)), StandardCharsets.UTF_8);
        final Map<String, String> formats = new LinkedHashMap<>();
        final Matcher m = PACK_FORMAT.matcher(mcmeta);
        while (m.find()) {
            formats.put(m.group(1), m.group(2));
        }
        final String expected = prop("mcmmo.build.forgePackFormat");
        assertEquals(Map.of("min_format", expected, "max_format", expected), formats,
                "the built pack.mcmeta must declare exactly forge_pack_format: " + mcmeta);
    }

    /** The detector: planted bad ranges are caught, so the assertions above can fail. */
    @Test
    void plantedOpenRangesAreRejected() {
        final String toml = """
                [[dependencies.mcmmo]]
                modId = "forge"
                mandatory = true
                versionRange = "[66.1.0,)"

                [[dependencies.mcmmo]]
                modId = "minecraft"
                mandatory = true
                versionRange = "[26.3,26.4)"
                """;
        final Map<String, String> ranges = dependencyRanges(toml);
        assertEquals("[66.1.0,)", ranges.get("forge"));
        assertEquals("[26.3,26.4)", ranges.get("minecraft"));
        final VersionRange open = MavenVersionAdapter.createFromVersionSpec(ranges.get("minecraft"));
        assertTrue(mustReject(List.of("26.3")).stream().anyMatch(id -> admits(open, id)),
                "a half-open [26.3,26.4) admits a 26.3.1 hotfix, and the reject list must see it");
        assertTrue(admits(MavenVersionAdapter.createFromVersionSpec(ranges.get("forge")), "67.0.0"),
                "an open forge range admits the next major: this is why each interval ends at major + 1");
    }
}
