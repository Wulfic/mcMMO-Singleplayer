package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * 🔑 No production code turns a registry id into a bare path by hand (TODO.md §88.C C.1).
 *
 * <p>Before C.1, 25 call sites each did {@code getKey(x).getPath()} or split on {@code ':'}, so another mod's
 * {@code diamond_ore} read vanilla's row. They now go through {@code platform.McKeys} / {@code RegistryKeys}. Unit
 * tests cover that rule, not its callers: one call site reverted to {@code getPath()} breaks a single skill for
 * modded content and no other test notices. This one does.
 *
 * <p>Comments are blanked before matching (a javadoc may name the forbidden spelling). Every remaining hit must be
 * on {@link #ALLOWED} with its exact count, so removing an allowed site fails too and the list cannot rot.
 */
class RegistryKeyRatchetTest {

    /** A namespaced id reduced to its path, or split on its colon, by hand. */
    private static final Pattern STRIP = Pattern.compile("\\.getPath\\(\\)|indexOf\\(\\s*':'\\s*\\)|split\\(\\s*\":\"");

    /** relative path -> exact hit count, each with why it may strip. */
    private static final Map<String, Integer> ALLOWED = Map.of(
            // The key rule itself: "has a namespace left" is a colon test.
            "com/gmail/nossr50/util/text/RegistryKeys.java", 1,
            // Name -> Identifier parsing: a namespaced name is taken as given, a bare one gets minecraft:.
            "com/gmail/nossr50/platform/Materials.java", 3, // + moddedIdsWithPath compares paths ON PURPOSE (C-D4 warn)
            // Bare-key detection for that warning.
            "com/gmail/nossr50/config/ConfigIdSkips.java", 1,
            // Potion ids: another registry, its own namespace handling (PotionSpecStageTest covers mymod:).
            "com/gmail/nossr50/datatypes/skills/alchemy/PotionSpec.java", 1,
            // Enchantment whitelist: another registry; open follow-up row in TODO.md 88.C C.1.
            "com/gmail/nossr50/mc/listeners/FishingListener.java", 1,
            // 88.C C.3 mod compat files: "has no namespace" is a colon test that WARNs (keys come from
            // RegistryKeys.key), and JsonReader.getPath() is a JSON location in an error, never a registry id.
            "com/gmail/nossr50/config/compat/CompatFile.java", 2,
            // The resource filter's Identifier.getPath() picks *.json FILES under mcmmo/compat; no table is keyed by it.
            "com/gmail/nossr50/mc/compat/CompatLoader.java", 1);

    @Test
    void noRegistryIdIsStrippedToItsPathOutsideTheAllowlist() throws IOException {
        final Path root = NodePaths.mainJava();
        final Map<String, Integer> hits = new TreeMap<>();
        final List<String> where = new ArrayList<>();
        int files = 0;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                files++;
                final String rel = root.relativize(file).toString().replace('\\', '/');
                final String code = blankComments(Files.readString(file));
                final Matcher m = STRIP.matcher(code);
                while (m.find()) {
                    hits.merge(rel, 1, Integer::sum);
                    where.add(rel + ":" + lineOf(code, m.start()) + " " + m.group());
                }
            }
        }
        assertTrue(files > 300, "scanned only " + files + " files under " + root + ": wrong root?");
        assertEquals(new TreeMap<>(ALLOWED), hits, "a registry id stripped to its path by hand. Use McKeys.of(...) "
                + "or RegistryKeys.key(...); if it is truly another registry, add it to ALLOWED with a reason. Hits: "
                + where);
    }

    @Test
    void theDetectorSeesASplitCallAndIgnoresAComment() {
        // Two-sided self-test: a detector that matches nothing passes the scan above on any codebase.
        final String planted = """
                /** Never {@code getKey(x).getPath()} -- and // .getPath() here neither. */
                final String a = BuiltInRegistries.ITEM.getKey(stack.getItem())
                        .getPath(); // a split call, the shape FishingListener had
                final int c = id.indexOf( ':' );
                final String s = "not code: .getPath()";
                """;
        final Matcher m = STRIP.matcher(blankComments(planted));
        int n = 0;
        while (m.find()) {
            n++;
        }
        // The string literal is code to this scanner on purpose (a literal is never a key), so it counts: 3.
        assertEquals(3, n);
    }

    private static int lineOf(String text, int index) {
        int line = 1;
        for (int i = 0; i < index; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** Blank // and block comments, keeping newlines and string / char literals intact. */
    static String blankComments(String src) {
        final StringBuilder out = new StringBuilder(src.length());
        int i = 0;
        final int n = src.length();
        while (i < n) {
            final char c = src.charAt(i);
            final char next = i + 1 < n ? src.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && src.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else if (c == '/' && next == '*') {
                out.append("  ");
                i += 2;
                while (i < n && !(src.charAt(i) == '*' && i + 1 < n && src.charAt(i + 1) == '/')) {
                    out.append(src.charAt(i) == '\n' ? '\n' : ' ');
                    i++;
                }
                if (i < n) {
                    out.append("  ");
                    i += 2;
                }
            } else if (c == '"' || c == '\'') {
                final boolean textBlock = c == '"' && src.startsWith("\"\"\"", i);
                final String close = textBlock ? "\"\"\"" : String.valueOf(c);
                out.append(textBlock ? close : String.valueOf(c));
                i += close.length();
                while (i < n && !src.startsWith(close, i)) {
                    if (src.charAt(i) == '\\' && i + 1 < n) {
                        out.append(src, i, i + 2);
                        i += 2;
                    } else {
                        out.append(src.charAt(i));
                        i++;
                    }
                }
                if (i < n) {
                    out.append(close);
                    i += close.length();
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
