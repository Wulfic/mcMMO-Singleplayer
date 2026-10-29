package com.gmail.nossr50.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

/**
 * The SHIPPED jar (the jarJar task's) nests snakeyaml and MixinExtras with metadata Forge's JarJar reads (TODO.md 85.H
 * point 4). Without snakeyaml mcMMO cannot read its config on a Forge server, which carries none. Without MixinExtras
 * 0.5.5 a Forge build's own copy is the only one: every Forge 26.x build bundles 0.5.3 (62, 63) or 0.5.4 (64, 65, 66),
 * the versions that crashed NeoForge's 26.1 betas and Fabric 0.19.3 on mcMMO's {@code @Redirect} (gotchas.md
 * 2026-10-28 / 2026-10-29). Forge's JarJar lists its own copy as a candidate (dev run, 2026-10-29), so ours wins only if
 * it is newer AND its range rejects theirs. Whether it does on a real server is H.2's measurement.
 */
class ForgeJarJarTest {

    private static final String[] FORGE_BUNDLED_MIXINEXTRAS = {"0.5.3", "0.5.4"};

    private static String prop(String key) {
        final String value = System.getProperty(key);
        assertNotNull(value, key + " is not set: forge/build.gradle passes it to every Test task");
        return value;
    }

    private static JsonObject nested(JarFile jar, String group, String artifact) throws IOException {
        final ZipEntry entry = jar.getEntry("META-INF/jarjar/metadata.json");
        assertNotNull(entry, jar.getName() + " has no META-INF/jarjar/metadata.json: nothing is nested");
        final JsonObject metadata;
        try (InputStream in = jar.getInputStream(entry)) {
            metadata = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (JsonElement element : metadata.getAsJsonArray("jars")) {
            final JsonObject nested = element.getAsJsonObject();
            final JsonObject id = nested.getAsJsonObject("identifier");
            if (group.equals(id.get("group").getAsString()) && artifact.equals(id.get("artifact").getAsString())) {
                assertNotNull(jar.getEntry(nested.get("path").getAsString()),
                        "metadata.json lists " + nested.get("path") + ", which is not in " + jar.getName());
                return nested;
            }
        }
        throw new AssertionError(group + ":" + artifact + " is not nested in " + jar.getName());
    }

    private static void assertPinned(String group, String artifact, String pinned) throws IOException {
        try (JarFile jar = new JarFile(prop("mcmmo.shippedJar"))) {
            final JsonObject nested = nested(jar, group, artifact);
            assertEquals(pinned, nested.getAsJsonObject("version").get("artifactVersion").getAsString());
            assertTrue(nested.get("path").getAsString().endsWith(artifact + "-" + pinned + ".jar"),
                    "the nested file is not the pinned version: " + nested.get("path"));
        }
    }

    @Test
    void snakeyamlIsNestedAtThePinnedVersion() throws IOException {
        assertPinned("org.yaml", "snakeyaml", prop("mcmmo.build.snakeyaml"));
    }

    @Test
    void mixinExtrasIsNestedAtThePinnedVersion() throws IOException {
        assertPinned("io.github.llamalad7", "mixinextras-forge", prop("mcmmo.build.forgeMixinExtras"));
    }

    @Test
    void theNestedRangeRejectsEveryVersionForgeBundles() throws IOException, InvalidVersionSpecificationException {
        try (JarFile jar = new JarFile(prop("mcmmo.shippedJar"))) {
            final JsonObject version = nested(jar, "io.github.llamalad7", "mixinextras-forge")
                    .getAsJsonObject("version");
            final VersionRange range = VersionRange.createFromVersionSpec(version.get("range").getAsString());
            for (String bundled : FORGE_BUNDLED_MIXINEXTRAS) {
                assertFalse(range.containsVersion(new DefaultArtifactVersion(bundled)),
                        "the nested range " + range + " admits " + bundled + ", so JarJar may keep Forge's copy");
            }
            assertTrue(range.containsVersion(new DefaultArtifactVersion(version.get("artifactVersion").getAsString())),
                    "the nested range " + range + " rejects its own jar");
        }
    }
}
