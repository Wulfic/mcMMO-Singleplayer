package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import org.junit.jupiter.api.Test;
import com.gmail.nossr50.util.NodePaths;

/**
 * <b>The jar's {@code fabricloader} floor is one that Fabric AND Quilt can satisfy</b> (TODO.md 85.F, owner ruling 6).
 *
 * <p>Quilt runs the Fabric jar, and Quilt Loader answers {@code depends.fabricloader} with the version it
 * <i>provides</i>, which trails Fabric's: Quilt {@code 0.30.1} provides {@code 0.19.3}. Until 85.F the floor was the
 * node's dev pin, so the 26.3 jar declared {@code >=0.19.5} and a real Quilt server refused it at load (measured
 * 2026-10-29). Nothing compiles or tests against Quilt, so that refusal is invisible to every suite: this class is the
 * only thing between a pin bump and a jar Quilt will not load.
 *
 * <p>Three facts, each read from what the build resolved, never re-derived from {@code gradle.properties}:
 * <ol>
 *   <li>the floor ({@code loader_floor.<node>}) is at or below this node's Fabric pin, so the dev run proves a version
 *       the floor admits;</li>
 *   <li>the floor is at or below the {@code fabricloader} the pinned Quilt Loader provides, read from that jar's own
 *       {@code quilt.mod.json};</li>
 *   <li>the built {@code fabric.mod.json} declares exactly {@code >=<floor>}.</li>
 * </ol>
 *
 * <p><b>A node Quilt cannot run (TODO.md R-an)</b> says so in {@code quilt_unsupported.<node>=<dated reason>}, and
 * fact 2 turns <b>converse</b> there: the floor must be <i>above</i> what Quilt provides, and the reason must carry a
 * date. The day a Quilt Loader can run the node, this fails: Quilt comes back to that node (prove it with gates 3 /
 * 14 / 15 on Quilt and delete the key) instead of staying dropped by inertia.
 *
 * <p>&#9888; The Quilt jar is a declared input of {@code :test} ({@code fabric/build.gradle}). Read undeclared, a Quilt
 * bump would leave {@code :test} UP-TO-DATE and this guard would never run against the new jar.
 */
class QuiltFloorTest {

    private static final Path FABRIC_MOD_JSON = NodePaths.processedResources().resolve("fabric.mod.json");

    @Test
    void theFloorIsAtOrBelowBothLoaders() {
        final String floor = required("mcmmo.build.loaderFloor");
        final String pin = required("mcmmo.build.loaderVersion");
        final String quilt = providedFabricloader(readQuiltModJson(Path.of(required("mcmmo.quiltLoaderJar"))));
        final List<String> problems = problems(floor, pin, quilt, System.getProperty("mcmmo.build.quiltUnsupported", ""));
        assertTrue(problems.isEmpty(), () -> "node " + NodePaths.node() + ": " + problems);
    }

    @Test
    void theBuiltFabricModJsonDeclaresTheFloor() {
        final JsonObject depends = JsonParser.parseString(read(FABRIC_MOD_JSON)).getAsJsonObject()
                .getAsJsonObject("depends");
        final JsonElement declared = depends == null ? null : depends.get("fabricloader");
        assertTrue(declared != null && declared.isJsonPrimitive(),
                () -> FABRIC_MOD_JSON + " declares no depends.fabricloader string");
        assertEquals(">=" + required("mcmmo.build.loaderFloor"), declared.getAsString(),
                () -> FABRIC_MOD_JSON + " must declare the node's loader_floor; processResources no longer expands it");
    }

    // -----------------------------------------------------------------------------------------
    // The check itself, fed planted input. A check that never reports is indistinguishable from a clean build.
    // -----------------------------------------------------------------------------------------

    @Test
    void theCheckReportsAFloorAboveEitherLoader() {
        assertEquals(1, problems("0.19.5", "0.19.3", "0.19.5", "").size(), "floor above the Fabric pin");
        assertEquals(1, problems("0.19.5", "0.19.5", "0.19.3", "").size(), "floor above Quilt's provided fabricloader");
        assertEquals(2, problems("0.20.0", "0.19.5", "0.19.3", "").size(), "floor above both");
    }

    @Test
    void theCheckPassesAFloorAtOrBelowBothLoaders() {
        assertEquals(List.of(), problems("0.19.3", "0.19.3", "0.19.3", ""), "equal to both");
        assertEquals(List.of(), problems("0.19.3", "0.19.5", "0.19.3", ""), "85.F's 26.3 shape: below the pin, equal to Quilt");
        assertEquals(List.of(), problems("0.19.4", "0.19.5", "0.19.5", ""), "R-am's 26.3 shape: below the pin and Quilt");
        assertEquals(List.of(), problems("0.18.4", "0.19.5", "0.19.3", ""), "below both");
    }

    private static final String DATED_REASON = "2026-12-22: every Quilt Loader provides fabricloader 0.19.5";

    @Test
    void aQuiltUnsupportedNodePassesOnlyWhileQuiltReallyCannotRunIt() {
        assertEquals(List.of(), problems("0.20.0", "0.20.1", "0.19.5", DATED_REASON), "R-an's 26.4.1 shape");
        assertEquals(1, problems("0.20.0", "0.20.1", "0.20.0", DATED_REASON).size(),
                "Quilt caught up (provides the floor): the key must go and Quilt be proven");
        assertEquals(1, problems("0.19.4", "0.19.5", "0.19.5", DATED_REASON).size(),
                "a key on a node Quilt runs today");
    }

    @Test
    void aQuiltUnsupportedReasonMustBeDated() {
        assertEquals(1, problems("0.20.0", "0.20.1", "0.19.5", "Quilt is behind").size(), "undated");
        assertEquals(1, problems("0.20.0", "0.20.1", "0.19.5", "   ").size(), "blank, set: not the same as absent");
        assertEquals(1, problems("0.20.0", "0.20.1", "0.19.5", "").size(), "absent: Quilt refuses, and nothing says so");
    }

    @Test
    void theProvidesReaderFindsFabricloaderAndRefusesWithoutIt() {
        assertEquals("0.19.3", providedFabricloader("{\"quilt_loader\": {\"provides\": ["
                + "{\"id\": \"other\", \"version\": \"9.9.9\"}, {\"id\": \"fabricloader\", \"version\": \"0.19.3\"}]}}"));
        assertThrows(IllegalStateException.class,
                () -> providedFabricloader("{\"quilt_loader\": {\"provides\": [{\"id\": \"other\", \"version\": \"1\"}]}}"));
        assertThrows(IllegalStateException.class, () -> providedFabricloader("{\"quilt_loader\": {}}"));
    }

    /**
     * Every bound the floor breaks. {@code quiltUnsupported} is the node's {@code quilt_unsupported} value, {@code ""}
     * when the key is absent: then the floor must be at or below Quilt's; set, it must be above, with a dated reason.
     */
    static List<String> problems(String floor, String fabricPin, String quiltProvides, String quiltUnsupported) {
        final List<String> problems = new ArrayList<>();
        if (compare(floor, fabricPin) > 0) {
            problems.add("loader_floor " + floor + " is above loader_version " + fabricPin + ". The dev run, the suite "
                    + "and gate 14 run the pin, so nothing would prove the floor's own claim; lower the floor or raise "
                    + "the pin.");
        }
        if (!quiltUnsupported.isEmpty()) {
            if (!quiltUnsupported.matches("(?s).*\\b\\d{4}-\\d{2}-\\d{2}\\b.*")) {
                problems.add("quilt_unsupported '" + quiltUnsupported + "' carries no date (YYYY-MM-DD): a dropped loader "
                        + "needs a dated reason (AGENTS.md Build matrix, TODO.md R-an).");
            }
            if (compare(floor, quiltProvides) <= 0) {
                problems.add("quilt_unsupported is set, but Quilt Loader provides fabricloader " + quiltProvides
                        + ", which meets loader_floor " + floor + ": Quilt can run this node now. Prove it (gates 3, 14, "
                        + "15 with --loader quilt) and delete quilt_unsupported (TODO.md R-an).");
            }
        } else if (compare(floor, quiltProvides) > 0) {
            problems.add("loader_floor " + floor + " is above the fabricloader " + quiltProvides + " that Quilt Loader "
                    + "provides, so Quilt refuses the jar at load (TODO.md 85.F ruling 6). Lower the floor, then prove "
                    + "it with gate 3 on a real Fabric server at the new floor.");
        }
        return problems;
    }

    /** The {@code fabricloader} version a Quilt Loader's {@code quilt.mod.json} provides. */
    static String providedFabricloader(String quiltModJson) {
        final JsonObject loader = JsonParser.parseString(quiltModJson).getAsJsonObject().getAsJsonObject("quilt_loader");
        if (loader != null && loader.has("provides")) {
            for (JsonElement entry : loader.getAsJsonArray("provides")) {
                final JsonObject provided = entry.isJsonObject() ? entry.getAsJsonObject() : null;
                if (provided != null && provided.has("id") && provided.has("version")
                        && "fabricloader".equals(provided.get("id").getAsString())) {
                    return provided.get("version").getAsString();
                }
            }
        }
        throw new IllegalStateException("quilt.mod.json provides no fabricloader version, so the floor cannot be "
                + "checked against it. Quilt changed its metadata; read the new shape before changing this reader.");
    }

    private static int compare(String a, String b) {
        try {
            final Version left = SemanticVersion.parse(a);
            return left.compareTo(SemanticVersion.parse(b));
        } catch (VersionParsingException e) {
            throw new IllegalStateException("not a version Fabric Loader can parse: " + a + " / " + b, e);
        }
    }

    private static String readQuiltModJson(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            final ZipEntry entry = zip.getEntry("quilt.mod.json");
            if (entry == null) {
                throw new IllegalStateException(jar + " holds no quilt.mod.json; is it a Quilt Loader jar?");
            }
            try (InputStream in = zip.getInputStream(entry)) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + jar, e);
        }
    }

    private static String required(String property) {
        final String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("fabric/build.gradle no longer passes -D" + property + " to the test JVM, "
                    + "so this guard has nothing to check. Restore it in the test task's settings.");
        }
        return value;
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + file.toAbsolutePath(), e);
        }
    }
}
