package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.Test;

/**
 * <b>The Fabric jar requires Forge Config API Port from the node's pin</b> (TODO.md 85.R-am). settings.toml is a NeoForge
 * ModConfigSpec, which FCAP provides on Fabric and Quilt. Declared, a player without it gets a load-time message naming
 * it; undeclared, mcMMO crashes later with a NoClassDefFoundError, or runs on a config that never loaded.
 */
class FcapDependencyTest {

    @Test
    void theBuiltFabricModJsonRequiresFcapFromThePin() throws IOException {
        final Path built = NodePaths.processedResources().resolve("fabric.mod.json");
        final JsonObject json = JsonParser.parseString(Files.readString(built, StandardCharsets.UTF_8)).getAsJsonObject();
        final JsonElement declared = json.getAsJsonObject("depends").get("forgeconfigapiport");
        assertNotNull(declared, built + " does not depend on forgeconfigapiport");
        final String pin = System.getProperty("mcmmo.build.fcapVersion");
        assertNotNull(pin, "fabric/build.gradle passes mcmmo.build.fcapVersion to the test task");
        assertEquals(">=" + pin, declared.getAsString());
        assertTrue(!json.has("suggests") || !json.getAsJsonObject("suggests").has("forgeconfigapiport"),
                "forgeconfigapiport is required, not a suggestion");
    }
}
