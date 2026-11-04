package com.gmail.nossr50.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;

/**
 * The SHIPPED jar (the jarJar task's) nests snakeyaml and NOTHING else, with metadata Forge's JarJar reads (TODO.md
 * 85.H point 4, 85.I M29 D1). Without snakeyaml mcMMO cannot read its config on a Forge server, which carries none.
 *
 * <p>&#128308; No MixinExtras. The one jar per line has ONE {@code META-INF/jarjar/metadata.json}, read by Forge and
 * NeoForge alike: mixinextras-forge next to mixinextras-neoforge killed Forge 66.1.0 at module resolution (measured
 * 2026-11-04, M28). Every Forge build bundles 0.5.3 (62, 63) or 0.5.4 (64 - 66), and those crashed only on the
 * ARRAY-shaped {@code @At}, which no node compiles any more ({@code MixinAnnotationShapeTest}).
 */
class ForgeJarJarTest {

    private static String prop(String key) {
        final String value = System.getProperty(key);
        assertNotNull(value, key + " is not set: forge/build.gradle passes it to every Test task");
        return value;
    }

    private static JsonArray nestedJars(JarFile jar) throws IOException {
        final ZipEntry entry = jar.getEntry("META-INF/jarjar/metadata.json");
        assertNotNull(entry, jar.getName() + " has no META-INF/jarjar/metadata.json: nothing is nested");
        try (InputStream in = jar.getInputStream(entry)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonArray("jars");
        }
    }

    private static String coordinate(JsonObject nested) {
        final JsonObject id = nested.getAsJsonObject("identifier");
        return id.get("group").getAsString() + ":" + id.get("artifact").getAsString();
    }

    @Test
    void snakeyamlIsTheOnlyNestedJarAtThePinnedVersion() throws IOException {
        final String pinned = prop("mcmmo.build.snakeyaml");
        try (JarFile jar = new JarFile(prop("mcmmo.shippedJar"))) {
            final JsonArray jars = nestedJars(jar);
            final List<String> coordinates = new ArrayList<>();
            for (JsonElement element : jars) {
                coordinates.add(coordinate(element.getAsJsonObject()));
            }
            assertEquals(List.of("org.yaml:snakeyaml"), coordinates, "the jar must nest snakeyaml and nothing else");
            final JsonObject nested = jars.get(0).getAsJsonObject();
            assertNotNull(jar.getEntry(nested.get("path").getAsString()),
                    "metadata.json lists " + nested.get("path") + ", which is not in " + jar.getName());
            assertEquals(pinned, nested.getAsJsonObject("version").get("artifactVersion").getAsString());
            assertTrue(nested.get("path").getAsString().endsWith("snakeyaml-" + pinned + ".jar"),
                    "the nested file is not the pinned version: " + nested.get("path"));
        }
    }

    @Test
    void noMixinExtrasOfAnyFamilyIsNested() throws IOException {
        try (JarFile jar = new JarFile(prop("mcmmo.shippedJar"))) {
            final JsonArray jars = nestedJars(jar);
            assertFalse(jars.isEmpty(), "metadata.json lists no nested jar: the scan below would pass on nothing");
            for (JsonElement element : jars) {
                final String coordinate = coordinate(element.getAsJsonObject());
                assertFalse(coordinate.contains("mixinextras"), coordinate + " is nested. The one jar per line's "
                        + "metadata.json is read by NeoForge too, and two MixinExtras modules crash Forge");
            }
            jar.stream().map(ZipEntry::getName).filter(n -> n.startsWith("META-INF/jarjar/") && n.contains("mixinextras"))
                    .findFirst().ifPresent(n -> {
                        throw new AssertionError(n + " is in the jar although metadata.json does not list it");
                    });
        }
    }

    /**
     * Forge reads a jar's mixin configs from its manifest only. It must name common's FILTERED config, never
     * mcmmo.mixins.json (TODO.md 85.I M29, C2): that one is Fabric's, still lists every mixin Forge replaces, and
     * naming it would inject each replaced behaviour twice while every other test stays green.
     */
    @Test
    void theManifestLoadsTheFilteredCommonConfig() throws IOException {
        try (JarFile jar = new JarFile(prop("mcmmo.shippedJar"))) {
            assertNotNull(jar.getManifest(), jar.getName() + " has no manifest");
            assertEquals("mcmmo.common.forge.mixins.json,mcmmo.client.mixins.json,mcmmo.forge.mixins.json",
                    jar.getManifest().getMainAttributes().getValue("MixinConfigs"),
                    "the MixinConfigs attribute of " + jar.getName());
            for (String config : List.of("mcmmo.common.forge.mixins.json", "mcmmo.client.mixins.json",
                    "mcmmo.forge.mixins.json")) {
                assertNotNull(jar.getEntry(config), "MixinConfigs names " + config + ", which is not in the jar");
            }
        }
    }
}
