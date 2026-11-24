package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every player-facing string reaches the player in the player's language (TODO.md §93 L1). The compiler already
 * refuses a locale-less lookup ({@code LocaleLoader.getString} has no form without a {@code McLocale}); this guards the
 * two ways around it: naming {@code McLocale.ENGLISH} where a player's locale belongs, and writing English straight
 * into a message instead of looking it up.
 */
class LocaleCallSiteRatchetTest {

    /** {@code McLocale.ENGLISH} where the reader is the console or no player, never a player. */
    private static final Pattern ENGLISH = Pattern.compile("McLocale\\.ENGLISH");

    /** relative path -> exact hit count, each with why it may name English. */
    private static final Map<String, Integer> ENGLISH_ALLOWED = Map.of(
            // localeOf(null): a command from the console reads English (unless General.Locale forces a language).
            "com/gmail/nossr50/platform/PlatformPlayer.java", 1,
            // validateKeys: "is this forced code one we ship", a comparison, not a lookup.
            "com/gmail/nossr50/config/GeneralConfig.java", 1);

    /** English written into a message: a literal handed straight to a chat, failure, or screen-line sink. */
    private static final Pattern HARD_CODED = Pattern.compile(
            "Component\\.literal\\(\\s*\"[^\"]*[A-Za-z]{2,}"
                    + "|(?:sendMessage|sendActionBar)\\(\\s*\""
                    + "|\\.accept\\(\\s*\"[^\"]*[A-Za-z]{2,}");

    @Test
    void englishIsNamedOnlyWhereNoPlayerReads() throws IOException {
        assertEquals(new TreeMap<>(ENGLISH_ALLOWED), scan(ENGLISH), "McLocale.ENGLISH outside the allowlist: a "
                + "message for a player takes that player's locale (McMMOPlayer#locale, PlatformPlayer#localeOf)");
    }

    @Test
    void noMessageIsWrittenInEnglishInTheCode() throws IOException {
        assertEquals(Map.of(), scan(HARD_CODED), "English written into a message: move it to locale_en_US.properties "
                + "and look it up in the reader's locale");
    }

    @Test
    void theDetectorsSeeTheirShapesAndIgnoreComments() {
        // Two-sided: a detector that matches nothing passes the scans above on any codebase.
        final String planted = """
                // source.sendFailure(Component.literal("in a comment"));
                source.sendFailure(Component.literal("Unknown skill: " + token));
                player.sendMessage("[mcMMO] hello");
                out.accept("§6Power Level: " + n);
                out.accept(line);
                final String s = LocaleLoader.getString(McLocale.ENGLISH, "X");
                """;
        assertEquals(3, count(HARD_CODED, planted));
        assertEquals(1, count(ENGLISH, planted));
    }

    private static Map<String, Integer> scan(Pattern pattern) throws IOException {
        final Path root = NodePaths.mainJava();
        final Map<String, Integer> hits = new TreeMap<>();
        int files = 0;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                files++;
                final int n = count(pattern, Files.readString(file));
                if (n > 0) {
                    hits.put(root.relativize(file).toString().replace('\\', '/'), n);
                }
            }
        }
        assertTrue(files > 300, "scanned only " + files + " files under " + root + ": wrong root?");
        return hits;
    }

    private static int count(Pattern pattern, String source) {
        final Matcher m = pattern.matcher(RegistryKeyRatchetTest.blankComments(source));
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }
}
