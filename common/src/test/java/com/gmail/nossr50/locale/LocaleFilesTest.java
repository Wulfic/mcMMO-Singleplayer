package com.gmail.nossr50.locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.PropertyResourceBundle;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The shipped locale files themselves (TODO.md §93 L1, L2): each is reachable, strict UTF-8, a subset of English's
 * keys, keeps English's {@code {n}} placeholders, formats as a MessageFormat pattern, writes only colour codes mcMMO
 * renders, and says where its strings came from. Every check has a negative twin on a synthetic file, because a check that reports nothing passes any tree.
 *
 * <p>L4 - L7 (machine-translated strings): no file defines a key twice, and every language in
 * {@link #TRANSLATED_IN_FULL} has every English string, so a new English string fails here until it is translated
 * (owner's ruling, session 134). {@code scripts/machine-translations.py --gaps --lang <suffix>} lists what is missing.
 */
class LocaleFilesTest {

    private static final Pattern FILE = Pattern.compile("locale_(.+)\\.properties");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d+[^}]*}");
    private static final Pattern TOKEN = Pattern.compile("\\[\\[([A-Za-z_]+)]]");
    private static final Pattern HEX = Pattern.compile("&#(\\S{0,6})");
    /** Every [[TOKEN]] LocaleLoader.addColors renders. */
    private static final Set<String> TOKENS = Set.of("BLACK", "DARK_BLUE", "DARK_GREEN", "DARK_AQUA", "DARK_RED",
            "DARK_PURPLE", "GOLD", "GRAY", "DARK_GRAY", "BLUE", "GREEN", "AQUA", "RED", "LIGHT_PURPLE", "YELLOW", "WHITE",
            "BOLD", "UNDERLINE", "ITALIC", "STRIKE", "MAGIC", "RESET");
    /** Opens each file's section of AI-made strings (TODO.md §93 design 5). */
    static final String MACHINE_MARKER = "# Machine-translated for 2.0.0 - corrections welcome";
    /** Opens each file's last section, a person's corrections, which no script rewrites (TODO.md §93 L8). */
    static final String CORRECTED_MARKER = "# Corrected by hand - no script rewrites these lines";
    /** Languages with every English server and screen string; grows by a stop's languages (§93 L4 - L7). */
    static final Set<String> TRANSLATED_IN_FULL = Set.of("de", "es", "fr", "pt_BR", "ru", "zh_CN", "zh_TW", "ja_JP", "ko", "it", "pl", "hu_HU", "lt_LT", "cs_CZ", "nl", "da", "th_TH", "fi", "cy", "sv");
    private static final Pattern PROVENANCE =
            Pattern.compile("(?m)^# Human translations: mcMMO-Dev/mcMMO [0-9a-f]{40} \\(GPL-3\\.0\\)");

    private static Path dir() {
        return NodePaths.mainResources().resolve("com/gmail/nossr50/locale");
    }

    private static Set<String> suffixesOnDisk() throws IOException {
        final Set<String> suffixes = new TreeSet<>();
        try (Stream<Path> files = Files.list(dir())) {
            files.forEach(f -> {
                final Matcher m = FILE.matcher(f.getFileName().toString());
                if (m.matches()) {
                    suffixes.add(m.group(1));
                }
            });
        }
        return suffixes;
    }

    private static Map<String, String> load(byte[] bytes) throws IOException {
        try (Reader reader = LocaleLoader.strictUtf8(new ByteArrayInputStream(bytes))) {
            final PropertyResourceBundle bundle = new PropertyResourceBundle(reader);
            final Map<String, String> map = new TreeMap<>();
            for (String key : Collections.list(bundle.getKeys())) {
                map.put(key, bundle.getString(key));
            }
            return map;
        }
    }

    /** The shipped table, never empty: every loop below would pass over an empty one without checking a file. */
    private static List<String> shipped() {
        assertFalse(McLocale.SHIPPED.isEmpty(), "McLocale.SHIPPED is empty: the per-file checks would check nothing");
        return McLocale.SHIPPED;
    }

    private static Map<String, String> load(String suffix) throws IOException {
        return load(Files.readAllBytes(dir().resolve("locale_" + suffix + ".properties")));
    }

    // --- the files on disk ------------------------------------------------------------------------------------------

    @Test
    void theShippedTableIsExactlyTheFilesOnDisk() throws IOException {
        final Set<String> onDisk = suffixesOnDisk();
        assertTrue(onDisk.contains(LocaleLoader.ENGLISH_SUFFIX), "no English file under " + dir() + ": wrong root?");
        onDisk.remove(LocaleLoader.ENGLISH_SUFFIX);
        assertEquals(onDisk, new TreeSet<>(McLocale.SHIPPED),
                "McLocale.SHIPPED and the locale files disagree: a file not listed is unreachable, an entry with no "
                        + "file is a language that silently reads English");
    }

    @Test
    void theJarLoaderFindsEveryShippedFile() throws IOException {
        for (String suffix : shipped()) {
            try (InputStream in = LocaleLoader.class.getResourceAsStream(
                    "/com/gmail/nossr50/locale/locale_" + suffix + ".properties")) {
                assertTrue(in != null, suffix + " is not on the classpath where LocaleLoader looks");
            }
        }
    }

    @Test
    void everyFileIsStrictUtf8AndEveryKeyIsEnglishs() throws IOException {
        final Map<String, String> english = load(LocaleLoader.ENGLISH_SUFFIX);
        assertTrue(english.size() > 1000, "English has " + english.size() + " keys: wrong file?");
        // A translation may also translate the settings screens, whose English is the catalogue's, not this file's
        // (§93 L3). A derived name key (mcmmo.skill.*) is in neither: its value comes from the server name key.
        final Map<String, String> englishKeys = new TreeMap<>(english);
        englishKeys.putAll(ClientLangFiles.screenEnglish());
        for (String suffix : shipped()) {
            final Map<String, String> file = load(suffix);
            assertFalse(file.isEmpty(), suffix + " has no strings");
            assertEquals(List.of(), keysNotInEnglish(englishKeys, file), suffix + " has keys English lacks (dead text)");
            assertEquals(List.of(), placeholderMismatches(english, file), suffix + " changed a {n} placeholder");
            assertEquals(List.of(), badColourCodes(file), suffix + " writes a colour code mcMMO does not render");
            assertEquals(List.of(), emptyValues(file), suffix + " has empty strings (they would hide English)");
        }
    }

    @Test
    void everyValueFormatsAndRendersEveryArgument() throws IOException {
        // A value is a MessageFormat pattern whenever its caller passes arguments: a stray '{' or a '{name}' throws in
        // the player's chat path. Every value is formatted, so a key whose English takes none is checked too.
        final Map<String, String> english = load(LocaleLoader.ENGLISH_SUFFIX);
        assertEquals(List.of(), formatFailures(english, english), "English");
        for (String suffix : shipped()) {
            assertEquals(List.of(), formatFailures(english, load(suffix)), suffix);
        }
    }

    @Test
    void englishWritesOnlyColourCodesItRenders() throws IOException {
        assertEquals(List.of(), badColourCodes(load(LocaleLoader.ENGLISH_SUFFIX)));
    }

    @Test
    void everyTranslationSaysWhereItsStringsCameFrom() throws IOException {
        for (String suffix : shipped()) {
            final String text = Files.readString(dir().resolve("locale_" + suffix + ".properties"),
                    StandardCharsets.UTF_8);
            assertTrue(PROVENANCE.matcher(text).find(), suffix + " has no '# Human translations: <commit>' header");
            assertEquals(List.of(), sectionProblems(text), suffix);
        }
    }

    @Test
    void noFileDefinesAKeyTwice() throws IOException {
        // Properties keeps the LAST of two lines silently: a machine string below the marker would shadow the human
        // translation above it, and nothing else would notice.
        final List<String> files = new ArrayList<>(shipped());
        files.add(LocaleLoader.ENGLISH_SUFFIX);
        for (String suffix : files) {
            assertEquals(List.of(), duplicateKeys(Files.readAllBytes(dir().resolve("locale_" + suffix + ".properties"))),
                    suffix + " defines a key twice");
        }
    }

    @Test
    void everyLanguageTranslatedInFullHasEveryEnglishString() throws IOException {
        assertTrue(McLocale.SHIPPED.containsAll(TRANSLATED_IN_FULL), "TRANSLATED_IN_FULL names a file that is not "
                + "shipped: " + TRANSLATED_IN_FULL);
        final Map<String, String> englishKeys = new TreeMap<>(load(LocaleLoader.ENGLISH_SUFFIX));
        englishKeys.putAll(ClientLangFiles.screenEnglish());
        // Every language at once: a --retire (§93 L8) leaves all 20 short, and the reader needs the whole list.
        final Map<String, List<String>> missing = new TreeMap<>();
        for (String suffix : TRANSLATED_IN_FULL) {
            final List<String> keys = missingKeys(englishKeys, load(suffix));
            if (!keys.isEmpty()) {
                missing.put(suffix, keys);
            }
        }
        assertEquals(Map.of(), missing, "translated in full, so a new English string needs its translation in each: "
                + "scripts/machine-translations.py --gaps --lang <suffix>");
    }

    @Test
    void everyTranslationTranslatesTodaysEnglish() throws IOException {
        // A reworded English string leaves every translation saying the old thing; TRANSLATED_IN_FULL cannot see that
        // (the key is still there). The fingerprint file records the English the translations were made from (§93 L8).
        final Map<String, String> english = new TreeMap<>(load(LocaleLoader.ENGLISH_SUFFIX));
        english.putAll(ClientLangFiles.screenEnglish());
        final Map<String, String> recorded;
        try (InputStream in = LocaleFilesTest.class.getResourceAsStream("/" + FINGERPRINT_FILE)) {
            assertTrue(in != null, FINGERPRINT_FILE + " is not on the test classpath");
            recorded = parseFingerprints(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertTrue(recorded.size() > 1000, "only " + recorded.size() + " fingerprints: wrong file?");
        assertEquals(List.of(), staleFingerprints(english, recorded), "English and the translations' fingerprints "
                + "disagree: python scripts/machine-translations.py --stale says what to run (wiki/Translations.md)");
    }

    @Test
    void aMachineTranslatedStringReachesAReaderOfItsLanguage() throws IOException {
        // The real German file through the real loader: the section below the marker is read like the rest.
        final String text = Files.readString(dir().resolve("locale_de.properties"), StandardCharsets.UTF_8);
        final Map<String, String> machine = load(text.substring(text.indexOf(MACHINE_MARKER))
                .getBytes(StandardCharsets.UTF_8));
        assertFalse(machine.isEmpty(), "German has no machine-translated strings: nothing to prove");
        final Map<String, String> english = load(LocaleLoader.ENGLISH_SUFFIX);
        final Object[] args = {"@@0@@", "@@1@@", "@@2@@", "@@3@@", "@@4@@"};
        int checked = 0;
        for (Map.Entry<String, String> entry : machine.entrySet()) {
            if (!english.containsKey(entry.getKey()) || entry.getValue().equals(english.get(entry.getKey()))) {
                continue;
            }
            assertEquals(LocaleLoader.formatString(entry.getValue(), args),
                    LocaleLoader.getString(McLocale.of("de_de"), entry.getKey(), args), entry.getKey());
            checked++;
        }
        assertTrue(checked > 100, "only " + checked + " German machine strings checked");
    }

    // --- the checks, each with its negative twin --------------------------------------------------------------------

    @Test
    void theStrictReaderRefusesAMisEncodedFile() {
        // "Stra\u00dfe" in ISO-8859-1: a lone 0xDF byte is malformed UTF-8. A lenient reader would render U+FFFD.
        final byte[] latin1 = "A=Stra\u00dfe\n".getBytes(StandardCharsets.ISO_8859_1);
        assertThrows(CharacterCodingException.class, () -> load(latin1));
    }

    @Test
    void theChecksSeeEveryDefect() throws IOException {
        final Map<String, String> english = Map.of("A", "&a{0} hit {1}", "B", "plain");
        assertEquals(List.of("Z"), keysNotInEnglish(english, Map.of("A", "x", "Z", "y")));
        assertEquals(List.of("A"), placeholderMismatches(english, Map.of("A", "{0} traf")));
        assertEquals(List.of("A"), placeholderMismatches(english, Map.of("A", "{0} traf {2}")));
        assertEquals(List.of(), placeholderMismatches(english, Map.of("A", "{1} von {0}")),
                "reordering placeholders is a translator's right");
        assertEquals(List.of("A: [[GOLDD]]"), badColourCodes(Map.of("A", "[[GOLDD]]x")));
        assertEquals(List.of("A: &#12G456"), badColourCodes(Map.of("A", "&#12G456x")));
        assertEquals(List.of(), badColourCodes(Map.of("A", "[[GOLD]]&#A0B1C2&aok [[mcMMO]]")));
        assertEquals(List.of("A"), emptyValues(Map.of("A", " ")));
        final List<String> unformattable = formatFailures(english,
                Map.of("A", "{0} traf {", "B", "von {name}"));
        assertEquals(2, unformattable.size(), "a stray brace and a named argument: " + unformattable);
        assertTrue(unformattable.get(0).startsWith("A: "), unformattable.toString());
        assertEquals(List.of("A: renders no {1}"), formatFailures(english, Map.of("A", "&a{0} traf")));
        assertEquals(List.of(), formatFailures(english, Map.of("A", "{1}'s {0} }", "B", "it's")),
                "an apostrophe and a lone '}' are text");
        assertEquals(Map.of("A", "\u00fc"), load("A=\\u00fc\n".getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of("A"), duplicateKeys("A=1\nB=2\n# x\nA=3\n".getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of(), duplicateKeys("A=1\nB=2\n".getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of("B"), missingKeys(english, Map.of("A", "x")));
        assertEquals(List.of(), missingKeys(english, Map.of("A", "x", "B", "y")));
        assertEquals(List.of(), missingKeys(Map.of("A", "x", "E", ""), Map.of("A", "y")), "a blank English key");
        final String m = MACHINE_MARKER + "\n";
        final String c = CORRECTED_MARKER + "\n";
        assertEquals(List.of(), sectionProblems("A=1\n" + m + "B=2\n" + c + "C=3\n"));
        assertEquals(List.of(), sectionProblems("A=1\r\n" + MACHINE_MARKER + "\r\n" + CORRECTED_MARKER + "\r\n"));
        assertEquals(List.of("0 corrected-by-hand marker lines, not 1"), sectionProblems("A=1\n" + m),
                "no corrected marker");
        assertEquals(List.of("0 machine-translated marker lines, not 1"), sectionProblems("A=1\n" + c),
                "no machine marker");
        assertEquals(List.of("2 corrected-by-hand marker lines, not 1"), sectionProblems(m + c + c), "twice");
        assertEquals(List.of("the corrected-by-hand section comes before the machine-translated one"),
                sectionProblems(c + m), "swapped");
        assertEquals(List.of("0 corrected-by-hand marker lines, not 1"),
                sectionProblems(m + "A=" + CORRECTED_MARKER + "\n"), "a marker inside a value is not a marker line");
    }

    @Test
    void theFingerprintCheckSeesEveryDefect() {
        // The pinned hashes are machine-translations.py's self-test's too: Java and Python agree byte for byte.
        assertEquals("a116c9ed46d62077", fingerprint("plain"));
        assertEquals("bbf6ccbb870d9aae", fingerprint("Straße &a{0}"));
        final Map<String, String> recorded = Map.of("A", fingerprint("old"), "B", fingerprint("plain"),
                "O", fingerprint("gone"));
        assertEquals(List.of("changed since its translations: A", "no fingerprint: N", "no English: O"),
                staleFingerprints(Map.of("A", "new", "B", "plain", "N", "fresh"), recorded));
        assertEquals(List.of(), staleFingerprints(Map.of("A", "old", "B", "plain", "O", "gone"), recorded));
        assertEquals(Map.of("A", "a116c9ed46d62077"), parseFingerprints("# c\n\nA a116c9ed46d62077\r\n"));
        for (String bad : List.of("A a116c9ed46d6207", "A a116c9ed46d62077 x", "A A116C9ED46D62077",
                "A=a116c9ed46d62077", "A a116c9ed46d62077\nA a116c9ed46d62077")) {
            assertThrows(IllegalArgumentException.class, () -> parseFingerprints(bad + "\n"), bad);
        }
    }

    /** The test resource holding the English every translation translates; written by machine-translations.py. */
    static final String FINGERPRINT_FILE = "locale-english-fingerprints.txt";
    private static final Pattern FINGERPRINT_LINE = Pattern.compile("(\\S+) ([0-9a-f]{16})");

    /** The first 16 hex digits of SHA-256 over the UTF-8 English (machine-translations.py {@code fingerprint}). */
    static String fingerprint(String english) {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(english.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every JVM has SHA-256", e);
        }
    }

    /** {key: hash}; a malformed line or a key twice throws, never skipped. */
    static Map<String, String> parseFingerprints(String text) {
        final Map<String, String> found = new TreeMap<>();
        final String[] lines = text.split("\r\n|\r|\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].isBlank() || lines[i].startsWith("#")) {
                continue;
            }
            final Matcher m = FINGERPRINT_LINE.matcher(lines[i]);
            if (!m.matches()) {
                throw new IllegalArgumentException("fingerprint line " + (i + 1) + " is malformed: " + lines[i]);
            }
            if (found.put(m.group(1), m.group(2)) != null) {
                throw new IllegalArgumentException("fingerprint line " + (i + 1) + ": " + m.group(1) + " twice");
            }
        }
        return found;
    }

    /** Each disagreement between English and the recorded fingerprints, in key order. */
    static List<String> staleFingerprints(Map<String, String> english, Map<String, String> recorded) {
        final List<String> problems = new ArrayList<>();
        for (String key : new TreeSet<>(english.keySet())) {
            if (!recorded.containsKey(key)) {
                problems.add("no fingerprint: " + key);
            } else if (!recorded.get(key).equals(fingerprint(english.get(key)))) {
                problems.add("changed since its translations: " + key);
            }
        }
        for (String key : new TreeSet<>(recorded.keySet())) {
            if (!english.containsKey(key)) {
                problems.add("no English: " + key);
            }
        }
        return problems;
    }

    /** What is wrong with a translation's three sections: upstream, then machine-translated, then corrected by hand. */
    static List<String> sectionProblems(String text) {
        final List<String> lines = List.of(text.split("\r\n|\r|\n", -1));
        final List<Integer> machine = new ArrayList<>();
        final List<Integer> corrected = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).strip().equals(MACHINE_MARKER)) {
                machine.add(i);
            } else if (lines.get(i).strip().equals(CORRECTED_MARKER)) {
                corrected.add(i);
            }
        }
        final List<String> problems = new ArrayList<>();
        if (machine.size() != 1) {
            problems.add(machine.size() + " machine-translated marker lines, not 1");
        }
        if (corrected.size() != 1) {
            problems.add(corrected.size() + " corrected-by-hand marker lines, not 1");
        }
        if (problems.isEmpty() && corrected.get(0) < machine.get(0)) {
            problems.add("the corrected-by-hand section comes before the machine-translated one");
        }
        return problems;
    }

    /** Keys a {@code .properties} file defines more than once, in file order. */
    static List<String> duplicateKeys(byte[] bytes) throws IOException {
        final List<String> twice = new ArrayList<>();
        final Properties properties = new Properties() {
            @Override
            public synchronized Object put(Object key, Object value) {
                if (containsKey(key)) {
                    twice.add((String) key);
                }
                return super.put(key, value);
            }
        };
        try (Reader reader = LocaleLoader.strictUtf8(new ByteArrayInputStream(bytes))) {
            properties.load(reader);
        }
        return twice;
    }

    /** English keys {@code file} lacks; a key whose English is blank has nothing to translate (and a blank is refused). */
    static List<String> missingKeys(Map<String, String> english, Map<String, String> file) {
        final List<String> missing = new ArrayList<>();
        for (String key : new TreeSet<>(english.keySet())) {
            if (!english.get(key).isBlank() && !file.containsKey(key)) {
                missing.add(key);
            }
        }
        return missing;
    }

    static List<String> keysNotInEnglish(Map<String, String> english, Map<String, String> file) {
        final List<String> extra = new ArrayList<>(new TreeSet<>(file.keySet()));
        extra.removeAll(english.keySet());
        return extra;
    }

    static List<String> placeholderMismatches(Map<String, String> english, Map<String, String> file) {
        final List<String> bad = new ArrayList<>();
        for (String key : new TreeSet<>(file.keySet())) {
            final String en = english.get(key);
            if (en != null && !placeholders(en).equals(placeholders(file.get(key)))) {
                bad.add(key);
            }
        }
        return bad;
    }

    private static List<String> placeholders(String text) {
        final List<String> found = new ArrayList<>();
        final Matcher m = PLACEHOLDER.matcher(text);
        while (m.find()) {
            found.add(m.group());
        }
        Collections.sort(found);
        return found;
    }

    /**
     * {@code [[X]]} whose X is an upper-case colour name mcMMO does not render, and {@code &#} not followed by six hex
     * digits. A mixed-case {@code [[mcMMO]]} is text (English writes it), not a colour attempt.
     */
    static List<String> badColourCodes(Map<String, String> file) {
        final List<String> bad = new ArrayList<>();
        for (String key : new TreeSet<>(file.keySet())) {
            final String value = file.get(key);
            final Matcher token = TOKEN.matcher(value);
            while (token.find()) {
                final String name = token.group(1);
                if (name.equals(name.toUpperCase(java.util.Locale.ROOT)) && !TOKENS.contains(name)) {
                    bad.add(key + ": " + token.group());
                }
            }
            final Matcher hex = HEX.matcher(value);
            while (hex.find()) {
                if (!hex.group(1).matches("[0-9A-Fa-f]{6}")) {
                    bad.add(key + ": " + hex.group());
                }
            }
        }
        return bad;
    }

    /**
     * Keys of {@code file} that {@link LocaleLoader#formatString} cannot format with an argument per English {@code {n}}
     * (at least one, so every value goes through MessageFormat), or whose output lacks one of English's arguments.
     */
    static List<String> formatFailures(Map<String, String> english, Map<String, String> file) {
        final List<String> bad = new ArrayList<>();
        for (String key : new TreeSet<>(file.keySet())) {
            final List<Integer> indices = new ArrayList<>();
            final Matcher m = Pattern.compile("\\{(\\d+)").matcher(english.getOrDefault(key, ""));
            while (m.find()) {
                indices.add(Integer.parseInt(m.group(1)));
            }
            final Object[] args = new Object[indices.isEmpty() ? 1 : Collections.max(indices) + 1];
            for (int i = 0; i < args.length; i++) {
                args[i] = "@@" + i + "@@";
            }
            final String out;
            try {
                out = LocaleLoader.formatString(file.get(key), args);
            } catch (IllegalArgumentException e) {
                bad.add(key + ": " + e.getMessage());
                continue;
            }
            for (int index : new TreeSet<>(indices)) {
                if (!out.contains("@@" + index + "@@")) {
                    bad.add(key + ": renders no {" + index + "}");
                }
            }
        }
        return bad;
    }

    static List<String> emptyValues(Map<String, String> file) {
        final List<String> bad = new ArrayList<>();
        for (String key : new TreeSet<>(file.keySet())) {
            if (file.get(key).isBlank()) {
                bad.add(key);
            }
        }
        return bad;
    }
}
