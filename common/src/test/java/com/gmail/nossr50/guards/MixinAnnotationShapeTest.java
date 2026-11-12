package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * <b>Every {@code @Redirect} / {@code @ModifyArg} / {@code @ModifyArgs} / {@code @ModifyVariable} is compiled with a
 * SINGLE {@code @At} and a single {@code @Slice}, never an array</b> (TODO.md 85.I M29, D1 + D2).
 *
 * <p>&#128308; Measured 2026-11-04 (M28): Fabric's {@code sponge-mixin} 0.17.4 widened {@code at()} and
 * {@code slice()} on those four annotations to arrays, and 0.17.3 and upstream Mixin 0.8.7 keep them single. javac
 * writes whichever shape the annotation type on the compile classpath declares, from the same source. MixinExtras 0.5.3
 * and 0.5.4 read the array shape as an {@code AnnotationNode} and crash the game at bootstrap
 * ({@code ClassCastException: ArrayList cannot be cast to AnnotationNode} in
 * {@code FactoryRedirectWrapperMixinTransformer}). NeoForge 26.1 / 26.1.1 and Forge 62 / 63 bundle 0.5.3, Forge 64 - 66
 * bundle 0.5.4, and the one jar per line runs on all of them with no nested MixinExtras of its own. So the single shape
 * is the only one that boots everywhere, and gradle/node-keys.gradle pins the compile-time Mixin API to 0.17.3.
 *
 * <p>This reads the class files, not the source: the source is identical under both APIs, and only the bytes differ.
 *
 * <p><b>Anti-vacuity.</b> Two parsers must agree: the injector count in the bytecode equals the count of those four
 * annotations in this node's source (comments blanked, so a disabled {@code //? if} block counts nowhere). A scan that
 * finds no class, or no annotation, fails on that equality and on the floor.
 */
class MixinAnnotationShapeTest {

    private static final String INJECTION = "Lorg/spongepowered/asm/mixin/injection/";

    /** The annotations 0.17.4 widened, by descriptor, and their simple names for the source count. */
    private static final Map<String, String> WIDENED = Map.of(
            INJECTION + "Redirect;", "Redirect",
            INJECTION + "ModifyArg;", "ModifyArg",
            INJECTION + "ModifyArgs;", "ModifyArgs",
            INJECTION + "ModifyVariable;", "ModifyVariable");

    private static final List<String> WIDENED_MEMBERS = List.of("at", "slice");

    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";

    /** {@code @Redirect(}, {@code @ModifyArg(}, ... in source; {@code \b} keeps ModifyArg from matching ModifyArgs. */
    private static final Pattern SOURCE_INJECTOR = Pattern.compile("@(Redirect|ModifyArgs|ModifyArg|ModifyVariable)\\b\\s*\\(");

    /**
     * Below the 14 measured on the 26.3 node (2026-11-04), so it is not a population claim. The source/bytecode equality is.
     * It only stops a scan of the wrong directory from passing on two zeros.
     */
    private static final int FLOOR = 10;

    @Test
    void noWidenedInjectorIsCompiledArrayShaped() {
        assertSingleShaped(NodePaths.mainClasses());
    }

    /**
     * The scenario probe's mixins as common compiles them (TODO.md §87.E3a). Measured: this compile was already
     * single-shaped; the copy that crashed the NeoForge 26.1 / 26.1.1 betas is NeoForge's own recompile of the same
     * source on {@code gametestCompileClasspath}, which {@code NeoForgeProbeMixinShapeTest} guards. This keeps common's
     * copy from drifting the other way.
     */
    @Test
    void noScenarioProbeInjectorIsCompiledArrayShaped() {
        assertSingleShaped(NodePaths.clientSmokeClasses());
    }

    @Test
    void theProbeBytecodeScanFoundEveryInjectorTheProbeSourceDeclares() {
        final int compiled = compiledInjectors(NodePaths.clientSmokeClasses()).size();
        final int declared = sourceInjectorCount(NodePaths.clientSmokeJava());
        assertTrue(declared >= 1, () -> "the probe source declares no widened injector under "
                + NodePaths.clientSmokeJava() + ": the shape check over it would pass on nothing");
        assertEquals(declared, compiled, () -> "the probe source declares " + declared + " widened injectors and "
                + NodePaths.clientSmokeClasses() + " carries " + compiled);
    }

    private static void assertSingleShaped(Path classesRoot) {
        final List<String> arrayShaped = new ArrayList<>();
        for (Injector injector : compiledInjectors(classesRoot)) {
            for (String member : WIDENED_MEMBERS) {
                final Object value = injector.value(member);
                if (value instanceof List<?>) {
                    arrayShaped.add(injector.where() + " " + member + "=[...]");
                }
            }
        }
        assertTrue(arrayShaped.isEmpty(), () -> "These injectors were compiled with an ARRAY-valued at / slice:\n  "
                + String.join("\n  ", arrayShaped)
                + "\n\nMixinExtras 0.5.3 / 0.5.4, which NeoForge 26.1 / 26.1.1 and every Forge pin bundle, crash the game "
                + "at bootstrap on that shape (TODO.md 85.I M28). The compile classpath resolved a Mixin API whose "
                + "at() / slice() are arrays (net.fabricmc:sponge-mixin 0.17.4 or newer). gradle/node-keys.gradle pins "
                + "it to 0.17.3 for every *CompileClasspath: check that the pin still applies to this project.");
    }

    @Test
    void theBytecodeScanFoundEveryInjectorTheSourceDeclares() {
        final int compiled = compiledInjectors(NodePaths.mainClasses()).size();
        final int declared = sourceInjectorCount(NodePaths.mainJava());
        assertTrue(declared >= FLOOR, () -> "the source count found only " + declared + " widened injectors under "
                + NodePaths.mainJava() + ", below the floor of " + FLOOR + ". A count of the wrong tree makes the "
                + "shape check pass on nothing.");
        assertEquals(declared, compiled, () -> "the source declares " + declared + " @Redirect / @ModifyArg / "
                + "@ModifyArgs / @ModifyVariable, and the class files under " + NodePaths.mainClasses() + " carry "
                + compiled + ". One of the two scans is reading the wrong thing, so the shape check proves nothing.");
    }

    // --- Plumbing ------------------------------------------------------------------------------

    private record Injector(String owner, String method, AnnotationNode annotation) {

        Object value(String member) {
            final List<Object> values = annotation.values;
            if (values == null) {
                return null;
            }
            for (int i = 0; i + 1 < values.size(); i += 2) {
                if (member.equals(values.get(i))) {
                    return values.get(i + 1);
                }
            }
            return null;
        }

        String where() {
            return owner.replace('/', '.') + "#" + method + " @" + WIDENED.get(annotation.desc);
        }
    }

    private static List<Injector> compiledInjectors(Path classesRoot) {
        final List<Injector> out = new ArrayList<>();
        for (Path file : classFiles(classesRoot)) {
            final ClassNode node = new ClassNode();
            new ClassReader(readBytes(file)).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            if (!annotated(node.visibleAnnotations, node.invisibleAnnotations, MIXIN)) {
                continue;
            }
            for (MethodNode method : node.methods) {
                for (List<AnnotationNode> list : List.of(nullToEmpty(method.visibleAnnotations),
                        nullToEmpty(method.invisibleAnnotations))) {
                    for (AnnotationNode annotation : list) {
                        if (WIDENED.containsKey(annotation.desc)) {
                            out.add(new Injector(node.name, method.name, annotation));
                        }
                    }
                }
            }
        }
        return out;
    }

    private static boolean annotated(List<AnnotationNode> visible, List<AnnotationNode> invisible, String desc) {
        return Stream.concat(nullToEmpty(visible).stream(), nullToEmpty(invisible).stream())
                .anyMatch(a -> desc.equals(a.desc));
    }

    private static <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static List<Path> classFiles(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("could not walk " + root.toAbsolutePath(), e);
        }
    }

    private static int sourceInjectorCount(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            int count = 0;
            for (Path p : walk.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".java")).toList()) {
                final Matcher m = SOURCE_INJECTOR.matcher(strip(Files.readString(p, StandardCharsets.UTF_8)));
                while (m.find()) {
                    count++;
                }
            }
            return count;
        } catch (IOException e) {
            throw new UncheckedIOException("could not walk " + root.toAbsolutePath(), e);
        }
    }

    private static byte[] readBytes(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file.toAbsolutePath(), e);
        }
    }

    /** Blank comments and literals, preserving newlines. Mirrors {@code MixinManifestDeclarationTest#strip}. */
    private static String strip(String source) {
        final StringBuilder out = new StringBuilder(source.length());
        final int n = source.length();
        int i = 0;
        while (i < n) {
            final char c = source.charAt(i);
            final char next = i + 1 < n ? source.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && source.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && next == '*') {
                i += 2;
                while (i < n && !(source.charAt(i) == '*' && i + 1 < n && source.charAt(i + 1) == '/')) {
                    if (source.charAt(i) == '\n') {
                        out.append('\n');
                    }
                    i++;
                }
                i = Math.min(i + 2, n);
            } else if (c == '"' || c == '\'') {
                out.append(c);
                i++;
                while (i < n && source.charAt(i) != c) {
                    i += source.charAt(i) == '\\' ? 2 : 1;
                }
                out.append(c);
                i++;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
