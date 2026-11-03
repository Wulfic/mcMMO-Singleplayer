package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * <b>Every entrypoint the built fabric.mod.json names is a class in the jar, and Cloth Config is gone</b> (TODO.md
 * 85.R-am C5). An entrypoint is a string: javac never sees it, so deleting its class still builds, and the game fails
 * only when the loader, or ModMenu for a {@code modmenu} entrypoint, tries to load it. C5 deleted mcMMO's ModMenu
 * integration; FCAP's own {@code modmenu} entrypoint hands ModMenu the settings screen now.
 */
class FabricEntrypointsTest {

    private static JsonObject builtModJson() throws IOException {
        final Path built = NodePaths.processedResources().resolve("fabric.mod.json");
        return JsonParser.parseString(Files.readString(built, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyEntrypointClassExists() throws IOException {
        final JsonObject entrypoints = builtModJson().getAsJsonObject("entrypoints");
        assertNotNull(entrypoints, "fabric.mod.json declares no entrypoints");
        final List<String> missing = new ArrayList<>();
        int seen = 0;
        for (Map.Entry<String, JsonElement> kind : entrypoints.entrySet()) {
            for (JsonElement entry : kind.getValue().getAsJsonArray()) {
                final String name = entry.isJsonObject()
                        ? entry.getAsJsonObject().get("value").getAsString()
                        : entry.getAsString();
                seen++;
                if (getClass().getClassLoader().getResource(name.replace('.', '/') + ".class") == null) {
                    missing.add(kind.getKey() + " -> " + name);
                }
            }
        }
        // main + client: a floor, so a parse that finds nothing cannot pass by checking nothing.
        assertTrue(seen >= 2, "read " + seen + " entrypoints from fabric.mod.json, expected main and client at least");
        assertTrue(missing.isEmpty(), "fabric.mod.json names entrypoint classes that do not exist: " + missing);
    }

    @Test
    void modMenuIsReachedThroughFcapNotAnEntrypointOfOurs() throws IOException {
        final JsonObject json = builtModJson();
        assertFalse(json.getAsJsonObject("entrypoints").has("modmenu"),
                "mcMMO has no ModMenu code since 85.R-am C5: FCAP's modmenu entrypoint opens the settings screen");
        for (String block : List.of("depends", "recommends", "suggests")) {
            assertFalse(json.has(block) && json.getAsJsonObject(block).has("cloth-config"),
                    block + " still names cloth-config; mcMMO has not used it since 85.R-am C5");
        }
        assertEquals("*", json.getAsJsonObject("suggests").get("modmenu").getAsString(),
                "ModMenu stays suggested: it is how a Fabric player reaches the settings screen");
    }
}
