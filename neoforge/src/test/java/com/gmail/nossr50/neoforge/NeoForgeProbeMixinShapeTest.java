package com.gmail.nossr50.neoforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The NeoForge probe jar's mixins are compiled SINGLE-shaped too (TODO.md §87.E3a): every {@code @Redirect} /
 * {@code @ModifyArg} / {@code @ModifyArgs} / {@code @ModifyVariable} carries one {@code @At} and one {@code @Slice},
 * never an array.
 *
 * <p>&#128308; Measured 2026-11-12: the probe compiles common's clientSmoke source a second time here, on
 * {@code gametestCompileClasspath}, which the single-shape pin (gradle/node-keys.gradle, TODO.md 85.I M29) did not
 * reach; common's own compile of the same file was single-shaped, so no guard in common could see it. The first
 * {@code @Redirect} among the probe mixins ({@code FishingListenerProbeMixin}) was written {@code at=[@At(...)]}, and the
 * NeoForge 26.1 / 26.1.1 beta clients, which bundle MixinExtras 0.5.3, crashed on the first fishing tick of gate 15
 * ({@code ClassCastException: ArrayList cannot be cast to AnnotationNode} in
 * {@code FactoryRedirectWrapperMixinTransformer}). Reads the class files, not the source: the source is the same under
 * both Mixin APIs, only the bytes differ.
 *
 * <p><b>Anti-vacuity:</b> the injector count in the bytecode equals the count in the two source trees the probe
 * compiles (this branch's gametest source and common's clientSmoke source), and both are at least the two measured.
 */
class NeoForgeProbeMixinShapeTest {

    private static final String INJECTION = "Lorg/spongepowered/asm/mixin/injection/";
    private static final Set<String> WIDENED = Set.of(INJECTION + "Redirect;", INJECTION + "ModifyArg;",
            INJECTION + "ModifyArgs;", INJECTION + "ModifyVariable;");
    private static final Set<String> WIDENED_MEMBERS = Set.of("at", "slice");
    private static final Pattern SOURCE_INJECTOR = Pattern.compile("@(Redirect|ModifyArgs|ModifyArg|ModifyVariable)\\b\\s*\\(");
    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern LINE_COMMENT = Pattern.compile("//[^\n]*");
    /** The two measured on 2026-11-12 (McMMONeoForgeProbeMixin, FishingListenerProbeMixin): a floor, not a census. */
    private static final int FLOOR = 2;

    private static Path classes() {
        final String dir = System.getProperty("mcmmo.gametestClasses");
        assertTrue(dir != null, "mcmmo.gametestClasses is not set (neoforge/build.gradle passes it to every Test)");
        return Path.of(dir);
    }

    private static Path repo(String first, String... more) {
        return Path.of(System.getProperty("mcmmo.repoRoot"), first).resolve(Path.of("", more));
    }

    /** {@code owner#method @Annotation member} for every widened member compiled as an array. */
    private static List<String> scan(List<String> found) throws IOException {
        final List<String> arrayShaped = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(classes())) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".class")).toList()) {
                final ClassNode node = new ClassNode();
                new ClassReader(Files.readAllBytes(file)).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                for (MethodNode method : node.methods) {
                    final List<AnnotationNode> annotations = new ArrayList<>();
                    if (method.visibleAnnotations != null) {
                        annotations.addAll(method.visibleAnnotations);
                    }
                    if (method.invisibleAnnotations != null) {
                        annotations.addAll(method.invisibleAnnotations);
                    }
                    for (AnnotationNode annotation : annotations) {
                        if (!WIDENED.contains(annotation.desc)) {
                            continue;
                        }
                        final String where = node.name.replace('/', '.') + "#" + method.name + " " + annotation.desc;
                        found.add(where);
                        for (int i = 0; annotation.values != null && i + 1 < annotation.values.size(); i += 2) {
                            if (WIDENED_MEMBERS.contains(annotation.values.get(i))
                                    && annotation.values.get(i + 1) instanceof List<?>) {
                                arrayShaped.add(where + " " + annotation.values.get(i) + "=[...]");
                            }
                        }
                    }
                }
            }
        }
        return arrayShaped;
    }

    private static int sourceCount(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            int count = 0;
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                text = LINE_COMMENT.matcher(BLOCK_COMMENT.matcher(text).replaceAll(" ")).replaceAll(" ");
                final Matcher m = SOURCE_INJECTOR.matcher(text);
                while (m.find()) {
                    count++;
                }
            }
            return count;
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + root, e);
        }
    }

    @Test
    void everyProbeInjectorIsCompiledSingleShaped() throws IOException {
        final List<String> found = new ArrayList<>();
        final List<String> arrayShaped = scan(found);
        assertTrue(arrayShaped.isEmpty(), () -> "These probe injectors were compiled with an ARRAY-valued at / slice:\n  "
                + String.join("\n  ", arrayShaped) + "\n\nMixinExtras 0.5.3 (NeoForge 26.1 / 26.1.1) crashes the client on "
                + "that shape. gradle/node-keys.gradle must pin the Mixin API on gametestCompileClasspath too.");
    }

    @Test
    void theBytecodeScanFoundEveryInjectorTheProbeSourceDeclares() throws IOException {
        final List<String> found = new ArrayList<>();
        scan(found);
        final int declared = sourceCount(repo("neoforge", "src", "gametest", "java"))
                + sourceCount(repo("common", "src", "clientSmoke", "java"));
        assertTrue(declared >= FLOOR, () -> "the probe sources declare only " + declared + " widened injectors");
        assertEquals(declared, found.size(), () -> "the probe sources declare " + declared + " widened injectors and "
                + classes() + " carries " + found.size() + ": " + found);
    }
}
