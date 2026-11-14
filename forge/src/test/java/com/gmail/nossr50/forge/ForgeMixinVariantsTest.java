package com.gmail.nossr50.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Forge drops some common mixins and ships its own in their place (TODO.md 85.H), and which ones differs per node: the
 * 26.1.2 node's Forge (62 / 63 / 64) moves all shearing into {@code ShearsItem}, and 26.2 / 26.3 don't. A replacement
 * that drifts from its original, or a node that loads both or neither, is a gameplay difference between the loaders that
 * no compiler sees, so, on THIS node's built manifests:
 * <ul>
 *   <li>the common mixins dropped are exactly the originals of the forge variants this node keeps;</li>
 *   <li>a COPY targets a subset of its original's classes and has the same handlers with the same bodies (only the
 *       injector annotations differ, and mixin-allow-audit.py --jar measures those on Forge's jar);</li>
 *   <li>a REPLACEMENT targets the method Forge moved the behaviour into, and makes every common call its original
 *       makes.</li>
 * </ul>
 * The seam mixins ({@code ForgeBlockBreakMixin}, {@code ForgeAllowDamageMixin}) replace no common mixin: they fire
 * {@code LoaderEvents} hooks that Fabric API fires on Fabric. Shaped after {@code NeoForgeMixinVariantsTest}.
 */
class ForgeMixinVariantsTest {

    /** Copy -> the common mixin it stands in for. */
    private static final Map<String, String> COPIES = new LinkedHashMap<>();
    /** Replacement -> the common mixin whose behaviour Forge moved elsewhere. */
    private static final Map<String, String> REPLACEMENTS = new LinkedHashMap<>();
    /** Forge-only mixins that fire a seam hook, not a stand-in for a common mixin. */
    private static final Set<String> SEAM = Set.of("ForgeAllowDamageMixin", "ForgeBlockBreakMixin");
    /** Forge-only mixins that keep ruling 8's markers alive through one of Forge's own patches (TODO.md 87.F). */
    private static final Set<String> STORAGE = Set.of("ForgeEntityLoadMarkersMixin");

    static {
        COPIES.put("ForgeBowShootMixin", "BowShootMixin");
        COPIES.put("ForgePlayerEntityInteractMixin", "PlayerEntityInteractMixin");
        REPLACEMENTS.put("ForgeShearsItemShearMixin", "ShearableInteractMixin");
    }

    private static final String COMMON_MIXINS = "common/src/main/java/com/gmail/nossr50/mc/mixin/";
    private static final String FORGE_MIXINS = "forge/src/main/java/com/gmail/nossr50/forge/mixin/";

    /** {@code @Mixin(X.class)} or {@code @Mixin({X.class, Y.class})}. */
    private static final Pattern MIXIN = Pattern.compile("@Mixin\\(\\s*\\{?([^)}]*)}?\\s*\\)");
    private static final Pattern CLASS_LITERAL = Pattern.compile("(\\w+)\\.class");
    private static final Pattern HANDLER = Pattern.compile("private (?:static )?[\\w<>\\[\\]]+ (mcmmo\\$\\w+)\\(");
    /** A static call on a capitalised name: {@code HusbandryListener.onShearToolDamaged(}. */
    private static final Pattern STATIC_CALL = Pattern.compile("\\b([A-Z]\\w*\\.\\w+)\\(");
    private static final Pattern QUOTED = Pattern.compile("\"(\\w+Mixin\\w*)\"");

    private static String prop(String key) {
        final String value = System.getProperty(key);
        assertNotNull(value, key + " is not set: forge/build.gradle passes it to every Test task");
        return value;
    }

    private static Set<String> list(String key) {
        return Stream.of(prop(key).split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String source(String relative) throws IOException {
        return Files.readString(Path.of(prop("mcmmo.repoRoot"), relative), StandardCharsets.UTF_8);
    }

    private static Map<String, String> variants() {
        final Map<String, String> all = new LinkedHashMap<>(COPIES);
        all.putAll(REPLACEMENTS);
        return all;
    }

    /** The variants this node keeps: every one, minus forge_variants_dropped. */
    private static Map<String, String> keptVariants() {
        final Map<String, String> kept = variants();
        kept.keySet().removeAll(list("mcmmo.build.forgeVariantsDropped"));
        return kept;
    }

    private static Set<String> mixinNames(Path manifest) throws IOException {
        final Set<String> names = new TreeSet<>();
        final Matcher m = QUOTED.matcher(Files.readString(manifest, StandardCharsets.UTF_8));
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    @Test
    void everyDroppedVariantIsAKnownVariant() {
        final Set<String> unknown = new TreeSet<>(list("mcmmo.build.forgeVariantsDropped"));
        unknown.removeAll(variants().keySet());
        assertTrue(unknown.isEmpty(), "forge_variants_dropped names " + unknown + ", which is no copy or replacement "
                + "(a seam mixin is never dropped: its hook would never fire)");
    }

    @Test
    void theDropListIsExactlyTheKeptVariantsOriginals() {
        assertEquals(new TreeSet<>(keptVariants().values()), list("mcmmo.build.forgeMixinsDropped"),
                "gradle.properties forge_mixins_dropped must drop exactly the originals of the variants this node keeps: "
                        + "a dropped mixin with no variant loses its feature on Forge, and a variant whose original "
                        + "still loads injects twice");
    }

    @Test
    void theBuiltManifestsLoadEachBehaviourExactlyOnce() throws IOException {
        final Path common = Path.of(prop("mcmmo.builtMixins"));
        final Set<String> commonNames = mixinNames(common);
        final Set<String> forgeNames = mixinNames(common.resolveSibling("mcmmo.forge.mixins.json"));
        assertFalse(commonNames.isEmpty(), "found no mixin in the built " + common.getFileName() + ": the scan is broken");
        for (Map.Entry<String, String> pair : variants().entrySet()) {
            final boolean variant = forgeNames.contains(pair.getKey());
            final boolean original = commonNames.contains(pair.getValue());
            assertTrue(variant != original, pair.getKey() + " loaded: " + variant + ", " + pair.getValue()
                    + " loaded: " + original + ". Exactly one of them must, or the behaviour runs twice or never");
        }
        assertTrue(forgeNames.containsAll(SEAM), "the built mcmmo.forge.mixins.json lacks a seam mixin: " + forgeNames);
        assertTrue(forgeNames.containsAll(STORAGE), "the built mcmmo.forge.mixins.json lacks a storage mixin: "
                + forgeNames);
    }

    @Test
    void everyForgeMixinIsAccountedFor() throws IOException {
        final Set<String> sources;
        try (Stream<Path> files = Files.list(Path.of(prop("mcmmo.repoRoot"), FORGE_MIXINS))) {
            sources = files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".java"))
                    .map(n -> n.substring(0, n.length() - ".java".length()))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
        final Set<String> known = new TreeSet<>(variants().keySet());
        known.addAll(SEAM);
        known.addAll(STORAGE);
        assertEquals(known, sources, "every forge mixin must be a copy, a replacement, a seam or a storage mixin here, so "
                + "nothing ships unchecked");
        assertEquals(known, mixinNames(Path.of(prop("mcmmo.repoRoot"),
                "forge/src/main/resources/mcmmo.forge.mixins.json")), "mcmmo.forge.mixins.json must list every one");
    }

    @Test
    void eachCopyHasItsOriginalsTargetsAndHandlers() throws IOException {
        for (Map.Entry<String, String> pair : COPIES.entrySet()) {
            final String copy = source(FORGE_MIXINS + pair.getKey() + ".java");
            final String original = source(COMMON_MIXINS + pair.getValue() + ".java");
            assertTrue(mixinTargets(original).containsAll(mixinTargets(copy)),
                    pair.getKey() + " targets " + mixinTargets(copy) + ", outside " + pair.getValue() + "'s "
                            + mixinTargets(original));
            final Map<String, String> originalHandlers = handlers(original);
            assertFalse(originalHandlers.isEmpty(), "found no handler in " + pair.getValue() + ": the scan is broken");
            assertEquals(originalHandlers, handlers(copy), pair.getKey() + "'s handlers differ from "
                    + pair.getValue() + "'s. Change both, or the loaders play differently");
        }
    }

    @Test
    void eachReplacementMakesItsOriginalsCommonCalls() throws IOException {
        for (Map.Entry<String, String> pair : REPLACEMENTS.entrySet()) {
            final String replacementSource = source(FORGE_MIXINS + pair.getKey() + ".java");
            final String originalSource = source(COMMON_MIXINS + pair.getValue() + ".java");
            final Map<String, String> replacement = handlers(replacementSource);
            final Map<String, String> original = handlers(originalSource);
            assertEquals(original.keySet(), replacement.keySet(), pair.getKey() + " must have "
                    + pair.getValue() + "'s handlers, by name");
            final Set<String> calls = staticCalls(original.values());
            assertFalse(calls.isEmpty(), "found no common call in " + pair.getValue() + ": the scan is broken");
            assertTrue(staticCalls(replacement.values()).containsAll(calls), pair.getKey() + " no longer makes "
                    + calls + ", the calls " + pair.getValue() + " makes on Fabric");
            // The species parity: the replacement handles every class its original targets, by name.
            for (String species : mixinTargets(originalSource)) {
                assertTrue(replacement.values().stream().anyMatch(b -> b.contains("instanceof " + species)),
                        pair.getKey() + " does not handle " + species + ", which " + pair.getValue() + " covers");
            }
        }
    }

    /** The detector: a one-token change to a handler body is seen, so the assertions above can fail. */
    @Test
    void theScanSeesABodyChange() {
        final String a = "@Mixin(X.class) class A { private void mcmmo$h(int x) { // note\n Archery.endBowShot(); } }";
        final String b = "@Mixin(X.class) class B { private void mcmmo$h(int x) {\n  Archery.endBowShot();\n} }";
        final String c = "@Mixin(X.class) class C { private void mcmmo$h(int x) { Archery.beginBowShot(); } }";
        final String d = "@Mixin({X.class, Y.class}) class D { private int mcmmo$h(int x) { return A.b(x); } }";
        assertEquals(handlers(a), handlers(b), "comments and whitespace are not a difference");
        assertNotEquals(handlers(a), handlers(c), "a changed call must be a difference");
        assertEquals(1, handlers(d).size(), "a handler that returns a value is a handler too");
        assertEquals(Set.of("X", "Y"), mixinTargets(d), "both classes of a multi-target @Mixin");
        assertEquals(Set.of("A.b"), staticCalls(handlers(d).values()));
        assertFalse(staticCalls(handlers(c).values()).containsAll(staticCalls(handlers(a).values())),
                "a replacement calling a different method must be caught");
        assertEquals(List.of("ShearableInteractMixin"),
                List.copyOf(mixinNamesOf("{\"mixins\": [\"ShearableInteractMixin\"], \"package\": \"x\"}")),
                "the manifest scan reads a mixin name and nothing else");
    }

    private static Set<String> mixinNamesOf(String json) {
        final Set<String> names = new TreeSet<>();
        final Matcher m = QUOTED.matcher(json);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    private static Set<String> mixinTargets(String text) {
        final Matcher m = MIXIN.matcher(text);
        assertTrue(m.find(), "no @Mixin(...) found");
        final Set<String> targets = new TreeSet<>();
        final Matcher c = CLASS_LITERAL.matcher(m.group(1));
        while (c.find()) {
            targets.add(c.group(1));
        }
        assertFalse(targets.isEmpty(), "no X.class in " + m.group());
        return targets;
    }

    private static Set<String> staticCalls(Iterable<String> bodies) {
        final Set<String> calls = new TreeSet<>();
        for (String body : bodies) {
            final Matcher m = STATIC_CALL.matcher(body);
            while (m.find()) {
                calls.add(m.group(1));
            }
        }
        return calls;
    }

    /** Handler name -> body, comments stripped and whitespace collapsed, in declaration order. */
    static Map<String, String> handlers(String text) {
        final String code = text.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        final Map<String, String> bodies = new LinkedHashMap<>();
        final Matcher m = HANDLER.matcher(code);
        while (m.find()) {
            final int open = code.indexOf('{', m.end());
            int depth = 0;
            int close = -1;
            for (int i = open; i < code.length(); i++) {
                if (code.charAt(i) == '{') {
                    depth++;
                } else if (code.charAt(i) == '}' && --depth == 0) {
                    close = i;
                    break;
                }
            }
            assertTrue(close > open, "unbalanced braces after " + m.group(1));
            bodies.put(m.group(1), code.substring(open + 1, close).replaceAll("\\s+", " ").trim());
        }
        return bodies;
    }
}
