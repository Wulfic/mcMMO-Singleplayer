package com.gmail.nossr50.neoforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * NeoForge drops four common mixins and ships its own in their place (TODO.md 85.G rulings 7 + 9). A replacement
 * that drifts from its original is a gameplay difference between the loaders that no compiler sees, so:
 * <ul>
 *   <li>a COPY targets a subset of its original's classes and has the same handlers with the same bodies. Only
 *       the injector annotations differ, and mixin-allow-audit.py --jar measures those on NeoForge's jar;</li>
 *   <li>a REPLACEMENT targets the method NeoForge moved the behaviour into, and its handlers make every common
 *       call its original's handlers make.</li>
 * </ul>
 */
class NeoForgeMixinVariantsTest {

    /** Copy -> the common mixin it stands in for (or for part of). */
    private static final Map<String, String> COPIES = new LinkedHashMap<>();
    /** Replacement -> the common mixin whose behaviour NeoForge moved elsewhere. */
    private static final Map<String, String> REPLACEMENTS = new LinkedHashMap<>();

    static {
        COPIES.put("NeoForgeBowShootMixin", "BowShootMixin");
        COPIES.put("NeoForgeLavaFluidStoneFormationMixin", "LavaFluidStoneFormationMixin");
        COPIES.put("NeoForgePlayerEntityInteractMixin", "PlayerEntityInteractMixin");
        COPIES.put("NeoForgeMushroomCowShearMixin", "ShearableInteractMixin");
        REPLACEMENTS.put("NeoForgeShearsItemShearMixin", "ShearableInteractMixin");
    }

    private static final String COMMON_MIXINS = "common/src/main/java/com/gmail/nossr50/mc/mixin/";
    private static final String NEOFORGE_MIXINS = "neoforge/src/main/java/com/gmail/nossr50/neoforge/mixin/";

    /** {@code @Mixin(X.class)} or {@code @Mixin({X.class, Y.class})}. */
    private static final Pattern MIXIN = Pattern.compile("@Mixin\\(\\s*\\{?([^)}]*)}?\\s*\\)");
    private static final Pattern CLASS_LITERAL = Pattern.compile("(\\w+)\\.class");
    private static final Pattern HANDLER = Pattern.compile("private (?:static )?[\\w<>\\[\\]]+ (mcmmo\\$\\w+)\\(");
    /** A static call on a capitalised name: {@code HusbandryListener.onShearToolDamaged(}. */
    private static final Pattern STATIC_CALL = Pattern.compile("\\b([A-Z]\\w*\\.\\w+)\\(");
    /** {@code config = "x"}, which neoforge.mods.toml writes only under {@code [[mixins]]}. */
    private static final Pattern MIXIN_CONFIG = Pattern.compile("(?m)^\\s*config\\s*=\\s*\"([^\"]+)\"");

    private static String prop(String key) {
        final String value = System.getProperty(key);
        assertNotNull(value, key + " is not set: neoforge/build.gradle passes it to every Test task");
        return value;
    }

    private static String source(String relative) throws IOException {
        return Files.readString(Path.of(prop("mcmmo.repoRoot"), relative), StandardCharsets.UTF_8);
    }

    private static Set<String> originals() {
        final Set<String> all = new TreeSet<>(COPIES.values());
        all.addAll(REPLACEMENTS.values());
        return all;
    }

    @Test
    void theDropListIsExactlyTheReplacedOriginals() {
        final Set<String> dropped = new TreeSet<>(List.of(prop("mcmmo.build.neoforgeMixinsDropped").split(",")));
        assertEquals(originals(), dropped,
                "gradle.properties neoforge_mixins_dropped must drop exactly the common mixins NeoForge replaces: "
                        + "a dropped mixin with no replacement loses its feature on NeoForge, and a replacement whose "
                        + "original still loads injects twice");
        assertTrue(originals().size() <= 4, "rulings 7 + 9 allow at most four replaced common mixins");
    }

    @Test
    void theBuiltManifestsSwapEachOriginalForItsReplacements() throws IOException {
        final Path common = Path.of(prop("mcmmo.builtMixins"));
        final String commonJson = Files.readString(common, StandardCharsets.UTF_8);
        final String neoforgeJson = Files.readString(common.resolveSibling("mcmmo.neoforge.mixins.json"),
                StandardCharsets.UTF_8);
        assertTrue(commonJson.contains("\"mixins\""), "the built " + common.getFileName() + " has no mixins list");
        for (String original : originals()) {
            assertFalse(commonJson.contains('"' + original + '"'),
                    "the built " + common.getFileName() + " still lists " + original + ", which NeoForge drops");
        }
        final Map<String, String> all = new LinkedHashMap<>(COPIES);
        all.putAll(REPLACEMENTS);
        for (Map.Entry<String, String> pair : all.entrySet()) {
            assertTrue(neoforgeJson.contains('"' + pair.getKey() + '"'),
                    "mcmmo.neoforge.mixins.json does not list " + pair.getKey() + ", which stands in for "
                            + pair.getValue());
        }
    }

    /**
     * The built neoforge.mods.toml names common's FILTERED config, never mcmmo.mixins.json (TODO.md 85.I M29, C2). The
     * jar carries mcmmo.mixins.json for Fabric, with every original still in it: naming it here would inject each
     * replaced behaviour twice, and every other test in this class would stay green.
     */
    @Test
    void theModsTomlLoadsTheFilteredCommonConfig() throws IOException {
        final String toml = Files.readString(Path.of(prop("mcmmo.builtModsToml")), StandardCharsets.UTF_8);
        final List<String> configs = new ArrayList<>();
        final Matcher m = MIXIN_CONFIG.matcher(toml);
        while (m.find()) {
            configs.add(m.group(1));
        }
        assertEquals(List.of("mcmmo.common.neoforge.mixins.json", "mcmmo.client.mixins.json",
                "mcmmo.neoforge.mixins.json"), configs, "the [[mixins]] configs in the built neoforge.mods.toml");
    }

    @Test
    void eachCopyHasItsOriginalsTargetsAndHandlers() throws IOException {
        for (Map.Entry<String, String> pair : COPIES.entrySet()) {
            final String copy = source(NEOFORGE_MIXINS + pair.getKey() + ".java");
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
            final Map<String, String> replacement = handlers(source(NEOFORGE_MIXINS + pair.getKey() + ".java"));
            final Map<String, String> original = handlers(source(COMMON_MIXINS + pair.getValue() + ".java"));
            assertEquals(original.keySet(), replacement.keySet(), pair.getKey() + " must have "
                    + pair.getValue() + "'s handlers, by name");
            final Set<String> calls = staticCalls(original.values());
            assertFalse(calls.isEmpty(), "found no common call in " + pair.getValue() + ": the scan is broken");
            assertTrue(staticCalls(replacement.values()).containsAll(calls), pair.getKey() + " no longer makes "
                    + calls + ", the calls " + pair.getValue() + " makes on Fabric");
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
