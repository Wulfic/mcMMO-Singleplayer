package com.gmail.nossr50.util;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Where the files a guard test reads live, for the Stonecutter node this suite runs for (TODO.md 85.D).
 *
 * <p>Each node's suite runs in {@code <branch>/versions/<node>/}, so a bare {@code Path.of("README.md")}
 * finds nothing. And a node other than the checked-in one compiles Stonecutter's <b>generated</b> copy of
 * {@code <branch>/src/}, so reading {@code src/main/java} from the repo root would grade the checked-in
 * node's text instead of this node's. {@code gradle/node-shared.gradle} hands every test JVM the node and
 * its OWN branch's real directories (TODO.md 85.E): common's suite reads common's, fabric's reads
 * fabric's. This class is the only reader of those properties.
 *
 * <p>&#128308; <b>Fails closed.</b> A missing property throws rather than defaulting to the working
 * directory, which is exactly the wrong directory and would let a guard scan an empty tree and pass.
 */
public final class NodePaths {

    private NodePaths() {
    }

    /** The node's name, which is the Minecraft version it compiles against. */
    public static String node() {
        return required("mcmmo.build.node");
    }

    /** {@code <name>.<node>}: how {@code gradle.properties} spells a per-node key. */
    public static String nodeKey(String name) {
        return name + "." + node();
    }

    /** The repository root (where {@code gradle.properties}, {@code README.md} and {@code wiki/} live). */
    public static Path repoRoot() {
        return Path.of(required("mcmmo.repoRoot"));
    }

    /** A path under the repository root. */
    public static Path repo(String first, String... more) {
        return repoRoot().resolve(Path.of(first, more));
    }

    /** This node's main Java sources: {@code src/main/java}, or Stonecutter's generated copy of it. */
    public static Path mainJava() {
        return single("mcmmo.mainJava");
    }

    /** This node's client smoke sources (common only): {@code src/clientSmoke/java}, or Stonecutter's copy. */
    public static Path clientSmokeJava() {
        return single("mcmmo.clientSmokeJava");
    }

    /** This node's main resources, unprocessed: {@code ${...}} placeholders are still in them. */
    public static Path mainResources() {
        return single("mcmmo.mainResources");
    }

    /** compileJava's output for this node: the class files javac wrote from {@link #mainJava()}. */
    public static Path mainClasses() {
        return Path.of(required("mcmmo.mainClasses"));
    }

    /** compileClientSmokeJava's output (common only): the scenario and probe classes. */
    public static Path clientSmokeClasses() {
        return Path.of(required("mcmmo.clientSmokeClasses"));
    }

    /** processResources' output: what ships in the jar, with {@code fabric.mod.json} expanded. */
    public static Path processedResources() {
        return Path.of(required("mcmmo.processedResources"));
    }

    /**
     * The one directory of a source set that exists. Stonecutter lists a per-node overlay
     * ({@code versions/<node>/src/...}) before the real directory; no node has an overlay today, so
     * exactly one exists. If an overlay is ever added, this refuses instead of silently reading half.
     */
    private static Path single(String property) {
        final List<Path> existing = new ArrayList<>();
        for (String dir : required(property).split(File.pathSeparator)) {
            final Path p = Path.of(dir);
            if (Files.isDirectory(p)) {
                existing.add(p);
            }
        }
        if (existing.size() != 1) {
            throw new IllegalStateException(property + " should name exactly one existing directory, found "
                    + existing + " in " + System.getProperty(property)
                    + ". A per-node overlay needs NodePaths taught to read both.");
        }
        return existing.get(0);
    }

    private static String required(String property) {
        final String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("System property " + property + " is not set. "
                    + "gradle/node-shared.gradle sets it on every Test task; run the suite through Gradle "
                    + "(TODO.md 85.D).");
        }
        return value;
    }
}
