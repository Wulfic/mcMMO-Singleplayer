package com.gmail.nossr50.neoforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The jar nests snakeyaml and NOTHING else (TODO.md 85.I M29, D1). No NeoForge build bundles snakeyaml, and mcMMO
 * cannot read its config without it.
 *
 * <p>&#128308; No MixinExtras. The one jar per line has ONE {@code META-INF/jarjar/metadata.json}, read by NeoForge and
 * Forge alike, and the format has no per-loader filter. Measured 2026-11-04 (M28): listing mixinextras-neoforge next to
 * mixinextras-forge killed Forge 66.1.0 at module resolution ({@code Modules mixinextras.neoforge and MixinExtras
 * export package com.llamalad7.mixinextras...}). The nest this replaces (TODO.md 85.G M13) worked around 0.5.3 crashing
 * on the ARRAY-shaped {@code @At}; no node compiles that shape any more ({@code MixinAnnotationShapeTest}), and the
 * single shape boots on the betas' bundled 0.5.3 (M28, gate 3 + gate 14).
 */
class NeoForgeJarJarTest {

    private static JsonArray nestedJars() throws IOException {
        final String path = System.getProperty("mcmmo.builtJarJarMetadata");
        assertNotNull(path, "mcmmo.builtJarJarMetadata is not set: neoforge/build.gradle passes it to every Test task");
        return JsonParser.parseString(Files.readString(Path.of(path), StandardCharsets.UTF_8)).getAsJsonObject()
                .getAsJsonArray("jars");
    }

    private static String coordinate(JsonObject jar) {
        final JsonObject id = jar.getAsJsonObject("identifier");
        return id.get("group").getAsString() + ":" + id.get("artifact").getAsString();
    }

    @Test
    void snakeyamlIsTheOnlyNestedJarAtThePinnedVersion() throws IOException {
        final String pinned = System.getProperty("mcmmo.build.snakeyaml");
        assertNotNull(pinned, "mcmmo.build.snakeyaml is not set");
        final List<String> coordinates = new ArrayList<>();
        for (JsonElement element : nestedJars()) {
            coordinates.add(coordinate(element.getAsJsonObject()));
        }
        assertEquals(List.of("org.yaml:snakeyaml"), coordinates, "the jar must nest snakeyaml and nothing else");
        final JsonObject jar = nestedJars().get(0).getAsJsonObject();
        assertEquals(pinned, jar.getAsJsonObject("version").get("artifactVersion").getAsString());
        assertTrue(jar.get("path").getAsString().endsWith("snakeyaml-" + pinned + ".jar"),
                "the nested file is not the pinned version: " + jar.get("path"));
    }

    @Test
    void noMixinExtrasOfAnyFamilyIsNested() throws IOException {
        final JsonArray jars = nestedJars();
        assertFalse(jars.isEmpty(), "metadata.json lists no nested jar at all: the scan below would pass on nothing");
        for (JsonElement element : jars) {
            final String coordinate = coordinate(element.getAsJsonObject());
            assertFalse(coordinate.contains("mixinextras"), coordinate + " is nested. The one jar per line's "
                    + "metadata.json is read by Forge too, where a second MixinExtras module is a split-package crash");
        }
    }
}
