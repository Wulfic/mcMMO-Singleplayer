package com.gmail.nossr50.locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * The language resolver (TODO.md §93 L1): which files a language code reads, before English. Minecraft-free.
 *
 * <p>The build ships few files, so the tiers it never reaches (an alias, "the only file of that language", an
 * ambiguous language) are proven against a synthetic shipped set through {@link McLocale#chainFor}.
 */
class McLocaleTest {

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
