package com.gmail.nossr50.neoforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

/**
 * The jar nests MixinExtras (TODO.md 85.G M13). 🔴 Measured 2026-10-28: NeoForge 26.1.0.19-beta and 26.1.1.15-beta
 * bundle MixinExtras 0.5.3, and the server dies at bootstrap applying mcMMO's {@code @Redirect}. FML's JarJar takes
 * the highest version inside every declared range, so the nested copy wins only if it is newer AND its range
 * rejects 0.5.3. Without this the 26.1 / 26.1.1 servers do not start, and no unit test or build notices.
 */
class NeoForgeJarJarTest {

    private static final String BROKEN_BUNDLED = "0.5.3";

    private static JsonObject nested(String group, String artifact) throws IOException {
        final String path = System.getProperty("mcmmo.builtJarJarMetadata");
        assertNotNull(path, "mcmmo.builtJarJarMetadata is not set: neoforge/build.gradle passes it to every Test task");
        final JsonObject metadata = JsonParser.parseString(
                Files.readString(Path.of(path), StandardCharsets.UTF_8)).getAsJsonObject();
        for (JsonElement element : metadata.getAsJsonArray("jars")) {
            final JsonObject jar = element.getAsJsonObject();
            final JsonObject id = jar.getAsJsonObject("identifier");
            if (group.equals(id.get("group").getAsString()) && artifact.equals(id.get("artifact").getAsString())) {
                return jar;
            }
        }
        throw new AssertionError(group + ":" + artifact + " is not nested in the jar (" + path + ")");
    }

    @Test
    void mixinExtrasIsNestedAtThePinnedVersion() throws IOException {
        final String pinned = System.getProperty("mcmmo.build.neoforgeMixinExtras");
        assertNotNull(pinned, "mcmmo.build.neoforgeMixinExtras is not set");
        final JsonObject jar = nested("io.github.llamalad7", "mixinextras-neoforge");
        assertEquals(pinned, jar.getAsJsonObject("version").get("artifactVersion").getAsString());
        assertTrue(jar.get("path").getAsString().endsWith("mixinextras-neoforge-" + pinned + ".jar"),
                "the nested file is not the pinned version: " + jar.get("path"));
    }

    @Test
    void theNestedRangeRejectsTheBrokenBundledVersion() throws IOException, InvalidVersionSpecificationException {
        final JsonObject version = nested("io.github.llamalad7", "mixinextras-neoforge").getAsJsonObject("version");
        final VersionRange range = VersionRange.createFromVersionSpec(version.get("range").getAsString());
        assertFalse(range.containsVersion(new DefaultArtifactVersion(BROKEN_BUNDLED)),
                "the nested range " + range + " admits " + BROKEN_BUNDLED + ", so JarJar may keep the betas' copy");
        assertTrue(range.containsVersion(new DefaultArtifactVersion(version.get("artifactVersion").getAsString())),
                "the nested range " + range + " rejects its own jar");
    }
}
