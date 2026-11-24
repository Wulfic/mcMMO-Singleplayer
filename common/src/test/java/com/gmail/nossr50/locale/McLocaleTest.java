package com.gmail.nossr50.locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * The language resolver (TODO.md §93 L1, L2): which files a language code reads, before English. Minecraft-free.
 *
 * <p>The tiers are proven against a synthetic shipped set through {@link McLocale#chainFor}, so a change to what ships
 * cannot hide one; the shipped table is proven against every language code a real Minecraft client offers
 * ({@code minecraft-language-codes.txt}, a fact about Minecraft).
 */
class McLocaleTest {

    /**
     * The file each real client code whose language upstream mcMMO translates must read first. Every other client code
     * reads English. Written out, not derived: deriving it from the resolver would test the resolver against itself.
     */
    private static final Map<String, String> CLIENT_CODE_READS = Map.ofEntries(
            Map.entry("cs_cz", "cs_CZ"), Map.entry("cy_gb", "cy"), Map.entry("da_dk", "da"),
            Map.entry("de_at", "de"), Map.entry("de_ch", "de"), Map.entry("de_de", "de"),
            Map.entry("es_ar", "es"), Map.entry("es_cl", "es"), Map.entry("es_ec", "es"), Map.entry("es_es", "es"),
            Map.entry("es_mx", "es"), Map.entry("es_uy", "es"), Map.entry("es_ve", "es"),
            Map.entry("fi_fi", "fi"), Map.entry("fr_ca", "fr"), Map.entry("fr_ch", "fr"), Map.entry("fr_fr", "fr"),
            Map.entry("hu_hu", "hu_HU"), Map.entry("it_it", "it"), Map.entry("ja_jp", "ja_JP"), Map.entry("ko_kr", "ko"),
            Map.entry("lt_lt", "lt_LT"), Map.entry("nl_be", "nl"), Map.entry("nl_nl", "nl"), Map.entry("pl_pl", "pl"),
            Map.entry("pt_br", "pt_BR"), Map.entry("pt_pt", "pt_BR"), Map.entry("ru_ru", "ru"), Map.entry("sv_se", "sv"),
            Map.entry("th_th", "th_TH"), Map.entry("zh_cn", "zh_CN"), Map.entry("zh_hk", "zh_TW"),
            Map.entry("zh_tw", "zh_TW"));

    /** A shipped set that exercises every tier. */
    private static final List<String> MANY = List.of("de", "es", "pt_BR", "zh_CN", "zh_TW", "ja_JP", "cy");

    @Test
    void absentGarbageAndUnshippedCodesReadEnglish() {
        for (String code : new String[] {null, "", "   ", "en_us", "en", "is_is", "../../etc", "de de", "d",
                "de_" + "x".repeat(40), "zz_zz", "és_es"}) {
            assertSame(McLocale.ENGLISH, McLocale.of(code), "'" + code + "' must read English");
        }
    }

    @Test
    void germanCodesOfEveryShapeReadTheGermanFile() {
        for (String code : new String[] {"de_de", "de_at", "de_ch", "DE_DE", " de ", "de"}) {
            assertEquals(List.of("de"), McLocale.of(code).chain(), code);
        }
    }

    @Test
    void localesAreInternedByChainSoAClientCannotGrowAMap() {
        assertSame(McLocale.of("de_de"), McLocale.of("de_at"));
        assertNotSame(McLocale.ENGLISH, McLocale.of("de_de"));
    }

    @Test
    void autoFollowsTheClientAndACodeForcesItsLanguage() {
        assertEquals(List.of("de"), McLocale.resolve("de_de", McLocale.AUTO).chain());
        assertEquals(List.of("de"), McLocale.resolve("de_de", null).chain());
        assertEquals(List.of("de"), McLocale.resolve("de_de", " ").chain());
        assertEquals(List.of("de"), McLocale.resolve("de_de", "AUTO").chain());
        assertEquals(List.of("de"), McLocale.resolve("en_us", "de").chain(), "a forced language beats the client");
        assertSame(McLocale.ENGLISH, McLocale.resolve("de_de", "en"), "a forced English beats a German client");
        assertSame(McLocale.ENGLISH, McLocale.resolve(null, McLocale.AUTO));
    }

    @Test
    void everyTierResolvesAgainstARicherShippedSet() {
        assertEquals(List.of("pt_BR"), McLocale.chainFor("pt_br", MANY), "tier 1: exact, case-insensitive");
        assertEquals(List.of("zh_TW"), McLocale.chainFor("zh_hk", MANY), "tier 2: the alias");
        assertEquals(List.of("es"), McLocale.chainFor("es_mx", MANY), "tier 3: the language-only file");
        assertEquals(List.of("pt_BR"), McLocale.chainFor("pt_pt", MANY), "tier 4: the only file of that language");
        assertEquals(List.of("cy"), McLocale.chainFor("cy_gb", MANY));
        assertEquals(List.of(), McLocale.chainFor("zh_sg", MANY), "two Chinese files, no alias: English, not a guess");
        assertEquals(List.of(), McLocale.chainFor("fr_fr", MANY));
        assertEquals(List.of("pt_BR", "pt"), McLocale.chainFor("pt_br", List.of("pt_BR", "pt")),
                "a region file falls back to its language-only file before English");
        assertEquals(List.of("pt"), McLocale.chainFor("pt_pt", List.of("pt_BR", "pt")),
                "the language-only file beats another region's");
    }

    @Test
    void everyShippedFileIsReachableFromItsOwnCode() {
        assertEquals(List.of(), unreachable(McLocale.SHIPPED), "a shipped file no language code reads");
        assertEquals(List.of(), unreachable(MANY));
        for (String alias : McLocale.ALIASES.values()) {
            assertTrue(alias.matches("[a-z]{2,3}_[A-Z]{2}"), "alias target " + alias + " is not a file suffix");
        }
    }

    @Test
    void theReachabilityCheckSeesAnUnreachableFile() {
        // Two-sided: a check that reports nothing passes on any table.
        assertEquals(List.of("de-DE"), unreachable(List.of("de-DE")));
        assertEquals(List.of("pt_BR_old"), unreachable(List.of("pt_BR_old", "pt_BR")));
    }

    @Test
    void englishIsTheEmptyChainAndShippedHoldsNoEnglishFile() {
        assertEquals(List.of(), McLocale.ENGLISH.chain());
        for (String suffix : McLocale.SHIPPED) {
            assertFalse(suffix.toLowerCase(Locale.ROOT).startsWith("en"), "English is the base file, not a chain entry");
        }
    }

    @Test
    void everyRealClientCodeReadsTheFileItShould() throws IOException {
        final List<String> codes = minecraftLanguageCodes();
        assertTrue(codes.size() >= 100, "only " + codes.size() + " Minecraft language codes: wrong file?");
        assertEquals(List.of(), notIn(CLIENT_CODE_READS.keySet(), codes), "the table names a code no client sends");
        final Map<String, List<String>> wrong = new TreeMap<>();
        for (String code : codes) {
            assertTrue(McLocale.wellFormed(code), code + " is a real Minecraft code the resolver calls garbage");
            final String file = CLIENT_CODE_READS.get(code);
            final List<String> want = file == null ? List.of() : List.of(file);
            final List<String> got = McLocale.of(code).chain();
            if (!got.equals(want)) {
                wrong.put(code, got);
            }
        }
        assertEquals(Map.of(), wrong, "client codes reading the wrong file (code -> chain read)");
        assertEquals(List.of(), unreadByClients(McLocale.SHIPPED, codes),
                "a shipped file no real client code reads: only General.Locale could ever reach it");
    }

    @Test
    void theClientCodeChecksSeeTheirDefects() {
        // Two-sided: each check above, fed the defect it exists for.
        assertEquals(List.of("xx_YY"), unreadByClients(List.of("de", "xx_YY"), List.of("de_de", "en_us")));
        assertEquals(List.of(), unreadByClients(List.of("de"), List.of("de_at")));
        assertEquals(List.of("zz_zz"), notIn(List.of("de_de", "zz_zz"), List.of("de_de", "en_us")));
        for (String code : new String[] {"esan", "enws", "zlm_arab", "sah_sah", "lol_us", "be_latn"}) {
            assertTrue(McLocale.wellFormed(code), code);
        }
        for (String code : new String[] {"e", "és_es", "abcdefghi", "de-de", "de_", "de_x", "_de", ""}) {
            assertFalse(McLocale.wellFormed(code), code);
        }
    }

    /** The codes of {@code minecraft-language-codes.txt}, comments dropped. */
    private static List<String> minecraftLanguageCodes() throws IOException {
        try (InputStream in = McLocaleTest.class.getResourceAsStream("/minecraft-language-codes.txt")) {
            assertTrue(in != null, "minecraft-language-codes.txt is not on the test classpath");
            final List<String> codes = new ArrayList<>();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    codes.add(line.trim());
                }
            }
            return codes;
        }
    }

    /** The files in {@code shipped} that no code in {@code clientCodes} reads first. */
    private static List<String> unreadByClients(List<String> shipped, List<String> clientCodes) {
        final TreeSet<String> unread = new TreeSet<>(shipped);
        for (String code : clientCodes) {
            final List<String> chain = McLocale.chainFor(code, shipped);
            if (!chain.isEmpty()) {
                unread.remove(chain.get(0));
            }
        }
        return new ArrayList<>(unread);
    }

    private static List<String> notIn(Iterable<String> these, List<String> list) {
        final List<String> missing = new ArrayList<>();
        for (String one : these) {
            if (!list.contains(one)) {
                missing.add(one);
            }
        }
        java.util.Collections.sort(missing);
        return missing;
    }

    /** The files in {@code shipped} that their own code, lower-cased as a client sends it, does not read first. */
    private static List<String> unreachable(List<String> shipped) {
        final List<String> missed = new ArrayList<>();
        for (String suffix : shipped) {
            final List<String> chain = McLocale.chainFor(suffix.toLowerCase(Locale.ROOT), shipped);
            if (chain.isEmpty() || !chain.get(0).equals(suffix)) {
                missed.add(suffix);
            }
        }
        return missed;
    }
}
