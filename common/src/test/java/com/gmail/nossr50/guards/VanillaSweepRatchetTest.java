package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * 🔑 Every registry-wide sweep in gate 15's scenarios iterates the vanilla part of the registry only (TODO.md 88.C C.6).
 *
 * <p>The probe registers modded content on every run, tagged like vanilla's. A sweep that iterates
 * {@code BuiltInRegistries.ITEM} picks up the probe's sword as a vanilla sword and judges it by a vanilla rule:
 * {@code swords.serrated_strikes.tiers} would FAIL it as "a material with no ruled cleave count", and
 * {@code combat.xp.every_entity} would expect a 0 multiplier from a bare-path row for the probe's monster. Those
 * failures would show in a whole-registry run, an hour away; this shows the shape at {@code gradlew test}. Every
 * iteration goes through {@code scenario.Vanilla}, whose one loop walks a {@code Registry} parameter.
 */
class VanillaSweepRatchetTest {

    /** The registry itself as an iterable, or streamed / walked: an iteration, never a lookup like getKey(x). */
    private static final Pattern ITERATION = Pattern.compile(
            ":\\s*BuiltInRegistries\\.[A-Z_]+\\s*\\)"
                    + "|BuiltInRegistries\\.[A-Z_]+\\s*\\.\\s*(stream|forEach|iterator|spliterator|listElements|entrySet"
                    + "|keySet)\\s*\\(");

    @Test
    void everyScenarioSweepIteratesTheVanillaRegistryOnly() throws IOException {
        final Path root = NodePaths.clientSmokeJava().resolve("com/gmail/nossr50/clientsmoke/scenario");
        final List<String> where = new ArrayList<>();
        int files = 0;
        try (Stream<Path> walk = Files.list(root)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                files++;
                final String code = RegistryKeyRatchetTest.blankComments(Files.readString(file));
                final Matcher m = ITERATION.matcher(code);
                while (m.find()) {
                    where.add(file.getFileName() + ":" + lineOf(code, m.start()) + " " + m.group());
                }
            }
        }
        assertTrue(files > 50, "scanned only " + files + " files under " + root + ": wrong root?");
        // The helper the message points at iterates a Registry parameter, which this pattern does not match.
        assertTrue(Files.readString(root.resolve("Vanilla.java")).contains("is(registry.getKey(entry))"),
                "Vanilla.java no longer filters to minecraft: ids");
        assertEquals(List.of(), where, "a scenario sweep iterates the whole registry: the probe's modded content "
                + "joins it. Use Vanilla.items() / blocks() / entityTypes()");
    }

    @Test
    void theDetectorSeesEachIterationShapeAndNotALookup() {
        // Two-sided: a detector that matches nothing passes the scan above on any codebase.
        final String planted = """
                for (Item item : BuiltInRegistries.ITEM) { }
                for (var t : BuiltInRegistries.ENTITY_TYPE ) { }
                BuiltInRegistries.ITEM.stream().filter(x -> true);
                BuiltInRegistries.BLOCK.forEach(b -> { });
                // for (Item item : BuiltInRegistries.ITEM) in a comment is not code
                for (String w : BuiltInRegistries.ITEM.getKey(item).getPath().split("_")) { }
                final Item i = BuiltInRegistries.ITEM.getValue(id);
                """;
        final Matcher m = ITERATION.matcher(RegistryKeyRatchetTest.blankComments(planted));
        int n = 0;
        while (m.find()) {
            n++;
        }
        assertEquals(4, n);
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
}
