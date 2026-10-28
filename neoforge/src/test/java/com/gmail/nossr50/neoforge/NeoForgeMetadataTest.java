package com.gmail.nossr50.neoforge;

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
import net.neoforged.neoforgespi.language.MavenVersionAdapter;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.Restriction;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

/**
 * The BUILT {@code neoforge.mods.toml} of this node declares exactly the Minecraft releases the jar was proven on
 * and the NeoForge builds it was proven on, read with FML's own range parser ({@link MavenVersionAdapter}, which
 * {@code ModInfo} uses for every dependency). AGENTS.md, Build matrix: no snapshot, pre-release, release candidate
 * or untested hotfix may get in, and a pre-release sorts BELOW its release, so a half-open range would admit one.
 */
class NeoForgeMetadataTest {

    /** {@code modId = "x"} then, within the same block, {@code versionRange = "y"}. */
    private static final Pattern DEPENDENCY = Pattern.compile(
            "\\[\\[dependencies\\.mcmmo]]\\s*\\R\\s*modId\\s*=\\s*\"([^\"]+)\"(?:\\s*\\R(?!\\s*\\[)[^\\n]*)*?"
                    + "\\s*versionRange\\s*=\\s*\"([^\"]+)\"");

    private static String prop(String key) {
        final String value = System.getProperty(key);
        assertNotNull(value, key + " is not set: neoforge/build.gradle passes it to every Test task");
        return value;
    }

    private static List<String> bandVersions() {
        return List.of(prop("mcmmo.build.bandVersions").split(","));
    }

    private static Map<String, String> declaredRanges() throws IOException {
        final String toml = Files.readString(Path.of(prop("mcmmo.builtModsToml")), StandardCharsets.UTF_8);
        assertFalse(toml.contains("${"), "the built neoforge.mods.toml still holds an unexpanded ${...}");
        return dependencyRanges(toml);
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

    @Test
    void minecraftIsExactlyTheReleasesThisJarWasProvenOn() throws IOException {
        final List<String> band = bandVersions();
        final String declared = declaredRanges().get("minecraft");
        assertNotNull(declared, "the built neoforge.mods.toml declares no minecraft dependency");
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
    void neoForgeFloorIsThePinOnThePinsLine() throws IOException {
        final String pin = prop("mcmmo.build.neoforgeVersion");
        final String declared = declaredRanges().get("neoforge");
        assertNotNull(declared, "the built neoforge.mods.toml declares no neoforge dependency");
        final VersionRange range = MavenVersionAdapter.createFromVersionSpec(declared);
        assertTrue(admits(range, pin), "neoforge range " + declared + " rejects the pin " + pin);

        final Restriction pinLine = range.getRestrictions().stream()
                .filter(r -> r.containsVersion(new DefaultArtifactVersion(pin))).findFirst().orElseThrow();
        assertNotNull(pinLine.getLowerBound(), "the pin's interval has no floor: " + declared);
        assertTrue(pinLine.isLowerBoundInclusive(), "the pin's interval excludes its own floor: " + declared);
        assertEquals(pin, pinLine.getLowerBound().toString(),
                "the floor on the pin's line must be the pin, the one build this jar was compiled and proven on");
    }

    @Test
    void neoForgeCoversEveryMinecraftLineAndNoOther() throws IOException {
        final List<String> band = bandVersions();
        final String declared = declaredRanges().get("neoforge");
        assertNotNull(declared, "the built neoforge.mods.toml declares no neoforge dependency");
        final VersionRange range = MavenVersionAdapter.createFromVersionSpec(declared);
        assertEquals(band.size(), range.getRestrictions().size(),
                "neoforge range " + declared + " needs one interval per Minecraft release the jar ships to " + band);
        for (String v : band) {
            // NeoForge numbers a build <mc major>.<mc minor>.<mc patch or 0>.<build>: 26.3 -> 26.3.0.x.
            final String line = v.split("\\.").length == 2 ? v + ".0" : v;
            final String[] p = line.split("\\.");
            final String nextLine = p[0] + "." + p[1] + "." + (Integer.parseInt(p[2]) + 1);
            final boolean covered = range.getRestrictions().stream().anyMatch(r -> r.getLowerBound() != null
                    && r.getLowerBound().toString().startsWith(line + ".")
                    && r.getUpperBound() != null && r.getUpperBound().toString().equals(nextLine)
                    && !r.isUpperBoundInclusive());
            assertTrue(covered, "neoforge range " + declared + " has no interval [" + line + ".<build>," + nextLine
                    + ") for Minecraft " + v);
            assertFalse(admits(range, nextLine + ".1"), "neoforge range " + declared + " admits " + nextLine
                    + ".1, a build for an untested Minecraft");
        }
    }

    /** The detector: planted bad ranges are caught, so the assertions above can fail. */
    @Test
    void plantedOpenRangesAreRejected() {
        final String toml = """
                [[dependencies.mcmmo]]
                modId = "neoforge"
                type = "required"
                versionRange = "[26.3.0.99,)"

                [[dependencies.mcmmo]]
                modId = "minecraft"
                type = "required"
                versionRange = "[26.3,26.4)"
                """;
        final Map<String, String> ranges = dependencyRanges(toml);
        assertEquals("[26.3.0.99,)", ranges.get("neoforge"));
        assertEquals("[26.3,26.4)", ranges.get("minecraft"));
        final VersionRange open = MavenVersionAdapter.createFromVersionSpec(ranges.get("minecraft"));
        assertTrue(mustReject(List.of("26.3")).stream().anyMatch(id -> admits(open, id)),
                "a half-open [26.3,26.4) admits a 26.3.1 hotfix, and the reject list must see it");
        assertTrue(admits(MavenVersionAdapter.createFromVersionSpec("[26.3,26.4)"), "26.4-snapshot-1"),
                "Maven sorts a pre-release below its release: this is why the ranges are exact unions");
    }
}
