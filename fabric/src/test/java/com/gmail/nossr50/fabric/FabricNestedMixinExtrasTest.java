package com.gmail.nossr50.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.junit.jupiter.api.Test;

/**
 * The BUILT jar nests MixinExtras and refuses an older one (TODO.md 85.F M16, ruling 3).
 *
 * <p>&#128308; Measured 2026-10-29: Fabric Loader {@code 0.19.3} and Quilt Loader {@code 0.30.1} bundle MixinExtras
 * {@code 0.5.4}, and the 26.3 jar dies at bootstrap on both ({@code ClassCastException} in
 * {@code FactoryRedirectWrapperMixinTransformer}, transforming {@code FishingHook}). With {@code 0.5.5} nested, both
 * boot clean. The loaders take the newest nested copy, and {@code depends.mixinextras} turns an older winner into a
 * load-time refusal. Without either, the 26.3 floor {@code >=0.19.3} is a false claim and Quilt cannot run 26.3, and no
 * compile, unit test or dev run notices: the dev pin {@code 0.19.5} already bundles {@code 0.5.5}.
 *
 * <p>Reads the jar the {@code jar} task built (a declared input of {@code :test}, which depends on it), because Loom
 * writes the nested jars and the {@code jars} entry only there.
 */
class FabricNestedMixinExtrasTest {

    private static final String BROKEN_BUNDLED = "0.5.4";

    @Test
    void theBuiltJarNestsThePinnedMixinExtras() throws IOException {
        final String pinned = required("mcmmo.build.mixinExtras");
        final String nested = "META-INF/jars/mixinextras-fabric-" + pinned + ".jar";
        try (ZipFile jar = new ZipFile(required("mcmmo.builtJar"))) {
            assertNotNull(jar.getEntry(nested), () -> jar.getName() + " does not nest " + nested);
            boolean listed = false;
            for (JsonElement entry : modJson(jar).getAsJsonArray("jars")) {
                listed |= nested.equals(entry.getAsJsonObject().get("file").getAsString());
            }
            assertTrue(listed, () -> "fabric.mod.json's jars does not list " + nested + ", so the loader ignores it");
        }
    }

    @Test
    void theDeclaredDependencyRejectsTheBrokenBundledVersion() throws IOException, VersionParsingException {
        final String pinned = required("mcmmo.build.mixinExtras");
        try (ZipFile jar = new ZipFile(required("mcmmo.builtJar"))) {
            final JsonObject depends = modJson(jar).getAsJsonObject("depends");
            assertTrue(depends != null && depends.has("mixinextras"),
                    "fabric.mod.json declares no depends.mixinextras, so an older bundled copy can win silently");
            final VersionPredicate predicate = VersionPredicate.parse(depends.get("mixinextras").getAsString());
            assertFalse(predicate.test(SemanticVersion.parse(BROKEN_BUNDLED)),
                    () -> "depends.mixinextras " + predicate + " admits " + BROKEN_BUNDLED + ", which crashes 26.3");
            assertTrue(predicate.test(SemanticVersion.parse(pinned)),
                    () -> "depends.mixinextras " + predicate + " rejects the nested " + pinned);
        }
    }

    private static JsonObject modJson(ZipFile jar) throws IOException {
        final ZipEntry entry = jar.getEntry("fabric.mod.json");
        assertNotNull(entry, () -> jar.getName() + " holds no fabric.mod.json");
        try (InputStream in = jar.getInputStream(entry)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static String required(String property) {
        final String value = System.getProperty(property);
        assertNotNull(value, () -> property + " is not set: fabric/build.gradle passes it to the test task");
        return value;
    }
}
