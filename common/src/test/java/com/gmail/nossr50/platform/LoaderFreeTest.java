package com.gmail.nossr50.platform;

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
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import com.gmail.nossr50.util.NodePaths;

/**
 * <b>The {@code common} branch names no mod loader</b> (TODO.md 85.E step E.2).
 *
 * <p>{@code common} is compiled into every loader's jar: Fabric's today, NeoForge's and Forge's from 85.G
 * and 85.H. A Fabric API import here compiles fine on the Fabric node and breaks every other loader's
 * build, or worse, compiles against a loader library that the other loader's jar does not ship. The
 * loader-specific half lives behind the seam in {@code com.gmail.nossr50.loader}, with one implementation
 * per loader branch.
 *
 * <p><b>Two places are policed</b>, because the source is only the obvious one:
 * <ol>
 *   <li>{@code common}'s main sources, and its client smoke (TODO.md 85.G M14): an import from any loader's API, or a fully-qualified reference
 *       written inline, which needs no import. Comments, javadoc and strings are blanked first by
 *       {@link PlatformBoundaryGuardTest#strip}, so prose that names a Fabric event is not a violation;</li>
 *   <li>{@code common/build.gradle}: a dependency on a loader's API, on any configuration but
 *       {@code testRuntimeOnly}. Fabric Loader itself stays legal. It is on common's classpath for its
 *       libraries (Mixin, ASM) and for fabric-loader-junit, and the first check keeps its API out of the
 *       sources. Fabric API on {@code testRuntimeOnly} is legal too, because nothing compiles against it
 *       there (TODO.md 85.E M8, owner ruling 3: its bootstrap mixin is what leaves the test JVM's
 *       registries unfrozen, as in the shipped Fabric jar).</li>
 * </ol>
 *
 * <p><b>Why this guard is not vacuous.</b> {@link #theDetectorsFlagEveryLoaderAndClearProse()} runs both
 * detectors over fabricated input and asserts that they fire on each loader root and stay quiet on
 * prose. {@link #theBuildDetectorFindsFabricApiInTheFabricBuild()} runs the build detector over the
 * <em>real</em> {@code fabric/build.gradle}, which must declare Fabric API, so a detector that matches
 * nothing cannot pass. {@link #theScanReadsCommonsWholeMainTree()} floors the number of files walked and
 * checks that the walk is common's tree and not fabric's, so a mis-resolved path cannot pass as "no
 * violations".
 *
 * <p>&#9888; {@code common/build.gradle} declares this node's main sources as {@code :test} inputs, and
 * {@code gradle/node-shared.gradle} both branches' build scripts. An unused import changes no class
 * file, so without those entries a planted import would be served a cached pass.
 */
class LoaderFreeTest {

    private static final Path MAIN_SOURCES = NodePaths.mainJava();
    /** Gate 14's driver for loaders with no client game-test API (TODO.md 85.G M14), compiled into their test mod. */
    private static final Path CLIENT_SMOKE_SOURCES = NodePaths.clientSmokeJava();
    private static final Path COMMON_BUILD = NodePaths.repo("common", "build.gradle");
    private static final Path FABRIC_BUILD = NodePaths.repo("fabric", "build.gradle");

    /**
     * Every loader's API root, the two Fabric-only client mods (ModMenu, Cloth Config), and Forge Config API Port's own
     * packages ({@code fuzs.}): FCAP's per-loader registries are loader code (TODO.md 85.R-am).
     */
    private static final String LOADER_ROOTS = "(?:net\\.fabricmc|net\\.neoforged|net\\.minecraftforge|org\\.quiltmc"
            + "|com\\.terraformersmc|me\\.shedaniel|fuzs)";

    /**
     * The config API common may name, and nothing else (AGENTS.md, Configs; TODO.md 85.R-am): the three classes Forge
     * Config API Port's loader-free jar carries in NeoForge's two config packages, which every loader supplies at run
     * time (NeoForge natively, FCAP elsewhere). By CLASS, not package: {@code net.neoforged.neoforge.common} also holds
     * NeoForge's event bus, and that stays a violation.
     */
    private static final Pattern CONFIG_API = Pattern.compile(
            "\\bnet\\.neoforged\\.(?:neoforge\\.common\\.(?:ModConfigSpec|TranslatableEnum)|fml\\.config\\.IConfigSpec)\\b");

    /** The one config-API artifact common's build may compile against: FCAP's loader-free jar. */
    private static final String CONFIG_API_ARTIFACT = "fuzs.forgeconfigapiport:forgeconfigapiport-common-neoforgeapi:";

    private static final Pattern LOADER_IMPORT = Pattern.compile(
            "(?m)^\\s*import\\s+(?:static\\s+)?" + LOADER_ROOTS + "\\.");

    private static final Pattern LOADER_QUALIFIED = Pattern.compile("\\b" + LOADER_ROOTS + "\\.");

    /**
     * A dependency on a loader's API, in either quote style and with or without parentheses; group 1 is
     * the configuration. The group, not the word: {@code net.fabricmc:fabric-loader} (the loader) is
     * legal, and {@code net.fabricmc.fabric-api:fabric-api} (its API) is not.
     */
    private static final Pattern LOADER_API_DEPENDENCY = Pattern.compile(
            "(?m)^\\s*(\\w+)\\s*\\(?\\s*[\"'](?:net\\.fabricmc\\.fabric-api|net\\.neoforged|net\\.minecraftforge"
                    + "|org\\.quiltmc|com\\.terraformersmc|me\\.shedaniel|fuzs\\.forgeconfigapiport)[:.]");

    /** The one configuration a loader API may sit on in common: on the test JVM, compiled against by nothing. */
    private static final String RUNTIME_ONLY_FOR_TESTS = "testRuntimeOnly";

    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern LINE_COMMENT = Pattern.compile("(?m)^\\s*//.*$");

    // --- The property ----------------------------------------------------------------------------

    @Test
    void commonsMainSourcesNameNoLoader() {
        assertEquals(List.of(), violations(MAIN_SOURCES),
                "These common sources name a mod loader's API. common is compiled into every loader's "
                        + "jar: put the loader-specific part behind com.gmail.nossr50.loader, and its "
                        + "implementation in the loader's branch (TODO.md 85.E).");
    }

    @Test
    void theClientSmokeNamesNoLoader() {
        assertEquals(List.of(), violations(CLIENT_SMOKE_SOURCES),
                "The client smoke names a mod loader's API. It is compiled into every loader's test mod: each "
                        + "loader feeds it ticks, screens and forward counts from its own adapter (TODO.md 85.G M14).");
    }

    @Test
    void theClientSmokeScanReadsItsTree() {
        final List<Path> all = sources(CLIENT_SMOKE_SOURCES);
        assertTrue(all.stream().anyMatch(p -> p.endsWith(Path.of("clientsmoke", "ClientSmoke.java"))),
                () -> "the client smoke scan did not walk ClientSmoke.java; it walked " + all + " in "
                        + CLIENT_SMOKE_SOURCES);
        assertTrue(CLIENT_SMOKE_SOURCES.toString().replace('\\', '/').contains("/common/"),
                () -> "the client smoke scan root is not common's: " + CLIENT_SMOKE_SOURCES);
    }

    private static List<String> violations(Path root) {
        final List<String> violations = new ArrayList<>();
        for (Path file : sources(root)) {
            final String code = withoutConfigApi(PlatformBoundaryGuardTest.strip(read(file)));
            if (LOADER_IMPORT.matcher(code).find()
                    || LOADER_QUALIFIED.matcher(PlatformBoundaryGuardTest.withoutImports(code)).find()) {
                violations.add(root.relativize(file).toString());
            }
        }
        return violations;
    }

    @Test
    void commonsBuildCompilesAgainstNoLoaderApi() {
        assertEquals(List.of(), compiledLoaderApiDependencies(read(COMMON_BUILD)),
                "common/build.gradle declares a loader API dependency that something compiles against, so "
                        + "common would build on an API that another loader's jar does not ship. Only "
                        + RUNTIME_ONLY_FOR_TESTS + " may carry one.");
    }

    // --- Converse checks: prove the guard can fail ------------------------------------------------

    @Test
    void theDetectorsFlagEveryLoaderAndClearProse() {
        for (String root : List.of("net.fabricmc.fabric.api.event.player.UseBlockCallback",
                "net.neoforged.neoforge.common.NeoForge", "net.minecraftforge.common.MinecraftForge",
                "org.quiltmc.loader.api.QuiltLoader", "com.terraformersmc.modmenu.api.ModMenuApi",
                "me.shedaniel.clothconfig2.api.ConfigBuilder")) {
            final String planted = "package com.gmail.nossr50.skills;\nimport " + root + ";\nclass A { }\n";
            assertTrue(LOADER_IMPORT.matcher(PlatformBoundaryGuardTest.strip(planted)).find(),
                    "a planted import of " + root + " must be caught");
            final String plantedStatic = "package a;\nimport static " + root + ".EVENT;\nclass A { }\n";
            assertTrue(LOADER_IMPORT.matcher(PlatformBoundaryGuardTest.strip(plantedStatic)).find(),
                    "a planted static import of " + root + " must be caught");
            final String qualified = "package a;\nclass A { " + root + " held; }\n";
            assertTrue(LOADER_QUALIFIED.matcher(PlatformBoundaryGuardTest.withoutImports(
                    PlatformBoundaryGuardTest.strip(qualified))).find(),
                    "an inline fully-qualified " + root + " must be caught");
        }

        final String prose = """
                package com.gmail.nossr50.listeners;
                /** Registered like {@link net.fabricmc.fabric.api.event.player.UseBlockCallback}. */
                class A {
                    // import net.neoforged.neoforge.common.NeoForge;
                    String s = "me.shedaniel.clothconfig2.api.ConfigBuilder";
                }
                """;
        final String stripped = PlatformBoundaryGuardTest.strip(prose);
        assertFalse(LOADER_IMPORT.matcher(stripped).find(), "a comment or javadoc mention is not an import");
        assertFalse(LOADER_QUALIFIED.matcher(PlatformBoundaryGuardTest.withoutImports(stripped)).find(),
                "a javadoc, comment or string mention is not a reference");

        for (String dependency : List.of(
                "    implementation \"net.fabricmc.fabric-api:fabric-api:${v}\"",
                "    testImplementation \"net.fabricmc.fabric-api:fabric-api:${v}\"",
                "    compileOnly 'com.terraformersmc:modmenu:21.0.0'",
                "    compileOnly(\"me.shedaniel.cloth:cloth-config-fabric:26.3.158\")",
                "    implementation \"net.neoforged:neoforge:26.3.0.95\"",
                "    minecraft 'net.minecraftforge:forge:26.3-60.0.0'",
                "    implementation \"org.quiltmc:quilt-loader:0.30.0\"")) {
            assertEquals(1, compiledLoaderApiDependencies(dependency + "\n").size(),
                    "a planted loader API dependency must be caught: " + dependency);
        }
        final String legal = """
                dependencies {
                    // fabric-api is NOT here: implementation "net.fabricmc.fabric-api:fabric-api:1"
                    implementation "net.fabricmc:fabric-loader:${loaderVersion}"
                    testImplementation "net.fabricmc:fabric-loader-junit:${loaderVersion}"
                    testRuntimeOnly "net.fabricmc.fabric-api:fabric-api:${v}"
                }
                """;
        assertEquals(List.of(), compiledLoaderApiDependencies(legal),
                "Fabric Loader, fabric-loader-junit and a testRuntimeOnly Fabric API are legal in common, and "
                        + "a comment is not a dependency");
        // ...but the testRuntimeOnly line IS seen as a loader API, so the exemption is what clears it.
        assertTrue(LOADER_API_DEPENDENCY.matcher(withoutBuildComments(legal)).find(),
                "the testRuntimeOnly Fabric API line must still match as a loader API dependency");
    }

    /** The config allowlist is exactly three classes and one artifact (TODO.md 85.R-am); everything beside them fails. */
    @Test
    void theConfigApiIsAllowedAndNothingBesideIt() {
        for (String allowed : List.of("net.neoforged.neoforge.common.ModConfigSpec",
                "net.neoforged.neoforge.common.ModConfigSpec.BooleanValue", "net.neoforged.fml.config.IConfigSpec")) {
            final String code = withoutConfigApi(PlatformBoundaryGuardTest.strip(
                    "package a;\nimport " + allowed + ";\nclass A { " + allowed + " held; }\n"));
            assertFalse(LOADER_IMPORT.matcher(code).find(), allowed + " is the allowlisted config API");
            assertFalse(LOADER_QUALIFIED.matcher(PlatformBoundaryGuardTest.withoutImports(code)).find(), allowed);
        }
        for (String banned : List.of("net.neoforged.neoforge.common.NeoForge", "net.neoforged.fml.config.ModConfig",
                "net.neoforged.neoforge.common.ModConfigSpecs", "fuzs.forgeconfigapiport.impl.ForgeConfigAPIPort",
                "fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry")) {
            final String code = withoutConfigApi(PlatformBoundaryGuardTest.strip("package a;\nimport " + banned + ";\n"));
            assertTrue(LOADER_IMPORT.matcher(code).find(), "a planted import of " + banned + " must be caught");
        }
        assertEquals(List.of(), compiledLoaderApiDependencies(
                "    compileOnly \"fuzs.forgeconfigapiport:forgeconfigapiport-common-neoforgeapi:${v}\"\n"),
                "FCAP's loader-free API jar is the one config dependency common may compile against");
        // As it sits in the real build: after a blank line and a comment (the match starts on the blank line).
        assertEquals(List.of(), compiledLoaderApiDependencies("    testRuntimeOnly \"x:y:1\"\n\n    // why\n"
                + "    compileOnly \"fuzs.forgeconfigapiport:forgeconfigapiport-common-neoforgeapi:${v}\"\n"),
                "the allowed artifact after a blank line was reported");
        for (String dependency : List.of(
                "    compileOnly \"fuzs.forgeconfigapiport:forgeconfigapiport-fabric:${v}\"",
                "    implementation \"fuzs.forgeconfigapiport:forgeconfigapiport-forge:${v}\"",
                "    compileOnly \"net.neoforged:neoforge:26.3.0.99\"")) {
            assertEquals(1, compiledLoaderApiDependencies(dependency + "\n").size(),
                    "a planted loader config dependency must be caught: " + dependency);
        }
    }

    @Test
    void theBuildDetectorFindsFabricApiInTheFabricBuild() {
        // The real converse: the same detector over the build that MUST compile against Fabric API.
        assertFalse(compiledLoaderApiDependencies(read(FABRIC_BUILD)).isEmpty(),
                "the loader-API detector finds nothing in fabric/build.gradle, which compiles against Fabric "
                        + "API. The detector is broken, so its pass on common/build.gradle means nothing.");
    }

    @Test
    void theScanReadsCommonsWholeMainTree() {
        final List<Path> all = sources(MAIN_SOURCES);
        assertTrue(all.size() > 250,
                () -> "expected common's whole main source tree; walked only " + all.size() + " files in "
                        + MAIN_SOURCES);
        final String root = MAIN_SOURCES.toString().replace('\\', '/');
        assertTrue(root.contains("/common/"),
                () -> "the scan root is not common's main sources: " + MAIN_SOURCES);
        // The seam is here; its Fabric implementation is not.
        final Path pkg = MAIN_SOURCES.resolve(Path.of("com", "gmail", "nossr50"));
        assertTrue(Files.exists(pkg.resolve(Path.of("loader", "LoaderEvents.java"))),
                "common must hold the loader seam, loader/LoaderEvents.java");
        assertFalse(Files.exists(pkg.resolve(Path.of("fabric", "McMMOFabric.java"))),
                "fabric's entrypoint McMMOFabric.java is in common's tree: it belongs in fabric/src/main");
    }

    // --- Plumbing ---------------------------------------------------------------------------------

    private static List<Path> sources(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".java"))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("could not walk " + root.toAbsolutePath(), e);
        }
    }

    /** The allowlisted config API blanked out, so only what is left can be a violation. */
    static String withoutConfigApi(String code) {
        return CONFIG_API.matcher(code).replaceAll("CONFIG_API");
    }

    private static String withoutBuildComments(String build) {
        return LINE_COMMENT.matcher(BLOCK_COMMENT.matcher(build).replaceAll("")).replaceAll("");
    }

    /** Each loader API dependency line on a configuration other than {@link #RUNTIME_ONLY_FOR_TESTS}. */
    private static List<String> compiledLoaderApiDependencies(String build) {
        final String code = withoutBuildComments(build);
        final List<String> found = new ArrayList<>();
        final var m = LOADER_API_DEPENDENCY.matcher(code);
        while (m.find()) {
            // From the configuration word: the pattern's leading \s* can start the match on an earlier blank line, and a
            // line cut from there is empty, which no allowlist check can recognise (measured, M25 C3).
            final int end = code.indexOf('\n', m.start(1));
            final String line = code.substring(m.start(1), end < 0 ? code.length() : end).strip();
            if (!m.group(1).equals(RUNTIME_ONLY_FOR_TESTS) && !line.contains(CONFIG_API_ARTIFACT)) {
                found.add(line);
            }
        }
        return found;
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file, e);
        }
    }
}
