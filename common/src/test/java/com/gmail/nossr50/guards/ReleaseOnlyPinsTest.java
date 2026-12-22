package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import com.gmail.nossr50.util.NodePaths;

/**
 * <b>Every dependency and build-plugin pin is a full release</b> (AGENTS.md <i>Build matrix</i>, TODO.md
 * 85.D milestone 5).
 *
 * <p>The rule reads: full releases wherever one exists, and where a node has none, the newest beta with a
 * dated comment saying why. Before this guard, the only thing that held it was a person re-reading
 * {@code gradle.properties}. ModMenu sat on {@code 21.0.0-beta.1} for 26.3 for a month after
 * {@code 21.0.0} shipped (2026-09-23), and nothing said so. A beta pin builds clean and tests clean.
 *
 * <p>So every pin carrying a pre-release marker fails here unless {@link #ALLOWED} names it with a date
 * and the reason no release exists. An allowed pin that has since become a release also fails, so the
 * list can only shrink back to empty.
 *
 * <p>&#9888; {@code settings.gradle} and {@code stonecutter.gradle} are declared {@code :test} inputs in
 * {@code build.gradle} for this class. Without that, a plugin bump to a beta leaves {@code :test}
 * UP-TO-DATE and this guard never runs.
 */
class ReleaseOnlyPinsTest {

    /** {@code <file>:<key>} to the dated reason it may be a pre-release. */
    private static final Map<String, String> ALLOWED = Map.of(
            "gradle.properties:quilt_dev_loader_version", "2026-10-29, TODO.md 85.F ruling 7: the Quilt DEV run "
                    + "only. Release 0.30.1's development mode never runs mcMMO's entrypoint; no newer release "
                    + "exists. Production proofs use quilt_loader_version, a release.",
            "gradle.properties:neoforge_version.26.4.1", "2026-12-22, TODO.md §103 ruling R-ao: NeoForge has no "
                    + "release build for 26.4 or 26.4.1 (maven.neoforged.net metadata); 26.4.1.5-beta is the newest.",
            "gradle.properties:modmenu_version.26.4.1", "2026-12-22, TODO.md §103: ModMenu has no release for 26.4 "
                    + "(Modrinth / maven.terraformersmc.com); 22.0.0-rc.3 is the newest. Dev classpath only, never shipped.");

    /** Not dependencies: this mod's own version, and the JDK level. */
    private static final Set<String> NOT_PINS = Set.of("mod_version", "java_version");

    /** {@code fabric_version.26.3=0.161.0+26.3} or {@code junit_version=5.11.4}; comment lines never match. */
    private static final Pattern PROPERTY_PIN =
            Pattern.compile("^\\s*([a-z_]+_version)(\\.[0-9.]+)?\\s*=\\s*(\\S+)\\s*$", Pattern.MULTILINE);

    /** {@code id 'dev.kikugie.stonecutter' version '0.9.8'}, either quote style. */
    private static final Pattern PLUGIN_PIN =
            Pattern.compile("\\bid\\s*\\(?\\s*['\"]([^'\"]+)['\"]\\s*\\)?\\s+version\\s+['\"]([^'\"]+)['\"]");

    /**
     * A pre-release marker as its own token ({@code -beta.1}, {@code -rc1}, {@code -SNAPSHOT},
     * {@code 26.4-snapshot-6}, {@code -pre.2}), or a Minecraft weekly snapshot id ({@code 26w14a}).
     */
    private static final Pattern PRE_RELEASE =
            Pattern.compile("(?i)(?:^|[^a-z])(?:alpha|beta|rc|pre|snapshot)|\\d{2}w\\d{2}[a-z]");

    private static final Path GRADLE_PROPERTIES = NodePaths.repo("gradle.properties");
    private static final Path SETTINGS = NodePaths.repo("settings.gradle");
    private static final Path STONECUTTER = NodePaths.repo("stonecutter.gradle");

    record Pin(String file, String key, String version) {
        String id() {
            return file + ":" + key;
        }
    }

    @Test
    void everyPinIsAFullRelease() {
        final List<String> offenders = allPins().stream()
                .filter(p -> isPreRelease(p.version()) && !ALLOWED.containsKey(p.id()))
                .map(p -> p.id() + "=" + p.version())
                .collect(Collectors.toList());
        assertTrue(offenders.isEmpty(), () -> "pre-release pins: " + offenders + ". AGENTS.md Build matrix: "
                + "pin a full release wherever one exists (Modrinth version_type release, Fabric Loader "
                + "stable, no -alpha/-beta/-rc/-SNAPSHOT). If none exists for this node, add the pin to "
                + "ReleaseOnlyPinsTest.ALLOWED with today's date and why, plus a dated comment at the pin "
                + "and an open TODO.md item to move to the release.");
    }

    @Test
    void everyAllowedPinIsStillAPreRelease() {
        final Map<String, String> found = allPins().stream()
                .collect(Collectors.toMap(Pin::id, Pin::version, (a, b) -> a));
        for (String id : ALLOWED.keySet()) {
            assertTrue(found.containsKey(id), () -> "ReleaseOnlyPinsTest.ALLOWED names " + id
                    + ", which no longer exists. Remove the entry.");
            assertTrue(isPreRelease(found.get(id)), () -> id + "=" + found.get(id) + " is a release now. "
                    + "Remove its ReleaseOnlyPinsTest.ALLOWED entry and its dated comment.");
        }
    }

    /** A regex that matches nothing passes {@link #everyPinIsAFullRelease()} by scanning nothing. */
    @Test
    void theScanReadsPinsFromEveryFile() {
        final List<Pin> pins = allPins();
        for (Path file : List.of(GRADLE_PROPERTIES, SETTINGS, STONECUTTER)) {
            final String name = file.getFileName().toString();
            assertTrue(pins.stream().anyMatch(p -> p.file().equals(name)),
                    () -> "no pin read from " + file + ". The pattern no longer matches how it declares "
                            + "versions, so this guard checks nothing there.");
        }
        final Set<String> keys = pins.stream().map(Pin::key).collect(Collectors.toSet());
        for (String key : List.of(NodePaths.nodeKey("loader_version"), NodePaths.nodeKey("fabric_version"),
                NodePaths.nodeKey("modmenu_version"), "dev.kikugie.stonecutter", "quilt_loader_version",
                "quilt_dev_loader_version", "quilt_installer_version", "fabric_installer_version")) {
            assertTrue(keys.contains(key), () -> "the scan did not find " + key + "; it found " + keys);
        }
        assertFalse(keys.contains("mod_version"), "mod_version is this mod's own version, not a pin");
    }

    @Test
    void theScanReportsPlantedPreReleases() {
        final List<Pin> pins = new ArrayList<>();
        pins.addAll(propertyPins("planted", "modmenu_version.26.3=21.0.0-beta.1\n"
                + "fabric_version.26.4=0.170.0+26w14a\n"
                + "loader_version=0.20.0-rc.2\n"
                + "junit_version=6.0.0-SNAPSHOT\n"
                + "# cloth_config_version=1.0-alpha.1\n"));
        pins.addAll(pluginPins("planted", "id 'net.fabricmc.fabric-loom' version '1.18-pre.1' apply false\n"
                + "id(\"dev.kikugie.stonecutter\") version \"0.10.0-beta.2\"\n"));
        assertEquals(6, pins.size(), () -> "the planted text holds 6 pins (a comment is not one); read " + pins);
        final List<Pin> missed = pins.stream().filter(p -> !isPreRelease(p.version())).toList();
        assertTrue(missed.isEmpty(), () -> "planted pre-releases not reported: " + missed);
    }

    @Test
    void theScanPassesPlantedReleases() {
        for (String version : List.of("21.0.0", "0.161.0+26.3", "26.3.158", "0.19.5", "1.17.13", "5.23.0",
                "64.1.5", "26.3.0.95", "2.0.148")) {
            assertFalse(isPreRelease(version), () -> version + " is a release, and was reported as not one");
        }
    }

    private static boolean isPreRelease(String version) {
        return PRE_RELEASE.matcher(version).find();
    }

    private static List<Pin> allPins() {
        final List<Pin> pins = new ArrayList<>();
        pins.addAll(propertyPins(GRADLE_PROPERTIES.getFileName().toString(), read(GRADLE_PROPERTIES)));
        for (Path file : List.of(SETTINGS, STONECUTTER)) {
            pins.addAll(pluginPins(file.getFileName().toString(), read(file)));
        }
        return pins;
    }

    private static List<Pin> propertyPins(String file, String text) {
        final List<Pin> pins = new ArrayList<>();
        final Matcher m = PROPERTY_PIN.matcher(text);
        while (m.find()) {
            if (!NOT_PINS.contains(m.group(1))) {
                pins.add(new Pin(file, m.group(1) + (m.group(2) == null ? "" : m.group(2)), m.group(3)));
            }
        }
        return pins;
    }

    /** A {@code version "${key}"} value is a reference into gradle.properties, which is scanned there. */
    private static List<Pin> pluginPins(String file, String text) {
        final List<Pin> pins = new ArrayList<>();
        final Matcher m = PLUGIN_PIN.matcher(text);
        while (m.find()) {
            if (!m.group(2).contains("$")) {
                pins.add(new Pin(file, m.group(1), m.group(2)));
            }
        }
        return pins;
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + path.toAbsolutePath(), e);
        }
    }
}
